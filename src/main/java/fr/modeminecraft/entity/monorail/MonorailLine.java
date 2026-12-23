package fr.modeminecraft.entity.monorail;

/**
 * Boucle du monorail de la métropole : un carré de 192 blocs de côté aux angles arrondis (comme la poutre), parcouru
 * dans le sens des aiguilles d'une montre, avec un arrêt au milieu de chaque côté. L'horaire ne dépend que de l'heure du
 * monde : la rame est au même endroit sur le serveur et chez chaque joueur, sans rien à sauvegarder.
 */
public final class MonorailLine {
    private MonorailLine() {}

    /** Demi-côté de la boucle, rayon des virages. */
    public static final double H = 96, R = 8;
    private static final double STRAIGHT = H - R, ARC = Math.PI * R / 2;
    /** Longueur d'une station à la suivante. */
    public static final double SIDE = 2 * STRAIGHT + ARC;
    /** Durée d'une étape (arrêt compris), durée de l'arrêt, en ticks. */
    public static final int LEG = 600, DWELL = 160, MOVE = LEG - DWELL;
    private static final double ACCEL = 0.008;
    private static final double CRUISE = (ACCEL * MOVE - Math.sqrt(ACCEL * ACCEL * MOVE * MOVE - 4 * ACCEL * SIDE)) / 2;

    private static double travelled(double t) {
        double ta = CRUISE / ACCEL;
        if (t < ta) {
            return ACCEL * t * t / 2;
        }
        if (t < MOVE - ta) {
            return CRUISE * ta / 2 + CRUISE * (t - ta);
        }
        return SIDE - ACCEL * (MOVE - t) * (MOVE - t) / 2;
    }

    /** Abscisse du milieu de la rame à l'instant `time` (en ticks). */
    public static double position(double time) {
        double cycle = time % (LEG * 4.0);
        int leg = (int) (cycle / LEG);
        double phase = cycle - leg * LEG;
        return leg * SIDE + (phase < DWELL ? 0 : travelled(phase - DWELL));
    }

    public static double speed(double time) {
        double phase = time % LEG - DWELL, ta = CRUISE / ACCEL;
        return phase <= 0 ? 0 : Math.min(CRUISE, ACCEL * Math.min(phase, MOVE - phase));
    }

    /** Ouverture des portes : 0 fermées, 1 ouvertes (une seconde pour coulisser, seulement à l'arrêt). */
    public static float doors(double time) {
        double phase = time % LEG;
        double open = Math.min((phase - 10) / 20, (DWELL - 10 - phase) / 20);
        return (float) Math.max(0, Math.min(1, open));
    }

    /** Point de la voie à l'abscisse `s`, relatif au centre de la boucle : {x, z}. s = 0 : milieu du côté nord. */
    public static double[] point(double s) {
        double total = 4 * SIDE;
        s = ((s % total) + total) % total;
        int side = (int) (s / SIDE);
        double u = s - side * SIDE, x, z;
        if (u <= STRAIGHT) {
            x = u;
            z = -H;
        } else if (u <= STRAIGHT + ARC) {
            double a = (u - STRAIGHT) / R;
            x = STRAIGHT + R * Math.sin(a);
            z = -H + R - R * Math.cos(a);
        } else {
            x = H;
            z = -STRAIGHT + (u - STRAIGHT - ARC);
        }
        for (int i = 0; i < side; i++) {                    // quart de tour : nord -> est -> sud -> ouest
            double t = x;
            x = -z;
            z = t;
        }
        return new double[]{x, z};
    }

    /** Côté (0 nord, 1 est, 2 sud, 3 ouest) de la station la plus proche de l'abscisse `s`. */
    public static int station(double s) {
        return Math.floorMod((int) Math.round(s / SIDE), 4);
    }
}
