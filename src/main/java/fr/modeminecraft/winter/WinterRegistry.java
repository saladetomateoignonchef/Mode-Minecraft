package fr.modeminecraft.winter;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class WinterRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModeMinecraft.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<CampaignNpc>> NPC = ENTITIES.register("campaign_npc",
            () -> EntityType.Builder.of(CampaignNpc::new, MobCategory.MISC).sized(0.6f, 1.95f).clientTrackingRange(10)
                    .build("campaign_npc"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(NPC.get(), CampaignNpc.attributes().build()));
    }

    private WinterRegistry() {}
}
