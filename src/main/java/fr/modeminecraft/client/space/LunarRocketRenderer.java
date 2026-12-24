package fr.modeminecraft.client.space;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.space.rocket.LunarRocketEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** La fusée lunaire, modélisée en lignes courbes : corps, deux propulseurs, tuyères, pieds télescopiques et flammes. */
public class LunarRocketRenderer extends EntityRenderer<LunarRocketEntity> {
    private static final ResourceLocation PARTS = ModeMinecraft.id("textures/entity/rocket/parts.png");
    private static final ResourceLocation FLAME = ModeMinecraft.id("textures/entity/rocket/flame.png");
    private static final float CORE_U = 0.75f;
    private static final float BOOSTER_X = 3.3f;

    public LunarRocketRenderer(EntityRendererProvider.Context context) {
        super(context);
        shadowRadius = 4f;
    }

    @Override
    public ResourceLocation getTextureLocation(LunarRocketEntity rocket) {
        String side = rocket.soviet() ? "urss" : "us";
        boolean frost = !rocket.onMoon() && rocket.build() >= 5 && rocket.state() <= LunarRocketEntity.COUNTDOWN;
        return ModeMinecraft.id("textures/entity/rocket/" + side + (frost ? "_frost" : "") + ".png");
    }

    @Override
    public boolean shouldRender(LunarRocketEntity rocket, Frustum frustum, double x, double y, double z) {
        return frustum.isVisible(rocket.getBoundingBoxForCulling()) && rocket.shouldRender(x, y, z);
    }

    private static float coreV(float y) {
        return 1 - y / 38f;
    }

    private static float boosterV(float y) {
        return 1 - y / 24f;
    }

    /** Coin (u, v) d'une des 16 cases de la planche des pièces, avec une petite marge. */
    private static float tu(int i) {
        return (i % 4) * 0.25f + 0.005f;
    }

    private static float tv(int i) {
        return (i / 4) * 0.25f + 0.005f;
    }

    private static final float T = 0.24f;

    @Override
    public void render(LunarRocketEntity rocket, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        boolean inside = rocket.hasPassenger(Minecraft.getInstance().player) && Minecraft.getInstance().options.getCameraType().isFirstPerson();
        int build = rocket.build();
        float legs = Mth.lerp(partialTick, rocket.legsClientO, rocket.legsClient);
        body(rocket, build, inside, pose, buffers, light);
        parts(rocket, build, inside, legs, pose, buffers, light);
        float power = thrust(rocket);
        if (power > 0) {
            flames(rocket.tickCount + partialTick, power, pose, buffers);
        }
        super.render(rocket, yaw, partialTick, pose, buffers, light);
    }

    /** Poussée visible (0 à 1) d'après l'état et l'altitude. */
    static float thrust(LunarRocketEntity rocket) {
        return switch (rocket.state()) {
            case LunarRocketEntity.COUNTDOWN -> rocket.timer() > 60 ? 0 : 0.35f + 0.65f * (60 - rocket.timer()) / 60f;
            case LunarRocketEntity.ASCENT -> 1f;
            case LunarRocketEntity.DESCENT -> rocket.getY() - rocket.ground() < 80 ? 0.6f : 0f;
            default -> 0;
        };
    }

