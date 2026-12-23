package fr.modeminecraft.client;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.animal.ZebraEntity;
import net.minecraft.client.model.HorseModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.AbstractHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Modèle du cheval, texture rayée. */
public class ZebraRenderer extends AbstractHorseRenderer<ZebraEntity, HorseModel<ZebraEntity>> {
    private static final ResourceLocation TEXTURE = ModeMinecraft.id("textures/entity/zebra.png");

    public ZebraRenderer(EntityRendererProvider.Context ctx) {
        super(ctx, new HorseModel<>(ctx.bakeLayer(ModelLayers.HORSE)), 1.0f);
    }

    @Override
    public ResourceLocation getTextureLocation(ZebraEntity zebra) {
        return TEXTURE;
    }
}
