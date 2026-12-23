package fr.modeminecraft.block.parking;

import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Panneaux, marquages au sol et petits équipements à plusieurs modèles. Clic droit : modèle suivant (LIBRE et COMPLET
 * s'échangent ; les quatre morceaux du grand P ne changent pas).
 */
public class PlateBlock extends FacingDecoBlock {
    public static final IntegerProperty VARIANT = IntegerProperty.create("variant", 0, 11);

    public enum Kind {
        SIGN(12), MARKING(4), FIXTURE(4);

        final int count;

        Kind(int count) {
            this.count = count;
        }
    }

    private final Kind kind;

    public PlateBlock(Properties props, Kind kind) {
        super(props);
        this.kind = kind;
        registerDefaultState(defaultBlockState().setValue(VARIANT, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(VARIANT);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        int v = state.getValue(VARIANT);
        if (!player.mayBuild() || kind == Kind.SIGN && v < 4) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            int next = kind == Kind.SIGN && (v == 4 || v == 5) ? 9 - v : (v + 1) % kind.count;
            level.setBlock(pos, state.setValue(VARIANT, next), 3);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (kind) {
            case MARKING -> Block.box(0, 0, 0, 16, 1, 16);
            case FIXTURE -> switch (state.getValue(VARIANT)) {
                case 2 -> Block.box(6, 11, 6, 10, 16, 10);
                case 3 -> Block.box(1, 0, 5, 15, 3, 11);
                default -> Block.box(2, 2, 2, 14, 14, 14);
            };
            default -> switch (state.getValue(FACING)) {
                case SOUTH -> Block.box(0, 0, 0, 16, 16, 2);
                case EAST -> Block.box(0, 0, 0, 2, 16, 16);
                case WEST -> Block.box(14, 0, 0, 16, 16, 16);
                default -> Block.box(0, 0, 14, 16, 16, 16);
            };
        };
    }
}
