package fr.modeminecraft.scenario;

import com.mojang.serialization.MapCodec;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Lecteur de carte à droite des portes blindées : voyant rouge (verrouillé) ou vert (ouvert). */
public class KeycardTerminalBlock extends HorizontalDirectionalBlock {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final MapCodec<KeycardTerminalBlock> CODEC = simpleCodec(KeycardTerminalBlock::new);

    public KeycardTerminalBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH).setValue(OPEN, false));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(FACING, OPEN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return switch (state.getValue(FACING)) {
            case SOUTH -> Block.box(3, 3, 0, 13, 15, 3);
            case EAST -> Block.box(0, 3, 3, 3, 15, 13);
            case WEST -> Block.box(13, 3, 3, 16, 15, 13);
            default -> Block.box(3, 3, 13, 13, 15, 16);
        };
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        level.playSound(null, pos, fr.modeminecraft.audio.Audio.event("prop.console_boot"), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1.15f);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2, -1, -2), pos.offset(2, 0, 2))) {
            BlockState s = level.getBlockState(p);
            if (s.is(ModBlocks.KEYCARD_BLAST_DOOR.get()) && s.getValue(KeycardDoorBlock.HALF) == DoubleBlockHalf.LOWER) {
                KeycardDoorBlock.tryOpen((ServerLevel) level, p.immutable(), player);
                break;
            }
        }
        return InteractionResult.CONSUME;
    }
}
