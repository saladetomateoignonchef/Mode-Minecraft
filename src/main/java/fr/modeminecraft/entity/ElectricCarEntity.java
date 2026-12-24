package fr.modeminecraft.entity;

import fr.modeminecraft.block.city.ChargerBlock;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/**
 * Voiture électrique : batterie de 0 à 100 % (consommée en roulant, récupérée au freinage et en descente), bridée
 * sous 15 %, arrêtée à 0 %, rechargée sur borne ; détruite, elle part en feu de batterie que seule la mousse éteint.
 */
public class ElectricCarEntity extends VehicleEntity {
    /** Pourcentage consommé par bloc parcouru (environ 2 500 blocs d'autonomie). */
    private static final float PER_BLOCK = 0.04f;
    private static final int FIRE_TICKS = 600;

    private static final EntityDataAccessor<Float> BATTERY = SynchedEntityData.defineId(ElectricCarEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Optional<BlockPos>> CHARGER = SynchedEntityData.defineId(ElectricCarEntity.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Boolean> BURNING = SynchedEntityData.defineId(ElectricCarEntity.class, EntityDataSerializers.BOOLEAN);

    private int fire;
    private Vec3 last;
    private double lastPace;

    public ElectricCarEntity(EntityType<? extends ElectricCarEntity> type, Level level) {
        super(type, level);
    }

    public ElectricCarEntity(Level level, Type type, double x, double y, double z, float yaw) {
        super(ModEntities.ELECTRIC_CAR.get(), level, type, x, y, z, yaw);
        entityData.set(BATTERY, 35f + random.nextInt(60));   // hasard propre à l’entité : appelé pendant la génération (hors fil serveur)
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        super.defineSynchedData(b);
        b.define(BATTERY, 80f).define(CHARGER, Optional.empty()).define(BURNING, false);
    }

    public float battery() {
        return entityData.get(BATTERY);
    }

    public void setBattery(float v) {
        entityData.set(BATTERY, Mth.clamp(v, 0, 100));
    }

    public Optional<BlockPos> charger() {
        return entityData.get(CHARGER);
    }

    public boolean burning() {
        return entityData.get(BURNING);
    }

    @Override
    protected float topSpeed() {
        return type().maxSpeed * (battery() < 15 ? 0.4f : 1f);
    }

    @Override
    protected float coast() {
        return 0.90f;                                                     // conduite « à une pédale »
    }

    @Override
    protected boolean powered() {
        return battery() > 0 && !burning();
    }

    @Override
    protected boolean exhaust() {
        return false;
    }

    // ------------------------------------------------------------------ recharge
    public void plug(BlockPos pos) {
        unplug();
        entityData.set(CHARGER, Optional.of(pos.immutable()));
    }

    public void unplug() {
        charger().ifPresent(p -> ChargerBlock.status(level(), p, 0));
        entityData.set(CHARGER, Optional.empty());
    }

    private void charge() {
        BlockPos pos = charger().orElse(null);
        if (pos == null) {
            return;
        }
        if (!(level().getBlockState(pos).getBlock() instanceof ChargerBlock block) || pos.getCenter().distanceTo(position()) > 6
                || Math.abs(speed()) > 0.03f || burning()) {
            unplug();
            return;
        }
        float b = battery();
        if (b >= 100) {
            ChargerBlock.status(level(), pos, 3);
            return;
        }
        // standard : 5 % par seconde ; rapide : 15 % jusqu'à 80 %, puis 4 % (protection des cellules)
        setBattery(b + (block.fast() ? b < 80 ? 0.75f : 0.2f : 0.25f));
        ChargerBlock.status(level(), pos, (tickCount / 10) % 2 == 0 ? 1 : 2);
    }

    // ------------------------------------------------------------------ boucle
    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        if (level().isClientSide) {
            if (burning()) {
                for (int i = 0; i < 3; i++) {
                    level().addParticle(i == 0 ? ParticleTypes.LARGE_SMOKE : ParticleTypes.FLAME,
                            getRandomX(0.6), getY() + random.nextDouble() * 1.4, getRandomZ(0.6), 0, 0.05, 0);
                }
            }
            return;
        }
        drain();
        charge();
        if (burning()) {
            batteryFire();
        }
        if (trafficCar && battery() < 30) {
            setBattery(90);                                               // la circulation recharge la nuit
        }
    }

    /** Consommation selon la distance ; récupération au freinage et en descente. */
    private void drain() {
        if (last != null) {
            double dx = getX() - last.x, dz = getZ() - last.z, dy = getY() - last.y;
            double pace = Math.sqrt(dx * dx + dz * dz);
            if (pace > 0.01 && pace < 3) {
                float b = battery() - (float) pace * PER_BLOCK;
                if (lastPace - pace > 0.004 && pace > 0.12 && !horizontalCollision) {
                    b += 0.05f;                                           // freinage régénératif
                }
                if (dy < -0.05) {
                    b += (float) -dy * 0.3f;
                }
                setBattery(b);
                if (b <= 0 && getControllingPassenger() instanceof Player p) {
                    p.displayClientMessage(Component.translatable("message.modeminecraft.ev.empty").withStyle(ChatFormatting.RED), true);
                }
            }
            lastPace = pace;
        }
        last = position();
    }

    // ------------------------------------------------------------------ feu de batterie
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (burning()) {
            return false;
        }
        boolean creative = source.getEntity() instanceof Player p && p.getAbilities().instabuild && source.getDirectEntity() == p;
        if (!level().isClientSide && !isRemoved() && !creative && !isInvulnerableTo(source) && health() - amount * type().armor <= 0) {
            unplug();
            entityData.set(BURNING, true);
            fire = FIRE_TICKS;
            ejectPassengers();
            level().playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL, 0.8f, 1.6f);
            return true;
        }
        return super.hurt(source, amount);
    }

    /** Flammes entretenues autour de la voiture ; l'eau ne peut rien, la mousse étouffe. */
    private void batteryFire() {
        ServerLevel sl = (ServerLevel) level();
        fire--;
        if (fire % 15 == 0) {
            BlockPos p = blockPosition().offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
            if (level().getBlockState(p).isAir() && BaseFireBlock.canBePlacedAt(level(), p, net.minecraft.core.Direction.NORTH)) {
                level().setBlockAndUpdate(p, BaseFireBlock.getState(level(), p));
            }
            for (Entity e : sl.getEntities(this, getBoundingBox().inflate(1))) {
                e.igniteForSeconds(3);
            }
        }
        if (fire <= 0) {
            level().explode(this, getX(), getY() + 1, getZ(), 2.5f, Level.ExplosionInteraction.NONE);
            spawnAtLocation(new ItemStack(Items.IRON_INGOT, 2 + random.nextInt(3)));
            discard();
        }
    }

    /** La mousse éteint la batterie : il reste une épave récupérable. */
    public void quench() {
        if (!burning()) {
            return;
        }
        for (BlockPos p : BlockPos.betweenClosed(blockPosition().offset(-2, -1, -2), blockPosition().offset(2, 1, 2))) {
            if (level().getBlockState(p).getBlock() instanceof BaseFireBlock) {
                level().removeBlock(p.immutable(), false);
            }
        }
        ((ServerLevel) level()).sendParticles(ParticleTypes.CLOUD, getX(), getY() + 1, getZ(), 40, 1, 0.5, 1, 0.05);
        spawnAtLocation(new ItemStack(Items.IRON_INGOT, 4));
        spawnAtLocation(new ItemStack(Items.EMERALD, 2));
        discard();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(6);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setBattery(tag.contains("Battery") ? tag.getFloat("Battery") : 80);
        if (tag.contains("Charger")) {
            entityData.set(CHARGER, Optional.of(BlockPos.of(tag.getLong("Charger"))));
        }
        fire = tag.getInt("BatteryFire");
        entityData.set(BURNING, fire > 0);
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Battery", battery());
        charger().ifPresent(p -> tag.putLong("Charger", p.asLong()));
        tag.putInt("BatteryFire", fire);
    }
}
