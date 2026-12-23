package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.VehicleEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Rendu des véhicules : carrosserie (modèle à l'échelle 1/2, dessiné x2) et roues qui tournent / braquent. */
public class VehicleRenderer extends EntityRenderer<VehicleEntity> {
    private static final float SCALE = 2f;

    /** Essieux (x en pixels du modèle), voie (z gauche / droite) et rayon des roues. Le premier essieu braque. */
    private record Wheels(float[] axles, float zl, float zr, float r) {}

    public VehicleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        shadowRadius = 1.0f;
    }

    public static ModelResourceLocation part(String vehicle, String part) {
        return ModelResourceLocation.standalone(ModeMinecraft.id("vehicle/" + vehicle + "_" + part));
    }

    private static Wheels wheels(VehicleEntity.Type t) {
        return switch (t) {
            case QUAD -> new Wheels(new float[]{13, 3}, 2.0f, 14.0f, 2.6f);
            case POLICE_CAR -> new Wheels(new float[]{21, -4}, 1.2f, 14.8f, 3.0f);
            case JEEP -> new Wheels(new float[]{19, -3}, 1.3f, 14.7f, 3.4f);
            case ARMORED_TRUCK -> new Wheels(new float[]{24.6f, 2.5f, -8.6f}, 0.4f, 15.6f, 4.0f);
            case SEDAN, TAXI -> new Wheels(new float[]{20, -4}, 1.0f, 15.0f, 2.8f);
            case BUS -> new Wheels(new float[]{25f, -8f}, 0.6f, 15.4f, 3.6f);
            case AMBULANCE, VSAV -> new Wheels(new float[]{22f, -6f}, 0.8f, 15.2f, 3.2f);
            case EV_SEDAN -> new Wheels(new float[]{21f, -5f}, 1.0f, 15.0f, 2.9f);
            case EV_CITY -> new Wheels(new float[]{18f, -2f}, 1.0f, 15.0f, 2.8f);
            case FPT -> new Wheels(new float[]{22f, -7f}, 0.4f, 15.6f, 4.0f);
            case EPA -> new Wheels(new float[]{23f, -5f, -11f}, 0.4f, 15.6f, 4.0f);
            case TRACTOR -> new Wheels(new float[]{20f}, 3.0f, 13.0f, 3.4f);
        };
    }

    @Override
    public void render(VehicleEntity v, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var mc = Minecraft.getInstance();
        var t = v.type();
        ItemStack stack = new ItemStack(t.item());
        float bodyYaw = Mth.rotLerp(partial, v.yRotO, v.getYRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90 - bodyYaw));
        float k = t.stretch(), scale = SCALE * k;                          // longueur réelle (modèle comprimé puis agrandi)
        pose.scale(scale, scale, scale);
        // carrosserie (légère suspension avec la vitesse)
        pose.pushPose();
        pose.translate(0, 0.5 + Math.abs(v.speed()) * 0.01 * Mth.sin((v.tickCount + partial) * 0.9f), 0);
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                mc.getModelManager().getModel(part(t.id, "body")));
        pose.popPose();
        // roues
        Wheels w = wheels(t);
        float rot = Mth.lerp(partial, v.wheelRotO, v.wheelRot) * 57.3f / (w.r() / 16f * SCALE);
        var wheelModel = mc.getModelManager().getModel(part(t.id, "wheel"));
        for (int i = 0; i < w.axles().length; i++) {
            for (float z : new float[]{w.zl(), w.zr()}) {
                pose.pushPose();
                pose.translate((w.axles()[i] - 8) / 16f, w.r() / 16f / k, (z - 8) / 16f / k);
                if (i == 0) {
                    pose.mulPose(Axis.YP.rotationDegrees(v.steering() * 28));
                }
                pose.mulPose(Axis.ZP.rotationDegrees(-rot));
                mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, wheelModel);
                pose.popPose();
            }
        }
        if (t == VehicleEntity.Type.TRACTOR) {
            float moved = Mth.lerp(partial, v.wheelRotO, v.wheelRot) * 57.3f / SCALE;
            var rear = mc.getModelManager().getModel(part(t.id, "rear_wheel"));
            for (float z : new float[]{1.6f, 14.4f}) {                                     // grandes roues arrière
                rolling(pose, buffers, light, stack, rear, 0f, 6.6f, z, moved / (6.6f / 16f));
            }
            if (v.trailer()) {
                pose.pushPose();
                pose.translate(-38 / 16f, 0, 0);
                pose.pushPose();
                pose.translate(0, 0.5, 0);
                mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                        mc.getModelManager().getModel(part(t.id, "trailer")));
                pose.popPose();
                for (float z : new float[]{1f, 15f}) {
                    rolling(pose, buffers, light, stack, wheelModel, 6f, 3.4f, z, moved / (3.4f / 16f));
                }
                pose.popPose();
            }
        }
        pose.popPose();
        super.render(v, yaw, partial, pose, buffers, light);
    }

    /** Une roue à l'abscisse x (pixels du modèle), de rayon r, tournée de « angle » degrés. */
    private static void rolling(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack,
                                net.minecraft.client.resources.model.BakedModel model, float x, float r, float z, float angle) {
        pose.pushPose();
        pose.translate((x - 8) / 16f, r / 16f, (z - 8) / 16f);
        pose.mulPose(Axis.ZP.rotationDegrees(-angle));
        Minecraft.getInstance().getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                model);
        pose.popPose();
    }

    /** Câble ou tuyau souple : tronçons qui retombent vers le sol entre les deux raccords (pièce 3D d'un bloc de long). */
    protected static void cord(PoseStack pose, MultiBufferSource buffers, int light, ItemStack stack, ModelResourceLocation model, Vec3 from, Vec3 to, double low) {
        var mc = Minecraft.getInstance();
        int n = Math.max(2, (int) (from.distanceTo(to) * 2.2));
        double ground = Math.max(low, Math.min(from.y, to.y) * 0.1);
        Vec3 previous = from;
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n;
            Vec3 p = from.lerp(to, t);
            double dip = Math.min(1, 6 * Math.min(t, 1 - t));                 // descend vite après chaque raccord
            p = new Vec3(p.x, p.y - dip * Math.max(0, p.y - Math.min(p.y, ground)), p.z);
            Vec3 d = p.subtract(previous);
            float len = (float) d.length();
            if (len > 0.01f) {
                pose.pushPose();
                pose.translate(previous.x, previous.y, previous.z);
                pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z) - Mth.HALF_PI));
                pose.mulPose(Axis.ZP.rotation((float) Math.asin(Mth.clamp(d.y / len, -1, 1))));
                pose.scale(len, 1, 1);
                mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                        mc.getModelManager().getModel(model));
                pose.popPose();
            }
            previous = p;
        }
    }

    @Override
    public ResourceLocation getTextureLocation(VehicleEntity v) {
        return InventoryMenu.BLOCK_ATLAS;
    }
}
