package fr.modeminecraft.world.city;

import fr.modeminecraft.block.security.ConcertinaBlock;
import fr.modeminecraft.block.security.SecurityFenceBlock;
import fr.modeminecraft.block.security.SecurityGateBlock;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LadderBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

import java.util.ArrayList;
import java.util.List;

/**
 * Base navale côtière (cahier des charges « refonte des bases navales ») : caissons, enrochements et digue à phares,
 * trois jetées larges numérotées, hangar voûté sur la cale sèche avec pont roulant, parc à carburant à escaliers et
 * passerelles, capitainerie octogonale vitrée, bâtiment logistique en L, grues en treillis, conteneurs, mâts
 * d'éclairage, clôture, poste de garde et DCA.
 *
 * Repère local : u le long de la côte (0 à 160), v de la terre (négatif) vers le large ; y = 0 au niveau de la mer,
 * le quai est à y = 2 (on marche à y = 3).
 */
final class NavalBase {
    private static final int Q = 2;                                          // revêtement du quai
    private static final int[] JETTIES = {17, 57, 97};                       // bord gauche des jetées (8 de large)

    private final NavalPiece.R r;
    private final boolean soviet;
    private final Faction f;
    private final Block wall, wall2, trim, roofA, roofB;

    private NavalBase(NavalPiece.R r, boolean soviet) {
        this.r = r;
        this.soviet = soviet;
        this.f = soviet ? Faction.SOVIET : Faction.GARRISON;
        wall = soviet ? Blocks.STONE_BRICKS : Blocks.LIGHT_GRAY_CONCRETE;
        wall2 = soviet ? Blocks.ANDESITE : Blocks.WHITE_CONCRETE;
        trim = soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        roofA = soviet ? Blocks.CYAN_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE;
        roofB = soviet ? Blocks.GRAY_TERRACOTTA : Blocks.GRAY_CONCRETE;
    }

    static void build(NavalPiece.R r, boolean soviet) {
        NavalBase n = new NavalBase(r, soviet);
        n.ground();
        n.quayFront();
        n.jetties();
        n.breakwater();
        n.hangar();
        n.fuelDepot();
        n.pumpStation();
        n.tower();
        n.logistics();
        n.cranes();
        n.yards();
        n.perimeter();
        n.lighting();
        n.forces();
        n.operations();
        InteriorLights.apply(r.b, r.b.sea + 1, r.b.sea + 34);
    }

    // ------------------------------------------------------------------ outils
    private static int hash(int a, int b, int c) {
        int h = a * 73428767 ^ b * 912931 ^ c * 19349663;
        h ^= h >>> 13;
        h *= 1274126177;
        return Math.floorMod(h ^ (h >>> 16), 100);
    }

    /** Béton mélangé des murs : deux teintes de la faction et un peu d'usure. */
    private Block wallMix(int u, int y, int v) {
        int h = hash(u, y, v);
        return h < 68 ? wall : h < 90 ? wall2 : soviet ? Blocks.CRACKED_STONE_BRICKS : Blocks.POLISHED_ANDESITE;
    }

    /** Revêtement usé du quai (jamais une grande surface d'un seul bloc). */
    private static Block pave(int u, int v) {
        int h = hash(u, 7, v);
        if (v >= -3) {
            return h < 50 ? Blocks.STONE_BRICKS : h < 80 ? Blocks.CRACKED_STONE_BRICKS : Blocks.ANDESITE;
        }
        return h < 48 ? Blocks.SMOOTH_STONE : h < 72 ? Blocks.LIGHT_GRAY_CONCRETE : h < 88 ? Blocks.POLISHED_ANDESITE : Blocks.ANDESITE;
    }

    private static Block rubble(int u, int y, int v) {
        int h = hash(u, y, v);
        return h < 35 ? Blocks.COBBLESTONE : h < 60 ? Blocks.ANDESITE : h < 80 ? Blocks.STONE : h < 92 ? Blocks.GRAVEL : Blocks.MOSSY_COBBLESTONE;
    }

    /** Direction du monde correspondant à un pas local (du, dv). */
    private Direction dir(int du, int dv) {
        int[] a = r.d(0, 0), c = r.d(du, dv);
        return Direction.getNearest(c[0] - a[0], 0, c[1] - a[1]);
    }

    private void set(int u, int y, int v, Block b) {
        r.set(u, y, v, b);
    }

    private void set(int u, int y, int v, BlockState s) {
        r.set(u, y, v, s);
    }

    private void fill(int u0, int y0, int v0, int u1, int y1, int v1, Block b) {
        r.fill(u0, y0, v0, u1, y1, v1, b);
    }

    /** Un montant de l'enceinte : grillage relié le long du quai (u) ou des côtés (v), coiffé de concertina. */
    private void fence(int u, int v, boolean uBefore, boolean uAfter, boolean vBefore, boolean vAfter) {
        boolean sides = vBefore || vAfter;
        for (int y = 3; y <= 5; y++) {
            BlockState s = ModBlocks.SECURITY_FENCE.get().defaultBlockState()
                    .setValue(SecurityFenceBlock.POST, (u + v) % 4 == 0 || (u == 0 || u == 159) && v == -60
                            || u == 44 || u == 52);
            if (uBefore) {
                s = s.setValue(side(dir(-1, 0)), true);
            }
            if (uAfter) {
                s = s.setValue(side(dir(1, 0)), true);
            }
            if (vBefore && v > -60) {
                s = s.setValue(side(dir(0, -1)), true);
            }
            if (vAfter) {
                s = s.setValue(side(dir(0, 1)), true);
            }
            if (y == 4 && v == -60 && u % 29 == 8) {
                s = s.setValue(SecurityFenceBlock.SIGN, soviet ? SecurityFenceBlock.Sign.USSR : SecurityFenceBlock.Sign.US);
            }
            set(u, y, v, s);
        }
        set(u, 6, v, ModBlocks.CONCERTINA_WIRE.get().defaultBlockState()
                .setValue(ConcertinaBlock.AXIS, dir(sides && v > -60 ? 0 : 1, sides && v > -60 ? 1 : 0).getAxis())
                .setValue(ConcertinaBlock.BRACKET, true));
    }

    /** Décor du mod, tourné vers (du, dv). */
    private void prop(String id, int u, int y, int v, int du, int dv) {
        set(u, y, v, B.facing(deco(id), dir(du, dv)));
    }

