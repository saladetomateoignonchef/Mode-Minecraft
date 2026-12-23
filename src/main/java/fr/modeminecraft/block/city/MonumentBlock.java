package fr.modeminecraft.block.city;

import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Statue monumentale de trois ou quatre blocs de haut, empilée en tranches (part 0 en bas). Clic droit : changer de sujet ;
 * casser n'importe quelle tranche retire toute la statue.
 */
public class MonumentBlock extends FacingDecoBlock {
    /** Explorateur, fondateur, soldat US, soldat soviétique, colombe, lion, cerf, aigle, sphère armillaire, fontaine, aviateurs. */
    private static final int[] HEIGHT = {4, 4, 4, 4, 3, 3, 4, 3, 4, 3, 4};
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 10);
    public static final IntegerProperty PART = IntegerProperty.create("part", 0, 3);

    public MonumentBlock(Properties props) {
        super(props, Block.box(1, 0, 1, 15, 16, 15));
        registerDefaultState(defaultBlockState().setValue(VARIANT, 0).setValue(PART, 0));
    }

    public static int height(int variant) {
        return HEIGHT[variant];
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(VARIANT, PART);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        for (int part = 1; part < HEIGHT[state.getValue(VARIANT)]; part++) {
            if (level.getBlockState(pos.above(part)).canBeReplaced()) {
                level.setBlock(pos.above(part), state.setValue(PART, part), 3);
            }
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && player.mayBuild()) {
            BlockPos base = pos.below(state.getValue(PART));
            int next = (state.getValue(VARIANT) + 1) % HEIGHT.length;
            for (int part = 0; part < 4; part++) {
                BlockState there = level.getBlockState(base.above(part));
                if (part < HEIGHT[next] && (there.is(this) || there.canBeReplaced())) {
                    level.setBlock(base.above(part), state.setValue(VARIANT, next).setValue(PART, part), 3);
                } else if (there.is(this)) {
                    level.setBlock(base.above(part), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) {
            BlockPos base = pos.below(state.getValue(PART));
            for (int part = 0; part < 4; part++) {
                BlockState there = level.getBlockState(base.above(part));
                if (part != state.getValue(PART) && there.is(this) && there.getValue(PART) == part) {
                    level.setBlock(base.above(part), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }
}
