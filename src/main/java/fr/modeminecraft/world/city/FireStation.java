package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;

import static fr.modeminecraft.world.city.BaseCompounds.dec;
import static fr.modeminecraft.world.city.BaseCompounds.lightGrid;
import static fr.modeminecraft.world.city.ScenarioBuildings.sign;

/**
 * Centre d'Incendie et de Secours (48 x 48) : remise à cinq travées aux portes sectionnelles vitrées (ouest), aile
 * administrative en retour (accueil, standard, vestiaires, matériel ; cuisine, foyer et chambres à l'étage, perche),
 * auvent rouge, panneaux solaires, pylône radio en treillis, cour de manœuvre, parkings et clôture.
 * Engins de garde : un FPT, une échelle (EPA) et un VSAV.
 */
final class FireStation {
    private static final int[] BAYS = {3, 8, 13, 18, 23};
    private static final BlockState WHITE = Blocks.WHITE_CONCRETE.defaultBlockState();
    private static final BlockState RED = Blocks.RED_CONCRETE.defaultBlockState();
    private static final BlockState DARK = Blocks.GRAY_CONCRETE.defaultBlockState();
    private static final BlockState BLACK = Blocks.BLACK_CONCRETE.defaultBlockState();

    private FireStation() {}

    static void build(B b) {
        b.ground(0, 0, 47, 47, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 30);
        enclosure(b);
        yard(b);
        garage(b);
        wing(b);
        roofs(b);
        mast(b);
        grounds(b);
        // engins de garde, nez vers la cour (ouest)
        b.vehicle(26, 1, BAYS[0] + 1, VehicleEntity.Type.FPT, 90);
        b.vehicle(26, 1, BAYS[1] + 1, VehicleEntity.Type.EPA, 90);
        b.vehicle(26, 1, BAYS[2] + 1, VehicleEntity.Type.VSAV, 90);
    }

    /** Muret blanc surmonté d'une grille noire ; portail des engins à l'ouest, portillon et parking au sud. */
    private static void enclosure(B b) {
        for (int i = 0; i < 48; i++) {
            for (int[] p : new int[][]{{i, 0}, {i, 47}, {0, i}, {47, i}}) {
                boolean engines = p[0] == 0 && p[1] >= 3 && p[1] <= 26;
                boolean visitors = p[1] == 47 && (p[0] >= 29 && p[0] <= 32 || p[0] >= 35 && p[0] <= 45);
                boolean staff = p[0] == 47 && p[1] >= 16 && p[1] <= 20;            // sortie du parking du personnel
                if (engines || visitors || staff) {
                    continue;
                }
                b.set(p[0], 1, p[1], WHITE);
                b.set(p[0], 2, p[1], Blocks.POLISHED_BLACKSTONE_WALL);
            }
        }
        for (int z : new int[]{2, 27}) {
            b.fill(0, 1, z, 0, 3, z, WHITE);
            b.set(0, 4, z, Blocks.SEA_LANTERN);
        }
        b.fill(1, 1, 28, 1, 2, 34, Blocks.IRON_BARS);                     // portail coulissant, rangé ouvert
        for (int x : new int[]{28, 33}) {
            b.fill(x, 1, 47, x, 3, 47, WHITE);
        }
    }

