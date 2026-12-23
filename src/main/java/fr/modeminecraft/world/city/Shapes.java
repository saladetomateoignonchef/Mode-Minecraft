package fr.modeminecraft.world.city;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Formes communes aux lieux de la carte « Guerre froide » : disques, cylindres, dômes, arbres, mâts, tentes. */
final class Shapes {
    private Shapes() {}

    static BlockState s(Block b) {
        return b.defaultBlockState();
    }

    static BlockState leaves(Block b) {
        return b.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
    }

    static BlockState hanging(Block lantern) {
        return lantern.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** Disque plein de rayon r au niveau y. */
    static void disc(B b, int cx, int y, int cz, double r, BlockState state) {
        int k = (int) Math.ceil(r);
        for (int x = -k; x <= k; x++) {
            for (int z = -k; z <= k; z++) {
                if (x * x + z * z <= r * r + r * 0.5) {
                    b.set(cx + x, y, cz + z, state);
                }
            }
        }
    }

    /** Cylindre creux (hollow) ou plein, de y0 à y1. */
    static void cylinder(B b, int cx, int y0, int cz, double r, int y1, BlockState state, boolean hollow) {
        int k = (int) Math.ceil(r);
        for (int x = -k; x <= k; x++) {
            for (int z = -k; z <= k; z++) {
                double d = Math.hypot(x, z);
                if (d <= r + 0.25 && (!hollow || d > r - 0.85)) {
                    for (int y = y0; y <= y1; y++) {
                        b.set(cx + x, y, cz + z, state);
                    }
                }
            }
        }
    }

    /** Coupole creuse posée au niveau y. */
    static void dome(B b, int cx, int y, int cz, int r, BlockState state) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int h = 0; h <= r; h++) {
                    double d = Math.sqrt(x * x + z * z + h * h);
                    if (d <= r + 0.4 && d > r - 0.7) {
                        b.set(cx + x, y + h, cz + z, state);
                    }
                }
            }
        }
    }

    /** Boule pleine. */
    static void ball(B b, int cx, int cy, int cz, double r, BlockState state) {
        int k = (int) Math.ceil(r);
        for (int x = -k; x <= k; x++) {
            for (int y = -k; y <= k; y++) {
                for (int z = -k; z <= k; z++) {
                    if (x * x + y * y + z * z <= r * r) {
                        b.set(cx + x, cy + y, cz + z, state);
                    }
                }
            }
        }
    }

    static void palm(B b, int x, int y, int z, int h) {
        b.fill(x, y, z, x, y + h - 1, z, Blocks.JUNGLE_LOG);
        BlockState leaf = leaves(Blocks.JUNGLE_LEAVES);
        b.set(x, y + h, z, leaf);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            for (int i = 1; i <= 3; i++) {
                b.set(x + d.getStepX() * i, y + h - (i == 3 ? 1 : 0), z + d.getStepZ() * i, leaf);
            }
            b.set(x + d.getStepX() + d.getClockWise().getStepX(), y + h, z + d.getStepZ() + d.getClockWise().getStepZ(), leaf);
        }
    }

    /** Mât avec drapeau (vers +x). */
    static void flag(B b, int x, int y, int z, int h, Block top, Block bottom) {
        b.fill(x, y, z, x, y + h, z, Blocks.IRON_BARS);
        b.fill(x + 1, y + h - 1, z, x + 4, y + h, z, top);
        b.fill(x + 1, y + h - 3, z, x + 4, y + h - 2, z, bottom);
    }

    /** Tente en toile à deux pans, ouverte des deux côtés, de longueur len le long de z. */
    static void tent(B b, int x, int y, int z, int len, Block cloth) {
        for (int i = 0; i < len; i++) {
            b.set(x, y, z + i, s(cloth));
            b.set(x + 4, y, z + i, s(cloth));
            b.set(x + 1, y + 1, z + i, s(cloth));
            b.set(x + 3, y + 1, z + i, s(cloth));
            b.set(x + 2, y + 2, z + i, s(cloth));
        }
    }

    /**
     * Baraquement en dur (les bases militaires n'ont pas de tentes) : murs maçonnés, fenêtres, porte à chaque bout,
     * toit débordant et lampe ; w de large le long de x, len de long le long de z.
     */
    static void hut(B b, int x, int y, int z, int w, int len, Block wall) {
        int x1 = x + w - 1;
        int z1 = z + len - 1;
        b.fill(x, y, z, x1, y + 2, z1, wall);
        b.fill(x + 1, y, z + 1, x1 - 1, y + 2, z1 - 1, Blocks.AIR);
        for (int end : new int[]{z, z1}) {
            b.fill(x + (w - 1) / 2, y, end, x + w / 2, y + 1, end, Blocks.AIR);
        }
        for (int k = z + 2; k < z1 - 1; k += 3) {
            b.set(x, y + 1, k, Blocks.GLASS_PANE);
            b.set(x1, y + 1, k, Blocks.GLASS_PANE);
        }
        b.fill(x, y + 3, z, x1, y + 3, z1, Blocks.DEEPSLATE_TILES);
        b.fill(x + 1, y + 4, z, x1 - 1, y + 4, z1, B.slab(Blocks.DEEPSLATE_TILE_SLAB, false));
        b.set(x + w / 2, y + 2, z + len / 2, s(Blocks.LANTERN).setValue(BlockStateProperties.HANGING, true));
    }

    /** Pile de caisses et de fûts. */
    static void crates(B b, int x, int y, int z) {
        b.set(x, y, z, Blocks.BARREL);
        b.set(x + 1, y, z, Blocks.BARREL);
        b.set(x, y + 1, z, Blocks.BARREL);
        b.set(x, y, z + 1, Blocks.COMPOSTER);
    }

    /** Mât d'antenne en treillis, feu rouge au sommet. */
    static void mast(B b, int x, int y, int z, int h) {
        b.fill(x, y, z, x, y + h, z, Blocks.IRON_BARS);
        for (int k = 4; k < h; k += 6) {
            for (Direction d : Direction.Plane.HORIZONTAL) {
                b.set(x + d.getStepX(), y + k, z + d.getStepZ(), s(Blocks.IRON_BARS));
            }
        }
        b.set(x, y + h + 1, z, Blocks.REDSTONE_BLOCK);
    }

    /** Lampadaire simple : poteau et lanterne. */
    static void lamp(B b, int x, int y, int z, Block post) {
        b.fill(x, y, z, x, y + 2, z, post);
        b.set(x, y + 3, z, Blocks.LANTERN);
    }

    /** Étoile à cinq branches verticale dans le plan x-y. */
    static void star(B b, int cx, int cy, int cz, int r, BlockState state) {
        double[][] p = new double[10][];
        for (int i = 0; i < 10; i++) {
            double a = Math.PI / 2 + i * Math.PI / 5, rr = i % 2 == 0 ? r : r * 0.42;
            p[i] = new double[]{Math.cos(a) * rr, Math.sin(a) * rr};
        }
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                boolean in = false;
                for (int i = 0, j = 9; i < 10; j = i++) {
                    if ((p[i][1] > y) != (p[j][1] > y)
                            && x < (p[j][0] - p[i][0]) * (y - p[i][1]) / (p[j][1] - p[i][1]) + p[i][0]) {
                        in = !in;
                    }
                }
                if (in || x == 0 && y >= 0) {
                    b.set(cx + x, cy + y, cz, state);
                }
            }
        }
    }
}
