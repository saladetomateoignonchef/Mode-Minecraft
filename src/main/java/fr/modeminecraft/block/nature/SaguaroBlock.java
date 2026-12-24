package fr.modeminecraft.block.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** Tige de cactus saguaro : colonne côtelée qui se raccorde à ses voisines (bras coudés), épineuse au contact. */
public class SaguaroBlock extends PipeBlock {
    public static final MapCodec<SaguaroBlock> CODEC = simpleCodec(SaguaroBlock::new);

    public SaguaroBlock(Properties properties) {
        super(0.3125F, properties);
        BlockState state = stateDefinition.any();
        for (Direction d : Direction.values()) {
            state = state.setValue(PROPERTY_BY_DIRECTION.get(d), false);
        }
        registerDefaultState(state);
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }

    /** Se raccorde à une autre tige, et au sol par le dessous. */
    public static boolean joins(BlockGetter level, BlockPos pos, Direction side, BlockState neighbour) {
        return neighbour.getBlock() instanceof SaguaroBlock
                || side == Direction.DOWN && neighbour.isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbour, LevelAccessor level, BlockPos pos, BlockPos from) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(side), joins(level, pos, side, neighbour));
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.hurt(level.damageSources().cactus(), 1.0F);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }
}
