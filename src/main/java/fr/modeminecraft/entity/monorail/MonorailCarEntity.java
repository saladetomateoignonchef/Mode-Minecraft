package fr.modeminecraft.entity.monorail;

import fr.modeminecraft.entity.military.MilGeometry;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Une voiture du monorail (4 par rame : tête, deux voitures, queue). Elle roule seule sur la boucle selon l'horaire de
 * {@link MonorailLine} ; on monte par clic droit à l'arrêt, portes ouvertes. Elle n'est pas sauvegardée :
 * {@link MonorailManager} la remet en place quand un joueur approche.
 */
public class MonorailCarEntity extends Entity {
    public static final int CARS = 4;
    /** Distance entre les milieux de deux voitures, demi-écartement des bogies. */
    private static final double SPACING = 10.6, BOGIE = 3.4;                  // caisses de 10 m à l'échelle 1:1

    private static final EntityDataAccessor<Integer> INDEX = SynchedEntityData.defineId(MonorailCarEntity.class, EntityDataSerializers.INT);
    /** Centre de la boucle ; y = dessus de la poutre. */
    private static final EntityDataAccessor<BlockPos> ORIGIN = SynchedEntityData.defineId(MonorailCarEntity.class, EntityDataSerializers.BLOCK_POS);

    /** Horloge du client, lissée : celle du monde y est recalée toutes les secondes et ferait des à-coups. */
    private double clock = Double.NaN;

    public MonorailCarEntity(EntityType<? extends MonorailCarEntity> type, Level level) {
        super(type, level);
        noCulling = true;
        noPhysics = true;
    }

    static MonorailCarEntity create(Level level, BlockPos origin, int index) {
        MonorailCarEntity e = new MonorailCarEntity(ModEntities.MONORAIL_CAR.get(), level);
        e.entityData.set(INDEX, index);
        e.entityData.set(ORIGIN, origin);
        e.place(level.getGameTime());
        return e;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(INDEX, 0).define(ORIGIN, BlockPos.ZERO);
    }

    public int index() {
        return entityData.get(INDEX);
    }

    /** Voiture de tête ou de queue (nez profilé). */
    public boolean isHead() {
        return index() == 0 || index() == CARS - 1;
    }

    public String modelId() {
        return isHead() ? "monorail_head" : "monorail_car";
    }

    /** Heure de l'horaire, au fil des images. */
    public double time(float partial) {
        return (level().isClientSide && !Double.isNaN(clock) ? clock : level().getGameTime()) + partial;
    }

    /** Position et direction à l'instant donné. */
    public void place(double time) {
        BlockPos o = entityData.get(ORIGIN);
        double s = MonorailLine.position(time) + ((CARS - 1) / 2.0 - index()) * SPACING;
        double[] front = MonorailLine.point(s + BOGIE), rear = MonorailLine.point(s - BOGIE);
        setPos(o.getX() + (front[0] + rear[0]) / 2, o.getY(), o.getZ() + (front[1] + rear[1]) / 2);
        setYRot((float) Mth.atan2(-(front[0] - rear[0]), front[1] - rear[1]) * Mth.RAD_TO_DEG);
    }

    @Override
    public void tick() {
        super.tick();
        long now = level().getGameTime();
        if (level().isClientSide) {
            clock = Double.isNaN(clock) || Math.abs(clock + 1 - now) > 10 ? now : clock + 1 + (now - clock - 1) * 0.05;
            place(clock);
            return;
        }
        place(now);
        if (index() == 1) {                                                   // carillon des portes
            long phase = now % MonorailLine.LEG;
            if (phase == 10 || phase == MonorailLine.DWELL - 30) {
                level().playSound(null, getX(), getY() + 1, getZ(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 2f,
                        phase == 10 ? 1.2f : 0.8f);
            }
        }
    }

    public boolean moving() {
        return MonorailLine.speed(time(0)) > 0.02;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        // chaque client calcule lui-même la position : les paquets du serveur sont ignorés
    }

    // ------------------------------------------------------------------ voyageurs
    private float[][] seats() {
        return MilGeometry.get(modelId()).seats();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return getPassengers().size() < seats().length;
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return null;
    }

    @Override
    protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (!hasPassenger(passenger)) {
            return;
        }
        float[][] seats = seats();
        float[] o = seats[Math.min(getPassengers().indexOf(passenger), seats.length - 1)];
        double turn = index() == CARS - 1 ? -1 : 1;                           // voiture de queue retournée
        double rad = Math.toRadians(getYRot()), fx = -Math.sin(rad), fz = Math.cos(rad);
        double fwd = o[0] * turn, right = o[2] * turn;
        move.accept(passenger, getX() + fx * fwd - fz * right, getY() + o[1] - 0.6, getZ() + fz * fwd + fx * right);
    }

    /** Sur le quai, à côté de la voiture (le quai est au nord des côtés nord et sud, à l'ouest des côtés est et ouest). */
    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (moving()) {
            return super.getDismountLocationForPassenger(passenger);
        }
        boolean eastWest = MonorailLine.station(MonorailLine.position(time(0))) % 2 == 1;
        return new Vec3(eastWest ? getX() - 4 : passenger.getX(), getY() + 0.05, eastWest ? passenger.getZ() : getZ() - 4);
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) {
            return InteractionResult.PASS;
        }
        if (level().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        String problem = moving() ? "moving" : MonorailLine.doors(time(0)) <= 0 ? "doors_closed"
                : getPassengers().size() >= seats().length ? "full" : null;
        if (problem != null) {
            player.displayClientMessage(Component.translatable("message.modeminecraft.train." + problem), true);
        } else {
            player.startRiding(this);
        }
        return InteractionResult.CONSUME;
    }

    // ------------------------------------------------------------------ divers
    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public boolean fireImmune() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return false;
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double d) {
        return d < 256 * 256;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
