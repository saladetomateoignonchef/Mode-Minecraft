package fr.modeminecraft.world.city;

import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.List;

/**
 * Relief des façades, ajouté après la construction d'une parcelle pour casser l'effet « cube » : volets et appuis de fenêtre,
 * pots de fleurs, soubassement plus sombre, corniche en débord au sommet des murs, descentes d'eau aux angles, climatiseurs.
 * Les bâtiments militaires reçoivent des caméras et des sirènes à la place des volets et des fleurs.
 */
final class Facade {
    private Facade() {}

    /** Décoration d'un chunk : on ne lit et n'écrit que dans ce chunk (coordonnées 1 à 14, pour connaître les voisins). */
    static void apply(B b, int minX, int minZ, int minY, int maxY, boolean military, boolean soviet) {
        int x0 = minX - b.ox, z0 = minZ - b.oz, y0 = Math.max(-1, minY - b.oy), y1 = Math.min(64, maxY - b.oy);
        List<int[]> windows = new ArrayList<>();
        for (int x = x0 + 1; x <= x0 + 14; x++) {
            for (int z = z0 + 1; z <= z0 + 14; z++) {
                for (int y = 1; y <= y1 - 1; y++) {
                    if (!isWindow(b.get(x, y, z))) {
                        continue;
                    }
                    for (Direction d : Direction.Plane.HORIZONTAL) {
                        if (outdoor(b, x + d.getStepX(), y, z + d.getStepZ(), y1) && !isWindow(b.get(x - d.getStepX(), y, z - d.getStepZ()))) {
                            windows.add(new int[]{x, y, z, d.get2DDataValue()});
                            break;
                        }
                    }
                }
            }
        }
        if (windows.isEmpty()) {
            return;
        }
        Block shutter = military ? null : soviet ? Blocks.DARK_OAK_TRAPDOOR : Blocks.SPRUCE_TRAPDOOR;
        Block sill = soviet ? Blocks.POLISHED_ANDESITE_SLAB : Blocks.SMOOTH_STONE_SLAB;
        for (int[] w : windows) {
            Direction d = Direction.from2DDataValue(w[3]), side = d.getClockWise();
            int x = w[0], y = w[1], z = w[2], ox = x + d.getStepX(), oz = z + d.getStepZ();
            int hash = hash(b.ox + x, b.oy + y, b.oz + z);
            // appui de fenêtre sous la baie
            if (wall(b.get(x, y - 1, z)) && b.get(ox, y - 1, oz).isAir()) {
                b.set(ox, y - 1, oz, sill.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP));
                if (!military && hash % 5 == 0 && b.get(ox, y, oz).isAir()) {
                    Block[] pots = {Blocks.POTTED_RED_TULIP, Blocks.POTTED_FERN, Blocks.POTTED_AZURE_BLUET, Blocks.POTTED_OXEYE_DAISY};
                    b.set(ox, y, oz, pots[hash / 5 % pots.length]);
                }
            }
            // volets ouverts plaqués sur le mur de part et d'autre (un bâtiment sur deux environ)
            if (shutter != null && hash(b.ox + x >> 4, 7, b.oz + z >> 4) % 2 == 0) {
                for (Direction s : new Direction[]{side, side.getOpposite()}) {
                    int sx = x + s.getStepX(), sz = z + s.getStepZ(), tx = sx + d.getStepX(), tz = sz + d.getStepZ();
                    // seulement sur un trumeau assez large, pour ne pas couvrir tout le mur entre deux baies
                    if (inner(tx, tz, x0, z0) && wall(b.get(sx, y, sz)) && b.get(tx, y, tz).isAir()
                            && wall(b.get(sx + s.getStepX(), y, sz + s.getStepZ())) && wall(b.get(sx + 2 * s.getStepX(), y, sz + 2 * s.getStepZ()))) {
                        b.set(tx, y, tz, shutter.defaultBlockState().setValue(TrapDoorBlock.FACING, d).setValue(TrapDoorBlock.OPEN, true)
                                .setValue(TrapDoorBlock.HALF, Half.BOTTOM));
                    }
                }
            }
        }
        for (int[] w : windows) {
            trim(b, w, x0, z0, y1, military, soviet);
        }
    }

    /** Soubassement, corniche, angles et équipements autour d'une fenêtre. */
    private static void trim(B b, int[] w, int x0, int z0, int y1, boolean military, boolean soviet) {
        Direction d = Direction.from2DDataValue(w[3]), side = d.getClockWise();
        for (int k = -2; k <= 2; k++) {
            int x = w[0] + side.getStepX() * k, z = w[2] + side.getStepZ() * k, ox = x + d.getStepX(), oz = z + d.getStepZ();
            if (!inner(x, z, x0, z0) || !inner(ox, oz, x0, z0)) {
                continue;
            }
            // soubassement : la première assise du mur, côté rue
            BlockState base = b.get(x, 0, z);
            if (wall(base) && b.get(ox, 0, oz).isAir()) {
                b.set(x, 0, z, soviet ? Blocks.POLISHED_DEEPSLATE : Blocks.POLISHED_ANDESITE);
            }
            // corniche : débord au-dessus du dernier rang du mur
            for (int y = w[1] + 1; y < y1; y++) {
                if (!wall(b.get(x, y, z)) && !isWindow(b.get(x, y, z))) {
                    break;
                }
                if (b.get(x, y + 1, z).isAir()) {
                    if (wall(b.get(x, y, z)) && outdoor(b, ox, y, oz, y1)) {
                        b.set(ox, y, oz, (soviet ? Blocks.STONE_BRICK_SLAB : Blocks.SMOOTH_STONE_SLAB).defaultBlockState()
                                .setValue(SlabBlock.TYPE, SlabType.TOP));
                    }
                    break;
                }
            }
            // angle du bâtiment : descente d'eau sur toute la hauteur (un angle sur trois)
            int cx = x + side.getStepX() * Integer.signum(k), cz = z + side.getStepZ() * Integer.signum(k);
            if (k != 0 && wall(b.get(x, 1, z)) && b.get(cx, 1, cz).isAir() && hash(b.ox + x, 3, b.oz + z) % 3 == 0) {
                for (int y = 0; y < y1 && wall(b.get(x, y, z)) && b.get(ox, y, oz).isAir(); y++) {
                    b.set(ox, y, oz, Blocks.CHAIN);
                }
            }
            // climatiseur, ou caméra / sirène sur les bâtiments militaires
            int y = w[1] + 1;
            if (k == 2 || k == -2) {
                int hash = hash(b.ox + x, b.oy + y, b.oz + z);
                if (hash % (military ? 9 : 13) == 0 && wall(b.get(x, y, z)) && b.get(ox, y, oz).isAir() && y >= 3) {
                    String id = military ? (hash % 2 == 0 ? "security_camera" : "wall_siren") : "wall_air_conditioner";
                    b.set(ox, y, oz, B.facing(ModBlocks.realism(id), d));
                }
            }
        }
    }

    private static boolean inner(int x, int z, int x0, int z0) {
        return x >= x0 && x <= x0 + 15 && z >= z0 && z <= z0 + 15;
    }

    private static boolean isWindow(BlockState s) {
        return s.getBlock() instanceof net.minecraft.world.level.block.TransparentBlock;
    }

    /** Un bloc de maçonnerie plein, donc un mur sur lequel on peut fixer quelque chose. */
    private static boolean wall(BlockState s) {
        return !s.isAir() && !isWindow(s) && s.getFluidState().isEmpty() && !s.hasBlockEntity()
                && net.minecraft.world.level.block.Block.isShapeFullBlock(s.getCollisionShape(net.minecraft.world.level.EmptyBlockGetter.INSTANCE,
                net.minecraft.core.BlockPos.ZERO));
    }

    /** Dehors : la case est vide et rien ne la couvre sur une douzaine de blocs. */
    private static boolean outdoor(B b, int x, int y, int z, int y1) {
        for (int k = 0; k <= 12 && y + k <= y1; k++) {
            if (!b.get(x, y + k, z).isAir()) {
                return false;
            }
        }
        return true;
    }

    private static int hash(int x, int y, int z) {
        int h = x * 73428767 ^ y * 912931 ^ z * 42317861;
        return (h ^ h >>> 13) & 0x7fffffff;
    }
}
