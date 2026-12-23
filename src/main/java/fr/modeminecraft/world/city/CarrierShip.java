package fr.modeminecraft.world.city;

import fr.modeminecraft.block.naval.CarrierLiftPanelBlock;
import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Porte-avions au mouillage, entièrement visitable (152 x 37 blocs, pont d'envol à +13). u : poupe (0) vers l'étrave (151),
 * v : bâbord (-1) vers tribord (35), axe v = 17, y = 0 au niveau de la mer.
 * De bas en haut : quille, pont inférieur (machines, chambrées, réfectoire, centre d'opérations, infirmerie, briefing),
 * hangar (trois ascenseurs), pont d'envol (catapultes ou tremplin, brins d'arrêt), îlot à tribord.
 */
final class CarrierShip {
    private static final int L = 152, C = 17, DECK = 13, HANGAR = 4;
    /** Deux ascenseurs à l'échelle des chasseurs 1:1 (F-22 : 20 x 14). */
    private static final int[] LIFTS = {30, 52};
    private static final int LIFT_LEN = 20;
    private static final String[] DIGITS = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111"};

    private final NavalPiece.R r;
    private final boolean soviet;
    private final Faction f;
    private final Block hull, hull2, deckA, deckB, stripe;

    private CarrierShip(NavalPiece.R r, boolean soviet) {
        this.r = r;
        this.soviet = soviet;
        this.f = soviet ? Faction.SOVIET : Faction.GARRISON;
        hull = soviet ? Blocks.CYAN_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE;
        hull2 = soviet ? Blocks.GRAY_TERRACOTTA : Blocks.POLISHED_ANDESITE;
        deckA = soviet ? Blocks.BROWN_TERRACOTTA : Blocks.GRAY_CONCRETE;
        deckB = soviet ? Blocks.GRAY_TERRACOTTA : Blocks.DEEPSLATE_TILES;
        stripe = Blocks.WHITE_CONCRETE;
    }

    static void build(NavalPiece.R r, boolean soviet) {
        CarrierShip s = new CarrierShip(r, soviet);
        s.shell();
        s.lowerDeck();
        s.hangar();
        s.markings();
        s.edges();
        s.island();
        s.lifts();                                                          // après le marquage du pont
        s.forces();
        InteriorLights.apply(r.b, r.b.sea - 1, r.b.sea + 36);
    }

    // ------------------------------------------------------------------ outils
    private static int hash(int a, int b, int c) {
        int h = a * 73428767 ^ b * 912931 ^ c * 19349663;
        h ^= h >>> 13;
        h *= 1274126177;
        return Math.floorMod(h ^ (h >>> 16), 100);
    }

    private void set(int u, int y, int v, Block b) {
        r.set(u, y, v, b.defaultBlockState());
    }

    private void set(int u, int y, int v, BlockState s) {
        r.set(u, y, v, s);
    }

    private void fill(int u0, int y0, int v0, int u1, int y1, int v1, Block b) {
        r.fill(u0, y0, v0, u1, y1, v1, b.defaultBlockState());
    }

    private void prop(String id, int u, int y, int v, Direction facing) {
        set(u, y, v, B.facing(ModBlocks.realism(id), facing));
    }

    private boolean column(int u) {
        return r.b.clip.minX() <= r.b.pos(u, 0, 0).getX() && r.b.pos(u, 0, 0).getX() <= r.b.clip.maxX();
    }

    /** Demi-largeur du pont d'envol. */
    private int deckHalf(int u) {
        if (u < 6) {
            return 15 + u / 3;
        }
        if (u > 116) {
            double t = (u - 116) / 35.0;
            return (int) Math.round(17 - t * t * (soviet ? 10 : 7));
        }
        return 17;
    }

    /** Demi-largeur de la coque à la hauteur y : étroite à la flottaison, évasée sous le pont. */
    private int hullHalf(int u, int y) {
        int base = y <= -6 ? 7 : y <= -2 ? 9 : y <= 0 ? 10 : y <= 3 ? 13 : 14;
        if (u > 112) {
            double t = Math.max(0.04, (L - 1 - u) / 39.0);
            base = (int) Math.round(base * Math.min(1, Math.sqrt(t)));
        }
        return Math.max(1, Math.min(base, deckHalf(u)));
    }

    private int deckTop(int u) {
        return soviet && u >= L - 30 ? DECK + (u - (L - 30)) / 4 : DECK;
    }

    private Block deckMix(int u, int v) {
        return hash(u, 3, v) < 82 ? deckA : deckB;
    }

    // ------------------------------------------------------------------ coque
    private void shell() {
        for (int u = 0; u < L; u++) {
            if (!column(u)) {
                continue;
            }
            for (int y = -9; y < DECK; y++) {
                int h = hullHalf(u, y);
                Block skin = y <= -2 ? Blocks.RED_TERRACOTTA : y <= 0 ? (y == 0 ? Blocks.BLACK_CONCRETE : Blocks.RED_CONCRETE)
                        : hash(u, y, 1) < 88 ? hull : hull2;
                if (y == -9) {
                    fill(u, y, C - h, u, y, C + h, Blocks.RED_TERRACOTTA);
                    continue;
                }
                fill(u, y, C - h + 1, u, y, C + h - 1, Blocks.AIR);
                set(u, y, C - h, skin);
                set(u, y, C + h, skin);
                int below = hullHalf(u, y - 1);
                if (below < h - 1) {                                                  // redan de l'évasement
                    fill(u, y, C - h, u, y, C - below, skin);
                    fill(u, y, C + below, u, y, C + h, skin);
                }
                if (u == 0 || u == L - 1) {
                    fill(u, y, C - h, u, y, C + h, skin);
                }
            }
            // encorbellement sous le pont d'envol
            int d = deckHalf(u), h = hullHalf(u, DECK - 1);
            if (d > h) {
                fill(u, DECK - 1, C - d, u, DECK - 1, C - h - 1, hull);
                fill(u, DECK - 1, C + h + 1, u, DECK - 1, C + d, hull);
                fill(u, DECK - 2, C - h - (d - h) / 2, u, DECK - 2, C - h - 1, hull2);
                fill(u, DECK - 2, C + h + 1, u, DECK - 2, C + h + (d - h) / 2, hull2);
            }
            int top = deckTop(u);
            for (int y = DECK; y < top; y++) {                                        // tremplin plein
                fill(u, y, C - d, u, y, C + d, hull);
            }
            for (int v = -d; v <= d; v++) {
                set(u, top, C + v, deckMix(u, C + v));
                if (soviet && u >= L - 30 && (u - (L - 30)) % 4 >= 2) {
                    set(u, top + 1, C + v, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
        }
    }

    // ------------------------------------------------------------------ marquages, catapultes, brins
    private int runway(int u) {
        return C + 2 - (int) Math.round((u - 4) * 0.165);
    }

    private void mark(int u, int v, Block b) {
        if (u >= 0 && u < L && Math.abs(v - C) <= deckHalf(u)) {
            set(u, deckTop(u), v, b);
        }
    }

    private void digits(int u, int v, String text) {
        for (int i = 0; i < text.length(); i++) {
            String bits = DIGITS[text.charAt(i) - '0'];
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 3; col++) {
                    if (bits.charAt(row * 3 + col) == '1') {
                        // lu depuis la poupe : le haut du chiffre vers l'étrave
                        mark(u + 4 - row, v + i * 4 + col, stripe);
                    }
                }
            }
        }
    }

    private String number() {
        return soviet ? "063" : (Math.floorMod(r.b.pos(0, 0, 0).getX() >> 6, 2) == 0 ? "69" : "74");
    }

    private void markings() {
        for (int u = 4; u < 112; u++) {                                              // piste oblique
            int v = runway(u);
            if (u % 5 < 3) {
                mark(u, v, stripe);
            }
            mark(u, v - 6, Blocks.RED_CONCRETE);
            mark(u, v + 6, Blocks.YELLOW_CONCRETE);
        }
        digits(132, C - (soviet ? 5 : 3), number());
        // brins d'arrêt
        for (int u : new int[]{9, 15, 21, 26}) {
            for (int v = runway(u) - 6; v <= runway(u) + 6; v++) {
                if (column(u)) {
                    set(u, DECK + 1, v, ModBlocks.ARRESTING_WIRE.get());
                }
            }
        }
        // catapultes (US) ou positions de départ du tremplin (URSS), déflecteurs de souffle derrière
        for (int v : new int[]{C - 4, C + 4}) {
            int u0 = soviet ? 77 : 112;
            for (int u = u0; u < u0 + (soviet ? 22 : 30); u++) {
                set(u, DECK + 1, v, ModBlocks.CATAPULT_RAIL.get());
                mark(u, v - 1, Blocks.YELLOW_CONCRETE);
                mark(u, v + 1, Blocks.YELLOW_CONCRETE);
            }
            for (int dv = -2; dv <= 2; dv++) {
                set(u0 - 3, DECK + 1, v + dv, Blocks.WAXED_COPPER_TRAPDOOR.defaultBlockState());
            }
        }
        for (int u = 66; u < 92; u++) {                                              // catapultes latérales sur l'oblique
            if (!soviet) {
                set(u, DECK + 1, runway(u) - 3, ModBlocks.CATAPULT_RAIL.get());
            }
        }
        // zones de stationnement et feux encastrés
        for (int u = 10; u <= 34; u++) {
            mark(u, C + 7, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : deckA);
        }
        for (int u = 4; u < L - 2; u += 6) {
            mark(u, C - deckHalf(u) + 1, Blocks.SEA_LANTERN);
            mark(u, C + deckHalf(u) - 1, u < 40 ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN);
        }
    }

    // ------------------------------------------------------------------ galeries, sponsons, défenses
    private void edges() {
        for (int u = 2; u < L - 12; u++) {                                            // coursives et garde-corps
            int d = deckHalf(u);
            for (int side : new int[]{-1, 1}) {
                set(u, DECK - 2, C + side * (d + 1), u % 7 == 0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE);
                set(u, DECK - 1, C + side * (d + 2), Blocks.IRON_BARS.defaultBlockState()
                        .setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true));
                set(u, DECK - 2, C + side * (d + 2), Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState()
                        .setValue(BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
                if (u % 14 == 6 && u < 110) {                                         // radeaux en capsule
                    set(u, DECK - 1, C + side * (d + 1), Blocks.WHITE_CONCRETE);
                    set(u + 1, DECK - 1, C + side * (d + 1), Blocks.WHITE_CONCRETE);
                }
            }
        }
        // sponsons de défense rapprochée
        for (int[] s : new int[][]{{10, -1}, {10, 1}, {112, -1}, {112, 1}}) {
            int u = s[0], side = s[1], d = deckHalf(u);
            fill(u - 2, DECK - 3, Math.min(C + side * (d + 1), C + side * (d + 4)), u + 2, DECK - 3,
                    Math.max(C + side * (d + 1), C + side * (d + 4)), hull2);
            r.turret(u, DECK - 2, C + side * (d + 3), MountedGunEntity.Kind.FLAK, r.yaw(0, side), f);
            set(u - 2, DECK - 2, C + side * (d + 4), Blocks.WHITE_CONCRETE);
            set(u - 2, DECK - 1, C + side * (d + 4), Blocks.WHITE_CONCRETE);
            set(u + 2, DECK - 2, C + side * (d + 4), Blocks.LIGHTNING_ROD);
        }
        // miroir d'appontage à bâbord
        int mv = C - deckHalf(24) - 3;
        set(24, DECK - 1, mv, Blocks.BLACK_CONCRETE);
        set(24, DECK, mv, Blocks.VERDANT_FROGLIGHT);
        set(24, DECK + 1, mv, Blocks.OCHRE_FROGLIGHT);
        set(24, DECK + 2, mv, Blocks.VERDANT_FROGLIGHT);
        set(23, DECK, mv, Blocks.VERDANT_FROGLIGHT);
        set(25, DECK, mv, Blocks.VERDANT_FROGLIGHT);
        // balcon de poupe, amarres et pavillon
        fill(-3, HANGAR, C - 10, -1, HANGAR, C + 10, hull2);
        fill(-3, HANGAR + 1, C - 10, -3, HANGAR + 1, C + 10, Blocks.IRON_BARS);
        fill(0, HANGAR + 1, C - 1, 0, HANGAR + 3, C + 1, Blocks.AIR);
        fill(-3, HANGAR + 2, C, -3, HANGAR + 6, C, Blocks.IRON_BARS);
        fill(-6, HANGAR + 5, C, -4, HANGAR + 6, C, soviet ? Blocks.RED_WOOL : Blocks.BLUE_WOOL);
        if (!soviet) {
            fill(-6, HANGAR + 5, C, -5, HANGAR + 5, C, Blocks.WHITE_WOOL);
        }
        for (int side : new int[]{-1, 1}) {                                           // chaînes d'ancre à l'étrave
            fill(134, -12, C + side * (hullHalf(134, 1) + 1), 134, 8, C + side * (hullHalf(134, 1) + 1), Blocks.CHAIN);
        }
    }

    // ------------------------------------------------------------------ pont inférieur
    private void door(int u, int y, int v, Direction facing) {
        BlockState d = Blocks.WAXED_COPPER_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        set(u, y, v, d);
        set(u, y + 1, v, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
    }

    private void ladder(int u, int v, int y0, int y1) {
        fill(u, y0, v + 1, u, y1, v + 1, hull2);
        for (int y = y0; y <= y1; y++) {
            set(u, y, v, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }
    }

    private void lowerDeck() {
        for (int u = 8; u <= 118; u++) {
            if (!column(u)) {
                continue;
            }
            int h = hullHalf(u, -1) - 1;
            fill(u, -2, C - h, u, -2, C + h, Blocks.POLISHED_DEEPSLATE);
            h = hullHalf(u, 2) - 1;
            fill(u, HANGAR, C - h, u, HANGAR, C + h, Blocks.SMOOTH_STONE);
            if (u % 5 == 2) {                                                         // plafonniers
                set(u, HANGAR - 1, C - 4, Blocks.LIGHT);
                set(u, HANGAR - 1, C + 4, Blocks.LIGHT);
                set(u, HANGAR - 1, C, Blocks.LIGHT);
            }
        }
        for (int u : new int[]{8, 30, 46, 62, 78, 94, 110, 118}) {                     // cloisons étanches
            for (int y = -1; y < HANGAR; y++) {
                int h = hullHalf(u, y) - 1;
                fill(u, y, C - h, u, y, C + h, Blocks.LIGHT_GRAY_CONCRETE);
            }
            if (u != 8 && u != 118) {
                door(u, -1, C, Direction.EAST);
            }
        }
        engine();
        bunks();
        mess();
        operations();
        medicalAndBriefing();
        ladder(34, C + 8, -1, HANGAR);
        ladder(106, C + 8, -1, HANGAR);
    }

    private void engine() {                                                           // 8..30 : réacteur et machines
        for (int u : new int[]{15, 23}) {
            for (int du = -2; du <= 2; du++) {
                for (int dv = -2; dv <= 2; dv++) {
                    if (Math.abs(du) + Math.abs(dv) <= 3) {
                        fill(u + du, -1, C - 4 + dv, u + du, 1, C - 4 + dv, Blocks.IRON_BLOCK);
                        fill(u + du, -1, C + 4 + dv, u + du, 1, C + 4 + dv, Blocks.IRON_BLOCK);
                    }
                }
            }
            for (int side : new int[]{-4, 4}) {
                set(u, 2, C + side, Blocks.VERDANT_FROGLIGHT);
                fill(u, 3, C + side, u, 3, C + side, Blocks.LIGHTNING_ROD);
            }
        }
        for (int u = 11; u <= 27; u += 4) {
            prop("electrical_cabinet", u, -1, C - 9, Direction.SOUTH);
            prop("electrical_cabinet", u, -1, C + 9, Direction.NORTH);
        }
        prop("geiger_bench", 19, -1, C, Direction.WEST);
        r.chest(27, -1, C + 6, "military_crate");
    }

    private void bunks() {                                                             // 30..46 : chambrées
        String locker = soviet ? "locker_su_metal" : "locker_us_metal";
        for (int u = 33; u <= 43; u += 3) {
            for (int v : new int[]{C - 7, C + 4}) {
                prop("iron_bed", u, -1, v, Direction.SOUTH);
                set(u, 1, v, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF,
                        net.minecraft.world.level.block.state.properties.Half.TOP));
                prop("iron_bed", u, -1, v + 3, Direction.NORTH);
            }
            prop(locker, u, -1, C - 9, Direction.SOUTH);
            prop(locker, u, -1, C + 9, Direction.NORTH);
        }
        r.chest(44, -1, C - 9, "military_base");
        r.chest(44, -1, C + 3, "city_house");
    }

    private void mess() {                                                              // 46..62 : réfectoire et cuisine
        for (int u = 49; u <= 55; u += 3) {
            prop("mess_hall_table", u, -1, C - 5, Direction.SOUTH);
            prop("mess_hall_table", u, -1, C + 5, Direction.SOUTH);
        }
        for (int v = -10; v <= -4; v += 2) {
            prop("kitchen_stove", 60, -1, C + v, Direction.WEST);
            prop("kitchen_sink", 60, -1, C + v + 1, Direction.WEST);
        }
        prop("fridge", 60, -1, C + 4, Direction.WEST);
        prop("fridge", 60, -1, C + 5, Direction.WEST);
        prop("snack_vending_us", 47, -1, C + 9, Direction.EAST);
        r.chest(60, -1, C + 8, "city_house");
    }

    private void operations() {                                                        // 62..78 : centre d'opérations
        fill(63, -1, C - 9, 77, HANGAR - 1, C - 9, Blocks.BLACK_CONCRETE);
        fill(63, -1, C + 9, 77, HANGAR - 1, C + 9, Blocks.BLACK_CONCRETE);
        for (int u = 65; u <= 75; u += 2) {
            prop("tactical_screen", u, 1, C - 8, Direction.SOUTH);
            prop("tactical_screen", u, 1, C + 8, Direction.NORTH);
            prop("radio_console_us", u, -1, C - 8, Direction.SOUTH);
            prop("office_chair", u, -1, C - 7, Direction.NORTH);
        }
        for (int u = 68; u <= 72; u += 2) {
            prop("op_plans_table", u, -1, C - 3, Direction.SOUTH);
            prop("rebel_map_table", u, -1, C + 3, Direction.SOUTH);
        }
        prop("radar_dish", 75, -1, C + 8, Direction.WEST);
        set(66, HANGAR - 1, C, Blocks.VERDANT_FROGLIGHT);
    }

    private void medicalAndBriefing() {                                                // 78..94 infirmerie, 94..110 briefing
        for (int u = 81; u <= 90; u += 3) {
            prop("iron_bed", u, -1, C - 7, Direction.SOUTH);
            prop("heart_monitor", u + 1, -1, C - 9, Direction.SOUTH);
            prop("medical_cabinet", u, -1, C + 9, Direction.NORTH);
        }
        prop("treatment_table", 86, -1, C + 5, Direction.SOUTH);
        r.chest(92, -1, C - 9, "military_base");
        for (int u = 97; u <= 103; u += 2) {
            for (int v = -5; v <= 5; v += 2) {
                if (v != 1 && v != -1) {
                    prop("dining_chair", u, -1, C + v, Direction.EAST);
                }
            }
        }
        prop("projector_screen", 108, 0, C - 2, Direction.WEST);
        prop(soviet ? "locker_su_metal" : "locker_us_metal", 96, -1, C - 9, Direction.EAST);
    }

    // ------------------------------------------------------------------ hangar
    private void hangar() {
        for (int u = 28; u <= 114; u++) {
            if (!column(u)) {
                continue;
            }
            int h = hullHalf(u, HANGAR + 1) - 1;
            if (u == 28 || u == 114) {
                fill(u, HANGAR + 1, C - h, u, DECK - 2, C + h, hull);
                fill(u, HANGAR + 1, C - 1, u, HANGAR + 2, C + 1, Blocks.AIR);
                continue;
            }
            fill(u, DECK - 1, C - h, u, DECK - 1, C + h, u % 6 == 0 ? Blocks.IRON_BLOCK : Blocks.WHITE_CONCRETE);
            if (u % 6 == 3) {
                for (int v = -9; v <= 9; v += 6) {
                    set(u, DECK - 1, C + v, Blocks.SEA_LANTERN);
                }
            }
            set(u, HANGAR, C - 6, Blocks.YELLOW_CONCRETE);
            set(u, DECK - 2, C - 6, Blocks.WAXED_CUT_COPPER_SLAB);                    // chemin du pont roulant
            set(u, DECK - 2, C + 1, Blocks.WAXED_CUT_COPPER_SLAB);
        }
        fill(72, DECK - 3, C - 6, 72, DECK - 3, C + 1, Blocks.YELLOW_CONCRETE);
        fill(72, DECK - 5, C - 3, 72, DECK - 4, C - 3, Blocks.CHAIN);
        for (int u = 32; u <= 110; u += 13) {
            prop("industrial_workbench", u, HANGAR + 1, C - 12, Direction.SOUTH);
            prop("ammo_crate_stack", u + 2, HANGAR + 1, C - 12, Direction.SOUTH);
            prop("jp8_fuel_drums", u + 4, HANGAR + 1, C - 12, Direction.SOUTH);
            prop("wall_extinguisher", u + 6, HANGAR + 2, C - 13, Direction.SOUTH);
            r.chest(u + 8, HANGAR + 1, C - 12, "military_crate");
        }
        ladder(30, C - 10, HANGAR + 1, DECK);
    }

    private void lifts() {
        Block floor = ModBlocks.CARRIER_LIFT_PLATFORM.get();
        for (int u0 : LIFTS) {
            fill(u0, HANGAR, C, u0 + LIFT_LEN - 1, HANGAR, C + 13, Blocks.AIR);               // fosse de l'ascenseur au hangar
            fill(u0, HANGAR - 1, C, u0 + LIFT_LEN - 1, HANGAR - 1, C + 13, Blocks.POLISHED_DEEPSLATE);
            fill(u0, DECK - 2, C, u0 + LIFT_LEN - 1, DECK - 1, C + 13, Blocks.AIR);           // trémie
            fill(u0, DECK, C, u0 + LIFT_LEN - 1, DECK, C + 13, floor);
            for (int u = u0 - 1; u <= u0 + LIFT_LEN; u++) {
                mark(u, C - 1, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                mark(u, C + 14, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
            BlockState panel = ModBlocks.CARRIER_LIFT_PANEL.get().defaultBlockState();
            // pupitre du pont : sur un poteau au bord de la trémie
            set(u0 - 1, DECK + 1, C - 2, Blocks.IRON_BLOCK);
            set(u0 - 1, DECK + 1, C - 3, panel.setValue(CarrierLiftPanelBlock.FACING, Direction.NORTH));
            // pupitre du hangar
            set(u0 - 1, HANGAR + 1, C - 2, Blocks.IRON_BLOCK);
            set(u0 - 1, HANGAR + 2, C - 2, Blocks.IRON_BLOCK);
            set(u0 - 1, HANGAR + 2, C - 3, panel.setValue(CarrierLiftPanelBlock.FACING, Direction.NORTH));
        }
    }

    // ------------------------------------------------------------------ îlot à tribord
    private void storey(int u0, int u1, int v0, int v1, int y0, boolean glazed) {
        fill(u0, y0, v0, u1, y0 + 4, v1, hull);
        fill(u0 + 1, y0, v0 + 1, u1 - 1, y0 + 3, v1 - 1, Blocks.AIR);
        if (glazed) {
            fill(u0, y0 + 1, v0, u1, y0 + 2, v0, Blocks.LIGHT_BLUE_STAINED_GLASS);
            fill(u0, y0 + 1, v1, u1, y0 + 2, v1, Blocks.LIGHT_BLUE_STAINED_GLASS);
            fill(u0, y0 + 1, v0, u0, y0 + 2, v1, Blocks.LIGHT_BLUE_STAINED_GLASS);
            fill(u1, y0 + 1, v0, u1, y0 + 2, v1, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        fill(u0, y0 + 4, v0, u1, y0 + 4, v1, hull2);
        set((u0 + u1) / 2, y0 + 3, (v0 + v1) / 2, Blocks.LIGHT);
    }

    /** Numéro de coque peint sur une face de l'îlot ; step = sens de lecture le long de u. */
    private void sideNumber(int u, int y, int v, int step) {
        String text = number();
        for (int i = 0; i < text.length(); i++) {
            String bits = DIGITS[text.charAt(i) - '0'];
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 3; col++) {
                    if (bits.charAt(row * 3 + col) == '1') {
                        set(u + step * (i * 4 + col), y + 4 - row, v, soviet ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE);
                    }
                }
            }
        }
    }

    private void island() {
        int y1 = DECK + 1, v0 = C + 10, v1 = C + 16;
        fill(72, DECK, v0, 96, DECK, v1, hull2);
        storey(72, 96, v0, v1, y1, false);                                             // niveau pont
        storey(74, 92, v0, v1, y1 + 5, false);                                         // coursive des radars
        storey(74, 90, v0 - 1, v1, y1 + 10, true);                                     // passerelle de navigation
        storey(77, 87, v0 - 2, v1 - 2, y1 + 15, true);                                 // contrôle aérien
        door(80, y1, v0, Direction.SOUTH);
        sideNumber(number().length() == 3 ? 89 : 87, y1 + 2, v0 - 1, -1);              // face au pont
        sideNumber(number().length() == 3 ? 78 : 80, y1 + 2, v1 + 1, 1);               // face à la mer
        if (soviet) {                                                                  // étoile rouge
            for (int[] p : new int[][]{{0, 2}, {0, 1}, {-2, 0}, {-1, 0}, {0, 0}, {1, 0}, {2, 0}, {-1, -1}, {0, -1}, {1, -1},
                    {-1, -2}, {1, -2}}) {
                set(94 + p[0], y1 + 2 + p[1], v0 - 1, Blocks.RED_CONCRETE);
            }
        }
        ladder(78, v1 - 3, y1, y1 + 15);
        // passerelle : barre, écrans, chadburn
        int by = y1 + 10;
        prop("us_launch_console", 88, by, C + 12, Direction.WEST);
        set(87, by, C + 13, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        for (int u = 78; u <= 84; u += 3) {
            prop("tactical_screen", u, by + 1, v1 - 1, Direction.NORTH);
            prop("radio_console_us", u, by, v1 - 1, Direction.NORTH);
        }
        prop("armchair", 85, by, C + 12, Direction.EAST);
        // contrôle aérien
        for (int u = 79; u <= 85; u += 2) {
            prop("computer_monitor", u, y1 + 15, C + 9, Direction.SOUTH);
            prop("office_chair", u, y1 + 15, C + 10, Direction.NORTH);
        }
        r.chest(86, y1 + 15, C + 12, "military_base");
        r.chest(73, y1, C + 14, "military_crate");
        // mât en treillis, radômes, antennes, feux de route
        int top = y1 + 20;
        for (int y = top; y <= top + 9; y++) {
            int s = y < top + 5 ? 2 : 1;
            for (int[] p : new int[][]{{-s, -s}, {s, -s}, {-s, s}, {s, s}}) {
                set(82 + p[0], y, C + 12 + p[1], Blocks.IRON_BARS);
            }
            if (y % 3 == 0) {
                fill(82 - s, y, C + 12 - s, 82 + s, y, C + 12 - s, Blocks.IRON_BARS);
                fill(82 - s, y, C + 12 + s, 82 + s, y, C + 12 + s, Blocks.IRON_BARS);
            }
        }
        fill(82, top, C + 12, 82, top + 11, C + 12, Blocks.LIGHT_GRAY_CONCRETE);
        set(82, top + 12, C + 12, Blocks.LIGHTNING_ROD);
        fill(78, top + 6, C + 12, 86, top + 6, C + 12, Blocks.POLISHED_DEEPSLATE_SLAB);
        set(78, top + 7, C + 12, Blocks.VERDANT_FROGLIGHT);
        set(86, top + 7, C + 12, Blocks.SHROOMLIGHT);
        prop("radar_dish", 80, top + 7, C + 12, Direction.NORTH);
        prop("radar_dish", 84, top + 7, C + 12, Direction.SOUTH);
        for (int[] s : new int[][]{{94, C + 13, y1 + 5}, {74, C + 13, y1 + 15}}) {      // radômes
            int y = s[2];
            fill(s[0], y, s[1], s[0], y + 1, s[1], Blocks.IRON_BARS);
            fill(s[0] - 1, y + 2, s[1] - 1, s[0] + 1, y + 4, s[1] + 1, Blocks.WHITE_CONCRETE);
            for (int du : new int[]{-1, 1}) {
                for (int dv : new int[]{-1, 1}) {
                    set(s[0] + du, y + 2, s[1] + dv, Blocks.AIR);
                    set(s[0] + du, y + 4, s[1] + dv, Blocks.AIR);
                }
            }
        }
    }

    // ------------------------------------------------------------------ avions, véhicules, équipage, escorte
    private void forces() {
        float bow = r.yaw(1, 0);
        MilType a = soviet ? MilType.MIG_29 : MilType.F_16C, b = soviet ? MilType.SU_57 : MilType.F_22;
        int launchU = soviet ? 77 : 112;
        int[][] deck = {{14, C + 11}, {30, C - 11}, {52, C - 11}, {108, C + 9}};
        for (int i = 0; i < deck.length; i++) {
            r.jet(deck[i][0], DECK + 1, deck[i][1], i % 2 == 0 ? a : b, bow, launchU, i % 2 == 0 ? C - 4 : C + 4);
        }
        for (int i = 0; i < 3; i++) {                                                  // réserve au hangar
            r.jet(52 + i * 22, HANGAR + 1, C - 6, i % 2 == 0 ? a : b, bow, launchU, C - 4);
        }
        if (r.inside(100, DECK + 1, C + 14)) {                                         // grue de pont
            var crane = ModEntities.OFFSHORE_CRANE.get().create(r.b.level.getLevel());
            if (crane != null) {
                BlockPos p = r.pos(100, DECK + 1, C + 14);
                crane.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 180, 0);
                crane.setTurret(180);
                r.b.level.addFreshEntity(crane);
            }
        }
        r.b.vehicle(66, DECK + 1, C + 14, VehicleEntity.Type.TRACTOR, -90);            // tracteur de pont
        r.pair(36, DECK + 1, C - 6, f, 30);
        r.pair(94, DECK + 1, C - 8, f, 30);
        r.pair(64, HANGAR + 1, C - 1, f, 20);
        r.bot(82, DECK + 11, C + 12, f, BotRole.OFFICER, 3);
        r.bot(81, DECK + 16, C + 11, f, BotRole.SOLDIER, 3);
        r.bot(70, -1, C, f, BotRole.OFFICER, 5);
        // escorte au mouillage de part et d'autre, vedette à la poupe
        MilType esc1 = soviet ? MilType.SLAVA : MilType.TICONDEROGA, esc2 = soviet ? MilType.UDALOY : MilType.ARLEIGH_BURKE;
        r.anchored(60, C, 70, C - 62, esc1, bow, f, 5, 76, C);
        r.anchored(90, C, 60, C + 66, esc2, bow, f, 5, 76, C);
        r.anchored(0, C, -55, C - 22, soviet ? MilType.BUYAN : MilType.INTERCEPTOR_BOAT, bow, f, 0, 76, C);
    }
}
