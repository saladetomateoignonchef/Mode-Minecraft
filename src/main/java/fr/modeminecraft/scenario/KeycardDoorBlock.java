package fr.modeminecraft.scenario;

import fr.modeminecraft.registry.ModBlocks;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Porte blindée incassable du sas et du bunker du Général : seule la Carte d'accès Niveau 5 l'ouvre, pendant
 * 8 secondes. La redstone est sans effet ; les terminaux voisins passent au vert tant qu'elle est ouverte.
 */
public class KeycardDoorBlock extends DoorBlock {
    public static final int OPEN_TICKS = 160;

    public KeycardDoorBlock(Properties properties) {
        super(BlockSetType.IRON, properties);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        tryOpen((ServerLevel) level, lower(state, pos), player);
        return InteractionResult.CONSUME;
    }

    private static BlockPos lower(BlockState state, BlockPos pos) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
    }

    /** Présente la carte du joueur à la porte dont la moitié basse est en pos. */
    static void tryOpen(ServerLevel level, BlockPos pos, Player player) {
        boolean ok = player.isCreative()
                || player.getInventory().contains(s -> s.is(ModItems.GENERAL_ACCESS_CARD.get()));
        if (!ok) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.BLOCKS, 1.4f, 0.5f);
            player.displayClientMessage(Component.translatable("message.modeminecraft.keycard.denied")
                    .withStyle(ChatFormatting.RED), true);
            return;
        }
        player.displayClientMessage(Component.translatable("message.modeminecraft.keycard.granted")
                .withStyle(ChatFormatting.GREEN), true);
        level.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.8f);
        set(level, pos, true);
    }

    /** Ouvre ou ferme la porte en pos et sa jumelle (porte double). */
    private static void set(ServerLevel level, BlockPos pos, boolean open) {
        toggle(level, pos, open);
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(pos.relative(d)).is(ModBlocks.KEYCARD_BLAST_DOOR.get())) {
                toggle(level, pos.relative(d), open);
            }
        }
        level.playSound(null, pos, fr.modeminecraft.audio.Audio.event("prop.blast_door"), SoundSource.BLOCKS, 1.2f, open ? 1f : 0.9f);
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-3, 0, -3), pos.offset(3, 2, 3))) {
            BlockState s = level.getBlockState(p);
            if (s.is(ModBlocks.KEYCARD_TERMINAL.get()) && s.getValue(OPEN) != open) {
                level.setBlock(p, s.setValue(OPEN, open), Block.UPDATE_CLIENTS);
            }
        }
    }

    private static void toggle(ServerLevel level, BlockPos pos, boolean open) {
        BlockState s = level.getBlockState(pos);
        if (!(s.getBlock() instanceof KeycardDoorBlock door)) {
            return;
        }
        if (s.getValue(OPEN) != open) {
            level.setBlock(pos, s.setValue(OPEN, open), Block.UPDATE_CLIENTS | Block.UPDATE_IMMEDIATE);
        }
        if (open) {
            level.scheduleTick(pos, door, OPEN_TICKS);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN) && state.getValue(HALF) == DoubleBlockHalf.LOWER) {
            set(level, pos, false);
        }
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        // ni redstone ni levier : seule la carte commande cette porte
    }
}
