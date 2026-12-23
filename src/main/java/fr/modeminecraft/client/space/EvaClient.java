package fr.modeminecraft.client.space;

import com.mojang.blaze3d.systems.RenderSystem;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.client.DroneClient;
import fr.modeminecraft.client.ModKeyMappings;
import fr.modeminecraft.network.EvaActionPayload;
import fr.modeminecraft.registry.ModSounds;
import fr.modeminecraft.space.EvaSuitItem;
import fr.modeminecraft.space.SpaceEnvironment;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderArmEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Combinaison EVA côté joueur : touche de visière, respiration dans le régulateur, cadre du casque, teinte dorée et
 * jauges (O₂, batterie, température, radio), manches et gants vus à la première personne.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class EvaClient {
    private static final ResourceLocation FRAME = ModeMinecraft.id("textures/misc/eva_frame.png");
    private static int breath;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        while (ModKeyMappings.EVA_VISOR.consumeClick()) {
            if (player != null && !DroneClient.piloting() && EvaSuitItem.isEva(player, EquipmentSlot.HEAD)) {
                PacketDistributor.sendToServer(new EvaActionPayload(0));
            }
        }
        if (player == null || mc.level == null || mc.isPaused()) {
            return;
        }
        if (!EvaSuitItem.sealed(player) || !mc.options.getCameraType().isFirstPerson()) {
            breath = 0;
            return;
        }
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        boolean effort = player.isSprinting() || EvaSuitItem.oxygen(chest) < 200;
        if (++breath >= (effort ? 48 : 90)) {
            breath = 0;
            mc.level.playLocalSound(player.getX(), player.getEyeY(), player.getZ(), ModSounds.EVA_BREATH.get(), SoundSource.PLAYERS,
                    0.3f, effort ? 1.25f : 1.0f, false);
        }
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        if (player == null || mc.level == null || !mc.options.getCameraType().isFirstPerson()
                || !EvaSuitItem.isEva(player, EquipmentSlot.HEAD)) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        ItemStack helmet = player.getItemBySlot(EquipmentSlot.HEAD);
        float raised = EvaLayer.visorRaised(helmet, mc.level.getGameTime() + delta.getGameTimeDeltaPartialTick(false));
        if (raised < 1) {
            // visière dorée : teinte ambrée anti-éblouissement qui descend depuis le haut
            int cover = (int) (h * (1 - raised));
            g.fill(0, 0, w, cover, 0x30E3A21C);
            g.fillGradient(0, 0, w, Math.min(cover, h / 3), 0x50402000, 0x00402000);
        }
        RenderSystem.enableBlend();
        g.blit(FRAME, 0, 0, w, h, 0, 0, 512, 288, 512, 288);
        RenderSystem.disableBlend();

        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof EvaSuitItem)) {
            return;
        }
        Font font = mc.font;
        boolean sealed = EvaSuitItem.sealed(player);
        int o2 = EvaSuitItem.oxygen(chest) / 10, pwr = EvaSuitItem.power(chest) / 10;
        int x = 16, y = h - 76;
        g.fill(x - 4, y - 4, x + 92, y + 52, 0x70000810);
        gauge(g, font, Component.translatable("hud.modeminecraft.eva.o2", o2), x, y, o2, o2 < 15 ? 0xFFFF4040 : 0xFF66D0FF);
        gauge(g, font, Component.translatable("hud.modeminecraft.eva.pwr", pwr), x, y + 14, pwr, pwr < 15 ? 0xFFFF4040 : 0xFFE8D060);
        g.drawString(font, Component.translatable("hud.modeminecraft.eva.temp",
                SpaceEnvironment.temperature(mc.level, player.blockPosition())), x, y + 28, 0xFFE0E0E0, false);
        g.drawString(font, Component.translatable(pwr > 0 ? "hud.modeminecraft.eva.comms_ok" : "hud.modeminecraft.eva.comms_lost"),
                x, y + 39, pwr > 0 ? 0xFF70E070 : 0xFF909090, false);
        BlockPos beacon = MoonClient.nearestBeacon(player.position());
        if (beacon != null && pwr > 0) {
            // direction relative au regard : ↑ devant, → à droite, ↓ derrière, ← à gauche
            double angle = Math.toDegrees(Math.atan2(-(beacon.getX() + 0.5 - player.getX()), beacon.getZ() + 0.5 - player.getZ()));
            int octant = Math.floorMod((int) Math.round(Mth.wrapDegrees(angle - player.getYRot()) / 45.0), 8);
            String arrow = new String[]{"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"}[octant];
            Component line = Component.translatable("hud.modeminecraft.moon.beacon",
                    (int) Math.sqrt(beacon.distToCenterSqr(player.position())), arrow);
            g.drawString(font, line, (w - font.width(line)) / 2, 22, 0xFFFF6A50, true);
        }
        Component state = Component.translatable(sealed ? "hud.modeminecraft.eva.sealed" : "hud.modeminecraft.eva.unsealed");
        g.drawString(font, state, x + 90 - font.width(state), y + 39, sealed ? 0xFF70E070 : 0xFFFF5050, false);
    }

    private static void gauge(GuiGraphics g, Font font, Component label, int x, int y, int percent, int colour) {
        g.drawString(font, label, x, y, colour, false);
        g.fill(x, y + 10, x + 88, y + 12, 0x60FFFFFF);
        g.fill(x, y + 10, x + 88 * Math.max(0, Math.min(100, percent)) / 100, y + 12, colour);
    }

    /** Manche et gant du scaphandre par-dessus le bras vu à la première personne. */
    @SubscribeEvent
    public static void onRenderArm(RenderArmEvent event) {
        AbstractClientPlayer player = event.getPlayer();
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof EvaSuitItem suit)
                || !(Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player) instanceof PlayerRenderer renderer)) {
            return;
        }
        PlayerModel<AbstractClientPlayer> model = renderer.getModel();
        boolean right = event.getArm() == HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm;
        arm.xRot = 0;
        arm.yRot = 0;
        arm.zRot = right ? 0.05f : -0.05f;
        EvaLayer.limb(event.getPoseStack(), event.getMultiBufferSource(), event.getPackedLight(), chest, arm,
                EvaLayer.part(suit.soviet, right ? "arm_r" : "arm_l"), right ? -1 : 1, 4, 0);
        event.setCanceled(true);
    }

    private EvaClient() {}
}
