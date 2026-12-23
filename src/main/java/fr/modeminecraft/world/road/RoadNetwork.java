package fr.modeminecraft.world.road;

import fr.modeminecraft.world.city.CityPlacement;
import fr.modeminecraft.world.city.CityPlanner;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Réseau routier entre les villes d'un même biome : chaque ville est reliée aux villes de même famille des 8 régions
 * voisines (et, si elle n'en a aucune, à la plus proche à 2 régions). Le tracé part du milieu du bord de la ville qui
 * fait face à l'autre (dans l'axe de l'avenue centrale), s'en écarte tout droit sur 48 blocs, puis ondule doucement.
 * Le profil en long suit le sol (moyenne glissante sur 80 blocs, au-dessus de l'eau pour les ponts) et rejoint
 * exactement le niveau des rues à chaque bout. Tout est déterministe : chaque chunk retrouve le même tracé.
 */
public final class RoadNetwork {
    /** Un tracé : points tous les 0,5 bloc (x, z), altitude du revêtement (bloc), famille de biome. */
    public record Path(String kind, double[] xs, double[] zs, double[] ys, int minX, int minZ, int maxX, int maxZ, String camp) {
        public int size() { return xs.length; }
    }

    public static final double STEP = 0.5;
    private static final Map<ChunkGenerator, Map<Long, Path>> PATHS = new WeakHashMap<>();

    /** Tracés qui peuvent passer dans ce chunk. */
    public static List<Path> pathsNear(CityPlanner.Env e, ChunkPos chunk) {
        CityPlacement p = CityPlanner.placement(e.reg());
        List<Path> out = new ArrayList<>();
        if (p == null) {
            return out;
        }
        if (CityPlanner.mapped(e)) {
            int mx0 = chunk.getMinBlockX() - 8, mz0 = chunk.getMinBlockZ() - 8, mx1 = chunk.getMaxBlockX() + 8, mz1 = chunk.getMaxBlockZ() + 8;
            for (Path path : mapPaths(e)) {
                if (path.maxX() >= mx0 && path.minX() <= mx1 && path.maxZ() >= mz0 && path.minZ() <= mz1) {
                    out.add(path);
                }
            }
            return out;
        }
        int rx = Math.floorDiv(chunk.x, p.spacing()), rz = Math.floorDiv(chunk.z, p.spacing());
        Map<Long, long[]> edges = new HashMap<>();
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                CityPlanner.City c = CityPlanner.city(e, rx + i, rz + j);
                if (c == null) {
                    continue;
                }
                for (CityPlanner.City o : neighbours(e, c)) {
                    long a = ChunkPos.asLong(c.rx(), c.rz()), b = ChunkPos.asLong(o.rx(), o.rz());
                    long key = Math.min(a, b) * 31 + Math.max(a, b);
                    edges.putIfAbsent(key, new long[]{Math.min(a, b), Math.max(a, b)});
                }
            }
        }
        int x0 = chunk.getMinBlockX() - 8, z0 = chunk.getMinBlockZ() - 8, x1 = chunk.getMaxBlockX() + 8, z1 = chunk.getMaxBlockZ() + 8;
        // rampes et ponts d'accès aux sorties sans route (villes perchées ou en contrebas)
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                CityPlanner.City c = CityPlanner.city(e, rx + i, rz + j);
                if (c == null || !c.contains((x0 + x1) / 2, (z0 + z1) / 2, APPROACH + 24)) {
                    continue;
                }
                for (Path path : approaches(e, c)) {
                    if (path.maxX() >= x0 && path.minX() <= x1 && path.maxZ() >= z0 && path.minZ() <= z1) {
                        out.add(path);
                    }
                }
            }
        }
        Map<Long, Path> cache;
        synchronized (PATHS) {
            cache = PATHS.computeIfAbsent(e.gen(), g -> new ConcurrentHashMap<>());
        }
        for (var entry : edges.entrySet()) {
            Path path = cache.get(entry.getKey() ^ e.seed());
            if (path == null) {
                long[] ends = entry.getValue();
                CityPlanner.City a = CityPlanner.city(e, ChunkPos.getX(ends[0]), ChunkPos.getZ(ends[0]));
                CityPlanner.City b = CityPlanner.city(e, ChunkPos.getX(ends[1]), ChunkPos.getZ(ends[1]));
                if (a == null || b == null) {
                    continue;
                }
                // tracé encore inconnu : on ne le calcule que si ce chunk est dans sa zone (évite des centaines de calculs inutiles)
                int m = 100;
                if (Math.max(a.middleX(), b.middleX()) + m < x0 || Math.min(a.middleX(), b.middleX()) - m > x1
                        || Math.max(a.middleZ(), b.middleZ()) + m < z0 || Math.min(a.middleZ(), b.middleZ()) - m > z1) {
                    continue;
                }
                path = build(e, a, b);
                if (cache.size() > 2048) {
                    cache.clear();
                }
                cache.put(entry.getKey() ^ e.seed(), path);
            }
            if (path.maxX() >= x0 && path.minX() <= x1 && path.maxZ() >= z0 && path.minZ() <= z1) {
                out.add(path);
            }
        }
        return out;
    }

    private static final Map<ChunkGenerator, Map<Long, List<Path>>> MAPPED = new WeakHashMap<>();

    /** Les routes dessinées sur la carte : mêmes profils que les routes ordinaires, tracé imposé. */
    private static List<Path> mapPaths(CityPlanner.Env e) {
        synchronized (MAPPED) {
            return MAPPED.computeIfAbsent(e.gen(), g -> new ConcurrentHashMap<>()).computeIfAbsent(e.seed(), seed -> {
                List<Path> out = new ArrayList<>();
                for (MapPlan.Road road : MapPlan.get().roads) {
                    List<double[]> fine = new ArrayList<>();
                    for (int i = 0; i < road.xs().length; i++) {
                        fine.add(new double[]{road.xs()[i] + 0.5, road.zs()[i] + 0.5});
                    }
                    double[][] line = resample(fine);
                    double[] ys = profile(e, line[0], line[1]);
                    limitSlope(ys, 0.4 * STEP);
                    // aux abords d'une ville, la chaussée rejoint le niveau des rues
                    for (CityPlanner.City c : CityPlanner.mapCities(e)) {
                        for (int k = 0; k < ys.length; k++) {
                            double dx = Math.max(0, Math.max(c.minX() - line[0][k], line[0][k] - c.maxX()));
                            double dz = Math.max(0, Math.max(c.minZ() - line[1][k], line[1][k] - c.maxZ()));
                            double f = Math.min(1, Math.hypot(dx, dz) / 64.0);
                            f = f * f * (3 - 2 * f);
                            ys[k] = (c.baseY() - 1) * (1 - f) + ys[k] * f;
                        }
                    }
                    out.add(path(road.kind(), line[0], line[1], ys, null));
                }
                return List.copyOf(out);
            });
        }
    }

    /** Pente maximale entre deux points voisins (rampes dans les montagnes). */
    private static void limitSlope(double[] ys, double step) {
        for (int k = 1; k < ys.length; k++) {
            ys[k] = Math.max(ys[k - 1] - step, Math.min(ys[k - 1] + step, ys[k]));
        }
        for (int k = ys.length - 2; k >= 0; k--) {
            ys[k] = Math.max(ys[k + 1] - step, Math.min(ys[k + 1] + step, ys[k]));
        }
    }

    /** Longueur maximale d'une rampe d'accès. */
    static final int APPROACH = 96;
    private static final Map<ChunkGenerator, Map<Long, List<Path>>> APPROACHES = new WeakHashMap<>();

    /**
     * Ponts et rampes d'accès : à chaque sortie de l'avenue centrale qui n'est pas déjà prise par une route, si la ville
     * est perchée (colline, plateau, falaise) ou en contrebas, une chaussée descend (ou monte) en pente douce jusqu'au
     * terrain naturel : remblai là où le sol est proche, pont ou viaduc sur piles au-dessus du vide. Praticable en
     * véhicule (pente d'au plus 40 %). Le style dépend du biome (voir {@link RoadFeature}).
     */
    public static List<Path> approaches(CityPlanner.Env e, CityPlanner.City c) {
        Map<Long, List<Path>> cache;
        synchronized (APPROACHES) {
            cache = APPROACHES.computeIfAbsent(e.gen(), g -> new ConcurrentHashMap<>());
        }
        long key = ChunkPos.asLong(c.rx(), c.rz()) ^ e.seed() * 17;
        List<Path> got = cache.get(key);
        if (got != null) {
            return got;
        }
        // sorties déjà desservies par une route
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                CityPlanner.City o = CityPlanner.city(e, c.rx() + i, c.rz() + j);
                if (o == null || o == c || !o.kind().equals(c.kind()) || (i == 0 && j == 0)) {
                    continue;
                }
                if (neighbours(e, c).contains(o) || neighbours(e, o).contains(c)) {
                    double dx = o.middleX() - c.middleX(), dz = o.middleZ() - c.middleZ();
                    used.add(Math.abs(dx) >= Math.abs(dz) ? (dx > 0 ? 0 : 1) : (dz > 0 ? 2 : 3));
                }
            }
        }
        List<Path> out = new ArrayList<>();
        int base = c.baseY() - 1, sea = e.gen().getSeaLevel();
        for (int side = 0; side < 4; side++) {
            if (used.contains(side) || c.variant().equals("stilts")) {
                continue;
            }
            int sx = side == 0 ? 1 : side == 1 ? -1 : 0, sz = side == 2 ? 1 : side == 3 ? -1 : 0;
            double ax = sx > 0 ? c.maxX() + 1 : sx < 0 ? c.minX() - 1 : c.middleX() + 0.5;
            double az = sz > 0 ? c.maxZ() + 1 : sz < 0 ? c.minZ() - 1 : c.middleZ() + 0.5;
            int[] g = new int[APPROACH / 8 + 1];
            for (int k = 1; k < g.length; k++) {
                int x = (int) Math.floor(ax + sx * k * 8), z = (int) Math.floor(az + sz * k * 8);
                int floor = e.gen().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, e.height(), e.rs()) - 1;
                int surf = e.gen().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, e.height(), e.rs()) - 1;
                g[k] = surf > floor ? Math.max(floor, sea + 1) : floor;
            }
            if (Math.abs(g[1] - base) <= 3 && Math.abs(g[2] - base) <= 4) {
                continue;                                  // terrain de plain-pied : le lissage des abords suffit
            }
            int len = APPROACH;
            for (int k = 2; k < g.length; k++) {
                if (Math.abs(g[k] - base) <= k * 8 * 0.4) {
                    len = k * 8;
                    break;
                }
            }
            int end = g[len / 8];
            int n = (int) ((len + 10) / STEP) + 1;
            double[] xs = new double[n], zs = new double[n], ys = new double[n];
            for (int k = 0; k < n; k++) {
                double d = k * STEP;
                xs[k] = ax + sx * d;
                zs[k] = az + sz * d;
                double f = Math.min(1, d / len);
                f = f * f * (3 - 2 * f);
                ys[k] = base + (end - base) * f;
            }
            double ex = ax + sx * (len + 10), ez = az + sz * (len + 10);
            out.add(new Path(c.kind(), xs, zs, ys, (int) Math.floor(Math.min(ax, ex)) - 6, (int) Math.floor(Math.min(az, ez)) - 6,
                    (int) Math.ceil(Math.max(ax, ex)) + 6, (int) Math.ceil(Math.max(az, ez)) + 6, null));
        }
        if (cache.size() > 2048) {
            cache.clear();
        }
        cache.put(key, out);
        return out;
    }

    /** Villes de même famille reliées à celle-ci. */
    public static List<CityPlanner.City> neighbours(CityPlanner.Env e, CityPlanner.City c) {
        List<CityPlanner.City> out = new ArrayList<>();
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0) continue;
                CityPlanner.City o = CityPlanner.city(e, c.rx() + i, c.rz() + j);
                if (o != null && o.kind().equals(c.kind())) {
                    out.add(o);
                }
            }
        }
        if (out.isEmpty()) {
            CityPlanner.City best = null;
            double bestD = Double.MAX_VALUE;
            for (int i = -2; i <= 2; i++) {
                for (int j = -2; j <= 2; j++) {
                    if (Math.max(Math.abs(i), Math.abs(j)) < 2) continue;
                    CityPlanner.City o = CityPlanner.city(e, c.rx() + i, c.rz() + j);
                    if (o != null && o.kind().equals(c.kind())) {
                        double d = Math.hypot(o.middleX() - c.middleX(), o.middleZ() - c.middleZ());
                        if (d < bestD) {
                            bestD = d;
                            best = o;
                        }
                    }
                }
            }
            if (best != null) {
                out.add(best);
            }
        }
        // l'autre ville peut, elle, ne pas avoir besoin de nous : on garde aussi les liens qu'elle crée vers nous
        return out;
    }

    private static double hash(long seed, long a, long b) {
        long h = seed ^ a * 0x9E3779B97F4A7C15L ^ b * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 33;
        h *= 0xff51afd7ed558ccdL;
        h ^= h >>> 33;
        return (h >>> 11) / (double) (1L << 53);
    }

    public static Path build(CityPlanner.Env e, CityPlanner.City a, CityPlanner.City b) {
        double dx = b.middleX() - a.middleX(), dz = b.middleZ() - a.middleZ();
        boolean alongX = Math.abs(dx) >= Math.abs(dz);
        double sx = Math.signum(alongX ? dx : 0), sz = Math.signum(alongX ? 0 : dz);
        // sorties dans l'axe de l'avenue centrale de chaque ville
        double ax = alongX ? (dx > 0 ? a.maxX() + 1 : a.minX() - 1) : a.middleX() + 0.5;
        double az = alongX ? a.middleZ() + 0.5 : (dz > 0 ? a.maxZ() + 1 : a.minZ() - 1);
        double bx = alongX ? (dx > 0 ? b.minX() - 1 : b.maxX() + 1) : b.middleX() + 0.5;
        double bz = alongX ? b.middleZ() + 0.5 : (dz > 0 ? b.minZ() - 1 : b.maxZ() + 1);
        return build(e, a, b, ax, az, bx, bz, sx, sz);
    }

    /** Tracé entre deux points de sortie (a -> b), la direction de départ et d'arrivée étant (sx, sz). */
    public static Path build(CityPlanner.Env e, CityPlanner.City a, CityPlanner.City b, double ax, double az, double bx, double bz, double sx, double sz) {
        double[][] ctrl = new double[5][];
        ctrl[0] = new double[]{ax, az};
        ctrl[1] = new double[]{ax + sx * 48, az + sz * 48};
        ctrl[4] = new double[]{bx, bz};
        ctrl[3] = new double[]{bx - sx * 48, bz - sz * 48};
        double mx = (ctrl[1][0] + ctrl[3][0]) / 2, mz = (ctrl[1][1] + ctrl[3][1]) / 2;
        double len = Math.hypot(ctrl[3][0] - ctrl[1][0], ctrl[3][1] - ctrl[1][1]);
        double px = -(ctrl[3][1] - ctrl[1][1]) / Math.max(1, len), pz = (ctrl[3][0] - ctrl[1][0]) / Math.max(1, len);
        double wiggle = (hash(e.seed(), ChunkPos.asLong(a.rx(), a.rz()), ChunkPos.asLong(b.rx(), b.rz())) * 2 - 1) * Math.min(70, len * 0.12);
        ctrl[2] = new double[]{mx + px * wiggle, mz + pz * wiggle};
        // Catmull-Rom échantillonnée finement, puis rééchantillonnée tous les 0,5 bloc
        List<double[]> fine = new ArrayList<>();
        fine.add(ctrl[0]);
        for (int s = 0; s < 4; s++) {
            double[] p0 = ctrl[Math.max(0, s - 1)], p1 = ctrl[s], p2 = ctrl[s + 1], p3 = ctrl[Math.min(4, s + 2)];
            double segLen = Math.hypot(p2[0] - p1[0], p2[1] - p1[1]);
            int n = Math.max(2, (int) (segLen * 2));
            for (int k = 1; k <= n; k++) {
                double t = k / (double) n, t2 = t * t, t3 = t2 * t;
                double x = 0.5 * (2 * p1[0] + (-p0[0] + p2[0]) * t + (2 * p0[0] - 5 * p1[0] + 4 * p2[0] - p3[0]) * t2 + (-p0[0] + 3 * p1[0] - 3 * p2[0] + p3[0]) * t3);
                double z = 0.5 * (2 * p1[1] + (-p0[1] + p2[1]) * t + (2 * p0[1] - 5 * p1[1] + 4 * p2[1] - p3[1]) * t2 + (-p0[1] + 3 * p1[1] - 3 * p2[1] + p3[1]) * t3);
                fine.add(new double[]{x, z});
            }
        }
        double[][] line = resample(fine);
        double[] xs = line[0], zs = line[1], ys = profile(e, xs, zs);
        // raccord aux rues
        int n = xs.length;
        double startY = a.baseY() - 1, endY = b.baseY() - 1;
        double total = (n - 1) * STEP;
        for (int k = 0; k < n; k++) {
            double s = k * STEP, toEnd = total - s;
            double wa = Math.max(0, 1 - s / 64.0), wb = Math.max(0, 1 - toEnd / 64.0);
            wa = wa * wa * (3 - 2 * wa);
            wb = wb * wb * (3 - 2 * wb);
            ys[k] = ys[k] * (1 - wa) + startY * wa;
            ys[k] = ys[k] * (1 - wb) + endY * wb;
        }
        return path(a.kind(), xs, zs, ys, camp(a, b));
    }

    private static Path path(String kind, double[] xs, double[] zs, double[] ys, String camp) {
        double minX = Double.MAX_VALUE, minZ = Double.MAX_VALUE, maxX = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (int k = 0; k < xs.length; k++) {
            minX = Math.min(minX, xs[k]);
            maxX = Math.max(maxX, xs[k]);
            minZ = Math.min(minZ, zs[k]);
            maxZ = Math.max(maxZ, zs[k]);
        }
        return new Path(kind, xs, zs, ys, (int) Math.floor(minX) - 6, (int) Math.floor(minZ) - 6, (int) Math.ceil(maxX) + 6, (int) Math.ceil(maxZ) + 6, camp);
    }

    /** Points tous les {@link #STEP} bloc le long d'une ligne brisée : {x, z}. */
    private static double[][] resample(List<double[]> fine) {
        List<double[]> pts = new ArrayList<>();
        pts.add(fine.get(0));
        double carry = 0;
        for (int k = 1; k < fine.size(); k++) {
            double[] p = fine.get(k - 1), q = fine.get(k);
            double l = Math.hypot(q[0] - p[0], q[1] - p[1]);
            double pos = STEP - carry;
            while (pos <= l) {
                double f = pos / Math.max(1e-9, l);
                pts.add(new double[]{p[0] + (q[0] - p[0]) * f, p[1] + (q[1] - p[1]) * f});
                pos += STEP;
            }
            carry = l - (pos - STEP);
        }
        double[][] out = new double[2][pts.size()];
        for (int k = 0; k < pts.size(); k++) {
            out[0][k] = pts.get(k)[0];
            out[1][k] = pts.get(k)[1];
        }
        return out;
    }

    /** Profil en long : sol tous les 8 blocs, au-dessus de l'eau, moyenne glissante. */
    private static double[] profile(CityPlanner.Env e, double[] xs, double[] zs) {
        int n = xs.length;
        double[] ys = new double[n];
        int every = (int) (8 / STEP);
        int m = (n - 1) / every + 1;
        double[] raw = new double[m];
        boolean[] wet = new boolean[m];
        int sea = e.gen().getSeaLevel();
        for (int k = 0; k < m; k++) {
            int idx = Math.min(n - 1, k * every);
            int x = (int) Math.floor(xs[idx]), z = (int) Math.floor(zs[idx]);
            int floor = e.gen().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, e.height(), e.rs()) - 1;
            int surf = e.gen().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, e.height(), e.rs()) - 1;
            wet[k] = surf > floor;
            raw[k] = wet[k] ? Math.max(floor, sea + 1) : floor;                // eau : tablier au-dessus
        }
        double[] smooth = new double[m];
        for (int k = 0; k < m; k++) {
            double sum = 0;
            int cnt = 0;
            for (int w = -5; w <= 5; w++) {
                int q = Math.min(m - 1, Math.max(0, k + w));
                sum += raw[q];
                cnt++;
            }
            smooth[k] = wet[k] ? Math.max(sum / cnt, sea + 1) : sum / cnt;
        }
        for (int k = 0; k < n; k++) {
            double f = k / (double) every;
            int q = Math.min(m - 2, (int) f);
            ys[k] = m < 2 ? smooth[0] : smooth[q] + (smooth[q + 1] - smooth[q]) * Math.min(1, f - q);
        }
        return ys;
    }

    /** Variante de la base militaire reliée par cette route (« base », « soviet »), ou null. */
    private static String camp(CityPlanner.City a, CityPlanner.City b) {
        for (CityPlanner.City c : new CityPlanner.City[]{a, b}) {
            if (c.variant().equals("base") || c.variant().equals("soviet")) {
                return c.variant();
            }
        }
        return null;
    }

    private RoadNetwork() {}
}
