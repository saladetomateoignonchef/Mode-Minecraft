package fr.modeminecraft.entity.cargo;

import fr.modeminecraft.audio.Audio;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Chariot élévateur électrique 1:1 (3,4 m fourches comprises, 1,35 m de large, 2,2 m à l'arceau) : roues arrière
 * directrices, mât télescopique dont les fourches montent de 0,05 à 3,5 m et portent vraiment palettes et caisses.
 * La conduite est calculée chez le conducteur, les fourches et la charge par le serveur.
 */
public class ForkliftEntity extends Entity {
    public static final float FORK_MIN = 0.05f, FORK_MAX = 3.5f;

    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(ForkliftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STEER = SynchedEntityData.defineId(ForkliftEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> FORK = SynchedEntityData.defineId(ForkliftEntity.class, EntityDataSerializers.FLOAT);

    public float speed, steer, forkO, wheelRot, wheelRotO;
    private int liftInput, inputAge = 100, lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;
    private float damage;
    private Vec3 last;

    public ForkliftEntity(EntityType<? extends ForkliftEntity> type, Level level) {
        super(type, level);
        blocksBuilding = true;
    }

    public void setup(float yaw) {
        setYRot(yaw);
        yRotO = yaw;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(SPEED, 0f).define(STEER, 0f).define(FORK, FORK_MIN);
    }

    public float fork() {
        return entityData.get(FORK);
    }

    public float syncedSpeed() {
        return isControlledByLocalInstance() ? speed : entityData.get(SPEED);
    }

    public float steering() {
        return isControlledByLocalInstance() ? steer : entityData.get(STEER);
    }

    private Vec3 forward() {
        double r = Math.toRadians(getYRot());
        return new Vec3(-Math.sin(r), 0, Math.cos(r));
    }

    public Vec3 local(double right, double up, double ahead) {
        Vec3 f = forward();
        return new Vec3(getX() + f.x * ahead - f.z * right, getY() + up, getZ() + f.z * ahead + f.x * right);
    }

    public CargoEntity load() {
        for (Entity e : getPassengers()) {
            if (e instanceof CargoEntity c) {
                return c;
            }
        }
        return null;
    }

    public Player driver() {
        for (Entity e : getPassengers()) {
            if (e instanceof Player p) {
                return p;
            }
        }
        return null;
    }

    @Override
    public float maxUpStep() {
        return 0.6f;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return driver();
    }

    @Override
    public boolean isControlledByLocalInstance() {
        Player p = driver();
        return p != null ? p.isLocalPlayer() : !level().isClientSide;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return e instanceof Player ? driver() == null : e instanceof CargoEntity && load() == null;
    }

    @Override
    protected void positionRider(Entity e, Entity.MoveFunction move) {
        if (!hasPassenger(e)) {
            return;
        }
        if (e instanceof Player) {
            Vec3 p = local(0, 0.2, -0.45);
            move.accept(e, p.x, p.y, p.z);
        } else {
            Vec3 p = local(0, fork() + 0.06, 1.65);
            e.setYRot(getYRot());
            move.accept(e, p.x, p.y, p.z);
        }
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        if (passenger instanceof Player p) {
            float diff = Mth.wrapDegrees(p.getYRot() - getYRot()), clamped = Mth.clamp(diff, -110, 110);
            p.yRotO += clamped - diff;
            p.setYRot(p.getYRot() + clamped - diff);
            p.setYBodyRot(getYRot());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        Vec3 p = local(-1.4, 0.05, -0.4);
        return level().noBlockCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(p)) ? p : local(1.4, 0.05, -0.4);
    }

    @Override
    public void tick() {
        super.tick();
        forkO = fork();
        wheelRotO = wheelRot;
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            drive();
        } else if (!level().isClientSide) {
            Vec3 moved = last == null ? Vec3.ZERO : position().subtract(last);
            Vec3 f = forward();
            entityData.set(SPEED, (float) (moved.x * f.x + moved.z * f.z));
        } else if (lerpSteps > 0) {
            double k = 1.0 / lerpSteps;
            setPos(getX() + (lerpX - getX()) * k, getY() + (lerpY - getY()) * k, getZ() + (lerpZ - getZ()) * k);
            setYRot(getYRot() + (float) Mth.wrapDegrees(lerpYaw - getYRot()) * (float) k);
            lerpSteps--;
        }
        if (!isControlledByLocalInstance()) {
            speed = entityData.get(SPEED);
        }
        last = position();
        wheelRot += speed;
        if (!level().isClientSide) {
            serverTick();
        }
    }

    private void drive() {
        float forward = 0, side = 0;
        if (driver() != null) {
            Player p = driver();
            forward = Mth.clamp(p.zza * 1.1f, -1, 1);
            side = Mth.clamp(p.xxa * 1.1f, -1, 1);
        }
        float max = load() != null ? 0.16f : 0.24f;                             // ~17 km/h à vide, ~12 en charge
        if (forward > 0) {
            speed = speed < -0.01f ? speed + 0.04f : Math.min(max, speed + 0.008f);
        } else if (forward < 0) {
            speed = speed > 0.01f ? speed - 0.04f : Math.max(-0.14f, speed - 0.007f);
        } else {
            speed *= 0.85f;
            if (Math.abs(speed) < 0.004f) {
                speed = 0;
            }
        }
        steer = Mth.lerp(0.35f, steer, -side);
        // roues arrière directrices : on pivote autour de l'essieu avant, l'arrière balaie
        double wheelbase = 1.5;
        float yawRate = (float) Math.toDegrees(speed * Math.tan(Math.toRadians(42) * steer) / wheelbase);
        Vec3 front = local(0, 0, 0.6).add(forward().scale(speed));
        setYRot(getYRot() + yawRate);
        Vec3 to = front.subtract(forward().scale(0.6));
        double vy = onGround() ? -0.08 : Math.max(-1.2, getDeltaMovement().y - 0.08);
        double mx = to.x - getX(), mz = to.z - getZ();
        if (blocked(mx, mz)) {
            setYRot(getYRot() - yawRate);
            speed = 0;
            mx = mz = 0;
        }
        setDeltaMovement(mx, vy, mz);
        move(MoverType.SELF, getDeltaMovement());
        if (horizontalCollision) {
            speed *= 0.3f;
        }
        entityData.set(SPEED, speed);
        entityData.set(STEER, steer);
    }

    /** Les fourches ou la charge heurtent-elles un mur ? */
    private boolean blocked(double dx, double dz) {
        if (dx * dx + dz * dz < 1e-7 || speed < 0) {
            return false;
        }
        CargoEntity c = load();
        Vec3 tip = c != null ? local(0, fork() + 0.1, 1.65) : local(0, fork(), 2.0);
        AABB box = c != null ? c.kind() == CargoEntity.Kind.PALLET ? AABB.ofSize(tip.add(0, 0.55, 0), 1.0, 1.0, 1.0)
                : AABB.ofSize(tip.add(0, 0.5, 0), 0.8, 0.9, 0.8) : AABB.ofSize(tip.add(0, 0.12, 0), 0.6, 0.08, 0.6);
        return !level().noBlockCollision(this, box.move(dx, 0, dz)) && level().noBlockCollision(this, box);
    }

    // ------------------------------------------------------------------ fourches (serveur)
    public void command(int lift, boolean grab) {
        liftInput = Mth.clamp(lift, -1, 1);
        inputAge = 0;
        if (grab) {
            toggleLoad();
        }
    }

    private void serverTick() {
        if (++inputAge <= 3 && liftInput != 0 && driver() != null) {
            float next = Mth.clamp(fork() + liftInput * 0.055f, FORK_MIN, FORK_MAX);
            if (next != fork()) {
                entityData.set(FORK, next);
                if (tickCount % 9 == 0) {
                    level().playSound(null, getX(), getY() + 1, getZ(), Audio.event("forklift.hydraulic"), SoundSource.NEUTRAL, 0.9f, liftInput > 0 ? 1.1f : 0.85f);
                }
            }
        }
        float v = entityData.get(SPEED);
        if (driver() != null && v < -0.02f && tickCount % 14 == 0) {
            level().playSound(null, getX(), getY() + 1, getZ(), Audio.event("forklift.beep"), SoundSource.NEUTRAL, 1.4f, 1f);
        }
        if (driver() != null && tickCount % 16 == 0) {
            level().playSound(null, getX(), getY() + 0.6, getZ(), Audio.event("forklift.motor"), SoundSource.NEUTRAL,
                    0.35f + Math.abs(v) * 2, 0.8f + Math.abs(v) * 2.2f);
        }
        if (driver() instanceof ServerPlayer p && tickCount % 20 == 0) {
            p.displayClientMessage(Component.translatable("message.modeminecraft.forklift.status",
                    String.format(java.util.Locale.FRANCE, "%.2f", fork())), true);
        }
    }

    private void toggleLoad() {
        CargoEntity held = load();
        Player p = driver();
        if (held != null) {
            Vec3 at = local(0, fork() + 0.06, 1.65);
            if (!level().noBlockCollision(held, held.footprint(at.x, at.y, at.z, getYRot()).deflate(0.1, 0.02, 0.1))) {
                say(p, "message.modeminecraft.crane.blocked");
                return;
            }
            held.stopRiding();
            held.moveTo(at.x, at.y, at.z, getYRot(), 0);
            held.settle();
            say(p, "message.modeminecraft.crane.released");
        } else {
            CargoEntity c = findLoad();
            if (c == null) {
                say(p, "message.modeminecraft.forklift.nothing");
                return;
            }
            entityData.set(FORK, Mth.clamp((float) (c.getY() - getY()), FORK_MIN, FORK_MAX));
            c.startRiding(this, true);
            say(p, "message.modeminecraft.crane.grabbed");
        }
        level().playSound(null, getX(), getY() + 0.5, getZ(), Audio.event("forklift.hydraulic"), SoundSource.NEUTRAL, 1f, 0.7f);
    }

    /** Palette (ou caisse de décor) dans laquelle les fourches sont engagées. */
    private CargoEntity findLoad() {
        Vec3 tip = local(0, fork(), 1.7);
        AABB reach = new AABB(tip.x - 0.45, tip.y - 0.55, tip.z - 0.45, tip.x + 0.45, tip.y + 0.5, tip.z + 0.45);
        for (CargoEntity c : level().getEntitiesOfClass(CargoEntity.class, reach.inflate(2), e -> !e.isPassenger() && !e.kind().container())) {
            if (c.getBoundingBox().intersects(reach)) {
                return c;
            }
        }
        BlockPos pos = BlockPos.containing(tip.x, tip.y + 0.3, tip.z);
        return CargoEntity.liftable(level(), pos, level().getBlockState(pos)) ? CargoEntity.fromBlock((ServerLevel) level(), pos) : null;
    }

    private static void say(Player p, String key) {
        if (p != null) {
            p.displayClientMessage(Component.translatable(key).withStyle(ChatFormatting.GOLD), true);
        }
    }

    // ------------------------------------------------------------------ interactions
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || driver() != null || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            player.startRiding(this);
            player.displayClientMessage(Component.translatable("message.modeminecraft.forklift.controls").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !(source.getEntity() instanceof Player p) || hasPassenger(p)) {
            return false;
        }
        damage += amount;
        if (p.isCreative() || damage > 30) {
            CargoEntity held = load();
            ejectPassengers();
            if (held != null) {
                held.settle();
            }
            if (!p.isCreative()) {
                spawnAtLocation(getPickResult());
            }
            discard();
        }
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.FORKLIFT.get());
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 4;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(2.5, 2.5, 2.5);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(FORK, Mth.clamp(tag.getFloat("Fork"), FORK_MIN, FORK_MAX));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Fork", fork());
    }
}
