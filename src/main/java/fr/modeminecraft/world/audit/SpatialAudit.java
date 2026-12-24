package fr.modeminecraft.world.audit;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.military.MilGeometry;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.world.city.CityLayout;
import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Contrôle automatique de cohérence spatiale d'une zone déjà chargée (directive permanente, voir CLAUDE.md) :
 * <ul>
 * <li><b>sortie des avions</b> : un chemin de la largeur de l'envergure 1:1 jusqu'à la piste, et devant la porte d'un
 * hangar un tarmac libre de 2 fois la longueur et 1,5 fois l'envergure ;</li>
 * <li><b>sortie des véhicules</b> : un chemin jusqu'à une rue ou hors de l'enceinte (portails ouvrants admis) ;</li>
 * <li><b>hélicoptères</b> : ciel libre au-dessus du rotor ;</li>
 * <li><b>portes</b> : deux blocs libres de chaque côté ;</li>
 * <li><b>chemin de ronde</b> des bases : une voie de 5 blocs qui fait le tour à l'intérieur de l'enceinte ;</li>
 * <li><b>bouts de piste</b> : cône d'approche dégagé.</li>
 * </ul>
 * Produit un rapport texte et une vue de dessus annotée (rouge : échec, orange : sans marge, vert : conforme).
 * Commande : {@code /mmaudit x0 z0 x1 z1 nom} ; script : {@code tools/audit_spatial.py}.
 */
public final class SpatialAudit {
    private static final int SKY = 30, UP = 40;

    private final ServerLevel level;
    private final int x0, z0, w, d;
    private final int[][] floor;             // hauteur de roulage, Integer.MIN_VALUE : obstacle
    private final int[][] clear;             // blocs libres au-dessus de la hauteur de roulage
    private final Map<Integer, int[][]> margins = new HashMap<>();
    private final Map<Long, String> plots = new HashMap<>();
    private CityPlanner.City city;
    private int ground;
    private final CityPlanner.Env env;
    private final List<String> report = new ArrayList<>();
    private final List<Mark> marks = new ArrayList<>();
    private int ok, warn, fail;

    private record Mark(int x0, int z0, int x1, int z1, int colour) {}

    private record Subject(String name, int x, int z, int y, double half, double length, int height, int kind) {}

    private static final int PLANE = 0, HELI = 1, GROUND = 2;

    private SpatialAudit(ServerLevel level, int x0, int z0, int x1, int z1) {
        this.level = level;
        this.x0 = Math.min(x0, x1);
        this.z0 = Math.min(z0, z1);
        this.w = Math.abs(x1 - x0) + 1;
        this.d = Math.abs(z1 - z0) + 1;
        floor = new int[w][d];
        clear = new int[w][d];
        var src = level.getChunkSource();
        env = new CityPlanner.Env(level.getSeed(), src.getGenerator(), src.randomState(), level, level.registryAccess());
        if (CityPlanner.mapped(env)) {
            int cx = (x0 + x1) / 2, cz = (z0 + z1) / 2;
            for (CityPlanner.City c : CityPlanner.mapCities(env)) {
                if (Math.abs(c.middleX() - cx) <= c.rad() * 16 && Math.abs(c.middleZ() - cz) <= c.rad() * 16) {
                    city = c;
                }
            }
        }
    }

    /** Lance le contrôle et écrit `nom.txt` et `nom.png` dans `dir`. Retourne le résumé. */
    public static String run(ServerLevel level, int x0, int z0, int x1, int z1, Path dir, String name) throws IOException {
        SpatialAudit a = new SpatialAudit(level, x0, z0, x1, z1);
        a.scan();
        a.vehicles();
        a.doors();
        a.patrolRoad();
        a.runwayEnds();
        Files.createDirectories(dir);
        String summary = name + " : " + a.ok + " conformes, " + a.warn + " avertissements, " + a.fail + " échecs";
        a.report.add(0, summary);
        Files.write(dir.resolve(name + ".txt"), a.report, StandardCharsets.UTF_8);
        a.draw(dir.resolve(name + ".png"));
        return summary;
    }

    // ------------------------------------------------------------------ terrain
    private boolean loaded(int x, int z) {
        return level.hasChunk(x >> 4, z >> 4);
    }

