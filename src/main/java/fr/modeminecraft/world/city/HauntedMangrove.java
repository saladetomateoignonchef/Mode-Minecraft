package fr.modeminecraft.world.city;

import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Le quartier hanté du village sur pilotis : passerelles effondrées, cabanes de travers aux toits affaissés, arbres morts,
 * cages rouillées, barques coulées, épouvantails et bougies. Palette sombre ; aucun éclairage de confort.
 */
final class HauntedMangrove {
    private HauntedMangrove() {}

    static void build(B b, int dx, int dz, double h) {
        RandomSource r = RandomSource.create(dx * 341873128712L ^ dz * 132897987541L ^ 77);       // même tirage d'un chunk à l'autre
        walkways(b, r);
        boolean cabin = h < 0.72;
        int cx = r.nextBoolean() ? 1 : 9, cz = r.nextBoolean() ? 1 : 9;
        if (cabin) {
            cabin(b, r, cx, cz);
        } else {
            gibbet(b, r, cx + 2, cz + 2);
        }
        deadTree(b, r, cx == 1 ? 12 : 3, cz == 1 ? 12 : 3);
        deadTree(b, r, cx == 1 ? 13 : 2, cz == 1 ? 3 : 12);
        if (r.nextInt(3) != 0) {
            wreck(b, r, cx == 1 ? 9 : 1, cz);
        }
        if (r.nextInt(3) == 0) {                                                   // épouvantail sur son pieu
            int x = cx == 1 ? 3 : 11, z = 10;
            b.fill(x, -6, z, x, -1, z, Blocks.DARK_OAK_LOG);
            b.set(x, 0, z, B.facing(ModBlocks.realism("scarecrow_field"), Direction.Plane.HORIZONTAL.getRandomDirection(r)));
        }
        for (int i = 0; i < 26; i++) {                                             // nénuphars sur l'eau noire
            int x = r.nextInt(16), z = r.nextInt(16);
            if (b.get(x, -1, z).isAir() && b.get(x, -2, z).is(Blocks.WATER)) {
                b.set(x, -1, z, Blocks.LILY_PAD);
            }
        }
        if (h < 0.2) {
            b.animal(8, 0, 8, net.minecraft.world.entity.EntityType.BOGGED);
        }
    }

    private static Block pick(RandomSource r, Block... blocks) {
        return blocks[r.nextInt(blocks.length)];
    }

    /** Deux passerelles étroites en croix, trouées, affaissées, au garde-corps brisé. */
    private static void walkways(B b, RandomSource r) {
        for (int i = 0; i < 16; i++) {
            for (int w = 6; w <= 9; w++) {
                for (int[] c : new int[][]{{i, w}, {w, i}}) {
                    b.fill(c[0], 0, c[1], c[0], 4, c[1], Blocks.AIR);
                    int roll = r.nextInt(20);
                    BlockState plank = roll < 3 ? Blocks.AIR.defaultBlockState()
                            : roll < 6 ? B.slab(pick(r, Blocks.DARK_OAK_SLAB, Blocks.SPRUCE_SLAB), false)
                            : pick(r, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.MOSSY_COBBLESTONE)
                            .defaultBlockState();
                    b.set(c[0], -1, c[1], plank);
                }
            }
            if (i % 4 == 1) {                                                      // pieux pourris
                b.fill(i, -8, 6, i, -2, 6, Blocks.STRIPPED_DARK_OAK_LOG);
                b.fill(9, -8, i, 9, -2, i, Blocks.STRIPPED_SPRUCE_LOG);
            }
            if (r.nextInt(4) == 0 && (i < 6 || i > 9)) {
                b.fill(i, 0, 6, i, r.nextInt(2), 6, Blocks.DARK_OAK_FENCE);
                b.set(9, 0, i, Blocks.SPRUCE_FENCE);
            }
        }
    }