    private void body(LunarRocketEntity rocket, int build, boolean inside, PoseStack pose, MultiBufferSource buffers, int light) {
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(rocket))), pose.last(), light);
        int n = 32;
        m.frustum(0, 0, 2.2f, 2.0f, 4f, 2.25f, n, 0, coreV(2.2f), CORE_U, coreV(4f));       // jupe moteur
        m.frustum(0, 0, 4f, 2.25f, 24f, 2.25f, n, 0, coreV(4f), CORE_U, coreV(24f));        // réservoir central
        m.frustum(0, 0, 23.8f, 2.36f, 24.5f, 2.36f, n, 0, coreV(23.9f), CORE_U, coreV(24.4f));
        if (build >= 4) {
            m.frustum(0, 0, 24.5f, 2.25f, 30f, 2.25f, n, 0, coreV(24.5f), CORE_U, coreV(30f));  // étage supérieur
            m.frustum(0, 0, 30f, 2.3f, 31f, 2.05f, n, 0, coreV(30f), CORE_U, coreV(31f));
            if (!inside) {
                m.frustum(0, 0, 31f, 2.05f, 34.5f, 2.0f, n, 0, coreV(31f), CORE_U, coreV(34.5f));   // capsule
                m.frustum(0, 0, 34.5f, 2.0f, 36f, 1.4f, n, 0, coreV(34.5f), CORE_U, coreV(36f));    // ogive
                m.frustum(0, 0, 36f, 1.4f, 37f, 0.6f, n, 0, coreV(36f), CORE_U, coreV(37f));
                m.frustum(0, 0, 37f, 0.6f, 37.3f, 0.12f, n, 0, coreV(37f), CORE_U, coreV(37.3f));
            }
        }
        if (build >= 3) {
            for (float x : new float[]{-BOOSTER_X, BOOSTER_X}) {
                m.frustum(x, 0, 1.6f, 0.95f, 20f, 0.95f, 20, CORE_U, boosterV(1.6f), 1, boosterV(20f));
                m.frustum(x, 0, 20f, 0.95f, 22f, 0.55f, 20, CORE_U, boosterV(20f), 1, boosterV(22f));
                m.frustum(x, 0, 22f, 0.55f, 23f, 0.05f, 20, CORE_U, boosterV(22f), 1, boosterV(23f));
            }
        }
    }

    private void parts(LunarRocketEntity rocket, int build, boolean inside, float legs, PoseStack pose, MultiBufferSource buffers, int light) {
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityCutoutNoCull(PARTS)), pose.last(), light);
        // fond de cuve et couvercles
        m.disc(0, 2.2f, 0, 2.0f, 32, tu(10), tv(10), T, false);
        if (build < 4) {
            m.disc(0, 24.5f, 0, 2.3f, 32, tu(10), tv(10), T, true);
        }
        // trois tuyères centrales et leurs turbopompes
        for (int i = 0; i < 3; i++) {
            float a = Mth.HALF_PI + i * Mth.TWO_PI / 3;
            float x = Mth.cos(a) * 1.1f, z = Mth.sin(a) * 1.1f;
            nozzle(m, x, z, 0.3f, 2.2f, 0.85f, 0.42f);
            float next = a + Mth.TWO_PI / 3;
            m.tube(new Vector3f(x * 1.25f, 2.0f, z * 1.25f), new Vector3f(Mth.cos(next) * 1.35f, 1.75f, Mth.sin(next) * 1.35f),
                    0.11f, 6, tu(5), tv(5), T);
            m.tube(new Vector3f(x * 0.4f, 2.2f, z * 0.4f), new Vector3f(x, 1.5f, z), 0.16f, 6, tu(5), tv(5), T);
        }
        if (build >= 3) {
            for (float side : new float[]{-1, 1}) {
                float x = side * BOOSTER_X;
                nozzle(m, x, 0, 0.2f, 1.6f, 0.6f, 0.4f);
                m.disc(x, 1.6f, 0, 0.95f, 20, tu(10), tv(10), T, false);
                for (float y : new float[]{5f, 18f}) {                                        // jambes de force
                    m.tube(new Vector3f(side * 2.2f, y, 0.55f), new Vector3f(side * 2.5f, y + 0.9f, 0.55f), 0.13f, 6, tu(2), tv(2), T);
                    m.tube(new Vector3f(side * 2.2f, y, -0.55f), new Vector3f(side * 2.5f, y + 0.9f, -0.55f), 0.13f, 6, tu(2), tv(2), T);
                    m.tube(new Vector3f(side * 2.2f, y + 0.9f, 0), new Vector3f(side * 2.45f, y, 0), 0.1f, 6, tu(2), tv(2), T);
                }
            }
            // conduites d'alimentation externes
            for (float z : new float[]{-1, 1}) {
                float px = 1.68f, pz = z * 1.68f;
                m.tube(new Vector3f(px, 4f, pz), new Vector3f(px, 23.8f, pz), 0.17f, 8, tu(5), tv(5), T);
                m.tube(new Vector3f(px, 4f, pz), new Vector3f(1.0f, 2.3f, z), 0.17f, 8, tu(5), tv(5), T);
            }
        }
        // grilles aérodynamiques : repliées le long du corps, déployées pendant la descente
        boolean fins = rocket.state() == LunarRocketEntity.DESCENT;
        for (int i = 0; i < 4; i++) {
            float a = Mth.HALF_PI / 2 + i * Mth.HALF_PI;
            Vector3f out = new Vector3f(Mth.cos(a), 0, Mth.sin(a));
            Vector3f tangent = new Vector3f(-out.z, 0, out.x).mul(0.7f);
            Vector3f pivot = new Vector3f(out).mul(2.38f).add(0, 23.4f, 0);
            Vector3f tip = new Vector3f(pivot).add(fins ? new Vector3f(out).mul(1.5f) : new Vector3f(0, -1.5f, 0));
            m.quad(new Vector3f(pivot).sub(tangent), new Vector3f(pivot).add(tangent), new Vector3f(tip).add(tangent),
                    new Vector3f(tip).sub(tangent), tu(4), tv(4), tu(4) + T, tv(4) + T);
        }
        // quatre pieds hydrauliques
        for (int i = 0; i < 4; i++) {
            float sx = i < 2 ? 1 : -1, sz = i % 2 == 0 ? 1 : -1;
            Vector3f hinge = new Vector3f(sx * 1.6f, 8f, sz * 1.6f);
            Vector3f down = new Vector3f(sx * 3.2f, -7.85f, sz * 3.2f);
            float length = down.length();
            Vector3f dir = new Vector3f(sx * 0.035f, 1f, sz * 0.035f).normalize().lerp(down.normalize(), legs).normalize();
            Vector3f foot = new Vector3f(dir).mul(length).add(hinge);
            Vector3f mid = new Vector3f(hinge).lerp(foot, 0.55f);
            m.tube(hinge, mid, 0.3f, 8, tu(2), tv(2), T);
            m.tube(mid, foot, 0.2f, 8, tu(3), tv(3), T);
            Vector3f root = new Vector3f(sx * 1.6f, 4.6f, sz * 1.6f);
            Vector3f knee = new Vector3f(hinge).lerp(foot, 0.5f);
            Vector3f half = new Vector3f(root).lerp(knee, 0.55f);
            m.tube(root, half, 0.19f, 8, tu(2), tv(2), T);
            m.tube(half, knee, 0.11f, 8, tu(3), tv(3), T);
            m.frustum(foot.x, foot.z, foot.y - 0.15f, 0.72f, foot.y + 0.18f, 0.45f, 12, tu(6), tv(6) + T, tu(6) + T, tv(6));
            m.disc(foot.x, foot.y - 0.15f, foot.z, 0.72f, 12, tu(6), tv(6), T, false);
        }
        // ascenseur de cabine : câbles, échelle et nacelle, côté sud, sur la Lune
        if (rocket.onMoon() && rocket.state() == LunarRocketEntity.IDLE) {
            float z = 2.75f;
            m.box(-0.75f, 31.3f, 1.9f, 0.75f, 31.5f, z + 0.5f, tu(2), tv(2), T);
            for (float x : new float[]{-0.45f, 0.45f}) {
                m.tube(new Vector3f(x, 0.1f, z), new Vector3f(x, 31.4f, z), 0.06f, 5, tu(8), tv(8), T);
            }
            for (float y = 0.5f; y < 31; y += 0.45f) {
                m.box(-0.45f, y, z - 0.04f, 0.45f, y + 0.06f, z + 0.04f, tu(2), tv(2), T);
            }
            m.box(-0.7f, 0.05f, z + 0.15f, 0.7f, 0.2f, z + 1.25f, tu(7), tv(7), T);
            for (float x : new float[]{-0.68f, 0.68f}) {
                m.tube(new Vector3f(x, 0.2f, z + 1.2f), new Vector3f(x, 1.5f, z + 1.2f), 0.05f, 5, tu(3), tv(3), T);
                m.tube(new Vector3f(x, 1.5f, z + 1.2f), new Vector3f(x, 1.5f, z + 0.2f), 0.05f, 5, tu(3), tv(3), T);
                m.tube(new Vector3f(x, 1.5f, z + 0.7f), new Vector3f(x * 0.4f, 31.3f, z + 0.3f), 0.02f, 4, tu(8), tv(8), T);
            }
        }
        // pylône de la tour de sauvetage et antenne
        if (build >= 4 && !inside) {
            m.tube(new Vector3f(0, 37.2f, 0), new Vector3f(0, 38f, 0), 0.07f, 6, tu(3), tv(3), T);
            for (int i = 0; i < 4; i++) {
                float a = i * Mth.HALF_PI;
                m.tube(new Vector3f(Mth.cos(a) * 1.0f, 36.4f, Mth.sin(a) * 1.0f), new Vector3f(0, 37.7f, 0), 0.05f, 5, tu(2), tv(2), T);
            }
        }
    }

    private static void nozzle(Mesh m, float x, float z, float y0, float y1, float bottom, float top) {
        float mid = (y0 + y1) / 2, half = bottom * 0.72f + top * 0.28f;
        m.frustum(x, z, y0, bottom, mid, half, 16, tu(0), tv(0) + T, tu(0) + T, tv(0) + T / 2);
        m.frustum(x, z, mid, half, y1, top, 16, tu(0), tv(0) + T / 2, tu(0) + T, tv(0));
        m.frustum(x, z, y0 + 0.02f, bottom * 0.94f, mid, half * 0.9f, 16, tu(1), tv(1), tu(1) + T, tv(1) + T);
    }

    /** Cinq panaches : cœur blanc, enveloppe orangée qui vacille. */
    private void flames(float time, float power, PoseStack pose, MultiBufferSource buffers) {
        Mesh m = new Mesh(buffers.getBuffer(RenderType.entityTranslucentEmissive(FLAME)), pose.last(), 0xF000F0);
        float[][] origins = {
                {0, 1.1f, 0.3f, 0.8f}, {-0.953f, -0.55f, 0.3f, 0.8f}, {0.953f, -0.55f, 0.3f, 0.8f},
                {-BOOSTER_X, 0, 0.2f, 0.58f}, {BOOSTER_X, 0, 0.2f, 0.58f}};
        for (int i = 0; i < origins.length; i++) {
            float[] o = origins[i];
            float flicker = 0.88f + 0.12f * Mth.sin(time * 2.3f + i * 1.7f) * Mth.sin(time * 1.1f + i);
            float length = 13f * power * flicker;
            m.a = 215;
            m.g = 225;
            m.b = 180;
            m.frustum(o[0], o[1], o[2], o[3] * 0.98f, o[2] - length * 0.45f, o[3] * 1.35f, 12, 0, 0, 1, 0.45f);
            m.frustum(o[0], o[1], o[2] - length * 0.45f, o[3] * 1.35f, o[2] - length, 0.12f, 12, 0, 0.45f, 1, 1);
            m.a = 250;
            m.g = 255;
            m.b = 255;
            m.frustum(o[0], o[1], o[2], o[3] * 0.55f, o[2] - length * 0.42f, 0.05f, 10, 0, 0, 1, 0.3f);
        }
    }
}
