package fr.modeminecraft.world.map;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.level.ChunkPos;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.GZIPInputStream;

/**
 * La carte « Guerre froide », dessinée à la main : relief, biomes et lieux à position fixe, lus dans
 * {@code data/modeminecraft/map/} (produits par {@code tools/generate_map_data.py}). Hors de la grille : haute mer.
 */
public final class MapPlan {
    /** Côté d'un district de ville, en chunks (comme la grille des villes). */
    public static final int DISTRICT = 11;

    public record CitySite(String variant, ChunkPos center, int y, int rad) {}

    public record Site(String kind, ChunkPos chunk, int y, boolean soviet, int dir) {}

    public record Road(String kind, int[] xs, int[] zs) {}

    /** Lieu de campagne : coin (x, z), côté, sol `y`, quarts de tour. */
    public record Rural(String kind, int x, int z, int size, int y, int rot) {
        public ChunkPos chunk() {
            return new ChunkPos((x + size / 2) >> 4, (z + size / 2) >> 4);
        }
    }

    private static MapPlan instance;

    private final int cell, size, min;
    private final byte[] height, biome;
    public final List<CitySite> cities = new ArrayList<>();
    public final List<Site> outposts = new ArrayList<>(), naval = new ArrayList<>(), camps = new ArrayList<>();
    public final List<Road> roads = new ArrayList<>();
    public final Map<ChunkPos, Rural> rural = new HashMap<>();
    /** Noms des biomes, dans l'ordre des numéros de la carte. */
    public final List<String> biomeNames = new ArrayList<>();

    public static synchronized MapPlan get() {
        if (instance == null) {
            instance = new MapPlan();
        }
        return instance;
    }

    private MapPlan() {
        JsonObject plan = JsonParser.parseString(new String(read("plan.json"), StandardCharsets.UTF_8)).getAsJsonObject();
        cell = plan.get("cell").getAsInt();
        size = plan.get("size").getAsInt();
        min = -size * cell / 2;
        height = unzip("height.bin.gz");
        biome = unzip("biome.bin.gz");
        for (JsonElement e : plan.getAsJsonArray("cities")) {
            JsonObject o = e.getAsJsonObject();
            cities.add(new CitySite(o.get("variant").getAsString(), chunk(o), o.get("y").getAsInt(),
                    o.has("rad") ? o.get("rad").getAsInt() : 6));
        }
        sites(plan.getAsJsonArray("outposts"), outposts);
        sites(plan.getAsJsonArray("naval"), naval);
        sites(plan.getAsJsonArray("camps"), camps);
        for (JsonElement e : plan.getAsJsonArray("biomes")) {
            biomeNames.add(e.getAsString());
        }
        for (JsonElement e : plan.getAsJsonArray("rural")) {
            JsonObject o = e.getAsJsonObject();
            Rural r = new Rural(o.get("kind").getAsString(), o.get("x").getAsInt(), o.get("z").getAsInt(), o.get("size").getAsInt(),
                    o.get("y").getAsInt(), o.get("rot").getAsInt());
            rural.put(r.chunk(), r);
        }
        for (JsonElement e : plan.getAsJsonArray("roads")) {
            JsonObject o = e.getAsJsonObject();
            JsonArray points = o.getAsJsonArray("points");
            int[] xs = new int[points.size()], zs = new int[points.size()];
            for (int i = 0; i < points.size(); i++) {
                xs[i] = points.get(i).getAsJsonArray().get(0).getAsInt();
                zs[i] = points.get(i).getAsJsonArray().get(1).getAsInt();
            }
            roads.add(new Road(o.get("kind").getAsString(), xs, zs));
        }
    }

    private static ChunkPos chunk(JsonObject o) {
        return new ChunkPos(o.get("cx").getAsInt(), o.get("cz").getAsInt());
    }

    private static void sites(JsonArray array, List<Site> out) {
        for (JsonElement e : array) {
            JsonObject o = e.getAsJsonObject();
            out.add(new Site(o.has("kind") ? o.get("kind").getAsString() : "camp", chunk(o), o.has("y") ? o.get("y").getAsInt() : 0,
                    o.has("soviet") && o.get("soviet").getAsBoolean(), o.has("dir") ? o.get("dir").getAsInt() : 0));
        }
    }

    private static byte[] read(String name) {
        String path = "/data/modeminecraft/map/" + name;
        try (InputStream in = MapPlan.class.getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Carte introuvable : " + path);
            }
            return in.readAllBytes();
        } catch (IOException e) {
            throw new IllegalStateException("Carte illisible : " + path, e);
        }
    }

    private byte[] unzip(String name) {
        try (InputStream in = new GZIPInputStream(new java.io.ByteArrayInputStream(read(name)))) {
            byte[] data = in.readAllBytes();
            if (data.length != size * size) {
                throw new IllegalStateException("Carte abîmée : " + name);
            }
            return data;
        } catch (IOException e) {
            throw new IllegalStateException("Carte illisible : " + name, e);
        }
    }

    private int at(byte[] data, int i, int j) {
        i = Math.max(0, Math.min(size - 1, i));
        j = Math.max(0, Math.min(size - 1, j));
        return data[j * size + i] & 0xFF;
    }

    /** Surface du terrain à ce point : tout bloc dont y est strictement inférieur est plein (interpolation des cases). */
    public double surface(int x, int z) {
        double fx = (x + 0.5 - min) / cell - 0.5, fz = (z + 0.5 - min) / cell - 0.5;
        int i = (int) Math.floor(fx), j = (int) Math.floor(fz);
        double u = fx - i, v = fz - j;
        double top = (at(height, i, j) * (1 - u) + at(height, i + 1, j) * u) * (1 - v)
                + (at(height, i, j + 1) * (1 - u) + at(height, i + 1, j + 1) * u) * v;
        return top + 1;
    }

    /** Numéro du biome (ordre de la liste du type de monde). */
    public int biome(int x, int z) {
        return at(biome, Math.floorDiv(x - min, cell), Math.floorDiv(z - min, cell));
    }

    /** Un ouvrage de la carte occupe ce chunk ou ses abords : pas de ravin ni de grotte qui l'entaille. */
    public boolean built(ChunkPos chunk) {
        for (CitySite c : cities) {
            if (c.center().getChessboardDistance(chunk) <= c.rad() + 2) {
                return true;
            }
        }
        if (near(outposts, chunk, 3) || near(naval, chunk, 8) || near(camps, chunk, 2)) {
            return true;
        }
        int x = chunk.getMinBlockX(), z = chunk.getMinBlockZ();
        for (Rural r : rural.values()) {
            if (r.x() - 24 <= x + 15 && r.x() + r.size() + 24 >= x && r.z() - 24 <= z + 15 && r.z() + r.size() + 24 >= z) {
                return true;
            }
        }
        return false;
    }

    private static boolean near(List<Site> sites, ChunkPos chunk, int radius) {
        for (Site s : sites) {
            if (s.chunk().getChessboardDistance(chunk) <= radius) {
                return true;
            }
        }
        return false;
    }

    public Rural rural(ChunkPos chunk) {
        return rural.get(chunk);
    }

    /** Lieu de la liste posé sur ce chunk, ou null. */
    public static Site siteAt(List<Site> sites, ChunkPos chunk) {
        for (Site s : sites) {
            if (s.chunk().equals(chunk)) {
                return s;
            }
        }
        return null;
    }
}
