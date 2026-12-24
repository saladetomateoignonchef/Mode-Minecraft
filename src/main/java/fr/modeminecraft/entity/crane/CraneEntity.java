package fr.modeminecraft.entity.crane;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Grue offshore hydraulique : tourelle tournante à contrepoids et cabine vitrée, flèche treillis de 17 blocs (15° à 75°),
 * treuil jusqu'à 25 blocs. Saisit conteneurs, caisses, fûts, matériel et petits véhicules ou bateaux ; la charge se balance
 * et ralentit la rotation selon son poids.
 */
public class CraneEntity extends Entity implements fr.modeminecraft.entity.cargo.PilotCrane {
    public static final float BOOM_LENGTH = 17f, PIVOT_Y = 2.4f, MAX_CABLE = 25f;

    private static final EntityDataAccessor<Float> TURRET = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> BOOM = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> CABLE = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<BlockState> LOAD = SynchedEntityData.defineId(CraneEntity.class, EntityDataSerializers.BLOCK_STATE);

    private CompoundTag loadTag;
    private int rotateInput, boomInput, winchInput, inputAge = 100;
    private float damage;
    /** Balancement latéral de la charge (calculé de la même façon des deux côtés à partir de la rotation). */
    private float swing, swingSpeed, lastTurret = Float.NaN;
    public float turretO, boomO, cableO, swingO;

    public CraneEntity(EntityType<? extends CraneEntity> type, Level level) {
        super(type, level);
    }

    public void setTurret(float yaw) {
        entityData.set(TURRET, yaw);
    }

    public float turret() {
        return entityData.get(TURRET);
    }

    public float boom() {
        return entityData.get(BOOM);
    }

    public float cable() {
        return entityData.get(CABLE);
    }

    public BlockState loadBlock() {
        return entityData.get(LOAD);
    }

    public float swing() {
        return swing;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(TURRET, 0f).define(BOOM, 45f).define(CABLE, 6f).define(LOAD, Blocks.AIR.defaultBlockState());
    }

    // ------------------------------------------------------------------ géométrie
    /** Bout de flèche, relatif au pied de la grue. */
    public static Vec3 boomTip(float turretYaw, float boom) {
        double yaw = Math.toRadians(turretYaw), a = Math.toRadians(boom);
        double out = Math.cos(a) * BOOM_LENGTH;
        return new Vec3(-Math.sin(yaw) * out, PIVOT_Y + Math.sin(a) * BOOM_LENGTH, Math.cos(yaw) * out);
    }

