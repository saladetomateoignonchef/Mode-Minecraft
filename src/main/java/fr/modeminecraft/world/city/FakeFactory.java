package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.List;

/**
 * Fausse usine : une friche (64 x 64) au bâtiment en L - grande halle à toit en dents de scie et aile en brique à pignon -,
 * deux silos reliés par des passerelles, une cheminée octogonale éteinte, une cour envahie. Derrière une porte de salle forte
 * (carte bleue, cachée à l'étage), une échelle descend à un complexe militaire propre et éclairé.
 */
final class FakeFactory {
    private final B b;

    private FakeFactory(B b) {
        this.b = b;
    }

    static void build(B b) {
        FakeFactory f = new FakeFactory(b);
        f.yard();
        f.hall();
        f.brickWing();
        f.silos();
        f.chimney();
        f.details();
        f.complex();
    }

    private static int noise(int x, int y, int z, int mod) {
        int h = x * 374761393 + y * 1103515245 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return Math.floorMod(h ^ (h >>> 16), mod);
    }

    private void set(int x, int y, int z, Block block) {
        b.set(x, y, z, block.defaultBlockState());
    }

    private void set(int x, int y, int z, BlockState state) {
        b.set(x, y, z, state);
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        b.fill(x0, y0, z0, x1, y1, z1, block);
    }

