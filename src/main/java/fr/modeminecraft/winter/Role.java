package fr.modeminecraft.winter;

import java.util.Locale;

/** Les personnes du programme spatial : militaires et blouses blanches. */
public enum Role {
    OFFICER, DIRECTOR, ENGINEER, CHEMIST, BIOLOGIST, PHYSICIST, TECHNICIAN, OPERATOR;

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static Role of(int i) {
        return values()[Math.floorMod(i, values().length)];
    }
}
