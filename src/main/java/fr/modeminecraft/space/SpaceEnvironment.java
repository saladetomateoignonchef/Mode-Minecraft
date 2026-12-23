package fr.modeminecraft.space;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Le milieu où l'on se trouve : air respirable ou vide, et température ressentie. */
public final class SpaceEnvironment {
    /** Vrai dans le vide (la Lune, voir le lot suivant). */
    public static boolean airless(Level level) {
        return level.dimension() == fr.modeminecraft.world.moon.MoonPhysics.MOON;
    }

    /** Température extérieure en °C, pour l'affichage du casque. */
    public static int temperature(Level level, BlockPos pos) {
        if (airless(level)) {
            boolean sun = level.canSeeSky(pos) && level.getDayTime() % 24000 < 12500;
            return sun ? 118 : -170;
        }
        float base = level.getBiome(pos).value().getBaseTemperature();
        float night = level.isNight() ? -6 : 0;
        return Math.round(base * 22 - 4 + night - Math.max(0, pos.getY() - 80) * 0.12f);
    }

    private SpaceEnvironment() {}
}
