package fr.modeminecraft.block.parking;

import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Ascenseur : clic droit monte à l'étage du bouton placé au-dessus, accroupi descend à celui du dessous. */
public class LiftButtonBlock extends FacingDecoBlock {
    public LiftButtonBlock(Properties props) {
        super(props, Block.box(4, 3, 14, 12, 13, 16));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        int step = player.isShiftKeyDown() ? -1 : 1;
        for (int i = 2; i <= 20; i++) {
            BlockPos target = pos.above(i * step);
            if (level.getBlockState(target).is(this)) {
                double dy = target.getY() - pos.getY();
                player.teleportTo(player.getX(), player.getY() + dy, player.getZ());
                level.playSound(null, target, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 0.8f, 1.2f);
                int floor = 0;
                for (int k = 1; k <= 48; k++) {
                    if (level.getBlockState(target.below(k)).is(this)) {
                        floor++;
                    }
                }
                player.displayClientMessage(Component.translatable("message.modeminecraft.lift.floor", floor), true);
                return InteractionResult.CONSUME;
            }
        }
        player.displayClientMessage(Component.translatable("message.modeminecraft.lift.none"), true);
        return InteractionResult.CONSUME;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
                                              InteractionHand hand, BlockHitResult hit) {
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
