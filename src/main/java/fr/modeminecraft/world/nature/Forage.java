package fr.modeminecraft.world.nature;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Cueillette : un clic droit à main nue sur un buisson mort ramasse du petit bois. */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class Forage {
    @SubscribeEvent
    public static void onUse(PlayerInteractEvent.RightClickBlock event) {
        var level = event.getLevel();
        var pos = event.getPos();
        if (event.getHand() != InteractionHand.MAIN_HAND || !event.getEntity().getMainHandItem().isEmpty() || !level.getBlockState(pos).is(Blocks.DEAD_BUSH)) {
            return;
        }
        if (!level.isClientSide) {
            level.removeBlock(pos, false);
            level.playSound(null, pos, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1f, 0.6f);
            event.getEntity().getInventory().placeItemBackInInventory(new ItemStack(Items.STICK, 1 + level.getRandom().nextInt(3)));
        }
        event.setCancellationResult(InteractionResult.sidedSuccess(level.isClientSide));
        event.setCanceled(true);
    }

    private Forage() {}
}
