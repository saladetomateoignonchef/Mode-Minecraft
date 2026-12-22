package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.scenario.BaseFacilities;
import fr.modeminecraft.scenario.Side;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RailBlock;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.RailShape;

/** Bâtiments de logistique des bases : hangar de réparation, dépôt de carburant, gare militaire et station radar. */
final class LogisticsBuildings {
    private LogisticsBuildings() {}

    private static void put(B b, String id, int x, int y, int z, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    private static void console(B b, int[] at, Direction facing) {
        b.set(at[0], at[1], at[2], B.facing(Blocks.LECTERN, facing));
    }

    // ------------------------------------------------------------------ hangar de réparation (32 x 16, ouvert au sud)
    static void hangar(B b, Side side) {
        boolean us = side == Side.US;
        Block wall = us ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GRAY_CONCRETE, post = us ? Blocks.YELLOW_CONCRETE : Blocks.RED_CONCRETE;
        Block roof = us ? Blocks.CYAN_TERRACOTTA : Blocks.BRICKS;
        b.fill(1, -1, 1, 30, -1, 15, us ? Blocks.SMOOTH_STONE : Blocks.ANDESITE);
        b.fill(1, 0, 1, 30, 6, 1, wall);
        b.fill(1, 0, 2, 1, 6, 13, wall);
        b.fill(30, 0, 2, 30, 6, 13, wall);
        for (int x = 4; x <= 27; x += 4) {
            b.fill(x, 4, 1, x + 1, 5, 1, Blocks.GLASS);
        }
        // toit à deux niveaux et poutre de façade ; la façade sud reste grande ouverte pour les blindés
        b.fill(1, 7, 1, 30, 7, 13, roof);
        b.fill(3, 8, 4, 28, 8, 10, roof);
        b.fill(1, 6, 13, 30, 6, 13, wall);
        for (int x : new int[]{1, 15, 16, 30}) {
            b.fill(x, 0, 13, x, 5, 13, post);
        }
        ScenarioBuildings.sign(b, 15, 6, 14, Direction.SOUTH, "", us ? "REPAIR BAY" : "РЕМОНТ", "Hangar de", "réparation");
        // ponts élévateurs de part et d'autre des deux travées, palan et crochet
        for (int x : new int[]{5, 12, 19, 26}) {
            for (int z : new int[]{5, 9}) {
                b.fill(x, 0, z, x, 2, z, post);
                b.set(x, 3, z, Blocks.IRON_TRAPDOOR);
            }
        }
        for (int x : new int[]{8, 23}) {
            b.fill(x, 5, 7, x, 6, 7, Blocks.CHAIN);
            b.set(x, 4, 7, Blocks.IRON_BLOCK);
            b.set(x, 6, 4, Blocks.SEA_LANTERN);
            b.set(x, 6, 10, Blocks.SEA_LANTERN);
        }
        // établis, pièces détachées et pneus le long du fond
        String[] parts = {"engine_block_stand", "repair_bench", "toolbox", "tank_track_repair", "industrial_workbench", "tire_stack",
                "engine_block_stand", "ural_tire_pile", "repair_bench", "toolbox"};
        for (int i = 0; i < parts.length; i++) {
            put(b, parts[i], 5 + i * 2 + (i > 4 ? 2 : 0), 0, 2, Direction.SOUTH);
        }
        put(b, "tank_track_repair", 29, 0, 6, Direction.WEST);
        put(b, "tire_stack", 29, 0, 9, Direction.WEST);
        console(b, BaseFacilities.HANGAR_CONSOLE, Direction.EAST);
        ScenarioBuildings.sign(b, 2, 2, 4, Direction.EAST, "Poste de", "réparation :", "garez, puis", "clic droit");
        b.bot(9, 0, 4, side.ally, BotRole.SOLDIER, 3);
        b.bot(22, 0, 4, side.ally, BotRole.SOLDIER, 3);
    }

    // ------------------------------------------------------------------ dépôt de carburant (32 x 16, ouvert au nord)
    static void fuelDepot(B b, Side side) {
        boolean us = side == Side.US;
        Block tank = us ? Blocks.WHITE_CONCRETE : Blocks.GREEN_TERRACOTTA, band = us ? Blocks.BLUE_CONCRETE : Blocks.RED_CONCRETE;
        b.fill(1, -1, 1, 30, -1, 14, us ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.SMOOTH_STONE);
        // muret de rétention au sud et sur les côtés ; le nord reste libre pour faire entrer les véhicules
        b.fill(0, 0, 15, 31, 0, 15, Blocks.STONE_BRICK_WALL);
        b.fill(0, 0, 8, 0, 0, 15, Blocks.STONE_BRICK_WALL);
        b.fill(31, 0, 8, 31, 0, 15, Blocks.STONE_BRICK_WALL);
        // deux citernes couchées sur berceaux, extrémités arrondies et bande de couleur
        for (int x0 : new int[]{3, 19}) {
            for (int x : new int[]{x0 + 1, x0 + 8}) {
                b.fill(x, 0, 10, x, 0, 13, Blocks.POLISHED_ANDESITE);
            }
            b.fill(x0, 2, 10, x0 + 9, 3, 13, tank);
            b.fill(x0, 1, 11, x0 + 9, 1, 12, tank);
            b.fill(x0, 4, 11, x0 + 9, 4, 12, tank);
            b.fill(x0 + 4, 1, 11, x0 + 5, 4, 12, band);
            b.fill(x0 + 4, 2, 10, x0 + 5, 3, 13, band);
            b.fill(x0 + 4, 5, 11, x0 + 5, 5, 11, Blocks.IRON_TRAPDOOR);
            b.fill(x0 + 2, 1, 9, x0 + 2, 2, 9, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        }
        b.fill(13, 0, 12, 18, 0, 12, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        for (int x : new int[]{8, 15, 23}) {
            put(b, us ? "retro_gas_pump" : "soviet_fuel_pump", x, 0, 7, Direction.NORTH);
        }
        for (int x : new int[]{2, 14, 17, 29}) {
            put(b, us ? "jp8_fuel_drums" : "oil_drum", x, 0, 13, Direction.NORTH);
        }
        put(b, "jerrycan_stack", 27, 0, 7, Direction.NORTH);
        put(b, "jerrycan_stack", 28, 0, 7, Direction.NORTH);
        console(b, BaseFacilities.DEPOT_PUMP, Direction.NORTH);
        b.set(2, 0, 8, Blocks.RED_CONCRETE);
        b.set(2, 1, 8, Blocks.RED_CONCRETE);
        ScenarioBuildings.sign(b, 2, 1, 7, Direction.NORTH, us ? "NO SMOKING" : "НЕ КУРИТЬ", "Dépôt de", "carburant", "(clic droit)");
        Deco.lampPost(b, 1, 0, 2, Direction.EAST);
        Deco.lampPost(b, 30, 0, 2, Direction.WEST);
        b.bot(11, 0, 4, side.ally, BotRole.SOLDIER, 4);
        b.bot(21, 0, 4, side.ally, BotRole.SOLDIER, 4);
    }

    // ------------------------------------------------------------------ gare militaire (64 x 16, voie est-ouest)
    static void station(B b, Side side) {
        boolean us = side == Side.US;
        int z = BaseFacilities.TRAIN_Z;
        var rail = Blocks.RAIL.defaultBlockState().setValue(RailBlock.SHAPE, RailShape.EAST_WEST);
        b.fill(0, -1, z - 1, 63, -1, z + 1, Blocks.COBBLESTONE);
        for (int x = 1; x <= 62; x++) {
            if (x % 3 == 0) {
                b.fill(x, -1, z - 1, x, -1, z + 1, Blocks.DARK_OAK_PLANKS);
            }
            b.set(x, 0, z, rail);
        }
        b.fill(0, 0, z, 0, 1, z, Blocks.IRON_BLOCK);                           // heurtoirs
        b.fill(63, 0, z, 63, 1, z, Blocks.IRON_BLOCK);
        // quai, bordure de sécurité et auvent
        b.fill(28, -1, 6, 62, -1, 6, Blocks.YELLOW_CONCRETE);
        b.fill(28, -1, 7, 62, -1, 12, us ? Blocks.SMOOTH_STONE : Blocks.STONE_BRICKS);
        for (int x = 36; x <= 60; x += 8) {
            b.fill(x, 0, 11, x, 3, 11, us ? Blocks.ANDESITE_WALL : Blocks.BRICK_WALL);
            b.set(x, 3, 10, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        b.fill(35, 4, 9, 61, 4, 12, B.slab(us ? Blocks.SMOOTH_STONE_SLAB : Blocks.BRICK_SLAB, false));
        // bureau du chef de gare
        ScenarioBuildings.box(b, 56, 12, 62, 15, 4, us ? Blocks.CYAN_TERRACOTTA : Blocks.BRICKS, Blocks.SPRUCE_PLANKS, Blocks.GRAY_CONCRETE);
        b.fill(56, 4, 13, 62, 4, 15, Blocks.GRAY_CONCRETE);
        Deco.door(b, 58, 0, 12, Direction.NORTH, Blocks.OAK_DOOR);
        b.set(60, 1, 12, Blocks.GLASS);
        Deco.desk(b, 60, 0, 14, Direction.SOUTH);
        console(b, BaseFacilities.STATION_CHIEF, Direction.SOUTH);
        ScenarioBuildings.sign(b, 57, 2, 11, Direction.NORTH, us ? "MIL. STATION" : "СТАНЦИЯ", "Gare militaire", "Convoi :", "clic droit");
        // fret, grue, chariot élévateur et signaux
        String[] cargo = {"ammo_crate_stack", "wooden_pallet", "crate_stack", "ammo_crate_stack", "crate_stack", "wooden_pallet"};
        for (int i = 0; i < cargo.length; i++) {
            put(b, cargo[i], 32 + i * 3, 0, 12, Direction.NORTH);
        }
        put(b, "forklift", 51, 0, 12, Direction.WEST);
        put(b, "quay_crane", 29, 0, 11, Direction.NORTH);
        put(b, "rail_signal", 2, 0, z + 2, Direction.WEST);
        put(b, "rail_signal", 62, 0, z + 2, Direction.WEST);
        for (int x = 4; x <= 24; x += 5) {
            put(b, us ? "jp8_fuel_drums" : "oil_drum", x, 0, 11, Direction.NORTH);
            put(b, "crate_stack", x + 2, 0, 12, Direction.NORTH);
        }
        Deco.lampPost(b, 12, 0, 8, Direction.NORTH);
        Deco.lampPost(b, 26, 0, 8, Direction.NORTH);
        b.bot(34, 0, 9, side.ally, BotRole.SOLDIER, 3);
        b.bot(48, 0, 9, side.ally, BotRole.SOLDIER, 3);
    }

    // ------------------------------------------------------------------ station radar (16 x 16, entrée au sud)
    static void radar(B b, Side side) {
        boolean us = side == Side.US;
        Block wall = us ? Blocks.WHITE_CONCRETE : Blocks.LIGHT_GRAY_TERRACOTTA;
        ScenarioBuildings.box(b, 1, 1, 14, 13, 5, wall, us ? Blocks.BLUE_WOOL : Blocks.GRAY_CONCRETE, Blocks.GRAY_CONCRETE);
        Deco.door(b, 7, 0, 13, Direction.SOUTH, Blocks.IRON_DOOR);
        b.set(6, 1, 14, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        b.set(8, 1, 12, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        ScenarioBuildings.sign(b, 8, 2, 14, Direction.SOUTH, "", us ? "RADAR" : "РАДАР", "Station radar", "");
        ScenarioBuildings.windows(b, 3, 5, 13, 2, 2);
        ScenarioBuildings.windows(b, 10, 12, 13, 2, 2);
        // salle d'écrans
        b.fill(3, 1, 1, 12, 3, 1, Blocks.BLACK_CONCRETE);
        for (int x = 3; x <= 12; x += 3) {
            put(b, "tactical_screen", x, 1, 2, Direction.SOUTH);
        }
        for (int x = 3; x <= 12; x++) {
            b.set(x, 0, 2, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        put(b, "radar_dish", 4, 0, 5, Direction.SOUTH);
        put(b, "radar_dish", 11, 0, 5, Direction.SOUTH);
        for (int z = 5; z <= 9; z += 2) {
            put(b, us ? "server_rack" : "teleprinter", 2, 0, z, Direction.EAST);
            put(b, us ? "radio_console_us" : "tube_radio", 13, 0, z, Direction.WEST);
        }
        console(b, BaseFacilities.RADAR_CONSOLE, Direction.SOUTH);
        for (int x : new int[]{4, 11}) {
            b.set(x, 4, 7, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        // toit : grande antenne tournante sur pylône, seconde antenne à l'angle
        for (int y = 6; y <= 8; y++) {
            for (int x : new int[]{6, 9}) {
                for (int z : new int[]{5, 8}) {
                    b.set(x, y, z, Blocks.IRON_BARS);
                }
            }
        }
        b.fill(6, 9, 5, 9, 9, 8, Blocks.IRON_BLOCK);
        b.set(7, 10, 6, ModBlocks.ROTATING_RADAR.get());
        b.set(12, 6, 3, Blocks.IRON_BARS);
        b.set(12, 7, 3, ModBlocks.ROTATING_RADAR.get());
        put(b, "field_antenna_mast", 15, 0, 14, Direction.NORTH);
        b.bot(8, 0, 6, side.ally, BotRole.OFFICER, 3);
    }
}
