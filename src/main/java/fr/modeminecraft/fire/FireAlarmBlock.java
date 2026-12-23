package fr.modeminecraft.fire;

import fr.modeminecraft.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Déclencheur d'alerte de la caserne : au clic, ou quand un incendie est repéré dans les environs, la sirène retentit,
 * les portes sectionnelles s'ouvrent et les gyrophares de la remise clignotent.
 */
public class FireAlarmBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final int RANGE = 32;

    public FireAlarmBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (s.getValue(FACING)) {
            case SOUTH -> Block.box(4, 4, 0, 12, 12, 4);
            case EAST -> Block.box(0, 4, 4, 4, 12, 12);
            case WEST -> Block.box(12, 4, 4, 16, 12, 12);
            default -> Block.box(4, 4, 12, 12, 12, 16);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            trigger((ServerLevel) level, pos);
            player.displayClientMessage(Component.translatable("message.modeminecraft.fire.alert").withStyle(ChatFormatting.RED), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    public static void trigger(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, ModSounds.FIRE_SIREN.get(), SoundSource.BLOCKS, 2f, 1f);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-RANGE, -3, -RANGE), pos.offset(RANGE, 8, RANGE))) {
            if (!level.isLoaded(p)) {
                continue;
            }
            Block block = level.getBlockState(p).getBlock();
            if (block instanceof AlarmLampBlock lamp) {
                lamp.start(level, p.immutable());
            } else if (block instanceof SectionalDoorBlock && !level.getBlockState(p).getValue(SectionalDoorBlock.OPEN)) {
                SectionalDoorBlock.open(level, p.immutable(), 400);
            }
        }
    }

    /** Veille : de temps en temps, cherche un feu à proximité. */
    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-24, -2, -24), pos.offset(24, 8, 24))) {
            if (level.isLoaded(p) && level.getBlockState(p).getBlock() instanceof BaseFireBlock) {
                trigger(level, pos);
                return;
            }
        }
    }
}
