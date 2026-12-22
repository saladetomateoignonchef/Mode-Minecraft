package fr.modeminecraft.world.city;

import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Boîte à outils des styles architecturaux : sol, étages, fenêtres, toits (pignon, croupe, dôme), meubles. */
final class Arch {
    private Arch() {}

    static void ground(B b, Block surface, int height) {
        b.ground(0, 0, 15, 15, surface.defaultBlockState(), Blocks.STONE.defaultBlockState(), height);
    }

    /** Choix stable dans une palette : la ville décale la palette, le bâtiment choisit dedans. */
    static <T> T pick(T[] palette, int theme, double h) {
        return palette[Math.floorMod(theme + (int) (h * 997), palette.length)];
    }

    static void put(B b, String id, int x, int y, int z, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    static void lantern(B b, int x, int y, int z) {
        b.set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** Corps d'un bâtiment : `floors` étages de `fh` blocs, planchers, murs, plafonniers et échelle. Sol du rez-de-chaussée en y = 0. */
    static void body(B b, int x0, int z0, int x1, int z1, int y0, int floors, int fh, Block wall, Block floor) {
        for (int f = 0; f < floors; f++) {
            int y = y0 + f * fh;
            b.fill(x0, y, z0, x1, y, z1, floor);
            b.walls(x0, y + 1, z0, x1, y + fh - 1, z1, wall);
            b.set((x0 + x1) / 2, y + fh - 1, (z0 + z1) / 2, Blocks.GLOWSTONE);
        }
        b.fill(x0, y0 + floors * fh, z0, x1, y0 + floors * fh, z1, floor);
        b.fill(x1 - 1, y0 + 1, z1 - 1, x1 - 1, y0 + (floors - 1) * fh, z1 - 1, B.facing(Blocks.LADDER, Direction.WEST));
    }

    /** Fenêtres régulières sur les quatre façades (largeur `wide`, hauteur `tall`, tous les `step`). */
    static void windows(B b, int x0, int z0, int x1, int z1, int y, int wide, int tall, int step, Block glass) {
        for (int x = x0 + 2; x + wide - 1 <= x1 - 2; x += step) {
            b.fill(x, y, z0, x + wide - 1, y + tall - 1, z0, glass);
            b.fill(x, y, z1, x + wide - 1, y + tall - 1, z1, glass);
        }
        for (int z = z0 + 2; z + wide - 1 <= z1 - 2; z += step) {
            b.fill(x0, y, z, x0, y + tall - 1, z + wide - 1, glass);
            b.fill(x1, y, z, x1, y + tall - 1, z + wide - 1, glass);
        }
    }

    /** Porte d'entrée au nord (deux vantaux) sur le mur z. */
    static void entry(B b, int x, int y, int z, Block door) {
        b.fill(x, y, z, x + 1, y + 1, z, Blocks.AIR.defaultBlockState());
        Deco.door(b, x, y, z, Direction.NORTH, door);
        Deco.door(b, x + 1, y, z, Direction.NORTH, door);
    }

    /** Toit à deux pans, faîtage est-ouest, pignons fermés. Base en y, débord d'un bloc. */
    static void gable(B b, int x0, int z0, int x1, int z1, int y, Block stairs, Block fill, Block gableWall) {
        int k = 0;
        for (int a = z0 - 1, c = z1 + 1; a <= c; a++, c--, k++) {
            if (a == c) {
                b.fill(x0 - 1, y + k, a, x1 + 1, y + k, a, fill);
                break;
            }
            b.fill(x0 - 1, y + k, a, x1 + 1, y + k, a, B.stairs(stairs, Direction.SOUTH));
            b.fill(x0 - 1, y + k, c, x1 + 1, y + k, c, B.stairs(stairs, Direction.NORTH));
            if (c - a > 1) {
                b.fill(x0, y + k, a + 1, x0, y + k, c - 1, gableWall);
                b.fill(x1, y + k, a + 1, x1, y + k, c - 1, gableWall);
            }
        }
    }

    /** Toit à deux pans, faîtage nord-sud. */
    static void gable90(B b, int x0, int z0, int x1, int z1, int y, Block stairs, Block fill, Block gableWall) {
        int k = 0;
        for (int a = x0 - 1, c = x1 + 1; a <= c; a++, c--, k++) {
            if (a == c) {
                b.fill(a, y + k, z0, a, y + k, z1, fill);
                break;
            }
            b.fill(a, y + k, z0 - 1, a, y + k, z1 + 1, B.stairs(stairs, Direction.EAST));
            b.fill(c, y + k, z0 - 1, c, y + k, z1 + 1, B.stairs(stairs, Direction.WEST));
            if (c - a > 1) {
                b.fill(a + 1, y + k, z0, c - 1, y + k, z0, gableWall);
                b.fill(a + 1, y + k, z1, c - 1, y + k, z1, gableWall);
            }
        }
    }

    /** Toit à croupe (quatre pans), limité à `max` rangs puis terrasse. */
    static void hip(B b, int x0, int z0, int x1, int z1, int y, int max, Block stairs, Block fill) {
        int ax = x0 - 1, az = z0 - 1, bx = x1 + 1, bz = z1 + 1;
        for (int k = 0; k < max && ax < bx && az < bz; k++, ax++, az++, bx--, bz--) {
            b.fill(ax, y + k, az, bx, y + k, az, B.stairs(stairs, Direction.SOUTH));
            b.fill(ax, y + k, bz, bx, y + k, bz, B.stairs(stairs, Direction.NORTH));
            b.fill(ax, y + k, az + 1, ax, y + k, bz - 1, B.stairs(stairs, Direction.EAST));
            b.fill(bx, y + k, az + 1, bx, y + k, bz - 1, B.stairs(stairs, Direction.WEST));
            if (k == max - 1 || ax + 1 >= bx - 1 || az + 1 >= bz - 1) {
                b.fill(ax + 1, y + k, az + 1, bx - 1, y + k, bz - 1, fill);
            }
        }
    }

    /** Demi-sphère creuse posée en y. */
    static void dome(B b, int cx, int y, int cz, int r, Block block) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                for (int k = 0; k <= r; k++) {
                    double d = Math.sqrt(x * x + z * z + k * k);
                    if (d <= r + 0.3 && d > r - 0.9) {
                        b.set(cx + x, y + k, cz + z, block);
                    }
                }
            }
        }
    }

    /** Cylindre creux (tour ronde). */
    static void ring(B b, int cx, int cz, int r, int y0, int y1, BlockState s) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= r + 0.4 && d > r - 0.8) {
                    b.fill(cx + x, y0, cz + z, cx + x, y1, cz + z, s);
                }
            }
        }
    }

    static void disc(B b, int cx, int cz, int r, int y, Block block) {
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (Math.sqrt(x * x + z * z) <= r + 0.4) {
                    b.set(cx + x, y, cz + z, block);
                }
            }
        }
    }
}