    /** Position du crochet dans le monde, balancement compris. */
    public Vec3 hook() {
        double yaw = Math.toRadians(turret());
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)).scale(swing * cable());
        return position().add(boomTip(turret(), boom())).add(side.x, -cable(), side.z);
    }

    // ------------------------------------------------------------------ passagers
    public Player operator() {
        for (Entity e : getPassengers()) {
            if (e instanceof Player p) {
                return p;
            }
        }
        return null;
    }

    private Entity loadEntity() {
        for (Entity e : getPassengers()) {
            if (!(e instanceof Player)) {
                return e;
            }
        }
        return null;
    }

    @Override
    protected boolean canAddPassenger(Entity e) {
        return e instanceof Player ? operator() == null : loadEntity() == null;
    }

    @Override
    protected void positionRider(Entity e, Entity.MoveFunction move) {
        if (!hasPassenger(e)) {
            return;
        }
        if (e instanceof Player) {
            double yaw = Math.toRadians(turret());
            double fx = -Math.sin(yaw), fz = Math.cos(yaw);
            double rx = fz, rz = -fx;                                              // vers la gauche de la tourelle : la cabine
            move.accept(e, getX() + rx * 0.9 + fx * 0.6, getY() + 1.55, getZ() + rz * 0.9 + fz * 0.6);
        } else {
            Vec3 h = hook();
            move.accept(e, h.x, h.y - e.getBbHeight() - 0.1, h.z);
            e.fallDistance = 0;
        }
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        double yaw = Math.toRadians(getYRot() + 90);
        return new Vec3(getX() - Math.sin(yaw) * 2.4, getY() + 0.2, getZ() + Math.cos(yaw) * 2.4);
    }

    // ------------------------------------------------------------------ commandes
    @Override
    public void input(int x, int z, int y, boolean grab) {
        rotateInput = Mth.clamp(x, -1, 1);                          // Q / D : la tourelle tourne
        boomInput = -Mth.clamp(z, -1, 1);                           // Z : la flèche s'abaisse et porte plus loin
        winchInput = Mth.clamp(y, -1, 1);                           // molette : treuil
        inputAge = 0;
        if (grab && operator() != null) {
            toggleGrab(operator());
        }
    }

    @Override
    public Vec3 loadBottom(float partial) {
        double yaw = Math.toRadians(Mth.rotLerp(partial, turretO, turret()));
        float c = Mth.lerp(partial, cableO, cable());
        Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)).scale(Mth.lerp(partial, swingO, swing) * c);
        Vec3 h = position().add(boomTip(Mth.rotLerp(partial, turretO, turret()), Mth.lerp(partial, boomO, boom()))).add(side.x, -c, side.z);
        Entity e = loadEntity();
        return h.add(0, e != null ? -e.getBbHeight() - 0.1 : loadBlock().isAir() ? -0.4 : -1.4, 0);
    }

    @Override
    public AABB loadBox(Vec3 at) {
        Entity e = loadEntity();
        if (e instanceof fr.modeminecraft.entity.cargo.CargoEntity c) {
            return c.footprint(at.x, at.y, at.z, c.getYRot());
        }
        double w = e != null ? e.getBbWidth() / 2 : loadBlock().isAir() ? 0.4 : 0.5;
        double h = e != null ? e.getBbHeight() : loadBlock().isAir() ? 0.4 : 1;
        return new AABB(at.x - w, at.y, at.z - w, at.x + w, at.y + h, at.z + w);
    }

    @Override
    public Entity heldLoad() {
        return loadEntity();
    }

    private float weight() {
        if (!loadBlock().isAir()) {
            return 1.2f;
        }
        Entity e = loadEntity();
        if (e instanceof VehicleEntity v) {
            return 1 + v.type().health / 60f;
        }
        return e == null ? 0 : e instanceof MilVehicleEntity ? 3 : 1;
    }

    @Override
    public void tick() {
        super.tick();
        turretO = turret();
        boomO = boom();
        cableO = cable();
        swingO = swing;
        if (!level().isClientSide) {
            if (++inputAge <= 3 && operator() != null) {
                float speed = 1.8f / (1 + weight() * 0.5f);
                if (rotateInput != 0) {
                    entityData.set(TURRET, turret() + rotateInput * speed);
                }
                if (boomInput != 0) {
                    entityData.set(BOOM, Mth.clamp(boom() + boomInput * 0.6f, 15f, 75f));
                }
                if (winchInput != 0) {
                    float next = Mth.clamp(cable() - winchInput * 0.2f, 1f, MAX_CABLE);
                    if (next < cable() || !grounded()) {
                        entityData.set(CABLE, next);
                    }
                }
                if ((rotateInput != 0 || boomInput != 0 || winchInput != 0) && tickCount % 12 == 0) {
                    level().playSound(null, blockPosition(), SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.4f, 0.5f);
                }
            }
            Player op = operator();
            if (op != null && tickCount % 10 == 0) {
                op.displayClientMessage(Component.translatable("message.modeminecraft.crane.status",
                        Math.round(boom()), Math.round(cable()),
                        Component.translatable(weight() > 0 ? "message.modeminecraft.crane.loaded" : "message.modeminecraft.crane.empty")), true);
            }
            setDeltaMovement(0, onGround() ? 0 : getDeltaMovement().y - 0.05, 0);
            move(net.minecraft.world.entity.MoverType.SELF, getDeltaMovement());
        }
        // balancement : la tourelle qui tourne lance la charge, qui revient en s'amortissant
        float yaw = turret();
        float turned = Float.isNaN(lastTurret) ? 0 : Mth.wrapDegrees(yaw - lastTurret);
        if (Math.abs(turned) > 6) {
            turned = 0;                                                  // tourelle repositionnée d'un coup : pas d'à-coup
        }
        lastTurret = yaw;
        swingSpeed += -swing * 0.04f - swingSpeed * 0.06f + turned * 0.0022f;
        swing = Mth.clamp(swing + swingSpeed, -0.35f, 0.35f);
    }

    /** La charge (ou le crochet) touche-t-elle déjà un sol ? */
    private boolean grounded() {
        Vec3 h = hook();
        Entity e = loadEntity();
        double below = e != null ? e.getBbHeight() + 0.35 : loadBlock().isAir() ? 0.4 : 1.25;
        return level().getBlockState(BlockPos.containing(h.x, h.y - below, h.z)).blocksMotion()
                || fr.modeminecraft.entity.cargo.PilotCrane.hitsCargo(this, loadBox(loadBottom(1)).move(0, -0.15, 0));
    }

    // ------------------------------------------------------------------ saisir / lâcher
    private static boolean loadable(Entity e) {
        if (e.isPassenger() || !e.getPassengers().isEmpty() || !e.isAlive()) {
            return false;
        }
        if (e instanceof MilVehicleEntity m) {
            MilType t = m.type();
            return t == MilType.RHIB || t == MilType.INTERCEPTOR_BOAT || t == MilType.EXPLOSIVE_USV;
        }
        return e instanceof VehicleEntity || e instanceof fr.modeminecraft.entity.cargo.CargoEntity || e instanceof Boat || e instanceof net.minecraft.world.entity.item.ItemEntity;
    }

    private static boolean loadable(Level level, BlockPos pos, BlockState s) {
        if (s.isAir() || s.getDestroySpeed(level, pos) < 0 || !s.getFluidState().isEmpty()) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof Container) {
            return true;
        }
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        for (String word : new String[]{"crate", "drum", "barrel", "container", "cargo", "pallet", "generator", "console", "server",
                "radio", "locker", "ammo"}) {
            if (id.contains(word)) {
                return true;
            }
        }
        return false;
    }

    public void toggleGrab(Player p) {
        Entity held = loadEntity();
        if (held != null) {
            Vec3 h = hook();
            double y = h.y - held.getBbHeight() - 0.1;
            held.stopRiding();
            held.setPos(h.x, y, h.z);
            say(p, "released", ChatFormatting.GREEN);
        } else if (!loadBlock().isAir()) {
            say(p, releaseBlock() ? "released" : "blocked", ChatFormatting.GREEN);
        } else if (grabEntity()) {
            say(p, "grabbed", ChatFormatting.GOLD);
        } else if (grabBlock()) {
            say(p, "grabbed", ChatFormatting.GOLD);
        } else {
            say(p, "nothing", ChatFormatting.GRAY);
            return;
        }
        level().playSound(null, BlockPos.containing(hook()), SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 2f, 0.6f);
    }

    private static void say(Player p, String key, ChatFormatting style) {
        p.displayClientMessage(Component.translatable("message.modeminecraft.crane." + key).withStyle(style), true);
    }

    private boolean grabEntity() {
        Vec3 h = hook();
        AABB reach = new AABB(h.x - 1.8, h.y - 3.5, h.z - 1.8, h.x + 1.8, h.y + 0.8, h.z + 1.8);
        Entity best = null;
        for (Entity e : level().getEntities(this, reach, CraneEntity::loadable)) {
            if (best == null || e.distanceToSqr(h) < best.distanceToSqr(h)) {
                best = e;
            }
        }
        return best != null && best.startRiding(this, true);
    }

    private boolean grabBlock() {
        Vec3 h = hook();
        for (int dy = 0; dy <= 2; dy++) {
            BlockPos pos = BlockPos.containing(h.x, h.y - dy - 0.3, h.z);
            BlockState s = level().getBlockState(pos);
            if (loadable(level(), pos, s)) {
                BlockEntity be = level().getBlockEntity(pos);
                loadTag = be == null ? null : be.saveWithFullMetadata(level().registryAccess());
                level().removeBlockEntity(pos);                                    // sinon le contenu tomberait à terre
                level().setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
                entityData.set(LOAD, s);
                return true;
            }
            if (s.blocksMotion()) {
                break;
            }
        }
        return false;
    }

    /** Pose la charge sous le crochet (elle descend jusqu'au sol ou à la surface de l'eau). */
    private boolean releaseBlock() {
        Vec3 h = hook();
        BlockPos pos = BlockPos.containing(h.x, h.y - 0.7, h.z);
        for (int i = 0; i < 4 && !level().getBlockState(pos).canBeReplaced(); i++) {
            pos = pos.above();
        }
        for (int i = 0; i < 48 && pos.getY() > level().getMinBuildHeight() + 1; i++) {
            BlockState below = level().getBlockState(pos.below());
            if (!below.canBeReplaced() || !below.getFluidState().isEmpty()) {
                break;
            }
            pos = pos.below();
        }
        if (!level().getBlockState(pos).canBeReplaced()) {
            return false;
        }
        level().setBlock(pos, loadBlock(), Block.UPDATE_ALL);
        BlockEntity be = level().getBlockEntity(pos);
        if (be != null && loadTag != null) {
            be.loadWithComponents(loadTag, level().registryAccess());
            be.setChanged();
        }
        entityData.set(LOAD, Blocks.AIR.defaultBlockState());
        loadTag = null;
        return true;
    }

    // ------------------------------------------------------------------ interactions
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (player.isShiftKeyDown() && player.getItemInHand(hand).isEmpty() && getPassengers().isEmpty() && loadBlock().isAir()) {
            if (!level().isClientSide) {
                if (!player.addItem(new ItemStack(ModItems.OFFSHORE_CRANE.get()))) {
                    spawnAtLocation(new ItemStack(ModItems.OFFSHORE_CRANE.get()));
                }
                discard();
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (operator() != null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            player.startRiding(this);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isRemoved() || level().isClientSide || source.getEntity() != null && hasPassenger(source.getEntity())) {
            return false;
        }
        damage += amount;
        boolean creative = source.getEntity() instanceof Player p && p.isCreative();
        if (creative || damage > 80) {
            if (!loadBlock().isAir()) {
                releaseBlock();
            }
            ejectPassengers();
            if (!creative) {
                spawnAtLocation(new ItemStack(ModItems.OFFSHORE_CRANE.get()));
            }
            discard();
        }
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(BOOM_LENGTH + 2, BOOM_LENGTH + MAX_CABLE, BOOM_LENGTH + 2);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 160 * 160;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(TURRET, tag.getFloat("Turret"));
        entityData.set(BOOM, tag.contains("Boom") ? tag.getFloat("Boom") : 45f);
        entityData.set(CABLE, tag.contains("Cable") ? tag.getFloat("Cable") : 6f);
        if (tag.contains("Load")) {
            entityData.set(LOAD, NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("Load")));
        }
        loadTag = tag.contains("LoadData") ? tag.getCompound("LoadData") : null;
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putFloat("Turret", turret());
        tag.putFloat("Boom", boom());
        tag.putFloat("Cable", cable());
        if (!loadBlock().isAir()) {
            tag.put("Load", NbtUtils.writeBlockState(loadBlock()));
        }
        if (loadTag != null) {
            tag.put("LoadData", loadTag);
        }
    }
}
