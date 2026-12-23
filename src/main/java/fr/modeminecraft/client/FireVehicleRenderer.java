package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.entity.FireVehicleEntity;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.fire.FireHoseItem;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Engins de pompiers : carrosserie et roues, puis échelle pivotante, nacelle, stabilisateurs, mât et tuyaux. */
public class FireVehicleRenderer extends VehicleRenderer {
    /** Pièces 3D supplémentaires (véhicule, pièce), enregistrées avec les modèles. */
    public static final String[][] EXTRA_PARTS = {{"fire_engine", "mast"}, {"fire_engine", "hose"}, {"ladder_truck", "turret"},
            {"ladder_truck", "ladder"}, {"ladder_truck", "basket"}, {"ladder_truck", "jack"}};

    public FireVehicleRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    private static void draw(FireVehicleEntity v, PoseStack pose, MultiBufferSource buffers, int light, String vehicle, String partName) {
        var mc = Minecraft.getInstance();
        ItemStack stack = new ItemStack(v.type().item());
        mc.getItemRenderer().render(stack, ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                mc.getModelManager().getModel(part(vehicle, partName)));
    }

    @Override
    public void render(VehicleEntity entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(entity, yaw, partial, pose, buffers, light);
        if (!(entity instanceof FireVehicleEntity v)) {
            return;
        }
        float bodyYaw = Mth.rotLerp(partial, v.yRotO, v.getYRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-90 - bodyYaw));
        pose.scale(2, 2, 2);
        // repère : 1 unité = 2 blocs, x vers l'avant, z vers la droite
        if (v.type() == VehicleEntity.Type.EPA) {
            ladder(v, partial, pose, buffers, light);
        } else if (v.type() == VehicleEntity.Type.FPT) {
            float up = Mth.lerp(partial, v.mastO, v.mast);
            if (up > 0.01f) {
                pose.pushPose();
                pose.translate(0.1, 1.5 + up * 1.2, 0);
                draw(v, pose, buffers, up >= 1 ? 0xF000F0 : light, "fire_engine", "mast");
                pose.popPose();
            }
        }
        pose.popPose();
        hoses(v, partial, pose, buffers, light);
    }

    private static void ladder(FireVehicleEntity v, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float deploy = Mth.lerp(partial, v.jacksO, v.jacks);
        for (float x : new float[]{-1.35f, 0.3f}) {
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(x, 0.45 + (1 - deploy) * 0.2, side * (0.34 + deploy * 0.5));
                pose.mulPose(Axis.YP.rotationDegrees(side > 0 ? 0 : 180));
                draw(v, pose, buffers, light, "ladder_truck", "jack");
                pose.popPose();
            }
        }
        pose.pushPose();
        pose.translate(-0.7, 1.5, 0);                                  // pivot (voir FireVehicleEntity.pivot)
        pose.mulPose(Axis.YP.rotationDegrees(-v.ladderYaw()));
        draw(v, pose, buffers, light, "ladder_truck", "turret");
        float elevation = v.ladderElevation();
        pose.mulPose(Axis.ZP.rotationDegrees(elevation));
        float length = v.ladderLength() / 2f;
        int sections = Mth.ceil(length);
        for (int i = 0; i < sections; i++) {
            float at = Math.min(i, length - 1);                       // dernier tronçon recouvrant le précédent
            float width = 1 - 0.4f * i / Math.max(8, sections);        // plans télescopiques de plus en plus étroits
            pose.pushPose();
            pose.translate(at, width * 0.02, 0);
            pose.scale(1, width, width);
            draw(v, pose, buffers, light, "ladder_truck", "ladder");
            pose.popPose();
        }
        pose.translate(length, 0, 0);
        pose.mulPose(Axis.ZP.rotationDegrees(-elevation));             // la nacelle reste horizontale
        draw(v, pose, buffers, light, "ladder_truck", "basket");
        pose.popPose();
    }

    /** Tuyaux : vers la borne (ou l'autre camion) et vers chaque porteur de lance alimenté par ce fourgon. */
    private void hoses(FireVehicleEntity v, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 origin = v.getPosition(partial);
        Vec3 inlet = v.point(-0.4, 0.9, 1.2).subtract(v.position()).add(origin);
        v.supply().ifPresent(p -> hose(v, pose, buffers, light, inlet.subtract(origin), Vec3.atBottomCenterOf(p).add(0, 0.6, 0).subtract(origin)));
        FireVehicleEntity source = v.supplyTruck();
        if (source != null) {
            hose(v, pose, buffers, light, inlet.subtract(origin), source.point(-0.4, 0.9, 1.2).subtract(origin));
        }
        if (v.type() != VehicleEntity.Type.FPT) {
            return;
        }
        for (Player p : v.level().players()) {
            if (p.isHolding(ModItems.FIRE_HOSE.get()) && !p.isPassenger() && FireHoseItem.truck(v.level(), p) == v) {
                Vec3 hand = p.getPosition(partial).add(Vec3.directionFromRotation(0, p.getYRot()).scale(0.4)).add(0, 0.9, 0);
                hose(v, pose, buffers, light, v.point(-2.6, 0.9, 1.2).subtract(v.position()), hand.subtract(origin));
            }
        }
    }

    /** Tuyau souple : tronçons d'un demi-bloc qui retombent au sol entre les deux raccords. */
    private void hose(FireVehicleEntity v, PoseStack pose, MultiBufferSource buffers, int light, Vec3 from, Vec3 to) {
        int n = Math.max(2, (int) (from.distanceTo(to) * 2.2));
        double sag = Math.max(0, Math.min(from.y, to.y));
        Vec3 previous = from;
        for (int i = 1; i <= n; i++) {
            double t = (double) i / n;
            Vec3 p = from.lerp(to, t);
            double dip = Math.min(1, 6 * Math.min(t, 1 - t));                 // descend vite après chaque raccord
            p = new Vec3(p.x, p.y - dip * Math.max(0, p.y - Math.max(0.08, Math.min(p.y, sag * 0.1))), p.z);
            Vec3 d = p.subtract(previous);
            float len = (float) d.length();
            if (len > 0.01f) {
                pose.pushPose();
                pose.translate(previous.x, previous.y, previous.z);
                pose.mulPose(Axis.YP.rotation((float) Math.atan2(d.x, d.z) - Mth.HALF_PI));
                pose.mulPose(Axis.ZP.rotation((float) Math.asin(Mth.clamp(d.y / len, -1, 1))));
                pose.scale(len, 1, 1);
                draw(v, pose, buffers, light, "fire_engine", "hose");
                pose.popPose();
            }
            previous = p;
        }
    }
}
