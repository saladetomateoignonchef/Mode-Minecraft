package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.RocketEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Projectiles en 3D : roquette (ogive, propulseur, ailettes), missile guidé (fuselage, gouvernes) et grenade de 40 mm.
 * Le modèle est orienté le long de la trajectoire. Textures : tools/generate_projectiles.py (bandes de couleur
 * 0 = principale, 32 = accent 1, 40 = accent 2, 48 = accent 3).
 */
public class ProjectileRenderer extends EntityRenderer<RocketEntity> {
    public enum Model {
        ROCKET(1.15f), MISSILE(1.3f), GRENADE(1.0f);

        final float scale;

        Model(float scale) {
            this.scale = scale;
        }

        public ModelLayerLocation layer() {
            return new ModelLayerLocation(ModeMinecraft.id("projectile_" + name().toLowerCase()), "main");
        }

        ResourceLocation texture() {
            return ModeMinecraft.id("textures/entity/projectile_" + name().toLowerCase() + ".png");
        }
    }

    private static void box(PartDefinition root, String name, int v, float x, float y, float z, float w, float h, float d) {
        root.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, v).addBox(x, y, z, w, h, d), PartPose.ZERO);
    }

    /** Boîte carrée centrée sur l'axe du projectile, de côté `s`, entre z et z + d. */
    private static void tube(PartDefinition root, String name, int v, float s, float z, float d) {
        box(root, name, v, -s / 2, -s / 2, z, s, s, d);
    }

    /** Quatre ailettes en croix (deux plaques), envergure `span`, épaisseur 0,3. */
    private static void fins(PartDefinition root, String name, int v, float span, float z, float d) {
        box(root, name + "_h", v, -span / 2, -0.15f, z, span, 0.3f, d);
        box(root, name + "_v", v, -0.15f, -span / 2, z, 0.3f, span, d);
    }

    public static LayerDefinition definition(Model model) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition r = mesh.getRoot();
        switch (model) {
            case ROCKET -> {                                        // roquette de RPG : environ 1,2 bloc
                tube(r, "booster", 48, 2, -8, 10);
                tube(r, "nozzle", 40, 2.6f, -9.5f, 1.5f);
                tube(r, "warhead", 0, 4.2f, 2, 6);
                tube(r, "band", 32, 4.5f, 3, 1);
                tube(r, "cone", 0, 3, 8, 2);
                tube(r, "tip", 40, 1.6f, 10, 2);
                tube(r, "collar", 40, 2.8f, 1, 1);
                fins(r, "fin", 32, 6, -9, 3);
            }
            case MISSILE -> {                                       // missile guidé : environ 1,8 bloc
                tube(r, "body", 0, 2.4f, -12, 22);
                tube(r, "nose", 32, 1.8f, 10, 2);
                tube(r, "seeker", 40, 1, 12, 1.2f);
                tube(r, "band", 32, 2.6f, 5, 1);
                tube(r, "band2", 48, 2.6f, -6, 1);
                tube(r, "nozzle", 48, 1.8f, -13, 1);
                fins(r, "canard", 40, 5, 6, 2);
                fins(r, "tail", 40, 7, -12, 4);
            }
            case GRENADE -> {                                       // grenade de 40 mm
                tube(r, "base", 32, 2.8f, -2.6f, 0.8f);
                tube(r, "body", 0, 2.4f, -1.8f, 3);
                tube(r, "head", 40, 2.4f, 1.2f, 1.4f);
                tube(r, "tip", 40, 1.4f, 2.6f, 0.9f);
                tube(r, "ring", 48, 2.6f, 0.6f, 0.6f);
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private final Model model;
    private final ModelPart root;

    public ProjectileRenderer(EntityRendererProvider.Context ctx, Model model) {
        super(ctx);
        this.model = model;
        this.root = ctx.bakeLayer(model.layer());
    }

    @Override
    public void render(RocketEntity e, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        Vec3 v = e.getDeltaMovement();
        float heading, pitch;
        if (v.lengthSqr() > 0.01) {                              // la vitesse donne l'axe exact dès la première image
            heading = (float) Math.toDegrees(Math.atan2(v.x, v.z));
            pitch = (float) Math.toDegrees(Math.atan2(v.y, v.horizontalDistance()));
        } else {
            heading = Mth.rotLerp(partial, e.yRotO, e.getYRot());
            pitch = Mth.lerp(partial, e.xRotO, e.getXRot());
        }
        pose.pushPose();
        pose.translate(0, e.getBbHeight() / 2, 0);
        pose.mulPose(Axis.YP.rotationDegrees(heading));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        pose.scale(model.scale, model.scale, model.scale);
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(model.texture()));
        root.render(pose, buffer, light, OverlayTexture.NO_OVERLAY);
        pose.popPose();
        super.render(e, yaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(RocketEntity e) {
        return model.texture();
    }
}
