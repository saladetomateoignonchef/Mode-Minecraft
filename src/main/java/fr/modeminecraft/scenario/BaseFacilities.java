package fr.modeminecraft.scenario;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.entity.train.MesaTrainCarEntity;
import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Installations des bases, commandées par un pupitre : hangar de réparation, dépôt de carburant (stock alimenté par le carburant
 * volé, sabotable chez l'ennemi), gare militaire (convoi de ravitaillement) et station radar (rapport des appareils en vol).
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class BaseFacilities {
    /** Pupitre de chaque installation, dans le repère de son bâtiment. */
    public static final int[] HANGAR_CONSOLE = {3, 0, 4}, DEPOT_PUMP = {4, 0, 8}, STATION_CHIEF = {56, 0, 9}, RADAR_CONSOLE = {7, 0, 8};
    /** Voie de la gare : abscisse du nez de la locomotive à l'arrivée et à l'arrêt, et ligne du rail (repère de la gare). */
    public static final int TRAIN_FROM = 34, TRAIN_STOP = 60, TRAIN_Z = 4;

    /** Une unité de stock = un quart de réservoir (le contenu d'un jerrican). */
    private static final float UNIT = 0.25f;
    private static final int CAPACITY = 80, START_STOCK = 4, CONVOY_STOCK = 4;
    private static final int REPAIR_DELAY = 6000, DAY = 24000, FUSE = 160;

    private record Charge(long at, BlockPos pos, ServerLevel level) {}

    private static final Map<BlockPos, Charge> CHARGES = new HashMap<>();

    private BaseFacilities() {}

    // ------------------------------------------------------------------ pupitres
    @SubscribeEvent
    public static void onUseLectern(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer p) || event.getHand() != InteractionHand.MAIN_HAND
                || !(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || !level.getBlockState(event.getPos()).is(Blocks.LECTERN)) {
            return;
        }
        Side side = Scenario.side(p);
        if (side == null) {
            return;
        }
        BlockPos pos = event.getPos();
        CityPlanner.City c = CityPlanner.cityAtCached(CityPlanner.Env.of(level), pos.getX(), pos.getZ(), 32);
        if (c == null || !c.variant().equals("base") && !c.variant().equals("soviet")) {
            return;
        }
        Side owner = c.variant().equals("base") ? Side.US : Side.SOVIET;
        ScenarioSites.Site site = null;
        for (var e : Map.of(ScenarioSites.Site.REPAIR_HANGAR, HANGAR_CONSOLE, ScenarioSites.Site.FUEL_DEPOT, DEPOT_PUMP,
                ScenarioSites.Site.MILITARY_STATION, STATION_CHIEF, ScenarioSites.Site.RADAR_STATION, RADAR_CONSOLE).entrySet()) {
            if (pos.equals(ScenarioSites.at(c, owner, e.getKey(), e.getValue()))) {
                site = e.getKey();
            }
        }
        if (site == null) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (owner != side) {
            if (site == ScenarioSites.Site.FUEL_DEPOT) {
                sabotage(p, level, pos, owner);
            } else {
                say(p, "message.modeminecraft.facility.locked", ChatFormatting.RED);
            }
            return;
        }
        switch (site) {
            case REPAIR_HANGAR -> repair(p, level, c, owner);
            case FUEL_DEPOT -> fuel(p, level, c, owner);
            case MILITARY_STATION -> convoy(p, level, c, owner);
            default -> radar(p, level, pos);
        }
    }

    private static void say(ServerPlayer p, String key, ChatFormatting color, Object... args) {
        p.sendSystemMessage(Component.translatable(key, args).withStyle(color));
    }

    /** Boîte couvrant le bâtiment et ses abords. */
    private static AABB area(CityPlanner.City c, Side side, ScenarioSites.Site site, int margin) {
        BlockPos a = ScenarioSites.at(c, side, site, new int[]{0, 0, 0});
        return new AABB(a.getX() - margin, a.getY() - 2, a.getZ() - margin,
                a.getX() + site.w * 16 + margin, a.getY() + 12, a.getZ() + site.h * 16 + margin);
    }

    // ------------------------------------------------------------------ hangar de réparation
    private static void repair(ServerPlayer p, ServerLevel level, CityPlanner.City c, Side side) {
        CompoundTag x = Scenario.record(p).extra;
        long now = level.getGameTime(), ready = x.getLong("RepairReady");
        if (ready > now) {
            say(p, "message.modeminecraft.hangar.wait", ChatFormatting.YELLOW, (ready - now) / 20);
            return;
        }
        int n = 0;
        for (MilVehicleEntity v : level.getEntitiesOfClass(MilVehicleEntity.class, area(c, side, ScenarioSites.Site.REPAIR_HANGAR, 4))) {
            if (v.serviceRepair()) {
                n++;
            }
        }
        if (n == 0) {
            say(p, "message.modeminecraft.hangar.nothing", ChatFormatting.GRAY);
            return;
        }
        x.putLong("RepairReady", now + REPAIR_DELAY);
        ScenarioData.get(level).setDirty();
        level.playSound(null, p.blockPosition(), SoundEvents.ANVIL_USE, SoundSource.BLOCKS, 1f, 0.8f);
        say(p, "message.modeminecraft.hangar.done", ChatFormatting.GREEN, n);
    }

    // ------------------------------------------------------------------ dépôt de carburant
    private static int stock(ServerLevel level, Side side) {
        CompoundTag g = ScenarioData.get(level).global;
        String key = "Depot_" + side.id;
        return g.contains(key) ? g.getInt(key) : START_STOCK;
    }

    private static void setStock(ServerLevel level, Side side, int units) {
        ScenarioData d = ScenarioData.get(level);
        d.global.putInt("Depot_" + side.id, Math.max(0, Math.min(CAPACITY, units)));
        d.setDirty();
    }

    private static void fuel(ServerPlayer p, ServerLevel level, CityPlanner.City c, Side side) {
        ItemStack held = p.getMainHandItem();
        boolean barrel = held.is(ModItems.OIL_BARREL.get());
        if (barrel || held.is(ModItems.JERRYCAN.get())) {                 // on dépose ce que l'on tient dans le stock
            int each = barrel ? 2 : 1, room = CAPACITY - stock(level, side);
            int n = Math.min(held.getCount(), room / each);
            if (n <= 0) {
                say(p, "message.modeminecraft.depot.full", ChatFormatting.YELLOW, CAPACITY);
                return;
            }
            held.shrink(n);
            setStock(level, side, stock(level, side) + n * each);
            level.playSound(null, p.blockPosition(), SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1f, 0.7f);
            say(p, "message.modeminecraft.depot.stored", ChatFormatting.GREEN, stock(level, side), CAPACITY);
            return;
        }
        List<MilVehicleEntity> thirsty = level.getEntitiesOfClass(MilVehicleEntity.class,
                area(c, side, ScenarioSites.Site.FUEL_DEPOT, 8), v -> v.isAlive() && v.fuel() < 0.99f && !v.type().civil());
        int units = stock(level, side), filled = 0;
        for (MilVehicleEntity v : thirsty) {
            int need = (int) Math.ceil((1 - v.fuel()) / UNIT), give = Math.min(need, units);
            if (give <= 0) {
                break;
            }
            v.setFuel(v.fuel() + give * UNIT);
            units -= give;
            filled++;
        }
        setStock(level, side, units);
        if (filled > 0) {
            level.playSound(null, p.blockPosition(), SoundEvents.BUCKET_FILL, SoundSource.BLOCKS, 1f, 0.6f);
            say(p, "message.modeminecraft.depot.filled", ChatFormatting.GREEN, filled, units);
        } else {
            say(p, "message.modeminecraft.depot.status", ChatFormatting.AQUA, units, CAPACITY);
        }
    }

    private static void sabotage(ServerPlayer p, ServerLevel level, BlockPos pos, Side owner) {
        CompoundTag x = Scenario.record(p).extra;
        long now = level.getGameTime();
        if (x.getLong("SabotageReady") > now || CHARGES.containsKey(pos)) {
            say(p, "message.modeminecraft.depot.sabotaged", ChatFormatting.YELLOW);
            return;
        }
        x.putLong("SabotageReady", now + DAY);
        CHARGES.put(pos.immutable(), new Charge(now + FUSE, pos.immutable(), level));
        setStock(level, owner, 0);
        level.playSound(null, pos, SoundEvents.TNT_PRIMED, SoundSource.BLOCKS, 2f, 0.8f);
        say(p, "message.modeminecraft.depot.charge", ChatFormatting.GOLD, FUSE / 20);
        EnemyNuke.setback(p, 6);
        Reputation.add(p, 60, "rep.modeminecraft.sabotage");
        ScenarioData.get(level).setDirty();
    }

    @SubscribeEvent
    public static void onTick(ServerTickEvent.Post event) {
        CHARGES.values().removeIf(ch -> {
            if (ch.level().getGameTime() < ch.at()) {
                return false;
            }
            Vec3 v = Vec3.atCenterOf(ch.pos());
            for (int i = 0; i < 4; i++) {
                double ox = v.x + (i - 1.5) * 6, oz = v.z + (i % 2) * 4;
                // souffle et dégâts sur les êtres vivants, sans détruire la base
                ch.level().explode(null, ox, v.y + 1, oz, 4f, Level.ExplosionInteraction.NONE);
                ch.level().sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, ox, v.y + 2, oz, 40, 1.5, 1.5, 1.5, 0.02);
                ch.level().sendParticles(ParticleTypes.FLAME, ox, v.y + 1, oz, 60, 2, 1, 2, 0.05);
            }
            return true;
        });
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        CHARGES.clear();
    }

    // ------------------------------------------------------------------ gare militaire
    private static void convoy(ServerPlayer p, ServerLevel level, CityPlanner.City c, Side side) {
        ScenarioData d = ScenarioData.get(level);
        long now = level.getGameTime(), ready = d.global.getLong("Convoy_" + side.id);
        if (!level.getEntitiesOfClass(MesaTrainCarEntity.class, area(c, side, ScenarioSites.Site.MILITARY_STATION, 24)).isEmpty()) {
            say(p, "message.modeminecraft.station.busy", ChatFormatting.YELLOW);
            return;
        }
        if (ready > now) {
            say(p, "message.modeminecraft.station.wait", ChatFormatting.YELLOW, (ready - now) / 1200 + 1);
            return;
        }
        d.global.putLong("Convoy_" + side.id, now + DAY);
        d.setDirty();
        BlockPos a = ScenarioSites.at(c, side, ScenarioSites.Site.MILITARY_STATION, new int[]{0, 0, 0});
        MesaTrainCarEntity.spawnSupply(level, a.getX() + TRAIN_FROM, a.getY(), a.getZ() + TRAIN_Z + 0.5, a.getX() + TRAIN_STOP, p.getUUID());
        say(p, "message.modeminecraft.station.called", ChatFormatting.GREEN);
    }

    /** Le convoi est à quai : la cargaison est remise à celui qui l'a appelé et le dépôt de carburant est réapprovisionné. */
    public static void delivered(ServerLevel level, java.util.UUID caller, Vec3 at) {
        ServerPlayer p = caller == null ? null : level.getServer().getPlayerList().getPlayer(caller);
        Side side = p == null ? null : Scenario.side(p);
        List<ItemStack> cargo = new ArrayList<>(List.of(new ItemStack(ModItems.JERRYCAN.get(), 2), new ItemStack(ModItems.STEEL_PLATE.get(), 4),
                new ItemStack(side == Side.SOVIET ? ModItems.AMMO_762.get() : ModItems.AMMO_556.get(), 64),
                new ItemStack(ModItems.MILITARY_RATION.get(), 4)));
        if (side == null || p.serverLevel() != level || p.distanceToSqr(at) > 128 * 128) {
            for (ItemStack s : cargo) {                                      // personne à quai : la cargaison reste sur place
                level.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(level, at.x, at.y + 1, at.z + 4, s));
            }
            return;
        }
        Missions.give(p, cargo.toArray(ItemStack[]::new));
        setStock(level, side, stock(level, side) + CONVOY_STOCK);
        say(p, "message.modeminecraft.station.delivered", ChatFormatting.GREEN, CONVOY_STOCK);
    }

    // ------------------------------------------------------------------ station radar
    private static void radar(ServerPlayer p, ServerLevel level, BlockPos pos) {
        Side side = Scenario.side(p);
        List<MilVehicleEntity> air = new ArrayList<>();
        for (Entity e : level.getAllEntities()) {
            if (e instanceof MilVehicleEntity v && v.isAlive() && (v.type().heli() || v.type().plane()) && !v.onGround()
                    && v.distanceToSqr(Vec3.atCenterOf(pos)) < 1000 * 1000) {
                air.add(v);
            }
        }
        air.sort(Comparator.comparingDouble(v -> v.distanceToSqr(Vec3.atCenterOf(pos))));
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 1f, 1.6f);
        say(p, "message.modeminecraft.radar.title", ChatFormatting.AQUA);
        if (air.isEmpty()) {
            say(p, "message.modeminecraft.radar.clear", ChatFormatting.GRAY);
        }
        String[] dirs = {"S", "SO", "O", "NO", "N", "NE", "E", "SE"};
        for (MilVehicleEntity v : air.subList(0, Math.min(6, air.size()))) {
            MilType t = v.type();
            boolean friend = side != null && side.vehicles == t.side;
            double dx = v.getX() - pos.getX(), dz = v.getZ() - pos.getZ();
            String dir = dirs[Math.floorMod(Math.round((float) (Math.toDegrees(Math.atan2(-dx, dz)) / 45)), 8)];
            p.sendSystemMessage(Component.translatable(friend ? "message.modeminecraft.radar.friend" : "message.modeminecraft.radar.foe",
                    v.getDisplayName(), (int) Math.hypot(dx, dz), dir, (int) (v.getY() - pos.getY()))
                    .withStyle(friend ? ChatFormatting.GREEN : ChatFormatting.RED));
        }
    }
}