    private static void yard(B b) {
        b.fill(1, 0, 1, 17, 0, 27, DARK);
        for (int z : BAYS) {
            b.fill(2, 0, z, 17, 0, z, Blocks.YELLOW_CONCRETE.defaultBlockState());
            b.fill(2, 0, z + 3, 17, 0, z + 3, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        for (int z = 3; z <= 26; z += 2) {
            b.set(1, 0, z, Blocks.WHITE_CONCRETE);                        // ligne d'arrêt au portail
        }
        Deco.hydrant(b, 16, 1, 29);
        Deco.lampPost(b, 8, 1, 29, Direction.NORTH);
    }

    /** La grande remise : x 18 à 34, z 2 à 27, toiture inclinée qui monte vers la façade. */
    private static void garage(B b) {
        b.fill(18, 0, 2, 34, 0, 27, DARK);
        for (int z : BAYS) {
            b.fill(19, 0, z, 30, 0, z, Blocks.YELLOW_CONCRETE.defaultBlockState());
            b.fill(19, 0, z + 3, 30, 0, z + 3, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        b.fill(34, 1, 2, 34, 8, 27, WHITE);                                // mur arrière
        for (int z : new int[]{2, 27}) {
            b.fill(19, 1, z, 33, 3, z, DARK);
            b.fill(19, 4, z, 33, 8, z, WHITE);
            for (int x = 22; x <= 30; x += 4) {
                b.fill(x, 4, z, x + 1, 5, z, Blocks.GRAY_STAINED_GLASS.defaultBlockState());
            }
        }
        // façade : piliers, portes sectionnelles de 4 x 5 et bandeau anthracite
        b.fill(18, 1, 2, 18, 10, 27, BLACK);
        BlockState door = B.facing(ModBlocks.SECTIONAL_DOOR.get(), Direction.WEST);
        for (int i = 0; i < BAYS.length; i++) {
            int z = BAYS[i];
            b.fill(18, 1, z, 18, 5, z + 3, door);
            b.fill(19, 7, z + 1, 19, 7, z + 2, RED);
            dec(b, "alarm_lamp", 19, 6, z + 1, Direction.WEST);
            b.fill(31, 5, z + 2, 31, 8, z + 2, Blocks.CHAIN.defaultBlockState());   // aspiration des gaz
            b.set(31, 4, z + 2, Blocks.DEEPSLATE_BRICK_WALL);
        }
        // toiture inclinée et pignons
        for (int x = 18; x <= 34; x++) {
            int y = 11 - (x - 18) / 5;
            b.fill(x, y, 2, x, y, 27, Blocks.DEEPSLATE_TILES.defaultBlockState());
            for (int z : new int[]{2, 27}) {
                if (x > 18 && y > 9) {
                    b.fill(x, 9, z, x, y - 1, z, WHITE);
                }
            }
        }
        // auvent rouge et inscription
        b.fill(15, 7, 2, 17, 7, 27, B.slab(Blocks.RED_NETHER_BRICK_SLAB, true));
        b.fill(15, 8, 2, 17, 8, 27, RED);
        b.fill(15, 7, 2, 15, 9, 27, RED);
        for (int z : new int[]{8, 14, 20}) {
            sign(b, 14, 8, z, Direction.WEST, "", "Centre", "d'Incendie", "");
            sign(b, 14, 8, z + 1, Direction.WEST, "", "et de", "Secours", "");
        }
        // équipements : casiers EPI au fond, borne de remplissage, déclencheur d'alerte
        for (int z = 3; z <= 26; z++) {
            if (z % 5 == 2) {
                continue;
            }
            dec(b, z % 2 == 0 ? "gear_lockers" : "soldier_locker", 33, 1, z, Direction.WEST);
        }
        Deco.hydrant(b, 32, 1, 17);
        dec(b, "fire_alarm", 19, 2, 7, Direction.EAST);
        dec(b, "fire_alarm", 19, 2, 22, Direction.EAST);
        Deco.extinguisher(b, 32, 1, 3);
        Deco.extinguisher(b, 32, 1, 26);
        lightGrid(b, 19, 3, 2, 32, 26);
        lightGrid(b, 19, 7, 2, 32, 26);
    }

    /** Aile de vie et d'alerte (en retour d'équerre) : x 18 à 44, z 28 à 40, deux niveaux. */
    private static void wing(B b) {
        BlockState quartz = Blocks.SMOOTH_QUARTZ.defaultBlockState();
        b.fill(18, 0, 28, 44, 0, 40, Blocks.POLISHED_ANDESITE.defaultBlockState());
        b.walls(18, 1, 28, 44, 9, 40, quartz);
        b.fill(19, 5, 29, 43, 5, 39, Blocks.SPRUCE_PLANKS.defaultBlockState());
        for (int x = 20; x <= 42; x += 4) {
            for (int y : new int[]{2, 7}) {
                b.fill(x, y, 40, x + 1, y + 1, 40, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
                if (x > 34) {
                    b.fill(x, y, 28, x + 1, y + 1, 28, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
                }
            }
        }
        for (int z = 30; z <= 37; z += 4) {
            b.fill(44, 2, z, 44, 3, z + 1, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
            b.fill(44, 7, z, 44, 8, z + 1, Blocks.BLACK_STAINED_GLASS.defaultBlockState());
        }
        // entrée, auvent et totem 18 / 112
        b.fill(30, 1, 40, 31, 3, 40, Blocks.AIR.defaultBlockState());
        Arch.entry(b, 30, 1, 40, Blocks.SPRUCE_DOOR);
        b.fill(28, 4, 41, 33, 4, 42, RED);
        b.fill(26, 1, 41, 27, 13, 41, RED);
        sign(b, 26, 8, 42, Direction.SOUTH, "", "18", "POMPIERS", "");
        sign(b, 27, 8, 42, Direction.SOUTH, "", "112", "URGENCES", "");
        sign(b, 29, 3, 41, Direction.SOUTH, "", "ACCUEIL", "Standard 18", "");
        // ---- accueil et standard (ouest)
        b.fill(28, 1, 29, 28, 4, 39, WHITE);
        b.fill(28, 1, 35, 28, 2, 36, Blocks.AIR.defaultBlockState());
        for (int x = 20; x <= 25; x++) {
            b.set(x, 1, 35, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        }
        dec(b, "computer_monitor", 21, 2, 35, Direction.SOUTH);
        dec(b, "computer_monitor", 23, 2, 35, Direction.SOUTH);
        dec(b, "headset_mic_desk", 20, 1, 32, Direction.EAST);
        dec(b, "radio_set", 20, 1, 34, Direction.EAST);
        dec(b, "red_hotline_phone", 25, 2, 35, Direction.SOUTH);
        dec(b, "office_chair", 22, 1, 34, Direction.SOUTH);
        dec(b, "map_board", 24, 2, 29, Direction.SOUTH);
        dec(b, "situation_map", 25, 1, 31, Direction.SOUTH);
        dec(b, "fire_alarm", 19, 2, 37, Direction.EAST);
        dec(b, "alarm_lamp", 24, 4, 36, Direction.SOUTH);
        // perche : trou à l'étage, barre jusqu'au plafond, passage vers la remise
        b.set(21, 5, 30, Blocks.AIR.defaultBlockState());
        b.fill(21, 1, 29, 21, 8, 29, Blocks.IRON_BARS);
        b.fill(23, 1, 27, 24, 3, 28, Blocks.AIR.defaultBlockState());
        // ---- escalier (hall)
        for (int i = 0; i < 5; i++) {
            int z = 38 - i;
            b.fill(33, 1, z, 34, i, z, quartz);
            b.fill(33, i + 1, z, 34, i + 1, z, B.stairs(Blocks.QUARTZ_STAIRS, Direction.NORTH));
            b.fill(33, 5, z, 34, 5, z, i == 4 ? B.stairs(Blocks.QUARTZ_STAIRS, Direction.NORTH) : Blocks.AIR.defaultBlockState());
        }
        dec(b, "standing_lamp", 29, 1, 39, Direction.NORTH);
        Deco.extinguisher(b, 29, 1, 29);
        // ---- vestiaires, désinfection et réserve (est)
        b.fill(36, 1, 29, 36, 4, 39, WHITE);
        b.fill(36, 1, 37, 36, 2, 38, Blocks.AIR.defaultBlockState());
        b.fill(37, 1, 33, 43, 4, 33, WHITE);
        b.fill(39, 1, 33, 40, 2, 33, Blocks.AIR.defaultBlockState());
        for (int x = 37; x <= 42; x++) {
            dec(b, "barracks_locker", x, 1, 34, Direction.SOUTH);
        }
        for (int x = 38; x <= 41; x++) {
            b.set(x, 1, 36, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
        }
        dec(b, "shower_cabin", 43, 1, 37, Direction.WEST);
        dec(b, "shower_cabin", 43, 1, 39, Direction.WEST);
        dec(b, "bathroom_sink", 41, 1, 39, Direction.NORTH);
        b.set(39, 1, 39, Blocks.CAULDRON);
        for (int x = 37; x <= 43; x += 2) {
            b.set(x, 1, 29, Blocks.DRIED_KELP_BLOCK);                      // tuyaux roulés
            b.set(x, 2, 29, Blocks.DRIED_KELP_BLOCK);
            b.set(x + 1, 1, 29, Blocks.BARREL.defaultBlockState());          // bidons d'émulseur
        }
        b.chest(43, 1, 31, Direction.WEST, "city_office", true);
        Deco.extinguisher(b, 37, 1, 32);
        b.set(37, 1, 30, Blocks.BLAST_FURNACE);                              // motopompe
        b.set(38, 1, 30, Blocks.LIGHTNING_ROD);
        // ---- étage : cuisine et grande table, foyer, chambres de garde
        dec(b, "fridge", 24, 6, 29, Direction.SOUTH);
        b.set(25, 6, 29, Blocks.SMOKER.defaultBlockState());
        dec(b, "kitchen_sink", 26, 6, 29, Direction.SOUTH);
        b.fill(27, 6, 29, 29, 6, 29, B.slab(Blocks.POLISHED_ANDESITE_SLAB, true));
        for (int x = 23; x <= 28; x++) {
            dec(b, "dining_table", x, 6, 33, Direction.NORTH);
            b.set(x, 6, 32, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            b.set(x, 6, 34, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        for (int x = 20; x <= 23; x++) {
            dec(b, "sofa", x, 6, 39, Direction.NORTH);
        }
        dec(b, "coffee_table", 21, 6, 38, Direction.NORTH);
        dec(b, "coffee_table", 22, 6, 38, Direction.NORTH);
        dec(b, "tactical_screen", 22, 7, 36, Direction.SOUTH);
        dec(b, "foosball_table", 27, 6, 38, Direction.NORTH);
        b.fill(36, 6, 29, 36, 9, 39, WHITE);                                 // couloir des chambres
        for (int z : new int[]{31, 37}) {
            b.fill(36, 6, z, 36, 7, z, Blocks.AIR.defaultBlockState());
        }
        b.fill(37, 6, 34, 43, 9, 34, WHITE);
        for (int z : new int[]{29, 35}) {
            Deco.bed(b, 41, 6, z, Direction.EAST, Blocks.RED_BED);
            dec(b, "office_desk", 39, 6, z, Direction.SOUTH);
            dec(b, "bedside_lamp", 43, 6, z + 1, Direction.WEST);
            Deco.bed(b, 41, 6, z + 3, Direction.EAST, Blocks.RED_BED);
        }
        lightGrid(b, 18, 3, 28, 43, 39);
        lightGrid(b, 18, 8, 28, 43, 39);
    }

    /** Bandeau rouge, toit terrasse, panneaux solaires, climatisation et lanterneaux. */
    private static void roofs(B b) {
        b.fill(18, 10, 28, 44, 10, 40, WHITE);
        b.walls(18, 10, 28, 44, 11, 40, RED);
        b.walls(17, 10, 28, 45, 10, 41, RED);
        b.fill(26, 11, 40, 34, 11, 42, RED);                                  // casquette vers l'entrée
        b.fill(26, 10, 41, 34, 10, 42, RED);
        for (int x = 22; x <= 37; x++) {
            for (int z : new int[]{30, 31, 33, 34, 36, 37}) {
                b.set(x, 11, z, Blocks.DAYLIGHT_DETECTOR);
            }
        }
        for (int z : new int[]{31, 36}) {
            b.fill(40, 11, z, 41, 11, z + 1, Blocks.IRON_BLOCK.defaultBlockState());
            b.fill(40, 12, z, 41, 12, z + 1, Blocks.IRON_TRAPDOOR.defaultBlockState());
        }
        b.fill(19, 10, 32, 20, 10, 35, Blocks.GLASS.defaultBlockState());
        for (int x = 36; x <= 43; x += 7) {
            b.set(x, 11, 29, Blocks.LIGHTNING_ROD);
        }
    }

    /** Pylône radio en treillis, à l'angle arrière, avec antennes et feu rouge. */
    private static void mast(B b) {
        b.fill(40, 0, 3, 45, 0, 8, DARK);
        for (int y = 1; y <= 26; y++) {
            int in = y > 16 ? 1 : 0;
            for (int[] c : new int[][]{{41 + in, 4 + in}, {44 - in, 4 + in}, {41 + in, 7 - in}, {44 - in, 7 - in}}) {
                b.set(c[0], y, c[1], Blocks.IRON_BARS);
            }
            if (y % 4 == 0 || y == 17) {
                b.walls(41 + in, y, 4 + in, 44 - in, y, 7 - in, Blocks.IRON_BARS.defaultBlockState());
            }
        }
        b.fill(42, 27, 5, 43, 27, 6, Blocks.IRON_BLOCK.defaultBlockState());
        b.set(42, 28, 5, RED);
        b.set(42, 29, 5, Blocks.REDSTONE_TORCH);
        b.set(43, 28, 6, Blocks.LIGHTNING_ROD);
        for (int[] a : new int[][]{{40, 22, 4}, {45, 22, 7}, {40, 18, 7}, {45, 25, 4}}) {
            b.set(a[0], a[1], a[2], Blocks.END_ROD);
        }
    }

    /** Parkings, pelouses, haies, drapeaux et panneau CIS. */
    private static void grounds(B b) {
        // parking du personnel, derrière la remise
        b.fill(36, 0, 11, 46, 0, 26, DARK);
        for (int z = 11; z <= 26; z += 5) {
            b.fill(39, 0, z, 46, 0, z, Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        b.vehicle(42, 1, 13, VehicleEntity.Type.SEDAN, 270);
        b.vehicle(42, 1, 23, VehicleEntity.Type.SEDAN, 270);
        // parking visiteurs avec place PMR
        b.fill(35, 0, 42, 46, 0, 46, DARK);
        for (int x = 35; x <= 46; x += 4) {
            b.fill(x, 0, 43, x, 0, 46, Blocks.WHITE_CONCRETE.defaultBlockState());
        }
        b.fill(36, 0, 43, 38, 0, 46, Blocks.BLUE_CONCRETE.defaultBlockState());
        sign(b, 39, 1, 43, Direction.SOUTH, "♿", "PMR", "Réservé", "");
        b.fill(29, 0, 41, 32, 0, 46, Blocks.SMOOTH_STONE.defaultBlockState());
        // pelouse courbe devant l'aile et sous la cour
        for (int x = 1; x <= 28; x++) {
            int from = x <= 17 ? 31 - (int) Math.round(Math.sin(x / 17.0 * Math.PI) * 2) : 43;
            b.fill(x, 0, from, x, 0, 45, Blocks.GRASS_BLOCK.defaultBlockState());
            b.set(x, 1, 46, leaves(Blocks.OAK_LEAVES));
        }
        for (int[] t : new int[][]{{5, 38}, {12, 42}}) {
            b.fill(t[0], 1, t[1], t[0], 4, t[1], Blocks.OAK_LOG.defaultBlockState());
            b.fill(t[0] - 2, 4, t[1] - 2, t[0] + 2, 5, t[1] + 2, leaves(Blocks.OAK_LEAVES));
            b.fill(t[0] - 1, 6, t[1] - 1, t[0] + 1, 6, t[1] + 1, leaves(Blocks.OAK_LEAVES));
        }
        for (int x : new int[]{15, 21}) {                                     // drapeaux français
            b.fill(x, 1, 44, x, 9, 44, Blocks.IRON_BARS.defaultBlockState());
            b.fill(x + 1, 7, 44, x + 1, 9, 44, Blocks.BLUE_WOOL.defaultBlockState());
            b.fill(x + 2, 7, 44, x + 2, 9, 44, Blocks.WHITE_WOOL.defaultBlockState());
            b.fill(x + 3, 7, 44, x + 3, 9, 44, Blocks.RED_WOOL.defaultBlockState());
        }
        Deco.lampPost(b, 24, 1, 44, Direction.WEST);
        Deco.hydrant(b, 34, 1, 45);
        b.fill(27, 1, 46, 27, 3, 46, WHITE);
        sign(b, 27, 2, 47, Direction.SOUTH, "", "C I S", "Sapeurs-Pompiers", "");
    }

    private static BlockState leaves(Block block) {
        return block.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }
}
