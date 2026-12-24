package fr.modeminecraft.world.city;

import fr.modeminecraft.block.security.SecurityFenceBlock;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModItems;
import fr.modeminecraft.space.rocket.LaunchPads;
import fr.modeminecraft.space.rocket.LunarRocketEntity;
import fr.modeminecraft.space.rocket.RocketRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

import java.util.List;

/**
 * Complexe de lancement lunaire (90 × 90), construit palier par palier :
 * 1 fondations (enceinte, route, préfabriqués, carneau, grues), 2 table, tour à ascenseur et bras, bunker vitré,
 * 3 cuves cryogéniques et corps de fusée, 4 fusée complète et projecteurs, 5 prête au tir (givre, plein).
 *
 * Plan (x vers l'est, z vers le sud ; portail au sud) : table et carneau est-ouest au centre nord, tour et cuves à
 * l'ouest, grues à l'est, bunker de contrôle au sud-est face à la fusée, préfabriqués au sud-ouest.
 */
public final class LaunchComplex {
    public static final int SIZE = 90;
    /** Position de la base de la fusée par rapport à l'origine du complexe. */
    public static final int RX = 45, RY = 7, RZ = 33;
    /** Niveaux de marche des paliers de la tour. */
    private static final int[] LANDINGS = {7, 15, 27, 38};

    private final B b;
    private final boolean soviet;

    private LaunchComplex(B b, boolean soviet) {
        this.b = b;
        this.soviet = soviet;
    }

    private static B builder(ServerLevel level, BlockPos o) {
        return new B(level, new BoundingBox(o.getX() - 4, level.getMinBuildHeight(), o.getZ() - 4, o.getX() + SIZE + 4,
                level.getMaxBuildHeight() - 1, o.getZ() + SIZE + 4), o.getX(), o.getY(), o.getZ(), RandomSource.create(o.asLong()),
                level.getSeaLevel());
    }

    /** Construit le palier demandé (les précédents doivent exister ; le palier 1 déblaie le terrain). */
    public static void build(ServerLevel level, BlockPos origin, int stage, boolean soviet) {
        LaunchComplex c = new LaunchComplex(builder(level, origin), soviet);
        switch (stage) {
            case 1 -> c.foundations();
            case 2 -> c.tower();
            case 3 -> {
                c.cryoFarm();
                rocket(level, origin, 3, soviet);
            }
            case 4 -> {
                c.removeCranes();
                c.lights();
                rocket(level, origin, 4, soviet);
            }
            default -> {
                c.sirens();
                rocket(level, origin, 5, soviet);
            }
        }
        LaunchPads.get(level).put(origin, soviet, stage);
    }

    /** Avancées intermédiaires du chantier, entre deux paliers (quêtes de l'Acte II). */
    public static void part(ServerLevel level, BlockPos origin, boolean soviet, String part) {
        LaunchComplex c = new LaunchComplex(builder(level, origin), soviet);
        switch (part) {
            case "table" -> c.table();
            case "power" -> {
                c.bunker();
                c.floodMast(24, 16);
                c.floodMast(68, 30);
                c.floodMast(24, 52);
                c.floodMast(58, 52);
            }
            case "radars" -> {
                c.b.set(52, 6, 76, ModBlocks.ROTATING_RADAR.get());
                c.b.set(68, 6, 66, ModBlocks.ROTATING_RADAR.get());
                for (int x = 55; x <= 63; x += 4) {
                    c.b.set(x, 2, 79, B.facing(ModBlocks.GIANT_SCREEN.get(), Direction.NORTH));
                }
            }
            case "rocket_body" -> rocket(level, origin, 3, soviet);
            default -> {}
        }
    }

