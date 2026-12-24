package fr.modeminecraft.client.supercar;

import fr.modeminecraft.supercar.CarModel;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * Carrosseries sculptées : chaque supercar est définie par des couples transversaux (largeur, ceinture de caisse, capot,
 * plancher) lissés en courbes, avec passages de roue, habitacle, ouvrants, ailerons, roues et intérieur séparés.
 * Repère : x = droite, y = haut, z = avant (en blocs, donc en mètres).
 */
final class CarGeometry {
    enum Group { BODY, DOOR_L, DOOR_R, HOOD, REAR, ROOF, WING, STEERING, WHEEL, CALIPER }

    /** Matière : la couleur et la texture sont choisies au rendu. */
    enum Mat { PAINT, ACCENT, CARBON, DARK, METAL, TRIM, LEATHER, STITCH, ENGINE, CALIPER, GLASS, HEAD, DRL, TAIL, IND_L, IND_R, REVERSE, SCREEN, DECAL, LETTER }

    record Quad(Vector3f a, Vector3f b, Vector3f c, Vector3f d, Vector3f n, Mat mat, float u0, float v0, float u1, float v1) {}

    /** Pivots des pièces mobiles. */
    Vector3f wingPivot, steeringPivot;
    float wheelRadius, track, frontAxle, rearAxle;
    final Map<Group, List<Quad>> groups = new EnumMap<>(Group.class);

    private final CarModel model;
    private final float[][] stations;                     // s, demi-largeur, ceinture, capot, plancher
    /** Habitacle : bas de pare-brise, haut de pare-brise, fin de pavillon, bas de lunette (en s, de -1 à 1). */
    private final float cabFront, roofFront, roofRear, cabRear;
    private final float roofWidth;

    private CarGeometry(CarModel m) {
        this.model = m;
        for (Group g : Group.values()) {
            groups.put(g, new ArrayList<>());
        }
        float h = m.height;
        switch (m) {
            case CYBER_ROADSTER -> {
                stations = new float[][]{{-1, 0.86f, 0.70f, 0.72f, 0.30f}, {-0.88f, 0.98f, 0.82f, 0.80f, 0.18f}, {-0.6f, 1.0f, 0.86f, 0.84f, 0.12f},
                        {-0.2f, 0.93f, 0.74f, 0.74f, 0.12f}, {0.25f, 0.94f, 0.72f, 0.74f, 0.12f}, {0.62f, 1.0f, 0.74f, 0.62f, 0.12f},
                        {0.88f, 0.90f, 0.58f, 0.48f, 0.13f}, {1, 0.62f, 0.40f, 0.34f, 0.16f}};
                cabFront = 0.27f;
                roofFront = 0.03f;
                roofRear = -0.22f;
                cabRear = -0.46f;
                roofWidth = 0.55f;
            }
            case STEALTH_HYPER -> {
                stations = new float[][]{{-1, 0.92f, 0.72f, 0.66f, 0.34f}, {-0.86f, 1.0f, 0.82f, 0.74f, 0.22f}, {-0.6f, 1.0f, 0.84f, 0.78f, 0.12f},
                        {-0.15f, 0.88f, 0.70f, 0.72f, 0.12f}, {0.25f, 0.90f, 0.68f, 0.70f, 0.12f}, {0.6f, 1.0f, 0.76f, 0.54f, 0.12f},
                        {0.88f, 0.96f, 0.54f, 0.40f, 0.12f}, {1, 0.80f, 0.32f, 0.28f, 0.14f}};
                cabFront = 0.34f;
                roofFront = 0.08f;
                roofRear = -0.16f;
                cabRear = -0.44f;
                roofWidth = 0.48f;
            }
            case LMDH_PROTO -> {
                stations = new float[][]{{-1, 0.96f, 0.64f, 0.56f, 0.34f}, {-0.84f, 1.0f, 0.78f, 0.62f, 0.20f}, {-0.6f, 1.0f, 0.82f, 0.66f, 0.12f},
                        {-0.2f, 0.92f, 0.60f, 0.62f, 0.12f}, {0.25f, 0.92f, 0.58f, 0.62f, 0.12f}, {0.6f, 1.0f, 0.78f, 0.46f, 0.11f},
                        {0.86f, 1.0f, 0.62f, 0.30f, 0.10f}, {1, 0.92f, 0.24f, 0.20f, 0.10f}};
                cabFront = 0.36f;
                roofFront = 0.14f;
                roofRear = -0.06f;
                cabRear = -0.34f;
                roofWidth = 0.34f;
            }
            case ROSSO_GT3 -> {
                stations = new float[][]{{-1, 0.90f, 0.76f, 0.74f, 0.30f}, {-0.86f, 1.0f, 0.86f, 0.80f, 0.20f}, {-0.6f, 1.0f, 0.86f, 0.82f, 0.12f},
                        {-0.15f, 0.90f, 0.72f, 0.74f, 0.12f}, {0.25f, 0.92f, 0.70f, 0.72f, 0.12f}, {0.62f, 0.99f, 0.74f, 0.60f, 0.12f},
                        {0.88f, 0.92f, 0.58f, 0.46f, 0.12f}, {1, 0.70f, 0.36f, 0.32f, 0.15f}};
                cabFront = 0.30f;
                roofFront = 0.04f;
                roofRear = -0.18f;
                cabRear = -0.48f;
                roofWidth = 0.52f;
            }
            case TORO_SV -> {
                stations = new float[][]{{-1, 0.94f, 0.80f, 0.76f, 0.34f}, {-0.85f, 1.0f, 0.88f, 0.82f, 0.22f}, {-0.6f, 1.0f, 0.86f, 0.80f, 0.12f},
                        {-0.2f, 0.88f, 0.70f, 0.72f, 0.12f}, {0.3f, 0.92f, 0.66f, 0.66f, 0.12f}, {0.62f, 0.98f, 0.70f, 0.52f, 0.12f},
                        {0.9f, 0.92f, 0.50f, 0.36f, 0.11f}, {1, 0.84f, 0.26f, 0.22f, 0.12f}};
                cabFront = 0.36f;
                roofFront = 0.06f;
                roofRear = -0.2f;
                cabRear = -0.5f;
                roofWidth = 0.55f;
            }
            default -> {
                stations = new float[][]{{-1, 0.86f, 0.66f, 0.64f, 0.34f}, {-0.86f, 0.97f, 0.78f, 0.74f, 0.22f}, {-0.6f, 1.0f, 0.84f, 0.80f, 0.12f},
                        {-0.15f, 0.90f, 0.70f, 0.72f, 0.12f}, {0.25f, 0.92f, 0.72f, 0.70f, 0.12f}, {0.62f, 1.0f, 0.76f, 0.56f, 0.12f},
                        {0.88f, 0.90f, 0.56f, 0.40f, 0.12f}, {1, 0.60f, 0.34f, 0.30f, 0.15f}};
                cabFront = 0.32f;
                roofFront = 0.02f;
                roofRear = -0.16f;
                cabRear = -0.46f;
                roofWidth = 0.46f;
            }
        }
        wheelRadius = 0.36f;
        track = m.width / 2 - 0.22f;
        frontAxle = m.length / 2 - 0.92f;
        rearAxle = -m.length / 2 + 0.95f;
        body();
        greenhouse(h);
        details();
        interior();
        wheel();
    }

