package fr.modeminecraft.world.city;

import fr.modeminecraft.block.city.LampDecoBlock;
import fr.modeminecraft.block.silo.MissileLetterBlock;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;

import java.util.ArrayList;
import java.util.List;

/**
 * Silo à missile (48 x 48, centre en 24, 24), plan identique pour les deux camps : enceinte polygonale à double concertina,
 * miradors, portail et barrière, couronne octogonale et trappe blindée (dalle coulissante américaine, dôme basculant
 * soviétique), bunker d'accès à ascenseur, radôme ; sous terre un tube de 9 de diamètre, son missile de 28 blocs et trois
 * niveaux (maintenance de l'ogive, poste de tir, base avec pompes et carneau).
 */
public final class SiloSite {
    private static final int C = 24;
    /** Pieds de salle des trois niveaux (le sol est un bloc plus bas). */
    private static final int L1 = -9, L2 = -19, L3 = -35;
    private static final Block CONCRETE = Blocks.POLISHED_DEEPSLATE;
    private static final int[][] BEACONS = {{18, 0, 18}, {30, 0, 18}, {18, 0, 30}, {30, 0, 30}};

    private final B b;
    private final boolean soviet;

    private SiloSite(B b, boolean soviet) {
        this.b = b;
        this.soviet = soviet;
    }

    static void build(B b, boolean soviet) {
        new SiloSite(b, soviet).run();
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

    private static int d2(int x, int z) {
        return (x - C) * (x - C) + (z - C) * (z - C);
    }

    private static boolean octagon(int x, int z, int side, int corner) {
        int dx = Math.abs(x - C), dz = Math.abs(z - C);
        return dx <= side && dz <= side && dx + dz <= corner;
    }

    // ------------------------------------------------------------------ missile
    /** Cases occupées par le missile (retirées au lancement). */
    public static List<int[]> missileCells() {
        List<int[]> out = new ArrayList<>();
        for (int y = -35; y <= -8; y++) {
            for (int x = C - 2; x <= C + 2; x++) {
                for (int z = C - 2; z <= C + 2; z++) {
                    if (missile(x - C, y, z - C, false) != null) {
                        out.add(new int[]{x, y, z});
                    }
                }
            }
        }
        return out;
    }

    private static BlockState missile(int dx, int y, int dz, boolean soviet) {
        int d = dx * dx + dz * dz;
        Block body = soviet ? Blocks.GREEN_TERRACOTTA : Blocks.WHITE_CONCRETE;
        Block band = soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE;
        if (y >= -35 && y <= -34) {
            return d <= 2 ? Blocks.COAL_BLOCK.defaultBlockState() : d == 4 ? Blocks.BLACK_CONCRETE.defaultBlockState() : null;
        }
        if (y >= -33 && y <= -13 && d <= 4) {
            if (dx == 0 && dz == -2) {                                              // l'inscription, face au poste de tir
                String text = soviet ? "PBCH CCCP" : "US AIR FORCE";
                int i = (soviet ? -15 : -14) - y;
                if (i >= 0 && i < text.length() && text.charAt(i) != ' ') {
                    return ModBlocks.MISSILE_LETTER.get().defaultBlockState()
                            .setValue(MissileLetterBlock.LETTER, "USAIRFOCEPBH".indexOf(text.charAt(i)))
                            .setValue(MissileLetterBlock.SOVIET, soviet);
                }
            }
            return (y == -28 ? Blocks.BLACK_CONCRETE : y == -13 || y == -27 ? band : body).defaultBlockState();
        }
        if (y >= -12 && y <= -11 && d <= 2) {
            return Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState();
        }
        if (y >= -10 && y <= -9 && d <= 1) {
            return (soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
        }
        return y == -8 && d == 0 ? Blocks.RED_CONCRETE.defaultBlockState() : null;
    }

    // ------------------------------------------------------------------ trappe blindée
    private static List<int[]> hatchCells(boolean soviet, boolean open) {
        List<int[]> out = new ArrayList<>();
        if (soviet && open) {                                                       // dôme dressé sur sa charnière à l'est
            for (int u = -5; u <= 5; u++) {
                for (int dz = -5; dz <= 5; dz++) {
                    if (Math.abs(u) + Math.abs(dz) <= 7) {
                        out.add(new int[]{C + 6, u + 5, C + dz});
                        if (u * u + dz * dz <= 12) {
                            out.add(new int[]{C + 7, u + 5, C + dz});
                        }
                    }
                }
            }
            return out;
        }
        int shift = open ? 11 : 0;                                                  // la dalle américaine coulisse vers l'est
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                if (Math.abs(dx) + Math.abs(dz) <= 7) {
                    out.add(new int[]{C + dx + shift, 0, C + dz});
                    if (soviet && dx * dx + dz * dz <= 12) {
                        out.add(new int[]{C + dx, 1, C + dz});
                        if (dx * dx + dz * dz <= 3) {
                            out.add(new int[]{C + dx, 2, C + dz});
                        }
                    }
                }
            }
        }
        return out;
    }

