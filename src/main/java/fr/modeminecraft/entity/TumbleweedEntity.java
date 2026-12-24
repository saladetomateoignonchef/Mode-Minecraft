package fr.modeminecraft.entity;

import fr.modeminecraft.client.nature.NatureClock;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Virevoltant : une boule de broussaille qui roule et rebondit dans le sens du vent, puis s'évanouit. */
public class TumbleweedEntity extends Entity {
    public TumbleweedEntity(EntityType<? extends TumbleweedEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            return;
        }
        double wind = NatureClock.windAngle(level().getDayTime());
        double force = 0.14 + 0.12 * NatureClock.sandstorm(level().getDayTime());
        Vec3 dm = getDeltaMovement();
        double vy = dm.y - 0.04;
        if (onGround()) {
            vy = random.nextInt(14) == 0 ? 0.28 : 0;                    // petits bonds sur les cailloux
        }
        if (horizontalCollision) {
            vy = 0.3;                                                   // franchit la marche
        }
        setDeltaMovement(Math.cos(wind) * force, vy, Math.sin(wind) * force);
        move(MoverType.SELF, getDeltaMovement());
        hasImpulse = true;
        if (tickCount > 500 || isInWater()) {
            discard();
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }
}
