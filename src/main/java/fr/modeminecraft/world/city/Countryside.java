package fr.modeminecraft.world.city;

import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.bot.BotRole;
import fr.modeminecraft.entity.bot.Faction;
import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.FarmBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/**
 * Lieux de la campagne, dans un carré local de {@code size} blocs tourné de {@code rot} quarts de tour. Hauteur 0 = la
 * première case d'air au-dessus du terre-plein. Les champs et les champs de bataille suivent le relief de la carte.
 * Sans rotation, la route (station-service) est du côté des z croissants.
 */
final class Countryside {
    private final B b;
    private final int size;
    private final Rotation rot;
    private final RandomSource r;

    Countryside(B b, int size, int rot) {
        this.b = b;
        this.size = size;
        this.rot = Rotation.values()[rot & 3];
        this.r = b.r;
    }

    void build(String kind) {
        switch (kind) {
            case "farm" -> farm();
            case "fields" -> fields();
            case "hamlet" -> hamlet();
            case "windmill" -> windmill();
            case "watertower" -> waterTower();
            case "station_us" -> station(false);
            case "station_su" -> station(true);
            case "battlefield" -> battlefield();
            case "ruins" -> ruins();
            case "mast" -> mast();
            case "pond" -> pond();
            default -> { }
        }
    }

    // ------------------------------------------------------------------ outils (repère tourné)
    private int wx(int x, int z) {
        return switch (rot) {
            case CLOCKWISE_90 -> size - 1 - z;
            case CLOCKWISE_180 -> size - 1 - x;
            case COUNTERCLOCKWISE_90 -> z;
            default -> x;
        };
    }

    private int wz(int x, int z) {
        return switch (rot) {
            case CLOCKWISE_90 -> x;
            case CLOCKWISE_180 -> size - 1 - z;
            case COUNTERCLOCKWISE_90 -> size - 1 - x;
            default -> z;
        };
    }

    @SuppressWarnings("deprecation")
    private void put(int x, int y, int z, BlockState s) {
        b.set(wx(x, z), y, wz(x, z), s.rotate(rot));
    }

