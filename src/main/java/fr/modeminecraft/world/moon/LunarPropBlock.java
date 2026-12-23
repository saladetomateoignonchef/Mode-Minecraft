package fr.modeminecraft.world.moon;

import com.mojang.serialization.MapCodec;
import fr.modeminecraft.registry.ModParticles;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Objets plantés sur la Lune : drapeau (mât à barre horizontale, qui reste tendu sans vent) et balise radio, signalée
 * sur l'affichage du casque.
 */
public class LunarPropBlock extends HorizontalDirectionalBlock {
    private final boolean beacon;

    public LunarPropBlock(boolean beacon, Properties properties) {
        super(properties);
        this.beacon = beacon;
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return simpleCodec(p -> new LunarPropBlock(beacon, p));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return beacon ? Block.box(3, 0, 3, 13, 16, 13) : Block.box(6.5, 0, 6.5, 9.5, 16, 9.5);
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        if (level instanceof ServerLevel server) {
            server.sendParticles(ModParticles.LUNAR_DUST.get(), pos.getX() + 0.5, pos.getY() + 0.1, pos.getZ() + 0.5, 40, 0.25, 0.05, 0.25, 0.07);
            server.playSound(null, pos, ModSounds.EVA_STEP.get(), SoundSource.BLOCKS, 1.0f, 0.6f);
        }
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (beacon && level instanceof ServerLevel server && !old.is(this)) {
            MoonData.get(server).setBeacon(server, pos, true);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (beacon && level instanceof ServerLevel server && !next.is(this)) {
            MoonData.get(server).setBeacon(server, pos, false);
        }
        super.onRemove(state, level, pos, next, moving);
    }
}