    /** Charnière des portières : au pied du pare-brise, à la ceinture de caisse. */
    Vector3f doorHinge(int side) {
        return surface(doorFront(), 4.6f, 0, side);
    }

    Vector3f hoodPivot() {
        return new Vector3f(0, spline(cabFront, 3), z(cabFront));
    }

    Vector3f rearPivot() {
        return new Vector3f(0, spline(cabRear, 3), z(cabRear));
    }

    static CarGeometry of(CarModel m) {
        return CACHE.computeIfAbsent(m, CarGeometry::new);
    }

    private static final Map<CarModel, CarGeometry> CACHE = new EnumMap<>(CarModel.class);

    // ------------------------------------------------------------------ profils
    private float half() {
        return model.width / 2 - 0.02f;
    }

    float z(float s) {
        return s * model.length / 2;
    }

    /** Interpolation de Catmull-Rom d'une colonne des couples. */
    private float spline(float s, int col) {
        int n = stations.length;
        int i = 0;
        while (i < n - 2 && s > stations[i + 1][0]) {
            i++;
        }
        float[] p1 = stations[i], p2 = stations[i + 1], p0 = stations[Math.max(0, i - 1)], p3 = stations[Math.min(n - 1, i + 2)];
        float t = Math.max(0, Math.min(1, (s - p1[0]) / (p2[0] - p1[0])));
        float m1 = (p2[col] - p0[col]) / 2, m2 = (p3[col] - p1[col]) / 2;
        float t2 = t * t, t3 = t2 * t;
        return (2 * t3 - 3 * t2 + 1) * p1[col] + (t3 - 2 * t2 + t) * m1 + (-2 * t3 + 3 * t2) * p2[col] + (t3 - t2) * m2;
    }

    private boolean cockpit(float s) {
        return s > cabRear + 0.001f && s < cabFront - 0.001f;
    }

    /** Couple transversal du côté droit en s : 8 points (demi-largeur, hauteur), du milieu du plancher au milieu du dessus. */
    private float[][] section(float s) {
        float hw = spline(s, 1) * half(), yb = spline(s, 2), yc = spline(s, 3), y0 = spline(s, 4);
        float[][] p = {
                {0, y0}, {hw * 0.86f, y0}, {hw * 0.97f, y0 + 0.07f}, {hw, y0 + (yb - y0) * 0.45f},
                {hw * 0.965f, y0 + (yb - y0) * 0.83f}, {hw * 0.87f, yb}, {hw * 0.54f, yb + (yc - yb) * 0.75f}, {0, yc}};
        float z = z(s), arch = wheelRadius + 0.07f;
        for (float axle : new float[]{frontAxle, rearAxle}) {
            float dz = z - axle;
            if (Math.abs(dz) < arch) {
                float top = wheelRadius + (float) Math.sqrt(arch * arch - dz * dz);
                p[1][0] = hw - 0.40f;
                p[2] = new float[]{hw * 0.985f, Math.max(p[2][1], top)};
                p[3][1] = Math.max(p[3][1], top + 0.05f);
                p[4][1] = Math.max(p[4][1], top + 0.09f);
                p[5][1] = Math.max(p[5][1], top + 0.11f);
            }
        }
        if (cockpit(s)) {
            float floor = y0 + 0.08f, sill = p[5][1];
            p[5] = new float[]{p[5][0], sill};
            p[6] = new float[]{hw * 0.74f, sill - 0.03f};
            p[7] = new float[]{hw * 0.72f, floor};
        }
        return p;
    }

    /** Point du flanc droit (t de 0 à 7 le long du couple), décollé de `lift` vers l'extérieur. */
    Vector3f surface(float s, float t, float lift, int side) {
        float[][] p = section(s);
        int i = Math.min(6, (int) t);
        float f = t - i;
        float r = p[i][0] + (p[i + 1][0] - p[i][0]) * f, y = p[i][1] + (p[i + 1][1] - p[i][1]) * f;
        float dr = p[i + 1][0] - p[i][0], dy = p[i + 1][1] - p[i][1];
        float len = (float) Math.sqrt(dr * dr + dy * dy) + 1e-6f;
        return new Vector3f(side * (r + dy / len * lift), y - dr / len * lift, z(s));
    }

