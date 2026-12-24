package fr.modeminecraft.entity.cargo;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Entités de manutention : charges, chariot élévateur, portiques et ponts roulants. */
public final class CargoRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModeMinecraft.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<CargoEntity>> CARGO = ENTITIES.register("cargo",
            () -> EntityType.Builder.<CargoEntity>of(CargoEntity::new, MobCategory.MISC).sized(2.44f, 2.59f)
                    .clientTrackingRange(10).updateInterval(2).build("cargo"));
    public static final DeferredHolder<EntityType<?>, EntityType<ForkliftEntity>> FORKLIFT = ENTITIES.register("forklift",
            () -> EntityType.Builder.<ForkliftEntity>of(ForkliftEntity::new, MobCategory.MISC).sized(1.35f, 2.2f)
                    .clientTrackingRange(10).updateInterval(1).build("forklift"));
    public static final DeferredHolder<EntityType<?>, EntityType<GantryEntity>> GANTRY = ENTITIES.register("gantry_crane",
            () -> EntityType.Builder.<GantryEntity>of(GantryEntity::new, MobCategory.MISC).sized(0.6f, 0.6f)
                    .clientTrackingRange(14).updateInterval(1).build("gantry_crane"));

    public static void register(IEventBus bus) {
        ENTITIES.register(bus);
    }

    private CargoRegistry() {}
}
