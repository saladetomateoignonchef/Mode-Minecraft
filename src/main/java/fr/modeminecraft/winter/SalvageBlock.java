package fr.modeminecraft.winter;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Matériel à démonter sur le terrain, ou installation à mettre en service sur le pas de tir (clic droit). */
public class SalvageBlock extends Block {
    public static final EnumProperty<SalvageKind> KIND = EnumProperty.create("kind", SalvageKind.class);
    public static final BooleanProperty DONE = BooleanProperty.create("done");

    private static final VoxelShape MACHINE = Block.box(1, 0, 1, 15, 14, 15);
    private static final VoxelShape LOW = Block.box(1, 0, 1, 15, 8, 15);
    private static final VoxelShape MAST = Block.box(4, 0, 4, 12, 16, 12);

    public SalvageBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(KIND, SalvageKind.DEBRIS).setValue(DONE, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(KIND, DONE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(KIND)) {
            case DEBRIS, STEEL, CABLE, SCHEMATICS -> LOW;
            case ANTENNA, STATION, VALVE, FROZEN_VALVE -> MAST;
            default -> MACHINE;
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer p) {
            Campaign.use(p, pos, state);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
