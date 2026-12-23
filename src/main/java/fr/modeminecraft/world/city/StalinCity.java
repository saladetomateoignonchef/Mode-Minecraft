package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Capitale stalinienne de la carte « Guerre froide » : place rouge (mur du Kremlin, mausolée, grands magasins, cathédrale à
 * bulbes), tours monumentales et avenues de parade.
 */
final class StalinCity {
    private StalinCity() {}

    /** Étoile rouge de 5 x 5 dressée dans le plan x, centrée en (x, y, z). */
    static void star(B b, int x, int y, int z) {
        String[] rows = {"..#..", "#####", ".###.", ".#.#.", "#...#"};
        for (int r = 0; r < 5; r++) {
            for (int c = 0; c < 5; c++) {
                if (rows[r].charAt(c) == '#') {
                    b.set(x - 2 + c, y + 2 - r, z, r == 1 && c == 2 ? Blocks.SHROOMLIGHT : Blocks.RED_CONCRETE);
                }
            }
        }
    }

    private static void flag(B b, int x, int z) {
        b.fill(x, 0, z, x, 8, z, Blocks.IRON_BARS);
        b.fill(x + 1, 6, z, x + 3, 8, z, Blocks.RED_WOOL);
        b.set(x + 1, 7, z, Blocks.YELLOW_WOOL);
        b.set(x, 9, z, Blocks.GOLD_BLOCK);
    }

    // ------------------------------------------------------------------ avenues de parade
    static void paradeRoad(B b, boolean ns, boolean ew, int dx, int dz) {
        b.ground(0, 0, 15, 15, Blocks.GRAY_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 14);
        if (ns && ew) {
            b.fill(3, -1, 3, 12, -1, 12, Blocks.RED_TERRACOTTA);
            b.fill(6, -1, 6, 9, -1, 9, Blocks.POLISHED_GRANITE);
            for (int[] c : new int[][]{{1, 1}, {1, 14}}) {
                flag(b, c[0], c[1]);
                flag(b, c[0] + 10, c[1]);
            }
            return;
        }
        for (int a = 0; a < 16; a++) {
            for (int c = 0; c < 16; c++) {
                Block floor = c <= 2 || c >= 13 ? Blocks.POLISHED_GRANITE : c == 3 || c == 12 ? Blocks.RED_NETHER_BRICKS
                        : (c == 7 || c == 8) && a % 4 < 2 ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE;
                b.set(ns ? c : a, -1, ns ? a : c, floor);
            }
        }
        for (int c : new int[]{1, 14}) {
            // mâts à drapeaux rouges et lampadaires en alternance
            for (int a : new int[]{3, 11}) {
                int x = ns ? c : a, z = ns ? a : c;
                b.fill(x, 0, z, x, 7, z, Blocks.IRON_BARS);
                b.fill(x, 4, z + (ns ? 1 : 0), x, 7, z + (ns ? 1 : 0), Blocks.RED_WOOL);
                b.set(x, 8, z, Blocks.GOLD_BLOCK);
            }
            int x = ns ? c : 7, z = ns ? 7 : c;
            b.fill(x, 0, z, x, 4, z, Blocks.POLISHED_BLACKSTONE_WALL);
            b.set(x, 5, z, Blocks.SEA_LANTERN);
        }
        if (Math.floorMod(dx + dz, 4) == 2) {                                  // blindés de parade sur le côté
            b.milVehicle(ns ? 5 : 8, 0, ns ? 8 : 5, Math.floorMod(dx, 2) == 0 ? MilType.T_90M : MilType.BMP_2, ns ? 0 : -90);
        }
        if (b.chance(0.3f)) {
            b.pair(ns ? 2 : 5, 0, ns ? 5 : 2, Faction.SOVIET, 24);
        }
    }

