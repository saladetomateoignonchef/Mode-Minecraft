package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.item.BossCardItem;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.scenario.Grade;
import fr.modeminecraft.scenario.RankDoorBlock;
import fr.modeminecraft.scenario.Side;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import static fr.modeminecraft.world.city.BaseCompounds.*;

/**
 * Complexe de commandement des deux bases (cahiers « bunker de commandement » et « bunker du Général ») : deux
 * ouvrages de surface de 2 x 2 chunks et, sous terre, deux niveaux chacun reliés par un tunnel blindé fermé par un
 * sas à carte Niveau 5.
 *
 * <p>Repère du souterrain : origine au coin du bunker du Général, x de 0 à 95 (le commandement commence à x = 64),
 * z de 0 à 31. Niveau -1 : pieds à y = -7 ; niveau -2 et tunnel : pieds à y = -14.
 */
final class CommandBunker {
    private CommandBunker() {}

    private static final int L1 = -7, L2 = -14;

    private static Side side(boolean soviet) {
        return soviet ? Side.SOVIET : Side.US;
    }

    // ================================================================ portes
    private static void pair(B b, BlockState s, int x, int y, int z) {
        b.set(x, y, z, s);
        b.set(x, y + 1, z, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    /** Porte double : (x, z) et son voisin à l'est (porte face au nord ou au sud) ou au sud (face à l'est ou à l'ouest). */
    private static void doubleDoor(B b, BlockState door, int x, int y, int z, Direction facing) {
        int x2 = facing.getAxis() == Direction.Axis.Z ? x + 1 : x, z2 = facing.getAxis() == Direction.Axis.X ? z + 1 : z;
        boolean firstIsLeft = facing == Direction.EAST || facing == Direction.NORTH;
        BlockState s = door.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        pair(b, s.setValue(BlockStateProperties.DOOR_HINGE, firstIsLeft ? DoorHingeSide.LEFT : DoorHingeSide.RIGHT), x, y, z);
        pair(b, s.setValue(BlockStateProperties.DOOR_HINGE, firstIsLeft ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT), x2, y, z2);
    }

    private static void officerDoor(B b, int x, int y, int z, Direction facing) {
        doubleDoor(b, ModBlocks.RANK_SECURITY_DOOR.get().defaultBlockState()
                .setValue(RankDoorBlock.RANK, Math.max(1, Grade.LIEUTENANT.ordinal())), x, y, z, facing);
    }

    private static void cardDoor(B b, int x, int y, int z, Direction facing) {
        doubleDoor(b, ModBlocks.KEYCARD_BLAST_DOOR.get().defaultBlockState(), x, y, z, facing);
    }

    private static void terminal(B b, int x, int y, int z, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.KEYCARD_TERMINAL.get(), facing));
    }

    /** Porte intérieure ordinaire (fer, boutons de chaque côté) dans un mur. */
    private static void innerDoor(B b, int x, int y, int z, Direction facing) {
        door(b, x, y, z, facing, false);
        Direction right = facing.getClockWise();
        button(b, x + right.getStepX() + facing.getStepX(), y + 1, z + right.getStepZ() + facing.getStepZ(), facing);
        button(b, x + right.getStepX() - facing.getStepX(), y + 1, z + right.getStepZ() - facing.getStepZ(), facing.getOpposite());
    }

    /** Clôture barbelée sur le contour d'un rectangle. */
    private static void perimeter(B b, int x0, int z0, int x1, int z1, int h) {
        Deco.fence(b, x0, z0, x1, z0, h);
        Deco.fence(b, x0, z1, x1, z1, h);
        Deco.fence(b, x0, z0, x0, z1, h);
        Deco.fence(b, x1, z0, x1, z1, h);
    }

