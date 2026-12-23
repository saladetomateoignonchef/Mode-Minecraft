package fr.modeminecraft.block.parking;

import fr.modeminecraft.block.police.FacingDecoBlock;
import fr.modeminecraft.entity.VehicleEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Barrière levante de parking : le poste (part 0) porte un bras de cinq blocs au plus. Elle se lève devant un véhicule
 * occupé, ou d'un clic sur le poste, et retombe quand la voie est libre.
 */
public class BoomBarrierBlock extends FacingDecoBlock {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 5);
    public static final BooleanProperty RAISED = BooleanProperty.create("raised");

    public BoomBarrierBlock(Properties props) {
        super(props);
        registerDefaultState(defaultBlockState().setValue(PART, 0).setValue(RAISED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(PART, RAISED);
    }

    /** Sens du bras à partir du poste : vers l'est quand la face avant regarde le nord. */
    private static Direction along(BlockState state) {
        return state.getValue(FACING).getClockWise();
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int part = 1; part <= 4; part++) {
            BlockPos p = pos.relative(along(state), part);
            if (!level.getBlockState(p).canBeReplaced()) {
                break;
            }
            level.setBlock(p, state.setValue(PART, part), 3);
        }
        level.scheduleTick(pos, this, 10);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            BlockPos post = pos.relative(along(state), -state.getValue(PART));
            BlockState there = level.getBlockState(post);
            if (there.is(this)) {
                set((ServerLevel) level, post, there, true);
                level.scheduleTick(post, this, 80);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    private void set(ServerLevel level, BlockPos post, BlockState state, boolean raised) {
        if (state.getValue(RAISED) == raised) {
            return;
        }
        for (int part = 0; part <= 5; part++) {
            BlockPos p = post.relative(along(state), part);
            BlockState s = level.getBlockState(p);
            if (s.is(this) && s.getValue(PART) == part) {
                level.setBlock(p, s.setValue(RAISED, raised), 2);
            }
        }
        level.playSound(null, post, raised ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, SoundSource.BLOCKS, 0.5f, 1.5f);
    }

    /** Les barrières posées à la construction se mettent à surveiller dès le premier tick aléatoire ou contact. */
    @Override
    protected boolean isRandomlyTicking(BlockState state) {
        return state.getValue(PART) == 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.scheduleTick(pos, this, 5);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!level.isClientSide && state.getValue(PART) == 0 && !old.is(this)) {
            level.scheduleTick(pos, this, 10);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(PART) != 0) {
            return;
        }
        BlockPos end = pos.relative(along(state), 4);
        AABB area = new AABB(pos).minmax(new AABB(end)).inflate(3.5, 0.5, 3.5);
        boolean car = !level.getEntitiesOfClass(VehicleEntity.class, area, v -> !v.getPassengers().isEmpty()).isEmpty();
        set(level, pos, state, car);
        boolean near = level.hasNearbyAlivePlayer(pos.getX(), pos.getY(), pos.getZ(), 48);
        level.scheduleTick(pos, this, car ? 20 : near ? 8 : 60);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (state.getValue(PART) == 0) {
            return Block.box(4, 0, 4, 12, 16, 12);
        }
        boolean alongX = along(state).getAxis() == Direction.Axis.X;
        return state.getValue(RAISED) ? Shapes.empty() : alongX ? Block.box(0, 11, 7, 16, 13, 9) : Block.box(7, 11, 0, 9, 13, 16);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        if (state.getValue(PART) == 0) {
            return Block.box(4, 0, 4, 12, 16, 12);
        }
        boolean alongX = along(state).getAxis() == Direction.Axis.X;
        return state.getValue(RAISED) ? Shapes.empty() : alongX ? Block.box(0, 0, 7, 16, 24, 9) : Block.box(7, 0, 0, 9, 24, 16);
    }
}
