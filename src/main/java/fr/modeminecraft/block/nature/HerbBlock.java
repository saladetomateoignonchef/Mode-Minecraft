package fr.modeminecraft.block.nature;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Plante médicinale (achillée) : trois brins donnent deux bandages. */
public class HerbBlock extends BushBlock {
    public static final MapCodec<HerbBlock> CODEC = simpleCodec(HerbBlock::new);
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 11, 12);

    public HerbBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BushBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }
}