    // ------------------------------------------------------------------ outils
    private void quad(Group g, Mat mat, Vector3f a, Vector3f b, Vector3f c, Vector3f d, float u0, float v0, float u1, float v1) {
        Vector3f n = new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if (n.lengthSquared() < 1e-12f) {
            return;
        }
        n.normalize();
        // la normale regarde vers l'extérieur de la voiture
        Vector3f mid = new Vector3f(a).add(b).add(c).add(d).mul(0.25f);
        Vector3f out = new Vector3f(mid.x, mid.y - 0.55f, mid.z * 0.25f);
        if (n.dot(out) < 0) {
            n.negate();
        }
        groups.get(g).add(new Quad(a, b, c, d, n, mat, u0, v0, u1, v1));
    }

    private void quad(Group g, Mat mat, Vector3f a, Vector3f b, Vector3f c, Vector3f d) {
        quad(g, mat, a, b, c, d, a.z * 0.6f, a.y * 0.6f, c.z * 0.6f, c.y * 0.6f);
    }

    private static Vector3f v(float x, float y, float z) {
        return new Vector3f(x, y, z);
    }

    private void box(Group g, Mat mat, float x0, float y0, float z0, float x1, float y1, float z1) {
        quad(g, mat, v(x0, y1, z0), v(x1, y1, z0), v(x1, y1, z1), v(x0, y1, z1), x0, z0, x1, z1);
        quad(g, mat, v(x0, y0, z0), v(x1, y0, z0), v(x1, y0, z1), v(x0, y0, z1), x0, z0, x1, z1);
        quad(g, mat, v(x0, y0, z0), v(x1, y0, z0), v(x1, y1, z0), v(x0, y1, z0), x0, y0, x1, y1);
        quad(g, mat, v(x0, y0, z1), v(x1, y0, z1), v(x1, y1, z1), v(x0, y1, z1), x0, y0, x1, y1);
        quad(g, mat, v(x0, y0, z0), v(x0, y0, z1), v(x0, y1, z1), v(x0, y1, z0), z0, y0, z1, y1);
        quad(g, mat, v(x1, y0, z0), v(x1, y0, z1), v(x1, y1, z1), v(x1, y1, z0), z0, y0, z1, y1);
    }

    private void tube(Group g, Mat mat, Vector3f from, Vector3f to, float radius, int sides) {
        Vector3f axis = new Vector3f(to).sub(from).normalize();
        Vector3f p = new Vector3f(axis).cross(Math.abs(axis.y) > 0.9f ? v(1, 0, 0) : v(0, 1, 0)).normalize();
        Vector3f q = new Vector3f(axis).cross(p).normalize();
        for (int i = 0; i < sides; i++) {
            double a0 = i * Math.PI * 2 / sides, a1 = (i + 1) * Math.PI * 2 / sides;
            Vector3f n0 = new Vector3f(p).mul((float) Math.cos(a0)).add(new Vector3f(q).mul((float) Math.sin(a0)));
            Vector3f n1 = new Vector3f(p).mul((float) Math.cos(a1)).add(new Vector3f(q).mul((float) Math.sin(a1)));
            Vector3f a = new Vector3f(from).add(new Vector3f(n0).mul(radius)), b = new Vector3f(from).add(new Vector3f(n1).mul(radius));
            Vector3f c = new Vector3f(to).add(new Vector3f(n1).mul(radius)), d = new Vector3f(to).add(new Vector3f(n0).mul(radius));
            groups.get(g).add(new Quad(a, b, c, d, new Vector3f(n0).add(n1).normalize(), mat, 0, 0, 0.3f, 0.3f));
        }
    }

    /** Bande posée sur la surface, entre deux couples et deux hauteurs du couple, des deux côtés ou d'un seul. */
    private void patch(Group g, Mat mat, float s0, float s1, float t0, float t1, float lift, int side) {
        int n = Math.max(1, (int) (Math.abs(s1 - s0) / 0.06f));
        for (int k = 0; k < n; k++) {
            float a = s0 + (s1 - s0) * k / n, b = s0 + (s1 - s0) * (k + 1) / n;
            quad(g, mat, surface(a, t0, lift, side), surface(b, t0, lift, side), surface(b, t1, lift, side), surface(a, t1, lift, side));
        }
    }

    private void mirrored(Group g, Mat mat, float s0, float s1, float t0, float t1, float lift) {
        patch(g, mat, s0, s1, t0, t1, lift, 1);
        patch(g, mat, s0, s1, t0, t1, lift, -1);
    }

    // ------------------------------------------------------------------ carrosserie
    private float doorRear() {
        return cabRear + 0.14f;
    }

    private float doorFront() {
        return cabFront - 0.02f;
    }

    private Mat paint(float s) {
        return model == CarModel.LMDH_PROTO && s < -0.05f ? Mat.ACCENT : Mat.PAINT;
    }

