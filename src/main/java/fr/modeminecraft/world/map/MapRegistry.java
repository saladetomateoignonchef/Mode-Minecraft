package fr.modeminecraft.world.map;

import com.mojang.serialization.MapCodec;
import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Déclaration des briques du monde « Guerre froide ». */
public final class MapRegistry {
    private static final DeferredRegister<MapCodec<? extends ChunkGenerator>> GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, ModeMinecraft.MODID);
    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, ModeMinecraft.MODID);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITIES =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, ModeMinecraft.MODID);

    static {
        GENERATORS.register("map", () -> MapChunkGenerator.CODEC);
        GENERATORS.register("moon", () -> fr.modeminecraft.world.moon.MoonChunkGenerator.CODEC);
        BIOME_SOURCES.register("map", () -> MapBiomeSource.CODEC);
        DENSITIES.register("map_height", () -> MapDensity.CODEC.codec());
    }

    public static void register(IEventBus bus) {
        GENERATORS.register(bus);
        BIOME_SOURCES.register(bus);
        DENSITIES.register(bus);
    }

    private MapRegistry() {}
}
