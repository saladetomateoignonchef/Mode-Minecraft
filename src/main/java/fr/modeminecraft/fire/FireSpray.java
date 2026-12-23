package fr.modeminecraft.fire;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Jet des lances : trajectoire en cloche, extinction des flammes et des personnes en feu, vapeur.
 * Les feux de carburant (au contact d'un véhicule) résistent à l'eau : il faut la mousse.
 */
public final class FireSpray {
    public enum Mode {
        /** Jet bâton : longue portée. */
        JET(22, 0.015, 1, 1),
        /** Jet diffusé : large, courte portée. */
        FOG(11, 0.16, 2, 5),
        /** Mousse : éteint les feux de carburant. */
        FOAM(16, 0.07, 2, 3),
        /** Canon à eau. */
        MONITOR(35, 0.04, 2, 3),
        /** Extincteur portatif. */
        EXTINGUISHER(7, 0.1, 1, 3);

        public final double range, spread;
        public final int radius, streams;

        Mode(double range, double spread, int radius, int streams) {
            this.range = range;
            this.spread = spread;
            this.radius = radius;
            this.streams = streams;
        }

        public boolean foam() {
            return this == FOAM || this == EXTINGUISHER;
        }
    }

    private FireSpray() {}

    public static void spray(ServerLevel level, Vec3 origin, Vec3 look, double range, Mode mode, LivingEntity shooter) {
        boolean draw = level.getGameTime() % 2 == 0;
        for (int i = 0; i < mode.streams; i++) {
            Vec3 dir = look.normalize();
            if (i > 0 || mode == Mode.FOG) {
                var r = level.random;
                dir = dir.add(r.nextGaussian() * mode.spread, r.nextGaussian() * mode.spread, r.nextGaussian() * mode.spread).normalize();
            }
            stream(level, origin, dir, range, mode, shooter, draw);
        }
        if (level.getGameTime() % 8 == 0) {
            level.playSound(null, origin.x, origin.y, origin.z, SoundEvents.GENERIC_SPLASH, SoundSource.PLAYERS, 0.5f, 1.6f);
        }
    }

    private static void stream(ServerLevel level, Vec3 origin, Vec3 dir, double range, Mode mode, LivingEntity shooter, boolean draw) {
        ParticleOptions particle = mode.foam() ? ParticleTypes.SNOWFLAKE : ParticleTypes.FALLING_WATER;
        Vec3 previous = origin;
        for (int k = 1; k <= range; k++) {
            Vec3 p = origin.add(dir.scale(k)).add(0, -0.004 * k * k, 0);        // la gravité courbe le jet
            BlockPos pos = BlockPos.containing(p);
            if (draw && k > 1) {
                level.sendParticles(particle, p.x, p.y, p.z, 2, 0.08, 0.08, 0.08, 0);
                level.sendParticles(mode.foam() ? ParticleTypes.SNOWFLAKE : ParticleTypes.SPLASH,
                        (p.x + previous.x) / 2, (p.y + previous.y) / 2, (p.z + previous.z) / 2, 2, 0.1, 0.1, 0.1, 0);
            }
            previous = p;
            var state = level.getBlockState(pos);
            if (state.getBlock() instanceof BaseFireBlock) {
                extinguish(level, pos, mode, shooter);
            } else if (!state.getCollisionShape(level, pos).isEmpty()) {
                extinguish(level, pos, mode, shooter);                         // flammes accrochées à la paroi touchée
                level.sendParticles(ParticleTypes.SPLASH, p.x, p.y, p.z, 6, 0.3, 0.3, 0.3, 0);
                return;
            }
            if (k % 2 == 0) {
                for (Entity e : level.getEntities(shooter, new AABB(p, p).inflate(1.2), e -> e.isOnFire() || mode == Mode.MONITOR && e instanceof LivingEntity
                        || e instanceof fr.modeminecraft.entity.ElectricCarEntity car && car.burning())) {
                    if (e instanceof fr.modeminecraft.entity.ElectricCarEntity car && car.burning() && mode.foam()) {
                        car.quench();
                    }
                    if (e.isOnFire()) {
                        e.clearFire();
                        level.sendParticles(ParticleTypes.CLOUD, e.getX(), e.getY() + 1, e.getZ(), 6, 0.3, 0.4, 0.3, 0.02);
                    }
                    if (mode == Mode.MONITOR && e != shooter.getVehicle()) {
                        e.push(dir.x * 0.25, 0.05, dir.z * 0.25);
                    }
                }
            }
        }
        extinguish(level, BlockPos.containing(previous), mode, shooter);
    }

    private static void extinguish(ServerLevel level, BlockPos center, Mode mode, LivingEntity shooter) {
        int r = mode.radius;
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-r, -r, -r), center.offset(r, r, r))) {
            if (!(level.getBlockState(pos).getBlock() instanceof BaseFireBlock)) {
                continue;
            }
            level.sendParticles(ParticleTypes.CLOUD, pos.getX() + 0.5, pos.getY() + 0.6, pos.getZ() + 0.5, 4, 0.3, 0.4, 0.3, 0.02);
            if (!mode.foam() && fuel(level, pos)) {
                if (shooter instanceof Player p && level.getGameTime() % 20 == 0) {
                    p.displayClientMessage(Component.translatable("message.modeminecraft.fire.fuel").withStyle(ChatFormatting.RED), true);
                }
                continue;
            }
            level.removeBlock(pos.immutable(), false);
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.3f);
            if (shooter instanceof Player p) {
                reward(level, p);
            }
        }
    }

    /** Feu de carburant : au contact d'un véhicule. */
    private static boolean fuel(ServerLevel level, BlockPos pos) {
        return !level.getEntitiesOfClass(Entity.class, new AABB(pos).inflate(2),
                e -> e instanceof VehicleEntity || e instanceof MilVehicleEntity).isEmpty();
    }

    /** Une émeraude toutes les dix flammes éteintes. */
    private static void reward(ServerLevel level, Player p) {
        int n = p.getPersistentData().getInt("modeminecraft_fires") + 1;
        p.getPersistentData().putInt("modeminecraft_fires", n);
        if (n % 10 == 0) {
            level.addFreshEntity(new ItemEntity(level, p.getX(), p.getY() + 0.5, p.getZ(), new ItemStack(Items.EMERALD)));
            p.displayClientMessage(Component.translatable("message.modeminecraft.fire.reward", n).withStyle(ChatFormatting.GREEN), true);
        }
    }
}
