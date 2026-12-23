package fr.modeminecraft.client.space;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.math.Axis;
import fr.modeminecraft.ModeMinecraft;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.Random;

/**
 * Ciel lunaire : noir absolu en permanence, sans nuages ni brouillard ; Soleil blanc sans halo, Terre immobile
 * au-dessus de l'horizon sud (sa phase suit le Soleil) et étoiles, plus nettes quand le Soleil est couché. Les ombres
 * sont très sombres : sans atmosphère, rien ne diffuse la lumière.
 */
public class MoonEffects extends DimensionSpecialEffects {
    private static final ResourceLocation EARTH = ModeMinecraft.id("textures/environment/earth_phases.png");
    private static final ResourceLocation SUN = ModeMinecraft.id("textures/environment/lunar_sun.png");
    private static final float[][] STARS = stars();

    public MoonEffects() {
        super(Float.NaN, true, SkyType.NONE, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return Vec3.ZERO;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public boolean renderSnowAndRain(ClientLevel level, int ticks, float partialTick, LightTexture light, double x, double y, double z) {
        return true;
    }

    @Override
    public boolean tickRain(ClientLevel level, int ticks, Camera camera) {
        return true;
    }

    @Override
    public void adjustLightmapColors(ClientLevel level, float partialTicks, float skyDarken, float skyLight, float blockLight,
                                     int pixelX, int pixelY, Vector3f colors) {
        float sky = pixelY / 15f, block = pixelX / 15f;
        float blockShare = block * block * (3 - 2 * block);
        float shadow = (float) Math.pow(sky, 2.2);                        // à l'ombre : presque noir
        float k = Mth.lerp(blockShare, Math.max(0.03f, shadow), 1.0f);
        colors.mul(k);
        // clair de Terre : une lueur bleutée à ciel ouvert, surtout pendant la nuit lunaire
        float earthshine = 0.085f * sky * sky * (1 - skyDarken) * (1 - blockShare);
        colors.add(earthshine * 0.75f, earthshine * 0.85f, earthshine * 1.15f);
    }

    private static float[][] stars() {
        Random r = new Random(1969);
        float[][] out = new float[2200][];
        for (int i = 0; i < out.length; i++) {
            Vector3f dir = new Vector3f((float) r.nextGaussian(), (float) r.nextGaussian(), (float) r.nextGaussian()).normalize();
            Vector3f a = new Vector3f(dir).cross(0.3f, 0.9f, 0.1f).normalize();
            Vector3f b = new Vector3f(dir).cross(a).normalize();
            float size = 0.07f + r.nextFloat() * r.nextFloat() * 0.22f;
            float bright = 0.35f + r.nextFloat() * 0.65f;
            out[i] = new float[]{dir.x * 100, dir.y * 100, dir.z * 100, a.x * size, a.y * size, a.z * size,
                    b.x * size, b.y * size, b.z * size, bright};
        }
        return out;
    }

    @Override
    public boolean renderSky(ClientLevel level, int ticks, float partialTick, Matrix4f modelViewMatrix, Camera camera,
                             Matrix4f projectionMatrix, boolean isFoggy, Runnable setupFog) {
        float time = level.getTimeOfDay(partialTick);
        Quaternionf sunTurn = new Quaternionf().rotateY(-Mth.HALF_PI).rotateX(time * Mth.TWO_PI);
        Vector3f sun = sunTurn.transform(new Vector3f(0, 1, 0));
        float day = Mth.clamp(sun.y * 4 + 0.5f, 0, 1);

        PoseStack pose = new PoseStack();
        pose.mulPose(modelViewMatrix);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.disableCull();
        RenderSystem.enableBlend();
        RenderSystem.setShaderColor(1, 1, 1, 1);

        // étoiles (discrètes en plein soleil, nettes la nuit)
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        pose.pushPose();
        pose.mulPose(Axis.ZP.rotationDegrees(time * 360));
        Matrix4f m = pose.last().pose();
        float shine = Mth.lerp(day, 1.0f, 0.55f);
        for (float[] s : STARS) {
            float a = s[9] * shine;
            buffer.addVertex(m, s[0] - s[3], s[1] - s[4], s[2] - s[5]).setColor(1f, 1f, 1f, a);
            buffer.addVertex(m, s[0] - s[6], s[1] - s[7], s[2] - s[8]).setColor(1f, 1f, 1f, a);
            buffer.addVertex(m, s[0] + s[3], s[1] + s[4], s[2] + s[5]).setColor(1f, 1f, 1f, a);
            buffer.addVertex(m, s[0] + s[6], s[1] + s[7], s[2] + s[8]).setColor(1f, 1f, 1f, a);
        }
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        pose.popPose();

        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        // Soleil : disque blanc pur, sans halo atmosphérique
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        pose.pushPose();
        pose.mulPose(sunTurn);
        quad(pose, SUN, 7, 0, 0, 1, 1);
        pose.popPose();

        // la Terre : fixe dans le ciel (la Lune lui montre toujours la même face)
        Quaternionf earthTurn = new Quaternionf().rotateX(55 * Mth.DEG_TO_RAD);
        Vector3f earth = earthTurn.transform(new Vector3f(0, 1, 0));
        double between = Math.toDegrees(Math.acos(Mth.clamp(sun.dot(earth), -1, 1)));
        int phase = (int) Math.round((180 - between) / 45);             // 0 = pleine Terre, 4 = nouvelle
        Vector3f right = earthTurn.transform(new Vector3f(1, 0, 0));
        if (phase > 0 && phase < 4 && sun.dot(right) < 0) {
            phase = 8 - phase;
        }
        phase = Math.floorMod(phase, 8);
        RenderSystem.defaultBlendFunc();
        pose.pushPose();
        pose.mulPose(earthTurn);
        float u = (phase % 4) * 0.25f, v = (phase / 4) * 0.5f;
        quad(pose, EARTH, 39, u, v, u + 0.25f, v + 0.5f);
        pose.popPose();

        RenderSystem.enableCull();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
        return true;
    }

    /** Image carrée à la distance 100, au zénith du repère courant, face à l'observateur. */
    private static void quad(PoseStack pose, ResourceLocation texture, float s, float u0, float v0, float u1, float v1) {
        Matrix4f m = pose.last().pose();
        RenderSystem.setShaderTexture(0, texture);
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(m, -s, 100, -s).setUv(u0, v0);
        buffer.addVertex(m, s, 100, -s).setUv(u1, v0);
        buffer.addVertex(m, s, 100, s).setUv(u1, v1);
        buffer.addVertex(m, -s, 100, s).setUv(u0, v1);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
    }
}
