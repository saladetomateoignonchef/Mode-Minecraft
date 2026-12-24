package fr.modeminecraft.lab;

import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LevelAccessor;
import com.mojang.serialization.MapCodec;
import fr.modeminecraft.audio.Audio;
import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.Locale;

/** Les blocs du laboratoire secret : tout ce qui s'y trouve réagit au clic. */
public final class LabBlocks {
    private LabBlocks() {}

    public enum LightMode implements StringRepresentable {
        WHITE, UV, OFF;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Liquid implements StringRepresentable {
        EMPTY, WATER, SALINE, SERUM, ACID, FUEL, REAGENT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final EnumProperty<LightMode> LIGHT = EnumProperty.create("mode", LightMode.class);
    public static final EnumProperty<Liquid> CONTENT = EnumProperty.create("content", Liquid.class);
    public static final IntegerProperty LEVEL = IntegerProperty.create("level", 1, 3);
    public static final IntegerProperty DRAWER = IntegerProperty.create("drawer", 0, 4);
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty FAN = BooleanProperty.create("fan");
    public static final BooleanProperty SPINNING = BooleanProperty.create("spinning");
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");

    static void sound(Level level, BlockPos pos, String id, float volume, float pitch) {
        level.playSound(null, pos, Audio.event(id), SoundSource.BLOCKS, volume, pitch);
    }

    static void sound(Level level, BlockPos pos, SoundEvent e, float volume, float pitch) {
        level.playSound(null, pos, e, SoundSource.BLOCKS, volume, pitch);
    }

    static void say(Player p, String key, ChatFormatting color, Object... args) {
        p.displayClientMessage(Component.translatable("message.modeminecraft.lab." + key, args).withStyle(color), true);
    }

    private static InteractionResult done(Level level) {
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // ------------------------------------------------------------------ meubles de deux blocs
    /** Meuble haut : sa moitié supérieure porte un bloc invisible qui reçoit les clics. */
    public interface Tall {}

    static void placeUpper(Level level, BlockPos pos) {
        if (!level.isClientSide && level.getBlockState(pos.above()).canBeReplaced()) {
            level.setBlock(pos.above(), LabRegistry.UPPER.get().defaultBlockState(), 3);
        }
    }

    /** Moitié haute invisible : transmet les clics et la casse au meuble du dessous. */
    public static class Upper extends Block {
        public Upper(Properties p) {
            super(p);
        }

        @Override
        protected RenderShape getRenderShape(BlockState state) {
            return RenderShape.INVISIBLE;
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            BlockState below = level.getBlockState(pos.below());
            if (!(below.getBlock() instanceof Tall)) {
                return Shapes.empty();
            }
            VoxelShape moved = below.getShape(level, pos.below(), ctx).move(0, -1, 0);
            return Shapes.join(moved, Shapes.block(), BooleanOp.AND);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            BlockState below = level.getBlockState(pos.below());
            return below.getBlock() instanceof Tall
                    ? below.useWithoutItem(level, player, hit.withPosition(pos.below())) : InteractionResult.PASS;
        }

        @Override
        protected BlockState updateShape(BlockState state, Direction dir, BlockState neighbor, LevelAccessor level,
                                         BlockPos pos, BlockPos neighborPos) {
            return dir == Direction.DOWN && !(neighbor.getBlock() instanceof Tall) ? Blocks.AIR.defaultBlockState() : state;
        }

        @Override
        public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
            if (!level.isClientSide && level.getBlockState(pos.below()).getBlock() instanceof Tall) {
                level.destroyBlock(pos.below(), !player.isCreative(), player);
            }
            return super.playerWillDestroy(level, pos, state, player);
        }

        @Override
        public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
            return new ItemStack(level.getBlockState(pos.below()).getBlock());
        }
    }

    // ------------------------------------------------------------------ base orientée
    public abstract static class Oriented extends HorizontalDirectionalBlock {
        private final VoxelShape[] shapes = new VoxelShape[4];

        Oriented(Properties p, VoxelShape north) {
            super(p);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                shapes[d.get2DDataValue()] = FacingDecoBlock.turn(north, d);
            }
        }

