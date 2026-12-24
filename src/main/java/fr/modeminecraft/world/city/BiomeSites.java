package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;

import static fr.modeminecraft.world.city.Shapes.s;

/**
 * Lieux propres aux biomes de la carte : cimetière de navires de la mer d'Aral, radar transhorizon, tours de guet
 * incendie, centrale géothermique, phare et épave de l'archipel, camp de contrebande du bayou et parc abandonné de la
 * zone d'exclusion. Coordonnées locales, y = 0 au-dessus du sol (de la mer pour les lieux au large).
 */
final class BiomeSites {
    static boolean build(B b, String kind) {
        switch (kind) {
            case "ship_graveyard" -> shipGraveyard(b);
            case "duga_radar" -> dugaRadar(b);
            case "fire_lookout" -> fireLookout(b);
            case "geothermal" -> geothermal(b);
            case "lighthouse" -> lighthouse(b);
            case "reef_wreck" -> reefWreck(b);
            case "bayou_camp" -> bayouCamp(b);
            case "exclusion_park" -> exclusionPark(b);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Coque rouillée couchée sur le flanc : `roll` = gîte (décalage vertical par bloc en travers). */
    private static void hull(B b, int x0, int cz, int length, int half, float roll, int sink, Block plate) {
        for (int i = 0; i < length; i++) {
            float t = i / (float) (length - 1);
            int w = Math.max(1, Math.round(half * (t < 0.12F ? 0.75F : t > 0.72F ? 1 - (t - 0.72F) / 0.3F : 1.0F)));
            for (int dz = -w; dz <= w; dz++) {
                int lift = Math.round(dz * roll) - sink;
                int depth = Math.round(4.0F * (float) Math.sqrt(1 - (dz * dz) / (float) ((w + 1) * (w + 1))));
                for (int y = 4 - depth; y <= 4; y++) {
                    boolean shell = Math.abs(dz) == w || y == 4 - depth || i == 0 || i == length - 1;
                    Block block = y == 4 ? Blocks.SPRUCE_PLANKS
                            : !shell ? Blocks.AIR : y < 2 ? Blocks.RED_TERRACOTTA : b.r.nextFloat() < 0.3F ? Blocks.BROWN_TERRACOTTA : plate;
                    if (y == 4 && b.r.nextFloat() < 0.07F) {
                        continue;                                               // pont défoncé
                    }
                    b.set(x0 + i, y + lift, cz + dz, block);
                }
                if (Math.abs(dz) == w && i % 2 == 0) {
                    b.set(x0 + i, 5 + lift, cz + dz, Blocks.IRON_BARS);
                }
            }
        }
        // château arrière vitré, cheminée et mât
        int hx = x0 + 3, hw = Math.max(2, half - 2);
        for (int x = hx; x <= hx + 7; x++) {
            for (int dz = -hw; dz <= hw; dz++) {
                int lift = Math.round(dz * roll) - sink;
                for (int y = 5; y <= 9; y++) {
                    boolean wall = x == hx || x == hx + 7 || Math.abs(dz) == hw || y == 9;
                    Block block = !wall ? Blocks.AIR : y == 7 && b.r.nextFloat() < 0.5F ? Blocks.GLASS_PANE : Blocks.WHITE_TERRACOTTA;
                    if (x == hx + 7 && dz == 0 && y < 7) {
                        block = Blocks.AIR;
                    }
                    b.set(x, y + lift, cz + dz, block);
                }
            }
        }
        b.fill(hx + 2, 10 - sink, cz, hx + 4, 14 - sink, cz, Blocks.EXPOSED_COPPER);
        b.fill(x0 + length - 9, 5 - sink, cz, x0 + length - 9, 15 - sink, cz, Blocks.IRON_BARS);
        b.chest(hx + 5, 5 - sink, cz, Direction.EAST, "camp_supplies", false);
    }

    private static void shipGraveyard(B b) {
        hull(b, 14, 30, 46, 7, 0.28F, 2, Blocks.WEATHERED_COPPER);
        hull(b, 46, 62, 30, 5, -0.4F, 1, Blocks.EXPOSED_COPPER);
        hull(b, 8, 76, 26, 4, 0.15F, 3, Blocks.OXIDIZED_COPPER);
        // ancien quai suspendu au-dessus du sable
        for (int x = 0; x <= 30; x++) {
            b.fill(x, 4, 46, x, 4, 50, Blocks.SPRUCE_PLANKS);
            if (x % 5 == 0) {
                b.fill(x, 0, 46, x, 3, 46, Blocks.STRIPPED_SPRUCE_LOG);
                b.fill(x, 0, 50, x, 3, 50, Blocks.STRIPPED_SPRUCE_LOG);
                b.set(x, 5, 46, Blocks.SPRUCE_FENCE);
                b.set(x, 5, 50, Blocks.SPRUCE_FENCE);
            }
        }
        Shapes.crates(b, 6, 5, 47);
        b.chest(24, 5, 47, Direction.SOUTH, "cartel_safe", true);
        for (int i = 0; i < 70; i++) {
            b.set(b.nextInt(96), 0, b.nextInt(96), b.chance(0.5F) ? Blocks.COBWEB : Blocks.DEAD_BUSH);
        }
        b.pair(40, 0, 50, Faction.MILITIA, 24);
    }

    /** Radar transhorizon : deux rideaux de mâts en treillis, hauts de 55 blocs, chargés de dipôles. */
    private static void dugaRadar(B b) {
        for (int row = 0; row < 2; row++) {
            int z = 30 + row * 22, h = row == 0 ? 55 : 38;
            for (int x = 6; x <= 90; x += 12) {
                b.fill(x - 1, 0, z - 1, x + 1, 0, z + 1, Blocks.STONE_BRICKS);
                b.fill(x, 1, z, x, h, z, Blocks.IRON_BARS);
                for (int y = 4; y <= h; y += 6) {
                    b.set(x, y, z, Blocks.IRON_BLOCK);
                    b.set(x, y, z - 1, Blocks.IRON_BARS);
                    b.set(x, y, z + 1, Blocks.IRON_BARS);
                }
                b.set(x, h + 1, z, Blocks.LIGHTNING_ROD);
            }
            for (int y = 10; y <= h; y += 9) {
                for (int x = 7; x < 90; x++) {
                    if ((x - 6) % 12 != 0) {
                        b.set(x, y, z, Blocks.IRON_BARS);
                    }
                }
                for (int x = 12; x <= 84; x += 12) {
                    b.fill(x, y - 3, z, x, y - 1, z, Blocks.CHAIN);
                    b.set(x, y - 4, z, Blocks.LIGHTNING_ROD);
                }
            }
        }
        // bunker des opérateurs
        b.walls(36, 0, 68, 60, 4, 82, Blocks.GRAY_CONCRETE);
        b.fill(36, 5, 68, 60, 5, 82, Blocks.STONE_BRICKS);
        b.fill(47, 0, 68, 49, 2, 68, Blocks.AIR);
        for (int x = 40; x <= 56; x += 4) {
            Deco.desk(b, x, 0, 78, Direction.NORTH);
            b.set(x, 1, 81, Blocks.REDSTONE_LAMP);
        }
        b.set(48, 4, 75, Blocks.SEA_LANTERN);
        b.chest(38, 0, 70, Direction.SOUTH, "lab", false);
        b.chest(58, 0, 70, Direction.SOUTH, "military_base", false);
        b.pair(48, 0, 60, Faction.SOVIET, 30);
    }

    /** Tour de guet incendie : quatre pieds en rondins, échelle, cabine vitrée. */
    private static void fireLookout(B b) {
        int top = 40;                                                   // au-dessus des séquoias
        for (int y = 0; y <= top; y++) {
            for (int[] leg : new int[][]{{5, 5}, {10, 5}, {5, 10}, {10, 10}}) {
                b.set(leg[0], y, leg[1], Blocks.STRIPPED_SPRUCE_LOG);
            }
            if (y % 5 == 4) {
                for (int x = 6; x <= 9; x++) {
                    b.set(x, y, 5, Blocks.SPRUCE_FENCE);
                    b.set(x, y, 10, Blocks.SPRUCE_FENCE);
                    b.set(5, y, x, Blocks.SPRUCE_FENCE);
                    b.set(10, y, x, Blocks.SPRUCE_FENCE);
                }
            }
        }
        b.fill(3, top + 1, 3, 12, top + 1, 12, Blocks.SPRUCE_PLANKS);
        for (int x = 3; x <= 12; x++) {
            b.set(x, top + 2, 3, Blocks.SPRUCE_FENCE);
            b.set(x, top + 2, 12, Blocks.SPRUCE_FENCE);
            b.set(3, top + 2, x, Blocks.SPRUCE_FENCE);
            b.set(12, top + 2, x, Blocks.SPRUCE_FENCE);
        }
        b.walls(5, top + 2, 5, 10, top + 4, 10, Blocks.SPRUCE_PLANKS);
        b.walls(5, top + 3, 5, 10, top + 3, 10, Blocks.GLASS_PANE);
        b.fill(7, top + 2, 10, 8, top + 3, 10, Blocks.AIR);
        b.fill(4, top + 5, 4, 11, top + 5, 11, Blocks.DARK_OAK_SLAB);
        b.fill(6, top + 6, 6, 9, top + 6, 9, Blocks.DARK_OAK_SLAB);
        // échelle contre un fût central, qui débouche sur la plate-forme
        b.fill(8, 0, 7, 8, top + 1, 7, Blocks.STRIPPED_SPRUCE_LOG);
        b.fill(7, 0, 7, 7, top + 1, 7, B.facing(Blocks.LADDER, Direction.WEST));
        b.set(9, top + 4, 8, Blocks.LANTERN);
        Deco.desk(b, 9, top + 2, 6, Direction.SOUTH);
        b.chest(6, top + 2, 6, Direction.SOUTH, "camp_supplies", false);
    }

    private static void geothermal(B b) {
        b.ground(0, 0, 47, 47, s(Blocks.SMOOTH_BASALT), s(Blocks.BASALT), 24);
        b.walls(6, 0, 8, 24, 8, 24, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(6, 9, 8, 24, 9, 24, Blocks.STONE_BRICK_SLAB);
        for (int x = 9; x <= 21; x += 4) {
            b.fill(x, 4, 8, x + 1, 6, 8, Blocks.GLASS_PANE);
            b.fill(x, 0, 16, x + 1, 2, 18, Blocks.IRON_BLOCK);
            b.set(x, 3, 17, Blocks.REDSTONE_LAMP);
        }
        b.fill(14, 0, 24, 16, 2, 24, Blocks.AIR);
        Shapes.cylinder(b, 36, 0, 16, 7, 16, s(Blocks.WHITE_CONCRETE), true);
        Shapes.cylinder(b, 36, 17, 16, 6, 20, s(Blocks.WHITE_CONCRETE), true);
        smoker(b, 36, 0, 16);
        for (int x = 25; x <= 29; x++) {
            b.fill(x, 2, 14, x, 2, 14, Blocks.WAXED_COPPER_BLOCK);
        }
        // puits de forage fumants et leurs conduites
        for (int[] w : new int[][]{{10, 38}, {24, 40}, {38, 36}}) {
            Shapes.cylinder(b, w[0], 0, w[1], 2, 1, s(Blocks.POLISHED_BLACKSTONE), true);
            smoker(b, w[0], 0, w[1]);
            b.fill(w[0], 1, 26, w[0], 1, w[1] - 3, Blocks.WAXED_COPPER_BLOCK);
        }
        b.set(15, 8, 16, Blocks.SEA_LANTERN);
        b.chest(8, 0, 10, Direction.SOUTH, "lab", false);
        b.chest(22, 0, 10, Direction.SOUTH, "mine_crate", false);
        b.pair(15, 0, 30, Faction.ARCTIC, 16);
    }

    /** Feu couvert qui dégage une haute colonne de vapeur. */
    private static void smoker(B b, int x, int y, int z) {
        b.set(x, y - 1, z, Blocks.HAY_BLOCK);
        b.set(x, y, z, Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.SIGNAL_FIRE, true));
    }

    private static void lighthouse(B b) {
        for (int y = -3; y < 0; y++) {
            Shapes.disc(b, 8, y, 8, 6, s(Blocks.STONE_BRICKS));
        }
        Shapes.disc(b, 8, 0, 8, 5.5, s(Blocks.SMOOTH_STONE));
        for (int y = 1; y <= 22; y++) {
            double r = 4.2 - y * 0.08;
            Shapes.cylinder(b, 8, y, 8, r, y, s((y / 5) % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.RED_CONCRETE), true);
        }
        b.fill(8, 1, 12, 8, 2, 12, Blocks.AIR);
        b.fill(8, 1, 7, 8, 22, 7, Blocks.STONE_BRICKS);
        b.fill(8, 1, 8, 8, 22, 8, B.facing(Blocks.LADDER, Direction.SOUTH));
        Shapes.disc(b, 8, 23, 8, 4.5, s(Blocks.SMOOTH_STONE));
        b.set(8, 23, 8, B.facing(Blocks.LADDER, Direction.SOUTH));
        Shapes.cylinder(b, 8, 24, 8, 4, 24, s(Blocks.IRON_BARS), true);
        Shapes.cylinder(b, 8, 24, 8, 2.5, 26, s(Blocks.GLASS), true);
        b.fill(8, 24, 6, 8, 26, 6, Blocks.SEA_LANTERN);
        b.set(8, 27, 8, Blocks.SEA_LANTERN);
        Shapes.disc(b, 8, 27, 8, 3, s(Blocks.DARK_PRISMARINE));
        b.set(8, 28, 8, Blocks.LIGHTNING_ROD);
        b.chest(10, 1, 8, Direction.WEST, "offshore_supplies", false);
    }

    /** Pétrolier brisé en deux sur les récifs (y = 0 : au ras de l'eau). */
    private static void reefWreck(B b) {
        hull(b, 2, 18, 22, 6, 0.35F, 5, Blocks.BLACK_TERRACOTTA);
        hull(b, 26, 30, 20, 6, -0.45F, 7, Blocks.BROWN_TERRACOTTA);
        for (int i = 0; i < 40; i++) {
            int x = b.nextInt(48), z = 8 + b.nextInt(34);
            b.fill(x, -5, z, x, -1 - b.nextInt(3), z, Blocks.ANDESITE);
        }
        b.chest(12, 0, 18, Direction.EAST, "cartel_safe", true);
    }

    private static void bayouCamp(B b) {
        // ponton et cabanes sur pilotis (plancher à deux blocs du sol, au-dessus de la boue)
        for (int x = 2; x <= 29; x++) {
            b.fill(x, 1, 15, x, 1, 16, Blocks.SPRUCE_SLAB);
            if (x % 4 == 0) {
                b.fill(x, -3, 15, x, 0, 15, Blocks.MANGROVE_LOG);
            }
        }
        for (int[] c : new int[][]{{4, 4}, {19, 20}}) {
            int x = c[0], z = c[1];
            for (int[] leg : new int[][]{{0, 0}, {8, 0}, {0, 7}, {8, 7}}) {
                b.fill(x + leg[0], -3, z + leg[1], x + leg[0], 1, z + leg[1], Blocks.MANGROVE_LOG);
            }
            b.fill(x, 1, z, x + 8, 1, z + 7, Blocks.SPRUCE_PLANKS);
            b.walls(x + 1, 2, z + 1, x + 7, 4, z + 6, Blocks.MANGROVE_PLANKS);
            b.fill(x, 5, z, x + 8, 5, z + 7, Blocks.DARK_OAK_SLAB);
            int door = z < 15 ? z + 6 : z + 1;
            b.fill(x + 4, 2, door, x + 4, 3, door, Blocks.AIR);
            b.set(x + 1, 3, z + 3, Blocks.GLASS_PANE);
            b.set(x + 4, 4, z + 3, Blocks.LANTERN.defaultBlockState().setValue(net.minecraft.world.level.block.LanternBlock.HANGING, true));
            b.chest(x + 2, 2, z + 3, Direction.EAST, z < 15 ? "cartel_safe" : "camp_supplies", false);
            b.fill(x + 4, 1, Math.min(door, 15), x + 4, 1, Math.max(door, 16), Blocks.SPRUCE_PLANKS);
        }
        // hydroglisseur échoué
        b.fill(21, 0, 6, 26, 0, 9, Blocks.EXPOSED_COPPER);
        b.walls(21, 1, 6, 26, 1, 9, Blocks.EXPOSED_CUT_COPPER_SLAB);
        b.fill(21, 1, 7, 21, 3, 8, Blocks.IRON_BARS);
        Shapes.crates(b, 10, 2, 15);
        b.pair(14, 2, 16, Faction.CARTEL, 14);
    }

    /** Fête foraine et immeuble abandonnés de la zone d'exclusion. */
    private static void exclusionPark(B b) {
        // grande roue jaune
        int cx = 18, cy = 15, z = 20;
        for (int a = 0; a < 360; a += 4) {
            double rad = Math.toRadians(a);
            b.set(cx + (int) Math.round(Math.cos(rad) * 13), cy + (int) Math.round(Math.sin(rad) * 13), z, Blocks.WEATHERED_CUT_COPPER);
        }
        for (int a = 0; a < 360; a += 45) {
            double rad = Math.toRadians(a);
            for (int r = 1; r < 13; r++) {
                b.set(cx + (int) Math.round(Math.cos(rad) * r), cy + (int) Math.round(Math.sin(rad) * r), z, Blocks.IRON_BARS);
            }
            int gx = cx + (int) Math.round(Math.cos(rad) * 13), gy = cy + (int) Math.round(Math.sin(rad) * 13);
            b.fill(gx - 1, gy - 2, z + 1, gx + 1, gy - 1, z + 1, Blocks.YELLOW_TERRACOTTA);
        }
        b.fill(cx, 0, z - 1, cx, cy, z - 1, Blocks.POLISHED_ANDESITE);
        b.fill(cx, 0, z + 1, cx, cy - 2, z - 1, Blocks.POLISHED_ANDESITE);
        // piste d'autos tamponneuses
        b.fill(6, -1, 38, 28, -1, 56, Blocks.GRAY_CONCRETE);
        for (int[] c : new int[][]{{9, 41}, {17, 44}, {23, 50}, {12, 52}}) {
            b.fill(c[0], 0, c[1], c[0] + 1, 0, c[1] + 2, b.chance(0.5F) ? Blocks.RED_TERRACOTTA : Blocks.BLUE_TERRACOTTA);
        }
        for (int x = 6; x <= 28; x += 11) {
            b.fill(x, 0, 38, x, 4, 38, Blocks.IRON_BARS);
            b.fill(x, 0, 56, x, 4, 56, Blocks.IRON_BARS);
        }
        // immeuble d'habitation aux vitres crevées
        for (int floor = 0; floor < 5; floor++) {
            int y = floor * 4;
            b.walls(38, y, 10, 58, y + 3, 50, Blocks.LIGHT_GRAY_TERRACOTTA);
            b.fill(39, y + 3, 11, 57, y + 3, 49, Blocks.SMOOTH_STONE);
            for (int wz = 13; wz <= 47; wz += 4) {
                for (int wx : new int[]{38, 58}) {
                    b.fill(wx, y + 1, wz, wx, y + 2, wz + 1, b.chance(0.3F) ? Blocks.GLASS_PANE : Blocks.AIR);
                }
                if (b.chance(0.4F)) {
                    b.set(39, y, wz, Blocks.COBWEB);
                }
            }
            for (int wx = 41; wx <= 54; wx += 4) {
                for (int wz : new int[]{10, 50}) {
                    b.fill(wx, y + 1, wz, wx + 1, y + 2, wz, b.chance(0.3F) ? Blocks.GLASS_PANE : Blocks.AIR);
                }
            }
            // cage d'escalier à échelle
            b.fill(56, y, 48, 56, y + 3, 48, B.facing(Blocks.LADDER, Direction.WEST));
            b.fill(57, y, 48, 57, y + 3, 48, Blocks.SMOOTH_STONE);
            b.chest(41 + floor * 3, y, 12 + floor * 7, Direction.SOUTH, floor % 2 == 0 ? "city_house" : "lab", false);
        }
        b.fill(38, 0, 28, 38, 2, 30, Blocks.AIR);
        // bus abandonné
        b.walls(8, 1, 6, 20, 3, 9, Blocks.EXPOSED_COPPER);
        b.fill(8, 4, 6, 20, 4, 9, Blocks.EXPOSED_CUT_COPPER_SLAB);
        for (int x = 10; x <= 18; x += 2) {
            b.set(x, 2, 6, Blocks.AIR);
            b.set(x, 2, 9, Blocks.AIR);
        }
        for (int[] w : new int[][]{{10, 6}, {18, 6}, {10, 9}, {18, 9}}) {
            b.set(w[0], 0, w[1], Blocks.BLACK_CONCRETE);
        }
        Block[] growth = {Blocks.DEAD_BUSH, Blocks.FERN, Blocks.SHORT_GRASS, Blocks.COBWEB};
        for (int i = 0; i < 160; i++) {
            int x = b.nextInt(64), zz = b.nextInt(64);
            BlockState plant = s(growth[b.nextInt(growth.length)]);
            if (x < 36) {
                b.set(x, 0, zz, plant);
            }
        }
    }

    private BiomeSites() {}
}
