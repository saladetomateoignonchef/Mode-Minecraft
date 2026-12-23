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
 * Porte-avions au mouillage à l'échelle 1:1, entièrement visitable : USS Gerald R. Ford (333 blocs, pont de 77) ou
 * Amiral Kouznetsov (305 blocs, pont de 73 et tremplin). u : poupe (0) vers l'étrave, v : bâbord vers tribord, axe
 * v = {@link #AXIS}, y = 0 au niveau de la mer.
 * De bas en haut : quille, deux ponts inférieurs (coursive centrale et compartiments), hangar (ascenseurs), pont d'envol
 * à +18 (piste oblique, brins d'arrêt, catapultes ou tremplin), îlot à tribord.
 */
final class CarrierShip {
    /** Position de l'axe du navire en v (au-delà de la plus grande demi-largeur du pont). */
    static final int AXIS = 44;
    private static final int C = AXIS, DECK = 18, HANGAR = 9;
    /** Planchers des deux ponts inférieurs. */
    private static final int LOW1 = -3, LOW2 = 3;
    private static final int LIFT_LEN = 22, LIFT_V0 = C + 3, LIFT_V1 = C + 18;
    private static final String[] DIGITS = {
            "111101101101111", "010110010010111", "111001111100111", "111001111001111", "101101111001001",
            "111100111001111", "111100111101111", "111001001001001", "111101111101111", "111101111001111"};

    /** Longueur du navire. */
    static int length(boolean soviet) {
        return soviet ? 305 : 333;
    }

    private final NavalPiece.R r;
    private final boolean soviet;
    private final Faction f;
    private final Block hull, hull2, deckA, deckB, stripe;
    private final int len, portMax, stbdMax, waterline, keel, hangarEnd, island0, island1;
    private final int[] lifts;

    private CarrierShip(NavalPiece.R r, boolean soviet) {
        this.r = r;
        this.soviet = soviet;
        this.f = soviet ? Faction.SOVIET : Faction.GARRISON;
        hull = soviet ? Blocks.CYAN_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE;
        hull2 = soviet ? Blocks.GRAY_TERRACOTTA : Blocks.POLISHED_ANDESITE;
        deckA = soviet ? Blocks.BROWN_TERRACOTTA : Blocks.GRAY_CONCRETE;
        deckB = soviet ? Blocks.GRAY_TERRACOTTA : Blocks.DEEPSLATE_TILES;
        stripe = Blocks.WHITE_CONCRETE;
        len = length(soviet);
        portMax = soviet ? 40 : 42;
        stbdMax = soviet ? 33 : 35;
        waterline = soviet ? 18 : 20;
        keel = soviet ? -10 : -11;
        hangarEnd = soviet ? 240 : 262;
        island0 = soviet ? 128 : 116;
        island1 = soviet ? 188 : 156;
        lifts = soviet ? new int[]{80, 200} : new int[]{84, 176, 214};
    }

    static void build(NavalPiece.R r, boolean soviet) {
        CarrierShip s = new CarrierShip(r, soviet);
        s.shell();
        s.lowerDecks();
        s.hangar();
        s.markings();
        s.edges();
        s.island();
        s.lifts();                                                          // après le marquage du pont
        s.forces();
        InteriorLights.apply(r.b, r.b.sea + s.keel, r.b.sea + 64);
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

    /** La colonne u est dans le chunk en cours. */
    private boolean column(int u) {
        int x = r.b.pos(u, 0, 0).getX();
        return r.b.clip.minX() <= x && x <= r.b.clip.maxX();
    }

    private static int round(double d) {
        return (int) Math.round(d);
    }

    /** Demi-largeur du pont d'envol à bâbord (le plus large : c'est là que déborde la piste oblique). */
    private int port(int u) {
        double p = u < 60 ? portMax - 10 + 10 * u / 60.0 : portMax;
        int bow = len - 90;
        if (u > bow) {
            double t = (u - bow) / 89.0;
            p = portMax - t * t * (portMax - (soviet ? 8 : 18));
        }
        return round(p);
    }

    private int stbd(int u) {
        double s = u < 40 ? stbdMax - 6 + 6 * u / 40.0 : stbdMax;
        int bow = len - 100;
        if (u > bow) {
            double t = (u - bow) / 99.0;
            s = stbdMax - t * t * (stbdMax - (soviet ? 8 : 18));
        }
        return round(s);
    }

    /** Demi-largeur de la coque à la hauteur y : étroite sous l'eau, évasée sous le pont, effilée à l'étrave. */
    private int hullHalf(int u, int y) {
        double base = y <= -8 ? waterline - 6 : y <= -3 ? waterline - 2 : y <= 2 ? waterline
                : y <= 8 ? waterline + 1 : y <= 13 ? waterline + 3 : waterline + 4;
        if (u < 20) {
            base -= (20 - u) / 5.0;
        }
        if (u > len - 90) {
            base *= Math.sqrt(Math.max(0.01, (len - 1 - u) / 89.0));
        }
        return Math.max(1, Math.min(round(base), Math.min(port(u), stbd(u))));
    }

    /** Hauteur du pont (le Kouznetsov se termine par un tremplin de 48 blocs). */
    private int deckTop(int u) {
        return soviet && u >= len - 48 ? DECK + (u - (len - 48)) / 8 : DECK;
    }

    private Block deckMix(int u, int v) {
        return hash(u, 3, v) < 82 ? deckA : deckB;
    }

    // ------------------------------------------------------------------ coque et pont
    private void shell() {
        for (int u = 0; u < len; u++) {
            if (!column(u)) {
                continue;
            }
            for (int y = keel; y < DECK; y++) {
                int h = hullHalf(u, y);
                Block skin = y <= -2 ? Blocks.RED_TERRACOTTA : y <= 0 ? (y == 0 ? Blocks.BLACK_CONCRETE : Blocks.RED_CONCRETE)
                        : hash(u, y, 1) < 88 ? hull : hull2;
                if (y == keel) {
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
                if (u == 0 || u == len - 1) {
                    fill(u, y, C - h, u, y, C + h, skin);
                }
            }
            // encorbellement sous le pont d'envol
            int dp = port(u), ds = stbd(u), h = hullHalf(u, DECK - 1);
            if (dp > h) {
                fill(u, DECK - 1, C - dp, u, DECK - 1, C - h - 1, hull);
                fill(u, DECK - 2, C - h - (dp - h) / 2, u, DECK - 2, C - h - 1, hull2);
                if (u % 12 == 0) {                                                    // consoles de soutien
                    fill(u, DECK - 4, C - h - (dp - h) / 4, u, DECK - 3, C - h - 1, hull2);
                }
            }
            if (ds > h) {
                fill(u, DECK - 1, C + h + 1, u, DECK - 1, C + ds, hull);
                fill(u, DECK - 2, C + h + 1, u, DECK - 2, C + h + (ds - h) / 2, hull2);
                if (u % 12 == 0) {
                    fill(u, DECK - 4, C + h + 1, u, DECK - 3, C + h + (ds - h) / 4, hull2);
                }
            }
            int top = deckTop(u);
            for (int y = DECK; y < top; y++) {                                        // tremplin plein
                fill(u, y, C - dp, u, y, C + ds, hull);
            }
            for (int v = -dp; v <= ds; v++) {
                set(u, top, C + v, deckMix(u, C + v));
                if (soviet && u >= len - 48 && (u - (len - 48)) % 8 >= 4) {
                    set(u, top + 1, C + v, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
        }
    }

    // ------------------------------------------------------------------ marquages, catapultes, brins
    /** Axe de la piste oblique (environ 8 degrés vers bâbord). */
    private int runway(int u) {
        return C + 4 - round((u - 6) * 0.135);
    }

    private int runwayEnd() {
        return soviet ? 215 : 240;
    }

    private void mark(int u, int v, Block b) {
        if (u >= 0 && u < len && v - C >= -port(u) && v - C <= stbd(u)) {
            set(u, deckTop(u), v, b);
        }
    }

    private String number() {
        return soviet ? "063" : (Math.floorMod(r.b.pos(0, 0, 0).getX() >> 6, 2) == 0 ? "69" : "78");
    }

    private void digits(int u, int v, String text, int s) {
        for (int i = 0; i < text.length(); i++) {
            String bits = DIGITS[text.charAt(i) - '0'];
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 3; col++) {
                    if (bits.charAt(row * 3 + col) != '1') {
                        continue;
                    }
                    for (int du = 0; du < s; du++) {
                        for (int dv = 0; dv < s; dv++) {               // lu depuis la poupe : le haut vers l'étrave
                            mark(u + (4 - row) * s + du, v + i * 4 * s + col * s + dv, stripe);
                        }
                    }
                }
            }
        }
    }

    private void rail(int u0, int length, java.util.function.IntUnaryOperator v) {
        for (int u = u0; u < u0 + length; u++) {
            int at = v.applyAsInt(u);
            set(u, deckTop(u) + 1, at, ModBlocks.CATAPULT_RAIL.get());
            mark(u, at - 1, Blocks.YELLOW_CONCRETE);
            mark(u, at + 1, Blocks.YELLOW_CONCRETE);
        }
        int at = v.applyAsInt(u0);
        for (int dv = -3; dv <= 3; dv++) {                                             // déflecteur de souffle
            set(u0 - 4, DECK + 1, at + dv, Blocks.WAXED_COPPER_TRAPDOOR.defaultBlockState());
        }
    }

    private void markings() {
        for (int u = 6; u < runwayEnd(); u++) {                                         // piste oblique
            int v = runway(u);
            if (u % 8 < 5) {
                mark(u, v, stripe);
            }
            mark(u, v - 12, Blocks.RED_CONCRETE);
            mark(u, v + 12, Blocks.YELLOW_CONCRETE);
        }
        for (int v = -11; v <= 11; v += 3) {                                           // seuil de piste à la poupe
            for (int u = 7; u < 14; u++) {
                mark(u, runway(u) + v, stripe);
            }
        }
        String text = number();
        digits(len - 62, C - (text.length() * 8 - 2) / 2, text, 2);
        // brins d'arrêt, en travers de la piste
        for (int u : new int[]{34, 46, 58, 70}) {
            if (column(u)) {
                for (int v = runway(u) - 12; v <= runway(u) + 12; v++) {
                    set(u, DECK + 1, v, ModBlocks.ARRESTING_WIRE.get());
                }
            }
        }
        if (soviet) {                                                                  // positions de départ du tremplin
            rail(190, 56, u -> C - 8);
            rail(190, 56, u -> C + 8);
            rail(112, 60, u -> C - 18);
        } else {                                                                        // deux catapultes avant, deux sur l'oblique
            rail(241, 86, u -> C - 8);
            rail(241, 86, u -> C + 8);
            rail(158, 66, u -> runway(u) - 7);
            rail(158, 66, u -> runway(u) + 5);
        }
        for (int u = 16; u <= 72; u++) {                                               // stationnement arrière
            mark(u, C + 15, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : deckA);
        }
        for (int u = 160; u <= len - 95; u++) {                                        // stationnement à tribord
            mark(u, C + 20, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : deckA);
        }
        for (int u = 4; u < len - 2; u += 7) {                                         // feux encastrés
            mark(u, C - port(u) + 1, Blocks.SEA_LANTERN);
            mark(u, C + stbd(u) - 1, u < 60 ? Blocks.OCHRE_FROGLIGHT : Blocks.SEA_LANTERN);
        }
    }

    // ------------------------------------------------------------------ galeries, sponsons, défenses
    private void edges() {
        for (int u = 2; u < len - 16; u++) {                                           // coursives et garde-corps
            if (!column(u)) {
                continue;
            }
            for (int side : new int[]{-1, 1}) {
                int d = side < 0 ? port(u) : stbd(u);
                set(u, DECK - 2, C + side * (d + 1), u % 7 == 0 ? Blocks.SEA_LANTERN : Blocks.POLISHED_DEEPSLATE);
                set(u, DECK - 1, C + side * (d + 2), Blocks.IRON_BARS.defaultBlockState()
                        .setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true));
                set(u, DECK - 2, C + side * (d + 2), Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState()
                        .setValue(BlockStateProperties.SLAB_TYPE, net.minecraft.world.level.block.state.properties.SlabType.TOP));
                if (u % 18 == 8) {                                                    // radeaux en capsule
                    set(u, DECK - 1, C + side * (d + 1), Blocks.WHITE_CONCRETE);
                    set(u + 1, DECK - 1, C + side * (d + 1), Blocks.WHITE_CONCRETE);
                }
            }
        }
        // sponsons de défense rapprochée
        for (int[] s : new int[][]{{24, -1}, {24, 1}, {110, -1}, {200, 1}, {len - 40, -1}, {len - 40, 1}}) {
            int u = s[0], side = s[1], d = side < 0 ? port(u) : stbd(u);
            fill(u - 2, DECK - 3, Math.min(C + side * (d + 1), C + side * (d + 4)), u + 2, DECK - 3,
                    Math.max(C + side * (d + 1), C + side * (d + 4)), hull2);
            r.turret(u, DECK - 2, C + side * (d + 3), MountedGunEntity.Kind.FLAK, r.yaw(0, side), f);
            set(u - 2, DECK - 2, C + side * (d + 4), Blocks.WHITE_CONCRETE);
            set(u - 2, DECK - 1, C + side * (d + 4), Blocks.WHITE_CONCRETE);
            set(u + 2, DECK - 2, C + side * (d + 4), Blocks.LIGHTNING_ROD);
        }
        // miroir d'appontage à bâbord
        int mv = C - port(64) - 3;
        fill(63, DECK - 2, mv, 65, DECK - 2, mv + 2, hull2);
        set(64, DECK - 1, mv, Blocks.BLACK_CONCRETE);
        set(64, DECK, mv, Blocks.VERDANT_FROGLIGHT);
        set(64, DECK + 1, mv, Blocks.OCHRE_FROGLIGHT);
        set(64, DECK + 2, mv, Blocks.VERDANT_FROGLIGHT);
        for (int du : new int[]{-2, -1, 1, 2}) {
            set(64 + du, DECK, mv, Blocks.VERDANT_FROGLIGHT);
        }
        // balcon de poupe, porte du hangar et pavillon
        fill(-4, HANGAR, C - 12, -1, HANGAR, C + 12, hull2);
        fill(-4, HANGAR + 1, C - 12, -4, HANGAR + 1, C + 12, Blocks.IRON_BARS);
        fill(0, HANGAR + 1, C - 1, 0, HANGAR + 3, C + 1, Blocks.AIR);
        fill(-4, HANGAR + 2, C, -4, HANGAR + 8, C, Blocks.IRON_BARS);
        fill(-9, HANGAR + 6, C, -5, HANGAR + 8, C, soviet ? Blocks.RED_WOOL : Blocks.BLUE_WOOL);
        if (!soviet) {
            fill(-9, HANGAR + 6, C, -7, HANGAR + 6, C, Blocks.WHITE_WOOL);
            fill(-9, HANGAR + 7, C, -7, HANGAR + 7, C, Blocks.RED_WOOL);
        }
        for (int side : new int[]{-1, 1}) {                                            // chaînes d'ancre à l'étrave
            int v = C + side * (hullHalf(len - 34, 1) + 1);
            fill(len - 34, -20, v, len - 34, 13, v, Blocks.CHAIN);
        }
    }

    // ------------------------------------------------------------------ ponts inférieurs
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

    private static final int ROOM = 18, ROOMS_FROM = 24;

    private int rooms() {
        return (len - 80 - ROOMS_FROM) / ROOM;
    }

    private void lowerDecks() {
        int end = ROOMS_FROM + rooms() * ROOM;
        for (int u = ROOMS_FROM; u <= end; u++) {
            if (!column(u)) {
                continue;
            }
            for (int floor : new int[]{LOW1, LOW2}) {
                int h = hullHalf(u, floor) - 1;
                fill(u, floor, C - h, u, floor, C + h, floor == LOW1 ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
                for (int y = floor + 1; y <= floor + 5; y++) {                      // cloisons de la coursive
                    set(u, y, C - 3, Blocks.LIGHT_GRAY_CONCRETE);
                    set(u, y, C + 3, Blocks.LIGHT_GRAY_CONCRETE);
                }
                if (u % 6 == 3) {
                    set(u, floor + 5, C, Blocks.LIGHT);
                    set(u, floor + 5, C - 10, Blocks.LIGHT);
                    set(u, floor + 5, C + 10, Blocks.LIGHT);
                }
            }
        }
        for (int u = ROOMS_FROM; u <= hangarEnd; u++) {                                // plancher du hangar
            if (column(u)) {
                int h = hullHalf(u, HANGAR) - 1;
                fill(u, HANGAR, C - h, u, HANGAR, C + h, Blocks.SMOOTH_STONE);
            }
        }
        for (int k = 0; k <= rooms(); k++) {                                           // cloisons étanches
            int u = ROOMS_FROM + k * ROOM;
            for (int y = LOW1 + 1; y < HANGAR; y++) {
                if (y == LOW2) {
                    continue;
                }
                int h = hullHalf(u, y) - 1;
                fill(u, y, C - h, u, y, C + h, Blocks.LIGHT_GRAY_CONCRETE);
            }
            if (k > 0 && k < rooms()) {                                                // portes de la coursive
                door(u, LOW1 + 1, C, Direction.EAST);
                door(u, LOW2 + 1, C, Direction.EAST);
            }
        }
        for (int k = 0; k < rooms(); k++) {
            int s = ROOMS_FROM + k * ROOM;
            for (int side : new int[]{-1, 1}) {
                for (int floor : new int[]{LOW1, LOW2}) {
                    door(s + 9, floor + 1, C + side * 3, side < 0 ? Direction.NORTH : Direction.SOUTH);
                    room(kind(k, side, floor), s, floor + 1, side);
                }
            }
            if (k % 3 == 1) {
                ladder(s + 14, C + 2, LOW1 + 1, HANGAR);                               // jusqu'au hangar
            }
        }
    }

    /** Affectation des compartiments : machines en bas à l'arrière, vie et commandement au-dessus. */
    private int kind(int k, int side, int floor) {
        if (floor == LOW1) {
            return k < 4 ? 0 : new int[]{1, 2, 6, 7, 1, 8}[Math.floorMod(k + (side < 0 ? 0 : 3), 6)];
        }
        return new int[]{1, 2, 3, 4, 5, 1, 6, 8}[Math.floorMod(k * 2 + (side < 0 ? 0 : 1), 8)];
    }

    /**
     * Compartiment de u = s+1 à s+17, entre la coursive (v = ±3) et la coque : `near` contre la coursive, `far` contre la
     * coque, les meubles adossés à la coque regardent la coursive.
     */
    private void room(int kind, int s, int y, int side) {
        int near = C + side * 5, mid = C + side * 10, far = C + side * (waterline - 3);
        Direction back = side < 0 ? Direction.SOUTH : Direction.NORTH;               // dos à la coque
        Direction front = back.getOpposite();                                         // dos à la coursive
        String locker = soviet ? "locker_su_metal" : "locker_us_metal";
        switch (kind) {
            case 0 -> {                                                                // machines et réacteur
                for (int du = -2; du <= 2; du++) {
                    for (int dv = -2; dv <= 2; dv++) {
                        if (Math.abs(du) + Math.abs(dv) <= 3) {
                            fill(s + 6 + du, y, mid + dv, s + 6 + du, y + 2, mid + dv, Blocks.IRON_BLOCK);
                        }
                    }
                }
                set(s + 6, y + 3, mid, Blocks.VERDANT_FROGLIGHT);
                set(s + 6, y + 4, mid, Blocks.LIGHTNING_ROD);
                for (int u = s + 11; u <= s + 16; u += 2) {
                    prop("electrical_cabinet", u, y, far, back);
                }
                prop("geiger_bench", s + 13, y, mid, Direction.WEST);
                r.chest(s + 16, y, mid, "military_crate");
            }
            case 1 -> {                                                                // chambrées
                for (int u = s + 3; u <= s + 15; u += 3) {
                    prop("iron_bed", u, y, mid, Direction.SOUTH);
                    set(u, y + 2, mid, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF,
                            net.minecraft.world.level.block.state.properties.Half.TOP));
                    prop(locker, u, y, far, back);
                    prop(locker, u + 1, y, far, back);
                }
                r.chest(s + 16, y, near, "city_house");
            }
            case 2 -> {                                                                // réfectoire et cuisine
                for (int u = s + 2; u <= s + 11; u += 3) {
                    prop("mess_hall_table", u, y, near, Direction.SOUTH);
                    prop("mess_hall_table", u, y, mid, Direction.SOUTH);
                }
                for (int u = s + 13; u <= s + 15; u += 2) {
                    prop("kitchen_stove", u, y, far, back);
                    prop("kitchen_sink", u + 1, y, far, back);
                }
                prop("fridge", s + 16, y, mid, Direction.WEST);
                prop("snack_vending_us", s + 1, y, far, back);
                r.chest(s + 14, y, mid, "city_house");
            }
            case 3 -> {                                                                // centre d'opérations
                for (int u = s + 1; u <= s + 17; u++) {
                    fill(u, y, far + side, u, y + 3, far + side, Blocks.BLACK_CONCRETE);
                }
                for (int u = s + 3; u <= s + 15; u += 2) {
                    prop("tactical_screen", u, y + 2, far, back);
                    prop("radio_console_us", u, y, far, back);
                    prop("office_chair", u, y, far - side, front);
                }
                for (int u = s + 5; u <= s + 13; u += 4) {
                    prop("op_plans_table", u, y, near, back);
                }
                set(s + 9, y + 4, mid, Blocks.VERDANT_FROGLIGHT);
            }
            case 4 -> {                                                                // infirmerie
                for (int u = s + 3; u <= s + 14; u += 4) {
                    prop("iron_bed", u, y, mid, Direction.SOUTH);
                    prop("heart_monitor", u + 1, y, far, back);
                    prop("medical_cabinet", u, y, far, back);
                }
                prop("treatment_table", s + 16, y, near, Direction.SOUTH);
                r.chest(s + 16, y, far, "military_base");
            }
            case 5 -> {                                                                // salle de briefing des pilotes
                for (int u = s + 3; u <= s + 11; u += 2) {
                    for (int d = -3; d <= 3; d += 2) {
                        prop("dining_chair", u, y, mid + d, Direction.EAST);
                    }
                }
                prop("projector_screen", s + 16, y + 1, mid, Direction.WEST);
                prop(locker, s + 1, y, far, back);
            }
            case 6 -> {                                                                // armurerie et soute à munitions
                for (int u = s + 3; u <= s + 15; u += 2) {
                    prop(locker, u, y, far, back);
                    set(u, y, mid, ModBlocks.AVIATION_AMMO_CRATE.get());
                }
                r.chest(s + 16, y, near, "military_base");
                r.chest(s + 2, y, near, "military_crate");
            }
            case 7 -> {                                                                // magasins
                for (int u = s + 3; u <= s + 15; u += 3) {
                    prop("ammo_crate_stack", u, y, far, back);
                    prop("jp8_fuel_drums", u, y, mid, back);
                }
                r.chest(s + 4, y, near, "military_crate");
            }
            default -> {                                                               // atelier
                for (int u = s + 2; u <= s + 14; u += 4) {
                    prop("industrial_workbench", u, y, far, back);
                    prop("wall_extinguisher", u + 2, y + 1, far, back);
                }
                set(s + 8, y, mid, ModBlocks.ASSEMBLY_TABLE.get());
            }
        }
    }

    // ------------------------------------------------------------------ hangar
    private void hangar() {
        for (int u = 62; u <= hangarEnd; u++) {
            if (!column(u)) {
                continue;
            }
            int h = hullHalf(u, HANGAR + 1) - 1;
            if (u == 62 || u == hangarEnd) {
                fill(u, HANGAR + 1, C - h, u, DECK - 2, C + h, hull);
                fill(u, HANGAR + 1, C - 1, u, HANGAR + 3, C + 1, Blocks.AIR);
                continue;
            }
            fill(u, DECK - 1, C - h, u, DECK - 1, C + h, u % 6 == 0 ? Blocks.IRON_BLOCK : Blocks.WHITE_CONCRETE);
            if (u % 6 == 3) {
                for (int v = -15; v <= 15; v += 6) {
                    set(u, DECK - 1, C + v, Blocks.SEA_LANTERN);
                }
            }
            set(u, HANGAR, C, Blocks.YELLOW_CONCRETE);
            set(u, DECK - 2, C - 14, Blocks.WAXED_CUT_COPPER_SLAB);                    // chemins des ponts roulants
            set(u, DECK - 2, C + 1, Blocks.WAXED_CUT_COPPER_SLAB);
        }
        for (int u : new int[]{120, 200}) {                                            // ponts roulants
            fill(u, DECK - 3, C - 14, u, DECK - 3, C + 1, Blocks.YELLOW_CONCRETE);
            fill(u, DECK - 5, C - 6, u, DECK - 4, C - 6, Blocks.CHAIN);
        }
        int wall = C - (hullHalf(120, HANGAR + 1) - 2);
        for (int u = 70; u <= hangarEnd - 12; u += 13) {
            prop("industrial_workbench", u, HANGAR + 1, wall, Direction.SOUTH);
            prop("ammo_crate_stack", u + 2, HANGAR + 1, wall, Direction.SOUTH);
            prop("jp8_fuel_drums", u + 4, HANGAR + 1, wall, Direction.SOUTH);
            prop("wall_extinguisher", u + 6, HANGAR + 2, wall, Direction.SOUTH);
            r.chest(u + 8, HANGAR + 1, wall, "military_crate");
        }
        ladder(64, C - 16, HANGAR + 1, DECK);
    }

    private void lifts() {
        Block floor = ModBlocks.CARRIER_LIFT_PLATFORM.get();
        for (int u0 : lifts) {
            int u1 = u0 + LIFT_LEN - 1;
            fill(u0, HANGAR, LIFT_V0, u1, HANGAR, LIFT_V1, Blocks.AIR);                // fosse de l'ascenseur au hangar
            fill(u0, HANGAR - 1, LIFT_V0, u1, HANGAR - 1, LIFT_V1, Blocks.POLISHED_DEEPSLATE);
            fill(u0, DECK - 2, LIFT_V0, u1, DECK - 1, LIFT_V1, Blocks.AIR);            // trémie
            fill(u0, DECK, LIFT_V0, u1, DECK, LIFT_V1, floor);
            for (int u = u0 - 1; u <= u1 + 1; u++) {
                mark(u, LIFT_V0 - 1, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                mark(u, LIFT_V1 + 1, u % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
            BlockState panel = ModBlocks.CARRIER_LIFT_PANEL.get().defaultBlockState();
            // pupitre du pont : sur un poteau au bord de la trémie
            set(u0 - 1, DECK + 1, C + 2, Blocks.IRON_BLOCK);
            set(u0 - 1, DECK + 1, C + 1, panel.setValue(CarrierLiftPanelBlock.FACING, Direction.NORTH));
            // pupitre du hangar
            set(u0 - 1, HANGAR + 1, C + 2, Blocks.IRON_BLOCK);
            set(u0 - 1, HANGAR + 2, C + 2, Blocks.IRON_BLOCK);
            set(u0 - 1, HANGAR + 2, C + 1, panel.setValue(CarrierLiftPanelBlock.FACING, Direction.NORTH));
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
        for (int u = u0 + 4; u < u1; u += 8) {
            set(u, y0 + 3, (v0 + v1) / 2, Blocks.LIGHT);
        }
    }

    /** Numéro de coque peint sur une face de l'îlot (chiffres doublés) ; step = sens de lecture le long de u. */
    private void sideNumber(int u, int y, int v, int step) {
        String text = number();
        for (int i = 0; i < text.length(); i++) {
            String bits = DIGITS[text.charAt(i) - '0'];
            for (int row = 0; row < 10; row++) {
                for (int col = 0; col < 6; col++) {
                    if (bits.charAt(row / 2 * 3 + col / 2) == '1') {
                        set(u + step * (i * 8 + col), y + 9 - row, v, soviet ? Blocks.WHITE_CONCRETE : Blocks.BLACK_CONCRETE);
                    }
                }
            }
        }
    }

    private void island() {
        int y1 = DECK + 1, v0 = C + 23, v1 = C + stbdMax - 1;
        int a = island0, b = island1, m = (a + b) / 2;
        fill(a, DECK, v0, b, DECK, v1, hull2);
        storey(a, b, v0, v1, y1, false);                                               // niveau pont
        storey(a + 2, b - 4, v0, v1, y1 + 5, false);                                   // postes d'équipage d'aviation
        storey(a + 4, b - 8, v0, v1, y1 + 10, false);                                  // coursive des radars
        storey(a + 6, b - 10, v0 - 1, v1, y1 + 15, true);                              // passerelle de navigation
        storey(a + 10, b - 14, v0 - 2, v1 - 2, y1 + 20, true);                         // contrôle aérien
        door(a + 8, y1, v0, Direction.SOUTH);
        door(b - 8, y1, v0, Direction.SOUTH);
        int width = number().length() * 8 - 2;
        sideNumber(m + width / 2, y1 + 2, v0 - 1, -1);                                // face au pont
        sideNumber(m - width / 2, y1 + 2, v1 + 1, 1);                                 // face à la mer
        if (soviet) {                                                                 // étoile rouge
            for (int[] p : new int[][]{{0, 2}, {0, 1}, {-2, 0}, {-1, 0}, {0, 0}, {1, 0}, {2, 0}, {-1, -1}, {0, -1}, {1, -1},
                    {-1, -2}, {1, -2}}) {
                set(b - 5 + p[0], y1 + 6 + p[1], v0 - 1, Blocks.RED_CONCRETE);
            }
        }
        ladder(a + 12, v1 - 4, y1, y1 + 20);
        // passerelle : barre, écrans, chadburn
        int by = y1 + 15, bm = v0 + 4;
        prop("us_launch_console", b - 12, by, bm, Direction.WEST);
        set(b - 13, by, bm + 1, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,
                net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        for (int u = a + 14; u <= b - 16; u += 3) {
            prop("tactical_screen", u, by + 1, v1 - 1, Direction.NORTH);
            prop("radio_console_us", u, by, v1 - 1, Direction.NORTH);
        }
        prop("armchair", b - 15, by, bm, Direction.EAST);
        // contrôle aérien
        for (int u = a + 14; u <= b - 17; u += 2) {
            prop("computer_monitor", u, y1 + 20, v0 - 1, Direction.SOUTH);
            prop("office_chair", u, y1 + 20, v0, Direction.NORTH);
        }
        r.chest(b - 16, y1 + 20, v1 - 3, "military_base");
        r.chest(a + 2, y1, v1 - 2, "military_crate");
        // mât en treillis, radômes, antennes, feux de route
        int top = y1 + 25, mu = m - 2, mz = v0 + 4;
        for (int y = top; y <= top + 12; y++) {
            int s = y < top + 7 ? 3 : 2;
            for (int[] p : new int[][]{{-s, -s}, {s, -s}, {-s, s}, {s, s}}) {
                set(mu + p[0], y, mz + p[1], Blocks.IRON_BARS);
            }
            if (y % 3 == 0) {
                fill(mu - s, y, mz - s, mu + s, y, mz - s, Blocks.IRON_BARS);
                fill(mu - s, y, mz + s, mu + s, y, mz + s, Blocks.IRON_BARS);
            }
        }
        fill(mu, top, mz, mu, top + 15, mz, Blocks.LIGHT_GRAY_CONCRETE);
        set(mu, top + 16, mz, Blocks.LIGHTNING_ROD);
        fill(mu - 6, top + 8, mz, mu + 6, top + 8, mz, Blocks.POLISHED_DEEPSLATE_SLAB);
        set(mu - 6, top + 9, mz, Blocks.VERDANT_FROGLIGHT);
        set(mu + 6, top + 9, mz, Blocks.SHROOMLIGHT);
        prop("radar_dish", mu - 3, top + 9, mz, Direction.NORTH);
        prop("radar_dish", mu + 3, top + 9, mz, Direction.SOUTH);
        for (int[] s : new int[][]{{b - 5, v0 + 5, y1 + 10}, {a + 6, v0 + 5, y1 + 20}}) {    // radômes
            int y = s[2];
            fill(s[0], y, s[1], s[0], y + 1, s[1], Blocks.IRON_BARS);
            fill(s[0] - 2, y + 2, s[1] - 2, s[0] + 2, y + 6, s[1] + 2, Blocks.WHITE_CONCRETE);
            for (int du : new int[]{-2, 2}) {
                for (int dv : new int[]{-2, 2}) {
                    set(s[0] + du, y + 2, s[1] + dv, Blocks.AIR);
                    set(s[0] + du, y + 6, s[1] + dv, Blocks.AIR);
                }
            }
        }
    }

    // ------------------------------------------------------------------ avions, véhicules, équipage, escorte
    private void forces() {
        float bow = r.yaw(1, 0);
        MilType a = soviet ? MilType.MIG_29 : MilType.F_16C, b = soviet ? MilType.SU_57 : MilType.F_22;
        int launchU = soviet ? 190 : 241;
        int[][] deck = soviet
                ? new int[][]{{26, 22}, {50, 22}, {200, 25}, {222, 24}, {244, -24}}
                : new int[][]{{26, 22}, {50, 22}, {172, 27}, {196, 27}, {220, 27}, {262, -24}, {286, -23}};
        for (int i = 0; i < deck.length; i++) {
            r.jet(deck[i][0], DECK + 1, C + deck[i][1], i % 2 == 0 ? a : b, bow, launchU, i % 2 == 0 ? C - 8 : C + 8);
        }
        int[] reserve = soviet ? new int[]{80, 108, 134, 160, 220} : new int[]{80, 108, 134, 160, 188, 246};
        for (int i = 0; i < reserve.length; i++) {                                     // réserve au hangar
            r.jet(reserve[i], HANGAR + 1, C - 9, i % 2 == 0 ? a : b, bow, launchU, C - 8);
        }
        if (r.inside(100, DECK + 1, C + 29)) {                                         // grue de pont
            var crane = ModEntities.OFFSHORE_CRANE.get().create(r.b.level.getLevel());
            if (crane != null) {
                BlockPos p = r.pos(100, DECK + 1, C + 29);
                crane.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 180, 0);
                crane.setTurret(180);
                r.b.level.addFreshEntity(crane);
            }
        }
        r.b.vehicle(108, DECK + 1, C + 28, VehicleEntity.Type.TRACTOR, -90);          // tracteur de pont
        for (int u : new int[]{40, 100, 165, 250}) {
            r.pair(u, DECK + 1, C - 4, f, 40);
        }
        r.pair(96, HANGAR + 1, C - 1, f, 30);
        r.pair(200, HANGAR + 1, C - 1, f, 30);
        r.bot(island1 - 20, DECK + 16, C + 28, f, BotRole.OFFICER, 3);
        r.bot(island0 + 16, DECK + 21, C + 26, f, BotRole.SOLDIER, 3);
        r.bot(150, LOW2 + 1, C, f, BotRole.OFFICER, 8);
        r.bot(80, LOW1 + 1, C, f, BotRole.SOLDIER, 8);
        // escorte au mouillage de part et d'autre, vedette à la poupe
        MilType esc1 = soviet ? MilType.SLAVA : MilType.TICONDEROGA, esc2 = soviet ? MilType.UDALOY : MilType.ARLEIGH_BURKE;
        int mid = len / 2;
        r.anchored(mid - 20, C, mid - 40, C - 100, esc1, bow, f, 5, mid, C);
        r.anchored(mid + 20, C, mid + 50, C + 100, esc2, bow, f, 5, mid, C);
        r.anchored(8, C, -50, C - 30, soviet ? MilType.BUYAN : MilType.INTERCEPTOR_BOAT, bow, f, 0, mid, C);
    }
}
