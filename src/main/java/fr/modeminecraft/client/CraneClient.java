package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.cargo.ForkliftEntity;
import fr.modeminecraft.entity.cargo.PilotCrane;
import fr.modeminecraft.network.CraneControlPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/**
 * Engins de levage : molette monter / descendre (la barre d'objets ne bouge pas), Q / D latéral, Z / S avant et arrière,
 * Espace accrocher / décrocher, et marqueur translucide projeté au sol sous la charge.
 * Chariot élévateur : R / F (ou flèches haut / bas) pour les fourches, Espace ou G pour prendre / poser.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class CraneClient {
    private CraneClient() {}

    /** Crans de molette restant à jouer (un cran = trois impulsions). */
    private static int wheel;
    private static boolean grabWasDown;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        boolean crane = mc.player != null && mc.player.getVehicle() instanceof PilotCrane;
        boolean forklift = mc.player != null && mc.player.getVehicle() instanceof ForkliftEntity;
        if (!crane && !forklift || mc.screen != null) {
            wheel = 0;
            grabWasDown = mc.options.keyJump.isDown();
            return;
        }
        boolean grabDown = mc.options.keyJump.isDown()
                || forklift && GLFW.glfwGetKey(mc.getWindow().getWindow(), GLFW.GLFW_KEY_G) == GLFW.GLFW_PRESS;
        boolean grab = grabDown && !grabWasDown;
        grabWasDown = grabDown;
        while (mc.options.keySwapOffhand.consumeClick()) {
            // F sert à descendre
        }
        long window = mc.getWindow().getWindow();
        boolean up = ModKeyMappings.CRANE_UP.isDown() || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_UP) == GLFW.GLFW_PRESS;
        boolean down = ModKeyMappings.CRANE_DOWN.isDown() || GLFW.glfwGetKey(window, GLFW.GLFW_KEY_DOWN) == GLFW.GLFW_PRESS;
        int y = up ? 1 : down ? -1 : Integer.signum(wheel);
        if (wheel != 0) {
            wheel -= Integer.signum(wheel);
        }
        if (forklift) {
            if (grab || y != 0) {
                PacketDistributor.sendToServer(new CraneControlPayload(0, 0, y, grab));
            }
            return;
        }
        int x = mc.options.keyLeft.isDown() ? -1 : mc.options.keyRight.isDown() ? 1 : 0;
        int z = mc.options.keyUp.isDown() ? 1 : mc.options.keyDown.isDown() ? -1 : 0;
        if (grab || x != 0 || z != 0 || y != 0) {
            PacketDistributor.sendToServer(new CraneControlPayload(x, z, y, grab));
        }
    }

    @SubscribeEvent
    public static void onScroll(InputEvent.MouseScrollingEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null && mc.player != null
                && (mc.player.getVehicle() instanceof PilotCrane || mc.player.getVehicle() instanceof ForkliftEntity)) {
            double delta = event.getScrollDeltaY();
            if (delta != 0) {
                int step = delta > 0 ? 3 : -3;
                wheel = Integer.signum(wheel) == Integer.signum(step) ? Math.max(-15, Math.min(15, wheel + step)) : step;
                event.setCanceled(true);                                // la molette ne change pas d'objet en main
            }
        }
    }

    @SubscribeEvent
    public static void onClick(InputEvent.InteractionKeyMappingTriggered event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && event.isAttack() && mc.player.getVehicle() instanceof PilotCrane) {
            event.setCanceled(true);
            event.setSwingHand(false);
            PacketDistributor.sendToServer(new CraneControlPayload(0, 0, 0, true));
        }
    }

    /** Volume translucide au point d'atterrissage (vert : pose possible, rouge : obstacle) et fil à plomb. */
    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.player == null
                || !(mc.player.getVehicle() instanceof PilotCrane crane)) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        PilotCrane.Landing landing = PilotCrane.landing(crane, partial);
        Vec3 cam = event.getCamera().getPosition();
        Vec3 hook = crane.loadBottom(partial);
        float r = landing.clear() ? 0f : 1f, g = landing.clear() ? 1f : 0.235f, b = landing.clear() ? 0.627f : 0.157f;
        float alpha = landing.clear() ? 0.35f : 0.40f;
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(-cam.x, -cam.y, -cam.z);
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer fill = buffers.getBuffer(RenderType.debugFilledBox());
        AABB box = landing.box().move(0, 0.02, 0);
        LevelRenderer.addChainedFilledBoxVertices(pose, fill, box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ, r, g, b, alpha);
        buffers.endBatch(RenderType.debugFilledBox());
        VertexConsumer line = buffers.getBuffer(RenderType.debugFilledBox());
        LevelRenderer.addChainedFilledBoxVertices(pose, line, hook.x - 0.015, landing.point().y, hook.z - 0.015,
                hook.x + 0.015, Math.max(landing.point().y, hook.y), hook.z + 0.015, r, g, b, 0.8f);
        buffers.endBatch(RenderType.debugFilledBox());
        VertexConsumer edges = buffers.getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(pose, edges, box, r, g, b, 0.9f);
        buffers.endBatch(RenderType.lines());
        pose.popPose();
    }
}
