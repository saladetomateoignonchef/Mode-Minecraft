package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Métropole futuriste de la carte « Guerre froide » : tours de verre (torsadées, rondes, effilées, en lame), écrans géants,
 * monorail en boucle sur le boulevard circulaire et autoroutes surélevées (une est-ouest, une nord-sud).
 */
final class FutureCity {
    /** Boucle du monorail (chunks depuis le centre), colonne et rangée des autoroutes, fin du tablier, fin des rampes. */
    static final int MONORAIL = 6, HIGHWAY = -9, DECK_END = 12, RAMP_END = 14;

    private FutureCity() {}

    // ------------------------------------------------------------------ où passent les ouvrages
    static boolean onMonorail(int dx, int dz) {
        return Math.max(Math.abs(dx), Math.abs(dz)) == MONORAIL;
    }

    static boolean onViaduct(int dx, int dz) {
        return dz == HIGHWAY && Math.abs(dx) <= DECK_END || dx == HIGHWAY && Math.abs(dz) <= DECK_END;
    }

    static boolean onRamp(int dx, int dz) {
        return dz == HIGHWAY && Math.abs(dx) > DECK_END && Math.abs(dx) <= RAMP_END
                || dx == HIGHWAY && Math.abs(dz) > DECK_END && Math.abs(dz) <= RAMP_END;
    }

    /** Rue au pied d'une rampe : elle doit exister pour qu'on puisse monter sur l'autoroute. */
    static boolean atRampFoot(int dx, int dz) {
        return dz == HIGHWAY && Math.abs(dx) == RAMP_END + 1 || dx == HIGHWAY && Math.abs(dz) == RAMP_END + 1;
    }

