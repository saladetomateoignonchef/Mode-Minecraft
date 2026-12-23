package fr.modeminecraft.world.city;

import fr.modeminecraft.block.city.MonumentBlock;
import fr.modeminecraft.block.city.PlaqueBlock;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Statues sur piédestaux à degrés (plaque et projecteurs au sol), petites statues sur socle et obélisques. */
final class Monuments {
    static final int EXPLORER = 0, FOUNDER = 1, US_SOLDIER = 2, USSR_SOLDIER = 3, DOVE = 4, LION = 5, DEER = 6, EAGLE = 7,
            ARMILLARY = 8, FOUNTAIN = 9, AVIATOR = 10;
    /** Inscription gravée pour chaque statue. */
    private static final int[] PLAQUE = {0, 1, 2, 3, 4, 6, 6, 6, 1, 7, 5};

    private Monuments() {}

    static void statue(B b, int x, int y, int z, int variant, Direction front) {
        for (int part = 0; part < MonumentBlock.height(variant); part++) {
            b.set(x, y + part, z, B.facing(ModBlocks.MONUMENT.get(), front).setValue(MonumentBlock.VARIANT, variant)
                    .setValue(MonumentBlock.PART, part));
        }
    }

    /** Grand piédestal de trois niveaux sur 5 x 5, centré en (x, z), dont le pied est à la hauteur y. */
    static void pedestal(B b, int x, int y, int z, int variant, Direction front) {
        Direction side = front.getClockWise();
        for (int i = -2; i <= 2; i++) {
            for (int j = -2; j <= 2; j++) {
                b.fill(x + i, y, z + j, x + i, y + 6, z + j, Blocks.AIR);
                if (Math.abs(i) == 2 || Math.abs(j) == 2) {
                    b.set(x + i, y, z + j, B.slab(Blocks.SMOOTH_STONE_SLAB, false));
                }
            }
        }
        b.fill(x - 1, y, z - 1, x + 1, y, z + 1, Blocks.STONE_BRICKS);
        b.fill(x - 1, y + 1, z - 1, x + 1, y + 1, z + 1, Blocks.POLISHED_ANDESITE);
        for (int i = -1; i <= 1; i++) {                                            // corniche en marches inversées
            b.set(x + i, y + 2, z - 1, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.SOUTH));
            b.set(x + i, y + 2, z + 1, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.NORTH));
        }
        b.set(x - 1, y + 2, z, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.EAST));
        b.set(x + 1, y + 2, z, B.stairs(Blocks.STONE_BRICK_STAIRS, Direction.WEST));
        b.set(x, y + 2, z, Blocks.CHISELED_STONE_BRICKS);
        statue(b, x, y + 3, z, variant, front);
        b.set(x + front.getStepX() * 2, y + 1, z + front.getStepZ() * 2,
                B.facing(ModBlocks.MONUMENT_PLAQUE.get(), front).setValue(PlaqueBlock.VARIANT, PLAQUE[variant]));
        for (int s : new int[]{-2, 2}) {
            b.set(x + front.getStepX() * 3 + side.getStepX() * s, y, z + front.getStepZ() * 3 + side.getStepZ() * s,
                    ModBlocks.FLOOR_SPOTLIGHT.get());
        }
    }

    /** Petite statue sur un socle d'un bloc, avec son projecteur. */
    static void small(B b, int x, int y, int z, int variant, Direction front) {
        b.set(x, y, z, Blocks.CHISELED_STONE_BRICKS);
        statue(b, x, y + 1, z, variant, front);
        b.set(x + front.getStepX() * 2, y, z + front.getStepZ() * 2, ModBlocks.FLOOR_SPOTLIGHT.get());
    }

    /** Obélisque d'une dizaine de blocs, éclairé des quatre côtés. */
    static void obelisk(B b, int x, int y, int z) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                b.set(x + i, y, z + j, Blocks.POLISHED_ANDESITE);
            }
        }
        for (Direction d : Direction.Plane.HORIZONTAL) {
            b.set(x + d.getStepX(), y + 1, z + d.getStepZ(), B.stairs(Blocks.STONE_BRICK_STAIRS, d.getOpposite()));
            b.set(x + d.getStepX() * 3, y, z + d.getStepZ() * 3, ModBlocks.FLOOR_SPOTLIGHT.get());
        }
        b.set(x, y + 1, z, Blocks.CHISELED_QUARTZ_BLOCK);
        b.fill(x, y + 2, z, x, y + 8, z, Blocks.QUARTZ_PILLAR.defaultBlockState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        b.set(x, y + 9, z, Blocks.GOLD_BLOCK);
        b.set(x, y + 10, z, Blocks.LIGHTNING_ROD);
    }
}