    private void body() {
        List<Float> cuts = new ArrayList<>();
        for (float s = -1; s < 0.999f; s += 0.035f) {
            cuts.add(s);
        }
        cuts.add(1f);
        for (float s : new float[]{cabRear, cabFront, doorRear(), doorFront()}) {
            cuts.add(s - 0.0005f);
            cuts.add(s + 0.0005f);
        }
        java.util.Collections.sort(cuts);
        for (int k = 0; k + 1 < cuts.size(); k++) {
            float a = cuts.get(k), b = cuts.get(k + 1), mid = (a + b) / 2;
            float[][] pa = section(a), pb = section(b);
            boolean cab = cockpit(mid), door = mid > doorRear() && mid < doorFront();
            boolean well = Math.abs(z(mid) - frontAxle) < wheelRadius + 0.07f || Math.abs(z(mid) - rearAxle) < wheelRadius + 0.07f;
            for (int i = 0; i < 7; i++) {
                for (int side : new int[]{1, -1}) {
                    Group g = Group.BODY;
                    Mat mat = paint(mid);
                    if (i == 0) {
                        mat = Mat.CARBON;
                    } else if (i == 1) {
                        mat = well ? Mat.DARK : Mat.CARBON;
                    }
                    if (door && i >= 2 && i <= 4) {
                        g = side > 0 ? Group.DOOR_R : Group.DOOR_L;
                    }
                    if (cab && i >= 5) {
                        mat = i == 5 ? Mat.LEATHER : Mat.DARK;
                        if (door && i == 5) {
                            g = side > 0 ? Group.DOOR_R : Group.DOOR_L;
                        }
                    } else if (!cab && i >= 5) {
                        if (mid > cabFront && mid < 0.82f) {
                            g = Group.HOOD;
                        } else if (mid < cabRear && mid > -0.86f) {
                            g = Group.REAR;
                            if (!model.electric && i == 6) {
                                mat = Mat.GLASS;                          // capot moteur vitré
                            }
                        }
                    }
                    Vector3f q0 = v(side * pa[i][0], pa[i][1], z(a)), q1 = v(side * pb[i][0], pb[i][1], z(b));
                    Vector3f q2 = v(side * pb[i + 1][0], pb[i + 1][1], z(b)), q3 = v(side * pa[i + 1][0], pa[i + 1][1], z(a));
                    quad(g, mat, q0, q1, q2, q3);
                }
            }
        }
        // faces avant et arrière, cloisons de l'habitacle, fonds des coffres
        for (float s : new float[]{-1, 1}) {
            float[][] p = section(s);
            Vector3f c = v(0, (p[0][1] + p[7][1]) / 2, z(s));
            for (int i = 0; i < 7; i++) {
                for (int side : new int[]{1, -1}) {
                    quad(Group.BODY, s > 0 ? Mat.DARK : Mat.TRIM, c, v(side * p[i][0], p[i][1], z(s)), v(side * p[i + 1][0], p[i + 1][1], z(s)), c);
                }
            }
        }
        for (float s : new float[]{cabRear + 0.002f, cabFront - 0.002f}) {
            float[][] p = section(s);
            float y1 = spline(s, 3), floor = p[7][1], w = p[6][0];
            quad(Group.BODY, Mat.DARK, v(-w, floor, z(s)), v(w, floor, z(s)), v(w, y1, z(s)), v(-w, y1, z(s)));
        }
        float hood = (cabFront + 0.8f) / 2;
        box(Group.BODY, Mat.DARK, -0.45f, 0.3f, z(cabFront) + 0.05f, 0.45f, 0.32f, z(hood) + 0.3f);
        float rearMid = (cabRear - 0.86f) / 2;
        box(Group.BODY, Mat.DARK, -0.55f, 0.36f, z(-0.84f), 0.55f, 0.38f, z(cabRear) - 0.05f);
        if (!model.electric) {
            engine(z(rearMid));
        } else {
            box(Group.BODY, Mat.METAL, -0.5f, 0.38f, z(rearMid) - 0.3f, 0.5f, 0.46f, z(rearMid) + 0.3f);
            for (float x = -0.36f; x <= 0.36f; x += 0.24f) {
                box(Group.BODY, Mat.ENGINE, x - 0.07f, 0.46f, z(rearMid) - 0.18f, x + 0.07f, 0.5f, z(rearMid) + 0.18f);
            }
        }
    }

    /** V8 ou V12 sous la lunette arrière : culasses en V, collecteurs rouges et boîte à air. */
    private void engine(float z) {
        int cyl = model == CarModel.TORO_SV ? 6 : 4;
        box(Group.BODY, Mat.METAL, -0.26f, 0.36f, z - 0.42f, 0.26f, 0.52f, z + 0.42f);
        for (int side : new int[]{1, -1}) {
            box(Group.BODY, Mat.ENGINE, side * 0.14f, 0.5f, z - 0.38f, side * 0.36f, 0.60f, z + 0.38f);
            for (int i = 0; i < cyl; i++) {
                float at = z - 0.3f + 0.6f * i / (cyl - 1);
                tube(Group.BODY, model == CarModel.TORO_SV ? Mat.METAL : Mat.ENGINE, v(side * 0.24f, 0.6f, at), v(side * 0.05f, 0.68f, at), 0.035f, 6);
                tube(Group.BODY, Mat.METAL, v(side * 0.34f, 0.52f, at), v(side * 0.46f, 0.42f, at - 0.08f), 0.03f, 6);
            }
        }
        box(Group.BODY, Mat.CARBON, -0.09f, 0.62f, z - 0.34f, 0.09f, 0.70f, z + 0.34f);
    }

