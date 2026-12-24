package fr.modeminecraft.scenario;

import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Petites tâches logistiques des PNJ militaires de sa base (intendants, mécaniciens, cuisiniers, gardes…) : livrer du
 * bois, de la pierre, du fer, des vivres, du charbon, un bidon de carburant, ou patrouiller autour de la base ; de +15
 * à +50 points de réputation. Clic droit sur un soldat de sa base : il présente sa demande ; second clic droit dans les
 * 10 secondes : acceptée ; clic droit avec les objets : livrée.
 */
public final class Tasks {
    private Tasks() {}

    public record Def(String kind, String item, int count, int rep) {}

    private static final Def[] POOL = {
            new Def("deliver", "minecraft:oak_log", 32, 30), new Def("deliver", "minecraft:oak_log", 64, 50),
            new Def("deliver", "minecraft:cobblestone", 64, 20), new Def("deliver", "minecraft:stone_bricks", 32, 25),
            new Def("deliver", "minecraft:iron_ingot", 16, 35), new Def("deliver", "minecraft:wheat", 32, 20),
            new Def("deliver", "minecraft:cooked_beef", 16, 25), new Def("deliver", "minecraft:baked_potato", 16, 20),
            new Def("deliver", "minecraft:apple", 16, 15), new Def("deliver", "minecraft:coal", 32, 20),
            new Def("deliver", "minecraft:redstone", 32, 30), new Def("deliver", "modeminecraft:jerrycan", 1, 40),
            new Def("patrol", "", 5, 40), new Def("patrol", "", 10, 50)};
    private static final Map<UUID, UUID> OFFERED = new HashMap<>();
    private static final Map<UUID, Long> OFFER_TIME = new HashMap<>();

    public static Def forBot(HumanBotEntity bot) {
        return POOL[Math.floorMod(bot.getUUID().hashCode(), POOL.length)];
    }

    /** L'officier des tâches change de demande à chaque tâche rendue. */
    private static Def offerFor(ServerPlayer p, HumanBotEntity bot) {
        if (!QuestGivers.isOfficer(bot)) {
            return forBot(bot);
        }
        int n = Scenario.record(p).extra.getInt("TaskIndex");
        return POOL[Math.floorMod(p.getUUID().hashCode() + n * 5, POOL.length)];
    }

