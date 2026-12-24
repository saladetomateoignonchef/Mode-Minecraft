package fr.modeminecraft.client.supercar;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.supercar.CarModel;
import fr.modeminecraft.supercar.SupercarEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Rendu des supercars : peinture métallisée, carbone, vitrages, feux émissifs, ouvrants, roues et étriers, câble. */
public class CarRenderer extends EntityRenderer<SupercarEntity> {
    private static final ResourceLocation PAINT = ModeMinecraft.id("textures/entity/supercar/paint.png");
    private static final ResourceLocation CARBON = ModeMinecraft.id("textures/entity/supercar/carbon.png");
    private static final ResourceLocation DECAL = ModeMinecraft.id("textures/entity/supercar/decal.png");
    private static final ResourceLocation GLASS = ModeMinecraft.id("textures/entity/supercar/glass.png");

    public CarRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 1.3f;
    }

    @Override
    public ResourceLocation getTextureLocation(SupercarEntity car) {
        return PAINT;
    }

    private static int paint(CarModel m) {
        return switch (m) {
            case CYBER_ROADSTER -> 0xB0101C;                       // rouge carmin
            case STEALTH_HYPER -> 0x24262A;                        // noir satiné
            case LMDH_PROTO -> 0xC4CAD2;                           // argent liquide
            case ROSSO_GT3 -> 0xD4060E;                            // rosso corsa
            case TORO_SV -> 0xFF7A00;                              // arancio
            case AERO_SPIDER -> 0xD8641A;                          // papaye
        };
    }

    private static int accent(CarModel m) {
        return switch (m) {
            case LMDH_PROTO -> 0x0E1A44;                           // bleu nuit
            case STEALTH_HYPER -> 0xE01020;                        // liseré rouge
            default -> 0x1A1A1E;
        };
    }

    private static int caliper(CarModel m) {
        return switch (m) {
            case TORO_SV -> 0xFF8800;
            case AERO_SPIDER -> 0x1470FF;
            case ROSSO_GT3 -> 0xF2C200;
            case STEALTH_HYPER -> 0xE01020;
            case LMDH_PROTO -> 0x2A8CFF;
            default -> 0xC8101C;
        };
    }

    private static int rim(CarModel m) {
        return switch (m) {
            case ROSSO_GT3 -> 0xC6C8CC;
            case AERO_SPIDER -> 0x2A2A2E;
            case TORO_SV -> 0x202024;
            default -> 0x8A8E96;
        };
    }

    /** Couche de rendu d'une matière. */
    private static int layer(CarGeometry.Mat mat) {
        return switch (mat) {
            case CARBON -> 1;
            case DECAL -> 2;
            case GLASS -> 3;
            default -> 0;
        };
    }

    @Override
    public void render(SupercarEntity car, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        CarModel m = car.model();
        CarGeometry geo = CarGeometry.of(m);
        float bodyYaw = Mth.rotLerp(partial, car.yRotO, car.getYRot());
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-bodyYaw));
        pose.scale(-1, 1, 1);                                        // x de la géométrie = droite du conducteur
        // suspension : abaissée en mode piste, roulis en virage
        float drop = car.mode() == 2 ? -0.02f : 0;
        float roll = car.steering() * Math.min(1, Math.abs(car.syncedSpeed())) * 1.4f;
        RenderType[] types = {RenderType.entityCutoutNoCull(PAINT), RenderType.entityCutoutNoCull(CARBON),
                RenderType.entityCutoutNoCull(DECAL), RenderType.entityTranslucent(GLASS)};
        for (int layer = 0; layer < types.length; layer++) {
            VertexConsumer out = buffers.getBuffer(types[layer]);
            pose.pushPose();
            pose.translate(0, drop, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(roll));
            body(car, geo, partial, pose, out, layer, light);
            pose.popPose();
            wheels(car, geo, partial, pose, out, layer, light);
        }
        pose.popPose();
        plugCable(car, partial, pose, buffers, light);
        super.render(car, yaw, partial, pose, buffers, light);
    }

    private void body(SupercarEntity car, CarGeometry geo, float partial, PoseStack pose, VertexConsumer out, int layer, int light) {
        CarModel m = car.model();
        emit(car, geo, CarGeometry.Group.BODY, pose, out, layer, light);
        // portières : ciseaux (rotation vers le ciel) ou papillon (vers le haut et l'extérieur)
        for (int side : new int[]{1, -1}) {
            float open = side > 0 ? Mth.lerp(partial, car.doorRO, car.doorR) : Mth.lerp(partial, car.doorLO, car.doorL);
            open = open * open * (3 - 2 * open);
            Vector3f hinge = geo.doorHinge(side);
            pose.pushPose();
            pose.translate(hinge.x, hinge.y, hinge.z);
            switch (m.doors) {
                case SCISSOR_90 -> pose.mulPose(Axis.XP.rotationDegrees(82 * open));
                case SCISSOR_72 -> {
                    pose.mulPose(Axis.ZP.rotationDegrees(-side * 10 * open));
                    pose.mulPose(Axis.XP.rotationDegrees(72 * open));
                }
                case BUTTERFLY -> {
                    pose.mulPose(Axis.ZP.rotationDegrees(-side * 42 * open));
                    pose.mulPose(Axis.XP.rotationDegrees(42 * open));
                }
            }
            pose.translate(-hinge.x, -hinge.y, -hinge.z);
            emit(car, geo, side > 0 ? CarGeometry.Group.DOOR_R : CarGeometry.Group.DOOR_L, pose, out, layer, light);
            pose.popPose();
        }
        lid(car, geo, CarGeometry.Group.HOOD, geo.hoodPivot(), -52 * Mth.lerp(partial, car.hoodO, car.hood), pose, out, layer, light);
        lid(car, geo, CarGeometry.Group.REAR, geo.rearPivot(), 48 * Mth.lerp(partial, car.rearO, car.rear), pose, out, layer, light);
        float roof = Mth.lerp(partial, car.roofO, car.roof);
        if (roof < 0.999f) {
            pose.pushPose();
            pose.translate(0, -0.35f * roof, -0.55f * roof);          // la capote se replie derrière les sièges
            emit(car, geo, CarGeometry.Group.ROOF, pose, out, layer, light);
            pose.popPose();
        }
        float wing = Mth.lerp(partial, car.wingO, car.wing);
        pose.pushPose();
        Vector3f w = geo.wingPivot;
        boolean active = m == CarModel.AERO_SPIDER;
        pose.translate(w.x, w.y + (active ? Math.min(0.3f, wing) * 0.5f : 0), w.z);
        if (active) {
            pose.mulPose(Axis.XP.rotationDegrees(55 * Math.max(0, wing - 0.3f) / 0.7f + (wing > 0.05f ? 6 : 0)));
        }
        pose.translate(-w.x, -w.y, -w.z);
        emit(car, geo, CarGeometry.Group.WING, pose, out, layer, light);
        pose.popPose();
        Vector3f s = geo.steeringPivot;
        pose.pushPose();
        pose.translate(s.x, s.y, s.z);
        pose.mulPose(Axis.ZP.rotationDegrees(car.steering() * 100));
        pose.translate(-s.x, -s.y, -s.z);
        emit(car, geo, CarGeometry.Group.STEERING, pose, out, layer, light);
        pose.popPose();
    }

    private void lid(SupercarEntity car, CarGeometry geo, CarGeometry.Group group, Vector3f hinge, float angle, PoseStack pose,
                     VertexConsumer out, int layer, int light) {
        pose.pushPose();
        pose.translate(hinge.x, hinge.y, hinge.z);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        pose.translate(-hinge.x, -hinge.y, -hinge.z);
        emit(car, geo, group, pose, out, layer, light);
        pose.popPose();
    }

    private void wheels(SupercarEntity car, CarGeometry geo, float partial, PoseStack pose, VertexConsumer out, int layer, int light) {
        float roll = Mth.lerp(partial, car.wheelRotO, car.wheelRot) / geo.wheelRadius;
        float angle = car.steering() * 30 / (1 + Math.abs(car.syncedSpeed()) * 1.2f);
        for (float z : new float[]{geo.frontAxle, geo.rearAxle}) {
            for (int side : new int[]{1, -1}) {
                pose.pushPose();
                pose.translate(side * geo.track, geo.wheelRadius, z);
                if (z == geo.frontAxle) {
                    pose.mulPose(Axis.YP.rotationDegrees(-angle));
                }
                pose.scale(side, 1, 1);                              // face extérieure de chaque côté
                pose.pushPose();
                pose.mulPose(Axis.XP.rotation(roll));
                emit(car, geo, CarGeometry.Group.WHEEL, pose, out, layer, light);
                pose.popPose();
                emit(car, geo, CarGeometry.Group.CALIPER, pose, out, layer, light);
                pose.popPose();
            }
        }
    }

    private void emit(SupercarEntity car, CarGeometry geo, CarGeometry.Group group, PoseStack pose, VertexConsumer out, int layer, int light) {
        CarModel m = car.model();
        PoseStack.Pose p = pose.last();
        boolean blink = (car.tickCount / 8) % 2 == 0 || car.hazardFlash > 0 && (car.hazardFlash / 4) % 2 == 1;
        for (CarGeometry.Quad q : geo.groups.get(group)) {
            if (layer(q.mat()) != layer) {
                continue;
            }
            int color = 0xFFFFFF, alpha = 255, lum = light;
            switch (q.mat()) {
                case PAINT -> color = paint(m);
                case ACCENT -> color = accent(m);
                case CARBON -> color = 0xFFFFFF;
                case DARK -> color = 0x141416;
                case METAL -> color = group == CarGeometry.Group.WHEEL ? rim(m) : 0xA8ACB4;
                case TRIM -> color = 0x202228;
                case LEATHER -> color = 0x26242A;
                case STITCH -> color = m == CarModel.TORO_SV || m == CarModel.AERO_SPIDER ? 0xFF7A00 : 0xD02030;
                case ENGINE -> color = m.electric ? 0xFF8000 : m == CarModel.TORO_SV ? 0x303034 : 0xC01818;
                case CALIPER -> color = caliper(m);
                case GLASS -> {
                    color = 0x6A8294;
                    alpha = 70;
                }
                case HEAD -> {
                    boolean on = car.lights() >= 2;
                    color = on ? 0xFFF8E8 : 0x9AA4B0;
                    lum = on ? LightTexture.FULL_BRIGHT : light;
                }
                case DRL -> {
                    boolean on = car.lights() >= 1 || car.flag(SupercarEntity.ENGINE);
                    color = on ? 0xEAF6FF : 0x5A6270;
                    lum = on ? LightTexture.FULL_BRIGHT : light;
                }
                case TAIL -> {
                    boolean brake = car.flag(SupercarEntity.BRAKING), on = brake || car.lights() >= 1;
                    color = brake ? 0xFF1410 : on ? 0xB00A08 : 0x5A0C0C;
                    lum = on ? LightTexture.FULL_BRIGHT : light;
                }
                case IND_L, IND_R -> {
                    boolean on = blink && (car.flag(q.mat() == CarGeometry.Mat.IND_L ? SupercarEntity.IND_L : SupercarEntity.IND_R) || car.hazardFlash > 0);
                    color = on ? 0xFFA000 : 0x6A4A20;
                    lum = on ? LightTexture.FULL_BRIGHT : light;
                }
                case REVERSE -> {
                    boolean on = car.flag(SupercarEntity.REVERSE);
                    color = on ? 0xFFFFFF : 0x808890;
                    lum = on ? LightTexture.FULL_BRIGHT : light;
                }
                case SCREEN -> {
                    boolean on = car.flag(SupercarEntity.ENGINE);
                    color = on ? 0x3AD0FF : 0x0A0C10;
                    lum = on ? LightTexture.FULL_BRIGHT : light;
                }
                case LETTER -> color = m == CarModel.ROSSO_GT3 ? 0xF2C200 : m == CarModel.LMDH_PROTO ? 0x2A8CFF : 0xD8D8D8;
                case DECAL -> color = 0xFFFFFF;
            }
            vertex(out, p, q.a(), q.n(), q.u0(), q.v0(), color, alpha, lum);
            vertex(out, p, q.b(), q.n(), q.u1(), q.v0(), color, alpha, lum);
            vertex(out, p, q.c(), q.n(), q.u1(), q.v1(), color, alpha, lum);
            vertex(out, p, q.d(), q.n(), q.u0(), q.v1(), color, alpha, lum);
        }
    }

    private static void vertex(VertexConsumer out, PoseStack.Pose pose, Vector3f at, Vector3f n, float u, float v, int color, int alpha, int light) {
        out.addVertex(pose, at.x, at.y, at.z).setColor((color >> 16) & 255, (color >> 8) & 255, color & 255, alpha).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, n.x, n.y, n.z);
    }

    /** Câble de recharge ou tuyau de la pompe, souple, jusqu'à la trappe arrière gauche. */
    private void plugCable(SupercarEntity car, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        BlockPos plug = car.plug().orElse(null);
        if (plug == null) {
            return;
        }
        CarModel m = car.model();
        Vec3 base = car.getPosition(partial);
        Vec3 port = car.local(-m.width / 2 - 0.02, 0.62, -m.length * 0.24).subtract(car.position());
        Vec3 socket = new Vec3(plug.getX() + 0.5, plug.getY() + (m.electric ? 0.75 : 0.95), plug.getZ() + 0.5).subtract(base);
        VertexConsumer out = buffers.getBuffer(RenderType.entityCutoutNoCull(PAINT));
        fr.modeminecraft.client.space.Mesh mesh = new fr.modeminecraft.client.space.Mesh(out, pose.last(), light);
        int shade = m.electric ? 30 : 16;
        mesh.r = shade;
        mesh.g = m.electric ? 120 : 16;
        mesh.b = m.electric ? 60 : 18;
        Vector3f previous = socket.toVector3f();
        for (int i = 1; i <= 14; i++) {
            float t = i / 14f;
            Vec3 p = socket.lerp(port, t);
            double sag = Math.sin(Math.PI * t) * Math.min(0.55, socket.y - 0.08);
            Vector3f next = new Vector3f((float) p.x, (float) Math.max(0.06, p.y - sag), (float) p.z);
            mesh.tube(previous, next, m.electric ? 0.035f : 0.05f, 6, 0, 0, 0.1f);
            previous = next;
        }
        if (car.flag(SupercarEntity.FLAP) && m.electric) {                   // anneau de charge : rouge, ambre, vert
            float level = car.level01();
            mesh.light = LightTexture.FULL_BRIGHT;
            boolean blink = level < 1 && (car.tickCount / 10) % 2 == 0;
            mesh.r = level < 0.2f ? 255 : level < 0.8f ? 255 : 40;
            mesh.g = level < 0.2f ? 40 : level < 0.8f ? 170 : blink ? 120 : 255;
            mesh.b = 30;
            Vector3f c = port.toVector3f();
            mesh.box(c.x - 0.05f, c.y - 0.05f, c.z - 0.05f, c.x + 0.05f, c.y + 0.05f, c.z + 0.05f, 0, 0, 0.1f);
        }
    }
}
