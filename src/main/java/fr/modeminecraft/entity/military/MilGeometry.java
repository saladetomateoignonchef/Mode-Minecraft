package fr.modeminecraft.entity.military;

import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.Map;

/**
 * FICHIER GÉNÉRÉ par tools/generate_military_vehicles.py — ne pas modifier à la main.
 * Géométrie des véhicules militaires, en mètres (= blocs) dans le repère du véhicule : x vers l'avant, y vers le haut,
 * z vers la droite, origine au centre du véhicule au ras du sol. Sert au rendu (pivots des pièces mobiles, roues) et
 * au gameplay (places des passagers, bouches de tir : mount 0 = caisse, 1 = tourelle, 2 = canon).
 */
public final class MilGeometry {
    /**
     * scale : 1 pixel de modèle = scale / 16 bloc ; ox : abscisse (pixels) de l'origine du véhicule dans le modèle.
     * wheels : {x, y, z, rayon}. seats : {x, y, z}. muzzles : {x, y, z, mount}. props : moyeux d'hélices {x, y, z}.
     */
    public record Geo(float scale, float ox, Vec3 turret, Vec3 gun, Vec3 rotor, Vec3 tail, Vec3 radar, float[][] wheels, float[][] seats, float[][] muzzles,
                      float[][] props, float halfSpan) {}

    private static final Map<String, Geo> ALL = new HashMap<>();

    public static Geo get(String id) {
        return ALL.get(id);
    }

    private static void put(String id, Geo g) {
        ALL.put(id, g);
    }

