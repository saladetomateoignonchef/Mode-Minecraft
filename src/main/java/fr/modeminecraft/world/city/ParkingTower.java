package fr.modeminecraft.world.city;

import fr.modeminecraft.block.parking.BoomBarrierBlock;
import fr.modeminecraft.block.parking.PlateBlock;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * Parking à étages de 48 x 32 : rez-de-chaussée, trois étages et toit (quatre blocs par niveau), rampes de cinq de large,
 * tour vitrée avec escalier et ascenseur, barrières, guérite, places PMR et de recharge, ombrières solaires. Une couleur par
 * niveau : bleu, vert, jaune, orange, rouge. L'entrée est au sud.
 */
final class ParkingTower {
    private static final Block[] COLORS = {Blocks.BLUE_CONCRETE, Blocks.LIME_CONCRETE, Blocks.YELLOW_CONCRETE,
            Blocks.ORANGE_CONCRETE, Blocks.RED_CONCRETE};
    private static final VehicleEntity.Type[] CARS = {VehicleEntity.Type.SEDAN, VehicleEntity.Type.EV_CITY, VehicleEntity.Type.EV_SEDAN,
            VehicleEntity.Type.TAXI, VehicleEntity.Type.SEDAN, VehicleEntity.Type.JEEP, VehicleEntity.Type.EV_CITY};

    private ParkingTower() {}

    static void build(B b) {
        b.ground(0, 0, 47, 31, Blocks.SMOOTH_STONE.defaultBlockState(), Blocks.STONE.defaultBlockState(), 26);
        b.fill(2, -1, 2, 45, -1, 31, Blocks.GRAY_CONCRETE);
        for (int k = 1; k <= 4; k++) {                                              // dalles
            b.fill(2, 4 * k - 1, 2, 45, 4 * k - 1, 29, Blocks.GRAY_CONCRETE);
        }
        for (int k = 0; k <= 4; k++) {
            walls(b, k);
            bays(b, k);
            if (k < 4) {
                fittings(b, k);
            }
        }
        for (int x : new int[]{2, 10, 18, 26, 33, 45}) {                             // piliers et bandeau de couleur
            for (int z : new int[]{2, 12, 19, 29}) {
                for (int k = 0; k < 4; k++) {
                    b.fill(x, 4 * k, z, x, 4 * k + 2, z, Blocks.SMOOTH_STONE);
                    b.set(x, 4 * k + 1, z, COLORS[k]);
                }
            }
        }
        for (int k = 0; k < 4; k++) {
            ramp(b, k);
        }
        tower(b);
        canopies(b);
        entrance(b);
        for (int x : new int[]{8, 22}) {
            Deco.lampPost(b, x, 16, 21, Direction.NORTH);
            Deco.lampPost(b, x, 16, 10, Direction.SOUTH);
        }
        b.bot(20, 0, 26, Faction.CIVILIAN, BotRole.CIVILIAN, 1);                     // gardien dans sa guérite
    }