    // ------------------------------------------------------------------ pavillon vitré
    private void greenhouse(float h) {
        float yb = spline(cabFront, 3);
        float gb = section(cabFront + 0.02f)[5][0];
        float[] s = {cabRear, roofRear, (roofRear + roofFront) / 2, roofFront, cabFront};
        float[] bottom = {spline(cabRear, 2) - 0.02f, 0, 0, 0, 0};
        for (int i = 1; i < 4; i++) {
            bottom[i] = section(s[i])[5][1] - 0.01f;
        }
        bottom[4] = yb;
        float[] top = {spline(cabRear, 3), h - 0.04f, h, h - 0.05f, yb};
        float[] bw = {section(cabRear - 0.02f)[5][0] * 0.8f, gb * 0.97f, gb * 0.96f, gb * 0.97f, gb * 0.9f};
        float[] tw = {bw[0] * 0.9f, roofWidth * 0.95f, roofWidth, roofWidth * 0.95f, bw[4]};
        boolean softTop = model.softTop();
        for (int i = 0; i < 4; i++) {
            boolean roof = i == 1 || i == 2;
            for (int side : new int[]{1, -1}) {
                Vector3f a = v(side * bw[i], bottom[i], z(s[i])), b = v(side * bw[i + 1], bottom[i + 1], z(s[i + 1]));
                Vector3f c = v(side * tw[i + 1], top[i + 1], z(s[i + 1])), d = v(side * tw[i], top[i], z(s[i]));
                Group door = side > 0 ? Group.DOOR_R : Group.DOOR_L;
                quad(roof ? door : Group.BODY, Mat.GLASS, a, b, c, d);
                Group top0 = softTop ? Group.ROOF : Group.BODY;
                Mat cover = roof || i == 0 ? model == CarModel.AERO_SPIDER ? Mat.TRIM : softTop ? Mat.DARK : paint(s[i] + 0.01f) : Mat.GLASS;
                if (i == 0 && !softTop) {
                    cover = Mat.GLASS;                                    // lunette arrière
                }
                quad(top0, cover, d, c, v(0, top[i + 1] + 0.012f, z(s[i + 1])), v(0, top[i] + 0.012f, z(s[i])));
                // montants et arêtes du pavillon
                tube(roof && softTop ? Group.ROOF : Group.BODY, roof || i == 3 ? Mat.TRIM : paint(s[i] + 0.01f), d, c, 0.022f, 5);
            }
        }
        for (int side : new int[]{1, -1}) {                               // encadrement des vitres latérales
            tube(Group.BODY, Mat.TRIM, v(side * bw[1], bottom[1], z(s[1])), v(side * tw[1], top[1], z(s[1])), 0.02f, 5);
        }
    }

