package fr.modeminecraft.space.rocket;

import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.space.EvaSuitItem;
import fr.modeminecraft.world.moon.MoonPhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Fusée lunaire réutilisable (38 blocs, deux propulseurs, quatre pieds) : elle décolle d'un seul bloc, passe de la Terre
 * à la Lune, se pose à la verticale et redécolle. Deux sièges et une soute de 54 cases qui la suivent partout.
 */
public class LunarRocketEntity extends Entity {
    public static final int IDLE = 0, COUNTDOWN = 1, ASCENT = 2, TRANSIT = 3, DESCENT = 4;
    public static final int TRANSIT_TICKS = 260;
    /** Hauteur des sièges au-dessus de la base. */
    public static final double SEAT_HEIGHT = 32.0;

    private static final EntityDataAccessor<Integer> BUILD = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> TIMER = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FUEL = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> LEGS = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> GROUND = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> TO_MOON = SynchedEntityData.defineId(LunarRocketEntity.class, EntityDataSerializers.BOOLEAN);

    private final SimpleContainer cargo = new SimpleContainer(54);
    private BlockPos homePad;
    private BlockPos moonSpot;
    private double startY, vy;
    private boolean legsOut;
    private boolean transferring;
    private final List<UUID> pendingRiders = new ArrayList<>();
    private int pendingTicks;
    // interpolation côté client
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    /** Pieds, côté client, pour une animation fluide. */
    public float legsClient, legsClientO;