    private static void walls(B b, int k) {
        int y = 4 * k;
        b.walls(2, y, 2, 45, y, 29, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        b.walls(2, y + 1, 2, 45, y + 1, 29, Blocks.IRON_BARS.defaultBlockState());
        if (k == 0) {
            b.fill(5, 0, 29, 9, 2, 29, Blocks.AIR);                                  // entrée
            b.fill(12, 0, 29, 16, 2, 29, Blocks.AIR);                                // sortie
            b.fill(40, 0, 2, 40, 1, 2, Blocks.AIR);                                  // porte piétonne au nord
        }
    }

    private static void mark(B b, int x, int y, int z, int variant, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.PARKING_MARKING.get(), facing).setValue(PlateBlock.VARIANT, variant));
    }

    private static void plate(B b, int x, int y, int z, int variant, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.PARKING_SIGN.get(), facing).setValue(PlateBlock.VARIANT, variant));
    }

    private static void fixture(B b, int x, int y, int z, int variant, Direction facing) {
        b.set(x, y, z, B.facing(ModBlocks.PARKING_FIXTURE.get(), facing).setValue(PlateBlock.VARIANT, variant));
    }

    /** Trois rangées de places de 3 x 5 par niveau, avec voitures, butées, PMR, bornes de recharge et motos. */
    private static void bays(B b, int k) {
        int y = 4 * k, floor = y - 1;
        for (int row = 0; row < 3; row++) {
            int z0 = row == 0 ? 3 : row == 1 ? 13 : 24;
            for (int i = 0; i <= 7; i++) {
                int x = 3 + 4 * i;
                if (k == 0 && row == 2 && x < 24) {
                    continue;                                                        // entrée, sortie et guérite
                }
                b.fill(x, floor, z0, x, floor, z0 + 4, COLORS[k]);                   // ligne
                if (i == 7) {
                    continue;
                }
                int cx = x + 2, head = row == 2 ? z0 + 4 : z0;
                float yaw = row == 2 ? 0 : 180;
                boolean pmr = row == 0 && i == 0, ev = row == 0 && i >= 5, moto = row == 1 && i == 6;
                if (pmr) {
                    b.fill(x + 1, floor, z0, x + 3, floor, z0 + 4, Blocks.BLUE_CONCRETE);
                    mark(b, cx, y, z0 + 2, 1, Direction.NORTH);
                } else if (ev) {
                    b.fill(x + 1, floor, z0, x + 3, floor, z0 + 4, Blocks.GREEN_CONCRETE);
                    mark(b, cx, y, z0 + 3, 2, Direction.NORTH);
                    Deco.charger(b, x + 1, y, z0, Direction.SOUTH, i == 6);
                } else if (moto) {
                    mark(b, cx, y, z0 + 2, 3, Direction.NORTH);
                } else {
                    fixture(b, cx, y, head, 3, Direction.NORTH);                     // butée de roue
                }
                if (!moto && !pmr && b.chance(0.14f)) {
                    supercar(b, x, y, z0, cx, yaw, ev, i);
                } else if (b.chance(moto ? 0.5f : ev ? 0.65f : 0.42f)) {
                    VehicleEntity.Type car = moto ? VehicleEntity.Type.QUAD
                            : ev ? (b.chance(0.5f) ? VehicleEntity.Type.EV_SEDAN : VehicleEntity.Type.EV_CITY) : CARS[b.nextInt(CARS.length)];
                    b.vehicle(cx, y, z0 + 2, car, yaw);
                }
            }
        }
        for (int x = 7; x <= 27; x += 10) {                                          // flèches de circulation
            mark(b, x, y, 10, 0, Direction.EAST);
            mark(b, x, y, 21, 0, Direction.WEST);
        }
        for (int z = 3; z <= 28; z += 25) {                                          // moulures de couleur en façade
            b.fill(3, floor, z == 3 ? 2 : 29, 44, floor, z == 3 ? 2 : 29, k == 0 ? Blocks.GRAY_CONCRETE : COLORS[k]);
        }
    }

    /** Une supercar entre les lignes blanches : branchée sur les places vertes (électriques), sinon l'une des six. */
    private static void supercar(B b, int x, int y, int z0, int cx, float yaw, boolean ev, int i) {
        fr.modeminecraft.supercar.CarModel model = fr.modeminecraft.supercar.CarModel.of(b.nextInt(ev ? 3 : 6));
        net.minecraft.core.BlockPos charger = b.pos(x + 1, y, z0);
        b.supercar(cx, y, z0 + 2, ev ? 0.75 : 0.5, 0, ev ? 0.75 : 0.5, model, yaw, car -> {
            if (ev) {
                car.plugInto(charger);
                car.setEnergy(35 + i * 8);
            }
        });
    }

    /** Éclairage, extincteurs, dévidoirs, sprinklers, miroirs, panneaux de sortie et caisse automatique. */
    private static void fittings(B b, int k) {
        int y = 4 * k;
        for (int x : new int[]{6, 14, 22, 30}) {
            for (int z : new int[]{9, 22}) {
                b.set(x, y + 3, z, Blocks.SEA_LANTERN);
                fixture(b, x + 4, y + 2, z, 2, Direction.NORTH);
            }
        }
        for (int z : new int[]{5, 15, 26}) {
            b.set(16, y + 3, z, Blocks.SEA_LANTERN);
            b.set(43, y + 3, z + (z == 5 ? 3 : 0), Blocks.SEA_LANTERN);
        }
        b.set(3, y + 1, 12, B.facing(ModBlocks.realism("wall_extinguisher"), Direction.EAST));
        b.set(27, y + 1, 19, B.facing(ModBlocks.realism("wall_extinguisher"), Direction.EAST));
        fixture(b, 44, y + 1, 26, 1, Direction.WEST);
        fixture(b, 44, y + 2, 10, 0, Direction.WEST);
        fixture(b, 3, y + 2, 22, 0, Direction.EAST);
        plate(b, 36, y + 2, 9, 6, Direction.SOUTH);
        b.set(34, y, 3, B.facing(ModBlocks.realism("ticket_machine"), Direction.SOUTH));
    }

    /** Rampe d'un niveau au suivant : huit blocs de long, montée d'une demi-hauteur par bloc, cinq de large. */
    private static void ramp(B b, int k) {
        boolean even = k % 2 == 0;
        int x0 = even ? 35 : 40, y = 4 * k;
        for (int i = 0; i < 8; i++) {
            int z = even ? 21 - i : 10 + i;
            int by = y + i / 2;
            for (int x = x0; x <= x0 + 4; x++) {
                b.fill(x, by + 1, z, x, y + 6, z, Blocks.AIR);                        // passage et trémie
                b.set(x, by, z, i % 2 == 0 ? B.slab(Blocks.SMOOTH_STONE_SLAB, false) : Blocks.SMOOTH_STONE.defaultBlockState());
            }
        }
        if (even) {                                                                  // garde-corps autour de la trémie
            b.fill(34, y + 4, 14, 34, y + 4, 21, Blocks.IRON_BARS);
            b.fill(35, y + 4, 22, 39, y + 4, 22, Blocks.AIR);
        } else {
            b.fill(40, y + 4, 9, 44, y + 4, 9, Blocks.IRON_BARS);
        }
    }

    /** Tour vitrée d'angle : escalier en chicane et boutons d'ascenseur à chaque niveau, grand P au sommet. */
    private static void tower(B b) {
        for (int y = 0; y <= 18; y++) {
            b.walls(36, y, 2, 45, y, 8, (y % 4 == 3 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GLASS).defaultBlockState());
        }
        b.fill(36, 19, 2, 45, 19, 8, Blocks.GRAY_CONCRETE);
        for (int k = 0; k <= 4; k++) {
            int y = 4 * k;
            if (k > 0) {
                b.fill(37, y - 1, 3, 44, y - 1, 7, Blocks.SMOOTH_STONE);
            }
            b.fill(37, y, 3, 44, y + 2, 7, Blocks.AIR);
            b.fill(36, y, 5, 36, y + 1, 5, Blocks.AIR);                               // porte vers le niveau
            b.set(44, y + 1, 5, B.facing(ModBlocks.LIFT_BUTTON.get(), Direction.WEST));
            b.set(37, y + 3, 5, k < 4 ? Blocks.SEA_LANTERN.defaultBlockState() : Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        }
        b.fill(40, 0, 2, 40, 1, 2, Blocks.AIR);
        for (int k = 0; k < 4; k++) {                                                // volées de marches
            boolean even = k % 2 == 0;
            int y = 4 * k, z0 = even ? 3 : 6;
            for (int i = 0; i < 4; i++) {
                int x = even ? 39 + i : 42 - i;
                for (int z = z0; z <= z0 + 1; z++) {
                    b.set(x, y + i, z, B.stairs(Blocks.STONE_BRICK_STAIRS, even ? Direction.EAST : Direction.WEST));
                    b.fill(x, y + i + 1, z, x, y + i + 3, z, Blocks.AIR);
                }
            }
        }
        for (int dx = 0; dx < 2; dx++) {                                             // grand P au nord et au sud
            for (int dy = 0; dy < 2; dy++) {
                plate(b, 41 - dx, 18 - dy, 1, dx + 2 * dy, Direction.NORTH);
                plate(b, 38 + dx, 13 - dy, 30, dx + 2 * dy, Direction.SOUTH);
            }
        }
        plate(b, 38, 10, 30, 4, Direction.SOUTH);
        plate(b, 39, 10, 30, 4, Direction.SOUTH);
    }

    /** Ombrières à panneaux solaires sur le toit, au-dessus des rangées de places. */
    private static void canopies(B b) {
        for (int z0 : new int[]{3, 24}) {
            for (int x : new int[]{3, 11, 19, 27, 31}) {
                b.fill(x, 16, z0 + 1, x, 18, z0 + 1, Blocks.IRON_BARS);
            }
            b.fill(3, 19, z0, 31, 19, z0 + 3, Blocks.DAYLIGHT_DETECTOR.defaultBlockState()
                    .setValue(BlockStateProperties.INVERTED, false));
        }
    }

    /** Portique de hauteur, panneaux, barrières automatiques, flèches et guérite du gardien. */
    private static void entrance(B b) {
        for (int x = 4; x <= 17; x++) {
            b.set(x, 3, 30, (x % 2 == 0 ? Blocks.YELLOW_CONCRETE : Blocks.BLACK_CONCRETE));
        }
        for (int x : new int[]{4, 10, 11, 17}) {
            b.fill(x, 0, 30, x, 2, 30, Blocks.IRON_BARS);
        }
        plate(b, 6, 3, 31, 7, Direction.SOUTH);
        plate(b, 8, 3, 31, 8, Direction.SOUTH);
        plate(b, 13, 3, 31, 6, Direction.SOUTH);
        plate(b, 15, 3, 31, 8, Direction.SOUTH);
        for (int lane : new int[]{4, 11}) {
            for (int part = 0; part <= 5; part++) {
                b.set(lane + part, 0, 27, B.facing(ModBlocks.PARKING_BARRIER.get(), Direction.NORTH)
                        .setValue(BoomBarrierBlock.PART, part));
            }
            b.schedule(lane, 0, 27, ModBlocks.PARKING_BARRIER.get(), 40);
        }
        for (int z : new int[]{23, 30}) {
            mark(b, 7, 0, z, 0, Direction.NORTH);
            mark(b, 14, 0, z, 0, Direction.SOUTH);
        }
        b.walls(19, 0, 25, 22, 2, 28, Blocks.GLASS.defaultBlockState());
        b.walls(19, 0, 25, 22, 0, 28, Blocks.LIGHT_GRAY_CONCRETE.defaultBlockState());
        b.fill(19, 3, 25, 22, 3, 28, Blocks.SMOOTH_STONE);
        b.fill(22, 0, 26, 22, 1, 26, Blocks.AIR);
        b.set(20, 0, 27, B.stairs(Blocks.OAK_STAIRS, Direction.SOUTH));
        b.set(21, 2, 26, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }
}