    // ------------------------------------------------------------------ détails de style
    private void details() {
        float hw = half();
        float nose = model.length / 2, tail = -model.length / 2;
        // lame avant, bas de caisse et diffuseur
        float splitter = model == CarModel.LMDH_PROTO ? 0.2f : 0.1f;
        box(Group.BODY, Mat.CARBON, -spline(0.96f, 1) * hw - 0.02f, spline(1, 4) - 0.05f, nose - 0.28f, spline(0.96f, 1) * hw + 0.02f,
                spline(1, 4) - 0.02f, nose + splitter * 0.5f);
        for (int side : new int[]{1, -1}) {
            box(Group.BODY, Mat.CARBON, side * (hw - 0.14f), 0.09f, rearAxle + 0.45f, side * (hw + 0.01f), 0.15f, frontAxle - 0.45f);
            tube(Group.BODY, Mat.CARBON, v(side * spline(0.97f, 1) * hw, 0.16f, nose - 0.2f), v(side * (spline(0.97f, 1) * hw + 0.1f), 0.3f, nose - 0.3f),
                    0.018f, 4);
        }
        for (float x = -0.6f; x <= 0.61f; x += 0.24f) {
            box(Group.BODY, Mat.CARBON, x - 0.012f, 0.12f, tail - 0.08f, x + 0.012f, spline(-1, 4) + 0.02f, tail + 0.45f);
        }
        // prises d'air noires : nez et flancs
        mirrored(Group.BODY, Mat.DARK, 0.9f, 0.995f, 1.9f, 3.2f, 0.008f);
        mirrored(Group.BODY, Mat.DARK, -0.42f, -0.28f, 2.6f, 4.4f, 0.008f);
        // phares : optiques et feux de jour
        float[] head = switch (model) {
            case CYBER_ROADSTER -> new float[]{0.80f, 0.93f, 4.5f, 5.3f};
            case STEALTH_HYPER -> new float[]{0.86f, 0.93f, 3.4f, 5.4f};
            case LMDH_PROTO -> new float[]{0.84f, 0.88f, 3.0f, 5.6f};
            case ROSSO_GT3 -> new float[]{0.78f, 0.93f, 4.6f, 5.3f};
            case TORO_SV -> new float[]{0.80f, 0.92f, 4.7f, 5.5f};
            default -> new float[]{0.82f, 0.90f, 4.4f, 5.6f};
        };
        mirrored(Group.BODY, Mat.HEAD, head[0], head[1], head[2], head[3], 0.012f);
        mirrored(Group.BODY, Mat.DRL, head[0], head[1] + 0.02f, head[2] - 0.22f, head[2], 0.016f);
        for (int side : new int[]{1, -1}) {
            patch(Group.BODY, side > 0 ? Mat.IND_R : Mat.IND_L, 0.93f, 0.965f, head[2], head[3], 0.014f, side);
            patch(Group.BODY, side > 0 ? Mat.IND_R : Mat.IND_L, -0.995f, -0.95f, 3.6f, 4.6f, 0.014f, side);
        }
        // feux arrière : bandeau ou signatures, stop et recul
        float ty = spline(-1, 2) - 0.1f, w = spline(-1, 1) * hw;
        boolean band = model == CarModel.CYBER_ROADSTER || model == CarModel.LMDH_PROTO || model == CarModel.STEALTH_HYPER;
        if (band) {
            box(Group.BODY, Mat.TAIL, -w * 0.86f, ty, tail - 0.012f, w * 0.86f, ty + 0.05f, tail + 0.01f);
        }
        for (int side : new int[]{1, -1}) {
            box(Group.BODY, Mat.TAIL, side * w * 0.52f, ty - 0.07f, tail - 0.014f, side * w * 0.88f, ty + (band ? 0 : 0.05f), tail + 0.01f);
            box(Group.BODY, Mat.REVERSE, side * w * 0.36f, ty - 0.07f, tail - 0.014f, side * w * 0.48f, ty - 0.03f, tail + 0.01f);
        }
        // rétroviseurs sur tiges de carbone
        for (int side : new int[]{1, -1}) {
            Vector3f base = surface(cabFront - 0.04f, 5, 0, side);
            Vector3f cap = v(side * (hw + 0.03f), base.y + 0.13f, base.z - 0.05f);
            Group g = side > 0 ? Group.DOOR_R : Group.DOOR_L;
            tube(g, Mat.CARBON, base, cap, 0.016f, 5);
            box(g, paint(cabFront - 0.05f), cap.x - 0.1f * side, cap.y - 0.04f, cap.z - 0.07f, cap.x + 0.05f * side, cap.y + 0.05f, cap.z + 0.05f);
        }
        exhausts(tail);
        wing(hw, tail);
        switch (model) {
            case STEALTH_HYPER -> {
                mirrored(Group.BODY, Mat.ACCENT, -0.55f, 0.55f, 1.1f, 1.9f, 0.01f);           // liseré rouge des jupes
                box(Group.BODY, Mat.ACCENT, -spline(0.96f, 1) * hw, spline(1, 4) - 0.02f, nose - 0.02f, spline(0.96f, 1) * hw,
                        spline(1, 4) + 0.005f, nose + 0.055f);
                mirrored(Group.HOOD, Mat.DARK, 0.52f, 0.72f, 5.7f, 6.5f, 0.01f);             // extracteurs du capot
                float roof = model.height;
                box(Group.BODY, Mat.CARBON, -0.11f, roof - 0.01f, z(roofRear) - 0.05f, 0.11f, roof + 0.09f, z(roofRear) + 0.35f);
                box(Group.BODY, Mat.DARK, -0.09f, roof + 0.01f, z(roofRear) + 0.35f, 0.09f, roof + 0.07f, z(roofRear) + 0.352f);
            }
            case LMDH_PROTO -> {
                float top = model.height;
                box(Group.BODY, Mat.ACCENT, -0.012f, 0.6f, z(-0.9f), 0.012f, top + 0.04f, z(roofRear));   // aileron dorsal
                mirrored(Group.BODY, Mat.DRL, 0.62f, 0.9f, 5.7f, 5.95f, 0.014f);             // lames verticales des ailes
            }
            case TORO_SV -> {
                for (int side : new int[]{1, -1}) {
                    decal(side, -0.74f, -0.52f, 2.9f, 4.4f, 0, 0, 0.5f, 0.5f);               // marquage SV
                }
                mirrored(Group.BODY, Mat.CARBON, -0.66f, -0.5f, 5.0f, 5.6f, 0.02f);           // écopes latérales
            }
            case AERO_SPIDER -> {
                for (int k = 0; k < 4; k++) {                                                // ouïes des ailes avant
                    mirrored(Group.BODY, Mat.CARBON, 0.5f + k * 0.045f, 0.522f + k * 0.045f, 5.1f, 5.85f, 0.012f);
                }
                mirrored(Group.BODY, Mat.DARK, 0.76f, 0.95f, 4.0f, 4.4f, 0.006f);             // orbites des phares
            }
            case ROSSO_GT3 -> {
                mirrored(Group.BODY, Mat.DARK, -0.34f, -0.2f, 4.3f, 5.0f, 0.012f);            // prises d'air triangulaires
                box(Group.BODY, Mat.CARBON, -0.5f, spline(1, 4) + 0.02f, nose - 0.04f, 0.5f, spline(1, 4) + 0.05f, nose + 0.03f);
            }
            default -> mirrored(Group.HOOD, Mat.DARK, 0.6f, 0.78f, 5.9f, 6.15f, 0.008f);      // nervures du capot
        }
    }

    private void decal(int side, float s0, float s1, float t0, float t1, float u0, float v0, float u1, float v1) {
        Vector3f a = surface(s0, t0, 0.014f, side), b = surface(s1, t0, 0.014f, side);
        Vector3f c = surface(s1, t1, 0.014f, side), d = surface(s0, t1, 0.014f, side);
        float left = side > 0 ? u0 : u1, right = side > 0 ? u1 : u0;
        quad(Group.BODY, Mat.DECAL, a, b, c, d, left, v1, right, v0);
    }

    private void exhausts(float tail) {
        if (model.electric) {
            return;
        }
        if (model == CarModel.TORO_SV) {
            tube(Group.BODY, Mat.METAL, v(0, 0.40f, tail + 0.1f), v(0, 0.40f, tail - 0.07f), 0.15f, 6);
            tube(Group.BODY, Mat.DARK, v(0, 0.40f, tail + 0.05f), v(0, 0.40f, tail - 0.075f), 0.12f, 6);
            return;
        }
        float[] x = model == CarModel.AERO_SPIDER ? new float[]{-0.3f, -0.1f, 0.1f, 0.3f} : new float[]{-0.14f, 0.14f};
        float y = model == CarModel.AERO_SPIDER ? 0.66f : 0.36f;
        for (float at : x) {
            float r = model == CarModel.AERO_SPIDER ? 0.065f : 0.09f;
            tube(Group.BODY, Mat.METAL, v(at, y, tail + 0.1f), v(at, y, tail - 0.07f), r, 10);
            tube(Group.BODY, Mat.DARK, v(at, y, tail + 0.05f), v(at, y, tail - 0.075f), r * 0.75f, 10);
        }
    }