    /** La tâche du journal est remplie : elle peut être rendue. */
    static boolean complete(ServerPlayer p, CompoundTag e) {
        return e.getString("Kind").equals("deliver")
                ? Missions.count(p, BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getString("Item")))) >= e.getInt("Goal")
                : e.getInt("Progress") >= e.getInt("Goal");
    }

    /** Le soldat a lui-même confié la tâche en cours (tâches acceptées avant l'arrivée de l'officier). */
    static boolean gaveCurrent(ServerPlayer p, HumanBotEntity bot) {
        CompoundTag e = Missions.entry(p, "task");
        return e != null && e.hasUUID("Giver") && e.getUUID("Giver").equals(bot.getUUID());
    }

    static Item item(Def d) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(d.item()));
    }

    /** Ce soldat appartient-il à la base du joueur (même armée, dans l'enceinte) ? */
    public static boolean ofMyBase(ServerPlayer p, HumanBotEntity bot) {
        Side s = Scenario.side(p);
        if (s == null || bot.faction() != s.ally || bot.role().staff() || bot.convoy) {
            return false;
        }
        CityPlanner.City c = Quarters.base(p);
        return c != null && bot.getX() >= c.minX() - 16 && bot.getX() <= c.maxX() + 16 && bot.getZ() >= c.minZ() - 16 && bot.getZ() <= c.maxZ() + 16;
    }

    public static void interact(ServerPlayer p, HumanBotEntity bot) {
        bot.getLookControl().setLookAt(p);
        CompoundTag mine = Missions.entry(p, "task");
        if (mine != null && (QuestGivers.isOfficer(bot) || gaveCurrent(p, bot))) {
            // on rend la tâche telle qu'elle est inscrite au journal
            Item wanted = BuiltInRegistries.ITEM.get(ResourceLocation.parse(mine.getString("Item")));
            boolean deliver = mine.getString("Kind").equals("deliver");
            if (complete(p, mine)) {
                if (deliver) {
                    Missions.take(p, wanted, mine.getInt("Goal"));
                }
                finish(p, mine, bot);
            } else if (deliver) {
                p.displayClientMessage(Component.translatable("message.modeminecraft.task.missing", Missions.count(p, wanted), mine.getInt("Goal"),
                        wanted.getDescription()).withStyle(ChatFormatting.YELLOW), true);
            } else {
                p.displayClientMessage(Component.translatable("message.modeminecraft.task.patrol_progress", mine.getInt("Progress"), mine.getInt("Goal")), true);
            }
            return;
        }
        if (mine != null) {
            p.displayClientMessage(Component.translatable("message.modeminecraft.task.one_at_a_time"), true);
            return;
        }
        Def d = offerFor(p, bot);
        long now = p.level().getGameTime();
        if (Scenario.record(p).extra.getCompound("TaskCooldown").getLong(cooldownKey(bot)) > now) {
            p.displayClientMessage(Component.translatable("message.modeminecraft.task.cooldown"), true);
            return;                                                          // pas de nouvelle demande avant la fin du délai
        }
        if (bot.getUUID().equals(OFFERED.get(p.getUUID())) && now - OFFER_TIME.getOrDefault(p.getUUID(), 0L) < 200) {
            if (Missions.active(p).size() >= Missions.MAX_ACTIVE) {
                p.displayClientMessage(Component.translatable("message.modeminecraft.mission.unavailable.full").withStyle(ChatFormatting.RED), true);
                return;
            }
            CompoundTag e = new CompoundTag();
            e.putString("Id", "task");
            e.putUUID("Giver", bot.getUUID());
            e.putString("Kind", d.kind());
            e.putString("Item", d.item());
            e.putInt("Goal", d.count());
            e.putInt("Rep", d.rep());
            e.putString("GiverName", bot.getName().getString());
            e.putBoolean("Pinned", true);
            e.putInt("TX", bot.getBlockX());
            e.putInt("TY", bot.getBlockY());
            e.putInt("TZ", bot.getBlockZ());
            e.putBoolean("HasTarget", true);
            Missions.active(p).add(e);
            OFFERED.remove(p.getUUID());
            p.displayClientMessage(Component.translatable("message.modeminecraft.task.accepted").withStyle(ChatFormatting.GREEN), true);
            ScenarioData.get(p.serverLevel()).setDirty();
            MissionNet.sync(p);
            return;
        }
        OFFERED.put(p.getUUID(), bot.getUUID());
        OFFER_TIME.put(p.getUUID(), now);
        Component ask = d.kind().equals("deliver")
                ? Component.translatable("message.modeminecraft.task.offer_deliver", bot.getName(), d.count(), item(d).getDescription(), d.rep())
                : Component.translatable("message.modeminecraft.task.offer_patrol", bot.getName(), d.count(), d.rep());
        p.sendSystemMessage(ask.copy().withStyle(ChatFormatting.AQUA));
        bot.getLookControl().setLookAt(p);
    }

    private static String cooldownKey(HumanBotEntity bot) {
        return QuestGivers.isOfficer(bot) ? "officer" : bot.getUUID().toString();
    }

    private static void finish(ServerPlayer p, CompoundTag e, HumanBotEntity bot) {
        Missions.active(p).remove(e);
        CompoundTag cd = Scenario.record(p).extra.getCompound("TaskCooldown");
        // l'officier des tâches a vite une nouvelle demande ; un soldat, seulement une demi-journée plus tard
        cd.putLong(cooldownKey(bot), p.level().getGameTime() + (QuestGivers.isOfficer(bot) ? 1200 : 12000));
        Scenario.record(p).extra.put("TaskCooldown", cd);
        Scenario.record(p).extra.putInt("TaskIndex", Scenario.record(p).extra.getInt("TaskIndex") + 1);
        p.sendSystemMessage(Component.translatable("message.modeminecraft.task.done", bot.getName()).withStyle(ChatFormatting.GREEN));
        Reputation.add(p, e.getInt("Rep"), "rep.modeminecraft.task");
        Story.advance(p);
        MissionNet.sync(p);
    }

    /** Progression des livraisons (objets dans l'inventaire). */
    static void tick(ServerPlayer p, CompoundTag e) {
        if (e.getString("Kind").equals("deliver")) {
            Item it = BuiltInRegistries.ITEM.get(ResourceLocation.parse(e.getString("Item")));
            restock(p, e, it);
            e.putInt("Progress", Math.min(e.getInt("Goal"), Missions.count(p, it)));
        }
    }

    /** Livraison de vivres : la cantine de la base est réapprovisionnée une fois par tâche (dès qu'elle est chargée). */
    private static void restock(ServerPlayer p, CompoundTag e, Item wanted) {
        if (e.getBoolean("Stocked") || !MessStock.isFood(wanted)) {
            return;
        }
        Side side = Scenario.side(p);
        CityPlanner.City c = Quarters.base(p);
        if (side != null && c != null && MessStock.restock(p.serverLevel(), c, side)) {
            e.putBoolean("Stocked", true);
            p.sendSystemMessage(Component.translatable("message.modeminecraft.task.mess_hint").withStyle(ChatFormatting.GRAY));
            ScenarioData.get(p.serverLevel()).setDirty();
        }
    }

    static void onKill(ServerPlayer p, LivingEntity dead) {
        CityPlanner.City c = Quarters.base(p);
        if (c == null || Math.hypot(dead.getX() - c.middleX(), dead.getZ() - c.middleZ()) > c.rad() * 16 + 150) {
            return;
        }
        for (var t : Missions.active(p)) {
            CompoundTag e = (CompoundTag) t;
            if (e.getString("Id").equals("task") && e.getString("Kind").equals("patrol") && e.getInt("Progress") < e.getInt("Goal")) {
                e.putInt("Progress", e.getInt("Progress") + 1);
                if (e.getInt("Progress") >= e.getInt("Goal")) {
                    p.displayClientMessage(Component.translatable("message.modeminecraft.task.patrol_done").withStyle(ChatFormatting.GREEN), true);
                }
                MissionNet.sync(p);
                return;
            }
        }
    }
}
