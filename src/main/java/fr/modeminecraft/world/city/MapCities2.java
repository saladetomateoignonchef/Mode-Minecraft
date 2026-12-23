package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static fr.modeminecraft.world.city.Shapes.s;

/**
 * Lieux de la carte « Guerre froide » : western et Route 66, raffinerie géante, mine à ciel ouvert, château rebelle
 * (lot 5) et station scientifique polaire (lot 6).
 */
final class MapCities2 {
    private MapCities2() {}

    private static boolean in(int dx, int dz, int x0, int z0, int x1, int z1) {
        return dx >= x0 && dx <= x1 && dz >= z0 && dz <= z1;
    }

    private static CityLayout.Plot multi(String type, int above, int below, int ax, int az, int w, int h) {
        return new CityLayout.Plot(type, above, below, ax, az, w, h);
    }

    static CityLayout.Plot plot(CityLayout layout, String variant, int rad, int dx, int dz) {
        int ring = Math.max(Math.abs(dx), Math.abs(dz));
        return switch (variant) {
            case "frontier" -> frontierPlot(rad, dx, dz);
            case "refinery" -> refineryPlot(layout, rad, dx, dz);
            case "mine" -> minePlot(rad, dx, dz);
            case "rebels" -> {
                if (ring <= 1) {
                    yield multi("m_keep", 44, 8, -1, -1, 3, 3);
                }
                yield ring == 3 ? CityLayout.Plot.of("m_rampart", 24, dx, dz) : ring == 2 ? CityLayout.Plot.of("m_bailey", 12, dx, dz) : null;
            }
            case "polar" -> {
                boolean evenX = Math.floorMod(dx, 2) == 0, evenZ = Math.floorMod(dz, 2) == 0;
                yield CityLayout.Plot.of(evenX && evenZ ? "m_module" : evenX || evenZ ? "m_passage" : "m_snow", 18, dx, dz);
            }
            default -> null;
        };
    }

