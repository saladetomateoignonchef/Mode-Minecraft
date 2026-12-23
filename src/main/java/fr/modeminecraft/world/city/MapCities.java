package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.item.BossCardItem;
import fr.modeminecraft.registry.ModEntities;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import static fr.modeminecraft.world.city.Shapes.s;

/**
 * Lieux de la carte « Guerre froide » dessinés pour elle : plan des parcelles et construction. Ici : agrandissement de la
 * base aérienne américaine (lot 3), médina orientale, domaine du baron et village sur pilotis (lot 4). Le reste est dans
 * {@link MapCities2}. Un type de parcelle « m_... » n'existe que sur cette carte.
 */
public final class MapCities {
    private MapCities() {}

    /** Demi-taille (chunks) des villes de la carte ; les mondes ordinaires gardent {@link CityStructure#radius}. */
    static int radius(String variant) {
        return switch (variant) {
            case "base" -> 9;
            case "frontier", "refinery" -> 6;
            case "cartel", "stilts", "mine", "rebels" -> 5;
            default -> CityStructure.radius(variant);
        };
    }

    private static boolean in(int dx, int dz, int x0, int z0, int x1, int z1) {
        return dx >= x0 && dx <= x1 && dz >= z0 && dz <= z1;
    }

    private static CityLayout.Plot multi(String type, int above, int ax, int az, int w, int h) {
        return new CityLayout.Plot(type, above, 2, ax, az, w, h);
    }

    /** Parcelle de la carte, ou null pour garder le plan ordinaire. */
    static CityLayout.Plot plot(CityLayout layout, String variant, int rad, int dx, int dz) {
        if (variant.equals("cartel") && dz == 3 && Math.abs(dx) > rad && Math.abs(dx) <= rad + 3) {
            return CityLayout.Plot.of("m_clear", 6, dx, dz);                  // trouée d'approche dans la jungle
        }
        if (Math.abs(dx) > rad || Math.abs(dz) > rad) {
            return null;
        }
        return switch (variant) {
            case "base" -> airBase(rad, dx, dz);
            case "desert" -> medina(rad, dx, dz);
            case "cartel" -> baron(rad, dx, dz);
            case "stilts" -> stiltVillage(dx, dz);
            default -> MapCities2.plot(layout, variant, rad, dx, dz);
        };
    }

