package fr.modeminecraft.client.space;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.space.rocket.CryoSphereBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;
import org.joml.Vector3f;

/** Grande cuve blanche sur quatre pieds métalliques. */
public class CryoSphereRenderer implements BlockEntityRenderer<CryoSphereBlockEntity> {
    private static final ResourceLocation TANK = ModeMinecraft.id("textures/entity/rocket/sphere.png");
    private static final ResourceLocation PARTS = ModeMinecraft.id("textures/entity/rocket/parts.png");

    public CryoSphereRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(CryoSphereBlockEntity be, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int sky = be.getLevel() == null ? light : LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above(5));
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        new Mesh(buffers.getBuffer(RenderType.entityCutoutNoCull(TANK)), pose.last(), sky).sphere(0, 0, 0, 4.2f, 18, 28);
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityCutoutNoCull(PARTS)), pose.last(), sky);
        float u = 0.505f, v = 0.005f;                                              // case « acier »
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sz = -1; sz <= 1; sz += 2) {
                Vector3f top = new Vector3f(sx * 2.7f, -1.2f, sz * 2.7f);
                Vector3f foot = new Vector3f(sx * 3.6f, -6.5f, sz * 3.6f);
                m.tube(top, foot, 0.26f, 8, u, v, 0.24f);
                m.tube(new Vector3f(sx * 3.2f, -4.2f, sz * 3.2f), new Vector3f(-sx * 3.4f, -5.6f, sz * 3.4f), 0.09f, 5, u, v, 0.24f);
                m.disc(sx * 3.6f, -6.45f, sz * 3.6f, 0.55f, 10, u, v, 0.24f, true);
            }
        }
        pose.popPose();
    }

    @Override
    public boolean shouldRenderOffScreen(CryoSphereBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 256;
    }

    @Override
    public AABB getRenderBoundingBox(CryoSphereBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(6, 7, 6);
    }
}
