package fr.modeminecraft.supercar;

/** Les six supercars à l'échelle 1:1 : trois électriques et trois thermiques, chacune avec sa mécanique. */
public enum CarModel {
    //            id                 élec  long.  larg.  haut.  km/h  0-100  batterie portes            turbo
    CYBER_ROADSTER("cyber_roadster_ev", true, 4.62f, 2.05f, 1.20f, 260, 1.8f, 85, Doors.SCISSOR_72, false),
    STEALTH_HYPER("stealth_hyper_ev", true, 4.75f, 2.12f, 1.14f, 330, 2.0f, 115, Doors.BUTTERFLY, false),
    LMDH_PROTO("lmdh_proto_ev", true, 4.95f, 2.20f, 1.08f, 355, 2.1f, 100, Doors.SCISSOR_90, false),
    ROSSO_GT3("rosso_gt3_v8", false, 4.60f, 2.08f, 1.16f, 320, 3.0f, 0, Doors.BUTTERFLY, true),
    TORO_SV("toro_sv_v12", false, 4.90f, 2.16f, 1.14f, 350, 2.8f, 0, Doors.SCISSOR_90, false),
    AERO_SPIDER("aero_spider_v8", false, 4.55f, 2.10f, 1.17f, 335, 2.9f, 0, Doors.BUTTERFLY, true);

    public enum Doors { SCISSOR_72, SCISSOR_90, BUTTERFLY }

    /** Réservoir des thermiques, en litres. */
    public static final float TANK = 75;

    public final String id;
    public final boolean electric, turbo;
    public final float length, width, height, zeroToHundred, battery;
    public final int kmh;
    public final Doors doors;

    CarModel(String id, boolean electric, float length, float width, float height, int kmh, float zeroToHundred, float battery,
             Doors doors, boolean turbo) {
        this.id = id;
        this.electric = electric;
        this.length = length;
        this.width = width;
        this.height = height;
        this.kmh = kmh;
        this.zeroToHundred = zeroToHundred;
        this.battery = battery;
        this.doors = doors;
        this.turbo = turbo;
    }

    /** Vitesse maximale en blocs par tick (1 bloc = 1 m : km/h / 72). */
    public float maxSpeed() {
        return kmh / 72f;
    }

    /** Couple au démarrage en blocs par tick², réglé pour tenir le 0 à 100 km/h annoncé. */
    public float acceleration() {
        return 100f / 72f / (zeroToHundred * 20f) * 1.12f;
    }

    public boolean softTop() {
        return this == CYBER_ROADSTER;
    }

    /** Propulsion : peut dériver quand l'antipatinage est coupé. */
    public boolean rearDrive() {
        return this == AERO_SPIDER || this == ROSSO_GT3;
    }

    public float redline() {
        return this == TORO_SV ? 8800 : 8500;
    }

    public static CarModel of(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