    static boolean build(B b, CityLayout layout, CityLayout.Plot plot, String variant, int dx, int dz, int rad) {
        String type = plot.type();
        double h = layout.hash(dx, dz, 51);
        if (variant.equals("base") && (type.equals("perimeter") || type.equals("mirador"))) {
            baseEdge(b, dx, dz, rad, type, layout.hash(dx, dz, 51));
            return true;
        }
        if (variant.equals("desert") && type.equals("palace")) {
            palace(b);
            return true;
        }
        switch (type) {
            case "m_runway" -> {
                AirFacilities.runway(b, 15 * 16, false);
                for (int x : new int[]{8, 112, 200}) {                        // trois bretelles depuis le taxiway
                    b.fill(x, -1, 0, x + 31, -1, 13, Blocks.LIGHT_GRAY_CONCRETE);
                    b.fill(x + 15, -1, 0, x + 16, -1, 13, Blocks.YELLOW_CONCRETE);
                }
            }
            case "m_runway_su" -> AirFacilities.runway(b, 11 * 16, true);
            case "m_cbunker" -> CommandBunker.surface(b, false);
            case "m_cbunker_su" -> CommandBunker.surface(b, true);
            case "m_ctower" -> AirFacilities.controlTower(b, false);
            case "m_ctower_su" -> AirFacilities.controlTower(b, true);
            case "m_hospital" -> AirFacilities.hospital(b, false);
            case "m_hospital_su" -> AirFacilities.hospital(b, true);
            case "m_heliport" -> AirFacilities.heliport(b, false);
            case "m_heliport_su" -> AirFacilities.heliport(b, true);
            case "m_hq" -> headquarters(b);
            case "m_taxi" -> taxiway(b, dx);
            case "m_road" -> baseRoad(b, layout, dx, dz);
            case "m_tarmac" -> tarmac(b, dx == -7 || dx == 6 || variant.equals("soviet") && dx == 9, dz);
            case "m_clear" -> clearway(b, dx, variant.equals("base"));
            case "m_apron" -> apron(b, dx);
            case "m_wall" -> {
                if (roadThrough(b) || dx == 0 || dz == 0) {
                    medinaGate(b, dx, dz, rad);
                } else {
                    medinaWall(b, dx, dz, rad);
                }
            }
            case "m_main" -> medinaStreet(b, dx, dz, h);
            case "m_alley" -> alleys(b, layout, dx, dz, h);
            case "m_mosque" -> mosque(b);
            case "m_oasis" -> oasis(b);
            case "m_souk" -> souk(b);
            case "m_estate" -> {
                if (Math.max(Math.abs(dx), Math.abs(dz)) == rad && roadThrough(b)) {
                    gate(b, Faction.CARTEL);
                } else {
                    garden(b, dx, dz, rad, h);
                }
            }
            case "m_villa" -> villa(b);
            case "m_pool" -> pool(b);
            case "m_zoo" -> zoo(b);
            case "m_strip" -> baronStrip(b);
            case "m_strip_end" -> stripEnd(b, dx);
            case "m_garage" -> garage(b);
            case "m_market" -> floatingMarket(b);
            case "m_smugglers" -> smugglers(b, h, dx == rad);
            case "m_trees" -> treeVillage(b, h);
            case "m_ghost" -> HauntedMangrove.build(b, dx, dz, h);
            case "m_pontoon" -> pontoon(b, h);
            default -> {
                return MapCities2.build(b, layout, plot, variant, dx, dz, rad);
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ outils communs
    /** Une route de la carte passe-t-elle sur ce chunk ? */
    static boolean roadThrough(B b) {
        for (MapPlan.Road road : MapPlan.get().roads) {
            for (int i = 0; i < road.xs().length; i++) {
                if (road.xs()[i] >= b.ox - 3 && road.xs()[i] <= b.ox + 18 && road.zs()[i] >= b.oz - 3 && road.zs()[i] <= b.oz + 18) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Entrée gardée : chaussée dégagée en croix, barrières et postes de garde dans les angles. */
    static void gate(B b, Faction f) {
        b.ground(0, 0, 15, 15, s(Blocks.GRAY_CONCRETE), s(Blocks.STONE), 20);
        for (int[] c : new int[][]{{0, 0}, {12, 0}, {0, 12}, {12, 12}}) {
            b.fill(c[0], 0, c[1], c[0] + 3, 4, c[1] + 3, Blocks.LIGHT_GRAY_CONCRETE);
            b.fill(c[0] + 1, 1, c[1] + 1, c[0] + 2, 3, c[1] + 2, Blocks.AIR);
            b.fill(c[0], 2, c[1] + 1, c[0] + 3, 2, c[1] + 2, Blocks.GLASS);
            b.set(c[0] + 1, 5, c[1] + 1, Blocks.SEA_LANTERN);
        }
        Deco.sandbags(b, 4, 0, 1, 4, 3);
        Deco.sandbags(b, 11, 0, 12, 11, 14);
        b.pair(2, 5, 2, f, 6);
        b.pair(6, 0, 10, f, 8);
    }

    // ------------------------------------------------------------------ base aérienne géante et QG (lot 3)
    /**
     * Plan de masse de la base américaine, une ligne par rangée de chunks (nord en haut, colonnes -8 à 8) ; l'enceinte
     * est au rang 9. Règles : hangars portes au sud sur un tarmac libre, taxiway parallèle à la piste, routes entre les
     * zones, bouts de piste dégagés.
     * <p>« . » bâtiment du scénario (plan commun), R route, a tarmac libre, P stationnement des chasseurs, T taxiway,
     * X dégagement de bout de piste, # parcelle d'un grand ouvrage (voir {@link #airBase}), b bâtiment de troupe en dur,
     * q baraque Quonset, c conteneurs, m parc auto, n antennes, t entraînement, o sport, H ordinaire.
     */
    private static final String[] US_PLAN = {
            "####RbtqRnocbR###",      // -8
            "####R##mR########",      // -7
            "####R##mR#####RRR",      // -6
            "RRRRRRRRRRRRRRRRR",      // -5
            "qcbR.....b..qR###",      // -4
            "###Rq...H...cR###",      // -3
            "###Rc....b...R###",      // -2
            "###R........q###R",      // -1
            "aaaa.........###R",      //  0
            "aaaa......mcm###R",      //  1
            "aaaa......RRRaaaa",      //  2
            "aaaaaaaaaaa##aaaa",      //  3
            "aaaaPPPPPPa##aaaa",      //  4
            "TTTTTTTTTTTTTTTTT",      //  5
            "X###############X",      //  6
            "X###############X",      //  7
            "X###############X"       //  8
    };

    private static CityLayout.Plot airBase(int rad, int dx, int dz) {
        if (Math.abs(dx) == rad || Math.abs(dz) == rad) {
            boolean tower = baseTower(rad, dx, dz);
            return CityLayout.Plot.of(tower ? "mirador" : "perimeter", tower ? 26 : 16, dx, dz);
        }
        if (in(dx, dz, -7, 6, 7, 8)) {
            return multi("m_runway", 24, -7, 6, 15, 3);
        }
        if (in(dx, dz, -8, -8, -5, -6)) {
            return multi("ammo_depot", 26, -8, -8, 4, 3);                    // à l'écart, angle nord-ouest
        }
        if (in(dx, dz, -3, -7, -2, -6)) {
            return multi("general_bunker", 24, -3, -7, 2, 2);                // complexe de commandement
        }
        if (in(dx, dz, 1, -7, 2, -6)) {
            return multi("m_cbunker", 24, 1, -7, 2, 2);
        }
        if (in(dx, dz, 3, -7, 5, -6)) {
            return multi("m_hospital", 24, 3, -7, 3, 2);                     // à côté de l'héliport (évacuations)
        }
        if (in(dx, dz, 6, -8, 8, -7)) {
            return multi("m_heliport", 20, 6, -8, 3, 2);
        }
        if (in(dx, dz, 6, -4, 8, -2)) {
            return multi("m_hq", 34, 6, -4, 3, 3);
        }
        if (in(dx, dz, -8, -3, -6, -1)) {
            return multi("aircraft_hangar", 18, -8, -3, 3, 3);               // bombardier
        }
        if (in(dx, dz, 5, -1, 7, 1)) {
            return multi("aircraft_hangar", 18, 5, -1, 3, 3);                // chasseurs
        }
        if (in(dx, dz, 3, 3, 4, 4)) {
            return multi("m_ctower", 48, 3, 3, 2, 2);                        // vue sur le tarmac et toute la piste
        }
        String type = switch (US_PLAN[dz + 8].charAt(dx + 8)) {
            case 'R' -> "m_road";
            case 'a' -> "m_tarmac";
            case 'P' -> "m_apron";
            case 'T' -> "m_taxi";
            case 'X' -> "m_clear";
            case 'b' -> "barracks_block";
            case 'q' -> "barracks_quonset";
            case 'c' -> "barracks_containers";
            case 'm' -> "motorpool";
            case 'n' -> "antenna_farm";
            case 't' -> "training";
            case 'o' -> "sports";
            case 'H' -> "mess_hall";
            default -> null;                                                  // scénario : plan commun
        };
        int above = type == null ? 0 : type.equals("antenna_farm") ? 20 : 16;
        return type == null ? null : CityLayout.Plot.of(type, above, dx, dz);
    }

    /** Miradors : aux angles et le long de l'enceinte, jamais dans l'axe de la piste ni devant un hangar. */
    private static boolean baseTower(int rad, int dx, int dz) {
        if (Math.abs(dx) == rad && Math.abs(dz) == rad) {
            return true;
        }
        if (dz == -rad) {
            return Math.abs(dx) == 2 || Math.abs(dx) == 6;
        }
        if (dz == rad) {
            return Math.abs(dx) == 5;
        }
        return dx == -rad ? dz == -7 || dz == -4 : dz == -4 || dz == 1;
    }

    /**
     * Enceinte de la base, en coordonnées (u : profondeur depuis le bord extérieur, v : le long du bord) : clôture, mines,
     * clôture intérieure, puis chemin de ronde de 4 blocs que rien n'interrompt. Portail coulissant là où passe une route.
     */
    private static void baseEdge(B b, int dx, int dz, int rad, String type, double h) {
        b.ground(0, 0, 15, 15, s(Blocks.GRAVEL), s(Blocks.STONE), 26);
        java.util.List<Direction> sides = new java.util.ArrayList<>();
        if (dx == -rad) {
            sides.add(Direction.WEST);
        }
        if (dx == rad) {
            sides.add(Direction.EAST);
        }
        if (dz == -rad) {
            sides.add(Direction.NORTH);
        }
        if (dz == rad) {
            sides.add(Direction.SOUTH);
        }
        boolean runwayEnd = Math.abs(dx) == rad && dz >= 6 && dz <= 8;
        boolean gate = sides.size() == 1 && (roadThrough(b) || dz == rad && dx == 0);
        for (Direction side : sides) {
            // à un angle, la clôture intérieure et la voie s'arrêtent sur celles de l'autre côté
            boolean startCorner = sides.size() == 2 && (side.getAxis() == Direction.Axis.X ? dz == -rad : dx == -rad);
            boolean endCorner = sides.size() == 2 && (side.getAxis() == Direction.Axis.X ? dz == rad : dx == rad);
            for (int u = 3; u <= 6; u++) {
                for (int v = startCorner ? 3 : 0; v <= (endCorner ? 12 : 15); v++) {
                    set(b, side, u, -1, v, u == 3 && v % 4 < 2 ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
                }
            }
            int in0 = startCorner ? 2 : 0, in1 = endCorner ? 13 : 15;                     // clôture intérieure
            if (gate) {
                edgeFence(b, side, 0, 0, 3, 4);
                edgeFence(b, side, 0, 12, 15, 4);
                edgeFence(b, side, 2, 0, 3, 3);
                edgeFence(b, side, 2, 12, 15, 3);
                for (int v = 4; v <= 11; v++) {
                    for (int u = 0; u <= 6; u++) {
                        set(b, side, u, -1, v, Blocks.GRAY_CONCRETE);
                    }
                }
            } else {
                edgeFence(b, side, 0, 0, 15, 4);
                edgeFence(b, side, 2, in0, in1, 3);
            }
            for (int v = 2; v <= 14; v += 4) {
                if (!gate || v < 4 || v > 11) {
                    mine(b, side, 1, v);
                }
            }
        }
        if (gate) {
            Direction side = sides.get(0);
            int[] p = local(side, 0, 4), q = local(side, 0, 11);
            Deco.gate(b, p[0], p[1], q[0], q[1], side.getOpposite());
            for (int v = 4; v <= 11; v++) {
                for (int u = 7; u < 16; u++) {
                    set(b, side, u, -1, v, Blocks.GRAY_CONCRETE);
                }
            }
            if (!runwayEnd) {                                                // aucun volume dans l'axe de la piste
                for (int v0 : new int[]{0, 12}) {
                    for (int v = v0; v < v0 + 4; v++) {
                        for (int u = 8; u < 12; u++) {
                            boolean wall = v == v0 || v == v0 + 3 || u == 8 || u == 11;
                            for (int y = 0; y <= 3; y++) {
                                set(b, side, u, y, v, y == 3 ? Blocks.SMOOTH_STONE : wall ? y == 1 ? Blocks.GLASS : Blocks.LIGHT_GRAY_CONCRETE : Blocks.AIR);
                            }
                        }
                    }
                    int[] w = local(side, 9, v0 == 0 ? 3 : 12);
                    b.fill(w[0], 0, w[1], w[0], 1, w[1], Blocks.AIR);
                    int[] g = local(side, 13, v0 + 1);
                    b.pair(g[0], 0, g[1], Faction.GARRISON, 6);
                }
            }
            return;
        }
        if (type.equals("mirador")) {
            int x0 = dx == -rad ? 7 : dx == rad ? 0 : 3, z0 = dz == -rad ? 7 : dz == rad ? 0 : 3;
            BaseCompounds.mirador(b, x0, z0, false, Math.abs(dz) >= Math.abs(dx) ? (dz < 0 ? Direction.NORTH : Direction.SOUTH)
                    : (dx < 0 ? Direction.WEST : Direction.EAST));
        } else if (h < 0.3 && !runwayEnd && !(dx == -rad && dz >= -3)) {      // batteries de roquettes tournées vers l'extérieur
            int[] r = local(sides.get(0), 11, 8);
            b.rocketBattery(r[0], 0, r[1], Integer.signum(dx) * (Math.abs(dx) == rad ? 1 : 0), Integer.signum(dz) * (Math.abs(dz) == rad ? 1 : 0));
        }
    }

    private static int[] local(Direction side, int u, int v) {
        return switch (side) {
            case WEST -> new int[]{u, v};
            case EAST -> new int[]{15 - u, v};
            case NORTH -> new int[]{v, u};
            default -> new int[]{v, 15 - u};
        };
    }

    private static void set(B b, Direction side, int u, int y, int v, Block block) {
        int[] p = local(side, u, v);
        b.set(p[0], y, p[1], block);
    }

    private static void edgeFence(B b, Direction side, int u, int v0, int v1, int height) {
        int[] p = local(side, u, v0), q = local(side, u, v1);
        Deco.fence(b, p[0], p[1], q[0], q[1], height);
    }

    private static void mine(B b, Direction side, int u, int v) {
        int[] p = local(side, u, v);
        b.mine(p[0], 0, p[1], false);
    }

    // ------------------------------------------------------------------ parcelles de circulation
    /** Route intérieure de 8 blocs, raccordée aux routes et portails voisins. */
    private static void baseRoad(B b, CityLayout layout, int dx, int dz) {
        b.ground(0, 0, 15, 15, s(Blocks.GRAVEL), s(Blocks.STONE), 24);
        boolean north = linked(layout, dx, dz - 1), south = linked(layout, dx, dz + 1),
                west = linked(layout, dx - 1, dz), east = linked(layout, dx + 1, dz);
        pave(b, 4, 4, 11, 11);
        if (north) {
            pave(b, 4, 0, 11, 3);
        }
        if (south) {
            pave(b, 4, 12, 11, 15);
        }
        if (west) {
            pave(b, 0, 4, 3, 11);
        }
        if (east) {
            pave(b, 12, 4, 15, 11);
        }
        for (int i = 0; i < 16; i += 4) {                                    // axe pointillé
            if ((west || east) && !(north && south)) {
                if (i < 4 ? west : i >= 12 ? east : true) {
                    b.fill(i + 1, -1, 7, i + 2, -1, 7, Blocks.WHITE_CONCRETE);
                }
            } else if (i < 4 ? north : i >= 12 ? south : true) {
                b.fill(7, -1, i + 1, 7, -1, i + 2, Blocks.WHITE_CONCRETE);
            }
        }
        if (Math.floorMod(dx + dz, 2) == 0 && !(north && west)) {
            Deco.lampPost(b, 1, 0, 1, Direction.EAST);
        }
    }

    private static void pave(B b, int x0, int z0, int x1, int z1) {
        b.fill(x0, -1, z0, x1, -1, z1, Blocks.GRAY_CONCRETE);
    }

    private static boolean linked(CityLayout layout, int dx, int dz) {
        CityLayout.Plot p = layout.plot(dx, dz);
        return p != null && (p.type().equals("m_road") || p.type().equals("perimeter"));
    }

    /** Tarmac libre : rien ne s'y dresse (c'est le dégagement des portes de hangars). */
    private static void tarmac(B b, boolean axis, int dz) {
        b.ground(0, 0, 15, 15, s(Blocks.LIGHT_GRAY_CONCRETE), s(Blocks.STONE), 24);
        if (axis) {
            b.fill(7, -1, 0, 7, -1, 15, Blocks.YELLOW_CONCRETE);                // axe de roulage devant le hangar
        }
        if (Math.floorMod(dz, 2) == 0) {
            b.set(0, -1, 8, Blocks.SEA_LANTERN);
        }
    }

    /** Dégagement de bout de piste : herbe rase, feux d'approche au ras du sol, voie venant du portail. */
    private static void clearway(B b, int dx, boolean road) {
        b.ground(0, 0, 15, 15, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 30);
        if (road) {
            pave(b, 6, 0, 9, 15);
            pave(b, dx < 0 ? 0 : 6, 6, dx < 0 ? 9 : 15, 9);
        }
        for (int x = 2; x < 16; x += 4) {
            if (x < 6 || x > 9) {
                b.set(x, -1, 2, Blocks.SEA_LANTERN);
                b.set(x, -1, 13, Blocks.SEA_LANTERN);
            }
        }
    }

    private static void taxiway(B b, int dx) {
        b.ground(0, 0, 15, 15, s(Blocks.LIGHT_GRAY_CONCRETE), s(Blocks.STONE), 24);
        b.fill(0, -1, 7, 15, -1, 8, Blocks.YELLOW_CONCRETE);
        for (int x = 2; x < 16; x += 6) {
            b.set(x, -1, 1, Blocks.SEA_LANTERN);
            b.set(x, -1, 14, Blocks.SEA_LANTERN);
        }
    }

    private static void apron(B b, int dx) {
        b.ground(0, 0, 15, 15, s(Blocks.LIGHT_GRAY_CONCRETE), s(Blocks.STONE), 24);
        b.fill(0, -1, 0, 0, -1, 15, Blocks.YELLOW_CONCRETE);
        MilType jet = switch (Math.floorMod(dx, 4)) {
            case 0 -> MilType.F_16C;
            case 1 -> MilType.F_22;
            case 2 -> MilType.F_15E;
            default -> MilType.A_10;
        };
        b.milVehicle(8, 0, 8, jet, 0);                                      // nez vers le taxiway (sud)
    }

    /** QG ultramoderne : anneau de verre sombre, salle d'opérations aux écrans géants, héliport et paraboles en toiture. */
    private static void headquarters(B b) {
        b.ground(0, 0, 47, 47, s(Blocks.SMOOTH_STONE), s(Blocks.STONE), 40);
        for (int f = 0; f < 4; f++) {
            int y = f * 6;
            b.fill(6, y - 1, 6, 41, y - 1, 41, Blocks.POLISHED_DEEPSLATE);
            b.walls(6, y, 6, 41, y + 4, 41, Blocks.BLACK_STAINED_GLASS);
            b.walls(5, y + 5, 5, 42, y + 5, 42, Blocks.WHITE_CONCRETE);
            for (int a = 6; a <= 41; a += 7) {
                for (int[] p : new int[][]{{a, 6}, {a, 41}, {6, a}, {41, a}}) {
                    b.fill(p[0], y, p[1], p[0], y + 4, p[1], Blocks.WHITE_CONCRETE);
                }
            }
            for (int x = 10; x <= 38; x += 7) {
                for (int z = 10; z <= 38; z += 7) {
                    b.set(x, y + 4, z, Blocks.SEA_LANTERN);
                }
            }
            b.fill(8, y, 8, 8, y + 5, 8, B.facing(Blocks.LADDER, Direction.EAST));
            b.fill(7, y, 8, 7, y + 5, 8, Blocks.WHITE_CONCRETE);
            b.pair(30, y, 30, Faction.GARRISON, 14);
        }
        b.fill(22, 0, 41, 25, 3, 41, Blocks.AIR);
        // salle d'opérations : mur d'écrans, table des cartes, consoles
        b.fill(10, 0, 8, 38, 4, 8, Blocks.BLACK_CONCRETE);
        for (int x = 11; x <= 35; x += 6) {
            b.fill(x, 1, 8, x + 4, 3, 8, x == 23 ? Blocks.BLUE_STAINED_GLASS : Blocks.LIGHT_BLUE_STAINED_GLASS);
            b.fill(x, 1, 7, x + 4, 3, 7, Blocks.SEA_LANTERN);
        }
        b.fill(19, 0, 18, 29, 0, 24, Blocks.SMOOTH_QUARTZ);
        b.fill(20, 1, 19, 28, 1, 23, Blocks.GREEN_CARPET);
        for (int x = 14; x <= 34; x += 5) {
            Deco.desk(b, x, 0, 13, Direction.SOUTH);
            Deco.desk(b, x, 0, 30, Direction.SOUTH);
        }
        b.bot(24, 0, 27, Faction.GARRISON, BotRole.OFFICER, 6);
        b.bot(17, 0, 21, Faction.GARRISON, BotRole.OFFICER, 6);
        // toiture : héliport, paraboles, antennes
        b.fill(6, 23, 6, 41, 23, 41, Blocks.GRAY_CONCRETE);
        Shapes.disc(b, 17, 23, 30, 8, s(Blocks.BLACK_CONCRETE));
        b.fill(14, 23, 27, 14, 23, 33, Blocks.WHITE_CONCRETE);
        b.fill(20, 23, 27, 20, 23, 33, Blocks.WHITE_CONCRETE);
        b.fill(14, 23, 30, 20, 23, 30, Blocks.WHITE_CONCRETE);
        b.milVehicle(17, 24, 30, MilType.UH_60_BLACK_HAWK, 90);
        for (int[] d : new int[][]{{34, 12}, {34, 24}, {14, 12}}) {
            b.fill(d[0], 24, d[1], d[0], 25, d[1], Blocks.IRON_BARS);
            Shapes.disc(b, d[0], 26, d[1], 3, s(Blocks.WHITE_CONCRETE));
            b.set(d[0], 27, d[1], Blocks.LIGHTNING_ROD);
        }
        Shapes.mast(b, 38, 24, 38, 8);
        for (int x : new int[]{14, 33}) {
            Shapes.flag(b, x, 0, 45, 10, Blocks.BLUE_WOOL, Blocks.RED_WOOL);
        }
    }

    // ------------------------------------------------------------------ médina orientale (lot 4)
    private static CityLayout.Plot medina(int rad, int dx, int dz) {
        if (Math.abs(dx) == rad || Math.abs(dz) == rad) {
            return CityLayout.Plot.of("m_wall", 20, dx, dz);
        }
        if (in(dx, dz, -2, -7, 2, -3)) {
            return multi("palace", 40, -2, -7, 5, 5);
        }
        if (in(dx, dz, 2, 2, 4, 4)) {
            return multi("m_mosque", 48, 2, 2, 3, 3);
        }
        if (in(dx, dz, -7, 3, -4, 6)) {
            return multi("m_oasis", 14, -7, 3, 4, 4);
        }
        if (in(dx, dz, 4, -5, 7, -3)) {
            return multi("m_souk", 14, 4, -5, 4, 3);
        }
        if (in(dx, dz, -8, -5, -5, -3)) {
            return multi("m_souk", 14, -8, -5, 4, 3);
        }
        if (dx == 0 || dz == 0) {
            return CityLayout.Plot.of("m_main", 10, dx, dz);
        }
        return CityLayout.Plot.of("m_alley", 20, dx, dz);
    }

    private static final Block[] CLOTH = {Blocks.RED_WOOL, Blocks.ORANGE_WOOL, Blocks.YELLOW_WOOL, Blocks.CYAN_WOOL, Blocks.WHITE_WOOL, Blocks.PURPLE_WOOL};
    private static final Block[] PLASTER = {Blocks.SANDSTONE, Blocks.SMOOTH_SANDSTONE, Blocks.TERRACOTTA, Blocks.WHITE_TERRACOTTA, Blocks.ORANGE_TERRACOTTA, Blocks.CUT_SANDSTONE};

    /** Quatre maisons à terrasse serrées autour de ruelles de 2 blocs, sous des toiles. */
    private static void alleys(B b, CityLayout layout, int dx, int dz, double h) {
        b.ground(0, 0, 15, 15, s(Blocks.SMOOTH_SANDSTONE), s(Blocks.SANDSTONE), 24);
        int i = 0;
        for (int hx : new int[]{1, 9}) {
            for (int hz : new int[]{1, 9}) {
                double k = layout.hash(dx * 4 + i, dz, 53);
                Block wall = PLASTER[(int) (k * PLASTER.length)];
                int floors = 1 + (int) (layout.hash(dx, dz * 4 + i, 54) * 3);
                int top = floors * 4;
                b.fill(hx, 0, hz, hx + 5, top, hz + 5, wall);
                b.fill(hx + 1, 0, hz + 1, hx + 4, top - 1, hz + 4, Blocks.AIR);
                for (int f = 1; f < floors; f++) {
                    b.fill(hx + 1, f * 4 - 1, hz + 1, hx + 4, f * 4 - 1, hz + 4, Blocks.SPRUCE_PLANKS);
                }
                b.fill(hx + 4, 0, hz + 4, hx + 4, top, hz + 4, B.facing(Blocks.LADDER, Direction.NORTH));
                int door = hz == 1 ? hz + 5 : hz;
                b.fill(hx + 2, 0, door, hx + 2, 1, door, Blocks.AIR);
                for (int f = 0; f < floors; f++) {
                    b.set(hx + (hx == 1 ? 0 : 5), f * 4 + 2, hz + 2, Blocks.SPRUCE_TRAPDOOR);
                    b.set(hx + (hx == 1 ? 5 : 0), f * 4 + 2, hz + 3, Blocks.SPRUCE_TRAPDOOR);
                    b.set(hx + 2, f * 4 + 1, hz == 1 ? hz : hz + 5, Blocks.AIR);
                }
                for (int x = hx; x <= hx + 5; x += 2) {
                    b.set(x, top + 1, hz, wall);
                    b.set(x, top + 1, hz + 5, wall);
                }
                if (k < 0.2) {
                    Shapes.dome(b, hx + 2, top + 1, hz + 2, 2, s(k < 0.1 ? Blocks.WHITE_CONCRETE : Blocks.CYAN_TERRACOTTA));
                } else {
                    b.set(hx + 1, top + 1, hz + 3, Blocks.FLOWER_POT);
                    b.set(hx + 3, top + 1, hz + 1, Blocks.BARREL);
                }
                b.set(hx + 1, 0, hz + 2, Blocks.DECORATED_POT);
                if (h > 0.78 && i == 3) {
                    b.chest(hx + 3, 0, hz + 3, Direction.UP, "desert_uranium", true);      // cache d'uranium de la milice
                }
                if (i == (int) (h * 4)) {
                    b.chest(hx + 1, 0, hz + 3, Direction.EAST, "camp_supplies", true);
                    b.bot(hx + 2, 0, hz + 2, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
                }
                i++;
            }
        }
        // toiles tendues au-dessus des ruelles, lanternes
        Block cloth = CLOTH[(int) (h * CLOTH.length)];
        for (int a = 1; a < 16; a += 3) {
            b.fill(7, 5, a, 8, 5, a, cloth);
            b.fill(a, 5, 7, a, 5, 8, CLOTH[(int) (h * 31) % CLOTH.length]);
        }
        b.set(7, 4, 7, Shapes.hanging(Blocks.LANTERN));
        if (h > 0.82) {
            b.bot(8, 0, 8, Faction.MILITIA, BotRole.SOLDIER, 14);
        }
    }

    private static void medinaStreet(B b, int dx, int dz, double h) {
        boolean ns = dx == 0, cross = dx == 0 && dz == 0;
        b.ground(0, 0, 15, 15, s(Blocks.CUT_SANDSTONE), s(Blocks.SANDSTONE), 20);
        if (cross) {
            // place centrale et fontaine
            Shapes.disc(b, 7, 0, 7, 4, s(Blocks.SMOOTH_QUARTZ));
            Shapes.disc(b, 7, 0, 7, 3, s(Blocks.WATER));
            b.fill(7, 0, 7, 7, 3, 7, Blocks.QUARTZ_PILLAR);
            b.set(7, 4, 7, Blocks.SEA_LANTERN);
            b.pair(12, 0, 12, Faction.MILITIA, 10);
            return;
        }
        for (int a = 0; a < 16; a++) {
            b.set(ns ? 7 : a, -1, ns ? a : 7, Blocks.TERRACOTTA);
        }
        for (int a : new int[]{3, 12}) {
            Shapes.palm(b, ns ? 1 : a, 0, ns ? a : 1, 7);
            Shapes.palm(b, ns ? 14 : a, 0, ns ? a : 14, 6);
        }
        // étals de marchands
        for (int a = 6; a <= 9; a++) {
            int x = ns ? 2 : a, z = ns ? a : 2;
            b.set(x, 0, z, a % 2 == 0 ? Blocks.BARREL : Blocks.COMPOSTER);
            b.set(x, 3, z, CLOTH[a % CLOTH.length]);
            b.set(x, 1, z, a % 2 == 0 ? Blocks.DECORATED_POT : Blocks.FLOWER_POT);
        }
        b.fill(ns ? 2 : 5, 0, ns ? 5 : 2, ns ? 2 : 5, 2, ns ? 5 : 2, Blocks.SPRUCE_FENCE);
        b.fill(ns ? 2 : 10, 0, ns ? 10 : 2, ns ? 2 : 10, 2, ns ? 10 : 2, Blocks.SPRUCE_FENCE);
        if (h < 0.4) {
            b.bot(ns ? 3 : 7, 0, ns ? 7 : 3, Faction.CIVILIAN, BotRole.CIVILIAN, 10);
        }
    }

    private static void medinaWall(B b, int dx, int dz, int rad) {
        b.ground(0, 0, 15, 15, s(Blocks.SAND), s(Blocks.SANDSTONE), 24);
        if (Math.abs(dx) == rad) {
            int x = dx < 0 ? 6 : 7;
            b.fill(x, 0, 0, x + 2, 9, 15, Blocks.CUT_SANDSTONE);
            for (int z = 0; z < 16; z += 2) {
                b.set(dx < 0 ? x : x + 2, 10, z, Blocks.SANDSTONE);
            }
        }
        if (Math.abs(dz) == rad) {
            int z = dz < 0 ? 6 : 7;
            b.fill(0, 0, z, 15, 9, z + 2, Blocks.CUT_SANDSTONE);
            for (int x = 0; x < 16; x += 2) {
                b.set(x, 10, dz < 0 ? z : z + 2, Blocks.SANDSTONE);
            }
        }
        if (Math.floorMod(dx + dz, 4) == 0) {
            b.fill(4, 0, 4, 11, 14, 11, Blocks.SANDSTONE);
            b.fill(5, 10, 5, 10, 13, 10, Blocks.AIR);
            b.fill(4, 15, 4, 11, 15, 11, B.slab(Blocks.SANDSTONE_SLAB, false));
            b.bot(7, 10, 7, Faction.MILITIA, BotRole.SNIPER, 2);
        }
    }

    private static void medinaGate(B b, int dx, int dz, int rad) {
        b.ground(0, 0, 15, 15, s(Blocks.CUT_SANDSTONE), s(Blocks.SANDSTONE), 24);
        boolean alongZ = Math.abs(dx) == rad;
        for (int a : new int[]{0, 12}) {
            if (alongZ) {
                b.fill(4, 0, a, 11, 14, a + 3, Blocks.CUT_SANDSTONE);
                b.fill(4, 12, a, 11, 12, a + 3, Blocks.CYAN_TERRACOTTA);
            } else {
                b.fill(a, 0, 4, a + 3, 14, 11, Blocks.CUT_SANDSTONE);
                b.fill(a, 12, 4, a + 3, 12, 11, Blocks.CYAN_TERRACOTTA);
            }
        }
        if (alongZ) {
            b.fill(6, 10, 4, 9, 13, 11, Blocks.SMOOTH_SANDSTONE);
            b.bot(7, 0, 2, Faction.MILITIA, BotRole.SOLDIER, 4);
        } else {
            b.fill(4, 10, 6, 11, 13, 9, Blocks.SMOOTH_SANDSTONE);
            b.bot(2, 0, 7, Faction.MILITIA, BotRole.SOLDIER, 4);
        }
    }

    /** Palais (80 x 80) : enceinte, jardins d'eau, salle du trône sous une grande coupole dorée, tours. */
    private static void palace(B b) {
        b.ground(0, 0, 79, 79, s(Blocks.SMOOTH_SANDSTONE), s(Blocks.SANDSTONE), 44);
        b.walls(2, 0, 2, 77, 8, 77, Blocks.WHITE_CONCRETE);
        b.walls(2, 7, 2, 77, 7, 77, Blocks.CYAN_TERRACOTTA);
        b.fill(36, 0, 77, 43, 6, 77, Blocks.AIR);
        for (int x : new int[]{5, 74}) {
            for (int z : new int[]{5, 74}) {
                Shapes.cylinder(b, x, 0, z, 4, 20, s(Blocks.WHITE_CONCRETE), true);
                Shapes.disc(b, x, 21, z, 5, s(Blocks.SMOOTH_SANDSTONE));
                Shapes.dome(b, x, 22, z, 4, s(Blocks.GOLD_BLOCK));
                b.turret(x, 22, z, fr.modeminecraft.entity.MountedGunEntity.Kind.MG42, z < 40 ? 180 : 0, Faction.MILITIA);
            }
        }
        // jardins : canaux en croix, palmiers, parterres
        b.fill(38, -1, 46, 41, -1, 72, Blocks.WATER);
        b.fill(14, -1, 58, 65, -1, 60, Blocks.WATER);
        b.fill(36, -1, 58, 43, -1, 60, Blocks.SMOOTH_QUARTZ);
        for (int z = 48; z <= 70; z += 7) {
            Shapes.palm(b, 33, 0, z, 8);
            Shapes.palm(b, 46, 0, z, 8);
        }
        for (int x : new int[]{14, 56}) {
            for (int z : new int[]{46, 64}) {
                b.fill(x, -1, z, x + 9, -1, z + 9, Blocks.GRASS_BLOCK);
                b.fill(x + 1, 0, z + 1, x + 8, 0, z + 8, Shapes.leaves(Blocks.FLOWERING_AZALEA_LEAVES));
                b.fill(x + 3, 0, z + 3, x + 6, 0, z + 6, Blocks.AIR);
            }
        }
        // corps principal
        b.fill(16, 0, 10, 63, 14, 40, Blocks.WHITE_CONCRETE);
        b.fill(18, 0, 12, 61, 12, 38, Blocks.AIR);
        b.fill(18, -1, 12, 61, -1, 38, Blocks.SMOOTH_QUARTZ);
        b.fill(37, -1, 14, 42, -1, 40, Blocks.RED_CONCRETE);
        b.fill(36, 0, 40, 43, 7, 40, Blocks.AIR);
        for (int x = 20; x <= 58; x += 6) {
            if (x < 34 || x > 44) {
                b.fill(x, 2, 40, x + 2, 9, 40, Blocks.LIGHT_BLUE_STAINED_GLASS);
            }
            b.fill(x, 0, 16, x, 12, 16, Blocks.QUARTZ_PILLAR);
            b.fill(x, 0, 34, x, 12, 34, Blocks.QUARTZ_PILLAR);
            b.set(x, 11, 25, Shapes.hanging(Blocks.LANTERN));
            b.set(x, 12, 25, Blocks.CHAIN);
        }
        b.walls(16, 15, 10, 63, 15, 40, Blocks.SANDSTONE_WALL);
        Shapes.cylinder(b, 40, 15, 25, 11, 19, s(Blocks.CYAN_TERRACOTTA), true);
        Shapes.dome(b, 40, 20, 25, 11, s(Blocks.GOLD_BLOCK));
        b.fill(40, 31, 25, 40, 36, 25, Blocks.LIGHTNING_ROD);
        Shapes.disc(b, 40, 14, 25, 9, s(Blocks.AIR));
        // trône, trésor, garde
        b.fill(36, 0, 12, 43, 1, 15, Blocks.SMOOTH_QUARTZ);
        b.set(39, 2, 13, B.stairs(Blocks.RED_NETHER_BRICK_STAIRS, Direction.NORTH));
        b.fill(38, 2, 12, 40, 5, 12, Blocks.GOLD_BLOCK);
        b.chest(20, 0, 13, Direction.SOUTH, "cartel_safe", false);
        b.chest(59, 0, 13, Direction.SOUTH, "lab", false);
        b.bot(39, 2, 16, Faction.MILITIA, BotRole.BOSS, 5);
        for (int x : new int[]{32, 47}) {
            b.pair(x, 0, 28, Faction.MILITIA, 10);
            b.pair(x, 0, 66, Faction.MILITIA, 10);
        }
        BossVaults.build(b, 46, 0, 14, 12, false, BossCardItem.VaultType.DESERT_PALACE);       // salle secrète près du trône
        // dépôt d'uranium de la milice : conteneurs plombés
        b.fill(52, -1, 30, 57, -1, 35, Blocks.YELLOW_GLAZED_TERRACOTTA);
        b.chest(53, 0, 31, Direction.UP, "desert_uranium", true);
        b.chest(54, 0, 31, Direction.UP, "desert_uranium", true);
        b.chest(53, 0, 32, Direction.UP, "desert_uranium", true);
        b.set(56, 0, 34, Blocks.IRON_BLOCK);
        b.chest(22, 0, 37, Direction.NORTH, "city_vault", false);
        Deco.armoryRack(b, 24, 0, 37, Direction.NORTH);
        b.chest(26, 0, 37, Direction.NORTH, "military_crate", false);
        b.milVehicle(26, 0, 71, MilType.T_80BVM, 180);
        b.milVehicle(54, 0, 71, MilType.BTR_80, 180);
    }

    /** Grande mosquée (48 x 48) : cour à ablutions, salle de prière sous coupole, quatre minarets. */
    private static void mosque(B b) {
        b.ground(0, 0, 47, 47, s(Blocks.SMOOTH_SANDSTONE), s(Blocks.SANDSTONE), 52);
        b.fill(10, 0, 6, 37, 11, 26, Blocks.WHITE_CONCRETE);
        b.fill(11, 0, 7, 36, 10, 25, Blocks.AIR);
        b.fill(11, -1, 7, 36, -1, 25, Blocks.RED_CONCRETE);
        for (int x = 13; x <= 34; x += 3) {
            b.fill(x, 0, 26, x + 1, 4, 26, Blocks.AIR);
            b.set(x, 5, 26, Blocks.CYAN_TERRACOTTA);
        }
        for (int x = 15; x <= 31; x += 8) {
            b.fill(x, 0, 14, x, 10, 14, Blocks.QUARTZ_PILLAR);
            b.set(x, 7, 18, Shapes.hanging(Blocks.LANTERN));
            b.fill(x, 8, 18, x, 10, 18, Blocks.CHAIN);
        }
        Shapes.cylinder(b, 23, 12, 16, 9, 15, s(Blocks.SMOOTH_SANDSTONE), true);
        Shapes.dome(b, 23, 16, 16, 9, s(Blocks.WARPED_WART_BLOCK));
        Shapes.disc(b, 23, 11, 16, 7, s(Blocks.AIR));
        b.fill(23, 26, 16, 23, 29, 16, Blocks.LIGHTNING_ROD);
        for (int[] m : new int[][]{{5, 5}, {42, 5}, {5, 42}, {42, 42}}) {
            Shapes.cylinder(b, m[0], 0, m[1], 3, 34, s(Blocks.WHITE_CONCRETE), false);
            Shapes.disc(b, m[0], 26, m[1], 4.4, s(Blocks.SMOOTH_SANDSTONE));
            Shapes.cylinder(b, m[0], 27, m[1], 4.4, 27, s(Blocks.SANDSTONE_WALL), true);
            Shapes.dome(b, m[0], 35, m[1], 3, s(Blocks.GOLD_BLOCK));
            b.fill(m[0], 38, m[1], m[0], 41, m[1], Blocks.LIGHTNING_ROD);
        }
        // cour et bassin
        b.fill(20, -1, 33, 27, -1, 40, Blocks.WATER);
        b.walls(19, -1, 32, 28, -1, 41, Blocks.CYAN_TERRACOTTA);
        for (int x = 12; x <= 36; x += 6) {
            b.fill(x, 0, 45, x, 4, 45, Blocks.QUARTZ_PILLAR);
        }
        b.fill(12, 5, 45, 36, 5, 45, Blocks.SMOOTH_SANDSTONE);
        b.bot(23, 0, 20, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
    }

    private static void oasis(B b) {
        b.ground(0, 0, 63, 63, s(Blocks.SAND), s(Blocks.SANDSTONE), 24);
        for (int x = 0; x < 64; x++) {
            for (int z = 0; z < 64; z++) {
                double r = Math.hypot(x - 31.5, z - 31.5) + Math.sin(Math.atan2(z - 31.5, x - 31.5) * 5) * 3;
                if (r < 17) {
                    b.set(x, -1, z, Blocks.WATER);
                    b.set(x, -2, z, r < 10 ? Blocks.WATER : Blocks.SAND);
                    b.set(x, -3, z, Blocks.CLAY);
                } else if (r < 25) {
                    b.set(x, -1, z, Blocks.GRASS_BLOCK);
                    if (b.r.nextFloat() < 0.18f) {
                        b.set(x, 0, z, Blocks.SHORT_GRASS);
                    }
                }
            }
        }
        for (int i = 0; i < 16; i++) {
            double a = i * Math.PI / 8;
            Shapes.palm(b, (int) (31 + Math.cos(a) * (21 + i % 3)), 0, (int) (31 + Math.sin(a) * (21 + i % 3)), 6 + i % 4);
        }
        // tentes de nomades et chameliers
        for (int[] t : new int[][]{{4, 4}, {52, 6}, {6, 50}, {50, 50}}) {
            Shapes.tent(b, t[0], 0, t[1], 7, CLOTH[(t[0] + t[1]) % CLOTH.length]);
            b.set(t[0] + 2, 0, t[1] + 8, Blocks.CAMPFIRE);
            b.bot(t[0] + 2, 0, t[1] + 2, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        }
        b.animal(10, 0, 30, net.minecraft.world.entity.EntityType.CAMEL);
        b.animal(52, 0, 32, net.minecraft.world.entity.EntityType.CAMEL);
    }

    private static void souk(B b) {
        b.ground(0, 0, 63, 47, s(Blocks.SMOOTH_SANDSTONE), s(Blocks.SANDSTONE), 24);
        for (int z = 4; z <= 40; z += 12) {
            // allée marchande voûtée
            for (int x = 2; x <= 61; x++) {
                b.set(x, 5, z + 1, x % 6 < 3 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
                b.set(x, 6, z + 2, x % 6 < 3 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
                b.set(x, 6, z + 3, x % 6 < 3 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
                b.set(x, 5, z + 4, x % 6 < 3 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
            }
            for (int x = 2; x <= 58; x += 7) {
                Block wall = PLASTER[(x + z) % PLASTER.length];
                b.fill(x, 0, z - 3, x + 5, 4, z, wall);
                b.fill(x + 1, 0, z - 2, x + 4, 3, z, Blocks.AIR);
                b.fill(x + 1, 0, z, x + 4, 0, z, B.slab(Blocks.SPRUCE_SLAB, true));
                b.set(x + 1, 1, z, Blocks.DECORATED_POT);
                b.set(x + 3, 1, z, Blocks.FLOWER_POT);
                b.set(x + 1, 0, z - 2, Blocks.BARREL);
                b.set(x + 4, 0, z - 2, CLOTH[(x / 7 + z) % CLOTH.length]);
                b.set(x + 2, 3, z - 1, Shapes.hanging(Blocks.LANTERN));
                if ((x / 7 + z / 12) % 3 == 0) {
                    b.bot(x + 2, 0, z - 1, Faction.TRADER, BotRole.TRADER, 2);
                }
                if ((x / 7 + z / 12) % 4 == 1) {
                    b.bot(x + 3, 0, z + 3, Faction.CIVILIAN, BotRole.CIVILIAN, 12);
                }
            }
        }
        b.chest(61, 0, 2, Direction.WEST, "camp_supplies", false);
    }

    // ------------------------------------------------------------------ domaine du baron (lot 4)
    private static CityLayout.Plot baron(int rad, int dx, int dz) {
        if (in(dx, dz, -2, -2, 1, 0)) {
            return multi("m_villa", 22, -2, -2, 4, 3);
        }
        if (in(dx, dz, -1, 1, 1, 2)) {
            return multi("m_pool", 10, -1, 1, 3, 2);
        }
        if (in(dx, dz, 2, -2, 4, 0)) {
            return multi("m_zoo", 10, 2, -2, 3, 3);
        }
        if (in(dx, dz, -4, -2, -3, -1)) {
            return multi("m_garage", 10, -4, -2, 2, 2);
        }
        if (in(dx, dz, -3, 3, 3, 3)) {
            return multi("m_strip", 12, -3, 3, 7, 1);
        }
        if (dz == 3) {                                                        // bouts de piste dégagés jusqu'à l'enceinte
            return CityLayout.Plot.of(Math.abs(dx) == rad ? "m_strip_end" : "m_clear", 6, dx, dz);
        }
        return CityLayout.Plot.of("m_estate", 16, dx, dz);
    }

    private static void garden(B b, int dx, int dz, int rad, double h) {
        b.ground(0, 0, 15, 15, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 24);
        if (Math.abs(dx) == rad) {
            estateWall(b, dx < 0 ? 0 : 15, 0, dx < 0 ? 0 : 15, 15);
        }
        if (Math.abs(dz) == rad) {
            estateWall(b, 0, dz < 0 ? 0 : 15, 15, dz < 0 ? 0 : 15);
        }
        if (dx == 0 || dz == 0) {
            boolean ns = dx == 0;
            b.fill(ns ? 6 : 0, -1, ns ? 0 : 6, ns ? 9 : 15, -1, ns ? 15 : 9, Blocks.GRAVEL);
            for (int a = 2; a < 16; a += 7) {
                Shapes.palm(b, ns ? 4 : a, 0, ns ? a : 4, 8);
                Shapes.palm(b, ns ? 11 : a, 0, ns ? a : 11, 8);
            }
        } else {
            Shapes.palm(b, 4, 0, 4, 6 + (int) (h * 4));
            b.fill(9, 0, 9, 12, 0, 12, Shapes.leaves(h < 0.5 ? Blocks.FLOWERING_AZALEA_LEAVES : Blocks.JUNGLE_LEAVES));
            if (h > 0.7) {
                Shapes.disc(b, 10, 0, 4, 3, s(Blocks.SMOOTH_QUARTZ));
                Shapes.disc(b, 10, 0, 4, 2, s(Blocks.WATER));
            }
        }
        if (h < 0.22) {
            b.pair(8, 0, 8, Faction.CARTEL, 20);
        }
        if (h > 0.93) {
            b.animal(6, 0, 12, net.minecraft.world.entity.EntityType.PARROT);
        }
    }

    private static void estateWall(B b, int x0, int z0, int x1, int z1) {
        b.fill(x0, 0, z0, x1, 5, z1, Blocks.WHITE_CONCRETE);
        b.fill(x0, 6, z0, x1, 6, z1, Blocks.RED_TERRACOTTA);
        b.set((x0 + x1) / 2, 7, (z0 + z1) / 2, Blocks.LANTERN);
    }

    /** Villa du baron (64 x 48) : hacienda blanche à arcades, toit de tuiles, salon doré, salle des coffres. */
    private static void villa(B b) {
        b.ground(0, 0, 63, 47, s(Blocks.SMOOTH_STONE), s(Blocks.STONE), 28);
        for (int f = 0; f < 2; f++) {
            int y = f * 7;
            b.fill(8, y - 1, 8, 55, y - 1, 34, f == 0 ? Blocks.SMOOTH_QUARTZ : Blocks.DARK_OAK_PLANKS);
            b.walls(8, y, 8, 55, y + 5, 34, Blocks.WHITE_CONCRETE);
            for (int x = 11; x <= 51; x += 5) {
                b.fill(x, y + 1, 34, x + 2, y + 3, 34, Blocks.GLASS);
                b.fill(x, y + 1, 8, x + 2, y + 3, 8, Blocks.GLASS);
            }
            for (int x = 14; x <= 50; x += 9) {
                b.set(x, y + 4, 21, Shapes.hanging(Blocks.LANTERN));
                b.set(x, y + 5, 21, Blocks.CHAIN);
            }
            b.fill(24, y, 9, 24, y + 5, 33, Blocks.WHITE_CONCRETE);
            b.fill(40, y, 9, 40, y + 5, 33, Blocks.WHITE_CONCRETE);
            b.fill(24, y, 20, 24, y + 2, 22, Blocks.AIR);
            b.fill(40, y, 20, 40, y + 2, 22, Blocks.AIR);
        }
        // galerie à arcades en façade sud
        for (int x = 8; x <= 55; x += 6) {
            b.fill(x, 0, 40, x, 5, 40, Blocks.QUARTZ_PILLAR);
        }
        b.fill(8, 6, 35, 55, 6, 40, Blocks.SMOOTH_QUARTZ);
        b.walls(8, 7, 35, 55, 7, 40, Blocks.DIORITE_WALL);
        b.fill(8, 7, 35, 55, 7, 39, Blocks.AIR);
        b.fill(30, 0, 34, 33, 3, 34, Blocks.AIR);
        b.fill(30, 7, 34, 33, 9, 34, Blocks.AIR);
        // toit de tuiles en pente
        for (int i = 0; i < 8; i++) {
            b.walls(7 + i * 2, 13 + i, 7 + i * 2, 56 - i * 2, 13 + i, 35 - i * 2, Blocks.RED_TERRACOTTA);
            b.walls(8 + i * 2, 13 + i, 8 + i * 2, 55 - i * 2, 13 + i, 34 - i * 2, Blocks.RED_TERRACOTTA);
        }
        // escalier, mobilier
        b.fill(10, 0, 10, 10, 6, 10, B.facing(Blocks.LADDER, Direction.EAST));
        b.fill(9, 0, 10, 9, 6, 10, Blocks.WHITE_CONCRETE);
        for (int x = 28; x <= 36; x += 4) {
            b.set(x, 0, 16, B.stairs(Blocks.RED_NETHER_BRICK_STAIRS, Direction.NORTH));
            b.set(x, 0, 19, Blocks.DARK_OAK_FENCE);
            b.set(x, 1, 19, Blocks.RED_CARPET);
        }
        b.fill(29, 0, 10, 35, 0, 11, Blocks.BOOKSHELF);
        b.set(32, 1, 10, Blocks.SKELETON_SKULL);
        for (int x = 12; x <= 20; x += 4) {
            Deco.bed(b, x, 7, 11, Direction.NORTH, Blocks.RED_BED);
        }
        Deco.desk(b, 48, 7, 14, Direction.SOUTH);
        for (int z = 10; z <= 18; z += 2) {
            b.set(53, 0, z, Blocks.GOLD_BLOCK);
        }
        b.chest(53, 0, 26, Direction.WEST, "cartel_safe", false);
        b.chest(53, 0, 28, Direction.WEST, "cartel_safe", false);
        b.bot(46, 7, 18, Faction.CARTEL, BotRole.BOSS, 5);                     // El Patrón
        BossVaults.build(b, 46, 0, 20, 12, false, BossCardItem.VaultType.CARTEL_VILLA);
        for (int[] g : new int[][]{{14, 0}, {48, 0}, {32, 7}}) {
            b.pair(g[0], g[1], 27, Faction.CARTEL, 10);
        }
        b.pair(18, 0, 44, Faction.CARTEL, 16);
        b.pair(44, 0, 44, Faction.CARTEL, 16);
    }

    private static void pool(B b) {
        b.ground(0, 0, 47, 31, s(Blocks.SMOOTH_SANDSTONE), s(Blocks.STONE), 20);
        b.fill(9, -4, 6, 38, -1, 24, Blocks.LIGHT_BLUE_CONCRETE);
        b.fill(10, -3, 7, 37, -1, 23, Blocks.WATER);
        b.fill(8, -1, 5, 39, -1, 5, Blocks.SMOOTH_QUARTZ);
        b.fill(8, -1, 25, 39, -1, 25, Blocks.SMOOTH_QUARTZ);
        for (int x = 12; x <= 36; x += 6) {
            b.set(x, 0, 28, B.stairs(Blocks.BIRCH_STAIRS, Direction.SOUTH));
            b.fill(x + 2, 0, 28, x + 2, 2, 28, Blocks.BIRCH_FENCE);
            b.fill(x + 1, 3, 27, x + 3, 3, 29, x % 12 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL);
        }
        b.fill(2, 0, 10, 4, 0, 20, B.slab(Blocks.DARK_OAK_SLAB, true));
        b.set(3, 1, 12, Blocks.BREWING_STAND);
        b.set(3, 1, 18, Blocks.FLOWER_POT);
        b.fill(1, 3, 9, 5, 3, 21, B.slab(Blocks.BAMBOO_SLAB, false));
        b.fill(1, 0, 9, 1, 2, 9, Blocks.BAMBOO_FENCE);
        b.fill(1, 0, 21, 1, 2, 21, Blocks.BAMBOO_FENCE);
        for (int x : new int[]{4, 43}) {
            Shapes.palm(b, x, 0, 3, 8);
            Shapes.palm(b, x, 0, 28, 7);
        }
        b.bot(6, 0, 15, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        b.pair(43, 0, 16, Faction.CARTEL, 10);
    }

    private static void zoo(B b) {
        b.ground(0, 0, 47, 47, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 20);
        b.walls(3, 0, 3, 44, 1, 44, Blocks.OAK_FENCE);
        for (int x = 8; x <= 40; x += 16) {
            Shapes.palm(b, x, 0, 8, 6);
            b.fill(x - 2, 0, 38, x + 2, 0, 39, Blocks.HAY_BLOCK);
        }
        Shapes.disc(b, 34, -1, 24, 6, s(Blocks.WATER));
        // abri des animaux
        for (int[] p : new int[][]{{8, 18}, {8, 28}, {16, 18}, {16, 28}}) {
            b.fill(p[0], 0, p[1], p[0], 3, p[1], Blocks.STRIPPED_OAK_LOG);
        }
        b.fill(7, 4, 17, 17, 4, 29, B.slab(Blocks.BAMBOO_SLAB, false));
        for (int i = 0; i < 6; i++) {
            b.animal(12 + i * 4, 0, 14 + (i % 3) * 9, ModEntities.ZEBRA.get());
        }
        b.animal(38, 0, 40, net.minecraft.world.entity.EntityType.PARROT);
    }

    private static void baronStrip(B b) {
        b.ground(0, 0, 111, 15, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 20);
        b.fill(2, -1, 3, 109, -1, 12, Blocks.BLACK_CONCRETE);
        for (int x = 6; x < 106; x += 8) {
            b.fill(x, -1, 7, x + 3, -1, 8, Blocks.WHITE_CONCRETE);
        }
        for (int x = 4; x < 108; x += 8) {
            b.set(x, -1, 2, Blocks.SEA_LANTERN);
            b.set(x, -1, 13, Blocks.SEA_LANTERN);
        }
        b.milVehicle(14, 0, 8, MilType.LIGHT_CIVIL_PLANE, -90);
        Shapes.crates(b, 26, 0, 0);
        Shapes.crates(b, 30, 0, 0);
        b.fill(102, 0, 0, 102, 6, 0, Blocks.OAK_FENCE);
        b.set(103, 6, 0, Blocks.ORANGE_WOOL);
        b.pair(32, 0, 1, Faction.CARTEL, 20);
    }

    /** Enceinte au bout de la piste du baron : clôture basse (le mur et les palmiers couperaient la trajectoire). */
    private static void stripEnd(B b, int dx) {
        b.ground(0, 0, 15, 15, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 24);
        int x = dx < 0 ? 0 : 15;
        Deco.fence(b, x, 0, x, 15, 3);
    }

    private static void garage(B b) {
        b.ground(0, 0, 31, 31, s(Blocks.GRAY_CONCRETE), s(Blocks.STONE), 20);
        b.fill(2, 6, 2, 29, 6, 18, Blocks.WHITE_CONCRETE);
        b.fill(2, 0, 2, 29, 5, 2, Blocks.WHITE_CONCRETE);
        for (int x = 2; x <= 29; x += 9) {
            b.fill(x, 0, 2, x, 5, 18, Blocks.WHITE_CONCRETE);
        }
        VehicleEntity.Type[] cars = {VehicleEntity.Type.JEEP, VehicleEntity.Type.QUAD, VehicleEntity.Type.JEEP};
        for (int i = 0; i < 3; i++) {
            b.vehicle(6 + i * 9, 0, 9, cars[i], 0);
            b.set(6 + i * 9, 5, 9, Blocks.SEA_LANTERN);
        }
        Shapes.crates(b, 4, 0, 24);
        b.chest(27, 0, 26, Direction.WEST, "cartel_safe", false);
        b.pair(16, 0, 24, Faction.CARTEL, 12);
    }

    // ------------------------------------------------------------------ village sur pilotis (lot 4)
    private static CityLayout.Plot stiltVillage(int dx, int dz) {
        if (in(dx, dz, -1, -1, 1, 1)) {
            return multi("m_market", 14, -1, -1, 3, 3);
        }
        String type = dx <= -2 ? "m_trees" : dz >= 2 ? "m_ghost" : dx >= 2 && dz <= -1 ? "m_smugglers" : "m_pontoon";
        return CityLayout.Plot.of(type, 24, dx, dz);
    }

    /** Passerelles en croix au niveau du village (y = -1), sur pilotis : elles relient toutes les parcelles. */
    private static void walkways(B b, int size, Block plank) {
        int m = size / 2;
        b.fill(0, -1, m - 2, size - 1, -1, m + 1, plank);
        b.fill(m - 2, -1, 0, m + 1, -1, size - 1, plank);
        b.fill(0, 0, m - 2, size - 1, 3, m + 1, Blocks.AIR);
        b.fill(m - 2, 0, 0, m + 1, 3, size - 1, Blocks.AIR);
        for (int a = 1; a < size; a += 6) {
            b.fill(a, -6, m - 2, a, -2, m - 2, Blocks.MANGROVE_LOG);
            b.fill(m + 1, -6, a, m + 1, -2, a, Blocks.MANGROVE_LOG);
        }
    }

    private static void hut(B b, int x, int z, Block wall, Block roof) {
        for (int[] p : new int[][]{{0, 0}, {4, 0}, {0, 4}, {4, 4}}) {
            b.fill(x + p[0], -6, z + p[1], x + p[0], 3, z + p[1], Blocks.MANGROVE_LOG);
        }
        b.fill(x, -1, z, x + 4, -1, z + 4, Blocks.MANGROVE_PLANKS);
        b.walls(x, 0, z, x + 4, 2, z + 4, wall.defaultBlockState());
        b.fill(x + 1, 0, z + 1, x + 3, 2, z + 3, Blocks.AIR);
        b.fill(x + 2, 0, z + 4, x + 2, 1, z + 4, Blocks.AIR);
        b.set(x, 1, z + 2, Blocks.AIR);
        b.set(x + 4, 1, z + 2, Blocks.AIR);
        b.fill(x - 1, 3, z - 1, x + 5, 3, z + 5, B.slab(roof, false));
        b.fill(x + 1, 4, z + 1, x + 3, 4, z + 3, B.slab(roof, false));
    }

    private static void pontoon(B b, double h) {
        walkways(b, 16, Blocks.OAK_PLANKS);
        hut(b, 1, 1, Blocks.BAMBOO_PLANKS, Blocks.SPRUCE_SLAB);
        if (h < 0.6) {
            hut(b, 10, 10, Blocks.OAK_PLANKS, Blocks.DARK_OAK_SLAB);
            b.bot(12, 0, 12, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        }
        b.chest(2, 0, 2, Direction.SOUTH, "camp_supplies", true);
        b.set(3, 0, 2, Blocks.CAMPFIRE);
        Shapes.lamp(b, 5, 0, 10, Blocks.OAK_FENCE);
    }

    /** Barque à fond plat remplie de marchandises. */
    private static void boat(B b, int x, int z, Block cargo) {
        b.fill(x, -2, z, x + 5, -2, z + 2, Blocks.SPRUCE_PLANKS);
        b.fill(x, -1, z, x + 5, -1, z, B.slab(Blocks.SPRUCE_SLAB, false));
        b.fill(x, -1, z + 2, x + 5, -1, z + 2, B.slab(Blocks.SPRUCE_SLAB, false));
        b.set(x, -1, z + 1, Blocks.SPRUCE_PLANKS);
        b.set(x + 5, -1, z + 1, Blocks.SPRUCE_PLANKS);
        b.fill(x + 2, -1, z + 1, x + 4, -1, z + 1, cargo);
        b.set(x + 1, -1, z + 1, Blocks.BARREL);
    }

    private static void floatingMarket(B b) {
        walkways(b, 48, Blocks.OAK_PLANKS);
        b.fill(14, -1, 14, 33, -1, 33, Blocks.OAK_PLANKS);
        for (int x = 16; x <= 30; x += 7) {
            for (int z : new int[]{16, 28}) {
                b.fill(x, 0, z, x, 2, z, Blocks.BAMBOO_FENCE);
                b.fill(x + 3, 0, z, x + 3, 2, z, Blocks.BAMBOO_FENCE);
                b.fill(x, 3, z - 1, x + 3, 3, z + 2, CLOTH[(x + z) % CLOTH.length]);
                b.fill(x, 0, z + 1, x + 3, 0, z + 1, B.slab(Blocks.SPRUCE_SLAB, true));
                b.set(x + 1, 1, z + 1, Blocks.MELON);
                b.set(x + 2, 1, z + 1, Blocks.PUMPKIN);
                b.bot(x + 1, 0, z, Faction.TRADER, BotRole.TRADER, 2);
            }
        }
        Block[] cargo = {Blocks.MELON, Blocks.HAY_BLOCK, Blocks.PUMPKIN, Blocks.DRIED_KELP_BLOCK};
        for (int i = 0; i < 4; i++) {
            boat(b, 4 + i * 11, 8, cargo[i]);
            boat(b, 4 + i * 11, 38, cargo[3 - i]);
        }
        Shapes.lamp(b, 15, 0, 15, Blocks.BAMBOO_FENCE);
        Shapes.lamp(b, 32, 0, 32, Blocks.BAMBOO_FENCE);
        b.bot(24, 0, 22, Faction.CIVILIAN, BotRole.CIVILIAN, 14);
    }

    /** openWater : parcelle au bord est, le bateau peut sortir droit devant lui. */
    private static void smugglers(B b, double h, boolean openWater) {
        walkways(b, 16, Blocks.DARK_OAK_PLANKS);
        hut(b, 1, 1, Blocks.DARK_OAK_PLANKS, Blocks.DARK_OAK_SLAB);
        b.chest(2, 0, 2, Direction.SOUTH, "cartel_safe", false);
        b.fill(9, -1, 9, 15, -1, 15, Blocks.DARK_OAK_PLANKS);
        Shapes.crates(b, 10, 0, 10);
        Shapes.crates(b, 13, 0, 13);
        b.fill(9, 3, 9, 15, 3, 15, Shapes.leaves(Blocks.MANGROVE_LEAVES));
        b.pair(11, 0, 13, Faction.CARTEL, 8);
        if (openWater && h < 0.6) {
            b.milVehicle(14, -1, 3, MilType.RHIB, -90);                    // amarré face au large (poupe hors des passerelles)
        }
    }

    private static void treeVillage(B b, double h) {
        walkways(b, 16, Blocks.MANGROVE_PLANKS);
        int x = 3, z = 3;
        b.fill(x, -6, z, x + 1, 17, z + 1, Blocks.MANGROVE_LOG);
        Shapes.ball(b, x, 21, z, 5.2, Shapes.leaves(Blocks.MANGROVE_LEAVES));
        b.fill(x, 14, z, x + 1, 17, z + 1, Blocks.MANGROVE_LOG);
        // plateforme et cabane à 8 blocs, échelle le long du tronc
        b.fill(1, 8, 1, 9, 8, 9, Blocks.MANGROVE_PLANKS);
        b.walls(1, 9, 1, 9, 9, 9, Blocks.MANGROVE_FENCE);
        b.fill(x + 2, 0, z, x + 2, 8, z, B.facing(Blocks.LADDER, Direction.EAST));
        b.walls(5, 9, 5, 9, 11, 9, Blocks.BAMBOO_PLANKS);
        b.fill(7, 9, 5, 7, 10, 5, Blocks.AIR);
        b.fill(4, 12, 4, 10, 12, 10, B.slab(Blocks.MANGROVE_SLAB, false));
        // ponts de cordes vers les parcelles voisines
        for (int a = 10; a < 16; a++) {
            b.fill(a, 8, 3, a, 8, 4, B.slab(Blocks.MANGROVE_SLAB, true));
            b.fill(3, 8, a, 4, 8, a, B.slab(Blocks.MANGROVE_SLAB, true));
        }
        b.fill(0, 8, 3, 1, 8, 4, B.slab(Blocks.MANGROVE_SLAB, true));
        b.fill(3, 8, 0, 4, 8, 1, B.slab(Blocks.MANGROVE_SLAB, true));
        b.set(6, 11, 6, Shapes.hanging(Blocks.LANTERN));
        if (h < 0.5) {
            b.bot(7, 9, 7, Faction.CIVILIAN, BotRole.CIVILIAN, 3);
        } else {
            b.chest(8, 9, 8, Direction.NORTH, "camp_supplies", true);
        }
    }
}