    private static BlockState hatchState(boolean soviet, int[] c) {
        if (soviet) {
            return (d2(c[0], c[2]) <= 2 && c[1] == 2 ? Blocks.RED_CONCRETE : Blocks.GREEN_TERRACOTTA).defaultBlockState();
        }
        int m = Math.abs(c[2] - C);
        return (m == 5 ? Blocks.YELLOW_CONCRETE : m == 0 ? Blocks.IRON_BLOCK : Blocks.LIGHT_GRAY_CONCRETE).defaultBlockState();
    }

    /** La trappe est-elle en place (fermée) ? */
    public static boolean hatchClosed(ServerLevel level, BlockPos base, boolean soviet) {
        int[] c = {C, 0, C};
        return level.getBlockState(base.offset(c[0], c[1], c[2])).is(hatchState(soviet, c).getBlock());
    }

    /** Ouvre ou referme la trappe, dans le bruit, la vapeur et la sirène. Sans effet si elle est déjà dans cet état. */
    public static void hatch(ServerLevel level, BlockPos base, boolean soviet, boolean open) {
        if (hatchClosed(level, base, soviet) != open) {
            return;
        }
        for (int[] c : hatchCells(soviet, !open)) {
            level.setBlock(base.offset(c[0], c[1], c[2]), Blocks.AIR.defaultBlockState(), 2);
        }
        List<int[]> target = hatchCells(soviet, open);
        for (int[] c : target) {
            // la dalle ouverte garde ses bandes : on colore d'après sa position fermée
            int[] ref = !soviet && open ? new int[]{c[0] - 11, c[1], c[2]} : c;
            level.setBlock(base.offset(c[0], c[1], c[2]), hatchState(soviet, ref), 2);
        }
        BlockPos mouth = base.offset(C, 1, C);
        level.playSound(null, mouth, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 6f, 0.5f);
        level.playSound(null, mouth, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 6f, 0.6f);
        level.sendParticles(ParticleTypes.CLOUD, mouth.getX() + 0.5, mouth.getY(), mouth.getZ() + 0.5, 250, 4, 1, 4, 0.05);
    }

    /** Gyrophares de la couronne : allumés ou éteints (clignotement pendant l'alerte). */
    public static void beacons(ServerLevel level, BlockPos base, boolean lit) {
        for (int[] c : BEACONS) {
            BlockPos p = base.offset(c[0], c[1], c[2]);
            BlockState s = level.getBlockState(p);
            if (s.hasProperty(LampDecoBlock.LIT)) {
                level.setBlock(p, s.setValue(LampDecoBlock.LIT, lit), 2);
            }
        }
    }

    // ------------------------------------------------------------------ construction
    private void run() {
        surface();
        underground();
        for (int[] c : missileCells()) {
            set(c[0], c[1], c[2], missile(c[0] - C, c[1], c[2] - C, soviet));
        }
        for (int[] c : hatchCells(soviet, false)) {
            set(c[0], c[1], c[2], hatchState(soviet, c));
        }
    }