    static {
        put("uaz_469", new Geo(2.0f, 8.0f, null, null, null, null, null,
                new float[][]{{1.25f, 0.42f, -0.8f, 0.42f}, {1.25f, 0.42f, 0.8f, 0.42f}, {-1.25f, 0.42f, -0.8f, 0.42f}, {-1.25f, 0.42f, 0.8f, 0.42f}},
                new float[][]{{0.0f, 0.85f, -0.4f}, {0.0f, 0.85f, 0.4f}, {-1.1f, 0.85f, -0.4f}, {-1.1f, 0.85f, 0.4f}},
                new float[][]{},
                new float[][]{}, 0.95f));
        put("tigr", new Geo(2.5f, 8.5f, new Vec3(-0.3, 2.35, 0.0), new Vec3(0.0, 2.7, 0.0), null, null, null,
                new float[][]{{1.75f, 0.55f, -1.0f, 0.55f}, {1.75f, 0.55f, 1.0f, 0.55f}, {-1.75f, 0.55f, -1.0f, 0.55f}, {-1.75f, 0.55f, 1.0f, 0.55f}},
                new float[][]{{0.4f, 1.05f, -0.5f}, {0.4f, 1.05f, 0.5f}, {-0.3f, 1.75f, 0.0f}, {-1.6f, 1.05f, 0.0f}},
                new float[][]{{1.3f, 2.7f, 0.0f, 2f}},
                new float[][]{}, 1.2f));
        put("kamaz", new Geo(3.0f, 8.5f, null, null, null, null, null,
                new float[][]{{2.6f, 0.6f, -1.05f, 0.6f}, {2.6f, 0.6f, 1.05f, 0.6f}, {-1.4f, 0.6f, -1.05f, 0.6f}, {-1.4f, 0.6f, 1.05f, 0.6f}, {-2.75f, 0.6f, -1.05f, 0.6f}, {-2.75f, 0.6f, 1.05f, 0.6f}},
                new float[][]{{2.3f, 1.15f, -0.5f}, {2.3f, 1.15f, 0.5f}, {-2.5f, 1.55f, -0.8f}, {-2.5f, 1.55f, 0.8f}, {-1.6f, 1.55f, -0.8f}, {-1.6f, 1.55f, 0.8f}, {-0.7f, 1.55f, -0.8f}, {-0.7f, 1.55f, 0.8f}, {0.2f, 1.55f, -0.8f}, {0.2f, 1.55f, 0.8f}},
                new float[][]{},
                new float[][]{}, 1.3f));
        put("brdm_2", new Geo(2.5f, 8.0f, new Vec3(0.35, 2.0, 0.0), new Vec3(0.8, 2.3, 0.0), null, null, null,
                new float[][]{{1.45f, 0.55f, -1.1f, 0.55f}, {1.45f, 0.55f, 1.1f, 0.55f}, {-1.55f, 0.55f, -1.1f, 0.55f}, {-1.55f, 0.55f, 1.1f, 0.55f}},
                new float[][]{{1.2f, 0.9f, -0.45f}, {0.35f, 1.25f, 0.0f}, {1.2f, 0.9f, 0.45f}},
                new float[][]{{2.65f, 2.3f, 0.0f, 2f}, {1.5f, 2.3f, 0.18f, 2f}},
                new float[][]{}, 1.2f));
        put("btr_80", new Geo(3.0f, 8.0f, new Vec3(0.9, 2.3, 0.0), new Vec3(1.4, 2.55, 0.0), null, null, null,
                new float[][]{{2.2f, 0.6f, -1.2f, 0.6f}, {2.2f, 0.6f, 1.2f, 0.6f}, {0.9f, 0.6f, -1.2f, 0.6f}, {0.9f, 0.6f, 1.2f, 0.6f}, {-1.0f, 0.6f, -1.2f, 0.6f}, {-1.0f, 0.6f, 1.2f, 0.6f}, {-2.3f, 0.6f, -1.2f, 0.6f}, {-2.3f, 0.6f, 1.2f, 0.6f}},
                new float[][]{{2.3f, 1.05f, -0.5f}, {0.9f, 1.3f, 0.0f}, {2.3f, 1.05f, 0.5f}, {-0.4f, 1.05f, -0.6f}, {-0.4f, 1.05f, 0.6f}, {-1.4f, 1.05f, -0.6f}, {-1.4f, 1.05f, 0.6f}, {-2.4f, 1.05f, -0.6f}, {-2.4f, 1.05f, 0.6f}},
                new float[][]{{3.65f, 2.55f, 0.0f, 2f}, {2.2f, 2.55f, 0.25f, 2f}},
                new float[][]{}, 1.3f));
        put("bmp_2", new Geo(3.0f, 7.0f, new Vec3(0.2, 1.95, 0.0), new Vec3(0.95, 2.25, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.1f, 0.9f, -0.55f}, {0.2f, 1.3f, 0.25f}, {0.2f, 1.3f, -0.3f}, {-0.9f, 0.9f, -0.5f}, {-1.4f, 0.9f, 0.5f}, {-1.9f, 0.9f, -0.5f}, {-2.4f, 0.9f, 0.5f}, {-2.9f, 0.9f, -0.5f}},
                new float[][]{{3.85f, 2.25f, 0.0f, 2f}, {0.4f, 2.7f, 0.48f, 1f}},
                new float[][]{}, 1.61f));
        put("bm_21_grad", new Geo(3.0f, 8.5f, new Vec3(-1.6, 1.75, 0.0), new Vec3(-1.6, 2.25, 0.0), null, null, null,
                new float[][]{{2.7f, 0.6f, -1.05f, 0.6f}, {2.7f, 0.6f, 1.05f, 0.6f}, {-1.5f, 0.6f, -1.05f, 0.6f}, {-1.5f, 0.6f, 1.05f, 0.6f}, {-2.8f, 0.6f, -1.05f, 0.6f}, {-2.8f, 0.6f, 1.05f, 0.6f}},
                new float[][]{{1.3f, 1.15f, -0.5f}, {1.3f, 1.15f, 0.5f}},
                new float[][]{{0.65f, 2.36f, 0.07f, 2f}},
                new float[][]{}, 1.3f));
        put("zsu_23_4", new Geo(3.0f, 7.5f, new Vec3(-0.2, 1.85, 0.0), new Vec3(1.3, 2.35, 0.0), null, null, new Vec3(-1.3, 3.35, 0.0),
                new float[][]{},
                new float[][]{{2.1f, 0.85f, -0.5f}, {-0.2f, 1.4f, 0.4f}, {-0.2f, 1.4f, -0.4f}},
                new float[][]{{3.45f, 2.35f, 0.0f, 2f}},
                new float[][]{}, 1.56f));
        put("mi_24", new Geo(6.1f, 8.0f, new Vec3(7.32, 1.22, 0.0), new Vec3(7.32, 0.915, 0.0), new Vec3(0.732, 4.575, 0.0), new Vec3(-7.686, 4.514, 0.3), null,
                new float[][]{},
                new float[][]{{5.002f, 2.44f, 0.0f}, {6.832f, 1.708f, 0.0f}, {2.196f, 1.22f, -0.5f}, {2.196f, 1.22f, 0.5f}, {0.61f, 1.22f, -0.5f}, {0.61f, 1.22f, 0.5f}, {-0.976f, 1.22f, -0.5f}, {-0.976f, 1.22f, 0.5f}},
                new float[][]{{8.601f, 0.915f, 0.0f, 2f}, {1.281f, 1.83f, -1.8f, 0f}, {1.281f, 1.83f, 1.8f, 0f}, {1.525f, 2.318f, -3.25f, 0f}, {1.525f, 2.318f, 3.25f, 0f}},
                new float[][]{}, 6.556f));
        put("t_90m", new Geo(3.25f, 2.5f, new Vec3(0.0, 1.55, 0.0), new Vec3(1.6, 1.95, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.2f, 0.75f, 0.0f}, {0.0f, 1.05f, 0.5f}, {0.0f, 1.05f, -0.5f}},
                new float[][]{{5.95f, 1.95f, 0.0f, 2f}, {0.75f, 2.65f, 0.6f, 1f}},
                new float[][]{}, 1.86f));
        put("t_80bvm", new Geo(3.25f, 2.5f, new Vec3(0.0, 1.5, 0.0), new Vec3(1.5, 1.9, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.2f, 0.75f, 0.0f}, {0.0f, 1.05f, 0.5f}, {0.0f, 1.05f, -0.5f}},
                new float[][]{{5.95f, 1.9f, 0.0f, 2f}, {0.75f, 2.62f, 0.55f, 1f}},
                new float[][]{}, 1.835f));
        put("t_14_armata", new Geo(3.75f, 4.5f, new Vec3(-0.6, 1.65, 0.0), new Vec3(1.0, 2.0, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.6f, 1.05f, -0.45f}, {2.6f, 1.05f, 0.0f}, {2.6f, 1.05f, 0.45f}},
                new float[][]{{6.35f, 2.0f, 0.0f, 2f}, {2.25f, 2.0f, 0.42f, 2f}},
                new float[][]{}, 1.86f));
        put("bmpt_terminator", new Geo(3.0f, 8.5f, new Vec3(-0.3, 1.5, 0.0), new Vec3(0.6, 2.0, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.2f, 0.75f, 0.0f}, {-0.3f, 1.05f, 0.45f}, {-0.3f, 1.05f, -0.45f}, {1.8f, 0.75f, 1.0f}, {1.8f, 0.75f, -1.0f}},
                new float[][]{{3.45f, 2.2f, -1.2f, 2f}, {3.45f, 2.2f, 1.2f, 2f}, {0.95f, 2.69f, -1.2f, 2f}, {0.95f, 2.69f, 1.2f, 2f}, {2.05f, 1.6f, 1.05f, 0f}},
                new float[][]{}, 1.835f));
        put("sprut_sd", new Geo(3.25f, 2.0f, new Vec3(-0.2, 1.55, 0.0), new Vec3(1.3, 1.85, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.1f, 0.7f, 0.0f}, {-0.2f, 1.0f, 0.45f}, {-0.2f, 1.0f, -0.45f}},
                new float[][]{{5.95f, 1.85f, 0.0f, 2f}},
                new float[][]{}, 1.61f));
        put("humvee", new Geo(2.0f, 7.5f, new Vec3(-0.15, 2.05, 0.0), new Vec3(0.15, 2.5, 0.0), null, null, null,
                new float[][]{{1.55f, 0.45f, -0.95f, 0.45f}, {1.55f, 0.45f, 0.95f, 0.45f}, {-1.5f, 0.45f, -0.95f, 0.45f}, {-1.5f, 0.45f, 0.95f, 0.45f}},
                new float[][]{{0.3f, 0.9f, -0.45f}, {0.3f, 0.9f, 0.45f}, {-0.15f, 1.55f, 0.0f}, {-0.7f, 0.9f, -0.45f}, {-0.7f, 0.9f, 0.45f}},
                new float[][]{{1.4f, 2.5f, 0.0f, 2f}},
                new float[][]{}, 1.08f));
        put("m_atv", new Geo(2.5f, 7.5f, new Vec3(-0.7, 2.65, 0.0), new Vec3(-0.3, 3.05, 0.0), null, null, null,
                new float[][]{{1.9f, 0.6f, -1.05f, 0.6f}, {1.9f, 0.6f, 1.05f, 0.6f}, {-1.9f, 0.6f, -1.05f, 0.6f}, {-1.9f, 0.6f, 1.05f, 0.6f}},
                new float[][]{{0.5f, 1.2f, -0.5f}, {0.5f, 1.2f, 0.5f}, {-0.7f, 2.15f, 0.0f}, {-1.3f, 1.2f, -0.5f}, {-1.3f, 1.2f, 0.5f}},
                new float[][]{{1.0f, 3.05f, 0.0f, 2f}},
                new float[][]{}, 1.22f));
        put("m939", new Geo(3.0f, 8.5f, null, null, null, null, null,
                new float[][]{{2.9f, 0.58f, -1.05f, 0.58f}, {2.9f, 0.58f, 1.05f, 0.58f}, {-1.6f, 0.58f, -1.05f, 0.58f}, {-1.6f, 0.58f, 1.05f, 0.58f}, {-2.9f, 0.58f, -1.05f, 0.58f}, {-2.9f, 0.58f, 1.05f, 0.58f}},
                new float[][]{{1.4f, 1.15f, -0.5f}, {1.4f, 1.15f, 0.5f}, {-3.3f, 1.5f, -0.8f}, {-3.3f, 1.5f, 0.8f}, {-2.4f, 1.5f, -0.8f}, {-2.4f, 1.5f, 0.8f}, {-1.5f, 1.5f, -0.8f}, {-1.5f, 1.5f, 0.8f}, {-0.6f, 1.5f, -0.8f}, {-0.6f, 1.5f, 0.8f}},
                new float[][]{},
                new float[][]{}, 1.27f));
        put("stryker", new Geo(3.0f, 8.0f, new Vec3(0.4, 2.2, 0.0), new Vec3(0.6, 2.75, -0.15), null, null, null,
                new float[][]{{2.2f, 0.58f, -1.25f, 0.58f}, {2.2f, 0.58f, 1.25f, 0.58f}, {0.9f, 0.58f, -1.25f, 0.58f}, {0.9f, 0.58f, 1.25f, 0.58f}, {-1.0f, 0.58f, -1.25f, 0.58f}, {-1.0f, 0.58f, 1.25f, 0.58f}, {-2.3f, 0.58f, -1.25f, 0.58f}, {-2.3f, 0.58f, 1.25f, 0.58f}},
                new float[][]{{2.3f, 1.1f, -0.5f}, {0.6f, 1.1f, 0.5f}, {-0.2f, 1.05f, -0.6f}, {-0.2f, 1.05f, 0.6f}, {-0.95f, 1.05f, -0.6f}, {-0.95f, 1.05f, 0.6f}, {-1.7f, 1.05f, -0.6f}, {-1.7f, 1.05f, 0.6f}, {-2.45f, 1.05f, -0.6f}, {-2.45f, 1.05f, 0.6f}, {-3.2f, 1.05f, -0.6f}},
                new float[][]{{1.85f, 2.75f, -0.15f, 2f}},
                new float[][]{}, 1.38f));
        put("m113", new Geo(2.5f, 8.0f, new Vec3(0.55, 2.12, -0.2), new Vec3(0.7, 2.45, -0.2), null, null, null,
                new float[][]{},
                new float[][]{{1.4f, 0.85f, -0.45f}, {0.55f, 1.55f, -0.2f}, {0.3f, 0.85f, -0.5f}, {0.3f, 0.85f, 0.5f}, {-0.3f, 0.85f, -0.5f}, {-0.3f, 0.85f, 0.5f}, {-0.9f, 0.85f, -0.5f}, {-0.9f, 0.85f, 0.5f}, {-1.5f, 0.85f, -0.5f}, {-1.5f, 0.85f, 0.5f}, {-2.1f, 0.85f, -0.5f}},
                new float[][]{{1.95f, 2.45f, -0.2f, 2f}},
                new float[][]{}, 1.41f));
        put("m2a3_bradley", new Geo(3.0f, 6.5f, new Vec3(0.0, 1.9, 0.0), new Vec3(1.4, 2.35, 0.3), null, null, null,
                new float[][]{},
                new float[][]{{2.1f, 0.8f, -0.55f}, {0.0f, 1.3f, 0.45f}, {0.0f, 1.3f, -0.45f}, {-1.0f, 0.85f, -0.55f}, {-1.0f, 0.85f, 0.55f}, {-1.7f, 0.85f, -0.55f}, {-1.7f, 0.85f, 0.55f}, {-2.4f, 0.85f, -0.55f}, {-2.4f, 0.85f, 0.55f}},
                new float[][]{{3.95f, 2.35f, 0.3f, 2f}, {0.7f, 2.3f, -1.28f, 1f}},
                new float[][]{}, 1.86f));
        put("m1a2_abrams", new Geo(3.5f, 4.0f, new Vec3(-0.3, 1.6, 0.0), new Vec3(1.7, 2.0, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{2.4f, 0.75f, 0.0f}, {-0.3f, 1.1f, 0.5f}, {-0.3f, 1.1f, -0.5f}, {-0.8f, 1.1f, 0.0f}},
                new float[][]{{5.95f, 2.0f, 0.0f, 2f}, {0.6f, 2.8f, 0.65f, 1f}},
                new float[][]{}, 1.89f));
        put("m142_himars", new Geo(3.0f, 8.5f, new Vec3(-1.0, 1.45, 0.0), new Vec3(-2.6, 1.9, 0.0), null, null, null,
                new float[][]{{2.6f, 0.58f, -1.05f, 0.58f}, {2.6f, 0.58f, 1.05f, 0.58f}, {-1.4f, 0.58f, -1.05f, 0.58f}, {-1.4f, 0.58f, 1.05f, 0.58f}, {-2.7f, 0.58f, -1.05f, 0.58f}, {-2.7f, 0.58f, 1.05f, 0.58f}},
                new float[][]{{2.4f, 1.15f, -0.55f}, {2.4f, 1.15f, 0.0f}, {2.4f, 1.15f, 0.55f}},
                new float[][]{{1.3f, 2.25f, 0.0f, 2f}},
                new float[][]{}, 1.22f));
        put("avenger", new Geo(2.0f, 7.5f, new Vec3(-1.1, 1.45, 0.0), new Vec3(-1.1, 2.1, 0.0), null, null, null,
                new float[][]{{1.55f, 0.45f, -0.95f, 0.45f}, {1.55f, 0.45f, 0.95f, 0.45f}, {-1.5f, 0.45f, -0.95f, 0.45f}, {-1.5f, 0.45f, 0.95f, 0.45f}},
                new float[][]{{0.6f, 0.9f, -0.45f}, {-1.1f, 1.5f, 0.0f}},
                new float[][]{{-0.25f, 2.12f, -0.8f, 2f}, {-0.25f, 2.12f, 0.8f, 2f}, {0.35f, 1.75f, 0.0f, 2f}},
                new float[][]{}, 1.1f));
        put("uh_60_black_hawk", new Geo(6.545f, 8.5f, null, null, new Vec3(0.714, 4.165, 0.0), new Vec3(-8.092, 4.046, 0.25), null,
                new float[][]{},
                new float[][]{{4.046f, 1.666f, -0.45f}, {2.618f, 1.547f, -0.9f}, {2.618f, 1.547f, 0.9f}, {4.046f, 1.666f, 0.45f}, {1.428f, 1.19f, -0.5f}, {1.428f, 1.19f, 0.5f}, {0.476f, 1.19f, -0.5f}, {0.476f, 1.19f, 0.5f}, {-0.476f, 1.19f, -0.5f}, {-0.476f, 1.19f, 0.5f}, {-1.428f, 1.19f, -0.5f}, {-1.428f, 1.19f, 0.5f}},
                new float[][]{{3.629f, 2.166f, -1.25f, 0f}, {3.629f, 2.166f, 1.25f, 0f}},
                new float[][]{}, 7.02f));
        put("ah_64e_apache", new Geo(6.0f, 9.5f, new Vec3(3.84, 0.99, 0.0), new Vec3(3.84, 0.715, 0.0), new Vec3(0.36, 3.465, 0.0), new Vec3(-7.56, 3.52, 0.25), null,
                new float[][]{},
                new float[][]{{3.72f, 1.705f, 0.0f}, {4.92f, 1.485f, 0.0f}},
                new float[][]{{5.34f, 0.715f, 0.0f, 2f}, {1.14f, 1.265f, -1.4f, 0f}, {1.14f, 1.265f, 1.4f, 0f}, {1.14f, 1.408f, -2.3f, 0f}, {1.14f, 1.408f, 2.3f, 0f}},
                new float[][]{}, 6.12f));
        put("s_400", new Geo(4.25f, 8.0f, new Vec3(-5.8, 1.6, 0.0), new Vec3(-5.8, 2.0, 0.0), null, null, new Vec3(3.15, 4.0, 0.0),
                new float[][]{{5.0f, 0.68f, -1.3f, 0.68f}, {5.0f, 0.68f, 1.3f, 0.68f}, {3.4f, 0.68f, -1.3f, 0.68f}, {3.4f, 0.68f, 1.3f, 0.68f}, {-2.6f, 0.68f, -1.3f, 0.68f}, {-2.6f, 0.68f, 1.3f, 0.68f}, {-4.2f, 0.68f, -1.3f, 0.68f}, {-4.2f, 0.68f, 1.3f, 0.68f}},
                new float[][]{{5.3f, 1.2f, -0.6f}, {5.3f, 1.2f, 0.6f}},
                new float[][]{{1.9f, 2.25f, -0.95f, 2f}},
                new float[][]{}, 1.42f));
        put("s_500", new Geo(4.75f, 8.5f, new Vec3(-6.3, 1.6, 0.0), new Vec3(-6.3, 2.1, 0.0), null, null, new Vec3(3.5, 3.4, 0.0),
                new float[][]{{5.4f, 0.7f, -1.3f, 0.7f}, {5.4f, 0.7f, 1.3f, 0.7f}, {4.0f, 0.7f, -1.3f, 0.7f}, {4.0f, 0.7f, 1.3f, 0.7f}, {-1.6f, 0.7f, -1.3f, 0.7f}, {-1.6f, 0.7f, 1.3f, 0.7f}, {-3.0f, 0.7f, -1.3f, 0.7f}, {-3.0f, 0.7f, 1.3f, 0.7f}, {-4.4f, 0.7f, -1.3f, 0.7f}, {-4.4f, 0.7f, 1.3f, 0.7f}},
                new float[][]{{5.6f, 1.25f, -0.6f}, {5.6f, 1.25f, 0.6f}},
                new float[][]{{2.35f, 2.3f, -0.65f, 2f}},
                new float[][]{}, 1.45f));
        put("iskander", new Geo(4.5f, 8.0f, new Vec3(-5.8, 2.0, 0.0), new Vec3(-5.8, 2.3, 0.0), null, null, null,
                new float[][]{{5.0f, 0.7f, -1.3f, 0.7f}, {5.0f, 0.7f, 1.3f, 0.7f}, {3.4f, 0.7f, -1.3f, 0.7f}, {3.4f, 0.7f, 1.3f, 0.7f}, {-2.8f, 0.7f, -1.3f, 0.7f}, {-2.8f, 0.7f, 1.3f, 0.7f}, {-4.4f, 0.7f, -1.3f, 0.7f}, {-4.4f, 0.7f, 1.3f, 0.7f}},
                new float[][]{{5.2f, 1.2f, -0.6f}, {5.2f, 1.2f, 0.6f}},
                new float[][]{{2.15f, 2.3f, -0.5f, 2f}},
                new float[][]{}, 1.42f));
        put("b29_superfortress", new Geo(15.4f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{11.44f, 3.003f, -0.539f}, {12.87f, 2.717f, 0.0f}, {6.864f, 4.433f, 0.0f}, {-3.432f, 4.433f, 0.0f}, {-2.145f, 2.717f, 0.77f}, {-13.585f, 3.289f, 0.0f}},
                new float[][]{{9.295f, 6.006f, 0.0f, 0f}, {-1.859f, 6.006f, 0.0f, 0f}, {-0.286f, 1.788f, 0.0f, 0f}, {-15.73f, 4.004f, 0.0f, 0f}},
                new float[][]{{7.507f, 3.647f, -6.776f}, {7.507f, 3.647f, 6.776f}, {7.507f, 3.647f, -12.936f}, {7.507f, 3.647f, 12.936f}}, 21.483f));
        put("il2_sturmovik", new Geo(5.5f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{0.9f, 1.75f, 0.0f}},
                new float[][]{{3.5f, 1.6f, 2.0f, 0f}, {2.5f, 1.35f, -3.2f, 0f}, {2.5f, 1.35f, 3.2f, 0f}, {3.5f, 1.6f, -0.3f, 0f}, {3.5f, 1.6f, 0.3f, 0f}, {3.5f, 1.6f, -0.3f, 0f}, {3.5f, 1.6f, 0.3f, 0f}},
                new float[][]{{6.0f, 1.9f, 0.0f}}, 7.3f));
        put("la7", new Geo(4.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{0.1f, 1.6f, 0.0f}},
                new float[][]{{4.3f, 2.0f, 0.0f, 0f}, {4.3f, 2.0f, -0.3f, 0f}, {4.3f, 2.0f, 0.3f, 0f}, {4.3f, 2.0f, -0.3f, 0f}, {4.3f, 2.0f, 0.3f, 0f}, {4.3f, 2.0f, -0.3f, 0f}, {4.3f, 2.0f, 0.3f, 0f}},
                new float[][]{{4.5f, 1.7f, 0.0f}}, 4.9f));
        put("mig15", new Geo(4.0f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{2.5f, 1.55f, 0.0f}},
                new float[][]{{4.8f, 1.25f, 0.0f, 0f}, {4.8f, 1.25f, -0.3f, 0f}, {4.8f, 1.25f, 0.3f, 0f}, {4.8f, 1.25f, -0.3f, 0f}, {4.8f, 1.25f, 0.3f, 0f}, {4.8f, 1.25f, -0.3f, 0f}, {4.8f, 1.25f, 0.3f, 0f}},
                new float[][]{}, 5.0f));
        put("tu95_bear", new Geo(17.875f, 9.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{16.1f, 3.92f, -0.643f}, {16.1f, 3.92f, 0.643f}, {-22.12f, 3.08f, 0.0f}, {-8.4f, 4.06f, 0.0f}},
                new float[][]{{19.6f, 2.52f, 0.0f, 0f}, {19.6f, 2.52f, -0.429f, 0f}, {19.6f, 2.52f, 0.429f, 0f}, {1.4f, 2.24f, -4.29f, 0f}, {1.4f, 2.24f, 4.29f, 0f}, {19.6f, 2.52f, -0.429f, 0f}, {19.6f, 2.52f, 0.429f, 0f}, {-23.8f, 3.78f, 0.0f, 0f}, {-8.4f, 6.3f, 0.0f, 0f}},
                new float[][]{{5.194f, 2.8f, -7.436f}, {4.634f, 2.8f, -7.436f}, {5.194f, 2.8f, 7.436f}, {4.634f, 2.8f, 7.436f}, {1.498f, 2.8f, -14.3f}, {0.938f, 2.8f, -14.3f}, {1.498f, 2.8f, 14.3f}, {0.938f, 2.8f, 14.3f}}, 25.025f));
        put("mig21", new Geo(5.0f, 7.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{3.6f, 1.55f, 0.0f}},
                new float[][]{{2.5f, 1.05f, 0.0f, 0f}, {-0.5f, 1.1f, -2.5f, 0f}, {-0.5f, 1.1f, 2.5f, 0f}, {-0.5f, 1.1f, -1.6f, 0f}, {-0.5f, 1.1f, 1.6f, 0f}, {2.5f, 1.05f, -0.3f, 0f}, {2.5f, 1.05f, 0.3f, 0f}},
                new float[][]{}, 3.6f));
        put("mig25", new Geo(7.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{6.2f, 2.05f, 0.0f}},
                new float[][]{{9.0f, 2.0f, 0.0f, 0f}, {9.0f, 2.0f, -0.3f, 0f}, {9.0f, 2.0f, 0.3f, 0f}, {0.0f, 1.8f, -4.0f, 0f}, {0.0f, 1.8f, 4.0f, 0f}, {9.0f, 2.0f, -0.3f, 0f}, {9.0f, 2.0f, 0.3f, 0f}},
                new float[][]{}, 7.0f));
        put("su25", new Geo(5.5f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{4.3f, 1.85f, 0.0f}},
                new float[][]{{6.5f, 1.35f, -0.3f, 0f}, {1.5f, 1.3f, -4.0f, 0f}, {1.5f, 1.3f, 4.0f, 0f}, {1.6f, 1.4f, -5.8f, 0f}, {1.6f, 1.4f, 5.8f, 0f}, {6.5f, 1.35f, -0.3f, 0f}, {6.5f, 1.35f, 0.3f, 0f}},
                new float[][]{}, 7.2f));
        put("mig29", new Geo(6.0f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{4.2f, 1.65f, 0.0f}},
                new float[][]{{3.5f, 1.8f, -0.6f, 0f}, {3.5f, 1.8f, -0.3f, 0f}, {3.5f, 1.8f, 0.3f, 0f}, {0.0f, 1.4f, -2.6f, 0f}, {0.0f, 1.4f, 2.6f, 0f}, {0.0f, 1.4f, -3.6f, 0f}, {0.0f, 1.4f, 3.6f, 0f}},
                new float[][]{}, 5.7f));
        put("su34", new Geo(7.5f, 7.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{6.6f, 1.95f, -0.45f}, {6.6f, 1.95f, 0.45f}},
                new float[][]{{5.5f, 2.2f, 0.95f, 0f}, {5.5f, 2.2f, -0.3f, 0f}, {5.5f, 2.2f, 0.3f, 0f}, {0.5f, 1.5f, -2.6f, 0f}, {0.5f, 1.5f, 2.6f, 0f}, {0.5f, 1.5f, -3.8f, 0f}, {0.5f, 1.5f, 3.8f, 0f}},
                new float[][]{}, 7.3f));
        put("su57", new Geo(7.5f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{5.8f, 1.85f, 0.0f}},
                new float[][]{{5.0f, 2.05f, 0.7f, 0f}, {5.0f, 2.05f, -0.3f, 0f}, {5.0f, 2.05f, 0.3f, 0f}, {-0.5f, 1.1f, -0.4f, 0f}, {-0.5f, 1.1f, 0.4f, 0f}, {-1.5f, 1.1f, -0.4f, 0f}, {-1.5f, 1.1f, 0.4f, 0f}},
                new float[][]{}, 7.0f));
        put("p51_mustang", new Geo(4.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{0.3f, 1.6f, 0.0f}},
                new float[][]{{2.0f, 1.4f, 2.2f, 0f}, {1.2f, 1.05f, -3.0f, 0f}, {1.2f, 1.05f, 3.0f, 0f}, {2.0f, 1.4f, -0.3f, 0f}, {2.0f, 1.4f, 0.3f, 0f}, {2.0f, 1.4f, -0.3f, 0f}, {2.0f, 1.4f, 0.3f, 0f}},
                new float[][]{{4.9f, 1.7f, 0.0f}}, 5.6f));
        put("light_civil_plane", new Geo(4.125f, 9.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{0.384f, 1.472f, -0.412f}, {0.384f, 1.472f, 0.412f}},
                new float[][]{},
                new float[][]{{4.032f, 1.549f, 0.0f}}, 5.5f));
        put("regional_airliner", new Geo(13.5f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{9.99f, 3.105f, -0.55f}, {9.99f, 3.105f, 0.55f}, {5.4f, 2.633f, -0.75f}, {5.4f, 2.633f, 0.75f}, {3.375f, 2.633f, -0.75f}, {3.375f, 2.633f, 0.75f}, {1.35f, 2.633f, -0.75f}, {1.35f, 2.633f, 0.75f}},
                new float[][]{},
                new float[][]{{5.603f, 4.793f, -4.6f}, {5.603f, 4.793f, 4.6f}}, 13.0f));
        put("f86_sabre", new Geo(4.0f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{2.7f, 1.55f, 0.0f}},
                new float[][]{{4.6f, 1.7f, 0.45f, 0f}, {0.9f, 1.1f, -2.6f, 0f}, {0.9f, 1.1f, 2.6f, 0f}, {4.6f, 1.7f, -0.3f, 0f}, {4.6f, 1.7f, 0.3f, 0f}, {4.6f, 1.7f, -0.3f, 0f}, {4.6f, 1.7f, 0.3f, 0f}},
                new float[][]{}, 5.6f));
        put("f4_phantom", new Geo(6.5f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{5.6f, 1.85f, 0.0f}, {4.0f, 1.85f, 0.0f}},
                new float[][]{{8.4f, 1.4f, 0.0f, 0f}, {8.4f, 1.4f, -0.3f, 0f}, {8.4f, 1.4f, 0.3f, 0f}, {0.0f, 1.4f, -2.4f, 0f}, {0.0f, 1.4f, 2.4f, 0f}, {0.0f, 1.4f, -3.6f, 0f}, {0.0f, 1.4f, 3.6f, 0f}},
                new float[][]{}, 5.8f));
        put("c130_hercules", new Geo(13.5f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{12.2f, 3.6f, -0.5f}, {12.2f, 3.6f, 0.5f}, {7.0f, 1.6f, -1.2f}, {7.0f, 1.6f, 1.2f}, {5.4f, 1.6f, -1.2f}, {5.4f, 1.6f, 1.2f}, {3.8f, 1.6f, -1.2f}, {3.8f, 1.6f, 1.2f}, {2.2f, 1.6f, -1.2f}, {2.2f, 1.6f, 1.2f}, {0.6f, 1.6f, -1.2f}, {0.6f, 1.6f, 1.2f}, {-1.0f, 1.6f, -1.2f}, {-1.0f, 1.6f, 1.2f}, {-2.6f, 1.6f, -1.2f}, {-2.6f, 1.6f, 1.2f}, {-4.2f, 1.6f, -1.2f}, {-4.2f, 1.6f, 1.2f}},
                new float[][]{{13.0f, 2.0f, 0.0f, 0f}, {13.0f, 2.0f, -0.3f, 0f}, {13.0f, 2.0f, 0.3f, 0f}, {13.0f, 2.0f, -0.3f, 0f}, {13.0f, 2.0f, 0.3f, 0f}, {13.0f, 2.0f, -0.3f, 0f}, {13.0f, 2.0f, 0.3f, 0f}},
                new float[][]{{4.7f, 4.4f, -5.2f}, {4.7f, 4.4f, 5.2f}, {4.7f, 4.4f, -9.8f}, {4.7f, 4.4f, 9.8f}}, 19.5f));
        put("a10_thunderbolt", new Geo(6.5f, 7.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{5.0f, 2.0f, 0.0f}},
                new float[][]{{9.2f, 1.55f, 0.0f, 0f}, {1.8f, 1.25f, -4.2f, 0f}, {1.8f, 1.25f, 4.2f, 0f}, {1.8f, 1.3f, -6.4f, 0f}, {1.8f, 1.3f, 6.4f, 0f}, {9.2f, 1.55f, -0.3f, 0f}, {9.2f, 1.55f, 0.3f, 0f}},
                new float[][]{}, 8.7f));
        put("f117_nighthawk", new Geo(7.26f, 5.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{5.016f, 2.046f, 0.0f}},
                new float[][]{{0.0f, 1.32f, 0.0f, 0f}, {0.0f, 1.32f, -0.3f, 0f}, {0.0f, 1.32f, 0.3f, 0f}, {-0.66f, 1.188f, -0.35f, 0f}, {-0.66f, 1.188f, 0.35f, 0f}, {0.66f, 1.188f, -0.35f, 0f}, {0.66f, 1.188f, 0.35f, 0f}},
                new float[][]{}, 6.6f));
        put("f15e_strike_eagle", new Geo(7.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{6.2f, 1.9f, 0.0f}, {4.8f, 1.9f, 0.0f}},
                new float[][]{{4.3f, 2.0f, 1.7f, 0f}, {4.3f, 2.0f, -0.3f, 0f}, {4.3f, 2.0f, 0.3f, 0f}, {0.0f, 1.45f, -2.8f, 0f}, {0.0f, 1.45f, 2.8f, 0f}, {0.0f, 1.45f, -4.0f, 0f}, {0.0f, 1.45f, 4.0f, 0f}},
                new float[][]{}, 6.5f));
        put("f16_falcon", new Geo(5.5f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{4.5f, 1.65f, 0.0f}},
                new float[][]{{3.8f, 1.9f, -0.55f, 0f}, {0.0f, 1.25f, -3.2f, 0f}, {0.0f, 1.25f, 3.2f, 0f}, {0.0f, 1.3f, -2.2f, 0f}, {0.0f, 1.3f, 2.2f, 0f}, {3.8f, 1.9f, -0.3f, 0f}, {3.8f, 1.9f, 0.3f, 0f}},
                new float[][]{}, 4.75f));
        put("b2_spirit", new Geo(18.36f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{6.72f, 3.92f, -0.612f}, {6.72f, 3.92f, 0.612f}},
                new float[][]{{5.6f, 1.82f, 0.0f, 0f}, {5.6f, 1.82f, -0.459f, 0f}, {5.6f, 1.82f, 0.459f, 0f}, {5.6f, 1.82f, -0.459f, 0f}, {5.6f, 1.82f, 0.459f, 0f}, {5.6f, 1.82f, -0.459f, 0f}, {5.6f, 1.82f, 0.459f, 0f}},
                new float[][]{}, 26.194f));
        put("f22_raptor", new Geo(7.0f, 10.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{5.6f, 1.75f, 0.0f}},
                new float[][]{{3.8f, 1.95f, 1.75f, 0f}, {3.8f, 1.95f, -0.3f, 0f}, {3.8f, 1.95f, 0.3f, 0f}, {-0.5f, 0.9f, -0.4f, 0f}, {-0.5f, 0.9f, 0.4f, 0f}, {-1.5f, 0.9f, -0.4f, 0f}, {-1.5f, 0.9f, 0.4f, 0f}},
                new float[][]{}, 6.8f));
        put("uss_gerald_r_ford", new Geo(115.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{5.0f, 38.065f, 32.66f}, {112.5f, 22.655f, -34.5f}, {-2.5f, 38.065f, 35.88f}, {-20.0f, 38.065f, 29.9f}, {-13.75f, 38.065f, 29.9f}, {-7.5f, 38.065f, 29.9f}},
                new float[][]{{112.5f, 22.655f, -36.34f, 0f}, {112.5f, 22.655f, -36.34f, 0f}, {62.5f, 21.735f, -6.9f, 0f}, {62.5f, 21.735f, 6.9f, 0f}, {87.5f, 21.62f, 0.0f, 0f}, {0.0f, 2.3f, -13.8f, 0f}, {0.0f, 2.3f, 13.8f, 0f}, {-132.5f, 23.0f, 36.34f, 0f}, {-142.5f, 21.735f, 0.0f, 0f}},
                new float[][]{}, 39.1f));
        put("admiral_kuznetsov", new Geo(114.54f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{4.98f, 35.31f, 29.28f}, {99.6f, 20.57f, -31.2f}, {-2.49f, 35.31f, 32.64f}, {-19.92f, 35.31f, 26.4f}, {-13.695f, 35.31f, 26.4f}, {-7.47f, 35.31f, 26.4f}},
                new float[][]{{99.6f, 20.57f, -33.12f, 0f}, {99.6f, 20.57f, -33.12f, 0f}, {49.8f, 19.69f, -7.2f, 0f}, {49.8f, 19.69f, 7.2f, 0f}, {74.7f, 19.58f, 0.0f, 0f}, {0.0f, 2.2f, -14.4f, 0f}, {0.0f, 2.2f, 14.4f, 0f}, {-119.52f, 20.9f, 33.12f, 0f}, {-129.48f, 19.69f, 0.0f, 0f}},
                new float[][]{}, 36.0f));
        put("kirov_cruiser", new Geo(87.45f, 8.0f, new Vec3(100.7, 10.59, 0.0), new Vec3(105.788, 11.91, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{26.5f, 22.5f, 0.0f}, {-100.7f, 12.0f, 0.0f}, {15.9f, 22.5f, 2.67f}, {0.0f, 12.0f, 6.23f}, {-7.95f, 12.0f, 6.23f}, {-15.9f, 12.0f, 6.23f}},
                new float[][]{{121.9f, 11.91f, 0.0f, 2f}, {40.81f, 24.9f, 9.79f, 0f}, {68.9f, 12.0f, -5.34f, 0f}, {68.9f, 12.0f, 5.34f, 0f}, {68.9f, 12.0f, 0.0f, 0f}, {26.5f, 3.0f, -13.528f, 0f}, {26.5f, 3.0f, 13.528f, 0f}, {-76.85f, 12.0f, 0.0f, 0f}, {-106.0f, 12.0f, 0.0f, 0f}},
                new float[][]{}, 14.24f));
        put("admiral_gorshkov", new Geo(46.55f, 8.0f, new Vec3(49.0, 8.096, 0.0), new Vec3(52.528, 9.152, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{14.7f, 17.6f, 0.0f}, {39.2f, 9.6f, 0.0f}, {9.8f, 17.6f, 2.136f}, {-7.35f, 9.6f, 4.45f}},
                new float[][]{{63.7f, 9.152f, 0.0f, 2f}, {-18.62f, 15.36f, 4.45f, 0f}, {31.85f, 9.6f, -2.67f, 0f}, {31.85f, 9.6f, 2.67f, 0f}, {31.85f, 9.6f, 0.0f, 0f}, {-9.8f, 2.56f, -7.832f, 0f}, {-9.8f, 2.56f, 7.832f, 0f}, {29.4f, 9.6f, 0.0f, 0f}, {-24.5f, 9.6f, 0.0f, 0f}},
                new float[][]{}, 8.188f));
        put("slava_cruiser", new Geo(64.48f, 8.0f, new Vec3(74.4, 9.696, 0.0), new Vec3(78.566, 10.928, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{24.8f, 20.8f, 0.0f}, {64.48f, 11.2f, 0.0f}, {14.88f, 20.8f, 1.92f}, {-4.96f, 11.2f, 4.8f}},
                new float[][]{{91.76f, 10.928f, 0.0f, 2f}, {-31.248f, 16.96f, 5.6f, 0f}, {59.52f, 12.0f, -7.36f, 0f}, {59.52f, 12.0f, 7.36f, 0f}, {24.8f, 11.2f, 0.0f, 0f}, {-14.88f, 3.2f, -9.92f, 0f}, {-14.88f, 3.2f, 9.92f, 0f}, {-52.08f, 11.2f, 0.0f, 0f}, {49.6f, 11.2f, 2.4f, 0f}},
                new float[][]{}, 10.56f));
        put("udaloy_destroyer", new Geo(57.5f, 8.0f, new Vec3(65.0, 9.056, 0.0), new Vec3(68.9, 10.2, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{35.0f, 20.16f, 0.0f}, {55.0f, 10.56f, 0.0f}, {25.0f, 20.16f, 2.04f}, {-20.0f, 10.56f, 5.1f}},
                new float[][]{{81.25f, 10.2f, 0.0f, 2f}, {-31.5f, 16.32f, 5.1f, 0f}, {52.5f, 10.56f, -2.55f, 0f}, {52.5f, 10.56f, 2.55f, 0f}, {52.5f, 10.56f, 0.0f, 0f}, {-5.0f, 2.88f, -8.84f, 0f}, {-5.0f, 2.88f, 8.84f, 0f}, {-37.5f, 10.56f, 0.0f, 0f}, {50.0f, 11.04f, 4.76f, 0f}},
                new float[][]{}, 9.52f));
        put("buyan_corvette", new Geo(27.72f, 8.0f, new Vec3(20.79, 5.124, 0.0), new Vec3(23.285, 5.817, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{6.93f, 10.64f, 0.0f}, {18.48f, 6.44f, 0.0f}, {2.31f, 10.64f, 1.6f}},
                new float[][]{{31.185f, 5.817f, 0.0f, 2f}, {-24.486f, 5.964f, 0.0f, 0f}, {-18.48f, 6.44f, -1.6f, 0f}, {-18.48f, 6.44f, 1.6f, 0f}, {-19.635f, 6.44f, 0.0f, 0f}, {0.0f, 1.68f, -5.28f, 0f}, {0.0f, 1.68f, 5.28f, 0f}, {-18.48f, 6.44f, 0.0f, 0f}, {-18.48f, 6.44f, 0.0f, 0f}},
                new float[][]{}, 5.44f));
        put("arleigh_burke", new Geo(55.0f, 8.0f, new Vec3(62.5, 8.736, 0.0), new Vec3(65.8, 9.704, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{30.0f, 21.44f, 0.0f}, {55.0f, 10.24f, 0.0f}, {20.0f, 21.44f, 2.28f}, {-15.0f, 10.24f, 5.7f}},
                new float[][]{{76.25f, 9.704f, 0.0f, 2f}, {41.0f, 20.8f, 0.0f, 0f}, {-30.0f, 10.24f, -4.75f, 0f}, {-30.0f, 10.24f, 4.75f, 0f}, {50.0f, 10.24f, 0.0f, 0f}, {-12.5f, 2.88f, -9.12f, 0f}, {-12.5f, 2.88f, 9.12f, 0f}, {-45.0f, 10.24f, 0.0f, 0f}, {50.0f, 10.24f, 1.9f, 0f}},
                new float[][]{}, 9.88f));
        put("ticonderoga_cruiser", new Geo(61.62f, 8.5f, new Vec3(71.1, 9.376, 0.0), new Vec3(74.228, 10.344, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{33.18f, 22.08f, 0.0f}, {61.62f, 10.88f, 0.0f}, {23.7f, 22.08f, 1.764f}, {-23.7f, 10.88f, 4.41f}},
                new float[][]{{84.135f, 10.344f, 0.0f, 2f}, {41.238f, 21.44f, 0.0f, 0f}, {-37.92f, 10.88f, -4.41f, 0f}, {-37.92f, 10.88f, 4.41f, 0f}, {54.51f, 10.88f, 0.0f, 0f}, {-9.48f, 3.04f, -7.938f, 0f}, {-9.48f, 3.04f, 7.938f, 0f}, {-56.88f, 10.88f, 0.0f, 0f}, {56.88f, 10.88f, 1.47f, 0f}},
                new float[][]{}, 8.526f));
        put("zumwalt_destroyer", new Geo(65.0f, 8.0f, new Vec3(55.0, 10.302, 0.0), new Vec3(58.0, 11.237, 0.0), null, null, null,
                new float[][]{},
                new float[][]{{25.0f, 23.8f, 0.0f}, {50.0f, 11.9f, 0.0f}, {15.0f, 23.8f, 2.46f}, {-20.0f, 11.9f, 6.15f}},
                new float[][]{{67.5f, 11.237f, 0.0f, 2f}, {-31.5f, 26.52f, 0.0f, 0f}, {-50.0f, 11.9f, -10.25f, 0f}, {-50.0f, 11.9f, 10.25f, 0f}, {0.0f, 11.9f, 10.25f, 0f}, {-12.5f, 3.4f, -11.48f, 0f}, {-12.5f, 3.4f, 11.48f, 0f}, {-60.0f, 11.9f, 10.25f, 0f}, {-60.0f, 11.9f, 0.0f, 0f}},
                new float[][]{}, 12.3f));
        put("ohio_submarine", new Geo(60.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{28.8f, 11.89f, 0.0f}, {24.0f, 5.945f, 0.0f}, {19.2f, 5.945f, 1.44f}, {9.6f, 5.945f, -1.44f}},
                new float[][]{{72.0f, 5.22f, 0.0f, 0f}, {28.8f, 16.24f, 0.0f, 0f}, {-4.8f, 10.44f, 1.8f, 0f}, {-4.8f, 10.44f, -1.8f, 0f}, {-4.8f, 10.44f, 0.0f, 0f}, {79.2f, 3.77f, -2.16f, 0f}, {79.2f, 3.77f, 2.16f, 0f}, {28.8f, 16.24f, 0.0f, 0f}, {72.0f, 5.22f, 0.0f, 0f}},
                new float[][]{}, 6.48f));
        put("virginia_submarine", new Geo(40.5f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{24.75f, 8.99f, 0.0f}, {20.25f, 4.64f, 0.0f}, {13.5f, 4.64f, 1.08f}},
                new float[][]{{49.5f, 4.06f, 0.0f, 0f}, {24.75f, 12.47f, 0.0f, 0f}, {40.5f, 8.12f, 0.9f, 0f}, {40.5f, 8.12f, -0.9f, 0f}, {40.5f, 8.12f, 0.0f, 0f}, {54.0f, 2.9f, -1.8f, 0f}, {54.0f, 2.9f, 1.8f, 0f}, {24.75f, 12.47f, 0.0f, 0f}, {49.5f, 4.06f, 0.0f, 0f}},
                new float[][]{}, 5.04f));
        put("mercenary_rhib", new Geo(4.0f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{0.0f, 1.2f, 0.0f}, {2.6f, 1.2f, 0.0f}, {-1.4f, 1.2f, -0.7f}, {-1.4f, 1.2f, 0.7f}, {-2.6f, 1.2f, 0.0f}},
                new float[][]{{3.9f, 1.9f, 0.0f, 0f}},
                new float[][]{}, 1.87f));
        put("mercenary_interceptor_boat", new Geo(5.0f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{0.6f, 1.6f, 0.0f}, {3.6f, 1.6f, 0.0f}, {-2.4f, 1.6f, 0.0f}},
                new float[][]{{5.8f, 2.2f, 0.0f, 0f}, {-3.0f, 2.0f, -0.3f, 0f}, {-3.0f, 2.0f, 0.3f, 0f}},
                new float[][]{}, 1.8f));
        put("mercenary_explosive_usv", new Geo(3.0f, 8.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-0.4f, 0.9f, 0.0f}},
                new float[][]{},
                new float[][]{}, 0.9f));
        put("mesa_locomotive", new Geo(6.825f, 7.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-5.07f, 1.05f, -0.9f}},
                new float[][]{},
                new float[][]{}, 1.6f));
        put("mesa_wagon", new Geo(5.8f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-5.655f, 1.05f, -0.9f}, {-5.655f, 1.05f, 0.9f}, {-3.625f, 1.05f, -0.9f}, {-3.625f, 1.05f, 0.9f}, {-2.465f, 1.05f, -0.9f}, {-2.465f, 1.05f, 0.9f}, {2.465f, 1.05f, -0.9f}, {2.465f, 1.05f, 0.9f}, {3.625f, 1.05f, -0.9f}, {3.625f, 1.05f, 0.9f}, {5.655f, 1.05f, -0.9f}, {5.655f, 1.05f, 0.9f}},
                new float[][]{},
                new float[][]{}, 1.6f));
        put("mesa_tank", new Geo(5.25f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{},
                new float[][]{},
                new float[][]{}, 1.45f));
        put("mesa_container", new Geo(5.25f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{},
                new float[][]{},
                new float[][]{}, 1.45f));
        put("mesa_armored", new Geo(5.25f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{},
                new float[][]{},
                new float[][]{}, 1.45f));
        put("tgv_power_car", new Geo(8.0f, 6.5f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{4.6f, 0.99f, -0.546f}},
                new float[][]{},
                new float[][]{}, 1.474f));
        put("tgv_coach", new Geo(6.545f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-6.732f, 0.9f, -0.702f}, {-6.732f, 0.9f, 0.702f}, {-4.488f, 0.9f, -0.702f}, {-4.488f, 0.9f, 0.702f}, {4.488f, 0.9f, -0.702f}, {4.488f, 0.9f, 0.702f}, {6.732f, 0.9f, -0.702f}, {6.732f, 0.9f, 0.702f}},
                new float[][]{},
                new float[][]{}, 1.466f));
        put("tgv_bar_coach", new Geo(6.545f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-7.106f, 0.9f, -0.858f}, {-7.106f, 0.9f, 0.858f}, {7.106f, 0.9f, -0.858f}, {7.106f, 0.9f, 0.858f}, {-2.805f, 0.9f, -0.858f}, {-2.805f, 0.9f, 0.858f}, {2.805f, 0.9f, -0.858f}, {2.805f, 0.9f, 0.858f}},
                new float[][]{},
                new float[][]{}, 1.466f));
        put("monorail_car", new Geo(4.2f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-3.64f, 0.2f, -0.9f}, {-3.64f, 0.2f, 0.9f}, {-2.24f, 0.2f, -0.9f}, {-2.24f, 0.2f, 0.9f}, {2.24f, 0.2f, -0.9f}, {2.24f, 0.2f, 0.9f}, {3.64f, 0.2f, -0.9f}, {3.64f, 0.2f, 0.9f}},
                new float[][]{},
                new float[][]{}, 1.62f));
        put("monorail_head", new Geo(4.2f, 8.0f, null, null, null, null, null,
                new float[][]{},
                new float[][]{{-3.64f, 0.2f, -0.9f}, {-3.64f, 0.2f, 0.9f}, {-2.24f, 0.2f, -0.9f}, {-2.24f, 0.2f, 0.9f}, {1.68f, 0.2f, -0.9f}, {1.68f, 0.2f, 0.9f}},
                new float[][]{},
                new float[][]{}, 1.62f));
    }

    private MilGeometry() {}
}