    public LunarRocketEntity(EntityType<?> type, Level level) {
        super(type, level);
        blocksBuilding = true;
        parts = new RocketPart[RocketPart.COUNT];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new RocketPart(this, i);
        }
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);       // les tronçons suivent l'identifiant de la fusée
    }

    private final RocketPart[] parts;

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) {
                parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public net.neoforged.neoforge.entity.PartEntity<?>[] getParts() {
        return parts;
    }

    private void placeParts() {
        if (parts != null) {
            for (RocketPart part : parts) {
                part.setPos(getX(), getY() + part.index * RocketPart.HEIGHT, getZ());
            }
        }
    }

    @Override
    public void setPos(double x, double y, double z) {
        super.setPos(x, y, z);
        placeParts();
    }

    public boolean soviet() {
        return getType() == RocketRegistry.ROCKET_URSS.get();
    }

    public int build() {
        return entityData.get(BUILD);
    }

    public void setBuild(int stage) {
        entityData.set(BUILD, stage);
        if (stage >= 5) {
            setFuel(100);
        }
    }

    public int state() {
        return entityData.get(STATE);
    }

    public int timer() {
        return entityData.get(TIMER);
    }

    public int fuel() {
        return entityData.get(FUEL);
    }

    public void setFuel(int fuel) {
        entityData.set(FUEL, Mth.clamp(fuel, 0, 100));
    }

    public float legs() {
        return entityData.get(LEGS);
    }

    /** Altitude du sol visé (descente). */
    public float ground() {
        return entityData.get(GROUND);
    }

    public boolean toMoon() {
        return entityData.get(TO_MOON);
    }

    public boolean onMoon() {
        return level().dimension() == MoonPhysics.MOON;
    }

    public void setHomePad(BlockPos pos) {
        homePad = pos;
    }

    public SimpleContainer cargo() {
        return cargo;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(BUILD, 5).define(STATE, IDLE).define(TIMER, 0).define(FUEL, 100).define(LEGS, 0f).define(GROUND, 0f)
                .define(TO_MOON, true);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(BUILD, tag.contains("Build") ? tag.getInt("Build") : 5);
        entityData.set(STATE, tag.getInt("State"));
        entityData.set(TIMER, tag.getInt("Timer"));
        setFuel(tag.contains("Fuel") ? tag.getInt("Fuel") : 100);
        entityData.set(LEGS, tag.getFloat("Legs"));
        entityData.set(GROUND, tag.getFloat("Ground"));
        entityData.set(TO_MOON, tag.getBoolean("ToMoon"));
        startY = tag.getDouble("StartY");
        vy = tag.getDouble("Vy");
        legsOut = tag.getBoolean("LegsOut");
        homePad = NbtUtils.readBlockPos(tag, "Home").orElse(null);
        moonSpot = NbtUtils.readBlockPos(tag, "Moon").orElse(null);
        NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        for (int i = 0; i < 54; i++) {
            cargo.setItem(i, items.get(i));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Build", build());
        tag.putInt("State", state());
        tag.putInt("Timer", timer());
        tag.putInt("Fuel", fuel());
        tag.putFloat("Legs", legs());
        tag.putFloat("Ground", ground());
        tag.putBoolean("ToMoon", toMoon());
        tag.putDouble("StartY", startY);
        tag.putDouble("Vy", vy);
        tag.putBoolean("LegsOut", legsOut);
        if (homePad != null) {
            tag.put("Home", NbtUtils.writeBlockPos(homePad));
        }
        if (moonSpot != null) {
            tag.put("Moon", NbtUtils.writeBlockPos(moonSpot));
        }
        NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
        for (int i = 0; i < 54; i++) {
            items.set(i, cargo.getItem(i));
        }
        ContainerHelper.saveAllItems(tag, items, registryAccess());
    }

    // ------------------------------------------------------------------ embarquement

    @Override
    public boolean isPickable() {
        return false;                                       // ce sont les tronçons que l'on vise
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (held.is(ModItems.ROCKET_FUEL_CELL.get()) && fuel() < 100) {
            setFuel(fuel() + 30);
            held.consume(1, player);
            player.displayClientMessage(Component.translatable("message.modeminecraft.rocket.refuel", fuel()), true);
            playSound(ModSounds.EVA_HISS.get(), 1f, 0.8f);
            return InteractionResult.CONSUME;
        }
        if (state() != IDLE || player.getVehicle() == this) {
            return InteractionResult.PASS;
        }
        double height = player.getY() - getY();
        boolean low = height < 8;
        if (player.isShiftKeyDown() || low && !onMoon()) {
            if (!low) {
                return InteractionResult.PASS;
            }
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> ChestMenu.sixRows(id, inv, cargo),
                    Component.translatable("container.modeminecraft.rocket_cargo")));
            return InteractionResult.CONSUME;
        }
        if (!onMoon() && height < 27 && !player.isCreative()) {
            player.displayClientMessage(Component.translatable("message.modeminecraft.rocket.use_tower"), true);
            return InteractionResult.CONSUME;
        }
        if (getPassengers().size() >= 2) {
            player.displayClientMessage(Component.translatable("message.modeminecraft.rocket.full"), true);
            return InteractionResult.CONSUME;
        }
        player.startRiding(this);
        return InteractionResult.CONSUME;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2 && passenger instanceof Player;
    }

    /** En vol, on ne quitte pas son siège. */
    public boolean locked() {
        return state() != IDLE && !transferring;
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction move) {
        int seat = getPassengers().indexOf(passenger);
        move.accept(passenger, getX() + (seat == 0 ? -0.7 : 0.7), getY() + SEAT_HEIGHT, getZ());
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (onMoon()) {
            return new Vec3(getX() - 4.2, getY() + 0.1, getZ());                  // au pied de la nacelle
        }
        BlockPos arm = BlockPos.containing(getX() - 3.5, getY() + 31, getZ());
        if (!level().getBlockState(arm.below()).isAir()) {
            return new Vec3(getX() - 3.5, getY() + 31.05, getZ());                // sur la passerelle d'équipage
        }
        return new Vec3(getX() - 7, getY() + 0.1, getZ());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide && source.getEntity() instanceof Player p && p.isCreative() && p.isShiftKeyDown()) {
            net.minecraft.world.Containers.dropContents(level(), blockPosition(), cargo);
            discard();
            return true;
        }
        return false;
    }

    // ------------------------------------------------------------------ vol

    /** Demande de tir depuis le tableau de bord. */
    public void ignite(ServerPlayer player) {
        if (state() != IDLE || player.getVehicle() != this) {
            return;
        }
        if (!player.isCreative()) {
            if (!onMoon() && build() < 5) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.rocket.not_ready"), true);
                return;
            }
            if (fuel() < 30) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.rocket.no_fuel", fuel()), true);
                return;
            }
            if (!EvaSuitItem.sealed(player)) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.rocket.no_suit"), true);
                return;
            }
        }
        entityData.set(STATE, COUNTDOWN);
        entityData.set(TIMER, onMoon() ? 100 : 200);
        entityData.set(TO_MOON, !onMoon());
        entityData.set(GROUND, (float) getY());
        if (onMoon()) {
            moonSpot = blockPosition();
        } else {
            homePad = blockPosition();
            sound(ModSounds.ROCKET_SIREN.get(), 1.0f);
            fr.modeminecraft.winter.Campaign.onCountdown((ServerLevel) level(), homePad);
        }
        sound(ModSounds.EVA_QUINDAR.get(), 1.0f);
    }

    private void sound(SoundEvent event, float volume) {
        level().playSound(null, getX(), getY() + 4, getZ(), event, SoundSource.BLOCKS, volume, 1.0f);
    }

    /** Message et bip radio aux passagers et à ceux qui regardent le tir. */
    private void radio(Component text) {
        if (level() instanceof ServerLevel server) {
            for (ServerPlayer p : server.players()) {
                if (p.distanceToSqr(this) < 160 * 160) {
                    p.displayClientMessage(text, true);
                }
            }
        }
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpSteps = steps + 1;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                setPos(getX() + (lerpX - getX()) / lerpSteps, getY() + (lerpY - getY()) / lerpSteps, getZ() + (lerpZ - getZ()) / lerpSteps);
                lerpSteps--;
            }
            legsClientO = legsClient;
            legsClient = Mth.approach(legsClient, legs(), 0.025f);
            if (firstTick) {
                legsClient = legsClientO = legs();
            }
            fr.modeminecraft.client.space.RocketClient.effects(this);
            return;
        }
        ServerLevel level = (ServerLevel) level();
        if (!pendingRiders.isEmpty() && ++pendingTicks > 8) {
            for (UUID id : pendingRiders) {
                Player p = level.getPlayerByUUID(id);
                if (p != null) {
                    p.startRiding(this, true);
                }
            }
            if (pendingTicks > 40 || getPassengers().size() >= pendingRiders.size()) {
                pendingRiders.clear();
            }
        }
        switch (state()) {
            case COUNTDOWN -> countdown(level);
            case ASCENT -> ascend(level);
            case TRANSIT -> {
                entityData.set(TIMER, timer() - 1);
                if (timer() <= 0) {
                    transfer(level);
                }
            }
            case DESCENT -> descend(level);
            default -> {
                if (!onMoon() && build() >= 3 && tickCount % 80 == 0) {
                    sound(ModSounds.ROCKET_CRYO_VENT.get(), 0.7f);
                }
            }
        }
    }

    private void countdown(ServerLevel level) {
        int t = timer() - 1;
        entityData.set(TIMER, t);
        if (t % 20 == 0 && t > 0) {
            radio(Component.translatable("message.modeminecraft.rocket.countdown", t / 20));
            sound(ModSounds.EVA_QUINDAR.get(), 0.7f);
        }
        if (!onMoon() && t == 100) {
            LaunchPads.retractCrewArm(level, blockPosition());
        }
        if (t == 60) {
            sound(ModSounds.ROCKET_ROAR.get(), 1.0f);
        }
        if (t <= 0) {
            if (!onMoon()) {
                sound(ModSounds.ROCKET_CLAMPS.get(), 1.0f);
                LaunchPads.retractFuelArms(level, blockPosition());
                fr.modeminecraft.winter.Campaign.onLiftoff(level, blockPosition());
            }
            radio(Component.translatable("message.modeminecraft.rocket.liftoff"));
            entityData.set(STATE, ASCENT);
            startY = getY();
            vy = 0.01;
        }
    }

    private void ascend(ServerLevel level) {
        vy = Math.min(1.7, vy * 1.018 + 0.005);
        setPos(getX(), getY() + vy, getZ());
        double climbed = getY() - startY;
        if (climbed > 15 && legs() > 0) {
            entityData.set(LEGS, 0f);                                           // les pieds se replient en vol
            legsOut = false;
        }
        if (climbed > 260) {
            entityData.set(STATE, TRANSIT);
            entityData.set(TIMER, TRANSIT_TICKS);
        }
    }

    /** Passage Terre ↔ Lune : la fusée (avec sa soute) et ses passagers réapparaissent en altitude au-dessus du but. */
    private void transfer(ServerLevel from) {
        boolean moon = toMoon();
        ServerLevel to = from.getServer().getLevel(moon ? MoonPhysics.MOON : Level.OVERWORLD);
        if (to == null) {
            entityData.set(STATE, DESCENT);
            entityData.set(GROUND, (float) startY);
            vy = 0;
            return;
        }
        BlockPos spot = moon ? (moonSpot != null ? moonSpot : new BlockPos(8, 0, 8))
                : (homePad != null ? homePad : from.getServer().overworld().getSharedSpawnPos());
        double x = spot.getX() + 0.5, z = spot.getZ() + 0.5;
        to.getChunk(spot.getX() >> 4, spot.getZ() >> 4);
        double ground = !moon && homePad != null ? homePad.getY() : footprintHeight(to, x, z);
        CompoundTag tag = new CompoundTag();
        saveWithoutId(tag);
        tag.remove("Passengers");
        tag.remove("UUID");
        List<ServerPlayer> riders = new ArrayList<>();
        for (Entity e : getPassengers()) {
            if (e instanceof ServerPlayer p) {
                riders.add(p);
            }
        }
        transferring = true;
        ejectPassengers();
        Entity created = getType().create(to);
        if (!(created instanceof LunarRocketEntity next)) {
            return;
        }
        next.load(tag);
        double altitude = 175;
        next.setPos(x, ground + altitude, z);
        next.entityData.set(STATE, DESCENT);
        next.entityData.set(GROUND, (float) ground);
        next.entityData.set(TIMER, 0);
        next.setFuel(fuel() - (moon ? 60 : 30));
        next.vy = 0;
        next.homePad = homePad;
        next.moonSpot = moonSpot;
        discard();
        for (ServerPlayer p : riders) {
            p.teleportTo(to, x, ground + altitude + SEAT_HEIGHT, z, p.getYRot(), p.getXRot());
            next.pendingRiders.add(p.getUUID());
        }
        to.addFreshEntity(next);
    }

    /** Point le plus haut sous les quatre pieds : la fusée se pose d'aplomb, sans s'enfoncer. */
    private static double footprintHeight(ServerLevel level, double x, double z) {
        int best = level.getMinBuildHeight() + 1;
        for (int dx = -5; dx <= 5; dx += 5) {
            for (int dz = -5; dz <= 5; dz += 5) {
                BlockPos p = BlockPos.containing(x + dx, 0, z + dz);
                level.getChunk(p.getX() >> 4, p.getZ() >> 4);
                best = Math.max(best, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, p.getX(), p.getZ()));
            }
        }
        return best;
    }

    private void descend(ServerLevel level) {
        double ground = ground();
        double alt = getY() - ground;
        double speed = Mth.clamp(alt * 0.022, 0.07, 1.25);
        if (alt <= 50 && !legsOut) {
            legsOut = true;
            entityData.set(LEGS, 1f);
            sound(ModSounds.ROCKET_LEGS.get(), 1.0f);
        }
        if (alt <= 70 && tickCount % 100 == 0) {
            sound(ModSounds.ROCKET_ROAR.get(), 0.7f);
        }
        double x = getX(), z = getZ();
        // le pilote ajuste le point d'alunissage (Lune seulement ; sur Terre, on revient sur la table)
        if (onMoon() && alt > 6 && getFirstPassenger() instanceof Player pilot && (pilot.xxa != 0 || pilot.zza != 0)) {
            float yaw = pilot.getYRot() * Mth.DEG_TO_RAD;
            x += (-Mth.sin(yaw) * pilot.zza + Mth.cos(yaw) * pilot.xxa) * 0.16;
            z += (Mth.cos(yaw) * pilot.zza + Mth.sin(yaw) * pilot.xxa) * 0.16;
            if (tickCount % 5 == 0) {
                entityData.set(GROUND, (float) footprintHeight(level, x, z));
            }
        }
        double y = Math.max(ground, getY() - speed);
        setPos(x, y, z);
        if (y - ground < 0.02) {
            entityData.set(STATE, IDLE);
            setPos(x, ground, z);
            sound(ModSounds.ROCKET_CLAMPS.get(), 0.7f);
            if (onMoon()) {
                moonSpot = blockPosition();
                radio(Component.translatable("message.modeminecraft.rocket.landed_moon"));
            } else {
                LaunchPads.restoreArms(level, blockPosition());
                radio(Component.translatable("message.modeminecraft.rocket.landed_earth"));
            }
        }
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(soviet() ? ModItems.LUNAR_ROCKET_URSS.get() : ModItems.LUNAR_ROCKET_US.get());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 320 * 320;
    }

    @Override
    public net.minecraft.world.phys.AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(14, 14, 14);
    }
}
