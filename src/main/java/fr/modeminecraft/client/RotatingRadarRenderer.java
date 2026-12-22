package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.block.city.RotatingRadarBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** Parabole de l'antenne radar : trois panneaux courbés, bras et cornet, qui tournent sur le socle. */
public class RotatingRadarRenderer implements BlockEntityRenderer<RotatingRadarBlockEntity> {
    public static final ModelLayerLocation LAYER = new ModelLayerLocation(ModeMinecraft.id("rotating_radar"), "main");
    private static final ResourceLocation TEXTURE = ModeMinecraft.id("textures/entity/rotating_radar.png");
    private final ModelPart root;

    public RotatingRadarRenderer(BlockEntityRendererProvider.Context ctx) {
        root = ctx.bakeLayer(LAYER);
    }

    public static LayerDefinition definition() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        r.addOrReplaceChild("pivot", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5f, 0, -1.5f, 3, 8, 3), PartPose.ZERO);
        r.addOrReplaceChild("center", CubeListBuilder.create().texOffs(0, 0).addBox(-8, 6, -1, 16, 12, 2), PartPose.ZERO);
        r.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 16).addBox(-9, 0, -1, 9, 10, 2),
                PartPose.offsetAndRotation(-8, 7, 0, 0, 0.5f, 0));
        r.addOrReplaceChild("right", CubeListBuilder.create().texOffs(24, 16).addBox(0, 0, -1, 9, 10, 2),
                PartPose.offsetAndRotation(8, 7, 0, 0, -0.5f, 0));
        r.addOrReplaceChild("arm", CubeListBuilder.create().texOffs(14, 40).addBox(-0.5f, 11, 1, 1, 1, 9), PartPose.ZERO);
        r.addOrReplaceChild("horn", CubeListBuilder.create().texOffs(0, 54).addBox(-1.5f, 10, 9, 3, 3, 3), PartPose.ZERO);
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void render(RotatingRadarBlockEntity be, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        float time = be.getLevel() == null ? 0 : (be.getLevel().getGameTime() % 3600) + partial;
        pose.pushPose();
        pose.translate(0.5, 0.5, 0.5);
        pose.mulPose(Axis.YP.rotationDegrees(time * 3 + (be.getBlockPos().getX() * 37 % 360)));
        pose.scale(2f, 2f, 2f);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
        root.render(pose, buffer, light, overlay);
        pose.popPose();
    }

    @Override
    public int getViewDistance() {
        return 160;
    }

    @Override
    public AABB getRenderBoundingBox(RotatingRadarBlockEntity be) {
        return new AABB(be.getBlockPos()).inflate(3);
    }
}