    /** Ce qu'un véhicule ou un joueur peut traverser (portails et barrières de sécurité : ils s'ouvrent). */
    private boolean passable(BlockState s, BlockPos p) {
        if (s.isAir() || s.getBlock() instanceof FenceGateBlock) {
            return true;
        }
        String n = s.getBlock().getClass().getSimpleName();
        if (n.equals("SecurityGateBlock") || n.equals("WedgeBarrierBlock") || n.equals("SectionalDoorBlock")) {
            return true;
        }
        if (!s.getFluidState().isEmpty()) {
            return false;
        }
        VoxelShape shape = s.getCollisionShape(level, p);
        return shape.isEmpty() || shape.max(Direction.Axis.Y) <= 0.2;
    }

    private boolean free(int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        return passable(level.getBlockState(p), p);
    }

    private boolean solid(int x, int y, int z) {
        BlockPos p = new BlockPos(x, y, z);
        BlockState s = level.getBlockState(p);
        return !s.getCollisionShape(level, p).isEmpty() && !passable(s, p);
    }

    private int base(int x, int z) {
        return city != null ? city.baseY() : ground;       // hors ville : niveau des véhicules garés
    }

    /** Hors d'une ville (base navale, silo, camp) : niveau du sol le plus courant de la zone. */
    private int groundLevel() {
        List<Integer> heights = new ArrayList<>();
        AABB area = new AABB(x0, level.getMinBuildHeight(), z0, x0 + w, level.getMaxBuildHeight(), z0 + d);
        for (MilVehicleEntity v : level.getEntitiesOfClass(MilVehicleEntity.class, area)) {
            if (v.type().chassis != MilType.Chassis.SHIP && v.type().chassis != MilType.Chassis.SUB) {
                heights.add(v.getBlockY());
            }
        }
        if (!heights.isEmpty()) {
            java.util.Collections.sort(heights);
            return heights.get(heights.size() / 2);
        }
        List<Integer> low = new ArrayList<>();
        for (int i = 0; i < w; i += 6) {
            for (int j = 0; j < d; j += 6) {
                if (loaded(x0 + i, z0 + j)) {
                    int y = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x0 + i, z0 + j);
                    (y > level.getSeaLevel() ? heights : low).add(y);
                }
            }
        }
        if (heights.isEmpty()) {
            heights.addAll(low);                        // terrain entièrement sous le niveau de la mer (monde plat)
        }
        java.util.Collections.sort(heights);
        return heights.isEmpty() ? level.getSeaLevel() + 1 : heights.get(heights.size() / 3);
    }

    private void scan() {
        ground = city != null ? 0 : groundLevel();
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < d; j++) {
                int x = x0 + i, z = z0 + j;
                floor[i][j] = Integer.MIN_VALUE;
                if (!loaded(x, z)) {
                    continue;
                }
                int b = base(x, z);
                int top = city != null ? b : level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
                for (int k = 0; k < 14; k++) {
                    int dy = (k % 7 + 1) / 2 * (k % 2 == 1 ? 1 : -1);        // 0, +1, -1, +2, -2, +3, -3
                    int y = (k < 7 ? b : top) + dy;                             // hors ville : puis le relief naturel
                    if (solid(x, y - 1, z) && free(x, y, z)) {
                        floor[i][j] = y;
                        int n = 0;
                        while (n < UP && free(x, y + n, z)) {
                            n++;
                        }
                        clear[i][j] = n;
                        break;
                    }
                }
            }
        }
    }

    private boolean inGrid(int i, int j) {
        return i >= 0 && j >= 0 && i < w && j < d;
    }

    private boolean drivable(int i, int j, int height) {
        return inGrid(i, j) && floor[i][j] != Integer.MIN_VALUE && clear[i][j] >= height;
    }

    /** Distance (en carré) de chaque case à l'obstacle le plus proche, pour un gabarit de cette hauteur. */
    private int[][] margin(int height) {
        return margins.computeIfAbsent(height, h -> {
            int[][] m = new int[w][d];
            ArrayDeque<int[]> todo = new ArrayDeque<>();
            for (int i = 0; i < w; i++) {
                for (int j = 0; j < d; j++) {
                    m[i][j] = drivable(i, j, h) ? Integer.MAX_VALUE : 0;
                    if (m[i][j] == 0) {
                        todo.add(new int[]{i, j});
                    }
                }
            }
            while (!todo.isEmpty()) {
                int[] c = todo.poll();
                for (int di = -1; di <= 1; di++) {
                    for (int dj = -1; dj <= 1; dj++) {
                        int i = c[0] + di, j = c[1] + dj;
                        if (inGrid(i, j) && m[i][j] > m[c[0]][c[1]] + 1) {
                            m[i][j] = m[c[0]][c[1]] + 1;
                            todo.add(new int[]{i, j});
                        }
                    }
                }
            }
            return m;
        });
    }

    // ------------------------------------------------------------------ plan de la ville
    private String plot(int x, int z) {
        if (city == null) {
            return "";
        }
        return plots.computeIfAbsent(ChunkPos.asLong(x >> 4, z >> 4), k -> {
            int dx = (x >> 4) - city.center().x, dz = (z >> 4) - city.center().z;
            if (Math.abs(dx) > city.rad() || Math.abs(dz) > city.rad()) {
                return "";
            }
            CityLayout.Plot p = new CityLayout(city.variant(), city.rad(), city.seed(), true).plot(dx, dz);
            return p == null ? "" : p.type();
        });
    }

    private boolean runway(int x, int z) {
        String t = plot(x, z);
        if (t.equals("airport_airside")) {                                    // aéroport civil : la bande sud de l'aire
            return ((z >> 4) - city.center().z - 13) * 16 + (z & 15) >= 31;
        }
        return t.startsWith("m_runway") || t.equals("airstrip") || t.equals("m_strip");
    }

    private boolean outsideCity(int x, int z) {
        return city == null || Math.max(Math.abs((x >> 4) - city.center().x), Math.abs((z >> 4) - city.center().z)) > city.rad();
    }

    private boolean exit(int x, int z) {
        String t = plot(x, z);
        return outsideCity(x, z) || t.equals("road") || t.equals("m_road") || t.equals("m_main") || t.equals("avenue") || t.equals("street");
    }

    // ------------------------------------------------------------------ chemins
    private interface Goal {
        boolean at(int x, int z);
    }

    /** Parcours en largeur des cases à plus de `radius` de tout obstacle, depuis les abords du véhicule. */
    private boolean path(Subject s, int radius, Goal goal) {
        int[][] m = margin(s.height);
        boolean[][] seen = new boolean[w][d];
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        int si = s.x - x0, sj = s.z - z0;
        for (int di = -2; di <= 2; di++) {
            for (int dj = -2; dj <= 2; dj++) {
                int i = si + di, j = sj + dj;
                if (inGrid(i, j) && m[i][j] > radius) {
                    seen[i][j] = true;
                    todo.add(new int[]{i, j});
                }
            }
        }
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            if (goal.at(x0 + c[0], z0 + c[1])) {
                return true;
            }
            for (int[] n : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                int i = c[0] + n[0], j = c[1] + n[1];
                if (inGrid(i, j) && !seen[i][j] && m[i][j] > radius && Math.abs(floor[i][j] - floor[c[0]][c[1]]) <= 1) {
                    seen[i][j] = true;
                    todo.add(new int[]{i, j});
                }
            }
        }
        return false;
    }

    private void vehicles() {
        AABB area = new AABB(x0, level.getMinBuildHeight(), z0, x0 + w, level.getMaxBuildHeight(), z0 + d);
        List<Subject> list = new ArrayList<>();
        for (MilVehicleEntity v : level.getEntitiesOfClass(MilVehicleEntity.class, area)) {
            MilType t = v.type();
            if (t.chassis == MilType.Chassis.SHIP || t.chassis == MilType.Chassis.SUB || v.carrierSpot != null) {
                continue;
            }
            float[] dims = MilVehicleEntity.dims(t);
            MilGeometry.Geo geo = t.geo();
            double half = Math.max(dims[1] / 2, geo != null ? geo.halfSpan() : 0);
            int kind = t.chassis == MilType.Chassis.PLANE ? PLANE : t.chassis == MilType.Chassis.HELI ? HELI : GROUND;
            list.add(new Subject(t.id, v.getBlockX(), v.getBlockZ(), v.getBlockY(), half, dims[0], (int) Math.ceil(dims[2]), kind));
        }
        for (VehicleEntity v : level.getEntitiesOfClass(VehicleEntity.class, area)) {
            VehicleEntity.Type t = v.type();
            list.add(new Subject(t.id, v.getBlockX(), v.getBlockZ(), v.getBlockY(), t.width / 2, t.width * 2.4, (int) Math.ceil(t.height), GROUND));
        }
        list.sort(java.util.Comparator.comparingInt((Subject s) -> s.x).thenComparingInt(s -> s.z));
        for (Subject s : list) {
            if (!inGrid(s.x - x0, s.z - z0)) {
                continue;
            }
            switch (s.kind) {
                case PLANE -> plane(s);
                case HELI -> helicopter(s);
                default -> ground(s);
            }
        }
    }

    private void verdict(Subject s, int level, String text) {
        int colour = level == 0 ? 0x22CC22 : level == 1 ? 0xFF9900 : 0xFF0000;
        int r = Math.max(1, (int) Math.round(s.half));
        marks.add(new Mark(s.x - r, s.z - r, s.x + r, s.z + r, colour));
        if (level == 0) {
            ok++;
        } else {
            if (level == 1) {
                warn++;
            } else {
                fail++;
            }
            report.add((level == 1 ? "AVERTISSEMENT " : "ÉCHEC ") + s.name + " en " + s.x + " " + s.y + " " + s.z + " [" + plot(s.x, s.z) + "] : " + text);
        }
    }

    private void helicopter(Subject s) {
        int r = (int) Math.floor(s.half);
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) {
                    continue;
                }
                for (int y = s.y + 1; y < s.y + SKY; y++) {                   // depuis l'appareil (hélisurface surélevée)
                    if (!free(s.x + dx, y, s.z + dz)) {
                        verdict(s, 2, "pas de ciel libre sur le rotor (obstacle à " + dx + ", +" + (y - s.y) + ", " + dz + ")");
                        return;
                    }
                }
            }
        }
        verdict(s, 0, "");
    }

    private void plane(Subject s) {
        int tight = Math.max(0, (int) Math.floor(s.half - 0.5));
        int wide = (int) Math.floor(1.35 * s.half);
        boolean roofed = inGrid(s.x - x0, s.z - z0) && floor[s.x - x0][s.z - z0] != Integer.MIN_VALUE && clear[s.x - x0][s.z - z0] < SKY;
        Subject from = s;
        if (roofed) {
            Apron a = apron(s);
            if (a.problem != null) {
                verdict(s, 2, a.problem);
                return;
            }
            // sorti tout droit par la porte : le rangement derrière les ailes ne gêne plus
            from = new Subject(s.name, a.x, a.z, s.y, s.half, s.length, s.height, s.kind);
        }
        if (!path(from, tight, this::runway)) {
            verdict(s, 2, "aucun chemin de " + (2 * tight + 1) + " blocs de large jusqu'à la piste");
        } else if (!path(from, wide, this::runway)) {
            verdict(s, 1, "rejoint la piste mais sans la marge d'ailes (" + (2 * wide + 1) + " blocs)");
        } else {
            verdict(s, 0, "");
        }
    }

    /** Sortie d'un hangar : défaut constaté, ou point du tarmac où l'appareil arrive en roulant tout droit. */
    private record Apron(String problem, int x, int z) {}

    /** Avion sous un toit : une porte doit donner tout droit sur un tarmac de 2 longueurs sur 1,5 envergure. */
    private Apron apron(Subject s) {
        int lane = Math.max(0, (int) Math.floor(s.half - 0.5));
        int wide = (int) Math.round(1.5 * s.half);
        int depth = (int) Math.ceil(2 * s.length);
        String best = "aucune porte en ligne droite";
        int reached = -1;
        for (Direction dir : Direction.Plane.HORIZONTAL) {
            int ax = dir.getStepX(), az = dir.getStepZ(), px = -az, pz = ax;
            int door = -1;
            for (int t = 1; t < 80; t++) {                       // du véhicule au premier endroit à ciel ouvert
                if (!row(s, ax * t, az * t, px, pz, lane, s.height)) {
                    break;
                }
                int i = s.x - x0 + ax * t, j = s.z - z0 + az * t;
                if (clear[i][j] >= SKY) {
                    door = t;
                    break;
                }
            }
            if (door < 0) {
                continue;
            }
            int t = 0;                                                     // les 3 premiers blocs : embrasure et vantaux
            while (t < depth && row(s, ax * (door + t), az * (door + t), px, pz, t < 3 ? lane : wide, s.height)) {
                t++;
            }
            if (t >= depth) {
                int ex = s.x + ax * door, ez = s.z + az * door, fx = s.x + ax * (door + depth), fz = s.z + az * (door + depth);
                marks.add(new Mark(Math.min(ex + px * wide, fx - px * wide), Math.min(ez + pz * wide, fz - pz * wide),
                        Math.max(ex + px * wide, fx - px * wide), Math.max(ez + pz * wide, fz - pz * wide), 0x00CCFF));
                int out = door + Math.min(depth - 1, wide + 4);
                return new Apron(null, s.x + ax * out, s.z + az * out);
            }
            if (t > reached) {
                reached = t;
                best = "tarmac devant la porte (" + dir.getName() + ") libre sur " + t + " blocs sur " + depth + " exigés, largeur "
                        + (2 * wide + 1) + blocker(s, ax * (door + t), az * (door + t), px, pz, t < 3 ? lane : wide);
            }
        }
        return new Apron(best, 0, 0);
    }

    private String blocker(Subject s, int ox, int oz, int px, int pz, int half) {
        for (int k = -half; k <= half; k++) {
            int i = s.x - x0 + ox + px * k, j = s.z - z0 + oz + pz * k;
            if (!drivable(i, j, s.height)) {
                return " ; gêne en " + (x0 + i) + " " + (z0 + j) + " : " + column(x0 + i, s.y, z0 + j);
            }
        }
        return "";
    }

    /** Blocs d'une colonne, du sol à 3 blocs au-dessus (pour situer un obstacle dans le rapport). */
    private String column(int x, int y, int z) {
        StringBuilder out = new StringBuilder();
        for (int dy = -1; dy <= 3; dy++) {
            out.append(dy < 0 ? "" : "/").append(net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .getKey(level.getBlockState(new BlockPos(x, y + dy, z)).getBlock()).getPath());
        }
        return out.toString();
    }

    private boolean row(Subject s, int ox, int oz, int px, int pz, int half, int height) {
        for (int k = -half; k <= half; k++) {
            if (!drivable(s.x - x0 + ox + px * k, s.z - z0 + oz + pz * k, height)) {
                return false;
            }
        }
        return true;
    }

    private void ground(Subject s) {
        int r = Math.max(1, (int) Math.floor(s.half));
        int h = Math.max(2, s.height);
        if (path(s, r, this::exit) || city != null && path(s, r, this::runway)) {
            verdict(s, 0, "");
        } else if (path(s, Math.max(0, r - 1), this::exit)) {
            verdict(s, 1, "ne sort que par un passage sans marge (largeur " + (2 * r + 1) + ", hauteur " + h + ")");
        } else {
            verdict(s, 2, "aucune sortie vers une rue ou hors de l'enceinte");
        }
    }

    // ------------------------------------------------------------------ portes
    private void doors() {
        int checked = 0;
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 2; i < w - 2; i++) {
            for (int j = 2; j < d - 2; j++) {
                int x = x0 + i, z = z0 + j;
                if (!loaded(x, z)) {
                    continue;
                }
                int b = base(x, z);
                for (int y = b - 2; y <= b + 30; y++) {
                    BlockState s = level.getBlockState(p.set(x, y, z));
                    if (!(s.getBlock() instanceof DoorBlock) || s.getValue(DoorBlock.HALF) != DoubleBlockHalf.LOWER) {
                        continue;
                    }
                    checked++;
                    Direction f = s.getValue(BlockStateProperties.HORIZONTAL_FACING);
                    for (Direction side : new Direction[]{f, f.getOpposite()}) {
                        if (!walkable(x + side.getStepX(), y, z + side.getStepZ())) {
                            fail++;
                            report.add("ÉCHEC porte en " + x + " " + y + " " + z + " [" + plot(x, z) + "] : bouchée côté " + side.getName() + " (" + column(x + side.getStepX(), y, z + side.getStepZ()) + ")");
                            marks.add(new Mark(x, z, x, z, 0xFF00FF));
                        } else if (level.canSeeSky(new BlockPos(x + side.getStepX(), y + 1, z + side.getStepZ()))     // côté extérieur
                                && !walkable(x + 2 * side.getStepX(), y, z + 2 * side.getStepZ())) {
                            warn++;
                            report.add("AVERTISSEMENT porte en " + x + " " + y + " " + z + " [" + plot(x, z) + "] : moins de 2 blocs libres côté "
                                    + side.getName());
                            marks.add(new Mark(x, z, x, z, 0xFF88FF));
                        }
                    }
                }
            }
        }
        report.add("portes contrôlées : " + checked);
    }

    /** Un joueur tient debout à cet endroit (une marche d'un bloc vers le haut ou le bas est admise). */
    private boolean walkable(int x, int y, int z) {
        for (int dy : new int[]{0, -1, 1}) {
            int yy = y + dy;
            BlockPos feet = new BlockPos(x, yy, z), head = feet.above();
            BlockState a = level.getBlockState(feet), b = level.getBlockState(head);
            boolean open = (passable(a, feet) || a.getBlock() instanceof DoorBlock || a.getBlock() instanceof TrapDoorBlock)
                    && (passable(b, head) || b.getBlock() instanceof DoorBlock || b.getBlock() instanceof TrapDoorBlock);
            if (open && !passable(level.getBlockState(feet.below()), feet.below())) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ chemin de ronde
    private void patrolRoad() {
        if (city == null || !(city.variant().equals("base"))) {
            return;
        }
        int rad = city.rad(), cx = city.middleX(), cz = city.middleZ();
        int[][] m = new int[w][d];                                  // 1 : un gabarit de 4 x 4 blocs tient ici
        for (int i = 1; i < w - 2; i++) {
            for (int j = 1; j < d - 2; j++) {
                boolean room = true;
                for (int a = -1; a <= 2 && room; a++) {
                    for (int b = -1; b <= 2 && room; b++) {
                        room = drivable(i + a, j + b, 3);
                    }
                }
                m[i][j] = room ? 1 : 0;
            }
        }
        boolean[][] seen = new boolean[w][d];
        ArrayDeque<int[]> todo = new ArrayDeque<>();
        java.util.function.BiPredicate<Integer, Integer> ring = (x, z) -> {
            int c = Math.max(Math.abs((x >> 4) - city.center().x), Math.abs((z >> 4) - city.center().z));
            return c >= rad - 1 && c <= rad;
        };
        int[][] sides = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};
        String[] names = {"nord", "est", "sud", "ouest"};
        boolean[] reached = new boolean[4];
        start:
        for (int dist = (rad - 1) * 16; dist <= rad * 16 + 8; dist++) {
            for (int k = -40; k <= 40; k++) {
                int i = cx + k - x0, j = cz - dist - z0;
                if (inGrid(i, j) && m[i][j] > 0 && ring.test(cx + k, cz - dist)) {
                    seen[i][j] = true;
                    todo.add(new int[]{i, j});
                    break start;
                }
            }
        }
        while (!todo.isEmpty()) {
            int[] c = todo.poll();
            int dx = x0 + c[0] - cx, dz = z0 + c[1] - cz;
            for (int k = 0; k < 4; k++) {
                if (dx * sides[k][0] + dz * sides[k][1] >= (rad - 1) * 16 && Math.abs(dx * sides[k][1]) + Math.abs(dz * sides[k][0]) < 24) {
                    reached[k] = true;
                }
            }
            for (int[] n : sides) {
                int i = c[0] + n[0], j = c[1] + n[1];
                if (inGrid(i, j) && !seen[i][j] && m[i][j] > 0 && ring.test(x0 + i, z0 + j) && Math.abs(floor[i][j] - floor[c[0]][c[1]]) <= 1) {
                    seen[i][j] = true;
                    todo.add(new int[]{i, j});
                }
            }
        }
        for (int k = 0; k < 4; k++) {
            if (reached[k]) {
                ok++;
            } else {
                fail++;
                report.add("ÉCHEC chemin de ronde : le côté " + names[k] + " n'est pas relié par une voie de 4 blocs");
            }
        }
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < d; j++) {
                if (seen[i][j] && (i + j) % 3 == 0) {
                    marks.add(new Mark(x0 + i, z0 + j, x0 + i, z0 + j, 0x3366FF));
                }
            }
        }
    }

    // ------------------------------------------------------------------ bouts de piste
    private void runwayEnds() {
        if (city == null) {
            return;
        }
        int ax = Integer.MAX_VALUE, az = Integer.MAX_VALUE, bx = Integer.MIN_VALUE, bz = Integer.MIN_VALUE;
        for (int i = 0; i < w; i += 8) {
            for (int j = 0; j < d; j += 8) {
                int x = x0 + i, z = z0 + j;
                if (runway(x, z)) {
                    ax = Math.min(ax, (x >> 4) << 4);
                    az = Math.min(az, (z >> 4) << 4);
                    bx = Math.max(bx, ((x >> 4) << 4) + 15);
                    bz = Math.max(bz, ((z >> 4) << 4) + 15);
                }
            }
        }
        if (ax > bx) {
            return;
        }
        boolean alongX = bx - ax >= bz - az;
        int mid = alongX ? (az + bz) / 2 : (ax + bx) / 2;
        for (int end : new int[]{-1, 1}) {
            int from = alongX ? (end < 0 ? ax : bx) : (end < 0 ? az : bz);
            int blocked = 0, first = -1;
            String what = "";
            for (int t = 1; t <= 96; t++) {
                // largeur du cône : celle de la piste (la petite piste privée n'a que 10 blocs de bitume)
                int half = plot(alongX ? from : mid, alongX ? mid : from).equals("m_strip") ? 6 : 9;
                for (int k = -half; k <= half; k += 3) {
                    int x = alongX ? from + end * t : mid + k, z = alongX ? mid + k : from + end * t;
                    if (!loaded(x, z)) {
                        continue;
                    }
                    int limit = city.baseY() + 1 + t / 8;
                    int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                    if (top > limit) {
                        if (blocked == 0) {
                            what = level.getBlockState(new BlockPos(x, top - 1, z)).getBlock().getName().getString() + " à +"
                                    + (top - city.baseY()) + " (maximum +" + (limit - city.baseY()) + ") en " + x + " " + z;
                        }
                        blocked++;
                        first = first < 0 ? t : first;
                        marks.add(new Mark(x, z, x, z, 0xFF2222));
                    }
                }
            }
            String where = alongX ? (end < 0 ? "ouest" : "est") : (end < 0 ? "nord" : "sud");
            if (blocked > 0) {
                fail++;
                report.add("ÉCHEC piste : obstacle dans le cône d'approche " + where + " à " + first + " blocs du seuil : " + blocked + " colonnes, dont " + what);
            } else {
                ok++;
            }
        }
    }

    // ------------------------------------------------------------------ vue de dessus
    private void draw(Path file) throws IOException {
        int s = 3;
        BufferedImage img = new BufferedImage(w * s, d * s, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        for (int i = 0; i < w; i++) {
            for (int j = 0; j < d; j++) {
                int x = x0 + i, z = z0 + j, rgb = 0;
                if (loaded(x, z)) {
                    int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1;
                    rgb = level.getBlockState(p.set(x, y, z)).getMapColor(level, p).col;
                    double shade = Math.max(0.55, Math.min(1.45, 1 + (y - (city != null ? city.baseY() - 1 : 63)) / 28.0));
                    int r = Math.min(255, (int) (((rgb >> 16) & 255) * shade)), gg = Math.min(255, (int) (((rgb >> 8) & 255) * shade));
                    rgb = r << 16 | gg << 8 | Math.min(255, (int) ((rgb & 255) * shade));
                }
                g.setColor(new Color(rgb));
                g.fillRect(i * s, j * s, s, s);
            }
        }
        g.setStroke(new BasicStroke(2));
        for (Mark m : marks) {
            g.setColor(new Color(m.colour));
            if (m.x0 == m.x1 && m.z0 == m.z1) {
                g.fillRect((m.x0 - x0) * s, (m.z0 - z0) * s, s, s);
            } else {
                g.drawRect((m.x0 - x0) * s, (m.z0 - z0) * s, (m.x1 - m.x0 + 1) * s, (m.z1 - m.z0 + 1) * s);
            }
        }
        g.dispose();
        ImageIO.write(img, "png", file.toFile());
    }
}
