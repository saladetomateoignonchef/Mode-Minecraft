package fr.modeminecraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;

/**
 * Lumière invisible posée devant les lampes du casque EVA. Elle s'éteint d'elle-même dès que la lampe ne la rafraîchit
 * plus (y compris après un redémarrage : la table est alors vide et le tick programmé la retire).
 */
public class EvaLampBlock extends Block {
    private static final Map<GlobalPos, Long> REFRESHED = new HashMap<>();

    public EvaLampBlock(Properties properties) {
        super(properties);
    }

    /** Pose ou prolonge une lumière ; ne remplace que de l'air. */
    public static void light(ServerLevel level, BlockPos pos, Block lamp) {
        BlockState state = level.getBlockState(pos);
        if (state.is(lamp)) {
            REFRESHED.put(GlobalPos.of(level.dimension(), pos.immutable()), level.getGameTime());
        } else if (state.isAir()) {
            REFRESHED.put(GlobalPos.of(level.dimension(), pos.immutable()), level.getGameTime());
            level.setBlock(pos, lamp.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            level.scheduleTick(pos, lamp, 6);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        GlobalPos key = GlobalPos.of(level.dimension(), pos);
        Long last = REFRESHED.get(key);
        if (last != null && level.getGameTime() - last < 5) {
            level.scheduleTick(pos, this, 6);
            return;
        }
        REFRESHED.remove(key);
        level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.INVISIBLE;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return true;
    }
}
