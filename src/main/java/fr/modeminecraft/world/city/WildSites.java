package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;

import static fr.modeminecraft.world.city.Shapes.s;

/**
 * Lieux creusés dans le relief ou tendus au-dessus de lui : grottes marines des contrebandiers, arches naturelles, pont
 * suspendu sur les gorges, bunker taillé dans le roc, mine abandonnée, gouffre à rivière souterraine, scierie, bunker
 * radar camouflé et balise météo.
 */
final class WildSites {
    static boolean build(B b, String kind, int rot) {
        switch (kind) {
            case "sea_cave" -> seaCave(b, rot);
            case "rock_arch" -> arch(b, 0, -3, new Block[]{Blocks.RED_SANDSTONE, Blocks.ORANGE_TERRACOTTA, Blocks.TERRACOTTA, Blocks.BROWN_TERRACOTTA});
            case "sea_arch" -> arch(b, 3, -30, new Block[]{Blocks.ANDESITE, Blocks.STONE, Blocks.TUFF, Blocks.STONE});
            case "gorge_bridge" -> gorgeBridge(b);
            case "rock_bunker" -> rockBunker(b, rot);
            case "old_mine" -> oldMine(b, rot);
            case "karst" -> karst(b);
            case "sawmill" -> sawmill(b);
            case "radar_bunker" -> radarBunker(b);
            case "weather_beacon" -> weatherBeacon(b);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Repère d'un ouvrage creusé : u = profondeur dans la paroi depuis l'entrée, v = travers. rot : 0 E, 1 S, 2 O, 3 N. */
    private record Frame(B b, int rot) {
        int x(int u, int v) {
            return switch (rot) {
                case 0 -> 36 + u;
                case 1 -> 36 - v;
                case 2 -> 36 - u;
                default -> 36 + v;
            };
        }

        int z(int u, int v) {
            return switch (rot) {
                case 0 -> 36 + v;
                case 1 -> 36 + u;
                case 2 -> 36 - v;
                default -> 36 - u;
            };
        }

        void set(int u, int y, int v, BlockState s) {
            b.set(x(u, v), y, z(u, v), s);
        }

        void set(int u, int y, int v, Block block) {
            set(u, y, v, block.defaultBlockState());
        }

        Direction in() {
            return new Direction[]{Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH}[rot];
        }
    }

    private static BlockState hanging() {
        return Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
    }

    /** Grotte marine : chenal navigable de 11 blocs, quai au sec et cache au fond. y = 0 est la surface de l'eau. */
    private static void seaCave(B b, int rot) {
        Frame f = new Frame(b, rot);
        for (int u = -20; u <= 30; u++) {                               // le chenal s'ouvre loin devant la falaise
            int half = u > 24 ? 5 - (u - 24) / 2 : u < -8 ? 6 : 5;
            for (int v = -half; v <= half; v++) {
                int ceil = 8 - v * v / 7 + (b.r.nextInt(3) - 1);
                for (int y = -4; y <= ceil; y++) {
                    f.set(u, y, v, y <= -4 ? Blocks.GRAVEL : y <= 0 ? Blocks.WATER : Blocks.AIR);
                }
                if (u > 0 && b.r.nextFloat() < 0.07F && Math.abs(v) > 1) {
                    f.set(u, ceil, v, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                            .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
                }
            }
        }
        // quai de bois et cache
        for (int u = 12; u <= 28; u++) {
            for (int v = 2; v <= 4; v++) {
                f.set(u, 1, v, u >= 22 ? Blocks.MOSSY_COBBLESTONE : Blocks.SPRUCE_PLANKS);
                if (u % 4 == 0 && v == 2) {
                    for (int y = -3; y <= 0; y++) {
                        f.set(u, y, v, Blocks.SPRUCE_LOG);
                    }
                }
            }
        }
        for (int u = 14; u <= 26; u += 6) {
            f.set(u, 2, 4, Blocks.SPRUCE_FENCE);
            f.set(u, 3, 4, Blocks.LANTERN);
        }
        f.set(19, 2, 4, Blocks.BARREL);
        f.set(21, 2, 4, Blocks.BARREL);
        b.chest(f.x(27, 3), 2, f.z(27, 3), f.in().getOpposite(), "cartel_safe", true);
        b.chest(f.x(25, 4), 2, f.z(25, 4), f.in().getOpposite(), "offshore_supplies", true);
        b.pair(f.x(23, 3), 2, f.z(23, 3), Faction.CARTEL, 8);
    }

    /** Arche naturelle : deux piliers et une voûte en plein cintre, aux strates visibles. */
    private static void arch(B b, int spring, int foot, Block[] strata) {
        for (int x = 2; x <= 30; x++) {
            for (int y = foot; y <= spring + 17; y++) {
                for (int z = 12; z <= 20; z++) {
                    double dx = x - 16, dy = y - spring, dz = z - 16;
                    double r = Math.hypot(dx, Math.max(0, dy));
                    double thick = 1.6 + Math.sin(x * 0.9 + y * 0.4) * 0.6 + (dy < 0 ? Math.min(2.5, -dy * 0.12) : 0);
                    if (r >= 9.5 - (dy < 0 ? Math.min(1.5, -dy * 0.05) : 0) && r <= 13.5 + Math.sin(x * 0.5 + z) * 0.8
                            && Math.abs(dz) <= thick + (Math.abs(dx) > 8 ? 1.2 : 0)) {
                        b.set(x, y, z, strata[Math.floorMod(y / 3, strata.length)]);
                    }
                }
            }
        }
    }

    /** Pont suspendu militaire : tablier de 112 blocs, deux pylônes, câbles et suspentes, glissières. y = 0 : tablier. */
    private static void gorgeBridge(B b) {
        for (int x = 6; x <= 122; x++) {
            for (int z = 61; z <= 67; z++) {
                for (int y = 1; y <= 4; y++) {
                    b.set(x, y, z, Blocks.AIR);                        // entaille d'accès dans les deux rives
                }
                b.set(x, 0, z, z == 61 || z == 67 ? Blocks.STONE_BRICKS : x % 9 == 0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
            }
            b.set(x, 1, 61, Blocks.IRON_BARS);
            b.set(x, 1, 67, Blocks.IRON_BARS);
            if (x >= 14 && x <= 114) {
                double t = (x - 64) / 50.0;
                int cable = 2 + (int) Math.round(13 * t * t);
                for (int z : new int[]{61, 67}) {
                    b.set(x, cable, z, Blocks.IRON_BARS);
                    if (x % 5 == 0) {
                        for (int y = 2; y < cable; y++) {
                            b.set(x, y, z, Blocks.CHAIN);
                        }
                    }
                }
            }
        }
        for (int x : new int[]{14, 114}) {
            for (int y = -14; y <= 16; y++) {
                for (int z : new int[]{60, 68}) {
                    b.fill(x - 1, y, z, x + 1, y, z, Blocks.STONE_BRICKS);
                }
            }
            b.fill(x, 14, 61, x, 14, 67, Blocks.STONE_BRICKS);
            b.set(x, 17, 60, Blocks.LANTERN);
            b.set(x, 17, 68, Blocks.LANTERN);
        }
        b.pair(120, 1, 64, Faction.SOVIET, 6);
    }

    /** Route à flanc de montagne sous un paravalanche, portail blindé et casemate de commandement dans le roc. */
    private static void rockBunker(B b, int rot) {
        Frame f = new Frame(b, rot);
        for (int u = -28; u <= -1; u++) {
            // remblai en talus : il s'élargit vers le bas et ne remplit que le vide, puis s'efface au bout de la route
            int depth = 14 - Math.max(0, -u - 16);
            for (int d = 1; d <= depth; d++) {
                int half = 3 + d * 3 / 4;
                for (int v = -half; v <= half; v++) {
                    if (b.get(f.x(u, v), -1 - d, f.z(u, v)).canBeReplaced() && (Math.abs(v) < half || Math.floorMod(u + d, 2) == 0)) {
                        f.set(u, -1 - d, v, Math.abs(v) >= half - 1 ? Blocks.MOSSY_COBBLESTONE : Blocks.STONE);
                    }
                }
            }
            for (int v = -3; v <= 3; v++) {
                f.set(u, -1, v, Blocks.GRAVEL);
                for (int y = 0; y <= 5; y++) {
                    f.set(u, y, v, Blocks.AIR);
                }
            }
            f.set(u, 0, -3, Blocks.IRON_BARS);
            f.set(u, 0, 3, Blocks.IRON_BARS);
            if (u >= -18 && u <= -5) {                                  // paravalanche
                for (int v = -4; v <= 4; v++) {
                    f.set(u, 5, v, Blocks.LIGHT_GRAY_CONCRETE);
                }
                if (u % 3 == 0) {
                    for (int y = 0; y <= 4; y++) {
                        f.set(u, y, -4, Blocks.LIGHT_GRAY_CONCRETE);
                        f.set(u, y, 4, Blocks.LIGHT_GRAY_CONCRETE);
                    }
                }
            }
        }
        for (int u = 0; u <= 30; u++) {
            int half = u < 15 ? 2 : 8, high = u < 15 ? 4 : 5;
            for (int v = -half - 1; v <= half + 1; v++) {
                for (int y = -1; y <= high; y++) {
                    boolean shell = y == -1 || y == high || Math.abs(v) == half + 1 || u == 30 || u == 15 && Math.abs(v) > 2;
                    f.set(u, y, v, shell ? Blocks.GRAY_CONCRETE : Blocks.AIR);
                }
            }
            if (u % 6 == 3) {
                f.set(u, high, 0, Blocks.SEA_LANTERN);
            }
        }
        for (int v = -5; v <= 5; v++) {                                  // portail
            for (int y = 0; y <= 6; y++) {
                if (Math.abs(v) > 2 || y > 3) {
                    f.set(0, y, v, Blocks.POLISHED_DEEPSLATE);
                }
            }
        }
        for (int v = -6; v <= 6; v += 3) {
            f.set(29, 0, v, Blocks.IRON_BLOCK);
            f.set(29, 1, v, Blocks.REDSTONE_LAMP);
        }
        for (int v = -3; v <= 3; v++) {
            f.set(22, 0, v, Blocks.SPRUCE_SLAB);                         // table des cartes
        }
        b.chest(f.x(27, -7), 0, f.z(27, -7), f.in().getOpposite(), "military_crate", false);
        b.chest(f.x(27, 7), 0, f.z(27, 7), f.in().getOpposite(), "military_base", false);
        b.pair(f.x(20, 0), 0, f.z(20, 0), Faction.SOVIET, 8);
    }

    /** Galerie de mine : étais vieillis, voie rouillée, wagonnets, lampes, puits d'aération jusqu'au jour. */
    private static void oldMine(B b, int rot) {
        Frame f = new Frame(b, rot);
        for (int u = 0; u <= 32; u++) {
            for (int v = -2; v <= 2; v++) {
                for (int y = -1; y <= 3; y++) {
                    f.set(u, y, v, y == -1 ? Blocks.COARSE_DIRT : Math.abs(v) == 2 || y == 3 ? Blocks.STONE : Blocks.AIR);
                }
            }
            f.set(u, 0, 0, Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE,
                    f.in().getAxis() == Direction.Axis.X ? RailShape.EAST_WEST : RailShape.NORTH_SOUTH));
            if (u % 4 == 0) {
                for (int y = 0; y <= 1; y++) {
                    f.set(u, y, -1, Blocks.SPRUCE_FENCE);
                    f.set(u, y, 1, Blocks.SPRUCE_FENCE);
                }
                for (int v = -1; v <= 1; v++) {
                    f.set(u, 2, v, Blocks.STRIPPED_SPRUCE_WOOD);
                }
            } else if (u % 8 == 2) {
                f.set(u, 2, 0, hanging());
            }
        }
        f.set(12, 0, 0, Blocks.CAULDRON);                                // wagonnets
        f.set(25, 0, 0, Blocks.CAULDRON);
        for (int v = 2; v <= 12; v++) {                                  // recoupe
            for (int y = -1; y <= 3; y++) {
                f.set(19, y, v, y == -1 ? Blocks.COARSE_DIRT : y == 3 ? Blocks.STONE : Blocks.AIR);
                f.set(21, y, v, y == -1 ? Blocks.COARSE_DIRT : y == 3 ? Blocks.STONE : Blocks.AIR);
                f.set(20, y, v, y == -1 ? Blocks.COARSE_DIRT : y == 3 ? Blocks.STONE : Blocks.AIR);
            }
            if (b.r.nextFloat() < 0.4F) {
                f.set(19 + 2 * b.r.nextInt(2), 0, v, b.chance(0.5F) ? Blocks.IRON_ORE : Blocks.GOLD_ORE);
            }
        }
        b.chest(f.x(20, 12), 0, f.z(20, 12), Direction.UP, "mine_crate", true);
        b.chest(f.x(31, 1), 0, f.z(31, 1), Direction.UP, "mine_crate", true);
        // puits d'aération : échelle jusqu'à la surface
        for (int y = 0; y <= 30; y++) {
            f.set(31, y, -1, Blocks.AIR);
            f.set(32, y, -1, Blocks.STONE_BRICKS);
            f.set(31, y, -1, B.facing(Blocks.LADDER, f.in().getOpposite()));
        }
    }

    /** Gouffre et rivière souterraine hérissée de concrétions. */
    private static void karst(B b) {
        for (int x = 1; x <= 31; x++) {
            for (int z = 12; z <= 20; z++) {
                int ceil = -17 - Math.abs(z - 16) / 2 - b.r.nextInt(2);
                boolean wall = x == 1 || x == 31 || z == 12 || z == 20;
                for (int y = -26; y <= ceil + 1; y++) {
                    boolean river = z >= 15 && z <= 17 && y == -24;
                    b.set(x, y, z, wall || y <= -25 || y == ceil + 1 ? Blocks.STONE : river ? Blocks.WATER
                            : y == -24 ? Blocks.MOSSY_COBBLESTONE : Blocks.AIR);
                }
                if (!wall && (z < 14 || z > 18) && b.r.nextFloat() < 0.14F) {
                    b.set(x, ceil, z, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                            .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.DOWN));
                } else if (!wall && (z == 13 || z == 19) && b.r.nextFloat() < 0.14F) {
                    b.set(x, -23, z, Blocks.POINTED_DRIPSTONE.defaultBlockState()
                            .setValue(PointedDripstoneBlock.TIP_DIRECTION, Direction.UP));
                }
            }
        }
        for (int x = 5; x <= 29; x += 8) {
            b.set(x, -23, 13, Blocks.SPRUCE_FENCE);
            b.set(x, -22, 13, Blocks.LANTERN);
        }
        for (int y = -23; y <= 2; y++) {
            for (int x = 14; x <= 18; x++) {
                for (int z = 12; z <= 16; z++) {
                    double d = Math.hypot(x - 16, z - 14);
                    if (d < 2.3) {
                        b.set(x, y, z, Blocks.AIR);
                    }
                }
            }
            b.set(16, y, 11, Blocks.STONE);
            b.set(16, y, 12, B.facing(Blocks.LADDER, Direction.SOUTH));
        }
        for (int a = 0; a < 360; a += 30) {
            double r = Math.toRadians(a);
            b.set(16 + (int) Math.round(Math.cos(r) * 3.6), 0, 14 + (int) Math.round(Math.sin(r) * 3.6), Blocks.MOSSY_COBBLESTONE);
        }
        b.chest(29, -23, 19, Direction.WEST, "rebel_cache", false);
    }

    private static void sawmill(B b) {
        for (int x : new int[]{8, 16, 24}) {
            for (int z : new int[]{10, 22}) {
                b.fill(x, 0, z, x, 4, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        b.fill(7, 5, 9, 25, 5, 23, Blocks.DARK_OAK_SLAB);
        b.fill(10, 0, 16, 22, 0, 16, Blocks.SMOOTH_STONE_SLAB);          // banc de scie
        b.set(16, 0, 16, Blocks.STONECUTTER);
        b.fill(10, 0, 19, 13, 1, 21, Blocks.SPRUCE_PLANKS);
        b.fill(19, 0, 11, 22, 0, 13, Blocks.OAK_PLANKS);
        for (int i = 0; i < 4; i++) {                                    // grumes empilées
            BlockState log = Blocks.SPRUCE_LOG.defaultBlockState().setValue(net.minecraft.world.level.block.RotatedPillarBlock.AXIS, Direction.Axis.X);
            for (int x = 6; x <= 24; x++) {
                b.set(x, i / 2, 30 + i % 2 * 2 + (i / 2), log);
            }
        }
        b.walls(32, 0, 12, 40, 3, 20, Blocks.SPRUCE_PLANKS);
        b.fill(32, 4, 12, 40, 4, 20, Blocks.SPRUCE_SLAB);
        b.fill(32, 0, 15, 32, 1, 16, Blocks.AIR);
        b.fill(35, 1, 12, 37, 2, 12, Blocks.GLASS_PANE);
        Deco.desk(b, 38, 0, 17, Direction.WEST);
        b.chest(38, 0, 13, Direction.WEST, "camp_supplies", false);
    }

    /** Casemate radar enfouie sous la végétation, antenne sous un filet de feuillage. */
    private static void radarBunker(B b) {
        b.walls(7, 0, 8, 24, 3, 22, Blocks.GRAY_CONCRETE);
        b.fill(7, 4, 8, 24, 4, 22, Blocks.STONE_BRICKS);
        for (int x = 6; x <= 25; x++) {
            for (int z = 7; z <= 23; z++) {
                if (b.r.nextFloat() < 0.6F) {
                    b.set(x, 5, z, b.chance(0.4F) ? Blocks.MOSS_CARPET.defaultBlockState() : Blocks.SPRUCE_LEAVES.defaultBlockState()
                            .setValue(net.minecraft.world.level.block.LeavesBlock.PERSISTENT, true));
                }
            }
        }
        b.fill(15, 0, 22, 16, 1, 22, Blocks.AIR);
        b.fill(15, 5, 14, 15, 8, 14, Blocks.IRON_BLOCK);
        for (int x = 11; x <= 19; x++) {
            for (int y = 7; y <= 13; y++) {
                double d = Math.hypot(x - 15, y - 10);
                if (d <= 3.6) {
                    b.set(x, y, d > 2.2 ? 15 : 16, Blocks.SMOOTH_STONE);
                }
            }
        }
        for (int x = 9; x <= 21; x += 4) {
            Deco.desk(b, x, 0, 10, Direction.SOUTH);
            b.set(x, 2, 9, Blocks.REDSTONE_LAMP);
        }
        b.set(15, 3, 15, Blocks.SEA_LANTERN);
        b.chest(8, 0, 20, Direction.EAST, "military_crate", false);
        b.chest(23, 0, 20, Direction.WEST, "lab", false);
        b.pair(15, 0, 27, Faction.GARRISON, 10);
    }

    /** Balise météo automatique : mât haubané, abri et feu clignotant. */
    private static void weatherBeacon(B b) {
        b.walls(5, 0, 9, 9, 2, 13, Blocks.ORANGE_CONCRETE);
        b.fill(5, 3, 9, 9, 3, 13, Blocks.SMOOTH_STONE_SLAB);
        b.fill(7, 0, 13, 7, 1, 13, Blocks.AIR);
        b.chest(6, 0, 10, Direction.SOUTH, "camp_supplies", false);
        b.fill(11, 0, 6, 11, 12, 6, Blocks.IRON_BARS);
        for (int y = 1; y <= 6; y++) {
            b.set(11 - (7 - y), y, 6, Blocks.CHAIN);
            b.set(11, y, 6 - (7 - y) + 0, Blocks.CHAIN);
        }
        b.set(11, 6, 5, Blocks.LIGHTNING_ROD);
        b.set(11, 13, 6, Blocks.IRON_BLOCK);
        b.blink(11, 14, 6, ModBlocks.BEACON_LAMP.get());
        b.fill(3, -1, 4, 13, -1, 15, s(Blocks.SMOOTH_STONE));
    }

    private WildSites() {}
}
