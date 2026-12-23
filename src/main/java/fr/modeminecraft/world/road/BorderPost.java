package fr.modeminecraft.world.road;

import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Emplacement du poste frontière d'une route militaire : vers son milieu, là où elle est la plus droite, plate et au
 * sec. Déterministe (la génération et le jeu retrouvent le même).
 */
public record BorderPost(int x, int y, int z, boolean alongX, boolean soviet) {
    private static final Map<RoadNetwork.Path, java.util.Optional<BorderPost>> CACHE = new WeakHashMap<>();
    /** Demi-emprise de la zone du poste. */
    public static final int REACH = 11;

    public boolean contains(BlockPos p) {
        return Math.abs(p.getX() - x) <= REACH && Math.abs(p.getZ() - z) <= REACH && Math.abs(p.getY() - y) <= 10;
    }

    /** Poste de cette route, ou null (route civile, trop courte ou au-dessus de l'eau). */
    public static BorderPost of(CityPlanner.Env e, RoadNetwork.Path p) {
        if (p.camp() == null || p.size() < 240) {
            return null;
        }
        synchronized (CACHE) {
            var got = CACHE.get(p);
            if (got != null) {
                return got.orElse(null);
            }
        }
        BorderPost post = find(e, p);
        synchronized (CACHE) {
            CACHE.put(p, java.util.Optional.ofNullable(post));
        }
        return post;
    }

    private static BorderPost find(CityPlanner.Env e, RoadNetwork.Path p) {
        int n = p.size(), best = -1;
        double bestScore = 60;                                           // au-delà : pas d'endroit convenable
        for (int k = (int) (n * 0.35); k < n * 0.65; k += 8) {
            double tx = p.xs()[k + 8] - p.xs()[k - 8], tz = p.zs()[k + 8] - p.zs()[k - 8];
            double bend = Math.min(Math.abs(tx), Math.abs(tz)) / Math.max(1e-6, Math.hypot(tx, tz));
            double slope = Math.abs(p.ys()[k + 16] - p.ys()[k - 16]);
            int x = (int) Math.floor(p.xs()[k]), z = (int) Math.floor(p.zs()[k]);
            int floor = e.gen().getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, e.height(), e.rs()) - 1;
            int surf = e.gen().getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, e.height(), e.rs()) - 1;
            double score = bend * 20 + slope * 2 + Math.abs(floor - p.ys()[k]) * 2 + (surf > floor ? 100 : 0);
            if (score < bestScore) {
                bestScore = score;
                best = k;
            }
        }
        if (best < 0) {
            return null;
        }
        boolean alongX = Math.abs(p.xs()[best + 8] - p.xs()[best - 8]) >= Math.abs(p.zs()[best + 8] - p.zs()[best - 8]);
        return new BorderPost((int) Math.floor(p.xs()[best]), (int) Math.round(p.ys()[best]) + 1, (int) Math.floor(p.zs()[best]),
                alongX, p.camp().equals("soviet"));
    }

    /** Poste frontière dont la zone contient ce bloc, ou null. */
    public static BorderPost at(CityPlanner.Env e, BlockPos pos) {
        for (RoadNetwork.Path p : RoadNetwork.pathsNear(e, new ChunkPos(pos))) {
            BorderPost post = of(e, p);
            if (post != null && post.contains(pos)) {
                return post;
            }
        }
        return null;
    }
}