    // ================================================================ surface : bunker de commandement (32 x 32)
    static void surface(B b, boolean soviet) {
        b.zone = soviet ? fr.modeminecraft.block.security.SecurityFenceBlock.Sign.USSR : fr.modeminecraft.block.security.SecurityFenceBlock.Sign.US;
        Side side = side(soviet);
        Block concrete = soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block hazA = soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
        Block hazB = soviet ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE;
        b.ground(0, 0, 31, 31, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 26);
        perimeter(b, 1, 1, 30, 30, 2);
        b.fill(13, 0, 30, 18, 3, 30, Blocks.AIR);
        Deco.gate(b, 13, 30, 18, 30, Direction.NORTH);
        // casemate semi-enterrée sous son talus de terre
        for (int x = 4; x <= 27; x++) {
            for (int z = 5; z <= 24; z++) {
                int d = Math.max(Math.max(7 - x, x - 24), Math.max(8 - z, z - 21));
                if (d < 1 || z > 21 && x >= 12 && x <= 19) {
                    continue;
                }
                int top = 4 - d;
                if (soviet && (x + z) % 7 == 0) {
                    b.fill(x, 0, z, x, top, z, Blocks.GRAY_CONCRETE);          // dalles de béton inclinées
                } else {
                    b.fill(x, 0, z, x, top - 1, z, Blocks.DIRT);
                    b.set(x, top, z, Blocks.GRASS_BLOCK);
                    if ((x * 7 + z * 13) % 5 == 0) {
                        b.set(x, top + 1, z, Blocks.MOSS_CARPET);
                    }
                }
            }
        }
        for (int x = 7; x <= 24; x++) {
            for (int z = 8; z <= 21; z++) {
                boolean wall = x == 7 || x == 24 || z == 8 || z == 21;
                Block m = (x * 5 + z * 3) % 9 == 0 ? Blocks.CRACKED_STONE_BRICKS : (x + z) % 5 == 0 ? Blocks.POLISHED_ANDESITE : concrete;
                b.fill(x, 0, z, x, 4, z, wall ? m : Blocks.AIR);
                b.set(x, -1, z, Blocks.POLISHED_DEEPSLATE);
                b.set(x, 5, z, concrete);
                if (x > 8 && x < 23 && z > 9 && z < 20) {
                    b.set(x, 6, z, (x * 3 + z) % 4 == 0 ? Blocks.MOSS_BLOCK : Blocks.GRASS_BLOCK);
                } else {
                    b.set(x, 6, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
        }
        // passage couvert et porte blindée
        for (int z = 22; z <= 26; z++) {
            b.fill(13, 0, z, 13, 3, z, concrete);
            b.fill(18, 0, z, 18, 3, z, concrete);
            b.fill(14, 0, z, 17, 3, z, Blocks.AIR);
            b.fill(13, 4, z, 18, 4, z, concrete);
            b.set(14, -1, z, hazA);
            b.set(17, -1, z, hazA);
        }
        for (int x = 13; x <= 18; x++) {
            b.set(x, 3, 26, x % 2 == 0 ? hazA : hazB);
        }
        for (int y = 0; y <= 2; y++) {
            b.set(14, y, 21, y % 2 == 0 ? hazA : hazB);
            b.set(17, y, 21, y % 2 == 0 ? hazB : hazA);
        }
        officerDoor(b, 15, 0, 21, Direction.SOUTH);
        b.set(15, 2, 21, Blocks.REDSTONE_BLOCK);
        b.set(16, 2, 21, Blocks.EMERALD_BLOCK);                                  // voyants rouge / vert
        b.set(15, 3, 23, Blocks.SEA_LANTERN);
        b.set(16, 3, 9, Blocks.SEA_LANTERN);
        sign(b, 15, 4, 27, Direction.SOUTH, "★", soviet ? "КОМАНДНЫЙ" : "NORAD / US", soviet ? "БУНКЕР" : "COMMAND", soviet ? "" : "BUNKER");
        sign(b, 16, 4, 27, Direction.SOUTH, "★", "Grade requis", "LIEUTENANT", "★");
        lightGrid(b, 8, 1, 9, 23, 20);
        // poste de contrôle : sacs de sable, barrière levante, sentinelles
        Deco.sandbags(b, 7, 0, 26, 11, 26);
        Deco.sandbags(b, 20, 0, 26, 24, 26);
        b.fill(19, 0, 28, 19, 1, 28, Blocks.IRON_BLOCK);
        for (int x = 14; x <= 18; x++) {
            b.set(x, 1, 28, x % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
        }
        b.fill(14, 1, 28, 16, 1, 28, Blocks.AIR);                                // barrière relevée pour le passage
        b.bot(11, 0, 28, side.ally, BotRole.SOLDIER, 2);
        b.bot(21, 0, 28, side.ally, BotRole.SOLDIER, 2);
        // prises d'air, antenne, radar, filet
        for (int[] v : new int[][]{{5, 9}, {26, 12}, {5, 18}}) {
            b.fill(v[0], 2, v[1], v[0], 5, v[1], Blocks.IRON_BARS);
            b.set(v[0], 6, v[1], Blocks.IRON_TRAPDOOR);
        }
        dec(b, "radar_dish", 20, 7, 12, Direction.SOUTH);
        b.fill(10, 7, 12, 10, 12, 12, Blocks.IRON_BARS);
        b.set(10, 13, 12, Blocks.REDSTONE_BLOCK);
        b.set(10, 14, 12, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        dec(b, "wall_siren", 8, 7, 19, Direction.SOUTH);
        for (int[] l : new int[][]{{3, 3}, {28, 3}, {3, 27}, {28, 27}}) {
            dec(b, "base_floodlight", l[0], 0, l[1], Direction.SOUTH);
        }
        // issue de secours : trappe verrouillée (bouton à l'intérieur seulement)
        b.walls(27, 0, 15, 29, 0, 17, Blocks.STONE_BRICK_WALL.defaultBlockState());
        b.set(28, 0, 17, Blocks.AIR);
        if (soviet) {
            star(b, 10, 4, 21, Blocks.RED_CONCRETE, null);
        }
        ScenarioBuildings.flag(b, 20, 3, 22, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 11, 3, 22, Direction.SOUTH, side);
    }

    // ================================================================ surface : bunker du Général (32 x 32)
    static void generalSurface(B b, Side side) {
        boolean soviet = side == Side.SOVIET;
        Block hazA = soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
        b.ground(0, 0, 31, 31, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 26);
        // périmètre de haute sécurité : double grillage et barbelés
        perimeter(b, 0, 0, 31, 31, 3);
        perimeter(b, 2, 2, 29, 29, 2);
        b.fill(14, 0, 29, 17, 4, 31, Blocks.AIR);
        for (int z = 20; z <= 31; z++) {
            b.set(13, -1, z, hazA);
            b.set(18, -1, z, hazA);
        }
        // ouvrage biseauté en béton armé
        Foot work = rect(8, 6, 23, 18, 3);
        for (int x = 8; x <= 23; x++) {
            for (int z = 6; z <= 18; z++) {
                if (!work.in(x, z)) {
                    continue;
                }
                boolean wall = edge(work, x, z);
                for (int y = 0; y <= 4; y++) {
                    int h = Math.floorMod(x * 7 + y * 11 + z * 5, 9);
                    Block m = y == 0 || y == 4 ? Blocks.GRAY_CONCRETE : h == 0 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS
                            : h == 1 ? Blocks.POLISHED_ANDESITE : h < 4 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.POLISHED_BLACKSTONE_BRICKS;
                    b.set(x, y, z, wall ? m : Blocks.AIR);
                }
                b.set(x, -1, z, Blocks.POLISHED_DEEPSLATE);
                b.set(x, 5, z, Blocks.GRAY_CONCRETE);
                if (wall) {
                    b.set(x, 6, z, B.slab(Blocks.POLISHED_BLACKSTONE_SLAB, false));
                }
            }
        }
        // contreforts inclinés
        for (int[] c : new int[][]{{7, 10, 0}, {7, 14, 0}, {24, 10, 1}, {24, 14, 1}, {13, 5, 2}, {18, 5, 2}}) {
            Direction toWall = c[2] == 0 ? Direction.EAST : c[2] == 1 ? Direction.WEST : Direction.SOUTH;
            b.fill(c[0], 0, c[1], c[0], 2, c[1], Blocks.GRAY_CONCRETE);
            b.set(c[0], 3, c[1], B.stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, toWall));
            b.set(c[0] - toWall.getStepX(), 0, c[1] - toWall.getStepZ(), B.stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, toWall));
        }
        // toiture technique : grilles, cheminées NBC, antenne, feu anticollision
        for (int x = 11; x <= 13; x++) {
            for (int z = 9; z <= 11; z++) {
                b.set(x, 6, z, Blocks.IRON_TRAPDOOR);
            }
        }
        for (int x : new int[]{17, 19, 21}) {
            b.fill(x, 6, 9, x, 7, 9, Blocks.IRON_BARS);
            b.set(x, 8, 9, Blocks.IRON_TRAPDOOR);
        }
        b.fill(20, 6, 14, 20, 11, 14, Blocks.IRON_BARS);
        b.set(20, 12, 14, Blocks.LIGHTNING_ROD);
        b.set(11, 6, 15, Blocks.REDSTONE_BLOCK);
        b.set(11, 7, 15, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        dec(b, "emergency_generator", 16, 6, 13, Direction.SOUTH);
        // porche, auvent, porte blindée à carte
        cardDoor(b, 15, 0, 18, Direction.SOUTH);
        terminal(b, 17, 1, 19, Direction.SOUTH);
        b.fill(12, 4, 19, 19, 4, 20, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        for (int x : new int[]{12, 19}) {
            b.fill(x, 0, 20, x, 3, 20, Blocks.IRON_BARS);
            b.set(x, 2, 19, hazA);
        }
        b.fill(14, 0, 18, 14, 2, 18, hazA);
        b.fill(17, 0, 18, 17, 2, 18, hazA);
        sign(b, 15, 2, 19, Direction.SOUTH, "⚠", soviet ? "ЗАПРЕТНАЯ" : "RESTRICTED", soviet ? "ЗОНА" : "AREA", "⚠");
        sign(b, 16, 2, 19, Direction.SOUTH, "★", soviet ? "БУНКЕР" : "GENERAL'S", soviet ? "ГЕНЕРАЛА" : "BUNKER", "★");
        ScenarioBuildings.flag(b, 13, 3, 19, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 18, 3, 19, Direction.SOUTH, side);
        Deco.sandbags(b, 9, 0, 20, 11, 20);
        Deco.sandbags(b, 20, 0, 20, 22, 20);
        b.set(16, 4, 12, Blocks.SEA_LANTERN);
        lightGrid(b, 9, 1, 7, 22, 17);
        // cour : tourelles, stationnement du Général, caisses, projecteurs
        b.turret(10, 0, 24, soviet ? fr.modeminecraft.entity.MountedGunEntity.Kind.DSHK : fr.modeminecraft.entity.MountedGunEntity.Kind.M2, 0, side.ally);
        b.turret(21, 0, 24, soviet ? fr.modeminecraft.entity.MountedGunEntity.Kind.DSHK : fr.modeminecraft.entity.MountedGunEntity.Kind.M2, 0, side.ally);
        Deco.sandbags(b, 8, 0, 25, 11, 25);
        Deco.sandbags(b, 20, 0, 25, 23, 25);
        for (int z = 21; z <= 28; z++) {
            b.set(22 + 1, -1, z, hazA);
            b.set(28, -1, z, hazA);
        }
        b.milVehicle(25, 0, 24, soviet ? MilType.TIGR : MilType.M_ATV, 0);
        sign(b, 26, 1, 3, Direction.SOUTH, "", soviet ? "СТОЯНКА" : "RESERVED", soviet ? "ГЕНЕРАЛА" : "GENERAL", "");
        b.chest(5, 0, 7, Direction.EAST, "military_base", false);
        dec(b, "crate_stack", 5, 0, 10, Direction.EAST);
        dec(b, "ammo_crates_us", 5, 0, 12, Direction.EAST);
        for (int[] l : new int[][]{{4, 4}, {27, 4}, {4, 27}, {27, 19}}) {
            b.fill(l[0], 0, l[1], l[0], 3, l[1], Blocks.IRON_BARS);
            dec(b, "base_floodlight", l[0], 4, l[1], Direction.SOUTH);
        }
        b.bot(13, 0, 23, side.ally, BotRole.SOLDIER, 2);
        b.bot(18, 0, 23, side.ally, BotRole.SOLDIER, 2);
    }

    // ================================================================ souterrain
    static void underground(B b, boolean soviet) {
        Side side = side(soviet);
        Block wall = soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block accent = soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        Block floor = soviet ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE;
        Block lamp = soviet ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN;
        for (int[] r : new int[][]{{2, 2, 29, 29}, {57, 0, 94, 31}}) {
            level(b, r[0], r[1], r[2], r[3], L1, 4, wall, floor, lamp);
            level(b, r[0], r[1], r[2], r[3], L2, 5, wall, floor, lamp);
            b.fill(r[0], -2, r[1], r[2], -2, r[3], Blocks.STONE);
        }
        tunnel(b, soviet, wall, floor, lamp);
        generalRooms(b, side, soviet, wall, accent);
        commandRooms(b, side, soviet, wall, accent);
        // escaliers (creusés en dernier, ils traversent les planchers)
        stair(b, 75, 10, Direction.SOUTH, 0, wall, true);
        stair(b, 83, 22, Direction.EAST, L1, wall, false);
        stair(b, 15, 15, Direction.NORTH, 0, wall, true);
        stair(b, 4, 18, Direction.SOUTH, L1, wall, false);
        // issue de secours du commandement
        b.fill(92, L1, 16, 92, -1, 16, B.facing(Blocks.LADDER, Direction.WEST));
        b.fill(93, L1, 16, 93, -1, 16, wall);
        b.set(92, 0, 16, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.BOTTOM));
        button(b, 92, -2, 15, Direction.NORTH);
        b.set(92, -2, 16, B.facing(Blocks.LADDER, Direction.WEST));
        if (!soviet) {
            BossVaults.build(b, 76, L2, 29, 8, true, BossCardItem.VaultType.FOREST_BUNKER);
        }
    }

    /** Coque en béton d'un niveau (plancher, plafond, murs) avec éclairage encastré. */
    private static void level(B b, int x0, int z0, int x1, int z1, int y, int height, Block wall, Block floor, Block lamp) {
        b.fill(x0, y - 1, z0, x1, y - 1, z1, floor);
        b.fill(x0, y, z0, x1, y + height - 1, z1, wall);
        b.fill(x0 + 1, y, z0 + 1, x1 - 1, y + height - 1, z1 - 1, Blocks.AIR);
        b.fill(x0, y + height, z0, x1, y + height, z1, Blocks.POLISHED_DEEPSLATE);
        for (int x = x0 + 3; x < x1; x += 5) {
            for (int z = z0 + 3; z < z1; z += 5) {
                b.set(x, y + height, z, lamp);
            }
        }
        lightGrid(b, x0, y, z0, x1 - 1, z1 - 1);
        lightGrid(b, x0 + 1, y + 2, z0 + 1, x1 - 1, z1 - 1);
    }

    /** Volée de 7 marches de 2 blocs de large descendant d'un niveau. */
    private static void stair(B b, int x, int z, Direction dir, int top, Block wall, boolean enclosed) {
        Direction across = dir.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
        for (int i = 0; i < 7; i++) {
            int y = top - 1 - i;
            for (int k = -1; k <= 2; k++) {
                int px = x + dir.getStepX() * i + across.getStepX() * k, pz = z + dir.getStepZ() * i + across.getStepZ() * k;
                if (k == -1 || k == 2) {
                    if (enclosed) {
                        b.fill(px, y, pz, px, Math.min(y + 3, -1), pz, wall);
                    }
                    continue;
                }
                if (y - 1 >= top - 8) {
                    b.fill(px, top - 7, pz, px, y - 1, pz, wall);
                }
                b.set(px, y, pz, B.stairs(Blocks.POLISHED_BLACKSTONE_BRICK_STAIRS, dir.getOpposite()));
                b.fill(px, y + 1, pz, px, y + 3, pz, Blocks.AIR);
            }
        }
    }

    private static void tunnel(B b, boolean soviet, Block wall, Block floor, Block lamp) {
        b.fill(29, L2 - 2, 13, 57, L2 - 2, 19, Blocks.POLISHED_DEEPSLATE);
        b.fill(29, L2 - 1, 13, 57, L2 - 1, 19, floor);
        b.fill(29, L2, 13, 57, L2 + 3, 19, wall);
        b.fill(29, L2, 14, 57, L2 + 3, 18, Blocks.AIR);
        b.fill(29, L2 + 4, 13, 57, L2 + 4, 19, Blocks.POLISHED_DEEPSLATE);
        for (int x = 29; x <= 57; x++) {
            // grille au sol, câbles dessous ; tuyaux gaz / incendie / air dans les parois
            b.set(x, L2 - 1, 16, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
            b.set(x, L2 - 2, 16, x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            for (int z : new int[]{13, 19}) {
                b.set(x, L2 + 1, z, z == 13 ? Blocks.YELLOW_CONCRETE : Blocks.BLUE_CONCRETE);
                b.set(x, L2 + 2, z, Blocks.RED_CONCRETE);
            }
            if (x % 4 == 1) {                                               // arches en béton armé
                for (int z : new int[]{14, 18}) {
                    b.fill(x, L2, z, x, L2 + 3, z, Blocks.STONE_BRICKS);
                }
                b.set(x, L2 + 3, 15, Blocks.STONE_BRICKS);
                b.set(x, L2 + 3, 17, Blocks.STONE_BRICKS);
                b.set(x, L2 + 4, 16, lamp);
            }
            if (x % 8 == 4) {
                b.set(x, L2 + 3, 13, Blocks.NOTE_BLOCK);
            }
        }
        lightGrid(b, 29, L2, 14, 56, 17);
        lightGrid(b, 30, L2 + 2, 14, 56, 17);
        // sas de 6 blocs, portes blindées à carte et terminaux à droite de chaque porte
        for (int x : new int[]{40, 47}) {
            b.fill(x, L2, 14, x, L2 + 3, 18, Blocks.IRON_BLOCK);
            b.set(x, L2 + 2, 15, soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE);
            b.set(x, L2 + 2, 16, Blocks.BLACK_CONCRETE);
        }
        cardDoor(b, 40, L2, 15, Direction.EAST);
        cardDoor(b, 47, L2, 15, Direction.WEST);
        terminal(b, 39, L2 + 1, 17, Direction.WEST);
        terminal(b, 41, L2 + 1, 14, Direction.EAST);
        terminal(b, 46, L2 + 1, 17, Direction.WEST);
        terminal(b, 48, L2 + 1, 14, Direction.EAST);
        sign(b, 39, L2 + 2, 14, Direction.WEST, "⚠ SAS ⚠", "NIVEAU 5", soviet ? "ДОСТУП" : "ACCESS", soviet ? "ЗАПРЕЩЁН" : "RESTRICTED");
        sign(b, 48, L2 + 2, 17, Direction.EAST, "⚠ SAS ⚠", "NIVEAU 5", soviet ? "ДОСТУП" : "ACCESS", soviet ? "ЗАПРЕЩЁН" : "RESTRICTED");
    }

    // ---------------------------------------------------------------- bunker du Général
    private static void generalRooms(B b, Side side, boolean soviet, Block wall, Block accent) {
        Block carpet = soviet ? Blocks.RED_CARPET : Blocks.BLUE_CARPET;
        // ---- niveau -1 : bureau, suite, salle de réunion
        b.fill(12, L1, 3, 12, L1 + 3, 13, wall);
        b.fill(19, L1, 3, 19, L1 + 3, 13, wall);
        b.fill(3, L1, 17, 28, L1 + 3, 17, wall);
        innerDoor(b, 12, L1, 6, Direction.WEST);
        innerDoor(b, 19, L1, 11, Direction.EAST);
        b.fill(9, L1, 17, 10, L1 + 2, 17, Blocks.AIR);
        // bureau du Général
        b.fill(4, L1, 9, 10, L1, 12, carpet);
        for (int x = 6; x <= 8; x++) {
            b.set(x, L1, 7, B.slab(Blocks.DARK_OAK_SLAB, true));
        }
        dec(b, "red_hotline_phone", 6, L1 + 1, 7, Direction.SOUTH);
        dec(b, "computer_monitor", 8, L1 + 1, 7, Direction.SOUTH);
        b.set(7, L1, 5, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
        ScenarioBuildings.flag(b, 5, L1 + 2, 3, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 9, L1 + 2, 3, Direction.SOUTH, side);
        dec(b, "map_board", 7, L1 + 1, 3, Direction.SOUTH);
        dec(b, "code_safe", 3, L1, 4, Direction.EAST);
        dec(b, "filing_cabinet", 3, L1, 8, Direction.EAST);
        dec(b, "archive_cabinet", 3, L1, 10, Direction.EAST);
        // suite privée (lit et casier du joueur devenu Général)
        b.fill(20, L1, 6, 24, L1, 10, carpet);
        Deco.bed(b, 21, L1, 7, Direction.NORTH, soviet ? Blocks.RED_BED : Blocks.BLUE_BED);
        b.set(22, L1, 6, Blocks.DARK_OAK_PLANKS);
        b.set(22, L1 + 1, 6, Blocks.LANTERN);
        b.set(26, L1, 4, B.facing(ModBlocks.BARRACKS_LOCKER.get(), Direction.SOUTH));
        b.fill(28, L1, 6, 28, L1 + 2, 10, Blocks.BOOKSHELF);
        dec(b, "shower_cabin", 27, L1, 13, Direction.NORTH);
        dec(b, "bathroom_sink", 25, L1, 13, Direction.NORTH);
        b.fill(24, L1, 12, 24, L1 + 2, 13, Blocks.WHITE_CONCRETE);
        // salle de réunion : table ovale, six sièges, écran, café
        b.fill(12, L1, 22, 19, L1, 24, B.slab(Blocks.DARK_OAK_SLAB, true));
        for (int x = 13; x <= 18; x += 2) {
            b.set(x, L1, 21, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            b.set(x, L1, 25, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        for (int x = 13; x <= 18; x += 2) {
            dec(b, "tactical_screen", x, L1 + 1, 28, Direction.NORTH);
        }
        dec(b, "coffee_machine", 27, L1, 20, Direction.WEST);
        dec(b, "cooler_box", 27, L1, 22, Direction.WEST);
        ScenarioBuildings.flag(b, 3, L1 + 2, 27, Direction.EAST, side);
        b.bot(8, L1, 22, side.ally, BotRole.OFFICER, 2);
        sign(b, 11, L1 + 2, 6, Direction.WEST, "", soviet ? "КАБИНЕТ" : "GENERAL'S", soviet ? "ГЕНЕРАЛА" : "OFFICE", "");
        // ---- niveau -2 : poste de tir, armurerie privée, électricité et filtration
        b.fill(3, L2, 11, 28, L2 + 4, 11, wall);
        innerDoor(b, 15, L2, 11, Direction.NORTH);
        b.fill(3, L2, 20, 28, L2 + 4, 20, wall);
        b.fill(18, L2, 20, 18, L2 + 4, 28, wall);
        innerDoor(b, 13, L2, 20, Direction.SOUTH);
        for (int y = 0; y <= 2; y++) {
            b.fill(20, L2 + y, 20, 26, L2 + y, 20, Blocks.IRON_BARS);
        }
        b.fill(22, L2, 20, 23, L2 + 1, 20, Blocks.AIR);
        b.fill(8, L2, 5, 22, L2, 5, B.slab(Blocks.POLISHED_BLACKSTONE_SLAB, true));
        dec(b, "dual_key_station", 11, L2 + 1, 5, Direction.SOUTH);
        dec(b, "dual_key_station", 19, L2 + 1, 5, Direction.SOUTH);
        dec(b, "us_launch_console", 15, L2 + 1, 5, Direction.SOUTH);
        dec(b, "red_hotline_phone", 9, L2 + 1, 5, Direction.SOUTH);
        dec(b, "nuclear_football", 21, L2 + 1, 5, Direction.SOUTH);
        b.fill(9, L2 + 1, 3, 21, L2 + 3, 3, Blocks.BLACK_CONCRETE);
        for (int x = 11; x <= 19; x += 4) {
            dec(b, "tactical_screen", x, L2 + 2, 4, Direction.SOUTH);
        }
        b.set(15, L2, 8, Blocks.RED_CONCRETE);                                 // bouton d'alerte sous capot
        b.set(15, L2 + 1, 8, Blocks.STONE_BUTTON.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        ScenarioBuildings.flag(b, 5, L2 + 3, 3, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 25, L2 + 3, 3, Direction.SOUTH, side);
        for (int x = 20; x <= 26; x += 2) {
            Deco.armoryRack(b, x, L2 + 1, 28, Direction.NORTH);
            b.chest(x, L2, 28, Direction.NORTH, "military_base", false);
        }
        dec(b, "weapon_locker", 28, L2, 23, Direction.WEST);
        dec(b, "weapon_locker", 28, L2, 25, Direction.WEST);
        dec(b, "grenade_crates", 19, L2, 27, Direction.EAST);
        dec(b, "emergency_generator", 8, L2, 24, Direction.EAST);
        dec(b, "emergency_generator", 8, L2, 27, Direction.EAST);
        dec(b, "electrical_cabinet", 11, L2, 28, Direction.NORTH);
        dec(b, "electrical_cabinet", 13, L2, 28, Direction.NORTH);
        b.fill(15, L2, 28, 16, L2 + 1, 28, Blocks.IRON_BLOCK);                   // filtres à air
        b.set(15, L2 + 2, 28, Blocks.IRON_TRAPDOOR);
        b.set(16, L2 + 2, 28, Blocks.IRON_TRAPDOOR);
        dec(b, "pipe_run", 17, L2 + 3, 24, Direction.WEST);
        b.bot(10, L2, 14, side.ally, BotRole.SOLDIER, 3);
        // le tunnel débouche à l'est
        b.fill(29, L2, 14, 29, L2 + 3, 18, Blocks.AIR);
    }

    // ---------------------------------------------------------------- bunker de commandement
    private static void commandRooms(B b, Side side, boolean soviet, Block wall, Block accent) {
        Faction f = side.ally;
        // ---- niveau -1 : sas, dortoir et cantine, infirmerie, générateurs
        b.fill(72, L1, 1, 72, L1 + 3, 20, wall);
        b.fill(79, L1, 1, 79, L1 + 3, 20, wall);
        b.fill(58, L1, 20, 93, L1 + 3, 20, wall);
        b.fill(58, L1, 25, 93, L1 + 3, 25, wall);
        innerDoor(b, 75, L1, 20, Direction.SOUTH);                               // sas de décontamination
        b.fill(76, L1, 20, 76, L1 + 1, 20, Blocks.AIR);
        dec(b, "shower_cabin", 73, L1, 18, Direction.EAST);
        dec(b, "shower_cabin", 73, L1, 19, Direction.EAST);
        for (int z = 18; z <= 19; z++) {
            dec(b, "school_locker", 78, L1, z, Direction.WEST);
        }
        b.fill(76, L1 + 3, 19, 77, L1 + 3, 19, Blocks.REDSTONE_BLOCK);
        sign(b, 74, L1 + 2, 21, Direction.SOUTH, soviet ? "ТРЕВОГА" : "DEFCON 2", soviet ? "КРАСНАЯ" : "RED ALERT", "Décontamination", "☢");
        for (int x : new int[]{65, 86}) {
            innerDoor(b, x, L1, 20, Direction.SOUTH);
            innerDoor(b, x, L1, 25, Direction.NORTH);
        }
        for (int x = 60; x <= 69; x += 3) {                                      // lits superposés et casiers
            dec(b, soviet ? "military_bunk_bed_soviet" : "military_bunk_bed_us", x, L1, 2, Direction.SOUTH);
            dec(b, soviet ? "locker_su_metal" : "locker_us_metal", x + 1, L1, 1, Direction.SOUTH);
        }
        b.fill(62, L1, 11, 67, L1, 12, B.slab(Blocks.SPRUCE_SLAB, true));        // cantine de survie
        for (int x = 62; x <= 67; x += 2) {
            b.set(x, L1, 10, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            b.set(x, L1, 13, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        dec(b, "cooler_box", 58, L1, 14, Direction.EAST);
        dec(b, "coffee_machine", 58, L1, 16, Direction.EAST);
        b.chest(58, L1, 18, Direction.EAST, "military_base", true);
        for (int z = 3; z <= 11; z += 4) {                                       // infirmerie
            dec(b, "hospital_stretcher", 84, L1, z, Direction.SOUTH);
            dec(b, "iv_stand", 85, L1, z, Direction.SOUTH);
        }
        for (int x = 88; x <= 93; x += 2) {
            dec(b, "medical_cabinet", x, L1, 1, Direction.SOUTH);
        }
        b.fill(82, L1 + 3, 6, 82, L1 + 3, 8, Blocks.SEA_LANTERN);
        b.bot(88, L1, 8, f, BotRole.MEDIC, 3);
        for (int x = 62; x <= 90; x += 7) {                                      // salle des générateurs
            dec(b, "emergency_generator", x, L1, 29, Direction.NORTH);
            dec(b, "electrical_cabinet", x + 2, L1, 30, Direction.NORTH);
            b.fill(x + 4, L1, 30, x + 4, L1 + 2, 30, Blocks.IRON_BLOCK);
            b.set(x + 4, L1 + 1, 29, B.facing(Blocks.LEVER, Direction.NORTH));
        }
        for (int x = 58; x <= 93; x++) {                                         // couloir : tuyaux et fléchage
            b.set(x, L1 + 3, 21, x % 6 < 2 ? Blocks.BLUE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS);
            b.set(x, L1 + 3, 24, x % 6 < 2 ? Blocks.RED_STAINED_GLASS : Blocks.YELLOW_STAINED_GLASS);
            if (x % 4 == 0 && x < 82) {
                b.set(x, L1, 22, Blocks.YELLOW_CARPET);
            }
        }
        b.bot(66, L1, 22, f, BotRole.SOLDIER, 4);
        // ---- niveau -2 : salle de guerre, bureau vitré du Général, communications, armurerie
        b.fill(65, L2, 1, 65, L2 + 4, 30, wall);
        b.fill(65, L2, 14, 65, L2 + 3, 18, Blocks.AIR);
        b.fill(58, L2, 12, 64, L2 + 4, 12, wall);
        b.fill(58, L2, 20, 93, L2 + 4, 20, wall);
        innerDoor(b, 61, L2, 12, Direction.NORTH);
        innerDoor(b, 61, L2, 20, Direction.SOUTH);
        innerDoor(b, 70, L2, 20, Direction.SOUTH);
        b.fill(90, L2, 20, 91, L2 + 2, 20, Blocks.AIR);
        b.fill(87, L2, 20, 87, L2 + 4, 30, wall);
        b.fill(87, L2, 27, 87, L2 + 1, 27, Blocks.AIR);
        // table tactique
        for (int x = 71; x <= 80; x++) {
            for (int z = 8; z <= 12; z++) {
                boolean land = (x * 5 + z * 7) % 6 > 1;
                b.set(x, L2, z, land ? ((x + z) % 4 == 0 ? Blocks.BROWN_CONCRETE : Blocks.LIME_CONCRETE) : Blocks.LIGHT_BLUE_CONCRETE);
            }
        }
        b.set(72, L2 + 1, 9, Blocks.RED_CANDLE);
        b.set(78, L2 + 1, 11, Blocks.BLUE_CANDLE);
        b.set(75, L2 + 1, 10, Blocks.END_ROD);
        // mur d'écrans
        b.fill(67, L2 + 1, 1, 85, L2 + 3, 1, Blocks.BLACK_CONCRETE);
        for (int x = 68; x <= 84; x += 3) {
            dec(b, "tactical_screen", x, L2 + 2, 2, Direction.SOUTH);
        }
        for (int z : new int[]{4, 16}) {                                         // postes opérateurs
            for (int x = 68; x <= 83; x += 3) {
                b.set(x, L2, z, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
                b.set(x + 1, L2, z, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
                dec(b, "computer_monitor", x, L2 + 1, z, Direction.SOUTH);
                dec(b, x % 2 == 0 ? "red_hotline_phone" : "filing_cabinet", x + 1, L2 + 1, z, Direction.SOUTH);
                dec(b, "office_chair", x, L2, z + 1, Direction.NORTH);
            }
        }
        b.bot(70, L2, 7, f, BotRole.OFFICER, 3);
        b.bot(82, L2, 14, f, BotRole.OFFICER, 3);
        b.bot(75, L2, 17, f, BotRole.OFFICER, 2);
        // bureau vitré du haut-commandement
        b.fill(87, L2, 1, 87, L2 + 3, 19, Blocks.GRAY_STAINED_GLASS);
        b.fill(87, L2 + 4, 1, 87, L2 + 4, 19, wall);
        officerDoor(b, 87, L2, 12, Direction.WEST);
        b.fill(89, L2, 5, 92, L2, 10, soviet ? Blocks.RED_CARPET : Blocks.BLUE_CARPET);
        for (int z = 6; z <= 8; z++) {
            b.set(90, L2, z, B.slab(Blocks.DARK_OAK_SLAB, true));
        }
        b.set(92, L2, 7, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.EAST));
        dec(b, "red_hotline_phone", 90, L2 + 1, 6, Direction.WEST);
        dec(b, "nuclear_football", 90, L2 + 1, 8, Direction.WEST);
        ScenarioBuildings.flag(b, 93, L2 + 3, 4, Direction.WEST, side);
        ScenarioBuildings.flag(b, 93, L2 + 3, 10, Direction.WEST, side);
        dec(b, "map_board", 93, L2 + 1, 7, Direction.WEST);
        dec(b, "code_safe", 93, L2, 2, Direction.WEST);
        sign(b, 86, L2 + 2, 11, Direction.WEST, "", soviet ? "ГЕНЕРАЛ" : "HIGH", soviet ? "" : "COMMAND", "Grade LIEUTENANT");
        // communications et cryptage
        for (int z = 1; z <= 9; z += 2) {
            dec(b, "server_rack", 58, L2, z, Direction.EAST);
            dec(b, "server_rack", 58, L2 + 1, z, Direction.EAST);
        }
        b.fill(60, L2, 1, 63, L2, 1, B.slab(Blocks.DARK_OAK_SLAB, true));
        dec(b, soviet ? "tube_radio" : "radio_console_us", 60, L2 + 1, 1, Direction.SOUTH);
        dec(b, "radio_set", 63, L2 + 1, 1, Direction.SOUTH);
        dec(b, "computer_monitor", 62, L2 + 1, 1, Direction.SOUTH);
        b.bot(61, L2, 6, f, BotRole.DRONE_OPERATOR, 2);
        // armurerie de secours grillagée
        for (int y = 0; y <= 2; y++) {
            b.fill(58, L2 + y, 23, 63, L2 + y, 23, Blocks.IRON_BARS);
        }
        b.fill(61, L2, 23, 62, L2 + 1, 23, Blocks.AIR);
        for (int x = 58; x <= 63; x += 2) {
            Deco.armoryRack(b, x, L2 + 1, 30, Direction.NORTH);
            b.chest(x, L2, 30, Direction.NORTH, "military_base", false);
        }
        dec(b, "ammo_crates_us", 58, L2, 26, Direction.EAST);
        dec(b, "weapon_locker", 64, L2, 27, Direction.WEST);
        // salle forte (le commandant des forces spéciales y veille sur la trappe de la chambre forte)
        if (side == Side.US) {
            b.bot(72, L2, 25, Faction.GARRISON, BotRole.BOSS, 4);
        }
        // entrée du tunnel
        b.fill(57, L2, 14, 57, L2 + 3, 18, Blocks.AIR);
        sign(b, 58, L2 + 2, 13, Direction.EAST, "★", soviet ? "ТОННЕЛЬ" : "TUNNEL", soviet ? "ГЕНЕРАЛА" : "GENERAL'S", "★");
        b.fill(66, L2 + 4, 14, 86, L2 + 4, 14, accent);
    }
}
