package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.MountedGunEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.entity.military.MilType;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;

import static fr.modeminecraft.world.city.Shapes.s;

/**
 * Lot 3 de la carte : forteresse de béton soviétique, tunnel de montagne, pont fortifié, Checkpoint Charlie et mur de la
 * zone interdite. Coordonnées locales dans le carré du lieu (x vers l'est, z vers le sud, y = 0 au-dessus du sol).
 */
final class FrontLine {
    private FrontLine() {}

    // ------------------------------------------------------------------ forteresse de béton (128 x 128)
    static void fortress(B b) {
        b.ground(0, 0, 127, 127, s(Blocks.GRAY_CONCRETE), s(Blocks.STONE), 30);
        // double enceinte : mur de 3 blocs d'épaisseur, chemin de ronde et créneaux
        for (int i = 0; i < 3; i++) {
            b.walls(6 + i, 0, 6 + i, 121 - i, 10, 121 - i, Blocks.LIGHT_GRAY_CONCRETE);
        }
        for (int a = 6; a <= 121; a += 3) {
            for (int[] p : new int[][]{{a, 6}, {a, 121}, {6, a}, {121, a}}) {
                b.set(p[0], 11, p[1], Blocks.LIGHT_GRAY_CONCRETE);
            }
        }
        // barbelés au pied des murs
        Deco.barbedWire(b, 2, 0, 2, 125, 2);
        Deco.barbedWire(b, 2, 0, 2, 2, 125);
        Deco.barbedWire(b, 125, 0, 2, 125, 125);
        // miradors d'angle massifs, mitrailleuses vers l'extérieur
        for (int cx : new int[]{10, 117}) {
            for (int cz : new int[]{10, 117}) {
                b.fill(cx - 5, 0, cz - 5, cx + 5, 16, cz + 5, Blocks.GRAY_CONCRETE);
                b.fill(cx - 4, 1, cz - 4, cx + 4, 14, cz + 4, Blocks.AIR);
                b.fill(cx - 6, 16, cz - 6, cx + 6, 16, cz + 6, Blocks.LIGHT_GRAY_CONCRETE);
                b.walls(cx - 6, 17, cz - 6, cx + 6, 17, cz + 6, Blocks.ANDESITE_WALL);
                b.fill(cx - 3, 21, cz - 3, cx + 3, 21, cz + 3, Blocks.RED_CONCRETE);
                for (int ox : new int[]{-3, 3}) {
                    for (int oz : new int[]{-3, 3}) {
                        b.fill(cx + ox, 17, cz + oz, cx + ox, 20, cz + oz, Blocks.IRON_BARS);
                    }
                }
                b.turret(cx, 17, cz, MountedGunEntity.Kind.MG42, cz < 64 ? 180 : 0, Faction.SOVIET);
                Deco.searchlight(b, cx + 2, 17, cz);
            }
        }
        // porte au sud : châtelet avec une immense étoile rouge
        b.fill(48, 0, 116, 80, 20, 124, Blocks.GRAY_CONCRETE);
        b.fill(58, 0, 116, 70, 9, 124, Blocks.AIR);
        b.fill(58, 10, 124, 70, 10, 124, Blocks.BLACK_CONCRETE);
        Shapes.star(b, 64, 29, 122, 9, s(Blocks.RED_CONCRETE));
        b.fill(63, 20, 122, 65, 22, 122, Blocks.GRAY_CONCRETE);
        for (int x : new int[]{50, 76}) {
            Shapes.flag(b, x, 21, 120, 9, Blocks.RED_WOOL, Blocks.RED_WOOL);
            Deco.sandbags(b, x + 2, 0, 126, x + 6, 126);
        }
        // cour de parade : dalles claires, ligne d'honneur, drapeaux
        b.fill(34, -1, 52, 94, -1, 112, Blocks.LIGHT_GRAY_CONCRETE);
        for (int z = 52; z <= 112; z += 6) {
            b.fill(34, -1, z, 94, -1, z, Blocks.WHITE_CONCRETE);
        }
        b.fill(61, -1, 52, 67, -1, 112, Blocks.RED_CONCRETE);
        for (int z = 58; z <= 106; z += 12) {
            Shapes.flag(b, 36, 0, z, 9, Blocks.RED_WOOL, Blocks.RED_WOOL);
            Shapes.flag(b, 88, 0, z, 9, Blocks.RED_WOOL, Blocks.RED_WOOL);
        }
        // blindés alignés, prêts à défiler
        for (int z = 60; z <= 100; z += 13) {
            b.milVehicle(47, 0, z, MilType.T_90M, 0);
            b.milVehicle(80, 0, z, z < 80 ? MilType.BMP_2 : MilType.BM_21_GRAD, 0);
        }
        // donjon de commandement, étoile sur la façade
        b.fill(40, 0, 16, 88, 24, 40, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(42, 0, 18, 86, 22, 38, Blocks.AIR);
        for (int f = 0; f < 4; f++) {
            b.fill(42, f * 6 - 1, 18, 86, f * 6 - 1, 38, Blocks.SPRUCE_PLANKS);
            for (int x = 44; x <= 84; x += 5) {
                b.fill(x, f * 6 + 2, 40, x + 1, f * 6 + 3, 40, Blocks.GRAY_STAINED_GLASS);
                b.fill(x, f * 6 + 2, 16, x + 1, f * 6 + 3, 16, Blocks.GRAY_STAINED_GLASS);
                b.set(x, f * 6 + 4, 28, Blocks.SEA_LANTERN);
            }
            b.fill(43, f * 6, 19, 43, f * 6 + 5, 19, B.facing(Blocks.LADDER, Direction.EAST));
            for (int x = 48; x <= 80; x += 8) {
                Deco.desk(b, x, f * 6, 22, Direction.SOUTH);
            }
            b.bot(64, f * 6, 30, Faction.SOVIET, f == 3 ? BotRole.OFFICER : BotRole.SOLDIER, 12);
        }
        b.fill(61, 0, 40, 67, 4, 40, Blocks.AIR);
        b.fill(58, 14, 41, 70, 26, 41, Blocks.GRAY_CONCRETE);
        Shapes.star(b, 64, 20, 42, 6, s(Blocks.RED_CONCRETE));
        b.chest(84, 18, 36, Direction.NORTH, "lab", false);
        // casernes en blocs de béton le long des murs
        for (int z = 46; z <= 94; z += 24) {
            for (int x0 : new int[]{12, 100}) {
                b.fill(x0, 0, z, x0 + 15, 8, z + 18, Blocks.GRAY_CONCRETE);
                b.fill(x0 + 1, 0, z + 1, x0 + 14, 6, z + 17, Blocks.AIR);
                b.fill(x0 + 1, 3, z + 1, x0 + 14, 3, z + 17, Blocks.SPRUCE_PLANKS);
                int door = x0 == 12 ? x0 + 15 : x0;
                b.fill(door, 0, z + 8, door, 1, z + 10, Blocks.AIR);
                for (int k = z + 3; k <= z + 15; k += 4) {
                    b.set(door, 5, k, Blocks.GLASS);
                    Deco.bed(b, x0 + 3, 0, k, Direction.WEST, Blocks.RED_BED);
                    Deco.bed(b, x0 + 11, 0, k, Direction.EAST, Blocks.RED_BED);
                }
                b.set(x0 + 7, 2, z + 9, Shapes.hanging(Blocks.LANTERN));
                b.pair(x0 + 7, 0, z + 9, Faction.SOVIET, 14);
                b.chest(x0 + 2, 0, z + 16, Direction.NORTH, "camp_supplies", false);
            }
        }
        for (int x : new int[]{56, 72}) {
            b.pair(x, 0, 110, Faction.SOVIET, 8);
        }
        b.rocketBattery(20, 0, 24, -1, -1);
        b.rocketBattery(108, 0, 24, 1, -1);
    }

    // ------------------------------------------------------------------ tunnel de montagne (tronçons de 32)
    /** end : 0 milieu, -1 entrée ouest, 1 entrée est. Le passage court le long de x, centré sur z = 16. */
    static void tunnel(B b, int end) {
        for (int x = 0; x < 32; x++) {
            for (int z = 10; z <= 22; z++) {
                int off = Math.abs(z - 16);
                for (int y = -2; y <= 8; y++) {
                    boolean inside = off <= 4 && y >= 0 && y <= 5 - Math.max(0, off - 2);
                    if (inside) {
                        b.set(x, y, z, Blocks.AIR);
                    } else if (off <= 5 && y <= 6) {
                        b.set(x, y, z, x % 8 == 0 ? Blocks.POLISHED_ANDESITE : Blocks.STONE_BRICKS);
                    }
                }
            }
            b.set(x, -1, 16, x % 4 < 2 ? Blocks.YELLOW_CONCRETE : Blocks.GRAY_CONCRETE);
            b.fill(x, -1, 12, x, -1, 15, Blocks.GRAY_CONCRETE);
            b.fill(x, -1, 17, x, -1, 20, Blocks.GRAY_CONCRETE);
        }
        for (int x = 4; x < 32; x += 8) {
            b.set(x, 5, 16, Shapes.hanging(Blocks.LANTERN));
            b.set(x, 3, 12, Blocks.COBWEB);
        }
        if (end == 0) {
            // éboulis, sacs de sable et mines : le passage se force
            if (b.chance(0.35f)) {
                Deco.sandbags(b, 14, 0, 12, 14, 14);
                Deco.sandbags(b, 18, 0, 18, 18, 20);
                b.set(17, 0, 13, Blocks.COBBLESTONE);
                b.set(17, 0, 14, Blocks.GRAVEL);
                Deco.explosiveBarrel(b, 11, 0, 19);
            }
            if (b.chance(0.2f)) {
                b.mine(22, 0, 16, b.chance(0.5f));
            }
            return;
        }
        // portail monumental à l'entrée
        int x = end < 0 ? 0 : 31;
        for (int z = 7; z <= 25; z++) {
            for (int y = -1; y <= 11; y++) {
                int off = Math.abs(z - 16);
                if (off > 4 || y > 5 - Math.max(0, off - 2)) {
                    b.set(x, y, z, y >= 9 ? Blocks.GRAY_CONCRETE : Blocks.STONE_BRICKS);
                }
            }
        }
        int out = end < 0 ? x + 2 : x - 2;
        b.fill(x, 8, 14, x, 8, 18, end < 0 ? Blocks.BLUE_CONCRETE : Blocks.RED_CONCRETE);
        Deco.sandbags(b, out, 0, 11, out, 13);
        Deco.sandbags(b, out, 0, 19, out, 21);
        Faction f = end < 0 ? Faction.GARRISON : Faction.SOVIET;
        b.turret(out, 0, 20, MountedGunEntity.Kind.MG42, end < 0 ? 90 : -90, f);
        b.pair(end < 0 ? 4 : 26, 0, 14, f, 6);
    }

    // ------------------------------------------------------------------ pont fortifié (tronçons de 32)
    static void bridge(B b, int end) {
        for (int x = 0; x < 32; x++) {
            b.fill(x, -1, 10, x, -1, 22, x % 8 < 4 ? Blocks.GRAY_CONCRETE : Blocks.LIGHT_GRAY_CONCRETE);
            b.fill(x, -2, 11, x, -2, 21, Blocks.STONE_BRICKS);
            b.set(x, 0, 10, Blocks.ANDESITE_WALL);
            b.set(x, 0, 22, Blocks.ANDESITE_WALL);
            b.fill(x, 0, 11, x, 8, 21, Blocks.AIR);
        }
        // piles jusqu'au fond
        for (int y = -3; y >= -12; y--) {
            b.fill(14, y, 12, 17, y, 20, Blocks.STONE_BRICKS);
        }
        // poutres métalliques en arche
        for (int x = 0; x < 32; x++) {
            int h = 3 + (int) Math.round(4 * Math.sin(Math.PI * x / 31.0));
            for (int z : new int[]{10, 22}) {
                b.set(x, h, z, Blocks.IRON_BLOCK);
                if (x % 5 == 0) {
                    b.fill(x, 1, z, x, h, z, Blocks.IRON_BARS);
                }
            }
        }
        // barrages : chevaux de frise et barbelés
        if (b.chance(0.45f)) {
            Deco.czechHedgehog(b, 8, 0, 14);
            Deco.czechHedgehog(b, 11, 0, 18);
            Deco.barbedWire(b, 22, 0, 11, 22, 17);
        }
        if (end != 0) {
            int x = end < 0 ? 4 : 27;
            b.fill(x, 0, 11, x, 2, 13, Blocks.LIGHT_GRAY_CONCRETE);
            b.fill(x, 0, 19, x, 2, 21, Blocks.LIGHT_GRAY_CONCRETE);
            b.fill(x, 0, 14, x, 0, 18, Blocks.ANDESITE_WALL);
            Faction f = end < 0 ? Faction.GARRISON : Faction.SOVIET;
            b.turret(end < 0 ? x - 2 : x + 2, 0, 20, MountedGunEntity.Kind.MG42, end < 0 ? -90 : 90, f);
            b.pair(end < 0 ? 2 : 28, 0, 12, f, 5);
            Deco.watchtower(b, end < 0 ? 2 : 26, 2, 7, Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS);
        } else {
            // barrage central : la ligne de front, au milieu du fleuve
            if (b.chance(0.25f)) {
                b.fill(16, 0, 11, 16, 3, 21, Blocks.IRON_BARS);
            }
        }
    }

    // ------------------------------------------------------------------ Checkpoint Charlie (64 x 64)
    static void checkpoint(B b) {
        b.ground(0, 0, 63, 63, s(Blocks.GRASS_BLOCK), s(Blocks.DIRT), 24);
        b.fill(0, -1, 26, 63, -1, 38, Blocks.GRAY_CONCRETE);
        for (int x = 0; x < 64; x += 4) {
            b.fill(x, -1, 32, x + 1, -1, 32, Blocks.WHITE_CONCRETE);
        }
        // le mur central : personne ne voit l'autre côté
        b.fill(31, 0, 0, 32, 6, 63, Blocks.LIGHT_GRAY_CONCRETE);
        b.fill(31, 0, 26, 32, 6, 38, Blocks.IRON_BLOCK);
        for (int z = 26; z <= 38; z += 2) {
            b.fill(31, 1, z, 32, 5, z, Blocks.GRAY_CONCRETE);
        }
        Deco.barbedWire(b, 31, 7, 0, 31, 63);
        for (int side = 0; side < 2; side++) {
            boolean us = side == 0;
            Faction f = us ? Faction.GARRISON : Faction.SOVIET;
            int booth = us ? 12 : 46;
            // guérite blanche (ouest) ou kaki (est)
            var wall = us ? Blocks.WHITE_CONCRETE : Blocks.GREEN_TERRACOTTA;
            b.fill(booth, 0, 29, booth + 5, 3, 35, wall);
            b.fill(booth + 1, 0, 30, booth + 4, 2, 34, Blocks.AIR);
            b.fill(booth, 1, 30, booth, 2, 34, Blocks.GLASS);
            b.fill(booth + 5, 1, 30, booth + 5, 2, 34, Blocks.GLASS);
            b.fill(booth + 2, 0, 35, booth + 3, 1, 35, Blocks.AIR);
            b.fill(booth - 1, 4, 28, booth + 6, 4, 36, Blocks.SMOOTH_STONE);
            b.set(booth + 2, 3, 32, Blocks.SEA_LANTERN);
            Deco.desk(b, booth + 2, 0, 31, Direction.SOUTH);
            b.bot(booth + 3, 0, 33, f, BotRole.OFFICER, 4);
            // barrière rouge et blanche
            int bar = us ? 22 : 41;
            for (int z = 26; z <= 38; z++) {
                b.set(bar, 1, z, z % 4 < 2 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
            }
            b.fill(bar, 0, 25, bar, 1, 25, Blocks.IRON_BLOCK);
            Deco.sandbags(b, bar - 2, 0, 22, bar + 2, 22);
            Deco.sandbags(b, bar - 2, 0, 42, bar + 2, 42);
            if (us) {
                Shapes.flag(b, 16, 0, 20, 10, Blocks.BLUE_WOOL, Blocks.WHITE_WOOL);
                b.fill(17, 7, 20, 20, 7, 20, Blocks.RED_WOOL);
                b.milVehicle(8, 0, 46, MilType.HUMVEE, -90);
            } else {
                Shapes.flag(b, 48, 0, 20, 10, Blocks.RED_WOOL, Blocks.RED_WOOL);
                b.milVehicle(54, 0, 46, MilType.UAZ_469, 90);
            }
            int tx = us ? 10 : 50;
            for (int tz : new int[]{8, 52}) {
                Deco.watchtower(b, tx, tz, 4, Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS);
                b.turret(tx + 2, 5, tz + 2, MountedGunEntity.Kind.MG42, us ? -90 : 90, f);
            }
            b.pair(us ? 18 : 44, 0, 24, f, 8);
            b.pair(us ? 6 : 56, 0, 38, f, 8);
        }
    }

    // ------------------------------------------------------------------ mur et zone interdite (tronçons de 32)
    static void wall(B b) {
        b.fill(0, 0, 0, 31, 3, 31, Blocks.AIR);
        for (int x = 0; x < 32; x++) {
            for (int z = 0; z < 32; z++) {
                if (x < 15 && b.r.nextFloat() < 0.6f) {
                    b.set(x, -1, z, Blocks.COARSE_DIRT);                 // bande de sable ratissée, côté fleuve
                }
            }
        }
        // le mur
        b.fill(16, -3, 0, 17, 8, 31, Blocks.LIGHT_GRAY_CONCRETE);
        for (int z = 0; z < 32; z += 4) {
            b.fill(16, -3, z, 17, 8, z, Blocks.GRAY_CONCRETE);
        }
        Deco.barbedWire(b, 16, 9, 0, 16, 31);
        Deco.barbedWire(b, 4, 0, 0, 4, 31);
        Deco.barbedWire(b, 11, 0, 0, 11, 31);
        for (int k = 0; k < 4; k++) {
            b.mine(6 + b.nextInt(4), 0, 3 + k * 8, true);
        }
        Deco.czechHedgehog(b, 8, 0, 14);
        // côté est : chemin de ronde, mirador, patrouille et chiens
        b.fill(22, -1, 0, 25, -1, 31, Blocks.GRAVEL);
        Deco.watchtower(b, 26, 14, 6, Blocks.SPRUCE_LOG, Blocks.SPRUCE_PLANKS);
        b.turret(28, 7, 16, MountedGunEntity.Kind.MG42, 90, Faction.SOVIET);
        Deco.searchlight(b, 26, 7, 14);
        Deco.lampPost(b, 20, 0, 4, Direction.EAST);
        if (b.chance(0.6f)) {
            b.bot(23, 0, 8, Faction.SOVIET, BotRole.SOLDIER, 12);
            b.animal(24, 0, 9, net.minecraft.world.entity.EntityType.WOLF);
        }
    }
}
