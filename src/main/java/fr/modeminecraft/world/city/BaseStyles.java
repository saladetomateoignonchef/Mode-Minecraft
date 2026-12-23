package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Parcelles variées des bases militaires : baraques, conteneurs, bloc en béton, et zones de service. */
final class BaseStyles {
    private BaseStyles() {}

    static boolean build(B b, String type, int theme, double h) {
        switch (type) {
            case "barracks_quonset" -> quonset(b, theme, h);
            case "barracks_huts" -> huts(b, theme, h);
            case "barracks_containers" -> containers(b, theme, h);
            case "barracks_block" -> block(b, theme, h);
            case "motorpool" -> motorpool(b, theme, h);
            case "training" -> training(b, theme, h);
            case "helipad" -> helipad(b);
            case "ammo_igloos" -> igloos(b, theme);
            case "sports" -> sports(b);
            case "antenna_farm" -> antennas(b);
            case "mess_hall" -> messHall(b, theme);
            default -> {
                return false;
            }
        }
        return true;
    }

    private static Block camo(int theme, double h) {
        return Arch.pick(new Block[]{Blocks.GREEN_TERRACOTTA, Blocks.LIGHT_GRAY_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.TERRACOTTA}, theme, h);
    }

    private static void cot(B b, int x, int y, int z) {
        Deco.bed(b, x, y, z, Direction.SOUTH, Blocks.GREEN_BED);
        b.chest(x, y, z - 1, Direction.NORTH, "military_base", true);
    }

    private static void guards(B b, int x, int z) {
        b.pair(x, 0, z, Faction.GARRISON, 24);
    }

    /** Deux baraques demi-cylindriques en tôle. */
    private static void quonset(B b, int theme, double h) {
        Block metal = camo(theme, h);
        for (int x0 : new int[]{1, 9}) {
            for (int z = 2; z <= 13; z++) {
                for (int i = 0; i <= 24; i++) {
                    double a = Math.PI * i / 24;
                    int x = x0 + 3 - (int) Math.round(Math.cos(a) * 3), y = (int) Math.round(Math.sin(a) * 3.4);
                    b.set(x, y, z, (z % 4 == 2 ? Blocks.IRON_BLOCK : metal).defaultBlockState());
                }
            }
            b.fill(x0 + 1, 0, 2, x0 + 5, 2, 2, metal);
            b.fill(x0 + 1, 0, 13, x0 + 5, 2, 13, metal);
            b.fill(x0 + 3, 0, 2, x0 + 3, 1, 2, Blocks.AIR.defaultBlockState());
            b.set(x0 + 2, 1, 13, Blocks.GLASS);
            b.set(x0 + 4, 1, 13, Blocks.GLASS);
            b.fill(x0 + 1, -1, 3, x0 + 5, -1, 12, Blocks.SPRUCE_PLANKS);
            for (int z = 5; z <= 11; z += 3) {
                cot(b, x0 + 1, 0, z);
                cot(b, x0 + 5, 0, z);
            }
            HomeInteriors.locker(b, x0 + 2, 0, 3, Direction.SOUTH, false);
            HomeInteriors.locker(b, x0 + 4, 0, 3, Direction.SOUTH, false);
            HomeInteriors.squadCorner(b, x0 + 2, 0, 12, Direction.NORTH, false);
            Arch.lantern(b, x0 + 3, 2, 7);
        }
        guards(b, 7, 1);
    }