    /** Aile à profil (dessus bombé) posée sur ses mâts, avec dérives. */
    private void airfoil(Group g, Mat mat, float span, float y, float z, float chord) {
        float[][] p = {{0, 0}, {0.2f, 0.035f}, {0.55f, 0.04f}, {1, 0.012f}, {1, 0}, {0.5f, -0.012f}};
        for (int i = 0; i < p.length; i++) {
            float[] a = p[i], b = p[(i + 1) % p.length];
            quad(g, mat, v(-span, y + a[1], z + chord / 2 - a[0] * chord), v(span, y + a[1], z + chord / 2 - a[0] * chord),
                    v(span, y + b[1], z + chord / 2 - b[0] * chord), v(-span, y + b[1], z + chord / 2 - b[0] * chord));
        }
    }

    private void wing(float hw, float tail) {
        float z = tail + 0.22f;
        float deck = spline(-0.88f, 3);
        switch (model) {
            case CYBER_ROADSTER -> {
                airfoil(Group.WING, Mat.PAINT, hw * 0.8f, deck + 0.03f, tail + 0.14f, 0.22f);
                wingPivot = v(0, deck + 0.03f, tail + 0.2f);
            }
            case AERO_SPIDER -> {
                airfoil(Group.WING, Mat.PAINT, hw * 0.78f, deck + 0.05f, z, 0.34f);
                wingPivot = v(0, deck + 0.05f, z + 0.1f);
                for (int side : new int[]{1, -1}) {
                    tube(Group.BODY, Mat.METAL, v(side * 0.5f, deck - 0.1f, z), v(side * 0.5f, deck + 0.02f, z), 0.025f, 6);
                }
            }
            default -> {
                float y = model == CarModel.LMDH_PROTO ? 1.02f : model == CarModel.TORO_SV ? 1.04f : 1.14f;
                float span = model == CarModel.LMDH_PROTO ? hw * 0.98f : hw * 0.86f;
                Mat mat = model == CarModel.TORO_SV ? Mat.TRIM : Mat.CARBON;
                airfoil(Group.WING, mat, span, y, z, model == CarModel.LMDH_PROTO ? 0.46f : 0.34f);
                for (int side : new int[]{1, -1}) {
                    box(Group.WING, mat, side * span, y - 0.1f, z - 0.24f, side * (span + 0.02f), y + 0.09f, z + 0.22f);
                    if (model == CarModel.STEALTH_HYPER) {
                        Vector3f knee = v(side * 0.42f, y + 0.12f, z + 0.3f);              // mâts en col de cygne
                        tube(Group.BODY, Mat.CARBON, v(side * 0.42f, deck - 0.05f, z + 0.28f), knee, 0.022f, 6);
                        tube(Group.BODY, Mat.CARBON, knee, v(side * 0.42f, y + 0.035f, z + 0.02f), 0.022f, 6);
                    } else {
                        tube(Group.BODY, Mat.CARBON, v(side * 0.45f, deck - 0.08f, z + 0.14f), v(side * 0.45f, y, z), 0.028f, 6);
                    }
                }
                wingPivot = v(0, y, z);
            }
        }
    }

    // ------------------------------------------------------------------ habitacle
    private void interior() {
        float floor = spline(0, 4) + 0.08f;
        float eye = model.height - 0.25f;
        for (int side : new int[]{1, -1}) {                               // deux baquets
            float x = side * 0.4f;
            box(Group.BODY, Mat.LEATHER, x - 0.24f, floor, -0.5f, x + 0.24f, floor + 0.09f, 0.02f);
            box(Group.BODY, Mat.LEATHER, x - 0.23f, floor, -0.68f, x + 0.23f, eye - 0.2f, -0.52f);
            box(Group.BODY, Mat.LEATHER, x - 0.13f, eye - 0.2f, -0.68f, x + 0.13f, eye + 0.02f, -0.58f);
            for (float st : new float[]{-0.12f, 0.12f}) {
                box(Group.BODY, Mat.STITCH, x + st - 0.008f, floor + 0.1f, -0.52f, x + st + 0.008f, eye - 0.22f, -0.515f);
            }
        }
        float dashZ = z(cabFront) - 0.28f, dash = eye - 0.14f, w = 0.74f;
        box(Group.BODY, Mat.DARK, -w, dash - 0.14f, dashZ, w, dash, z(cabFront) - 0.02f);
        box(Group.BODY, Mat.CARBON, -0.11f, floor, -0.5f, 0.11f, floor + 0.22f, dashZ);
        box(Group.BODY, Mat.SCREEN, -0.55f, dash - 0.02f, dashZ - 0.006f, -0.25f, dash + 0.08f, dashZ);     // compteur numérique
        box(Group.BODY, Mat.SCREEN, -0.11f, dash - 0.2f, dashZ - 0.006f, 0.13f, dash - 0.04f, dashZ);        // écran central
        // volant à méplat, devant le conducteur (à gauche)
        float cx = -0.4f, cy = dash - 0.08f, cz = dashZ - 0.16f, r = 0.17f;
        steeringPivot = v(cx, cy, cz);
        int n = 16;
        for (int i = 0; i < n; i++) {
            float a0 = (float) (i * Math.PI * 2 / n), a1 = (float) ((i + 1) * Math.PI * 2 / n);
            Vector3f p = v(cx + (float) Math.cos(a0) * r, cy + Math.max(-r * 0.7f, (float) Math.sin(a0) * r), cz);
            Vector3f q = v(cx + (float) Math.cos(a1) * r, cy + Math.max(-r * 0.7f, (float) Math.sin(a1) * r), cz);
            tube(Group.STEERING, i == 4 || i == 3 ? Mat.STITCH : Mat.LEATHER, p, q, 0.022f, 6);
        }
        box(Group.STEERING, Mat.CARBON, cx - r, cy - 0.025f, cz - 0.01f, cx + r, cy + 0.025f, cz + 0.01f);
        box(Group.STEERING, Mat.METAL, cx - 0.19f, cy - 0.07f, cz + 0.015f, cx - 0.14f, cy + 0.07f, cz + 0.025f);   // palettes
        box(Group.STEERING, Mat.METAL, cx + 0.14f, cy - 0.07f, cz + 0.015f, cx + 0.19f, cy + 0.07f, cz + 0.025f);
        tube(Group.BODY, Mat.DARK, v(cx, cy, cz), v(cx, cy - 0.02f, dashZ), 0.03f, 6);
    }

