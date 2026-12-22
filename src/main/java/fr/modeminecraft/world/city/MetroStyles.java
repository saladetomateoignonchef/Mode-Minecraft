package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Styles de la métropole : maisons de ville, villa, pavillon, loft, gradins, tour de verre ronde, art déco, église, caserne, etc. */
final class MetroStyles {
    private MetroStyles() {}

    static boolean build(B b, String type, int above, int theme, double h) {
        switch (type) {
            case "brownstone" -> brownstone(b, theme, h);
            case "villa" -> villa(b, theme, h);
            case "cottage" -> cottage(b, theme, h);
            case "loft" -> loft(b, theme, h);
            case "terraces" -> terraces(b, theme, h);
            case "glass_round" -> glassRound(b, above - 4, theme, h);
            case "artdeco" -> artDeco(b, above - 6, theme, h);
            case "church" -> church(b, theme, h);
            case "firehouse" -> firehouse(b, theme, h);
            case "library" -> library(b, theme, h);
            case "cinema" -> cinema(b, theme, h);
            case "diner" -> diner(b, theme, h);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static void civilian(B b, int x, int y, int z) {
        b.bot(x, y, z, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
    }

    private static void home(B b, int x, int y, int z) {
        Deco.bed(b, x, y, z, Direction.SOUTH, Blocks.RED_BED);
        b.chest(x + 1, y, z, Direction.SOUTH, "city_house", false);
    }

    /** Trois maisons mitoyennes étroites, perrons et corniches, chacune de sa couleur. */
    private static void brownstone(B b, int theme, double h) {
        Block[] walls = {Blocks.BRICKS, Blocks.BROWN_TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.RED_TERRACOTTA,
                Blocks.YELLOW_TERRACOTTA};
        Arch.ground(b, Blocks.SMOOTH_STONE, 20);
        for (int i = 0; i < 3; i++) {
            int x0 = 1 + i * 5, x1 = x0 + 3 + (i == 2 ? 0 : 1);
            Block wall = walls[Math.floorMod(theme + i * 2 + (int) (h * 50), walls.length)];
            int floors = 3 + (i + theme) % 2;
            Arch.body(b, x0, 4, x1, 12, 0, floors, 4, wall, Blocks.SPRUCE_PLANKS);
            for (int f = 0; f < floors; f++) {
                b.fill(x0 + 1, f * 4 + 1, 4, x0 + 2, f * 4 + 2, 4, Blocks.GLASS);
                b.fill(x0 + 1, f * 4 + 1, 12, x0 + 2, f * 4 + 2, 12, Blocks.GLASS);
                if (f > 0) {
                    b.fill(x0 + 1, f * 4, 3, x0 + 2, f * 4, 3, B.slab(Blocks.STONE_BRICK_SLAB, true));
                    home(b, x0 + 1, f * 4 + 1, 9);
                }
            }
            Deco.door(b, x0 + 1, 1, 4, Direction.NORTH, Blocks.DARK_OAK_DOOR);
            b.set(x0 + 1, 0, 3, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
            b.walls(x0, floors * 4 + 1, 4, x1, floors * 4 + 1, 12, Blocks.SMOOTH_STONE_SLAB);
        }
        civilian(b, 7, 0, 1);
    }

    /** Villa moderne : grandes baies, toit plat débordant, terrasse et piscine. */
    private static void villa(B b, int theme, double h) {
        Block accent = Arch.pick(new Block[]{Blocks.DARK_OAK_PLANKS, Blocks.GRAY_CONCRETE, Blocks.STRIPPED_SPRUCE_WOOD, Blocks.BLACK_CONCRETE}, theme, h);
        Arch.ground(b, Blocks.GRASS_BLOCK, 12);
        Arch.body(b, 2, 7, 13, 14, 0, 1, 4, Blocks.WHITE_CONCRETE, Blocks.SPRUCE_PLANKS);
        b.fill(3, 1, 7, 9, 3, 7, Blocks.GLASS);
        b.fill(2, 1, 9, 2, 3, 12, Blocks.GLASS);
        Arch.entry(b, 10, 1, 7, Blocks.DARK_OAK_DOOR);
        Arch.body(b, 6, 9, 14, 14, 4, 1, 4, accent, Blocks.SPRUCE_PLANKS);
        b.fill(7, 5, 9, 13, 7, 9, Blocks.GLASS);
        b.fill(1, 4, 6, 14, 4, 8, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        b.fill(2, 5, 8, 5, 5, 8, Blocks.IRON_BARS);
        b.fill(5, 8, 8, 15, 8, 15, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        b.fill(2, -1, 1, 8, -1, 5, Blocks.SMOOTH_QUARTZ);
        b.fill(3, -2, 2, 7, -2, 4, Blocks.PRISMARINE_BRICKS);
        b.fill(3, -1, 2, 7, -1, 4, Blocks.WATER);
        Arch.put(b, "sofa", 4, 1, 12, Direction.NORTH);
        Arch.put(b, "tv_set", 4, 1, 9, Direction.SOUTH);
        Arch.put(b, "floor_plant", 12, 1, 13, Direction.NORTH);
        home(b, 11, 5, 11);
        b.vehicle(13, 0, 3, fr.modeminecraft.entity.VehicleEntity.Type.SEDAN, 0);
        CityGen.tree(b, 1, 14, 5);
        civilian(b, 9, 0, 3);
    }

    /** Pavillon de banlieue : toit pentu, véranda, garage et clôture blanche. */
    private static void cottage(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.BIRCH_PLANKS, Blocks.WHITE_CONCRETE, Blocks.LIGHT_BLUE_TERRACOTTA, Blocks.OAK_PLANKS,
                Blocks.PINK_TERRACOTTA}, theme, h);
        Block roof = Arch.pick(new Block[]{Blocks.BRICK_STAIRS, Blocks.DARK_OAK_STAIRS, Blocks.DEEPSLATE_TILE_STAIRS}, theme / 2, h);
        Block roofFill = roof == Blocks.BRICK_STAIRS ? Blocks.BRICKS : roof == Blocks.DARK_OAK_STAIRS ? Blocks.DARK_OAK_PLANKS : Blocks.DEEPSLATE_TILES;
        Arch.ground(b, Blocks.GRASS_BLOCK, 14);
        Arch.body(b, 2, 6, 9, 12, 0, 1, 5, wall, Blocks.OAK_PLANKS);
        b.fill(3, 2, 6, 4, 3, 6, Blocks.GLASS);
        b.fill(2, 2, 8, 2, 3, 10, Blocks.GLASS);
        Deco.door(b, 7, 1, 6, Direction.NORTH, Blocks.OAK_DOOR);
        Arch.gable(b, 2, 6, 9, 12, 6, roof, roofFill, wall);
        for (int x : new int[]{2, 9}) {
            b.fill(x, 0, 4, x, 3, 4, Blocks.OAK_FENCE);
        }
        b.fill(2, 4, 4, 9, 4, 5, B.slab(Blocks.OAK_SLAB, false));
        b.walls(10, 0, 8, 14, 3, 13, wall.defaultBlockState());                  // garage
        b.fill(11, 0, 8, 13, 2, 8, Blocks.AIR.defaultBlockState());
        b.fill(10, 4, 8, 14, 4, 13, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        b.fill(11, -1, 0, 13, -1, 13, Blocks.GRAY_CONCRETE);
        b.vehicle(12, 0, 10, fr.modeminecraft.entity.VehicleEntity.Type.SEDAN, 180);
        b.fill(0, 0, 0, 10, 0, 0, Blocks.BIRCH_FENCE);
        b.fill(6, 0, 0, 8, 0, 0, Blocks.AIR.defaultBlockState());
        b.set(1, 0, 3, Blocks.ROSE_BUSH);
        b.set(3, 0, 2, Blocks.PEONY);
        home(b, 3, 1, 10);
        Deco.kitchen(b, 3, 1, 7);
        civilian(b, 5, 0, 2);
    }

    /** Ancien atelier transformé en lofts : hautes fenêtres cintrées, escalier de secours et réservoir sur le toit. */
    private static void loft(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.BRICKS, Blocks.MUD_BRICKS, Blocks.NETHER_BRICKS, Blocks.GRANITE}, theme, h);
        Arch.ground(b, Blocks.SMOOTH_STONE, 28);
        Arch.body(b, 1, 3, 14, 13, 0, 4, 5, wall, Blocks.SPRUCE_PLANKS);
        for (int f = 0; f < 4; f++) {
            int y = f * 5;
            for (int x : new int[]{2, 6, 10}) {
                b.fill(x, y + 1, 3, x + 2, y + 3, 3, Blocks.GLASS);
                b.set(x + 1, y + 4, 3, Blocks.GLASS);
                b.fill(x, y + 1, 13, x + 2, y + 3, 13, Blocks.GLASS);
            }
            if (f > 0) {                                                        // passerelle de secours
                b.fill(2, y, 2, 13, y, 2, B.slab(Blocks.STONE_SLAB, true));
                b.fill(2, y + 1, 1, 13, y + 1, 1, Blocks.IRON_BARS);
                home(b, 3, y + 1, 9);
                Arch.put(b, "coffee_table", 9, y + 1, 8, Direction.NORTH);
            }
        }
        Arch.entry(b, 7, 1, 3, Blocks.IRON_DOOR);
        b.set(6, 2, 2, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        b.set(6, 2, 4, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        b.walls(1, 21, 3, 14, 21, 13, wall.defaultBlockState());
        for (int[] c : new int[][]{{9, 7}, {12, 7}, {9, 10}, {12, 10}}) {
            b.fill(c[0], 21, c[1], c[0], 22, c[1], Blocks.SPRUCE_FENCE);
        }
        b.fill(9, 23, 7, 12, 26, 10, Blocks.SPRUCE_PLANKS);
        b.fill(9, 27, 7, 12, 27, 10, B.slab(Blocks.DARK_OAK_SLAB, false));
        civilian(b, 7, 1, 7);
    }

    /** Immeuble en gradins avec toits-jardins. */
    private static void terraces(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.WHITE_CONCRETE, Blocks.SMOOTH_SANDSTONE, Blocks.LIGHT_GRAY_CONCRETE, Blocks.WHITE_TERRACOTTA}, theme, h);
        Arch.ground(b, Blocks.SMOOTH_STONE, 28);
        for (int level = 0; level < 4; level++) {
            int y = level * 5, z0 = 2 + level * 3;
            Arch.body(b, 1, z0, 14, 14, y, 1, 5, wall, Blocks.OAK_PLANKS);
            b.fill(3, y + 1, z0, 12, y + 3, z0, Blocks.GLASS);
            if (level > 0) {
                b.fill(2, y, z0 - 2, 13, y, z0 - 1, Blocks.GRASS_BLOCK);
                b.fill(1, y + 1, z0 - 3, 14, y + 1, z0 - 3, Blocks.IRON_BARS);
                b.set(3, y + 1, z0 - 1, Blocks.FLOWERING_AZALEA);
                b.set(12, y + 1, z0 - 1, Blocks.AZALEA);
            }
            if (level > 0 && level < 3) {
                home(b, 3, y + 1, 12);
            }
        }
        Arch.entry(b, 7, 1, 2, Blocks.BIRCH_DOOR);
        b.fill(13, 1, 13, 13, 16, 13, B.facing(Blocks.LADDER, Direction.WEST));
        civilian(b, 7, 1, 8);
    }

    /** Tour de bureaux cylindrique en verre teinté, anneaux d'étage et couronne. */
    private static void glassRound(B b, int height, int theme, double h) {
        Block glass = Arch.pick(new Block[]{Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.CYAN_STAINED_GLASS, Blocks.GREEN_STAINED_GLASS,
                Blocks.GRAY_STAINED_GLASS}, theme, h);
        int floors = Math.max(4, height / 4), top = floors * 4;
        Arch.ground(b, Blocks.SMOOTH_STONE, top + 10);
        for (int f = 0; f < floors; f++) {
            int y = f * 4;
            Arch.disc(b, 7, 7, 6, y, Blocks.SMOOTH_STONE);
            Arch.ring(b, 7, 7, 6, y, y, Blocks.WHITE_CONCRETE.defaultBlockState());
            Arch.ring(b, 7, 7, 6, y + 1, y + 3, glass.defaultBlockState());
            b.set(4, y + 3, 7, Blocks.SEA_LANTERN);
            b.set(10, y + 3, 7, Blocks.SEA_LANTERN);
            if (f > 0) {
                Deco.desk(b, 5, y + 1, 5, Direction.SOUTH);
                Deco.desk(b, 9, y + 1, 9, Direction.NORTH);
            }
        }
        b.fill(7, 1, 8, 7, top - 4, 8, B.facing(Blocks.LADDER, Direction.NORTH));
        b.fill(7, 1, 9, 7, top, 9, Blocks.STONE_BRICKS);
        b.fill(6, 1, 1, 8, 3, 2, Blocks.AIR.defaultBlockState());
        Arch.disc(b, 7, 7, 6, top, Blocks.WHITE_CONCRETE);
        Arch.ring(b, 7, 7, 4, top + 1, top + 3, Blocks.IRON_BARS.defaultBlockState());
        Arch.ring(b, 7, 7, 4, top + 4, top + 4, Blocks.SEA_LANTERN.defaultBlockState());
        b.chest(5, top - 3, 9, Direction.NORTH, "city_office", true);
        civilian(b, 7, 1, 5);
    }

    /** Gratte-ciel art déco : retraits successifs, nervures verticales et flèche. */
    private static void artDeco(B b, int height, int theme, double h) {
        Block stone = Arch.pick(new Block[]{Blocks.SMOOTH_SANDSTONE, Blocks.STONE_BRICKS, Blocks.WHITE_TERRACOTTA, Blocks.TERRACOTTA}, theme, h);
        int floors = Math.max(9, height / 4);
        Arch.ground(b, Blocks.SMOOTH_STONE, floors * 4 + 12);
        int[] inset = new int[floors];
        for (int f = 0; f < floors; f++) {
            inset[f] = f < floors / 2 ? 1 : f < floors * 3 / 4 ? 2 : 4;
        }
        for (int f = 0; f < floors; f++) {
            int y = f * 4, a = inset[f], c = 15 - a;
            Arch.body(b, a, a, c, c, y, 1, 4, stone, Blocks.DARK_OAK_PLANKS);
            for (int i = a + 2; i <= c - 2; i += 2) {                             // nervures : une fenêtre étroite sur deux
                b.fill(i, y + 1, a, i, y + 3, a, Blocks.GLASS);
                b.fill(i, y + 1, c, i, y + 3, c, Blocks.GLASS);
                b.fill(a, y + 1, i, a, y + 3, i, Blocks.GLASS);
                b.fill(c, y + 1, i, c, y + 3, i, Blocks.GLASS);
            }
            if (f > 0 && inset[f - 1] != a) {
                b.walls(inset[f - 1], y + 1, inset[f - 1], 15 - inset[f - 1], y + 1, 15 - inset[f - 1], Blocks.CUT_SANDSTONE_SLAB);
            }
            if (f > 0 && f % 2 == 0) {
                Deco.desk(b, 6, y + 1, 6, Direction.SOUTH);
                b.chest(9, y + 1, 9, Direction.NORTH, "city_office", true);
            }
        }
        b.fill(8, 1, 8, 8, floors * 4 - 4, 8, B.facing(Blocks.LADDER, Direction.NORTH));
        b.fill(8, 1, 9, 8, floors * 4 - 1, 9, stone);
        Arch.entry(b, 7, 1, 1, Blocks.DARK_OAK_DOOR);
        b.fill(5, 4, 0, 10, 4, 0, Blocks.GOLD_BLOCK);
        int top = floors * 4;
        b.fill(6, top + 1, 6, 9, top + 3, 9, stone);
        b.fill(7, top + 4, 7, 8, top + 5, 8, Blocks.GOLD_BLOCK);
        b.fill(7, top + 6, 7, 7, top + 9, 7, Blocks.LIGHTNING_ROD);
        civilian(b, 7, 1, 5);
    }

    /** Église blanche à clocher, bancs et vitraux. */
    private static void church(B b, int theme, double h) {
        Block wall = theme % 2 == 0 ? Blocks.WHITE_CONCRETE : Blocks.STONE_BRICKS;
        Arch.ground(b, Blocks.GRASS_BLOCK, 28);
        b.fill(6, -1, 0, 9, -1, 4, Blocks.GRAVEL);
        Arch.body(b, 4, 5, 11, 14, 0, 1, 7, wall, Blocks.SPRUCE_PLANKS);
        Block[] glass = {Blocks.RED_STAINED_GLASS, Blocks.BLUE_STAINED_GLASS, Blocks.YELLOW_STAINED_GLASS};
        for (int z = 7, i = 0; z <= 12; z += 2, i++) {
            b.fill(4, 2, z, 4, 5, z, glass[i % 3]);
            b.fill(11, 2, z, 11, 5, z, glass[(i + 1) % 3]);
        }
        Arch.gable90(b, 4, 5, 11, 14, 8, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS, wall);
        Arch.body(b, 6, 2, 9, 5, 0, 3, 5, wall, Blocks.SPRUCE_PLANKS);
        b.fill(7, 1, 5, 8, 3, 5, Blocks.AIR.defaultBlockState());
        Arch.entry(b, 7, 1, 2, Blocks.DARK_OAK_DOOR);
        b.fill(7, 11, 2, 8, 13, 2, Blocks.AIR.defaultBlockState());
        b.set(7, 13, 3, Blocks.BELL);
        Arch.hip(b, 6, 2, 9, 5, 16, 3, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_PLANKS);
        b.fill(7, 19, 3, 7, 22, 3, Blocks.GOLD_BLOCK);
        b.set(6, 21, 3, Blocks.GOLD_BLOCK);
        b.set(8, 21, 3, Blocks.GOLD_BLOCK);
        for (int z = 7; z <= 11; z += 2) {
            for (int x : new int[]{5, 6, 9, 10}) {
                b.set(x, 1, z, B.stairs(Blocks.OAK_STAIRS, Direction.NORTH));
            }
        }
        b.fill(7, 1, 13, 8, 1, 13, Blocks.QUARTZ_BLOCK);
        b.set(7, 2, 13, Blocks.CANDLE);
        civilian(b, 7, 1, 9);
    }

    /** Caserne de pompiers : trois grandes portes, tour de séchage et camion. */
    private static void firehouse(B b, int theme, double h) {
        Arch.ground(b, Blocks.SMOOTH_STONE, 20);
        Block wall = theme % 2 == 0 ? Blocks.BRICKS : Blocks.RED_CONCRETE;
        Arch.body(b, 1, 5, 14, 14, 0, 2, 5, wall, Blocks.SMOOTH_STONE);
        for (int x : new int[]{2, 6, 10}) {
            b.fill(x, 1, 5, x + 2, 3, 5, Blocks.AIR.defaultBlockState());
            b.fill(x, 4, 5, x + 2, 4, 5, Blocks.IRON_BLOCK);
            b.fill(x, 6, 5, x + 2, 8, 5, Blocks.GLASS);
        }
        b.walls(1, 11, 5, 14, 11, 14, Blocks.SMOOTH_STONE_SLAB);
        b.walls(11, 11, 11, 14, 17, 14, wall.defaultBlockState());
        b.fill(11, 18, 11, 14, 18, 14, B.slab(Blocks.BRICK_SLAB, false));
        b.fill(12, 15, 11, 13, 16, 11, Blocks.GLASS);
        b.fill(8, 1, 9, 8, 9, 9, Blocks.IRON_BARS);                              // perche
        ScenarioBuildings.sign(b, 9, 4, 4, Direction.NORTH, "", "FIRE DEPT.", "Pompiers");
        for (int x = 3; x <= 11; x += 4) {
            home(b, x, 6, 11);
        }
        Deco.extinguisher(b, 2, 1, 13);
        Deco.hydrant(b, 0, 0, 2);
        civilian(b, 7, 1, 10);
    }

    /** Bibliothèque : façade à colonnes, rayonnages sur deux niveaux et coupole de verre. */
    private static void library(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.STONE_BRICKS, Blocks.SMOOTH_SANDSTONE, Blocks.QUARTZ_BRICKS}, theme, h);
        Arch.ground(b, Blocks.SMOOTH_STONE, 18);
        Arch.body(b, 2, 4, 13, 14, 0, 2, 5, wall, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[]{2, 5, 10, 13}) {
            b.fill(x, 0, 2, x, 8, 2, Blocks.QUARTZ_PILLAR);
        }
        b.fill(1, 9, 1, 14, 10, 4, wall);
        for (int f = 0; f < 2; f++) {
            Arch.windows(b, 2, 4, 13, 14, f * 5 + 2, 1, 2, 3, Blocks.GLASS);
            for (int z = 8; z <= 12; z += 2) {
                b.fill(3, f * 5 + 1, z, 5, f * 5 + 2, z, Blocks.BOOKSHELF);
                b.fill(10, f * 5 + 1, z, 11, f * 5 + 2, z, Blocks.BOOKSHELF);
            }
        }
        Arch.entry(b, 7, 1, 4, Blocks.DARK_OAK_DOOR);
        b.set(7, 1, 11, Blocks.LECTERN);
        Arch.dome(b, 7, 11, 9, 4, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.fill(5, 10, 7, 9, 10, 11, Blocks.AIR.defaultBlockState());
        ScenarioBuildings.sign(b, 6, 3, 3, Direction.NORTH, "", "LIBRARY", "Bibliothèque");
        b.chest(11, 6, 13, Direction.NORTH, "city_office", true);
        civilian(b, 7, 1, 8);
    }

    /** Cinéma : marquise lumineuse, affiches, salle et écran. */
    private static void cinema(B b, int theme, double h) {
        Block wall = Arch.pick(new Block[]{Blocks.RED_TERRACOTTA, Blocks.BLUE_TERRACOTTA, Blocks.PURPLE_TERRACOTTA, Blocks.BLACK_TERRACOTTA}, theme, h);
        Arch.ground(b, Blocks.SMOOTH_STONE, 16);
        Arch.body(b, 1, 3, 14, 14, 0, 1, 9, wall, Blocks.BLACK_CONCRETE);
        Arch.entry(b, 7, 1, 3, Blocks.DARK_OAK_DOOR);
        b.fill(3, 4, 1, 12, 4, 2, Blocks.GOLD_BLOCK);
        for (int x = 3; x <= 12; x += 3) {
            b.set(x, 3, 1, Blocks.SEA_LANTERN);
        }
        b.fill(4, 5, 2, 11, 7, 2, Blocks.WHITE_CONCRETE);
        ScenarioBuildings.sign(b, 7, 6, 1, Direction.NORTH, "", "CINEMA", "★ ★ ★");
        b.fill(2, 1, 2, 4, 3, 2, Blocks.BLUE_GLAZED_TERRACOTTA);                 // affiches
        b.fill(11, 1, 2, 13, 3, 2, Blocks.ORANGE_GLAZED_TERRACOTTA);
        b.fill(3, 2, 13, 12, 7, 13, Blocks.WHITE_CONCRETE);                      // écran
        for (int z = 6; z <= 10; z += 2) {
            for (int x = 3; x <= 12; x++) {
                if (x != 7 && x != 8) {
                    b.set(x, 1, z, B.stairs(Blocks.CRIMSON_STAIRS, Direction.NORTH));
                }
            }
        }
        civilian(b, 8, 1, 7);
    }

    /** Diner chromé au bord d'un parking : banquettes, comptoir et enseigne sur mât. */
    private static void diner(B b, int theme, double h) {
        Block trim = Arch.pick(new Block[]{Blocks.RED_CONCRETE, Blocks.CYAN_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.PINK_CONCRETE}, theme, h);
        Arch.ground(b, Blocks.GRAY_CONCRETE, 16);
        Arch.body(b, 1, 7, 14, 13, 0, 1, 4, Blocks.IRON_BLOCK, Blocks.WHITE_CONCRETE);
        b.fill(2, 2, 7, 13, 2, 7, Blocks.GLASS);
        b.walls(1, 1, 7, 14, 1, 13, trim.defaultBlockState());
        b.walls(1, 5, 7, 14, 5, 13, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        Arch.entry(b, 7, 1, 7, Blocks.IRON_DOOR);
        b.set(6, 2, 6, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        b.set(9, 2, 8, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        for (int x = 2; x <= 12; x += 5) {
            b.set(x, 1, 9, B.stairs(Blocks.CRIMSON_STAIRS, Direction.WEST));
            b.set(x + 1, 1, 9, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
            b.set(x + 2, 1, 9, B.stairs(Blocks.CRIMSON_STAIRS, Direction.EAST));
        }
        b.fill(3, 1, 11, 11, 1, 11, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
        CityGen.cashRegister(b, 10, 2, 11, Direction.NORTH);
        CityGen.shopkeeper(b, 7, 1, 12);
        b.fill(13, 0, 2, 13, 9, 2, Blocks.IRON_BARS);
        b.fill(11, 10, 2, 14, 12, 2, trim);
        ScenarioBuildings.sign(b, 12, 11, 1, Direction.NORTH, "", "DINER", "open 24/7");
        for (int x = 2; x <= 10; x += 4) {
            b.fill(x, -1, 1, x, -1, 5, Blocks.WHITE_CONCRETE);
        }
        b.vehicle(4, 0, 3, fr.modeminecraft.entity.VehicleEntity.Type.SEDAN, 0);
        b.chest(13, 1, 12, Direction.WEST, "city_house", true);
    }
}
