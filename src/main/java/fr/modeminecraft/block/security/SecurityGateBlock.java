package fr.modeminecraft.block.security;

import fr.modeminecraft.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Portail coulissant motorisé : tous les pans accolés coulissent ensemble. Clic droit pour ouvrir ou fermer ; il s'ouvre
 * aussi à l'approche d'un véhicule ou d'un soldat et se referme derrière lui. Les barrières anti-bélier voisines suivent.
 */
public class SecurityGateBlock extends Block implements EntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final BooleanProperty TOP = BooleanProperty.create("top");
    private static final VoxelShape NS = Block.box(0, 0, 6.5, 16, 16, 9.5), EW = Block.box(6.5, 0, 0, 9.5, 16, 16);
    private static final VoxelShape RAIL_NS = Block.box(0, 14, 6.5, 16, 16, 9.5), RAIL_EW = Block.box(6.5, 14, 0, 9.5, 16, 16);

    public SecurityGateBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(OPEN, false).setValue(TOP, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, OPEN, TOP);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        boolean stacked = ctx.getLevel().getBlockState(ctx.getClickedPos().below()).getBlock() == this;
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite()).setValue(TOP, stacked);
    }

    private static boolean northSouth(BlockState state) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean ns = northSouth(state);
        if (!state.getValue(OPEN)) {
            return ns ? NS : EW;
        }
        return state.getValue(TOP) ? (ns ? RAIL_NS : RAIL_EW) : Shapes.empty();
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? Shapes.empty() : northSouth(state) ? NS : EW;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel sl) {
            set(sl, pos, !state.getValue(OPEN));
            if (level.getBlockEntity(master(sl, pos)) instanceof SecurityGateBlockEntity be) {
                be.manual(sl.getGameTime());
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Tous les pans du même portail. */
    public static List<BlockPos> group(LevelAccessor level, BlockPos start) {
        List<BlockPos> out = new ArrayList<>();
        Deque<BlockPos> todo = new ArrayDeque<>(List.of(start));
        Set<BlockPos> seen = new HashSet<>();
        while (!todo.isEmpty() && out.size() < 96) {
            BlockPos p = todo.poll();
            if (!seen.add(p) || !(level.getBlockState(p).getBlock() instanceof SecurityGateBlock)) {
                continue;
            }
            out.add(p);
            for (Direction d : Direction.values()) {
                todo.add(p.relative(d));
            }
        }
        return out;
    }

    /** Le pan « maître » d'un portail (le plus bas, puis le plus au nord-ouest) surveille les abords. */
    public static BlockPos master(LevelAccessor level, BlockPos any) {
        BlockPos best = any;
        for (BlockPos p : group(level, any)) {
            if (p.getY() < best.getY() || p.getY() == best.getY() && p.getX() + p.getZ() < best.getX() + best.getZ()) {
                best = p;
            }
        }
        return best;
    }

    public static void set(ServerLevel level, BlockPos pos, boolean open) {
        List<BlockPos> gate = group(level, pos);
        boolean changed = false;
        for (BlockPos p : gate) {
            BlockState s = level.getBlockState(p);
            if (s.getValue(OPEN) != open) {
                level.setBlock(p, s.setValue(OPEN, open), 2);
                changed = true;
            }
        }
        if (!changed) {
            return;
        }
        level.playSound(null, pos, fr.modeminecraft.audio.Audio.event("prop.blast_door"), SoundSource.BLOCKS, 1.2f, open ? 1f : 0.9f);
        level.playSound(null, pos, SoundEvents.MINECART_RIDING, SoundSource.BLOCKS, 0.4f, 1.4f);
        // barrières anti-bélier liées : abaissées quand le portail s'ouvre
        for (BlockPos p : gate) {
            if (p.getY() == pos.getY()) {
                for (BlockPos q : BlockPos.betweenClosed(p.offset(-4, -1, -4), p.offset(4, 0, 4))) {
                    BlockState s = level.getBlockState(q);
                    if (s.getBlock() instanceof WedgeBarrierBlock && s.getValue(WedgeBarrierBlock.RAISED) == open) {
                        level.setBlock(q.immutable(), s.setValue(WedgeBarrierBlock.RAISED, !open), 3);
                    }
                }
            }
        }
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SecurityGateBlockEntity(pos, state);
    }

    @SuppressWarnings("unchecked")
    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide || type != ModBlockEntities.SECURITY_GATE.get() ? null
                : (BlockEntityTicker<T>) (BlockEntityTicker<SecurityGateBlockEntity>) SecurityGateBlockEntity::tick;
    }
}
