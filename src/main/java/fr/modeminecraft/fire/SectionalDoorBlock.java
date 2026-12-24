package fr.modeminecraft.fire;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Porte sectionnelle vitrée : tous les panneaux d'une même baie montent ensemble (clic, alarme ou engin qui approche)
 * et redescendent quand la voie est libre.
 */
public class SectionalDoorBlock extends Block {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    private static final VoxelShape CLOSED_X = Block.box(6, 0, 0, 10, 16, 16), CLOSED_Z = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape OPEN_X = Block.box(6, 14, 0, 10, 16, 16), OPEN_Z = Block.box(0, 14, 6, 16, 16, 10);

    public SectionalDoorBlock(Properties p) {
        super(p);
        registerDefaultState(stateDefinition.any().setValue(OPEN, false).setValue(FACING, Direction.NORTH));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        b.add(OPEN, FACING);
    }

    @Override
    public BlockState getStateForPlacement(net.minecraft.world.item.context.BlockPlaceContext ctx) {
        return defaultBlockState().setValue(FACING, ctx.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        boolean x = s.getValue(FACING).getAxis() == Direction.Axis.X;
        return s.getValue(OPEN) ? x ? OPEN_X : OPEN_Z : x ? CLOSED_X : CLOSED_Z;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState s, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return s.getValue(OPEN) ? Shapes.empty() : getShape(s, level, pos, ctx);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            if (state.getValue(OPEN)) {
                set((ServerLevel) level, group(level, pos), false);
            } else {
                open((ServerLevel) level, pos, 160);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Panneaux de la même baie (contigus), le premier étant le plus bas. */
    private static List<BlockPos> group(Level level, BlockPos start) {
        List<BlockPos> out = new ArrayList<>();
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>(List.of(start.immutable()));
        seen.add(start.immutable());
        while (!queue.isEmpty() && out.size() < 64) {
            BlockPos p = queue.poll();
            if (!(level.getBlockState(p).getBlock() instanceof SectionalDoorBlock)) {
                continue;
            }
            out.add(p);
            for (Direction d : Direction.values()) {
                BlockPos n = p.relative(d);
                if (seen.add(n)) {
                    queue.add(n);
                }
            }
        }
        out.sort(java.util.Comparator.comparingLong(BlockPos::asLong));
        return out;
    }

    private static void set(ServerLevel level, List<BlockPos> door, boolean open) {
        boolean changed = false;
        for (BlockPos p : door) {
            BlockState s = level.getBlockState(p);
            if (s.getValue(OPEN) != open) {
                level.setBlock(p, s.setValue(OPEN, open), Block.UPDATE_CLIENTS);
                changed = true;
            }
        }
        if (changed) {
            level.playSound(null, door.get(0), fr.modeminecraft.audio.Audio.event("prop.blast_door"), SoundSource.BLOCKS, 1.2f, open ? 1f : 0.9f);
        }
    }

    /** Ouvre la baie pour au moins « ticks » ticks. */
    public static void open(ServerLevel level, BlockPos pos, int ticks) {
        List<BlockPos> door = group(level, pos);
        if (door.isEmpty()) {
            return;
        }
        set(level, door, true);
        level.scheduleTick(door.get(0), level.getBlockState(door.get(0)).getBlock(), ticks);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        List<BlockPos> door = group(level, pos);
        if (door.isEmpty()) {
            return;
        }
        AABB area = new AABB(door.get(0));
        for (BlockPos p : door) {
            area = area.minmax(new AABB(p));
        }
        AABB frame = area.inflate(0.3);
        if (!level.getEntitiesOfClass(fr.modeminecraft.entity.VehicleEntity.class, area.inflate(1.5)).stream().allMatch(v -> Math.abs(v.speed()) < 0.02f && !v.getBoundingBox().intersects(frame))) {
            level.scheduleTick(pos, this, 40);                                  // un engin passe la porte
            return;
        }
        if (!level.getEntitiesOfClass(Player.class, area.inflate(1.5), p -> !p.isSpectator()).isEmpty()) {
            level.scheduleTick(pos, this, 40);
            return;
        }
        set(level, door, false);
    }
}
