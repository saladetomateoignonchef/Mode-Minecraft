package fr.modeminecraft.client.space;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;

/** Grain de régolithe : pas d'air, donc pas de frottement ; une parabole nette et il retombe. */
public class LunarDustParticle extends TextureSheetParticle {
    protected LunarDustParticle(ClientLevel level, double x, double y, double z, double vx, double vy, double vz, SpriteSet sprites) {
        super(level, x, y, z);
        xd = vx;
        yd = Math.abs(vy) + 0.02 + random.nextDouble() * 0.04;
        zd = vz;
        gravity = 0.18f;
        friction = 1.0f;
        hasPhysics = true;
        lifetime = 40 + random.nextInt(20);
        quadSize = 0.035f + random.nextFloat() * 0.04f;
        pickSprite(sprites);
    }

    @Override
    public void tick() {
        super.tick();
        if (onGround) {
            remove();
        }
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_OPAQUE;
    }

    public record Provider(SpriteSet sprites) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
                                       double vx, double vy, double vz) {
            return new LunarDustParticle(level, x, y, z, vx, vy, vz, sprites);
        }
    }
}
