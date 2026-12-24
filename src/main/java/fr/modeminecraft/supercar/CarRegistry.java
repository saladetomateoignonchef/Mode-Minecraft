package fr.modeminecraft.supercar;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CarRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModeMinecraft.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SupercarEntity>> SUPERCAR = ENTITIES.register("supercar",
            () -> EntityType.Builder.<SupercarEntity>of(SupercarEntity::new, MobCategory.MISC).sized(2.05f, 1.15f)
                    .clientTrackingRange(10).updateInterval(1).build("supercar"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }

    private CarRegistry() {}
}
