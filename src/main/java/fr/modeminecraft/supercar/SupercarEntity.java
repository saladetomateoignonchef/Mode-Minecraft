package fr.modeminecraft.supercar;

import fr.modeminecraft.block.city.ChargerBlock;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

import java.util.Optional;

/**
 * Supercar à l'échelle 1:1. Conduite gérée par le client du conducteur (vitesse, adhérence, dérive) ; boîte sept rapports
 * ou transmission directe, carburant ou batterie, portes, capots, trappe, serrure et phares gérés par le serveur.
 */
public class SupercarEntity extends Entity {
    // drapeaux synchronisés
    public static final int ENGINE = 1, DOOR_L = 2, DOOR_R = 4, HOOD = 8, REAR = 16, FLAP = 32, LOCKED = 64, ROOF_OPEN = 128,
            ESP_OFF = 256, BRAKING = 512, REVERSE = 1024, IND_L = 2048, IND_R = 4096, BOOST = 8192, DISPLAY = 16384, BURNOUT = 32768;

    private static final EntityDataAccessor<Integer> MODEL = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLAGS = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> SPEED = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> STEER = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> THROTTLE = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    /** Litres de carburant ou pourcentage de batterie. */
    private static final EntityDataAccessor<Float> ENERGY = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> HEALTH = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> LIGHTS = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);
    /** Borne de recharge branchée ou pompe en cours de remplissage. */
    private static final EntityDataAccessor<Optional<BlockPos>> PLUG = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);

    private static final float MAX_HEALTH = 80;

    // ---- état de conduite (calculé de chaque côté) ----
    public float speed, steer;
    private double vx, vz;
    public float wheelRot, wheelRotO;
    public int gear = 1, shiftPause;
    public float rpm, rpmO;
    public float boostTicks, boostCooldown;
    /** Vitesse latérale (crissements, dérive) en blocs par tick. */
    public float slip;
    public boolean offroad, wet;
    /** Animations des ouvrants et de l'aileron (0 fermé, 1 ouvert), côté client. */
    public float doorL, doorLO, doorR, doorRO, hood, hoodO, rear, rearO, wing, wingO, roof, roofO;
    /** Compteurs d'événements sonores pour le client (passage de rapport, détonations). */
    public int upshifts, downshifts, pops;
    public int hazardFlash;
    public int engineOffTicks = 1000;
    private Vec3 last;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ, lerpYaw;
    private BlockPos lightPos;

    public final SimpleContainer frunk = new SimpleContainer(9);
    public final SimpleContainer trunk = new SimpleContainer(18);
    private final CarPart[] parts;

    public SupercarEntity(EntityType<? extends SupercarEntity> type, Level level) {
        super(type, level);
        this.parts = new CarPart[]{new CarPart(this, 1.55f, 1.7f, 0.9f), new CarPart(this, -1.55f, 1.7f, 1.05f)};
        this.setId(Entity.ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        blocksBuilding = true;
    }

    @Override
    public void setId(int id) {
        super.setId(id);
        for (int i = 0; i < parts.length; i++) {
            parts[i].setId(id + i + 1);
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    public void setup(CarModel model, float yaw) {
        entityData.set(MODEL, model.ordinal());
        entityData.set(HEALTH, MAX_HEALTH);
        entityData.set(ENERGY, model.electric ? 100f : CarModel.TANK);
        setYRot(yaw);
        yRotO = yaw;
        placeParts();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(DRIVER_SEAT, 0).define(MODEL, 0).define(FLAGS, 0).define(SPEED, 0f).define(STEER, 0f).define(THROTTLE, 0f).define(ENERGY, 50f)
                .define(HEALTH, MAX_HEALTH).define(LIGHTS, 0).define(MODE, 0).define(PLUG, Optional.empty());
    }

    // ------------------------------------------------------------------ accès
    public CarModel model() {
        return CarModel.of(entityData.get(MODEL));
    }

    public boolean flag(int f) {
        return (entityData.get(FLAGS) & f) != 0;
    }

    public void setFlag(int f, boolean on) {
        int v = entityData.get(FLAGS);
        entityData.set(FLAGS, on ? v | f : v & ~f);
    }

    private void toggle(int f) {
        setFlag(f, !flag(f));
    }

    public float energy() {
        return entityData.get(ENERGY);
    }

    public void setEnergy(float v) {
        entityData.set(ENERGY, Mth.clamp(v, 0, model().electric ? 100 : CarModel.TANK));
    }

    /** Niveau d'énergie de 0 à 1. */
    public float level01() {
        return energy() / (model().electric ? 100 : CarModel.TANK);
    }

    public int lights() {
        return entityData.get(LIGHTS);
    }

    public int mode() {
        return entityData.get(MODE);
    }

    public float throttle() {
        return entityData.get(THROTTLE);
    }

    public float health() {
        return entityData.get(HEALTH);
    }

    public Optional<BlockPos> plug() {
        return entityData.get(PLUG);
    }

    /** Branché à une borne : la voiture ne peut pas démarrer. */
    public boolean charging() {
        return plug().isPresent() && model().electric;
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

    /** Point du repère de la voiture (droite, hauteur, avant) dans le monde. */
    public Vec3 local(double right, double up, double ahead) {
        Vec3 f = forward();
        return new Vec3(getX() + f.x * ahead - f.z * right, getY() + up, getZ() + f.z * ahead + f.x * right);
    }

    @Override
    public float maxUpStep() {
        return 1.0f;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(3.5);
    }

    private void sound(SoundEvent s, float volume, float pitch) {
        if (!level().isClientSide) {
            level().playSound(null, getX(), getY() + 0.6, getZ(), s, SoundSource.NEUTRAL, volume, pitch);
        }
    }

    private static void say(Player p, String key, Object... args) {
        p.displayClientMessage(Component.translatable(key, args).withStyle(ChatFormatting.AQUA), true);
    }

    // ------------------------------------------------------------------ boucle
    @Override
    public void tick() {
        super.tick();
        wheelRotO = wheelRot;
        rpmO = rpm;
        if (hazardFlash > 0) {
            hazardFlash--;
        }
        if (isControlledByLocalInstance()) {
            lerpSteps = 0;
            drive();
        } else if (!level().isClientSide) {
            // la position envoyée par le conducteur arrive avant le tick : on compare avec celle du tick précédent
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
            Vec3 moved = last == null ? Vec3.ZERO : position().subtract(last);
            Vec3 f = forward();
            slip = (float) Math.abs(moved.x * -f.z + moved.z * f.x);
        }
        if (tickCount % 5 == 0) {
            surface();
        }
        last = position();
        wheelRot += (flag(BURNOUT) ? 1.2f : speed);
        drivetrain();
        placeParts();
        if (level().isClientSide) {
            animate();
            effects();
        } else {
            serverTick();
        }
    }

    private void placeParts() {
        for (CarPart part : parts) {
            Vec3 p = local(0, 0, part.forward);
            part.xo = part.getX();
            part.yo = part.getY();
            part.zo = part.getZ();
            part.xOld = part.xo;
            part.yOld = part.yo;
            part.zOld = part.zo;
            part.setPos(p.x, p.y, p.z);
        }
    }

    /** Nature du sol et pluie. */
    private void surface() {
        BlockState under = level().getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ()));
        if (!under.isAir()) {
            offroad = !road(under);
        }
        wet = level().isRainingAt(blockPosition().above(2));
    }

    private static boolean road(BlockState s) {
        if (s.is(net.minecraft.tags.BlockTags.DIRT) || s.is(net.minecraft.tags.BlockTags.SAND) || s.is(net.minecraft.tags.BlockTags.SNOW)
                || s.is(Blocks.GRAVEL) || s.is(Blocks.FARMLAND) || s.is(Blocks.CLAY) || s.is(Blocks.SOUL_SAND)) {
            return false;
        }
        return true;                                                       // béton, pierre, bois, métal : revêtement dur
    }

    private float grip() {
        float g = offroad ? 0.5f : 0.9f;
        if (wet) {
            g *= 0.6f;
        }
        BlockState under = level().getBlockState(BlockPos.containing(getX(), getY() - 0.3, getZ()));
        if (under.is(net.minecraft.tags.BlockTags.ICE)) {
            g = 0.12f;
        }
        if (model() == CarModel.STEALTH_HYPER && !offroad && !wet) {
            g = 0.97f;                                                     // vectorisation de couple sur asphalte sec
        }
        return g;
    }

    /** Vitesse maximale du moment. */
    private float topSpeed() {
        float v = model().maxSpeed();
        v *= mode() == 0 ? 0.6f : mode() == 1 ? 0.85f : 1f;
        if (offroad) {
            v *= 0.25f;                                                    // garde au sol de supercar : -75 % hors route
        }
        if (health() < MAX_HEALTH * 0.3f) {
            v *= 0.5f;
        }
        return v;
    }

    private boolean canPower() {
        return flag(ENGINE) && energy() > 0 && !charging();
    }

    private void drive() {
        float forward = 0, side = 0;
        boolean handbrake = false;
        if (getControllingPassenger() instanceof Player p) {
            forward = Mth.clamp(p.zza * 1.1f, -1, 1);
            side = Mth.clamp(p.xxa * 1.1f, -1, 1);
            handbrake = level().isClientSide && fr.modeminecraft.client.supercar.CarClient.handbrake();
        }
        if (charging() || flag(DISPLAY)) {
            speed = 0;
            vx = vz = 0;
            forward = 0;
            side = 0;
        }
        CarModel m = model();
        float vmax = topSpeed();
        float accel = m.acceleration() * (mode() == 0 ? 0.55f : mode() == 1 ? 0.8f : 1f) * (flag(BOOST) ? 1.2f : 1f);
        float traction = grip();
        boolean burnout = handbrake && forward > 0 && Math.abs(speed) < 0.08f && canPower();
        if (burnout) {
            forward = 0;                                                   // point mort et pied à fond : on fait rugir le moteur
        }
        if (forward > 0 && canPower()) {
            if (speed < -0.02f) {
                speed = Math.min(0, speed + 0.09f * traction);
            } else {
                float ratio = vmax <= 0 ? 1 : Math.max(0, speed / vmax);
                float push = accel * Math.max(0, 1 - ratio * ratio) * Math.min(1, traction + 0.15f);
                if (!m.electric && shiftPause > 0) {
                    push *= 0.15f;                                         // coupure au passage de rapport
                }
                if (speed > vmax) {
                    speed = Math.max(vmax, speed - 0.03f);
                } else {
                    speed = Math.min(vmax, speed + push * forward);
                }
            }
        } else if (forward < 0) {
            if (speed > 0.02f) {
                speed = Math.max(0, speed - 0.085f * traction);           // carbone-céramique
            } else if (canPower()) {
                speed = Math.max(-0.22f, speed - 0.012f);
            }
        } else {
            speed *= m.electric ? 0.975f : 0.99f;                         // régénération ou roue libre
            if (Math.abs(speed) < 0.004f) {
                speed = 0;
            }
        }
        if (handbrake && !burnout && Math.abs(speed) > 0) {
            speed *= 0.965f;
        }
        steer = Mth.lerp(0.3f, steer, -side);
        // modèle bicyclette : l'angle de braquage (32° au pas) se referme avec la vitesse
        float angle = (float) Math.toRadians(32) / (1 + Math.abs(speed) * 2.2f) * steer;
        float yawRate = (float) Math.toDegrees(speed * Math.tan(angle) / (m.length * 0.6f));
        float limit = 9f * (handbrake ? 1.5f : traction + 0.2f);
        yawRate = Mth.clamp(yawRate, -limit, limit);
        setYRot(getYRot() + yawRate);
        // dérive : le vecteur vitesse rattrape l'orientation selon l'adhérence
        Vec3 f = forward();
        float hold = handbrake && Math.abs(speed) > 0.2f ? 0.10f
                : flag(ESP_OFF) && m.rearDrive() && forward > 0 && Math.abs(steer) > 0.5f && speed > 0.35f ? 0.16f : traction;
        double tx = f.x * speed, tz = f.z * speed;
        vx += (tx - vx) * Math.min(1, hold);
        vz += (tz - vz) * Math.min(1, hold);
        slip = (float) Math.abs(vx * -f.z + vz * f.x);
        Vec3 dm = getDeltaMovement();
        double vy = onGround() ? -0.08 : Math.max(-1.8, dm.y - 0.08);
        if (isInWater()) {
            speed *= 0.8f;
            vx *= 0.8;
            vz *= 0.8;
        }
        if (blocked(vx, vz)) {
            crash();
        }
        setDeltaMovement(vx, vy, vz);
        move(MoverType.SELF, getDeltaMovement());
        if (horizontalCollision && Math.abs(speed) > 0.25f) {
            crash();
        }
        entityData.set(SPEED, speed);
        entityData.set(STEER, steer);
        setFlag(BURNOUT, burnout);
    }

    /** Le museau ou la poupe va-t-il entrer dans un mur plus haut qu'une marche ? */
    private boolean blocked(double dx, double dz) {
        if (dx * dx + dz * dz < 1e-6) {
            return false;
        }
        for (CarPart part : parts) {
            if (Math.signum(part.forward) != Math.signum(speed)) {
                continue;
            }
            AABB box = part.getBoundingBox().move(dx, 0, dz).deflate(0.15, 0.05, 0.15);
            if (!level().noBlockCollision(this, box) && !level().noBlockCollision(this, box.move(0, maxUpStep(), 0))) {
                return true;
            }
        }
        return false;
    }

    private void crash() {
        float v = Math.abs(speed);
        speed *= -0.2f;
        vx *= -0.2;
        vz *= -0.2;
        if (v > 0.5f && level().isClientSide) {
            level().playLocalSound(getX(), getY(), getZ(), ModSounds.CAR_SCRAPE.get(), SoundSource.NEUTRAL, 1f, 0.8f, false);
        }
    }

    // ------------------------------------------------------------------ boîte et régime
    private void drivetrain() {
        CarModel m = model();
        float v = Math.abs(speed), vmax = m.maxSpeed();
        if (!flag(ENGINE)) {
            rpm = Mth.lerp(0.25f, rpm, 0);
            gear = 1;
            return;
        }
        float input = throttle();
        if (m.electric) {
            rpm = Mth.lerp(0.4f, rpm, v / vmax * 16000 + Math.max(0, input) * 1500);
            gear = 1;
            return;
        }
        float idle = 900 + (engineOffTicks < 30 ? 1600 : 0);              // démarrage à froid : montée brève
        if (flag(BURNOUT) || v < 0.03f && input > 0 && !canPower()) {
            rpm = Mth.lerp(0.25f, rpm, m.redline() * 0.82f + (tickCount % 4 < 2 ? 350 : -350));   // rupteur
            return;
        }
        float[] top = {0.20f, 0.31f, 0.43f, 0.56f, 0.70f, 0.85f, 1.02f};
        if (shiftPause > 0) {
            shiftPause--;
        }
        if (gear < 7 && v > vmax * top[gear - 1] * 0.95f) {
            gear++;
            shiftPause = 3;
            upshifts++;
        } else if (gear > 1 && v < vmax * top[gear - 2] * 0.72f) {
            gear--;
            downshifts++;
        }
        float target = v < 0.02f ? idle + Math.max(0, input) * 2500
                : Mth.clamp(v / (vmax * top[gear - 1]) * m.redline() * 0.96f, idle, m.redline());
        if (input <= 0 && rpm > 5000 && mode() > 0 && random.nextInt(6) == 0) {
            pops++;                                                        // détonations au lever de pied
        }
        rpm = Mth.lerp(shiftPause > 0 ? 0.6f : 0.3f, rpm, target);
    }

    // ------------------------------------------------------------------ serveur
    private void serverTick() {
        engineOffTicks = flag(ENGINE) ? Math.min(engineOffTicks + 1, 10000) : 0;
        float forward = 0;
        if (getControllingPassenger() instanceof ServerPlayer p) {
            forward = p.zza;
            // pied sur l'accélérateur : le moteur démarre tout seul (la touche I reste disponible)
            if (Math.abs(forward) > 0.1f && !flag(ENGINE) && tickCount - lastAutoStart > 30) {
                lastAutoStart = tickCount;
                action(CarActionPayload.ENGINE, p);
            }
        }
        entityData.set(THROTTLE, forward > 0.1f ? 1f : forward < -0.1f ? -1f : 0f);
        float v = Math.abs(entityData.get(SPEED));
        setFlag(BRAKING, forward < -0.1f && entityData.get(SPEED) > 0.02f);
        setFlag(REVERSE, entityData.get(SPEED) < -0.03f);
        if (v > 0.1f && (flag(DOOR_L) || flag(DOOR_R))) {                     // les portes se ferment en roulant
            setFlag(DOOR_L, false);
            setFlag(DOOR_R, false);
            sound(ModSounds.CAR_DOOR_CLOSE.get(), 0.9f, 1f);
        }
        consume(v, forward);
        refuel();
        boost();
        headlights();
        if (flag(DISPLAY)) {
            setYRot(getYRot() + 0.45f);
        }
        if (v > 0.6f) {
            for (Entity e : level().getEntities(this, getBoundingBox().inflate(0.6), e -> e instanceof LivingEntity && !hasPassenger(e))) {
                e.hurt(damageSources().generic(), v * 8);
                Vec3 f = forward();
                e.push(f.x * v, 0.3, f.z * v);
            }
        }
        if (health() < MAX_HEALTH * 0.3f && tickCount % 5 == 0) {
            ((ServerLevel) level()).sendParticles(ParticleTypes.LARGE_SMOKE, getX(), getY() + 1, getZ(), 1, 0.2, 0.1, 0.2, 0.01);
        }
        if (tickCount % 100 == 0 && !flag(ENGINE) && getPassengers().isEmpty()) {
            setFlag(IND_L, false);
            setFlag(IND_R, false);
        }
    }

    private void consume(float v, float forward) {
        if (!flag(ENGINE)) {
            return;
        }
        CarModel m = model();
        if (m.electric) {
            float use = v * 0.024f * (85f / m.battery) * (1 + v * 0.25f) + (forward > 0 ? 0.004f : 0.0005f);
            if (v > 0.15f && forward <= 0) {
                use = -v * (m == CarModel.LMDH_PROTO ? 0.03f : 0.012f) * (forward < 0 ? 2.5f : 1f);   // récupération (KERS)
            }
            setEnergy(energy() - use);
        } else {
            setEnergy(energy() - (0.001f + v * 0.016f * (0.6f + rpm / m.redline()) + (forward > 0 ? 0.004f : 0)));
        }
        if (energy() <= 0 && getControllingPassenger() instanceof Player p) {
            say(p, m.electric ? "message.modeminecraft.ev.empty" : "message.modeminecraft.car.empty");
        }
    }

    private void refuel() {
        BlockPos pos = plug().orElse(null);
        if (pos == null) {
            return;
        }
        BlockState state = level().getBlockState(pos);
        boolean ok = pos.getCenter().distanceTo(position()) < 6.5 && Math.abs(entityData.get(SPEED)) < 0.03f && flag(FLAP);
        if (model().electric) {
            if (!ok || !(state.getBlock() instanceof ChargerBlock block)) {
                unplug();
                return;
            }
            float b = energy();
            if (b >= 100) {
                ChargerBlock.status(level(), pos, 3);
                return;
            }
            // supercharge 350 kW du prototype : 10 à 80 % en 25 secondes
            float rate = block.fast() ? model() == CarModel.LMDH_PROTO ? 0.14f : 0.1f : 0.045f;
            setEnergy(b + (b > 80 ? rate * 0.35f : rate));
            ChargerBlock.status(level(), pos, (tickCount / 10) % 2 == 0 ? 1 : 2);
        } else {
            if (!ok || !pump(state) || energy() >= CarModel.TANK) {
                unplug();
                return;
            }
            setEnergy(energy() + 0.3f);
            if (tickCount % 12 == 0) {
                sound(SoundEvents.BOTTLE_FILL, 0.6f, 0.7f);
            }
        }
    }

    public static boolean pump(BlockState s) {
        return s.is(ModBlocks.realism("retro_gas_pump")) || s.is(ModBlocks.realism("soviet_fuel_pump"));
    }

    public void plugInto(BlockPos pos) {
        unplug();
        entityData.set(PLUG, Optional.of(pos.immutable()));
        setFlag(FLAP, true);
        setFlag(ENGINE, false);
    }

    public void unplug() {
        plug().ifPresent(p -> ChargerBlock.status(level(), p, 0));
        entityData.set(PLUG, Optional.empty());
    }

    private void boost() {
        if (boostTicks > 0) {
            boostTicks--;
            if (boostTicks <= 0) {
                setFlag(BOOST, false);
            }
        }
        if (boostCooldown > 0) {
            boostCooldown--;
        }
    }

    /** Pleins phares et feux de croisement : une lumière invisible éclaire la route devant la voiture. */
    private void headlights() {
        boolean on = lights() >= 2 && (!getPassengers().isEmpty() || flag(ENGINE));
        BlockPos want = null;
        if (on) {
            Vec3 p = local(0, 0.6, lights() == 3 ? 9 : 5.5);
            BlockPos at = BlockPos.containing(p);
            BlockState s = level().getBlockState(at);
            if (s.isAir() || s.is(Blocks.LIGHT)) {
                want = at;
            }
        }
        if (lightPos != null && !lightPos.equals(want)) {
            clearLight();
        }
        if (want != null && !want.equals(lightPos)) {
            level().setBlock(want, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lights() == 3 ? 15 : 13), Block.UPDATE_CLIENTS);
            lightPos = want;
        }
    }

    private void clearLight() {
        if (lightPos != null && level().getBlockState(lightPos).is(Blocks.LIGHT)) {
            level().setBlock(lightPos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
        }
        lightPos = null;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (!level().isClientSide) {
            clearLight();
        }
        super.remove(reason);
    }

    // ------------------------------------------------------------------ commandes au volant
    void action(int action, Player p) {
        CarModel m = model();
        switch (action) {
            case CarActionPayload.ENGINE -> {
                if (flag(ENGINE)) {
                    setFlag(ENGINE, false);
                    sound(m.electric ? ModSounds.CAR_EV_OFF.get() : ModSounds.CAR_ENGINE_OFF.get(), 1f, 1f);
                } else if (charging()) {
                    say(p, "message.modeminecraft.car.plugged");
                } else if (energy() <= 0) {
                    say(p, m.electric ? "message.modeminecraft.ev.empty" : "message.modeminecraft.car.empty");
                } else {
                    setFlag(ENGINE, true);
                    engineOffTicks = 0;
                    setFlag(DOOR_L, false);
                    setFlag(DOOR_R, false);
                    setFlag(HOOD, false);
                    setFlag(REAR, false);
                    setFlag(FLAP, false);
                    unplug();
                    sound(m.electric ? ModSounds.CAR_EV_ON.get() : ModSounds.carStart(m), m.electric ? 0.8f : 2.5f, 1f);
                }
            }
            case CarActionPayload.LIGHTS -> {
                entityData.set(LIGHTS, (lights() + 1) % 4);
                say(p, "message.modeminecraft.car.lights." + lights());
                sound(ModSounds.CAR_BLINKER.get(), 0.4f, 1.4f);
            }
            case CarActionPayload.LEFT -> {
                boolean on = !flag(IND_L) || flag(IND_R);
                setFlag(IND_L, on);
                setFlag(IND_R, false);
            }
            case CarActionPayload.RIGHT -> {
                boolean on = !flag(IND_R) || flag(IND_L);
                setFlag(IND_R, on);
                setFlag(IND_L, false);
            }
            case CarActionPayload.HAZARD -> {
                boolean on = !(flag(IND_L) && flag(IND_R));
                setFlag(IND_L, on);
                setFlag(IND_R, on);
            }
            case CarActionPayload.MODE -> {
                entityData.set(MODE, (mode() + 1) % 3);
                say(p, "message.modeminecraft.car.mode." + mode());
                sound(ModSounds.CAR_WING.get(), 0.6f, 1f);
            }
            case CarActionPayload.HORN -> sound(ModSounds.SUPERCAR_HORN.get(), 2.5f, m.electric ? 1.1f : 0.95f);
            case CarActionPayload.ROOF -> {
                if (m.softTop() && Math.abs(entityData.get(SPEED)) < 0.05f) {
                    toggle(ROOF_OPEN);
                    sound(ModSounds.CAR_WING.get(), 0.9f, 0.7f);
                }
            }
            case CarActionPayload.ESP -> {
                toggle(ESP_OFF);
                say(p, flag(ESP_OFF) ? "message.modeminecraft.car.esp_off" : "message.modeminecraft.car.esp_on");
            }
            case CarActionPayload.BOOST -> {
                if (m == CarModel.STEALTH_HYPER && flag(ENGINE) && boostCooldown <= 0 && energy() > 4) {
                    boostTicks = 160;
                    boostCooldown = 400;
                    setFlag(BOOST, true);
                    setEnergy(energy() - 4);
                    say(p, "message.modeminecraft.car.overboost");
                    sound(ModSounds.CAR_EV_ON.get(), 1f, 1.8f);
                }
            }
            default -> {}
        }
    }

    // ------------------------------------------------------------------ interactions à pied
    @Override
    public InteractionResult interactAt(Player player, Vec3 hit, InteractionHand hand) {
        return interactCar(player, position().add(hit), hand);
    }

    /** Clic sur la carrosserie : la zone visée (dans le repère de la voiture) décide de l'action. */
    InteractionResult interactCar(Player player, Vec3 world, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || hasPassenger(player)) {
            return InteractionResult.PASS;
        }
        ItemStack held = player.getItemInHand(hand);
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        Vec3 f = forward(), d = world.subtract(position());
        double ahead = d.x * f.x + d.z * f.z, right = -d.x * f.z + d.z * f.x;
        CarModel m = model();
        boolean sneak = player.isSecondaryUseActive();
        // la clé ne sert à verrouiller qu'en s'accroupissant (ou à distance) ; voiture verrouillée, elle ouvre et fait monter
        if (held.getItem() instanceof KeyfobItem) {
            if (sneak || flag(LOCKED)) {
                KeyfobItem.bindOrToggle(player, held, this);
                if (sneak || flag(LOCKED)) {
                    return InteractionResult.CONSUME;
                }
            }
        }
        if (flag(LOCKED)) {
            say(player, "message.modeminecraft.car.locked");
            sound(SoundEvents.IRON_DOOR_CLOSE, 0.5f, 1.8f);
            return InteractionResult.CONSUME;
        }
        if (held.is(ModItems.JERRYCAN.get()) && !m.electric) {
            if (!flag(FLAP)) {
                setFlag(FLAP, true);
                sound(ModSounds.CAR_FLAP.get(), 0.8f, 1f);
            } else if (energy() < CarModel.TANK - 1) {
                setEnergy(energy() + 20);
                if (!player.getAbilities().instabuild) {
                    held.shrink(1);
                }
                sound(SoundEvents.BOTTLE_EMPTY, 1f, 0.6f);
                say(player, "message.modeminecraft.car.fuel", Math.round(energy()));
            }
            return InteractionResult.CONSUME;
        }
        boolean rearQuarter = ahead < -0.55 && ahead > -1.7 && Math.abs(right) > 0.6 && right < 0;
        // trappe : Maj + clic pour l'ouvrir ; une fois ouverte, un clic branche, débranche ou referme
        if (rearQuarter && (sneak || flag(FLAP) || plug().isPresent())) {
            fuelFlap(player, m);
            return InteractionResult.CONSUME;
        }
        if (ahead > 1.0) {                                                     // capot avant
            if (sneak) {
                toggle(HOOD);
                sound(ModSounds.CAR_FLAP.get(), 1f, 0.7f);
                return InteractionResult.CONSUME;
            }
            if (flag(HOOD)) {
                open(player, frunk, "container.modeminecraft.frunk");
                return InteractionResult.CONSUME;
            }
        }
        if (ahead < -1.15) {                                                   // capot moteur ou coffre arrière
            if (sneak) {
                toggle(REAR);
                sound(ModSounds.CAR_FLAP.get(), 1f, 0.6f);
                return InteractionResult.CONSUME;
            }
            if (flag(REAR)) {
                if (m.electric) {
                    open(player, trunk, "container.modeminecraft.trunk");
                } else if (held.is(Items.IRON_INGOT) && health() < MAX_HEALTH) {
                    entityData.set(HEALTH, Math.min(MAX_HEALTH, health() + 20));
                    if (!player.getAbilities().instabuild) {
                        held.shrink(1);
                    }
                    sound(SoundEvents.ANVIL_USE, 0.6f, 1.4f);
                    say(player, "message.modeminecraft.car.repaired", Math.round(health() * 100 / MAX_HEALTH));
                } else {
                    say(player, "message.modeminecraft.car.engine", Math.round(health() * 100 / MAX_HEALTH));
                }
                return InteractionResult.CONSUME;
            }
        }
        int side = right < 0 ? DOOR_L : DOOR_R;
        if (sneak) {
            toggle(side);
            sound(flag(side) ? ModSounds.CAR_DOOR_OPEN.get() : ModSounds.CAR_DOOR_CLOSE.get(), 1f, 1f);
            return InteractionResult.CONSUME;
        }
        board(player, side);
        return InteractionResult.CONSUME;
    }

    /** Ouvre la portière et installe le joueur : au volant s'il est libre, sinon à la place du passager. */
    public boolean board(Player player, int door) {
        if (getPassengers().size() >= 2) {
            return false;
        }
        if (flag(DISPLAY)) {                                                   // modèle d'exposition : on le descend du plateau
            setFlag(DISPLAY, false);
            setEnergy(model().electric ? 100 : CarModel.TANK);
        }
        if (!flag(door)) {
            setFlag(door, true);
            sound(ModSounds.CAR_DOOR_OPEN.get(), 1f, 1f);
        }
        boarding = seatTaken(0) ? 1 : 0;
        boolean mounted = player.startRiding(this);
        boarding = -1;
        return mounted;
    }

    private void fuelFlap(Player player, CarModel m) {
        if (plug().isPresent()) {
            unplug();
            sound(ModSounds.CAR_FLAP.get(), 0.8f, 1.3f);
            say(player, "message.modeminecraft.car.unplugged", Math.round(level01() * 100));
            return;
        }
        if (flag(FLAP)) {
            // trappe déjà ouverte : brancher la borne ou le pistolet le plus proche, sinon refermer
            BlockPos best = null;
            for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-4, -1, -4), blockPosition().offset(4, 2, 4))) {
                BlockState s = level().getBlockState(p);
                boolean fits = m.electric ? s.getBlock() instanceof ChargerBlock : pump(s);
                if (fits && (best == null || p.distSqr(blockPosition()) < best.distSqr(blockPosition()))) {
                    best = p.immutable();
                }
            }
            if (best != null) {
                plugInto(best);
                sound(ModSounds.CAR_FLAP.get(), 1f, 0.9f);
                say(player, "message.modeminecraft.car.connected", Math.round(level01() * 100));
                return;
            }
        }
        toggle(FLAP);
        sound(ModSounds.CAR_FLAP.get(), 0.8f, flag(FLAP) ? 1.1f : 0.8f);
    }

    private void open(Player player, SimpleContainer box, String title) {
        int rows = box.getContainerSize() / 9;
        player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ChestMenu(rows == 1 ? MenuType.GENERIC_9x1 : MenuType.GENERIC_9x2,
                id, inv, box, rows), Component.translatable(title)));
    }

    // ------------------------------------------------------------------ places
    private int boarding = -1;
    private int lastAutoStart = -100;
    private static final EntityDataAccessor<Integer> DRIVER_SEAT = SynchedEntityData.defineId(SupercarEntity.class, EntityDataSerializers.INT);

    private boolean seatTaken(int seat) {
        for (Entity e : getPassengers()) {
            if (seatOf(e) == seat) {
                return true;
            }
        }
        return false;
    }

    /** 0 : siège conducteur (gauche), 1 : passager. */
    public int seatOf(Entity passenger) {
        int i = getPassengers().indexOf(passenger);
        if (getPassengers().size() == 1) {
            return entityData.get(DRIVER_SEAT);
        }
        return i;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < 2;
    }

    @Override
    protected void addPassenger(Entity passenger) {
        super.addPassenger(passenger);
        if (!level().isClientSide) {
            if (getPassengers().size() == 1) {
                entityData.set(DRIVER_SEAT, boarding == 1 ? 1 : 0);
            }
            if (passenger instanceof Player p) {
                say(p, boarding == 1 ? "message.modeminecraft.car.passenger" : "message.modeminecraft.car.drive");
            }
        }
    }

    @Override
    public LivingEntity getControllingPassenger() {
        Entity first = getFirstPassenger();
        return first instanceof Player p && (getPassengers().size() > 1 || entityData.get(DRIVER_SEAT) == 0) ? p : null;
    }

    @Override
    public boolean isControlledByLocalInstance() {
        LivingEntity c = getControllingPassenger();
        if (c instanceof Player p) {
            return p.isLocalPlayer();
        }
        return !level().isClientSide;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) {
            return;
        }
        Vec3 p = local(seatOf(passenger) == 0 ? -0.4 : 0.4, model().height - 1.92, -0.25);
        move.accept(passenger, p.x, p.y, p.z);
    }

    @Override
    public void onPassengerTurned(Entity passenger) {
        if (passenger instanceof Player p) {
            float diff = Mth.wrapDegrees(p.getYRot() - getYRot());
            float clamped = Mth.clamp(diff, -110, 110);
            p.yRotO += clamped - diff;
            p.setYRot(p.getYRot() + clamped - diff);
            p.setYBodyRot(getYRot());
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double side = seatOf(passenger) == 0 ? -1.75 : 1.75;
        Vec3 p = local(side, 0.05, -0.2);
        return level().noBlockCollision(passenger, passenger.getDimensions(passenger.getPose()).makeBoundingBox(p))
                ? p : local(-side, 0.05, -0.2);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = 4;
    }

    // ------------------------------------------------------------------ client
    private static float ease(float v, boolean open, float step) {
        return Mth.clamp(v + (open ? step : -step), 0, 1);
    }

    private void animate() {
        doorLO = doorL;
        doorRO = doorR;
        hoodO = hood;
        rearO = rear;
        wingO = wing;
        roofO = roof;
        doorL = ease(doorL, flag(DOOR_L), 0.08f);
        doorR = ease(doorR, flag(DOOR_R), 0.08f);
        hood = ease(hood, flag(HOOD), 0.08f);
        rear = ease(rear, flag(REAR), 0.08f);
        roof = ease(roof, flag(ROOF_OPEN), 0.04f);
        boolean braking = flag(BRAKING) && Math.abs(speed) > 1.2f;
        float target = braking && model() == CarModel.AERO_SPIDER ? 1f : mode() == 2 || Math.abs(speed) > 2.0f ? 0.3f : 0;
        wing += Mth.clamp(target - wing, -0.08f, 0.15f);
    }

    private void effects() {
        CarModel m = model();
        float v = Math.abs(speed);
        if ((flag(BURNOUT) || slip > 0.12f && v > 0.25f) && onGround()) {
            for (double side : new double[]{-0.85, 0.85}) {
                Vec3 w = local(side, 0.1, -1.45);
                level().addParticle(ParticleTypes.CLOUD, w.x, w.y, w.z, 0, 0.02, 0);
            }
        }
        if (v > 0.6f && (wet || offroad) && tickCount % 2 == 0) {
            Vec3 w = local(random.nextBoolean() ? -0.9 : 0.9, 0.15, -2.0);
            level().addParticle(wet ? ParticleTypes.SPLASH : ParticleTypes.POOF, w.x, w.y, w.z, 0, 0.05, 0);
        }
        if (!m.electric && flag(ENGINE)) {
            boolean cold = tickCount % 6 == 0 && engineOffTicks < 80;
            boolean flame = pops != lastPops || upshifts != lastShifts && mode() == 2 && throttle() > 0;
            if (cold || flame) {
                double[] tips = m == CarModel.TORO_SV ? new double[]{0} : m == CarModel.AERO_SPIDER ? new double[]{-0.3, -0.1, 0.1, 0.3}
                        : new double[]{-0.14, 0.14};
                double high = m == CarModel.AERO_SPIDER ? 0.68 : 0.36;
                Vec3 f = forward();
                for (double x : tips) {
                    Vec3 e = local(x, high, -m.length / 2 - 0.08);
                    if (flame) {
                        level().addParticle(random.nextBoolean() ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SMALL_FLAME,
                                e.x, e.y, e.z, -f.x * 0.06 + vx, 0.005, -f.z * 0.06 + vz);
                    } else {
                        level().addParticle(ParticleTypes.SMOKE, e.x, e.y, e.z, -f.x * 0.02, 0.01, -f.z * 0.02);
                    }
                }
            }
        }
        lastPops = pops;
        lastShifts = upshifts;
        engineOffTicks = flag(ENGINE) ? Math.min(engineOffTicks + 1, 10000) : 0;
    }

    private int lastPops, lastShifts;

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 60) {
            hazardFlash = 16;                                              // double clignotement de la clé
        } else {
            super.handleEntityEvent(id);
        }
    }

    // ------------------------------------------------------------------ divers
    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean canBeCollidedWith() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isInvulnerableTo(source) || level().isClientSide || isRemoved()) {
            return false;
        }
        boolean creative = source.getEntity() instanceof Player p && p.getAbilities().instabuild && source.getDirectEntity() == p;
        if (flag(DISPLAY) && !creative) {
            return false;
        }
        if (creative) {
            dropContents();
            discard();
            return true;
        }
        float hp = health() - amount * 0.9f;
        entityData.set(HEALTH, hp);
        sound(SoundEvents.ANVIL_LAND, 0.3f, 1.8f);
        if (hp <= 0) {
            dropContents();
            level().explode(this, getX(), getY() + 1, getZ(), 2.5f, Level.ExplosionInteraction.NONE);
            spawnAtLocation(new ItemStack(Items.IRON_INGOT, 4 + random.nextInt(4)));
            discard();
        }
        return true;
    }

    private void dropContents() {
        for (SimpleContainer c : new SimpleContainer[]{frunk, trunk}) {
            for (ItemStack s : c.removeAllItems()) {
                spawnAtLocation(s);
            }
        }
    }

    @Override
    public ItemStack getPickResult() {
        return new ItemStack(ModItems.CARS.get(model()).get());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(MODEL, tag.getInt("Model"));
        entityData.set(FLAGS, tag.getInt("Flags") & ~(BURNOUT | BRAKING | BOOST));
        entityData.set(ENERGY, tag.getFloat("Energy"));
        entityData.set(HEALTH, tag.contains("Health") ? tag.getFloat("Health") : MAX_HEALTH);
        entityData.set(LIGHTS, tag.getInt("Lights"));
        entityData.set(MODE, tag.getInt("Mode"));
        entityData.set(DRIVER_SEAT, 0);
        if (tag.contains("Plug")) {
            entityData.set(PLUG, Optional.of(BlockPos.of(tag.getLong("Plug"))));
        }
        lightPos = tag.contains("Light") ? BlockPos.of(tag.getLong("Light")) : null;
        frunk.fromTag(tag.getList("Frunk", 10), registryAccess());
        trunk.fromTag(tag.getList("Trunk", 10), registryAccess());
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Model", model().ordinal());
        tag.putInt("Flags", entityData.get(FLAGS));
        tag.putFloat("Energy", energy());
        tag.putFloat("Health", health());
        tag.putInt("Lights", lights());
        tag.putInt("Mode", mode());
        plug().ifPresent(p -> tag.putLong("Plug", p.asLong()));
        if (lightPos != null) {
            tag.putLong("Light", lightPos.asLong());
        }
        ListTag front = frunk.createTag(registryAccess()), back = trunk.createTag(registryAccess());
        tag.put("Frunk", front);
        tag.put("Trunk", back);
    }
}
