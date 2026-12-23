package fr.modeminecraft.world.city;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.scenario.Grade;
import fr.modeminecraft.scenario.Side;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Grandes installations des bases (cahiers des charges « bases ») : miradors en béton, dépôt de munitions,
 * armurerie et quartier général des missions. Chaque installation a sa variante américaine et soviétique.
 */
final class BaseCompounds {
    private BaseCompounds() {}

    /** Matériaux d'un camp : mur, soubassement, sombre, bande de sécurité (deux couleurs), vitrage. */
    private record Skin(Block wall, Block base, Block dark, Block trim, Block bandA, Block bandB, Block glass, Block floor) {}

    private static Skin skin(boolean soviet) {
        return soviet
                ? new Skin(Blocks.GRAY_CONCRETE, Blocks.BRICKS, Blocks.DEEPSLATE_TILES, Blocks.RED_CONCRETE,
                        Blocks.RED_CONCRETE, Blocks.WHITE_CONCRETE, Blocks.GRAY_STAINED_GLASS, Blocks.POLISHED_DEEPSLATE)
                : new Skin(Blocks.LIGHT_GRAY_CONCRETE, Blocks.STONE_BRICKS, Blocks.GRAY_CONCRETE, Blocks.BLUE_CONCRETE,
                        Blocks.YELLOW_CONCRETE, Blocks.BLACK_CONCRETE, Blocks.LIGHT_BLUE_STAINED_GLASS, Blocks.POLISHED_ANDESITE);
    }

