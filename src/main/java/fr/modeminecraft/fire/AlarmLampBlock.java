package fr.modeminecraft.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Gyrophare de la remise : clignote une douzaine de secondes quand l'alerte est donnée. */
public class AlarmLampBlock extends Block {
    public static final IntegerProperty PHASE = IntegerProperty.create("phase", 0, 31);
    private static final VoxelShape SHAPE = Block.box(5, 8, 5, 11, 16, 11);

    public AlarmLampBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(PHASE, 0));
    }

    public static boolean lit(BlockState s) {
        return s.getValue(PHASE) % 2 == 1;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PHASE);
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    void start(ServerLevel level, BlockPos pos) {
        level.setBlock(pos, defaultBlockState().setValue(PHASE, 31), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, 8);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int phase = state.getValue(PHASE);
        if (phase > 0) {
            level.setBlock(pos, state.setValue(PHASE, phase - 1), Block.UPDATE_CLIENTS);
            level.scheduleTick(pos, this, 8);
        }
    }
}
