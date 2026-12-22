package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Styles de la cité du désert : maisons à coupole, ksar à tours, mosquée et minaret, maisons en gradins, caravansérail. */
final class DesertStyles {
    private DesertStyles() {}

    /** Couleur de la cité : grès clair, médina blanche et bleue, ville rouge ou ville ocre. */
    static Block wall(int theme, double h) {
        Block[][] towns = {
                {Blocks.SMOOTH_SANDSTONE, Blocks.CUT_SANDSTONE, Blocks.WHITE_TERRACOTTA},
                {Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.WHITE_TERRACOTTA},
                {Blocks.RED_SANDSTONE, Blocks.TERRACOTTA, Blocks.SMOOTH_RED_SANDSTONE},
                {Blocks.ORANGE_TERRACOTTA, Blocks.YELLOW_TERRACOTTA, Blocks.MUD_BRICKS}};
        Block[] t = towns[Math.floorMod(theme, towns.length)];
        return t[Math.floorMod((int) (h * 997), t.length)];
    }

    static boolean build(B b, String type, int theme, double h) {
        switch (type) {
            case "dome_house" -> domeHouse(b, theme, h);
            case "ksar" -> ksar(b, theme, h);
            case "mosque" -> mosque(b, theme, h);
            case "stepped" -> stepped(b, theme, h);
            case "caravanserai" -> caravanserai(b, theme, h);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void ground(B b, int height) {
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_SANDSTONE.defaultBlockState(), Blocks.SANDSTONE.defaultBlockState(), height);
    }

    private static void home(B b, int x, int y, int z) {
        Deco.bed(b, x, y, z, Direction.SOUTH, Blocks.ORANGE_BED);
        b.chest(x + 1, y, z, Direction.SOUTH, "city_house", false);
        b.set(x + 2, y, z, Blocks.DECORATED_POT);
    }

    private static void people(B b, double h, int x, int y, int z) {
        if (h < 0.6) {
            b.bot(x, y, z, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        }
    }

    /** Grande salle carrée sous une coupole, petite aile à coupole et cour avec jarres. */
    private static void domeHouse(B b, int theme, double h) {
        Block wall = wall(theme, h), cap = theme % 4 == 1 ? Blocks.BLUE_TERRACOTTA : Blocks.SMOOTH_SANDSTONE;
        ground(b, 16);
        Arch.body(b, 2, 4, 11, 13, 0, 1, 6, wall, Blocks.CUT_SANDSTONE);
        Arch.entry(b, 6, 1, 4, Blocks.ACACIA_DOOR);
        for (int x : new int[]{3, 10}) {
            b.fill(x, 2, 4, x, 3, 4, Blocks.ORANGE_STAINED_GLASS);
        }
        b.walls(2, 7, 4, 11, 7, 13, Blocks.SANDSTONE_WALL);
        Arch.dome(b, 6, 7, 8, 4, cap);
        b.set(6, 12, 8, Blocks.LIGHTNING_ROD);
        Arch.body(b, 11, 9, 15, 13, 0, 1, 4, wall, Blocks.CUT_SANDSTONE);
        b.fill(11, 1, 11, 11, 2, 11, Blocks.AIR.defaultBlockState());
        Arch.dome(b, 13, 5, 11, 2, cap);
        home(b, 3, 1, 11);
        b.set(13, 0, 3, Blocks.DECORATED_POT);
        b.set(14, 0, 4, Blocks.DECORATED_POT);
        b.fill(13, 0, 2, 13, 3, 2, Blocks.JUNGLE_LOG);
        b.fill(12, 4, 1, 14, 4, 3, Blocks.JUNGLE_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
        people(b, h, 7, 1, 8);
    }

    /** Maison fortifiée : quatre tours d'adobe crénelées, cour intérieure et porte monumentale. */
    private static void ksar(B b, int theme, double h) {
        Block wall = wall(theme, h);
        ground(b, 22);
        b.walls(2, 0, 2, 13, 6, 13, wall.defaultBlockState());
        b.fill(7, 0, 2, 8, 3, 2, Blocks.AIR.defaultBlockState());
        b.set(7, 3, 2, B.stairsTop(Blocks.SANDSTONE_STAIRS, Direction.WEST));
        b.set(8, 3, 2, B.stairsTop(Blocks.SANDSTONE_STAIRS, Direction.EAST));
        for (int[] c : new int[][]{{1, 1}, {10, 1}, {1, 10}, {10, 10}}) {
            Arch.body(b, c[0], c[1], c[0] + 4, c[1] + 4, 0, 3, 4, wall, Blocks.SPRUCE_PLANKS);
            for (int f = 0; f < 3; f++) {
                b.set(c[0] + 2, f * 4 + 2, c[1], Blocks.AIR);
                b.set(c[0] + 2, f * 4 + 2, c[1] + 4, Blocks.AIR);
            }
            b.fill(c[0] + 2, 1, c[1] == 1 ? 5 : 10, c[0] + 2, 2, c[1] == 1 ? 5 : 10, Blocks.AIR.defaultBlockState());
            for (int i = 0; i <= 4; i += 2) {                                    // créneaux
                b.set(c[0] + i, 13, c[1], wall);
                b.set(c[0] + i, 13, c[1] + 4, wall);
                b.set(c[0], 13, c[1] + i, wall);
                b.set(c[0] + 4, 13, c[1] + i, wall);
            }
            home(b, c[0] + 1, 5, c[1] + 1);
        }
        b.set(7, 0, 7, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        CityGen.tree(b, 9, 9, 4);
        if (h > 0.5) {
            b.bot(12, 13, 12, Faction.CIVILIAN, BotRole.CIVILIAN, 3);
        }
        people(b, h, 7, 0, 9);
    }

    /** Petite mosquée de quartier : salle de prière à coupole, arcades et haut minaret. */
    private static void mosque(B b, int theme, double h) {
        Block wall = theme % 4 == 2 ? Blocks.RED_SANDSTONE : Blocks.WHITE_CONCRETE;
        Block dome = Arch.pick(new Block[]{Blocks.LAPIS_BLOCK, Blocks.OXIDIZED_COPPER, Blocks.GOLD_BLOCK}, theme, h);
        ground(b, 30);
        Arch.body(b, 1, 5, 11, 14, 0, 1, 7, wall, Blocks.RED_WOOL);
        for (int x : new int[]{2, 5, 9}) {                                       // arcades d'entrée
            b.fill(x, 1, 5, x + 1, 3, 5, Blocks.AIR.defaultBlockState());
            b.set(x, 4, 4, B.stairsTop(Blocks.SANDSTONE_STAIRS, Direction.WEST));
            b.set(x + 1, 4, 4, B.stairsTop(Blocks.SANDSTONE_STAIRS, Direction.EAST));
        }
        b.fill(1, 1, 3, 1, 4, 3, Blocks.QUARTZ_PILLAR);
        b.fill(11, 1, 3, 11, 4, 3, Blocks.QUARTZ_PILLAR);
        b.fill(1, 5, 3, 11, 5, 4, wall);
        for (int z = 7; z <= 12; z += 2) {
            b.fill(1, 3, z, 1, 4, z, Blocks.CYAN_STAINED_GLASS);
            b.fill(11, 3, z, 11, 4, z, Blocks.CYAN_STAINED_GLASS);
        }
        b.walls(1, 8, 5, 11, 8, 14, Blocks.SANDSTONE_WALL);
        Arch.dome(b, 6, 8, 10, 4, dome);
        b.set(6, 13, 10, Blocks.LIGHTNING_ROD);
        b.walls(12, 0, 2, 14, 20, 4, wall.defaultBlockState());                  // minaret
        b.fill(13, 0, 2, 13, 1, 2, Blocks.AIR.defaultBlockState());
        b.fill(13, 0, 3, 13, 20, 3, B.facing(Blocks.LADDER, Direction.NORTH));
        b.walls(11, 21, 1, 15, 21, 5, Blocks.SMOOTH_SANDSTONE);
        b.walls(11, 22, 1, 15, 22, 5, Blocks.SANDSTONE_WALL);
        b.walls(12, 22, 2, 14, 24, 4, wall.defaultBlockState());
        b.fill(13, 22, 2, 13, 23, 2, Blocks.AIR.defaultBlockState());
        Arch.dome(b, 13, 25, 3, 2, dome);
        b.set(13, 28, 3, Blocks.LIGHTNING_ROD);
        b.set(6, 6, 10, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        b.fill(3, 0, 1, 4, 0, 1, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        people(b, h, 6, 1, 9);
    }

    /** Maisons en gradins : trois cubes décalés, toits-terrasses, échelles et auvents de toile. */
    private static void stepped(B b, int theme, double h) {
        Block wall = wall(theme, h), other = wall(theme, h + 0.37);
        Block cloth = Arch.pick(new Block[]{Blocks.RED_WOOL, Blocks.BLUE_WOOL, Blocks.GREEN_WOOL, Blocks.YELLOW_WOOL}, theme, h);
        ground(b, 20);
        int[][] cubes = {{1, 3, 7, 9, 2}, {8, 6, 14, 12, 3}, {2, 10, 7, 15, 1}};
        for (int i = 0; i < cubes.length; i++) {
            int[] c = cubes[i];
            Block m = i == 1 ? other : wall;
            Arch.body(b, c[0], c[1], c[2], c[3], 0, c[4], 4, m, Blocks.CUT_SANDSTONE);
            for (int f = 0; f < c[4]; f++) {
                b.set(c[0] + 2, f * 4 + 2, c[1], Blocks.AIR);
                b.set(c[2] - 2, f * 4 + 2, c[3], Blocks.AIR);
                if (f > 0) {
                    home(b, c[0] + 1, f * 4 + 1, c[1] + 2);
                }
            }
            b.walls(c[0], c[4] * 4 + 1, c[1], c[2], c[4] * 4 + 1, c[3], Blocks.SANDSTONE_WALL);
            Deco.door(b, c[0] + 3, 1, c[1], Direction.NORTH, Blocks.ACACIA_DOOR);
        }
        b.fill(2, 3, 1, 6, 3, 2, B.slab(Blocks.SMOOTH_SANDSTONE_SLAB, true));
        b.fill(2, 4, 1, 6, 4, 2, cloth);
        b.set(3, 9, 7, Blocks.DECORATED_POT);
        b.fill(10, 13, 8, 12, 13, 10, cloth);
        b.fill(10, 0, 4, 11, 0, 4, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        people(b, h, 5, 0, 2);
    }

    /** Caravansérail : cour entourée d'arcades, échoppes, ballots et fontaine. */
    private static void caravanserai(B b, int theme, double h) {
        Block wall = wall(theme, h);
        ground(b, 16);
        b.walls(0, 0, 0, 15, 5, 15, wall.defaultBlockState());
        b.fill(6, 0, 0, 9, 3, 0, Blocks.AIR.defaultBlockState());
        b.fill(0, 5, 0, 15, 5, 3, wall);
        b.fill(0, 5, 12, 15, 5, 15, wall);
        b.fill(0, 5, 4, 3, 5, 11, wall);
        b.fill(12, 5, 4, 15, 5, 11, wall);
        b.walls(0, 6, 0, 15, 6, 15, Blocks.SANDSTONE_WALL);
        for (int i = 3; i <= 12; i += 3) {                                       // piliers des arcades
            b.fill(i, 0, 3, i, 4, 3, Blocks.CUT_SANDSTONE);
            b.fill(i, 0, 12, i, 4, 12, Blocks.CUT_SANDSTONE);
            b.fill(3, 0, i, 3, 4, i, Blocks.CUT_SANDSTONE);
            b.fill(12, 0, i, 12, 4, i, Blocks.CUT_SANDSTONE);
        }
        b.fill(6, -1, 6, 9, -1, 9, Blocks.STONE_BRICKS);
        b.fill(7, -1, 7, 8, -1, 8, Blocks.WATER);
        b.walls(6, 0, 6, 9, 0, 9, Blocks.SANDSTONE_WALL);
        for (int[] c : new int[][]{{1, 1}, {2, 1}, {13, 1}, {1, 13}, {14, 13}, {13, 14}}) {
            b.set(c[0], 0, c[1], (c[0] + c[1]) % 2 == 0 ? Blocks.HAY_BLOCK : Blocks.DECORATED_POT);
        }
        b.set(14, 0, 1, Blocks.HAY_BLOCK);
        CityGen.shopkeeper(b, 1, 0, 7);
        b.set(2, 0, 7, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        b.chest(14, 0, 8, Direction.WEST, "city_house", true);
        for (int[] c : new int[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}}) {
            Arch.lantern(b, c[0], 4, c[1]);
        }
        people(b, h, 5, 0, 5);
        people(b, h, 10, 0, 10);
    }
}
