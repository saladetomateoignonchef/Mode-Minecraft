package fr.modeminecraft.block.silo;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Flanc de missile portant une lettre : « US AIR FORCE » (blanc) ou « РВСН СССР » (vert). */
public class MissileLetterBlock extends Block {
    /** 0..11 : U S A I R F O C E P B H (Р, В, С, Н cyrilliques = P, B, C, H). */
    public static final IntegerProperty LETTER = IntegerProperty.create("letter", 0, 11);
    public static final BooleanProperty SOVIET = BooleanProperty.create("soviet");

    public MissileLetterBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LETTER, 0).setValue(SOVIET, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(LETTER, SOVIET);
    }
}
