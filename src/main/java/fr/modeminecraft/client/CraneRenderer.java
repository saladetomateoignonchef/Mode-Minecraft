package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.crane.CraneEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Dessine la grue avec des blocs mis à l'échelle : socle, tourelle, cabine, flèche treillis, câble, crochet et charge. */
public class CraneRenderer extends EntityRenderer<CraneEntity> {
    public CraneRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.6f;
    }

    @Override
    public void render(CraneEntity crane, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffer, int light) {
        float turret = Mth.rotLerp(partial, crane.turretO, crane.turret());
        float boom = Mth.lerp(partial, crane.boomO, crane.boom());
        float cable = Mth.lerp(partial, crane.cableO, crane.cable());
        float swing = Mth.lerp(partial, crane.swingO, crane.swing());
        Draw d = new Draw(pose, buffer, light);

        d.box(Blocks.POLISHED_DEEPSLATE, -1.45f, 0, -1.45f, 2.9f, 0.4f, 2.9f);
        d.box(Blocks.YELLOW_CONCRETE, -0.75f, 0.4f, -0.75f, 1.5f, 1.3f, 1.5f);

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-turret));
        d.box(Blocks.YELLOW_CONCRETE, -1.3f, 1.7f, -1.7f, 2.6f, 0.35f, 2.9f);                 // plancher de la tourelle
        d.box(Blocks.GRAY_CONCRETE, -1.2f, 2.05f, -2.5f, 2.4f, 1.0f, 0.9f);                   // contrepoids
        d.box(Blocks.BLACK_CONCRETE, -1.22f, 2.35f, -2.52f, 2.44f, 0.22f, 0.92f);
        d.box(Blocks.YELLOW_CONCRETE, -1.15f, 2.05f, -1.55f, 1.3f, 1.0f, 1.5f);               // groupe hydraulique
        // cabine vitrée à gauche de la flèche, ses deux leviers
        d.box(Blocks.GLASS, 0.45f, 2.05f, -0.1f, 1.1f, 1.5f, 1.3f);
        d.box(Blocks.YELLOW_CONCRETE, 0.4f, 3.55f, -0.15f, 1.2f, 0.12f, 1.4f);
        d.box(Blocks.IRON_BLOCK, 0.72f, 2.05f, 0.75f, 0.07f, 0.65f, 0.07f);
        d.box(Blocks.IRON_BLOCK, 1.18f, 2.05f, 0.75f, 0.07f, 0.65f, 0.07f);
        d.box(Blocks.RED_CONCRETE, 0.69f, 2.7f, 0.72f, 0.13f, 0.13f, 0.13f);
        d.box(Blocks.RED_CONCRETE, 1.15f, 2.7f, 0.72f, 0.13f, 0.13f, 0.13f);
        boolean blink = (crane.tickCount / 10) % 2 == 0;                                      // gyrophare orange
        new Draw(pose, buffer, blink ? LightTexture.FULL_BRIGHT : light)
                .box(blink ? Blocks.SHROOMLIGHT : Blocks.ORANGE_TERRACOTTA, 0.85f, 3.67f, 0.35f, 0.3f, 0.3f, 0.3f);

        // flèche treillis
        double a = Math.toRadians(boom);
        Vector3f foot = new Vector3f(0, CraneEntity.PIVOT_Y, 0);
        Vector3f dir = new Vector3f(0, (float) Math.sin(a), (float) Math.cos(a));
        Vector3f up = new Vector3f(0, (float) Math.cos(a), (float) -Math.sin(a));
        Vector3f tip = new Vector3f(dir).mul(CraneEntity.BOOM_LENGTH).add(foot);
        Vector3f[] offsets = new Vector3f[4];
        for (int i = 0; i < 4; i++) {
            offsets[i] = new Vector3f(up).mul(i < 2 ? 0.35f : -0.35f).add(i % 2 == 0 ? 0.35f : -0.35f, 0, 0);
            d.beam(Blocks.YELLOW_CONCRETE, new Vector3f(foot).add(offsets[i]), new Vector3f(tip).add(offsets[i]), 0.12f);
        }
        int bays = 12;
        for (int k = 0; k < bays; k++) {
            Vector3f from = new Vector3f(dir).mul(CraneEntity.BOOM_LENGTH * k / bays).add(foot);
            Vector3f to = new Vector3f(dir).mul(CraneEntity.BOOM_LENGTH * (k + 1) / bays).add(foot);
            for (int[] face : new int[][]{{0, 1}, {2, 3}, {0, 2}, {1, 3}}) {
                Vector3f p = new Vector3f(from).add(offsets[face[k % 2]]);
                Vector3f q = new Vector3f(to).add(offsets[face[1 - k % 2]]);
                d.beam(Blocks.YELLOW_CONCRETE, p, q, 0.06f);
            }
        }
        d.beam(Blocks.BLACK_CONCRETE, new Vector3f(0, 3.1f, -1.9f), new Vector3f(tip).add(0, 0.3f, 0), 0.05f);   // hauban
        pose.popPose();

        // câble, crochet et charge (repère de l'entité, sans rotation)
        Vec3 t = CraneEntity.boomTip(turret, boom);
        double yaw = Math.toRadians(turret);
        Vector3f top = new Vector3f((float) t.x, (float) t.y, (float) t.z);
        Vector3f hook = new Vector3f(top).add((float) (Math.cos(yaw) * swing * cable), -cable, (float) (Math.sin(yaw) * swing * cable));
        d.beam(Blocks.BLACK_CONCRETE, top, hook, 0.06f);
        d.box(Blocks.IRON_BLOCK, hook.x - 0.22f, hook.y - 0.1f, hook.z - 0.22f, 0.44f, 0.4f, 0.44f);
        d.box(Blocks.IRON_BLOCK, hook.x - 0.06f, hook.y - 0.4f, hook.z - 0.06f, 0.12f, 0.3f, 0.12f);
        BlockState load = crane.loadBlock();
        if (!load.isAir()) {
            pose.pushPose();
            pose.translate(hook.x - 0.5, hook.y - 1.4, hook.z - 0.5);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(load, pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            for (float[] c : new float[][]{{-0.45f, -0.45f}, {0.45f, -0.45f}, {-0.45f, 0.45f}, {0.45f, 0.45f}}) {
                d.beam(Blocks.BLACK_CONCRETE, new Vector3f(hook).add(0, -0.3f, 0), new Vector3f(hook).add(c[0], -0.45f, c[1]), 0.04f);
            }
        }
        super.render(crane, entityYaw, partial, pose, buffer, light);
    }

    private record Draw(PoseStack pose, MultiBufferSource buffer, int light) {
        void box(Block block, float x, float y, float z, float sx, float sy, float sz) {
            pose.pushPose();
            pose.translate(x, y, z);
            pose.scale(sx, sy, sz);
            Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffer, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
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

    @Override
    public ResourceLocation getTextureLocation(CraneEntity crane) {
        return ModeMinecraft.id("textures/item/crane.png");
    }
}