    // ------------------------------------------------------------------ roue (centrée à l'origine, axe x, face extérieure en +x)
    private void wheel() {
        int n = 24;
        float r = wheelRadius, rim = r * 0.72f;
        float[][] profile = {{-0.14f, rim}, {-0.15f, r - 0.05f}, {-0.12f, r}, {0.12f, r}, {0.15f, r - 0.05f}, {0.14f, rim}};
        for (int i = 0; i < n; i++) {
            double a0 = i * Math.PI * 2 / n, a1 = (i + 1) * Math.PI * 2 / n;
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            for (int k = 0; k + 1 < profile.length; k++) {
                float[] p = profile[k], q = profile[k + 1];
                Vector3f a = v(p[0], p[1] * s0, p[1] * c0), b = v(p[0], p[1] * s1, p[1] * c1);
                Vector3f c = v(q[0], q[1] * s1, q[1] * c1), d = v(q[0], q[1] * s0, q[1] * c0);
                Vector3f nn = k == 0 ? v(-1, 0, 0) : k == 4 ? v(1, 0, 0) : v(0, (s0 + s1) / 2, (c0 + c1) / 2).normalize();
                groups.get(Group.WHEEL).add(new Quad(a, b, c, d, nn, Mat.DARK, 0, 0, 0.2f, 0.2f));
            }
            // lèvre de jante et disque de frein percé
            ring(Group.WHEEL, Mat.METAL, 0.135f, rim, rim - 0.025f, c0, s0, c1, s1);
            ring(Group.WHEEL, Mat.DARK, -0.12f, rim, 0.05f, c0, s0, c1, s1);
            ring(Group.WHEEL, i % 3 == 0 ? Mat.DARK : Mat.TRIM, 0.0f, rim * 0.82f, rim * 0.4f, c0, s0, c1, s1);
            if (i % 2 == 0) {
                ring(Group.WHEEL, Mat.LETTER, 0.152f, r - 0.055f, r - 0.085f, c0, s0, c1, s1);
            }
        }
        int spokes = switch (model) {
            case CYBER_ROADSTER -> 10;
            case STEALTH_HYPER -> 7;
            case LMDH_PROTO -> 12;
            case ROSSO_GT3 -> 5;
            case TORO_SV -> 6;
            case AERO_SPIDER -> 10;
        };
        for (int i = 0; i < spokes; i++) {
            double a = i * Math.PI * 2 / spokes;
            for (double off : model == CarModel.ROSSO_GT3 ? new double[]{-0.16, 0.16} : new double[]{0}) {
                Vector3f hub = v(0.08f, (float) Math.sin(a) * 0.05f, (float) Math.cos(a) * 0.05f);
                Vector3f out = v(0.125f, (float) Math.sin(a + off) * (rim - 0.02f), (float) Math.cos(a + off) * (rim - 0.02f));
                Vector3f across = v(0, (float) Math.cos(a) * 0.022f, (float) -Math.sin(a) * 0.022f);
                groups.get(Group.WHEEL).add(new Quad(new Vector3f(hub).sub(across), new Vector3f(out).sub(across), new Vector3f(out).add(across),
                        new Vector3f(hub).add(across), v(1, 0, 0), Mat.METAL, 0, 0, 0.2f, 0.2f));
            }
        }
        tube(Group.WHEEL, Mat.METAL, v(0.04f, 0, 0), v(0.13f, 0, 0), 0.065f, 10);
        for (int i = 0; i < 10; i++) {
            double a0 = i * Math.PI * 2 / 10, a1 = (i + 1) * Math.PI * 2 / 10;
            ring(Group.WHEEL, Mat.ACCENT, 0.132f, 0.045f, 0.002f, (float) Math.cos(a0), (float) Math.sin(a0), (float) Math.cos(a1), (float) Math.sin(a1));
        }
        // étrier fixe derrière les branches, en haut vers l'arrière
        for (int i = 0; i < 5; i++) {
            double a0 = Math.toRadians(100 + i * 16), a1 = Math.toRadians(116 + i * 16);
            float c0 = (float) Math.cos(a0), s0 = (float) Math.sin(a0), c1 = (float) Math.cos(a1), s1 = (float) Math.sin(a1);
            ring(Group.CALIPER, Mat.CALIPER, 0.055f, rim * 0.92f, rim * 0.6f, c0, s0, c1, s1);
        }
    }

    private void ring(Group g, Mat mat, float x, float outer, float inner, float c0, float s0, float c1, float s1) {
        groups.get(g).add(new Quad(v(x, outer * s0, outer * c0), v(x, outer * s1, outer * c1), v(x, inner * s1, inner * c1),
                v(x, inner * s0, inner * c0), v(x < 0 ? -1 : 1, 0, 0), mat, c0 * 0.2f, s0 * 0.2f, c1 * 0.2f + 0.05f, s1 * 0.2f + 0.05f));
    }
}
