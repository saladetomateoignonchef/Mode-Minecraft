package fr.modeminecraft.space.rocket;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Les deux fusées et la cuve cryogénique. */
public final class RocketRegistry {
    public static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ModeMinecraft.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModeMinecraft.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<LunarRocketEntity>> ROCKET_US = rocket("lunar_rocket_us");
    public static final DeferredHolder<EntityType<?>, EntityType<LunarRocketEntity>> ROCKET_URSS = rocket("lunar_rocket_urss");

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CryoSphereBlockEntity>> CRYO_SPHERE =
            BLOCK_ENTITIES.register("cryo_sphere", () -> BlockEntityType.Builder.of(CryoSphereBlockEntity::new,
                    fr.modeminecraft.registry.ModBlocks.CRYO_SPHERE.get()).build(null));

    private static DeferredHolder<EntityType<?>, EntityType<LunarRocketEntity>> rocket(String name) {
        return ENTITIES.register(name, () -> EntityType.Builder.<LunarRocketEntity>of(LunarRocketEntity::new, MobCategory.MISC)
                .sized(4.5f, 38f).clientTrackingRange(24).updateInterval(1).fireImmune().build(name));
    }

    private RocketRegistry() {}
}
