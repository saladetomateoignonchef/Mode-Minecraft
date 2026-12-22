package fr.modeminecraft.scenario;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Livre de quêtes : histoire, missions secondaires et missions en cours (clic droit). */
public class QuestBookItem extends Item {
    public QuestBookItem(Properties p) {
        super(p);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (level.isClientSide) {
            fr.modeminecraft.client.QuestBookScreen.open();
        } else if (player instanceof ServerPlayer sp && Scenario.side(sp) != null) {
            MissionNet.sync(sp);                                          // l'écran affiche l'état le plus récent
        }
        return InteractionResultHolder.sidedSuccess(s, level.isClientSide);
    }
}