        @Override
        protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
            return null;
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING);
        }

        @Override
        public BlockState getStateForPlacement(BlockPlaceContext ctx) {
            return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return shapes[state.getValue(FACING).get2DDataValue()];
        }
    }

    // ------------------------------------------------------------------ éclairage
    public static class CeilingLight extends Block {
        public CeilingLight(Properties p) {
            super(p);
            registerDefaultState(stateDefinition.any().setValue(LIGHT, LightMode.WHITE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(LIGHT);
        }

        /** Clic sur le pavé : blanc → UV → éteint. */
        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                LightMode next = LightMode.values()[(state.getValue(LIGHT).ordinal() + 1) % 3];
                level.setBlock(pos, state.setValue(LIGHT, next), 3);
                sound(level, pos, "lab.switch", 0.6f, 1f);
            }
            return done(level);
        }
    }

    /** Commute tout l'éclairage, la ventilation et les écrans du laboratoire alentour. */
    public static void lights(ServerLevel level, BlockPos center, LightMode mode, boolean cutPower) {
        for (BlockPos p : BlockPos.betweenClosed(center.offset(-24, -8, -24), center.offset(24, 8, 24))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof CeilingLight) {
                level.setBlock(p, s.setValue(LIGHT, mode), 3);
            } else if (s.getBlock() instanceof LightSwitch) {
                level.setBlock(p, s.setValue(LIGHT, mode), 3);
            } else if (s.getBlock() instanceof WallMonitor) {
                level.setBlock(p, s.setValue(POWERED, !cutPower), 3);
            } else if (cutPower && s.getBlock() instanceof FumeHood) {
                level.setBlock(p, s.setValue(FAN, false), 3);
            }
        }
    }

    public static class LightSwitch extends Oriented {
        public LightSwitch(Properties p) {
            super(p, Block.box(5, 5, 14, 11, 12, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIGHT, LightMode.WHITE));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, LIGHT);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                LightMode now = state.getValue(LIGHT);
                boolean cut = player.isShiftKeyDown() && now != LightMode.OFF;
                LightMode next = player.isShiftKeyDown() ? (now == LightMode.OFF ? LightMode.WHITE : LightMode.OFF)
                        : LightMode.values()[(now.ordinal() + 1) % 3];
                lights(server, pos, next, cut);
                server.setBlock(pos, state.setValue(LIGHT, next), 3);
                sound(level, pos, "lab.switch", 1f, next == LightMode.OFF ? 0.8f : 1f);
                say(player, cut ? "power_cut" : "light_" + next.getSerializedName(), ChatFormatting.AQUA);
            }
            return done(level);
        }
    }

    // ------------------------------------------------------------------ plafond et fluides
    public static class HepaVent extends Block {
        public HepaVent(Properties p) {
            super(p);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() - 0.2, pos.getZ() + 0.5, 12, 0.3, 0.05, 0.3, 0.02);
                sound(level, pos, "lab.hood", 0.5f, 1.4f);
                say(player, "hepa", ChatFormatting.GREEN);
            }
            return done(level);
        }
    }

    public static class Pipes extends Oriented {
        public Pipes(Properties p) {
            super(p, Block.box(0, 8, 0, 16, 16, 16));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 8, 0.1, 0.05, 0.1, 0.03);
                sound(level, pos, SoundEvents.FIRE_EXTINGUISH, 0.4f, 1.8f);
                say(player, "valve", ChatFormatting.GRAY);
            }
            return done(level);
        }
    }

    // ------------------------------------------------------------------ paillasses et tiroirs
    public static class Bench extends Oriented {
        public Bench(Properties p) {
            super(p, Block.box(0, 0, 0, 16, 15, 16));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.SPLASH, pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, 10, 0.3, 0.02, 0.3, 0);
                sound(level, pos, SoundEvents.BRUSH_GENERIC, 0.7f, 1.3f);
                say(player, "disinfected", ChatFormatting.GREEN);
            }
            return done(level);
        }
    }

    /** Vue d'un seul tiroir (9 cases) du caisson : il se referme quand on ferme l'écran. */
    private record Drawer(LabBlockEntities.Store store, int offset) implements Container {
        @Override
        public int getContainerSize() {
            return 9;
        }

        @Override
        public boolean isEmpty() {
            for (int i = 0; i < 9; i++) {
                if (!getItem(i).isEmpty()) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public ItemStack getItem(int slot) {
            return store.getItem(offset + slot);
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return store.removeItem(offset + slot, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return store.removeItemNoUpdate(offset + slot);
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            store.setItem(offset + slot, stack);
        }

        @Override
        public void setChanged() {
            store.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !store.isRemoved() && player.distanceToSqr(store.getBlockPos().getCenter()) < 64;
        }

        @Override
        public void clearContent() {
            for (int i = 0; i < 9; i++) {
                setItem(i, ItemStack.EMPTY);
            }
        }

        @Override
        public void stopOpen(Player player) {
            Level level = store.getLevel();
            if (level != null && !level.isClientSide) {
                BlockState s = level.getBlockState(store.getBlockPos());
                if (s.hasProperty(DRAWER) && s.getValue(DRAWER) != 0) {
                    level.setBlock(store.getBlockPos(), s.setValue(DRAWER, 0), 3);
                    sound(level, store.getBlockPos(), "lab.drawer", 0.7f, 0.85f);
                }
            }
        }
    }

    /** Paillasse à quatre tiroirs : le tiroir visé sort et s'ouvre. */
    public static class Drawers extends Oriented implements EntityBlock {
        public Drawers(Properties p) {
            super(p, Block.box(0, 0, 0, 16, 15, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(DRAWER, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, DRAWER);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            LabBlockEntities.Store be = new LabBlockEntities.Store(pos, state);
            be.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    fr.modeminecraft.ModeMinecraft.id("chests/lab_drawer")));
            return be;
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            if (level.getBlockEntity(pos) instanceof LabBlockEntities.Store be) {
                be.setLootTable((net.minecraft.resources.ResourceKey<LootTable>) null);
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LabBlockEntities.Store store) {
                double ly = hit.getLocation().y - pos.getY();
                int index = Mth.clamp((int) ((0.8125 - ly) / (0.75 / 4)), 0, 3);           // 0 : tiroir du haut
                level.setBlock(pos, state.setValue(DRAWER, index + 1), 3);
                sound(level, pos, "lab.drawer", 0.8f, 1f);
                Drawer view = new Drawer(store, index * 9);
                player.openMenu(new SimpleMenuProvider((id, inv, p) -> new ChestMenu(MenuType.GENERIC_9x1, id, inv, view, 1),
                        Component.translatable("container.modeminecraft.lab_drawer", index + 1)));
            }
            return done(level);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            Containers.dropContentsOnDestroy(state, newState, level, pos);
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    /** Armoire, étagère à réactifs : un rangement avec son butin dans la génération. */
    public static class Storage extends Oriented implements EntityBlock {
        private final String loot;

        public Storage(Properties p, int depth, int height, String loot) {
            super(p, Block.box(0, 0, 16 - depth, 16, height, 16));
            this.loot = loot;
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            LabBlockEntities.Store be = new LabBlockEntities.Store(pos, state);
            be.setLootTable(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.LOOT_TABLE,
                    fr.modeminecraft.ModeMinecraft.id("chests/" + loot)));
            return be;
        }

        @Override
        public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
            if (level.getBlockEntity(pos) instanceof LabBlockEntities.Store be) {
                be.setLootTable((net.minecraft.resources.ResourceKey<LootTable>) null);
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LabBlockEntities.Store be) {
                sound(level, pos, "lab.drawer", 0.7f, 0.7f);
                player.openMenu(be);
            }
            return done(level);
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            Containers.dropContentsOnDestroy(state, newState, level, pos);
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    /** Armoire haute (vestiaire). */
    public static class TallStorage extends Storage implements Tall {
        public TallStorage(Properties p, String loot) {
            super(p, 16, 32, loot);
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            placeUpper(level, pos);
        }
    }

    /** Coffre biométrique : la première empreinte s'enregistre, les autres sont refusées. */
    public static class BioSafe extends Storage {
        public BioSafe(Properties p) {
            super(p, 14, 16, "lab_archives");
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LabBlockEntities.Store be) {
                if (be.owner == null) {
                    be.owner = player.getUUID();
                    be.setChanged();
                    say(player, "safe_registered", ChatFormatting.GREEN);
                }
                if (!be.owner.equals(player.getUUID()) && !player.isCreative()) {
                    say(player, "safe_denied", ChatFormatting.RED);
                    sound(level, pos, SoundEvents.NOTE_BLOCK_BASS.value(), 1f, 0.6f);
                    return done(level);
                }
                sound(level, pos, "lab.switch", 0.8f, 1.5f);
                player.openMenu(be);
            }
            return done(level);
        }
    }

    // ------------------------------------------------------------------ appareils à écran
    private static InteractionResult screen(Level level, BlockPos pos, Player player, String kind) {
        if (player instanceof ServerPlayer sp) {
            LabScreens.open(sp, pos, kind);
        }
        return done(level);
    }

    public static class Microscope extends Oriented {
        public Microscope(Properties p) {
            super(p, Block.box(3, 0, 3, 13, 14, 13));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return screen(level, pos, player, "microscope");
        }
    }

    public static class Laptop extends Oriented {
        public Laptop(Properties p) {
            super(p, Block.box(2, 0, 3, 14, 10, 14));
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                sound(level, pos, "prop.console_boot", 0.7f, 1f);
            }
            return screen(level, pos, player, "laptop");
        }
    }

    public static class ServerRack extends Oriented implements Tall {
        public ServerRack(Properties p) {
            super(p, Block.box(1, 0, 2, 15, 32, 16));
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            placeUpper(level, pos);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                sound(level, pos, "prop.console_boot", 0.7f, 0.8f);
            }
            return screen(level, pos, player, "server");
        }

        @Override
        public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            if (random.nextInt(40) == 0) {
                level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, SoundEvents.NOTE_BLOCK_BIT.value(),
                        SoundSource.BLOCKS, 0.05f, 1.8f, false);
            }
        }
    }

    public static class WallMonitor extends Oriented {
        public WallMonitor(Properties p) {
            super(p, Block.box(0, 2, 13, 16, 14, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(POWERED, true));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, POWERED);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!state.getValue(POWERED)) {
                if (!level.isClientSide) {
                    say(player, "no_power", ChatFormatting.RED);
                }
                return done(level);
            }
            return screen(level, pos, player, "monitor");
        }
    }

    // ------------------------------------------------------------------ verrerie
    /** Verrerie : niveau et couleur du liquide visibles ; clic à vide pour synthétiser. */
    public static class Glassware extends Oriented {
        public Glassware(Properties p) {
            super(p, Block.box(1, 0, 3, 15, 11, 13));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH)
                    .setValue(CONTENT, Liquid.EMPTY).setValue(LEVEL, 1));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, CONTENT, LEVEL);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            Liquid content = state.getValue(CONTENT);
            boolean bottle = stack.is(Items.POTION) && stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                    PotionContents.EMPTY).is(Potions.WATER);
            BlockState next = null;
            if (bottle || stack.is(Items.WATER_BUCKET)) {
                int amount = stack.is(Items.WATER_BUCKET) ? 3
                        : content == Liquid.WATER ? Math.min(3, state.getValue(LEVEL) + 1) : 1;
                next = state.setValue(CONTENT, Liquid.WATER).setValue(LEVEL, amount);
                if (!level.isClientSide) {
                    player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                            new ItemStack(bottle ? Items.GLASS_BOTTLE : Items.BUCKET)));
                    sound(level, pos, SoundEvents.BOTTLE_EMPTY, 0.8f, 1.2f);
                }
            } else if (stack.is(Items.GLASS_BOTTLE) && content != Liquid.EMPTY) {
                next = state.getValue(LEVEL) > 1 ? state.setValue(LEVEL, state.getValue(LEVEL) - 1)
                        : state.setValue(CONTENT, Liquid.EMPTY);
                if (!level.isClientSide) {
                    if (content == Liquid.WATER) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player,
                                PotionContents.createItemStack(Items.POTION, Potions.WATER)));
                    }
                    sound(level, pos, SoundEvents.BOTTLE_FILL, 0.8f, 1.2f);
                }
            } else if (stack.getItem() instanceof DyeItem && content != Liquid.EMPTY) {
                Liquid colour = switch (((DyeItem) stack.getItem()).getDyeColor()) {
                    case WHITE, LIGHT_GRAY -> Liquid.SALINE;
                    case RED, PINK, MAGENTA -> Liquid.SERUM;
                    case GREEN, LIME, YELLOW -> Liquid.ACID;
                    case ORANGE, BROWN -> Liquid.FUEL;
                    default -> Liquid.REAGENT;
                };
                next = state.setValue(CONTENT, colour);
                if (!level.isClientSide) {
                    stack.consume(1, player);
                    sound(level, pos, SoundEvents.BREWING_STAND_BREW, 0.6f, 1.3f);
                }
            }
            if (next == null) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide) {
                level.setBlock(pos, next, 3);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return screen(level, pos, player, "synthesis");
        }
    }

    // ------------------------------------------------------------------ sorbonne
    /** Sorbonne : la vitre coulisse ; le bouton bas lance la ventilation qui aspire les vapeurs. */
    public static class FumeHood extends Oriented implements Tall {
        public FumeHood(Properties p) {
            super(p, Block.box(0, 0, 0, 16, 32, 16));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(FAN, false));
        }

        @Override
        protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
            placeUpper(level, pos);
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, OPEN, FAN);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level.isClientSide) {
                return InteractionResult.SUCCESS;
            }
            if (hit.getLocation().y - pos.getY() < 0.9 || player.isShiftKeyDown()) {
                boolean on = !state.getValue(FAN);
                level.setBlock(pos, state.setValue(FAN, on), 3);
                sound(level, pos, "lab.switch", 0.8f, 1f);
                if (on) {
                    level.scheduleTick(pos, this, 2);
                }
                say(player, on ? "fan_on" : "fan_off", ChatFormatting.AQUA);
            } else {
                level.setBlock(pos, state.setValue(OPEN, !state.getValue(OPEN)), 3);
                sound(level, pos, SoundEvents.PISTON_EXTEND, 0.35f, state.getValue(OPEN) ? 1.6f : 1.9f);
            }
            return InteractionResult.CONSUME;
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(FAN)) {
                sound(level, pos, "lab.hood", 0.6f, 1f);
                level.sendParticles(ParticleTypes.WHITE_ASH, pos.getX() + 0.5, pos.getY() + 1.4, pos.getZ() + 0.5, 30, 0.3, 0.3, 0.3, 0.05);
                level.scheduleTick(pos, this, 60);
            }
        }
    }

    /** Une sorbonne ventilée à moins de 3 blocs aspire les vapeurs toxiques. */
    static boolean ventilated(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, -2, -3), pos.offset(3, 2, 3))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof FumeHood && s.getValue(FAN)) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ centrifugeuse
    /** Ce que la centrifugeuse tire d'un échantillon (vide : ne se centrifuge pas). */
    static ItemStack separated(ItemStack in) {
        if (in.is(LabRegistry.BLOOD_SAMPLE.get())) {
            return new ItemStack(LabRegistry.BLOOD_PLASMA.get());
        }
        if (in.is(fr.modeminecraft.registry.ModBlocks.LUNAR_HELIUM3_REGOLITH.get().asItem())) {
            return new ItemStack(fr.modeminecraft.registry.ModItems.HELIUM3_SAMPLE.get());
        }
        if (in.is(fr.modeminecraft.registry.ModItems.RAW_URANIUM.get()) || in.is(fr.modeminecraft.registry.ModItems.URANIUM_INGOT.get())) {
            return new ItemStack(LabRegistry.ISOTOPE.get());
        }
        return ItemStack.EMPTY;
    }

    public static class Centrifuge extends Oriented implements EntityBlock {
        public Centrifuge(Properties p) {
            super(p, Block.box(2, 0, 2, 14, 10, 14));
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(SPINNING, false));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
            b.add(FACING, OPEN, SPINNING);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LabBlockEntities.Spinner(pos, state);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                                  InteractionHand hand, BlockHitResult hit) {
            if (separated(stack).isEmpty()) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LabBlockEntities.Spinner be) {
                if (!state.getValue(OPEN)) {
                    level.setBlock(pos, state.setValue(OPEN, true), 3);
                    sound(level, pos, SoundEvents.IRON_TRAPDOOR_OPEN, 0.5f, 1.6f);
                } else if (be.tube.isEmpty()) {
                    be.tube = stack.split(1);
                    be.done = false;
                    be.setChanged();
                    sound(level, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, 0.8f, 1.4f);
                    say(player, "tube_in", ChatFormatting.AQUA);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide && level.getBlockEntity(pos) instanceof LabBlockEntities.Spinner be) {
                if (state.getValue(SPINNING)) {
                    say(player, "spinning", ChatFormatting.YELLOW);
                } else if (!state.getValue(OPEN)) {
                    level.setBlock(pos, state.setValue(OPEN, true), 3);
                    sound(level, pos, SoundEvents.IRON_TRAPDOOR_OPEN, 0.5f, 1.6f);
                    if (be.done && !be.tube.isEmpty()) {
                        ItemStack out = be.tube;
                        be.tube = ItemStack.EMPTY;
                        be.done = false;
                        be.setChanged();
                        say(player, "separated", ChatFormatting.GREEN, out.getHoverName());
                        if (!player.getInventory().add(out)) {
                            player.drop(out, false);
                        }
                    }
                } else if (be.tube.isEmpty()) {
                    level.setBlock(pos, state.setValue(OPEN, false), 3);
                    sound(level, pos, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5f, 1.6f);
                } else {
                    level.setBlock(pos, state.setValue(OPEN, false).setValue(SPINNING, true), 3);
                    sound(level, pos, "lab.centrifuge", 1f, 1f);
                    level.scheduleTick(pos, this, 90);
                }
            }
            return done(level);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(SPINNING) && level.getBlockEntity(pos) instanceof LabBlockEntities.Spinner be) {
                be.tube = separated(be.tube);
                be.done = true;
                be.setChanged();
                level.setBlock(pos, state.setValue(SPINNING, false), 3);
                sound(level, pos, SoundEvents.NOTE_BLOCK_BELL.value(), 0.8f, 1.6f);
            }
        }

        @Override
        protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
            if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof LabBlockEntities.Spinner be && !be.tube.isEmpty()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), be.tube);
            }
            super.onRemove(state, level, pos, newState, moved);
        }
    }

    // ------------------------------------------------------------------ sas
    /** Les battants jumeaux (porte double) : ceux des quatre blocs voisins. */
    private static boolean twin(BlockPos a, BlockPos b) {
        return a.getY() == b.getY() && Math.abs(a.getX() - b.getX()) + Math.abs(a.getZ() - b.getZ()) <= 1;
    }

    /** Vrai si une autre porte du sas est ouverte : celle-ci reste verrouillée. */
    static boolean interlocked(Level level, BlockPos lower) {
        for (BlockPos p : BlockPos.betweenClosed(lower.offset(-8, -1, -8), lower.offset(8, 1, 8))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof AirlockDoor && s.getValue(DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER
                    && s.getValue(DoorBlock.OPEN) && !twin(p, lower)) {
                return true;
            }
        }
        return false;
    }

    public static class AirlockDoor extends DoorBlock {
        public AirlockDoor(Properties p) {
            super(BlockSetType.COPPER, p);
        }

        private static BlockPos lower(BlockState s, BlockPos pos) {
            return s.getValue(HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER ? pos : pos.below();
        }

        private void group(Level level, BlockPos lower, boolean open) {
            for (BlockPos p : new BlockPos[]{lower, lower.north(), lower.south(), lower.east(), lower.west()}) {
                BlockState s = level.getBlockState(p);
                if (s.getBlock() == this && s.getValue(OPEN) != open) {
                    setOpen(null, level, s, p.immutable(), open);
                    if (open) {
                        level.scheduleTick(p.immutable(), this, 100);
                    }
                }
            }
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) {
                BlockPos low = lower(state, pos);
                boolean open = !state.getValue(OPEN);
                if (open && interlocked(level, low)) {
                    say(player, "airlock_locked", ChatFormatting.RED);
                    sound(level, pos, SoundEvents.NOTE_BLOCK_BASS.value(), 1f, 0.7f);
                } else {
                    sound(level, pos, "lab.sas_door", 0.9f, open ? 1f : 0.85f);
                    group(level, low, open);
                }
            }
            return done(level);
        }

        @Override
        protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(HALF) != net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER || !state.getValue(OPEN)) {
                return;
            }
            if (!level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(0.2, 0, 0.2)).isEmpty()) {
                level.scheduleTick(pos, this, 20);                                          // quelqu'un est dans l'embrasure
                return;
            }
            sound(level, pos, "lab.sas_door", 0.8f, 0.85f);
            group(level, pos, false);
        }

        /** Le sas ne s'ouvre pas à la redstone (l'interverrouillage serait contourné). */
        @Override
        protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        }
    }

    public static class MistNozzle extends Block implements EntityBlock {
        public MistNozzle(Properties p) {
            super(p);
        }

        @Override
        protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
            return Block.box(5, 11, 5, 11, 16, 11);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new LabBlockEntities.Mist(pos, state);
        }

        @SuppressWarnings("unchecked")
        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return level.isClientSide || type != LabRegistry.MIST.get() ? null
                    : (BlockEntityTicker<T>) (BlockEntityTicker<LabBlockEntities.Mist>) LabBlockEntities.Mist::tick;
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (level instanceof ServerLevel server) {
                server.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.4, pos.getZ() + 0.5, 25, 0.2, 0.2, 0.2, 0.02);
                sound(level, pos, "lab.mist", 1f, 1f);
            }
            return done(level);
        }
    }
}
