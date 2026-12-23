package fr.modeminecraft.world.moon;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Générateur de la dimension Lune (voir {@link MoonTerrain} pour le relief). */
public class MoonChunkGenerator extends ChunkGenerator {
    public static final MapCodec<MoonChunkGenerator> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            BiomeSource.CODEC.fieldOf("biome_source").forGetter(g -> g.biomeSource)
    ).apply(i, MoonChunkGenerator::new));

    private volatile MoonTerrain terrain;

    public MoonChunkGenerator(BiomeSource biomes) {
        super(biomes);
    }

    private MoonTerrain terrain(RandomState random) {
        MoonTerrain t = terrain;
        if (t == null) {
            terrain = t = new MoonTerrain(random.getOrCreateRandomFactory(ResourceLocation.fromNamespaceAndPath("modeminecraft", "moon"))
                    .at(0, 0, 0).nextLong());
        }
        return t;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        MoonTerrain terrain = terrain(random);
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        MoonTerrain.Column[][] cols = new MoonTerrain.Column[18][18];
        for (int i = 0; i < 18; i++) {
            for (int j = 0; j < 18; j++) {
                cols[i][j] = terrain.column(x0 + i - 1, z0 + j - 1);
            }
        }
        BlockState dust = ModBlocks.LUNAR_REGOLITH_DUST.get().defaultBlockState();
        BlockState packed = ModBlocks.LUNAR_REGOLITH_PACKED.get().defaultBlockState();
        BlockState basalt = ModBlocks.LUNAR_MARE_BASALT.get().defaultBlockState();
        BlockState anorthosite = ModBlocks.LUNAR_ANORTHOSITE.get().defaultBlockState();
        BlockState helium = ModBlocks.LUNAR_HELIUM3_REGOLITH.get().defaultBlockState();
        BlockState layer = ModBlocks.LUNAR_DUST_LAYER.get().defaultBlockState();
        Heightmap floor = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.OCEAN_FLOOR_WG);
        Heightmap surface = chunk.getOrCreateHeightmapUnprimed(Heightmap.Types.WORLD_SURFACE_WG);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int lx = 0; lx < 16; lx++) {
            for (int lz = 0; lz < 16; lz++) {
                int x = x0 + lx, z = z0 + lz;
                MoonTerrain.Column c = cols[lx + 1][lz + 1];
                int top = (int) Math.floor(c.height());
                double frac = c.height() - top;
                double slope = Math.max(Math.max(Math.abs(c.height() - cols[lx][lz + 1].height()), Math.abs(c.height() - cols[lx + 2][lz + 1].height())),
                        Math.max(Math.abs(c.height() - cols[lx + 1][lz].height()), Math.abs(c.height() - cols[lx + 1][lz + 2].height())));
                BlockState rock = c.highland() ? anorthosite : basalt;
                double patch = terrain.fbm(x / 23.0, z / 23.0, 40, 3);
                BlockState skin;
                if (slope > 1.7) {
                    skin = rock;                                                    // pentes raides : roche à nu
                } else if (c.rim() && terrain.rand(x, z, 41) < 0.4) {
                    skin = anorthosite;                                             // blocs clairs des rebords
                } else if (!c.highland() && patch > 0.68) {
                    skin = basalt;
                } else {
                    skin = dust;
                }
                boolean he3 = (c.darkFloor() && patch > 0.52) || (c.rille() && patch > 0.5);
                for (int y = 0; y <= top; y++) {
                    BlockState state;
                    if (y == 0) {
                        state = Blocks.BEDROCK.defaultBlockState();
                    } else if (y == top) {
                        state = he3 && terrain.rand(x, z, 42) < 0.5 ? helium : skin;
                    } else if (y >= top - 3) {
                        state = he3 && terrain.rand(x * 31 + y, z, 43) < 0.45 ? helium : packed;
                    } else {
                        state = y > 24 && y < 52 && terrain.rand((x >> 2) * 97 + (y >> 1), z >> 2, 44) < 0.004 ? helium : rock;
                    }
                    chunk.setBlockState(pos.set(x, y, z), state, false);
                    floor.update(lx, y, lz, state);
                    surface.update(lx, y, lz, state);
                }
                // rochers posés sur le sol, sinon couche de poussière qui adoucit les marches
                double roll = terrain.rand(x, z, 45);
                BlockState above = null;
                if (roll < (c.rim() ? 0.028 : 0.0038) && slope < 1.2 && x * x + z * z > 64) {
                    double size = terrain.rand(x, z, 46);
                    var boulder = size < 0.62 ? ModBlocks.LUNAR_BOULDER_SMALL : size < 0.9 ? ModBlocks.LUNAR_BOULDER_MEDIUM
                            : ModBlocks.LUNAR_BOULDER_LARGE;
                    above = boulder.get().defaultBlockState().setValue(HorizontalDirectionalBlock.FACING,
                            Direction.from2DDataValue((int) (terrain.rand(x, z, 47) * 4)));
                } else if (slope <= 1.7 && frac >= 0.125) {
                    above = layer.setValue(SnowLayerBlock.LAYERS, Math.min(7, (int) (frac * 8)));
                }
                if (above != null) {
                    chunk.setBlockState(pos.set(x, top + 1, z), above, false);
                    surface.update(lx, top + 1, lz, above);
                }
            }
        }
        return CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        return (int) Math.floor(terrain(random).column(x, z).height()) + 1;
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor level, RandomState random) {
        int top = (int) Math.floor(terrain(random).column(x, z).height());
        BlockState[] states = new BlockState[top + 1];
        for (int y = 0; y <= top; y++) {
            states[y] = ModBlocks.LUNAR_MARE_BASALT.get().defaultBlockState();
        }
        return new NoiseColumn(0, states);
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures,
                             ChunkAccess chunk, GenerationStep.Carving step) {
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
    }

    @Override
    public int getGenDepth() {
        return 256;
    }

    @Override
    public int getSeaLevel() {
        return 0;
    }

    @Override
    public int getMinY() {
        return 0;
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
    }
}
