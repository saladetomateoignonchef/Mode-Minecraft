package fr.modeminecraft.world.city;

import net.neoforged.neoforge.registries.DeferredBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.DoorBlock;
import fr.modeminecraft.lab.LabRegistry;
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
    /** Volume d'une pièce du laboratoire : sol époxy en -13, air de -12 à -8, plafond technique en -7. */
    private static void cleanRoom(B b, int x0, int z0, int x1, int z1) {
        b.fill(x0, -13, z0, x1, -13, z1, LabRegistry.EPOXY_FLOOR.get());
        b.fill(x0, -12, z0, x1, -8, z1, Blocks.AIR);
        b.fill(x0, -7, z0, x1, -7, z1, LabRegistry.CEILING.get());
        for (int x = x0 + 1; x <= x1; x += 3) {
            for (int z = z0 + 1; z <= z1; z += 3) {
                b.set(x, -7, z, LabRegistry.CEILING_LIGHT.get());
            }
        }
        for (int x = x0 + 3; x <= x1; x += 8) {
            for (int z = z0 + 3; z <= z1; z += 8) {
                b.set(x, -7, z, LabRegistry.HEPA_VENT.get());
            }
        }
    }

    private static void put(B b, DeferredBlock<Block> block, int x, int y, int z, Direction facing) {
        b.set(x, y, z, B.facing(block.get(), facing));
    }

    /** Porte double (deux battants jumeaux) dans un mur est-ouest, ouverture vers le sud. */
    private static void doubleDoor(B b, Block door, int x, int z) {
        for (int i = 0; i < 2; i++) {
            BlockState s = door.defaultBlockState().setValue(DoorBlock.FACING, Direction.SOUTH)
                    .setValue(DoorBlock.HINGE, i == 0 ? DoorHingeSide.RIGHT : DoorHingeSide.LEFT);
            b.set(x + i, -12, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
            b.set(x + i, -11, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
        }
    }

    private static void ironDoor(B b, int x, int z, Direction facing) {
        BlockState s = Blocks.IRON_DOOR.defaultBlockState().setValue(DoorBlock.FACING, facing);
        b.set(x, -12, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        b.set(x, -11, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /**
     * Salle blanche souterraine, parcours logique : échelle → vestiaire → sas interverrouillé → laboratoire de chimie (18 × 14)
     * → microscopie (10 × 10) → serveurs et archives (8 × 8). Galerie d'observation vitrée et cellule à part.
     */
    private static void secretLab(B b) {
        b.fill(11, -14, 11, 37, -7, 47, LabRegistry.WALL_PANEL.get());
        cleanRoom(b, 12, 17, 25, 24);                                                    // vestiaire
        cleanRoom(b, 12, 12, 25, 15);                                                    // réserve de réactifs
        cleanRoom(b, 18, 26, 23, 31);                                                    // sas 6 × 6
        cleanRoom(b, 12, 26, 16, 31);                                                    // galerie d'observation
        cleanRoom(b, 12, 33, 29, 46);                                                    // chimie 18 × 14
        cleanRoom(b, 27, 22, 36, 31);                                                    // microscopie 10 × 10
        cleanRoom(b, 29, 13, 36, 20);                                                    // serveurs et archives 8 × 8
        cleanRoom(b, 31, 33, 36, 46);                                                    // cellule et cultures

        // passages
        b.fill(14, -12, 16, 15, -10, 16, Blocks.AIR);                                    // réserve
        b.fill(13, -12, 25, 15, -10, 25, Blocks.AIR);                                    // galerie
        doubleDoor(b, LabRegistry.AIRLOCK_DOOR.get(), 20, 25);                           // sas : porte extérieure
        doubleDoor(b, LabRegistry.AIRLOCK_DOOR.get(), 20, 32);                           // sas : porte intérieure
        ironDoor(b, 28, 32, Direction.NORTH);                                            // chimie → microscopie
        ironDoor(b, 32, 21, Direction.NORTH);                                            // microscopie → serveurs
        ironDoor(b, 30, 39, Direction.EAST);                                             // chimie → cellule
        // baies d'observation
        b.fill(12, -11, 32, 16, -10, 32, LabRegistry.WINDOW.get());
        b.fill(23, -11, 32, 26, -10, 32, LabRegistry.WINDOW.get());
        b.fill(30, -11, 34, 30, -10, 37, LabRegistry.WINDOW.get());

        // trappe et échelle cachées sous la cabane
        b.fill(22, -12, 21, 22, -2, 21, LabRegistry.WALL_PANEL.get());
        b.fill(22, -12, 22, 22, -2, 22, B.facing(Blocks.LADDER, Direction.SOUTH));
        b.set(22, -1, 22, Blocks.SPRUCE_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));

        // vestiaire : armoires, banc, moniteur d'état, commutateur
        for (int x : new int[]{17, 18, 19, 24, 25}) {
            put(b, LabRegistry.WARDROBE, x, -12, 17, Direction.SOUTH);
        }
        for (int z = 19; z <= 21; z++) {
            b.set(12, -12, z, B.stairs(Blocks.QUARTZ_STAIRS, Direction.WEST));
        }
        put(b, LabRegistry.WALL_MONITOR, 25, -11, 20, Direction.WEST);
        put(b, LabRegistry.LIGHT_SWITCH, 18, -11, 24, Direction.NORTH);
        // réserve
        for (int x = 17; x <= 24; x++) {
            put(b, LabRegistry.REAGENT_SHELF, x, -12, 12, Direction.SOUTH);
            put(b, LabRegistry.REAGENT_SHELF, x, -11, 12, Direction.SOUTH);
        }
        b.chest(12, -12, 14, Direction.EAST, "lab", false);
        // sas : brumisateurs et vestiaires stériles
        for (int[] n : new int[][]{{20, 28}, {21, 28}, {20, 29}, {21, 29}}) {
            b.set(n[0], -8, n[1], LabRegistry.MIST_NOZZLE.get());
        }
        put(b, LabRegistry.WARDROBE, 18, -12, 28, Direction.EAST);
        put(b, LabRegistry.WARDROBE, 23, -12, 28, Direction.WEST);

        // chimie : paillasses à tiroirs en U autour de l'allée centrale
        for (int z = 36; z <= 41; z++) {
            put(b, LabRegistry.BENCH_DRAWERS, 16, -12, z, Direction.EAST);
            put(b, LabRegistry.BENCH_DRAWERS, 25, -12, z, Direction.WEST);
        }
        for (int x = 17; x <= 24; x++) {
            put(b, LabRegistry.BENCH_DRAWERS, x, -12, 41, Direction.NORTH);
        }
        put(b, LabRegistry.MICROSCOPE, 16, -11, 37, Direction.EAST);
        put(b, LabRegistry.GLASSWARE, 16, -11, 39, Direction.EAST);
        put(b, LabRegistry.CENTRIFUGE, 25, -11, 37, Direction.WEST);
        put(b, LabRegistry.GLASSWARE, 25, -11, 39, Direction.WEST);
        put(b, LabRegistry.GLASSWARE, 19, -11, 41, Direction.NORTH);
        put(b, LabRegistry.LAPTOP, 22, -11, 41, Direction.NORTH);
        // au fond, les sorbonnes ; sur les côtés, paillasses murales et étagères suspendues
        for (int x = 18; x <= 23; x++) {
            put(b, LabRegistry.FUME_HOOD, x, -12, 46, Direction.NORTH);
        }
        for (int z = 36; z <= 44; z++) {
            put(b, LabRegistry.BENCH, 12, -12, z, Direction.EAST);
            if (z % 3 != 2) {
                put(b, LabRegistry.REAGENT_SHELF, 12, -10, z, Direction.EAST);
            }
        }
        put(b, LabRegistry.CENTRIFUGE, 12, -11, 38, Direction.EAST);
        put(b, LabRegistry.GLASSWARE, 12, -11, 42, Direction.EAST);
        for (int x = 13; x <= 29; x++) {
            put(b, LabRegistry.PIPES, x, -8, 46, Direction.NORTH);
        }
        put(b, LabRegistry.LIGHT_SWITCH, 18, -11, 33, Direction.SOUTH);
        put(b, LabRegistry.WALL_MONITOR, 25, -11, 33, Direction.SOUTH);

        // microscopie et analyse numérique
        for (int z = 23; z <= 30; z++) {
            put(b, z % 2 == 0 ? LabRegistry.BENCH_DRAWERS : LabRegistry.BENCH, 36, -12, z, Direction.WEST);
        }
        put(b, LabRegistry.MICROSCOPE, 36, -11, 25, Direction.WEST);
        put(b, LabRegistry.MICROSCOPE, 36, -11, 27, Direction.WEST);
        put(b, LabRegistry.LAPTOP, 36, -11, 29, Direction.WEST);
        for (int x = 29; x <= 32; x++) {
            put(b, LabRegistry.BENCH_DRAWERS, x, -12, 27, Direction.NORTH);
        }
        put(b, LabRegistry.LAPTOP, 29, -11, 27, Direction.NORTH);
        put(b, LabRegistry.MICROSCOPE, 30, -11, 27, Direction.NORTH);
        put(b, LabRegistry.GLASSWARE, 31, -11, 27, Direction.NORTH);
        put(b, LabRegistry.CENTRIFUGE, 32, -11, 27, Direction.NORTH);
        put(b, LabRegistry.WALL_MONITOR, 29, -11, 22, Direction.SOUTH);
        put(b, LabRegistry.LIGHT_SWITCH, 30, -11, 31, Direction.NORTH);

        // serveurs clignotants, coffre biométrique, console de mission et bureau
        for (int z = 13; z <= 19; z++) {
            put(b, LabRegistry.SERVER_RACK, 36, -12, z, Direction.WEST);
        }
        put(b, LabRegistry.BIOSAFE, 34, -12, 13, Direction.SOUTH);
        put(b, LabRegistry.LAPTOP, 29, -11, 18, Direction.EAST);
        put(b, LabRegistry.BENCH_DRAWERS, 29, -12, 18, Direction.EAST);
        b.set(LAB_CONSOLE[0], LAB_CONSOLE[1], LAB_CONSOLE[2], B.facing(Blocks.LECTERN, Direction.SOUTH));
        b.chest(32, -12, 13, Direction.SOUTH, "lab", false);

        // cellule et cuves de culture
        b.fill(31, -12, 42, 36, -9, 42, Blocks.IRON_BARS);
        for (int x = 32; x <= 35; x += 3) {
            b.fill(x, -12, 34, x, -12, 35, Blocks.IRON_BLOCK);
            b.fill(x, -11, 34, x, -10, 35, Blocks.LIME_STAINED_GLASS);
            b.fill(x, -9, 34, x, -9, 35, Blocks.IRON_BLOCK);
        }

        // gardes mercenaires et chercheurs
        b.pair(14, -12, 21, Faction.FALCON, 5);
        b.pair(33, -12, 39, Faction.FALCON, 3);
        b.pair(21, -12, 44, Faction.FALCON, 6);
        b.bot(20, -12, 37, Faction.CIVILIAN, BotRole.SCIENTIST, 3);
        b.bot(32, -12, 24, Faction.CIVILIAN, BotRole.SCIENTIST, 3);
    }

    /** Construit le site du laboratoire secret à l'origine donnée (commande de test {@code /mmlabo}). */
    public static void debugLab(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos o) {
        lab(new B(level, new net.minecraft.world.level.levelgen.structure.BoundingBox(o.getX(), o.getY() - 20, o.getZ(),
                o.getX() + 47, o.getY() + 24, o.getZ() + 47), o.getX(), o.getY(), o.getZ(),
                net.minecraft.util.RandomSource.create(o.asLong()), level.getSeaLevel()));
    }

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

        secretLab(b);
    }
}