    private static void rocket(ServerLevel level, BlockPos origin, int stage, boolean soviet) {
        double x = origin.getX() + RX + 0.5, y = origin.getY() + RY, z = origin.getZ() + RZ + 0.5;
        AABB around = new AABB(x - 3, y - 2, z - 3, x + 3, y + 40, z + 3);
        level.getChunk((int) x >> 4, (int) z >> 4);
        List<LunarRocketEntity> found = level.getEntitiesOfClass(LunarRocketEntity.class, around);
        LunarRocketEntity rocket = found.isEmpty()
                ? (soviet ? RocketRegistry.ROCKET_URSS : RocketRegistry.ROCKET_US).get().create(level) : found.get(0);
        if (rocket == null) {
            return;
        }
        rocket.setPos(x, y, z);
        rocket.setBuild(stage);
        rocket.setHomePad(new BlockPos((int) Math.floor(x), (int) y, (int) Math.floor(z)));
        if (found.isEmpty()) {
            level.addFreshEntity(rocket);
        }
    }

    // ------------------------------------------------------------------ palier 1 : fondations

    private void foundations() {
        b.ground(0, 0, SIZE - 1, SIZE - 1, Blocks.COARSE_DIRT.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 52);
        // route lourde du portail sud jusqu'au pied de la rampe
        b.fill(40, -1, 53, 45, -1, SIZE - 1, Blocks.GRAY_CONCRETE.defaultBlockState());
        for (int z = 55; z < SIZE; z += 4) {
            b.set(42, -1, z, Blocks.YELLOW_CONCRETE.defaultBlockState());
            b.set(43, -1, z, Blocks.YELLOW_CONCRETE.defaultBlockState());
        }
        fence();
        // aire bétonnée de la zone de tir
        b.fill(21, -1, 14, 68, -1, 52, ModBlocks.LAUNCH_CONCRETE.get().defaultBlockState());
        trenchWalls(3);
        crane(64, 16);
        crane(64, 46);
        prefab(8, 58);
        prefab(8, 72);
        b.fill(21, -1, 64, 39, -1, 65, Blocks.GRAVEL.defaultBlockState());         // allée des préfabriqués
        b.fill(21, -1, 78, 39, -1, 79, Blocks.GRAVEL.defaultBlockState());
        // table à plans du directeur
        b.set(30, 0, 61, Blocks.CARTOGRAPHY_TABLE.defaultBlockState());
        b.set(31, 0, 61, Blocks.CRAFTING_TABLE.defaultBlockState());
        b.set(32, 0, 61, Blocks.LANTERN.defaultBlockState());
    }

    private void fence() {
        Block fence = soviet ? ModBlocks.SECURITY_FENCE_GREEN.get() : ModBlocks.SECURITY_FENCE.get();
        int last = SIZE - 1;
        for (int i = 0; i <= last; i++) {
            fenceColumn(fence, i, 0, true, i);
            if (i < 39 || i > 46) {
                fenceColumn(fence, i, last, true, i);
            }
            if (i > 0 && i < last) {
                fenceColumn(fence, 0, i, false, i);
                fenceColumn(fence, last, i, false, i);
            }
        }
        // guérite et piliers du portail
        for (int x : new int[]{38, 47}) {
            b.fill(x, 0, last, x, 4, last, ModBlocks.LAUNCH_CONCRETE.get());
            b.set(x, 5, last, Blocks.SEA_LANTERN);
        }
        b.fill(48, 0, 84, 51, 3, 87, ModBlocks.LAUNCH_CONCRETE.get());
        b.fill(49, 0, 85, 50, 2, 86, Blocks.AIR);
        b.fill(48, 1, 85, 48, 2, 86, Blocks.GLASS);                                // baie vers la route
        b.fill(50, 0, 84, 50, 1, 84, Blocks.AIR);
    }

