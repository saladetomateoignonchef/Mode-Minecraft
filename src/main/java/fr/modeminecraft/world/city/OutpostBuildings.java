package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;


/**
 * Plans des sites militaires isolés (48 x 48 blocs, centre en 24, 24 ; y = 0 : niveau de marche en surface) :
 * bunker de commandement (porte blindée) et
 * laboratoire secret (sous une cabane). Chacun a un pupitre (lutrin) qui porte sa fonction.
 */
public final class OutpostBuildings {
    private OutpostBuildings() {}

    /** Pupitres : codes de lancement du silo, table de commandement du bunker, documents du laboratoire. */
    public static final int[] SILO_CONSOLE = {24, -19, 12}, BUNKER_CONSOLE = {24, -9, 9}, LAB_CONSOLE = {30, -12, 15};

    private static final Block CONCRETE = Blocks.POLISHED_DEEPSLATE;

    // ------------------------------------------------------------------ bunker de commandement
    static void bunker(B b, boolean soviet) {
        Faction f = soviet ? Faction.SOVIET : Faction.GARRISON;
        Block face = soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE;
        Block mark = soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        b.ground(16, 33, 32, 45, Blocks.COARSE_DIRT.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 8);
        // entrée : blockhaus sous une butte de terre
        b.fill(19, -1, 29, 29, 4, 34, face);
        b.fill(19, 5, 29, 29, 5, 34, Blocks.MOSS_BLOCK);
        b.fill(20, 6, 30, 28, 6, 33, Blocks.MOSS_CARPET);
        b.fill(23, 4, 34, 25, 4, 34, mark);
        Deco.sandbags(b, 17, 0, 38, 21, 38);
        Deco.sandbags(b, 27, 0, 38, 31, 38);
        Deco.camoNet(b, 18, 35, 30, 41, 4, false);
        b.turret(19, 0, 37, soviet ? MountedGunEntity.Kind.DSHK : MountedGunEntity.Kind.M2, 0, f);
        b.turret(29, 0, 37, soviet ? MountedGunEntity.Kind.DSHK : MountedGunEntity.Kind.M2, 0, f);
        b.pair(23, 0, 40, f, 8);
        b.set(20, 5, 29, Blocks.LIGHTNING_ROD);

        // massif souterrain puis escalier (on descend vers le nord)
        b.fill(10, -11, 5, 38, -5, 24, CONCRETE);
        b.fill(22, -11, 23, 26, -2, 32, CONCRETE);
        b.fill(23, 0, 29, 25, 2, 34, Blocks.AIR);                                       // couloir d'entrée
        b.fill(23, -1, 32, 25, -1, 34, Blocks.SMOOTH_STONE);
        for (int i = 0; i <= 8; i++) {
            int z = 31 - i, y = -1 - i;
            b.fill(23, y, z, 25, y, z, B.stairs(Blocks.DEEPSLATE_BRICK_STAIRS, Direction.SOUTH));
            b.fill(23, y + 1, z, 25, y + 4, z, Blocks.AIR);
            b.fill(23, y - 1, z, 25, y - 1, z, CONCRETE);
        }
        // couloir central, salles latérales, salle de commandement au fond
        room(b, 23, 14, 25, 23);
        room(b, 11, 17, 20, 23);
        room(b, 28, 17, 37, 23);
        room(b, 11, 6, 13, 15);
        room(b, 35, 6, 37, 15);
        room(b, 15, 6, 33, 12);                                                         // commandement
        Deco.door(b, 24, -9, 13, Direction.SOUTH, Blocks.IRON_DOOR);                    // porte blindée
        b.set(23, -8, 14, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        b.set(23, -8, 12, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        for (int[] door : new int[][]{{21, 20}, {22, 20}, {26, 20}, {27, 20}, {14, 9}, {34, 9}}) {
            b.fill(door[0], -9, door[1], door[0], -8, door[1], Blocks.AIR);
            b.set(door[0], -10, door[1], Blocks.SMOOTH_STONE);
        }
        for (int[] l : new int[][]{{24, 16}, {24, 21}, {15, 20}, {33, 20}, {12, 10}, {36, 10}, {19, 9}, {29, 9}, {24, 8}}) {
            b.set(l[0], -5, l[1], Blocks.SEA_LANTERN);
        }
        // commandement : écrans, table des cartes, pupitre
        for (int x = 17; x <= 31; x++) {
            b.set(x, -8, 5, x % 2 == 0 ? Blocks.BLACK_STAINED_GLASS : Blocks.BLUE_STAINED_GLASS);
            b.set(x, -7, 5, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, x % 3 != 0));
        }
        b.fill(22, -9, 8, 26, -9, 8, Blocks.CARTOGRAPHY_TABLE);
        b.set(BUNKER_CONSOLE[0], BUNKER_CONSOLE[1], BUNKER_CONSOLE[2], B.facing(Blocks.LECTERN, Direction.SOUTH));
        Deco.desk(b, 17, -9, 7, Direction.SOUTH);
        Deco.desk(b, 31, -9, 7, Direction.SOUTH);
        b.chest(32, -9, 11, Direction.WEST, "city_vault", false);
        b.bot(20, -9, 10, f, BotRole.OFFICER, 4);
        b.bot(28, -9, 10, f, BotRole.SOLDIER, 4);
        b.bot(24, -9, 11, f, BotRole.SOLDIER, 3);
        // dortoir (ouest), armurerie (est), radio et générateur (au fond)
        for (int x = 12; x <= 18; x += 3) {
            Deco.bed(b, x, -9, 22, Direction.SOUTH, soviet ? Blocks.RED_BED : Blocks.GREEN_BED);
        }
        b.pair(14, -9, 18, f, 4);
        for (int x = 29; x <= 37; x += 2) {
            Deco.armoryRack(b, x, -8, 23, Direction.NORTH);
            b.chest(x, -9, 23, Direction.NORTH, "military_base", false);
        }
        b.pair(31, -9, 19, f, 4);
        b.set(11, -9, 7, Blocks.JUKEBOX);
        b.set(11, -9, 8, Blocks.NOTE_BLOCK);
        b.chest(11, -9, 14, Direction.EAST, "military_base", false);
        b.fill(36, -9, 6, 37, -8, 8, Blocks.IRON_BLOCK);
        b.set(36, -7, 6, Blocks.LIGHTNING_ROD);
        b.pair(24, -9, 18, f, 5);
    }

    /** Salle du bunker : sol à -10, 4 blocs de haut. */
    private static void room(B b, int x0, int z0, int x1, int z1) {
        b.fill(x0, -9, z0, x1, -6, z1, Blocks.AIR);
        b.fill(x0, -10, z0, x1, -10, z1, Blocks.SMOOTH_STONE);
    }

    // ------------------------------------------------------------------ laboratoire secret
    static void lab(B b) {
        b.ground(19, 19, 29, 29, Blocks.COARSE_DIRT.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 7);
        // cabane de trappeur délabrée
        b.walls(20, 0, 20, 28, 3, 28, Blocks.SPRUCE_PLANKS);
        for (int x : new int[]{20, 28}) {
            for (int z : new int[]{20, 28}) {
                b.fill(x, 0, z, x, 4, z, Blocks.SPRUCE_LOG);
            }
        }
        b.fill(20, -1, 20, 28, -1, 28, Blocks.SPRUCE_PLANKS);
        b.fill(20, 4, 20, 28, 4, 28, B.slab(Blocks.SPRUCE_SLAB, false));
        b.fill(24, 4, 24, 26, 4, 26, Blocks.AIR);                                       // toit crevé
        b.fill(24, 0, 28, 24, 1, 28, Blocks.AIR);                                       // porte
        b.fill(20, 1, 23, 20, 2, 24, Blocks.AIR);
        b.set(27, 0, 21, Blocks.CRAFTING_TABLE);
        b.set(27, 0, 22, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        b.set(21, 0, 27, Blocks.COBWEB);

        // laboratoire enterré
        b.fill(11, -14, 11, 37, -7, 37, Blocks.WHITE_CONCRETE);
        b.fill(12, -12, 12, 36, -9, 36, Blocks.AIR);
        b.fill(12, -13, 12, 36, -13, 36, Blocks.SMOOTH_QUARTZ);
        b.fill(12, -12, 26, 36, -9, 26, Blocks.LIGHT_GRAY_CONCRETE);                    // cloisons
        b.fill(27, -12, 12, 27, -9, 25, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(19, -12, 26, 20, -11, 26, Blocks.AIR);
        b.fill(27, -12, 20, 27, -11, 21, Blocks.AIR);
        for (int x = 15; x <= 33; x += 6) {
            for (int z = 15; z <= 33; z += 6) {
                b.set(x, -8, z, Blocks.SEA_LANTERN);
            }
        }
        // trappe et échelle cachées sous la cabane
        b.fill(22, -12, 21, 22, -2, 21, Blocks.WHITE_CONCRETE);
        b.fill(22, -12, 22, 22, -2, 22, B.facing(Blocks.LADDER, Direction.SOUTH));
        b.set(22, -1, 22, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
        // paillasses
        for (int x = 15; x <= 23; x += 4) {
            for (int z = 15; z <= 19; z += 4) {
                b.fill(x, -12, z, x + 1, -12, z, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
                b.set(x, -11, z, Blocks.BREWING_STAND);
                b.set(x + 1, -11, z, Blocks.FLOWER_POT);
            }
        }
        b.set(13, -12, 22, Blocks.WATER_CAULDRON.defaultBlockState().setValue(BlockStateProperties.LEVEL_CAULDRON, 3));
        b.set(13, -12, 24, Blocks.CAULDRON);
        // cuves de culture
        for (int x = 14; x <= 32; x += 6) {
            b.fill(x, -12, 33, x + 1, -12, 34, Blocks.IRON_BLOCK);
            b.fill(x, -11, 33, x + 1, -10, 34, Blocks.LIME_STAINED_GLASS);
            b.fill(x, -9, 33, x + 1, -9, 34, Blocks.IRON_BLOCK);
        }
        // cellule
        b.fill(12, -12, 30, 16, -10, 30, Blocks.IRON_BARS);
        // serveurs et bureau des documents
        for (int z = 13; z <= 23; z += 2) {
            b.fill(35, -12, z, 36, -12, z, Blocks.OBSERVER);
            b.fill(35, -11, z, 36, -11, z, Blocks.IRON_BLOCK);
        }
        b.set(LAB_CONSOLE[0], LAB_CONSOLE[1], LAB_CONSOLE[2], B.facing(Blocks.LECTERN, Direction.SOUTH));
        Deco.desk(b, 30, -12, 13, Direction.SOUTH);
        b.fill(29, -10, 12, 31, -9, 12, Blocks.BOOKSHELF);
        b.chest(33, -12, 12, Direction.SOUTH, "lab", false);
        b.chest(12, -12, 14, Direction.EAST, "lab", false);
        // gardes mercenaires et chercheurs
        b.pair(18, -12, 22, Faction.FALCON, 6);
        b.pair(31, -12, 21, Faction.FALCON, 4);
        b.pair(24, -12, 30, Faction.FALCON, 8);
        b.bot(17, -12, 17, Faction.CIVILIAN, BotRole.SCIENTIST, 4);
        b.bot(23, -12, 31, Faction.CIVILIAN, BotRole.SCIENTIST, 4);
    }
}
