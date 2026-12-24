package fr.modeminecraft.client.cargo;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Dessine des volumes avec des textures de blocs mises à l'échelle. */
record BoxDraw(PoseStack pose, MultiBufferSource buffer, int light) {
    void box(Block block, double x, double y, double z, double sx, double sy, double sz) {
        box(block.defaultBlockState(), x, y, z, sx, sy, sz);
    }

    void box(BlockState state, double x, double y, double z, double sx, double sy, double sz) {
        pose.pushPose();
        pose.translate(x, y, z);
        pose.scale((float) sx, (float) sy, (float) sz);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(state, pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }

    /** Volume centré en x et z, posé à la hauteur y. */
    void centered(Block block, double x, double y, double z, double sx, double sy, double sz) {
        box(block, x - sx / 2, y, z - sz / 2, sx, sy, sz);
    }

    /** Poutre carrée de section `t` entre deux points. */
    void beam(Block block, Vector3f from, Vector3f to, float t) {
        Vector3f along = new Vector3f(to).sub(from);
        float length = along.length();
        if (length < 0.001f) {
            return;
        }
        pose.pushPose();
        pose.translate(from.x, from.y, from.z);
        pose.mulPose(new Quaternionf().rotationTo(new Vector3f(0, 0, 1), along.normalize()));
        pose.translate(-t / 2, -t / 2, 0);
        pose.scale(t, t, length);
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
    }
}
