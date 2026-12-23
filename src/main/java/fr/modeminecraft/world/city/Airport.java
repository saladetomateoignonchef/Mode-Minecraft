package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Aéroport civil de la métropole, sur son bord sud :
 * <ul>
 * <li>{@link #terminal} (2 x 2 chunks) : hall d'enregistrement (comptoirs, panneaux des vols), contrôle de sûreté (portiques,
 * scanners à rayons X), salle d'embarquement (comptoirs de porte, carrousels à bagages), boutique et salon à l'étage ;</li>
 * <li>{@link #airside} (8 x 3 chunks) : aire de stationnement (avions de ligne régionaux et avion léger, chariots à bagages,
 * citernes de kérosène), taxiway, piste de 128 blocs avec feux d'approche, manche à air et tour de contrôle.</li>
 * </ul>
 */
final class Airport {
    // =====================================================================================================
    // TERMINAL (32 x 32) : parvis et dépose-minute au nord, aérogare vitrée aux pans coupés, passerelles au sud
    // =====================================================================================================
    static void terminal(B b) {
        b.ground(0, 0, 31, 31, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 22);
        BlockState wall = Blocks.WHITE_CONCRETE.defaultBlockState(), trim = Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        BlockState glass = Blocks.LIGHT_BLUE_STAINED_GLASS.defaultBlockState();
        // parvis : avenue d'accès, boucle de dépose-minute, parking
        b.fill(0, -1, 0, 31, -1, 3, Blocks.BLACK_CONCRETE);
        b.fill(14, -1, 0, 17, -1, 7, Blocks.BLACK_CONCRETE);
        b.fill(2, -1, 6, 29, -1, 8, Blocks.BLACK_CONCRETE);
        for (int x = 0; x < 32; x++) {
            if (x % 4 < 2) {
                b.set(x, -1, 1, Blocks.YELLOW_CONCRETE);
            }
        }
        for (int x = 3; x <= 28; x += 4) {
            if (x < 11 || x > 19) {
                b.fill(x, -1, 6, x, -1, 8, Blocks.WHITE_CONCRETE);
            }
        }
        b.fill(8, 0, 4, 11, 0, 4, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
        b.fill(20, 0, 4, 23, 0, 4, Blocks.OAK_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true));
        b.vehicle(6, 0, 7, fr.modeminecraft.entity.VehicleEntity.Type.JEEP, 90);
        b.vehicle(26, 0, 7, fr.modeminecraft.entity.VehicleEntity.Type.QUAD, 90);
        ScenarioBuildings.sign(b, 12, 4, 6, Direction.NORTH, "✈", "AÉROPORT", "Départs", "✈");
        // aérogare : pans coupés, baies vitrées sur les deux niveaux, toit à gradins
        BaseCompounds.Foot shape = BaseCompounds.rect(1, 10, 30, 27, 5);
        for (int x = 1; x <= 30; x++) {
            for (int z = 10; z <= 27; z++) {
                if (!shape.in(x, z)) {
                    continue;
                }
                boolean edge = BaseCompounds.edge(shape, x, z);
                for (int y = 0; y <= 9; y++) {
                    if (y == 0 || y == 5) {
                        b.set(x, y, z, Blocks.SMOOTH_QUARTZ);
                    } else if (!edge) {
                        b.set(x, y, z, Blocks.AIR);
                    } else if (y == 4 || y == 9) {
                        b.set(x, y, z, trim);
                    } else {
                        b.set(x, y, z, (x + z) % 5 == 0 ? wall : glass);
                    }
                }
                b.set(x, 10, z, trim);
                if (x >= 6 && x <= 25 && z >= 13 && z <= 24) {
                    b.set(x, 11, z, wall);
                }
            }
        }
        for (int x = 6; x <= 25; x++) {
            b.set(x, 11, 18, glass);                                                          // verrière faîtière
            b.set(x, 11, 19, glass);
        }
        // entrée : marches, portes ouvertes, auvent, enseigne lumineuse
        b.fill(13, 0, 9, 18, 0, 9, B.stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.SOUTH));
        b.fill(13, 1, 10, 18, 3, 10, Blocks.AIR.defaultBlockState());
        b.fill(11, 4, 7, 20, 4, 9, trim);
        for (int x : new int[]{11, 20}) {
            b.fill(x, 0, 7, x, 3, 7, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int x = 12; x <= 19; x++) {
            b.set(x, 5, 9, B.facing(ModBlocks.NEON_SIGN_CYAN.get(), Direction.NORTH));
        }
        b.fill(8, 1, 27, 10, 3, 27, Blocks.AIR.defaultBlockState());                          // portes d'embarquement
        b.fill(21, 1, 27, 23, 3, 27, Blocks.AIR.defaultBlockState());
        for (int x0 : new int[]{8, 21}) {                                                    // passerelles vers les avions
            b.fill(x0, 0, 28, x0 + 2, 0, 31, Blocks.LIGHT_GRAY_CONCRETE);
            b.fill(x0 - 1, 1, 28, x0 - 1, 2, 31, glass);
            b.fill(x0 + 3, 1, 28, x0 + 3, 2, 31, glass);
            b.fill(x0 - 1, 3, 28, x0 + 3, 3, 31, trim);
        }

        // ---------------- rez-de-chaussée : hall d'enregistrement (z 5..14)
        for (int x = 4; x <= 9; x++) {
            b.set(x, 1, 15, B.facing(ModBlocks.realism("check_in_desk"), Direction.NORTH));
        }
        for (int x = 22; x <= 27; x++) {
            b.set(x, 1, 15, B.facing(ModBlocks.realism("check_in_desk"), Direction.NORTH));
        }
        for (int x : new int[]{7, 12, 19, 24}) {
            b.set(x, 3, 11, B.facing(ModBlocks.realism("flight_board"), Direction.SOUTH));    // panneaux des vols au-dessus de l'accueil
        }
        b.set(10, 3, 11, B.facing(ModBlocks.WALL_CLOCK.get(), Direction.SOUTH));
        b.set(21, 3, 11, B.facing(ModBlocks.WALL_CLOCK.get(), Direction.SOUTH));
        Deco.vendingMachine(b, 3, 1, 15, Direction.EAST);
        Deco.extinguisher(b, 3, 2, 17);
        b.bot(7, 1, 17, Faction.CIVILIAN, BotRole.CIVILIAN, 4);                              // agent d'enregistrement et voyageurs
        b.bot(24, 1, 17, Faction.CIVILIAN, BotRole.CIVILIAN, 4);
        b.bot(16, 1, 13, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        // cloison de sûreté (z 19) : deux files avec portique et scanner à rayons X
        b.fill(2, 1, 19, 29, 4, 19, wall);
        for (int x : new int[]{12, 17}) {
            b.fill(x, 1, 19, x + 2, 3, 19, Blocks.AIR.defaultBlockState());
            b.set(x, 2, 19, ModBlocks.METAL_DETECTOR.get());                                   // portique détecteur de métaux
            b.set(x + 1, 2, 19, ModBlocks.METAL_DETECTOR.get());
            b.set(x - 1, 1, 18, B.facing(ModBlocks.realism("xray_scanner"), Direction.NORTH)); // scanner à bagages
            b.set(x + 2, 1, 18, B.facing(ModBlocks.realism("suitcase_pile"), Direction.SOUTH));
        }
        b.bot(15, 1, 21, Faction.POLICE, BotRole.SOLDIER, 3);                                  // agent de sûreté
        for (int x = 4; x <= 26; x += 11) {
            Deco.camera(b, x, 4, 18, Direction.SOUTH);
        }

        // ---------------- salle d'embarquement (z 20..26)
        for (int x : new int[]{5, 15, 25}) {
            b.set(x, 1, 22, B.facing(ModBlocks.realism("boarding_gate_desk"), Direction.SOUTH));
            b.set(x, 3, 20, B.facing(ModBlocks.realism("flight_board"), Direction.SOUTH));
        }
        for (int x = 5; x <= 25; x += 10) {
            Deco.bench(b, x, 1, 24, Direction.SOUTH);
            Deco.bench(b, x + 3, 1, 24, Direction.SOUTH);
        }
        for (int x : new int[]{5, 24}) {                                                       // carrousels à bagages avec valises
            b.set(x, 1, 25, B.facing(ModBlocks.realism("baggage_carousel"), Direction.NORTH));
            b.set(x + 1, 1, 25, B.facing(ModBlocks.realism("baggage_carousel"), Direction.NORTH));
            b.set(x, 2, 25, B.facing(ModBlocks.realism("suitcase_pile"), Direction.NORTH));
        }
        b.set(13, 1, 25, B.facing(ModBlocks.realism("baggage_cart"), Direction.EAST));
        b.set(18, 1, 25, B.facing(ModBlocks.realism("baggage_cart"), Direction.WEST));
        for (int x = 7; x <= 24; x += 6) {
            b.set(x, 4, 23, Blocks.SEA_LANTERN);
        }
        for (int x = 7; x <= 24; x += 6) {
            b.set(x, 4, 14, Blocks.SEA_LANTERN);
        }
        b.bot(12, 1, 23, Faction.CIVILIAN, BotRole.CIVILIAN, 5);
        b.bot(20, 1, 22, Faction.CIVILIAN, BotRole.CIVILIAN, 5);
        b.set(15, 3, 26, B.facing(ModBlocks.WALL_CLOCK.get(), Direction.NORTH));

        // ---------------- 1er étage : boutique hors taxes et salon
        int y1 = 5;
        b.fill(3, y1 + 1, 17, 24, y1 + 3, 17, wall);
        b.fill(13, y1 + 1, 17, 17, y1 + 3, 17, Blocks.AIR.defaultBlockState());
        for (int x = 7; x <= 23; x += 4) {
            b.chest(x, y1 + 1, 12, Direction.SOUTH, "city_shop", true);
            b.set(x, y1 + 2, 12, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
        }
        b.set(15, y1 + 1, 15, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        b.set(16, y1 + 1, 15, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
        CityGen.cashRegister(b, 15, y1 + 2, 15, Direction.SOUTH);
        CityGen.shopkeeper(b, 15, y1 + 1, 14);
        for (int x = 6; x <= 21; x += 5) {                                                    // salon face aux pistes
            Deco.bench(b, x, y1 + 1, 24, Direction.SOUTH);
            b.set(x, y1 + 4, 21, Blocks.SEA_LANTERN);
            b.set(x, y1 + 4, 14, Blocks.SEA_LANTERN);
        }
        b.set(14, y1 + 3, 18, B.facing(ModBlocks.realism("flight_board"), Direction.SOUTH));
        Deco.vendingMachine(b, 3, y1 + 1, 19, Direction.EAST);
        // escalier du rez-de-chaussée à l'étage (côté est)
        b.fill(26, 5, 19, 27, 5, 23, Blocks.AIR.defaultBlockState());
        for (int i = 0; i <= 4; i++) {
            b.fill(26, 1 + i, 24 - i, 27, 3 + i, 24 - i, Blocks.AIR.defaultBlockState());
            b.fill(26, 1 + i, 24 - i, 27, 1 + i, 24 - i, B.stairs(Blocks.SMOOTH_QUARTZ_STAIRS, Direction.NORTH));
        }
        Deco.antenna(b, 9, 12, 15, 4);
        BaseCompounds.lightGrid(b, 1, 3, 10, 30, 27);                                        // éclairage invisible
        BaseCompounds.lightGrid(b, 1, 8, 10, 30, 27);
    }

    // =====================================================================================================
    // AIRE DE STATIONNEMENT, TAXIWAY ET PISTE (128 x 48)
    // =====================================================================================================
    static void airside(B b) {
        final int len = 128;
        b.ground(0, 0, len - 1, 47, Blocks.GRAY_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 22);
        // aire de stationnement (z 0..25) : béton clair, postes de stationnement marqués en jaune
        b.fill(0, -1, 0, len - 1, -1, 25, Blocks.LIGHT_GRAY_CONCRETE);
        for (int cx : new int[]{36, 64, 95}) {
            b.fill(cx - 14, -1, 0, cx + 14, -1, 0, Blocks.YELLOW_CONCRETE);
            b.fill(cx - 14, -1, 25, cx + 14, -1, 25, Blocks.YELLOW_CONCRETE);
            b.fill(cx - 14, -1, 0, cx - 14, -1, 25, Blocks.YELLOW_CONCRETE);
            b.fill(cx + 14, -1, 0, cx + 14, -1, 25, Blocks.YELLOW_CONCRETE);
            b.fill(cx, -1, 13, cx, -1, 25, Blocks.YELLOW_CONCRETE);                              // ligne d'entrée du poste
        }
        // taxiway (z 26..30) avec ligne médiane jaune
        b.fill(0, -1, 26, len - 1, -1, 30, Blocks.GRAY_CONCRETE);
        for (int x = 0; x < len; x++) {
            if (x % 6 < 4) {
                b.set(x, -1, 28, Blocks.YELLOW_CONCRETE);
            }
        }
        // piste (z 31..46) : bitume, seuils, ligne médiane, feux de bord
        b.fill(0, -1, 31, len - 1, -1, 46, Blocks.BLACK_CONCRETE);
        for (int x = 0; x < len; x++) {
            for (int z = 31; z <= 46; z++) {
                boolean threshold = (x < 8 || x >= len - 8) && (z - 31) % 3 != 2 && z > 32 && z < 45;
                boolean centre = (z == 38 || z == 39) && x % 10 < 6 && x >= 12 && x < len - 12;
                boolean edge = (z == 31 || z == 46) && x % 2 == 0;
                if (threshold || centre || edge) {
                    b.set(x, -1, z, Blocks.WHITE_CONCRETE);
                }
            }
            if (x % 8 == 4) {
                b.set(x, 0, 31, B.facing(ModBlocks.realism("runway_light"), Direction.NORTH));      // feux de bord de piste
                b.set(x, 0, 46, B.facing(ModBlocks.realism("runway_light"), Direction.SOUTH));
            }
        }
        for (int z = 33; z <= 44; z += 3) {                                                      // feux d'approche aux extrémités
            b.set(0, 0, z, B.facing(ModBlocks.realism("runway_light"), Direction.EAST));
            b.set(len - 1, 0, z, B.facing(ModBlocks.realism("runway_light"), Direction.WEST));
        }
        // avions garés : deux avions de ligne régionaux et un avion léger, ouverts aux passagers
        b.milVehicle(36, 0, 12, MilType.REGIONAL_AIRLINER, 90);
        b.milVehicle(95, 0, 12, MilType.REGIONAL_AIRLINER, 90);
        b.milVehicle(64, 0, 16, MilType.LIGHT_CIVIL_PLANE, 90);
        // chariots à bagages, cônes, valises au pied des avions
        for (int cx : new int[]{36, 95}) {
            b.set(cx + 6, 0, 21, B.facing(ModBlocks.realism("baggage_cart"), Direction.EAST));
            b.set(cx + 8, 0, 21, B.facing(ModBlocks.realism("baggage_cart"), Direction.EAST));
            b.set(cx - 7, 0, 22, B.facing(ModBlocks.realism("suitcase_pile"), Direction.NORTH));
            for (int dz : new int[]{4, 21}) {
                b.set(cx - 12, 0, dz, ModBlocks.TRAFFIC_CONE.get());
                b.set(cx + 12, 0, dz, ModBlocks.TRAFFIC_CONE.get());
            }
            b.bot(cx + 4, 0, 18, Faction.CIVILIAN, BotRole.CIVILIAN, 6);                         // personnel au sol
        }
        b.bot(60, 0, 20, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        // dépôt de kérosène (ravitaillement) : réservoirs en bout d'aire
        for (int x = 116; x <= 124; x += 4) {
            b.set(x, 0, 3, ModBlocks.KEROSENE_TANK.get());
            b.set(x, 1, 3, ModBlocks.KEROSENE_TANK.get());
            b.fill(x - 1, -1, 2, x + 1, -1, 4, Blocks.YELLOW_CONCRETE);
        }
        // manche à air
        b.fill(64, 0, 42, 64, 5, 42, Blocks.IRON_BARS);
        b.set(64, 6, 42, Blocks.ORANGE_BANNER.defaultBlockState().setValue(net.minecraft.world.level.block.BannerBlock.ROTATION, 4));
        // tour de contrôle civile, en retrait sur le côté du parking avions
        tower(b, 9, 7);
        // camion-citerne
        b.fill(108, 0, 14, 113, 0, 16, Blocks.BLACK_CONCRETE);
        b.fill(108, 1, 14, 111, 2, 16, Blocks.WHITE_CONCRETE);
        b.fill(112, 1, 14, 112, 1, 16, Blocks.YELLOW_CONCRETE);
        b.fill(113, 1, 14, 113, 2, 16, Blocks.YELLOW_CONCRETE);
        // clôture périmétrique (ouverte devant l'aérogare et au portail de service)
        for (int x = 0; x < len; x++) {
            if ((x < 46 || x > 81) && (x < 20 || x > 25)) {
                fence(b, x, 0, true);
            }
            fence(b, x, 47, true);
        }
    }

    /** Un élément de la clôture de l'aéroport : grillage haute sécurité de 3 blocs et barbelés sur bavolet. */
    private static void fence(B b, int x, int z, boolean alongX) {
        for (int y = 0; y < 3; y++) {
            Deco.pane(b, fr.modeminecraft.registry.ModBlocks.SECURITY_FENCE.get(), x, y, z, !alongX, !alongX, alongX, alongX,
                    fr.modeminecraft.block.security.SecurityFenceBlock.Sign.NONE);
        }
        b.set(x, 3, z, fr.modeminecraft.registry.ModBlocks.CONCERTINA_WIRE.get().defaultBlockState()
                .setValue(fr.modeminecraft.block.security.ConcertinaBlock.AXIS,
                        alongX ? net.minecraft.core.Direction.Axis.X : net.minecraft.core.Direction.Axis.Z)
                .setValue(fr.modeminecraft.block.security.ConcertinaBlock.BRACKET, true));
    }

    /** Fût octogonal effilé, vigie vitrée à 360° et radar. */
    private static void tower(B b, int cx, int cz) {
        BaseCompounds.Foot foot = BaseCompounds.rect(cx - 3, cz - 3, cx + 3, cz + 3, 2);
        BaseCompounds.Foot shaft = BaseCompounds.rect(cx - 2, cz - 2, cx + 2, cz + 2, 1);
        for (int y = 0; y <= 20; y++) {
            BaseCompounds.Foot f = y < 4 ? foot : shaft;
            for (int x = cx - 3; x <= cx + 3; x++) {
                for (int z = cz - 3; z <= cz + 3; z++) {
                    if (f.in(x, z)) {
                        boolean edge = BaseCompounds.edge(f, x, z);
                        b.set(x, y, z, edge ? (y % 6 == 3 && (x == cx || z == cz) ? Blocks.LIGHT_BLUE_STAINED_GLASS
                                : Blocks.WHITE_CONCRETE) : Blocks.AIR);
                    }
                }
            }
        }
        BaseCompounds.Foot cab = BaseCompounds.rect(cx - 4, cz - 4, cx + 4, cz + 4, 2);
        BaseCompounds.Foot waist = BaseCompounds.rect(cx - 3, cz - 3, cx + 3, cz + 3, 1);
        for (int x = cx - 4; x <= cx + 4; x++) {
            for (int z = cz - 4; z <= cz + 4; z++) {
                if (!cab.in(x, z)) {
                    continue;
                }
                b.set(x, 20, z, Blocks.LIGHT_GRAY_CONCRETE);
                for (int y = 21; y <= 23; y++) {
                    BaseCompounds.Foot f = y == 21 ? waist : cab;                      // baies inclinées
                    b.set(x, y, z, f.in(x, z) && BaseCompounds.edge(f, x, z) ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.AIR);
                }
                b.set(x, 24, z, Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        b.fill(cx, 0, cz - 1, cx, 20, cz - 1, B.facing(Blocks.LADDER, Direction.SOUTH));
        b.fill(cx, 0, cz - 2, cx, 19, cz - 2, Blocks.WHITE_CONCRETE);
        b.fill(cx, 0, cz + 2, cx, 1, cz + 3, Blocks.AIR.defaultBlockState());                  // porte au sud
        b.set(cx + 2, 21, cz, B.facing(ModBlocks.SURVEILLANCE_MONITOR.get(), Direction.WEST));
        b.set(cx - 2, 21, cz, B.facing(ModBlocks.SURVEILLANCE_MONITOR.get(), Direction.EAST));
        b.set(cx, 23, cz + 2, Blocks.SEA_LANTERN);
        b.fill(cx, 25, cz, cx, 27, cz, Blocks.IRON_BARS.defaultBlockState());
        for (int i = -3; i <= 3; i++) {
            BaseCompounds.bars(b, cx + i, 27, cz, true, false);
        }
        b.set(cx, 28, cz, Blocks.REDSTONE_BLOCK);
        b.set(cx, 29, cz, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        b.bot(cx, 21, cz + 1, Faction.CIVILIAN, BotRole.CIVILIAN, 2);                          // contrôleur aérien
    }

    // =====================================================================================================
    // COULOIR AÉRIEN (1 chunk) : pelouse, rampe d'approche et clôture, rien au-dessus de 3 blocs
    // =====================================================================================================
    static void field(B b, int dx, int dz) {
        b.ground(0, 0, 15, 15, Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 30);
        if (dz == 15) {                                                                        // prolongement de l'axe de piste
            for (int x = 1; x < 16; x += 4) {
                for (int z = 4; z <= 10; z += 3) {
                    b.set(x, 0, z, Blocks.IRON_BARS);
                    b.set(x, 1, z, Blocks.LANTERN);
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            if (dz == 13) {
                fence(b, i, 0, true);
            }
            if (dz == 15) {
                fence(b, i, 15, true);
            }
            if (dx == -7) {
                fence(b, 0, i, false);
            }
            if (dx == 6) {
                fence(b, 15, i, false);
            }
        }
    }

    private Airport() {}
}
