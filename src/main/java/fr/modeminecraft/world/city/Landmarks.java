package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import static fr.modeminecraft.world.city.Shapes.s;

/**
 * Lieux isolés de la carte « Guerre froide » : grand nord, installations portuaires et plateformes (lot 6), silos,
 * bunkers et laboratoires (lot 7). Le front est dans {@link FrontLine}. Coordonnées locales, y = 0 au-dessus du sol
 * (ou de l'eau pour les lieux en mer). `rot` = 2 : le plan est retourné d'ouest en est.
 */
final class Landmarks {
    private final B b;
    private final int size;
    private final boolean mirror;

    private Landmarks(B b, int size, int rot) {
        this.b = b;
        this.size = size;
        this.mirror = rot == 2;
    }

    /** Construit ce lieu ; faux si le genre n'est pas un lieu isolé de la carte. */
    static boolean build(B b, String kind, int size, int rot) {
        Landmarks l = new Landmarks(b, size, rot);
        switch (kind) {
            case "fortress" -> FrontLine.fortress(b);
            case "tunnel" -> FrontLine.tunnel(b, 0);
            case "tunnel_w" -> FrontLine.tunnel(b, -1);
            case "tunnel_e" -> FrontLine.tunnel(b, 1);
            case "bridge" -> FrontLine.bridge(b, 0);
            case "bridge_w" -> FrontLine.bridge(b, -1);
            case "bridge_e" -> FrontLine.bridge(b, 1);
            case "checkpoint" -> FrontLine.checkpoint(b);
            case "frontwall" -> FrontLine.wall(b);
            case "ice_base" -> l.iceBase();
            case "arctic_radar" -> l.arcticRadar();
            case "icebreaker" -> l.icebreaker();
            case "sub_pen" -> l.subPen();
            case "landing" -> l.landing();
            case "arsenal" -> l.arsenal();
            case "rig_annex" -> l.rigAnnex();
            case "pirates" -> l.pirates();
            case "silo_mount_us" -> l.mountainSilo(false);
            case "silo_mount_su" -> l.mountainSilo(true);
            case "launchers_us" -> l.launchers(false);
            case "launchers_su" -> l.launchers(true);
            case "line_us" -> l.fortifiedLine(false);
            case "line_su" -> l.fortifiedLine(true);
            case "shelter_us" -> l.shelter(false);
            case "shelter_su" -> l.shelter(true);
            case "experiments" -> l.experiments();
            case "fake_factory" -> l.fakeFactory();
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ outils (retournement est-ouest)
    private int mx(int x) {
        return mirror ? size - 1 - x : x;
    }

    private void put(int x, int y, int z, Block block) {
        b.set(mx(x), y, z, block);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        b.fill(mx(x0), y0, z0, mx(x1), y1, z1, block);
    }

    private void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        b.walls(Math.min(mx(x0), mx(x1)), y0, z0, Math.max(mx(x0), mx(x1)), y1, z1, block);
    }

    // ------------------------------------------------------------------ grand nord (lot 6)
    private void iceBase() {
        b.ground(0, 0, 63, 63, s(Blocks.SNOW_BLOCK), s(Blocks.PACKED_ICE), 20);
        // en surface : une cabane et une trappe, rien d'autre
        walls(10, 0, 10, 18, 3, 18, Blocks.SPRUCE_PLANKS);
        fill(10, 4, 10, 18, 4, 18, Blocks.SNOW_BLOCK);
        fill(14, 0, 18, 14, 1, 18, Blocks.AIR);
        Shapes.mast(b, mx(22), 0, 8, 10);
        // sous la glace
        fill(6, -16, 6, 57, -8, 57, Blocks.PACKED_ICE);
        fill(8, -15, 26, 55, -11, 31, Blocks.AIR);
        fill(12, -15, 8, 17, -11, 55, Blocks.AIR);
        fill(30, -15, 34, 55, -10, 55, Blocks.AIR);
        fill(30, -15, 8, 55, -11, 22, Blocks.AIR);
        fill(40, -15, 22, 43, -12, 34, Blocks.AIR);
        for (int x = 10; x <= 52; x += 7) {
            put(x, -11, 29, Blocks.SEA_LANTERN);
            put(x, -11, 15, Blocks.SEA_LANTERN);
        }
        // échelle depuis la cabane
        fill(14, -15, 13, 14, -1, 13, Blocks.BLUE_ICE);
        b.fill(mx(14), -15, 14, mx(14), -1, 14, B.facing(Blocks.LADDER, Direction.SOUTH));
        put(14, -1, 14, Blocks.AIR);
        // réacteur caché
        walls(37, -15, 39, 49, -10, 51, Blocks.IRON_BLOCK);
        fill(43, -15, 39, 43, -13, 39, Blocks.AIR);
        Shapes.cylinder(b, mx(43), -15, 45, 3, -11, s(Blocks.VERDANT_FROGLIGHT), false);
        Shapes.cylinder(b, mx(43), -15, 45, 4, -11, s(Blocks.LIME_STAINED_GLASS), true);
        b.bot(mx(39), -15, 41, Faction.ARCTIC, BotRole.SCIENTIST, 6);
        b.bot(mx(47), -15, 49, Faction.ARCTIC, BotRole.SCIENTIST, 6);
        // dortoir et réserve
        for (int x = 33; x <= 51; x += 6) {
            Deco.bed(b, mx(x), -15, 10, Direction.NORTH, Blocks.LIGHT_BLUE_BED);
        }
        b.chest(mx(53), -15, 20, Direction.NORTH, "lab", false);
        b.chest(mx(9), -15, 28, Direction.EAST, "camp_supplies", false);
        b.pair(mx(14), -15, 30, Faction.ARCTIC, 16);
        b.pair(mx(45), -15, 36, Faction.ARCTIC, 8);
    }

    private void arcticRadar() {
        b.ground(0, 0, 63, 63, s(Blocks.SNOW_BLOCK), s(Blocks.PACKED_ICE), 40);
        for (int[] d : new int[][]{{16, 16, 10}, {46, 18, 7}, {44, 46, 12}}) {
            Shapes.cylinder(b, d[0], 0, d[1], d[2] - 2, 6, s(Blocks.LIGHT_GRAY_CONCRETE), true);
            Shapes.dome(b, d[0], 6 + d[2] / 3, d[1], d[2], s(Blocks.WHITE_CONCRETE));
            Shapes.disc(b, d[0], 6, d[1], d[2] - 2, s(Blocks.SMOOTH_STONE));
            b.fill(d[0], 0, d[1], d[0], 6 + d[2] / 3, d[1], Blocks.IRON_BARS);
            b.fill(d[0] - 1, 0, d[1] + d[2] - 2, d[0] + 1, 2, d[1] + d[2] - 2, Blocks.AIR);
            b.set(d[0] + 2, 1, d[1], Blocks.OBSERVER);
        }
        Shapes.mast(b, 8, 0, 52, 24);
        Shapes.mast(b, 20, 0, 56, 16);
        walls(26, 0, 30, 38, 4, 40, Blocks.RED_CONCRETE);
        fill(26, 5, 30, 38, 5, 40, Blocks.WHITE_CONCRETE);
        fill(31, 0, 40, 33, 2, 40, Blocks.AIR);
        for (int x = 28; x <= 36; x += 4) {
            Deco.desk(b, mx(x), 0, 33, Direction.SOUTH);
        }
        put(32, 4, 35, Blocks.SEA_LANTERN);
        b.chest(mx(27), 0, 31, Direction.SOUTH, "lab", false);
        b.pair(32, 0, 45, Faction.ARCTIC, 20);
        MapCities2.groomer(b, 6, 0, 34);
    }

    /** Navire pris dans la banquise. */
    private void icebreaker() {
        for (int x = 0; x < 96; x++) {
            for (int z = 0; z < 96; z++) {
                double r = Math.hypot(x - 47.5, z - 47.5);
                if (r < 46 + 2 * Math.sin(x * 0.4) && b.r.nextFloat() < (r < 36 ? 0.97f : 0.6f)) {
                    b.set(x, -1, z, b.r.nextFloat() < 0.8f ? Blocks.PACKED_ICE : Blocks.SNOW_BLOCK);
                }
            }
        }
        for (int x = 14; x <= 82; x++) {
            int half = x > 66 ? Math.max(1, 9 - (x - 66) / 2) : x < 20 ? 7 : 9;
            fill(x, -6, 48 - half, x, -1, 48 + half, Blocks.RED_CONCRETE);
            fill(x, 0, 48 - half, x, 4, 48 + half, Blocks.BLACK_CONCRETE);
            fill(x, -4, 49 - half, x, 4, 47 + half, Blocks.AIR);
            fill(x, -5, 49 - half, x, -5, 47 + half, Blocks.SPRUCE_PLANKS);
            fill(x, 4, 48 - half, x, 4, 48 + half, Blocks.SPRUCE_PLANKS);
            put(x, 5, 48 - half, Blocks.IRON_BARS);
            put(x, 5, 48 + half, Blocks.IRON_BARS);
        }
        // château arrière et passerelle
        walls(20, 5, 42, 36, 12, 54, Blocks.WHITE_CONCRETE);
        fill(20, 13, 42, 36, 13, 54, Blocks.WHITE_CONCRETE);
        fill(20, 8, 42, 36, 8, 54, Blocks.SPRUCE_PLANKS);
        fill(36, 9, 43, 36, 11, 53, Blocks.LIGHT_BLUE_STAINED_GLASS);
        fill(36, 5, 47, 36, 6, 49, Blocks.AIR);
        b.fill(mx(22), 5, 44, mx(22), 9, 44, B.facing(Blocks.LADDER, mirror ? Direction.WEST : Direction.EAST));
        fill(21, 5, 44, 21, 9, 44, Blocks.WHITE_CONCRETE);
        fill(24, 14, 46, 28, 22, 50, Blocks.ORANGE_CONCRETE);
        fill(24, 21, 46, 28, 21, 50, Blocks.BLACK_CONCRETE);
        fill(48, 5, 48, 48, 18, 48, Blocks.IRON_BARS);
        fill(48, 16, 42, 48, 16, 54, Blocks.IRON_BARS);
        fill(44, 4, 45, 52, 4, 51, Blocks.IRON_TRAPDOOR);
        // cales et pièges
        for (int x = 40; x <= 60; x += 10) {
            b.mine(mx(x), -4, 48, true);
        }
        Shapes.crates(b, mx(62), -4, 44);
        Shapes.crates(b, mx(66), -4, 50);
        b.fill(mx(56), -4, 44, mx(56), 3, 44, B.facing(Blocks.LADDER, Direction.SOUTH));
        fill(56, -4, 43, 56, 3, 43, Blocks.BLACK_CONCRETE);
        put(56, 4, 44, Blocks.AIR);
        b.chest(mx(70), -4, 48, Direction.WEST, "cartel_safe", false);
        b.chest(mx(23), 9, 52, Direction.NORTH, "lab", false);
        b.pair(mx(54), 5, 48, Faction.ARCTIC, 10);
        b.bot(mx(30), 9, 48, Faction.ARCTIC, BotRole.OFFICER, 4);
    }

    // ------------------------------------------------------------------ base navale (lot 6) : la mer à l'ouest
    /** Sous-marin posé à flot, proue vers l'ouest. */
    private void submarine(int x0, int cz) {
        for (int x = x0; x < x0 + 40; x++) {
            double t = Math.min(x - x0, x0 + 39 - x);
            double r = Math.min(3.6, 1 + t * 0.5);
            for (int dy = -4; dy <= 3; dy++) {
                for (int dz = -4; dz <= 4; dz++) {
                    if (dy * dy + dz * dz <= r * r) {
                        put(x, dy - 1, cz + dz, Blocks.BLACK_CONCRETE);
                    }
                }
            }
        }
        fill(x0 + 16, 2, cz - 1, x0 + 22, 6, cz + 1, Blocks.BLACK_CONCRETE);
        fill(x0 + 18, 7, cz, x0 + 18, 9, cz, Blocks.IRON_BARS);
        fill(x0 + 36, 2, cz, x0 + 38, 4, cz, Blocks.BLACK_CONCRETE);
    }

    private void subPen() {
        // alvéoles de béton au-dessus de l'eau, toit blindé
        for (int z : new int[]{6, 28, 50, 72}) {
            fill(10, -9, z - 1, 62, 11, z + 1, Blocks.LIGHT_GRAY_CONCRETE);
        }
        fill(10, 12, 5, 62, 16, 73, Blocks.GRAY_CONCRETE);
        fill(62, -9, 5, 65, 11, 73, Blocks.LIGHT_GRAY_CONCRETE);
        // toit blindé : poutres d'éclatement, aérations et défense antiaérienne
        for (int x = 14; x <= 58; x += 8) {
            fill(x, 17, 5, x + 1, 18, 73, Blocks.LIGHT_GRAY_CONCRETE);
        }
        for (int z = 14; z <= 66; z += 26) {
            fill(18, 17, z, 20, 18, z + 2, Blocks.IRON_BLOCK);
            fill(18, 19, z, 20, 19, z + 2, Blocks.IRON_TRAPDOOR);
            Deco.sandbags(b, mx(42), 17, z - 2, mx(42), z + 4);
            b.turret(mx(45), 17, z + 1, MountedGunEntity.Kind.M2, mirror ? -90 : 90, mirror ? Faction.SOVIET : Faction.GARRISON);
        }
        for (int z : new int[]{17, 39, 61}) {
            submarine(16, z);
            fill(10, -1, z - 9, 61, -1, z - 8, Blocks.SMOOTH_STONE);                   // quais latéraux
            for (int x = 16; x <= 56; x += 10) {
                put(x, 11, z, Blocks.SEA_LANTERN);
            }
            b.bot(mx(40), 0, z - 9, mirror ? Faction.SOVIET : Faction.GARRISON, BotRole.SOLDIER, 8);
        }
        b.ground(Math.min(mx(66), mx(79)), 0, Math.max(mx(66), mx(79)), 79, s(Blocks.GRAY_CONCRETE), s(Blocks.STONE), 30);
        fill(61, -1, 5, 70, -1, 73, Blocks.GRAY_CONCRETE);
        fill(63, 0, 39, 65, 3, 41, Blocks.AIR);
        fill(62, 0, 8, 65, 3, 10, Blocks.AIR);
        // grue
        fill(74, 0, 20, 74, 22, 20, Blocks.YELLOW_CONCRETE);
        fill(56, 22, 20, 78, 22, 20, Blocks.YELLOW_CONCRETE);
        fill(58, 18, 20, 58, 21, 20, Blocks.CHAIN);
        Shapes.crates(b, mx(70), 0, 50);
        Shapes.crates(b, mx(74), 0, 54);
        b.chest(mx(72), 0, 66, Direction.NORTH, "camp_supplies", false);
    }

    private void landing() {
        // plage : eau à l'ouest, sable puis défenses
        b.ground(Math.min(mx(32), mx(79)), 0, Math.max(mx(32), mx(79)), 79, s(Blocks.SAND), s(Blocks.SANDSTONE), 24);
        for (int z = 6; z <= 70; z += 8) {
            Deco.czechHedgehog(b, mx(36), 0, z);
        }
        Deco.barbedWire(b, mx(42), 0, 2, mx(42), 77);
        // chalands de débarquement, rampe abaissée
        for (int z : new int[]{10, 34, 58}) {
            fill(12, -2, z, 30, -2, z + 7, Blocks.GRAY_CONCRETE);
            walls(12, -1, z, 30, 2, z + 7, Blocks.GRAY_CONCRETE);
            fill(30, 0, z + 1, 30, 2, z + 6, Blocks.AIR);
            fill(31, -1, z + 1, 33, -1, z + 6, Blocks.IRON_BLOCK);
            fill(13, -1, z + 1, 29, -1, z + 6, Blocks.SMOOTH_STONE);
            b.milVehicle(mx(20), 0, z + 4, mirror ? MilType.BTR_80 : MilType.HUMVEE, mirror ? 90 : -90);
        }
        // casemates et camp
        for (int z : new int[]{12, 62}) {
            walls(52, 0, z, 60, 3, z + 7, Blocks.LIGHT_GRAY_CONCRETE);
            fill(52, 4, z, 60, 4, z + 7, Blocks.GRAY_CONCRETE);
            fill(52, 2, z + 2, 52, 2, z + 5, Blocks.AIR);
            fill(60, 0, z + 3, 60, 1, z + 4, Blocks.AIR);
            b.turret(mx(54), 0, z + 3, MountedGunEntity.Kind.MG42, mirror ? -90 : 90, mirror ? Faction.SOVIET : Faction.GARRISON);
        }
        Shapes.hut(b, mx(70) - (mirror ? 0 : 2), 0, 30, 5, 10, Blocks.LIGHT_GRAY_CONCRETE);
        b.pair(mx(66), 0, 45, mirror ? Faction.SOVIET : Faction.GARRISON, 14);
        b.chest(mx(72), 0, 48, Direction.NORTH, "camp_supplies", false);
    }

    private void arsenal() {
        b.ground(0, 0, 63, 63, s(Blocks.GRAY_CONCRETE), s(Blocks.STONE), 24);
        Deco.fence(b, 0, 0, 63, 0, 4);
        Deco.fence(b, 0, 63, 63, 63, 4);
        for (int z : new int[]{6, 26, 46}) {
            walls(8, 0, z, 34, 7, z + 12, Blocks.LIGHT_GRAY_CONCRETE);
            for (int i = 0; i < 4; i++) {
                fill(8, 8 + i, z + i * 2, 34, 8 + i, z + 12 - i * 2, Blocks.WEATHERED_COPPER);
            }
            fill(34, 0, z + 4, 34, 4, z + 8, Blocks.AIR);
            for (int x = 10; x <= 30; x += 4) {
                Deco.armoryRack(b, mx(x), 0, z + 1, Direction.SOUTH);
                Shapes.crates(b, mx(x), 0, z + 9);
                put(x, 7, z + 6, Blocks.SEA_LANTERN);
            }
            b.chest(mx(9), 0, z + 6, Direction.EAST, "camp_supplies", false);
        }
        b.milVehicle(mx(48), 0, 12, mirror ? MilType.KAMAZ : MilType.M939, 0);
        b.milVehicle(mx(48), 0, 32, mirror ? MilType.T_80BVM : MilType.M1A2_ABRAMS, 0);
        b.milVehicle(mx(48), 0, 52, mirror ? MilType.BM_21_GRAD : MilType.M142_HIMARS, 0);
        b.pair(mx(56), 0, 22, mirror ? Faction.SOVIET : Faction.GARRISON, 20);
        b.pair(mx(42), 0, 42, mirror ? Faction.SOVIET : Faction.GARRISON, 20);
    }

    // ------------------------------------------------------------------ plateformes (lot 6)
    private void platform(int x0, int z0, int x1, int z1, int y, Block deck) {
        for (int x = x0 + 2; x <= x1 - 2; x += 12) {
            for (int z = z0 + 2; z <= z1 - 2; z += 12) {
                b.fill(x, -30, z, x + 1, y - 1, z + 1, Blocks.RED_CONCRETE);
            }
        }
        b.fill(x0, y, z0, x1, y, z1, deck);
        b.walls(x0, y + 1, z0, x1, y + 1, z1, Blocks.IRON_BARS);
    }

    private void rigAnnex() {
        platform(4, 4, 59, 59, 12, Blocks.GRAY_CONCRETE);
        // héliport
        Shapes.disc(b, 18, 12, 18, 10, s(Blocks.BLACK_CONCRETE));
        b.fill(15, 12, 14, 15, 12, 22, Blocks.WHITE_CONCRETE);
        b.fill(21, 12, 14, 21, 12, 22, Blocks.WHITE_CONCRETE);
        b.fill(15, 12, 18, 21, 12, 18, Blocks.WHITE_CONCRETE);
        b.milVehicle(18, 13, 18, MilType.UH_60_BLACK_HAWK, 90);
        // grues et torchère
        for (int[] c : new int[][]{{44, 10}, {10, 46}}) {
            b.fill(c[0], 13, c[1], c[0], 30, c[1], Blocks.YELLOW_CONCRETE);
            b.fill(c[0] - 8, 30, c[1], c[0] + 12, 30, c[1], Blocks.YELLOW_CONCRETE);
            b.fill(c[0] + 10, 22, c[1], c[0] + 10, 29, c[1], Blocks.CHAIN);
        }
        b.fill(52, 13, 52, 60, 13, 52, Blocks.IRON_BLOCK);
        b.fill(60, 13, 52, 62, 24, 52, Blocks.IRON_BARS);
        b.set(61, 25, 52, Blocks.NETHERRACK);
        b.set(61, 26, 52, Blocks.FIRE);
        // quartiers
        b.walls(34, 13, 34, 50, 18, 46, Blocks.WHITE_CONCRETE.defaultBlockState());
        b.fill(34, 19, 34, 50, 19, 46, Blocks.ORANGE_CONCRETE);
        b.fill(34, 13, 39, 34, 15, 41, Blocks.AIR);
        for (int x = 37; x <= 47; x += 5) {
            Deco.bed(b, x, 13, 36, Direction.NORTH, Blocks.GRAY_BED);
            b.set(x, 18, 40, Blocks.SEA_LANTERN);
        }
        // échelle depuis la mer
        b.fill(4, -1, 30, 4, 12, 30, Blocks.RED_CONCRETE);
        b.fill(3, -1, 30, 3, 13, 30, B.facing(Blocks.LADDER, Direction.WEST));
        b.set(4, 13, 30, Blocks.AIR);
        b.chest(48, 13, 44, Direction.WEST, "camp_supplies", false);
        b.pair(30, 13, 30, Faction.OFFSHORE, 20);
    }

    private void pirates() {
        platform(20, 20, 59, 59, 9, Blocks.SPRUCE_PLANKS);
        // pontons au ras de l'eau
        b.fill(2, -1, 38, 77, -1, 41, Blocks.DARK_OAK_PLANKS);
        b.fill(38, -1, 2, 41, -1, 77, Blocks.DARK_OAK_PLANKS);
        for (int[] p : new int[][]{{8, 30}, {66, 46}, {30, 66}, {46, 8}}) {
            b.milVehicle(p[0], -1, p[1], p[0] < 40 ? MilType.RHIB : MilType.INTERCEPTOR_BOAT, p[1] % 2 * 90);
        }
        // cabanes de tôle rouillée
        Block[] rust = {Blocks.WEATHERED_COPPER, Blocks.EXPOSED_COPPER, Blocks.BROWN_TERRACOTTA, Blocks.OXIDIZED_COPPER};
        int i = 0;
        for (int[] h : new int[][]{{23, 23}, {47, 23}, {23, 47}, {47, 47}}) {
            b.walls(h[0], 10, h[1], h[0] + 9, 13, h[1] + 9, rust[i].defaultBlockState());
            b.fill(h[0] - 1, 14, h[1] - 1, h[0] + 10, 14, h[1] + 10, B.slab(Blocks.CUT_COPPER_SLAB, false));
            b.fill(h[0] + 4, 10, h[1] + (i < 2 ? 9 : 0), h[0] + 5, 11, h[1] + (i < 2 ? 9 : 0), Blocks.AIR);
            b.set(h[0] + 4, 13, h[1] + 4, Shapes.hanging(Blocks.LANTERN));
            b.chest(h[0] + 2, 10, h[1] + 2, Direction.SOUTH, i == 3 ? "cartel_safe" : "camp_supplies", false);
            b.pair(h[0] + 4, 10, h[1] + 4, Faction.GANG, 8);
            i++;
        }
        b.bot(40, 10, 40, Faction.GANG, BotRole.OFFICER, 6);
        // pavillon noir
        Shapes.flag(b, 39, 10, 39, 16, Blocks.BLACK_WOOL, Blocks.BLACK_WOOL);
        b.set(41, 24, 39, Blocks.WHITE_WOOL);
        b.set(42, 23, 39, Blocks.WHITE_WOOL);
        b.set(41, 23, 39, Blocks.WHITE_WOOL);
        // échelle
        b.fill(20, -1, 40, 20, 9, 40, Blocks.SPRUCE_LOG);
        b.fill(19, -1, 40, 19, 10, 40, B.facing(Blocks.LADDER, Direction.WEST));
        b.set(20, 10, 40, Blocks.AIR);
    }

    // ------------------------------------------------------------------ silos (lot 7)
    private void mountainSilo(boolean soviet) {
        b.ground(0, 0, 47, 47, s(Blocks.COBBLED_DEEPSLATE), s(Blocks.STONE), 20);
        Faction f = soviet ? Faction.SOVIET : Faction.GARRISON;
        // montagne artificielle au nord, portail blindé
        for (int i = 0; i < 20; i++) {
            fill(i / 2, i, 0, 47 - i / 2, i, 22 - i, i % 5 == 4 ? Blocks.ANDESITE : Blocks.STONE);
        }
        fill(16, 0, 12, 31, 8, 22, Blocks.GRAY_CONCRETE);
        fill(19, 0, 10, 28, 6, 22, Blocks.AIR);
        for (int x = 19; x <= 28; x += 3) {
            fill(x, 7, 22, x, 7, 22, Blocks.YELLOW_CONCRETE);
        }
        fill(19, 0, 22, 21, 6, 22, Blocks.IRON_BLOCK);
        fill(26, 0, 22, 28, 6, 22, Blocks.IRON_BLOCK);
        // puits et missile
        Shapes.cylinder(b, 23, -30, 12, 6, -1, s(Blocks.LIGHT_GRAY_CONCRETE), true);
        Shapes.cylinder(b, 23, -29, 12, 5, -1, s(Blocks.AIR), false);
        Shapes.disc(b, 23, -30, 12, 5, s(Blocks.BLACK_CONCRETE));
        Shapes.cylinder(b, 23, -29, 12, 2, -8, s(Blocks.WHITE_CONCRETE), false);
        for (int i = 0; i < 6; i++) {
            Shapes.disc(b, 23, -7 + i, 12, 2 - i * 0.4, s(soviet ? Blocks.RED_CONCRETE : Blocks.BLACK_CONCRETE));
        }
        for (int y = -24; y < 0; y += 8) {
            Shapes.cylinder(b, 23, y, 12, 4, y, s(Blocks.IRON_BARS), true);
        }
        b.fill(28, -30, 12, 28, -1, 12, B.facing(Blocks.LADDER, Direction.WEST));
        // salle de tir
        fill(29, -30, 6, 40, -26, 18, Blocks.GRAY_CONCRETE);
        fill(29, -29, 8, 39, -27, 16, Blocks.AIR);
        fill(28, -29, 11, 29, -28, 11, Blocks.AIR);
        for (int z = 9; z <= 15; z += 2) {
            put(38, -29, z, Blocks.OBSERVER);
        }
        put(34, -27, 12, Blocks.SEA_LANTERN);
        b.chest(mx(30), -29, 15, Direction.EAST, "lab", false);
        b.bot(33, -29, 12, f, BotRole.OFFICER, 4);
        b.turret(12, 0, 30, MountedGunEntity.Kind.MG42, 0, f);
        b.turret(35, 0, 30, MountedGunEntity.Kind.MG42, 0, f);
        Deco.sandbags(b, 10, 0, 32, 14, 32);
        Deco.sandbags(b, 33, 0, 32, 37, 32);
        b.pair(23, 0, 28, f, 12);
    }

    private void launchers(boolean soviet) {
        b.ground(0, 0, 47, 47, s(Blocks.COARSE_DIRT), s(Blocks.DIRT), 20);
        Faction f = soviet ? Faction.SOVIET : Faction.GARRISON;
        int[][] spots = {{12, 12}, {34, 12}, {23, 32}};
        for (int i = 0; i < 3; i++) {
            int x = spots[i][0], z = spots[i][1];
            if (soviet) {
                if (i == 0) {
                    b.strategic(x, 0, z, MilType.ISKANDER, 180);
                } else {
                    b.milVehicle(x, 0, z, MilType.BM_21_GRAD, 180);
                }
            } else {
                b.milVehicle(x, 0, z, MilType.M142_HIMARS, 180);
            }
            Deco.camoNet(b, x - 7, z - 7, x + 7, z + 7, 7, false);
            Deco.sandbags(b, x - 6, 0, z + 8, x + 6, z + 8);
        }
        b.milVehicle(40, 0, 36, soviet ? MilType.KAMAZ : MilType.M939, 0);
        Shapes.hut(b, 3, 0, 32, 5, 9, soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        Shapes.crates(b, 9, 0, 42);
        b.chest(5, 0, 36, Direction.SOUTH, "camp_supplies", false);
        b.pair(23, 0, 20, f, 20);
        b.pair(8, 0, 40, f, 14);
    }

    // ------------------------------------------------------------------ bunkers (lot 7)
    /** Ligne fortifiée nord-sud : tranchée, casemates vers l'ennemi, barbelés. L'ennemi est à l'est pour le camp américain. */
    private void fortifiedLine(boolean soviet) {
        Faction f = soviet ? Faction.SOVIET : Faction.GARRISON;
        b.ground(8, 0, 39, 47, s(Blocks.COARSE_DIRT), s(Blocks.DIRT), 16);
        // tranchée
        fill(16, -3, 0, 18, -1, 47, Blocks.AIR);
        fill(16, -4, 0, 18, -4, 47, Blocks.SPRUCE_PLANKS);
        fill(15, -3, 0, 15, -1, 47, Blocks.STRIPPED_SPRUCE_LOG);
        fill(19, -3, 0, 19, -1, 47, Blocks.STRIPPED_SPRUCE_LOG);
        b.fill(mx(16), -3, 1, mx(16), -1, 1, B.facing(Blocks.LADDER, mirror ? Direction.WEST : Direction.EAST));
        Deco.sandbags(b, mx(20), 0, 2, mx(20), 45);
        Deco.barbedWire(b, mx(34), 0, 0, mx(34), 47);
        Deco.barbedWire(b, mx(38), 0, 0, mx(38), 47);
        for (int z : new int[]{6, 32}) {
            walls(21, 0, z, 28, 3, z + 9, Blocks.LIGHT_GRAY_CONCRETE);
            fill(21, 4, z, 28, 5, z + 9, Blocks.GRAY_CONCRETE);
            fill(22, 6, z + 1, 27, 6, z + 8, Blocks.GRASS_BLOCK);
            fill(28, 2, z + 2, 28, 2, z + 7, Blocks.AIR);
            fill(21, 0, z + 4, 21, 1, z + 5, Blocks.AIR);
            b.turret(mx(26), 1, z + 4, MountedGunEntity.Kind.MG42, mirror ? 90 : -90, f);
            fill(26, 0, z + 4, 26, 0, z + 4, Blocks.SMOOTH_STONE);
            put(24, 3, z + 4, Blocks.SEA_LANTERN);
            b.chest(mx(22), 0, z + 8, Direction.NORTH, "camp_supplies", false);
        }
        for (int z = 4; z <= 44; z += 10) {
            b.mine(mx(36), 0, z, soviet);
        }
        b.pair(mx(11), 0, 24, f, 12);
    }

    private void shelter(boolean soviet) {
        b.ground(0, 0, 31, 31, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 16);
        for (int i = 0; i < 6; i++) {
            Shapes.disc(b, 16, i, 12, 10 - i * 1.5, s(i > 3 ? Blocks.GRASS_BLOCK : Blocks.DIRT));
        }
        fill(13, 0, 18, 19, 4, 22, Blocks.LIGHT_GRAY_CONCRETE);
        fill(15, 0, 14, 17, 2, 22, Blocks.AIR);
        fill(15, 0, 22, 17, 2, 22, Blocks.IRON_BARS);
        fill(15, 0, 22, 15, 1, 22, Blocks.AIR);
        put(14, 3, 23, Blocks.YELLOW_CONCRETE);
        put(16, 3, 23, Blocks.BLACK_CONCRETE);
        put(18, 3, 23, Blocks.YELLOW_CONCRETE);
        // abri profond
        fill(6, -12, 4, 26, -6, 20, Blocks.GRAY_CONCRETE);
        fill(7, -11, 5, 25, -7, 19, Blocks.AIR);
        fill(16, -11, 14, 16, -1, 14, Blocks.GRAY_CONCRETE);
        b.fill(mx(16), -11, 15, mx(16), -1, 15, B.facing(Blocks.LADDER, Direction.SOUTH));
        for (int x = 9; x <= 23; x += 4) {
            Deco.bed(b, mx(x), -11, 6, Direction.NORTH, soviet ? Blocks.RED_BED : Blocks.GREEN_BED);
            put(x, -11, 18, Blocks.BARREL);
            put(x, -10, 18, Blocks.BARREL);
            put(x, -7, 12, Blocks.SEA_LANTERN);
        }
        b.set(mx(8), -11, 16, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.chest(mx(24), -11, 16, Direction.WEST, "camp_supplies", false);
        b.chest(mx(24), -11, 8, Direction.WEST, "lab", false);
        b.bot(mx(16), -11, 11, soviet ? Faction.SOVIET : Faction.GARRISON, BotRole.MEDIC, 6);
    }

    // ------------------------------------------------------------------ laboratoires (lot 7)
    private void experiments() {
        b.ground(0, 0, 63, 63, s(Blocks.COARSE_DIRT), s(Blocks.DIRT), 24);
        Deco.fence(b, 2, 2, 2, 61, 4);
        Deco.fence(b, 61, 2, 61, 61, 4);
        Deco.fence(b, 2, 2, 61, 2, 4);
        Deco.fence(b, 2, 61, 28, 61, 4);
        Deco.fence(b, 36, 61, 61, 61, 4);
        Deco.gate(b, 29, 61, 35, 61, Direction.NORTH);
        for (int z = 56; z <= 60; z += 2) {
            put(30, 0, z, Blocks.YELLOW_CONCRETE);
            put(34, 0, z, Blocks.YELLOW_CONCRETE);
        }
        // bâtiment principal
        walls(12, 0, 12, 52, 7, 40, Blocks.WHITE_CONCRETE);
        fill(12, 8, 12, 52, 8, 40, Blocks.LIGHT_GRAY_CONCRETE);
        fill(12, -1, 12, 52, -1, 40, Blocks.SMOOTH_QUARTZ);
        fill(30, 0, 40, 34, 3, 40, Blocks.AIR);
        for (int x = 18; x <= 46; x += 7) {
            put(x, 7, 26, Blocks.SEA_LANTERN);
            put(x, 7, 34, Blocks.SEA_LANTERN);
        }
        // cellules de confinement
        for (int x = 14; x <= 44; x += 10) {
            walls(x, 0, 14, x + 7, 4, 21, Blocks.IRON_BLOCK);
            fill(x + 1, 1, 21, x + 6, 3, 21, Blocks.TINTED_GLASS);
            fill(x, 5, 14, x + 7, 5, 21, Blocks.IRON_BLOCK);
            put(x + 2, 0, 16, Blocks.COBWEB);
            put(x + 3, 4, 17, Blocks.SEA_LANTERN);
            b.animal(mx(x + 4), 0, 18, x % 20 == 4 ? EntityType.HUSK : EntityType.ZOMBIE_VILLAGER);
        }
        // cuves et paillasses
        for (int x = 16; x <= 48; x += 8) {
            fill(x, 0, 30, x + 1, 0, 31, Blocks.IRON_BLOCK);
            fill(x, 1, 30, x + 1, 3, 31, Blocks.LIME_STAINED_GLASS);
            fill(x, 4, 30, x + 1, 4, 31, Blocks.IRON_BLOCK);
            fill(x, 0, 36, x + 2, 0, 36, Blocks.SMOOTH_STONE);
            put(x, 1, 36, Blocks.BREWING_STAND);
        }
        b.chest(mx(50), 0, 38, Direction.WEST, "lab", false);
        b.chest(mx(14), 0, 38, Direction.EAST, "lab", false);
        b.bot(mx(24), 0, 27, Faction.CIVILIAN, BotRole.SCIENTIST, 8);
        b.bot(mx(40), 0, 27, Faction.CIVILIAN, BotRole.SCIENTIST, 8);
        b.pair(mx(32), 0, 50, Faction.FALCON, 14);
        b.pair(mx(20), 0, 35, Faction.FALCON, 8);
        for (int[] t : new int[][]{{8, 46}, {48, 46}}) {
            Shapes.tent(b, t[0], 0, t[1], 8, Blocks.WHITE_WOOL);
        }
    }

    private void fakeFactory() {
        b.ground(0, 0, 63, 63, s(Blocks.STONE), s(Blocks.STONE), 36);
        walls(8, 0, 10, 52, 10, 42, Blocks.BRICKS);
        for (int i = 0; i < 5; i++) {
            fill(8 + i * 9, 11, 10, 8 + i * 9 + 8, 11, 42, Blocks.DEEPSLATE_TILES);
            fill(8 + i * 9, 12, 10, 8 + i * 9 + 4, 13, 42, Blocks.DEEPSLATE_TILES);
        }
        for (int x = 12; x <= 48; x += 6) {
            fill(x, 3, 42, x + 2, 7, 42, Blocks.GRAY_STAINED_GLASS);
        }
        fill(28, 0, 42, 32, 4, 42, Blocks.AIR);
        for (int x : new int[]{12, 22}) {
            Shapes.cylinder(b, mx(x), 0, 52, 2.4, 30, s(Blocks.BRICKS), true);
            put(x, 31, 52, Blocks.CAMPFIRE);
        }
        // façade : de fausses machines et des caisses de conserves
        for (int x = 14; x <= 46; x += 8) {
            fill(x, 0, 16, x + 3, 2, 18, Blocks.IRON_BLOCK);
            put(x + 1, 3, 17, Blocks.BLAST_FURNACE);
            put(x, 0, 30, Blocks.BARREL);
            put(x + 1, 0, 30, Blocks.BARREL);
            put(x, 8, 26, Blocks.SEA_LANTERN);
        }
        b.bot(mx(30), 0, 36, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        // sous la trappe : l'atelier d'armes
        fill(8, -12, 10, 52, -6, 42, Blocks.GRAY_CONCRETE);
        fill(9, -11, 11, 51, -7, 41, Blocks.AIR);
        fill(46, -11, 36, 46, -1, 36, Blocks.GRAY_CONCRETE);
        b.fill(mx(46), -11, 37, mx(46), -1, 37, B.facing(Blocks.LADDER, Direction.SOUTH));
        put(46, -1, 37, Blocks.AIR);
        b.set(mx(46), 0, 37, Blocks.SPRUCE_TRAPDOOR.defaultBlockState());
        Shapes.crates(b, mx(48), 0, 36);
        for (int x = 12; x <= 48; x += 4) {
            Deco.armoryRack(b, mx(x), -11, 12, Direction.SOUTH);
            put(x, -7, 26, Blocks.SEA_LANTERN);
        }
        for (int x = 14; x <= 42; x += 7) {
            fill(x, -11, 24, x + 3, -11, 24, Blocks.SMITHING_TABLE);
            put(x + 1, -10, 24, Blocks.LIGHTNING_ROD);
            Shapes.crates(b, mx(x), -11, 34);
        }
        b.chest(mx(10), -11, 40, Direction.NORTH, "cartel_safe", false);
        b.chest(mx(12), -11, 40, Direction.NORTH, "lab", false);
        b.pair(mx(20), -11, 30, Faction.FALCON, 12);
        b.pair(mx(40), -11, 20, Faction.FALCON, 12);
    }

    /** Laboratoire sous la cabane, version agrandie : une galerie et deux salles de plus à l'est du laboratoire. */
    static void labWing(B b) {
        // repère du site « secret_lab » (48 x 48) : le laboratoire s'arrête au mur x = 37
        b.fill(38, -14, 14, 82, -7, 34, Blocks.WHITE_CONCRETE);
        b.fill(37, -12, 22, 50, -10, 24, Blocks.AIR);
        b.fill(51, -12, 15, 65, -9, 33, Blocks.AIR);
        b.fill(67, -12, 15, 81, -9, 33, Blocks.AIR);
        b.fill(66, -12, 22, 66, -10, 24, Blocks.AIR);
        b.fill(38, -13, 14, 82, -13, 34, Blocks.SMOOTH_QUARTZ);
        for (int x = 42; x <= 80; x += 6) {
            b.set(x, -8, 24, Blocks.SEA_LANTERN);
            b.set(x, -8, 17, Blocks.SEA_LANTERN);
        }
        for (int x = 53; x <= 63; x += 5) {
            b.fill(x, -12, 17, x + 1, -12, 18, Blocks.IRON_BLOCK);
            b.fill(x, -11, 17, x + 1, -10, 18, Blocks.LIME_STAINED_GLASS);
            b.fill(x, -12, 29, x + 2, -12, 29, Blocks.SMOOTH_STONE);
            b.set(x, -11, 29, Blocks.BREWING_STAND);
        }
        for (int z = 17; z <= 31; z += 2) {
            b.fill(80, -12, z, 80, -12, z, Blocks.OBSERVER);
            b.fill(80, -11, z, 80, -11, z, Blocks.IRON_BLOCK);
        }
        b.fill(68, -12, 15, 74, -10, 15, Blocks.BOOKSHELF);
        b.chest(70, -12, 32, Direction.NORTH, "lab", false);
        b.chest(76, -12, 16, Direction.SOUTH, "cartel_safe", false);
        b.bot(58, -12, 24, Faction.CIVILIAN, BotRole.SCIENTIST, 6);
        b.pair(72, -12, 24, Faction.FALCON, 6);
    }
}
