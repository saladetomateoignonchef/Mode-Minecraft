package fr.modeminecraft.world.map;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;

/**
 * Générateur de la carte « Guerre froide ». Le terrain vient de {@link MapDensity} et la surface des règles
 * ordinaires de Minecraft ; seules les structures de la carte (ensembles « map_... », à position fixe) et les forts
 * de l'End sont générées : ni villages, ni temples, ni villes placées au hasard.
 */
public class MapChunkGenerator extends NoiseBasedChunkGenerator {
    public static final MapCodec<MapChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource),
            NoiseGeneratorSettings.CODEC.fieldOf("settings").forGetter(NoiseBasedChunkGenerator::generatorSettings)
    ).apply(i, MapChunkGenerator::new));

    public MapChunkGenerator(BiomeSource biomes, Holder<NoiseGeneratorSettings> settings) {
        super(biomes, settings);
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> sets, RandomState random, long seed) {
        return ChunkGeneratorStructureState.createForFlat(random, seed, biomeSource, sets.listElements().filter(set -> {
            ResourceLocation id = set.key().location();
            return id.getNamespace().equals(ModeMinecraft.MODID) && id.getPath().startsWith("map_")
                    || id.equals(ResourceLocation.withDefaultNamespace("strongholds"));
        }).map(set -> (Holder<StructureSet>) set));
    }

    /** Grottes et ravins partout, sauf sous les ouvrages de la carte (rien ne doit les éventrer). */
    @Override
    public void applyCarvers(WorldGenRegion region, long seed, RandomState random, BiomeManager biomes, StructureManager structures,
                             ChunkAccess chunk, GenerationStep.Carving step) {
        if (!MapPlan.get().built(chunk.getPos())) {
            super.applyCarvers(region, seed, random, biomes, structures, chunk, step);
        }
    }

    /** Hauteur lue directement sur la carte (bien plus rapide que de calculer la colonne de bruit). */
    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        int floor = (int) Math.ceil(MapPlan.get().surface(x, z));
        boolean ignoresWater = type == Heightmap.Types.OCEAN_FLOOR_WG || type == Heightmap.Types.OCEAN_FLOOR;
        return ignoresWater ? floor : Math.max(floor, getSeaLevel());
    }
}
