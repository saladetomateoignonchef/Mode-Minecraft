package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.entity.military.MilGeometry;
import fr.modeminecraft.entity.monorail.MonorailCarEntity;
import fr.modeminecraft.entity.monorail.MonorailLine;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Rendu d'une voiture du monorail (modèles voxel de tools/train_models.py), portes coulissantes comprises. */
public class MonorailRenderer extends EntityRenderer<MonorailCarEntity> {
    public MonorailRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 0;
    }

    @Override
    public boolean shouldRender(MonorailCarEntity car, net.minecraft.client.renderer.culling.Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(car.getBoundingBox().inflate(4, 2, 4));
    }

    @Override
    public void render(MonorailCarEntity car, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        MilGeometry.Geo geo = MilGeometry.get(car.modelId());
        if (geo == null) {
            return;
        }
        var mc = Minecraft.getInstance();
        float s = geo.scale();
        float bodyYaw = Mth.rotLerp(partial, car.yRotO, car.getYRot());
        ItemStack stack = new ItemStack(ModItems.MESA_TRAIN_TICKET.get());          // le rendu d'objet exige un objet : n'importe lequel
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90 - bodyYaw + (car.index() == MonorailCarEntity.CARS - 1 ? 180f : 0f)));
        pose.scale(s, s, s);
        pose.translate(-(geo.ox() - 8) / 16f, 0, 0);
        draw(mc, pose, buffers, light, stack, car.modelId(), "hull");
        float open = MonorailLine.doors(car.time(partial - 1)) * 0.8f / s;
        pose.pushPose();
        pose.translate(-open, 0, 0);
        draw(mc, pose, buffers, light, stack, car.modelId(), "doors");
        pose.popPose();
        pose.pushPose();
        pose.translate(open, 0, 0);
        draw(mc, pose, buffers, light, stack, car.modelId(), "doors_f");
        pose.popPose();
        pose.popPose();
    }

    private static void draw(Minecraft mc, PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, String model, String part) {
        BakedModel baked = mc.getModelManager().getModel(MesaTrainRenderer.part(model, part));
        if (baked == mc.getModelManager().getMissingModel()) {
            return;
        }
        pose.pushPose();
        pose.translate(0, 0.5, 0);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, baked);
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(MonorailCarEntity car) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