    private static Block deco(String id) {
        return BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ModeMinecraft.MODID, id));
    }

    private void stair(Block b, int u, int y, int v, int du, int dv) {
        set(u, y, v, B.stairs(b, dir(du, dv)));
    }

    /** Escalier posé à l'envers (encorbellements, linteaux). */
    private void stairTop(Block b, int u, int y, int v, int du, int dv) {
        set(u, y, v, B.stairsTop(b, dir(du, dv)));
    }

    private static BooleanProperty side(Direction d) {
        return switch (d) {
            case NORTH -> BlockStateProperties.NORTH;
            case SOUTH -> BlockStateProperties.SOUTH;
            case EAST -> BlockStateProperties.EAST;
            default -> BlockStateProperties.WEST;
        };
    }

    /** Barreaux raccordés le long de u (ou de v), pour des garde-corps continus. */
    private BlockState bars(boolean alongU, boolean alongV) {
        BlockState s = Blocks.IRON_BARS.defaultBlockState();
        if (alongU) {
            Direction d = dir(1, 0);
            s = s.setValue(side(d), true).setValue(side(d.getOpposite()), true);
        }
        if (alongV) {
            Direction d = dir(0, 1);
            s = s.setValue(side(d), true).setValue(side(d.getOpposite()), true);
        }
        return s;
    }

    private void railU(int u0, int u1, int y, int v) {
        for (int u = u0; u <= u1; u++) {
            set(u, y, v, bars(true, false));
        }
    }

    private void railV(int u, int y, int v0, int v1) {
        for (int v = v0; v <= v1; v++) {
            set(u, y, v, bars(false, true));
        }
    }

    private boolean wet(int u, int y, int v) {
        BlockState s = r.get(u, y, v);
        return s.isAir() || !s.getFluidState().isEmpty();
    }

    /** Pieu cylindrique (diamètre 3) qui plonge jusqu'au fond. */
    private void pile(int u, int v, int top, Block b) {
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                if (Math.abs(du) + Math.abs(dv) < 2) {
                    r.pillar(u + du, v + dv, top, b.defaultBlockState());
                }
            }
        }
    }

    // ------------------------------------------------------------------ terre-plein et marquages
    private void ground() {
        r.flatten(0, -60, 159, -1, Q, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState());
        for (int u = 0; u <= 159; u++) {
            for (int v = -60; v <= -1; v++) {
                set(u, Q, v, pave(u, v));
            }
        }
        // ligne de sécurité jaune au ras du quai
        for (int u = 0; u <= 159; u++) {
            set(u, Q, -2, Blocks.YELLOW_CONCRETE);
        }
        // route de service : chaussée sombre, pointillés blancs, passages zébrés au pied des jetées
        for (int u = 0; u <= 159; u++) {
            for (int v = -32; v <= -27; v++) {
                set(u, Q, v, hash(u, 1, v) < 85 ? Blocks.GRAY_CONCRETE : Blocks.BLACKSTONE);
            }
            set(u, Q, -33, Blocks.LIGHT_GRAY_CONCRETE);
            set(u, Q, -26, Blocks.LIGHT_GRAY_CONCRETE);
            if (u % 6 < 3) {
                set(u, Q, -30, Blocks.WHITE_CONCRETE);
            }
        }
        for (int j : JETTIES) {
            for (int u = j; u <= j + 7; u += 2) {
                fill(u, Q, -32, u, Q, -27, Blocks.WHITE_CONCRETE);
            }
        }
        // places de stationnement des camions de ravitaillement
        for (int u = 0; u <= 15; u += 5) {
            fill(u, Q, -24, u, Q, -12, Blocks.WHITE_CONCRETE);
        }
        fill(0, Q, -12, 15, Q, -12, Blocks.WHITE_CONCRETE);
        float land = r.yaw(0, -1);
        for (int u : new int[]{3, 8}) {
            int[] p = r.d(u, -18);
            r.b.vehicle(p[0], Q + 1, p[1], VehicleEntity.Type.ARMORED_TRUCK, land);
        }
        int[] p = r.d(13, -18);
        r.b.vehicle(p[0], Q + 1, p[1], VehicleEntity.Type.JEEP, land);
    }

    /** Bandes jaunes et noires des zones dangereuses. */
    private Block hazard(int k) {
        return Math.floorMod(k, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE;
    }

    // ------------------------------------------------------------------ front de quai et enrochements
    private void quayFront() {
        for (int u = 0; u <= 159; u++) {
            // bordure du quai en surplomb, défenses noires à la ligne de flottaison
            fill(u, -2, -1, u, 1, -1, hash(u, 3, 0) < 60 ? Blocks.STONE_BRICKS : Blocks.CRACKED_STONE_BRICKS);
            set(u, Q, 0, Blocks.POLISHED_ANDESITE);
            stairTop(Blocks.STONE_BRICK_STAIRS, u, 1, 0, 0, -1);
            if (u % 4 == 1) {
                set(u, 0, 0, Blocks.BLACK_CONCRETE);
                set(u, 1, 0, Blocks.BLACK_WOOL);
            }
            if (u % 8 == 4) {
                prop("bollard_rope", u, Q + 1, -1, 0, 1);
            }
        }
        for (int u = 6; u <= 159; u += 10) {                                 // caissons cylindriques
            if (u < 122 || u > 154) {
                pile(u, 1, 0, Blocks.STONE_BRICKS);
            }
        }
        // enrochements le long des flancs et aux extrémités du quai
        for (int k = 1; k <= 7; k++) {
            int top = Q - (k + 1) / 2;
            for (int v = -34; v <= 3; v++) {
                for (int u : new int[]{-k, 159 + k}) {
                    if (wet(u, Q - 1, v)) {
                        r.pillar(u, v, top + (hash(u, 2, v) < 30 ? 1 : 0), rubble(u, top, v).defaultBlockState());
                    }
                }
            }
        }
        for (int v = 1; v <= 5; v++) {
            for (int u = -5; u <= 164; u++) {
                if ((u <= 13 || u >= 156) && wet(u, 0, v)) {
                    r.pillar(u, v, 1 - v / 2 + (hash(u, 4, v) < 35 ? 1 : 0), rubble(u, 0, v).defaultBlockState());
                }
            }
        }
    }

    // ------------------------------------------------------------------ jetées
    private static final String[][] GLYPHS = {
            {"111", "101", "101", "111", "011"},   // Q
            {"101", "101", "101", "101", "111"},   // U
            {"111", "101", "111", "101", "101"},   // A
            {"111", "010", "010", "010", "111"},   // I
            {"000", "000", "000", "000", "000"},
            {"111", "101", "101", "101", "111"},   // 0
            {"010", "110", "010", "010", "111"},   // 1
            {"111", "001", "111", "100", "111"},   // 2
            {"111", "001", "111", "001", "111"},   // 3
    };

    /** « QUAI 0n » peint sur la jetée, lisible depuis le ciel (colonnes vers le large, lignes vers u décroissant). */
    private void quayNumber(int u0, int v0, int n) {
        int[] text = {0, 1, 2, 3, 4, 5, 5 + n};
        for (int k = 0; k < text.length; k++) {
            for (int row = 0; row < 5; row++) {
                for (int col = 0; col < 3; col++) {
                    if (GLYPHS[text[k]][row].charAt(col) == '1') {
                        set(u0 + 5 - row, Q, v0 + k * 4 + col, Blocks.YELLOW_CONCRETE);
                    }
                }
            }
        }
    }

    private void jetties() {
        MountedGunEntity.Kind mg = soviet ? MountedGunEntity.Kind.DSHK : MountedGunEntity.Kind.M2;
        float sea = r.yaw(0, 1);
        for (int n = 0; n < JETTIES.length; n++) {
            int u0 = JETTIES[n], u1 = u0 + 7;
            for (int u = u0; u <= u1; u++) {
                for (int v = 1; v <= 80; v++) {
                    boolean edge = u == u0 || u == u1;
                    set(u, Q, v, edge ? Blocks.YELLOW_CONCRETE
                            : hash(u, 5, v) < 55 ? Blocks.GRAY_CONCRETE : hash(u, 6, v) < 60 ? Blocks.ANDESITE : Blocks.POLISHED_ANDESITE);
                    set(u, 1, v, edge ? Blocks.STONE_BRICKS : Blocks.SMOOTH_STONE);
                }
            }
            for (int v = 8; v <= 80; v += 9) {
                pile(u0 + 1, v, 0, Blocks.STONE_BRICKS);
                pile(u1 - 1, v, 0, Blocks.STONE_BRICKS);
                fill(u0 + 2, 0, v, u1 - 2, 0, v, Blocks.STRIPPED_DARK_OAK_WOOD);
            }
            for (int v = 3; v <= 80; v += 3) {                               // défenses en caoutchouc
                for (int u : new int[]{u0 - 1, u1 + 1}) {
                    set(u, 1, v, Blocks.BLACK_WOOL);
                    set(u, 0, v, Blocks.BLACK_CONCRETE);
                }
            }
            for (int v = 6; v <= 76; v += 10) {                              // bittes d'amarrage et cordages
                prop("bollard_rope", u0, Q + 1, v, -1, 0);
                prop("bollard_rope", u1, Q + 1, v, 1, 0);
            }
            for (int v = 14; v <= 74; v += 15) {                             // échelles jusqu'à l'eau
                for (int[] s : new int[][]{{u0, -1}, {u1, 1}}) {
                    fill(s[0], -2, v, s[0], 1, v, Blocks.STONE_BRICKS);
                    for (int y = -2; y <= Q; y++) {
                        set(s[0] + s[1], y, v, Blocks.LADDER.defaultBlockState().setValue(LadderBlock.FACING, dir(s[1], 0)));
                    }
                }
            }
            for (int v : new int[]{12, 56}) {                                // bornes électriques de quai
                set(u1 - 1, Q + 1, v, Blocks.IRON_BLOCK);
                set(u1 - 1, Q + 2, v, Blocks.REDSTONE_LAMP);
            }
            for (int v = 2; v <= 72; v++) {                                  // conduite de carburant (avec vannes)
                set(u0 + 6, Q + 1, v, v % 18 == 9 ? B.facing(deco("giant_valve"), dir(-1, 0))
                        : B.slab(Blocks.BLACKSTONE_SLAB, false));
            }
            prop("jp8_fuel_drums", u0 + 1, Q + 1, 70, 1, 0);
            prop("crate_stack", u0 + 1, Q + 1, 66, 1, 0);
            quayNumber(u0, 22, n + 1);
            set(u0 + 3, Q + 1, 80, Blocks.LANTERN);
            r.turret(u0 + 3, Q + 1, 77, mg, sea, f);
        }
    }

    // ------------------------------------------------------------------ digue et phares
    private void breakwater() {
        // deux bras en ligne brisée, chenal d'accès au milieu (u 58 à 104)
        int[][] left = {{-4, 92}, {20, 106}, {56, 108}}, right = {{106, 108}, {142, 106}, {164, 92}};
        for (int[][] arm : new int[][][]{left, right}) {
            for (int s = 0; s < arm.length - 1; s++) {
                int u0 = arm[s][0], u1 = arm[s + 1][0];
                for (int u = u0; u <= u1; u++) {
                    int c = arm[s][1] + (int) Math.round((u - u0) / (double) (u1 - u0) * (arm[s + 1][1] - arm[s][1]));
                    for (int dv = -4; dv <= 4; dv++) {
                        int top = 3 - Math.max(0, Math.abs(dv) - 1) - (hash(u, 8, c + dv) < 25 ? 1 : 0);
                        Block b = Math.abs(dv) <= 1 ? Blocks.LIGHT_GRAY_CONCRETE : hash(u, dv, c) < 30 ? Blocks.GRAY_CONCRETE : rubble(u, dv, c);
                        r.pillar(u, c + dv, Math.abs(dv) <= 1 ? 2 : top, b.defaultBlockState());
                    }
                }
            }
        }
        lighthouse(56, 108, Blocks.GREEN_CONCRETE, Blocks.LIME_STAINED_GLASS);   // bâbord : feu vert
        lighthouse(106, 108, Blocks.RED_CONCRETE, Blocks.RED_STAINED_GLASS);     // tribord : feu rouge
        for (int u : new int[]{62, 100}) {                                        // bouées du chenal
            set(u, 0, 112, Blocks.BARREL);
            prop("buoy", u, 1, 112, 0, 1);
        }
    }

    private void lighthouse(int cu, int cv, Block color, Block glass) {
        for (int y = 3; y <= 13; y++) {
            Block b = y % 4 == 1 ? Blocks.WHITE_CONCRETE : color;
            for (int du = -2; du <= 2; du++) {
                for (int dv = -2; dv <= 2; dv++) {
                    int ring = Math.abs(du) + Math.abs(dv);
                    if (ring <= (y < 7 ? 3 : 2)) {
                        set(cu + du, y, cv + dv, b);
                    }
                }
            }
        }
        for (int du = -2; du <= 2; du++) {
            for (int dv = -2; dv <= 2; dv++) {
                if (Math.abs(du) + Math.abs(dv) <= 3) {
                    set(cu + du, 14, cv + dv, Blocks.SMOOTH_STONE);
                    if (Math.abs(du) + Math.abs(dv) == 3) {
                        set(cu + du, 15, cv + dv, Blocks.IRON_BARS);
                    }
                }
            }
        }
        for (int du = -1; du <= 1; du++) {
            for (int dv = -1; dv <= 1; dv++) {
                set(cu + du, 15, cv + dv, glass);
                set(cu + du, 16, cv + dv, glass);
                set(cu + du, 17, cv + dv, color);
            }
        }
        set(cu, 15, cv, Blocks.SEA_LANTERN);
        set(cu, 16, cv, Blocks.SEA_LANTERN);
        prop("lighthouse_lamp", cu, 18, cv, 0, 1);
    }

    // ------------------------------------------------------------------ hangar voûté sur la cale sèche
    private static final int HU0 = 122, HU1 = 154, HV0 = -52, HV1 = -2, HC = 138;

    private static int vault(int u) {
        double x = (u - HC) / 16.6;
        return 12 + (int) Math.round(10 * Math.sqrt(Math.max(0, 1 - x * x)));
    }

    private void hangar() {
        // cale : bassin maçonné, eau profonde ouverte sur le port
        fill(128, -12, -50, 148, Q, 1, Blocks.STONE_BRICKS);
        fill(130, -10, -48, 146, -1, 1, Blocks.WATER);
        fill(130, 0, -48, 146, Q, 1, Blocks.AIR);
        for (int u = HU0; u <= HU1; u++) {
            for (int v = HV0; v <= HV1; v++) {
                if (u < 130 || u > 146 || v < -48) {
                    set(u, Q, v, hash(u, 9, v) < 60 ? Blocks.SMOOTH_STONE : Blocks.POLISHED_ANDESITE);
                }
            }
        }
        for (int v = -48; v <= HV1; v++) {                                   // margelle jaune et noire
            set(129, Q, v, hazard(v));
            set(147, Q, v, hazard(v));
        }
        for (int u = 129; u <= 147; u++) {
            set(u, Q, -49, hazard(u));
        }
        // longs pans : socle, mur, verrières hautes et grilles d'aération
        for (int v = HV0; v <= HV1; v++) {
            for (int u : new int[]{HU0, HU1}) {
                for (int y = 3; y <= vault(u); y++) {
                    Block b = y == 3 ? Blocks.CRACKED_STONE_BRICKS : y == 11 ? trim : wallMix(u, y, v);
                    int bay = Math.floorMod(v - HV0, 6);
                    if (y >= 8 && y <= 10 && bay >= 2 && bay <= 4) {
                        b = Blocks.LIGHT_BLUE_STAINED_GLASS;
                    } else if (y >= 4 && y <= 5 && bay == 3) {
                        b = Blocks.IRON_BARS;
                    }
                    set(u, y, v, b);
                }
            }
        }
        // contreforts inclinés tous les 6 blocs
        for (int v = HV0; v <= HV1; v += 6) {
            for (int[] s : new int[][]{{HU0, -1}, {HU1, 1}}) {
                int u = s[0] + s[1];
                fill(u, 3, v, u, 11, v, Blocks.GRAY_CONCRETE);
                stair(Blocks.STONE_BRICK_STAIRS, u, 12, v, -s[1], 0);
                fill(u + s[1], 3, v, u + s[1], 5, v, Blocks.GRAY_CONCRETE);
                stair(Blocks.STONE_BRICK_STAIRS, u + s[1], 6, v, -s[1], 0);
            }
        }
        // toiture en voûte de tôle ondulée, verrières et faîtage technique
        for (int u = HU0; u <= HU1; u++) {
            int y = vault(u);
            int low = Math.min(y, Math.min(u > HU0 ? vault(u - 1) + 1 : y, u < HU1 ? vault(u + 1) + 1 : y));
            int d = Math.abs(u - HC);
            for (int v = HV0; v <= HV1; v++) {
                boolean skylight = d >= 4 && d <= 7 && Math.floorMod(v - HV0, 8) >= 2 && Math.floorMod(v - HV0, 8) <= 5;
                for (int k = low; k <= y; k++) {
                    set(u, k, v, skylight ? Blocks.GLASS : Math.floorMod(v, 4) < 2 ? roofA : roofB);
                }
            }
        }
        for (int v = HV0 + 3; v < HV1; v += 6) {                             // fermes métalliques et lampes
            for (int u = HU0 + 1; u < HU1; u++) {
                if (Math.abs(u - HC) < 4 || Math.abs(u - HC) > 7) {
                    set(u, vault(u) - 1, v, Blocks.IRON_BARS);
                }
            }
            for (int u : new int[]{HC - 10, HC, HC + 10}) {
                set(u, vault(u) - 2, v, Blocks.SEA_LANTERN);
            }
        }
        for (int v = HV0 + 4; v < HV1 - 2; v += 10) {
            fill(HC - 1, 23, v, HC + 1, 23, v + 2, Blocks.IRON_BLOCK);
            prop("vent_fan", HC, 24, v + 1, 0, 1);
        }
        // pignons : fond fermé et vitré, façade à grande porte coulissante à moitié ouverte
        for (int u = HU0; u <= HU1; u++) {
            for (int y = 3; y <= vault(u); y++) {
                boolean glassBack = y >= 14 && y <= 18 && Math.floorMod(u - HU0, 5) != 0;
                set(u, y, HV0, glassBack ? Blocks.LIGHT_BLUE_STAINED_GLASS : y == 11 ? trim : wallMix(u, y, HV0));
                Block front = y == 12 || y == 13 ? hazard(u + y)
                        : y >= 15 && y <= 18 && Math.floorMod(u - HU0, 4) != 0 ? Blocks.LIGHT_BLUE_STAINED_GLASS : wallMix(u, y, HV1);
                if (u >= 127 && u <= 149 && y <= 11) {
                    front = Blocks.AIR;
                }
                set(u, y, HV1, front);
            }
        }
        for (int[] leaf : new int[][]{{127, 133}, {143, 149}}) {             // les deux vantaux, devant la façade
            for (int u = leaf[0]; u <= leaf[1]; u++) {
                for (int y = 3; y <= 11; y++) {
                    boolean edge = u == (leaf[0] < HC ? leaf[1] : leaf[0]);
                    set(u, y, HV1 + 1, edge ? hazard(y) : (u - leaf[0]) % 3 == 0 ? Blocks.IRON_BLOCK : Blocks.GRAY_CONCRETE);
                }
            }
        }
        for (int u = 124; u <= 152; u++) {
            set(u, 12, HV1 + 1, Blocks.POLISHED_BLACKSTONE_SLAB);            // rail de la porte
        }
        // passerelles d'inspection à +6, garde-corps, escaliers
        for (int[] g : new int[][]{{123, 125, 126}, {151, 153, 150}}) {
            fill(g[0], 8, HV0 + 1, g[1], 8, HV1 - 1, Blocks.IRON_BLOCK);
            railV(g[2] == 126 ? 125 : 151, 9, HV0 + 8, HV1 - 1);
            for (int v = HV0 + 6; v <= HV1 - 6; v += 12) {
                fill(g[2] == 126 ? 125 : 151, 3, v, g[2] == 126 ? 125 : 151, 7, v, Blocks.IRON_BARS);
            }
            int su = g[2] == 126 ? 124 : 152;
            for (int k = 0; k < 6; k++) {                                    // escalier du fond
                int v = HV0 + 7 - k;
                stair(Blocks.STONE_BRICK_STAIRS, su, 3 + k, v, 0, -1);
                fill(su, 9, v, su, 11, v, Blocks.AIR);
                if (k < 5) {
                    set(su, 8, v, Blocks.AIR);
                }
                if (k > 0) {
                    fill(su, 3, v, su, 2 + k, v, Blocks.STONE_BRICKS);
                }
            }
        }
        // pont roulant jaune et son treuil avec une pièce de moteur
        for (int v = HV0 + 1; v <= HV1 - 1; v++) {
            set(124, 15, v, Blocks.YELLOW_CONCRETE);
            set(152, 15, v, Blocks.YELLOW_CONCRETE);
        }
        fill(124, 15, -34, 152, 15, -33, Blocks.YELLOW_CONCRETE);
        fill(133, 14, -34, 135, 14, -33, Blocks.BLACK_CONCRETE);
        fill(134, 9, -34, 134, 13, -34, Blocks.CHAIN);
        fill(133, 7, -35, 135, 8, -33, Blocks.IRON_BLOCK);
        set(134, 8, -36, Blocks.PISTON);
        prop("chain_hoist", 144, 14, -34, 0, 1);
        // ateliers le long des deux quais intérieurs
        String[] left = {"industrial_workbench", "toolbox", "repair_bench", "toolbox", "crate_stack", "oil_drum", "ammo_crate_stack", "site_generator"};
        String[] right = {"weapon_locker", "weapon_locker", "industrial_workbench", "ammo_crate_stack", "ammo_crates_us", "jp8_fuel_drums", "crate_stack", "wooden_pallet"};
        for (int k = 0; k < left.length; k++) {
            prop(left[k], 123, 3, -38 + k * 4, 1, 0);
            prop(right[k], 153, 3, -38 + k * 4, -1, 0);
        }
        prop("forklift", 126, 3, -8, 0, -1);
        prop("forklift", 150, 3, -16, 0, 1);
        r.chest(123, 3, -42, "naval_depot");
        // sous-marin de 114 m (échelle 1:1) : trop long pour l'abri, mouillé au large
        r.anchored(HC, -24, -30, 220, soviet ? MilType.BUYAN : MilType.VIRGINIA, r.yaw(0, 1), f, 3, 80, 70);
    }

    // ------------------------------------------------------------------ parc à carburant
    private static final int[] TANKS = {66, 80, 94};
    private static final int TV = -46, TR = 5, TTOP = 14;

    private void fuelDepot() {
        // cuvette de rétention : sol de gravier, muret à bandes d'alerte
        for (int u = 58; u <= 102; u++) {
            for (int v = -54; v <= -37; v++) {
                set(u, Q, v, hash(u, 10, v) < 70 ? Blocks.GRAVEL : Blocks.ANDESITE);
            }
        }
        for (int u = 58; u <= 102; u++) {
            for (int v : new int[]{-54, -37}) {
                set(u, 3, v, Blocks.STONE_BRICKS);
                set(u, 4, v, B.slab(u % 6 < 3 ? Blocks.POLISHED_BLACKSTONE_SLAB : Blocks.SMOOTH_STONE_SLAB, false));
            }
        }
        for (int v = -53; v <= -38; v++) {
            for (int u : new int[]{58, 102}) {
                set(u, 3, v, Blocks.STONE_BRICKS);
                set(u, 4, v, Blocks.SMOOTH_STONE_SLAB);
            }
        }
        for (int i = 0; i < TANKS.length; i++) {
            tank(TANKS[i]);
            fill(TANKS[i], 3, TV + TR + 1, TANKS[i], 3, TV + TR + 1, i == 0 ? Blocks.BLACK_CONCRETE : i == 1 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE);
            prop("giant_valve", TANKS[i], 4, TV + TR + 1, 0, 1);
        }
        for (int i = 0; i < TANKS.length - 1; i++) {                         // passerelles entre les sommets
            for (int u = TANKS[i] + TR; u <= TANKS[i + 1] - TR; u++) {
                set(u, TTOP, TV, Blocks.IRON_TRAPDOOR);
                set(u, TTOP, TV + 1, Blocks.IRON_TRAPDOOR);
                set(u, TTOP + 1, TV - 1, bars(true, false));
                set(u, TTOP + 1, TV + 2, bars(true, false));
                set(u, TTOP, TV - 1, Blocks.IRON_BLOCK);
                set(u, TTOP, TV + 2, Blocks.IRON_BLOCK);
            }
        }
        // réseaux de tuyaux : noir (pétrole), jaune (gaz), rouge (incendie)
        Block[] pipes = {Blocks.BLACKSTONE_SLAB, Blocks.BAMBOO_SLAB, Blocks.RED_NETHER_BRICK_SLAB};
        for (int k = 0; k < 3; k++) {
            int v = -36 + k;
            for (int u = 24; u <= 118; u++) {
                set(u, 3, v, B.slab(pipes[k], false));
            }
            for (int j : JETTIES) {                                          // descente vers les jetées, sous la route
                for (int w = v; w <= -2; w++) {
                    set(j + 1 + k, Q, w, k == 0 ? Blocks.BLACK_CONCRETE : k == 1 ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE);
                }
                prop("giant_valve", j + 1 + k, 3, -6 - k, 0, 1);
            }
        }
        prop("pipe_run", 104, 3, -37, 1, 0);
        prop("fire_extinguisher", 57, 3, -40, -1, 0);
    }

    private void tank(int cu) {
        for (int du = -TR; du <= TR; du++) {
            for (int dv = -TR; dv <= TR; dv++) {
                double d = Math.sqrt(du * du + dv * dv);
                if (d > TR + 0.3) {
                    continue;
                }
                boolean shell = d > TR - 0.8;
                for (int y = 3; y < TTOP; y++) {
                    Block b = y == 3 || y == 8 || y == TTOP - 1 ? Blocks.GRAY_CONCRETE
                            : y == 11 ? trim : hash(cu + du, y, dv) < 82 ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
                    set(cu + du, y, TV + dv, shell ? b : Blocks.AIR);
                }
                set(cu + du, TTOP, TV + dv, d > TR - 1.8 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SMOOTH_STONE);
                if (shell) {
                    set(cu + du, TTOP + 1, TV + dv, Math.abs(du) == TR || Math.abs(dv) == TR ? bars(Math.abs(dv) == TR, Math.abs(du) == TR)
                            : Blocks.IRON_BARS.defaultBlockState());
                }
            }
        }
        set(cu, TTOP + 1, TV, Blocks.IRON_TRAPDOOR);
        // escalier en colimaçon : une marche par case de l'anneau extérieur, garde-corps à chaque marche
        List<int[]> ring = new ArrayList<>();
        for (int du = -TR - 1; du <= TR + 1; du++) {
            for (int dv = -TR - 1; dv <= TR + 1; dv++) {
                double d = Math.sqrt(du * du + dv * dv);
                if (d > TR + 0.3 && d <= TR + 1.4) {
                    ring.add(new int[]{du, dv});
                }
            }
        }
        ring.sort((a, b) -> Double.compare(Math.atan2(a[0], a[1]), Math.atan2(b[0], b[1])));
        for (int k = 0; k <= TTOP - 3; k++) {
            int[] c = ring.get(k % ring.size()), next = ring.get((k + 1) % ring.size());
            int du = next[0] - c[0], dv = next[1] - c[1];
            stair(Blocks.STONE_BRICK_STAIRS, cu + c[0], 3 + k, TV + c[1], Math.abs(du) >= Math.abs(dv) ? Integer.signum(du) : 0,
                    Math.abs(du) >= Math.abs(dv) ? 0 : Integer.signum(dv));
            if (k % 3 == 2) {
                fill(cu + c[0], 3, TV + c[1], cu + c[0], 2 + k, TV + c[1], Blocks.IRON_BARS);
            }
            fill(cu + c[0], 4 + k, TV + c[1], cu + c[0], 6 + k, TV + c[1], Blocks.AIR);
        }
    }

    private void pumpStation() {
        // local vitré au toit technique, dans un enclos grillagé
        for (int u = 104; u <= 120; u++) {
            set(u, 3, -54, bars(true, false));
            set(u, 3, -38, u >= 111 && u <= 113 ? Blocks.AIR.defaultBlockState() : bars(true, false));
        }
        railV(104, 3, -53, -39);
        railV(120, 3, -53, -39);
        for (int u = 106; u <= 118; u++) {
            for (int v = -52; v <= -42; v++) {
                boolean edge = u == 106 || u == 118 || v == -52 || v == -42;
                boolean post = (u - 106) % 4 == 0 && (v == -52 || v == -42) || (v + 52) % 5 == 0 && (u == 106 || u == 118);
                for (int y = 3; y <= 7; y++) {
                    if (edge) {
                        set(u, y, v, post ? trim : y == 3 ? Blocks.CRACKED_STONE_BRICKS : y >= 5 && y <= 6 ? Blocks.GLASS : wallMix(u, y, v));
                    } else {
                        set(u, y, v, Blocks.AIR);
                    }
                }
                set(u, Q, v, Blocks.POLISHED_ANDESITE);
                set(u, 8, v, Blocks.GRAY_CONCRETE);
                if (edge) {
                    set(u, 9, v, Blocks.STONE_BRICK_SLAB);
                }
            }
        }
        fill(111, 3, -42, 113, 5, -42, Blocks.AIR);
        for (int u : new int[]{108, 112, 116}) {                             // cuves de filtrage
            fill(u, 3, -50, u, 5, -49, Blocks.IRON_BLOCK);
            set(u, 6, -50, Blocks.BREWING_STAND);
        }
        prop("site_generator", 108, 3, -45, 0, 1);
        prop("emergency_generator", 116, 3, -45, 0, 1);
        prop("switchboard", 117, 3, -48, -1, 0);
        set(110, 3, -44, ModBlocks.KEROSENE_TANK.get());
        set(114, 3, -44, ModBlocks.AVIATION_AMMO_CRATE.get());
        prop("ac_unit", 109, 9, -49, 0, 1);
        prop("vent_fan", 115, 9, -46, 0, 1);
        fill(117, 9, -51, 117, 12, -51, Blocks.BRICKS);                      // cheminée
        for (int u : new int[]{30, 70, 110}) {
            set(u, 3, -4, ModBlocks.KEROSENE_TANK.get());
            set(u + 2, 3, -4, ModBlocks.AVIATION_AMMO_CRATE.get());
        }
    }

    // ------------------------------------------------------------------ capitainerie (tour de contrôle portuaire)
    private static final int CU = 51, CV = -17;

    /** Octogone : distance « à pans coupés » au centre. */
    private static double oct(int du, int dv) {
        return Math.max(Math.max(Math.abs(du), Math.abs(dv)), (Math.abs(du) + Math.abs(dv)) / 1.45);
    }

    private void octRing(int radius, int y, Block b, boolean fill) {
        for (int du = -radius; du <= radius; du++) {
            for (int dv = -radius; dv <= radius; dv++) {
                double o = oct(du, dv);
                if (o <= radius + 0.2 && (fill || o > radius - 0.8)) {
                    set(CU + du, y, CV + dv, b);
                }
            }
        }
    }

    private void tower() {
        // socle incliné, fût à fentes vitrées, contreforts
        for (int y = 3; y <= 27; y++) {
            int radius = y <= 4 ? 6 : y <= 6 ? 5 : 4;
            octRing(radius, y, Blocks.AIR, true);
            Block b = y <= 6 ? (y % 2 == 0 ? Blocks.STONE_BRICKS : Blocks.ANDESITE) : y == 17 ? trim : y % 7 == 0 ? Blocks.GRAY_CONCRETE : wall2;
            octRing(radius, y, b, false);
            if (y > 7 && y % 4 < 2) {
                for (int[] w : new int[][]{{4, 0}, {-4, 0}, {0, 4}, {0, -4}}) {
                    set(CU + w[0], y, CV + w[1], Blocks.GLASS);
                }
            }
        }
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}}) {
            for (int k = 0; k < 2; k++) {
                int d = 6 - k;
                fill(CU + s[0] * d, 3, CV + s[1] * d, CU + s[0] * d, 6 + k * 3, CV + s[1] * d, Blocks.GRAY_CONCRETE);
                stair(Blocks.STONE_BRICK_STAIRS, CU + s[0] * d, 7 + k * 3, CV + s[1] * d, -s[0], -s[1]);
            }
        }
        // porte côté terre avec auvent
        fill(CU, 3, CV - 6, CU, 5, CV - 4, Blocks.AIR);
        for (int du = -1; du <= 1; du++) {
            set(CU + du, 6, CV - 7, Blocks.STONE_BRICK_SLAB);
        }
        // escalier en colimaçon (demi-dalles) autour d'un noyau, éclairé
        int[][] turn = {{2, 0}, {2, 2}, {0, 2}, {-2, 2}, {-2, 0}, {-2, -2}, {0, -2}, {2, -2}};
        fill(CU, 3, CV, CU, 27, CV, Blocks.GRAY_CONCRETE);
        for (int k = 0; k < 52; k++) {
            int y = 3 + k / 2;
            int[] c = turn[k % 8], next = turn[(k + 1) % 8];
            BlockState step = B.slab(Blocks.SMOOTH_STONE_SLAB, k % 2 == 1);
            set(CU + c[0], y, CV + c[1], step);
            set(CU + (c[0] + next[0]) / 2, y, CV + (c[1] + next[1]) / 2, step);
            set(CU + c[0] / 2, y, CV + c[1] / 2, step);
        }
        for (int y = 6; y <= 26; y += 4) {
            set(CU, y, CV, Blocks.SEA_LANTERN);
        }
        // plateau en porte-à-faux et cabine vitrée à 270°
        for (int du = -6; du <= 6; du++) {
            for (int dv = -6; dv <= 6; dv++) {
                double o = oct(du, dv);
                if (o <= 6.2 && o > 5.0) {
                    stairTop(Blocks.STONE_BRICK_STAIRS, CU + du, 27, CV + dv, -Integer.signum(du), Math.abs(du) >= 5 ? 0 : -Integer.signum(dv));
                }
            }
        }
        octRing(7, 28, Blocks.GRAY_CONCRETE, true);
        for (int y = 29; y <= 32; y++) {
            octRing(6, y, Blocks.AIR, true);
            for (int du = -6; du <= 6; du++) {
                for (int dv = -6; dv <= 6; dv++) {
                    double o = oct(du, dv);
                    if (o <= 6.2 && o > 5.2) {
                        boolean back = dv <= -5;
                        boolean post = Math.abs(du) == Math.abs(dv) || du == 0 && dv < 0;
                        set(CU + du, y, CV + dv, back || post ? (Block) wall2 : Blocks.LIGHT_BLUE_STAINED_GLASS);
                    }
                }
            }
        }
        fill(CU - 2, 28, CV + 1, CU - 2, 28, CV + 2, Blocks.AIR);            // trémie de l'escalier
        fill(CU + 2, 28, CV - 2, CU + 2, 28, CV, Blocks.AIR);
        set(CU + 2, 28, CV - 2, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        octRing(7, 33, Blocks.GRAY_CONCRETE, true);
        octRing(5, 34, roofB, true);
        for (int du = -7; du <= 7; du++) {
            for (int dv = -7; dv <= 7; dv++) {
                double o = oct(du, dv);
                if (o <= 7.2 && o > 6.2) {
                    set(CU + du, 34, CV + dv, Blocks.IRON_BARS);
                }
            }
        }
        for (int[] l : new int[][]{{3, 3}, {-3, -3}, {3, -3}, {-3, 3}}) {
            set(CU + l[0], 32, CV + l[1], Blocks.SEA_LANTERN);
        }
        // consoles radar, table à cartes
        prop("radio_console_us", CU - 2, 29, CV + 4, 0, -1);
        prop("situation_map", CU + 4, 29, CV + 1, -1, 0);
        prop("map_board", CU - 4, 29, CV - 1, 1, 0);
        prop("frequency_map", CU + 2, 29, CV + 4, 0, -1);
        prop("field_table", CU, 29, CV + 3, 0, -1);
        set(CU + 4, 29, CV - 2, Blocks.CARTOGRAPHY_TABLE);
        set(CU - 4, 29, CV + 2, Blocks.LECTERN);
        // toiture : mât radar, antennes, projecteur orientable, feu d'obstacle rouge
        fill(CU, 35, CV, CU, 40, CV, Blocks.IRON_BARS);
        set(CU, 41, CV, Blocks.REDSTONE_BLOCK);
        set(CU, 42, CV, Blocks.REDSTONE_TORCH);
        set(CU + 2, 35, CV, Blocks.IRON_BLOCK);
        set(CU + 2, 36, CV, ModBlocks.ROTATING_RADAR.get());
        prop("aa_searchlight", CU - 3, 35, CV + 2, 0, 1);
        prop("radar_dish", CU - 2, 35, CV - 3, 0, -1);
        set(CU + 3, 35, CV + 3, Blocks.LIGHTNING_ROD);
        set(CU + 3, 35, CV - 3, Blocks.LIGHTNING_ROD);
        r.bot(CU + 3, 29, CV + 2, f, BotRole.OFFICER, 3);
    }

    // ------------------------------------------------------------------ bâtiment logistique en L
    private static boolean inL(int u, int v) {
        boolean a = u >= 4 && u <= 34 && v >= -58 && v <= -47;
        boolean b = u >= 4 && u <= 16 && v >= -47 && v <= -36;
        return a || b;
    }

    private static boolean lEdge(int u, int v) {
        return inL(u, v) && (!inL(u - 1, v) || !inL(u + 1, v) || !inL(u, v - 1) || !inL(u, v + 1));
    }

    /** Angle sortant du L : case coupée à 45°. */
    private static boolean lCorner(int u, int v) {
        boolean uOut = !inL(u - 1, v) || !inL(u + 1, v), vOut = !inL(u, v - 1) || !inL(u, v + 1);
        return inL(u, v) && uOut && vOut;
    }

    private void logistics() {
        int[] floors = {Q, 7, 12};
        for (int u = 3; u <= 35; u++) {
            for (int v = -59; v <= -35; v++) {
                if (!inL(u, v)) {
                    continue;
                }
                boolean edge = lEdge(u, v), corner = lCorner(u, v);
                for (int y : floors) {
                    set(u, y, v, y == Q ? Blocks.POLISHED_ANDESITE : Blocks.SPRUCE_PLANKS);
                }
                for (int y = 3; y <= 16; y++) {
                    if (y == 7 || y == 12) {
                        if (edge) {
                            set(u, y, v, corner ? Blocks.AIR : trim);
                        }
                        continue;
                    }
                    Block b = Blocks.AIR;
                    if (edge && !corner) {
                        boolean alongU = !inL(u, v - 1) || !inL(u, v + 1);
                        int k = Math.floorMod(alongU ? u - 4 : v + 58, 6);
                        int level = (y - 3) % 5;
                        b = k >= 2 && k <= 3 && level >= 1 && level <= 2 ? Blocks.GLASS : wallMix(u, y, v);
                        if (y == 3 && b != Blocks.GLASS) {
                            b = Blocks.CRACKED_STONE_BRICKS;
                        }
                    }
                    set(u, y, v, b);
                }
                set(u, 17, v, roofB);
                if (edge) {
                    set(u, 18, v, Blocks.STONE_BRICK_WALL);
                }
            }
        }
        // pans coupés : pilier en retrait aux angles
        for (int[] c : new int[][]{{5, -57}, {33, -57}, {33, -48}, {5, -37}, {15, -37}}) {
            fill(c[0], 3, c[1], c[0], 16, c[1], Blocks.GRAY_CONCRETE);
        }
        // piliers en saillie tous les 6 blocs, appuis de fenêtres et climatiseurs
        for (int u = 4; u <= 34; u += 6) {
            fill(u, 3, -59, u, 16, -59, Blocks.GRAY_CONCRETE);
            stair(Blocks.STONE_BRICK_STAIRS, u, 17, -59, 0, 1);
            if (u >= 16) {
                fill(u, 3, -46, u, 10, -46, Blocks.GRAY_CONCRETE);
            }
        }
        for (int v = -58; v <= -36; v += 6) {
            fill(3, 3, v, 3, 16, v, Blocks.GRAY_CONCRETE);
            stair(Blocks.STONE_BRICK_STAIRS, 3, 17, v, 1, 0);
        }
        for (int u = 6; u <= 30; u += 6) {
            for (int y : new int[]{8, 13}) {
                for (int du = 0; du <= 1; du++) {
                    set(u + du, y, -59, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
            if (u % 12 == 6) {
                prop("ac_unit", u + 2, 9, -59, 0, -1);
                prop("ac_unit", u + 2, 14, -59, 0, -1);
            }
        }
        // balcon de surveillance au dernier étage, face au port
        fill(18, 12, -46, 34, 12, -45, Blocks.SMOOTH_STONE);
        railU(18, 34, 13, -45);
        for (int u = 19; u <= 33; u += 7) {
            stairTop(Blocks.STONE_BRICK_STAIRS, u, 11, -46, 0, -1);
        }
        fill(25, 13, -47, 25, 14, -47, Blocks.AIR);
        // rez-de-chaussée : armurerie à porte blindée (quai arrière), garage et quai de chargement
        fill(24, 3, -47, 26, 5, -47, Blocks.AIR);
        for (int y = 3; y <= 5; y++) {
            set(23, y, -47, Blocks.IRON_BLOCK);
            set(27, y, -47, Blocks.IRON_BLOCK);
        }
        for (int u = 23; u <= 27; u++) {
            set(u, 6, -46, Blocks.STONE_BRICK_SLAB);
        }
        fill(16, 3, -45, 16, 6, -38, Blocks.AIR);                            // baie du garage, côté cour
        fill(16, 6, -45, 16, 6, -38, Blocks.GRAY_CONCRETE);
        fill(16, 7, -45, 16, 7, -38, hazard(0));
        fill(17, 3, -45, 19, 3, -38, Blocks.SMOOTH_STONE_SLAB);              // quai de chargement
        for (int v = -45; v <= -38; v++) {
            set(20, Q, v, hazard(v));
        }
        prop("forklift", 11, 3, -40, 1, 0);
        prop("tire_stack", 6, 3, -38, 1, 0);
        prop("toolbox", 6, 3, -41, 1, 0);
        prop("wooden_pallet", 18, 4, -39, 1, 0);
        int[] p = r.d(9, -44);
        r.b.vehicle(p[0], 3, p[1], VehicleEntity.Type.ARMORED_TRUCK, r.yaw(1, 0));
        // réserve de torpilles et de munitions
        for (int u = 18; u <= 32; u += 2) {
            r.chest(u, 3, -56, "naval_depot");
        }
        for (int u = 19; u <= 31; u += 4) {
            prop("ammo_crate_stack", u, 3, -51, 0, -1);
        }
        for (int u = 6; u <= 14; u += 2) {
            prop("weapon_locker", u, 3, -57, 0, 1);
        }
        // étages : dortoirs d'équipage
        String bunk = soviet ? "military_bunk_bed_soviet" : "military_bunk_bed_us";
        for (int y : new int[]{8, 13}) {
            for (int u = 8; u <= 32; u += 4) {
                prop(bunk, u, y, -57, 0, 1);
                prop("soldier_locker", u + 2, y, -57, 0, 1);
            }
            for (int u = 6; u <= 30; u += 8) {
                set(u, y + 3, -53, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            }
        }
        r.chest(6, 8, -54, "military_base");
        r.chest(6, 13, -40, "military_crate");
        // cage d'escalier extérieure, en saillie au bout de l'aile
        for (int u = 35; u <= 38; u++) {
            for (int v = -55; v <= -50; v++) {
                boolean edge = u == 38 || v == -55 || v == -50;
                for (int y = 3; y <= 19; y++) {
                    set(u, y, v, !edge ? Blocks.AIR : u == 38 && v >= -53 && v <= -52 && y % 3 != 0 ? Blocks.GLASS : wallMix(u, y, v));
                }
                set(u, 20, v, roofA);
            }
        }
        for (int y : new int[]{3, 8, 13}) {
            fill(34, y, -53, 34, y + 2, -52, Blocks.AIR);
        }
        fill(36, 3, -50, 37, 5, -50, Blocks.AIR);                            // porte en pied de cage
        fill(37, 3, -53, 37, 17, -53, Blocks.SCAFFOLDING);
        for (int y : new int[]{7, 12, 17}) {
            fill(34, y, -54, 36, y, -51, Blocks.SMOOTH_STONE);
        }
        set(37, 17, -53, Blocks.SCAFFOLDING);
        fill(34, 18, -53, 34, 19, -52, Blocks.AIR);                          // accès à la terrasse
        // terrasse technique
        for (int u : new int[]{9, 20, 28}) {
            prop("ac_unit", u, 18, -54, 0, 1);
        }
        prop("vent_fan", 14, 18, -50, 0, 1);
        prop("bunker_blower", 24, 18, -50, 0, 1);
        prop("radar_dish", 8, 18, -44, 1, 0);
        prop("field_antenna_mast", 31, 18, -55, 0, 1);
        fill(11, 18, -56, 11, 21, -56, Blocks.BRICKS);
        set(16, 18, -53, Blocks.IRON_TRAPDOOR);
        prop(soviet ? "soviet_flag_fringed" : "us_flagpole", 20, 3, -44, 0, 1);
        r.bot(15, 3, -48, f, BotRole.OFFICER, 10);
    }

    // ------------------------------------------------------------------ grues en treillis
    private void cranes() {
        crane(29, Blocks.RED_CONCRETE, Blocks.RED_TERRACOTTA);
        crane(72, Blocks.BLUE_CONCRETE, Blocks.BLUE_WOOL);
    }

    private void crane(int u0, Block box, Block rib) {
        int u1 = u0 + 10;
        // quatre pieds en treillis et leurs contreventements
        for (int[] leg : new int[][]{{u0, -11}, {u1, -11}, {u0, -3}, {u1, -3}}) {
            fill(leg[0], 3, leg[1], leg[0], 3, leg[1], Blocks.BLACK_CONCRETE);
            for (int y = 4; y <= 19; y++) {
                set(leg[0], y, leg[1], y % 3 == 0 ? Blocks.BLACK_CONCRETE : Blocks.YELLOW_CONCRETE);
            }
        }
        // ceintures en treillis (barreaux raccordés sur deux rangs : des diagonales resteraient en morceaux)
        for (int y : new int[]{9, 10, 15, 16}) {
            for (int k = 1; k < 10; k++) {
                set(u0 + k, y, -11, bars(true, false));
                set(u0 + k, y, -3, bars(true, false));
            }
            for (int k = 1; k < 8; k++) {
                set(u0, y, -11 + k, bars(false, true));
                set(u1, y, -11 + k, bars(false, true));
            }
        }
        for (int u = u0; u <= u1; u++) {
            set(u, 20, -11, Blocks.YELLOW_CONCRETE);
            set(u, 20, -3, Blocks.YELLOW_CONCRETE);
        }
        for (int v = -11; v <= -3; v++) {
            set(u0, 20, v, Blocks.YELLOW_CONCRETE);
            set(u1, 20, v, Blocks.YELLOW_CONCRETE);
        }
        // flèche : deux poutres, traverses, haubans en treillis
        for (int v = -22; v <= 17; v++) {
            for (int u : new int[]{u0 + 3, u0 + 7}) {
                set(u, 21, v, Blocks.YELLOW_CONCRETE);
                set(u, 22, v, bars(false, true));
                if (v % 4 == 0) {
                    set(u, 23, v, Blocks.YELLOW_CONCRETE);
                }
            }
            if (v % 4 == 0) {
                fill(u0 + 4, 23, v, u0 + 6, 23, v, Blocks.YELLOW_CONCRETE);
            }
        }
        for (int u : new int[]{u0 + 3, u0 + 7}) {                            // pylône et tirants
            fill(u, 23, -7, u, 28, -7, Blocks.YELLOW_CONCRETE);
            for (int k = 1; k <= 12; k++) {
                set(u, 28 - (k * 5 + 6) / 12, -7 + k * 2, Blocks.CHAIN);
                set(u, 28 - (k * 5 + 6) / 12, -7 - k, Blocks.CHAIN);
            }
        }
        fill(u0 + 3, 29, -7, u0 + 7, 29, -7, Blocks.YELLOW_CONCRETE);
        set(u0 + 5, 30, -7, Blocks.REDSTONE_LAMP);
        fill(u0 + 2, 19, -22, u0 + 8, 21, -18, Blocks.GRAY_CONCRETE);        // contrepoids
        fill(u0 + 2, 20, -22, u0 + 8, 20, -18, Blocks.BLACK_CONCRETE);
        // cabine vitrée du grutier
        fill(u0 + 8, 17, -6, u0 + 10, 17, -4, Blocks.YELLOW_CONCRETE);
        fill(u0 + 8, 18, -6, u0 + 10, 19, -4, Blocks.LIGHT_BLUE_STAINED_GLASS);
        set(u0 + 9, 18, -5, Blocks.AIR);
        fill(u0 + 8, 20, -6, u0 + 10, 20, -4, Blocks.YELLOW_CONCRETE);
        // chariot, câbles et conteneur en plein levage au-dessus de l'eau
        fill(u0 + 3, 20, 7, u0 + 7, 20, 9, Blocks.IRON_BLOCK);
        for (int u : new int[]{u0 + 3, u0 + 7}) {
            fill(u, 12, 8, u, 19, 8, Blocks.CHAIN);
        }
        container(u0 + 2, 9, 7, 9, box, rib);
    }

    /** Conteneur maritime : nervures, portes à une extrémité. Allongé le long de u, 3 de large et 3 de haut. */
    private void container(int u, int y, int v, int length, Block color, Block rib) {
        for (int du = 0; du < length; du++) {
            Block b = du % 2 == 0 ? color : rib;
            fill(u + du, y, v, u + du, y + 2, v + 2, du == 0 || du == length - 1 ? rib : b);
        }
        for (int dv = 0; dv < 3; dv++) {
            set(u + length - 1, y + 1, v + dv, dv == 1 ? Blocks.IRON_BLOCK : color);
        }
    }

    // ------------------------------------------------------------------ parcs à conteneurs, palettes et munitions
    private void yards() {
        Block[][] colors = {{Blocks.BLUE_CONCRETE, Blocks.BLUE_WOOL}, {Blocks.RED_TERRACOTTA, Blocks.BROWN_TERRACOTTA},
                {Blocks.GREEN_CONCRETE, Blocks.GREEN_TERRACOTTA}, {Blocks.LIGHT_GRAY_CONCRETE, Blocks.GRAY_CONCRETE},
                {Blocks.ORANGE_TERRACOTTA, Blocks.TERRACOTTA}};
        // u, v, longueur (6 ou 12), étages, couleur
        int[][] stacks = {{62, -24, 12, 2, 0}, {62, -19, 6, 1, 1}, {69, -19, 6, 2, 2}, {86, -24, 12, 1, 3},
                {86, -19, 6, 2, 4}, {93, -19, 6, 1, 0}, {86, -14, 6, 1, 1}, {108, -24, 12, 2, 2}, {108, -19, 6, 1, 0},
                {115, -19, 6, 2, 1}, {108, -14, 12, 1, 4}, {142, -59, 12, 1, 3}, {126, -59, 6, 2, 0}};
        for (int[] s : stacks) {
            for (int e = 0; e < s[3]; e++) {
                Block[] c = colors[(s[4] + e) % colors.length];
                boolean half = e == 1 && s[2] == 12;                             // en quinconce
                container(s[0] + (half ? 2 : 0), 3 + e * 3, s[1], half ? 6 : s[2], c[0], c[1]);
            }
        }
        // palettes, caisses et fûts
        String[] goods = {"wooden_pallet", "crate_stack", "oil_drum", "oil_barrels", "cargo_bales", "cargo_net_bundle", "jp8_fuel_drums", "ammo_crate_stack"};
        for (int[] zone : new int[][]{{20, -24, 27, -13}, {97, -10, 104, -8}, {40, -44, 54, -38}, {122, -59, 122, -55}}) {
            for (int u = zone[0]; u <= zone[2]; u += 3) {
                for (int v = zone[1]; v <= zone[3]; v += 3) {
                    int h = hash(u, 11, v);
                    prop(goods[h % goods.length], u, 3, v, h % 2 == 0 ? 0 : 1, h % 2 == 0 ? 1 : 0);
                    if (h < 40) {
                        set(u + 1, 3, v, Blocks.BARREL);
                    }
                }
            }
        }
        // stocks de munitions sous bâches camouflées
        for (int u : new int[]{42, 49}) {
            fill(u, 3, -52, u + 3, 4, -49, Blocks.MOSS_BLOCK);
            fill(u, 3, -52, u + 3, 3, -49, Blocks.BARREL);
            fill(u, 4, -52, u + 3, 4, -49, Blocks.GREEN_WOOL);
            fill(u + 1, 5, -51, u + 2, 5, -50, Blocks.MOSS_CARPET);
            for (int du = 0; du <= 3; du++) {
                set(u + du, 3, -53, Blocks.MUD_BRICK_SLAB);
                set(u + du, 3, -48, Blocks.MUD_BRICK_SLAB);
            }
        }
    }

    // ------------------------------------------------------------------ clôture, poste de garde, DCA
    private void perimeter() {
        // grillage haute sécurité de 3 blocs et concertina sur bavolet : front de mer intérieur et deux côtés
        for (int u = 0; u <= 159; u++) {
            if (u < 45 || u > 51) {
                fence(u, -60, u > 0 && u != 52, u < 159 && u != 44, u == 0 || u == 159, false);
            }
        }
        for (int v = -59; v <= -5; v++) {
            for (int u : new int[]{0, 159}) {
                fence(u, v, false, false, true, v < -5);
            }
        }
        // route d'accès, barrière levante, deux guérites
        for (int u = 45; u <= 51; u++) {
            for (int v = -60; v <= -33; v++) {
                if (v > -55 || v < -48 || u >= 45) {
                    set(u, Q, v, u == 48 && v % 4 < 2 ? Blocks.WHITE_CONCRETE : Blocks.GRAY_CONCRETE);
                }
            }
        }
        // portail coulissant motorisé et barrière anti-bélier « STOP » trois blocs en retrait
        for (int u = 45; u <= 51; u++) {
            for (int y = 3; y <= 4; y++) {
                set(u, y, -60, ModBlocks.SECURITY_GATE.get().defaultBlockState()
                        .setValue(SecurityGateBlock.FACING, dir(0, 1)).setValue(SecurityGateBlock.TOP, y == 4));
            }
            set(u, 3, -57, B.facing(ModBlocks.WEDGE_BARRIER.get(), dir(0, -1)));
        }
        for (int u0 : new int[]{40, 53}) {
            fill(u0, 3, -59, u0 + 3, 6, -56, wall);
            fill(u0 + 1, 3, -58, u0 + 2, 5, -57, Blocks.AIR);
            fill(u0, 5, -58, u0 + 3, 5, -57, Blocks.GLASS);
            fill(u0 + 1, 5, -59, u0 + 2, 5, -59, Blocks.GLASS);
            fill(u0 + 1, 3, -56, u0 + 1, 4, -56, Blocks.AIR);
            fill(u0, 7, -59, u0 + 3, 7, -56, trim);
            prop("floodlight", u0 + 1, 8, -57, 0, -1);
        }
        prop("restricted_area_sign", 39, 3, -59, 0, -1);
        // DCA sur socles octogonaux surélevés
        for (int[] s : new int[][]{{56, -58}, {104, -58}}) {
            for (int y = 3; y <= 5; y++) {
                int radius = y == 3 ? 3 : 2;
                for (int du = -radius; du <= radius; du++) {
                    for (int dv = -radius; dv <= radius; dv++) {
                        if (oct(du, dv) <= radius + 0.2 && s[1] + dv >= -60) {
                            set(s[0] + du, y, s[1] + dv, y == 5 && oct(du, dv) > radius - 0.8 ? Blocks.YELLOW_CONCRETE : Blocks.STONE_BRICKS);
                        }
                    }
                }
            }
            r.turret(s[0], 6, s[1], MountedGunEntity.Kind.FLAK, r.yaw(0, 1), f);
        }
    }

    // ------------------------------------------------------------------ éclairage
    private void mast(int u, int v) {
        set(u, 3, v, Blocks.STONE_BRICKS);
        fill(u, 4, v, u, 14, v, Blocks.IRON_BARS);
        set(u, 15, v, Blocks.IRON_BLOCK);
        set(u, 16, v, Blocks.SEA_LANTERN);
        for (int[] s : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            prop("floodlight", u + s[0], 15, v + s[1], s[0], s[1]);
        }
    }

    private void lighting() {
        for (int[] m : new int[][]{{14, -8}, {44, -24}, {66, -8}, {92, -8}, {120, -24}, {14, -34}, {100, -34}, {156, -34}}) {
            mast(m[0], m[1]);
        }
        // balises invisibles : lumière d'au moins 10 sur tout le quai et les jetées, même de nuit
        for (int u = 2; u <= 158; u += 5) {
            for (int v = -58; v <= -3; v += 5) {
                if (r.get(u, 3, v).isAir()) {
                    set(u, 3, v, Blocks.LIGHT);
                }
            }
        }
        for (int j : JETTIES) {
            for (int v = 3; v <= 78; v += 5) {
                for (int u : new int[]{j + 2, j + 5}) {
                    if (r.get(u, 3, v).isAir()) {
                        set(u, 3, v, Blocks.LIGHT);
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------ exploitation : filet, pompes, vedettes, engins
    private void operations() {
        float sea = r.yaw(0, 1);
        for (int u = 60; u <= 102; u++) {                                  // filet anti-sous-marin, passe au milieu
            if (u >= 76 && u <= 86) {
                continue;
            }
            fill(u, -9, 108, u, -1, 108, Blocks.CHAIN);
            if (u % 4 == 0 || u == 75 || u == 87) {
                set(u, 0, 108, Blocks.BARREL);
                prop("buoy", u, 1, 108, 0, 1);
            }
        }
        for (int u0 : JETTIES) {                                           // poste de ravitaillement et incendie
            prop(soviet ? "soviet_fuel_pump" : "retro_gas_pump", u0 + 5, Q + 1, 40, -1, 0);
            set(u0 + 1, Q + 1, 44, Blocks.RED_NETHER_BRICK_WALL);
            prop("wall_extinguisher", u0 + 2, Q + 1, 44, 1, 0);
        }
        r.ship(34, 24, soviet ? MilType.RHIB : MilType.INTERCEPTOR_BOAT, sea, f, 0, true, 34, 24);
        r.ship(74, 30, MilType.RHIB, sea, f, 0, true, 74, 30);
        int[] tug = r.d(32, -12);
        r.b.vehicle(tug[0], Q + 1, tug[1], fr.modeminecraft.entity.VehicleEntity.Type.TRACTOR, r.yaw(1, 0));
        if (r.inside(50, Q + 1, -4)) {                                     // grue de quai pilotable
            var crane = fr.modeminecraft.registry.ModEntities.OFFSHORE_CRANE.get().create(r.b.level.getLevel());
            if (crane != null) {
                var p = r.pos(50, Q + 1, -4);
                crane.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, sea, 0);
                crane.setTurret(sea);
                r.b.level.addFreshEntity(crane);
            }
        }
    }

    // ------------------------------------------------------------------ défenses et navires
    private void forces() {
        MountedGunEntity.Kind mg = soviet ? MountedGunEntity.Kind.DSHK : MountedGunEntity.Kind.M2;
        float sea = r.yaw(0, 1);
        int[] o = r.d(0, 0), s1 = r.d(0, 1);
        int outX = s1[0] - o[0], outZ = s1[1] - o[1];
        for (int u : new int[]{4, 114}) {
            int[] p = r.d(u, -7);
            r.b.rocketBattery(p[0], 3, p[1], outX, outZ);
        }
        if (soviet) {
            fill(124, Q, -60, 148, Q, -52, Blocks.GRAY_CONCRETE);                          // dalle du lanceur (pas d'arbres)
            fill(124, 3, -59, 148, 8, -52, Blocks.AIR);
            int[] p = r.d(134, -52);
            r.b.strategic(p[0], 3, p[1], MilType.S_400, sea);
        }
        r.turret(2, 3, -3, mg, sea, f);
        r.turret(157, 3, -3, mg, sea, f);
        r.pair(40, 3, -29, f, 30);
        r.pair(90, 3, -29, f, 30);
        r.pair(118, 3, -10, f, 20);
        r.pair(61, 3, 40, f, 20);
        r.bot(20, 18, -52, f, BotRole.SNIPER, 4);
        // escorteurs à l'échelle 1:1 (74 à 186 m) au mouillage devant les jetées, étrave vers le large
        r.anchored(41, 44, 30, 230, soviet ? MilType.UDALOY : MilType.ARLEIGH_BURKE, sea, f, 4, 80, 70);
        r.anchored(81, 44, 90, 240, soviet ? MilType.SLAVA : MilType.TICONDEROGA, sea, f, 4, 80, 70);
        r.anchored(118, 45, 150, 220, soviet ? MilType.BUYAN : MilType.ZUMWALT, sea, f, 4, 80, 70);
    }
}
