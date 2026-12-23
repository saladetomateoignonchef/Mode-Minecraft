package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.scenario.Side;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.BannerBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

import static fr.modeminecraft.world.city.BaseCompounds.*;

/**
 * Installations des bases aériennes (cahiers des charges) : hôpital militaire, héliport double surélevé, tour de
 * contrôle et grande piste. Chaque installation a sa variante américaine et soviétique.
 */
final class AirFacilities {
    private AirFacilities() {}

    private static Side side(boolean soviet) {
        return soviet ? Side.SOVIET : Side.US;
    }

    private static boolean inner(Foot f, int x, int z) {
        return f.in(x, z) && !edge(f, x, z);
    }

    // ================================================================ hôpital militaire (48 x 32, 3 niveaux)
    static void hospital(B b, boolean soviet) {
        Side side = side(soviet);
        Block wall = soviet ? Blocks.WHITE_TERRACOTTA : Blocks.WHITE_CONCRETE;
        Block pillar = soviet ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.QUARTZ_BRICKS;
        Block trim = soviet ? Blocks.RED_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block glass = soviet ? Blocks.LIGHT_GRAY_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS;
        Block tile = soviet ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.SMOOTH_QUARTZ;
        b.ground(0, 0, 47, 31, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 26);
        Foot main = soviet ? rect(2, 2, 45, 15, 2) : rect(2, 2, 45, 17, 2);
        Foot wing = soviet ? rect(14, 10, 33, 25, 2) : rect(28, 12, 45, 25, 2);
        Foot low = (x, z) -> main.in(x, z) || wing.in(x, z);
        Foot top = soviet ? low : main;
        shell(b, low, 48, 32, 0, 3, wall, tile);
        cover(b, low, 48, 32, 4, tile);
        shell(b, low, 48, 32, 5, 8, wall, null);
        cover(b, low, 48, 32, 9, soviet ? tile : Blocks.LIGHT_GRAY_CONCRETE);
        shell(b, top, 48, 32, 10, 13, wall, null);
        cover(b, top, 48, 32, 14, Blocks.LIGHT_GRAY_CONCRETE);
        // façades : grandes baies, piliers, bandeaux et parapets
        for (int x = 0; x < 48; x++) {
            for (int z = 0; z < 32; z++) {
                for (int level = 0; level < 3; level++) {
                    Foot f = level < 2 ? low : top;
                    if (!edge(f, x, z)) {
                        continue;
                    }
                    int y = level * 5;
                    int m = Math.floorMod(x + z, 6);
                    b.set(x, y + 4, z, level == 2 ? wall : trim);
                    if (m == 0) {
                        b.fill(x, y, z, x, y + 3, z, pillar);
                    } else if (m >= 2 && m <= 4) {
                        b.fill(x, y + 1, z, x, y + 2, z, glass);
                    }
                }
                if (edge(top, x, z)) {
                    b.set(x, 15, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
                if (edge(low, x, z) && !top.in(x, z)) {
                    b.set(x, 10, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
        }
        for (int x = 8; x <= 40; x += 8) {
            b.fill(x, 0, 1, x, 13, 1, pillar);                               // contreforts
            b.set(x, 14, 1, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        // ---- entrée des urgences, auvent et emplacement des ambulances
        int ex = soviet ? 22 : 35;                                           // porte des urgences (4 blocs de large)
        b.fill(ex, 0, 25, ex + 3, 2, 25, Blocks.AIR);
        b.fill(ex - 1, 0, 25, ex - 1, 2, 25, Blocks.GLASS);
        b.fill(ex + 4, 0, 25, ex + 4, 2, 25, Blocks.GLASS);
        b.fill(ex - 4, 4, 26, ex + 7, 4, 29, soviet ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
        b.fill(ex - 4, 4, 30, ex + 7, 4, 30, Blocks.RED_CONCRETE);
        for (int x : new int[]{ex - 4, ex + 7}) {
            b.fill(x, 0, 30, x, 3, 30, Blocks.IRON_BLOCK);
        }
        for (int x = ex - 2; x <= ex + 5; x += 3) {
            b.set(x, 4, 28, Blocks.SEA_LANTERN);
        }
        for (int x = ex - 4; x <= ex + 7; x++) {
            b.set(x, -1, 27, soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE);
            b.set(x, -1, 31, soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE);
        }
        b.vehicle(ex + 2, 0, 28, VehicleEntity.Type.AMBULANCE, 90);         // poteaux à z = 30 : voie libre
        sign(b, ex + 1, 4, 31, Direction.SOUTH, "✚", soviet ? "СКОРАЯ" : "AMBULANCE", soviet ? "ПОМОЩЬ" : "ONLY", "✚");
        sign(b, ex + 2, 4, 31, Direction.SOUTH, "✚", soviet ? "СКОРАЯ" : "AMBULANCE", soviet ? "ПОМОЩЬ" : "ONLY", "✚");
        // entrée principale
        if (soviet) {
            b.fill(7, 0, 15, 8, 2, 15, Blocks.AIR);
            sign(b, 9, 2, 16, Direction.SOUTH, "✚", "ПРИЁМНЫЙ", "ПОКОЙ", "Accueil");
            sign(b, ex - 2, 2, 26, Direction.SOUTH, "✚", "ВОЕННЫЙ", "ГОСПИТАЛЬ", "Hôpital");
        } else {
            b.fill(9, 0, 17, 20, 3, 17, Blocks.LIGHT_BLUE_STAINED_GLASS);    // verrière d'accueil
            b.fill(13, 0, 17, 16, 2, 17, Blocks.AIR);
            sign(b, 12, 3, 18, Direction.SOUTH, "✚", "U.S. MILITARY", "HOSPITAL", "Accueil");
            sign(b, ex - 2, 2, 26, Direction.SOUTH, "✚", "EMERGENCY", "ROOM - ER", "Urgences");
        }
        // grande croix rouge en façade
        int cz = soviet ? 25 : 17, cx = 23;
        b.fill(cx - 3, 6, cz, cx + 4, 13, cz, Blocks.WHITE_CONCRETE);
        b.fill(cx, 7, cz, cx + 1, 12, cz, Blocks.RED_CONCRETE);
        b.fill(cx - 2, 9, cz, cx + 3, 10, cz, Blocks.RED_CONCRETE);
        b.fill(cx, 9, cz, cx + 1, 10, cz, Blocks.SEA_LANTERN);
        // ---- escaliers (ouest)
        for (int z = 3; z <= 4; z++) {
            for (int i = 0; i <= 4; i++) {
                int x = 4 + i;
                if (i > 0) {
                    b.fill(x, 0, z, x, i - 1, z, pillar);
                }
                b.fill(x, i + 1, z, x, i + 3, z, Blocks.AIR);
                b.set(x, i, z, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
                int x2 = 14 - i;
                if (i > 0) {
                    b.fill(x2, 5, z, x2, 4 + i, z, pillar);
                }
                b.fill(x2, 6 + i, z, x2, 8 + i, z, Blocks.AIR);
                b.set(x2, 5 + i, z, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
            }
        }
        // ---- rez-de-chaussée : accueil et triage
        for (int x = 11; x <= 19; x++) {
            b.set(x, 0, 9, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        }
        b.set(11, 0, 8, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        b.set(11, 0, 7, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        dec(b, "computer_monitor", 14, 1, 9, Direction.NORTH);
        b.bot(15, 0, 7, side.ally, BotRole.MEDIC, 2);
        for (int x = 4; x <= 8; x++) {
            b.set(x, 0, 13, B.stairs(Blocks.BIRCH_STAIRS, Direction.SOUTH));   // salle d'attente
        }
        dec(b, "cooler_box", 3, 0, 11, Direction.EAST);
        dec(b, "coffee_machine", 3, 0, 10, Direction.EAST);
        // boxes d'urgence séparés par des rideaux
        int u0 = soviet ? 16 : 30, u1 = soviet ? 31 : 43;
        for (int x = u0; x <= u1; x += 4) {
            dec(b, "hospital_stretcher", x, 0, 19, Direction.SOUTH);
            dec(b, "iv_stand", x + 1, 0, 18, Direction.SOUTH);
            dec(b, "heart_monitor", x + 1, 0, 19, Direction.SOUTH);
            for (int z = 18; z <= 21; z++) {
                b.fill(x + 2, 0, z, x + 2, 2, z, Blocks.WHITE_STAINED_GLASS);
            }
        }
        b.bot(soviet ? 24 : 37, 0, 23, side.ally, BotRole.MEDIC, 3);
        // pharmacie derrière un guichet vitré
        b.fill(35, 0, 10, 44, 3, 10, wall);
        b.fill(35, 0, 3, 35, 3, 10, wall);
        b.fill(38, 1, 10, 40, 2, 10, Blocks.GLASS);
        door(b, 35, 0, 6, Direction.EAST, false);
        button(b, 34, 1, 7, Direction.WEST);
        button(b, 36, 1, 7, Direction.EAST);
        for (int x = 37; x <= 43; x += 2) {
            b.chest(x, 0, 3, Direction.SOUTH, "hospital_pharmacy", false);
            dec(b, "medical_cabinet", x + 1, 0, 3, Direction.SOUTH);
        }
        sign(b, 37, 2, 11, Direction.SOUTH, "✚", soviet ? "АПТЕКА" : "PHARMACY", "Pharmacie", "✚");
        // ---- premier étage : chambres, blocs opératoires, laboratoire
        for (int x = 17; x <= 31; x += 3) {
            Deco.bed(b, x, 5, 4, Direction.NORTH, Blocks.WHITE_BED);
            dec(b, "bedside_lamp", x + 1, 5, 3, Direction.SOUTH);
            Deco.bed(b, x, 5, 11, Direction.SOUTH, Blocks.WHITE_BED);
            b.set(x + 1, 5, 12, B.stairs(Blocks.BIRCH_STAIRS, Direction.WEST));
        }
        operatingRoom(b, 35, 3, 44, 10, wall);
        operatingRoom(b, soviet ? 17 : 31, 17, soviet ? 30 : 43, 23, wall);
        dec(b, "xray_scanner", 4, 5, 10, Direction.EAST);
        dec(b, "xray_scanner", 4, 5, 12, Direction.EAST);
        b.set(8, 5, 14, Blocks.BREWING_STAND);
        b.set(9, 5, 14, Blocks.BREWING_STAND);
        b.set(10, 5, 14, Blocks.CAULDRON);
        b.bot(24, 5, 8, side.ally, BotRole.MEDIC, 4);
        // ---- deuxième étage : médecin-chef, décontamination, salle de garde
        b.fill(35, 10, 3, 35, 13, 10, glass);
        b.fill(35, 10, 10, 44, 13, 10, glass);
        b.fill(35, 10, 6, 35, 11, 7, Blocks.AIR);
        dec(b, "office_desk", 40, 10, 5, Direction.SOUTH);
        dec(b, "office_chair", 40, 10, 4, Direction.SOUTH);
        dec(b, "filing_cabinet", 43, 10, 3, Direction.SOUTH);
        dec(b, "filing_cabinet", 42, 10, 3, Direction.SOUTH);
        dec(b, "map_board", 37, 11, 3, Direction.SOUTH);
        for (int x = 18; x <= 24; x += 2) {
            dec(b, "shower_cabin", x, 10, 3, Direction.SOUTH);
            b.fill(x, 10, 8, x, 11, 8, Blocks.YELLOW_TERRACOTTA);          // combinaisons NRBC sur leurs portants
            b.set(x, 12, 8, Blocks.GRAY_GLAZED_TERRACOTTA);
        }
        b.set(26, 10, 4, Blocks.CAULDRON);
        sign(b, 17, 12, 3, Direction.SOUTH, "☢", soviet ? "ДЕЗАКТИВАЦИЯ" : "DECON", "Décontamination", "☢");
        for (int x = 29; x <= 32; x++) {
            b.set(x, 10, 7, B.slab(Blocks.SPRUCE_SLAB, true));
            b.set(x, 10, 6, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            b.set(x, 10, 8, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        dec(b, "coffee_machine", 30, 10, 3, Direction.SOUTH);
        dec(b, "school_locker", 32, 10, 3, Direction.SOUTH);
        dec(b, "school_locker", 33, 10, 3, Direction.SOUTH);
        for (int x = 16; x <= 30; x += 4) {
            Deco.bed(b, x, 10, 13, Direction.NORTH, Blocks.WHITE_BED);     // chambres de convalescence
        }
        // ---- toiture technique
        for (int x = 6; x <= 14; x += 4) {
            dec(b, "ac_unit", x, 15, 6, Direction.SOUTH);
        }
        dec(b, "emergency_generator", 38, 15, 6, Direction.SOUTH);
        for (int x = 16; x <= 36; x++) {
            b.set(x, 15, 5, x % 5 == 0 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
        }
        b.fill(42, 15, 4, 42, 18, 4, Blocks.IRON_BARS);
        b.set(42, 19, 4, Blocks.LIGHTNING_ROD);
        // ---- éclairage
        for (int x = 7; x <= 43; x += 6) {
            for (int z = 6; z <= 23; z += 6) {
                for (int y : new int[]{4, 9, 14}) {
                    if (inner(y == 14 ? top : low, x, z) && !(x <= 15 && z <= 5)) {
                        b.set(x, y, z, Blocks.SEA_LANTERN);
                    }
                }
            }
        }
        lightGrid(b, 2, 1, 2, 44, 24);
        lightGrid(b, 2, 6, 2, 44, 24);
        lightGrid(b, 2, 11, 2, 44, 24);
    }

    private static void operatingRoom(B b, int x0, int z0, int x1, int z1, Block wall) {
        b.fill(x0 - 1, 5, z0, x0 - 1, 8, z1, wall);
        b.fill(x0 - 1, 5, z0 + 3, x0 - 1, 6, z0 + 4, Blocks.AIR);
        b.fill(x0, 4, z0, x1, 4, z1, Blocks.LIGHT_BLUE_TERRACOTTA);
        int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
        for (int x = cx - 1; x <= cx + 1; x++) {
            b.set(x, 5, cz, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        }
        dec(b, "surgical_light", cx, 8, cz, Direction.SOUTH);
        dec(b, "heart_monitor", cx - 2, 5, cz - 1, Direction.SOUTH);
        dec(b, "iv_stand", cx + 2, 5, cz - 1, Direction.SOUTH);
        dec(b, "medical_cabinet", cx + 2, 5, z0, Direction.SOUTH);
        b.set(x0, 5, z0 + 1, Blocks.CAULDRON);
        b.set(cx - 2, 8, cz, Blocks.SEA_LANTERN);
        b.set(cx + 2, 8, cz, Blocks.SEA_LANTERN);
    }

    // ================================================================ héliport double surélevé (48 x 32)
    private static final String[][] DIGITS = {
            {"###", "#.#", "#.#", "#.#", "###"}, {".#.", "##.", ".#.", ".#.", "###"}, {"###", "..#", "###", "#..", "###"}};

    static void heliport(B b, boolean soviet) {
        Side side = side(soviet);
        Block beamC = soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block hazA = soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
        Block hazB = soviet ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE;
        Block ring = soviet ? Blocks.ORANGE_CONCRETE : Blocks.YELLOW_CONCRETE;
        b.ground(0, 0, 47, 31, Blocks.GRAY_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 24);
        Foot deck = rect(2, 4, 45, 27, 5);
        // charpente : piliers, poutres et croisillons d'acier
        int[] px = {4, 13, 23, 34, 43};
        for (int i = 0; i < px.length; i++) {
            for (int z : new int[]{6, 15, 25}) {
                if (deck.in(px[i], z)) {
                    b.fill(px[i], 0, z, px[i], 6, z, beamC);
                }
            }
            if (i + 1 < px.length) {
                int span = px[i + 1] - px[i];
                for (int t = 1; t < span; t++) {
                    int y = Math.round(t * 6f / span);
                    for (int z : new int[]{6, 25}) {
                        bars(b, px[i] + t, y, z, true, false);
                        bars(b, px[i] + t, 6 - y, z, true, false);
                    }
                }
            }
        }
        for (int x = 4; x <= 43; x++) {
            for (int z : new int[]{6, 15, 25}) {
                if (deck.in(x, z)) {
                    b.set(x, 6, z, Blocks.IRON_BLOCK);
                }
            }
        }
        // plateforme octogonale, bordure hachurée et filets de sécurité
        for (int x = 0; x < 48; x++) {
            for (int z = 0; z < 32; z++) {
                if (deck.in(x, z)) {
                    int m = Math.floorMod(x * 7 + z * 3, 7);
                    Block top = edge(deck, x, z) ? (Math.floorMod(x + z, 4) < 2 ? hazA : hazB)
                            : m == 0 ? Blocks.POLISHED_ANDESITE : m == 1 ? Blocks.POLISHED_BLACKSTONE : Blocks.GRAY_CONCRETE;
                    b.set(x, 7, z, top);
                } else if (deck.in(x - 1, z) || deck.in(x + 1, z) || deck.in(x, z - 1) || deck.in(x, z + 1)) {
                    b.set(x, 6, z, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
                }
            }
        }
        // les deux aires de poser
        for (int p = 0; p < 2; p++) {
            int cx = p == 0 ? 13 : 34, cz = 15;
            Foot circle = rect(cx - 6, cz - 6, cx + 6, cz + 6, 3);
            for (int x = cx - 6; x <= cx + 6; x++) {
                for (int z = cz - 6; z <= cz + 6; z++) {
                    if (edge(circle, x, z)) {
                        b.set(x, 7, z, ring);
                    }
                }
            }
            for (int z = cz - 3; z <= cz + 3; z++) {
                b.set(cx - 2, 7, z, Blocks.WHITE_CONCRETE);
                b.set(cx + 2, 7, z, Blocks.WHITE_CONCRETE);
            }
            b.fill(cx - 1, 7, cz, cx + 1, 7, cz, Blocks.WHITE_CONCRETE);
            for (int[] o : new int[][]{{-8, 0}, {8, 0}, {0, -8}, {0, 8}, {-6, -6}, {6, -6}, {-6, 6}, {6, 6}}) {
                b.set(cx + o[0], 6, cz + o[1], Blocks.SEA_LANTERN);        // feux verts encastrés
                b.set(cx + o[0], 7, cz + o[1], Blocks.GREEN_STAINED_GLASS);
            }
            // flèche d'approche (au nord) et numéro du pad (au sud)
            for (int r = 0; r < 3; r++) {
                b.fill(cx - 2 + r, 7, 5 + r, cx + 2 - r, 7, 5 + r, ring);
            }
            String[][] number = {DIGITS[0], DIGITS[p + 1]};
            for (int d = 0; d < 2; d++) {
                for (int r = 0; r < 5; r++) {
                    for (int c = 0; c < 3; c++) {
                        if (number[d][r].charAt(c) == '#') {
                            b.set(cx - 3 + d * 4 + c, 7, 22 + r, Blocks.WHITE_CONCRETE);
                        }
                    }
                }
            }
        }
        if (soviet) {
            for (int r = 0; r < 5; r++) {
                for (int c = 0; c < 5; c++) {
                    if (new String[]{"..#..", "#####", ".###.", ".#.#.", "#...#"}[r].charAt(c) == '#') {
                        b.set(21 + c, 7, 13 + r, Blocks.RED_CONCRETE);
                    }
                }
            }
        }
        // garde-corps le long des côtés nord et sud
        for (int x = 7; x <= 40; x++) {
            boolean post = x % 4 == 0;
            if (x < 12 || x > 14) {
                if (post) {
                    b.set(x, 8, 4, hazA);
                } else {
                    bars(b, x, 8, 4, true, false);
                }
            }
            if (x < 33 || x > 35) {
                if (post) {
                    b.set(x, 8, 27, hazA);
                } else {
                    bars(b, x, 8, 27, true, false);
                }
            }
        }
        // escaliers métalliques
        for (int i = 0; i <= 7; i++) {
            for (int z = 2; z <= 3; z++) {
                b.set(6 + i, i, z, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
                b.set(41 - i, i, z + 26, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
                if (i > 0) {
                    b.fill(6 + i, 0, z, 6 + i, i - 1, z, Blocks.IRON_BARS);
                    b.fill(41 - i, 0, z + 26, 41 - i, i - 1, z + 26, Blocks.IRON_BARS);
                }
            }
            b.set(6 + i, i + 1, 1, hazA);
            b.set(41 - i, i + 1, 30, hazA);
        }
        b.fill(5, 0, 2, 5, 1, 2, Blocks.IRON_BLOCK);
        sign(b, 5, 1, 1, Direction.NORTH, "HELIPAD", soviet ? "ВЕРТОЛЁТНАЯ" : "AUTHORIZED", soviet ? "ПЛОЩАДКА" : "PERSONNEL", "");
        // équipements sur la plateforme
        for (int y = 8; y <= 13; y++) {
            b.set(43, y, 8, y % 2 == 0 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);    // manche à air
        }
        b.fill(40, 13, 8, 42, 13, 8, Blocks.ORANGE_WOOL);
        b.set(39, 13, 8, Blocks.WHITE_WOOL);
        for (int x : new int[]{3, 44}) {
            b.set(x, 8, 15, Blocks.RED_CONCRETE);                          // canon à mousse
            b.set(x, 9, 15, B.facing(Blocks.DISPENSER, x == 3 ? Direction.EAST : Direction.WEST));
            dec(b, "fire_extinguisher", x, 8, 17, x == 3 ? Direction.EAST : Direction.WEST);
            b.set(x, 8, 13, Blocks.SAND);
        }
        b.set(4, 8, 11, ModBlocks.KEROSENE_TANK.get());
        b.set(4, 8, 10, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        b.fill(44, 8, 11, 44, 11, 11, Blocks.IRON_BARS);                     // balise d'approche
        b.set(44, 12, 11, Blocks.REDSTONE_BLOCK);
        b.set(44, 13, 11, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        for (int x : new int[]{8, 19, 28, 39}) {
            dec(b, "base_floodlight", x, 8, 5, Direction.SOUTH);
            dec(b, "base_floodlight", x, 8, 26, Direction.NORTH);
        }
        for (int[] c : new int[][]{{17, 12}, {17, 18}, {38, 12}, {38, 18}}) {
            b.set(c[0], 8, c[1], Blocks.ORANGE_CANDLE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        }
        b.milVehicle(13, 8, 15, soviet ? MilType.MI_24 : MilType.UH_60_BLACK_HAWK, 0);
        b.milVehicle(34, 8, 17, soviet ? MilType.MI_24 : MilType.AH_64E_APACHE, 0);
        // ---- sous la plateforme : cuve de carburant, garage d'alerte, salle des équipages
        for (int x = 6; x <= 11; x++) {
            b.fill(x, 0, 10, x, 2, 12, soviet ? Blocks.GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
            b.set(x, 3, 11, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        b.walls(5, 0, 9, 12, 0, 13, Blocks.STONE_BRICK_WALL);
        b.fill(12, 1, 11, 12, 6, 11, Blocks.IRON_BARS);
        sign(b, 8, 1, 13, Direction.SOUTH, "⚠", soviet ? "ТС-1" : "JP-8", "Kérosène", "⚠");
        for (int z = 9; z <= 22; z++) {
            b.set(25, -1, z, Blocks.YELLOW_CONCRETE);
            b.set(31, -1, z, Blocks.YELLOW_CONCRETE);
        }
        b.milVehicle(28, 0, 16, soviet ? MilType.KAMAZ : MilType.M939, 0);
        b.walls(36, 0, 9, 44, 4, 19, beamC.defaultBlockState());
        b.fill(37, 0, 10, 43, 4, 18, Blocks.AIR);
        b.fill(36, 1, 11, 36, 2, 14, Blocks.GLASS);
        door(b, 36, 0, 17, Direction.WEST, false);
        button(b, 35, 1, 18, Direction.WEST);
        button(b, 37, 1, 18, Direction.EAST);
        dec(b, "map_board", 40, 1, 10, Direction.SOUTH);
        dec(b, "whiteboard", 38, 1, 10, Direction.SOUTH);
        for (int x = 39; x <= 41; x++) {
            b.set(x, 0, 13, B.slab(Blocks.DARK_OAK_SLAB, true));
        }
        dec(b, soviet ? "tube_radio" : "radio_set", 40, 1, 13, Direction.SOUTH);
        for (int z = 11; z <= 14; z++) {
            dec(b, "school_locker", 43, 0, z, Direction.WEST);
        }
        dec(b, "pilot_helmet_stand", 43, 0, 16, Direction.WEST);
        b.set(40, 4, 14, Blocks.SEA_LANTERN);
        for (int x = 8; x <= 40; x += 5) {
            for (int z = 9; z <= 21; z += 6) {
                if (deck.in(x, z) && !(x >= 36 && z >= 9 && z <= 19)) {
                    b.set(x, 6, z, Blocks.SEA_LANTERN);
                }
            }
        }
        lightGrid(b, 2, 1, 5, 44, 26);
        b.bot(10, 0, 1, side.ally, BotRole.SOLDIER, 4);
        b.bot(39, 0, 15, side.ally, BotRole.SOLDIER, 2);
    }

    // ================================================================ tour de contrôle (32 x 32)
    static void controlTower(B b, boolean soviet) {
        Side side = side(soviet);
        Block wall = soviet ? Blocks.LIGHT_GRAY_TERRACOTTA : Blocks.WHITE_CONCRETE;
        Block accent = soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block glass = soviet ? Blocks.GRAY_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS;
        Block rail = soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
        Block floor = soviet ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE;
        b.ground(0, 0, 31, 31, (soviet ? Blocks.GRAY_CONCRETE : Blocks.SMOOTH_STONE).defaultBlockState(),
                Blocks.STONE.defaultBlockState(), 50);
        final int cx = 21, cz = 11;
        // ---- bâtiment technique
        Foot base = rect(2, 12, 25, 29, 2);
        shell(b, base, 32, 32, 0, 8, accent, floor);
        cover(b, base, 32, 32, 4, floor);
        cover(b, base, 32, 32, 9, Blocks.GRAY_CONCRETE);
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                if (!edge(base, x, z)) {
                    continue;
                }
                b.set(x, 0, z, Blocks.STONE_BRICKS);
                b.set(x, 4, z, wall);
                b.set(x, 10, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                int m = Math.floorMod(x + z, 5);
                if (m == 0) {
                    b.fill(x, 0, z, x, 9, z, wall);
                } else if (m == 2 || m == 3) {
                    b.fill(x, 6, z, x, 7, z, glass);                     // la salle radar reste aveugle
                }
            }
        }
        door(b, 8, 0, 29, Direction.SOUTH, false);
        door(b, 9, 0, 29, Direction.SOUTH, true);
        button(b, 10, 1, 30, Direction.SOUTH);
        button(b, 7, 1, 28, Direction.NORTH);
        b.fill(6, 3, 30, 11, 3, 31, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
        sign(b, 12, 2, 30, Direction.SOUTH, "★", soviet ? "КДП" : "ATC TOWER", soviet ? "ВВС СССР" : "US AIR FORCE", "★");
        ScenarioBuildings.flag(b, 5, 6, 30, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 14, 6, 30, Direction.SOUTH, side);
        b.bot(12, 0, 31, side.ally, BotRole.SOLDIER, 2);
        // accueil, salle radar d'approche, groupe électrogène
        for (int x = 11; x <= 13; x++) {
            b.set(x, 0, 25, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        }
        dec(b, "fire_extinguisher", 3, 0, 27, Direction.EAST);
        dec(b, "map_board", 13, 1, 13, Direction.SOUTH);
        for (int z : new int[]{16, 20}) {
            for (int x = 6; x <= 12; x++) {
                b.set(x, 0, z, B.slab(Blocks.POLISHED_BLACKSTONE_SLAB, true));
                if (x % 2 == 0) {
                    dec(b, "computer_monitor", x, 1, z, Direction.SOUTH);
                    dec(b, "office_chair", x, 0, z + 1, Direction.NORTH);
                }
            }
        }
        for (int z = 15; z <= 24; z += 2) {
            dec(b, "server_rack", 3, 0, z, Direction.EAST);
        }
        for (int x = 4; x <= 11; x += 3) {
            dec(b, "tactical_screen", x, 1, 13, Direction.SOUTH);
        }
        b.fill(18, 0, 22, 24, 3, 22, accent);
        b.fill(18, 0, 22, 18, 3, 28, accent);
        b.fill(18, 0, 24, 18, 2, 25, Blocks.AIR);
        dec(b, "emergency_generator", 22, 0, 25, Direction.WEST);
        dec(b, "emergency_generator", 22, 0, 27, Direction.WEST);
        dec(b, "electrical_cabinet", 20, 0, 23, Direction.SOUTH);
        // escalier vers l'étage de briefing
        for (int i = 0; i <= 4; i++) {
            if (i > 0) {
                b.fill(15, 0, 26 - i, 16, i - 1, 26 - i, accent);
            }
            b.fill(15, i + 1, 26 - i, 16, i + 3, 26 - i, Blocks.AIR);
            b.set(15, i, 26 - i, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
            b.set(16, i, 26 - i, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
        }
        for (int x = 6; x <= 10; x++) {
            b.set(x, 5, 19, B.slab(Blocks.DARK_OAK_SLAB, true));
            b.set(x, 5, 18, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
            b.set(x, 5, 20, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
        }
        dec(b, "op_plans_table", 8, 6, 19, Direction.SOUTH);
        for (int z = 15; z <= 19; z++) {
            dec(b, "school_locker", 3, 5, z, Direction.EAST);
        }
        dec(b, "coffee_machine", 3, 5, 22, Direction.EAST);
        dec(b, "whiteboard", 7, 6, 13, Direction.SOUTH);
        dec(b, "map_board", 11, 6, 13, Direction.SOUTH);
        for (int x = 5; x <= 23; x += 6) {
            for (int z = 16; z <= 27; z += 5) {
                if (inner(base, x, z)) {
                    b.set(x, 4, z, Blocks.SEA_LANTERN);
                    b.set(x, 9, z, Blocks.SEA_LANTERN);
                }
            }
        }
        lightGrid(b, 2, 1, 12, 24, 28);
        lightGrid(b, 2, 5, 12, 24, 28);
        for (int x = 4; x <= 12; x += 4) {
            dec(b, "ac_unit", x, 10, 16, Direction.SOUTH);
        }
        // ---- fût octogonal : noyau, escalier en colimaçon, contreforts et bandes vitrées
        for (int y = 0; y <= 29; y++) {
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    int ax = Math.abs(dx), az = Math.abs(dz);
                    if (ax == 3 && az == 3) {
                        continue;
                    }
                    Block s = ax == 3 || az == 3 ? (y % 8 == 0 ? accent : wall)
                            : ax <= 1 && az <= 1 ? accent : Blocks.AIR;
                    b.set(cx + dx, y, cz + dz, s);
                }
            }
            if (y % 4 != 0 && y >= 2) {
                b.set(cx + 3, y, cz - 1, glass);
                b.set(cx - 3, y, cz + 1, glass);
                b.set(cx, y, cz + 3, glass);
            }
            if (y <= 27) {
                b.set(cx - 4, y, cz, accent);
                b.set(cx + 4, y, cz, accent);
            }
            if (y % 4 == 2) {
                b.set(cx, y, cz + 1, Blocks.SEA_LANTERN);                // noyau éclairé
                b.set(cx, y, cz - 1, Blocks.SEA_LANTERN);
            }
        }
        b.fill(cx, 0, cz + 3, cx, 2, cz + 3, Blocks.AIR);                 // portes du fût (rez-de-chaussée et étage)
        b.fill(cx, 5, cz + 3, cx, 7, cz + 3, Blocks.AIR);
        // passerelle de maintenance à mi-hauteur
        Foot mid = rect(cx - 5, cz - 5, cx + 5, cz + 5, 2);
        for (int x = cx - 5; x <= cx + 5; x++) {
            for (int z = cz - 5; z <= cz + 5; z++) {
                if (mid.in(x, z) && (Math.abs(x - cx) > 3 || Math.abs(z - cz) > 3)) {
                    b.set(x, 16, z, floor);
                    if (edge(mid, x, z)) {
                        if ((x + z) % 2 == 0) {
                            b.set(x, 17, z, rail);
                        } else {
                            bars(b, x, 17, z, Math.abs(z - cz) == 5, Math.abs(x - cx) == 5);
                        }
                    }
                }
            }
        }
        b.fill(cx, 17, cz + 3, cx, 18, cz + 3, Blocks.AIR);
        // échelle de secours et gaine de câbles sur la face nord
        b.fill(cx, 0, cz - 4, cx, 29, cz - 4, B.facing(Blocks.LADDER, Direction.NORTH));
        b.fill(cx - 2, 0, cz - 4, cx - 2, 29, cz - 4, Blocks.IRON_BARS);
        // escalier intérieur
        int[][] ring = {{0, 2}, {-1, 2}, {-2, 2}, {-2, 1}, {-2, 0}, {-2, -1}, {-2, -2}, {-1, -2}, {0, -2}, {1, -2}, {2, -2},
                {2, -1}, {2, 0}, {2, 1}, {2, 2}, {1, 2}};
        // ---- encorbellement, vigie (13 x 13) et passerelle extérieure
        Foot deck = rect(cx - 7, cz - 7, cx + 7, cz + 7, 4);
        Foot cab = rect(cx - 5, cz - 5, cx + 5, cz + 5, 2);
        Foot outer = rect(cx - 6, cz - 6, cx + 6, cz + 6, 3);
        for (int x = cx - 7; x <= cx + 7; x++) {
            for (int z = cz - 7; z <= cz + 7; z++) {
                int ax = Math.abs(x - cx), az = Math.abs(z - cz);
                if (Math.max(ax, az) == 4 && ax + az <= 7) {
                    b.set(x, 28, z, accent);
                }
                if (Math.max(ax, az) == 5 && ax + az <= 8 || Math.max(ax, az) == 4 && ax + az <= 7) {
                    b.set(x, 29, z, accent);
                }
                if (!deck.in(x, z)) {
                    continue;
                }
                b.set(x, 30, z, edge(deck, x, z) ? accent : floor);
                for (int y = 31; y <= 33; y++) {
                    b.set(x, y, z, Blocks.AIR);
                }
                if (edge(deck, x, z)) {
                    if ((x + z) % 3 == 0) {
                        b.set(x, 31, z, rail);
                    } else {
                        bars(b, x, 31, z, az == 7, ax == 7);
                    }
                }
                if (edge(cab, x, z)) {
                    b.set(x, 31, z, wall);
                    b.set(x, 32, z, ax == az || ax + az >= 8 ? accent : glass);
                }
                if (edge(outer, x, z)) {
                    b.set(x, 32, z, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
                    b.set(x, 33, z, glass);                             // baies inclinées vers l'extérieur
                }
                if (outer.in(x, z)) {
                    b.set(x, 34, z, edge(outer, x, z) ? accent : Blocks.GRAY_CONCRETE);
                }
            }
        }
        for (int y = 0; y <= 30; y++) {
            int i = y % 16;
            int[] p = ring[i], q = ring[(i + 15) % 16];
            Direction dir = p[0] > q[0] ? Direction.EAST : p[0] < q[0] ? Direction.WEST : p[1] > q[1] ? Direction.SOUTH : Direction.NORTH;
            if (y == 0) {
                dir = Direction.WEST;
            }
            for (int k = 1; k <= 3; k++) {
                if (y + k <= 33) {
                    b.set(cx + p[0], y + k, cz + p[1], Blocks.AIR);
                }
            }
            b.set(cx + p[0], y, cz + p[1], B.stairs(Blocks.STONE_BRICK_STAIRS, dir));
        }
        b.fill(cx, 31, cz + 5, cx, 32, cz + 5, Blocks.AIR);                // porte vers la passerelle
        // pupitres le long des vitres, contrôleurs, commandes de piste
        Foot desk = rect(cx - 4, cz - 4, cx + 4, cz + 4, 2);
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                if (!edge(desk, x, z) || z > cz + 2) {
                    continue;
                }
                b.set(x, 31, z, B.slab(Blocks.POLISHED_BLACKSTONE_SLAB, true));
                Direction in = Math.abs(x - cx) > Math.abs(z - cz) ? (x > cx ? Direction.WEST : Direction.EAST)
                        : (z > cz ? Direction.NORTH : Direction.SOUTH);
                int m = Math.floorMod(x * 3 + z, 3);
                dec(b, m == 0 ? "computer_monitor" : m == 1 ? (soviet ? "tube_radio" : "radio_console_us")
                        : (soviet ? "crank_telephone" : "red_hotline_phone"), x, 32, z, in);
            }
        }
        b.set(cx - 3, 31, cz + 3, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        sign(b, cx - 4, 32, cz + 1, Direction.EAST, "", soviet ? "ОГНИ ВПП" : "RUNWAY LIGHTS", soviet ? "СИРЕНА" : "AIR SIREN", "");
        b.bot(cx - 2, 31, cz - 1, side.ally, BotRole.OFFICER, 2);
        b.bot(cx + 1, 31, cz - 2, side.ally, BotRole.OFFICER, 2);
        b.bot(cx - 1, 31, cz + 3, side.ally, BotRole.OFFICER, 2);
        dec(b, "fire_extinguisher", cx - 3, 31, cz + 2, Direction.EAST);
        for (int[] o : new int[][]{{-3, 0}, {3, -2}, {0, -3}, {-2, 3}}) {
            b.set(cx + o[0], 34, cz + o[1], Blocks.SEA_LANTERN);
        }
        for (int[] o : new int[][]{{-6, 0}, {6, 0}, {0, -6}, {0, 6}}) {
            dec(b, "base_floodlight", cx + o[0], 31, cz + o[1], Direction.SOUTH);
        }
        // ---- toiture : radar en treillis, antennes, anémomètre, climatisation, balise rouge et blanche
        b.fill(cx, 35, cz, cx, 37, cz, Blocks.IRON_BARS);
        for (int i = -4; i <= 4; i++) {
            int y = 38 + (Math.abs(i) > 2 ? 1 : 0) + (Math.abs(i) > 3 ? 1 : 0);
            bars(b, cx + i, y, cz, true, false);
            bars(b, cx + i, y + 1, cz, true, false);
        }
        dec(b, "radar_dish", cx, 38, cz + 1, Direction.SOUTH);
        for (int[] o : new int[][]{{-4, -3}, {4, -3}, {-4, 3}}) {
            b.fill(cx + o[0], 35, cz + o[1], cx + o[0], 38, cz + o[1], Blocks.IRON_BARS);
            b.set(cx + o[0], 39, cz + o[1], Blocks.LIGHTNING_ROD);
        }
        b.fill(cx + 4, 35, cz + 3, cx + 4, 36, cz + 3, Blocks.IRON_BARS);
        b.set(cx + 4, 37, cz + 3, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        dec(b, "ac_unit", cx - 2, 35, cz + 4, Direction.SOUTH);
        dec(b, "ac_unit", cx + 2, 35, cz + 4, Direction.SOUTH);
        dec(b, "wall_siren", cx, 35, cz - 5, Direction.NORTH);
        b.fill(cx, 40, cz, cx, 41, cz, Blocks.IRON_BARS);
        b.set(cx, 42, cz, Blocks.REDSTONE_BLOCK);
        b.set(cx, 43, cz, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        b.set(cx, 44, cz, Blocks.SEA_LANTERN);
        // emblème sur le fût
        if (soviet) {
            star(b, cx, 26, cz + 3, Blocks.RED_CONCRETE, null);
        } else {
            star(b, cx, 26, cz + 3, Blocks.BLUE_CONCRETE, null);
        }
    }

    // ================================================================ grande piste (48 de large)
    private static final String[][] NUMBERS = {
            {".###.", "#...#", "#...#", "#...#", "#...#", "#...#", ".###."},     // 0
            {".###.", "#...#", "#...#", ".####", "....#", "#...#", ".###."},     // 9
            {".###.", "#...#", "....#", "...#.", "..#..", ".#...", "#####"},     // 2
            {"#####", "....#", "...#.", "..#..", ".#...", ".#...", ".#..."}};    // 7

    static void runway(B b, int len, boolean soviet) {
        Side side = side(soviet);
        Block chevron = soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
        b.ground(0, 0, len - 1, 47, Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 30);
        for (int x = 0; x < len; x++) {
            boolean overrun = x < 16 || x >= len - 16;
            for (int z = 10; z <= 38; z++) {
                if (z < 14 || z > 34) {
                    b.set(x, -1, z, (x + z) % 3 == 0 ? Blocks.GRAVEL : Blocks.LIGHT_GRAY_CONCRETE);
                    continue;
                }
                int h = Math.floorMod(x * 31 + z * 17 + x * z, 23);
                Block asphalt = h < 3 ? Blocks.GRAY_CONCRETE : h == 3 ? Blocks.BLACKSTONE : Blocks.BLACK_CONCRETE;
                if (overrun) {
                    int u = x < 16 ? x : len - 1 - x;
                    asphalt = Math.floorMod(u + Math.abs(z - 24), 7) < 2 ? chevron : asphalt;
                } else if (z == 14 || z == 34) {
                    asphalt = Blocks.WHITE_CONCRETE;                       // lignes de bord
                } else if (x >= 18 && x <= 25 || x >= len - 26 && x <= len - 19) {
                    if (Math.floorMod(z - 16, 3) != 2 && Math.abs(z - 24) > 1 && z >= 16 && z <= 32) {
                        asphalt = Blocks.WHITE_CONCRETE;                   // peignes de seuil
                    }
                } else if (z == 24 && x >= 42 && x < len - 42 && x % 10 < 6) {
                    asphalt = Blocks.WHITE_CONCRETE;                       // axe discontinu
                } else if ((x >= 48 && x <= 54 || x >= len - 55 && x <= len - 49) && (z == 19 || z == 20 || z == 28 || z == 29)) {
                    asphalt = Blocks.WHITE_CONCRETE;                       // points de visée
                } else if ((x >= 56 && x <= 90 || x >= len - 91 && x <= len - 57) && (z >= 21 && z <= 23 || z >= 25 && z <= 27)
                        && h % 4 == 1) {
                    asphalt = Blocks.BLACK_TERRACOTTA;                     // traces de pneus
                }
                b.set(x, -1, z, asphalt);
            }
            if (x % 12 == 6 && !overrun) {
                b.set(x, -1, 13, Blocks.SEA_LANTERN);
                b.set(x, -1, 35, Blocks.SEA_LANTERN);
            }
        }
        // numéros de piste 09 et 27
        for (int d = 0; d < 2; d++) {
            for (int r = 0; r < 7; r++) {
                for (int c = 0; c < 5; c++) {
                    if (NUMBERS[d][r].charAt(c) == '#') {
                        b.set(30 + 6 - r, -1, 19 + d * 6 + c, Blocks.WHITE_CONCRETE);
                    }
                    if (NUMBERS[d + 2][r].charAt(c) == '#') {
                        b.set(len - 37 + r, -1, 29 - d * 6 - c, Blocks.WHITE_CONCRETE);
                    }
                }
            }
        }
        // feux de seuil verts et de bout de piste rouges
        for (int z = 15; z <= 33; z += 2) {
            b.set(16, -2, z, Blocks.SEA_LANTERN);
            b.set(16, -1, z, Blocks.GREEN_STAINED_GLASS);
            b.set(len - 17, -2, z, Blocks.SEA_LANTERN);
            b.set(len - 17, -1, z, Blocks.RED_STAINED_GLASS);
        }
        // rampe d'approche, antennes ILS, manche à air
        for (int x = 2; x <= 14; x += 4) {
            b.set(x, 0, 24, Blocks.IRON_BARS);
            b.set(x, 1, 24, Blocks.LANTERN);
        }
        for (int z = 20; z <= 28; z += 4) {
            b.set(6, 0, z, Blocks.IRON_BARS);
            b.set(6, 1, z, Blocks.LANTERN);
        }
        for (int z : new int[]{4, 44}) {
            b.fill(10, 0, z, 10, 2, z, Blocks.IRON_BARS);
            b.set(10, 3, z, Blocks.IRON_TRAPDOOR);
        }
        for (int z = 22; z <= 26; z += 2) {
            b.fill(len - 3, 0, z, len - 3, 1, z, Blocks.IRON_BARS);
        }
        b.fill(len / 2, 0, 2, len / 2, 5, 2, Blocks.IRON_BARS);
        b.set(len / 2, 6, 2, Blocks.ORANGE_BANNER.defaultBlockState().setValue(BannerBlock.ROTATION, 4));
        // bretelles vers le parking avions
        for (int x0 : new int[]{40, len / 2 - 4, len - 48}) {
            b.fill(x0, -1, 0, x0 + 7, -1, 13, Blocks.GRAY_CONCRETE);
            b.fill(x0 + 3, -1, 0, x0 + 4, -1, 23, Blocks.YELLOW_CONCRETE);
        }
        // aire des véhicules de secours et réarmement
        int fx = len / 3;
        for (int x = fx; x <= fx + 12; x++) {
            b.set(x, -1, 40, Blocks.RED_CONCRETE);
            b.set(x, -1, 46, Blocks.RED_CONCRETE);
        }
        b.milVehicle(fx + 6, 0, 43, soviet ? MilType.KAMAZ : MilType.M939, 90);
        for (int k = 0; k < 3; k++) {
            int rx = len / 2 + 8 + k * 24;
            if (rx + 2 < len - 16) {
                b.set(rx, 0, 3, ModBlocks.KEROSENE_TANK.get());
                b.set(rx, 1, 3, ModBlocks.KEROSENE_TANK.get());
                b.set(rx + 2, 0, 3, ModBlocks.AVIATION_AMMO_CRATE.get());
            }
        }
        b.pair(len - 10, 0, 42, side.ally, 30);
    }
}