    private void decor(int x, int y, int z, String id, Direction facing) {
        set(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    private static Block brick(int x, int y, int z) {
        int n = noise(x, y, z, 14);
        return n < 8 ? Blocks.BRICKS : n < 10 ? Blocks.GRANITE : n < 12 ? Blocks.MUD_BRICKS : n < 13 ? Blocks.BROWN_TERRACOTTA : Blocks.MOSSY_STONE_BRICKS;
    }

    private static Block rust(int x, int y, int z) {
        int n = noise(x, y, z, 9);
        return n < 4 ? Blocks.WAXED_EXPOSED_CUT_COPPER : n < 6 ? Blocks.WAXED_WEATHERED_CUT_COPPER : n < 8 ? Blocks.BROWN_TERRACOTTA : Blocks.WAXED_EXPOSED_COPPER;
    }

    private static BlockState bars(boolean alongX) {
        return Blocks.IRON_BARS.defaultBlockState()
                .setValue(alongX ? BlockStateProperties.EAST : BlockStateProperties.NORTH, true)
                .setValue(alongX ? BlockStateProperties.WEST : BlockStateProperties.SOUTH, true);
    }

    // ------------------------------------------------------------------ cour et clôture
    private void yard() {
        b.ground(0, 0, 63, 63, Blocks.STONE.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 36);
        for (int x = 0; x < 64; x++) {
            for (int z = 0; z < 64; z++) {
                int n = noise(x, 0, z, 20), patch = noise(x >> 2, 1, z >> 2, 5);
                Block top = patch == 0 ? (n < 12 ? Blocks.GRASS_BLOCK : Blocks.COARSE_DIRT)
                        : n < 7 ? Blocks.STONE : n < 11 ? Blocks.ANDESITE : n < 15 ? Blocks.CRACKED_STONE_BRICKS
                        : n < 17 ? Blocks.GRAVEL : n < 19 ? Blocks.COBBLESTONE : Blocks.MOSSY_COBBLESTONE;
                set(x, -1, z, top);
                if (top == Blocks.GRASS_BLOCK && noise(x, 2, z, 3) != 0) {
                    set(x, 0, z, noise(x, 3, z, 4) == 0 ? Blocks.FERN : Blocks.SHORT_GRASS);
                }
            }
        }
        for (int i = 1; i <= 62; i++) {                                             // clôture défoncée
            for (int[] c : new int[][]{{i, 1}, {i, 62}, {1, i}, {62, i}}) {
                boolean alongX = c[1] == 1 || c[1] == 62;
                if (c[1] == 62 && c[0] >= 28 && c[0] <= 35 || noise(c[0], 4, c[1], 11) == 0) {
                    continue;
                }
                int height = noise(c[0], 5, c[1], 7) == 0 ? 0 : 2;
                for (int y = 0; y <= height; y++) {
                    set(c[0], y, c[1], bars(alongX));
                }
                if (height == 2 && noise(c[0], 6, c[1], 3) != 0) {
                    set(c[0], 3, c[1], ModBlocks.CONCERTINA_WIRE.get().defaultBlockState()
                            .setValue(BlockStateProperties.HORIZONTAL_AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z));
                }
            }
        }
        decor(27, 0, 63, "private_property_sign", Direction.SOUTH);
        decor(36, 0, 63, "skull_warning_sign", Direction.SOUTH);
    }

    // ------------------------------------------------------------------ halle : x 8..44, z 8..26
    private void hall() {
        for (int x = 8; x <= 44; x++) {
            for (int z = 8; z <= 26; z++) {
                set(x, -1, z, noise(x, 7, z, 6) == 0 ? Blocks.CRACKED_STONE_BRICKS : Blocks.SMOOTH_STONE);
                if (x != 8 && x != 44 && z != 8 && z != 26) {
                    continue;
                }
                for (int y = 0; y <= 10; y++) {
                    set(x, y, z, brick(x, y, z));
                }
            }
        }
        for (int x = 11; x <= 40; x += 6) {                                         // hautes fenêtres brisées
            for (int z : new int[]{8, 26}) {
                for (int dx = 0; dx <= 2; dx++) {
                    for (int y = 3; y <= 7; y++) {
                        set(x + dx, y, z, noise(x + dx, y, z, 3) == 0 ? Blocks.AIR.defaultBlockState()
                                : Blocks.GRAY_STAINED_GLASS_PANE.defaultBlockState()
                                        .setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true));
                    }
                    set(x + dx, 2, z, Blocks.STONE_BRICK_SLAB);
                }
            }
        }
        fill(30, 0, 26, 35, 5, 26, Blocks.AIR);                                    // grande porte de la halle
        fill(29, 6, 26, 36, 6, 26, Blocks.POLISHED_DEEPSLATE);
        for (int k = 0; k < 4; k++) {                                               // toit en dents de scie, troué
            int x0 = 8 + k * 9;
            for (int dx = 0; dx <= 9 && x0 + dx <= 45; dx++) {
                int x = x0 + dx, y = 11 + Math.min(dx, 8) / 2;
                for (int z = 7; z <= 27; z++) {
                    if (noise(x >> 1, 8, z >> 1, 9) != 0) {
                        set(x, y, z, rust(x, y, z));
                    }
                    if ((z == 8 || z == 26) && x >= 8 && x <= 44) {                 // pignons
                        for (int py = 11; py < y; py++) {
                            set(x, py, z, brick(x, py, z));
                        }
                    }
                    if (dx == 8 && z > 8 && z < 26 && x <= 44) {                    // vitrage nord des sheds
                        for (int py = 11; py < y; py++) {
                            set(x, py, z, noise(x, py, z, 4) == 0 ? Blocks.AIR.defaultBlockState()
                                    : Blocks.GLASS_PANE.defaultBlockState()
                                            .setValue(BlockStateProperties.NORTH, true).setValue(BlockStateProperties.SOUTH, true));
                        }
                    }
                }
            }
        }
        for (int x = 14; x <= 38; x += 8) {                                         // poteaux et fermes métalliques
            for (int z : new int[]{13, 21}) {
                fill(x, 0, z, x, 9, z, Blocks.POLISHED_DEEPSLATE_WALL);
            }
            for (int z = 9; z <= 25; z++) {
                set(x, 10, z, bars(false));
            }
        }
        for (int x = 9; x <= 43; x++) {                                             // chemins de roulement
            set(x, 8, 10, Blocks.POLISHED_DEEPSLATE);
            set(x, 8, 24, Blocks.POLISHED_DEEPSLATE);
        }
        for (int z = 10; z <= 24; z++) {                                            // pont roulant resté de travers
            int x = z < 17 ? 24 : 25, y = z > 20 ? 7 : 8;
            set(x, y, z, Blocks.WAXED_EXPOSED_CUT_COPPER);
        }
        fill(24, 4, 16, 24, 7, 16, Blocks.CHAIN);
        set(24, 3, 16, Blocks.IRON_TRAPDOOR);
        for (int[] p : new int[][]{{13, 17}, {31, 12}, {38, 22}}) {                 // flaques et fougères
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -2; dz <= 2; dz++) {
                    double d = dx * dx / 9.0 + dz * dz / 4.0;
                    if (d < 0.8) {
                        set(p[0] + dx, -1, p[1] + dz, Blocks.WATER);
                        set(p[0] + dx, -2, p[1] + dz, Blocks.MOSSY_COBBLESTONE);
                    } else if (d < 1.4 && noise(p[0] + dx, 9, p[1] + dz, 2) == 0) {
                        set(p[0] + dx, -1, p[1] + dz, Blocks.MOSS_BLOCK);
                        set(p[0] + dx, 0, p[1] + dz, Blocks.FERN);
                    }
                }
            }
        }
        for (int x = 11; x <= 39; x += 9) {                                         // vieilles machines
            fill(x, 0, 10, x + 2, 1, 11, Blocks.WAXED_WEATHERED_COPPER);
            set(x + 1, 2, 10, Blocks.BLAST_FURNACE);
            set(x + 3, 0, 10, Blocks.ANVIL);
        }
        decor(40, 0, 17, "drill_pipe", Direction.WEST);
        decor(12, 0, 23, "oil_barrels", Direction.NORTH);
        b.chest(42, 0, 10, Direction.SOUTH, "camp_supplies", true);
    }

    // ------------------------------------------------------------------ aile en brique : x 8..22, z 27..48
    private void brickWing() {
        for (int x = 8; x <= 22; x++) {
            for (int z = 27; z <= 48; z++) {
                set(x, -1, z, Blocks.SPRUCE_PLANKS);
                for (int floor : new int[]{4, 8, 12}) {
                    if (x > 8 && x < 22 && z < 48 && noise(x >> 1, floor, z >> 1, 11) != 0) {
                        set(x, floor, z, floor == 12 ? Blocks.DARK_OAK_PLANKS : Blocks.SPRUCE_PLANKS);
                    }
                }
                if (x == 8 || x == 22 || z == 48) {
                    for (int y = 0; y <= 12; y++) {
                        set(x, y, z, y % 4 == 0 && y > 0 ? Blocks.BRICKS : brick(x, y, z));
                    }
                }
            }
        }
        for (int base : new int[]{1, 5, 9}) {                                       // fenêtres en arc
            for (int z = 30; z <= 44; z += 5) {
                arch(8, base, z, false);
                arch(22, base, z, false);
            }
            if (base > 1) {
                arch(11, base, 48, true);
                arch(18, base, 48, true);
            }
        }
        for (int i = 0; i <= 8; i++) {                                              // toit à pignon et oculus
            int west = 7 + i, east = 23 - i, y = 13 + i;
            for (int z = 27; z <= 49; z++) {
                if (noise(i, 10, z >> 1, 13) == 0 && z < 46) {
                    continue;
                }
                if (west == east) {
                    set(west, y, z, Blocks.DEEPSLATE_TILE_SLAB);
                } else {
                    set(west, y, z, B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST));
                    set(east, y, z, B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST));
                }
            }
            for (int x = west + 1; x < east; x++) {
                set(x, y, 48, brick(x, y, 48));
            }
        }
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                int d = dx * dx + dy * dy;
                if (d <= 2) {
                    set(15 + dx, 15 + dy, 48, Blocks.LIGHT_GRAY_STAINED_GLASS);
                } else if (d <= 5) {
                    set(15 + dx, 15 + dy, 48, Blocks.STONE_BRICKS);
                }
            }
        }
        fill(14, 0, 48, 16, 2, 48, Blocks.AIR);                                    // entrée sud
        set(14, 2, 48, B.stairs(Blocks.BRICK_STAIRS, Direction.WEST).setValue(BlockStateProperties.HALF,
                net.minecraft.world.level.block.state.properties.Half.TOP));
        set(16, 2, 48, B.stairs(Blocks.BRICK_STAIRS, Direction.EAST).setValue(BlockStateProperties.HALF,
                net.minecraft.world.level.block.state.properties.Half.TOP));
        fill(13, 0, 26, 17, 3, 26, Blocks.AIR);                                    // passage vers la halle
        for (int y = 0; y <= 8; y++) {                                              // échelle des étages
            set(9, y, 29, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        }
        // dernier étage : le bureau du contremaître et la carte bleue
        fill(12, 9, 33, 13, 9, 33, Blocks.SPRUCE_SLAB);
        b.itemChest(12, 9, 45, Direction.NORTH, List.of(new ItemStack(ModItems.BLUE_ACCESS_CARD.get())),
                Component.translatable("container.modeminecraft.foreman"));
        decor(10, 9, 44, "broken_crates", Direction.EAST);
        decor(20, 5, 30, "crate_stack", Direction.WEST);
        decor(10, 5, 40, "broken_crates", Direction.EAST);
        decor(11, 0, 36, "crate_stack", Direction.EAST);
        b.chest(20, 0, 30, Direction.WEST, "city_house", false);
    }

    /** Fenêtre en arc (2 de large, 3 de haut) dans un mur est/ouest (`alongX` faux) ou sud. */
    private void arch(int x, int y, int z, boolean alongX) {
        for (int w = 0; w <= 1; w++) {
            int wx = alongX ? x + w : x, wz = alongX ? z : z + w;
            for (int h = 0; h <= 2; h++) {
                set(wx, y + h, wz, noise(wx, y + h, wz, 4) == 0 ? Blocks.AIR.defaultBlockState() : Blocks.GLASS_PANE.defaultBlockState()
                        .setValue(alongX ? BlockStateProperties.EAST : BlockStateProperties.NORTH, true)
                        .setValue(alongX ? BlockStateProperties.WEST : BlockStateProperties.SOUTH, true));
            }
            Direction toward = alongX ? (w == 0 ? Direction.WEST : Direction.EAST) : (w == 0 ? Direction.NORTH : Direction.SOUTH);
            set(wx, y + 2, wz, B.stairs(Blocks.BRICK_STAIRS, toward)
                    .setValue(BlockStateProperties.HALF, net.minecraft.world.level.block.state.properties.Half.TOP));
        }
    }

    // ------------------------------------------------------------------ silos, passerelles, cheminée
    private void silos() {
        for (int cz : new int[]{12, 24}) {
            for (int dx = -4; dx <= 4; dx++) {
                for (int dz = -4; dz <= 4; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d > 4.2) {
                        continue;
                    }
                    for (int y = 3; y <= 18; y++) {
                        if (d > 3.1) {
                            set(52 + dx, y, cz + dz, y % 5 == 3 ? Blocks.POLISHED_DEEPSLATE : rust(52 + dx, y, cz + dz));
                        }
                    }
                    set(52 + dx, 19, cz + dz, d > 2.2 ? Blocks.WAXED_EXPOSED_CUT_COPPER_SLAB : Blocks.WAXED_EXPOSED_CUT_COPPER);
                    set(52 + dx, 3, cz + dz, Blocks.WAXED_EXPOSED_CUT_COPPER);
                }
            }
            for (int[] leg : new int[][]{{-3, -2}, {3, -2}, {-3, 2}, {3, 2}}) {
                fill(52 + leg[0], 0, cz + leg[1], 52 + leg[0], 2, cz + leg[1], Blocks.POLISHED_DEEPSLATE_WALL);
            }
        }
        // passerelles en treillis à y = 11 : entre les silos et jusqu'à la halle
        for (int z = 16; z <= 20; z++) {
            walkway(52, z, false);
        }
        for (int x = 45; x <= 47; x++) {
            walkway(x, 12, true);
        }
        fill(44, 12, 12, 44, 13, 12, Blocks.AIR);
        for (int y = 0; y <= 11; y++) {                                             // échelle contre un pilier
            set(47, y, 14, Blocks.POLISHED_DEEPSLATE);
            set(46, y, 14, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        }
        set(46, 11, 13, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF,
                net.minecraft.world.level.block.state.properties.Half.TOP));
        set(46, 12, 13, Blocks.AIR);
    }

    private void walkway(int x, int z, boolean alongX) {
        BlockState floor = Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF,
                net.minecraft.world.level.block.state.properties.Half.TOP);
        set(x, 11, z, floor);
        for (int side : new int[]{-1, 1}) {
            int sx = alongX ? x : x + side, sz = alongX ? z + side : z;
            set(sx, 11, sz, Blocks.POLISHED_DEEPSLATE_SLAB.defaultBlockState().setValue(BlockStateProperties.SLAB_TYPE,
                    net.minecraft.world.level.block.state.properties.SlabType.TOP));
            set(sx, 12, sz, bars(alongX));
        }
    }

    private void chimney() {
        int cx = 52, cz = 42;
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                int m = Math.max(Math.abs(dx), Math.abs(dz)), sum = Math.abs(dx) + Math.abs(dz);
                if (sum > 4) {
                    continue;
                }
                boolean shell = m == 3 || sum == 4;
                for (int y = 0; y <= 28; y++) {
                    if (!shell) {
                        set(cx + dx, y, cz + dz, Blocks.AIR);
                        continue;
                    }
                    int n = noise(cx + dx, y, cz + dz, 6);
                    Block block = y % 7 == 6 ? Blocks.POLISHED_BLACKSTONE
                            : y > 23 ? (n < 3 ? Blocks.BLACKSTONE : Blocks.DEEPSLATE_BRICKS)
                            : y > 17 && n < 2 ? Blocks.DEEPSLATE_BRICKS : brick(cx + dx, y, cz + dz);
                    set(cx + dx, y, cz + dz, block);
                }
            }
        }
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        for (int y = 0; y <= 27; y++) {
            set(cx - 4, y, cz, ladder);
            if (y >= 3) {                                                           // cage de l'échelle
                set(cx - 4, y, cz - 1, bars(true));
                set(cx - 4, y, cz + 1, bars(true));
                if (y % 3 == 0) {
                    set(cx - 5, y, cz, bars(false));
                }
            }
        }
    }

    // ------------------------------------------------------------------ détails de la cour
    private void details() {
        for (int x = 24; x <= 40; x += 8) {
            decor(x, 0, 27, "graffiti_wall", Direction.SOUTH);
        }
        decor(43, 0, 27, "graffiti_wall", Direction.SOUTH);
        for (int x = 3; x <= 60; x++) {                                             // voie et wagon oublié
            set(x, 0, 56, Blocks.RAIL.defaultBlockState().setValue(BlockStateProperties.RAIL_SHAPE,
                    net.minecraft.world.level.block.state.properties.RailShape.EAST_WEST));
        }
        for (int x = 38; x <= 47; x++) {
            for (int z = 55; z <= 57; z++) {
                set(x, 1, z, Blocks.POLISHED_DEEPSLATE);
                if (x == 38 || x == 47 || z != 56) {
                    set(x, 2, z, rust(x, 2, z));
                    if (noise(x, 3, z, 3) != 0) {
                        set(x, 3, z, rust(x, 3, z));
                    }
                }
            }
        }
        for (int x : new int[]{39, 46}) {
            set(x, 0, 55, Blocks.POLISHED_BLACKSTONE_BUTTON);
            set(x, 0, 57, Blocks.POLISHED_BLACKSTONE_WALL);
        }
        // tuyau rouillé sur ses chevalets, tôles, tourets, fûts, épaves
        for (int z = 30; z <= 52; z++) {
            set(42, 1, z, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.SOUTH));
            if (z % 5 == 0) {
                set(42, 0, z, Blocks.COBBLESTONE_WALL);
            }
        }
        for (int[] p : new int[][]{{27, 31}, {28, 31}, {28, 32}, {33, 44}, {34, 44}, {4, 20}, {4, 21}, {57, 50}, {25, 52}}) {
            set(p[0], 0, p[1], Blocks.IRON_TRAPDOOR);
        }
        for (int[] p : new int[][]{{30, 36}, {36, 51}}) {                           // tourets de câble
            set(p[0], 0, p[1], Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            for (int side : new int[]{-1, 1}) {
                set(p[0] + side, 0, p[1], Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.OPEN, true)
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, side < 0 ? Direction.WEST : Direction.EAST));
            }
        }
        for (int[] p : new int[][]{{46, 31}, {5, 45}, {47, 50}, {24, 40}}) {
            decor(p[0], 0, p[1], "oil_barrels", Direction.SOUTH);
        }
        decor(34, 0, 38, "rusted_car_wreck", Direction.EAST);
        decor(56, 0, 33, "rusted_car_wreck", Direction.NORTH);
        decor(26, 0, 46, "burning_barrel", Direction.SOUTH);
        b.chest(45, 0, 52, Direction.SOUTH, "camp_supplies", true);
        b.bot(27, 0, 46, Faction.CIVILIAN, BotRole.CIVILIAN, 6);
    }

    // ------------------------------------------------------------------ le secret
    private void complex() {
        // le local électrique dans l'angle de l'aile, fermé par une porte de salle forte
        for (int x = 17; x <= 21; x++) {
            for (int z = 42; z <= 47; z++) {
                if (x == 17 || z == 42) {
                    fill(x, 0, z, x, 3, z, Blocks.STONE_BRICKS);
                }
            }
        }
        BlockState door = B.facing(ModBlocks.VAULT_DOOR_BLUE.get(), Direction.SOUTH);
        set(19, 0, 42, door);
        set(19, 1, 42, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        decor(21, 0, 43, "electrical_cabinet", Direction.WEST);
        // puits, couloir et salles sous l'usine
        fill(7, -14, 13, 43, -7, 48, Blocks.LIGHT_GRAY_CONCRETE);
        room(10, 30, 16, 42);                                                       // armurerie
        room(22, 30, 40, 44);                                                       // salle de commandement
        room(12, 15, 40, 26);                                                       // laboratoire
        room(18, 26, 20, 46);                                                       // couloir
        fill(17, -12, 35, 17, -10, 37, Blocks.AIR);
        fill(21, -12, 35, 21, -10, 37, Blocks.AIR);
        for (int y = -12; y <= -1; y++) {
            set(19, y, 47, Blocks.GRAY_CONCRETE);
            set(19, y, 46, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }
        for (int x = 11; x <= 15; x += 2) {
            Deco.armoryRack(b, x, -12, 31, Direction.SOUTH);
        }
        Shapes.crates(b, 11, -12, 39);
        b.chest(15, -12, 41, Direction.NORTH, "military_crate", false);
        for (int x = 26; x <= 36; x += 5) {
            fill(x, -12, 33, x + 2, -12, 33, Blocks.POLISHED_ANDESITE);
            decor(x + 1, -11, 33, "tactical_screen", Direction.SOUTH);
            set(x + 1, -12, 34, B.stairs(Blocks.DARK_OAK_STAIRS, Direction.SOUTH));
        }
        decor(31, -12, 39, "rebel_map_table", Direction.NORTH);
        b.chest(39, -12, 43, Direction.NORTH, "cartel_safe", false);
        for (int x = 15; x <= 36; x += 7) {
            fill(x, -12, 19, x + 2, -12, 19, Blocks.SMOOTH_QUARTZ);
            set(x + 1, -11, 19, Blocks.BREWING_STAND);
            fill(x, -12, 16, x, -10, 16, Blocks.LIME_STAINED_GLASS);
        }
        b.chest(39, -12, 16, Direction.SOUTH, "lab", false);
        b.pair(30, -12, 40, Faction.FALCON, 10);
        b.pair(24, -12, 22, Faction.FALCON, 10);
    }

    /** Salle propre : sol clair, plafond à rampes lumineuses. */
    private void room(int x0, int z0, int x1, int z1) {
        fill(x0, -12, z0, x1, -9, z1, Blocks.AIR);
        fill(x0, -13, z0, x1, -13, z1, Blocks.POLISHED_ANDESITE);
        for (int x = x0 + 1; x <= x1; x += 3) {
            for (int z = z0 + 1; z <= z1; z += 3) {
                set(x, -8, z, Blocks.SEA_LANTERN);
            }
        }
    }
}
