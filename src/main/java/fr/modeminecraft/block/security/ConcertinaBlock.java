package fr.modeminecraft.block.security;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Rouleau de barbelés à lames : ralentit fortement et fait saigner quiconque le traverse (au sol ou sur bavolet en Y). */
public class ConcertinaBlock extends Block {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    public static final BooleanProperty BRACKET = BooleanProperty.create("bracket");
    private static final VoxelShape GROUND = Block.box(0, 0, 0, 16, 11, 16), TOP = Block.box(0, 0, 2, 16, 15, 14);

    public ConcertinaBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(BRACKET, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, BRACKET);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        Direction.Axis axis = ctx.getHorizontalDirection().getClockWise().getAxis();
        boolean onFence = ctx.getLevel().getBlockState(ctx.getClickedPos().below()).getBlock() instanceof SecurityFenceBlock;
        return defaultBlockState().setValue(AXIS, axis).setValue(BRACKET, onFence);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(BRACKET) ? TOP : GROUND;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return net.minecraft.world.phys.shapes.Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof LivingEntity living) || living instanceof Player p && (p.isCreative() || p.isSpectator())) {
            return;                                                             // les véhicules l'écrasent
        }
        living.makeStuckInBlock(state, new Vec3(0.2, 0.1, 0.2));
        if (!level.isClientSide && living.tickCount % 15 == 0) {
            living.hurt(level.damageSources().sweetBerryBush(), 2f);
        }
    }
}
