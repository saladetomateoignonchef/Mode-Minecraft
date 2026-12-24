package fr.modeminecraft.entity.cargo;

import fr.modeminecraft.audio.Audio;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * Charge manutentionnable à l'échelle 1:1 : palette de fret, conteneur 20 ou 40 pieds (portes ouvrables, intérieur
 * fouillable) ou caisse soulevée d'un décor. Les grues et le chariot élévateur la portent comme passager.
 */
public class CargoEntity extends Entity implements Container, CargoPart.Owner {
    public enum Kind {
        PALLET(1.2f, 1.2f, 1.15f, 27),
        CONTAINER_20(2.44f, 6.06f, 2.59f, 27),
        CONTAINER_40(2.44f, 12.19f, 2.59f, 54),
        BLOCK(1f, 1f, 1f, 0);

        public final float width, length, height;
        public final int slots;

        Kind(float width, float length, float height, int slots) {
            this.width = width;
            this.length = length;
            this.height = height;
            this.slots = slots;
        }

        public boolean container() {
            return this == CONTAINER_20 || this == CONTAINER_40;
        }
    }

    private static final EntityDataAccessor<Integer> KIND = SynchedEntityData.defineId(CargoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> COLOR = SynchedEntityData.defineId(CargoEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> OPEN = SynchedEntityData.defineId(CargoEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockState> STATE = SynchedEntityData.defineId(CargoEntity.class, EntityDataSerializers.BLOCK_STATE);

    private NonNullList<ItemStack> items = NonNullList.withSize(54, ItemStack.EMPTY);
    private String loot = "";
    private CompoundTag blockTag;
    private int openCount;
    /** Ouverture des portes (0 à 1), côté client. */
    public float doors, doorsO;
    private final CargoPart<CargoEntity>[] parts;
    private int lerpSteps;
    private double lerpX, lerpY, lerpZ;
    private float lerpYaw;

    @SuppressWarnings("unchecked")
    public CargoEntity(EntityType<? extends CargoEntity> type, Level level) {
        super(type, level);
        parts = new CargoPart[5];
        for (int i = 0; i < parts.length; i++) {
            parts[i] = new CargoPart<>(this);
        }
        setId(Entity.ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        blocksBuilding = true;
        layout();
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

    public void setup(Kind kind, int color, float yaw, String lootTable) {
        entityData.set(KIND, kind.ordinal());
        entityData.set(COLOR, color);
        loot = lootTable == null ? "" : lootTable;
        setYRot(yaw);
        yRotO = yaw;
        refreshDimensions();
        layout();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder b) {
        b.define(KIND, 0).define(COLOR, 0).define(OPEN, false).define(STATE, Blocks.AIR.defaultBlockState());
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (KIND.equals(key)) {
            refreshDimensions();
            layout();
        }
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    public int color() {
        return entityData.get(COLOR);
    }

    public boolean open() {
        return entityData.get(OPEN);
    }

    public BlockState blockState() {
        return entityData.get(STATE);
    }

    @Override
    public net.minecraft.world.entity.EntityDimensions getDimensions(net.minecraft.world.entity.Pose pose) {
        Kind k = kind();
        return net.minecraft.world.entity.EntityDimensions.scalable(k.width, k.height);
    }

    /** Les morceaux couvrent toute la longueur d'un conteneur. */
    private void layout() {
        Kind k = kind();
        double[] at = k == Kind.CONTAINER_40 ? new double[]{-4.87, -2.44, 0, 2.44, 4.87}
                : k == Kind.CONTAINER_20 ? new double[]{-1.81, 1.81} : new double[0];
        double r = Math.toRadians(getYRot());
        for (int i = 0; i < parts.length; i++) {
            boolean on = i < at.length;
            parts[i].shape(on ? k.width : 0, on ? k.height : 0, true);
            double d = on ? at[i] : 0;
            parts[i].move(getX() - Math.sin(r) * d, getY(), getZ() + Math.cos(r) * d);
        }
    }

    /** Emprise au sol (x, z) de la charge selon son orientation. */
    public AABB footprint(double x, double y, double z, float yaw) {
        Kind k = kind();
        double r = Math.toRadians(yaw), c = Math.abs(Math.cos(r)), s = Math.abs(Math.sin(r));
        double hx = (k.width * c + k.length * s) / 2, hz = (k.width * s + k.length * c) / 2;
        return new AABB(x - hx, y, z - hz, x + hx, y + k.height, z + hz);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(kind().length / 2 + 1);
    }

    @Override
    public void tick() {
        super.tick();
        if (!isPassenger()) {
            if (!level().isClientSide) {
                double vy = onGround() ? -0.02 : Math.max(-1.5, getDeltaMovement().y - 0.05);
                setDeltaMovement(0, vy, 0);
                move(MoverType.SELF, getDeltaMovement());
            } else if (lerpSteps > 0) {
                double f = 1.0 / lerpSteps;
                setPos(getX() + (lerpX - getX()) * f, getY() + (lerpY - getY()) * f, getZ() + (lerpZ - getZ()) * f);
                setYRot(getYRot() + Mth.wrapDegrees(lerpYaw - getYRot()) * (float) f);
                lerpSteps--;
            }
        }
        layout();
        if (level().isClientSide) {
            doorsO = doors;
            doors = Mth.clamp(doors + (open() ? 0.07f : -0.07f), 0, 1);
        } else if (open() && tickCount % 20 == 0 && level().players().stream().noneMatch(p -> p.containerMenu instanceof ChestMenu m
                && m.getContainer() == this)) {
            close();
        }
    }

    @Override
    public void rideTick() {
        super.rideTick();
        layout();
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps) {
        lerpX = x;
        lerpY = y;
        lerpZ = z;
        lerpYaw = yaw;
        lerpSteps = Math.max(1, steps);
    }

    // ------------------------------------------------------------------ caisses de décor
    /** Un décor que l'on peut soulever : caisse, fût, palette, matériel. */
    public static boolean liftable(Level level, BlockPos pos, BlockState s) {
        if (s.isAir() || s.getDestroySpeed(level, pos) < 0 || !s.getFluidState().isEmpty()) {
            return false;
        }
        if (level.getBlockEntity(pos) instanceof Container) {
            return true;
        }
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        for (String word : new String[]{"crate", "drum", "barrel", "cargo", "pallet", "generator", "console", "server",
                "radio", "locker", "ammo", "sack", "tank"}) {
            if (id.contains(word)) {
                return true;
            }
        }
        return false;
    }

    /** Détache un bloc du décor pour en faire une charge (son contenu suit). */
    public static CargoEntity fromBlock(ServerLevel level, BlockPos pos) {
        BlockState s = level.getBlockState(pos);
        CargoEntity c = CargoRegistry.CARGO.get().create(level);
        if (c == null) {
            return null;
        }
        BlockEntity be = level.getBlockEntity(pos);
        c.blockTag = be == null ? null : be.saveWithFullMetadata(level.registryAccess());
        level.removeBlockEntity(pos);                                          // sinon le contenu tomberait à terre
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        c.setPos(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        c.setup(Kind.BLOCK, 0, 0, null);
        c.entityData.set(STATE, s);
        level.addFreshEntity(c);
        return c;
    }

    /** Une caisse de décor redevient un bloc là où elle est posée ; les autres charges restent telles quelles. */
    public void settle() {
        if (kind() != Kind.BLOCK || level().isClientSide) {
            return;
        }
        BlockPos pos = BlockPos.containing(getX(), getY() + 0.3, getZ());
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
            return;                                                             // pas de place : la caisse reste en charge libre
        }
        level().setBlock(pos, blockState(), Block.UPDATE_ALL);
        BlockEntity be = level().getBlockEntity(pos);
        if (be != null && blockTag != null) {
            be.loadWithComponents(blockTag, level().registryAccess());
            be.setChanged();
        }
        discard();
    }

    // ------------------------------------------------------------------ interactions
    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        return clickPart(player, position(), hand);
    }

    @Override
    public InteractionResult clickPart(Player player, Vec3 world, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND || kind().slots == 0 || isPassenger()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            unpack();
            entityData.set(OPEN, true);
            if (kind().container()) {
                level().playSound(null, getX(), getY() + 1, getZ(), Audio.event("crane.container_door"), SoundSource.BLOCKS, 1.4f, 1f);
            }
            int rows = kind().slots / 9;
            player.openMenu(new SimpleMenuProvider((id, inv, p) -> rows == 6 ? ChestMenu.sixRows(id, inv, this) : ChestMenu.threeRows(id, inv, this),
                    Component.translatable("entity.modeminecraft.cargo." + kind().name().toLowerCase(java.util.Locale.ROOT))));
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void close() {
        entityData.set(OPEN, false);
        if (kind().container()) {
            level().playSound(null, getX(), getY() + 1, getZ(), Audio.event("crane.container_door"), SoundSource.BLOCKS, 1.2f, 0.85f);
        }
    }

    /** Tire le butin au premier accès. */
    private void unpack() {
        if (loot.isEmpty() || !(level() instanceof ServerLevel server)) {
            return;
        }
        LootTable table = server.getServer().reloadableRegistries().getLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath("modeminecraft", "chests/" + loot)));
        loot = "";
        table.fill(this, new LootParams.Builder(server).withParameter(LootContextParams.ORIGIN, position())
                .create(LootContextParamSets.CHEST), random.nextLong());
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level().isClientSide || isRemoved() || isInvulnerableTo(source)) {
            return false;
        }
        if (!(source.getEntity() instanceof Player p) || source.getDirectEntity() != p) {
            return false;                                                       // l'acier encaisse explosions et balles
        }
        if (!p.getAbilities().instabuild && !p.isShiftKeyDown()) {
            return false;
        }
        unpack();
        for (ItemStack s : items) {
            if (!s.isEmpty()) {
                spawnAtLocation(s.copy());
            }
        }
        if (kind() == Kind.BLOCK) {
            settle();
        } else if (!p.getAbilities().instabuild) {
            spawnAtLocation(getPickResult());
        }
        discard();
        return true;
    }

    @Override
    public ItemStack getPickResult() {
        return switch (kind()) {
            case PALLET -> new ItemStack(ModItems.CARGO_PALLET.get());
            case CONTAINER_20 -> new ItemStack(ModItems.CONTAINER_20.get());
            case CONTAINER_40 -> new ItemStack(ModItems.CONTAINER_40.get());
            case BLOCK -> new ItemStack(blockState().getBlock());
        };
    }

    @Override
    public boolean isPickable() {
        return !isRemoved() && !isPassenger();
    }

    @Override
    public boolean canBeCollidedWith() {
        return !isPassenger();
    }

    @Override
    public boolean canCollideWith(Entity e) {
        return !(e instanceof PartEntity<?> part && part.getParent() == this) && super.canCollideWith(e);
    }

    // ------------------------------------------------------------------ inventaire
    @Override
    public int getContainerSize() {
        return Math.max(27, kind().slots);
    }

    @Override
    public boolean isEmpty() {
        return items.stream().allMatch(ItemStack::isEmpty);
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int count) {
        return ContainerHelper.removeItem(items, slot, count);
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
    }

    @Override
    public void setChanged() {
    }

    @Override
    public boolean stillValid(Player player) {
        return !isRemoved() && !isPassenger() && player.distanceTo(this) < 6 + kind().length / 2;
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        entityData.set(KIND, tag.getInt("Kind"));
        entityData.set(COLOR, tag.getInt("Color"));
        loot = tag.getString("Loot");
        items = NonNullList.withSize(54, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items, registryAccess());
        if (tag.contains("State")) {
            entityData.set(STATE, NbtUtils.readBlockState(level().holderLookup(Registries.BLOCK), tag.getCompound("State")));
        }
        blockTag = tag.contains("BlockData") ? tag.getCompound("BlockData") : null;
        refreshDimensions();
        layout();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Kind", kind().ordinal());
        tag.putInt("Color", color());
        tag.putString("Loot", loot);
        ContainerHelper.saveAllItems(tag, items, registryAccess());
        if (!blockState().isAir()) {
            tag.put("State", NbtUtils.writeBlockState(blockState()));
        }
        if (blockTag != null) {
            tag.put("BlockData", blockTag);
        }
    }
}
