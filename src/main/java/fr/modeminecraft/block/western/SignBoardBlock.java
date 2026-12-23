package fr.modeminecraft.block.western;

import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Grande enseigne peinte sur quatre blocs de large (partie 0 à gauche pour qui la regarde). Clic droit : changer le texte.
 */
public class SignBoardBlock extends FacingDecoBlock {
    public enum Name implements StringRepresentable {
        SALOON, MEATS, GENERAL_STORE, SHERIFF, BANK, HOTEL, BLACKSMITH, STABLE, BOOT_HILL, CEMETERY;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    public static final EnumProperty<Name> NAME = EnumProperty.create("name", Name.class);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    public SignBoardBlock(Properties props) {
        super(props, Block.box(0, 0, 14, 16, 16, 16));
        registerDefaultState(defaultBlockState().setValue(NAME, Name.SALOON).setValue(PART, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(NAME, PART);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            // toute l'enseigne change ensemble : « droite » pour le lecteur est à l'est quand elle regarde le nord
            Direction right = state.getValue(FACING).getCounterClockWise();
            Name next = Name.values()[(state.getValue(NAME).ordinal() + 1) % Name.values().length];
            for (int part = 0; part < 4; part++) {
                BlockPos p = pos.relative(right, part - state.getValue(PART));
                BlockState s = level.getBlockState(p);
                if (s.is(this)) {
                    level.setBlock(p, s.setValue(NAME, next), 3);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
