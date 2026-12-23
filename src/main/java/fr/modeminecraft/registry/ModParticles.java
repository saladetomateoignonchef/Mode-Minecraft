package fr.modeminecraft.registry;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Particules du mod : douilles éjectées au tir. */
public final class ModParticles {
    public static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, ModeMinecraft.MODID);

    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CASING_BRASS =
            PARTICLES.register("casing_brass", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CASING_STEEL =
            PARTICLES.register("casing_steel", () -> new SimpleParticleType(false));
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CASING_SHELL =
            PARTICLES.register("casing_shell", () -> new SimpleParticleType(false));

    /** Feuille de journal emportée par le vent (rues des villes). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> NEWSPAPER =
            PARTICLES.register("newspaper", () -> new SimpleParticleType(false));

    /** Traînée de condensation d'un avion en haute altitude (blanche, persistante, qui s'élargit). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> CONTRAIL =
            PARTICLES.register("contrail", () -> new SimpleParticleType(true));

    /** Nappe de brume d'altitude (autour des sommets). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MIST = PARTICLES.register("mist", () -> new SimpleParticleType(true));
    /** Luciole (visuelle seulement, silencieuse). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FIREFLY = PARTICLES.register("firefly", () -> new SimpleParticleType(false));
    /** Papillon (teinté par la couleur donnée à la création). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> BUTTERFLY = PARTICLES.register("butterfly", () -> new SimpleParticleType(false));
    /** Empreinte de pas posée à plat sur le sol. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> FOOTPRINT = PARTICLES.register("footprint", () -> new SimpleParticleType(true));
    /** Trace de pneu posée à plat sur le sol. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TIRE_TRACK = PARTICLES.register("tire_track", () -> new SimpleParticleType(true));

    /** Poussière lunaire : retombe en parabole sèche, sans jamais former de nuage. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> LUNAR_DUST =
            PARTICLES.register("lunar_dust", () -> new SimpleParticleType(false));

    /** Point lumineux de la traînée des balles traçantes. */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> TRACER =
            PARTICLES.register("tracer", () -> new SimpleParticleType(true));

    /** Flash de bouche (étoile lumineuse au bout du canon). */
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> MUZZLE_FLASH =
            PARTICLES.register("muzzle_flash", () -> new SimpleParticleType(true));

    /** Laser : point (alpha 255) ou faisceau (alpha plus faible), de la couleur donnée. */
    public static final DeferredHolder<ParticleType<?>, ParticleType<net.minecraft.core.particles.ColorParticleOption>> LASER =
            PARTICLES.register("laser", () -> new ParticleType<net.minecraft.core.particles.ColorParticleOption>(true) {
                @Override
                public com.mojang.serialization.MapCodec<net.minecraft.core.particles.ColorParticleOption> codec() {
                    return net.minecraft.core.particles.ColorParticleOption.codec(this);
                }

                @Override
                public net.minecraft.network.codec.StreamCodec<? super net.minecraft.network.RegistryFriendlyByteBuf,
                        net.minecraft.core.particles.ColorParticleOption> streamCodec() {
                    return net.minecraft.core.particles.ColorParticleOption.streamCodec(this);
                }
            });

    private ModParticles() {}
}
