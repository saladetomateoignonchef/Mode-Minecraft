package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * Cité pirate flottante (80 x 80, y = 0 : dernier bloc d'eau) : barges et plates-formes reliées par
 * des passerelles et des ponts suspendus. Six quartiers : port de contrebande, marché noir couvert, taverne à étage,
 * QG du chef (point le plus haut), atelier à bateaux, miradors à projecteurs et mitrailleuses lourdes.
 */
final class PirateCity {
    private final B b;

    private PirateCity(B b) {
        this.b = b;
    }

    static void build(B b) {
        new PirateCity(b).run();
    }

    private static int noise(int x, int y, int z, int mod) {
        int h = x * 374761393 + y * 1103515245 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return Math.floorMod(h ^ (h >>> 16), mod);
    }

    private void set(int x, int y, int z, Block block) {
        b.set(x, y, z, block.defaultBlockState());
    }

    private void set(int x, int y, int z, BlockState s) {
        b.set(x, y, z, s);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        b.fill(x0, y0, z0, x1, y1, z1, block);
    }

    private void decor(int x, int y, int z, String id, Direction facing) {
        set(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    private static Block rust(int x, int y, int z) {
        int n = noise(x, y, z, 10);
        return n < 3 ? Blocks.WAXED_EXPOSED_COPPER : n < 5 ? Blocks.WAXED_WEATHERED_COPPER : n < 8 ? Blocks.BROWN_TERRACOTTA
                : n < 9 ? Blocks.DEEPSLATE_TILES : Blocks.RAW_IRON_BLOCK;
    }

    private static Block plank(int x, int z) {
        int n = noise(x, 3, z, 9);
        return n < 4 ? Blocks.SPRUCE_PLANKS : n < 6 ? Blocks.DARK_OAK_PLANKS : n < 8 ? Blocks.OAK_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD;
    }

    /** Barge : coque rouillée qui flotte (tirant d'eau 2), pont en planches disparates à y = deck, pneus en défenses. */
    private void barge(int x0, int z0, int x1, int z1, int deck) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                boolean edge = x == x0 || x == x1 || z == z0 || z == z1;
                boolean corner = (x == x0 || x == x1) && (z == z0 || z == z1);
                if (corner) {
                    continue;
                }
                set(x, -3, z, rust(x, -3, z));
                for (int y = -2; y < deck; y++) {
                    set(x, y, z, edge ? rust(x, y, z) : Blocks.AIR);
                }
                set(x, deck, z, plank(x, z));
                if (edge && noise(x, 4, z, 7) == 0) {
                    set(x, deck + 1, z, Blocks.SPRUCE_FENCE);
                }
            }
        }
        for (int x = x0 + 3; x < x1 - 1; x += 6) {                                  // pneus
            set(x, deck - 1, z0 - 1, Blocks.BLACK_CONCRETE_POWDER);
            set(x, deck - 1, z1 + 1, Blocks.BLACK_CONCRETE_POWDER);
            set(x, deck - 2, z0 - 1, Blocks.AIR);
        }
        for (int[] c : new int[][]{{x0 + 1, z0 - 1}, {x1 - 1, z1 + 1}}) {           // chaînes d'ancre
            fill(c[0], -18, c[1], c[0], deck - 2, c[1], Blocks.CHAIN);
        }
    }

    /** Pont suspendu de 3 de large, qui fléchit au milieu, garde-corps de cordes. */
    private void bridge(int x0, int z0, int x1, int z1, int y0, int y1) {
        boolean alongX = z0 == z1;
        int n = alongX ? Math.abs(x1 - x0) : Math.abs(z1 - z0);
        for (int i = 0; i <= n; i++) {
            double t = n == 0 ? 0 : i / (double) n;
            double yy = y0 + (y1 - y0) * t - Math.sin(Math.PI * t) * (n > 8 ? 1.2 : 0.4);
            int half = (int) Math.floor(yy * 2 + 0.5);                              // en demi-blocs : marches douces
            int y = Math.floorDiv(half, 2);
            boolean upper = Math.floorMod(half, 2) == 1;
            int x = alongX ? x0 + Integer.signum(x1 - x0) * i : x0, z = alongX ? z0 : z0 + Integer.signum(z1 - z0) * i;
            for (int w = -1; w <= 1; w++) {
                int bx = alongX ? x : x + w, bz = alongX ? z + w : z;
                set(bx, y, bz, B.slab(noise(bx, 5, bz, 3) == 0 ? Blocks.DARK_OAK_SLAB : Blocks.SPRUCE_SLAB, upper));
                for (int clear = 1; clear <= 3; clear++) {
                    set(bx, y + clear, bz, Blocks.AIR);
                }
            }
            if (i % 2 == 0) {
                for (int w : new int[]{-2, 2}) {
                    int bx = alongX ? x : x + w, bz = alongX ? z + w : z;
                    set(bx, y, bz, Blocks.STRIPPED_SPRUCE_LOG);
                    set(bx, y + 1, bz, Blocks.SPRUCE_FENCE);
                    if (i % 8 == 4) {
                        set(bx, y + 2, bz, Blocks.LANTERN);
                    }
                }
            }
        }
    }

    /** Conteneur rouillé de 7 x 3 x 3, ouvert à un bout. */
    private void container(int x, int y, int z, boolean alongX, Block paint, boolean loot) {
        for (int i = 0; i < 7; i++) {
            for (int w = 0; w < 3; w++) {
                for (int h = 0; h < 3; h++) {
                    int cx = alongX ? x + i : x + w, cz = alongX ? z + w : z + i;
                    boolean shell = i == 6 || w == 0 || w == 2 || h == 2;
                    set(cx, y + h, cz, shell ? (noise(cx, y + h, cz, 4) == 0 ? rust(cx, y + h, cz) : paint) : Blocks.AIR);
                }
            }
        }
        if (loot) {
            b.chest(alongX ? x + 5 : x + 1, y, alongX ? z + 1 : z + 5, alongX ? Direction.WEST : Direction.NORTH, "camp_supplies", true);
        }
    }

    private void run() {
        port();
        market();
        tavern();
        headquarters();
        dockyard();
        towers();
        wrecks();
        links();
    }

    // ------------------------------------------------------------------ 1. port de contrebande
    private void port() {
        barge(14, 62, 66, 72, 1);
        fill(18, 1, 73, 20, 1, 78, Blocks.DARK_OAK_PLANKS);                         // appontements
        fill(40, 1, 73, 42, 1, 78, Blocks.DARK_OAK_PLANKS);
        fill(62, 1, 73, 64, 1, 78, Blocks.DARK_OAK_PLANKS);
        for (int x : new int[]{18, 40, 62}) {
            for (int z = 74; z <= 78; z += 4) {
                fill(x, -6, z, x, 2, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        container(16, 2, 63, true, Blocks.RED_TERRACOTTA, true);
        container(16, 5, 63, true, Blocks.BLUE_TERRACOTTA, false);
        container(56, 2, 63, true, Blocks.GREEN_TERRACOTTA, true);
        for (int[] p : new int[][]{{26, 64}, {27, 64}, {26, 65}, {34, 70}, {52, 70}}) {
            decor(p[0], 2, p[1], p[0] % 2 == 0 ? "smuggler_crates" : "oil_drum", Direction.SOUTH);
        }
        for (int x = 24; x <= 60; x += 12) {
            decor(x, 2, 72, "tire_stack", Direction.SOUTH);
        }
        if (b.inside(46, 2, 66)) {                                                  // grue du quai, flèche vers les appontements
            var crane = ModEntities.OFFSHORE_CRANE.get().create(b.level.getLevel());
            if (crane != null) {
                BlockPos p = b.pos(46, 2, 66);
                crane.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, 0, 0);
                crane.setTurret(0);
                b.level.addFreshEntity(crane);
            }
        }
        b.milVehicle(29, -1, 77, MilType.INTERCEPTOR_BOAT, 90);
        b.milVehicle(52, -1, 77, MilType.RHIB, -90);
        b.pair(32, 2, 67, Faction.GANG, 8);
    }

    // ------------------------------------------------------------------ 2. marché noir couvert
    private void market() {
        barge(4, 30, 26, 52, 2);
        for (int x = 6; x <= 24; x += 6) {
            for (int z : new int[]{33, 49}) {
                fill(x, 3, z, x, 6, z, Blocks.STRIPPED_SPRUCE_LOG);
            }
        }
        for (int x = 5; x <= 25; x++) {                                             // bâches rapiécées
            for (int z = 32; z <= 50; z++) {
                int n = noise(x >> 2, 7, z >> 2, 4);
                Block tarp = n == 0 ? Blocks.BROWN_WOOL : n == 1 ? Blocks.GREEN_WOOL : n == 2 ? Blocks.GRAY_WOOL : Blocks.RED_WOOL;
                if (noise(x, 8, z, 23) != 0) {
                    set(x, z < 36 || z > 46 ? 6 : 7, z, tarp);
                }
            }
        }
        for (int x = 8; x <= 22; x += 7) {
            set(x, 5, 41, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            set(x, 6, 41, Blocks.CHAIN);
        }
        // l'armurier
        for (int x = 7; x <= 11; x += 2) {
            Deco.armoryRack(b, x, 3, 34, Direction.SOUTH);
        }
        fill(7, 3, 37, 11, 3, 37, Blocks.BARREL);
        b.bot(9, 3, 36, Faction.TRADER, BotRole.TRADER, 1);
        // le pirate informatique
        fill(17, 3, 37, 22, 3, 37, Blocks.POLISHED_BLACKSTONE_SLAB);
        for (int x = 17; x <= 21; x += 2) {
            decor(x, 4, 34, "computer_monitor", Direction.SOUTH);
            fill(x, 3, 34, x, 3, 34, Blocks.OBSERVER);
        }
        decor(23, 3, 34, "electrical_cabinet", Direction.SOUTH);
        b.bot(19, 3, 36, Faction.TRADER, BotRole.TRADER, 1);
        // le receleur
        fill(8, 3, 45, 13, 3, 45, Blocks.BARREL);
        decor(7, 3, 48, "code_safe", Direction.NORTH);
        decor(14, 3, 48, "safe_deposit_wall", Direction.NORTH);
        b.chest(10, 3, 48, Direction.NORTH, "cartel_safe", false);
        b.bot(11, 3, 47, Faction.TRADER, BotRole.TRADER, 1);
        for (int[] p : new int[][]{{18, 47}, {22, 46}, {5, 41}}) {
            decor(p[0], 3, p[1], "smuggler_crates", Direction.WEST);
        }
    }

    // ------------------------------------------------------------------ 3. taverne à étage
    private void tavern() {
        barge(52, 30, 76, 52, 2);
        b.walls(55, 3, 33, 73, 10, 49, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        for (int x = 55; x <= 73; x += 6) {
            fill(x, 3, 33, x, 10, 33, Blocks.STRIPPED_SPRUCE_LOG);
            fill(x, 3, 49, x, 10, 49, Blocks.STRIPPED_SPRUCE_LOG);
        }
        fill(56, 6, 34, 72, 6, 48, Blocks.SPRUCE_PLANKS);                           // étage
        for (int x = 58; x <= 70; x += 4) {
            for (int y : new int[]{4, 8}) {
                set(x, y, 33, Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.EAST, true)
                        .setValue(BlockStateProperties.WEST, true));
                set(x, y, 49, Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.EAST, true)
                        .setValue(BlockStateProperties.WEST, true));
            }
        }
        fill(55, 3, 40, 55, 5, 42, Blocks.AIR);                                    // entrée ouest
        set(55, 7, 41, Blocks.OCHRE_FROGLIGHT);                                    // enseigne au néon
        set(54, 7, 39, Blocks.PEARLESCENT_FROGLIGHT);
        set(54, 7, 43, Blocks.VERDANT_FROGLIGHT);
        for (int i = 0; i <= 9; i++) {                                              // toit de tôle
            int z0 = 32 + i, z1 = 50 - i;
            if (z0 > z1) {
                break;
            }
            for (int x = 54; x <= 74; x++) {
                set(x, 11 + i / 2, z0, B.slab(Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, i % 2 == 1));
                set(x, 11 + i / 2, z1, B.slab(Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB, i % 2 == 1));
            }
        }
        // salle : comptoir, tables de jeu, scène
        for (int z = 35; z <= 40; z++) {
            decor(70, 3, z, "bar_counter", Direction.WEST);
            set(72, 4, z, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.WEST));
        }
        b.bot(71, 3, 38, Faction.CIVILIAN, BotRole.CIVILIAN, 1);
        decor(60, 3, 36, "card_game_table", Direction.SOUTH);
        decor(64, 3, 38, "poker_table", Direction.SOUTH);
        decor(60, 3, 45, "billiard_table", Direction.EAST);
        decor(56, 4, 47, "dartboard", Direction.EAST);
        fill(65, 3, 44, 72, 3, 48, Blocks.SPRUCE_SLAB);                             // scène
        decor(71, 4, 47, "neon_jukebox", Direction.WEST);
        decor(68, 4, 46, "darbouka_drums", Direction.NORTH);
        for (int x = 59; x <= 69; x += 5) {
            set(x, 5, 41, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            set(x, 10, 41, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        // escalier et chambres
        for (int i = 0; i < 4; i++) {
            set(57 + i, 3 + i, 48, B.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST));
            fill(57 + i, 4 + i, 48, 57 + i, 7 + i, 48, Blocks.AIR);
        }
        fill(56, 7, 41, 72, 9, 41, Blocks.DARK_OAK_PLANKS);
        for (int x = 58; x <= 70; x += 6) {
            fill(x, 7, 41, x, 8, 41, Blocks.AIR);
            decor(x, 7, 35, "hammock", Direction.SOUTH);
            b.chest(x + 2, 7, 34, Direction.SOUTH, "city_house", false);
            fill(x + 3, 7, 34, x + 3, 9, 40, Blocks.DARK_OAK_PLANKS);
        }
        b.pair(62, 3, 41, Faction.GANG, 6);
    }

    // ------------------------------------------------------------------ 4. QG du chef, sur pilotis
    private void headquarters() {
        for (int x = 28; x <= 52; x += 8) {
            for (int z = 10; z <= 26; z += 8) {
                fill(x, -12, z, x, 9, z, Blocks.STRIPPED_DARK_OAK_LOG);
            }
        }
        for (int x = 28; x <= 52; x++) {
            for (int z = 10; z <= 26; z++) {
                set(x, 9, z, plank(x, z));
                if (x == 28 || x == 52 || z == 10 || z == 26) {
                    set(x, 10, z, Blocks.SPRUCE_FENCE);
                }
            }
        }
        fill(39, 10, 26, 41, 10, 26, Blocks.AIR);
        b.walls(32, 10, 12, 48, 14, 22, Blocks.DARK_OAK_PLANKS.defaultBlockState());
        fill(32, 15, 12, 48, 15, 22, Blocks.DEEPSLATE_TILE_SLAB);
        fill(39, 10, 22, 41, 12, 22, Blocks.AIR);
        for (int x = 34; x <= 46; x += 3) {
            set(x, 12, 12, Blocks.GLASS);
        }
        decor(40, 10, 16, "rebel_map_table", Direction.SOUTH);
        decor(38, 10, 16, "boss_leather_chair", Direction.EAST);
        for (int x = 34; x <= 38; x += 2) {
            set(x, 10, 13, Blocks.OBSERVER);
            decor(x, 11, 13, "tactical_screen", Direction.SOUTH);
        }
        decor(44, 11, 13, "frequency_map", Direction.SOUTH);
        decor(47, 10, 13, "code_safe", Direction.SOUTH);
        b.chest(46, 10, 13, Direction.SOUTH, "cartel_safe", false);
        b.chest(47, 10, 20, Direction.WEST, "military_crate", false);
        set(36, 14, 17, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        set(44, 14, 17, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        fill(30, 10, 12, 30, 17, 12, Blocks.IRON_BARS);                             // antennes
        set(30, 18, 12, Blocks.LIGHTNING_ROD);
        fill(50, 10, 12, 50, 14, 12, Blocks.IRON_BARS);
        set(50, 15, 12, Blocks.LIGHTNING_ROD);
        fill(40, 16, 17, 40, 24, 17, Blocks.SPRUCE_FENCE);                          // pavillon noir
        fill(41, 20, 17, 46, 23, 17, Blocks.BLACK_WOOL);
        for (int[] p : new int[][]{{43, 22}, {44, 22}, {43, 21}, {44, 21}, {43, 20}}) {
            set(p[0], p[1], 17, Blocks.WHITE_WOOL);
        }
        decor(30, 10, 24, "brazier", Direction.SOUTH);
        decor(50, 10, 24, "brazier", Direction.SOUTH);
        b.bot(40, 10, 18, Faction.GANG, BotRole.OFFICER, 4);
        b.pair(34, 10, 24, Faction.GANG, 6);
        // grand escalier depuis la place centrale (y = 2) jusqu'au QG (y = 9), palier au pied
        for (int i = 0; i <= 6; i++) {
            for (int x = 39; x <= 41; x++) {
                set(x, 9 - i, 27 + i, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
                fill(x, 10 - i, 27 + i, x, 13 - i, 27 + i, Blocks.AIR);
            }
            set(38, 10 - i, 27 + i, Blocks.SPRUCE_FENCE);
            set(42, 10 - i, 27 + i, Blocks.SPRUCE_FENCE);
        }
    }

    // ------------------------------------------------------------------ 5. atelier à bateaux (cale sèche)
    private void dockyard() {
        barge(58, 4, 76, 24, 1);
        for (int x = 62; x <= 70; x++) {                                            // cale vidée, fond à sec
            for (int z = 6; z <= 22; z++) {
                fill(x, -1, z, x, 1, z, Blocks.AIR);
                set(x, -2, z, Blocks.DARK_OAK_PLANKS);
            }
        }
        fill(61, -2, 5, 71, 1, 5, Blocks.RAW_IRON_BLOCK);
        fill(61, -2, 23, 71, 1, 23, Blocks.RAW_IRON_BLOCK);
        for (int z = 9; z <= 19; z++) {                                             // vedette en réparation sur ses tins
            int half = z < 12 ? z - 9 : 3;
            set(66, -1, z, Blocks.STRIPPED_SPRUCE_LOG);
            fill(66 - Math.min(2, half), 0, z, 66 + Math.min(2, half), 0, z, Blocks.WHITE_CONCRETE);
            fill(66 - half, 1, z, 66 + half, 1, z, noise(z, 9, 1, 5) == 0 ? Blocks.RAW_IRON_BLOCK : Blocks.WHITE_CONCRETE);
            if (half > 1) {
                fill(66 - half + 1, 1, z, 66 + half - 1, 1, z, Blocks.AIR);
            }
        }
        fill(65, 1, 17, 67, 2, 19, Blocks.LIGHT_GRAY_CONCRETE);
        fill(65, 2, 17, 67, 2, 17, Blocks.BLACK_STAINED_GLASS);
        for (int z : new int[]{8, 20}) {                                            // portique et palan
            fill(60, 2, z, 60, 8, z, Blocks.STRIPPED_SPRUCE_LOG);
            fill(72, 2, z, 72, 8, z, Blocks.STRIPPED_SPRUCE_LOG);
            fill(60, 9, z, 72, 9, z, Blocks.SPRUCE_PLANKS);
        }
        fill(66, 9, 9, 66, 9, 19, Blocks.WAXED_EXPOSED_CUT_COPPER);
        fill(66, 5, 14, 66, 8, 14, Blocks.CHAIN);
        set(73, 2, 10, Blocks.ANVIL);
        set(73, 2, 11, Blocks.SMITHING_TABLE);
        set(73, 2, 12, Blocks.CRAFTING_TABLE);
        set(73, 2, 13, Blocks.GRINDSTONE);
        decor(74, 2, 16, "oil_barrels", Direction.WEST);
        decor(59, 2, 14, "drying_fishing_net", Direction.EAST);
        b.chest(73, 2, 18, Direction.WEST, "military_crate", false);
        b.pair(59, 2, 18, Faction.GANG, 5);
    }

    // ------------------------------------------------------------------ 6. miradors
    private void towers() {
        for (int[] t : new int[][]{{8, 10, 135}, {8, 68, 45}, {74, 68, -45}}) {
            int x = t[0], z = t[1];
            barge(x - 4, z - 4, x + 4, z + 4, 1);
            for (int[] p : new int[][]{{-2, -2}, {2, -2}, {-2, 2}, {2, 2}}) {
                fill(x + p[0], 2, z + p[1], x + p[0], 11, z + p[1], Blocks.STRIPPED_SPRUCE_LOG);
            }
            fill(x - 3, 12, z - 3, x + 3, 12, z + 3, Blocks.SPRUCE_PLANKS);
            b.walls(x - 3, 13, z - 3, x + 3, 13, z + 3, Blocks.SPRUCE_FENCE.defaultBlockState());
            for (int[] p : new int[][]{{-3, -3}, {3, -3}, {-3, 3}, {3, 3}}) {
                fill(x + p[0], 13, z + p[1], x + p[0], 15, z + p[1], Blocks.SPRUCE_FENCE);
            }
            fill(x - 4, 16, z - 4, x + 4, 16, z + 4, Blocks.SPRUCE_SLAB);
            fill(x, 2, z, x, 12, z, Blocks.STRIPPED_SPRUCE_LOG);
            BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH);
            for (int y = 2; y <= 12; y++) {
                set(x, y, z + 1, ladder);
            }
            decor(x - 2, 13, z - 2, "aa_searchlight", Direction.NORTH);
            set(x, 15, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
            b.turret(x + 1, 13, z - 1, MountedGunEntity.Kind.DSHK, t[2], Faction.GANG);
        }
    }

    // ------------------------------------------------------------------ épaves tout autour
    private void wrecks() {
        for (int[] w : new int[][]{{2, 56, 1}, {60, 56, 0}, {16, 2, 0}}) {
            boolean alongX = w[2] == 1 || w[2] == 0;
            for (int i = 0; i < 14; i++) {
                int half = i < 3 ? i + 1 : i > 10 ? 2 : 3;
                int sink = i / 5;
                for (int u = -half; u <= half; u++) {
                    int x = w[0] + (alongX ? i : u + 3), z = w[1] + (alongX ? u + 3 : i);
                    set(x, -2 - sink, z, rust(x, -2, z));
                    boolean side = Math.abs(u) == half || i == 0 || i == 13;
                    for (int y = -1 - sink; y <= 1 - sink; y++) {
                        set(x, y, z, side ? (y > 0 && noise(x, y, z, 5) == 0 ? Blocks.AIR : rust(x, y, z)) : Blocks.AIR);
                    }
                }
            }
            fill(w[0] + 10, -3, w[1] + 3, w[0] + 10, 6, w[1] + 3, Blocks.STRIPPED_DARK_OAK_LOG);   // mât brisé
            decor(w[0] + 10, 7, w[1] + 3, "torn_flag", Direction.SOUTH);
        }
    }

    // ------------------------------------------------------------------ place centrale et liaisons
    private void links() {
        barge(30, 36, 48, 52, 2);
        fill(32, 3, 44, 32, 6, 44, Blocks.SPRUCE_FENCE);
        set(32, 7, 44, Blocks.LANTERN);
        fill(46, 3, 44, 46, 6, 44, Blocks.SPRUCE_FENCE);
        set(46, 7, 44, Blocks.LANTERN);
        decor(39, 3, 44, "brazier", Direction.SOUTH);
        for (int[] p : new int[][]{{33, 38}, {34, 38}, {45, 49}}) {
            decor(p[0], 3, p[1], "broken_crates", Direction.SOUTH);
        }
        decor(31, 3, 50, "cargo_net_bundle", Direction.EAST);
        b.pair(38, 3, 46, Faction.GANG, 8);
        bridge(27, 42, 29, 42, 2, 2);                                               // place ↔ marché
        bridge(49, 41, 51, 41, 2, 2);                                               // place ↔ taverne
        bridge(39, 53, 39, 61, 2, 1);                                               // place ↔ port
        fill(38, 2, 34, 42, 2, 35, Blocks.SPRUCE_PLANKS);                           // pied du grand escalier
        bridge(8, 15, 8, 29, 1, 2);                                                 // mirador nord-ouest ↔ marché
        bridge(8, 53, 8, 63, 2, 1);                                                 // marché ↔ mirador sud-ouest
        bridge(12, 68, 14, 68, 1, 1);                                               // mirador sud-ouest ↔ port
        bridge(67, 68, 69, 68, 1, 1);                                               // port ↔ mirador sud-est
        bridge(66, 25, 66, 29, 1, 2);                                               // cale ↔ taverne
    }
}