    private void surface() {
        b.ground(2, 2, 45, 45, Blocks.GRAVEL.defaultBlockState(), Blocks.DIRT.defaultBlockState(), 16);
        fence(22, 34, true);
        fence(20, 31, false);
        fill(22, -1, 30, 26, -1, 47, Blocks.GRAY_CONCRETE);
        Deco.gate(b, 22, 46, 26, 46, Direction.NORTH);
        booth();
        BaseCompounds.compactTower(b, 9, 9, 7, soviet);
        BaseCompounds.compactTower(b, 35, 35, 7, soviet);
        Faction f = faction();
        b.bot(10, 8, 10, f, BotRole.SNIPER, 2);
        b.bot(36, 8, 36, f, BotRole.SNIPER, 2);

        // couronne octogonale de 13 x 13 à bandes de danger, rails de la dalle, gyrophares
        for (int x = 18; x <= 30; x++) {
            for (int z = 18; z <= 30; z++) {
                if (octagon(x, z, 6, 9) && d2(x, z) > 20) {
                    set(x, -1, z, Math.floorMod(x + z, 4) < 2 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE);
                }
            }
        }
        for (int[] p : BEACONS) {
            decor(p[0], p[1], p[2], soviet ? "alarm_beacon" : "alarm_light_us", Direction.NORTH);
        }
        if (!soviet) {
            fill(31, -1, 20, 40, -1, 20, Blocks.POLISHED_ANDESITE);
            fill(31, -1, 28, 40, -1, 28, Blocks.POLISHED_ANDESITE);
        }
        // carneaux d'évacuation des gaz, sous grilles
        for (int x : new int[]{20, 27}) {
            for (int z = 7; z <= 17; z++) {
                for (int w = 0; w <= 1; w++) {
                    set(x + w, -2, z, Blocks.AIR);
                    set(x + w, -3, z, Blocks.BLACKSTONE);
                    set(x + w, -1, z, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
                }
            }
        }
        accessBunker();
        // radôme, mât, groupes électrogènes, cuves
        Shapes.cylinder(b, 35, 0, 13, 3, 2, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState(), true);
        Shapes.dome(b, 35, 3, 13, 4, Blocks.WHITE_CONCRETE.defaultBlockState());
        Shapes.mast(b, 37, 0, 24 + 8, 12);
        decor(33, 0, 33, "emergency_generator", Direction.SOUTH);
        decor(31, 0, 34, "site_generator", Direction.SOUTH);
        for (int z : new int[]{34, 39}) {
            Shapes.cylinder(b, 14, 0, z, 2, 3, Blocks.WHITE_CONCRETE.defaultBlockState(), false);
            set(14, 4, z, soviet ? Blocks.RED_CARPET : Blocks.BLUE_CARPET);
        }
        b.pair(20, 0, 38, f, 10);
        b.pair(34, 0, 12, f, 10);
        b.milVehicle(19, 0, 40, soviet ? MilType.KAMAZ : MilType.M939, 180);
    }

    private Faction faction() {
        return soviet ? Faction.SOVIET : Faction.GARRISON;
    }

    /** Ceinture de concertina : clôture de barreaux à l'extérieur, rouleau au sol à l'intérieur. */
    private void fence(int side, int corner, boolean wall) {
        for (int x = C - side; x <= C + side; x++) {
            for (int z = C - side; z <= C + side; z++) {
                if (!onFence(x, z, side, corner)) {
                    continue;
                }
                boolean n = onFence(x, z - 1, side, corner), s = onFence(x, z + 1, side, corner);
                boolean e = onFence(x + 1, z, side, corner), w = onFence(x - 1, z, side, corner);
                BlockState wire = ModBlocks.CONCERTINA_WIRE.get().defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_AXIS, e || w ? Direction.Axis.X : Direction.Axis.Z);
                if (wall) {
                    for (int y = 0; y <= 2; y++) {
                        set(x, y, z, Blocks.IRON_BARS.defaultBlockState()
                                .setValue(BlockStateProperties.NORTH, n).setValue(BlockStateProperties.SOUTH, s)
                                .setValue(BlockStateProperties.EAST, e).setValue(BlockStateProperties.WEST, w));
                    }
                    set(x, 3, z, wire);
                } else {
                    set(x, 0, z, wire);
                }
            }
        }
    }

