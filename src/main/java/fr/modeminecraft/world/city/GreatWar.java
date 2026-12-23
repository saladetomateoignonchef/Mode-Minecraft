package fr.modeminecraft.world.city;

import fr.modeminecraft.block.security.ConcertinaBlock;
import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.PlacedExplosiveEntity;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Champ de bataille de 14-18 (224 x 224, contour irrégulier d'environ 170 x 220) : trois lignes de tranchées en zigzag de
 * chaque côté d'un no man's land de 50 blocs, boyaux, caillebotis, parapets de sacs de sable, abris profonds, casemates à demi
 * enterrées, cratères qui se chevauchent (souvent en eau), barbelés, chevaux de frise, troncs brisés, épaves de chars.
 * Hauteur 0 = première case d'air sur le terrain aplani.
 */
final class GreatWar {
    static final int SIZE = 224;
    private static final int C = SIZE / 2;
    /** Écart des trois lignes de tranchées à l'axe du no man's land. */
    private static final int[] LINES = {27, 45, 65};

    private final B b;
    private final RandomSource r;
    private final int[][] craters = new int[190][];

    private GreatWar(B b) {
        this.b = b;
        this.r = b.r;
    }

    static void build(B b) {
        new GreatWar(b).run();
    }

    // ------------------------------------------------------------------ outils
    private static int noise(int x, int z, int mod) {
        int h = x * 374761393 + z * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return Math.floorMod(h ^ (h >>> 16), mod);
    }

    /** Distance normalisée à l'ellipse irrégulière du champ de bataille (1 = bord). */
    private static double edge(int x, int z) {
        double dx = (x - C) / 86.0, dz = (z - C) / 108.0;
        double a = Math.atan2(dz, dx);
        return Math.hypot(dx, dz) / (1 + 0.07 * Math.sin(a * 5) + 0.04 * Math.sin(a * 11 + 2));
    }

    /** Onde triangulaire du zigzag : amplitude 3, période 12. */
    private static int zig(int t) {
        int m = Math.floorMod(t, 12);
        return (m < 6 ? m : 12 - m) / 2;
    }

    private void set(int x, int y, int z, BlockState s) {
        b.set(x, y, z, s);
    }

    private void set(int x, int y, int z, Block block) {
        b.set(x, y, z, block.defaultBlockState());
    }

    private boolean here(int x, int z) {
        return b.inside(x, 0, z);
    }

    private static Block soil(int x, int z) {
        int n = noise(x, z, 20), patch = noise(x >> 3, z >> 3, 6);
        if (patch == 0 && n < 14) {
            return Blocks.GRASS_BLOCK;                                             // plaques herbeuses
        }
        return n < 6 ? Blocks.MUD : n < 11 ? Blocks.COARSE_DIRT : n < 14 ? Blocks.PACKED_MUD : n < 17 ? Blocks.ROOTED_DIRT
                : n < 19 ? Blocks.GRAVEL : Blocks.DIRT;
    }

    // ------------------------------------------------------------------ construction
    private void run() {
        for (int i = 0; i < craters.length; i++) {
            boolean middle = i < 90;                                               // le no man's land est labouré
            int x = middle ? C - 24 + r.nextInt(49) : C - 80 + r.nextInt(161);
            int z = C - 100 + r.nextInt(201);
            int radius = 2 + r.nextInt(middle ? 5 : 4);
            craters[i] = new int[]{x, z, radius, Math.max(2, Math.min(5, radius - 1 + r.nextInt(2))), r.nextInt(100) < 35 ? 1 : 0};
        }
        ground();
        for (int side : new int[]{-1, 1}) {
            for (int line = 0; line < LINES.length; line++) {
                trench(side, line);
            }
            for (int z : new int[]{C - 62, C - 20, C + 18, C + 60}) {
                communication(side, z);
            }
        }
        wire();
        for (int side : new int[]{-1, 1}) {
            for (int z : new int[]{C - 40, C + 40}) {
                dugout(side, z);
            }
            bunker(C + side * 77, C - 28 * side, side);
            bunker(C + side * 74, C + 48 * side, side);
            guns(side);
        }
        trunks();
        tank(C - 14, C - 33, 1);
        tank(C + 6, C + 46, -1);
    }

    /** Terrain retourné et cratères en cuvette, leur bourrelet, et l'eau qui stagne au fond d'un tiers d'entre eux. */
    private void ground() {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                double e = edge(x, z);
                if (e > 1.22 || !here(x, z)) {
                    continue;
                }
                if (e > 1) {                                                        // transition : boue éparse
                    if (noise(x, z, 100) < (1.22 - e) * 260) {
                        set(x, -1, z, soil(x, z));
                        set(x, 0, z, Blocks.AIR);
                    }
                    continue;
                }
                int depth = 0, water = -99;
                boolean lip = false;
                for (int[] c : craters) {
                    double d = Math.hypot(x - c[0], z - c[1]) / c[2];
                    if (d < 1) {
                        int here = (int) Math.round(c[3] * (1 - d * d));
                        if (here > depth) {
                            depth = here;
                            water = c[4] == 1 ? -c[3] + 1 : -99;
                        }
                    } else if (d < 1.3) {
                        lip = true;
                    }
                }
                for (int y = 0; y <= 6; y++) {
                    set(x, y, z, Blocks.AIR);
                }
                for (int y = -depth; y < 0; y++) {
                    set(x, y, z, y <= water ? Blocks.WATER : Blocks.AIR);
                }
                set(x, -1 - depth, z, depth >= 3 ? (noise(x, z, 3) == 0 ? Blocks.BLACKSTONE : Blocks.MUD) : soil(x, z));
                for (int y = -2 - depth; y >= -7; y--) {
                    set(x, y, z, Blocks.DIRT);
                }
                if (depth == 0 && lip && noise(x, z, 3) == 0) {
                    set(x, 0, z, B.slab(Blocks.MUD_BRICK_SLAB, false));
                } else if (depth == 0 && noise(x, z, 61) == 0) {
                    set(x, 0, z, ModBlocks.realism("shell_pile").defaultBlockState());
                }
            }
        }
    }

    /** Position (x) d'une ligne à l'abscisse z. */
    private static int line(int side, int index, int z) {
        return C + side * (LINES[index] + zig(z + index * 4));
    }

    private static int length(int index) {
        return index == 0 ? 88 : index == 1 ? 80 : 66;
    }

    /** Tranchée de 2 de large, 3 de profondeur : caillebotis, revêtement, marche de tir, parapet à meurtrières et échelles. */
    private void trench(int side, int index) {
        for (int z = C - length(index); z <= C + length(index); z++) {
            int x0 = line(side, index, z);
            for (int u = -2; u <= 3; u++) {
                int x = x0 + side * u;
                if (!here(x, z)) {
                    continue;
                }
                for (int y = -7; y <= -5; y++) {
                    set(x, y, z, Blocks.DIRT);
                }
                if (u == 0 || u == 1) {                                             // fond
                    for (int y = -3; y <= 2; y++) {
                        set(x, y, z, Blocks.AIR);
                    }
                    set(x, -4, z, noise(x, z, 9) == 0 ? Blocks.MUD : noise(x, z, 2) == 0 ? Blocks.SPRUCE_PLANKS : Blocks.STRIPPED_SPRUCE_WOOD);
                } else {
                    Block face = Math.floorMod(z, 4) == 0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS;
                    for (int y = -4; y <= -2; y++) {
                        set(x, y, z, u == -1 || u == 2 ? face : Blocks.DIRT);
                    }
                    set(x, -1, z, soil(x, z));
                    set(x, 0, z, Blocks.AIR);
                    set(x, 1, z, Blocks.AIR);
                }
            }
            int firing = x0 - side, rear = x0 + side * 2;
            if (here(firing, z)) {                                                  // marche de tir et parapet de sacs
                set(firing, -3, z, Blocks.SPRUCE_PLANKS);
                set(firing, -2, z, Blocks.AIR);
                set(firing, -1, z, Blocks.AIR);
                int sandbag = x0 - side * 2;
                if (here(sandbag, z) && Math.floorMod(z, 5) != 2) {
                    set(sandbag, 0, z, Blocks.MUD_BRICKS);
                    if (noise(sandbag, z, 3) == 0) {
                        set(sandbag, 1, z, B.slab(Blocks.MUD_BRICK_SLAB, false));
                    }
                }
            }
            if (here(rear, z) && noise(rear, z, 4) == 0) {
                set(rear, 0, z, B.slab(Blocks.MUD_BRICK_SLAB, false));
            }
            if (index == 0 && Math.floorMod(z, 11) == 0 && here(x0, z)) {            // échelle d'assaut
                Direction face = side > 0 ? Direction.EAST : Direction.WEST;
                for (int y = -3; y <= -1; y++) {
                    if (here(firing, z)) {
                        set(firing, y, z, Blocks.STRIPPED_SPRUCE_LOG);
                    }
                    set(x0, y, z, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, face));
                }
            }
            if (Math.floorMod(z, 17) == 4 && here(x0 + side, z)) {
                set(x0 + side, -3, z, Blocks.LANTERN);
            }
        }
    }

    /** Boyau de communication en zigzag entre la première et la troisième ligne. */
    private void communication(int side, int z0) {
        for (int u = LINES[0] + 1; u <= LINES[2] + 1; u++) {
            int x = C + side * u, z = z0 + zig(u);
            for (int w = 0; w <= 1; w++) {
                if (!here(x, z + w)) {
                    continue;
                }
                for (int y = -3; y <= 1; y++) {
                    set(x, y, z + w, Blocks.AIR);
                }
                set(x, -4, z + w, noise(x, z + w, 6) == 0 ? Blocks.MUD : Blocks.STRIPPED_SPRUCE_WOOD);
            }
            for (int wz : new int[]{z - 1, z + 2}) {
                if (here(x, wz) && !b.get(x, -2, wz).isAir()) {
                    set(x, -3, wz, Blocks.SPRUCE_PLANKS);
                    set(x, -2, wz, Blocks.SPRUCE_PLANKS);
                }
            }
        }
    }

    /** Abri profond sous la ligne de soutien : escalier, puis une chambre étayée (couchettes, carte, téléphone, caisses). */
    private void dugout(int side, int z0) {
        int start = C + side * (LINES[1] + zig(z0 + 4));
        for (int i = 2; i <= 6; i++) {                                              // cinq marches : de -3 à -8
            int x = start + side * i;
            for (int z = z0; z <= z0 + 1; z++) {
                for (int y = -3 - i + 2; y <= -i + 1; y++) {
                    set(x, y, z, Blocks.AIR);
                }
                set(x, -3 - i, z, B.stairs(Blocks.SPRUCE_STAIRS, side > 0 ? Direction.WEST : Direction.EAST));
                set(x, -4 - i, z, Blocks.SPRUCE_PLANKS);
            }
        }
        int xa = start + side * 7, xb = start + side * 13, x0 = Math.min(xa, xb), x1 = Math.max(xa, xb);
        for (int x = x0 - 1; x <= x1 + 1; x++) {
            for (int z = z0 - 3; z <= z0 + 4; z++) {
                boolean wall = x < x0 || x > x1 || z < z0 - 2 || z > z0 + 3;
                set(x, -9, z, Blocks.SPRUCE_PLANKS);
                for (int y = -8; y <= -6; y++) {
                    set(x, y, z, wall ? (Math.floorMod(x + z, 3) == 0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS) : Blocks.AIR);
                }
                set(x, -5, z, Math.floorMod(x, 3) == 0 ? Blocks.STRIPPED_SPRUCE_LOG : Blocks.SPRUCE_PLANKS);
            }
        }
        int door = xa - side;
        for (int z = z0; z <= z0 + 1; z++) {
            for (int y = -8; y <= -6; y++) {
                set(door, y, z, Blocks.AIR);
            }
        }
        Direction in = side > 0 ? Direction.EAST : Direction.WEST;
        int far = xb, mid = start + side * 10;
        for (int k = 0; k < 3; k++) {
            set(far, -8, z0 - 2 + k * 2, B.facing(ModBlocks.realism("army_cot"), in.getOpposite()));
        }
        set(mid, -8, z0, B.facing(ModBlocks.realism("rebel_map_table"), in));
        set(mid, -8, z0 - 2, B.facing(ModBlocks.realism("crank_telephone"), Direction.SOUTH));
        set(mid, -8, z0 + 3, B.facing(ModBlocks.realism("militia_crates"), Direction.NORTH));
        b.chest(mid + 1, -8, z0 + 3, Direction.NORTH, "military_crate", false);
        set(mid, -6, z0 + 1, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        set(xa + side, -6, z0 - 1, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** Casemate arrondie à demi enterrée : meurtrière vers le no man's land, entrée à l'arrière, mitrailleuse. */
    private void bunker(int cx, int cz, int side) {
        for (int dx = -5; dx <= 5; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                for (int dy = -1; dy <= 4; dy++) {
                    double d = Math.sqrt(dx * dx + dz * dz + (dy + 1) * (dy + 1) * 1.7);
                    if (d > 5.3) {
                        continue;
                    }
                    int n = noise(cx + dx + dy * 7, cz + dz, 8);
                    Block shell = n < 4 ? Blocks.DEEPSLATE_BRICKS : n < 6 ? Blocks.STONE_BRICKS : n < 7 ? Blocks.MOSSY_STONE_BRICKS : Blocks.COBBLED_DEEPSLATE;
                    set(cx + dx, dy - 2, cz + dz, d > 3.6 ? shell : Blocks.AIR);
                }
                if (dx * dx + dz * dz <= 26) {
                    set(cx + dx, -4, cz + dz, Blocks.SPRUCE_PLANKS);
                }
            }
        }
        for (int dz = -2; dz <= 2; dz++) {                                          // meurtrière
            for (int u = 3; u <= 5; u++) {
                set(cx - side * u, -1, cz + dz, Blocks.AIR);
            }
        }
        for (int u = 3; u <= 8; u++) {                                              // entrée et ses marches
            int step = Math.max(0, u - 5);
            for (int y = -3 + step; y <= step; y++) {
                set(cx + side * u, y, cz, Blocks.AIR);
            }
            set(cx + side * u, -4 + step, cz, Blocks.STONE_BRICKS);
        }
        gun(cx - side * 2, -2, cz, side > 0 ? MountedGunEntity.Kind.VICKERS : MountedGunEntity.Kind.MAXIM, side > 0 ? 90 : -90);
        set(cx - side * 2, -3, cz, Blocks.STONE_BRICKS);
        b.chest(cx, -3, cz + 3, Direction.NORTH, "military_crate", false);
        set(cx, -3, cz - 3, B.facing(ModBlocks.realism("ammo_belt_crates"), Direction.SOUTH));
        set(cx + side, 0, cz, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    private void gun(int x, int y, int z, MountedGunEntity.Kind kind, float yaw) {
        if (!here(x, z)) {
            return;
        }
        BlockPos p = b.pos(x, y, z);
        MountedGunEntity gun = new MountedGunEntity(b.level.getLevel(), kind, p.getX() + 0.5, p.getY(), p.getZ() + 0.5, yaw, kind.capacity);
        gun.deployNow();
        b.level.addFreshEntity(gun);
    }

    /** Mitrailleuses au parapet de première ligne et mortiers derrière la troisième. */
    private void guns(int side) {
        for (int z : new int[]{C - 56, C - 6, C + 30}) {
            int x = line(side, 0, z) - side;
            if (here(x, z)) {
                set(x - side, 0, z, Blocks.AIR);
                set(x - side, 1, z, Blocks.AIR);
            }
            gun(x, -2, z, side > 0 ? MountedGunEntity.Kind.VICKERS : MountedGunEntity.Kind.MAXIM, side > 0 ? 90 : -90);
        }
        for (int z : new int[]{C - 30, C + 4, C + 36}) {
            int x = C + side * 75;
            if (!here(x, z)) {
                continue;
            }
            for (int[] c : new int[][]{{2, -1}, {2, 0}, {2, 1}, {-2, -1}, {-2, 0}, {-2, 1}, {-1, 2}, {0, 2}, {1, 2}}) {
                set(x + c[0], 0, z + c[1], Blocks.MUD_BRICKS);
            }
            set(x, -1, z, Blocks.SPRUCE_PLANKS);
            set(x, 0, z, Blocks.AIR);
            b.chest(x + 1, 0, z, Direction.NORTH, "military_crate", false);
            BlockPos p = b.pos(x, 0, z);
            b.level.addFreshEntity(new PlacedExplosiveEntity(b.level.getLevel(), PlacedExplosiveEntity.Kind.MORTAR,
                    Vec3.atBottomCenterOf(p), side > 0 ? 90 : -90, null));
        }
    }

    /** Deux rangées de concertina par camp (avec des brèches) et des chevaux de frise. */
    private void wire() {
        for (int z = C - 90; z <= C + 90; z++) {
            for (int u : new int[]{17, 21}) {
                for (int side : new int[]{-1, 1}) {
                    int x = C + side * (u + zig(z + u) / 2);
                    if (Math.floorMod(z + u * 3 + side * 5, 19) > 3 && here(x, z) && b.get(x, -1, z).isSolid()) {
                        set(x, 0, z, ModBlocks.CONCERTINA_WIRE.get().defaultBlockState().setValue(ConcertinaBlock.AXIS, Direction.Axis.Z));
                    }
                }
            }
        }
        for (int i = 0; i < 34; i++) {
            int x = C - 13 + r.nextInt(27), z = C - 90 + r.nextInt(181);
            if (!here(x, z) || !b.get(x, -1, z).isSolid()) {
                continue;
            }
            set(x, 0, z, Blocks.IRON_BARS);
            set(x, 1, z, Blocks.CHAIN);
            for (int[] c : new int[][]{{1, 1}, {-1, -1}, {1, -1}, {-1, 1}}) {
                set(x + c[0], (c[0] + c[1]) == 0 ? 1 : 0, z + c[1], Blocks.IRON_BARS);
            }
        }
    }

    /** Troncs déchiquetés et calcinés, debout ou couchés. */
    private void trunks() {
        for (int i = 0; i < 95; i++) {
            int x = C - 82 + r.nextInt(165), z = C - 104 + r.nextInt(209), height = 2 + r.nextInt(6);
            boolean fallen = r.nextInt(5) == 0;
            Direction d = Direction.Plane.HORIZONTAL.getRandomDirection(r);
            double u = Math.abs(x - C);
            boolean onTank = Math.abs(x - C + 10) < 8 && Math.abs(z - C + 31) < 7 || Math.abs(x - C - 10) < 8 && Math.abs(z - C - 48) < 7;
            if (onTank || edge(x, z) > 1.1 || u > 24 && u < 70 || !here(x, z) || !b.get(x, -1, z).isSolid()) {
                continue;
            }
            if (fallen) {
                for (int k = 0; k < height; k++) {
                    set(x + d.getStepX() * k, 0, z + d.getStepZ() * k,
                            Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState().setValue(BlockStateProperties.AXIS, d.getAxis()));
                }
                continue;
            }
            for (int y = 0; y < height; y++) {
                set(x, y, z, y > height / 2 ? Blocks.POLISHED_BASALT : Blocks.DARK_OAK_LOG);
            }
            set(x + d.getStepX(), height - 2, z + d.getStepZ(), Blocks.DARK_OAK_FENCE);
            set(x, height, z, Blocks.DARK_OAK_FENCE);
        }
    }

    /** Épave de char rhomboïdal (8 x 5), rouillé et éventré. */
    private void tank(int x0, int z0, int dir) {
        int[][] profile = {{0, 1}, {0, 2}, {0, 3}, {0, 3}, {0, 3}, {0, 3}, {1, 3}, {2, 3}};
        for (int i = 0; i < 8; i++) {
            int x = x0 + (dir > 0 ? i : 7 - i);
            for (int y = profile[i][0]; y <= profile[i][1]; y++) {
                for (int z = z0; z <= z0 + 4; z++) {
                    boolean track = z == z0 || z == z0 + 4;
                    Block plate = track ? Blocks.POLISHED_DEEPSLATE
                            : noise(x + y * 3, z, 3) == 0 ? Blocks.BROWN_TERRACOTTA : noise(x, z + y, 2) == 0 ? Blocks.WAXED_EXPOSED_CUT_COPPER
                            : Blocks.MUD_BRICKS;
                    boolean hollow = !track && y > profile[i][0] && y < profile[i][1] && i > 0 && i < 7;
                    if (noise(x * 5 + y, z * 3, 23) != 0) {
                        set(x, y - 1, z, hollow ? Blocks.AIR : plate);
                    }
                }
            }
        }
        set(x0 + 3, 2, z0 - 1, Blocks.IRON_BARS);
        set(x0 + 3, 1, z0 - 1, Blocks.POLISHED_DEEPSLATE_WALL);
        set(x0 + 3, 1, z0 + 5, Blocks.POLISHED_DEEPSLATE_WALL);
        set(x0 + 4, 3, z0 + 2, Blocks.CAMPFIRE.defaultBlockState().setValue(BlockStateProperties.LIT, false));
        b.chest(x0 + 3, 0, z0 + 2, Direction.NORTH, "military_crate", false);
    }
}
