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
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Portiques pilotables à l'échelle 1:1.
 * <ul>
 * <li>Portique à conteneurs : quatre pieds sur rails le long du quai, flèche au-dessus de l'eau, chariot et cabine
 * suspendue (on y monte par l'ascenseur d'un pied), palonnier à câbles qui verrouille les conteneurs.</li>
 * <li>Pont roulant de hangar : poutre sur chemins de roulement, palan, boîtier pendant que l'on saisit au sol.</li>
 * </ul>
 * Repère local : « avant » = direction de la flèche (ou des rails du pont), « droite » = perpendiculaire.
 */
public class GantryEntity extends Entity implements PilotCrane, CargoPart.Owner {
    public enum Kind { PORT, BRIDGE }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.INT);
    /** Hauteur de la poutre au-dessus du point d'ancrage. */
    private static final EntityDataAccessor<Float> HEIGHT = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.FLOAT);
    /** Demi-portée de la poutre (pont roulant) ou demi-écartement des pieds (portique). */
    private static final EntityDataAccessor<Float> SPAN = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.FLOAT);
    /** Demi-course des rails. */
    private static final EntityDataAccessor<Float> TRAVEL = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OFF_X = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> OFF_Z = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CABLE = SynchedEntityData.defineId(GantryEntity.class, EntityDataSerializers.FLOAT);

    /** Flèche du portique : arrière et avant (au-dessus de l'eau), par rapport à l'axe des pieds. */
    public static final float BOOM_BACK = -12f, BOOM_FRONT = 22f, LEG_Z = 4.5f;

    public float offXO, offZO, cableO;
    private int inX, inZ, inY, inputAge = 100;
    private float damage;
    private final CargoPart<GantryEntity>[] parts;

    @SuppressWarnings("unchecked")
    public GantryEntity(EntityType<? extends GantryEntity> type, Level level) {
        super(type, level);
        parts = new CargoPart[5];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new CargoPart<>(this);
        }
        setId(Entity.ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        noPhysics = true;
        setNoGravity(true);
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

    public void setup(Kind kind, float yaw, float height, float span, float travel) {
        entityData.set(KIND, kind.ordinal());
        entityData.set(HEIGHT, height);
        entityData.set(SPAN, span);
        entityData.set(TRAVEL, travel);
        entityData.set(CABLE, kind == Kind.PORT ? height * 0.35f : 2f);
        setYRot(yaw);
        yRotO = yaw;
        layout();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0).define(HEIGHT, 20f).define(SPAN, 5.5f).define(TRAVEL, 14f).define(OFF_X, 0f).define(OFF_Z, 8f).define(CABLE, 6f);
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public float height() {
        return entityData.get(HEIGHT);
    }

    public float span() {
        return entityData.get(SPAN);
    }

    public float travel() {
        return entityData.get(TRAVEL);
    }

    public float offX() {
        return entityData.get(OFF_X);
    }

    public float offZ() {
        return entityData.get(OFF_Z);
    }

    public float cable() {
        return entityData.get(CABLE);
    }

    private boolean port() {
        return kind() == Kind.PORT;
    }

    /** Point du repère du portique (droite, haut, avant) dans le monde. */
    public Vec3 local(double right, double up, double ahead) {
        double r = Math.toRadians(getYRot());
        double fx = -Math.sin(r), fz = Math.cos(r);
        return new Vec3(getX() + fx * ahead - fz * right, getY() + up, getZ() + fz * ahead + fx * right);
    }

    /** Position du chariot : (droite, avant) dans le repère local. */
    private float[] trolley(float partial) {
        float x = Mth.lerp(partial, offXO, offX()), z = Mth.lerp(partial, offZO, offZ());
        return new float[]{x, z};
    }

    /** Bas du palonnier ou du crochet, sans la charge. */
    public Vec3 spreader(float partial) {
        float[] t = trolley(partial);
        return local(t[0], height() - 1.2 - Mth.lerp(partial, cableO, cable()), t[1]);
    }

    @Override
    public Entity heldLoad() {
        for (Entity e : getPassengers()) {
            if (!(e instanceof Player)) {
                return e;
            }
        }
        return null;
    }

    @Override
    public Vec3 loadBottom(float partial) {
        Vec3 s = spreader(partial);
        Entity held = heldLoad();
        return held == null ? s.add(0, -0.3, 0) : s.add(0, -height(held), 0);
    }

    private static double height(Entity e) {
        return e instanceof CargoEntity c ? c.kind().height : e.getBbHeight();
    }

    @Override
    public AABB loadBox(Vec3 at) {
        Entity held = heldLoad();
        if (held instanceof CargoEntity c) {
            return c.footprint(at.x, at.y, at.z, c.getYRot());
        }
        double h = held == null ? 0.4 : held.getBbHeight(), w = held == null ? 0.5 : held.getBbWidth() / 2;
        return new AABB(at.x - w, at.y, at.z - w, at.x + w, at.y + h, at.z + w);
    }

    @Override
    public Player operator() {
        for (Entity e : getPassengers()) {
            if (e instanceof Player p) {
                return p;
            }
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return e instanceof Player ? operator() == null : heldLoad() == null;
    }

    /** Siège du grutier : cabine suspendue sous le chariot, ou à côté du boîtier pendant. */
    private Vec3 seat(float partial) {
        float[] t = trolley(partial);
        return port() ? local(t[0], height() - 3.6, t[1] - 2.2) : local(t[0] + 1.1, 0.02, t[1] - 0.4);
    }

    @Override
    protected void positionRider(Entity e, Entity.MoveFunction move) {
        if (!hasPassenger(e)) {
            return;
        }
        if (e instanceof Player) {
            Vec3 s = seat(1);
            move.accept(e, s.x, s.y, s.z);
            e.fallDistance = 0;
        } else {
            Vec3 h = spreader(1);
            e.setYRot(getYRot() + (port() ? 90 : 0));                      // les conteneurs longent le quai
            move.accept(e, h.x, h.y - height(e), h.z);
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        if (!port()) {
            return seat(1);
        }
        return local(offX() + span() + 1.4, 0.05, LEG_Z);                  // au pied de l'ascenseur
    }

    // ------------------------------------------------------------------ boucle
    @Override
    public void input(int x, int z, int y, boolean grab) {
        inX = Mth.clamp(x, -1, 1);
        inZ = Mth.clamp(z, -1, 1);
        inY = Mth.clamp(y, -1, 1);
        inputAge = 0;
        if (grab && operator() != null) {
            toggleGrab(operator());
        }
    }

    @Override
    public void tick() {
        super.tick();
        offXO = offX();
        offZO = offZ();
        cableO = cable();
        if (!level().isClientSide) {
            drive();
        }
        layout();
    }

    private void drive() {
        if (++inputAge > 3 || operator() == null) {
            return;
        }
        float slow = heldLoad() == null ? 1f : 0.65f;
        boolean moved = false;
        if (inX != 0) {
            float limit = port() ? travel() : span() - 1.2f;
            float next = Mth.clamp(offX() + inX * (port() ? 0.12f : 0.14f) * slow, -limit, limit);
            moved |= tryMove(OFF_X, next);
        }
        if (inZ != 0) {
            float next = offZ() + inZ * 0.16f * slow;
            next = port() ? Mth.clamp(next, BOOM_BACK + 1.5f, BOOM_FRONT - 1f) : Mth.clamp(next, -travel(), travel());
            moved |= tryMove(OFF_Z, next);
        }
        if (inY != 0) {
            float max = port() ? height() + 8 : height() - 1.7f;           // sur le quai, le câble descend jusqu'à l'eau
            moved |= tryMove(CABLE, Mth.clamp(cable() - inY * 0.18f, 0.4f, max));
        }
        if (moved && tickCount % 10 == 0) {
            Vec3 s = spreader(1);
            level().playSound(null, s.x, s.y, s.z, Audio.event("crane.hydraulic"), SoundSource.BLOCKS, 1.6f, inY != 0 ? 1.15f : 0.9f);
        }
    }

    /** Applique un mouvement sauf s'il enfonce la charge (ou le crochet) dans un obstacle. */
    private boolean tryMove(EntityDataAccessor<Float> key, float value) {
        float old = entityData.get(key);
        if (old == value) {
            return false;
        }
        boolean wasFree = free();
        entityData.set(key, value);
        cableO = cable();
        if (wasFree && !free()) {
            entityData.set(key, old);
            return false;
        }
        return true;
    }

    private boolean free() {
        offXO = offX();
        offZO = offZ();
        cableO = cable();
        Vec3 bottom = loadBottom(1);
        AABB box = loadBox(bottom).deflate(0.12, 0.06, 0.12);
        return level().noBlockCollision(this, box) && !PilotCrane.hitsCargo(this, box);
    }

    /** Pieds (ou boîtier pendant) cliquables et solides. */
    private void layout() {
        float x = offX(), z = offZ();
        for (CargoPart<GantryEntity> p : parts) {
            p.shape(0, 0, false);
        }
        if (port()) {
            int i = 0;
            for (double right : new double[]{-span(), span()}) {
                for (double ahead : new double[]{-LEG_Z, LEG_Z}) {
                    Vec3 at = local(x + right, 0, ahead);
                    parts[i].shape(1.1f, height(), true);
                    parts[i++].move(at.x, at.y, at.z);
                }
            }
        } else {
            Vec3 at = local(x, 1.0, z);
            parts[0].shape(0.45f, 0.7f, false);
            parts[0].move(at.x, at.y, at.z);
        }
    }

    // ------------------------------------------------------------------ saisir / lâcher
    private void toggleGrab(Player p) {
        Entity held = heldLoad();
        Vec3 h = spreader(1);
        if (held != null) {
            Landing l = PilotCrane.landing(this, 1);
            double gap = loadBottom(1).y - l.point().y;
            if (!l.clear()) {
                say(p, "blocked", ChatFormatting.RED);
                return;
            }
            if (gap > 1.3) {
                say(p, "too_high", ChatFormatting.YELLOW);
                return;
            }
            double y = l.point().y;
            float yaw = held.getYRot();
            held.stopRiding();
            held.moveTo(h.x, y, h.z, yaw, 0);
            if (held instanceof CargoEntity c) {
                c.settle();
            }
            say(p, "released", ChatFormatting.GREEN);
        } else if (grab(h)) {
            say(p, "grabbed", ChatFormatting.GOLD);
        } else {
            say(p, "nothing", ChatFormatting.GRAY);
            return;
        }
        level().playSound(null, h.x, h.y, h.z, Audio.event("crane.lock"), SoundSource.BLOCKS, 2f, 1f);
    }

    private boolean grab(Vec3 h) {
        AABB reach = new AABB(h.x - 1, h.y - 1.6, h.z - 1, h.x + 1, h.y + 0.6, h.z + 1);
        CargoEntity best = null;
        for (CargoEntity c : level().getEntitiesOfClass(CargoEntity.class, reach.inflate(7), e -> !e.isPassenger())) {
            if (c.footprint(c.getX(), c.getY(), c.getZ(), c.getYRot()).intersects(reach)
                    && (best == null || c.distanceToSqr(h) < best.distanceToSqr(h))) {
                best = c;
            }
        }
        if (best == null) {                                                    // une caisse du décor
            for (int dy = 0; dy <= 2 && best == null; dy++) {
                BlockPos pos = BlockPos.containing(h.x, h.y - dy - 0.3, h.z);
                var s = level().getBlockState(pos);
                if (CargoEntity.liftable(level(), pos, s)) {
                    best = CargoEntity.fromBlock((ServerLevel) level(), pos);
                } else if (s.blocksMotion()) {
                    break;
                }
            }
        }
        return best != null && best.startRiding(this, true);
    }

    private static void say(Player p, String key, ChatFormatting style) {
        p.displayClientMessage(Component.translatable("message.modeminecraft.crane." + key).withStyle(style), true);
    }

    // ------------------------------------------------------------------ interactions
    @Override
    public InteractionResult clickPart(Player player, Vec3 world, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || operator() != null || player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            player.startRiding(this);
            if (port()) {
                level().playSound(null, getX(), getY() + 2, getZ(), Audio.event("crane.lift"), SoundSource.BLOCKS, 1.2f, 1f);
            }
            player.displayClientMessage(Component.translatable("message.modeminecraft.crane.controls").withStyle(ChatFormatting.AQUA), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || !(source.getEntity() instanceof Player p) || hasPassenger(p)) {
            return false;
        }
        damage += amount;
        if (p.isCreative() && p.isShiftKeyDown() || damage > 120) {          // Maj + coup en créatif : pas d'accident
            Entity held = heldLoad();
            ejectPassengers();
            if (held instanceof CargoEntity c) {
                c.settle();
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
        return new ItemStack(port() ? ModItems.PORT_GANTRY.get() : ModItems.BRIDGE_CRANE.get());
    }

    @Override
    public boolean isPickable() {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        double r = Math.max(Math.max(span(), travel()), BOOM_FRONT) + 16;
        return getBoundingBox().inflate(r, height() + 6, r);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 220 * 220;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getInt("Kind"));
        entityData.set(HEIGHT, tag.getFloat("Height"));
        entityData.set(SPAN, tag.getFloat("Span"));
        entityData.set(TRAVEL, tag.getFloat("Travel"));
        entityData.set(OFF_X, tag.getFloat("OffX"));
        entityData.set(OFF_Z, tag.getFloat("OffZ"));
        entityData.set(CABLE, tag.getFloat("Cable"));
        offXO = offX();
        offZO = offZ();
        cableO = cable();
        layout();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", kind().ordinal());
        tag.putFloat("Height", height());
        tag.putFloat("Span", span());
        tag.putFloat("Travel", travel());
        tag.putFloat("OffX", offX());
        tag.putFloat("OffZ", offZ());
        tag.putFloat("Cable", cable());
    }
}
