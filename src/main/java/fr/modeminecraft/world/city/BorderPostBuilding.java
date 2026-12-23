package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * Poste frontière posé sur une route qui part d'une base militaire : barrière en travers de la chaussée, douane avec son
 * pupitre de contrôle, mirador et gardes. Repère local : u le long de la route, v en travers, y = 0 au niveau de marche.
 */
public final class BorderPostBuilding {
    private BorderPostBuilding() {}

    /** Garde de poste frontière : une tenue du même camp, arme au fourreau, suffit à le tromper. */
    public static final String GUARD_TAG = "modeminecraft_border";

    public static void build(WorldGenLevel level, BoundingBox chunkBox, int x, int y, int z, boolean alongX, boolean soviet, int half) {
        B b = new B(level, chunkBox, x, y, z, RandomSource.create(x * 31L + z), level.getLevel().getSeaLevel());
        Frame fr = new Frame(b, alongX);
        Faction f = soviet ? Faction.SOVIET : Faction.GARRISON;
        Block colour = soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        // plate-forme : chaussée et abords de niveau, dégagés
        for (int u = -6; u <= 6; u++) {
            for (int v = -10; v <= 10; v++) {
                boolean road = Math.abs(v) <= half;
                fr.fill(u, 0, v, u, 9, v, Blocks.AIR.defaultBlockState());
                fr.set(u, -1, v, (road ? Blocks.GRAY_CONCRETE : Blocks.COARSE_DIRT).defaultBlockState());
                for (int k = -2; k >= -6; k--) {
                    BlockState under = fr.get(u, k, v);
                    if (!under.isAir() && under.getFluidState().isEmpty()) {
                        break;
                    }
                    fr.set(u, k, v, Blocks.COBBLESTONE.defaultBlockState());
                }
            }
        }
        for (int u = -6; u <= 6; u += 2) {
            fr.set(u, -1, 0, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        // barrière rouge et blanche, entre deux piles aux couleurs du camp
        Direction across = alongX ? Direction.EAST : Direction.SOUTH;
        for (int v = -half; v <= half; v++) {
            Block gate = Math.floorMod(v, 2) == 0 ? Blocks.MANGROVE_FENCE_GATE : Blocks.BIRCH_FENCE_GATE;
            fr.set(0, 0, v, gate.defaultBlockState().setValue(FenceGateBlock.FACING, across));
        }
        for (int s : new int[]{-half - 1, half + 1}) {
            fr.fill(0, 0, s, 0, 2, s, colour.defaultBlockState());
            fr.set(0, 3, s, Blocks.LANTERN.defaultBlockState());
        }
        // douane : guérite vitrée, porte vers la chaussée, pupitre de contrôle
        int v0 = half + 2, v1 = half + 7;
        fr.fill(-3, 0, v0, 3, 3, v1, Blocks.STONE_BRICKS.defaultBlockState());
        fr.fill(-2, 0, v0 + 1, 2, 2, v1 - 1, Blocks.AIR.defaultBlockState());
        fr.fill(-3, 4, v0, 3, 4, v1, Blocks.DEEPSLATE_TILES.defaultBlockState());
        fr.fill(-2, -1, v0 + 1, 2, -1, v1 - 1, Blocks.SPRUCE_PLANKS.defaultBlockState());
        fr.fill(0, 0, v0, 0, 1, v0, Blocks.AIR.defaultBlockState());
        for (int u : new int[]{-2, 2}) {
            fr.set(u, 1, v0, Blocks.GLASS.defaultBlockState());
        }
        fr.fill(-3, 1, v0 + 2, -3, 1, v1 - 2, Blocks.GLASS.defaultBlockState());
        fr.fill(3, 1, v0 + 2, 3, 1, v1 - 2, Blocks.GLASS.defaultBlockState());
        fr.fill(-1, 3, v0, 1, 3, v0, colour.defaultBlockState());
        fr.set(0, 0, v0 + 3, B.facing(Blocks.LECTERN, alongX ? Direction.NORTH : Direction.WEST));
        fr.set(0, 3, v0 + 3, Blocks.SEA_LANTERN.defaultBlockState());
        fr.set(-2, 0, v1 - 1, Blocks.BARREL.defaultBlockState());
        fr.set(2, 0, v1 - 1, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        // mirador de l'autre côté
        int w = -half - 6;
        for (int u : new int[]{-2, 2}) {
            for (int v : new int[]{w - 1, w + 2}) {
                fr.fill(u, 0, v, u, 8, v, Blocks.SPRUCE_LOG.defaultBlockState());
            }
        }
        fr.fill(-2, 5, w - 1, 2, 5, w + 2, Blocks.SPRUCE_PLANKS.defaultBlockState());
        fr.fill(-2, 6, w - 1, 2, 6, w - 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        fr.fill(-2, 6, w + 2, 2, 6, w + 2, Blocks.SPRUCE_FENCE.defaultBlockState());
        fr.fill(-2, 6, w, -2, 6, w + 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        fr.fill(2, 6, w, 2, 6, w + 1, Blocks.SPRUCE_FENCE.defaultBlockState());
        fr.fill(-3, 9, w - 2, 3, 9, w + 3, Blocks.SPRUCE_SLAB.defaultBlockState());
        fr.set(0, 8, w, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
        fr.guard(0, 6, w, f, BotRole.SNIPER, 1);
        // chicane de sacs de sable et gardes
        for (int u : new int[]{-5, 5}) {
            fr.set(u, 0, -half - 1, Blocks.MUD_BRICKS.defaultBlockState());
            fr.set(u, 0, -half - 2, Blocks.MUD_BRICK_SLAB.defaultBlockState());
            fr.set(u, 0, half + 1, Blocks.MUD_BRICKS.defaultBlockState());
        }
        fr.guard(0, 0, v0 + 2, f, BotRole.OFFICER, 2);
        fr.guard(-2, 0, -half - 1, f, BotRole.SOLDIER, 3);
        fr.guard(2, 0, half, f, BotRole.SOLDIER, 3);
        int[] park = fr.d(-4, -half - 4);
        b.milVehicle(park[0], 0, park[1], soviet ? MilType.TIGR : MilType.HUMVEE, alongX ? 90 : 0);
    }

    /** Repère tourné selon l'axe de la route. */
    private record Frame(B b, boolean alongX) {
        int[] d(int u, int v) {
            return alongX ? new int[]{u, v} : new int[]{v, u};
        }

        void set(int u, int y, int v, BlockState s) {
            int[] p = d(u, v);
            b.set(p[0], y, p[1], s);
        }

        BlockState get(int u, int y, int v) {
            int[] p = d(u, v);
            return b.get(p[0], y, p[1]);
        }

        void fill(int u0, int y0, int v0, int u1, int y1, int v1, BlockState s) {
            int[] a = d(u0, v0), c = d(u1, v1);
            b.fill(a[0], y0, a[1], c[0], y1, c[1], s);
        }

        void guard(int u, int y, int v, Faction f, BotRole role, int radius) {
            int[] p = d(u, v);
            b.bot(p[0], y, p[1], f, role, radius, bot -> bot.addTag(GUARD_TAG));
        }
    }
}