    private void put(int x, int y, int z, Block block) {
        put(x, y, z, block.defaultBlockState());
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z1, block.defaultBlockState());
    }

    private void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState s) {
        for (int x = Math.min(x0, x1); x <= Math.max(x0, x1); x++) {
            for (int z = Math.min(z0, z1); z <= Math.max(z0, z1); z++) {
                for (int y = Math.min(y0, y1); y <= Math.max(y0, y1); y++) {
                    put(x, y, z, s);
                }
            }
        }
    }

    private void walls(int x0, int y0, int z0, int x1, int y1, int z1, Block block) {
        fill(x0, y0, z0, x1, y1, z0, block);
        fill(x0, y0, z1, x1, y1, z1, block);
        fill(x0, y0, z0, x0, y1, z1, block);
        fill(x1, y0, z0, x1, y1, z1, block);
    }

    /** Hauteur locale du dernier bloc plein du terrain de la carte à ce point. */
    private int ground(int x, int z) {
        return (int) Math.ceil(MapPlan.get().surface(b.ox + wx(x, z), b.oz + wz(x, z))) - 1 - b.oy;
    }

    private boolean here(int x, int z) {
        return b.inside(wx(x, z), 0, wz(x, z));
    }

    private void decor(int x, int y, int z, String id, Direction facing) {
        put(x, y, z, B.facing(ModBlocks.realism(id), facing));
    }

    private <T> T pick(T[] options) {
        return options[r.nextInt(options.length)];
    }

    /** Dégage arbres et herbes au-dessus du terre-plein et le revêt. */
    private void clear(Block surface) {
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                if (!here(x, z)) {
                    continue;
                }
                fill(x, 0, z, x, 14, z, Blocks.AIR);
                put(x, -1, z, surface);
                for (int y = -2; y > -8 && b.get(wx(x, z), y, wz(x, z)).canBeReplaced(); y--) {
                    put(x, y, z, Blocks.DIRT);
                }
            }
        }
    }

    private void animals(int x, int z, EntityType<?> type, int count) {
        for (int i = 0; i < count; i++) {
            int lx = wx(x + i % 3 * 2, z + i / 3 * 2), lz = wz(x + i % 3 * 2, z + i / 3 * 2);
            if (!b.inside(lx, 0, lz)) {
                continue;
            }
            var animal = type.create(b.level.getLevel());
            if (animal instanceof net.minecraft.world.entity.animal.Animal a) {
                BlockPos p = b.pos(lx, 0, lz);
                a.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, b.er.nextFloat() * 360, 0);
                a.setPersistenceRequired();
                a.finalizeSpawn(b.level, b.level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
                b.level.addFreshEntity(a);
            }
        }
    }

    // ------------------------------------------------------------------ maisons
    private record Wood(Block planks, Block log, Block stairs, Block slab, Block fence, Block door) {}

    private static final Wood[] WOODS = {
            new Wood(Blocks.OAK_PLANKS, Blocks.OAK_LOG, Blocks.OAK_STAIRS, Blocks.OAK_SLAB, Blocks.OAK_FENCE, Blocks.OAK_DOOR),
            new Wood(Blocks.SPRUCE_PLANKS, Blocks.SPRUCE_LOG, Blocks.SPRUCE_STAIRS, Blocks.SPRUCE_SLAB, Blocks.SPRUCE_FENCE, Blocks.SPRUCE_DOOR),
            new Wood(Blocks.BIRCH_PLANKS, Blocks.STRIPPED_OAK_LOG, Blocks.DARK_OAK_STAIRS, Blocks.DARK_OAK_SLAB, Blocks.DARK_OAK_FENCE, Blocks.DARK_OAK_DOOR),
            new Wood(Blocks.BRICKS, Blocks.STONE_BRICKS, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB, Blocks.OAK_FENCE, Blocks.SPRUCE_DOOR),
            new Wood(Blocks.WHITE_TERRACOTTA, Blocks.STRIPPED_SPRUCE_LOG, Blocks.BRICK_STAIRS, Blocks.BRICK_SLAB, Blocks.SPRUCE_FENCE, Blocks.OAK_DOOR)};

    /** Toit à deux pentes au-dessus du rectangle [x0..x1] x [z0..z1], faîtage le long des x. */
    private void roof(int x0, int x1, int z0, int z1, int y, Wood w) {
        for (int i = 0; z0 - 1 + i <= z1 + 1 - i; i++) {
            int south = z0 - 1 + i, north = z1 + 1 - i;
            if (south == north) {
                fill(x0 - 1, y + i, south, x1 + 1, y + i, south, w.slab());
            } else {
                fill(x0 - 1, y + i, south, x1 + 1, y + i, south, B.stairs(w.stairs(), Direction.SOUTH));
                fill(x0 - 1, y + i, north, x1 + 1, y + i, north, B.stairs(w.stairs(), Direction.NORTH));
                for (int z = south + 1; z < north; z++) {                              // pignons
                    put(x0, y + i, z, w.planks());
                    put(x1, y + i, z, w.planks());
                }
            }
        }
    }

    /** Petite maison, porte au milieu du côté des z croissants. */
    private void house(int x0, int z0, int width, int depth, Wood w, boolean inhabited) {
        int x1 = x0 + width - 1, z1 = z0 + depth - 1, door = x0 + width / 2;
        fill(x0, -1, z0, x1, -1, z1, Blocks.COBBLESTONE);
        walls(x0, 0, z0, x1, 3, z1, w.planks());
        for (int[] c : new int[][]{{x0, z0}, {x1, z0}, {x0, z1}, {x1, z1}}) {
            fill(c[0], 0, c[1], c[0], 3, c[1], w.log());
        }
        for (int x = x0 + 2; x < x1 - 1; x += 3) {
            put(x, 1, z0, Blocks.GLASS);
            if (x != door) {
                put(x, 1, z1, Blocks.GLASS);
            }
        }
        put(x0, 1, z0 + depth / 2, Blocks.GLASS);
        put(x1, 1, z0 + depth / 2, Blocks.GLASS);
        BlockState d = B.facing(w.door(), Direction.NORTH);
        put(door, 0, z1, d);
        put(door, 1, z1, d.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        fill(x0 + 1, 3, z0 + 1, x1 - 1, 3, z1 - 1, w.planks());                        // plafond
        roof(x0, x1, z0, z1, 4, w);
        put(x0 + 1, 2, z0 + 1, Blocks.LANTERN);
        put(x0 + 1, 0, z0 + 1, Blocks.CRAFTING_TABLE);
        put(x0 + 2, 0, z0 + 1, Blocks.FURNACE);
        b.chest(wx(x1 - 1, z0 + 1), 0, wz(x1 - 1, z0 + 1), rot.rotate(Direction.SOUTH), "city_house", false);
        fill(x1 - 1, 0, z1 - 2, x1 - 1, 0, z1 - 1, Blocks.RED_WOOL);                  // lit de fortune
        if (inhabited) {
            b.bot(wx(door, z1 + 1), 0, wz(door, z1 + 1), Faction.CIVILIAN, BotRole.CIVILIAN, 10);
        }
    }

    // ------------------------------------------------------------------ ferme, champs, hameau
    /**
     * Ferme européenne (72 x 72) sans silo industriel : chemin de terre, haies et murets, mare, corps de ferme en pierre,
     * grange avec appentis et fenil, hangar à matériel et son tracteur, serres tunnels, planches de légumes bâchées, champ de
     * céréales irrégulier, balles enrubannées, pré, pommier et poulailler. La route arrive par le sud.
     */
    private void farm() {
        clear(Blocks.GRASS_BLOCK);
        boundaries();
        // chemin de terre et cour
        for (int z = 26; z < size; z++) {
            fill(33 + (z / 9) % 2, -1, z, 36 + (z / 9) % 2, -1, z, Blocks.DIRT_PATH);
        }
        for (int x = 18; x <= 46; x++) {
            for (int z = 20; z <= 36; z++) {
                put(x, -1, z, Math.floorMod(x * 13 + z * 7, 5) == 0 ? Blocks.GRAVEL : Blocks.COARSE_DIRT);
            }
        }
        farmhouse(5, 8);
        barn(43, 5);
        equipmentShed(5, 26);
        for (int k = 0; k < 3; k++) {
            polytunnel(48, 27 + k * 8, k == 2 ? 14 : 17);
        }
        vegetables(42, 54);
        cereals();
        meadow(23, 3);
        appleTree(27, 24);
        coop(23, 40);
        pond(10, 41);
        bales(42, 40);
        for (int[] l : new int[][]{{20, 17}, {41, 24}, {19, 35}, {46, 50}, {33, 56}}) {
            gooseneck(l[0], l[1]);
        }
        b.bot(wx(14, 20), 0, wz(14, 20), Faction.CIVILIAN, BotRole.CIVILIAN, 14);
    }

    /** Haies vives au nord et sur les côtés, muret de pierres sèches en façade, ouvert sur le chemin. */
    private void boundaries() {
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int i = 0; i < size; i++) {
            for (int[] c : new int[][]{{i, 0}, {0, i}, {size - 1, i}}) {
                if (Math.floorMod(c[0] * 7 + c[1] * 11, 13) != 0) {
                    put(c[0], 0, c[1], leaves);
                    if (Math.floorMod(c[0] + c[1], 3) != 0) {
                        put(c[0], 1, c[1], leaves);
                    }
                }
            }
            if (i < 31 || i > 40) {
                put(i, 0, size - 1, Math.floorMod(i * 5, 7) == 0 ? Blocks.MOSSY_COBBLESTONE_WALL : Blocks.COBBLESTONE_WALL);
            }
        }
    }

    private Block stone(int x, int y, int z) {
        int n = Math.floorMod(x * 31 + y * 17 + z * 13, 11);
        return n < 5 ? Blocks.COBBLESTONE : n < 8 ? Blocks.STONE_BRICKS : n < 9 ? Blocks.MOSSY_COBBLESTONE : n < 10 ? Blocks.ANDESITE : Blocks.STONE;
    }

    /** Corps de ferme de 14 x 10 en pierre, volets, cheminée et cuisine rustique ; porte au sud. */
    private void farmhouse(int x0, int z0) {
        int x1 = x0 + 13, z1 = z0 + 9, door = x0 + 6;
        fill(x0, -1, z0, x1, -1, z1, Blocks.SPRUCE_PLANKS);
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (x == x0 || x == x1 || z == z0 || z == z1) {
                    for (int y = 0; y <= 3; y++) {
                        put(x, y, z, stone(x, y, z));
                    }
                }
            }
        }
        for (int x : new int[]{x0 + 2, x0 + 10}) {                                     // fenêtres à volets verts
            for (int z : new int[]{z0, z1}) {
                put(x, 1, z, Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true));
                put(x, 2, z, Blocks.GLASS_PANE.defaultBlockState().setValue(BlockStateProperties.EAST, true).setValue(BlockStateProperties.WEST, true));
                Direction out = z == z0 ? Direction.NORTH : Direction.SOUTH;
                for (int y = 1; y <= 2; y++) {
                    for (int side : new int[]{-1, 1}) {
                        put(x + side, y, z + out.getStepZ(), B.facing(Blocks.WARPED_TRAPDOOR, out).setValue(BlockStateProperties.OPEN, true));
                    }
                }
            }
        }
        BlockState d = B.facing(Blocks.OAK_DOOR, Direction.NORTH);
        put(door, 0, z1, d);
        put(door, 1, z1, d.setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
        fill(x0 + 1, 4, z0 + 1, x1 - 1, 4, z1 - 1, Blocks.SPRUCE_PLANKS);              // plafond
        for (int i = 0; z0 - 1 + i <= z1 + 1 - i; i++) {                                // toit à deux pans et pignons
            int north = z0 - 1 + i, south = z1 + 1 - i;
            if (north == south) {
                fill(x0 - 1, 4 + i, north, x1 + 1, 4 + i, north, Blocks.DEEPSLATE_TILE_SLAB);
                break;
            }
            fill(x0 - 1, 4 + i, north, x1 + 1, 4 + i, north, B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.SOUTH));
            fill(x0 - 1, 4 + i, south, x1 + 1, 4 + i, south, B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.NORTH));
            for (int z = north + 1; z < south; z++) {
                put(x0, 4 + i, z, stone(x0, 4 + i, z));
                put(x1, 4 + i, z, stone(x1, 4 + i, z));
            }
        }
        fill(x0 + 1, 0, z0 + 2, x0 + 1, 11, z0 + 2, Blocks.BRICKS);                     // cheminée et son âtre
        put(x0 + 1, 12, z0 + 2, Blocks.CAMPFIRE.defaultBlockState());
        put(x0 + 1, 0, z0 + 3, Blocks.FURNACE);
        put(x0 + 1, 0, z0 + 4, Blocks.SMOKER);
        put(x0 + 1, 0, z0 + 5, Blocks.WATER_CAULDRON.defaultBlockState().setValue(net.minecraft.world.level.block.LayeredCauldronBlock.LEVEL, 3));
        put(x0 + 1, 0, z0 + 6, Blocks.CRAFTING_TABLE);
        put(x0 + 1, 2, z0 + 5, Blocks.FLOWER_POT);
        fill(x0 + 4, 0, z0 + 4, x0 + 5, 0, z0 + 4, Blocks.SPRUCE_FENCE);                // table et chaises
        fill(x0 + 4, 1, z0 + 4, x0 + 5, 1, z0 + 4, Blocks.SPRUCE_PRESSURE_PLATE);
        put(x0 + 3, 0, z0 + 4, B.stairs(Blocks.SPRUCE_STAIRS, Direction.WEST));
        put(x0 + 6, 0, z0 + 4, B.stairs(Blocks.SPRUCE_STAIRS, Direction.EAST));
        BlockState bed = B.facing(Blocks.RED_BED, Direction.NORTH);
        put(x1 - 2, 0, z0 + 2, bed);
        put(x1 - 2, 0, z0 + 1, bed.setValue(BlockStateProperties.BED_PART, net.minecraft.world.level.block.state.properties.BedPart.HEAD));
        b.chest(wx(x1 - 1, z0 + 1), 0, wz(x1 - 1, z0 + 1), rot.rotate(Direction.SOUTH), "city_house", false);
        put(x0 + 5, 3, z0 + 4, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        put(x0 + 10, 3, z0 + 5, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    /** Grange de 22 x 13 : stalles paillées, fenil à échelle et poulie, appentis de tôle au sud. */
    private void barn(int x0, int z0) {
        int x1 = x0 + 21, z1 = z0 + 12;
        fill(x0, -1, z0, x1, -1, z1, Blocks.COARSE_DIRT);
        walls(x0, 0, z0, x1, 1, z1, Blocks.STONE_BRICKS);
        walls(x0, 2, z0, x1, 6, z1, Blocks.DARK_OAK_PLANKS);
        for (int x = x0; x <= x1; x += 3) {
            fill(x, 0, z0, x, 6, z0, Blocks.STRIPPED_SPRUCE_LOG);
            fill(x, 0, z1, x, 6, z1, Blocks.STRIPPED_SPRUCE_LOG);
        }
        fill(x0 + 9, 0, z1, x0 + 12, 3, z1, Blocks.AIR);                               // grande porte
        fill(x0, 0, z0 + 5, x0, 3, z0 + 7, Blocks.AIR);
        for (int i = 0; i <= 7; i++) {                                                  // grand toit
            int north = z0 - 1 + i, south = z1 + 1 - i;
            fill(x0 - 1, 7 + i, north, x1 + 1, 7 + i, north, B.stairs(Blocks.SPRUCE_STAIRS, Direction.SOUTH));
            fill(x0 - 1, 7 + i, south, x1 + 1, 7 + i, south, B.stairs(Blocks.SPRUCE_STAIRS, Direction.NORTH));
            for (int z = north + 1; z < south; z++) {
                put(x0, 7 + i, z, Blocks.DARK_OAK_PLANKS);
                put(x1, 7 + i, z, Blocks.DARK_OAK_PLANKS);
            }
        }
        for (int x = x0 + 1; x < x1; x += 4) {                                          // stalles et litière
            fill(x + 3, 0, z0 + 1, x + 3, 1, z0 + 4, Blocks.SPRUCE_FENCE);
            fill(x, 0, z0 + 1, x + 2, 0, z0 + 3, Blocks.YELLOW_CARPET);
            decor(x + 1, 0, z0 + 4, "feed_trough", Direction.SOUTH);
        }
        fill(x0 + 1, 4, z0 + 1, x1 - 1, 4, z0 + 5, Blocks.SPRUCE_PLANKS);               // fenil
        fill(x0 + 2, 5, z0 + 1, x0 + 8, 6, z0 + 3, Blocks.HAY_BLOCK);
        fill(x1 - 6, 5, z0 + 1, x1 - 2, 5, z0 + 3, Blocks.HAY_BLOCK);
        fill(x0 + 14, 0, z0 + 6, x0 + 14, 4, z0 + 6, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        fill(x0 + 14, 4, z0 + 5, x0 + 14, 4, z0 + 5, Blocks.SPRUCE_PLANKS);
        put(x0 + 14, 4, z0 + 6, Blocks.LADDER.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
        fill(x0 + 11, 10, z1 - 2, x0 + 11, 10, z1 + 2, Blocks.STRIPPED_SPRUCE_LOG.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Z));                 // poutre de levage
        for (int y = 6; y <= 9; y++) {
            put(x0 + 11, y, z1 + 2, Blocks.CHAIN.defaultBlockState());
        }
        put(x0 + 11, 5, z1 + 2, Blocks.HAY_BLOCK);
        for (int x = x0 + 4; x < x1; x += 7) {
            put(x, 3, z0 + 7, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        }
        b.chest(wx(x1 - 1, z1 - 1), 0, wz(x1 - 1, z1 - 1), rot.rotate(Direction.WEST), "camp_supplies", true);
        fill(x0, 3, z1 + 3, x0 + 7, 3, z1 + 4, Blocks.IRON_TRAPDOOR);                   // appentis en tôle
        fill(x0, 4, z1 + 1, x0 + 7, 4, z1 + 2, Blocks.IRON_TRAPDOOR);
        for (int x : new int[]{x0, x0 + 7}) {
            fill(x, 0, z1 + 4, x, 2, z1 + 4, Blocks.SPRUCE_FENCE);
        }
        fill(x0 + 1, 0, z1 + 1, x0 + 3, 0, z1 + 2, Blocks.HAY_BLOCK);
    }

    /** Hangar ouvert à l'est : le tracteur et sa remorque, une charrue, des outils. */
    private void equipmentShed(int x0, int z0) {
        int x1 = x0 + 12, z1 = z0 + 9;
        fill(x0, -1, z0, x1, -1, z1, Blocks.COARSE_DIRT);
        fill(x0, 0, z0, x0, 3, z1, Blocks.SPRUCE_PLANKS);
        fill(x0, 0, z0, x1, 3, z0, Blocks.SPRUCE_PLANKS);
        fill(x0, 0, z1, x1, 3, z1, Blocks.SPRUCE_PLANKS);
        for (int x = x0; x <= x1; x += 4) {
            fill(x, 0, z0, x, 3, z0, Blocks.SPRUCE_LOG);
            fill(x, 0, z1, x, 3, z1, Blocks.SPRUCE_LOG);
        }
        fill(x0 - 1, 4, z0 - 1, x1 + 1, 4, z1 + 1, Blocks.DEEPSLATE_TILE_SLAB);
        put(x0 + 1, 0, z0 + 1, Blocks.ANVIL);
        put(x0 + 1, 0, z0 + 2, Blocks.SMITHING_TABLE);
        put(x0 + 1, 0, z0 + 3, Blocks.BARREL);
        b.chest(wx(x0 + 1, z0 + 6), 0, wz(x0 + 1, z0 + 6), rot.rotate(Direction.EAST), "camp_supplies", true);
        put(x0 + 4, 0, z1 - 1, Blocks.GRINDSTONE);
        fill(x0 + 6, 0, z1 - 2, x0 + 8, 0, z1 - 2, Blocks.IRON_BARS);                   // herse
        put(x0 + 7, 3, z0 + 5, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        float yaw = switch (rot) {                                                      // nez vers la sortie (est local)
            case CLOCKWISE_90 -> 0;
            case CLOCKWISE_180 -> 90;
            case COUNTERCLOCKWISE_90 -> 180;
            default -> -90;
        };
        b.vehicle(wx(x0 + 10, z0 + 4), 0, wz(x0 + 10, z0 + 4), VehicleEntity.Type.TRACTOR, yaw, v -> v.setTrailer(true));
    }

    /** Serre tunnel : arceaux blancs, deux rangs cultivés et goutte-à-goutte. */
    private void polytunnel(int x0, int z0, int length) {
        int[][] arch = {{0, 0}, {0, 1}, {1, 2}, {2, 3}, {3, 3}, {4, 2}, {5, 1}, {5, 0}};
        for (int x = x0; x < x0 + length; x++) {
            for (int[] a : arch) {
                put(x, a[1], z0 + a[0], (x - x0) % 4 == 0 ? Blocks.WHITE_CONCRETE : Blocks.WHITE_STAINED_GLASS);
            }
        }
        Block crop = pick(new Block[]{Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS});
        crops(x0, z0 + 1, x0 + length - 1, z0 + 1, crop, true);
        crops(x0, z0 + 4, x0 + length - 1, z0 + 4, crop, true);
        for (int x = x0; x < x0 + length; x++) {
            fill(x, -1, z0 + 2, x, -1, z0 + 3, Blocks.COARSE_DIRT);
            put(x, 0, z0 + 2, Blocks.AIR);
        }
        put(x0 + length / 2, 2, z0 + 2, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
        fill(x0, 0, z0 + 1, x0, 1, z0 + 4, Blocks.AIR);                                // entrée
    }

    /** Planches de légumes, une sur deux sous bâche noire ou blanche. */
    private void vegetables(int x0, int z0) {
        Block[] crop = {Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS};
        for (int row = 0; row < 5; row++) {
            int z = z0 + row * 3;
            if (row % 2 == 0) {
                crops(x0, z, x0 + 24, z + 1, crop[row % 3], true);
            } else {
                Block cover = row == 1 ? Blocks.BLACK_CARPET : Blocks.WHITE_CARPET;
                fill(x0, -1, z, x0 + 24, -1, z + 1, Blocks.FARMLAND);
                fill(x0, 0, z, x0 + 24, 0, z + 1, cover);
                for (int x = x0 + 2; x < x0 + 24; x += 4) {
                    put(x, -1, z, Blocks.ROOTED_DIRT);
                    put(x, 0, z, Blocks.FERN);                                          // plants sortant de la bâche
                }
            }
        }
    }

    /** Champ de blé au contour irrégulier, avec son épouvantail. */
    private void cereals() {
        for (int x = 3; x <= 30; x++) {
            int near = 49 + (int) Math.round(3 * Math.sin(x * 0.33)) + x / 9;
            int far = size - 4 - Math.abs(x - 14) / 5;
            crops(x, near, x, far, Blocks.WHEAT, true);
        }
        decor(16, 0, 60, "scarecrow_field", Direction.EAST);
    }

    private void meadow(int x0, int z0) {
        int x1 = x0 + 16, z1 = z0 + 15;
        walls(x0, 0, z0, x1, 0, z1, Blocks.OAK_FENCE);
        put(x0 + 8, 0, z1, Blocks.OAK_FENCE_GATE.defaultBlockState());
        decor(x0 + 2, 0, z0 + 2, "water_trough", Direction.SOUTH);
        decor(x1 - 2, 0, z1 - 2, "hay_bale_roll", Direction.NORTH);
        for (int i = 0; i < 24; i++) {
            put(x0 + 1 + r.nextInt(15), 0, z0 + 1 + r.nextInt(14), r.nextBoolean() ? Blocks.SHORT_GRASS : Blocks.OXEYE_DAISY);
        }
        animals(x0 + 5, z0 + 6, r.nextBoolean() ? EntityType.COW : EntityType.SHEEP, 4);
    }

    /** Pommier en fleurs, chargé de quelques fruits tombés. */
    private void appleTree(int x, int z) {
        BlockState leaves = Blocks.FLOWERING_AZALEA_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        fill(x, 0, z, x, 3, z, Blocks.OAK_LOG);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                for (int dy = 2; dy <= 5; dy++) {
                    if (dx * dx + dz * dz + (dy - 3.5) * (dy - 3.5) <= 6.5 && !(dx == 0 && dz == 0 && dy <= 3)) {
                        put(x + dx, dy, z + dz, leaves);
                    }
                }
            }
        }
        put(x + 2, 0, z + 1, Blocks.POTTED_RED_TULIP);
        b.chest(wx(x - 2, z + 1), 0, wz(x - 2, z + 1), rot.rotate(Direction.SOUTH), "camp_supplies", true);
    }

    private void coop(int x0, int z0) {
        walls(x0, 0, z0, x0 + 7, 0, z0 + 7, Blocks.OAK_FENCE);
        put(x0 + 7, 0, z0 + 3, Blocks.OAK_FENCE_GATE.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST));
        walls(x0 + 1, 0, z0 + 1, x0 + 3, 1, z0 + 3, Blocks.OAK_PLANKS);
        fill(x0 + 3, 0, z0 + 2, x0 + 3, 0, z0 + 2, Blocks.AIR);
        fill(x0 + 1, 2, z0 + 1, x0 + 3, 2, z0 + 3, Blocks.SPRUCE_SLAB);
        put(x0 + 2, 0, z0 + 2, Blocks.HAY_BLOCK);
        animals(x0 + 4, z0 + 4, EntityType.CHICKEN, 4);
    }

    private void pond(int cx, int cz) {
        for (int dx = -7; dx <= 7; dx++) {
            for (int dz = -5; dz <= 5; dz++) {
                double d = dx * dx / 40.0 + dz * dz / 18.0 + 0.12 * Math.sin(dx * 1.7 + dz);
                if (d < 1) {
                    put(cx + dx, -1, cz + dz, Blocks.WATER);
                    put(cx + dx, -2, cz + dz, d < 0.5 ? Blocks.WATER : Blocks.CLAY);
                    put(cx + dx, -3, cz + dz, Blocks.CLAY);
                    if (Math.floorMod(dx * 5 + dz * 3, 11) == 0) {
                        put(cx + dx, 0, cz + dz, Blocks.LILY_PAD);
                    }
                } else if (d < 1.4) {
                    put(cx + dx, -1, cz + dz, Blocks.COARSE_DIRT);
                    if (Math.floorMod(dx * 3 + dz * 7, 5) == 0) {
                        put(cx + dx, 0, cz + dz, Blocks.TALL_GRASS.defaultBlockState());
                        put(cx + dx, 1, cz + dz, Blocks.TALL_GRASS.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                    }
                }
            }
        }
    }

    /** Ensilage enrubanné (blanc et noir) et balles de paille. */
    private void bales(int x0, int z0) {
        for (int i = 0; i < 4; i++) {
            Block wrap = i % 3 == 2 ? Blocks.BLACK_CONCRETE_POWDER : Blocks.WHITE_CONCRETE;
            int z = z0 + i * 3;
            fill(x0, 0, z, x0 + 1, 0, z + 1, wrap);
            if (i < 2) {
                fill(x0, 1, z, x0 + 1, 1, z + 1, wrap);
            }
        }
        for (int i = 0; i < 3; i++) {
            put(x0 - 3, 0, z0 + i * 2, Blocks.HAY_BLOCK.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.X));
        }
        put(x0 - 3, 1, z0 + 2, Blocks.HAY_BLOCK.defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Z));
    }

    /** Lampe de ferme en col de cygne, à lumière chaude. */
    private void gooseneck(int x, int z) {
        fill(x, 0, z, x, 3, z, Blocks.SPRUCE_FENCE);
        put(x + 1, 3, z, Blocks.SPRUCE_FENCE);
        put(x + 1, 2, z, Blocks.LANTERN.defaultBlockState().setValue(BlockStateProperties.HANGING, true));
    }

    private void disc(int cx, int cz, int y, int radius, Block block) {
        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz <= radius * radius + 1) {
                    put(cx + dx, y, cz + dz, block);
                }
            }
        }
    }

    /** Parcelle cultivée ; `flat` : sur le terre-plein, sinon en suivant le relief. */
    private void crops(int x0, int z0, int x1, int z1, Block crop, boolean flat) {
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                if (!here(x, z)) {
                    continue;
                }
                int g = flat ? -1 : ground(x, z);
                put(x, g, z, Blocks.FARMLAND.defaultBlockState().setValue(FarmBlock.MOISTURE, 7));
                int noise = Math.floorMod(x * 31 + z * 17, 7);
                BlockState s = crop.defaultBlockState();
                if (crop instanceof CropBlock c) {
                    s = c.getStateForAge(Math.max(0, c.getMaxAge() - (noise < 2 ? 2 : 0)));
                }
                put(x, g + 1, z, s);
                fill(x, g + 2, z, x, g + 3, z, Blocks.AIR);
            }
        }
    }

    private void fields() {
        Block[] choice = {Blocks.WHEAT, Blocks.WHEAT, Blocks.CARROTS, Blocks.POTATOES, Blocks.BEETROOTS, Blocks.SUNFLOWER, Blocks.HAY_BLOCK,
                Blocks.COARSE_DIRT};
        int half = size / 2;
        int[][] plots = {{2, 2}, {half + 1, 2}, {2, half + 1}, {half + 1, half + 1}};
        for (int[] p : plots) {
            Block crop = pick(choice);
            int x1 = p[0] + half - 4, z1 = p[1] + half - 4;
            if (crop == Blocks.SUNFLOWER) {
                for (int x = p[0]; x <= x1; x++) {
                    for (int z = p[1]; z <= z1; z += 2) {
                        if (here(x, z)) {
                            int g = ground(x, z);
                            put(x, g, z, Blocks.GRASS_BLOCK);
                            put(x, g + 1, z, Blocks.SUNFLOWER.defaultBlockState());
                            put(x, g + 2, z, Blocks.SUNFLOWER.defaultBlockState().setValue(DoublePlantBlock.HALF, DoubleBlockHalf.UPPER));
                        }
                    }
                }
            } else if (crop == Blocks.HAY_BLOCK || crop == Blocks.COARSE_DIRT) {
                for (int x = p[0]; x <= x1; x++) {
                    for (int z = p[1]; z <= z1; z++) {
                        if (here(x, z)) {
                            int g = ground(x, z);
                            put(x, g, z, Blocks.COARSE_DIRT);
                            fill(x, g + 1, z, x, g + 3, z, Blocks.AIR);
                            if (crop == Blocks.HAY_BLOCK && x % 6 == 3 && z % 5 == 2) {
                                decor(x, g + 1, z, "hay_bale_roll", z % 2 == 0 ? Direction.NORTH : Direction.EAST);
                            }
                        }
                    }
                }
            } else {
                crops(p[0], p[1], x1, z1, crop, false);
            }
        }
        // chemins en croix et haies tout autour
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int i = 0; i < size; i++) {
            for (int[] c : new int[][]{{i, half - 1}, {i, half}, {half - 1, i}, {half, i}}) {
                if (here(c[0], c[1])) {
                    int g = ground(c[0], c[1]);
                    put(c[0], g, c[1], Blocks.DIRT_PATH);
                    fill(c[0], g + 1, c[1], c[0], g + 3, c[1], Blocks.AIR);
                }
            }
            for (int[] c : new int[][]{{i, 0}, {i, size - 1}, {0, i}, {size - 1, i}}) {
                if (Math.abs(i - half) > 2 && here(c[0], c[1])) {
                    int g = ground(c[0], c[1]);
                    put(c[0], g + 1, c[1], leaves);
                    if (i % 9 == 0) {
                        fill(c[0], g + 1, c[1], c[0], g + 3, c[1], Blocks.OAK_LOG);
                        fill(c[0], g + 4, c[1], c[0], g + 5, c[1], leaves);
                    }
                }
            }
        }
        int g = ground(half + 3, half + 3);
        decor(half + 3, g + 1, half + 3, "scarecrow_field", Direction.SOUTH);
    }

    private void hamlet() {
        clear(Blocks.GRASS_BLOCK);
        fill(22, -1, 0, 24, -1, size - 1, Blocks.DIRT_PATH);
        fill(0, -1, 22, size - 1, -1, 24, Blocks.DIRT_PATH);
        house(5, 10, 9, 8, pick(WOODS), true);
        house(32, 9, 8, 9, pick(WOODS), false);
        house(7, 31, 8, 8, pick(WOODS), false);
        house(33, 32, 9, 8, pick(WOODS), true);
        // chapelle et clocher
        walls(12, 0, 2, 18, 5, 14, Blocks.WHITE_TERRACOTTA);
        fill(12, -1, 2, 18, -1, 14, Blocks.STONE_BRICKS);
        for (int z = 5; z <= 11; z += 3) {
            fill(12, 1, z, 12, 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
            fill(18, 1, z, 18, 3, z, Blocks.LIGHT_BLUE_STAINED_GLASS);
        }
        fill(15, 0, 14, 15, 2, 14, Blocks.AIR);
        for (int i = 0; i <= 3; i++) {
            fill(12 + i, 6 + i, 2, 12 + i, 6 + i, 14, B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.EAST));
            fill(18 - i, 6 + i, 2, 18 - i, 6 + i, 14, i == 3 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                    : B.stairs(Blocks.DEEPSLATE_TILE_STAIRS, Direction.WEST));
        }
        walls(13, 6, 11, 17, 12, 14, Blocks.WHITE_TERRACOTTA);
        put(15, 11, 14, Blocks.AIR);
        put(15, 11, 13, Blocks.BELL);
        fill(14, 13, 12, 16, 14, 13, Blocks.DEEPSLATE_TILES);
        fill(15, 15, 12, 15, 17, 12, Blocks.IRON_BARS);
        for (int x = 13; x <= 14; x++) {
            fill(x, 0, 4, x, 0, 10, Blocks.SPRUCE_STAIRS);
            fill(30 - x, 0, 4, 30 - x, 0, 10, Blocks.SPRUCE_STAIRS);
        }
        // puits, lampadaires, bancs
        walls(27, 0, 27, 30, 0, 30, Blocks.COBBLESTONE);
        fill(28, -3, 28, 29, -1, 29, Blocks.WATER);
        for (int[] c : new int[][]{{27, 27}, {30, 30}, {27, 30}, {30, 27}}) {
            fill(c[0], 1, c[1], c[0], 2, c[1], Blocks.OAK_FENCE);
        }
        fill(27, 3, 27, 30, 3, 30, Blocks.SPRUCE_SLAB);
        for (int[] c : new int[][]{{20, 20}, {26, 20}, {20, 26}, {26, 34}, {34, 20}, {12, 26}}) {
            fill(c[0], 0, c[1], c[0], 2, c[1], Blocks.DARK_OAK_FENCE);
            put(c[0], 3, c[1], Blocks.LANTERN);
        }
        put(19, 0, 26, B.stairs(Blocks.OAK_STAIRS, Direction.SOUTH));
        put(20, 0, 30, Blocks.COMPOSTER);
        decor(30, 0, 19, "water_trough", Direction.NORTH);
    }

    private void windmill() {
        clear(Blocks.GRASS_BLOCK);
        for (int y = 0; y <= 11; y++) {
            int radius = y < 6 ? 4 : 3;
            disc(8, 7, y, radius, y % 6 == 5 ? Blocks.SPRUCE_PLANKS : Blocks.STONE_BRICKS);
            if (y % 6 != 5) {
                disc(8, 7, y, radius - 1, Blocks.AIR);
            }
        }
        for (int i = 0; i <= 3; i++) {
            disc(8, 7, 12 + i, 3 - i, Blocks.SPRUCE_PLANKS);
        }
        fill(8, 0, 10, 8, 1, 11, Blocks.AIR);
        put(8, 3, 11, Blocks.GLASS);
        put(8, 8, 10, Blocks.GLASS);
        // ailes, devant la tour (moyeu à 9 de haut)
        put(8, 9, 11, Blocks.DARK_OAK_LOG);
        put(8, 9, 12, Blocks.DARK_OAK_LOG);
        for (int i = 1; i <= 6; i++) {
            for (int[] d : new int[][]{{1, 1}, {-1, 1}, {1, -1}, {-1, -1}}) {
                put(8 + d[0] * i, 9 + d[1] * i, 12, Blocks.DARK_OAK_FENCE);
                if (i > 1) {
                    put(8 + d[0] * i, 9 + d[1] * (i - 1), 12, Blocks.WHITE_WOOL);
                }
            }
        }
        b.chest(wx(7, 7), 0, wz(7, 7), rot.rotate(Direction.SOUTH), "camp_supplies", true);
        put(9, 0, 7, Blocks.HAY_BLOCK);
        decor(2, 0, 13, "hay_bale_roll", Direction.EAST);
        fill(8, -1, 11, 8, -1, size - 1, Blocks.DIRT_PATH);
    }

    private void waterTower() {
        clear(Blocks.GRASS_BLOCK);
        for (int[] c : new int[][]{{3, 3}, {8, 3}, {3, 8}, {8, 8}}) {
            fill(c[0], 0, c[1], c[0], 9, c[1], Blocks.SPRUCE_LOG);
        }
        for (int y = 3; y <= 6; y += 3) {
            walls(3, y, 3, 8, y, 8, Blocks.IRON_BARS);
        }
        fill(2, 10, 2, 9, 10, 9, Blocks.SPRUCE_PLANKS);
        walls(2, 11, 2, 9, 15, 9, Blocks.STRIPPED_SPRUCE_WOOD);
        walls(2, 12, 2, 9, 12, 9, Blocks.IRON_BLOCK);
        fill(3, 11, 3, 8, 14, 8, Blocks.WATER);
        fill(3, 16, 3, 8, 16, 8, Blocks.SPRUCE_SLAB);
        fill(4, 0, 2, 4, 10, 2, B.facing(Blocks.LADDER, Direction.NORTH));
        decor(10, 0, 10, "ranch_pump", Direction.SOUTH);
    }

    private void station(boolean soviet) {
        clear(Blocks.GRAY_CONCRETE);
        // boutique
        Block wall = soviet ? Blocks.LIGHT_GRAY_CONCRETE : Blocks.WHITE_CONCRETE, trim = soviet ? Blocks.RED_CONCRETE : Blocks.CYAN_CONCRETE;
        walls(5, 0, 2, 18, 3, 9, wall);
        fill(5, 4, 2, 18, 4, 9, trim);
        fill(7, 1, 9, 16, 2, 9, Blocks.GLASS);
        fill(11, 0, 9, 12, 2, 9, Blocks.AIR);
        fill(7, 0, 4, 7, 1, 7, Blocks.BARREL);
        put(16, 0, 7, Blocks.SMOOTH_STONE);
        put(16, 1, 7, Blocks.LANTERN);
        put(11, 3, 5, Blocks.SEA_LANTERN);
        b.chest(wx(17, 3), 0, wz(17, 3), rot.rotate(Direction.WEST), "city_shop", false);
        // auvent et pompes
        for (int x : new int[]{5, 18}) {
            fill(x, 0, 15, x, 4, 15, Blocks.IRON_BLOCK);
        }
        fill(4, 5, 12, 19, 5, 18, wall);
        walls(4, 5, 12, 19, 5, 18, trim);
        put(9, 4, 15, Blocks.SEA_LANTERN);
        put(14, 4, 15, Blocks.SEA_LANTERN);
        for (int x : new int[]{9, 14}) {
            fill(x, -1, 14, x, -1, 16, Blocks.SMOOTH_STONE);
            decor(x, 0, 15, soviet ? "soviet_fuel_pump" : "retro_gas_pump", Direction.SOUTH);
        }
        // enseigne au bord de la route
        fill(2, 0, 21, 2, 6, 21, Blocks.IRON_BARS);
        fill(1, 7, 21, 4, 8, 21, trim);
        put(2, 8, 22, Blocks.LANTERN);
        b.vehicle(wx(12, 17), 0, wz(12, 17), soviet ? VehicleEntity.Type.JEEP : VehicleEntity.Type.SEDAN, rot.ordinal() * 90 + 90);
        decor(20, 0, 5, "wrecked_car_shell", Direction.WEST);
    }

    // ------------------------------------------------------------------ guerre, ruines, divers
    private void battlefield() {
        // terre retournée
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                if (!here(x, z)) {
                    continue;
                }
                int n = Math.floorMod((x * 73 ^ z * 179) + x * z, 23);
                if (n < 9 && Math.hypot(x - size / 2.0, z - size / 2.0) < size / 2.0 - 1) {
                    int g = ground(x, z);
                    put(x, g, z, n < 5 ? Blocks.COARSE_DIRT : n < 7 ? Blocks.GRAVEL : Blocks.ROOTED_DIRT);
                    fill(x, g + 1, z, x, g + 2, z, Blocks.AIR);
                }
            }
        }
        // deux tranchées en zigzag, parapets face à face
        trench(12, 1);
        trench(size - 13, -1);
        // cratères
        for (int i = 0; i < 9; i++) {
            int cx = 6 + r.nextInt(size - 12), cz = 17 + r.nextInt(size - 34), radius = 2 + r.nextInt(3);
            for (int dx = -radius; dx <= radius; dx++) {
                for (int dz = -radius; dz <= radius; dz++) {
                    double d = Math.hypot(dx, dz);
                    if (d <= radius && here(cx + dx, cz + dz)) {
                        int g = ground(cx + dx, cz + dz), depth = (int) Math.round((radius - d) * 0.8);
                        fill(cx + dx, g - depth + 1, cz + dz, cx + dx, g + 2, cz + dz, Blocks.AIR);
                        put(cx + dx, g - depth, cz + dz, d < 1.5 ? Blocks.BLACKSTONE : Blocks.COARSE_DIRT);
                    }
                }
            }
        }
        // barbelés et hérissons
        for (int x = 3; x < size - 3; x++) {
            for (int z : new int[]{17, size - 18}) {
                if (here(x, z) && x % 11 > 2) {
                    put(x, ground(x, z) + 1, z, x % 3 == 0 ? Blocks.COBWEB : Blocks.IRON_BARS);
                }
            }
        }
        for (int i = 0; i < 6; i++) {
            int x = 5 + r.nextInt(size - 10), z = 18 + r.nextInt(size - 36), g = ground(x, z) + 1;
            put(x, g, z, Blocks.IRON_BARS);
            put(x, g + 1, z, Blocks.CHAIN);
            put(x - 1, g, z, Blocks.IRON_BARS);
            put(x + 1, g + 1, z, Blocks.IRON_BARS);
            put(x, g, z - 1, Blocks.IRON_BARS);
            put(x, g + 1, z + 1, Blocks.IRON_BARS);
        }
        wreck(10 + r.nextInt(8), 21);
        wreck(28 + r.nextInt(8), size - 24);
        // arbres calcinés
        for (int i = 0; i < 7; i++) {
            int x = 3 + r.nextInt(size - 6), z = 3 + r.nextInt(size - 6), g = ground(x, z), h = 3 + r.nextInt(4);
            fill(x, g + 1, z, x, g + h, z, Blocks.STRIPPED_DARK_OAK_LOG);
            put(x + 1, g + h - 1, z, Blocks.DARK_OAK_FENCE);
            put(x - 1, g + h - 2, z, Blocks.DARK_OAK_FENCE);
        }
    }

    private void trench(int line, int side) {
        for (int x = 2; x < size - 2; x++) {
            int z = line + Math.abs(x % 12 - 6) / 2;
            for (int dz = 0; dz <= 1; dz++) {
                if (here(x, z + dz)) {
                    int g = ground(x, z + dz);
                    fill(x, g - 1, z + dz, x, g + 2, z + dz, Blocks.AIR);
                    put(x, g - 2, z + dz, Blocks.SPRUCE_PLANKS);
                }
            }
            int lip = side > 0 ? z + 2 : z - 1;
            if (x % 7 != 0 && here(x, lip)) {
                int g = ground(x, lip);
                put(x, g + 1, lip, x % 2 == 0 ? Blocks.MUD_BRICKS.defaultBlockState() : Blocks.MUD_BRICK_SLAB.defaultBlockState());
            }
        }
        int cx = 8 + r.nextInt(size - 16), cz = line + Math.abs(cx % 12 - 6) / 2;
        b.chest(wx(cx, cz), ground(cx, cz) - 1, wz(cx, cz), rot.rotate(Direction.SOUTH), "military_crate", false);
    }

    /** Char détruit : caisse, chenilles, tourelle de travers, canon, fumée. */
    private void wreck(int x, int z) {
        int g = ground(x + 3, z + 2) + 1;
        Block hull = r.nextBoolean() ? Blocks.GREEN_TERRACOTTA : Blocks.BROWN_TERRACOTTA;
        fill(x, g, z, x + 6, g, z, Blocks.POLISHED_BLACKSTONE_SLAB);
        fill(x, g, z + 3, x + 6, g, z + 3, Blocks.POLISHED_BLACKSTONE_SLAB);
        fill(x, g, z + 1, x + 6, g + 1, z + 2, hull);
        fill(x + 2, g + 2, z + 1, x + 4, g + 2, z + 2, hull);
        put(x + 3, g + 2, z + 1, Blocks.BLACK_CONCRETE);
        put(x + 5, g + 1, z + 2, Blocks.BLACK_CONCRETE);
        fill(x + 5, g + 2, z + 1, x + 8, g + 2, z + 1, Blocks.IRON_BARS);
        put(x + 1, g + 2, z + 2, Blocks.CAMPFIRE);
    }

    private void ruins() {
        Block[] stone = {Blocks.STONE_BRICKS, Blocks.CRACKED_STONE_BRICKS, Blocks.MOSSY_STONE_BRICKS, Blocks.COBBLESTONE};
        clear(Blocks.GRASS_BLOCK);
        for (int i = 3; i <= 16; i++) {
            for (int[] c : new int[][]{{i, 3}, {i, 15}, {3, i - 0}, {16, i}}) {
                if (c[1] > 15) {
                    continue;
                }
                int h = Math.floorMod(c[0] * 13 + c[1] * 7, 5) - 1;
                for (int y = 0; y < h; y++) {
                    put(c[0], y, c[1], stone[Math.floorMod(c[0] + y * 3 + c[1], stone.length)]);
                }
            }
        }
        fill(14, 0, 5, 15, 8, 6, Blocks.BRICKS);
        for (int i = 0; i < 30; i++) {
            put(4 + r.nextInt(12), 0, 4 + r.nextInt(11), pick(new Block[]{Blocks.COBBLESTONE_SLAB, Blocks.STONE_BRICK_SLAB, Blocks.GRAVEL, Blocks.COBWEB}));
        }
        put(9, 0, 9, Blocks.CAMPFIRE);
        b.chest(wx(5, 5), 0, wz(5, 5), rot.rotate(Direction.SOUTH), "camp_supplies", false);
        decor(12, 0, 12, "rusted_car_wreck", Direction.WEST);
    }

    private void mast() {
        clear(Blocks.GRASS_BLOCK);
        fill(4, -1, 4, 11, -1, 11, Blocks.GRAY_CONCRETE);
        for (int y = 0; y <= 22; y++) {
            int in = y / 8;
            for (int[] c : new int[][]{{5 + in, 5 + in}, {10 - in, 5 + in}, {5 + in, 10 - in}, {10 - in, 10 - in}}) {
                put(c[0], y, c[1], y % 6 < 3 ? Blocks.RED_CONCRETE : Blocks.WHITE_CONCRETE);
            }
            if (y % 4 == 3) {
                walls(5 + in, y, 5 + in, 10 - in, y, 10 - in, Blocks.IRON_BARS);
            }
        }
        fill(7, 23, 7, 8, 23, 8, Blocks.IRON_BLOCK);
        put(7, 24, 7, Blocks.REDSTONE_LAMP);
        fill(8, 24, 8, 8, 27, 8, Blocks.LIGHTNING_ROD);
        walls(11, 0, 11, 14, 2, 14, Blocks.LIGHT_GRAY_CONCRETE);
        fill(11, 3, 11, 14, 3, 14, Blocks.SMOOTH_STONE_SLAB);
        fill(12, 0, 11, 12, 1, 11, Blocks.AIR);
        walls(1, 0, 1, 15, 1, 15, Blocks.IRON_BARS);
        fill(7, 0, 15, 8, 1, 15, Blocks.AIR);
    }

    private void pond() {
        double c = (size - 1) / 2.0;
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
        for (int x = 0; x < size; x++) {
            for (int z = 0; z < size; z++) {
                double d = Math.hypot((x - c) / 1.15, z - c) + Math.floorMod(x * 7 + z * 11, 3) * 0.4;
                if (!here(x, z) || d > c - 1) {
                    continue;
                }
                fill(x, 0, z, x, 8, z, Blocks.AIR);
                if (d < c - 3) {
                    put(x, -1, z, Blocks.WATER);
                    if (d < c - 6) {
                        put(x, -2, z, Blocks.WATER);
                        put(x, -3, z, Blocks.GRAVEL);
                    } else {
                        put(x, -2, z, Blocks.SAND);
                    }
                    if (Math.floorMod(x * 5 + z * 3, 19) == 0) {
                        put(x, 0, z, Blocks.LILY_PAD);
                    }
                } else {
                    put(x, -1, z, Math.floorMod(x + z, 3) == 0 ? Blocks.SAND : Blocks.GRASS_BLOCK);
                    if (Math.floorMod(x * 3 + z * 7, 5) == 0 && d < c - 2) {
                        put(x, 0, z, Blocks.SHORT_GRASS);
                    }
                }
            }
        }
        fill((int) c, -1, size - 8, (int) c + 1, -1, size - 3, Blocks.SPRUCE_PLANKS);       // ponton
        for (int[] t : new int[][]{{3, 4}, {size - 4, 6}, {4, size - 5}}) {                  // saules
            fill(t[0], 0, t[1], t[0], 4, t[1], Blocks.OAK_LOG);
            fill(t[0] - 2, 4, t[1] - 2, t[0] + 2, 4, t[1] + 2, leaves);
            fill(t[0] - 1, 5, t[1] - 1, t[0] + 1, 5, t[1] + 1, leaves);
            fill(t[0] - 2, 2, t[1], t[0] - 2, 3, t[1], leaves);
            fill(t[0] + 2, 2, t[1], t[0] + 2, 3, t[1], leaves);
        }
    }
}
