package fr.modeminecraft.world.nature;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.modeminecraft.block.nature.SaguaroBlock;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.world.city.CityPlanner;
import fr.modeminecraft.world.map.MapChunkGenerator;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/**
 * Arbres à la silhouette organique, à la place des arbres cubiques : troncs courbes et évasés, racines apparentes,
 * branches, houppiers irréguliers et ajourés ; arbres morts, troncs couchés, souches et saguaros à bras.
 */
public class OrganicTreeFeature extends Feature<OrganicTreeFeature.Config> {
    public record Config(String species) implements FeatureConfiguration {
        public static final Codec<Config> CODEC = RecordCodecBuilder.create(i -> i.group(
                Codec.STRING.fieldOf("species").forGetter(Config::species)).apply(i, Config::new));
    }

    public OrganicTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> ctx) {
        WorldGenLevel level = ctx.level();
        ServerLevel server = level.getLevel();
        BlockPos base = ctx.origin();
        RandomSource r = ctx.random();
        String species = ctx.config().species();
        if (ctx.chunkGenerator() instanceof MapChunkGenerator) {
            if (MapPlan.get().built(new ChunkPos(base))) {
                return false;                                               // pas d'arbres à travers les ouvrages
            }
        } else if (server != null) {
            CityPlanner.Env env = new CityPlanner.Env(level.getSeed(), ctx.chunkGenerator(), server.getChunkSource().randomState(), level,
                    level.registryAccess());
            if (CityPlanner.cityAt(env, base.getX(), base.getZ(), 8) != null) {
                return false;
            }
        }
        boolean wet = species.equals("cypress");
        BlockPos floor = base;
        int depth = 0;
        while (depth < 3 && level.getFluidState(floor).is(FluidTags.WATER)) {
            floor = floor.above();
            depth++;
        }
        BlockState ground = level.getBlockState(base.below());
        boolean soil = ground.is(BlockTags.DIRT) || ground.is(Blocks.MUD) || ground.is(Blocks.SNOW_BLOCK);
        boolean arid = ground.is(BlockTags.SAND) || ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.COARSE_DIRT);
        boolean rock = ground.is(BlockTags.BASE_STONE_OVERWORLD) || ground.is(Blocks.BASALT) || ground.is(Blocks.SMOOTH_BASALT);
        boolean ok = switch (species) {
            case "saguaro" -> arid;
            case "dead" -> soil || arid || rock;
            default -> soil;
        };
        if (!ok || depth > 0 && !wet || depth > 2) {
            return false;
        }
        switch (species) {
            case "sequoia" -> sequoia(level, base, r);
            case "douglas" -> conifer(level, base, r, 24 + r.nextInt(10), 1.2F, 0.32F, 5.0F, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
            case "spruce" -> conifer(level, base, r, 11 + r.nextInt(9), 0.6F, 0.18F, 3.6F, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
            case "pine" -> conifer(level, base, r, 14 + r.nextInt(8), 0.6F, 0.55F, 3.4F, Blocks.SPRUCE_LOG, Blocks.SPRUCE_LEAVES);
            case "red_pine" -> conifer(level, base, r, 10 + r.nextInt(8), 0.6F, 0.3F, 3.2F, Blocks.SPRUCE_LOG, Blocks.OAK_LEAVES);
            case "birch" -> slender(level, base, r, 9 + r.nextInt(6), Blocks.BIRCH_LOG, Blocks.BIRCH_LEAVES, Blocks.BIRCH_FENCE);
            case "poplar" -> poplar(level, base, r);
            case "oak" -> broadleaf(level, base, r, 6 + r.nextInt(4), 0.7F, 3 + r.nextInt(3), Blocks.OAK_LOG, Blocks.OAK_LEAVES);
            case "big_oak" -> broadleaf(level, base, r, 9 + r.nextInt(5), 1.3F, 5 + r.nextInt(3), Blocks.DARK_OAK_LOG, Blocks.DARK_OAK_LEAVES);
            case "jungle" -> broadleaf(level, base, r, 14 + r.nextInt(10), 1.0F, 4 + r.nextInt(3), Blocks.JUNGLE_LOG, Blocks.JUNGLE_LEAVES);
            case "cypress" -> cypress(level, base, r, depth);
            case "dead" -> dead(level, base, r);
            case "fallen" -> fallen(level, base, r);
            case "saguaro" -> saguaro(level, base, r);
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ pose
    private static boolean replaceable(WorldGenLevel level, BlockPos p) {
        BlockState s = level.getBlockState(p);
        return s.isAir() || s.is(BlockTags.LEAVES) || s.canBeReplaced() || s.is(Blocks.VINE);
    }

    private static void wood(WorldGenLevel level, BlockPos p, Block log, Direction.Axis axis) {
        if (replaceable(level, p)) {
            level.setBlock(p, log.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis), 2);
        }
    }

    private static void put(WorldGenLevel level, BlockPos p, BlockState s) {
        if (replaceable(level, p)) {
            level.setBlock(p, s, 2);
        }
    }

    private static void leaf(WorldGenLevel level, BlockPos p, Block leaves) {
        BlockState there = level.getBlockState(p);
        if (there.isAir() || there.canBeReplaced() && there.getFluidState().isEmpty()) {
            level.setBlock(p, leaves.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true), 2);
        }
    }

    /** Masse de feuillage : ellipsoïde au bord déchiqueté. */
    private static void clump(WorldGenLevel level, BlockPos c, float rx, float ry, Block leaves, RandomSource r) {
        int x = Mth.ceil(rx), y = Mth.ceil(ry);
        for (int dx = -x; dx <= x; dx++) {
            for (int dy = -y; dy <= y; dy++) {
                for (int dz = -x; dz <= x; dz++) {
                    float d = (dx * dx + dz * dz) / (rx * rx) + dy * dy / (ry * ry);
                    if (d <= 1.0F && (d < 0.55F || r.nextFloat() < 0.72F)) {
                        leaf(level, c.offset(dx, dy, dz), leaves);
                    }
                }
            }
        }
    }

    /** Tranche ronde de tronc. */
    private static void slice(WorldGenLevel level, BlockPos c, float radius, Block log) {
        int n = Mth.ceil(radius);
        for (int dx = -n; dx <= n; dx++) {
            for (int dz = -n; dz <= n; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 0.4F) {
                    wood(level, c.offset(dx, 0, dz), log, Direction.Axis.Y);
                }
            }
        }
    }

    /** Branche droite de `length` blocs dans la direction `angle`, montant de `rise` ; renvoie son extrémité. */
    private static BlockPos branch(WorldGenLevel level, BlockPos from, double angle, int length, float rise, Block log) {
        BlockPos p = from;
        for (int i = 1; i <= length; i++) {
            p = from.offset((int) Math.round(Math.cos(angle) * i), Math.round(rise * i), (int) Math.round(Math.sin(angle) * i));
            wood(level, p, log, Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle)) ? Direction.Axis.X : Direction.Axis.Z);
        }
        return p;
    }

    /** Racines évasées qui plongent dans le sol autour du pied. */
    private static void roots(WorldGenLevel level, BlockPos base, RandomSource r, int count, float from, int reach, Block log) {
        double a = r.nextDouble() * Math.PI * 2;
        for (int k = 0; k < count; k++) {
            double angle = a + k * Math.PI * 2 / count + r.nextDouble() * 0.5;
            for (int i = 0; i <= reach; i++) {
                double d = from + i * 0.8;
                BlockPos p = base.offset((int) Math.round(Math.cos(angle) * d), Math.max(-1, 2 - i), (int) Math.round(Math.sin(angle) * d));
                wood(level, p, log, Direction.Axis.Y);
                for (BlockPos q = p.below(); q.getY() >= base.getY() - 2 && replaceable(level, q); q = q.below()) {
                    wood(level, q, log, Direction.Axis.Y);
                }
            }
        }
    }

    // ------------------------------------------------------------------ essences
    private static void sequoia(WorldGenLevel level, BlockPos base, RandomSource r) {
        int height = 35 + r.nextInt(21);
        float radius = 1.7F + r.nextFloat() * 0.7F;
        Block log = Blocks.MANGROVE_LOG, leaves = Blocks.SPRUCE_LEAVES;
        for (int y = -1; y < height; y++) {
            float t = Math.max(0, y) / (float) height;
            float wide = radius * (1 - t * 0.72F) + (y < 3 ? (3 - Math.max(y, 0)) * 0.25F : 0);
            slice(level, base.above(y), wide, log);
        }
        roots(level, base, r, 5 + r.nextInt(3), radius, 3, log);
        int start = (int) (height * 0.42F);
        double a = r.nextDouble() * 6;
        for (int y = start; y < height - 2; y += 2) {
            float t = (y - start) / (float) (height - start);
            float reach = 7.0F * (1 - t) + 1.5F;
            for (int k = 0; k < 3; k++) {
                a += 2.4;
                BlockPos tip = branch(level, base.above(y), a, Math.round(reach * (0.6F + r.nextFloat() * 0.5F)), 0.15F, log);
                clump(level, tip, 2.4F + r.nextFloat(), 1.4F, leaves, r);
            }
        }
        clump(level, base.above(height), 2.2F, 3.0F, leaves, r);
        leaf(level, base.above(height + 3), leaves);
    }

    /** Conifère : verticilles de rameaux de plus en plus courts ; `bare` = part de fût nu. */
    private static void conifer(WorldGenLevel level, BlockPos base, RandomSource r, int height, float radius, float bare, float spread,
                                Block log, Block leaves) {
        double bend = r.nextDouble() * 6.28;
        float lean = r.nextFloat() * 1.2F;
        BlockPos top = base;
        for (int y = -1; y < height; y++) {
            float t = Math.max(0, y) / (float) height;
            int ox = (int) Math.round(Math.cos(bend) * lean * t * t), oz = (int) Math.round(Math.sin(bend) * lean * t * t);
            top = base.offset(ox, y, oz);
            slice(level, top, y > height * 0.6F ? 0 : radius * (1 - t * 0.5F), log);
        }
        if (radius >= 1) {
            roots(level, base, r, 4, radius, 1, log);
        }
        int start = Math.max(2, (int) (height * bare));
        for (int y = start; y < height; y++) {
            float t = (y - start) / (float) Math.max(1, height - start);
            float reach = Math.max(1.0F, (spread * (1 - t) + 0.8F) * ((y - start) % 2 == 0 ? 1.0F : 0.62F));
            int ox = (int) Math.round(Math.cos(bend) * lean * (y / (float) height) * (y / (float) height));
            int oz = (int) Math.round(Math.sin(bend) * lean * (y / (float) height) * (y / (float) height));
            int n = Mth.ceil(reach);
            for (int dx = -n; dx <= n; dx++) {
                for (int dz = -n; dz <= n; dz++) {
                    double d = Math.sqrt(dx * dx + dz * dz);
                    if (d > 0 && d <= reach && (d < reach * 0.6 || r.nextFloat() < 0.6F)) {
                        leaf(level, base.offset(ox + dx, y, oz + dz), leaves);
                    }
                }
            }
        }
        leaf(level, top.above(), leaves);
        leaf(level, top.above(2), leaves);
    }

    /** Fût fin et penché, houppier léger (bouleau). */
    private static void slender(WorldGenLevel level, BlockPos base, RandomSource r, int height, Block log, Block leaves, Block twig) {
        double bend = r.nextDouble() * 6.28;
        float lean = r.nextFloat() * 1.8F;
        BlockPos top = base;
        for (int y = -1; y < height; y++) {
            float t = Math.max(0, y) / (float) height;
            top = base.offset((int) Math.round(Math.cos(bend) * lean * t * t), y, (int) Math.round(Math.sin(bend) * lean * t * t));
            wood(level, top, log, Direction.Axis.Y);
        }
        clump(level, top, 2.3F, 2.6F, leaves, r);
        for (int k = 0; k < 3; k++) {
            double a = r.nextDouble() * 6.28;
            BlockPos at = top.below(2 + r.nextInt(4));
            BlockPos tip = at.offset((int) Math.round(Math.cos(a) * 2), 0, (int) Math.round(Math.sin(a) * 2));
            put(level, at.offset((int) Math.round(Math.cos(a)), 0, (int) Math.round(Math.sin(a))), twig.defaultBlockState());
            clump(level, tip, 1.6F, 1.2F, leaves, r);
        }
    }

    /** Peuplier brise-vent : colonne de feuillage étroite. */
    private static void poplar(WorldGenLevel level, BlockPos base, RandomSource r) {
        int height = 13 + r.nextInt(6);
        for (int y = -1; y < height - 3; y++) {
            wood(level, base.above(y), Blocks.OAK_LOG, Direction.Axis.Y);
        }
        for (int y = 3; y <= height; y++) {
            float t = (y - 3) / (float) (height - 3);
            float wide = Mth.sin((float) Math.PI * (0.15F + t * 0.8F)) * 1.9F;
            clump(level, base.above(y), Math.max(0.9F, wide), 1.0F, Blocks.OAK_LEAVES, r);
        }
    }

    private static void broadleaf(WorldGenLevel level, BlockPos base, RandomSource r, int height, float radius, int boughs, Block log, Block leaves) {
        for (int y = -1; y < height; y++) {
            slice(level, base.above(y), radius >= 1 && y < height - 2 ? radius * (1 - y * 0.3F / height) : 0, log);
        }
        roots(level, base, r, 3 + r.nextInt(2), Math.max(0.6F, radius), 1, log);
        double a = r.nextDouble() * 6.28;
        for (int k = 0; k < boughs; k++) {
            a += Math.PI * 2 / boughs + r.nextDouble() * 0.6;
            BlockPos from = base.above(height - 2 - r.nextInt(Math.max(1, height / 3)));
            BlockPos tip = branch(level, from, a, 2 + r.nextInt(3), 0.6F, log);
            clump(level, tip, 2.4F + r.nextFloat() * radius, 1.7F, leaves, r);
        }
        clump(level, base.above(height), 2.6F + radius, 2.2F, leaves, r);
    }

    /** Cyprès chauve : pied en contreforts et racines échasses, mousse pendante. */
    private static void cypress(WorldGenLevel level, BlockPos base, RandomSource r, int water) {
        int height = 10 + water + r.nextInt(7);
        Block log = Blocks.MANGROVE_LOG;
        for (int y = -1; y < height; y++) {
            slice(level, base.above(y), y < 2 + water ? 1.2F : 0, log);
        }
        roots(level, base, r, 4 + r.nextInt(3), 1.4F, 2, log);
        double a = r.nextDouble() * 6.28;
        for (int k = 0; k < 4; k++) {
            a += 1.7;
            BlockPos tip = branch(level, base.above(height - 1 - k), a, 2 + r.nextInt(3), 0.25F, log);
            clump(level, tip, 2.3F, 1.1F, Blocks.DARK_OAK_LEAVES, r);
            moss(level, tip, r);
        }
        clump(level, base.above(height), 2.8F, 1.5F, Blocks.DARK_OAK_LEAVES, r);
    }

    /** Lambeaux de mousse pendant sous le feuillage. */
    private static void moss(WorldGenLevel level, BlockPos under, RandomSource r) {
        for (int k = 0; k < 6; k++) {
            BlockPos p = under.offset(r.nextInt(5) - 2, -1, r.nextInt(5) - 2);
            if (!level.getBlockState(p).isAir() || !level.getBlockState(p.above()).is(BlockTags.LEAVES)) {
                continue;
            }
            BlockState vine = Blocks.VINE.defaultBlockState().setValue(VineBlock.UP, true);
            for (int i = 0; i <= r.nextInt(3) && level.getBlockState(p.below(i)).isAir(); i++) {
                level.setBlock(p.below(i), vine, 2);
            }
        }
    }

    private static void dead(WorldGenLevel level, BlockPos base, RandomSource r) {
        int height = 4 + r.nextInt(8);
        Block log = r.nextBoolean() ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.STRIPPED_OAK_LOG;
        for (int y = -1; y < height; y++) {
            wood(level, base.above(y), log, Direction.Axis.Y);
        }
        for (int k = 0; k < 2 + r.nextInt(3); k++) {
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            BlockPos p = base.above(1 + r.nextInt(height)).relative(d);
            put(level, p, Blocks.SPRUCE_FENCE.defaultBlockState().setValue(BlockStateProperties.NORTH, d == Direction.SOUTH)
                    .setValue(BlockStateProperties.SOUTH, d == Direction.NORTH).setValue(BlockStateProperties.EAST, d == Direction.WEST)
                    .setValue(BlockStateProperties.WEST, d == Direction.EAST));
            if (r.nextBoolean()) {
                put(level, p.above(), Blocks.SPRUCE_FENCE.defaultBlockState());
            }
        }
    }

    /** Tronc couché moussu, avec sa souche. */
    private static void fallen(WorldGenLevel level, BlockPos base, RandomSource r) {
        Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        Block log = r.nextBoolean() ? Blocks.OAK_LOG : Blocks.SPRUCE_LOG;
        wood(level, base, log, Direction.Axis.Y);
        put(level, base.above(), Blocks.MOSS_CARPET.defaultBlockState());
        int length = 3 + r.nextInt(6);
        for (int i = 2; i < 2 + length; i++) {
            BlockPos p = base.relative(d, i);
            if (!level.getBlockState(p.below()).isFaceSturdy(level, p.below(), Direction.UP) || !replaceable(level, p)) {
                break;
            }
            wood(level, p, log, d.getAxis());
            float roll = r.nextFloat();
            if (roll < 0.35F) {
                put(level, p.above(), Blocks.MOSS_CARPET.defaultBlockState());
            } else if (roll < 0.45F) {
                put(level, p.above(), (r.nextBoolean() ? Blocks.BROWN_MUSHROOM : Blocks.RED_MUSHROOM).defaultBlockState());
            }
        }
    }

    // ------------------------------------------------------------------ saguaro
    private static void saguaro(WorldGenLevel level, BlockPos base, RandomSource r) {
        int height = 4 + r.nextInt(5);
        Block stem = ModBlocks.SAGUARO_STEM.get();
        java.util.List<BlockPos> cells = new java.util.ArrayList<>();
        for (int y = 0; y < height; y++) {
            cells.add(base.above(y));
        }
        Direction first = Direction.Plane.HORIZONTAL.getRandomDirection(r);
        for (int arm = 0; arm < (height > 4 ? 1 + r.nextInt(3) : 0); arm++) {
            Direction d = arm == 0 ? first : arm == 1 ? first.getOpposite() : first.getClockWise();
            int at = 1 + r.nextInt(height - 3);
            BlockPos p = base.above(at).relative(d);
            cells.add(p);
            p = p.relative(d);
            cells.add(p);
            for (int up = 1; up <= 1 + r.nextInt(3); up++) {
                cells.add(p.above(up));
            }
        }
        for (BlockPos p : cells) {
            if (replaceable(level, p)) {
                level.setBlock(p, stem.defaultBlockState(), 2);
            }
        }
        for (BlockPos p : cells) {
            BlockState s = level.getBlockState(p);
            if (!s.is(stem)) {
                continue;
            }
            for (Direction side : Direction.values()) {
                s = s.setValue(net.minecraft.world.level.block.PipeBlock.PROPERTY_BY_DIRECTION.get(side),
                        SaguaroBlock.joins(level, p, side, level.getBlockState(p.relative(side))));
            }
            level.setBlock(p, s, 2);
        }
    }
}
