package fr.modeminecraft.block.naval;

import fr.modeminecraft.block.police.FacingDecoBlock;
import fr.modeminecraft.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Pupitre d'ascenseur de porte-avions : clic droit, la plate-forme la plus proche descend au hangar ou remonte au pont,
 * un bloc à la fois, en emportant les joueurs, les avions et les véhicules posés dessus.
 */
public class CarrierLiftPanelBlock extends FacingDecoBlock {
    /** 0 : à l'arrêt, 1 : descend, 2 : monte. */
    public static final IntegerProperty MOVING = IntegerProperty.create("moving", 0, 2);
    private static final int REACH = 16;

    public CarrierLiftPanelBlock(Properties props) {
        super(props, Block.box(3, 3, 12, 13, 13, 16));
        registerDefaultState(defaultBlockState().setValue(MOVING, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) {
        super.createBlockStateDefinition(b);
        b.add(MOVING);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        List<BlockPos> platform = platform(level, pos);
        if (platform.isEmpty() || busy(level, pos)) {
            player.displayClientMessage(Component.translatable(platform.isEmpty()
                    ? "message.modeminecraft.lift.none" : "message.modeminecraft.carrier_lift.busy"), true);
            return InteractionResult.CONSUME;
        }
        boolean down = level.getBlockState(platform.get(0)).getValue(CarrierLiftPlatformBlock.DEPTH) == 0;
        level.setBlock(pos, state.setValue(MOVING, down ? 1 : 2), 3);
        level.scheduleTick(pos, this, 10);
        level.playSound(null, pos, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 1.5f, 0.5f);
        player.displayClientMessage(Component.translatable(down ? "message.modeminecraft.carrier_lift.down"
                : "message.modeminecraft.carrier_lift.up"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Un autre pupitre voisin manœuvre déjà. */
    private boolean busy(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-2 * REACH, -12, -REACH), pos.offset(2 * REACH, 12, REACH))) {
            BlockState s = level.getBlockState(p);
            if (s.is(this) && s.getValue(MOVING) != 0 && p.distSqr(pos) < 20 * 20) {
                return true;
            }
        }
        return false;
    }

    /** Toutes les cases de la plate-forme la plus proche (même hauteur, d'un seul tenant). */
    private static List<BlockPos> platform(Level level, BlockPos from) {
        Block floor = ModBlocks.CARRIER_LIFT_PLATFORM.get();
        BlockPos best = null;
        double bd = Double.MAX_VALUE;
        for (BlockPos p : BlockPos.betweenClosed(from.offset(-REACH, -11, -REACH), from.offset(REACH, 11, REACH))) {
            double d = (p.getX() - from.getX()) * (double) (p.getX() - from.getX()) + (p.getZ() - from.getZ()) * (double) (p.getZ() - from.getZ());
            if (d < bd && level.getBlockState(p).is(floor)) {
                bd = d;
                best = p.immutable();
            }
        }
        List<BlockPos> out = new ArrayList<>();
        if (best == null) {
            return out;
        }
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> todo = new ArrayDeque<>();
        todo.add(best);
        seen.add(best);
        while (!todo.isEmpty() && out.size() < 400) {
            BlockPos p = todo.poll();
            out.add(p);
            for (Direction d : Direction.Plane.HORIZONTAL) {
                BlockPos n = p.relative(d);
                if (level.getBlockState(n).is(floor) && seen.add(n)) {
                    todo.add(n);
                }
            }
        }
        return out;
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        int moving = state.getValue(MOVING);
        if (moving == 0) {
            return;
        }
        List<BlockPos> platform = platform(level, pos);
        if (platform.isEmpty()) {
            level.setBlock(pos, state.setValue(MOVING, 0), 3);
            return;
        }
        int step = moving == 1 ? -1 : 1;
        int depth = level.getBlockState(platform.get(0)).getValue(CarrierLiftPlatformBlock.DEPTH) - step;
        if (depth < 0 || depth > CarrierLiftPlatformBlock.TRAVEL) {
            level.setBlock(pos, state.setValue(MOVING, 0), 3);
            return;
        }
        int x0 = Integer.MAX_VALUE, z0 = Integer.MAX_VALUE, x1 = Integer.MIN_VALUE, z1 = Integer.MIN_VALUE, y = platform.get(0).getY();
        for (BlockPos p : platform) {
            x0 = Math.min(x0, p.getX());
            z0 = Math.min(z0, p.getZ());
            x1 = Math.max(x1, p.getX());
            z1 = Math.max(z1, p.getZ());
        }
        // seuls les occupants dont le centre est sur la plate-forme (les boîtes des avions 1:1 débordent largement)
        int ax = x0, az = z0, bx = x1 + 1, bz = z1 + 1;
        List<Entity> riders = level.getEntities((Entity) null, new AABB(x0, y + 0.5, z0, x1 + 1, y + 7, z1 + 1),
                e -> e.getVehicle() == null && e.getY() >= y + 0.5
                        && e.getX() >= ax && e.getX() < bx && e.getZ() >= az && e.getZ() < bz);
        if (step > 0) {
            riders.forEach(e -> e.teleportTo(e.getX(), e.getY() + 1.02, e.getZ()));
        }
        BlockState floor = ModBlocks.CARRIER_LIFT_PLATFORM.get().defaultBlockState().setValue(CarrierLiftPlatformBlock.DEPTH, depth);
        for (BlockPos p : platform) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
        }
        for (BlockPos p : platform) {
            level.setBlock(p.above(step), floor, 2);
        }
        if (step < 0) {
            riders.forEach(e -> e.teleportTo(e.getX(), e.getY() - 0.98, e.getZ()));
        }
        level.playSound(null, pos, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1.2f, 0.6f);
        if (depth == 0 || depth == CarrierLiftPlatformBlock.TRAVEL) {
            level.setBlock(pos, state.setValue(MOVING, 0), 3);
            level.playSound(null, pos, SoundEvents.ANVIL_LAND, SoundSource.BLOCKS, 0.7f, 0.6f);
        } else {
            level.scheduleTick(pos, this, 6);
        }
    }
}
