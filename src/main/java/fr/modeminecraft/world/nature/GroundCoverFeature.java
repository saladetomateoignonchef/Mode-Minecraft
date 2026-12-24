package fr.modeminecraft.world.nature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.world.map.MapChunkGenerator;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Sol vivant d'un chunk : herbes, fougères, tapis de feuilles ou d'aiguilles, fleurs et galets selon le milieu, et
 * quelques rochers aux formes arrondies (dalles et marches autour d'un noyau).
 */
public class GroundCoverFeature extends Feature<GroundCoverFeature.Config> {
    public record Config(String theme) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("theme").forGetter(Config::theme)).apply(i, Config::new));
    }

    public GroundCoverFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        ChunkPos chunk = new ChunkPos(ctx.origin());
        if (ctx.chunkGenerator() instanceof MapChunkGenerator && MapPlan.get().built(chunk)) {
            return false;
        }
        RandomSource r = ctx.random();
        String theme = ctx.config().theme();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                m.set(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
                BlockState here = level.getBlockState(m);
                if (!here.isAir() || !level.getFluidState(m).isEmpty()) {
                    continue;
                }
                cover(level, m.immutable(), theme, r);
            }
        }
        boulders(level, chunk, theme, r);
        forage(level, chunk, theme, r);
        if (theme.equals("volcanic")) {
            volcanic(level, chunk, r);
        }
        return true;
    }

    /** À récolter : plantes médicinales, baies, champignons, suintements de pétrole, sources et caisses perdues. */
    private static void forage(WorldGenLevel level, ChunkPos chunk, String theme, RandomSource r) {
        boolean green = theme.equals("forest") || theme.equals("conifer") || theme.equals("meadow");
        if (green && r.nextFloat() < 0.18F) {
            for (int i = 0; i < 4; i++) {
                scatter(level, chunk, r, ModBlocks.MEDICINAL_HERB.get().defaultBlockState());
            }
        }
        if (theme.equals("conifer") && r.nextFloat() < 0.12F) {
            BlockState bush = Blocks.SWEET_BERRY_BUSH.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.SweetBerryBushBlock.AGE, 3);
            for (int i = 0; i < 3; i++) {
                scatter(level, chunk, r, bush);
            }
            scatter(level, chunk, r, Blocks.RED_MUSHROOM.defaultBlockState());
        }
        if ((theme.equals("arid") || theme.equals("waste")) && r.nextFloat() < 0.012F) {
            for (int i = 0; i < 5; i++) {
                scatter(level, chunk, r, ModBlocks.OIL_SEEP.get().defaultBlockState());
            }
        }
        if ((theme.equals("conifer") || theme.equals("rock") || theme.equals("forest")) && r.nextFloat() < 0.012F) {
            int x = chunk.getMinBlockX() + 2 + r.nextInt(12), z = chunk.getMinBlockZ() + 2 + r.nextInt(12);
            BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, z);
            if (level.getBlockState(p).isFaceSturdy(level, p, Direction.UP)) {
                level.setBlock(p, ModBlocks.WATER_SPRING.get().defaultBlockState(), 2);
                for (Direction d : Direction.Plane.HORIZONTAL) {
                    level.setBlock(p.relative(d), Blocks.MOSSY_COBBLESTONE.defaultBlockState(), 2);
                }
            }
        }
        // caisse de ravitaillement perdue, sous les restes de son parachute
        if (r.nextFloat() < 0.006F) {
            int x = chunk.getMinBlockX() + 2 + r.nextInt(12), z = chunk.getMinBlockZ() + 2 + r.nextInt(12);
            BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
            if (level.getFluidState(p).isEmpty() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                level.setBlock(p, Blocks.BARREL.defaultBlockState().setValue(net.minecraft.world.level.block.BarrelBlock.FACING, Direction.UP), 2);
                net.minecraft.world.RandomizableContainer.setBlockEntityLootTable(level, r, p, net.minecraft.resources.ResourceKey.create(
                        net.minecraft.core.registries.Registries.LOOT_TABLE,
                        fr.modeminecraft.ModeMinecraft.id(r.nextBoolean() ? "chests/camp_supplies" : "chests/military_crate")));
                for (int i = 0; i < 6; i++) {
                    BlockPos q = p.offset(r.nextInt(5) - 2, 0, r.nextInt(5) - 2);
                    q = new BlockPos(q.getX(), level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, q.getX(), q.getZ()), q.getZ());
                    if (!q.equals(p)) {
                        set(level, q, Blocks.WHITE_CARPET);
                    }
                }
            }
        }
    }

    private static void scatter(WorldGenLevel level, ChunkPos chunk, RandomSource r, BlockState state) {
        int x = chunk.getMinBlockX() + r.nextInt(16), z = chunk.getMinBlockZ() + r.nextInt(16);
        BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
        BlockState there = level.getBlockState(p);
        if ((there.isAir() || there.canBeReplaced()) && there.getFluidState().isEmpty() && state.canSurvive(level, p)) {
            level.setBlock(p, state, 2);
        }
    }

    /** Bassins acides turquoise frangés de soufre et fumerolles. */
    private static void volcanic(WorldGenLevel level, ChunkPos chunk, RandomSource r) {
        if (r.nextFloat() < 0.16F) {
            int cx = chunk.getMinBlockX() + 7 + r.nextInt(3), cz = chunk.getMinBlockZ() + 7 + r.nextInt(3);
            int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, cx, cz) - 1;
            float radius = 2.0F + r.nextFloat() * 2.5F;
            boolean flat = true;
            for (int a = 0; a < 8 && flat; a++) {
                int x = cx + Math.round((radius + 1) * (float) Math.cos(a * Math.PI / 4)), z = cz + Math.round((radius + 1) * (float) Math.sin(a * Math.PI / 4));
                flat = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1 >= y - 2;   // la margelle rattrape la pente
            }
            if (flat) {
                for (int dx = -6; dx <= 6; dx++) {
                    for (int dz = -6; dz <= 6; dz++) {
                        double d = Math.hypot(dx, dz);
                        BlockPos p = new BlockPos(cx + dx, y, cz + dz);
                        if (d <= radius) {
                            level.setBlock(p, Blocks.WATER.defaultBlockState(), 2);
                            level.setBlock(p.below(), (d < radius - 1.2 ? Blocks.WATER : Blocks.PRISMARINE).defaultBlockState(), 2);
                            level.setBlock(p.below(2), Blocks.PRISMARINE.defaultBlockState(), 2);
                            level.setBlock(p.above(), Blocks.AIR.defaultBlockState(), 2);
                        } else if (d <= radius + 1.3) {
                            level.setBlock(p, (r.nextBoolean() ? Blocks.YELLOW_TERRACOTTA : r.nextBoolean() ? Blocks.ORANGE_TERRACOTTA
                                    : Blocks.OCHRE_FROGLIGHT).defaultBlockState(), 2);
                            for (BlockPos q = p.below(); q.getY() >= y - 2 && level.getBlockState(q).canBeReplaced(); q = q.below()) {
                                level.setBlock(q, Blocks.YELLOW_TERRACOTTA.defaultBlockState(), 2);
                            }
                        }
                    }
                }
            }
        }
        if (r.nextFloat() < 0.3F) {
            int x = chunk.getMinBlockX() + r.nextInt(16), z = chunk.getMinBlockZ() + r.nextInt(16);
            BlockPos p = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
            if (level.getBlockState(p).isAir() && level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP)) {
                level.setBlock(p, ModBlocks.STEAM_VENT.get().defaultBlockState(), 2);
            }
        }
    }

    private static void cover(WorldGenLevel level, BlockPos p, String theme, RandomSource r) {
        BlockState ground = level.getBlockState(p.below());
        boolean grassy = ground.is(Blocks.GRASS_BLOCK) || ground.is(Blocks.PODZOL) || ground.is(Blocks.MOSS_BLOCK) || ground.is(Blocks.MUD);
        boolean stony = ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.GRAVEL) || ground.is(Blocks.BASALT)
                || ground.is(Blocks.BLACKSTONE);
        boolean sandy = ground.is(BlockTags.SAND) || ground.is(Blocks.COARSE_DIRT) || ground.is(BlockTags.TERRACOTTA)
                || ground.is(Blocks.CALCITE) || ground.is(Blocks.CLAY);
        float roll = r.nextFloat();
        if (stony) {
            if (roll < 0.05F) {
                set(level, p, ModBlocks.PEBBLES.get());
            }
            return;
        }
        if (sandy) {
            if (roll < 0.012F) {
                set(level, p, Blocks.DEAD_BUSH);
            } else if (roll < 0.04F) {
                set(level, p, ModBlocks.PEBBLES.get());
            }
            return;
        }
        if (!grassy) {
            return;
        }
        switch (theme) {
            case "forest" -> {
                if (roll < 0.22F) {
                    set(level, p, ModBlocks.LEAF_LITTER.get());
                } else if (roll < 0.50F) {
                    set(level, p, Blocks.SHORT_GRASS);
                } else if (roll < 0.62F) {
                    set(level, p, Blocks.FERN);
                } else if (roll < 0.64F) {
                    set(level, p, r.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.LILY_OF_THE_VALLEY);
                }
            }
            case "conifer" -> {
                if (roll < 0.28F) {
                    set(level, p, ModBlocks.NEEDLE_LITTER.get());
                } else if (roll < 0.50F) {
                    set(level, p, Blocks.FERN);
                } else if (roll < 0.62F) {
                    tall(level, p, Blocks.LARGE_FERN);
                } else if (roll < 0.70F) {
                    set(level, p, Blocks.SHORT_GRASS);
                } else if (roll < 0.73F) {
                    set(level, p, Blocks.MOSS_CARPET);
                }
            }
            case "meadow" -> {
                if (roll < 0.52F) {
                    set(level, p, Blocks.SHORT_GRASS);
                } else if (roll < 0.66F) {
                    tall(level, p, Blocks.TALL_GRASS);
                } else if (roll < 0.69F) {
                    set(level, p, switch (r.nextInt(4)) {
                        case 0 -> Blocks.OXEYE_DAISY;
                        case 1 -> Blocks.CORNFLOWER;
                        case 2 -> Blocks.POPPY;
                        default -> Blocks.AZURE_BLUET;
                    });
                }
            }
            case "swamp" -> {
                if (roll < 0.35F) {
                    set(level, p, Blocks.SHORT_GRASS);
                } else if (roll < 0.52F) {
                    tall(level, p, Blocks.TALL_GRASS);
                } else if (roll < 0.60F) {
                    set(level, p, Blocks.FERN);
                } else if (roll < 0.68F) {
                    set(level, p, ModBlocks.LEAF_LITTER.get());
                }
            }
            case "waste" -> {
                if (roll < 0.20F) {
                    set(level, p, Blocks.SHORT_GRASS);
                } else if (roll < 0.26F) {
                    set(level, p, Blocks.DEAD_BUSH);
                } else if (roll < 0.34F) {
                    set(level, p, ModBlocks.LEAF_LITTER.get());
                }
            }
            default -> {
                if (roll < 0.25F) {
                    set(level, p, Blocks.SHORT_GRASS);
                }
            }
        }
    }

    private static void set(WorldGenLevel level, BlockPos p, Block block) {
        BlockState s = block.defaultBlockState();
        if (s.canSurvive(level, p)) {
            level.setBlock(p, s, 2);
        }
    }

    private static void tall(WorldGenLevel level, BlockPos p, Block block) {
        if (block.defaultBlockState().canSurvive(level, p) && level.getBlockState(p.above()).isAir()) {
            DoublePlantBlock.placeAt(level, block.defaultBlockState(), p, 2);
        }
    }

    /** Rochers : de la pierre à demi enfouie aux arêtes adoucies, plus nombreux en montagne et au bord de l'eau. */
    private static void boulders(WorldGenLevel level, ChunkPos chunk, String theme, RandomSource r) {
        float chance = switch (theme) {
            case "rock" -> 0.9F;
            case "conifer" -> 0.3F;
            case "forest", "waste" -> 0.12F;
            case "meadow" -> 0.05F;
            case "swamp" -> 0.0F;
            default -> 0.15F;
        };
        for (int n = theme.equals("rock") ? 3 : 1; n > 0; n--) {
            if (r.nextFloat() >= chance) {
                continue;
            }
            int x = chunk.getMinBlockX() + 3 + r.nextInt(10), z = chunk.getMinBlockZ() + 3 + r.nextInt(10);
            BlockPos c = new BlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z), z);
            BlockState ground = level.getBlockState(c.below());
            boolean dry = ground.is(BlockTags.TERRACOTTA) || ground.is(BlockTags.SAND);
            if (!ground.is(BlockTags.DIRT) && !ground.is(BlockTags.BASE_STONE_OVERWORLD) && !ground.is(Blocks.GRAVEL) && !dry) {
                continue;
            }
            Block[] kind = dry ? new Block[]{Blocks.SANDSTONE, Blocks.SANDSTONE_SLAB, Blocks.SANDSTONE_STAIRS}
                    : r.nextBoolean() ? new Block[]{Blocks.ANDESITE, Blocks.ANDESITE_SLAB, Blocks.ANDESITE_STAIRS}
                    : new Block[]{Blocks.MOSSY_COBBLESTONE, Blocks.MOSSY_COBBLESTONE_SLAB, Blocks.MOSSY_COBBLESTONE_STAIRS};
            boulder(level, c, 0.8F + r.nextFloat() * (theme.equals("rock") ? 1.8F : 1.1F), kind, r);
            if ((theme.equals("rock") || theme.equals("conifer")) && r.nextFloat() < 0.25F) {
                Block ore = switch (r.nextInt(5)) {
                    case 0, 1 -> Blocks.COAL_ORE;
                    case 2, 3 -> Blocks.IRON_ORE;
                    default -> Blocks.COPPER_ORE;
                };
                for (int i = 0; i < 4; i++) {
                    BlockPos vein = c.offset(r.nextInt(3) - 1, r.nextInt(2) - 1, r.nextInt(3) - 1);
                    if (level.getBlockState(vein).is(kind[0])) {
                        level.setBlock(vein, ore.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    private static void boulder(WorldGenLevel level, BlockPos c, float radius, Block[] kind, RandomSource r) {
        int n = (int) Math.ceil(radius);
        float high = radius * (0.55F + r.nextFloat() * 0.3F);
        java.util.List<BlockPos> core = new java.util.ArrayList<>();
        for (int dx = -n; dx <= n; dx++) {
            for (int dy = -1; dy <= n; dy++) {
                for (int dz = -n; dz <= n; dz++) {
                    float d = (dx * dx + dz * dz) / (radius * radius) + (dy * dy) / (high * high);
                    BlockPos p = c.offset(dx, dy, dz);
                    BlockState there = level.getBlockState(p);
                    if (d <= 1.0F && (there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty() || dy < 0)) {
                        level.setBlock(p, kind[0].defaultBlockState(), 2);
                        core.add(p);
                    }
                }
            }
        }
        // pourtour adouci
        for (BlockPos p : core) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos q = p.relative(d);
                if (q.getY() < c.getY() || !level.getBlockState(q).isAir() || !level.getBlockState(q.below()).isFaceSturdy(level, q.below(), Direction.UP)) {
                    continue;
                }
                float roll = r.nextFloat();
                if (roll < 0.3F) {
                    level.setBlock(q, kind[1].defaultBlockState(), 2);
                } else if (roll < 0.55F) {
                    level.setBlock(q, kind[2].defaultBlockState().setValue(StairBlock.FACING, d.getOpposite()), 2);
                }
            }
            if (level.getBlockState(p.above()).isAir() && r.nextFloat() < 0.35F) {
                level.setBlock(p.above(), kind[1].defaultBlockState().setValue(SlabBlock.TYPE, net.minecraft.world.level.block.state.properties.SlabType.BOTTOM), 2);
            }
        }
    }
}
