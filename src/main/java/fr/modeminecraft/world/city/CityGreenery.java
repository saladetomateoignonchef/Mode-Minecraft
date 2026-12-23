package fr.modeminecraft.world.city;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;

/**
 * Pas d'arbre naturel dans les villes de la carte ni au ras de leur enceinte : ceux des chunks voisins, posés après les
 * bâtiments, débordaient sur les toits, les routes et les pistes. Chaque ville plante ses propres arbres.
 */
public final class CityGreenery {
    private static final int MARGIN = 10;                                   // rayon d'une grosse couronne

    private CityGreenery() {}

    public static boolean keepClear(WorldGenLevel level, ChunkGenerator generator, BlockPos pos) {
        CityPlanner.Env env = new CityPlanner.Env(level.getSeed(), generator, level.getLevel().getChunkSource().randomState(),
                level.getLevel(), level.registryAccess());
        if (!CityPlanner.mapped(env)) {
            return false;
        }
        for (CityPlanner.City city : CityPlanner.mapCities(env)) {
            if (city.variant().equals("stilts")) {
                continue;                                                   // le village est bâti dans la mangrove
            }
            if (city.contains(pos.getX(), pos.getZ(), MARGIN)) {
                return true;
            }
            if (city.variant().equals("cartel")) {                          // trouée dans la jungle aux deux bouts de la piste
                int z0 = (city.center().z + 3) * 16;
                if (pos.getZ() >= z0 - MARGIN && pos.getZ() <= z0 + 15 + MARGIN && city.contains(pos.getX(), city.middleZ(), 96)) {
                    return true;
                }
            }
        }
        return false;
    }
}