    // ================================================================ aides
    private static void dec(B b, String id, int x, int y, int z, Direction facing) {
        Block block = BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(ModeMinecraft.MODID, id));
        b.set(x, y, z, B.facing(block, facing));
    }

    /** Barreaux raccordés le long de l'axe x (est-ouest), z (nord-sud) ou les deux. */
    private static void bars(B b, int x, int y, int z, boolean alongX, boolean alongZ) {
        b.set(x, y, z, Blocks.IRON_BARS.defaultBlockState()
                .setValue(BlockStateProperties.EAST, alongX).setValue(BlockStateProperties.WEST, alongX)
                .setValue(BlockStateProperties.NORTH, alongZ).setValue(BlockStateProperties.SOUTH, alongZ));
    }

    private static void door(B b, int x, int y, int z, Direction facing, boolean rightHinge) {
        BlockState s = Blocks.IRON_DOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, facing)
                .setValue(BlockStateProperties.DOOR_HINGE, rightHinge ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
        b.set(x, y, z, s);
        b.set(x, y + 1, z, s.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    private static void button(B b, int x, int y, int z, Direction facing) {
        b.set(x, y, z, B.facing(Blocks.STONE_BUTTON, facing));
    }

    private static void sign(B b, int x, int y, int z, Direction facing, String... lines) {
        ScenarioBuildings.sign(b, x, y, z, facing, lines);
    }

    private static boolean band(int i) {
        return Math.floorMod(i, 2) == 0;
    }

    /** Éclairage invisible : interdit toute zone sombre (et donc les monstres) dans un volume intérieur. */
    private static void lightGrid(B b, int x0, int y, int z0, int x1, int z1) {
        for (int x = x0 + 1; x <= x1; x += 3) {
            for (int z = z0 + 1; z <= z1; z += 3) {
                if (b.inside(x, y, z) && b.get(x, y, z).isAir()) {
                    b.set(x, y, z, Blocks.LIGHT);
                }
            }
        }
    }

    private interface Foot {
        boolean in(int x, int z);
    }

    private static Foot rect(int x0, int z0, int x1, int z1, int cut) {
        return (x, z) -> x >= x0 && x <= x1 && z >= z0 && z <= z1
                && Math.min(x - x0, x1 - x) + Math.min(z - z0, z1 - z) >= cut;
    }

    private static boolean edge(Foot f, int x, int z) {
        return f.in(x, z) && !(f.in(x - 1, z) && f.in(x + 1, z) && f.in(x, z - 1) && f.in(x, z + 1)
                && f.in(x - 1, z - 1) && f.in(x + 1, z + 1) && f.in(x - 1, z + 1) && f.in(x + 1, z - 1));
    }

    /** Murs (sur le contour), sol et volume vide d'un plan de forme libre, du niveau y0 au niveau y1. */
    private static void shell(B b, Foot f, int w, int d, int y0, int y1, Block wall, Block floor) {
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (!f.in(x, z)) {
                    continue;
                }
                if (floor != null) {
                    b.set(x, y0 - 1, z, floor);
                }
                boolean e = edge(f, x, z);
                for (int y = y0; y <= y1; y++) {
                    b.set(x, y, z, (e ? wall : Blocks.AIR).defaultBlockState());
                }
            }
        }
    }

    private static void cover(B b, Foot f, int w, int d, int y, Block block) {
        for (int x = 0; x < w; x++) {
            for (int z = 0; z < d; z++) {
                if (f.in(x, z)) {
                    b.set(x, y, z, block);
                }
            }
        }
    }

    /** Étoile de 7 x 7 sur une façade sud (plan vertical). */
    private static final String[] STAR = {
            "...#...",
            "...#...",
            "#######",
            ".#####.",
            "..###..",
            ".##.##.",
            ".#...#."};

    private static void star(B b, int cx, int yTop, int z, Block star, Block back) {
        for (int r = -1; r <= 7; r++) {
            for (int c = -4; c <= 4; c++) {
                boolean on = r >= 0 && r < 7 && c >= -3 && c <= 3 && STAR[r].charAt(c + 3) == '#';
                if (on || back != null) {
                    b.set(cx + c, yTop - r, z, on ? star : back);
                }
            }
        }
    }

    /** Place d'armes devant le QG : dalles dégagées, liserés et bornes lumineuses. */
    static void paradeGround(B b) {
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 20);
        for (int i = 0; i < 16; i++) {
            b.set(i, -1, 2, Blocks.WHITE_CONCRETE);
            b.set(i, -1, 13, Blocks.WHITE_CONCRETE);
        }
        b.fill(14, -1, 0, 15, -1, 15, Blocks.QUARTZ_BRICKS);
        for (int z = 1; z <= 13; z += 6) {
            b.set(11, 0, z, Blocks.ANDESITE_WALL);
            b.set(11, 1, z, Blocks.LANTERN);
        }
    }

    // ================================================================ miradors
    /**
     * Grand mirador en béton (socle 9 x 9, vigie octogonale à 11 blocs, toit à 15, projecteur, sirène, feu rouge et
     * paratonnerre). `out` est la direction surveillée (la porte est à l'opposé).
     */
    static void mirador(B b, int x0, int z0, boolean soviet, Direction out) {
        Skin k = skin(soviet);
        Side side = soviet ? Side.SOVIET : Side.US;
        int cx = x0 + 4, cz = z0 + 4;
        Direction in = out.getOpposite();
        Direction right = out.getClockWise();
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                b.set(cx + i, -1, cz + j, Blocks.SMOOTH_STONE);
                for (int y = 0; y <= 20; y++) {
                    b.set(cx + i, y, cz + j, Blocks.AIR);
                }
            }
        }
        // sacs de sable aux angles du socle
        for (int sx : new int[]{-1, 1}) {
            for (int sz : new int[]{-1, 1}) {
                Deco.sandbags(b, cx + 4 * sx, 0, cz + 4 * sz, cx + 3 * sx, cz + 4 * sz);
                Deco.sandbags(b, cx + 4 * sx, 0, cz + 3 * sz, cx + 4 * sx, cz + 3 * sz);
            }
        }
        // base bunkerisée 7 x 7 aux angles coupés
        Foot base = rect(cx - 3, cz - 3, cx + 3, cz + 3, 1);
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                if (!base.in(cx + i, cz + j)) {
                    continue;
                }
                boolean e = edge(base, cx + i, cz + j);
                for (int y = 0; y <= 3; y++) {
                    b.set(cx + i, y, cz + j, e ? (y == 0 ? k.dark : k.wall).defaultBlockState() : Blocks.AIR.defaultBlockState());
                }
                b.set(cx + i, 4, cz + j, k.dark);
            }
        }
        // porte blindée côté intérieur de la base, bande de sécurité au-dessus
        int dx = cx + in.getStepX() * 3, dz = cz + in.getStepZ() * 3;
        door(b, dx, 0, dz, in, false);
        int sx = right.getStepX(), sz = right.getStepZ();
        for (int i = -1; i <= 1; i++) {
            b.set(dx + sx * i, 2, dz + sz * i, band(i) ? k.bandA : k.bandB);
        }
        button(b, dx + sx + in.getStepX(), 1, dz + sz + in.getStepZ(), in);
        button(b, dx + sx - in.getStepX(), 1, dz + sz - in.getStepZ(), out);
        b.set(cx - sx * 2, 3, cz - sz * 2, Blocks.SEA_LANTERN);
        b.chest(cx - sx * 2, 0, cz - sz * 2, in, "military_base", true);
        // fût porteur
        if (soviet) {
            Foot shaft = rect(cx - 2, cz - 2, cx + 2, cz + 2, 1);
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    if (!shaft.in(cx + i, cz + j) || !edge(shaft, cx + i, cz + j)) {
                        continue;
                    }
                    for (int y = 5; y <= 10; y++) {
                        b.set(cx + i, y, cz + j, i == 0 || j == 0 ? k.base : k.wall);
                    }
                    if (i == 0 || j == 0) {
                        bars(b, cx + i, 7, cz + j, j != 0, i != 0);                    // fente de ventilation
                    }
                }
            }
        } else {
            for (int i : new int[]{-2, 2}) {
                for (int j : new int[]{-2, 2}) {
                    b.fill(cx + i, 5, cz + j, cx + i, 10, cz + j, Blocks.LIGHT_GRAY_CONCRETE);
                }
            }
            // croix de Saint-André en acier sur les quatre faces
            int[][] cross = {{-1, 5}, {1, 5}, {0, 6}, {0, 7}, {-1, 8}, {1, 8}};
            for (int[] c : cross) {
                for (int s : new int[]{-2, 2}) {
                    bars(b, cx + c[0], c[1], cz + s, true, false);
                    bars(b, cx + s, c[1], cz + c[0], false, true);
                }
            }
            for (int i = -1; i <= 1; i++) {
                for (int s : new int[]{-2, 2}) {
                    bars(b, cx + i, 9, cz + s, true, false);
                    bars(b, cx + s, 9, cz + i, false, true);
                }
            }
        }
        // noyau central et échelle intérieure
        b.fill(cx, 0, cz, cx, 11, cz, k.dark);
        // plate-forme octogonale en encorbellement
        Foot deck = rect(cx - 4, cz - 4, cx + 4, cz + 4, 2);
        Foot cab = rect(cx - 3, cz - 3, cx + 3, cz + 3, 1);
        for (int i = -4; i <= 4; i++) {
            for (int j = -4; j <= 4; j++) {
                int x = cx + i, z = cz + j;
                if (!deck.in(x, z)) {
                    continue;
                }
                boolean rim = edge(deck, x, z);
                b.set(x, 11, z, rim ? (band(i + j) ? k.bandA : k.bandB) : k.floor);
                if (cab.in(x, z) && edge(cab, x, z)) {
                    boolean corner = Math.abs(i) == Math.abs(j) || Math.abs(i) + Math.abs(j) >= 5;
                    b.set(x, 12, z, corner ? Blocks.IRON_BLOCK : k.wall);              // parapet et plaques d'acier
                    b.set(x, 13, z, corner ? Blocks.IRON_BLOCK.defaultBlockState() : k.glass.defaultBlockState());
                    b.set(x, 14, z, k.wall);
                } else if (rim) {
                    bars(b, x, 12, z, Math.abs(j) == 4, Math.abs(i) == 4);             // rambarde de la coursive
                }
                // toit à pans coupés
                if (cab.in(x, z)) {
                    b.set(x, 15, z, k.dark);
                } else {
                    b.set(x, 15, z, B.slab(soviet ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
        }
        int ox = out.getStepX(), oz = out.getStepZ();
        for (int i = -1; i <= 1; i++) {
            b.set(cx + ox * 3 + sx * i, 13, cz + oz * 3 + sz * i, Blocks.AIR);          // créneau de tir
            b.set(cx + ox * 4 + sx * i, 12, cz + oz * 4 + sz * i, Blocks.MUD_BRICKS);   // sacs de sable
        }
        b.fill(cx + in.getStepX() * 3, 12, cz + in.getStepZ() * 3,
                cx + in.getStepX() * 3, 13, cz + in.getStepZ() * 3, Blocks.AIR);          // accès à la coursive
        if (soviet) {
            // étoile rouge sur les flancs de la vigie
            for (int s : new int[]{-3, 3}) {
                int x = cx + sx * s, z = cz + sz * s;
                for (int i = -1; i <= 1; i++) {
                    b.set(x + ox * i, 13, z + oz * i, Blocks.RED_CONCRETE);
                }
                b.set(x, 12, z, Blocks.RED_CONCRETE);
                b.set(x, 14, z, Blocks.RED_CONCRETE);
            }
        } else {
            ScenarioBuildings.flag(b, cx + sx * 4, 14, cz + sz * 4, right, side);
        }
        // l'échelle traverse le plancher
        b.fill(cx, 0, cz + 1, cx, 11, cz + 1, B.facing(Blocks.LADDER, Direction.SOUTH));
        // poste de combat
        b.turret(cx + ox * 2, 12, cz + oz * 2, soviet ? MountedGunEntity.Kind.DSHK : MountedGunEntity.Kind.M2,
                out.toYRot(), side.ally);
        b.set(cx - 2, 12, cz - 2, ModBlocks.AVIATION_AMMO_CRATE.get());
        dec(b, "radio_set", cx + 2, 12, cz - 2, Direction.SOUTH);
        dec(b, soviet ? "crank_telephone" : "red_hotline_phone", cx + 2, 12, cz + 2, Direction.NORTH);
        b.chest(cx - 2, 12, cz + 2, Direction.NORTH, "military_base", true);
        b.set(cx - sx * 2, 14, cz - sz * 2, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        b.bot(cx - sx, 12, cz - sz, side.ally, BotRole.SNIPER, 1);
        // toiture technique : projecteur, sirène, antenne, feu rouge, paratonnerre
        Deco.searchlight(b, cx + ox * 3, 16, cz + oz * 3);
        dec(b, "wall_siren", cx + sx * 2, 16, cz + sz * 2, out);
        b.fill(cx - sx * 2 - ox, 16, cz - sz * 2 - oz, cx - sx * 2 - ox, 18, cz - sz * 2 - oz, Blocks.IRON_BARS);
        b.set(cx - sx * 2 - ox, 19, cz - sz * 2 - oz, Blocks.LIGHTNING_ROD);
        b.set(cx, 15, cz, Blocks.REDSTONE_BLOCK);
        b.set(cx, 16, cz, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        lightGrid(b, cx - 3, 1, cz - 3, cx + 2, cz + 2);
    }

    /**
     * Mirador compact en béton pour les endroits étroits (prison, ligne de front, postes) : même emprise 4 x 4 et même
     * hauteur de plancher que l'ancien mirador en bois, sans une seule pièce de bois.
     */
    static void compactTower(B b, int x, int z, int h, boolean soviet) {
        Skin k = skin(soviet);
        b.fill(x, 0, z, x + 3, h + 6, z + 3, Blocks.AIR);
        b.fill(x + 1, 0, z + 1, x + 2, h - 1, z + 2, k.wall);
        b.fill(x + 1, 0, z + 1, x + 2, 0, z + 2, k.dark);
        for (int i : new int[]{0, 3}) {
            for (int j : new int[]{0, 3}) {
                b.fill(x + i, 0, z + j, x + i, h - 1, z + j, k.wall);
            }
        }
        for (int i = -1; i <= 4; i++) {
            for (int j = -1; j <= 4; j++) {
                boolean corner = (i == -1 || i == 4) && (j == -1 || j == 4);
                if (corner) {
                    continue;
                }
                boolean rim = i == -1 || i == 4 || j == -1 || j == 4;
                b.set(x + i, h, z + j, rim ? (band(i + j) ? k.bandA : k.bandB) : k.floor);
                b.set(x + i, h + 4, z + j, rim
                        ? B.slab(soviet ? Blocks.DEEPSLATE_TILE_SLAB : Blocks.SMOOTH_STONE_SLAB, false) : k.dark.defaultBlockState());
            }
        }
        b.walls(x, h + 1, z, x + 3, h + 1, z + 3, k.wall);
        for (int i : new int[]{0, 3}) {
            for (int j : new int[]{0, 3}) {
                b.fill(x + i, h + 2, z + j, x + i, h + 3, z + j, Blocks.IRON_BLOCK);
            }
        }
        b.fill(x + 1, 0, z + 3, x + 1, h, z + 3, B.facing(Blocks.LADDER, Direction.SOUTH));
        b.set(x + 1, h + 1, z + 3, Blocks.AIR);
        b.set(x + 2, h + 3, z + 2, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        b.set(x + 2, h + 5, z + 1, Blocks.LIGHTNING_ROD);
    }

    // ================================================================ dépôt de munitions (64 x 48)
    private static final int[] IGLOO = {7, 7, 6, 6, 5, 4};

    static void ammoDepot(B b, boolean soviet) {
        Skin k = skin(soviet);
        Side side = soviet ? Side.SOVIET : Side.US;
        b.ground(0, 0, 63, 47, Blocks.GRASS_BLOCK.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 26);
        for (int x = 0; x < 64; x++) {
            for (int z = 0; z < 48; z++) {
                if ((x * 7 + z * 13) % 11 == 0) {
                    b.set(x, -1, z, Blocks.COARSE_DIRT);
                }
            }
        }
        b.fill(3, -1, 22, 60, -1, 43, Blocks.LIGHT_GRAY_CONCRETE);
        // route d'accès à deux voies
        b.fill(28, -1, 40, 35, -1, 47, Blocks.GRAY_CONCRETE);
        for (int z = 40; z <= 47; z++) {
            if (z % 3 != 0) {
                b.fill(31, -1, z, 32, -1, z, Blocks.YELLOW_CONCRETE);
            }
        }
        // double clôture grillagée barbelée, portail au sud
        for (int m : new int[]{0, 2}) {
            Deco.fence(b, m, m, 63 - m, m, 3);
            Deco.fence(b, m, 47 - m, 63 - m, 47 - m, 3);
            Deco.fence(b, m, m, m, 47 - m, 3);
            Deco.fence(b, 63 - m, m, 63 - m, 47 - m, 3);
        }
        for (int z : new int[]{45, 47}) {
            b.fill(28, 0, z, 35, 4, z, Blocks.AIR);
            b.fill(27, 0, z, 27, 3, z, Blocks.IRON_BLOCK);
            b.fill(36, 0, z, 36, 3, z, Blocks.IRON_BLOCK);
        }
        for (int x = 24; x <= 27; x++) {                                         // portail coulissant, ouvert
            for (int y = 0; y <= 2; y++) {
                bars(b, x, y, 44, true, false);
            }
        }
        // guérite, barrière et panneaux
        b.fill(37, 0, 39, 41, 3, 43, k.wall);
        b.fill(38, 0, 40, 40, 2, 42, Blocks.AIR);
        b.fill(37, 1, 40, 37, 2, 42, k.glass);
        b.fill(38, 1, 43, 40, 2, 43, k.glass);
        b.fill(37, 0, 41, 37, 1, 41, Blocks.AIR);
        b.fill(36, 4, 38, 42, 4, 44, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        b.set(39, 3, 41, Blocks.SEA_LANTERN);
        b.bot(39, 0, 41, side.ally, BotRole.SOLDIER, 2);
        for (int x = 32; x <= 35; x++) {
            b.set(x, 1, 44, band(x) ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
        }
        sign(b, 36, 1, 46, Direction.SOUTH, "STOP", soviet ? "ПРОПУСК" : "CHECKPOINT", "ZONE", "PYROTECHNIQUE");
        sign(b, 27, 1, 46, Direction.SOUTH, "", soviet ? "ОПАСНО" : "DANGER", "", "");
        // trois soutes voûtées recouvertes de terre
        for (int c : new int[]{19, 32, 45}) {
            igloo(b, c, 5, 20, soviet);
        }
        // murs anti-souffle entre les soutes
        for (int x0 : new int[]{25, 38}) {
            for (int z = 8; z <= 23; z++) {
                b.fill(x0, 0, z, x0 + 1, 3, z, k.wall);
                b.fill(x0, 4, z, x0 + 1, 4, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
        }
        // quai de chargement couvert
        b.fill(8, 0, 26, 18, 0, 31, Blocks.SMOOTH_STONE);
        for (int z = 26; z <= 31; z++) {
            b.set(19, 0, z, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
        }
        for (int x : new int[]{8, 18}) {
            b.fill(x, 1, 26, x, 4, 26, Blocks.IRON_BARS);
            b.fill(x, 1, 31, x, 3, 31, Blocks.IRON_BARS);
        }
        Block sheet = soviet ? Blocks.EXPOSED_CUT_COPPER_SLAB : Blocks.MUD_BRICK_SLAB;
        for (int z = 25; z <= 32; z++) {
            int y = z <= 28 ? 5 : 4;
            b.fill(7, y, z, 19, y, z, B.slab(sheet, z == 29 || z == 30));
        }
        dec(b, "crate_stack", 9, 1, 27, Direction.SOUTH);
        dec(b, "wooden_pallet", 11, 1, 27, Direction.SOUTH);
        dec(b, soviet ? "grenade_crates" : "ammo_crates_us", 13, 1, 27, Direction.SOUTH);
        b.set(16, 1, 27, ModBlocks.AVIATION_AMMO_CRATE.get());
        b.milVehicle(14, 0, 36, soviet ? MilType.KAMAZ : MilType.M939, 0);
        // chariot élévateur dans sa zone peinte
        for (int x = 20; x <= 26; x++) {
            b.set(x, -1, 26, Blocks.YELLOW_CONCRETE);
            b.set(x, -1, 33, Blocks.YELLOW_CONCRETE);
        }
        for (int z = 27; z <= 32; z++) {
            b.set(20, -1, z, Blocks.YELLOW_CONCRETE);
            b.set(26, -1, z, Blocks.YELLOW_CONCRETE);
        }
        dec(b, "forklift", 23, 0, 29, Direction.WEST);
        // parc à palettes, fûts et caisses bâchées
        for (int x = 40; x <= 50; x += 2) {
            dec(b, x % 4 == 0 ? "wooden_pallet" : "crate_stack", x, 0, 26, Direction.SOUTH);
        }
        for (int x = 41; x <= 49; x += 2) {
            dec(b, soviet ? "oil_drum" : "jp8_fuel_drums", x, 0, 28, Direction.SOUTH);
        }
        for (int x = 42; x <= 45; x++) {
            b.set(x, 0, 31, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
            b.set(x, 1, 31, soviet ? Blocks.BROWN_CARPET : Blocks.GREEN_CARPET);
        }
        // citerne d'eau incendie rouge et borne
        Foot tank = rect(44, 34, 49, 39, 1);
        cover(b, tank, 64, 48, 0, Blocks.RED_CONCRETE);
        cover(b, tank, 64, 48, 1, Blocks.RED_CONCRETE);
        cover(b, tank, 64, 48, 2, Blocks.RED_CONCRETE);
        cover(b, tank, 64, 48, 3, Blocks.RED_TERRACOTTA);
        sign(b, 46, 1, 40, Direction.SOUTH, "", "EAU INCENDIE", soviet ? "ПОЖАРНАЯ ВОДА" : "FIRE WATER", "");
        b.set(42, 0, 37, Blocks.RED_NETHER_BRICK_WALL);
        b.set(42, 1, 37, Blocks.RED_NETHER_BRICK_SLAB);
        // paratonnerre et mâts d'éclairage
        b.fill(55, 0, 24, 55, 17, 24, Blocks.IRON_BARS);
        b.set(55, -1, 24, Blocks.IRON_BLOCK);
        b.set(55, 18, 24, Blocks.LIGHTNING_ROD);
        for (int[] p : new int[][]{{14, 43}, {50, 43}, {27, 24}, {39, 24}}) {
            b.fill(p[0], 0, p[1], p[0], 5, p[1], Blocks.ANDESITE_WALL);
            b.set(p[0], 6, p[1], Blocks.SEA_LANTERN);
            b.set(p[0], 7, p[1], B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        // miradors aux quatre angles
        mirador(b, 3, 3, soviet, Direction.WEST);
        mirador(b, 52, 3, soviet, Direction.EAST);
        mirador(b, 3, 35, soviet, Direction.WEST);
        mirador(b, 52, 35, soviet, Direction.EAST);
        b.pair(30, 0, 43, side.ally, 6);
    }

    /** Une soute voûtée de 11 x 16 (centre x = c), porte au sud, couverte de terre et d'herbe. */
    private static void igloo(B b, int c, int z0, int z1, boolean soviet) {
        Skin k = skin(soviet);
        Block earth = Blocks.GRASS_BLOCK;
        // talus de terre sur les flancs
        for (int z = z0; z <= z1 - 1; z++) {
            for (int s : new int[]{-1, 1}) {
                b.fill(c + 6 * s, 0, z, c + 6 * s, 1, z, Blocks.DIRT);
                b.set(c + 6 * s, 2, z, earth);
                b.set(c + 7 * s, 0, z, earth);
            }
        }
        for (int d = -5; d <= 5; d++) {
            int x = c + d, a = Math.abs(d), top = IGLOO[a];
            int from = a == 5 ? 0 : Math.min(top, IGLOO[a + 1] + 1);
            for (int z = z0; z <= z1; z++) {
                b.set(x, -1, z, d == 0 ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
                b.fill(x, 0, z, x, top - 1, z, Blocks.AIR);
                b.fill(x, from, z, x, top, z, k.wall);
                if (z < z1) {
                    b.set(x, top + 1, z, (x * 5 + z * 3) % 7 == 0 ? Blocks.COARSE_DIRT : (x + z * 5) % 13 == 0 ? Blocks.GRAVEL : earth);
                }
            }
            // mur du fond et façade armée
            b.fill(x, 0, z0, x, top, z0, k.wall);
            Block face = a == 5 || a == 3 ? k.dark : a % 2 == 0 ? k.wall : soviet ? Blocks.BRICKS : Blocks.POLISHED_ANDESITE;
            b.fill(x, 0, z1, x, top, z1, face);
        }
        // contreforts de façade
        for (int d : new int[]{-5, 5}) {
            b.fill(c + d, 0, z1 + 1, c + d, 2, z1 + 1, k.wall);
            b.set(c + d, 3, z1 + 1, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
        }
        // double porte blindée, bandes de signalisation, auvent et lampes grillagées
        door(b, c - 1, 0, z1, Direction.SOUTH, false);
        door(b, c, 0, z1, Direction.SOUTH, true);
        Block stripeA = soviet ? Blocks.RED_CONCRETE : Blocks.YELLOW_CONCRETE;
        for (int y = 0; y <= 2; y++) {
            b.set(c - 2, y, z1, band(y) ? stripeA : Blocks.BLACK_CONCRETE);
            b.set(c + 1, y, z1, band(y) ? stripeA : Blocks.BLACK_CONCRETE);
        }
        for (int d = -2; d <= 1; d++) {
            b.set(c + d, 2, z1, band(d) ? stripeA : Blocks.BLACK_CONCRETE);
            b.set(c + d, 3, z1 + 1, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        button(b, c + 1, 1, z1 + 1, Direction.SOUTH);
        button(b, c + 1, 1, z1 - 1, Direction.NORTH);
        dec(b, "caged_bunker_lamp", c - 3, 2, z1 + 1, Direction.SOUTH);
        dec(b, "caged_bunker_lamp", c + 2, 2, z1 + 1, Direction.SOUTH);
        if (soviet) {
            sign(b, c - 4, 1, z1 + 1, Direction.SOUTH, "★", "ОПАСНО", "СКЛАД", "БОЕПРИПАСОВ");
            sign(b, c + 3, 1, z1 + 1, Direction.SOUTH, "★", "ВЗРЫВЧАТКА", "DANGER", "EXPLOSIFS");
            b.set(c, 5, z1, Blocks.RED_CONCRETE);
        } else {
            sign(b, c - 4, 1, z1 + 1, Direction.SOUTH, "DANGER", "HIGH", "EXPLOSIVES", "✹");
            sign(b, c + 3, 1, z1 + 1, Direction.SOUTH, "AMMUNITION", "DEPOT", "NO SMOKING", "✹");
            b.set(c, 5, z1, Blocks.YELLOW_CONCRETE);
        }
        // tuyaux d'aération sur la voûte
        for (int z : new int[]{z0 + 3, z0 + 11}) {
            b.fill(c, 9, z, c, 10, z, Blocks.IRON_BARS);
            b.set(c, 11, z, Blocks.IRON_TRAPDOOR);
        }
        // râteliers à deux niveaux : caisses en bas, bombes et missiles en haut
        for (int z = z0 + 2; z <= z1 - 3; z++) {
            for (int s : new int[]{-1, 1}) {
                int x = c + 4 * s;
                String low = z % 3 == 0 ? "crate_stack" : z % 3 == 1 ? (soviet ? "grenade_crates" : "ammo_crates_us") : "wooden_pallet";
                dec(b, low, x, 0, z, s < 0 ? Direction.EAST : Direction.WEST);
                b.set(x, 2, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                // bombes et missiles couchés sur l'étagère : corps cylindrique, ogive, puis un espace
                if (z % 3 == 0) {
                    b.set(x, 3, z, Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
                } else if (z % 3 == 2) {
                    b.set(x, 3, z, Blocks.POLISHED_BASALT.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
                }
            }
        }
        b.chest(c - 4, 0, z0 + 1, Direction.SOUTH, "military_base", false);
        b.chest(c + 4, 0, z0 + 1, Direction.SOUTH, "military_base", false);
        dec(b, "fire_extinguisher", c - 4, 0, z1 - 1, Direction.EAST);
        b.set(c + 4, 0, z1 - 1, Blocks.SAND);
        for (int z = z0 + 3; z <= z1 - 2; z += 4) {
            b.set(c, 7, z, Blocks.SEA_LANTERN);
        }
        lightGrid(b, c - 4, 1, z0, c + 4, z1 - 1);
    }

    // ================================================================ armurerie (32 x 32, forme en L)
    static void armory(B b, Side side) {
        boolean soviet = side == Side.SOVIET;
        Skin k = skin(soviet);
        b.fill(0, -1, 0, 31, -1, 31, soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        Foot main = rect(2, 3, 29, 20, 2);
        Foot wing = rect(17, 16, 29, 28, 2);
        Foot f = (x, z) -> main.in(x, z) || wing.in(x, z);
        shell(b, f, 32, 32, 0, 8, k.wall, soviet ? Blocks.POLISHED_DEEPSLATE : Blocks.SMOOTH_STONE);
        // soubassement, bande à mi-hauteur, contreforts et meurtrières
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                if (!edge(f, x, z)) {
                    continue;
                }
                b.fill(x, 0, z, x, 1, z, k.base);
                b.set(x, 6, z, soviet ? Blocks.BRICKS : Blocks.POLISHED_ANDESITE);
                boolean alongX = !f.in(x, z - 1) || !f.in(x, z + 1);
                int t = alongX ? x : z;
                if (t % 5 != 4 && t % 2 == 0) {
                    bars(b, x, 4, z, alongX, !alongX);
                }
            }
        }
        for (int[] p : new int[][]{{4, 2}, {9, 2}, {14, 2}, {19, 2}, {24, 2}, {1, 6}, {1, 17}, {30, 6}, {30, 11},
                {30, 16}, {30, 21}, {30, 25}, {4, 21}, {9, 21}, {14, 21}}) {
            b.fill(p[0], 0, p[1], p[0], 5, p[1], k.dark);
            b.set(p[0], 6, p[1], B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        // toiture : acrotère, rambarde, verrière grillagée, climatisation, gaines et antenne
        cover(b, f, 32, 32, 9, k.dark);
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                if (edge(f, x, z)) {
                    b.set(x, 10, z, k.wall);
                    bars(b, x, 11, z, !f.in(x, z - 1) || !f.in(x, z + 1), !f.in(x - 1, z) || !f.in(x + 1, z));
                }
            }
        }
        for (int x = 13; x <= 19; x++) {
            for (int z = 8; z <= 15; z++) {
                b.set(x, 9, z, Blocks.GRAY_STAINED_GLASS);
                bars(b, x, 10, z, true, true);
            }
        }
        for (int[] p : new int[][]{{5, 6}, {7, 6}, {24, 6}, {26, 6}, {24, 22}}) {
            dec(b, "ac_unit", p[0], 10, p[1], Direction.SOUTH);
        }
        for (int x = 8; x <= 23; x++) {
            b.set(x, 10, 5, x % 4 == 0 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
        }
        b.fill(6, 10, 16, 6, 15, 16, Blocks.IRON_BARS);
        b.set(6, 16, 16, Blocks.LIGHTNING_ROD);
        // local technique : groupe électrogène
        b.fill(0, 0, 7, 1, 0, 15, Blocks.AIR);
        dec(b, "emergency_generator", 0, 0, 9, Direction.WEST);
        dec(b, "electrical_cabinet", 0, 0, 11, Direction.WEST);
        dec(b, "ac_unit", 0, 0, 13, Direction.WEST);
        for (int z = 7; z <= 15; z++) {
            bars(b, 0, 2, z, false, true);
        }
        // ---- cloisons : réserve blindée (ouest), atelier (est), sas d'accueil (aile sud)
        b.fill(10, 0, 4, 10, 8, 19, k.dark);
        ScenarioBuildings.rankDoor(b, 10, 12, Direction.EAST, Grade.SERGEANT);
        for (int z = 4; z <= 19; z++) {
            if (z < 10 || z > 13) {
                for (int y = 0; y <= 2; y++) {
                    bars(b, 23, y, z, false, true);
                }
            }
        }
        b.fill(18, 0, 20, 28, 8, 20, k.wall);
        door(b, 20, 0, 20, Direction.NORTH, false);
        button(b, 21, 1, 21, Direction.SOUTH);
        button(b, 21, 1, 19, Direction.NORTH);
        // allées peintes
        b.fill(22, -1, 24, 23, -1, 27, Blocks.YELLOW_CONCRETE);
        b.fill(11, -1, 12, 27, -1, 12, Blocks.YELLOW_CONCRETE);
        b.fill(20, -1, 13, 20, -1, 21, Blocks.YELLOW_CONCRETE);
        // ---- accueil : guichet grillagé, armurier, détecteur de métaux, banc et consignes
        b.fill(18, 0, 23, 28, 0, 23, soviet ? Blocks.DEEPSLATE_BRICKS : Blocks.SMOOTH_QUARTZ);
        for (int x = 18; x <= 28; x++) {
            for (int y = 1; y <= 3; y++) {
                bars(b, x, y, 23, true, false);
            }
        }
        b.fill(22, 1, 23, 23, 2, 23, Blocks.GLASS);                      // vitre pare-balles
        door(b, 27, 0, 23, Direction.SOUTH, false);                       // passage de service
        b.set(26, 1, 23, Blocks.IRON_BLOCK);
        button(b, 26, 1, 22, Direction.NORTH);
        button(b, 26, 1, 24, Direction.SOUTH);
        b.bot(22, 0, 22, side.ally, BotRole.ARMORER, 1);
        dec(b, "computer_monitor", 24, 1, 23, Direction.SOUTH);
        b.fill(21, 0, 26, 21, 2, 26, Blocks.IRON_BLOCK);
        b.fill(24, 0, 26, 24, 2, 26, Blocks.IRON_BLOCK);
        b.fill(21, 3, 26, 24, 3, 26, Blocks.IRON_BLOCK);
        b.set(22, 3, 26, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, true));
        for (int z = 24; z <= 26; z++) {
            b.set(28, 0, z, B.stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.EAST));
        }
        dec(b, "rules_sign", 18, 1, 25, Direction.EAST);
        dec(b, "security_camera", 28, 3, 21, Direction.WEST);
        // ---- salle des râteliers
        for (int x = 11; x <= 22; x++) {
            Deco.armoryRack(b, x, 1, 4, Direction.SOUTH);
            if (x % 2 == 1) {
                Deco.armoryRack(b, x, 3, 4, Direction.SOUTH);
            }
        }
        for (int z : new int[]{8, 15}) {
            for (int x = 13; x <= 18; x++) {
                b.set(x, 0, z, Blocks.SMOOTH_STONE);
                Deco.armoryRack(b, x, 1, z, z == 8 ? Direction.SOUTH : Direction.NORTH);
            }
            dec(b, soviet ? "rifle_rack" : "m4_rack", 12, 0, z, Direction.EAST);
        }
        for (int z = 5; z <= 19; z += 3) {
            if (z != 11) {
                dec(b, "body_armor_rack", 11, 0, z + 1, Direction.EAST);
            }
        }
        for (int x = 11; x <= 17; x++) {
            b.set(x, 0, 19, B.facing(ModBlocks.BARRACKS_LOCKER.get(), Direction.NORTH));
        }
        dec(b, soviet ? "ushanka_rack" : "pilot_helmet_stand", 18, 0, 19, Direction.NORTH);
        dec(b, soviet ? "ushanka_rack" : "pilot_helmet_stand", 19, 0, 19, Direction.NORTH);
        dec(b, soviet ? "code_safe" : "wall_safe", 22, 0, 18, Direction.WEST);
        // ---- atelier
        b.set(28, 0, 5, ModBlocks.ASSEMBLY_TABLE.get());
        b.set(28, 0, 7, ModBlocks.MODIFICATION_TABLE.get());
        b.set(28, 0, 9, ModBlocks.ARMAMENT_TABLE.get());
        dec(b, soviet ? "repair_bench" : "armorer_bench", 28, 0, 14, Direction.WEST);
        dec(b, "industrial_workbench", 28, 0, 16, Direction.WEST);
        dec(b, "gun_cleaning_bench", 28, 0, 18, Direction.WEST);
        for (int z = 14; z <= 18; z++) {
            b.set(25, 0, z, B.slab(Blocks.SMOOTH_STONE_SLAB, true));      // table d'inspection
            b.set(25, 1, z, Blocks.GREEN_CARPET);
        }
        dec(b, "oil_can_stack", 24, 0, 19, Direction.NORTH);
        for (int x = 24; x <= 27; x++) {
            b.set(x, 0, 4, Blocks.RED_CONCRETE);                          // armoires à outils
            b.set(x, 1, 4, Blocks.RED_CONCRETE);
            b.set(x, 1, 5, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH)
                    .setValue(BlockStateProperties.OPEN, true).setValue(BlockStateProperties.HALF, Half.BOTTOM));
        }
        // ---- réserve blindée : armes lourdes et explosifs
        for (int x = 3; x <= 9; x += 2) {
            dec(b, x % 4 == 3 ? "rpg_rack" : "rpg_cartel_rack", x, 0, 4, Direction.SOUTH);
        }
        for (int z = 7; z <= 17; z += 2) {
            dec(b, z % 4 == 3 ? (soviet ? "grenade_crates" : "ammo_crates_us") : "ammo_belt_crates", 3, 0, z, Direction.EAST);
        }
        for (int z = 7; z <= 9; z++) {
            dec(b, "wooden_pallet", 6, 0, z, Direction.SOUTH);
            b.set(6, 1, z, ModBlocks.AVIATION_AMMO_CRATE.get());
        }
        b.chest(5, 0, 19, Direction.NORTH, "military_base", false);
        b.chest(7, 0, 19, Direction.NORTH, "military_base", false);
        b.chest(9, 0, 17, Direction.WEST, "military_base", true);
        for (int z = 15; z <= 16; z++) {
            for (int x = 6; x <= 8; x++) {
                b.set(x, -1, z, band(x + z) ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
            }
        }
        // ---- éclairage plafonnier
        for (int x = 6; x <= 26; x += 5) {
            for (int z = 7; z <= 24; z += 5) {
                if (f.in(x, z) && !edge(f, x, z) && !(x >= 13 && x <= 19 && z >= 8 && z <= 15)) {
                    b.set(x, 9, z, Blocks.SEA_LANTERN);
                }
            }
        }
        lightGrid(b, 3, 1, 4, 27, 19);
        lightGrid(b, 18, 1, 21, 27, 27);
        // ---- façade : double porte, bandes, auvent, enseigne, drapeaux et étoile
        door(b, 22, 0, 28, Direction.SOUTH, false);
        door(b, 23, 0, 28, Direction.SOUTH, true);
        button(b, 24, 1, 29, Direction.SOUTH);
        button(b, 21, 1, 27, Direction.NORTH);
        for (int y = 0; y <= 2; y++) {
            b.set(21, y, 28, band(y) ? k.bandA : k.bandB);
            b.set(24, y, 28, band(y) ? k.bandA : k.bandB);
        }
        for (int x = 21; x <= 24; x++) {
            b.set(x, 2, 28, band(x) ? k.bandA : k.bandB);
        }
        for (int x = 20; x <= 25; x++) {
            b.set(x, 3, 29, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
            b.set(x, 3, 30, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        b.set(20, 2, 29, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        b.set(25, 2, 29, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        b.fill(19, 3, 28, 27, 8, 28, soviet ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.BLUE_CONCRETE);
        star(b, 23, 9, 28, soviet ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE, null);
        dec(b, "security_camera", 26, 3, 29, Direction.SOUTH);
        if (soviet) {
            sign(b, 19, 2, 29, Direction.SOUTH, "★", "ОРУЖЕЙНАЯ", "ВХОД", "ВОСПРЕЩЁН");
            sign(b, 26, 2, 29, Direction.SOUTH, "★", "ARMURERIE", "URSS", "★");
        } else {
            sign(b, 19, 2, 29, Direction.SOUTH, "★", "U.S. ARMORY", "Armurerie", "★");
            sign(b, 26, 2, 29, Direction.SOUTH, "AUTHORIZED", "PERSONNEL", "ONLY", "");
        }
        ScenarioBuildings.flag(b, 18, 6, 29, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 28, 6, 29, Direction.SOUTH, side);
        Deco.sandbags(b, 17, 0, 30, 19, 30);
        Deco.sandbags(b, 27, 0, 30, 30, 30);
        b.fill(19, 0, 31, 19, 1, 31, Blocks.IRON_BLOCK);
        for (int x = 20; x <= 21; x++) {
            b.set(x, 1, 31, band(x) ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
        }
        b.bot(18, 0, 29, side.ally, BotRole.SOLDIER, 2);
        b.bot(27, 0, 29, side.ally, BotRole.SOLDIER, 2);
        // ---- quai de chargement latéral (dans le creux du L)
        b.fill(5, 0, 20, 7, 2, 20, Blocks.IRON_BLOCK);                       // rideau métallique
        b.fill(3, 0, 22, 13, 0, 23, Blocks.SMOOTH_STONE);
        for (int x : new int[]{3, 13}) {
            b.fill(x, 1, 23, x, 3, 23, Blocks.IRON_BARS);
        }
        b.fill(3, 4, 21, 13, 4, 24, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        dec(b, "crate_stack", 4, 1, 22, Direction.SOUTH);
        dec(b, "wooden_pallet", 8, 1, 22, Direction.SOUTH);
        dec(b, soviet ? "grenade_crates" : "ammo_crates_us", 11, 1, 22, Direction.SOUTH);
        for (int x = 4; x <= 15; x++) {
            b.set(x, -1, 25, Blocks.YELLOW_CONCRETE);
            b.set(x, -1, 30, Blocks.YELLOW_CONCRETE);
        }
        b.milVehicle(10, 0, 27, soviet ? MilType.UAZ_469 : MilType.HUMVEE, -90);
    }

    // ================================================================ QG des missions (32 x 32)
    /** Coordonnées des officiers et du repère de construction (voir QuestGivers). */
    static void headquarters(B b, Side side) {
        boolean soviet = side == Side.SOVIET;
        Skin k = skin(soviet);
        Block wall = soviet ? Blocks.GRAY_CONCRETE : Blocks.WHITE_CONCRETE;
        Block upper = soviet ? Blocks.BRICKS : Blocks.WHITE_CONCRETE;
        Block floor = soviet ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE;
        Block roof = soviet ? Blocks.DEEPSLATE_TILES : Blocks.GRAY_CONCRETE;
        b.fill(0, -1, 0, 31, -1, 31, soviet ? Blocks.GRAY_CONCRETE : Blocks.SMOOTH_STONE);
        Foot bar = rect(1, 1, 30, 14, 2);
        Foot front = rect(8, 9, 23, 22, 2);
        Foot ground = (x, z) -> bar.in(x, z) || front.in(x, z);
        Foot barUp = rect(1, 1, 30, 11, 2);
        Foot frontUp = rect(8, 6, 23, 19, 2);
        Foot top = (x, z) -> barUp.in(x, z) || frontUp.in(x, z);
        shell(b, ground, 32, 32, 0, 5, wall, floor);
        cover(b, ground, 32, 32, 6, soviet ? Blocks.SPRUCE_PLANKS : Blocks.SMOOTH_STONE);
        shell(b, top, 32, 32, 7, 12, upper, null);
        cover(b, top, 32, 32, 13, roof);
        // fenêtres hautes, pilastres et bandeaux
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                if (edge(ground, x, z)) {
                    b.set(x, 0, z, k.dark);
                    b.set(x, 5, z, k.trim);
                    b.set(x, 6, z, k.trim);
                    if ((x + z) % 3 != 0) {
                        b.fill(x, 2, z, x, 3, z, k.glass);
                    }
                }
                if (ground.in(x, z) && !top.in(x, z)) {                          // balcon en retrait et sa rambarde
                    if (edge(ground, x, z)) {
                        bars(b, x, 7, z, !ground.in(x, z - 1) || !ground.in(x, z + 1),
                                !ground.in(x - 1, z) || !ground.in(x + 1, z));
                    } else {
                        b.set(x, 6, z, floor);
                    }
                }
                if (edge(top, x, z)) {
                    b.set(x, 12, z, k.trim);
                    if ((x + z) % 3 != 0) {
                        b.fill(x, 9, z, x, 10, z, k.glass);
                    }
                    b.set(x, 14, z, (x + z) % 2 == 0 ? upper.defaultBlockState()
                            : B.slab(Blocks.SMOOTH_STONE_SLAB, false));       // parapet à créneaux
                }
            }
        }
        for (int x = 4; x <= 28; x += 6) {
            b.fill(x, 0, 0, x, 11, 0, k.dark);
            b.set(x, 12, 0, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        for (int z : new int[]{4, 9}) {
            for (int x : new int[]{0, 31}) {
                b.fill(x, 0, z, x, 11, z, k.dark);
                b.set(x, 12, z, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            }
        }
        // ---- porche monumental, colonnes et auvent
        b.fill(14, 0, 22, 17, 3, 22, Blocks.AIR);
        b.fill(13, 0, 22, 13, 4, 22, k.trim);
        b.fill(18, 0, 22, 18, 4, 22, k.trim);
        b.fill(13, 4, 22, 18, 4, 22, k.trim);
        b.fill(8, 5, 23, 23, 5, 26, soviet ? Blocks.GRAY_CONCRETE : Blocks.WHITE_CONCRETE);
        b.fill(8, 6, 26, 23, 6, 26, k.trim);
        for (int x : new int[]{9, 12, 19, 22}) {
            b.fill(x, 0, 26, x, 4, 26, soviet ? Blocks.BRICKS : Blocks.QUARTZ_PILLAR);
            b.set(x, 0, 26, k.dark);
        }
        for (int x = 11; x <= 20; x += 3) {
            b.set(x, 5, 24, Blocks.SEA_LANTERN);
        }
        // enseigne sur la frise de l'auvent
        b.fill(10, 5, 26, 21, 5, 26, k.dark);
        if (soviet) {
            sign(b, 13, 5, 27, Direction.SOUTH, "", "ШТАБ", "И ЗАДАНИЯ", "");
            sign(b, 15, 5, 27, Direction.SOUTH, "★", "QG DES", "MISSIONS", "★");
            sign(b, 16, 5, 27, Direction.SOUTH, "★", "QG DES", "MISSIONS", "★");
            sign(b, 18, 5, 27, Direction.SOUTH, "", "ШТАБ", "И ЗАДАНИЯ", "");
        } else {
            sign(b, 13, 5, 27, Direction.SOUTH, "", "U.S. COMMAND", "& MISSIONS", "");
            sign(b, 15, 5, 27, Direction.SOUTH, "★", "QG DES", "MISSIONS", "★");
            sign(b, 16, 5, 27, Direction.SOUTH, "★", "QG DES", "MISSIONS", "★");
            sign(b, 18, 5, 27, Direction.SOUTH, "", "U.S. COMMAND", "& MISSIONS", "");
        }
        // grande étoile sur l'avant-corps à l'étage
        star(b, 15, 14, 19, soviet ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE, soviet ? Blocks.GRAY_CONCRETE : Blocks.BLUE_CONCRETE);
        ScenarioBuildings.flag(b, 10, 11, 20, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 21, 11, 20, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 3, 4, 15, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 28, 4, 15, Direction.SOUTH, side);
        // ---- parvis : allée, mâts géants, bornes et projecteurs
        b.fill(14, -1, 23, 17, -1, 31, soviet ? Blocks.RED_NETHER_BRICKS : Blocks.QUARTZ_BRICKS);
        giantFlag(b, 2, 29, soviet, 1);
        giantFlag(b, 29, 29, soviet, -1);
        for (int z = 28; z <= 31; z += 3) {
            for (int x : new int[]{12, 19}) {
                b.set(x, 0, z, Blocks.ANDESITE_WALL);
                b.set(x, 1, z, Blocks.LANTERN);
            }
        }
        dec(b, "base_floodlight", 10, 0, 30, Direction.NORTH);
        dec(b, "base_floodlight", 21, 0, 30, Direction.NORTH);
        b.bot(11, 0, 24, side.ally, BotRole.SOLDIER, 1);
        b.bot(20, 0, 24, side.ally, BotRole.SOLDIER, 1);
        // ---- toit : verrière, climatisation, passerelle, mât en treillis, parabole et balise
        for (int x = 13; x <= 18; x++) {
            for (int z = 12; z <= 16; z++) {
                b.set(x, 13, z, k.glass);
            }
        }
        for (int[] p : new int[][]{{4, 4}, {6, 4}, {25, 4}, {27, 4}}) {
            dec(b, "ac_unit", p[0], 14, p[1], Direction.SOUTH);
        }
        for (int x = 8; x <= 23; x++) {
            b.set(x, 14, 7, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        for (int y = 14; y <= 23; y++) {
            for (int x : new int[]{14, 17}) {
                for (int z : new int[]{2, 5}) {
                    b.set(x, y, z, Blocks.IRON_BARS);
                }
            }
            if (y % 3 == 1) {
                for (int i = 15; i <= 16; i++) {
                    bars(b, i, y, 2, true, false);
                    bars(b, i, y, 5, true, false);
                }
                for (int i = 3; i <= 4; i++) {
                    bars(b, 14, y, i, false, true);
                    bars(b, 17, y, i, false, true);
                }
            }
        }
        b.fill(14, 24, 2, 17, 24, 5, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        dec(b, "radar_dish", 20, 14, 3, Direction.SOUTH);
        Block beacon = soviet ? Blocks.RED_STAINED_GLASS : Blocks.BLUE_STAINED_GLASS;
        b.fill(15, 25, 3, 16, 25, 4, Blocks.SEA_LANTERN);
        b.fill(15, 26, 3, 16, 26, 4, beacon);
        b.set(15, 27, 3, Blocks.LIGHTNING_ROD);
        if (soviet) {
            for (int[] p : new int[][]{{14, 25}, {17, 25}, {13, 26}, {18, 26}, {15, 27}, {16, 27}, {15, 28}, {16, 28}}) {
                b.set(p[0], p[1], 3, Blocks.RED_CONCRETE);                // étoile au sommet du mât
            }
        }
        // ---- hall : insigne au sol, comptoir en L, officiers et tableaux de missions
        Block inlay = soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        for (int r = 0; r < 7; r++) {
            for (int c = 0; c < 7; c++) {
                b.set(12 + c, -1, 13 + r, STAR[r].charAt(c) == '#' ? inlay : soviet ? Blocks.GOLD_BLOCK : Blocks.WHITE_CONCRETE);
            }
        }
        b.set(15, -1, 12, Blocks.LODESTONE);                             // repère : le QG est construit
        Block counter = soviet ? Blocks.DARK_OAK_SLAB : Blocks.SMOOTH_QUARTZ_SLAB;
        for (int x = 9; x <= 22; x++) {
            if (x < 15 || x > 16) {
                b.set(x, 0, 9, B.slab(counter, true));
            }
        }
        for (int z = 5; z <= 8; z++) {
            b.set(9, 0, z, B.slab(counter, true));
        }
        dec(b, "computer_monitor", 11, 1, 9, Direction.NORTH);
        dec(b, "computer_monitor", 20, 1, 9, Direction.NORTH);
        for (int x = 6; x <= 26; x += 4) {
            dec(b, "mission_board", x, 1, 2, Direction.SOUTH);
            dec(b, x % 8 == 2 ? "most_wanted_board" : "map_board", x + 2 > 28 ? x - 2 : x + 2, 1, 2, Direction.SOUTH);
        }
        for (int i = 0; i < 8; i++) {
            sign(b, 6 + i * 2 + (i > 3 ? 4 : 0), 3, 2, Direction.SOUTH, "", soviet ? "ГЛАВА " + (i + 1) : "CHAPTER " + (i + 1), "", "");
        }
        for (int x = 10; x <= 12; x++) {
            b.set(x, 0, 20, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
            b.set(31 - x, 0, 20, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        dec(b, "coffee_machine", 29, 0, 11, Direction.WEST);
        dec(b, "cooler_box", 29, 0, 10, Direction.WEST);
        for (int z = 4; z <= 7; z++) {
            dec(b, "school_locker", 29, 0, z, Direction.WEST);
        }
        dec(b, soviet ? "leader_bust" : "golden_eagle", 9, 0, 16, Direction.EAST);
        dec(b, soviet ? "medal_case" : "folded_flag_case", 22, 0, 16, Direction.WEST);
        // poutres apparentes
        for (int z = 4; z <= 19; z += 5) {
            for (int x = 2; x <= 29; x++) {
                if (ground.in(x, z) && !edge(ground, x, z)) {
                    b.set(x, 5, z, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
                }
            }
        }
        // ---- escalier à l'ouest
        b.fill(3, 6, 8, 4, 6, 11, Blocks.AIR);
        for (int i = 0; i <= 6; i++) {
            for (int x = 3; x <= 4; x++) {
                if (i > 0) {
                    b.fill(x, 0, 13 - i, x, i - 1, 13 - i, k.dark);
                }
                b.set(x, i, 13 - i, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
                b.fill(x, i + 1, 13 - i, x, i + 2, 13 - i, Blocks.AIR);
            }
        }
        // ---- étage : salle de stratégie, bureaux de l'état-major et balcon
        for (int x = 13; x <= 18; x++) {
            for (int z = 9; z <= 11; z++) {
                b.set(x, 7, z, B.slab(Blocks.DARK_OAK_SLAB, true));       // table tactique
            }
            b.set(x, 7, 8, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.NORTH));
            b.set(x, 7, 12, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
        }
        dec(b, "op_plans_table", 15, 8, 10, Direction.SOUTH);
        dec(b, "model_table", 17, 8, 10, Direction.SOUTH);
        for (int x = 11; x <= 20; x += 3) {
            dec(b, "tactical_screen", x, 8, 2, Direction.SOUTH);
        }
        for (int x : new int[]{7, 24}) {
            for (int z = 2; z <= 10; z++) {
                if (z < 6 || z > 7) {
                    b.fill(x, 7, z, x, 7, z, k.dark);
                    b.fill(x, 8, z, x, 9, z, k.glass);
                }
            }
        }
        dec(b, soviet ? "general_desk" : "colonel_desk", 5, 7, 4, Direction.EAST);
        dec(b, soviet ? "general_desk" : "colonel_desk", 26, 7, 4, Direction.WEST);
        dec(b, "archive_cabinet", 2, 7, 3, Direction.EAST);
        dec(b, "filing_cabinet", 29, 7, 3, Direction.WEST);
        dec(b, soviet ? "tube_radio" : "radio_console_us", 2, 7, 5, Direction.EAST);
        dec(b, soviet ? "tube_radio" : "radio_console_us", 29, 7, 5, Direction.WEST);
        dec(b, "situation_map", 29, 8, 8, Direction.WEST);
        door(b, 10, 7, 19, Direction.SOUTH, false);
        door(b, 21, 7, 19, Direction.SOUTH, false);
        button(b, 11, 8, 20, Direction.SOUTH);
        button(b, 11, 8, 18, Direction.NORTH);
        button(b, 20, 8, 20, Direction.SOUTH);
        button(b, 20, 8, 18, Direction.NORTH);
        // ---- éclairage
        for (int x = 4; x <= 28; x += 6) {
            for (int z = 4; z <= 19; z += 5) {
                if (ground.in(x, z) && !edge(ground, x, z)) {
                    b.set(x, 6, z, Blocks.SEA_LANTERN);
                }
                if (top.in(x, z) && !edge(top, x, z)) {
                    b.set(x, 13, z, Blocks.SEA_LANTERN);
                }
            }
        }
        lightGrid(b, 2, 1, 2, 29, 21);
        lightGrid(b, 2, 8, 2, 29, 18);
        lightGrid(b, 8, 1, 22, 22, 25);
    }

    /** Mât de drapeau géant (15 blocs) avec son drapeau en blocs, visible de toute la base. */
    private static void giantFlag(B b, int x, int z, boolean soviet, int dir) {
        b.set(x, -1, z, Blocks.IRON_BLOCK);
        b.fill(x, 0, z, x, 0, z, Blocks.POLISHED_ANDESITE);
        b.fill(x, 1, z, x, 18, z, Blocks.IRON_BARS);
        b.set(x, 19, z, Blocks.GOLD_BLOCK);
        for (int i = 1; i <= 7; i++) {
            for (int y = 13; y <= 18; y++) {
                Block c;
                if (soviet) {
                    boolean star = i == 2 && y >= 15 && y <= 17 || y == 16 && (i == 1 || i == 3);
                    c = star ? Blocks.YELLOW_WOOL : Blocks.RED_WOOL;
                } else {
                    boolean canton = i <= 3 && y >= 16;
                    c = canton ? ((i + y) % 2 == 0 ? Blocks.BLUE_WOOL : Blocks.LIGHT_BLUE_WOOL)
                            : y % 2 == 0 ? Blocks.RED_WOOL : Blocks.WHITE_WOOL;
                }
                b.set(x + i * dir, y, z, c);
            }
        }
    }
}