    // ------------------------------------------------------------------ place rouge (80 x 80)
    static void redSquare(B b) {
        b.ground(0, 0, 79, 79, Blocks.RED_TERRACOTTA.defaultBlockState(), Blocks.STONE.defaultBlockState(), 46);
        for (int i = 0; i < 80; i += 6) {                                      // dallage
            b.fill(i, -1, 0, i, -1, 79, Blocks.GRANITE);
            b.fill(0, -1, i, 79, -1, i, Blocks.GRANITE);
        }
        kremlinWall(b);
        mausoleum(b);
        store(b);
        cathedral(b, 40, 62);
        // parade : blindés en colonnes, troupes au garde-à-vous, drapeaux
        MilType[] rows = {MilType.T_90M, MilType.BMP_2, MilType.BM_21_GRAD};
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                b.milVehicle(34 + i * 9, 0, 8 + k * 11, rows[i], 0);
            }
        }
        for (int i = 0; i < 4; i++) {
            for (int k = 0; k < 3; k++) {
                b.bot(32 + i * 6, 0, 42 + k * 2, Faction.SOVIET, BotRole.SOLDIER, 3);
            }
        }
        for (int z = 4; z <= 44; z += 10) {
            flag(b, 27, z);
            flag(b, 56, z);
        }
        for (int x : new int[]{28, 55}) {
            for (int z = 8; z <= 72; z += 16) {
                Deco.lampPost(b, x, 0, z, x < 40 ? Direction.WEST : Direction.EAST);
            }
        }
    }

    private static void kremlinWall(B b) {
        b.fill(3, 0, 2, 6, 9, 77, Blocks.BRICKS);
        b.fill(3, 7, 2, 6, 7, 77, Blocks.RED_NETHER_BRICKS);
        for (int z = 2; z <= 76; z += 3) {                                     // merlons
            for (int x : new int[]{3, 6}) {
                b.fill(x, 10, z, x, 11, z, Blocks.BRICKS);
                b.fill(x, 10, z + 1, x, 10, z + 1, Blocks.BRICK_SLAB);
            }
        }
        for (int z : new int[]{2, 36, 70}) {
            tower(b, 1, z);
        }
        b.fill(1, 0, 39, 9, 4, 40, Blocks.AIR.defaultBlockState());            // porte sous la tour centrale
    }

    /** Tour du Kremlin : base carrée de 7, clocheton, toit pyramidal vert et étoile rouge. */
    private static void tower(B b, int x, int z) {
        b.walls(x, 0, z, x + 7, 18, z + 7, Blocks.BRICKS);
        b.walls(x, 14, z, x + 7, 14, z + 7, Blocks.SMOOTH_SANDSTONE);
        for (int i = 2; i <= 5; i += 3) {
            b.fill(x + 7, 15, z + i, x + 7, 17, z + i, Blocks.GLASS);
            b.fill(x + i, 15, z, x + i, 17, z, Blocks.GLASS);
        }
        b.fill(x, 19, z, x + 7, 19, z + 7, Blocks.SMOOTH_SANDSTONE);
        b.walls(x + 2, 20, z + 2, x + 5, 24, z + 5, Blocks.BRICKS);
        for (int i = 0; i <= 3; i++) {
            b.fill(x + 1 + i, 25 + i * 2, z + 1 + i, x + 6 - i, 26 + i * 2, z + 6 - i, Blocks.DARK_PRISMARINE);
        }
        b.fill(x + 3, 33, z + 3, x + 3, 34, z + 3, Blocks.GOLD_BLOCK);
        star(b, x + 3, 37, z + 3);
    }

    private static void mausoleum(B b) {
        for (int i = 0; i < 4; i++) {
            Block block = i % 2 == 0 ? Blocks.RED_NETHER_BRICKS : Blocks.POLISHED_BLACKSTONE_BRICKS;
            b.walls(10 + i, i * 2, 30 + i * 2, 22 - i, i * 2 + 1, 50 - i * 2, block);
            b.fill(10 + i, i * 2 + 1, 30 + i * 2, 22 - i, i * 2 + 1, 50 - i * 2, block);
        }
        b.fill(11, 0, 33, 21, 2, 47, Blocks.AIR.defaultBlockState());          // crypte
        b.fill(11, -1, 33, 21, -1, 47, Blocks.POLISHED_BLACKSTONE);
        b.fill(22, 0, 39, 22, 1, 41, Blocks.AIR.defaultBlockState());          // entrée à l'est
        b.fill(14, 0, 39, 17, 0, 41, Blocks.POLISHED_BLACKSTONE);
        b.fill(14, 1, 39, 17, 1, 41, Blocks.GLASS);
        b.set(12, 1, 34, Blocks.SOUL_LANTERN);
        b.set(12, 1, 46, Blocks.SOUL_LANTERN);
        b.chest(12, 0, 40, Direction.EAST, "military_crate", false);
        b.bot(24, 0, 38, Faction.SOVIET, BotRole.SOLDIER, 1);
        b.bot(24, 0, 42, Faction.SOVIET, BotRole.SOLDIER, 1);
        for (int i = 0; i < 3; i++) {                                          // tribunes de chaque côté
            b.fill(12 - i, i, 27 - i, 22, i, 27 - i, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
            b.fill(12 - i, i, 53 + i, 22, i, 53 + i, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
        }
    }

    /** Grands magasins à arcades, verrière. */
    private static void store(B b) {
        for (int f = 0; f < 3; f++) {
            int y = f * 5;
            b.walls(62, y, 6, 77, y + 4, 73, Blocks.SMOOTH_SANDSTONE);
            b.fill(63, y - 1, 7, 76, y - 1, 72, Blocks.POLISHED_DIORITE);
            if (f > 0) {
                b.fill(67, y - 1, 12, 72, y - 1, 67, Blocks.AIR.defaultBlockState());   // galerie ouverte au centre
            }
            for (int z = 9; z <= 68; z += 5) {
                b.fill(62, y + 1, z, 62, y + 3, z + 2, Blocks.GLASS);
                b.set(62, y + 4, z + 1, Blocks.CUT_SANDSTONE);
            }
            for (int z = 10; z <= 68; z += 12) {
                b.set(69, y + 3, z, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false));
                b.set(75, y + 3, z, Blocks.SEA_LANTERN);
            }
        }
        for (int i = 0; i <= 6; i++) {
            b.fill(63 + i, 15 + i, 6, 63 + i, 15 + i, 73, Blocks.GLASS);
            b.fill(76 - i, 15 + i, 6, 76 - i, 15 + i, 73, Blocks.GLASS);
        }
        for (int z : new int[]{20, 39, 58}) {
            b.fill(62, 0, z, 62, 3, z + 2, Blocks.AIR.defaultBlockState());
        }
        for (int z = 14; z <= 66; z += 13) {
            b.fill(73, 0, z - 3, 73, 0, z + 3, B.slab(Blocks.SMOOTH_SANDSTONE_SLAB, true));
            CityGen.shopkeeper(b, 74, 0, z);
            b.chest(76, 0, z, Direction.WEST, "city_shop", false);
        }
        b.fill(75, 0, 70, 75, 14, 70, B.facing(Blocks.LADDER, Direction.NORTH));
        b.fill(75, 0, 71, 75, 14, 71, Blocks.SMOOTH_SANDSTONE);
    }

    /** Cathédrale : tour centrale à flèche et huit chapelles à bulbes de couleurs. */
    private static void cathedral(B b, int cx, int cz) {
        for (int y = 0; y <= 8; y++) {
            disc(b, cx, y, cz, 9, y == 4 || y == 8 ? Blocks.SMOOTH_QUARTZ : Blocks.BRICKS, y > 0 && y < 8);
        }
        b.fill(cx - 1, 0, cz - 9, cx + 1, 3, cz - 8, Blocks.AIR.defaultBlockState());
        for (int y = 9; y <= 26; y++) {
            disc(b, cx, y, cz, 4, y % 6 == 2 ? Blocks.SMOOTH_QUARTZ : Blocks.BRICKS, true);
        }
        for (int i = 0; i < 10; i++) {                                         // flèche en tente
            disc(b, cx, 27 + i, cz, Math.max(0, 4 - i / 2), i % 2 == 0 ? Blocks.DARK_PRISMARINE : Blocks.PRISMARINE_BRICKS, true);
        }
        onion(b, cx, 37, cz, Blocks.GOLD_BLOCK, Blocks.GOLD_BLOCK, 0);
        Block[][] colors = {{Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE}, {Blocks.GREEN_CONCRETE, Blocks.YELLOW_CONCRETE},
                {Blocks.BLUE_CONCRETE, Blocks.WHITE_CONCRETE}, {Blocks.GREEN_CONCRETE, Blocks.RED_CONCRETE}};
        int[][] around = {{-10, 0}, {10, 0}, {0, -10}, {0, 10}, {-7, -7}, {7, -7}, {-7, 7}, {7, 7}};
        for (int i = 0; i < 8; i++) {
            int x = cx + around[i][0], z = cz + around[i][1], height = i < 4 ? 17 : 13;
            for (int y = 0; y <= height; y++) {
                disc(b, x, y, z, 2, y == height || y == 9 ? Blocks.SMOOTH_QUARTZ : Blocks.BRICKS, y > 0 && y < height);
            }
            if (i == 2) {
                b.fill(x - 1, 0, z - 2, x + 1, 2, z + 2, Blocks.AIR.defaultBlockState());   // porche d'entrée
            }
            onion(b, x, height + 1, z, colors[i % 4][0], colors[i % 4][1], i);
        }
        b.chest(cx, 0, cz + 6, Direction.NORTH, "city_safe", false);
        b.set(cx, 7, cz, Blocks.SEA_LANTERN);
    }

    private static void disc(B b, int cx, int y, int cz, int radius, Block block, boolean hollow) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                double d = Math.hypot(dx, dz);
                if (d <= radius + 0.35) {
                    b.set(cx + dx, y, cz + dz, !hollow || d > radius - 0.8 ? block.defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
            }
        }
    }

    /** Bulbe à côtes torsadées de deux couleurs, surmonté d'une pointe dorée. */
    private static void onion(B b, int cx, int y, int cz, Block one, Block two, int twist) {
        int[] radii = {2, 3, 3, 3, 2, 1, 1};
        for (int i = 0; i < radii.length; i++) {
            int r = radii[i];
            for (int dx = -r; dx <= r; dx++) {
                for (int dz = -r; dz <= r; dz++) {
                    if (Math.hypot(dx, dz) <= r + 0.35) {
                        int stripe = Math.floorMod((int) Math.floor(Math.atan2(dz, dx) * 4 / Math.PI + i * 0.7 + twist), 2);
                        b.set(cx + dx, y + i, cz + dz, stripe == 0 ? one : two);
                    }
                }
            }
        }
        b.fill(cx, y + radii.length, cz, cx, y + radii.length + 1, cz, Blocks.GOLD_BLOCK);
        b.set(cx, y + radii.length + 2, cz, Blocks.LIGHTNING_ROD);
    }

    // ------------------------------------------------------------------ tour monumentale (48 x 48, gâteau de mariage)
    static void monumentalTower(B b, double h) {
        b.ground(0, 0, 47, 47, Blocks.POLISHED_ANDESITE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 100);
        Block wall = h < 0.5 ? Blocks.SMOOTH_SANDSTONE : Blocks.WHITE_TERRACOTTA;
        // ailes d'angle, ailes de liaison puis corps central qui se resserre
        for (int[] c : new int[][]{{4, 4}, {33, 4}, {4, 33}, {33, 33}}) {
            block(b, c[0], c[1], c[0] + 10, c[1] + 10, 0, 20, wall);
            spire(b, c[0] + 5, c[1] + 5, 21, 3, 6);
        }
        block(b, 14, 8, 33, 16, 0, 28, wall);
        block(b, 14, 31, 33, 39, 0, 28, wall);
        block(b, 8, 14, 16, 33, 0, 28, wall);
        block(b, 31, 14, 39, 33, 0, 28, wall);
        block(b, 14, 14, 33, 33, 0, 48, wall);
        block(b, 17, 17, 30, 30, 48, 64, wall);
        block(b, 20, 20, 27, 27, 64, 72, wall);
        for (int[] c : new int[][]{{14, 14}, {33, 14}, {14, 33}, {33, 33}}) {
            spire(b, c[0], c[1], 49, 1, 6);
        }
        for (int i = 0; i < 4; i++) {
            b.fill(20 + i, 73 + i * 2, 20 + i, 27 - i, 74 + i * 2, 27 - i, Blocks.DARK_PRISMARINE);
        }
        b.fill(23, 81, 23, 24, 88, 24, Blocks.GOLD_BLOCK);
        star(b, 23, 92, 23);
        // entrée monumentale au sud : colonnade et drapeaux
        for (int x = 17; x <= 30; x += 4) {
            b.fill(x, 0, 42, x, 7, 42, Blocks.QUARTZ_PILLAR);
        }
        b.fill(16, 8, 39, 31, 8, 43, Blocks.CUT_SANDSTONE);
        b.fill(22, 0, 39, 25, 4, 39, Blocks.AIR.defaultBlockState());
        b.fill(22, 0, 31, 25, 4, 33, Blocks.AIR.defaultBlockState());
        flag(b, 12, 43);
        flag(b, 32, 43);
        // échelle centrale
        b.fill(23, 0, 24, 23, 72, 24, Blocks.CUT_SANDSTONE);
        b.fill(23, 0, 23, 23, 72, 23, B.facing(Blocks.LADDER, Direction.NORTH));
        b.bot(20, 0, 36, Faction.SOVIET, BotRole.SOLDIER, 8);
        b.bot(27, 0, 36, Faction.SOVIET, BotRole.OFFICER, 8);
        b.bot(20, 49, 20, Faction.SOVIET, BotRole.SNIPER, 3);
        for (int y = 9; y <= 57; y += 16) {
            b.chest(19, y, 19, Direction.SOUTH, "city_office", false);
        }
        b.chest(27, 65, 27, Direction.NORTH, "city_safe", false);
    }

    /** Volume à étages : murs percés de fenêtres, planchers tous les 4 blocs, corniche. */
    private static void block(B b, int x0, int z0, int x1, int z1, int y0, int y1, Block wall) {
        BlockState glass = Blocks.GRAY_STAINED_GLASS.defaultBlockState();
        for (int y = y0; y < y1; y += 4) {
            b.fill(x0, y - 1, z0, x1, y - 1, z1, Blocks.SMOOTH_STONE);
            b.walls(x0, y, z0, x1, Math.min(y1, y + 3), z1, wall);
            for (int x = x0 + 2; x <= x1 - 2; x += 3) {
                b.fill(x, y + 1, z0, x, y + 2, z0, glass);
                b.fill(x, y + 1, z1, x, y + 2, z1, glass);
            }
            for (int z = z0 + 2; z <= z1 - 2; z += 3) {
                b.fill(x0, y + 1, z, x0, y + 2, z, glass);
                b.fill(x1, y + 1, z, x1, y + 2, z, glass);
            }
            b.set((x0 + x1) / 2 - 2, y + 2, (z0 + z1) / 2, Blocks.SEA_LANTERN);
        }
        b.fill(x0, y1, z0, x1, y1, z1, Blocks.CUT_SANDSTONE);
        b.walls(x0, y1 + 1, z0, x1, y1 + 1, z1, Blocks.SANDSTONE_WALL);
    }

    private static void spire(B b, int x, int z, int y, int radius, int height) {
        for (int i = 0; i < height; i++) {
            int r = radius - i * radius / height;
            b.fill(x - r, y + i, z - r, x + r, y + i, z + r, Blocks.CUT_SANDSTONE);
        }
        b.fill(x, y + height, z, x, y + height + 2, z, Blocks.IRON_BARS);
        b.set(x, y + height + 3, z, Blocks.GOLD_BLOCK);
    }
}
