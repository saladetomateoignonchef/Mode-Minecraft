package fr.modeminecraft.world.moon;

/**
 * Le relief lunaire, fonction pure de (x, z) : mers de basalte doucement ondulées, hauts plateaux arrondis de +60 à
 * +100 blocs, cratères de toutes tailles (rebord surélevé, fond plat, pic central pour les grands) et rilles sinueuses.
 */
public final class MoonTerrain {
    public static final int SEA_LEVEL_HEIGHT = 64;
    /** Rayon de la zone d'alunissage, plane, autour de l'origine. */
    public static final int LANDING_RADIUS = 110;

    /** Une colonne : hauteur (avec fraction, pour les couches de poussière) et nature du terrain. */
    public record Column(double height, boolean highland, boolean rim, boolean darkFloor, boolean rille) {}

    private final long seed;

    public MoonTerrain(long seed) {
        this.seed = seed;
    }

    public Column column(int x, int z) {
        double dist = Math.sqrt((double) x * x + (double) z * z);
        double landing = smooth((dist - LANDING_RADIUS) / 130);
        double h = SEA_LEVEL_HEIGHT + (fbm(x / 170.0, z / 170.0, 1, 4) - 0.5) * 9 + (fbm(x / 38.0, z / 38.0, 2, 2) - 0.5) * 1.6;
        double hm = smooth((fbm(x / 620.0, z / 620.0, 3, 3) - 0.52) / 0.2) * landing;
        if (hm > 0) {
            h += hm * (48 + 90 * Math.max(0, fbm(x / 230.0, z / 230.0, 4, 4) - 0.28));
        }
        boolean rim = false, dark = false;

        // grands cratères : 25 à 90 blocs de diamètre
        final int big = 190;
        int gx = Math.floorDiv(x, big), gz = Math.floorDiv(z, big);
        for (int i = gx - 1; i <= gx + 1; i++) {
            for (int j = gz - 1; j <= gz + 1; j++) {
                if (rand(i, j, 10) > (hm > 0.4 ? 0.75 : 0.5)) {
                    continue;
                }
                double u = rand(i, j, 11);
                double r = 12.5 + 32 * u * u;
                double cx = (i + 0.15 + 0.7 * rand(i, j, 12)) * big, cz = (j + 0.15 + 0.7 * rand(i, j, 13)) * big;
                if (Math.hypot(cx, cz) < r * 1.6 + LANDING_RADIUS) {
                    continue;
                }
                double wobble = 1 + 0.07 * (fbm(x / 17.0, z / 17.0, 14, 2) - 0.5) * 2;
                double t = Math.hypot(x - cx, z - cz) / r * wobble;
                if (t >= 2.2) {
                    continue;
                }
                double depth = r * (r > 28 ? 0.26 : 0.32), lip = r * 0.11;
                double e = (t - 1) / (t > 1 ? 0.42 : 0.2);
                h += lip * Math.exp(-e * e);
                if (t < 1) {
                    h -= depth * (1 - smooth((t - 0.38) / 0.62));
                    if (r > 28) {
                        h += depth * 0.62 * Math.exp(-(t / 0.15) * (t / 0.15));       // pic central rocheux
                    }
                    if (t < 0.45 && rand(i, j, 15) < 0.45) {
                        dark = true;                                                 // fond sombre : ilménite, hélium-3
                    }
                }
                rim |= t > 0.82 && t < 1.22;
            }
        }

        // petits cratères doux : 4 à 15 blocs de diamètre
        final int small = 34;
        int sx = Math.floorDiv(x, small), sz = Math.floorDiv(z, small);
        for (int i = sx - 1; i <= sx + 1; i++) {
            for (int j = sz - 1; j <= sz + 1; j++) {
                if (rand(i, j, 20) > 0.42) {
                    continue;
                }
                double u = rand(i, j, 21);
                double r = 2 + 5.5 * u * u;
                double cx = (i + rand(i, j, 22)) * small, cz = (j + rand(i, j, 23)) * small;
                if (Math.hypot(cx, cz) < 14) {
                    continue;
                }
                double t = Math.hypot(x - cx, z - cz) / r;
                if (t >= 1.9) {
                    continue;
                }
                double e = (t - 1) / 0.3;
                h += r * 0.11 * Math.exp(-e * e);
                if (t < 1) {
                    h -= r * 0.34 * (1 - t * t);
                }
            }
        }

        // rilles : anciens tunnels de lave effondrés, en canyons sinueux dans les mers
        boolean rille = false;
        double mask = smooth((fbm(x / 900.0, z / 900.0, 30, 2) - 0.5) / 0.12) * (1 - hm) * landing;
        if (mask > 0) {
            double w = Math.abs(fbm(x / 360.0, z / 360.0, 31, 3) - 0.5);
            double k = smooth((0.014 - w) / 0.008) * mask;
            h -= 17 * k;
            rille = k > 0.85;
        }
        return new Column(Math.max(4, Math.min(235, h)), hm > 0.3, rim, dark, rille);
    }

    // ------------------------------------------------------------------ bruit

    private static double smooth(double t) {
        t = t < 0 ? 0 : Math.min(1, t);
        return t * t * (3 - 2 * t);
    }

    /** Nombre pseudo-aléatoire stable (0 à 1) pour une case et un usage. */
    public double rand(int x, int z, int salt) {
        long h = seed ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xC2B2AE3D27D4EB4FL) ^ (salt * 0x165667B19E3779F9L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h ^= h >>> 31;
        return (h >>> 11) * 0x1.0p-53;
    }

    private double value(double x, double z, int salt) {
        int xi = (int) Math.floor(x), zi = (int) Math.floor(z);
        double tx = smooth(x - xi), tz = smooth(z - zi);
        double a = rand(xi, zi, salt) + (rand(xi + 1, zi, salt) - rand(xi, zi, salt)) * tx;
        double b = rand(xi, zi + 1, salt) + (rand(xi + 1, zi + 1, salt) - rand(xi, zi + 1, salt)) * tx;
        return a + (b - a) * tz;
    }

    public double fbm(double x, double z, int salt, int octaves) {
        double total = 0, amp = 1, norm = 0;
        for (int o = 0; o < octaves; o++) {
            total += amp * value(x + o * 17.3, z + o * 9.1, salt * 31 + o);
            norm += amp;
            amp *= 0.5;
            x *= 2;
            z *= 2;
        }
        return total / norm;
    }
}
