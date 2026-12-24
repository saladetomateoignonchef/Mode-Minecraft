package fr.modeminecraft.client.cargo;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.entity.cargo.ForkliftEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;

/** Chariot élévateur : châssis et contrepoids, roues arrière directrices, arceau, poste de conduite, mât télescopique. */
public class ForkliftRenderer extends EntityRenderer<ForkliftEntity> {
    public ForkliftRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.9f;
    }

    @Override
    public void render(ForkliftEntity f, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float fork = Mth.lerp(partial, f.forkO, f.fork()), roll = Mth.lerp(partial, f.wheelRotO, f.wheelRot);
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-entityYaw));                  // +z : les fourches
        BoxDraw d = new BoxDraw(pose, buffer, light);
        d.box(Blocks.YELLOW_CONCRETE, -0.62, 0.22, -1.1, 1.24, 0.42, 2.0);                   // châssis
        d.box(Blocks.YELLOW_CONCRETE, -0.62, 0.64, -1.18, 1.24, 0.55, 0.55);                 // contrepoids arrondi
        d.box(Blocks.BLACK_CONCRETE, -0.5, 0.7, -1.2, 1.0, 0.2, 0.05);
        d.box(Blocks.BLACK_CONCRETE, -0.52, 0.64, -0.62, 1.04, 0.05, 1.3);                   // plancher
        d.box(Blocks.YELLOW_CONCRETE, -0.62, 0.64, 0.45, 1.24, 0.35, 0.3);                   // tablier avant
        // roues : avant motrices, arrière directrices
        for (double[] w : new double[][]{{-0.68, 0.5, 0.33}, {0.44, 0.5, 0.33}, {-0.66, -0.75, 0.27}, {0.42, -0.75, 0.27}}) {
            pose.pushPose();
            pose.translate(w[0] + 0.12, w[2], w[1]);
            if (w[1] < 0) {
                pose.mulPose(Axis.YP.rotationDegrees(f.steering() * 40));
            }
            pose.mulPose(Axis.XP.rotation(roll / (float) w[2]));
            BoxDraw wheel = new BoxDraw(pose, buffer, light);
            wheel.box(Blocks.BLACK_CONCRETE, -0.12, -w[2], -w[2] * 0.72, 0.24, w[2] * 2, w[2] * 1.44);
            wheel.box(Blocks.BLACK_CONCRETE, -0.11, -w[2] * 0.72, -w[2], 0.22, w[2] * 1.44, w[2] * 2);
            wheel.box(Blocks.IRON_BLOCK, -0.13, -0.09, -0.09, 0.26, 0.18, 0.18);
            pose.popPose();
        }
        // siège, colonne de direction, volant animé, leviers hydrauliques
        d.box(Blocks.BLACK_CONCRETE, -0.27, 0.69, -0.75, 0.54, 0.22, 0.45);
        d.box(Blocks.BLACK_CONCRETE, -0.27, 0.9, -0.8, 0.54, 0.5, 0.1);
        d.box(Blocks.GRAY_CONCRETE, -0.05, 0.69, 0.22, 0.1, 0.55, 0.1);
        pose.pushPose();
        pose.translate(0, 1.27, 0.2);
        pose.mulPose(Axis.XP.rotationDegrees(-28));
        pose.mulPose(Axis.YP.rotationDegrees(-f.steering() * 120));
        BoxDraw wheel = new BoxDraw(pose, buffer, light);
        wheel.box(Blocks.BLACK_CONCRETE, -0.2, 0, -0.2, 0.4, 0.04, 0.05);
        wheel.box(Blocks.BLACK_CONCRETE, -0.2, 0, 0.15, 0.4, 0.04, 0.05);
        wheel.box(Blocks.BLACK_CONCRETE, -0.2, 0, -0.2, 0.05, 0.04, 0.4);
        wheel.box(Blocks.BLACK_CONCRETE, 0.15, 0, -0.2, 0.05, 0.04, 0.4);
        wheel.box(Blocks.IRON_BLOCK, -0.2, 0.001, -0.02, 0.4, 0.03, 0.04);
        pose.popPose();
        for (int i = 0; i < 3; i++) {
            double x = -0.46 + i * 0.09;                                    // leviers à droite du conducteur
            d.box(Blocks.IRON_BLOCK, x, 0.7, 0.18, 0.03, 0.45, 0.03);
            d.box(i == 0 ? Blocks.RED_CONCRETE : Blocks.BLACK_CONCRETE, x - 0.015, 1.15, 0.165, 0.06, 0.07, 0.06);
        }
        // arceau de sécurité (haut à 2,2 m) et gyrophare orange
        for (double x : new double[]{-0.58, 0.52}) {
            d.box(Blocks.BLACK_CONCRETE, x, 0.95, 0.5, 0.06, 1.2, 0.06);
            d.box(Blocks.BLACK_CONCRETE, x, 1.15, -0.95, 0.06, 1.0, 0.06);
            d.box(Blocks.BLACK_CONCRETE, x, 2.1, -0.95, 0.06, 0.06, 1.5);
        }
        for (double z = -0.9; z <= 0.55; z += 0.29) {
            d.box(Blocks.BLACK_CONCRETE, -0.58, 2.11, z, 1.16, 0.05, 0.07);
        }
        boolean blink = f.driver() != null && (f.tickCount / 6) % 2 == 0;
        new BoxDraw(pose, buffer, blink ? LightTexture.FULL_BRIGHT : light)
                .box(blink ? Blocks.SHROOMLIGHT : Blocks.ORANGE_TERRACOTTA, -0.08, 2.17, -0.5, 0.16, 0.14, 0.16);
        d.box(Blocks.SEA_LANTERN, -0.5, 0.75, 0.75, 0.16, 0.12, 0.03);                        // phares
        d.box(Blocks.SEA_LANTERN, 0.34, 0.75, 0.75, 0.16, 0.12, 0.03);
        d.box(Blocks.RED_CONCRETE, -0.55, 0.95, -1.21, 0.14, 0.1, 0.03);                      // feux arrière
        d.box(Blocks.RED_CONCRETE, 0.41, 0.95, -1.21, 0.14, 0.1, 0.03);
        // mât : montants fixes de 2,2 m, montants coulissants au-delà, vérin, tablier et deux fourches de 1,2 m
        double rise = Math.max(0, fork - 1.2);
        for (double x : new double[]{-0.44, 0.36}) {
            d.box(Blocks.GRAY_CONCRETE, x, 0.12, 0.84, 0.08, 2.08, 0.1);
            d.box(Blocks.IRON_BLOCK, x + 0.02, 0.16 + rise, 0.9, 0.05, 1.98, 0.07);
        }
        d.box(Blocks.GRAY_CONCRETE, -0.44, 2.12, 0.84, 0.88, 0.08, 0.1);
        d.box(Blocks.IRON_BLOCK, -0.42, 2.06 + rise, 0.9, 0.84, 0.07, 0.07);
        d.box(Blocks.IRON_BLOCK, -0.04, 0.3, 0.86, 0.08, 0.6 + rise, 0.08);                   // vérin central
        d.box(Blocks.BLACK_CONCRETE, -0.55, fork + 0.1, 0.96, 1.1, 0.14, 0.08);               // tablier porte-fourches
        d.box(Blocks.BLACK_CONCRETE, -0.55, fork + 0.5, 0.96, 1.1, 0.1, 0.08);
        for (double x : new double[]{-0.4, 0.27}) {
            d.box(Blocks.IRON_BLOCK, x, fork, 1.02, 0.13, 0.62, 0.07);                         // talon
            d.box(Blocks.IRON_BLOCK, x, fork, 1.02, 0.13, 0.055, 1.2);                         // lame
        }
        pose.popPose();
        super.render(f, entityYaw, partial, pose, buffer, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(ForkliftEntity f) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
