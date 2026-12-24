package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.supercar.CarModel;
import fr.modeminecraft.supercar.SupercarEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

/**
 * Concession de supercars (16 x 16) : pavillon vitré sous un toit éclairé, un modèle exposé sur un plateau tournant
 * illuminé, bureau de vente au fond et entrée dégagée sur la rue (au nord).
 */
final class Showroom {
    private Showroom() {}

    static void build(B b, double h) {
        b.ground(0, 0, 15, 15, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 9);
        b.fill(1, -1, 1, 14, -1, 14, Blocks.POLISHED_BLACKSTONE);
        for (int x = 1; x <= 14; x++) {
            for (int z = 1; z <= 14; z++) {
                boolean edge = x == 1 || x == 14 || z == 1 || z == 14;
                if (edge) {
                    boolean post = (x == 1 || x == 14) && (z == 1 || z == 14 || z == 8) || (z == 1 || z == 14) && (x == 5 || x == 10);
                    b.fill(x, 0, z, x, 4, z, post ? Blocks.QUARTZ_PILLAR : Blocks.GLASS);
                }
                // plateau rond, cerclé de lumière
                double d = Math.hypot(x + 0.5 - 8, z + 0.5 - 8);
                if (d <= 3.3) {
                    b.set(x, 0, z, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
                } else if (d <= 4.3) {
                    b.set(x, -1, z, Blocks.SEA_LANTERN.defaultBlockState());
                }
            }
        }
        b.fill(1, 5, 1, 14, 5, 14, Blocks.WHITE_CONCRETE);
        b.fill(0, 6, 0, 15, 6, 15, B.slab(Blocks.SMOOTH_QUARTZ_SLAB, false));
        for (int x = 3; x <= 12; x += 3) {
            for (int z = 3; z <= 12; z += 3) {
                b.set(x, 5, z, Blocks.SEA_LANTERN.defaultBlockState());
            }
        }
        b.fill(6, 0, 1, 9, 2, 1, Blocks.AIR.defaultBlockState());                                // entrée
        b.fill(6, 3, 1, 9, 3, 1, Blocks.QUARTZ_BLOCK.defaultBlockState());
        // bureau de vente
        b.fill(2, 0, 11, 2, 0, 12, B.slab(Blocks.DARK_OAK_SLAB, true));
        b.set(2, 1, 11, Blocks.POTTED_BAMBOO.defaultBlockState());
        b.set(13, 0, 13, Blocks.POTTED_FERN.defaultBlockState());
        b.set(13, 0, 2, Blocks.POTTED_FERN.defaultBlockState());
        b.bot(2, 0, 13, Faction.CIVILIAN, BotRole.CIVILIAN, 1);
        ScenarioBuildings.sign(b, 7, 3, 0, Direction.NORTH, "", "SUPERCARS", "exposition", "");
        CarModel model = CarModel.of((int) (h * 997));
        b.supercar(7, 0, 7, 1.0, 0.5, 1.0, model, 30, car -> {
            car.setFlag(SupercarEntity.DISPLAY, true);
            car.setEnergy(model.electric ? 100 : CarModel.TANK);
        });
    }
}