    static boolean build(B b, CityLayout layout, CityLayout.Plot plot, String variant, int dx, int dz, int rad) {
        double h = layout.hash(dx, dz, 61);
        switch (plot.type()) {
            case "m_route66" -> route66(b, dx, h);
            case "m_motel" -> motel(b, h);
            case "m_diner" -> diner(b);
            case "m_gas" -> gas(b);
            case "m_junk" -> junkyard(b, h);
            case "m_church" -> church(b);
            case "m_smithy" -> smithy(b);
            case "m_boothill" -> cemetery(b);
            case "m_columns" -> columns(b, h);
            case "m_spheres" -> spheres(b);
            case "m_tank" -> bigTank(b, h);
            case "m_flares" -> flares(b);
            case "m_racks" -> racks(b, dx, dz);
            case "m_pit" -> pit(b, dx, dz, h);
            case "m_uranium" -> uraniumMine(b);
            case "m_coron" -> workerHouses(b, h);
            case "m_slag" -> slagHeap(b, h);
            case "m_keep" -> keep(b);
            case "m_rampart" -> rampart(b, dx, dz);
            case "m_bailey" -> bailey(b, h);
            case "m_module" -> module(b, dx, dz, h);
            case "m_passage" -> passage(b, dx, dz);
            case "m_snow" -> snowfield(b, h);
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ western 1880 et Route 66
    private static CityLayout.Plot frontierPlot(int rad, int dx, int dz) {
        if (dz == 4) {
            return CityLayout.Plot.of("m_route66", 16, dx, dz);
        }
        if (dz == 3 && Math.abs(dx) < rad) {
            String type = switch (Math.floorMod(dx, 4)) {
                case 0 -> "m_diner";
                case 2 -> "m_gas";
                default -> "m_motel";
            };
            return CityLayout.Plot.of(type, 18, dx, dz);
        }
        if (dz == 5 && Math.abs(dx) < rad) {
            return CityLayout.Plot.of("m_junk", 10, dx, dz);
        }
        if (dz == -3 && (dx == 0 || Math.abs(dx) == 3)) {
            return CityLayout.Plot.of(dx == 0 ? "m_church" : dx < 0 ? "m_smithy" : "m_boothill", 24, dx, dz);
        }
        return null;
    }

    private static void desert(B b, int clear) {
        b.ground(0, 0, 15, 15, s(Blocks.RED_SAND), s(Blocks.TERRACOTTA), clear);
    }

    private static void route66(B b, int dx, double h) {
        desert(b, 14);
        b.fill(0, -1, 3, 15, -1, 12, Blocks.GRAY_CONCRETE);
        b.fill(0, -1, 3, 15, -1, 3, Blocks.WHITE_CONCRETE);
        b.fill(0, -1, 12, 15, -1, 12, Blocks.WHITE_CONCRETE);
        for (int x = 1; x < 16; x += 5) {
            b.fill(x, -1, 7, x + 2, -1, 7, Blocks.YELLOW_CONCRETE);
            b.fill(x, -1, 8, x + 2, -1, 8, Blocks.YELLOW_CONCRETE);
        }
        // panneau géant « 66 »
        if (Math.floorMod(dx, 4) == 1) {
            b.fill(4, 0, 14, 4, 3, 14, Blocks.IRON_BARS);
            b.fill(12, 0, 14, 12, 3, 14, Blocks.IRON_BARS);
            b.fill(2, 4, 14, 14, 12, 14, Blocks.WHITE_CONCRETE);
            int[][] six = {{0, 0}, {1, 0}, {2, 0}, {0, 1}, {0, 2}, {1, 2}, {2, 2}, {0, 3}, {2, 3}, {0, 4}, {1, 4}, {2, 4}};
            for (int[] p : six) {
                b.set(4 + p[0], 10 - p[1], 14, Blocks.BLACK_CONCRETE);
                b.set(10 + p[0], 10 - p[1], 14, Blocks.BLACK_CONCRETE);
            }
        }
        if (h < 0.3) {
            b.vehicle(8, 0, h < 0.15 ? 5 : 10, VehicleEntity.Type.JEEP, h < 0.15 ? 90 : -90);
        }
        b.fill(2, 0, 1, 2, 5, 1, Blocks.SPRUCE_FENCE);
        b.fill(1, 5, 1, 3, 5, 1, Blocks.SPRUCE_FENCE);
    }

    private static void motel(B b, double h) {
        desert(b, 14);
        b.fill(0, -1, 10, 15, -1, 15, Blocks.GRAY_CONCRETE);
        Block wall = h < 0.5 ? Blocks.CYAN_TERRACOTTA : Blocks.PINK_TERRACOTTA;
        b.fill(0, 0, 1, 15, 4, 8, wall);
        b.fill(0, 5, 0, 15, 5, 9, Blocks.WHITE_CONCRETE);
        for (int x = 0; x < 16; x += 8) {
            b.fill(x + 1, 0, 2, x + 6, 3, 7, Blocks.AIR);
            b.fill(x + 2, 0, 8, x + 2, 1, 8, Blocks.AIR);
            b.fill(x + 4, 1, 8, x + 5, 2, 8, Blocks.GLASS);
            Deco.bed(b, x + 5, 0, 3, Direction.NORTH, Blocks.RED_BED);
            b.set(x + 1, 0, 3, Blocks.BARREL);
            b.set(x + 3, 3, 4, Shapes.hanging(Blocks.LANTERN));
            b.set(x + 2, 2, 9, Blocks.RED_WOOL);
        }
        // enseigne au néon
        b.fill(8, 6, 9, 8, 11, 9, Blocks.IRON_BARS);
        b.fill(5, 9, 9, 11, 11, 9, Blocks.RED_CONCRETE);
        for (int x = 6; x <= 10; x += 2) {
            b.set(x, 10, 10, Blocks.SEA_LANTERN);
        }
        if (h > 0.6) {
            b.bot(5, 0, 12, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        }
    }

    private static void diner(B b) {
        desert(b, 14);
        b.fill(1, -1, 1, 14, -1, 10, Blocks.WHITE_CONCRETE);
        for (int x = 2; x <= 13; x += 2) {
            for (int z = 2; z <= 9; z += 2) {
                b.set(x, -1, z, Blocks.RED_CONCRETE);
            }
        }
        b.walls(1, 0, 1, 14, 4, 10, Blocks.IRON_BLOCK.defaultBlockState());
        b.fill(2, 1, 10, 13, 2, 10, Blocks.GLASS);
        b.fill(7, 0, 10, 8, 2, 10, Blocks.AIR);
        b.fill(0, 5, 0, 15, 5, 11, Blocks.RED_CONCRETE);
        b.fill(1, 6, 1, 14, 6, 10, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        b.fill(2, 0, 4, 13, 0, 4, Blocks.SMOOTH_QUARTZ);
        b.fill(11, 0, 2, 13, 0, 2, Blocks.SMOKER);
        for (int x = 3; x <= 11; x += 2) {
            b.set(x, 0, 5, Blocks.OAK_FENCE);
            b.set(x, 1, 5, Blocks.RED_CARPET);
        }
        for (int x = 3; x <= 11; x += 4) {
            b.set(x, 0, 8, Blocks.OAK_FENCE);
            b.set(x, 1, 8, Blocks.WHITE_CARPET);
            b.set(x - 1, 0, 8, B.stairs(Blocks.RED_NETHER_BRICK_STAIRS, Direction.WEST));
            b.set(x + 1, 0, 8, B.stairs(Blocks.RED_NETHER_BRICK_STAIRS, Direction.EAST));
            b.set(x, 3, 6, Shapes.hanging(Blocks.LANTERN));
        }
        b.bot(7, 0, 3, Faction.TRADER, BotRole.COOK, 3);
        b.fill(14, 6, 11, 14, 10, 11, Blocks.IRON_BARS);
        b.fill(11, 9, 11, 13, 10, 11, Blocks.YELLOW_CONCRETE);
    }

    private static void gas(B b) {
        desert(b, 14);
        b.fill(0, -1, 6, 15, -1, 15, Blocks.GRAY_CONCRETE);
        b.walls(2, 0, 0, 13, 3, 5, Blocks.WHITE_CONCRETE.defaultBlockState());
        b.fill(2, 4, 0, 13, 4, 5, Blocks.RED_CONCRETE);
        b.fill(4, 1, 5, 6, 2, 5, Blocks.GLASS);
        b.fill(9, 0, 5, 10, 1, 5, Blocks.AIR);
        b.chest(3, 0, 1, Direction.SOUTH, "camp_supplies", false);
        b.fill(2, 4, 7, 13, 4, 13, Blocks.WHITE_CONCRETE);
        for (int x : new int[]{3, 12}) {
            b.fill(x, 0, 10, x, 3, 10, Blocks.IRON_BARS);
        }
        for (int x : new int[]{6, 9}) {
            b.set(x, 0, 10, Blocks.RED_CONCRETE);
            b.set(x, 1, 10, Blocks.OBSERVER);
        }
        b.bot(8, 0, 3, Faction.TRADER, BotRole.TRADER, 3);
    }

    private static void junkyard(B b, double h) {
        desert(b, 10);
        for (int i = 0; i < 4; i++) {
            int x = 1 + b.nextInt(10), z = 1 + b.nextInt(11);
            Block body = new Block[]{Blocks.RAW_COPPER_BLOCK, Blocks.CYAN_TERRACOTTA, Blocks.LIGHT_GRAY_TERRACOTTA, Blocks.BROWN_TERRACOTTA}[b.nextInt(4)];
            b.fill(x, 0, z, x + 4, 0, z + 1, body);
            b.fill(x + 1, 1, z, x + 2, 1, z + 1, body);
            b.set(x + 3, 1, z, Blocks.IRON_BARS);
            b.set(x, 0, z + 2, Blocks.POLISHED_BLACKSTONE_BUTTON);
        }
        Shapes.crates(b, 13, 0, 13);
        if (h < 0.2) {
            b.pair(8, 0, 8, Faction.GANG, 8);
        }
    }

    private static void church(B b) {
        desert(b, 26);
        b.walls(4, 0, 2, 11, 6, 13, Blocks.WHITE_CONCRETE.defaultBlockState());
        b.fill(4, -1, 2, 11, -1, 13, Blocks.SPRUCE_PLANKS);
        for (int i = 0; i < 4; i++) {
            b.fill(4 + i, 7 + i, 2, 4 + i, 7 + i, 13, Blocks.DARK_OAK_PLANKS);
            b.fill(11 - i, 7 + i, 2, 11 - i, 7 + i, 13, Blocks.DARK_OAK_PLANKS);
        }
        b.fill(7, 0, 13, 8, 2, 13, Blocks.AIR);
        for (int z = 4; z <= 10; z += 2) {
            b.fill(5, 0, z, 6, 0, z, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
            b.fill(9, 0, z, 10, 0, z, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
            b.set(4, 3, z, Blocks.GLASS);
            b.set(11, 3, z, Blocks.GLASS);
        }
        b.fill(6, 7, 12, 9, 14, 14, Blocks.WHITE_CONCRETE);
        b.fill(7, 11, 12, 8, 13, 14, Blocks.AIR);
        b.set(7, 13, 13, Blocks.BELL);
        b.fill(7, 15, 13, 7, 19, 13, Blocks.SPRUCE_FENCE);
        b.set(6, 18, 13, Blocks.SPRUCE_FENCE);
        b.set(8, 18, 13, Blocks.SPRUCE_FENCE);
        b.bot(7, 0, 3, Faction.CIVILIAN, BotRole.CIVILIAN, 4);
    }

    private static void smithy(B b) {
        desert(b, 14);
        b.fill(2, -1, 2, 13, -1, 13, Blocks.COBBLESTONE);
        for (int x : new int[]{2, 13}) {
            for (int z : new int[]{2, 13}) {
                b.fill(x, 0, z, x, 4, z, Blocks.SPRUCE_LOG);
            }
        }
        b.fill(1, 5, 1, 14, 5, 14, B.slab(Blocks.SPRUCE_SLAB, false));
        b.fill(3, 0, 2, 6, 2, 3, Blocks.BRICKS);
        b.set(4, 0, 3, Blocks.BLAST_FURNACE);
        b.fill(3, 3, 2, 3, 8, 2, Blocks.BRICKS);
        b.set(8, 0, 6, Blocks.ANVIL);
        b.set(10, 0, 6, Blocks.GRINDSTONE);
        b.set(12, 0, 3, Blocks.SMITHING_TABLE);
        b.fill(3, 0, 12, 5, 1, 12, Blocks.HAY_BLOCK);
        b.chest(12, 0, 12, Direction.NORTH, "camp_supplies", false);
        b.bot(8, 0, 8, Faction.TRADER, BotRole.ARMORER, 3);
    }

    private static void cemetery(B b) {
        desert(b, 10);
        b.walls(1, 0, 1, 14, 0, 14, Blocks.SPRUCE_FENCE.defaultBlockState());
        b.fill(7, 0, 14, 8, 0, 14, Blocks.AIR);
        for (int x = 3; x <= 12; x += 3) {
            for (int z = 3; z <= 11; z += 4) {
                b.set(x, 0, z, b.chance(0.5f) ? Blocks.COBBLESTONE_WALL : Blocks.MOSSY_COBBLESTONE_WALL);
                b.set(x, -1, z + 1, Blocks.COARSE_DIRT);
            }
        }
        b.fill(2, 0, 2, 2, 4, 2, Blocks.STRIPPED_SPRUCE_LOG);
        b.fill(3, 4, 2, 5, 4, 2, Blocks.SPRUCE_FENCE);
        b.set(5, 3, 2, Blocks.CHAIN);
        b.set(12, 0, 12, Blocks.SKELETON_SKULL);
    }

    // ------------------------------------------------------------------ raffinerie géante
    private static CityLayout.Plot refineryPlot(CityLayout layout, int rad, int dx, int dz) {
        if (Math.abs(dx) == rad || Math.abs(dz) == rad) {
            return CityLayout.Plot.of(Math.abs(dx) == rad && Math.abs(dz) == rad ? "guard_tower" : "fence", 16, dx, dz);
        }
        if (dx == -2 && dz == -2) {
            return CityLayout.Plot.of("refinery_office", 12, dx, dz);
        }
        if (dx == 0 || dz == 0) {
            return CityLayout.Plot.of("m_racks", 16, dx, dz);
        }
        String[] pool = {"m_columns", "m_spheres", "m_tank", "m_columns", "m_tank", "m_flares"};
        return CityLayout.Plot.of(pool[(int) (layout.hash(dx, dz, 62) * pool.length)], 56, dx, dz);
    }

    private static void concrete(B b, int clear) {
        b.ground(0, 0, 15, 15, s(Blocks.GRAY_CONCRETE), s(Blocks.STONE), clear);
    }

    /** Colonnes de distillation : échelle et passerelles en anneau tous les 8 blocs. */
    private static void columns(B b, double h) {
        concrete(b, 48);
        int[][] c = {{4, 4, 30}, {11, 5, 40}, {7, 11, 24}};
        for (int i = 0; i < 3; i++) {
            int x = c[i][0], z = c[i][1], top = c[i][2] + (int) (h * 8);
            Shapes.cylinder(b, x, 0, z, 2, top, s(i == 1 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE), true);
            Shapes.dome(b, x, top, z, 2, s(Blocks.IRON_BLOCK));
            for (int y = 8; y < top; y += 8) {
                Shapes.cylinder(b, x, y, z, 3.6, y, s(Blocks.POLISHED_ANDESITE), true);
                Shapes.cylinder(b, x, y + 1, z, 3.6, y + 1, s(Blocks.IRON_BARS), true);
                b.set(x + 3, y, z, Blocks.AIR);
                b.set(x + 3, y + 1, z, Blocks.AIR);
            }
            b.fill(x + 3, 0, z, x + 3, top, z, B.facing(Blocks.LADDER, Direction.EAST));
            b.set(x, top + 3, z, Blocks.LIGHTNING_ROD);
        }
        Deco.explosiveBarrel(b, 14, 0, 14);
    }

    private static void spheres(B b) {
        concrete(b, 30);
        for (int[] c : new int[][]{{4, 4}, {11, 11}}) {
            for (int[] o : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
                b.fill(c[0] + o[0], 0, c[1] + o[1], c[0] + o[0], 6, c[1] + o[1], Blocks.IRON_BARS);
            }
            Shapes.ball(b, c[0], 9, c[1], 3.8, s(Blocks.WHITE_CONCRETE));
            b.set(c[0], 13, c[1], Blocks.IRON_TRAPDOOR);
        }
        b.fill(4, 1, 5, 4, 1, 11, Blocks.WEATHERED_COPPER);
        b.fill(4, 1, 11, 10, 1, 11, Blocks.WEATHERED_COPPER);
    }

    private static void bigTank(B b, double h) {
        concrete(b, 30);
        Block wall = h < 0.5 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Shapes.cylinder(b, 7, 0, 7, 6.5, 12, s(wall), true);
        Shapes.disc(b, 7, 13, 7, 6.5, s(Blocks.SMOOTH_STONE));
        Shapes.cylinder(b, 7, 8, 7, 6.5, 8, s(Blocks.RED_CONCRETE), true);
        Shapes.cylinder(b, 7, 14, 7, 6.5, 14, s(Blocks.IRON_BARS), true);
        b.fill(15, 0, 7, 15, 14, 7, B.facing(Blocks.LADDER, Direction.EAST));
        b.fill(14, 0, 7, 14, 12, 7, wall);
        b.set(14, 14, 7, Blocks.AIR);
        if (h > 0.7) {
            b.bot(7, 14, 7, Faction.REFINERY, BotRole.SNIPER, 4);
        }
    }

    private static void flares(B b) {
        concrete(b, 56);
        for (int[] c : new int[][]{{5, 5}, {11, 11}}) {
            b.fill(c[0], 0, c[1], c[0], 36, c[1], Blocks.IRON_BLOCK);
            for (int y = 6; y < 36; y += 10) {
                Shapes.cylinder(b, c[0], y, c[1], 1.6, y, s(Blocks.IRON_BARS), true);
            }
            b.set(c[0], 37, c[1], Blocks.NETHERRACK);
            b.set(c[0], 38, c[1], Blocks.FIRE);
        }
        Shapes.crates(b, 2, 0, 12);
        b.pair(8, 0, 2, Faction.REFINERY, 16);
    }

    /** Racks de tuyaux surmontés d'une passerelle praticable qui traverse toute la raffinerie. */
    private static void racks(B b, int dx, int dz) {
        concrete(b, 24);
        for (int pass = 0; pass < 2; pass++) {
            boolean alongZ = pass == 0;
            if (alongZ ? dx != 0 : dz != 0) {
                continue;
            }
            for (int a = 0; a < 16; a++) {
                for (int c = 5; c <= 10; c++) {
                    int x = alongZ ? c : a, z = alongZ ? a : c;
                    if (a % 6 == 0 && (c == 5 || c == 10)) {
                        b.fill(x, 0, z, x, 7, z, Blocks.IRON_BARS);
                    }
                    if (c % 2 == 0) {
                        b.set(x, 4, z, c == 6 ? Blocks.YELLOW_CONCRETE : c == 8 ? Blocks.WEATHERED_COPPER : Blocks.LIGHT_GRAY_CONCRETE);
                    }
                    b.set(x, 8, z, Blocks.POLISHED_ANDESITE);
                    if (c == 5 || c == 10) {
                        b.set(x, 9, z, Blocks.IRON_BARS);
                    }
                }
            }
            // escalier d'accès à la passerelle
            int x = alongZ ? 11 : 2, z = alongZ ? 2 : 11;
            b.fill(x, 0, z, x, 8, z, B.facing(Blocks.LADDER, alongZ ? Direction.EAST : Direction.SOUTH));
            b.fill(alongZ ? x - 1 : x, 0, alongZ ? z : z - 1, alongZ ? x - 1 : x, 8, alongZ ? z : z - 1, Blocks.POLISHED_ANDESITE);
            b.set(alongZ ? 10 : x, 9, alongZ ? z : 10, Blocks.AIR);
        }
        if (dx == 0 && dz == 0) {
            b.milVehicle(2, 0, 13, MilType.KAMAZ, 0);
        }
        if (Math.floorMod(dx + dz, 2) == 0) {
            b.chest(2, 0, 2, Direction.UP, "refinery_fuel", true);
            b.chest(2, 0, 3, Direction.UP, "refinery_fuel", true);
        }
    }

    // ------------------------------------------------------------------ mine à ciel ouvert et mine d'uranium
    private static CityLayout.Plot minePlot(int rad, int dx, int dz) {
        if (in(dx, dz, -5, -5, -4, -4)) {
            return multi("m_uranium", 30, 30, -5, -5, 2, 2);
        }
        if (Math.hypot(dx, dz) <= 3.7) {
            return multi("m_pit", 14, 36, dx, dz, 1, 1);
        }
        if (dz >= 4) {
            return CityLayout.Plot.of("m_coron", 14, dx, dz);
        }
        return CityLayout.Plot.of("m_slag", 20, dx, dz);
    }

    /** Profondeur de la fosse à `r` blocs de son centre ; la rampe (vers l'est) descend en pente douce. */
    private static double pitDepth(double r, double angle) {
        double t = (54 - r) / 6.0;
        if (t <= 0) {
            return 0;
        }
        double smooth = Math.min(28, t * 4);
        double terrace = Math.min(28, Math.ceil(t) * 4);
        return Math.abs(angle) < 0.22 ? smooth : terrace;
    }

    private static void pit(B b, int dx, int dz, double h) {
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                double px = dx * 16 + x - 8, pz = dz * 16 + z - 8;            // depuis le centre de la ville
                double r = Math.hypot(px, pz), angle = Math.atan2(pz, px);
                double depth = pitDepth(r, angle);
                int floor = -1 - (int) depth;
                boolean half = depth - (int) depth >= 0.5;
                for (int y = floor + 1; y <= 24; y++) {
                    b.set(x, y, z, Blocks.AIR);
                }
                Block rock = Math.floorMod((int) depth / 4, 2) == 0 ? Blocks.STONE : Blocks.ANDESITE;
                int k = Math.floorMod((int) px * 31 + (int) pz * 17 + (int) (px * pz), 97);
                Block surface = depth == 0 ? Blocks.COARSE_DIRT : k < 4 ? Blocks.COAL_ORE : k < 7 ? Blocks.IRON_ORE
                        : k == 7 ? Blocks.VERDANT_FROGLIGHT : Math.abs(angle) < 0.22 ? Blocks.GRAVEL : rock;
                b.set(x, floor, z, surface);
                if (half) {
                    b.set(x, floor, z, rock);
                    b.set(x, floor + 1, z, Blocks.AIR);
                }
                for (int y = floor - 1; y >= floor - 6; y--) {
                    b.set(x, y, z, rock);
                }
            }
        }
        int cx = -dx * 16 + 8, cz = -dz * 16 + 8;                             // centre de la fosse, repère local
        // galeries profondes : quatre boyaux partant du fond
        for (int a = 14; a < 62; a++) {
            for (int[] d : new int[][]{{0, 1}, {0, -1}, {-1, 0}}) {
                int x = cx + d[0] * a, z = cz + d[1] * a;
                for (int w = -1; w <= 1; w++) {
                    int ox = x + Math.abs(d[1]) * w, oz = z + Math.abs(d[0]) * w;
                    b.fill(ox, -28, oz, ox, -26, oz, Blocks.AIR);
                    b.set(ox, -29, oz, Blocks.GRAVEL);
                    if (a % 6 == 0) {
                        b.set(ox, -25, oz, Blocks.SPRUCE_PLANKS);
                    }
                }
                if (a % 6 == 0) {
                    b.fill(x + Math.abs(d[1]), -28, z + Math.abs(d[0]), x + Math.abs(d[1]), -26, z + Math.abs(d[0]), Blocks.SPRUCE_FENCE);
                    b.set(x, -26, z, Shapes.hanging(Blocks.LANTERN));
                }
            }
        }
        b.chest(cx, -28, cz + 60, Direction.NORTH, "mine_crate", false);
        b.chest(cx, -28, cz - 60, Direction.SOUTH, "mine_crate", false);
        b.chest(cx - 60, -28, cz, Direction.EAST, "mine_crate", false);
        if (dx == 0 && dz == 0) {
            // engins au fond de la fosse
            b.fill(2, -28, 3, 8, -27, 7, Blocks.YELLOW_CONCRETE);
            b.fill(3, -26, 4, 5, -24, 6, Blocks.GLASS);
            b.fill(3, -23, 4, 5, -23, 6, Blocks.YELLOW_CONCRETE);
            for (int i = 0; i < 6; i++) {
                b.set(9 + i, -26 + i / 2, 5, Blocks.YELLOW_CONCRETE);
            }
            b.fill(15, -28, 4, 15, -24, 6, Blocks.IRON_BARS);
            b.fill(2, -28, 2, 8, -28, 2, Blocks.BLACK_CONCRETE);
            b.fill(2, -28, 8, 8, -28, 8, Blocks.BLACK_CONCRETE);
            Shapes.lamp(b, 12, -28, 12, Blocks.IRON_BARS);
        }
        if (h < 0.35) {
            double r = Math.hypot(dx * 16, dz * 16);
            int y = -(int) pitDepth(r, Math.atan2(dz * 16, dx * 16));
            b.bot(8, y, 8, Faction.MINE_SECURITY, h < 0.12 ? BotRole.SNIPER : BotRole.SOLDIER, 8);
        }
    }

    private static void uraniumMine(B b) {
        b.ground(0, 0, 31, 31, s(Blocks.GRAVEL), s(Blocks.STONE), 34);
        b.walls(1, 0, 1, 30, 3, 30, Blocks.IRON_BARS.defaultBlockState());
        b.fill(13, 0, 30, 18, 3, 30, Blocks.AIR);
        // chevalement et puits
        for (int[] p : new int[][]{{8, 8}, {16, 8}, {8, 16}, {16, 16}}) {
            b.fill(p[0], 0, p[1], p[0], 18, p[1], Blocks.POLISHED_DEEPSLATE);
        }
        b.walls(8, 18, 8, 16, 18, 16, Blocks.POLISHED_DEEPSLATE);
        b.walls(8, 9, 8, 16, 9, 16, Blocks.IRON_BARS);
        Shapes.cylinder(b, 12, 19, 12, 3, 19, s(Blocks.IRON_BLOCK), true);
        b.fill(11, -26, 11, 13, -1, 13, Blocks.AIR);
        b.fill(10, -26, 12, 10, -1, 12, Blocks.STONE);
        b.fill(11, -26, 12, 11, -1, 12, B.facing(Blocks.LADDER, Direction.EAST));
        b.fill(6, -27, 6, 26, -27, 26, Blocks.DEEPSLATE);
        b.fill(6, -26, 6, 26, -23, 26, Blocks.AIR);
        b.fill(11, -26, 12, 11, -23, 12, B.facing(Blocks.LADDER, Direction.EAST));
        b.fill(10, -26, 12, 10, -23, 12, Blocks.STONE);
        for (int x = 8; x <= 24; x += 4) {
            b.fill(x, -26, 6, x, -25, 6, Blocks.VERDANT_FROGLIGHT);
            b.set(x, -26, 24, Blocks.LIME_CONCRETE);
            b.set(x, -23, 16, Shapes.hanging(Blocks.LANTERN));
        }
        b.chest(24, -26, 24, Direction.NORTH, "lab", false);
        b.bot(20, -26, 16, Faction.MINE_SECURITY, BotRole.OFFICER, 8);
        // fûts jaunes et hangar de concentré
        for (int x = 20; x <= 28; x += 2) {
            for (int z = 3; z <= 9; z += 2) {
                b.set(x, 0, z, Blocks.YELLOW_CONCRETE);
                b.set(x, 1, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
        }
        b.fill(20, 0, 18, 28, 6, 28, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(21, 0, 19, 27, 5, 27, Blocks.AIR);
        b.fill(20, 0, 22, 20, 3, 24, Blocks.AIR);
        b.chest(22, 0, 20, Direction.SOUTH, "mine_crate", false);
        b.pair(16, 0, 27, Faction.MINE_SECURITY, 14);
        b.milVehicle(5, 0, 24, MilType.KAMAZ, 180);
    }

    private static void workerHouses(B b, double h) {
        b.ground(0, 0, 15, 15, s(Blocks.COARSE_DIRT), s(Blocks.DIRT), 14);
        b.fill(0, -1, 13, 15, -1, 15, Blocks.GRAVEL);
        for (int x : new int[]{0, 8}) {
            b.fill(x, 0, 2, x + 7, 5, 9, Blocks.BRICKS);
            b.fill(x + 1, 0, 3, x + 6, 4, 8, Blocks.AIR);
            b.fill(x + 1, 3, 3, x + 6, 3, 8, Blocks.SPRUCE_PLANKS);
            b.fill(x + 2, 0, 9, x + 2, 1, 9, Blocks.AIR);
            b.set(x + 5, 1, 9, Blocks.GLASS);
            b.set(x + 2, 4, 9, Blocks.GLASS);
            b.set(x + 5, 4, 9, Blocks.GLASS);
            for (int i = 0; i < 4; i++) {
                b.fill(x, 6 + i, 2 + i, x + 7, 6 + i, 9 - i, Blocks.DEEPSLATE_TILES);
            }
            b.fill(x + 6, 6, 3, x + 6, 10, 3, Blocks.BRICKS);
            Deco.bed(b, x + 5, 0, 4, Direction.NORTH, Blocks.BROWN_BED);
            b.set(x + 1, 0, 4, Blocks.FURNACE);
        }
        b.fill(0, 0, 11, 15, 0, 11, Blocks.SPRUCE_FENCE);
        b.fill(2, 0, 11, 2, 0, 11, Blocks.AIR);
        b.fill(10, 0, 11, 10, 0, 11, Blocks.AIR);
        if (h < 0.4) {
            b.bot(4, 0, 12, Faction.CIVILIAN, BotRole.CIVILIAN, 10);
        }
    }

    private static void slagHeap(B b, double h) {
        b.ground(0, 0, 15, 15, s(Blocks.GRAVEL), s(Blocks.STONE), 20);
        if (h < 0.55) {
            int r = 4 + (int) (h * 6);
            for (int i = 0; i <= r; i++) {
                Shapes.disc(b, 7, i, 7, (r - i) * 1.1, s(i % 3 == 0 ? Blocks.TUFF : Blocks.COBBLED_DEEPSLATE));
            }
        } else if (h < 0.75) {
            b.fill(1, 0, 7, 15, 3, 7, Blocks.IRON_BARS);
            b.fill(0, 4, 6, 15, 4, 8, Blocks.POLISHED_ANDESITE);
            b.fill(0, 5, 7, 15, 5, 7, Blocks.BLACK_CONCRETE);
        } else {
            b.vehicle(5, 0, 5, VehicleEntity.Type.JEEP, 45);
            Shapes.crates(b, 10, 0, 10);
        }
    }

    // ------------------------------------------------------------------ château en ruine réoccupé
    private static Block ruin(B b) {
        float f = b.r.nextFloat();
        return f < 0.55f ? Blocks.STONE_BRICKS : f < 0.75f ? Blocks.CRACKED_STONE_BRICKS : f < 0.9f ? Blocks.MOSSY_STONE_BRICKS : Blocks.COBBLESTONE;
    }

    /** Mur ébréché de la courtine ; certaines brèches sont rebouchées avec de la tôle. */
    private static void brokenWall(B b, int x0, int z0, int x1, int z1, int height) {
        int len = Math.max(x1 - x0, z1 - z0);
        for (int a = 0; a <= len; a++) {
            int x = x0 + (x1 > x0 ? a : 0), z = z0 + (z1 > z0 ? a : 0);
            double wave = Math.sin((x + z) * 0.37) + Math.sin((x - z) * 0.21);
            boolean breach = wave < -1.1;
            boolean sheet = wave > 1.15;
            int top = breach ? 2 : height + (int) wave;
            for (int y = 0; y <= top; y++) {
                if (sheet && y >= 4) {
                    b.set(x, y, z, y % 3 == 0 ? Blocks.OXIDIZED_COPPER : Blocks.IRON_BLOCK);
                } else {
                    b.set(x, y, z, ruin(b));
                }
            }
            if (!breach && a % 2 == 0) {
                b.set(x, top + 1, z, Blocks.STONE_BRICK_WALL);
            }
        }
    }

    private static void rampart(B b, int dx, int dz) {
        b.ground(0, 0, 15, 15, s(Blocks.COARSE_DIRT), s(Blocks.DIRT), 30);
        boolean corner = Math.abs(dx) == 3 && Math.abs(dz) == 3;
        boolean gate = dx == 0 || dz == 0;
        if (Math.abs(dx) == 3) {
            brokenWall(b, 7, 0, 7, 15, 9);
            brokenWall(b, 8, 0, 8, 15, 9);
        }
        if (Math.abs(dz) == 3) {
            brokenWall(b, 0, 7, 15, 7, 9);
            brokenWall(b, 0, 8, 15, 8, 9);
        }
        if (gate) {
            b.fill(5, 0, 5, 10, 4, 10, Blocks.AIR);
            if (dz == 0) {
                b.fill(4, 0, 5, 11, 4, 10, Blocks.AIR);
            } else {
                b.fill(5, 0, 4, 10, 4, 11, Blocks.AIR);
            }
            b.pair(3, 0, 3, Faction.REBEL, 6);
        }
        if (corner) {
            Shapes.cylinder(b, 7, 0, 7, 5.5, 18, s(Blocks.STONE_BRICKS), true);
            Shapes.disc(b, 7, 12, 7, 4.5, s(Blocks.SPRUCE_PLANKS));
            b.fill(8, 0, 7, 8, 12, 7, B.facing(Blocks.LADDER, Direction.WEST));
            b.fill(9, 0, 7, 9, 12, 7, Blocks.STONE_BRICKS);
            Shapes.cylinder(b, 7, 19, 7, 5.5, 19, s(Blocks.STONE_BRICK_WALL), true);
            for (int i = 0; i < 40; i++) {
                b.set(2 + b.nextInt(12), 14 + b.nextInt(6), 2 + b.nextInt(12), Blocks.AIR);       // brèches
            }
            b.turret(7, 13, 5, MountedGunEntity.Kind.MG42, dz < 0 ? 180 : 0, Faction.REBEL);
        }
    }

    private static void bailey(B b, double h) {
        b.ground(0, 0, 15, 15, s(h < 0.5 ? Blocks.COBBLESTONE : Blocks.COARSE_DIRT), s(Blocks.DIRT), 16);
        if (h < 0.4) {
            Shapes.tent(b, 2, 0, 3, 7, Blocks.GREEN_WOOL);
            Shapes.tent(b, 9, 0, 5, 6, Blocks.BROWN_WOOL);
            b.set(8, 0, 13, Blocks.CAMPFIRE);
            b.chest(3, 0, 4, Direction.SOUTH, "camp_supplies", false);
            b.pair(7, 0, 12, Faction.REBEL, 10);
        } else if (h < 0.7) {
            Shapes.crates(b, 3, 0, 3);
            Deco.sandbags(b, 5, 0, 10, 11, 10);
            b.milVehicle(10, 0, 4, h < 0.55 ? MilType.UAZ_469 : MilType.BRDM_2, 0);
            b.bot(5, 0, 8, Faction.REBEL, BotRole.SOLDIER, 10);
        } else {
            b.fill(5, 0, 5, 10, 0, 10, Blocks.STONE_BRICK_SLAB);
            b.fill(7, 0, 7, 8, 0, 8, Blocks.WATER);
            Shapes.lamp(b, 3, 0, 12, Blocks.SPRUCE_FENCE);
            b.bot(12, 0, 12, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        }
    }

    /** Donjon (48 x 48) : quatre étages, tours d'angle éventrées, réparations de tôle, salle du chef. */
    private static void keep(B b) {
        b.ground(0, 0, 47, 47, s(Blocks.COARSE_DIRT), s(Blocks.DIRT), 46);
        for (int f = 0; f < 4; f++) {
            b.fill(12, f * 6 - 1, 12, 35, f * 6 - 1, 35, f == 0 ? Blocks.STONE_BRICKS : Blocks.SPRUCE_PLANKS);
        }
        for (int[] w : new int[][]{{12, 12, 35, 12}, {12, 35, 35, 35}, {12, 12, 12, 35}, {35, 12, 35, 35}}) {
            brokenWall(b, w[0], w[1], w[2], w[3], 22);
        }
        b.fill(22, 0, 35, 25, 4, 35, Blocks.AIR);
        for (int f = 0; f < 4; f++) {
            int y = f * 6;
            for (int x = 17; x <= 30; x += 6) {
                b.fill(x, y + 2, 12, x + 1, y + 3, 12, Blocks.AIR);
                b.fill(x, y + 2, 35, x + 1, y + 3, 35, Blocks.IRON_BARS);
                b.set(x, y + 4, 23, Shapes.hanging(Blocks.LANTERN));
            }
            b.fill(14, y, 14, 14, y + 5, 14, B.facing(Blocks.LADDER, Direction.EAST));
            b.fill(13, y, 14, 13, y + 5, 14, Blocks.STONE_BRICKS);
            b.pair(24, y, 24, Faction.REBEL, 10);
        }
        for (int x : new int[]{10, 37}) {
            for (int z : new int[]{10, 37}) {
                Shapes.cylinder(b, x, 0, z, 6, 30 + (x + z) % 7, s(Blocks.STONE_BRICKS), true);
                Shapes.cylinder(b, x, 31 + (x + z) % 7, z, 6, 31 + (x + z) % 7, s(Blocks.STONE_BRICK_WALL), true);
                for (int i = 0; i < 25; i++) {
                    b.set(x - 5 + b.nextInt(11), 26 + b.nextInt(10), z - 5 + b.nextInt(11), Blocks.AIR);
                }
            }
        }
        // toit de tôle de fortune, bannière, salle du chef
        for (int x = 13; x <= 34; x++) {
            b.fill(x, 24, 13, x, 24, 34, x % 3 == 0 ? Blocks.OXIDIZED_CUT_COPPER_SLAB : Blocks.CUT_COPPER_SLAB);
        }
        b.fill(20, 24, 26, 26, 24, 32, Blocks.AIR);
        Shapes.flag(b, 23, 25, 23, 10, Blocks.BLACK_WOOL, Blocks.RED_WOOL);
        Deco.desk(b, 22, 18, 16, Direction.SOUTH);
        b.bot(24, 18, 17, Faction.REBEL, BotRole.OFFICER, 4);
        b.chest(14, 0, 33, Direction.NORTH, "rebel_cache", false);
        b.chest(16, 0, 33, Direction.NORTH, "rebel_cache", false);
        b.chest(33, 18, 14, Direction.WEST, "cartel_safe", false);
        b.chest(33, 0, 33, Direction.WEST, "camp_supplies", false);
    }

    // ------------------------------------------------------------------ station scientifique polaire
    private static void snow(B b, int clear) {
        b.ground(0, 0, 15, 15, s(Blocks.SNOW_BLOCK), s(Blocks.PACKED_ICE), clear);
    }

    private static final Block[] COLORS = {Blocks.RED_CONCRETE, Blocks.ORANGE_CONCRETE, Blocks.BLUE_CONCRETE, Blocks.YELLOW_CONCRETE, Blocks.LIME_CONCRETE};

    /** Module coloré sur pilotis, reliés par des couloirs à la même hauteur (plancher à y = 3). */
    private static void module(B b, int dx, int dz, double h) {
        snow(b, 22);
        Block c = COLORS[(int) (h * COLORS.length)];
        for (int x : new int[]{2, 13}) {
            for (int z : new int[]{2, 13}) {
                b.fill(x, 0, z, x, 2, z, Blocks.IRON_BARS);
            }
        }
        b.fill(1, 3, 1, 14, 3, 14, Blocks.SMOOTH_STONE);
        b.walls(1, 4, 1, 14, 7, 14, s(c));
        b.fill(1, 8, 1, 14, 8, 14, Blocks.WHITE_CONCRETE);
        for (int a = 3; a <= 11; a += 4) {
            b.fill(a, 5, 1, a + 1, 6, 1, Blocks.GLASS);
            b.fill(a, 5, 14, a + 1, 6, 14, Blocks.GLASS);
            b.fill(1, 5, a, 1, 6, a + 1, Blocks.GLASS);
            b.fill(14, 5, a, 14, 6, a + 1, Blocks.GLASS);
        }
        for (int[] d : new int[][]{{7, 1}, {7, 14}, {1, 7}, {14, 7}}) {
            b.fill(d[0], 4, d[1], d[0] == 7 ? 8 : d[0], 5, d[1] == 7 ? 8 : d[1], Blocks.AIR);
        }
        b.set(7, 7, 7, Blocks.SEA_LANTERN);
        // échelle depuis la neige
        b.fill(3, 0, 3, 3, 3, 3, B.facing(Blocks.LADDER, Direction.EAST));
        b.fill(2, 0, 3, 2, 3, 3, Blocks.SMOOTH_STONE);
        if (h < 0.35) {
            for (int x = 3; x <= 11; x += 4) {
                Deco.desk(b, x, 4, 11, Direction.NORTH);
            }
            b.set(12, 4, 3, Blocks.BREWING_STAND);
            b.bot(8, 4, 8, Faction.ARCTIC, BotRole.SCIENTIST, 6);
        } else if (h < 0.65) {
            for (int z = 4; z <= 10; z += 3) {
                Deco.bed(b, 11, 4, z, Direction.EAST, Blocks.BLUE_BED);
            }
            b.chest(3, 4, 12, Direction.NORTH, "camp_supplies", false);
            b.bot(8, 4, 8, Faction.ARCTIC, BotRole.SOLDIER, 6);
        } else {
            Shapes.dome(b, 7, 9, 7, 5, s(Blocks.WHITE_STAINED_GLASS));
            b.set(7, 9, 7, Blocks.LIGHTNING_ROD);
            b.chest(3, 4, 12, Direction.NORTH, "lab", false);
        }
    }

    private static void passage(B b, int dx, int dz) {
        snow(b, 14);
        boolean alongX = Math.floorMod(dz, 2) == 0;                           // relie deux modules voisins en x
        for (int a = 0; a < 16; a++) {
            for (int c = 6; c <= 9; c++) {
                int x = alongX ? a : c, z = alongX ? c : a;
                b.set(x, 3, z, Blocks.SMOOTH_STONE);
                b.set(x, 6, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                if (c == 6 || c == 9) {
                    b.set(x, 4, z, Blocks.WHITE_CONCRETE);
                    b.set(x, 5, z, a % 4 == 1 ? Blocks.GLASS : Blocks.WHITE_CONCRETE);
                }
            }
            if (a % 8 == 4) {
                b.fill(alongX ? a : 7, 0, alongX ? 7 : a, alongX ? a : 7, 2, alongX ? 7 : a, Blocks.IRON_BARS);
            }
        }
    }

    /** Dameuse : chenilles, cabine vitrée et lame. */
    static void groomer(B b, int x, int y, int z) {
        b.fill(x, y, z, x + 6, y, z, Blocks.BLACK_CONCRETE);
        b.fill(x, y, z + 4, x + 6, y, z + 4, Blocks.BLACK_CONCRETE);
        b.fill(x, y + 1, z, x + 6, y + 1, z + 4, Blocks.RED_CONCRETE);
        b.fill(x + 3, y + 2, z + 1, x + 5, y + 3, z + 3, Blocks.GLASS);
        b.fill(x + 3, y + 4, z + 1, x + 5, y + 4, z + 3, Blocks.RED_CONCRETE);
        b.set(x + 4, y + 5, z + 2, Blocks.SEA_LANTERN);
        b.fill(x + 8, y, z - 1, x + 8, y + 1, z + 5, Blocks.IRON_BLOCK);
        b.fill(x + 7, y, z + 1, x + 7, y, z + 3, Blocks.IRON_BARS);
    }

    private static void snowfield(B b, double h) {
        snow(b, 24);
        if (h < 0.4) {
            groomer(b, 3, 0, 5);
        } else if (h < 0.6) {
            Shapes.mast(b, 7, 0, 7, 14);
        } else if (h < 0.8) {
            Shapes.crates(b, 5, 0, 5);
            b.fill(9, 0, 9, 12, 1, 12, Blocks.BARREL);
            Shapes.flag(b, 3, 0, 12, 8, Blocks.ORANGE_WOOL, Blocks.WHITE_WOOL);
        } else {
            BlockState sn = s(Blocks.SNOW_BLOCK);
            Shapes.dome(b, 7, 0, 7, 4, sn);
            b.fill(6, 0, 11, 8, 1, 11, Blocks.AIR);
            b.bot(7, 0, 7, Faction.ARCTIC, BotRole.SOLDIER, 10);
        }
    }
}