    /** Case du contour de l'octogone (hors passage du portail, au sud). */
    private static boolean onFence(int x, int z, int side, int corner) {
        if (!octagon(x, z, side, corner) || z > C + 18 && x >= 22 && x <= 26) {
            return false;
        }
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (!octagon(x + dx, z + dz, side, corner)) {
                    return true;
                }
            }
        }
        return false;
    }

    private void booth() {
        b.walls(29, 0, 39, 33, 2, 43, CONCRETE);
        fill(29, 3, 39, 33, 3, 43, soviet ? Blocks.RED_CONCRETE : Blocks.BLUE_CONCRETE);
        fill(29, 1, 40, 29, 1, 42, Blocks.GLASS);
        fill(30, 1, 43, 32, 1, 43, Blocks.GLASS);
        fill(31, 0, 39, 31, 1, 39, Blocks.AIR);
        set(31, 2, 41, Blocks.SEA_LANTERN);
        decor(32, 0, 42, soviet ? "crank_telephone" : "radio_console_us", Direction.WEST);
        b.bot(30, 0, 41, faction(), BotRole.SOLDIER, 2);
    }

    /** Bunker d'accès de 12 x 10 : porte blindée à boutons et cage d'ascenseur. */
    private void accessBunker() {
        fill(4, -1, 19, 15, -1, 28, Blocks.SMOOTH_STONE);
        b.walls(4, 0, 19, 15, 3, 28, CONCRETE);
        fill(4, 4, 19, 15, 4, 28, CONCRETE);
        fill(5, 5, 20, 14, 5, 27, Blocks.MOSS_BLOCK);
        BlockState door = B.facing(Blocks.IRON_DOOR, Direction.WEST);
        for (int z = 23; z <= 24; z++) {
            BlockState d = door.setValue(BlockStateProperties.DOOR_HINGE, z == 23
                    ? net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT
                    : net.minecraft.world.level.block.state.properties.DoorHingeSide.LEFT);
            set(15, 0, z, d);
            set(15, 1, z, d.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        }
        set(16, 1, 22, B.facing(Blocks.STONE_BUTTON, Direction.EAST));
        set(14, 1, 22, B.facing(Blocks.STONE_BUTTON, Direction.WEST));
        for (int z = 22; z <= 25; z += 3) {
            fill(15, 0, z == 22 ? 22 : 25, 15, 3, z == 22 ? 22 : 25, Blocks.YELLOW_CONCRETE);
        }
        for (int x = 7; x <= 13; x += 3) {
            set(x, 3, 21, Blocks.SEA_LANTERN);
            set(x, 3, 26, Blocks.SEA_LANTERN);
        }
        decor(13, 0, 20, soviet ? "locker_su_metal" : "locker_us_metal", Direction.SOUTH);
        decor(12, 0, 20, soviet ? "locker_su_metal" : "locker_us_metal", Direction.SOUTH);
    }

    private void underground() {
        fill(8, -40, 8, 40, -2, 40, CONCRETE);
        level(L1);
        level(L2);
        level(L3);
        // le tube : 9 de diamètre, du carneau jusqu'à la couronne
        for (int x = C - 4; x <= C + 4; x++) {
            for (int z = C - 4; z <= C + 4; z++) {
                int d = d2(x, z);
                if (d > 20) {
                    continue;
                }
                for (int y = -37; y <= -1; y++) {
                    set(x, y, z, Blocks.AIR);
                }
                set(x, -38, z, d <= 4 ? Blocks.BLACKSTONE : Blocks.COBBLED_DEEPSLATE);
                for (int y : new int[]{L1 - 1, L2 - 1, -28}) {                     // passerelles annulaires
                    if (d >= 9) {
                        set(x, y, z, Blocks.IRON_TRAPDOOR.defaultBlockState().setValue(BlockStateProperties.HALF, Half.TOP));
                    }
                }
            }
        }
        for (int[] p : new int[][]{{2, 0}, {-2, 0}, {0, 2}, {0, -2}}) {             // carneau et son déflecteur
            set(C + p[0], -37, C + p[1], Blocks.CAMPFIRE);
        }
        set(C, -37, C, Blocks.IRON_BARS);
        set(C, -36, C, Blocks.IRON_BARS);
        BlockState ladder = Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST);
        for (int y = -37; y <= -1; y++) {
            set(C + 4, y, C, ladder);
        }
        for (int y = -34; y <= -4; y += 5) {
            set(C - 5, y, C + 2, Blocks.SEA_LANTERN);
            set(C + 5, y, C - 2, Blocks.SEA_LANTERN);
            set(C - 2, y, C + 5, Blocks.SEA_LANTERN);
        }
        for (int y : new int[]{L1, L2, L3}) {                                       // accès au tube par l'ouest
            fill(C - 7, y, C, C - 5, y + 1, C, Blocks.AIR);
            fill(C - 7, y - 1, C, C - 5, y - 1, C, Blocks.SMOOTH_STONE);
        }
        lift();
        maintenance();
        control();
        base();
    }

    /** Sol, volume et rampes lumineuses d'un niveau, tout autour du tube. */
    private void level(int y) {
        for (int x = 10; x <= 38; x++) {
            for (int z = 10; z <= 38; z++) {
                if (d2(x, z) <= 36) {
                    continue;
                }
                set(x, y - 1, z, Blocks.SMOOTH_STONE);
                fill(x, y, z, x, y + 3, z, Blocks.AIR);
                if (x % 3 == 1 && z % 3 == 1) {
                    set(x, y + 4, z, Blocks.SEA_LANTERN);
                }
            }
        }
    }

    private void lift() {
        for (int y : new int[]{0, L1, L2, L3}) {
            fill(10, y, 23, 10, y + 2, 25, Blocks.IRON_BLOCK);
            set(11, y + 1, 24, B.facing(ModBlocks.LIFT_BUTTON.get(), Direction.EAST));
            for (int h = 0; h <= 2; h++) {
                set(11, y + h, 23, Blocks.IRON_BARS.defaultBlockState()
                        .setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true));
                set(11, y + h, 25, Blocks.IRON_BARS.defaultBlockState()
                        .setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true));
            }
        }
    }

    /** Niveau -1 : l'ogive en maintenance et les casiers NBC. */
    private void maintenance() {
        fill(13, L1, 30, 15, L1, 32, Blocks.POLISHED_ANDESITE);
        set(14, L1 + 1, 31, soviet ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
        set(14, L1 + 2, 31, Blocks.LIGHTNING_ROD);
        decor(12, L1, 31, "radiation_sign", Direction.WEST);
        for (int z = 14; z <= 20; z++) {
            decor(10, L1, z, soviet ? "locker_su_metal" : "locker_us_metal", Direction.EAST);
        }
        for (int x = 18; x <= 30; x += 3) {
            Deco.armoryRack(b, x, L1, 37, Direction.NORTH);
        }
        b.chest(31, L1, 36, Direction.WEST, "military_base", false);
        for (int z = 18; z <= 30; z += 4) {
            Deco.bed(b, 36, L1, z, Direction.EAST, soviet ? Blocks.RED_BED : Blocks.GREEN_BED);
        }
        b.pair(20, L1, 13, faction(), 8);
    }

    /** Niveau -2 : le poste de tir derrière sa porte blindée, face au missile. */
    private void control() {
        fill(16, L2, 17, 32, L2 + 3, 17, CONCRETE);                                // cloison du poste
        fill(22, L2 + 1, 17, 26, L2 + 2, 19, Blocks.AIR);                          // vue sur le missile
        fill(22, L2 + 1, 19, 26, L2 + 2, 19, Blocks.GLASS);
        BlockState door = B.facing(Blocks.IRON_DOOR, Direction.SOUTH);
        set(18, L2, 17, door);
        set(18, L2 + 1, 17, door.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.UPPER));
        set(19, L2 + 1, 18, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        set(19, L2 + 1, 16, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        for (int x : new int[]{17, 20, 28, 31}) {
            decor(x, L2, 11, soviet ? "launch_console" : "us_launch_console", Direction.SOUTH);
        }
        for (int x = 18; x <= 30; x += 2) {
            set(x, L2 + 2, 9, Blocks.REDSTONE_LAMP.defaultBlockState().setValue(BlockStateProperties.LIT, x % 4 == 0));
        }
        set(C, L2, 12, B.facing(Blocks.LECTERN, Direction.SOUTH));         // OutpostBuildings.SILO_CONSOLE
        for (int x : new int[]{22, 26}) {                                           // les deux clés, à deux mètres l'une de l'autre
            set(x, L2, 12, Blocks.POLISHED_ANDESITE);
            set(x, L2 + 1, 12, Blocks.LEVER.defaultBlockState().setValue(BlockStateProperties.ATTACH_FACE,
                    net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        }
        set(29, L2, 14, Blocks.SMOOTH_STONE);
        decor(29, L2 + 1, 14, "red_hotline_phone", Direction.WEST);
        decor(24, L2 + 2, 10, soviet ? "russian_wall_clock" : "digital_alarm_clock", Direction.SOUTH);
        fill(24, L2 + 2, 9, 24, L2 + 2, 9, CONCRETE);
        b.bot(22, L2, 13, faction(), BotRole.OFFICER, 3);
        b.bot(26, L2, 13, faction(), BotRole.SOLDIER, 3);
        b.pair(34, L2, 24, faction(), 6);
    }

    /** Niveau -3 : amortisseurs du tube, pompes, ergols. */
    private void base() {
        for (int[] p : new int[][]{{17, 17}, {31, 17}, {17, 31}, {31, 31}}) {
            fill(p[0], L3, p[1], p[0], L3, p[1], Blocks.IRON_BLOCK);
            fill(p[0], L3 + 1, p[1], p[0], L3 + 3, p[1], Blocks.CHAIN);
        }
        for (int x = 14; x <= 34; x += 5) {
            decor(x, L3, 10, "steam_pipes", Direction.SOUTH);
            decor(x, L3, 38, "chemical_drums", Direction.NORTH);
        }
        for (int z = 14; z <= 34; z += 5) {
            decor(38, L3, z, "steam_pipes", Direction.WEST);
        }
        decor(14, L3, 33, "emergency_generator", Direction.NORTH);
        b.chest(12, L3, 14, Direction.SOUTH, "military_base", false);
        b.chest(34, L3, 36, Direction.NORTH, "city_vault", false);
        b.pair(24, L3, 34, faction(), 8);
    }
}
