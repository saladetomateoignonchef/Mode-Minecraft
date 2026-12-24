package fr.modeminecraft.space.rocket;

import fr.modeminecraft.ModeMinecraft;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityMountEvent;

/** On ne descend pas d'une fusée en vol. */
@EventBusSubscriber(modid = ModeMinecraft.MODID)
public final class RocketEvents {
    @SubscribeEvent
    public static void onMount(EntityMountEvent event) {
        if (event.isDismounting() && !event.getLevel().isClientSide && event.getEntityBeingMounted() instanceof LunarRocketEntity rocket
                && rocket.locked() && !rocket.isRemoved() && event.getEntityMounting().isAlive()
                && event.getEntityMounting() instanceof net.minecraft.world.entity.player.Player p && !p.isSpectator()) {
            event.setCanceled(true);
        }
    }

    private RocketEvents() {}
}
