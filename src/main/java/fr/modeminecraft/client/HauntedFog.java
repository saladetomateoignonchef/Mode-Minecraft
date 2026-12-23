package fr.modeminecraft.client;

import com.mojang.blaze3d.shaders.FogShape;
import fr.modeminecraft.ModeMinecraft;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** Brumes permanentes (mangrove hantée : une trentaine de blocs ; champ de bataille 14-18 : une cinquantaine). */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class HauntedFog {
    private static final ResourceKey<Biome> HAUNTED =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(ModeMinecraft.MODID, "haunted_mangrove"));
    private static final ResourceKey<Biome> GREAT_WAR =
            ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath(ModeMinecraft.MODID, "great_war"));
    private static float density, reach = 32f;
    private static long lastTime;

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        var biome = mc.level.getBiome(BlockPos.containing(event.getCamera().getPosition()));
        boolean inside = biome.is(HAUNTED) || biome.is(GREAT_WAR);
        if (inside) {
            reach = biome.is(HAUNTED) ? 32f : 56f;
        }
        long now = System.currentTimeMillis();
        float step = Math.min(1f, (now - lastTime) / 2500f);                     // la brume tombe en deux secondes et demie
        lastTime = now;
        density = inside ? Math.min(1f, density + step) : Math.max(0f, density - step);
        if (density <= 0f) {
            return;
        }
        float far = event.getFarPlaneDistance();
        event.setNearPlaneDistance(Math.min(event.getNearPlaneDistance(), 2f));
        event.setFarPlaneDistance(far + (Math.min(far, reach) - far) * density);
        event.setFogShape(FogShape.CYLINDER);
        event.setCanceled(true);
    }

    private HauntedFog() {}
}