    /** Cabane de travers : murs disparates et troués, toit à deux pentes inégales, fenêtres condamnées. */
    private static void cabin(B b, RandomSource r, int x0, int z0) {
        int x1 = x0 + 6, z1 = z0 + 6;
        for (int[] p : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}, {x0 + 3, z1}}) {
            b.fill(p[0], -8, p[1], p[0], -1, p[1], Blocks.DARK_OAK_LOG);
        }
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                b.set(x, -1, z, r.nextInt(14) == 0 ? Blocks.AIR : pick(r, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS));
                b.fill(x, 0, z, x, 8, z, Blocks.AIR);
                boolean wall = x == x0 || x == x1 || z == z0 || z == z1;
                if (!wall) {
                    continue;
                }
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                for (int y = 0; y <= 3; y++) {
                    Block block = corner ? Blocks.STRIPPED_DARK_OAK_LOG
                            : pick(r, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_PLANKS, Blocks.SPRUCE_PLANKS, Blocks.MOSSY_COBBLESTONE,
                            y == 0 ? Blocks.BASALT : Blocks.SPRUCE_PLANKS);
                    if (corner || r.nextInt(11) != 0) {
                        b.set(x, y, z, block);
                    }
                }
            }
        }
        boolean south = z0 < 6;                                                    // la porte donne sur la passerelle
        int doorZ = south ? z1 : z0;
        b.fill(x0 + 3, 0, doorZ, x0 + 3, 1, doorZ, Blocks.AIR);
        for (int[] w : new int[][]{{x0, z0 + 3}, {x1, z0 + 2}}) {                   // fenêtres clouées
            b.set(w[0], 1, w[1], Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true)
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, w[0] == x0 ? Direction.WEST : Direction.EAST));
        }
        Block roof = pick(r, Blocks.MOSSY_STONE_BRICK_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.TUFF_STAIRS);
        int ridge = x0 + 2 + r.nextInt(2);                                          // faîtage décalé
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            int y = 4 + Math.max(0, x <= ridge ? x - x0 : (x1 - x) - (x1 - ridge) + (ridge - x0));
            y = Math.max(3, Math.min(y, 4 + ridge - x0));
            for (int z = z0 - 1; z <= z1 + 1; z++) {
                if (r.nextInt(13) == 0) {
                    continue;                                                       // tuile tombée
                }
                b.set(x, y, z, x == ridge ? B.slab(Blocks.DEEPSLATE_TILE_SLAB, false)
                        : B.stairs(roof, x < ridge ? Direction.EAST : Direction.WEST));
                if (z == z0 || z == z1) {                                           // pignons
                    for (int yy = 4; yy < y && x >= x0 && x <= x1; yy++) {
                        b.set(x, yy, z, Blocks.DARK_OAK_PLANKS);
                    }
                }
            }
        }
        b.fill(x1, 0, z0, x1, 7, z0, Blocks.BASALT);                                // cheminée
        // mobilier abandonné, toiles, bougies
        b.set(x0 + 1, 0, z0 + 1, B.facing(ModBlocks.realism(r.nextBoolean() ? "iron_bed" : "abandoned_couch"), Direction.EAST));
        b.set(x1 - 1, 0, z0 + 2, B.facing(ModBlocks.realism("broken_crates"), Direction.WEST));
        b.set(x1 - 2, 0, z1 - 2, Blocks.SPRUCE_FENCE);
        b.set(x1 - 2, 1, z1 - 2, Blocks.BLACK_CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3)
                .setValue(BlockStateProperties.LIT, true));
        b.set(x0 + 1, 2, z0 + 1, Blocks.COBWEB);
        b.set(x1 - 1, 2, z1 - 1, Blocks.COBWEB);
        b.set(x0 + 2, 0, z1 - 1, Blocks.SKELETON_SKULL);
        b.set(x0 + 1, 0, z1 - 1, Blocks.SOUL_LANTERN);
        b.chest(x1 - 1, 0, z0 + 1, Direction.WEST, r.nextBoolean() ? "lab" : "camp_supplies", true);
    }

    /** Arbre mort au tronc tordu, branches en coude, touffes sombres et lanternes d'âmes. */
    private static void deadTree(B b, RandomSource r, int x, int z) {
        int top = 5 + r.nextInt(7);
        int cx = x, cz = z;
        for (int y = -8; y <= top; y++) {
            b.set(cx, y, cz, y < 0 ? Blocks.STRIPPED_SPRUCE_WOOD : Blocks.STRIPPED_DARK_OAK_WOOD);
            if (y > 1 && y < top && r.nextInt(4) == 0) {                            // coude du tronc
                if (r.nextBoolean()) {
                    cx += cx >= x ? (cx > x ? -1 : (r.nextBoolean() ? 1 : -1)) : 1;
                } else {
                    cz += cz >= z ? (cz > z ? -1 : (r.nextBoolean() ? 1 : -1)) : 1;
                }
                b.set(cx, y, cz, Blocks.STRIPPED_DARK_OAK_WOOD);
            }
        }
        BlockState leaves = Blocks.DARK_OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (r.nextInt(3) == 0) {
                continue;
            }
            int length = 1 + r.nextInt(3), y = top - r.nextInt(4);
            int ex = cx, ez = cz;
            for (int k = 1; k <= length; k++) {
                ex += d.getStepX();
                ez += d.getStepZ();
                if (k == 2) {
                    b.set(ex, y, ez, Blocks.DARK_OAK_WOOD);
                    y++;                                                            // la branche remonte
                }
                b.set(ex, y, ez, Blocks.DARK_OAK_WOOD);
            }
            int roll = r.nextInt(5);
            if (roll == 0) {
                b.set(ex, y - 1, ez, Blocks.CHAIN);
                b.set(ex, y - 2, ez, Shapes.hanging(Blocks.SOUL_LANTERN));
            } else if (roll < 3) {                                                  // touffe irrégulière
                b.set(ex, y + 1, ez, leaves);
                b.set(ex + d.getClockWise().getStepX(), y, ez + d.getClockWise().getStepZ(), leaves);
                b.set(ex + d.getStepX(), y, ez + d.getStepZ(), leaves);
            } else if (roll == 3) {
                b.set(ex, y - 1, ez, Blocks.COBWEB);
            }
        }
        b.set(x, -1, z + 1, Blocks.MANGROVE_ROOTS);
        b.set(x - 1, -1, z, Blocks.MANGROVE_ROOTS);
        b.set(x + 1, -2, z, Blocks.MANGROVE_ROOTS);
    }

    /** Potence et sa cage de fer rouillée suspendue. */
    private static void gibbet(B b, RandomSource r, int x, int z) {
        for (int y = -8; y <= 7; y++) {
            b.set(x - 2, y, z, Blocks.DARK_OAK_LOG);
        }
        for (int k = -1; k <= 0; k++) {
            b.set(x + k, 7, z, Blocks.DARK_OAK_FENCE);
        }
        b.set(x + 1, 7, z, Blocks.DARK_OAK_FENCE);
        b.set(x, 6, z, Blocks.CHAIN);
        b.set(x, 5, z, Blocks.CHAIN);
        b.set(x, 4, z, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB.defaultBlockState());
        for (int y = 2; y <= 3; y++) {
            for (int[] c : new int[][]{{-1, 0}, {1, 0}, {0, -1}, {0, 1}}) {
                b.set(x + c[0], y, z + c[1], Blocks.IRON_BARS.defaultBlockState()
                        .setValue(BlockStateProperties.NORTH, c[0] != 0).setValue(BlockStateProperties.SOUTH, c[0] != 0)
                        .setValue(BlockStateProperties.EAST, c[1] != 0).setValue(BlockStateProperties.WEST, c[1] != 0));
            }
        }
        b.set(x, 1, z, Blocks.WAXED_OXIDIZED_CUT_COPPER_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,
                net.minecraft.world.level.block.state.properties.SlabType.TOP));
        b.set(x, 2, z, Blocks.SKELETON_SKULL);
    }

    /** Barque à demi coulée, dont seul le plat-bord dépasse. */
    private static void wreck(B b, RandomSource r, int x, int z) {
        for (int i = 0; i < 6; i++) {
            int y = i < 3 ? -2 : -1;                                               // l'avant pointe hors de l'eau
            b.set(x + i, y - 1, z + 1, Blocks.DARK_OAK_PLANKS);
            if (i > 0 && i < 5) {
                b.set(x + i, y, z, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
                b.set(x + i, y, z + 2, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
            } else {
                b.set(x + i, y, z + 1, B.slab(Blocks.DARK_OAK_SLAB, false));
            }
        }
        if (r.nextBoolean()) {
            b.fill(x + 3, -2, z + 1, x + 3, 2, z + 1, Blocks.SPRUCE_FENCE);
        }
    }
}