    private void fenceColumn(Block fence, int x, int z, boolean alongX, int i) {
        boolean corner = (x == 0 || x == SIZE - 1) && (z == 0 || z == SIZE - 1);
        BlockState s = fence.defaultBlockState();
        boolean n = z > 0 && (x == 0 || x == SIZE - 1), so = z < SIZE - 1 && (x == 0 || x == SIZE - 1);
        boolean w = x > 0 && (z == 0 || z == SIZE - 1), e = x < SIZE - 1 && (z == 0 || z == SIZE - 1);
        BlockPos at = b.pos(x, 0, z);
        s = s.setValue(BlockStateProperties.NORTH, n).setValue(BlockStateProperties.SOUTH, so)
                .setValue(BlockStateProperties.WEST, w).setValue(BlockStateProperties.EAST, e)
                .setValue(SecurityFenceBlock.POST, corner || SecurityFenceBlock.postAt(at));
        for (int y = 0; y <= 2; y++) {
            b.set(x, y, z, y == 1 && i % 12 == 6 ? s.setValue(SecurityFenceBlock.SIGN,
                    soviet ? SecurityFenceBlock.Sign.USSR : SecurityFenceBlock.Sign.US) : s);
        }
        b.set(x, 3, z, ModBlocks.CONCERTINA_WIRE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z));
    }

    /** Parois réfractaires du carneau (est-ouest, ouvert aux deux bouts) et déflecteur central. */
    private void trenchWalls(int height) {
        BlockState brick = ModBlocks.FLAME_BRICK.get().defaultBlockState();
        b.fill(31, -1, 29, 58, -1, 37, brick);
        b.fill(31, 0, 29, 58, height, 29, brick);
        b.fill(31, 0, 37, 58, height, 37, brick);
        b.fill(43, 0, 30, 47, 0, 36, brick);                                       // déflecteur en dos d'âne
        b.fill(44, 1, 30, 46, 1, 36, brick);
        b.fill(45, 2, 30, 45, 2, 36, brick);
    }

    private void crane(int x, int z) {
        BlockState truss = Blocks.YELLOW_CONCRETE.defaultBlockState();
        b.fill(x - 1, -1, z - 1, x + 1, -1, z + 1, ModBlocks.LAUNCH_CONCRETE.get().defaultBlockState());
        b.fill(x, 0, z, x, 22, z, ModBlocks.LAUNCH_TRUSS.get().defaultBlockState());
        b.set(x, 23, z, truss);
        for (int i = 1; i <= 9; i++) {
            b.set(x - i, 23, z, ModBlocks.LAUNCH_TRUSS.get());                     // flèche vers la table
        }
        for (int i = 1; i <= 3; i++) {
            b.set(x + i, 23, z, truss);                                            // contrepoids
        }
        b.set(x + 3, 22, z, Blocks.IRON_BLOCK);
        b.fill(x - 8, 17, z, x - 8, 22, z, Blocks.CHAIN.defaultBlockState());
        b.set(x - 8, 16, z, Blocks.ANVIL);
        b.set(x, 24, z, Blocks.REDSTONE_LAMP);
    }

    private void removeCranes() {
        for (int z : new int[]{16, 46}) {
            b.fill(54, 0, z, 67, 24, z, Blocks.AIR);
        }
    }

    /** Préfabriqué chauffé de 12 × 9 : porte à l'est sur l'allée. */
    private void prefab(int x, int z) {
        b.fill(x, -1, z, x + 12, -1, z + 8, Blocks.SPRUCE_PLANKS.defaultBlockState());
        b.walls(x, 0, z, x + 12, 3, z + 8, Blocks.WHITE_TERRACOTTA);
        b.fill(x, 4, z, x + 12, 4, z + 8, Blocks.GRAY_CONCRETE);
        for (int i = x + 2; i <= x + 10; i += 4) {
            b.fill(i, 1, z, i + 1, 2, z, Blocks.GLASS.defaultBlockState());
            b.fill(i, 1, z + 8, i + 1, 2, z + 8, Blocks.GLASS.defaultBlockState());
        }
        door(Blocks.SPRUCE_DOOR, x + 12, z + 6, Direction.WEST);
        b.set(x + 1, 0, z + 1, Blocks.FURNACE);                                    // poêle
        b.fill(x + 1, 1, z + 1, x + 1, 5, z + 1, Blocks.IRON_BARS.defaultBlockState());
        b.set(x + 6, 3, z + 4, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        b.fill(x + 4, 0, z + 1, x + 6, 0, z + 1, Blocks.SMOOTH_STONE_SLAB.defaultBlockState());
        b.fill(x + 8, 0, z + 1, x + 9, 0, z + 1, Blocks.BARREL.defaultBlockState());
        b.set(x + 1, 0, z + 7, Blocks.RED_BED.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.EAST)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.FOOT));
        b.set(x + 2, 0, z + 7, Blocks.RED_BED.defaultBlockState()
                .setValue(net.minecraft.world.level.block.BedBlock.FACING, Direction.EAST)
                .setValue(net.minecraft.world.level.block.BedBlock.PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
    }

    // ------------------------------------------------------------------ palier 2 : table, tour, bunker

    private void tower() {
        table();
        steelTower();
        arms(b, true, true);
        bunker();
        floodMast(24, 16);
        floodMast(68, 30);
        floodMast(24, 52);
        floodMast(58, 52);
    }

    private void table() {
        BlockState concrete = ModBlocks.LAUNCH_CONCRETE.get().defaultBlockState();
        for (int x = 31; x <= 58; x++) {
            for (int z = 20; z <= 45; z++) {
                for (int y = 0; y <= 6; y++) {
                    boolean trench = z >= 30 && z <= 36 && y <= 5;
                    boolean opening = y == 6 && x >= 41 && x <= 49 && z >= 31 && z <= 35;
                    if (!trench && !opening) {
                        b.set(x, y, z, concrete);
                    }
                }
            }
        }
        trenchWalls(5);
        // bandes jaunes et noires autour de l'ouverture des tuyères
        for (int x = 40; x <= 50; x++) {
            for (int z = 30; z <= 36; z++) {
                if (x == 40 || x == 50 || z == 30 || z == 36) {
                    b.set(x, 6, z, ((x + z) & 1) == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                }
            }
        }
        // rampe d'accès au sud (6 blocs de large, une marche par bloc) et ses joues
        for (int step = 0; step < 7; step++) {
            int z = 52 - step;
            b.fill(40, 0, z, 45, step - 1, z, concrete);
            b.fill(40, step, z, 45, step, z, B.stairs(Blocks.POLISHED_ANDESITE_STAIRS, Direction.NORTH));
        }
        // pinces de maintien, crochet tourné vers la fusée
        clamp(45, 30, Direction.SOUTH);
        clamp(45, 36, Direction.NORTH);
        clamp(40, 33, Direction.EAST);
        clamp(50, 33, Direction.WEST);
        // conduites du système de déluge le long de la table
        for (int x = 31; x <= 58; x++) {
            b.set(x, 5, 19, ModBlocks.CRYO_PIPE.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
            b.set(x, 5, 46, x >= 40 && x <= 45 ? Blocks.AIR.defaultBlockState()
                    : ModBlocks.CRYO_PIPE.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        }
        for (int x = 31; x <= 58; x += 9) {
            b.fill(x, 0, 19, x, 4, 19, Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private void clamp(int x, int z, Direction toward) {
        b.set(x, 7, z, B.facing(ModBlocks.LAUNCH_CLAMP.get(), toward));
    }

    /** Tour ombilicale de 42 blocs : quatre poteaux en treillis, ceintures, paliers, ascenseur, paratonnerre. */
    private void steelTower() {
        BlockState truss = ModBlocks.LAUNCH_TRUSS.get().defaultBlockState();
        BlockState grating = ModBlocks.LAUNCH_GRATING.get().defaultBlockState();
        for (int x : new int[]{31, 37}) {
            for (int z : new int[]{30, 36}) {
                b.fill(x, 7, z, x, 48, z, truss);
            }
        }
        for (int y = 10; y <= 48; y += 4) {                                        // ceintures
            b.fill(31, y, 30, 37, y, 30, truss);
            b.fill(31, y, 36, 37, y, 36, truss);
            b.fill(31, y, 30, 31, y, 36, truss);
        }
        for (int i = 1; i < LANDINGS.length; i++) {                                // paliers et garde-corps
            int floor = LANDINGS[i] - 1;
            b.fill(32, floor, 31, 37, floor, 35, grating);
            b.fill(32, floor + 1, 30, 36, floor + 1, 30, Blocks.IRON_BARS.defaultBlockState());
            b.fill(32, floor + 1, 36, 36, floor + 1, 36, Blocks.IRON_BARS.defaultBlockState());
        }
        b.fill(31, 49, 30, 37, 49, 36, grating);
        // ascenseur industriel : un bouton par palier sur son montant, cage ouverte vers la fusée
        BlockState button = B.facing(ModBlocks.LIFT_BUTTON.get(), Direction.NORTH);
        for (int walk : LANDINGS) {
            b.fill(33, walk, 36, 33, walk + 1, 36, truss);
            b.set(33, walk + 1, 35, button);
            b.set(34, walk, 36, Blocks.IRON_BARS);
            b.set(32, walk + 2, 35, Blocks.LANTERN);
        }
        b.fill(34, 50, 33, 34, 56, 33, Blocks.IRON_BARS.defaultBlockState());      // paratonnerre
        b.set(34, 57, 33, Blocks.LIGHTNING_ROD);
        b.set(31, 50, 30, Blocks.REDSTONE_LAMP);
        b.set(37, 50, 36, Blocks.REDSTONE_LAMP);
    }

    /** Passerelle d'équipage couverte (Y+31) et deux bras de carburant ; posés ou rétractés. */
    private static void arms(B b, boolean crew, boolean fuel) {
        BlockState grating = ModBlocks.LAUNCH_GRATING.get().defaultBlockState();
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        for (int x = 38; x <= 42; x++) {
            for (int z = 32; z <= 34; z++) {
                b.set(x, 37, z, crew ? grating : air);
                b.set(x, 41, z, crew ? Blocks.WHITE_CONCRETE.defaultBlockState() : air);
            }
            for (int z : new int[]{31, 35}) {
                b.set(x, 37, z, crew ? grating : air);
                b.fill(x, 38, z, x, 39, z, crew ? bars : air);
                b.set(x, 40, z, crew ? Blocks.WHITE_CONCRETE.defaultBlockState() : air);
            }
        }
        BlockState pipe = ModBlocks.CRYO_PIPE.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        for (int y : new int[]{14, 26}) {
            int end = y == 14 ? 40 : 42;
            for (int x = 38; x <= end; x++) {
                b.set(x, y, 33, fuel ? pipe : air);
                b.set(x, y, 32, fuel ? grating : air);
            }
        }
    }

    public static void crewArm(ServerLevel level, BlockPos origin, boolean present) {
        B b = builder(level, origin);
        BlockState grating = ModBlocks.LAUNCH_GRATING.get().defaultBlockState();
        for (int x = 42; x >= 38; x--) {
            for (int z = 31; z <= 35; z++) {
                for (int y = 37; y <= 41; y++) {
                    BlockState s = Blocks.AIR.defaultBlockState();
                    if (present) {
                        if (y == 37) {
                            s = grating;
                        } else if (y == 41 && z >= 32 && z <= 34 || y == 40 && (z == 31 || z == 35)) {
                            s = Blocks.WHITE_CONCRETE.defaultBlockState();
                        } else if (y < 40 && (z == 31 || z == 35)) {
                            s = Blocks.IRON_BARS.defaultBlockState();
                        }
                    }
                    BlockPos p = b.pos(x, y, z);
                    if (!present && !level.getBlockState(p).isAir()) {
                        level.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 1, 0.3, 0.3, 0.3, 0.01);
                    }
                    level.setBlock(p, s, 3);
                }
            }
        }
    }

    public static void fuelArms(ServerLevel level, BlockPos origin, boolean present) {
        B b = builder(level, origin);
        BlockState pipe = ModBlocks.CRYO_PIPE.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        BlockState grating = ModBlocks.LAUNCH_GRATING.get().defaultBlockState();
        for (int y : new int[]{14, 26}) {
            int end = y == 14 ? 40 : 42;
            for (int x = 38; x <= end; x++) {
                BlockPos p = b.pos(x, y, 33);
                if (!present) {
                    level.sendParticles(ParticleTypes.CLOUD, p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.4, 0.4, 0.4, 0.03);
                }
                level.setBlock(p, present ? pipe : Blocks.AIR.defaultBlockState(), 3);
                level.setBlock(b.pos(x, y, 32), present ? grating : Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /** Bunker de contrôle vitré, à une quarantaine de blocs, baies tournées vers la fusée ; sas d'essai EVA. */
    private void bunker() {
        BlockState wall = ModBlocks.LAUNCH_CONCRETE.get().defaultBlockState();
        b.fill(50, -1, 62, 72, -1, 80, Blocks.POLISHED_ANDESITE.defaultBlockState());
        b.walls(50, 0, 62, 72, 4, 80, wall.getBlock());
        b.fill(50, 5, 62, 72, 5, 80, wall);
        b.fill(52, 6, 64, 70, 6, 78, wall);
        for (int x = 50; x <= 72; x++) {                                           // casquette inclinée face au pas de tir
            b.set(x, 5, 61, B.stairsTop(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH));
            b.set(x, 0, 61, B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH));
        }
        b.fill(52, 1, 62, 70, 3, 62, Blocks.GRAY_STAINED_GLASS.defaultBlockState());
        for (int x = 57; x <= 70; x += 6) {
            b.fill(x, 1, 62, x, 3, 62, wall);
        }
        // porte blindée à l'ouest (bouton de chaque côté), reliée à la route
        door(Blocks.IRON_DOOR, 50, 70, Direction.EAST);
        door(Blocks.IRON_DOOR, 50, 71, Direction.EAST);
        button(49, 1, 69, Direction.WEST);
        button(51, 1, 69, Direction.EAST);
        b.fill(46, -1, 70, 49, -1, 71, Blocks.GRAVEL.defaultBlockState());
        // consoles face aux baies (l'opérateur regarde la fusée), armoires et écran géant au fond
        String console = soviet ? "launch_console" : "us_launch_console";
        for (int x = 53; x <= 63; x += 2) {
            b.set(x, 0, 64, B.facing(ModBlocks.realism(console), Direction.SOUTH));
            b.set(x, 0, 66, Blocks.SPRUCE_STAIRS.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.StairBlock.FACING, Direction.SOUTH));
        }
        for (int x = 53; x <= 61; x++) {
            b.set(x, 0, 79, B.facing(ModBlocks.realism("server_rack"), Direction.NORTH));
            b.set(x, 1, 79, B.facing(ModBlocks.realism("server_rack"), Direction.NORTH));
        }
        for (int x = 55; x <= 67; x += 6) {
            b.set(x, 4, 70, Blocks.SEA_LANTERN);
        }
        // sas d'essai de la combinaison (angle sud-est) : deux portes, borne d'oxygène et casier de tenues
        b.fill(66, 0, 73, 66, 4, 80, wall);
        b.fill(66, 0, 73, 72, 4, 73, wall);
        door(Blocks.IRON_DOOR, 66, 76, Direction.EAST);
        button(65, 1, 75, Direction.WEST);
        button(67, 1, 75, Direction.EAST);
        b.fill(64, 0, 73, 65, 4, 73, wall);
        b.fill(64, 0, 75, 64, 4, 80, Blocks.GLASS.defaultBlockState());
        door(Blocks.IRON_DOOR, 64, 76, Direction.EAST);
        button(63, 1, 75, Direction.WEST);
        button(65, 1, 77, Direction.EAST);
        b.set(71, 0, 77, B.facing(ModBlocks.EVA_STATION.get(), Direction.WEST));
        List<ItemStack> suits = soviet
                ? List.of(ModItems.EVA_HELMET_SOVIET.toStack(), ModItems.EVA_CHESTPLATE_SOVIET.toStack(),
                ModItems.EVA_LEGGINGS_SOVIET.toStack(), ModItems.EVA_BOOTS_SOVIET.toStack(), ModItems.EVA_O2_CARTRIDGE.toStack(4))
                : List.of(ModItems.EVA_HELMET_US.toStack(), ModItems.EVA_CHESTPLATE_US.toStack(), ModItems.EVA_LEGGINGS_US.toStack(),
                ModItems.EVA_BOOTS_US.toStack(), ModItems.EVA_O2_CARTRIDGE.toStack(4));
        b.itemChest(71, 0, 79, Direction.WEST, suits, Component.translatable("block.modeminecraft.eva_station"));
        // toit : radar tournant et balise
        b.set(56, 7, 70, ModBlocks.ROTATING_RADAR.get());
        b.set(66, 7, 66, Blocks.REDSTONE_LAMP);
        b.fill(68, 7, 76, 68, 10, 76, Blocks.IRON_BARS.defaultBlockState());
    }

    private void door(Block door, int x, int z, Direction facing) {
        BlockState s = door.defaultBlockState().setValue(net.minecraft.world.level.block.DoorBlock.FACING, facing);
        b.set(x, 0, z, s);
        b.set(x, 1, z, s.setValue(net.minecraft.world.level.block.DoorBlock.HALF,
                net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER));
    }

    /** Bouton de porte posé contre le mur, tourné vers celui qui appuie. */
    private void button(int x, int y, int z, Direction facing) {
        b.set(x, y, z, Blocks.STONE_BUTTON.defaultBlockState().setValue(net.minecraft.world.level.block.ButtonBlock.FACING, facing));
    }

    /** Mât paratonnerre et projecteur : éclaire la fusée dans la nuit et le blizzard. */
    private void floodMast(int x, int z) {
        b.fill(x, 0, z, x, 19, z, Blocks.IRON_BARS.defaultBlockState());
        b.set(x, -1, z, ModBlocks.LAUNCH_CONCRETE.get());
        b.fill(x - 1, 20, z, x + 1, 21, z, Blocks.SEA_LANTERN.defaultBlockState());
        b.set(x, 22, z, Blocks.LIGHTNING_ROD);
    }

    // ------------------------------------------------------------------ paliers 3 à 5

    private void cryoFarm() {
        for (int z : new int[]{22, 44}) {
            b.fill(7, -1, z - 5, 17, -1, z + 5, ModBlocks.LAUNCH_CONCRETE.get().defaultBlockState());
            for (int dx = -4; dx <= 4; dx++) {
                for (int dy = -3; dy <= 3; dy++) {
                    for (int dz = -4; dz <= 4; dz++) {
                        if (dx * dx + dy * dy + dz * dz <= 13) {
                            b.set(12 + dx, 6 + dy, z + dz, Blocks.BARRIER);        // volume solide de la cuve
                        }
                    }
                }
            }
            b.set(12, 6, z, ModBlocks.CRYO_SPHERE.get());
        }
        // conduites givrées : entre les cuves, puis vers la tour par-dessus la zone, sur des supports
        BlockState alongZ = ModBlocks.CRYO_PIPE.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z);
        BlockState alongX = ModBlocks.CRYO_PIPE.get().defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X);
        b.fill(18, 6, 22, 18, 6, 44, alongZ);
        for (int x = 17; x <= 18; x++) {
            b.set(x, 6, 22, alongX);
            b.set(x, 6, 44, alongX);
        }
        for (int x = 19; x <= 30; x++) {
            b.set(x, 7, 28, alongX);
        }
        b.set(18, 7, 28, ModBlocks.CRYO_PIPE.get().defaultBlockState());
        for (int x = 22; x <= 28; x += 3) {
            b.fill(x, 0, 28, x, 6, 28, Blocks.IRON_BARS.defaultBlockState());
        }
        for (int z = 26; z <= 40; z += 7) {
            b.fill(18, 0, z, 18, 5, z, Blocks.IRON_BARS.defaultBlockState());
        }
    }

    private void lights() {
        for (int[] p : new int[][]{{33, 22}, {56, 22}, {33, 43}, {56, 43}}) {
            b.set(p[0], 7, p[1], Blocks.SEA_LANTERN);
        }
    }

    private void sirens() {
        for (int[] p : new int[][]{{48, 62}, {31, 20}, {58, 45}}) {
            int y = p[0] == 48 ? 0 : 7;
            b.fill(p[0], y, p[1], p[0], y + 1, p[1], Blocks.IRON_BARS.defaultBlockState());
            b.set(p[0], y + 2, p[1], B.facing(ModBlocks.ALARM_LAMP.get(), Direction.SOUTH));
        }
    }
}
