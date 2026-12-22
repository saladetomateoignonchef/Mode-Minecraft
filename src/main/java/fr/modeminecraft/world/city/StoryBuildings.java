package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.scenario.Side;
import fr.modeminecraft.scenario.Story;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Bâtiments des quêtes dans les bases (parcelles 16 x 16, entrée au sud) : quartier général des missions, salle de briefing, bureau du
 * renseignement, place d'armes et son monument.
 */
final class StoryBuildings {
    private StoryBuildings() {}

    private static void put(B b, String id, int x, int y, int z, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    private static void door(B b) {
        Deco.door(b, 7, 0, 13, Direction.SOUTH, Blocks.IRON_DOOR);
        Deco.door(b, 8, 0, 13, Direction.SOUTH, Blocks.IRON_DOOR);
        b.set(6, 1, 14, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        b.set(9, 1, 14, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        b.set(6, 1, 12, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        b.set(9, 1, 12, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
    }

    private static void lamps(B b, int y) {
        for (int x : new int[]{4, 11}) {
            for (int z : new int[]{4, 9}) {
                b.set(x, y, z, Blocks.SEA_LANTERN);
            }
        }
    }

    // ------------------------------------------------------------------ quartier général des missions
    static void hq(B b, Side side) {
        boolean us = side == Side.US;
        Block wall = us ? Blocks.WHITE_CONCRETE : Blocks.BRICKS, trim = us ? Blocks.BLUE_CONCRETE : Blocks.RED_CONCRETE;
        ScenarioBuildings.box(b, 1, 1, 14, 13, 7, wall, us ? Blocks.POLISHED_ANDESITE : Blocks.SPRUCE_PLANKS, Blocks.GRAY_CONCRETE);
        b.fill(1, 6, 13, 14, 6, 13, trim);
        ScenarioBuildings.windows(b, 3, 12, 13, 2, 3);
        door(b);
        ScenarioBuildings.sign(b, 7, 3, 14, Direction.SOUTH, "", us ? "MISSION HQ" : "ШТАБ", "QG des missions", "");
        ScenarioBuildings.flag(b, 3, 4, 14, Direction.SOUTH, side);
        ScenarioBuildings.flag(b, 12, 4, 14, Direction.SOUTH, side);
        // grand tableau des quêtes en relief : un panneau par chapitre, la frise de l'histoire
        b.fill(2, 1, 1, 13, 5, 1, Blocks.DARK_OAK_PLANKS);
        for (int i = 0; i < 8; i++) {
            int x = 2 + (i % 4) * 3, y = i < 4 ? 4 : 2;
            Block paper = i % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.YELLOW_WOOL;
            b.fill(x, y, 2, x + 1, y, 2, paper);
            ScenarioBuildings.sign(b, x + 2 > 13 ? x + 1 : x + 2, y, 2, Direction.SOUTH, "", us ? "CHAPTER " + (i + 1) : "ГЛАВА " + (i + 1), "", "");
        }
        // pierre de repère au centre : le quartier général est bien construit (les officiers s'y installent)
        b.set(7, -1, 7, Blocks.LODESTONE);
        b.fill(8, -1, 7, 8, -1, 11, trim);
        b.fill(7, -1, 8, 7, -1, 11, trim);
        // les deux bureaux bien visibles : officier des tâches à l'ouest, officier recruteur à l'est
        Block desk = us ? Blocks.SMOOTH_QUARTZ_SLAB : Blocks.DARK_OAK_SLAB;
        for (int x0 : new int[]{3, 10}) {
            b.fill(x0, 0, 6, x0 + 2, 0, 6, B.slab(desk, false));
            b.set(x0, 0, 3, Blocks.BOOKSHELF);
            b.set(x0 + 2, 0, 3, Blocks.BOOKSHELF);
        }
        put(b, "mission_board", 2, 1, 8, Direction.EAST);
        put(b, "mission_board", 13, 1, 8, Direction.WEST);
        put(b, us ? "golden_eagle" : "leader_bust", 2, 0, 11, Direction.EAST);
        put(b, us ? "folded_flag_case" : "medal_case", 13, 0, 11, Direction.WEST);
        lamps(b, 6);
        b.bot(11, 0, 11, side.ally, BotRole.SOLDIER, 1);
    }

    // ------------------------------------------------------------------ salle de briefing : grand écran et sièges
    static void briefing(B b, Side side) {
        boolean us = side == Side.US;
        Block wall = us ? Blocks.CYAN_TERRACOTTA : Blocks.GRAY_CONCRETE;
        ScenarioBuildings.box(b, 1, 1, 14, 13, 6, wall, us ? Blocks.BLUE_WOOL : Blocks.RED_WOOL, Blocks.GRAY_CONCRETE);
        door(b);
        ScenarioBuildings.sign(b, 7, 3, 14, Direction.SOUTH, "", us ? "BRIEFING" : "ИНСТРУКТАЖ", "Briefing", "");
        // écran géant : la carte du monde, les deux camps et la cible
        b.fill(3, 1, 1, 12, 4, 1, Blocks.BLACK_CONCRETE);
        for (int x = 4; x <= 11; x++) {
            for (int y = 2; y <= 3; y++) {
                b.set(x, y, 1, (x * 3 + y * 5) % 7 > 2 ? Blocks.BLUE_STAINED_GLASS : Blocks.GREEN_CONCRETE);
            }
        }
        b.set(5, 3, 1, Blocks.BLUE_CONCRETE);
        b.set(10, 2, 1, Blocks.RED_CONCRETE);
        // estrade et pupitre : le clic droit raconte le chapitre en cours
        b.fill(4, -1, 2, 11, -1, 5, Blocks.SMOOTH_STONE);
        int[] l = Story.BRIEFING_LECTERN;
        b.set(l[0], l[1], l[2], B.facing(Blocks.LECTERN, Direction.SOUTH));
        put(b, "briefing_podium", 10, 0, 3, Direction.SOUTH);
        ScenarioBuildings.sign(b, 8, 1, 2, Direction.SOUTH, "Pupitre :", "clic droit pour", "écouter le", "chapitre");
        for (int z = 7; z <= 11; z += 2) {
            for (int x = 3; x <= 12; x++) {
                if (x != 7 && x != 8) {
                    put(b, "folding_chair_row", x, 0, z, Direction.NORTH);
                }
            }
        }
        put(b, "wall_calendar_board", 2, 1, 9, Direction.EAST);
        put(b, us ? "president_portrait" : "leader_portrait", 13, 1, 9, Direction.WEST);
        lamps(b, 5);
    }

    // ------------------------------------------------------------------ bureau du renseignement : cartes et radios
    static void intel(B b, Side side) {
        boolean us = side == Side.US;
        ScenarioBuildings.box(b, 1, 1, 14, 13, 5, Blocks.POLISHED_DEEPSLATE, us ? Blocks.GRAY_CONCRETE : Blocks.SPRUCE_PLANKS, Blocks.DEEPSLATE_TILES);
        door(b);
        ScenarioBuildings.sign(b, 7, 3, 14, Direction.SOUTH, "", us ? "INTELLIGENCE" : "РАЗВЕДКА", "Renseignement", "");
        // carte murale et photos des cibles
        b.fill(2, 1, 1, 13, 3, 1, Blocks.STRIPPED_OAK_WOOD);
        for (int x = 3; x <= 12; x++) {
            for (int y = 1; y <= 3; y++) {
                if ((x + y * 2) % 3 == 0) {
                    b.set(x, y, 1, (x + y) % 2 == 0 ? Blocks.WHITE_WOOL : Blocks.RED_WOOL);
                }
            }
        }
        // table d'opérations au centre, pupitre du rapport de renseignement devant
        put(b, us ? "op_plans_table" : "model_table", 6, 0, 6, Direction.SOUTH);
        put(b, us ? "op_plans_table" : "model_table", 7, 0, 6, Direction.SOUTH);
        put(b, us ? "op_plans_table" : "model_table", 8, 0, 6, Direction.SOUTH);
        int[] l = Story.INTEL_LECTERN;
        b.set(l[0], l[1], l[2], B.facing(Blocks.LECTERN, Direction.SOUTH));
        ScenarioBuildings.sign(b, 2, 2, 9, Direction.EAST, "Pupitre :", "clic droit pour", "le rapport", "");
        for (int z = 3; z <= 9; z += 2) {
            put(b, us ? "server_rack" : "teleprinter", 2, 0, z, Direction.EAST);
            put(b, us ? "radio_console_us" : "tube_radio", 13, 0, z, Direction.WEST);
        }
        put(b, us ? "tactical_screen" : "frequency_map", 3, 1, 2, Direction.SOUTH);
        put(b, us ? "tactical_screen" : "frequency_map", 12, 1, 2, Direction.SOUTH);
        put(b, "code_safe", 12, 0, 11, Direction.NORTH);
        for (int x : new int[]{4, 11}) {
            b.set(x, 4, 7, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        b.bot(4, 0, 4, side.ally, BotRole.OFFICER, 2);
    }

    // ------------------------------------------------------------------ place d'armes et monument
    static void monument(B b, Side side) {
        boolean us = side == Side.US;
        b.fill(0, -1, 0, 15, -1, 15, Blocks.SMOOTH_STONE);
        b.fill(1, -1, 1, 14, -1, 14, us ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
        b.fill(7, -1, 9, 8, -1, 15, us ? Blocks.QUARTZ_BLOCK : Blocks.RED_CONCRETE);
        // socle à degrés, colonne et sommet visible de loin
        b.fill(4, 0, 4, 11, 0, 11, Blocks.SMOOTH_QUARTZ);
        b.fill(5, 1, 5, 10, 1, 10, Blocks.SMOOTH_QUARTZ);
        b.fill(6, 2, 6, 9, 3, 9, Blocks.CHISELED_STONE_BRICKS);
        Block shaft = us ? Blocks.QUARTZ_PILLAR : Blocks.GRAY_CONCRETE;
        b.fill(7, 4, 7, 8, 13, 8, shaft);
        b.fill(6, 14, 6, 9, 14, 9, us ? Blocks.QUARTZ_BLOCK : Blocks.LIGHT_GRAY_CONCRETE);
        if (us) {
            put(b, "golden_eagle", 7, 15, 8, Direction.SOUTH);
            put(b, "golden_eagle", 8, 15, 8, Direction.SOUTH);
            b.fill(7, 15, 7, 8, 16, 7, Blocks.GOLD_BLOCK);
        } else {
            // étoile rouge en relief au sommet
            String[] star = {"..XX..", "..XX..", "XXXXXX", ".XXXX.", "XX..XX"};
            for (int j = 0; j < star.length; j++) {
                for (int i = 0; i < 6; i++) {
                    if (star[j].charAt(i) == 'X') {
                        b.fill(5 + i, 19 - j, 7, 5 + i, 19 - j, 8, Blocks.RED_CONCRETE);
                    }
                }
            }
        }
        ScenarioBuildings.sign(b, 7, 3, 10, Direction.SOUTH, "", us ? "IN HONOR" : "СЛАВА", "Aux soldats", "");
        // mâts aux drapeaux, bancs et lampadaires
        for (int x : new int[]{2, 13}) {
            for (int z : new int[]{3, 12}) {
                b.fill(x, 0, z, x, 7, z, Blocks.IRON_BLOCK);
                ScenarioBuildings.flag(b, x, 6, z + 1, Direction.SOUTH, side);
                ScenarioBuildings.flag(b, x, 7, z + 1, Direction.SOUTH, side);
            }
        }
        for (int x = 5; x <= 10; x += 5) {
            b.set(x, 0, 13, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            Deco.lampPost(b, x, 0, 1, Direction.SOUTH);
        }
        b.bot(5, 0, 12, side.ally, BotRole.SOLDIER, 1);
        b.bot(10, 0, 12, side.ally, BotRole.SOLDIER, 1);
    }
}
