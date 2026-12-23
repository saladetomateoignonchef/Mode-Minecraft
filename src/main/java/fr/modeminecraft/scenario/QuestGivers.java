package fr.modeminecraft.scenario;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.HumanBotEntity;
import fr.modeminecraft.registry.ModEntities;
import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Donneurs de quêtes de la base du joueur : les officiers recruteurs (missions, au Centre de commandement) et l'officier des
 * tâches (petites tâches). Ils restent à leur poste, sont invulnérables et sont remplacés s'ils ont disparu. Le serveur
 * calcule aussi, pour chaque joueur, les marqueurs « ! » (quête disponible) et « ? » (quête à rendre) et vers qui le guider.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class QuestGivers {
    public static final String OFFICER = "mm_quest_officer";

    /** Postes dans le Centre de commandement (repère du bâtiment) : les trois guichets, puis l'officier des tâches. */
    private static final int[][] RECRUITER_POSTS = {{15, 0, 5}, {7, 0, 5}, {23, 0, 5}};
    private static final int[] OFFICER_POST = {12, 0, 20};
    /** Bureaux du quartier général des missions (mondes où il est construit). */
    private static final int[] HQ_OFFICER = {12, 0, 7}, HQ_RECRUITER = {19, 0, 7}, HQ_MARK = {15, -1, 12};
    private static final Map<Long, Boolean> HQ = new HashMap<>();

    private static final Map<UUID, CompoundTag> SENT = new HashMap<>();
    private static final Map<String, Integer> MISSING = new HashMap<>();

    private QuestGivers() {}

    public static boolean isOfficer(HumanBotEntity b) {
        return b.getPersistentData().getBoolean(OFFICER);
    }

    /** PNJ à poste fixe : personnel des bases (recruteur, armurier, cuisinier, infirmier) et officier des tâches. */
    public static boolean fixed(HumanBotEntity b) {
        return b.role().staff() || isOfficer(b);
    }

    /** Donneurs de quêtes : invulnérables, pour que la quête ne soit jamais perdue. */
    public static boolean questGiver(HumanBotEntity b) {
        return b.role() == BotRole.RECRUITER || isOfficer(b);
    }

    private static BlockPos post(CityPlanner.City c, Side side, int[] local) {
        return ScenarioSites.at(c, side, ScenarioSites.Site.RECRUITMENT, local);
    }

    private static BlockPos hqPost(CityPlanner.City c, Side side, int[] local) {
        return ScenarioSites.at(c, side, ScenarioSites.Site.MISSION_HQ, local);
    }

    /** Le quartier général existe-t-il dans ce monde (les bases déjà explorées avant la mise à jour n'en ont pas) ? */
    private static boolean hasHq(ServerLevel level, CityPlanner.City c, Side side) {
        // lu une fois par base (le chunk est chargé au besoin) : le repère ne change plus ensuite
        return HQ.computeIfAbsent(c.center().toLong(),
                k -> level.getBlockState(hqPost(c, side, HQ_MARK)).is(net.minecraft.world.level.block.Blocks.LODESTONE));
    }

    @SubscribeEvent
    public static void onServerStopped(net.neoforged.neoforge.event.server.ServerStoppedEvent event) {
        HQ.clear();                                                   // un autre monde peut avoir une base au même endroit
        SENT.clear();
        MISSING.clear();
    }

    private static BlockPos officerPost(ServerLevel level, CityPlanner.City c, Side side) {
        return hasHq(level, c, side) ? hqPost(c, side, HQ_OFFICER) : post(c, side, OFFICER_POST);
    }

    private static BlockPos recruiterPost(ServerLevel level, CityPlanner.City c, Side side) {
        return hasHq(level, c, side) ? hqPost(c, side, HQ_RECRUITER) : post(c, side, RECRUITER_POSTS[0]);
    }

    /** Chaque engagé reçoit une fois le livre de quêtes. */
    private static void giveBook(ServerPlayer p) {
        CompoundTag x = Scenario.record(p).extra;
        if (!x.getBoolean("Book")) {
            x.putBoolean("Book", true);
            Missions.give(p, new net.minecraft.world.item.ItemStack(fr.modeminecraft.registry.ModItems.QUEST_BOOK.get()));
            p.sendSystemMessage(Component.translatable("message.modeminecraft.quest_book.received").withStyle(net.minecraft.ChatFormatting.GOLD));
            Story.brief(p);
            ScenarioData.get(p.serverLevel()).setDirty();
        }
    }

    // ------------------------------------------------------------------ surveillance des postes et suivi des quêtes
    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        ServerLevel level = event.getServer().overworld();
        long time = level.getGameTime();
        if (time % 20 != 11 || !level.getGameRules().getBoolean(Scenario.RULE)) {
            return;
        }
        for (ServerPlayer p : event.getServer().getPlayerList().getPlayers()) {
            Side side = Scenario.side(p);
            CityPlanner.City c = side == null ? null : Quarters.base(p);
            if (c == null || p.serverLevel() != level) {
                continue;
            }
            giveBook(p);
            if (time % 100 == 11) {
                ensurePosts(level, c, side);
            }
            // un marqueur a changé (tâche remplie, délai écoulé, PNJ réapparu) : on renvoie l'état au client
            if (!state(p).equals(SENT.get(p.getUUID()))) {
                MissionNet.sync(p);
            }
        }
    }

    private static AABB baseBox(CityPlanner.City c) {
        return new AABB(c.minX() - 16, c.baseY() - 30, c.minZ() - 16, c.maxX() + 17, c.baseY() + 60, c.maxZ() + 17);
    }

    private static void ensurePosts(ServerLevel level, CityPlanner.City c, Side side) {
        for (int i = 0; i < RECRUITER_POSTS.length; i++) {
            ensure(level, c, side, "recruiter" + i, post(c, side, RECRUITER_POSTS[i]), false);
        }
        ensure(level, c, side, "officer", officerPost(level, c, side), true);
        if (hasHq(level, c, side)) {
            ensure(level, c, side, "recruiter_hq", hqPost(c, side, HQ_RECRUITER), false);
        }
    }

    private static void ensure(ServerLevel level, CityPlanner.City c, Side side, String name, BlockPos post, boolean officer) {
        // on n'agit que si le poste est chargé avec ses entités : sinon on croirait le PNJ disparu et on le dupliquerait
        if (!level.isPositionEntityTicking(post) || !level.areEntitiesLoaded(ChunkPos.asLong(post))) {
            return;
        }
        Predicate<HumanBotEntity> matches = officer
                ? b -> b.isAlive() && isOfficer(b) && b.faction() == side.ally
                : b -> b.isAlive() && b.role() == BotRole.RECRUITER && b.faction() == side.ally && b.home != null && b.home.distSqr(post) <= 9;
        List<HumanBotEntity> found = level.getEntitiesOfClass(HumanBotEntity.class, baseBox(c), matches);
        String key = c.center().toLong() + "/" + name;
        if (found.isEmpty()) {
            if (MISSING.merge(key, 1, Integer::sum) >= 2) {                  // deux contrôles de suite (5 s) avant de remplacer
                spawn(level, side, post, officer);
                MISSING.remove(key);
            }
            return;
        }
        MISSING.remove(key);
        HumanBotEntity keep = found.get(0);
        for (HumanBotEntity b : found) {
            if (b.blockPosition().distSqr(post) < keep.blockPosition().distSqr(post)) {
                keep = b;
            }
        }
        for (HumanBotEntity b : found) {
            if (b != keep) {
                b.discard();                                                  // doublon (ancien PNJ revenu d'un chunk lointain)
            }
        }
        keep.home = post;
        keep.homeRadius = 0;
    }

    private static void spawn(ServerLevel level, Side side, BlockPos post, boolean officer) {
        HumanBotEntity b = ModEntities.HUMAN_BOT.get().create(level);
        if (b == null) {
            return;
        }
        b.moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0, 0);
        b.setup(side.ally, officer ? BotRole.OFFICER : BotRole.RECRUITER, level.getRandom());
        b.home = post;
        b.homeRadius = 0;
        b.setPersistenceRequired();
        b.finalizeSpawn(level, level.getCurrentDifficultyAt(post), MobSpawnType.EVENT, null);
        if (officer) {
            b.getPersistentData().putBoolean(OFFICER, true);
            b.setCustomName(Component.translatable("entity.modeminecraft.quest_officer"));
            b.setCustomNameVisible(true);
        }
        level.addFreshEntity(b);
    }

    // ------------------------------------------------------------------ état envoyé au client
    /** « ! » (disponible), « ? » (à rendre) ou rien, pour le recruteur. */
    private static String recruiterMark(ServerPlayer p) {
        if (Missions.readyToReport(p)) {
            return "?";
        }
        for (Missions.Mission m : Missions.Mission.values()) {
            if (Missions.availability(p, m).isEmpty()) {
                return "!";
            }
        }
        return "";
    }

    private static String officerMark(ServerPlayer p) {
        CompoundTag task = Missions.entry(p, "task");
        if (task != null) {
            return Tasks.complete(p, task) ? "?" : "";
        }
        long cd = Scenario.record(p).extra.getCompound("TaskCooldown").getLong("officer");
        return cd <= p.level().getGameTime() && Missions.active(p).size() < Missions.MAX_ACTIVE ? "!" : "";
    }

    /** Marqueurs des donneurs de quêtes et destination du guidage pour ce joueur. */
    static CompoundTag state(ServerPlayer p) {
        CompoundTag out = new CompoundTag();
        Side side = Scenario.side(p);
        CityPlanner.City c = side == null ? null : Quarters.base(p);
        if (c == null) {
            return out;
        }
        ServerLevel level = p.server.overworld();
        String r = recruiterMark(p), t = officerMark(p);
        BlockPos rPost = recruiterPost(level, c, side), tPost = officerPost(level, c, side);
        ListTag npcs = new ListTag();
        for (HumanBotEntity b : level.getEntitiesOfClass(HumanBotEntity.class, baseBox(c), x -> x.isAlive() && x.faction() == side.ally && questGiver(x))) {
            String mark = isOfficer(b) ? t : r;
            if (!mark.isEmpty()) {
                CompoundTag n = new CompoundTag();
                n.putUUID("Id", b.getUUID());
                n.putString("Mark", mark);
                npcs.add(n);
            }
        }
        out.put("Npcs", npcs);
        // guidage : d'abord une quête à rendre ; sinon une quête disponible quand le joueur n'a rien en cours
        boolean idle = Missions.active(p).isEmpty();
        boolean first = Story.current(p) == 1;                       // premier chapitre : commencer par une tâche
        boolean officer = t.equals("?") || idle && t.equals("!") && (r.isEmpty() || first && !r.equals("?"));
        boolean recruiter = !officer && (r.equals("?") || idle && r.equals("!"));
        if (officer || recruiter) {
            out.put("Pos", NbtUtils.writeBlockPos(officer ? tPost : rPost));
            // hors de la base, la flèche ne reste que pour une quête à rendre
            out.putIntArray("Base", new int[]{c.minX() - 16, c.minZ() - 16, c.maxX() + 16, c.maxZ() + 16});
            out.putString("Mark", officer ? t : r);
            out.putString("Who", officer ? "officer" : "recruiter");
        }
        return out;
    }

    static void sent(ServerPlayer p, CompoundTag state) {
        SENT.put(p.getUUID(), state);
    }
}