    /** Baraquements de campagne en dur : quatre petites baraques maçonnées et un brasero. */
    private static void huts(B b, int theme, double h) {
        Block wall = theme % 2 == 0 ? Blocks.GREEN_TERRACOTTA : Blocks.LIGHT_GRAY_CONCRETE;
        for (int[] c : new int[][]{{1, 1}, {9, 1}, {1, 9}, {9, 9}}) {
            Shapes.hut(b, c[0], 0, c[1], 6, 6, wall);
            cot(b, c[0] + 1, 0, c[1] + 3);
            cot(b, c[0] + 4, 0, c[1] + 3);
            HomeInteriors.locker(b, c[0] + 1, 0, c[1] + 1, Direction.SOUTH, false);
            HomeInteriors.floor(b, "military_rucksack", c[0] + 4, 0, c[1] + 1, Direction.SOUTH);
        }
        b.set(7, 0, 7, Blocks.CAMPFIRE);
        b.set(6, 0, 7, B.stairs(Blocks.SPRUCE_STAIRS, Direction.WEST));
        b.set(9, 0, 7, B.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST));
        Arch.put(b, "jerrycan_stack", 14, 0, 7, Direction.WEST);
        guards(b, 7, 15);
    }

    /** Conteneurs aménagés, empilés sur deux niveaux, avec passerelle. */
    private static void containers(B b, int theme, double h) {
        Block[] paints = {Blocks.LIGHT_GRAY_CONCRETE, Blocks.GREEN_CONCRETE, Blocks.BLUE_TERRACOTTA, Blocks.BROWN_CONCRETE, Blocks.WHITE_CONCRETE};
        for (int level = 0; level < 2; level++) {
            int y = level * 4;
            for (int i = 0; i < 3; i++) {
                int x0 = 1 + i * 5;
                Block paint = paints[Math.floorMod(theme + i + level * 2 + (int) (h * 10), paints.length)];
                b.fill(x0, y, 5, x0 + 3, y, 13, Blocks.IRON_BLOCK);
                b.walls(x0, y + 1, 5, x0 + 3, y + 3, 13, paint.defaultBlockState());
                b.fill(x0, y + 4, 5, x0 + 3, y + 4, 13, Blocks.IRON_BLOCK);
                b.fill(x0 + 1, y + 1, 5, x0 + 1, y + 2, 5, Blocks.AIR.defaultBlockState());
                b.set(x0 + 2, y + 2, 5, Blocks.GLASS);
                cot(b, x0 + 2, y + 1, 11);
                HomeInteriors.locker(b, x0 + 1, y + 1, 12, Direction.NORTH, false);
                HomeInteriors.floor(b, "military_rucksack", x0 + 1, y + 1, 10, Direction.EAST);
                Arch.lantern(b, x0 + 1, y + 3, 9);
            }
        }
        b.fill(0, 4, 3, 15, 4, 4, B.slab(Blocks.SMOOTH_STONE_SLAB, true));
        b.fill(0, 5, 3, 15, 5, 3, Blocks.IRON_BARS);
        b.fill(15, 0, 4, 15, 4, 4, B.facing(Blocks.LADDER, Direction.WEST));
        b.fill(15, 0, 5, 15, 4, 5, Blocks.IRON_BLOCK);
        b.set(15, 5, 3, Blocks.AIR);
        guards(b, 4, 1);
    }

    /** Bloc de casernement en dur : deux étages, fenêtres alignées et toit-terrasse gardé. */
    private static void block(B b, int theme, double h) {
        Block wall = camo(theme + 1, h);
        Arch.body(b, 2, 3, 13, 12, 0, 2, 4, wall, Blocks.SPRUCE_PLANKS);
        for (int f = 0; f < 2; f++) {
            Arch.windows(b, 2, 3, 13, 12, f * 4 + 2, 1, 1, 2, Blocks.GLASS);
            for (int x = 3; x <= 9; x += 2) {
                cot(b, x, f * 4 + 1, 10);
                HomeInteriors.locker(b, x + 1, f * 4 + 1, 11, Direction.NORTH, false);
            }
        }
        Arch.entry(b, 7, 1, 3, Blocks.IRON_DOOR);
        b.set(6, 2, 2, B.facing(Blocks.STONE_BUTTON, Direction.NORTH));
        b.set(9, 2, 4, B.facing(Blocks.STONE_BUTTON, Direction.SOUTH));
        b.walls(2, 9, 3, 13, 9, 12, Blocks.STONE_BRICK_WALL);
        Deco.sandbags(b, 3, 9, 4, 6, 4);
        Deco.armoryRack(b, 3, 1, 4, Direction.SOUTH);
        Deco.armoryRack(b, 12, 1, 4, Direction.SOUTH);
        HomeInteriors.squadCorner(b, 6, 1, 7, Direction.NORTH, false);
        HomeInteriors.officerCorner(b, 12, 5, 5, false);
        b.bot(5, 9, 7, Faction.GARRISON, BotRole.SNIPER, 2);
        guards(b, 7, 1);
    }

    /** Parc auto : abris sous filets, fûts, établi et camion. */
    private static void motorpool(B b, int theme, double h) {
        b.fill(0, -1, 0, 15, -1, 15, Blocks.LIGHT_GRAY_CONCRETE);
        for (int x : new int[]{1, 7, 14}) {
            b.fill(x, 0, 6, x, 4, 6, Blocks.IRON_BARS);
            b.fill(x, 0, 14, x, 4, 14, Blocks.IRON_BARS);
        }
        b.fill(1, 5, 6, 14, 5, 14, B.slab(theme % 2 == 0 ? Blocks.SMOOTH_STONE_SLAB : Blocks.DEEPSLATE_TILE_SLAB, false));
        for (int x = 0; x <= 15; x += 3) {
            b.fill(x, -1, 0, x, -1, 4, Blocks.YELLOW_CONCRETE);
        }
        b.vehicle(4, 0, 10, fr.modeminecraft.entity.VehicleEntity.Type.SEDAN, 0);
        Arch.put(b, "repair_bench", 9, 0, 13, Direction.NORTH);
        Arch.put(b, "toolbox", 11, 0, 13, Direction.NORTH);
        Arch.put(b, "tire_stack", 13, 0, 13, Direction.NORTH);
        Arch.put(b, "jp8_fuel_drums", 14, 0, 2, Direction.WEST);
        Arch.put(b, "engine_block_stand", 12, 0, 9, Direction.WEST);
        b.bot(10, 0, 9, Faction.GARRISON, BotRole.SOLDIER, 5);
    }

    /** Parcours du combattant : mur d'escalade, poutres, barbelés à ramper, fosse et cibles. */
    private static void training(B b, int theme, double h) {
        b.fill(0, -1, 0, 15, -1, 15, Blocks.COARSE_DIRT);
        b.fill(2, 0, 3, 7, 3, 3, Blocks.SPRUCE_PLANKS);
        b.fill(3, 0, 2, 3, 3, 2, B.facing(Blocks.LADDER, Direction.NORTH));
        for (int x = 9; x <= 14; x++) {
            b.fill(x, 2, 2, x, 2, 5, Blocks.IRON_BARS);
        }
        b.fill(9, 0, 2, 9, 1, 2, Blocks.SPRUCE_FENCE);
        b.fill(14, 0, 2, 14, 1, 2, Blocks.SPRUCE_FENCE);
        b.fill(9, 0, 5, 9, 1, 5, Blocks.SPRUCE_FENCE);
        b.fill(14, 0, 5, 14, 1, 5, Blocks.SPRUCE_FENCE);
        b.fill(2, -1, 7, 13, -1, 8, Blocks.WATER);
        b.fill(2, -2, 7, 13, -2, 8, Blocks.MUD);
        for (int x = 3; x <= 12; x += 3) {
            b.fill(x, 0, 10, x, 0, 11, Blocks.HAY_BLOCK);
        }
        for (int x = 2; x <= 14; x += 4) {
            b.set(x, 0, 14, fr.modeminecraft.registry.ModBlocks.SHOOTING_TARGET.get());
        }
        b.bot(6, 0, 12, Faction.GARRISON, BotRole.SOLDIER, 6);
        b.bot(10, 0, 5, Faction.GARRISON, BotRole.SOLDIER, 6);
    }

    /** Héliport bétonné, H peint, feux de balisage et manche à air. */
    private static void helipad(B b) {
        b.fill(0, -1, 0, 15, -1, 15, Blocks.GRAY_CONCRETE);
        for (int x = -6; x <= 6; x++) {
            for (int z = -6; z <= 6; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= 6.4 && d > 5.4) {
                    b.set(7 + x, -1, 7 + z, Blocks.YELLOW_CONCRETE);
                }
            }
        }
        b.fill(5, -1, 5, 5, -1, 10, Blocks.WHITE_CONCRETE);
        b.fill(10, -1, 5, 10, -1, 10, Blocks.WHITE_CONCRETE);
        b.fill(5, -1, 7, 10, -1, 8, Blocks.WHITE_CONCRETE);
        for (int[] c : new int[][]{{1, 1}, {14, 1}, {1, 14}, {14, 14}}) {
            b.set(c[0], -1, c[1], Blocks.SEA_LANTERN);
        }
        b.fill(15, 0, 7, 15, 4, 7, Blocks.IRON_BARS);
        b.set(14, 4, 7, Blocks.ORANGE_WOOL);
        b.set(13, 4, 7, Blocks.WHITE_WOOL);
        b.bot(2, 0, 2, Faction.GARRISON, BotRole.SOLDIER, 8);
    }

    /** Soutes à munitions enterrées sous des buttes de terre. */
    private static void igloos(B b, int theme) {
        b.fill(0, -1, 0, 15, -1, 15, Blocks.GRAVEL);
        for (int x0 : new int[]{1, 9}) {
            for (int k = 0; k <= 2; k++) {
                b.fill(x0 + k, k, 5 + k, x0 + 5 - k, k, 14 - k, Blocks.GRASS_BLOCK);
            }
            b.fill(x0 + 1, 0, 5, x0 + 4, 2, 5, Blocks.STONE_BRICKS);
            b.fill(x0 + 2, 0, 6, x0 + 3, 1, 12, Blocks.AIR.defaultBlockState());
            b.fill(x0 + 2, 0, 5, x0 + 3, 1, 5, Blocks.IRON_BARS);
            b.fill(x0 + 2, 0, 5, x0 + 2, 1, 5, Blocks.AIR.defaultBlockState());
            b.chest(x0 + 2, 0, 12, Direction.NORTH, "military_base", false);
            Arch.put(b, "ammo_crate_stack", x0 + 3, 0, 11, Direction.NORTH);
            Arch.lantern(b, x0 + 3, 1, 8);
        }
        ScenarioBuildings.sign(b, 4, 2, 4, Direction.NORTH, "", "DANGER", "Munitions", theme % 2 == 0 ? "No smoking" : "Accès réservé");
        Deco.barbedWire(b, 1, 0, 1, 5, 1);
        Deco.barbedWire(b, 9, 0, 1, 14, 1);
        guards(b, 7, 2);
    }

    /** Terrain de basket, gradins et barres de musculation. */
    private static void sports(B b) {
        b.fill(0, -1, 0, 15, -1, 15, Blocks.SMOOTH_STONE);
        b.fill(2, -1, 3, 13, -1, 10, Blocks.ORANGE_TERRACOTTA);
        b.fill(7, -1, 3, 7, -1, 10, Blocks.WHITE_CONCRETE);
        for (int x : new int[]{2, 13}) {
            b.fill(x, 0, 6, x, 3, 6, Blocks.IRON_BARS);
            b.set(x, 4, 6, Blocks.WHITE_STAINED_GLASS);
            b.set(x == 2 ? 3 : 12, 3, 6, Blocks.IRON_TRAPDOOR);
        }
        for (int k = 0; k < 3; k++) {
            b.fill(3, k, 12 + k, 12, k, 12 + k, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
        }
        for (int x : new int[]{1, 4}) {
            b.fill(x, 0, 1, x, 2, 1, Blocks.IRON_BARS);
        }
        b.fill(1, 3, 1, 4, 3, 1, Blocks.LIGHTNING_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        b.bot(5, 0, 7, Faction.GARRISON, BotRole.SOLDIER, 5);
        b.bot(10, 0, 6, Faction.GARRISON, BotRole.SOLDIER, 5);
    }

    /** Champ d'antennes : mâts haubanés, paraboles et shelter radio. */
    private static void antennas(B b) {
        b.fill(0, -1, 0, 15, -1, 15, Blocks.GRAVEL);
        for (int[] c : new int[][]{{3, 3, 14}, {12, 4, 10}, {4, 12, 8}}) {
            b.fill(c[0], 0, c[1], c[0], c[2], c[1], Blocks.IRON_BARS);
            b.set(c[0], c[2] + 1, c[1], Blocks.LIGHTNING_ROD);
            b.set(c[0] + 1, c[2] - 2, c[1], Blocks.END_ROD.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.EAST));
        }
        b.walls(9, 0, 10, 14, 3, 14, Blocks.GREEN_CONCRETE.defaultBlockState());
        b.fill(9, 4, 10, 14, 4, 14, Blocks.GREEN_CONCRETE);
        b.fill(11, 0, 10, 12, 1, 10, Blocks.AIR.defaultBlockState());
        Arch.put(b, "radio_console_us", 11, 0, 13, Direction.NORTH);
        Arch.put(b, "field_antenna_mast", 8, 0, 8, Direction.NORTH);
        Arch.lantern(b, 11, 3, 12);
        b.bot(11, 0, 11, Faction.GARRISON, BotRole.OFFICER, 3);
        guards(b, 7, 7);
    }

    /** Grand réfectoire en dur : salle maçonnée à toit terrasse, tables, bancs et cuisine. */
    private static void messHall(B b, int theme) {
        Block wall = theme % 2 == 0 ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.GREEN_TERRACOTTA;
        b.fill(1, 0, 1, 14, 3, 14, wall);
        b.fill(2, 0, 2, 13, 3, 13, Blocks.AIR);
        for (int x : new int[]{1, 14}) {
            for (int z = 3; z <= 12; z += 3) {
                b.fill(x, 1, z, x, 2, z + 1, Blocks.GLASS_PANE);
            }
        }
        for (int z : new int[]{1, 14}) {
            b.fill(7, 0, z, 8, 2, z, Blocks.AIR);
        }
        for (int[] c : new int[][]{{1, 1}, {14, 1}, {1, 14}, {14, 14}}) {
            b.fill(c[0], 0, c[1], c[0], 4, c[1], Blocks.POLISHED_ANDESITE);
        }
        b.fill(1, 4, 1, 14, 4, 14, Blocks.GRAY_CONCRETE);
        for (int k = 2; k <= 13; k++) {
            b.set(k, 5, 1, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            b.set(k, 5, 14, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            b.set(1, 5, k, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
            b.set(14, 5, k, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
        }
        b.fill(4, 5, 4, 5, 5, 5, Blocks.IRON_BLOCK);
        b.fill(10, 5, 9, 11, 5, 10, Blocks.IRON_BLOCK);
        for (int z = 4; z <= 8; z += 4) {
            b.fill(4, 0, z, 11, 0, z, B.slab(Blocks.SPRUCE_SLAB, true));
            b.fill(4, 0, z - 1, 11, 0, z - 1, B.stairs(Blocks.OAK_STAIRS, Direction.NORTH));
            b.fill(4, 0, z + 1, 11, 0, z + 1, B.stairs(Blocks.OAK_STAIRS, Direction.SOUTH));
        }
        Deco.kitchen(b, 4, 0, 12);
        b.set(8, 0, 12, Blocks.SMOKER);
        b.set(10, 0, 12, Blocks.BARREL.defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        b.chest(11, 0, 12, Direction.NORTH, "military_base", true);
        for (int x : new int[]{5, 10}) {
            Arch.lantern(b, x, 3, 6);
        }
        b.bot(7, 0, 11, Faction.GARRISON, BotRole.SOLDIER, 5);
    }
}
