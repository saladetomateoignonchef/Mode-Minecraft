package fr.modeminecraft.space;

import fr.modeminecraft.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** Cartouche d'oxygène de secours : +50 % dans le sac dorsal du scaphandre porté. */
public class O2CartridgeItem extends Item {
    public O2CartridgeItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof EvaSuitItem)) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.eva.no_suit"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (EvaSuitItem.oxygen(chest) >= EvaSuitItem.MAX) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("message.modeminecraft.eva.cartridge_full"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            EvaSuitItem.setOxygen(chest, EvaSuitItem.oxygen(chest) + 500);
            level.playSound(null, player.getX(), player.getY(), player.getZ(), ModSounds.EVA_HISS.get(), SoundSource.PLAYERS, 0.6f, 1.3f);
            stack.consume(1, player);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.modeminecraft.eva.cartridge").withStyle(ChatFormatting.AQUA));
    }
}
