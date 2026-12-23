package fr.modeminecraft.block.offshore;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Panneau « PLATFORM ALPHA-01 » sur quatre blocs (PART 0 à gauche). */
public class RigSignBlock extends Block {
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    public RigSignBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(PART);
    }
}
