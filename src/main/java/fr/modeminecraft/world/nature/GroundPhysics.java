package fr.modeminecraft.world.nature;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;

/** Nature du sol sous un véhicule : boue (dont la terre détrempée par la pluie), sable mou ou neige profonde, glace. */
public final class GroundPhysics {
    public enum Ground { FIRM, MUD, SOFT, ICE }

    public static Ground under(Entity e) {
        Level level = e.level();
        BlockState here = level.getBlockState(BlockPos.containing(e.getX(), e.getY() + 0.05, e.getZ()));
        if (here.is(Blocks.SNOW) && here.getValue(SnowLayerBlock.LAYERS) >= 3 || here.is(Blocks.POWDER_SNOW)) {
            return Ground.SOFT;
        }
        BlockPos below = BlockPos.containing(e.getX(), e.getY() - 0.3, e.getZ());
        BlockState s = level.getBlockState(below);
        if (s.is(BlockTags.ICE)) {
            return Ground.ICE;
        }
        if (s.is(Blocks.MUD) || s.is(Blocks.MUDDY_MANGROVE_ROOTS)) {
            return Ground.MUD;
        }
        if (s.is(BlockTags.SAND) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.SOUL_SAND)) {
            return Ground.SOFT;
        }
        boolean earth = s.is(BlockTags.DIRT) || s.is(Blocks.DIRT_PATH) || s.is(Blocks.FARMLAND);
        return earth && !s.is(Blocks.GRASS_BLOCK) && level.isRainingAt(below.above()) ? Ground.MUD : Ground.FIRM;
    }

    /** Gerbes de boue (ou de sable, de neige) projetées par les roues ou les chenilles, côté client. */
    public static void spray(Entity e, Ground ground, float speed, float halfWidth) {
        if (!e.level().isClientSide || ground != Ground.MUD && ground != Ground.SOFT || Math.abs(speed) < 0.08F) {
            return;
        }
        BlockState s = e.level().getBlockState(BlockPos.containing(e.getX(), e.getY() - 0.3, e.getZ()));
        if (s.isAir()) {
            return;
        }
        double rad = Math.toRadians(e.getYRot());
        double bx = Math.sin(rad) * 1.4, bz = -Math.cos(rad) * 1.4;
        for (int side = -1; side <= 1; side += 2) {
            double x = e.getX() + bx + Math.cos(rad) * halfWidth * side, z = e.getZ() + bz + Math.sin(rad) * halfWidth * side;
            e.level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, s), x, e.getY() + 0.2, z, bx * 0.1, 0.25, bz * 0.1);
        }
    }

    private GroundPhysics() {}
}
