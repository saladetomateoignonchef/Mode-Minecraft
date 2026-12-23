package fr.modeminecraft.world.city;

import fr.modeminecraft.block.western.SignBoardBlock;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.function.IntUnaryOperator;

/**
 * La ville western : bâtiments à fausse façade et trottoir de planches (saloon, hôtel, shérif, banque, boutiques), église
 * blanche à clocher et cimetière de Boot Hill. Tout est dessiné façade au nord, puis retourné si la rue est au sud.
 */
final class Western {
    private final B b;
    private final boolean mirror;
    private final int depth;

    private Western(B b, boolean mirror, int depth) {
        this.b = b;
        this.mirror = mirror;
        this.depth = depth;
    }

    // ------------------------------------------------------------------ outils (coordonnées « façade au nord »)
    private int mz(int z) {
        return mirror ? depth - 1 - z : z;
    }

    private Direction md(Direction d) {
        return mirror && d.getAxis() == Direction.Axis.Z ? d.getOpposite() : d;
    }

    private void set(int x, int y, int z, BlockState s) {
        b.set(x, y, mz(z), mirror ? s.mirror(Mirror.LEFT_RIGHT) : s);
    }

    private void set(int x, int y, int z, Block block) {
        set(x, y, z, block.defaultBlockState());
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = x0; x <= x1; x++) {
            for (int y = y0; y <= y1; y++) {
                for (int z = z0; z <= z1; z++) {
                    set(x, y, z, s);
                }
            }
        }
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    private void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z0, block);
        fill(x0, y0, z1, x1, y1, z1, block);
        fill(x0, y0, z0, x0, y1, z1, block);
        fill(x1, y0, z0, x1, y1, z1, block);
    }

    private void deco(String id, int x, int y, int z, Direction facing) {
        set(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    private void put(Block block, int x, int y, int z, Direction facing) {
        set(x, y, z, B.facing(block, facing));
    }

    private void stair(Block block, int x, int y, int z, Direction facing) {
        set(x, y, z, B.stairs(block, facing));
    }

    private void slab(Block block, int x, int y, int z, boolean top) {
        set(x, y, z, B.slab(block, top));
    }

    private void lantern(int x, int y, int z) {
        set(x, y, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    private void chest(int x, int y, int z, Direction facing, String loot) {
        b.chest(x, y, mz(z), md(facing), loot, true);
    }

    private void bot(int x, int y, int z, Faction f, BotRole role, int home) {
        b.bot(x, y, mz(z), f, role, home);
    }

    /** Enseigne de quatre blocs, à gauche en x = `x` une fois dans le monde ; sa face regarde la rue. */
    private void sign(SignBoardBlock.Name name, int x, int y, int z) {
        for (int part = 0; part < 4; part++) {
            int at = mirror ? x + part : x + 3 - part;
            b.set(at, y, mz(z), ModBlocks.WESTERN_SIGN.get().defaultBlockState()
                    .setValue(SignBoardBlock.FACING, md(Direction.NORTH))
                    .setValue(SignBoardBlock.NAME, name).setValue(SignBoardBlock.PART, part));
        }
    }

    private void variant(Block block, int x, int y, int z, int variant) {
        set(x, y, z, B.facing(block, Direction.NORTH).setValue(fr.modeminecraft.block.city.VariantDecoBlock.VARIANT, variant & 3));
    }

    // ================================================================ rue principale
    static void building(B b, int dx, int dz, double h, String kind) {
        Western w = new Western(b, dz < 0, 16);
        switch (kind) {
            case "saloon" -> w.saloon();
            case "hotel" -> w.hotel();
            case "sheriff" -> w.sheriff();
            case "bank" -> w.bank();
            case "store" -> w.store();
            default -> w.smallShops(Math.floorMod(dx * 3 + dz, 4));
        }
    }

    /** Marches, trottoir de planches et auvent sur poteaux devant la façade (z = 3). */
    private void boardwalk(int x0, int x1, int roofY) {
        for (int x = 0; x < 16; x++) {
            stair(Blocks.SPRUCE_STAIRS, x, 0, 0, Direction.SOUTH);
        }
        fill(0, 0, 1, 15, 0, 2, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{x0, (x0 + x1) / 2 - 2, (x0 + x1) / 2 + 3, x1}) {
            fill(x, 1, 1, x, roofY - 1, 1, Blocks.SPRUCE_FENCE);
        }
        for (int x = x0; x <= x1; x++) {
            slab(Blocks.SPRUCE_SLAB, x, roofY, 1, false);
            slab(Blocks.SPRUCE_SLAB, x, roofY, 2, false);
        }
        lantern(x0 + 2, roofY - 1, 2);
        lantern(x1 - 2, roofY - 1, 2);
    }

    /** Corps du bâtiment : plancher, murs, toit plat derrière la fausse façade, fenêtres et porte. */
    private void body(int x0, int x1, int floors, Block wall, Block floor) {
        int roof = floors * 5;
        fill(x0, 0, 3, x1, 0, 14, floor);
        for (int f = 0; f < floors; f++) {
            int y = f * 5;
            walls(x0, y + 1, 3, x1, y + 4, 14, wall);
            fill(x0 + 1, y + 1, 4, x1 - 1, y + 4, 13, Blocks.AIR);
            if (f > 0) {
                fill(x0, y, 3, x1, y, 14, floor);
            }
            for (int z : new int[]{7, 11}) {                                   // petites fenêtres latérales
                set(x0, y + 2, z, Blocks.GLASS);
                set(x1, y + 2, z, Blocks.GLASS);
            }
            lantern((x0 + x1) / 2, y + 4, 9);
        }
        fill(x0, roof, 3, x1, roof, 14, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{x0, x1}) {                                      // poteaux d'angle en saillie
            fill(x, 1, 2, x, roof - 1, 2, Blocks.STRIPPED_DARK_OAK_LOG);
        }
    }

    /** Fausse façade : monte au-dessus du toit selon `rise`, coiffée d'une moulure. */
    private void falseFront(int x0, int x1, int roof, Block panel, IntUnaryOperator rise) {
        for (int x = x0; x <= x1; x++) {
            int top = roof + rise.applyAsInt(x);
            fill(x, roof, 3, x, top, 3, panel);
            slab(Blocks.DARK_OAK_SLAB, x, top + 1, 3, false);
        }
    }

    private void frontOpenings(int x0, int x1, int y, boolean door) {
        for (int x : new int[]{x0 + 2, x1 - 3}) {
            fill(x, y + 2, 3, x + 1, y + 3, 3, Blocks.GLASS);
        }
        if (door) {
            fill(7, y + 1, 3, 8, y + 2, 3, Blocks.AIR);
        }
    }

    private void saloon() {
        body(1, 14, 2, Blocks.SPRUCE_PLANKS, Blocks.DARK_OAK_PLANKS);
        boardwalk(1, 14, 5);
        falseFront(1, 14, 10, Blocks.RED_TERRACOTTA, x -> 1 + (int) Math.round(3 * Math.sqrt(Math.max(0, 1 - Math.pow((x - 7.5) / 6.8, 2)))));
        sign(SignBoardBlock.Name.SALOON, 6, 11, 2);
        frontOpenings(1, 14, 0, true);
        frontOpenings(1, 14, 5, true);
        for (int x = 7; x <= 8; x++) {
            deco("saloon_doors", x, 1, 3, Direction.NORTH);
        }
        for (int x = 1; x <= 14; x++) {                                        // garde-corps du balcon
            set(x, 6, 1, Blocks.SPRUCE_FENCE);
        }
        // bar, bouteilles, piano, lustre et tables de poker
        for (int x = 4; x <= 9; x++) {
            deco("bar_counter", x, 1, 11, Direction.NORTH);
            set(x, 2, 13, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF,
                    net.minecraft.world.level.block.state.properties.Half.TOP));
            set(x, 3, 13, x % 2 == 0 ? Blocks.BREWING_STAND : Blocks.FLOWER_POT);
            set(x, 1, 13, Blocks.BARREL);
        }
        deco("upright_piano", 13, 1, 6, Direction.WEST);
        deco("chandelier", 7, 4, 8, Direction.NORTH);
        for (int[] t : new int[][]{{4, 6}, {10, 8}}) {
            deco("poker_table", t[0], 1, t[1], Direction.NORTH);
            stair(Blocks.SPRUCE_STAIRS, t[0] - 1, 1, t[1], Direction.WEST);
            stair(Blocks.SPRUCE_STAIRS, t[0] + 1, 1, t[1], Direction.EAST);
        }
        set(2, 1, 4, ModBlocks.AMBIENT_SPEAKER.get().defaultBlockState()
                .setValue(fr.modeminecraft.block.city.AmbientSpeakerBlock.KIND, fr.modeminecraft.block.city.AmbientSpeakerBlock.Kind.SALOON));
        // escalier vers les chambres
        for (int i = 0; i < 5; i++) {
            fill(2, i + 2, 8 + i, 2, 5, 8 + i, Blocks.AIR);
            stair(Blocks.SPRUCE_STAIRS, 2, i + 1, 8 + i, Direction.SOUTH);
        }
        rooms(1, 14, 5);
        bot(6, 1, 12, Faction.TRADER, BotRole.TRADER, 3);
        bot(10, 1, 6, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
        streetProps();
    }

    /** Étage : deux chambres séparées par une cloison, lits, chevets et coffres. */
    private void rooms(int x0, int x1, int y) {
        fill(8, y + 1, 8, 8, y + 4, 13, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{x0 + 3, x1 - 2}) {
            deco("iron_bed", x, y + 1, 12, Direction.NORTH);
            deco("nightstand", x + 1, y + 1, 13, Direction.NORTH);
            set(x + 1, y + 2, 13, Blocks.LANTERN);
        }
        chest(x1 - 1, y + 1, 9, Direction.WEST, "city_house");
    }

    private void hotel() {
        body(1, 14, 2, Blocks.STRIPPED_OAK_LOG, Blocks.SPRUCE_PLANKS);
        boardwalk(1, 14, 5);
        // double véranda : second auvent au-dessus du balcon
        for (int x = 1; x <= 14; x++) {
            set(x, 6, 1, Blocks.BIRCH_FENCE);
            slab(Blocks.SPRUCE_SLAB, x, 10, 1, false);
            slab(Blocks.SPRUCE_SLAB, x, 10, 2, false);
        }
        for (int x : new int[]{1, 5, 10, 14}) {
            fill(x, 7, 1, x, 9, 1, Blocks.BIRCH_FENCE);
        }
        falseFront(1, 14, 10, Blocks.WHITE_TERRACOTTA, x -> x >= 5 && x <= 10 ? 4 : x >= 3 && x <= 12 ? 2 : 1);
        sign(SignBoardBlock.Name.HOTEL, 6, 12, 2);
        frontOpenings(1, 14, 0, true);
        frontOpenings(1, 14, 5, true);
        deco("office_desk", 4, 1, 9, Direction.NORTH);
        deco("call_bell", 5, 1, 9, Direction.NORTH);
        deco("armchair", 12, 1, 6, Direction.WEST);
        deco("armchair", 12, 1, 8, Direction.WEST);
        deco("coffee_table", 11, 1, 7, Direction.NORTH);
        deco("fireplace", 9, 1, 13, Direction.NORTH);
        deco("chandelier", 7, 4, 8, Direction.NORTH);
        for (int i = 0; i < 5; i++) {
            fill(2, i + 2, 8 + i, 2, 5, 8 + i, Blocks.AIR);
            stair(Blocks.SPRUCE_STAIRS, 2, i + 1, 8 + i, Direction.SOUTH);
        }
        rooms(1, 14, 5);
        bot(4, 1, 10, Faction.CIVILIAN, BotRole.CIVILIAN, 3);
        streetProps();
    }

    private void sheriff() {
        // bloc de cellules en pierre à gauche, bureau en bois vert sauge à droite
        body(1, 14, 1, Blocks.GREEN_TERRACOTTA, Blocks.SPRUCE_PLANKS);
        walls(1, 1, 3, 6, 4, 14, Blocks.STONE_BRICKS);
        fill(1, 0, 4, 5, 0, 13, Blocks.SMOOTH_STONE);
        fill(2, 1, 4, 5, 4, 13, Blocks.AIR);
        boardwalk(1, 14, 4);
        for (int x : new int[]{1, 6, 14}) {
            fill(x, 1, 2, x, 4, 2, Blocks.STRIPPED_DARK_OAK_LOG);
        }
        falseFront(1, 14, 5, Blocks.ACACIA_PLANKS, x -> 1 + Math.max(0, 5 - (int) Math.round(Math.abs(x - 7.5) * 0.8)));
        sign(SignBoardBlock.Name.SHERIFF, 6, 6, 2);
        put(ModBlocks.SHERIFF_STAR.get(), 8, 8, 2, Direction.NORTH);
        for (int x = 1; x <= 14; x++) {                                        // balustrade de toit en bois sombre
            set(x, 6, 14, Blocks.DARK_OAK_FENCE);
        }
        fill(13, 1, 14, 13, 9, 14, Blocks.BRICKS);                             // cheminée
        fill(9, 1, 3, 10, 2, 3, Blocks.AIR);                                   // porte du bureau
        fill(7, 2, 3, 7, 3, 3, Blocks.GLASS);
        fill(12, 2, 3, 13, 3, 3, Blocks.GLASS);
        // fenêtre de cellule à barreaux et volets
        fill(3, 2, 3, 3, 3, 3, Blocks.IRON_BARS);
        for (int y = 2; y <= 3; y++) {
            for (int x : new int[]{2, 4}) {
                set(x, y, 2, Blocks.DARK_OAK_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH)
                        .setValue(BlockStateProperties.OPEN, true));
            }
        }
        // deux cellules : barreaux, porte, couchette, seau, lucarne haute
        fill(5, 1, 4, 5, 3, 13, Blocks.IRON_BARS);
        fill(2, 1, 8, 4, 4, 8, Blocks.STONE_BRICKS);
        for (int z : new int[]{6, 11}) {
            fill(5, 1, z, 6, 2, z, Blocks.AIR);                              // passage depuis le bureau à travers le mur
            Deco.door(b, 5, 1, mz(z), Direction.WEST, ModBlocks.LOCKED_METAL_DOOR.get());
            deco("iron_bed", 2, 1, z - 1, Direction.EAST);
            deco("bucket_ladle", 2, 1, z + 1, Direction.EAST);
            set(1, 3, z, Blocks.IRON_BARS);
        }
        // bureau : le shérif derrière, face à la porte
        deco("office_desk", 10, 1, 10, Direction.NORTH);
        deco("office_chair", 10, 1, 11, Direction.NORTH);
        set(10, 2, 10, Blocks.FLOWER_POT);
        set(11, 1, 10, Blocks.BARREL);
        set(11, 2, 10, Blocks.LANTERN);
        deco("rifle_rack", 13, 1, 7, Direction.WEST);
        deco("wall_safe", 13, 1, 11, Direction.WEST);
        deco("wanted_poster", 8, 2, 13, Direction.NORTH);
        deco("map_board", 10, 2, 13, Direction.NORTH);
        set(12, 1, 13, Blocks.BLAST_FURNACE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        lantern(3, 4, 6);
        lantern(3, 4, 11);
        chest(13, 1, 9, Direction.WEST, "city_armory");
        bot(10, 1, 11, Faction.SHERIFF, BotRole.OFFICER, 6);
        bot(3, 1, 5, Faction.SHERIFF, BotRole.CONTRACTOR, 2);
        deco("wanted_poster", 8, 2, 2, Direction.NORTH);
        put(ModBlocks.ROCKING_CHAIR.get(), 12, 1, 2, Direction.NORTH);
        set(14, 1, 1, Blocks.BARREL);
        streetProps();
    }

    private void bank() {
        body(1, 14, 1, Blocks.BRICKS, Blocks.SMOOTH_STONE);
        boardwalk(1, 14, 4);
        falseFront(1, 14, 5, Blocks.BRICKS, x -> x >= 5 && x <= 10 ? 4 : x >= 3 && x <= 12 ? 2 : 1);
        for (int x : new int[]{2, 13}) {
            fill(x, 5, 3, x, 6, 3, Blocks.SMOOTH_QUARTZ);
        }
        sign(SignBoardBlock.Name.BANK, 6, 6, 2);
        frontOpenings(1, 14, 0, true);
        fill(2, 1, 8, 13, 1, 8, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
        fill(2, 3, 8, 13, 3, 8, Blocks.IRON_BARS);
        fill(7, 1, 8, 7, 3, 8, Blocks.AIR);
        Deco.door(b, 7, 1, mz(8), md(Direction.NORTH), ModBlocks.LOCKED_WOODEN_DOOR.get());
        CityGen.cashRegister(b, 4, 2, mz(8), md(Direction.NORTH));
        CityGen.cashRegister(b, 11, 2, mz(8), md(Direction.NORTH));
        walls(2, 1, 10, 6, 4, 13, Blocks.IRON_BLOCK);
        fill(3, 1, 11, 5, 3, 12, Blocks.AIR);
        CityGen.vaultDoor(b, 6, 1, mz(11), Direction.EAST, 1);
        chest(3, 1, 11, Direction.EAST, "bank_vault");
        chest(3, 1, 12, Direction.EAST, "bank_vault");
        set(4, 1, 12, Blocks.GOLD_BLOCK);
        deco("code_safe", 13, 1, 12, Direction.WEST);
        deco("office_desk", 10, 1, 12, Direction.NORTH);
        bot(10, 1, 11, Faction.SHERIFF, BotRole.SOLDIER, 5);
        streetProps();
    }

    /** Boutique d'angle à auvent en L et deux cheminées de brique. */
    private void store() {
        body(2, 13, 1, Blocks.STRIPPED_SPRUCE_LOG, Blocks.OAK_PLANKS);
        boardwalk(0, 13, 4);
        fill(0, 0, 3, 1, 0, 14, Blocks.SPRUCE_PLANKS);                         // retour de l'auvent sur le côté
        for (int z = 3; z <= 14; z++) {
            slab(Blocks.SPRUCE_SLAB, 0, 4, z, false);
            slab(Blocks.SPRUCE_SLAB, 1, 4, z, false);
        }
        for (int z : new int[]{5, 9, 14}) {
            fill(0, 1, z, 0, 3, z, Blocks.SPRUCE_FENCE);
        }
        falseFront(2, 13, 5, Blocks.BLUE_TERRACOTTA, x -> x >= 4 && x <= 11 ? 3 : 1);
        sign(SignBoardBlock.Name.GENERAL_STORE, 6, 6, 2);
        for (int x : new int[]{3, 12}) {
            fill(x, 1, 14, x, 8, 14, Blocks.BRICKS);
            set(x, 9, 14, Blocks.CAMPFIRE);
        }
        frontOpenings(2, 13, 0, true);
        for (int x = 3; x <= 12; x += 2) {
            deco("canned_goods_shelf", x, 1, 13, Direction.NORTH);
            set(x + (x < 12 ? 1 : 0), 1, 13, Blocks.BARREL);
        }
        fill(4, 1, 9, 9, 1, 9, B.slab(Blocks.SPRUCE_SLAB, true));
        set(5, 2, 9, Blocks.FLOWER_POT);
        set(8, 2, 9, Blocks.LANTERN);
        chest(12, 1, 6, Direction.WEST, "city_shop");
        set(12, 1, 8, Blocks.HAY_BLOCK);
        set(3, 1, 5, Blocks.BARREL);
        set(3, 2, 5, Blocks.BARREL);
        bot(7, 1, 11, Faction.CIVILIAN, BotRole.CIVILIAN, 4);
        streetProps();
    }

    /** Deux échoppes étroites côte à côte, de façades différentes. */
    private void smallShops(int choice) {
        for (int x = 0; x < 16; x++) {
            stair(Blocks.SPRUCE_STAIRS, x, 0, 0, Direction.SOUTH);
        }
        fill(0, 0, 1, 15, 0, 2, Blocks.SPRUCE_PLANKS);
        SignBoardBlock.Name[] names = {SignBoardBlock.Name.MEATS, SignBoardBlock.Name.BLACKSMITH, SignBoardBlock.Name.STABLE,
                SignBoardBlock.Name.GENERAL_STORE};
        Block[][] looks = {{Blocks.SPRUCE_PLANKS, Blocks.GREEN_TERRACOTTA}, {Blocks.STRIPPED_SPRUCE_LOG, Blocks.GRAY_TERRACOTTA},
                {Blocks.DARK_OAK_PLANKS, Blocks.BROWN_TERRACOTTA}, {Blocks.OAK_PLANKS, Blocks.YELLOW_TERRACOTTA}};
        for (int i = 0; i < 2; i++) {
            int x0 = i * 8, x1 = x0 + 6, k = (choice + i) % 4;
            body(x0, x1, 1, looks[k][0], Blocks.SPRUCE_PLANKS);
            int style = (choice + i) % 3, mid = x0 + 3;
            falseFront(x0, x1, 5, looks[k][1], x -> style == 0 ? 2 : style == 1 ? 1 + Math.max(0, 3 - Math.abs(x - mid)) : Math.abs(x - mid) <= 1 ? 3 : 1);
            sign(names[k], x0 + 1, 5, 2);
            for (int x = x0; x <= x1; x++) {
                slab(Blocks.SPRUCE_SLAB, x, 4, 2, false);
                slab(Blocks.SPRUCE_SLAB, x, 4, 1, false);
            }
            fill(x0, 1, 1, x0, 3, 1, Blocks.SPRUCE_FENCE);
            fill(x1, 1, 1, x1, 3, 1, Blocks.SPRUCE_FENCE);
            fill(x0 + 1, 1, 3, x0 + 1, 2, 3, Blocks.AIR);
            fill(x0 + 3, 2, 3, x0 + 5, 3, 3, Blocks.GLASS);
            fill(x0 + 1, 1, 8, x0 + 4, 1, 8, B.slab(Blocks.SPRUCE_SLAB, true));
            set(x0 + 2, 2, 8, Blocks.LANTERN);
            switch (k) {
                case 0 -> {
                    set(x0 + 2, 1, 12, Blocks.SMOKER);
                    set(x0 + 4, 3, 12, Blocks.CHAIN);
                    set(x0 + 4, 4, 12, Blocks.CHAIN);
                }
                case 1 -> {
                    set(x0 + 2, 1, 12, Blocks.ANVIL);
                    set(x0 + 4, 1, 12, Blocks.BLAST_FURNACE);
                    set(x0 + 4, 1, 10, Blocks.GRINDSTONE);
                }
                case 2 -> {
                    fill(x0 + 1, 1, 12, x0 + 2, 2, 13, Blocks.HAY_BLOCK);
                    deco("water_trough", x0 + 4, 1, 12, Direction.NORTH);
                }
                default -> {
                    deco("canned_goods_shelf", x0 + 2, 1, 13, Direction.NORTH);
                    deco("canned_goods_shelf", x0 + 4, 1, 13, Direction.NORTH);
                }
            }
            chest(x0 + 5, 1, 13, Direction.NORTH, "city_shop");
            bot(x0 + 3, 1, 10, i == 0 ? Faction.TRADER : Faction.CIVILIAN, i == 0 ? BotRole.TRADER : BotRole.CIVILIAN, 4);
        }
        streetProps();
    }

    /** Barres d'attache, abreuvoir et tonneaux le long de la rue. */
    private void streetProps() {
        for (int x : new int[]{2, 3, 12, 13}) {
            put(ModBlocks.HITCHING_POST.get(), x, 0, 0, Direction.NORTH);
        }
        deco("water_trough", 4, 0, 0, Direction.NORTH);
        set(15, 1, 2, Blocks.BARREL);
    }

    // ================================================================ église (16 x 32, façade sur la rue)
    static void church(B b, boolean streetSouth) {
        Western w = new Western(b, streetSouth, 32);
        b.ground(0, 0, 15, 31, Blocks.RED_SAND.defaultBlockState(), Blocks.TERRACOTTA.defaultBlockState(), 34);
        w.church();
    }

    private void church() {
        // clôture blanche, portail ouvert
        walls(0, 0, 0, 15, 0, 31, Blocks.BIRCH_FENCE);
        fill(6, 0, 0, 9, 0, 0, Blocks.AIR);
        for (int z = 0; z <= 5; z++) {
            fill(7, -1, z, 8, -1, z, Blocks.COARSE_DIRT);
        }
        // nef : plancher, bardage blanc vertical, toit métallique très pentu débordant
        fill(2, 0, 9, 13, 0, 27, Blocks.SPRUCE_PLANKS);
        for (int x = 1; x <= 14; x++) {
            int k = Math.min(x - 1, 14 - x);
            int top = k <= 3 ? 3 + 2 * k : 9 + (k - 3);
            for (int z = 8; z <= 28; z++) {
                fill(x, top, z, x, top + (k < 6 ? 1 : 0), z, Blocks.GRAY_CONCRETE);
            }
            if (x >= 2 && x <= 13) {                                           // pignons
                fill(x, 1, 9, x, top - 1, 9, Blocks.QUARTZ_PILLAR);
                fill(x, 1, 27, x, top - 1, 27, Blocks.QUARTZ_PILLAR);
            }
        }
        for (int x : new int[]{2, 13}) {
            fill(x, 1, 9, x, 4, 27, Blocks.QUARTZ_PILLAR);
            for (int z = 13; z <= 23; z += 5) {
                fill(x, 2, z, x, 3, z, Blocks.BLACK_STAINED_GLASS);
            }
        }
        // porche, marches, rampe à garde-corps
        fill(5, 0, 7, 10, 0, 8, Blocks.SPRUCE_PLANKS);
        for (int x = 5; x <= 10; x++) {
            stair(Blocks.SPRUCE_STAIRS, x, 0, 6, Direction.SOUTH);
        }
        slab(Blocks.SPRUCE_SLAB, 11, 0, 6, false);
        slab(Blocks.SPRUCE_SLAB, 11, 0, 7, false);
        fill(12, 0, 5, 12, 0, 8, Blocks.BIRCH_FENCE);
        // double porte en chêne clair, lanterne, fenêtre en arc et croix blanche
        for (int x = 7; x <= 8; x++) {
            Deco.door(b, x, 1, mz(9), md(Direction.SOUTH), Blocks.BIRCH_DOOR);
        }
        fill(6, 4, 9, 9, 6, 9, Blocks.BLACK_STAINED_GLASS);
        fill(7, 7, 9, 8, 7, 9, Blocks.BLACK_STAINED_GLASS);
        fill(7, 4, 8, 7, 7, 8, Blocks.BIRCH_FENCE);
        set(6, 6, 8, Blocks.BIRCH_FENCE);
        set(8, 6, 8, Blocks.BIRCH_FENCE);
        lantern(8, 3, 8);                                                       // au-dessus de la porte, pas devant
        set(8, 4, 8, B.slab(Blocks.SPRUCE_SLAB, false));
        // beffroi ouvert, cloche, flèche en bardeaux bruns et grande croix
        for (int x : new int[]{6, 10}) {
            for (int z : new int[]{9, 13}) {
                fill(x, 11, z, x, 16, z, Blocks.QUARTZ_PILLAR);
            }
        }
        fill(6, 12, 9, 10, 12, 13, Blocks.SPRUCE_PLANKS);
        fill(6, 17, 9, 10, 17, 13, Blocks.QUARTZ_BLOCK);
        set(8, 16, 11, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        fill(6, 18, 9, 10, 18, 13, Blocks.DARK_OAK_PLANKS);
        fill(7, 19, 10, 9, 19, 12, Blocks.DARK_OAK_PLANKS);
        set(8, 20, 11, Blocks.DARK_OAK_PLANKS);
        fill(8, 21, 11, 8, 24, 11, Blocks.SPRUCE_FENCE);
        set(7, 23, 11, Blocks.SPRUCE_FENCE);
        set(9, 23, 11, Blocks.SPRUCE_FENCE);
        for (int y = 1; y <= 15; y++) {
            deco_(ModBlocks.BELL_ROPE.get(), 8, y, 11);
        }
        // intérieur : bancs, estrade, autel, cierges, lutrin, croix, lustres
        for (int z = 13; z <= 21; z += 2) {
            for (int x : new int[]{3, 4, 5, 10, 11, 12}) {
                stair(Blocks.SPRUCE_STAIRS, x, 1, z, Direction.NORTH);
            }
        }
        fill(3, 1, 24, 12, 1, 26, B.slab(Blocks.BIRCH_SLAB, false));
        fill(6, 1, 25, 9, 1, 25, Blocks.QUARTZ_BLOCK);
        set(6, 2, 25, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        set(9, 2, 25, Blocks.CANDLE.defaultBlockState().setValue(BlockStateProperties.CANDLES, 3).setValue(BlockStateProperties.LIT, true));
        set(7, 2, 25, Blocks.FLOWER_POT);
        put(Blocks.LECTERN, 10, 1, 23, Direction.NORTH);
        fill(7, 3, 26, 7, 7, 26, Blocks.DARK_OAK_PLANKS);
        fill(6, 6, 26, 8, 6, 26, Blocks.DARK_OAK_PLANKS);
        for (int z : new int[]{14, 20}) {
            fill(7, 9, z, 7, 11, z, Blocks.CHAIN);
            deco("chandelier", 7, 8, z, Direction.NORTH);
        }
        for (int z = 11; z <= 25; z += 7) {
            set(3, 3, z, Blocks.LANTERN);
            set(12, 3, z, Blocks.LANTERN);
            slab(Blocks.SPRUCE_SLAB, 3, 2, z, true);
            slab(Blocks.SPRUCE_SLAB, 12, 2, z, true);
        }
        // abords : cactus, diligence rouge à roues jaunes, éolienne, panneau
        deco("saguaro_cactus", 1, 0, 6, Direction.NORTH);
        deco("saguaro_cactus", 14, 0, 29, Direction.NORTH);
        deco("barrel_cactus", 14, 0, 3, Direction.NORTH);
        fill(2, 1, 2, 4, 2, 3, Blocks.RED_CONCRETE);
        fill(3, 2, 2, 3, 2, 3, Blocks.GLASS);
        fill(2, 3, 2, 4, 3, 3, B.slab(Blocks.SPRUCE_SLAB, false));
        for (int x : new int[]{2, 4}) {
            deco("wagon_wheel", x, 0, 1, Direction.NORTH);
            deco("wagon_wheel", x, 0, 4, Direction.SOUTH);
            set(x, 0, 2, Blocks.YELLOW_CONCRETE);
        }
        deco("wind_pump", 2, 0, 29, Direction.NORTH);
        fill(12, 0, 2, 12, 1, 2, Blocks.SPRUCE_FENCE);
        sign(SignBoardBlock.Name.CEMETERY, 3, 0, 30);
        bot(7, 1, 23, Faction.CIVILIAN, BotRole.CIVILIAN, 4);
    }

    private void deco_(Block block, int x, int y, int z) {
        put(block, x, y, z, Direction.NORTH);
    }

    // ================================================================ cimetière de Boot Hill (32 x 32)
    static void cemetery(B b, boolean streetSouth) {
        Western w = new Western(b, streetSouth, 32);
        b.ground(0, 0, 31, 31, Blocks.RED_SAND.defaultBlockState(), Blocks.TERRACOTTA.defaultBlockState(), 26);
        w.cemetery();
    }

    /** Hauteur de la butte en (x, z) : de 0 au bord à 3 au sommet. */
    private static int hill(int x, int z) {
        double d = (x - 16) * (x - 16) + (z - 18) * (z - 18) * 1.2;
        return (int) Math.round(3.3 * Math.exp(-d / 130.0));
    }

    private static int noise(int x, int z, int salt) {
        int h = x * 73428767 ^ z * 912931 ^ salt * 42317861;
        return (h ^ h >>> 13) & 0x7fffffff;
    }

    private void cemetery() {
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                int top = hill(x, z);
                Block surface = noise(x, z, 1) % 5 == 0 ? Blocks.DIRT_PATH : noise(x, z, 2) % 7 == 0 ? Blocks.PODZOL : Blocks.COARSE_DIRT;
                if (top > 0) {
                    fill(x, 0, z, x, top - 1, z, Blocks.COARSE_DIRT);
                }
                set(x, top - 1, z, surface == Blocks.DIRT_PATH ? Blocks.COARSE_DIRT : surface);
                if (noise(x, z, 3) % 17 == 0) {
                    set(x, top, z, Blocks.DEAD_BUSH);
                }
                boolean edge = (x == 1 || x == 30) && z >= 1 && z <= 30 || (z == 1 || z == 30) && x >= 1 && x <= 30;
                if (edge && noise(x, z, 4) % 8 != 0 && !(z == 1 && x >= 14 && x <= 17)) {
                    set(x, top, z, x < 16 ? Blocks.SPRUCE_FENCE : Blocks.MUD_BRICK_WALL);
                }
            }
        }
        // arche d'entrée
        for (int x : new int[]{13, 18}) {
            fill(x, 0, 1, x, 4, 1, Blocks.STRIPPED_SPRUCE_LOG);
        }
        fill(13, 5, 1, 18, 5, 1, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        sign(SignBoardBlock.Name.BOOT_HILL, 14, 4, 0);
        put(Blocks.LADDER, 12, 1, 1, Direction.WEST);
        // tombes : croix de bois pour la plupart, quelques stèles, tertres de terre et fleurs séchées
        for (int gx = 4; gx <= 27; gx += 3) {
            for (int gz = 5; gz <= 26; gz += 4) {
                int x = gx + noise(gx, gz, 5) % 2, z = gz + noise(gx, gz, 6) % 2;
                if (noise(x, z, 7) % 6 == 0 || x >= 19 && z >= 19 || x >= 15 && x <= 16) {
                    continue;
                }
                int y = hill(x, z), kind = noise(x, z, 8);
                variant(kind % 4 == 0 ? ModBlocks.HEADSTONE.get() : ModBlocks.GRAVE_CROSS.get(), x, y, z, kind / 4);
                set(x, hill(x, z - 1) - 1, z - 1, Blocks.ROOTED_DIRT);
                set(x, hill(x, z - 2) - 1, z - 2, Blocks.ROOTED_DIRT);
                if (kind % 7 == 0) {
                    set(x, hill(x, z - 1), z - 1, Blocks.POTTED_DEAD_BUSH);
                }
            }
        }
        // enclos de famille
        for (int[] f : new int[][]{{5, 20}, {23, 8}}) {
            for (int x = f[0]; x <= f[0] + 4; x++) {
                for (int z = f[1]; z <= f[1] + 4; z++) {
                    if ((x == f[0] || x == f[0] + 4 || z == f[1] || z == f[1] + 4) && !(z == f[1] && x == f[0] + 2)) {
                        set(x, hill(x, z), z, Blocks.DARK_OAK_FENCE);
                    } else {
                        set(x, hill(x, z), z, Blocks.AIR);
                    }
                }
            }
            variant(ModBlocks.HEADSTONE.get(), f[0] + 1, hill(f[0] + 1, f[1] + 3), f[1] + 3, 0);
            variant(ModBlocks.GRAVE_CROSS.get(), f[0] + 3, hill(f[0] + 3, f[1] + 3), f[1] + 3, 3);
        }
        // fosse ouverte, lanterne, crâne de bétail
        int y = hill(10, 27);
        fill(10, y - 2, 27, 10, y - 1, 28, Blocks.AIR);
        set(11, hill(11, 27), 27, Blocks.COARSE_DIRT);
        set(11, hill(11, 27) + 1, 27, Blocks.LANTERN);
        deco("bleached_skull", 3, hill(3, 3), 3, Direction.NORTH);
        chapel();
        bot(14, hill(14, 8), 8, Faction.CIVILIAN, BotRole.CIVILIAN, 10);
    }

    /** Chapelle d'adobe en ruine, avec sa cloche encore suspendue. */
    private void chapel() {
        int base = 1;
        for (int x = 20; x <= 28; x++) {
            for (int z = 20; z <= 28; z++) {
                fill(x, 0, z, x, base - 1, z, Blocks.COARSE_DIRT);
                fill(x, base, z, x, base + 8, z, Blocks.AIR);
                boolean wall = x == 20 || x == 28 || z == 20 || z == 28;
                if (wall) {
                    int height = 1 + noise(x, z, 9) % 4 + (z == 20 ? 2 : 0);
                    fill(x, base, z, x, base + height - 1, z, noise(x, z, 10) % 3 == 0 ? Blocks.TERRACOTTA : Blocks.MUD_BRICKS);
                } else if (noise(x, z, 11) % 5 == 0) {
                    set(x, base, z, Blocks.MUD_BRICK_SLAB);
                }
            }
        }
        fill(23, base, 20, 25, base + 2, 20, Blocks.AIR);                      // porte en arc
        set(23, base + 2, 20, B.stairsTop(Blocks.MUD_BRICK_STAIRS, Direction.WEST));
        set(25, base + 2, 20, B.stairsTop(Blocks.MUD_BRICK_STAIRS, Direction.EAST));
        fill(22, base, 20, 22, base + 6, 20, Blocks.MUD_BRICKS);
        fill(26, base, 20, 26, base + 6, 20, Blocks.MUD_BRICKS);
        fill(22, base + 7, 20, 26, base + 7, 20, Blocks.MUD_BRICKS);
        set(24, base + 6, 20, Blocks.BELL.defaultBlockState().setValue(BlockStateProperties.BELL_ATTACHMENT,
                net.minecraft.world.level.block.state.properties.BellAttachType.CEILING));
        set(24, base, 26, Blocks.LANTERN);
        deco("broken_column", 26, base, 25, Direction.NORTH);
    }
}
