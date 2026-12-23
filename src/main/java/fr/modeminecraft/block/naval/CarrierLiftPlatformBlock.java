package fr.modeminecraft.block.naval;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Plancher d'un ascenseur d'avions : DEPTH = nombre de blocs descendus depuis le pont d'envol (0 à 9). */
public class CarrierLiftPlatformBlock extends Block {
    public static final int TRAVEL = 9;
    public static final IntegerProperty DEPTH = IntegerProperty.create("depth", 0, TRAVEL);

    public CarrierLiftPlatformBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(DEPTH, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(DEPTH);
    }
}
