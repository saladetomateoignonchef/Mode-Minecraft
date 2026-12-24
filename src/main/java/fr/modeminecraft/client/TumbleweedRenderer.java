package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.entity.TumbleweedEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Blocks;

/** Le virevoltant en volume, qui tourne en roulant. */
public class TumbleweedRenderer extends EntityRenderer<TumbleweedEntity> {
    public TumbleweedRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 0.4f;
    }

    @Override
    public void render(TumbleweedEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        double dx = e.getX() - e.xo, dz = e.getZ() - e.zo;
        float heading = (float) Math.toDegrees(Math.atan2(dx, dz));
        float roll = (e.tickCount + partial) * 16f;
        pose.translate(0, 0.45, 0);
        pose.mulPose(Axis.YP.rotationDegrees(heading));
        pose.mulPose(Axis.XP.rotationDegrees(roll));
        // une boule de brindilles : des touffes sèches croisées dans toutes les directions
        var twigs = Blocks.DEAD_BUSH.defaultBlockState();
        float[][] turns = {{0, 0}, {180, 0}, {90, 45}, {-90, 45}, {0, 90}, {0, -90}, {45, 135}};
        for (float[] turn : turns) {
            pose.pushPose();
            pose.mulPose(Axis.XP.rotationDegrees(turn[0]));
            pose.mulPose(Axis.ZP.rotationDegrees(turn[1]));
            pose.mulPose(Axis.YP.rotationDegrees(turn[0] / 2 + turn[1]));
            pose.scale(0.85f, 0.55f, 0.85f);
            pose.translate(-0.5, 0, -0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(twigs, pose, buffers, light, OverlayTexture.NO_OVERLAY,
                    net.neoforged.neoforge.client.model.data.ModelData.EMPTY, net.minecraft.client.renderer.RenderType.cutout());
            pose.popPose();
        }
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    @SuppressWarnings("deprecation")
    public ResourceLocation getTextureLocation(TumbleweedEntity e) {
        return TextureAtlas.LOCATION_BLOCKS;
    }
}