    /** Parcelle remplacée par un bâtiment futuriste ? */
    static boolean build(B b, CityLayout layout, CityLayout.Plot plot, int dx, int dz) {
        double h = layout.hash(dx, dz, 31);
        switch (plot.type()) {
            case "tower" -> tower(b, plot.above() - 14, h);
            case "office", "artdeco", "glass_round", "loft" -> tower(b, Math.max(24, plot.above() - 6), h);
            case "apartment", "brownstone", "terraces" -> ecoBlock(b, h);
            case "house", "villa", "cottage" -> house(b, h);
            case "shop", "cafe", "diner", "supermarket", "cinema", "library" -> pavilion(b, plot.type(), h);
            case "plaza" -> holoPlaza(b, h);
            case "gas_station" -> chargingHub(b);
            default -> {
                return false;
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ outils « dans le sens de la rue »
    /** c = en travers de la rue, a = le long de la rue. */
    private static void set(B b, boolean ns, int c, int y, int a, BlockState s) {
        b.set(ns ? c : a, y, ns ? a : c, s);
    }

    private static void fill(B b, boolean ns, int c0, int y0, int a0, int c1, int y1, int a1, Block block) {
        fill(b, ns, c0, y0, a0, c1, y1, a1, block.defaultBlockState());
    }

    private static void fill(B b, boolean ns, int c0, int y0, int a0, int c1, int y1, int a1, BlockState s) {
        b.fill(ns ? c0 : a0, y0, ns ? a0 : c0, ns ? c1 : a1, y1, ns ? a1 : c1, s);
    }

    // ------------------------------------------------------------------ rues : néons, autoroutes, monorail
    static void roadExtras(B b, CityLayout layout, int dx, int dz, int rad) {
        boolean ns = Math.floorMod(dx + rad, 3) == 0, ew = Math.floorMod(dz + rad, 3) == 0;
        if (ns != ew) {                                                       // bordures lumineuses
            for (int a = 0; a < 16; a++) {
                for (int c : new int[]{3, 12}) {
                    set(b, ns, c, -1, a, (a % 4 == 0 ? Blocks.SEA_LANTERN : Blocks.CYAN_CONCRETE).defaultBlockState());
                }
            }
        }
        if (onViaduct(dx, dz)) {
            viaduct(b, dx, dz, ns && ew);
        }
        if (onMonorail(dx, dz) && (Math.abs(dx) == MONORAIL && ns || Math.abs(dz) == MONORAIL && ew)) {
            monorail(b, dx, dz, ns && ew);
        }
    }

    private static void viaduct(B b, int dx, int dz, boolean crossing) {
        boolean alongZ = dx == HIGHWAY && Math.abs(dz) <= DECK_END, alongX = dz == HIGHWAY && Math.abs(dx) <= DECK_END;
        for (int pass = 0; pass < 2; pass++) {
            boolean ns = pass == 0;
            if (ns ? !alongZ : !alongX) {
                continue;
            }
            fill(b, ns, 3, 9, 0, 12, 9, 15, Blocks.GRAY_CONCRETE);
            for (int a = 0; a < 16; a += 4) {
                fill(b, ns, 7, 9, a, 8, 9, a + 1, Blocks.YELLOW_CONCRETE);
            }
            for (int c : new int[]{3, 12}) {
                fill(b, ns, c, 10, 0, c, 10, 15, Blocks.ANDESITE_WALL);
            }
            if (!crossing) {                                                   // pile au milieu de la chaussée
                fill(b, ns, 7, 0, 7, 8, 8, 8, Blocks.LIGHT_GRAY_CONCRETE);
                fill(b, ns, 5, 8, 7, 10, 8, 8, Blocks.LIGHT_GRAY_CONCRETE);
                fill(b, ns, 3, 11, 8, 3, 13, 8, Blocks.IRON_BARS);
                set(b, ns, 3, 14, 8, Blocks.SEA_LANTERN.defaultBlockState());
                set(b, ns, 7, 8, 1, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        if (alongZ && alongX) {                                                // échangeur : pas de murets au milieu
            b.fill(3, 10, 0, 12, 10, 15, Blocks.AIR.defaultBlockState());
            b.fill(0, 10, 3, 15, 10, 12, Blocks.AIR.defaultBlockState());
        }
    }

    /** Rampe d'accès d'une autoroute : de 10 blocs de haut jusqu'au sol, par demi-marches carrossables. */
    static void ramp(B b, int dx, int dz) {
        boolean ns = dx == HIGHWAY;                                            // rampe d'axe nord-sud
        int along = ns ? dz : dx;
        b.ground(0, 0, 15, 15, Blocks.BLACK_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 16);
        fill(b, ns, 0, -1, 0, 2, -1, 15, Blocks.SMOOTH_STONE);
        fill(b, ns, 13, -1, 0, 15, -1, 15, Blocks.SMOOTH_STONE);
        for (int a = 0; a < 16; a++) {
            int t = (Math.abs(along) - DECK_END - 1) * 16 + (along > 0 ? a : 15 - a);
            double h = 10.0 * (1 - (t + 1) / 32.0);
            int full = (int) h;
            if (full > 0) {
                fill(b, ns, 3, 0, a, 12, full - 1, a, Blocks.GRAY_CONCRETE);
            }
            if (h - full >= 0.5) {
                fill(b, ns, 3, full, a, 12, full, a, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
            for (int c : new int[]{3, 12}) {
                set(b, ns, c, Math.max(0, (int) Math.ceil(h)), a, Blocks.ANDESITE_WALL.defaultBlockState());
            }
        }
    }

    private static void monorail(B b, int dx, int dz, boolean crossing) {
        boolean corner = Math.abs(dx) == MONORAIL && Math.abs(dz) == MONORAIL;
        if (corner) {                                                          // virage arrondi (rayon 8), sur son pilier
            int ax = dx > 0 ? 0 : 16, az = dz > 0 ? 0 : 16;
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    double d = Math.hypot(x + 0.5 - ax, z + 0.5 - az);
                    if (d >= 7 && d <= 9) {
                        b.set(x, 13, z, Blocks.WHITE_CONCRETE);
                    }
                }
            }
            int px = dx > 0 ? 5 : 10, pz = dz > 0 ? 5 : 10;
            b.fill(px, 0, pz, px, 12, pz, Blocks.QUARTZ_PILLAR.defaultBlockState());
            b.set(px, 12, pz, Blocks.SEA_LANTERN);
            return;
        }
        boolean ns = Math.abs(dx) == MONORAIL;
        fill(b, ns, 7, 13, 0, 8, 13, 15, Blocks.WHITE_CONCRETE);
        for (int a = 2; a < 16; a += 6) {
            set(b, ns, 7, 12, a, Blocks.SEA_LANTERN.defaultBlockState());
        }
        if (!crossing) {
            fill(b, ns, 7, 0, 4, 8, 12, 4, Blocks.QUARTZ_PILLAR);
        }
        int along = ns ? dz : dx;
        if (Math.abs(along) <= 1) {
            monorailStation(b, ns, along);
        }
    }

    /** Station de 46 blocs au milieu de chaque côté : quai à hauteur de la poutre, verrière, échelles depuis le trottoir. */
    private static void monorailStation(B b, boolean ns, int along) {
        int a0 = along < 0 ? 1 : 0, a1 = along > 0 ? 14 : 15;
        fill(b, ns, 2, 13, a0, 5, 13, a1, Blocks.SMOOTH_QUARTZ);
        fill(b, ns, 5, 13, a0, 5, 13, a1, Blocks.YELLOW_CONCRETE);             // bord du quai
        fill(b, ns, 2, 14, a0, 2, 14, a1, Blocks.IRON_BARS);
        fill(b, ns, 2, 18, a0, 6, 18, a1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        for (int a = 3; a <= 12; a += 9) {
            fill(b, ns, 2, 14, a, 2, 17, a, Blocks.IRON_BARS);
            set(b, ns, 3, 17, a, Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true));
        }
        if (along == 0) {
            return;                                                            // au-dessus du carrefour : pas d'échelle
        }
        int end = along < 0 ? a0 : a1;
        fill(b, ns, 2, 14, end, 5, 14, end, Blocks.IRON_BARS);
        fill(b, ns, 2, 15, end, 2, 17, end, Blocks.IRON_BARS);
        // échelle
        fill(b, ns, 1, 0, 8, 1, 13, 8, Blocks.SMOOTH_QUARTZ);
        BlockState ladder = B.facing(Blocks.LADDER, ns ? Direction.EAST : Direction.SOUTH);
        fill(b, ns, 2, 0, 8, 2, 13, 8, ladder);
        fill(b, ns, 2, 14, 8, 2, 15, 8, Blocks.AIR);
        if (b.chance(0.5f)) {
            b.bot(ns ? 3 : 5, 14, ns ? 5 : 3, Faction.CIVILIAN, BotRole.CIVILIAN, 3);
        }
    }

    // ------------------------------------------------------------------ tours de verre
    private static final Block[][] GLASS = {
            {Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.SMOOTH_QUARTZ}, {Blocks.CYAN_STAINED_GLASS, Blocks.WHITE_CONCRETE},
            {Blocks.GRAY_STAINED_GLASS, Blocks.IRON_BLOCK}, {Blocks.BLUE_STAINED_GLASS, Blocks.LIGHT_GRAY_CONCRETE},
            {Blocks.WHITE_STAINED_GLASS, Blocks.PRISMARINE_BRICKS}};

    /** La case (x, z) fait-elle partie de l'étage f ? */
    private static boolean in(int kind, int x, int z, int f, int floors) {
        double px = x - 7.5, pz = z - 7.5;
        return switch (kind) {
            case 0 -> {                                                        // torsadée
                double t = Math.toRadians(f * 6.0), rx = px * Math.cos(t) + pz * Math.sin(t), rz = -px * Math.sin(t) + pz * Math.cos(t);
                yield Math.abs(rx) <= 5.2 && Math.abs(rz) <= 5.2;
            }
            case 1 -> Math.hypot(px, pz) <= 6.6;                               // ronde
            case 2 -> {                                                        // effilée, à pans coupés
                double r = 7.0 - 3.5 * f / floors;
                yield Math.max(Math.abs(px), Math.abs(pz)) <= r && Math.abs(px) + Math.abs(pz) <= r * 1.45;
            }
            default -> Math.abs(px) <= 6.5 && Math.abs(pz) <= 3.5 && f <= floors - 1 - (x - 1) / 2;   // lame au toit penché
        };
    }

    /** Plus grand rectangle habitable {x0, x1, z0, z1} d'un étage (sans toucher la façade), ou null s'il est trop petit. */
    private static int[] room(int kind, int f, int floors) {
        boolean[][] free = new boolean[16][16];
        for (int x = 1; x <= 14; x++) {
            for (int z = 1; z <= 14; z++) {
                free[x][z] = in(kind, x, z, f, floors) && in(kind, x - 1, z, f, floors) && in(kind, x + 1, z, f, floors)
                        && in(kind, x, z - 1, f, floors) && in(kind, x, z + 1, f, floors);
            }
        }
        int[] best = null;
        int score = 0;
        for (int x0 = 1; x0 <= 14; x0++) {
            boolean[] row = new boolean[16];
            java.util.Arrays.fill(row, true);
            for (int x1 = x0; x1 <= 14; x1++) {
                int run = 0;
                for (int z = 1; z <= 14; z++) {
                    row[z] &= free[x1][z];
                    run = row[z] ? run + 1 : 0;
                    int w = x1 - x0 + 1;
                    if (w >= 5 && run >= 5 && Math.min(w, 10) * Math.min(run, 10) > score) {
                        score = Math.min(w, 10) * Math.min(run, 10);
                        best = new int[]{x0, x1, z - run + 1, z};
                    }
                }
            }
        }
        return best;
    }

    static void tower(B b, int height, double h) {
        int kind = (int) (h * 4) & 3;
        Block[] st = GLASS[(int) (h * 1000) % GLASS.length];
        int floors = Math.max(6, height / 4);
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.STONE.defaultBlockState(), floors * 4 + 8);
        int top = 0;
        for (int f = 0; f < floors; f++) {
            int y = f * 4;
            boolean any = false;
            for (int x = 1; x <= 14; x++) {
                for (int z = 1; z <= 14; z++) {
                    if (!in(kind, x, z, f, floors)) {
                        continue;
                    }
                    any = true;
                    boolean edge = !in(kind, x - 1, z, f, floors) || !in(kind, x + 1, z, f, floors)
                            || !in(kind, x, z - 1, f, floors) || !in(kind, x, z + 1, f, floors);
                    b.set(x, y, z, edge && f % 4 == 3 ? Blocks.SEA_LANTERN : st[1]);
                    for (int dy = 1; dy <= 3; dy++) {
                        b.set(x, y + dy, z, edge ? st[0].defaultBlockState() : Blocks.AIR.defaultBlockState());
                    }
                    b.set(x, y + 4, z, st[1]);
                }
            }
            if (!any) {
                break;
            }
            top = y + 4;
            b.set(5, y + 3, 7, Blocks.SEA_LANTERN);
            b.set(10, y + 3, 7, Blocks.SEA_LANTERN);
            if (f > 0 && f % 3 == 1 && in(kind, 5, 6, f, floors)) {            // bureaux
                Deco.desk(b, 5, y + 1, 6, Direction.SOUTH);
                Deco.desk(b, 10, y + 1, 6, Direction.SOUTH);
            }
            if (f % 7 == 4 && in(kind, 4, 8, f, floors)) {
                b.chest(4, y + 1, 8, Direction.EAST, "city_office", true);
            }
            if (f > 0 && f % 3 != 1) {
                int[] room = room(kind, f, floors);                              // l'emprise change d'un étage à l'autre
                if (room != null) {
                    HomeInteriors.apartment(b, room[0], room[1], y + 1, room[2], room[3], f >= floors - 2);
                }
            }
        }
        // cage d'échelle au centre
        b.fill(8, 1, 9, 8, top, 9, Blocks.WHITE_CONCRETE);
        b.fill(8, 1, 8, 8, top, 8, B.facing(Blocks.LADDER, Direction.NORTH));
        // portes d'entrée nord et sud
        for (int x = 7; x <= 8; x++) {
            for (int z = 1; z <= 7; z++) {
                if (in(kind, x, z, 0, floors)) {
                    b.fill(x, 1, z, x, 3, z, Blocks.AIR.defaultBlockState());
                    break;
                }
            }
            for (int z = 14; z >= 10; z--) {
                if (in(kind, x, z, 0, floors)) {
                    b.fill(x, 1, z, x, 3, z, Blocks.AIR.defaultBlockState());
                    break;
                }
            }
        }
        // flèche et balise
        if (kind != 3) {
            int spire = 6 + (int) (h * 100) % 9;
            b.fill(7, top + 1, 7, 7, top + spire, 7, Blocks.IRON_BARS);
            b.set(7, top + spire + 1, 7, Blocks.SEA_LANTERN);
            Deco.airConditioner(b, 9, top + 1, 6);
        }
        if (h * 7 % 1 < 0.6) {                                                 // écran géant en façade
            int sy = 9 + (int) (h * 30) % 8;
            screen(b, sy, 0, Direction.NORTH);
            for (int x = 6; x <= 9; x++) {
                for (int dy = 0; dy <= 1; dy++) {
                    if (b.get(x, sy - dy, 1).isAir()) {
                        b.set(x, sy - dy, 1, Blocks.BLACK_CONCRETE);
                    }
                }
            }
        }
        if (b.chance(0.35f)) {
            b.bot(5, 1, 7, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        }
    }

    /** Écran géant de 4 x 2 (parties 0 à 7) : haut à la hauteur y, dans le plan z, tourné vers `facing` (nord ou sud). */
    private static void screen(B b, int y, int z, Direction facing) {
        for (int part = 0; part < 8; part++) {
            int x = facing == Direction.NORTH ? 9 - part % 4 : 6 + part % 4;
            b.set(x, y - part / 4, z, ModBlocks.GIANT_SCREEN.get().defaultBlockState()
                    .setValue(fr.modeminecraft.block.city.GiantScreenBlock.FACING, facing)
                    .setValue(fr.modeminecraft.block.city.GiantScreenBlock.PART, part));
        }
    }

    // ------------------------------------------------------------------ habitations et commerces
    /** Immeuble blanc à terrasses végétales décalées. */
    private static void ecoBlock(B b, double h) {
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 30);
        Block glass = h < 0.5 ? Blocks.LIGHT_BLUE_STAINED_GLASS : Blocks.LIME_STAINED_GLASS;
        BlockState leaves = Blocks.AZALEA_LEAVES.defaultBlockState().setValue(BlockStateProperties.PERSISTENT, true);
        for (int f = 0; f < 5; f++) {
            int y = f * 4, x0 = 2 + (f % 2) * 2, x1 = 13 - ((f + 1) % 2) * 2;
            b.fill(1, y, 2, 14, y, 13, Blocks.SMOOTH_QUARTZ);
            b.walls(x0, y + 1, 3, x1, y + 3, 12, Blocks.WHITE_CONCRETE);
            b.fill(x0 + 1, y + 1, 3, x1 - 1, y + 2, 3, glass);
            b.fill(x0 + 1, y + 1, 12, x1 - 1, y + 2, 12, glass);
            if (x0 > 2) {                                                      // terrasse à l'ouest
                b.fill(1, y + 1, 2, 1, y + 1, 13, leaves);
            } else {
                b.fill(14, y + 1, 2, 14, y + 1, 13, leaves);
            }
            b.set(x0 + 2, y + 3, 7, Blocks.SEA_LANTERN);
        }
        b.fill(1, 20, 2, 14, 20, 13, Blocks.SMOOTH_QUARTZ);
        b.fill(3, 21, 4, 12, 21, 11, leaves);
        b.fill(7, 1, 12, 8, 3, 12, Blocks.AIR.defaultBlockState());
        b.fill(8, 1, 10, 8, 20, 10, Blocks.WHITE_CONCRETE);
        b.fill(8, 1, 9, 8, 20, 9, B.facing(Blocks.LADDER, Direction.NORTH));
        for (int f = 1; f < 5; f++) {                                          // un logement par étage, après l'échelle
            int y = f * 4, x0 = 2 + (f % 2) * 2, x1 = 13 - ((f + 1) % 2) * 2;
            HomeInteriors.apartment(b, x0 + 1, x1 - 1, y + 1, 4, 11, f == 4);
            if (b.get(x1 - 1, y + 1, 7).isAir()) {
                b.chest(x1 - 1, y + 1, 7, Direction.WEST, "city_house", false);
            }
        }
        if (b.chance(0.3f)) {
            b.bot(6, 1, 7, Faction.CIVILIAN, BotRole.CIVILIAN, 8);
        }
    }

    /** Villa moderne : deux niveaux blancs, grandes baies, toit solaire, bassin. */
    private static void house(B b, double h) {
        b.ground(0, 0, 15, 15, Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 14);
        Block wall = h < 0.33 ? Blocks.WHITE_CONCRETE : h < 0.66 ? Blocks.SMOOTH_QUARTZ : Blocks.LIGHT_GRAY_CONCRETE;
        for (int f = 0; f < 2; f++) {
            int y = f * 4;
            b.fill(2, y, 2, 13, y, 10, Blocks.DARK_OAK_PLANKS);
            b.walls(2, y + 1, 2, 13, y + 3, 10, wall);
            b.fill(4, y + 1, 10, 11, y + 3, 10, Blocks.GRAY_STAINED_GLASS);
            b.fill(2, y + 2, 4, 2, y + 2, 8, Blocks.GRAY_STAINED_GLASS);
            b.set(7, y + 3, 6, Blocks.SEA_LANTERN);
        }
        b.fill(1, 8, 1, 14, 8, 11, wall);
        for (int x = 4; x <= 10; x += 2) {
            b.fill(x, 9, 3, x, 9, 8, Blocks.DAYLIGHT_DETECTOR);
        }
        b.fill(6, 1, 10, 7, 2, 10, Blocks.AIR.defaultBlockState());
        b.fill(12, 1, 3, 12, 4, 3, B.facing(Blocks.LADDER, Direction.WEST));
        Deco.kitchen(b, 3, 1, 3);
        Deco.bed(b, 4, 5, 3, Direction.SOUTH, Blocks.WHITE_BED);
        b.chest(6, 5, 3, Direction.SOUTH, "city_house", false);
        HomeInteriors.living(b, 6, 1, 3, true);
        HomeInteriors.bedroom(b, 4, 11, 5, 9, true);
        HomeInteriors.kitchen(b, 12, 5, 3);
        b.fill(3, -1, 12, 12, -1, 14, Blocks.SMOOTH_QUARTZ);
        b.fill(4, -1, 13, 9, -1, 13, Blocks.WATER);
        CityGen.tree(b, 13, 13, 4);
        if (b.chance(0.25f)) {
            b.bot(6, 1, 6, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        }
    }

    /** Commerce de plain-pied tout en verre, écran géant sur le toit. */
    private static void pavilion(B b, String type, double h) {
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 20);
        Block accent = type.equals("cinema") ? Blocks.MAGENTA_CONCRETE : type.equals("cafe") || type.equals("diner") ? Blocks.ORANGE_CONCRETE : Blocks.CYAN_CONCRETE;
        b.fill(1, -1, 1, 14, -1, 14, Blocks.POLISHED_DIORITE);
        b.walls(1, 0, 1, 14, 4, 12, Blocks.SMOOTH_QUARTZ);
        b.fill(2, 0, 12, 13, 3, 12, Blocks.LIGHT_BLUE_STAINED_GLASS);
        b.fill(7, 0, 12, 8, 2, 12, Blocks.AIR.defaultBlockState());
        b.fill(1, 5, 1, 14, 5, 13, Blocks.SMOOTH_QUARTZ);
        b.walls(1, 5, 1, 14, 5, 13, accent);
        for (int x = 4; x <= 11; x += 7) {
            b.set(x, 4, 6, Blocks.SEA_LANTERN);
        }
        b.fill(3, 0, 3, 10, 0, 3, B.slab(Blocks.QUARTZ_SLAB, true));
        CityGen.cashRegister(b, 4, 1, 3, Direction.SOUTH);
        CityGen.shopkeeper(b, 5, 0, 2);
        for (int x = 3; x <= 12; x += 3) {
            b.fill(x, 0, 6, x, 1, 8, Blocks.WHITE_CONCRETE);
            b.set(x, 2, 7, Blocks.POTTED_BAMBOO);
        }
        b.chest(13, 0, 2, Direction.WEST, "city_shop", false);
        b.set(3, 3, 13, B.facing(ModBlocks.NEON_SIGN_CYAN.get(), Direction.SOUTH));
        b.set(12, 3, 13, B.facing(ModBlocks.NEON_SIGN.get(), Direction.SOUTH));
        // écran géant sur le toit
        b.fill(5, 6, 8, 5, 7, 8, Blocks.IRON_BARS);
        b.fill(10, 6, 8, 10, 7, 8, Blocks.IRON_BARS);
        b.fill(6, 8, 8, 9, 9, 8, Blocks.BLACK_CONCRETE);
        screen(b, 9, 9, Direction.SOUTH);
        Deco.airConditioner(b, 3, 6, 3);
    }

    /** Place piétonne : dalles lumineuses, fontaine, colonnes d'écrans, arbres en bacs. */
    private static void holoPlaza(B b, double h) {
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_QUARTZ.defaultBlockState(), Blocks.STONE.defaultBlockState(), 20);
        for (int i = 1; i < 16; i += 3) {
            b.fill(i, -1, 0, i, -1, 15, Blocks.LIGHT_GRAY_CONCRETE);
        }
        for (int[] c : new int[][]{{3, 3}, {12, 3}, {3, 12}, {12, 12}}) {
            b.set(c[0], -1, c[1], Blocks.SEA_LANTERN);
        }
        b.walls(5, 0, 5, 10, 0, 10, Blocks.QUARTZ_BLOCK);
        b.fill(6, -1, 6, 9, -1, 9, Blocks.WATER);
        b.fill(6, -2, 6, 9, -2, 9, Blocks.PRISMARINE_BRICKS);
        b.set(7, -1, 7, ModBlocks.FOUNTAIN_SPOUT.get());
        for (int[] c : new int[][]{{2, 2}, {13, 13}}) {
            b.walls(c[0] - 1, 0, c[1] - 1, c[0] + 1, 0, c[1] + 1, Blocks.QUARTZ_BLOCK);
            CityGen.tree(b, c[0], c[1], 4);
        }
        // colonne d'affichage : écran sur les deux faces
        b.fill(6, 0, 1, 6, 3, 1, Blocks.IRON_BLOCK);
        b.fill(9, 0, 1, 9, 3, 1, Blocks.IRON_BLOCK);
        b.fill(6, 4, 1, 9, 5, 1, Blocks.BLACK_CONCRETE);
        screen(b, 5, 2, Direction.SOUTH);
        screen(b, 5, 0, Direction.NORTH);
        Deco.bench(b, 4, 0, 8, Direction.EAST);
        Deco.bench(b, 11, 0, 7, Direction.WEST);
        b.bot(4, 0, 11, Faction.CIVILIAN, BotRole.CIVILIAN, 10);
        if (h < 0.5) {
            b.pair(11, 0, 10, Faction.POLICE, 20);
        }
    }

    /** Station de recharge : ombrière solaire inclinée, six places marquées d'un éclair, bornes standard et rapides. */
    private static void chargingHub(B b) {
        b.ground(0, 0, 15, 15, Blocks.GRAY_CONCRETE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 14);
        // marquages : lignes vertes, carré bleu et éclair peint au milieu de chaque place
        for (int z0 : new int[]{2, 9}) {
            for (int x : new int[]{1, 5, 9, 13}) {
                b.fill(x, -1, z0, x, -1, z0 + 4, Blocks.LIME_CONCRETE);
            }
            for (int x : new int[]{2, 6, 10}) {
                b.fill(x, -1, z0 + 1, x + 2, -1, z0 + 3, Blocks.BLUE_CONCRETE);
                b.set(x + 1, -1, z0 + 2, fr.modeminecraft.registry.ModBlocks.EV_MARKING.get().defaultBlockState());
            }
        }
        // poteaux d'acier fins et toit incliné couvert de panneaux solaires, éclairé par dessous
        for (int x : new int[]{1, 13}) {
            for (int z : new int[]{1, 7, 14}) {
                b.fill(x, 0, z, x, 2 + z / 6, z, Blocks.IRON_BARS);
            }
        }
        for (int z = 0; z <= 15; z++) {
            int y = 3 + z / 6;
            b.fill(1, y, z, 13, y, z, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, true));
            b.fill(1, y + 1, z, 13, y + 1, z, Blocks.DAYLIGHT_DETECTOR);
            if (z % 4 == 2) {
                for (int x = 3; x <= 11; x += 4) {
                    b.fill(x, y, z, x, y, z, Blocks.SEA_LANTERN);
                }
            }
        }
        // bornes en tête de place : standard au nord, rapides au sud (une standard)
        for (int x : new int[]{3, 7, 11}) {
            Deco.charger(b, x, 0, 1, Direction.SOUTH, false);
            Deco.charger(b, x, 0, 14, Direction.NORTH, x != 3);
        }
        // voitures en charge, nez vers l'allée
        charging(b, 3, 4, VehicleEntity.Type.EV_SEDAN, 0, 1);
        charging(b, 11, 11, VehicleEntity.Type.EV_CITY, 180, 14);
        net.minecraft.core.BlockPos fast = b.pos(7, 0, 14);
        fr.modeminecraft.supercar.CarModel model = fr.modeminecraft.supercar.CarModel.of(b.nextInt(3));
        b.supercar(7, 0, 11, 0.5, 0, 0.4, model, 180, car -> {
            car.plugInto(fast);
            car.setEnergy(24);
        });
        Deco.vendingMachine(b, 15, 0, 7, Direction.WEST);
        ScenarioBuildings.sign(b, 14, 1, 7, Direction.EAST, "", "⚡ RECHARGE", "standard / rapide", "");
    }

    private static void charging(B b, int x, int z, VehicleEntity.Type type, float yaw, int chargerZ) {
        BlockPos charger = b.pos(x, 0, chargerZ);
        b.vehicle(x, 0, z, type, yaw, v -> {
            if (v instanceof fr.modeminecraft.entity.ElectricCarEntity car) {
                car.plug(charger);
            }
        });
    }
}
