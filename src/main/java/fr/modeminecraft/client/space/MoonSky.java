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
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * La Lune pâle en plein jour : comme dans la réalité, elle est éloignée du Soleil selon sa phase (au premier quartier
 * on la voit l'après-midi, au dernier quartier le matin), presque transparente dans le ciel bleu.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class MoonSky {
    private static final ResourceLocation PHASES = ResourceLocation.withDefaultNamespace("textures/environment/moon_phases.png");

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SKY) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null || level.dimension() != Level.OVERWORLD) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float day = Mth.clamp((level.getSkyDarken(partial) - 0.35f) / 0.5f, 0, 1);
        int phase = level.getMoonPhase();
        float clear = 1 - level.getRainLevel(partial);
        if (day <= 0 || phase == 4 || phase == 0 || clear <= 0) {
            return;                                                     // nouvelle lune invisible, pleine lune couchée
        }
        // phases 1-3 (décroissante) : la Lune suit le Soleil à l'ouest le matin ; 5-7 (croissante) : à l'est l'après-midi
        float elongation = (phase - 4) * 45.0f;
        elongation = elongation < 0 ? -(180 + elongation) : 180 - elongation;
        PoseStack pose = new PoseStack();
        pose.mulPose(event.getModelViewMatrix());
        pose.mulPose(Axis.YP.rotationDegrees(-90));
        pose.mulPose(Axis.XP.rotationDegrees(level.getTimeOfDay(partial) * 360 - elongation));
        Matrix4f m = pose.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.blendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        RenderSystem.depthMask(false);
        RenderSystem.disableDepthTest();
        RenderSystem.setShader(GameRenderer::getPositionTexShader);
        RenderSystem.setShaderColor(1, 1, 1, 0.34f * day * clear);
        RenderSystem.setShaderTexture(0, PHASES);
        float u0 = phase % 4 / 4f, v0 = phase / 4 / 2f, u1 = u0 + 0.25f, v1 = v0 + 0.5f;
        float s = 20;
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
        buffer.addVertex(m, -s, 100, -s).setUv(u1, v1);
        buffer.addVertex(m, s, 100, -s).setUv(u0, v1);
        buffer.addVertex(m, s, 100, s).setUv(u0, v0);
        buffer.addVertex(m, -s, 100, s).setUv(u1, v0);
        BufferUploader.drawWithShader(buffer.buildOrThrow());
        RenderSystem.setShaderColor(1, 1, 1, 1);
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(true);
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableBlend();
    }

    private MoonSky() {}
}
