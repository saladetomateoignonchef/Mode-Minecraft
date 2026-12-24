package fr.modeminecraft.winter;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import fr.modeminecraft.world.city.CityPlanner;
import fr.modeminecraft.world.map.MapChunkGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/** Où chercher le matériel : les vrais lieux du plan de la carte, sinon un point à quelques centaines de blocs. */
public final class CampaignSites {
    private static JsonObject plan;

    private CampaignSites() {}

    private static JsonObject plan() {
        if (plan == null) {
            try (var in = CampaignSites.class.getResourceAsStream("/data/modeminecraft/map/plan.json")) {
                plan = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            } catch (Exception e) {
                plan = new JsonObject();
            }
        }
        return plan;
    }

    static boolean mapped(ServerLevel level) {
        return level.getChunkSource().getGenerator() instanceof MapChunkGenerator;
    }

    /** Positions (x, z) des lieux d'une liste du plan qui passent le filtre ; les villes et avant-postes sont en chunks. */
    private static void collect(List<BlockPos> out, String list, java.util.function.Predicate<JsonObject> filter) {
        JsonArray array = plan().getAsJsonArray(list);
        if (array == null) {
            return;
        }
        for (JsonElement e : array) {
            JsonObject o = e.getAsJsonObject();
            if (filter.test(o)) {
                if (o.has("cx")) {
                    out.add(new BlockPos(o.get("cx").getAsInt() * 16 + 8, 0, o.get("cz").getAsInt() * 16 + 8));
                } else {
                    int half = o.has("size") ? o.get("size").getAsInt() / 2 : 0;
                    out.add(new BlockPos(o.get("x").getAsInt() + half, 0, o.get("z").getAsInt() + half));
                }
            }
        }
    }

    private static String kind(JsonObject o) {
        return o.has("kind") ? o.get("kind").getAsString() : o.get("variant").getAsString();
    }

    /** Le lieu le plus proche de ce genre pour le camp du joueur. */
    static BlockPos find(ServerLevel level, Quest.Site site, boolean soviet, BlockPos from) {
        List<BlockPos> out = new ArrayList<>();
        String own = soviet ? "soviet" : "us";
        if (mapped(level)) {
            switch (site) {
                case SILO -> collect(out, "outposts", o -> kind(o).equals("silo_" + own));
                case FACTORY -> collect(out, "rural", o -> kind(o).equals("fake_factory"));
                case NAVAL -> collect(out, "naval", o -> kind(o).equals("naval_base") && o.get("soviet").getAsBoolean() == soviet);
                case DEPOT -> {
                    collect(out, "rural", o -> kind(o).equals(soviet ? "station_su" : "station_us"));
                    collect(out, "cities", o -> kind(o).equals("refinery"));
                }
                case MOUNTAIN -> collect(out, "rural", o -> kind(o).startsWith("tunnel"));
                case OFFSHORE -> collect(out, "naval", o -> kind(o).equals("oil_rig"));
                case LAB -> collect(out, "outposts", o -> kind(o).equals("secret_lab"));
                case FARM -> collect(out, "rural", o -> kind(o).equals("farm"));
                case RUINS -> collect(out, "cities", o -> kind(o).equals(soviet ? "base" : "soviet"));     // chez l'ancien ennemi
            }
        }
        BlockPos best = null;
        for (BlockPos p : out) {
            if (best == null || p.distSqr(from.atY(0)) < best.distSqr(from.atY(0))) {
                best = p;
            }
        }
        if (best != null) {
            return best;
        }
        RandomSource r = RandomSource.create(level.getSeed() ^ site.ordinal() * 7919L);
        double a = r.nextDouble() * Math.PI * 2, d = 260 + r.nextInt(200);
        return new BlockPos(from.getX() + (int) (Math.cos(a) * d), 0, from.getZ() + (int) (Math.sin(a) * d));
    }

    /** Une place libre près de la cible : sol ferme et deux blocs d'air ; en sous-sol d'abord si demandé. */
    static BlockPos spot(ServerLevel level, BlockPos center, RandomSource r, int radius, boolean underground) {
        for (int i = 0; i < 300; i++) {
            int x = center.getX() + r.nextInt(radius * 2 + 1) - radius, z = center.getZ() + r.nextInt(radius * 2 + 1) - radius;
            level.getChunk(x >> 4, z >> 4);
            int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (underground && i < 200) {
                for (int y = top - 5; y > Math.max(level.getMinBuildHeight() + 2, top - 34); y--) {
                    BlockPos p = new BlockPos(x, y, z);
                    if (free(level, p)) {
                        return p;
                    }
                }
                continue;
            }
            BlockPos p = new BlockPos(x, top, z);
            if (free(level, p)) {
                return p;
            }
        }
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING, center.getX(), center.getZ());
        return new BlockPos(center.getX() + r.nextInt(7) - 3, y, center.getZ() + r.nextInt(7) - 3);
    }

    private static boolean free(ServerLevel level, BlockPos p) {
        BlockState below = level.getBlockState(p.below());
        return level.getBlockState(p).isAir() && level.getBlockState(p.above()).isAir() && below.isCollisionShapeFullBlock(level, p.below())
                && !(below.getBlock() instanceof SalvageBlock);
    }

    /** Raison pour laquelle on ne peut pas réquisitionner ce terrain, ou null s'il convient. */
    static String refuse(ServerLevel level, BlockPos pos) {
        if (level.dimension() != net.minecraft.world.level.Level.OVERWORLD) {
            return "earth";
        }
        if (mapped(level)) {
            var src = level.getChunkSource();
            var env = new CityPlanner.Env(level.getSeed(), src.getGenerator(), src.randomState(), level, level.registryAccess());
            for (CityPlanner.City c : CityPlanner.mapCities(env)) {
                double dx = Math.max(0, Math.max(c.minX() - pos.getX(), pos.getX() - c.maxX()));
                double dz = Math.max(0, Math.max(c.minZ() - pos.getZ(), pos.getZ() - c.maxZ()));
                if (Math.hypot(dx, dz) < 120) {
                    return "city";
                }
            }
        }
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE, water = 0;
        for (int dx = -44; dx <= 44; dx += 11) {
            for (int dz = -44; dz <= 44; dz += 11) {
                int x = pos.getX() + dx, z = pos.getZ() + dz;
                level.getChunk(x >> 4, z >> 4);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                min = Math.min(min, y);
                max = Math.max(max, y);
                if (!level.getFluidState(new BlockPos(x, y - 1, z)).isEmpty()) {
                    water++;
                }
            }
        }
        if (water > 6) {
            return "water";
        }
        return max - min > 9 ? "slope" : null;
    }
}
