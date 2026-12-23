package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Styles de la ville soviétique : stalinka, tour brejnévienne, immeuble de brique, izbas, maison de la culture, magasin, école, cour. */
final class SovietStyles {
    private SovietStyles() {}

    static boolean build(B b, String type, int theme, double h) {
        switch (type) {
            case "soviet_stalinka" -> stalinka(b, theme, h);
            case "soviet_tower" -> tower(b, theme, h);
            case "soviet_brick" -> brick(b, theme, h);
            case "soviet_izba" -> izbas(b, theme, h);
            case "soviet_culture" -> culture(b, theme, h);
            case "soviet_shop" -> shop(b, theme, h);
            case "soviet_school" -> school(b, theme, h);
            case "soviet_yard" -> yard(b, theme, h);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void people(B b, double h, int x, int y, int z) {
        if (h < 0.45) {
            b.bot(x, y, z, Faction.SOVIET, BotRole.SOLDIER, 6);
        } else if (h > 0.7) {
            b.bot(x, y, z, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        }
    }

    private static void flat(B b, int y, int z0) {
        Deco.bed(b, 3, y, z0 + 1, Direction.SOUTH, Blocks.BROWN_BED);
        b.chest(4, y, z0 + 1, Direction.SOUTH, "city_house", false);
        Arch.put(b, "wardrobe", 6, y, z0 + 1, Direction.SOUTH);
        Arch.put(b, "tube_radio", 10, y, z0 + 1, Direction.SOUTH);
        HomeInteriors.floor(b, "geometric_rug_terra", 5, y, z0 + 3, Direction.SOUTH);
        HomeInteriors.floor(b, "dining_table", 8, y, z0 + 3, Direction.NORTH);
        HomeInteriors.floor(b, "dining_chair", 7, y, z0 + 3, Direction.EAST);
        HomeInteriors.floor(b, b.chance(0.5f) ? "monstera_pot" : "books_magazines", 12, y, z0 + 1, Direction.SOUTH);
        HomeInteriors.hang(b, "photo_frames", 8, y + 1, z0 + 1, Direction.SOUTH);
    }

    /** Immeuble stalinien : socle à arcades, pilastres, corniches, toit à croupe et flèche. */
    private static void stalinka(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.SMOOTH_SANDSTONE, Blocks.YELLOW_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA}, theme, h);
        Arch.ground(b, Blocks.SNOW_BLOCK, 30);
        Arch.body(b, 1, 3, 14, 12, 0, 1, 5, Blocks.STONE_BRICKS, Blocks.POLISHED_ANDESITE);
        for (int x : new int[]{2, 6, 9, 12}) {                                   // arcades vitrées
            b.fill(x, 1, 3, x + 1, 3, 3, Blocks.GLASS);
            b.set(x, 4, 2, B.stairsTop(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
            b.set(x + 1, 4, 2, B.stairsTop(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
        }
        Arch.entry(b, 7, 1, 3, Blocks.DARK_OAK_DOOR);
        Arch.body(b, 1, 3, 14, 12, 5, 3, 4, wall, Blocks.SPRUCE_PLANKS);
        b.fill(13, 1, 11, 13, 5, 11, B.facing(Blocks.LADDER, Direction.WEST));
        for (int f = 0; f < 3; f++) {
            int y = 5 + f * 4;
            Arch.windows(b, 1, 3, 14, 12, y + 1, 1, 2, 3, Blocks.GLASS);
            for (int x : new int[]{1, 5, 10, 14}) {                              // pilastres blancs
                b.fill(x, y + 1, 2, x, y + 3, 2, Blocks.QUARTZ_PILLAR);
            }
            flat(b, y + 1, 3);
        }
        b.walls(0, 5, 2, 15, 5, 13, Blocks.SMOOTH_STONE_SLAB);                   // corniches
        b.walls(0, 17, 2, 15, 17, 13, Blocks.SMOOTH_STONE);
        Arch.hip(b, 1, 3, 14, 12, 18, 4, Blocks.DARK_PRISMARINE_STAIRS, Blocks.DARK_PRISMARINE);
        if (h < 0.5) {                                                           // tourelle, flèche et étoile rouge
            b.fill(6, 21, 6, 9, 23, 9, wall);
            b.fill(7, 24, 7, 8, 25, 8, Blocks.QUARTZ_BLOCK);
            b.fill(7, 26, 7, 7, 27, 7, Blocks.END_ROD);
            b.set(7, 28, 7, Blocks.RED_GLAZED_TERRACOTTA);
        }
        people(b, h, 7, 1, 7);
    }

    /** Tour de huit étages à bandes de couleur, loggias au sud, local technique et antenne. */
    private static void tower(B b, int theme, double h) {
        Block stripe = Arch.pick(new Block[]{Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.GREEN_TERRACOTTA}, theme, h);
        Arch.ground(b, Blocks.SNOW_BLOCK, 40);
        int floors = 7 + (int) (h * 2);
        Arch.body(b, 3, 2, 12, 12, 0, floors, 4, Blocks.WHITE_CONCRETE, Blocks.SMOOTH_STONE);
        for (int f = 0; f < floors; f++) {
            int y = f * 4;
            Arch.windows(b, 3, 2, 12, 12, y + 1, 1, 2, 3, Blocks.GLASS);
            if (f > 0) {
                b.fill(4, y, 13, 11, y, 13, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
                b.fill(4, y + 1, 13, 11, y + 1, 13, stripe);
                flat(b, y + 1, 2);
            }
        }
        for (int x : new int[]{3, 12}) {                                        // bandes verticales
            b.fill(x, 1, 2, x, floors * 4, 2, stripe);
            b.fill(x, 1, 12, x, floors * 4, 12, stripe);
        }
        Arch.entry(b, 7, 1, 2, Blocks.SPRUCE_DOOR);
        b.fill(5, 4, 1, 10, 4, 1, B.slab(Blocks.STONE_BRICK_SLAB, false));
        int top = floors * 4;
        b.walls(3, top + 1, 2, 12, top + 1, 12, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(6, top + 1, 5, 9, top + 2, 8, Blocks.GRAY_CONCRETE);
        Deco.antenna(b, 7, top + 3, 6, 3);
        people(b, h, 7, 1, 6);
    }

    /** Immeuble de brique à trois niveaux, grand toit à deux pans et cheminées. */
    private static void brick(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.RED_TERRACOTTA, Blocks.BRICKS}, theme, h);
        Block roof = theme % 2 == 0 ? Blocks.DEEPSLATE_TILE_STAIRS : Blocks.DARK_PRISMARINE_STAIRS;
        Arch.ground(b, Blocks.SNOW_BLOCK, 24);
        Arch.body(b, 2, 4, 13, 11, 0, 3, 4, wall, Blocks.SPRUCE_PLANKS);
        for (int f = 0; f < 3; f++) {
            Arch.windows(b, 2, 4, 13, 11, f * 4 + 1, 2, 2, 4, Blocks.GLASS);
            b.walls(2, f * 4 + 4, 4, 13, f * 4 + 4, 11, Blocks.SMOOTH_STONE);
            if (f > 0) {
                flat(b, f * 4 + 1, 4);
            }
        }
        Arch.entry(b, 7, 1, 4, Blocks.OAK_DOOR);
        b.fill(6, 3, 3, 9, 3, 3, B.slab(Blocks.BRICK_SLAB, false));
        Arch.gable(b, 2, 4, 13, 11, 13, roof, theme % 2 == 0 ? Blocks.DEEPSLATE_TILES : Blocks.DARK_PRISMARINE, wall);
        for (int x : new int[]{4, 11}) {
            b.fill(x, 14, 6, x, 19, 6, Blocks.BRICKS);
            b.set(x, 20, 6, Blocks.CAMPFIRE);
        }
        people(b, h, 7, 1, 7);
    }

    /** Deux izbas en rondins avec volets colorés, palissade, tas de bois et puits. */
    private static void izbas(B b, int theme, double h) {
        Block log = theme % 2 == 0 ? Blocks.SPRUCE_LOG : Blocks.DARK_OAK_LOG;
        Block shutter = Arch.pick(new Block[]{Blocks.WARPED_TRAPDOOR, Blocks.CRIMSON_TRAPDOOR, Blocks.BIRCH_TRAPDOOR}, theme, h);
        Arch.ground(b, Blocks.SNOW_BLOCK, 14);
        for (int x0 : new int[]{1, 9}) {
            int x1 = x0 + 5;
            Arch.body(b, x0, 5, x1, 10, 0, 1, 4, Blocks.SPRUCE_PLANKS, Blocks.OAK_PLANKS);
            for (int[] c : new int[][]{{x0, 5}, {x1, 5}, {x0, 10}, {x1, 10}}) {
                b.fill(c[0], 0, c[1], c[0], 3, c[1], log);
            }
            b.fill(x0 + 1, 2, 5, x0 + 1, 2, 5, Blocks.GLASS);
            b.set(x0 + 1, 2, 4, B.facing(shutter, Direction.NORTH).setValue(BlockStateProperties.OPEN, true));
            Deco.door(b, x0 + 3, 1, 5, Direction.NORTH, Blocks.SPRUCE_DOOR);
            b.fill(x0 + 2, 2, 10, x0 + 3, 2, 10, Blocks.GLASS);
            Arch.gable(b, x0, 5, x1, 10, 5, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_PLANKS);
            b.set(x0 + 1, 1, 9, Blocks.FURNACE);
            Deco.bed(b, x0 + 4, 1, 8, Direction.SOUTH, Blocks.RED_BED);
            b.chest(x0 + 1, 1, 6, Direction.EAST, "city_house", false);
        }
        b.fill(0, 0, 1, 15, 0, 1, Blocks.SPRUCE_FENCE);
        b.fill(7, 0, 1, 8, 0, 1, Blocks.AIR.defaultBlockState());
        b.fill(2, 0, 13, 5, 1, 13, Blocks.OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
        b.set(11, 0, 13, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(11, 1, 13, Blocks.SPRUCE_FENCE);
        b.set(11, 2, 13, Blocks.SPRUCE_SLAB);
        CityGen.tree(b, 13, 13, 5);
        b.bot(7, 0, 7, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
    }

    /** Maison de la culture : portique à colonnes, fronton, bannières et salle de spectacle. */
    private static void culture(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.SMOOTH_SANDSTONE, Blocks.WHITE_CONCRETE, Blocks.PINK_TERRACOTTA}, theme, h);
        Arch.ground(b, Blocks.SNOW_BLOCK, 20);
        b.fill(1, 0, 1, 14, 0, 14, Blocks.SMOOTH_STONE);
        Arch.body(b, 2, 5, 13, 14, 0, 1, 9, wall, Blocks.POLISHED_ANDESITE);
        for (int x : new int[]{2, 5, 10, 13}) {
            b.fill(x, 1, 2, x, 7, 2, Blocks.QUARTZ_PILLAR);
        }
        b.fill(1, 8, 1, 14, 8, 5, Blocks.SMOOTH_QUARTZ);
        for (int k = 0; k < 5; k++) {                                            // fronton triangulaire
            b.fill(2 + k, 9 + k, 2, 13 - k, 9 + k, 3, wall);
            b.set(1 + k, 9 + k, 2, B.stairs(Blocks.QUARTZ_STAIRS, Direction.EAST));
            b.set(14 - k, 9 + k, 2, B.stairs(Blocks.QUARTZ_STAIRS, Direction.WEST));
        }
        b.set(7, 10, 1, Blocks.RED_GLAZED_TERRACOTTA);
        b.set(8, 10, 1, Blocks.RED_GLAZED_TERRACOTTA);
        Arch.entry(b, 7, 1, 5, Blocks.DARK_OAK_DOOR);
        for (int x : new int[]{4, 11}) {
            b.fill(x, 3, 4, x, 6, 4, Blocks.RED_WOOL);
            b.fill(x, 2, 14, x, 6, 14, Blocks.GLASS);
        }
        b.fill(3, 1, 12, 12, 1, 13, Blocks.DARK_OAK_PLANKS);                     // scène et rideaux
        b.fill(3, 2, 13, 4, 6, 13, Blocks.RED_WOOL);
        b.fill(11, 2, 13, 12, 6, 13, Blocks.RED_WOOL);
        for (int z = 7; z <= 10; z++) {
            for (int x : new int[]{3, 4, 5, 10, 11, 12}) {
                if (z % 2 == 1) {
                    b.set(x, 1, z, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
                }
            }
        }
        ScenarioBuildings.sign(b, 8, 3, 4, Direction.NORTH, "", "ДОМ КУЛЬТУРЫ", "Maison de", "la culture");
        b.bot(7, 1, 9, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
    }

    /** Magasin d'État : grandes vitrines, enseigne, comptoir et rayonnages. */
    private static void shop(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.LIGHT_GRAY_CONCRETE, Blocks.CYAN_TERRACOTTA, Blocks.BRICKS, Blocks.GREEN_TERRACOTTA}, theme, h);
        String[] names = {"ГАСТРОНОМ", "АПТЕКА", "УНИВЕРМАГ", "ХЛЕБ"};
        Arch.ground(b, Blocks.SNOW_BLOCK, 12);
        Arch.body(b, 1, 3, 14, 12, 0, 1, 5, wall, Blocks.SMOOTH_STONE);
        b.fill(2, 1, 3, 5, 3, 3, Blocks.GLASS);
        b.fill(10, 1, 3, 13, 3, 3, Blocks.GLASS);
        Arch.entry(b, 7, 1, 3, Blocks.SPRUCE_DOOR);
        b.fill(1, 4, 2, 14, 4, 2, B.slab(Blocks.BRICK_SLAB, false));
        b.walls(1, 6, 3, 14, 6, 12, Blocks.SMOOTH_STONE_SLAB);
        ScenarioBuildings.sign(b, 8, 3, 2, Direction.NORTH, "", names[Math.floorMod(theme + (int) (h * 100), names.length)]);
        b.fill(3, 1, 9, 9, 1, 9, B.slab(Blocks.SPRUCE_SLAB, true));
        CityGen.cashRegister(b, 8, 2, 9, Direction.NORTH);
        CityGen.shopkeeper(b, 6, 1, 10);
        for (int x = 2; x <= 13; x += 2) {
            b.set(x, 1, 11, Blocks.BARREL);
            b.set(x, 2, 11, Blocks.BOOKSHELF);
        }
        Arch.put(b, "canned_goods_shelf", 2, 1, 6, Direction.EAST);
        Arch.put(b, "cabbage_barrel", 13, 1, 6, Direction.WEST);
        b.chest(13, 1, 10, Direction.WEST, "city_house", true);
    }

    /** École en U sur deux niveaux, cour et mât. */
    private static void school(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.YELLOW_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA}, theme, h);
        Arch.ground(b, Blocks.SNOW_BLOCK, 16);
        b.fill(5, -1, 0, 10, -1, 8, Blocks.STONE_BRICKS);
        for (int[] w : new int[][]{{1, 1, 4, 8}, {11, 1, 14, 8}, {1, 9, 14, 14}}) {
            Arch.body(b, w[0], w[1], w[2], w[3], 0, 2, 4, wall, Blocks.OAK_PLANKS);
            for (int f = 0; f < 2; f++) {
                Arch.windows(b, w[0], w[1], w[2], w[3], f * 4 + 1, 1, 2, 2, Blocks.GLASS);
            }
            b.walls(w[0], 9, w[1], w[2], 9, w[3], Blocks.STONE_BRICK_SLAB);
        }
        Arch.entry(b, 7, 1, 9, Blocks.SPRUCE_DOOR);
        for (int x = 3; x <= 12; x += 3) {
            Deco.desk(b, x, 5, 11, Direction.SOUTH);
        }
        b.fill(5, 6, 13, 10, 7, 13, Blocks.GREEN_CONCRETE);                      // tableau noir
        b.fill(8, 0, 3, 8, 8, 3, Blocks.IRON_BARS);
        b.fill(9, 7, 3, 11, 8, 3, Blocks.RED_WOOL);
        ScenarioBuildings.sign(b, 9, 3, 8, Direction.NORTH, "", "ШКОЛА", "École");
        b.chest(2, 1, 12, Direction.EAST, "city_house", false);
        b.bot(7, 0, 5, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
    }

    /** Cour d'immeubles : rangée de garages en tôle, balançoire, bancs, arbres et kiosque. */
    private static void yard(B b, int theme, double h) {
        Block metal = Arch.pick(new Block[]{Blocks.GRAY_CONCRETE, Blocks.GREEN_TERRACOTTA, Blocks.CYAN_TERRACOTTA, Blocks.BROWN_CONCRETE}, theme, h);
        Arch.ground(b, Blocks.SNOW_BLOCK, 10);
        b.fill(0, -1, 9, 15, -1, 15, Blocks.GRAVEL);
        for (int x = 0; x <= 12; x += 4) {
            b.walls(x, 0, 11, x + 3, 3, 15, (x % 8 == 0 ? metal : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState());
            b.fill(x, 4, 11, x + 3, 4, 15, Blocks.SMOOTH_STONE_SLAB);
            b.fill(x + 1, 0, 11, x + 2, 2, 11, Blocks.IRON_BARS);
            if ((x + theme) % 8 == 0) {
                b.chest(x + 1, 0, 14, Direction.NORTH, "city_house", true);
            }
        }
        for (int x : new int[]{2, 6}) {                                          // balançoire
            b.fill(x, 0, 4, x, 3, 4, Blocks.SPRUCE_FENCE);
        }
        b.fill(2, 4, 4, 6, 4, 4, Blocks.SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        for (int x : new int[]{3, 5}) {
            b.fill(x, 2, 4, x, 3, 4, Blocks.CHAIN);
            b.set(x, 1, 4, B.slab(Blocks.SPRUCE_SLAB, false));
        }
        CityGen.tree(b, 12, 3, 5);
        CityGen.tree(b, 12, 8, 4);
        Deco.bench(b, 8, 0, 6, Direction.WEST);
        Deco.lampPost(b, 1, 0, 1, Direction.EAST);
        if (h < 0.5) {
            Deco.kiosk(b, 8, 0, 1);
        }
        b.bot(5, 0, 7, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
    }
}
