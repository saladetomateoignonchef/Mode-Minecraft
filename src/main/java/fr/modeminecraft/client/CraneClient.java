package fr.modeminecraft.client;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.crane.CraneEntity;
import fr.modeminecraft.network.CraneControlPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/** Pilotage de la grue : Q/D tourner, Z/S flèche, Espace ou R monter, F descendre, E ou clic gauche saisir / lâcher. */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class CraneClient {
    private CraneClient() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null || !(mc.player.getVehicle() instanceof CraneEntity)) {
            return;
        }
        boolean grab = false;
        while (mc.options.keyInventory.consumeClick()) {
            grab = true;                                    // E saisit au lieu d'ouvrir l'inventaire
        }
        while (mc.options.keySwapOffhand.consumeClick()) {
            // F sert à descendre le treuil
        }
        int rotate = mc.options.keyLeft.isDown() ? -1 : mc.options.keyRight.isDown() ? 1 : 0;
        int boom = mc.options.keyUp.isDown() ? 1 : mc.options.keyDown.isDown() ? -1 : 0;
        int winch = mc.options.keyJump.isDown() || ModKeyMappings.CRANE_UP.isDown() ? 1 : ModKeyMappings.CRANE_DOWN.isDown() ? -1 : 0;
        if (grab || rotate != 0 || boom != 0 || winch != 0) {
            PacketDistributor.sendToServer(new CraneControlPayload(rotate, boom, winch, grab));
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && event.isAttack() && mc.player.getVehicle() instanceof CraneEntity) {
            event.setCanceled(true);
            event.setSwingHand(false);
            PacketDistributor.sendToServer(new CraneControlPayload(0, 0, 0, true));
        }
    }
}
