package fr.modeminecraft.client;

import com.mojang.blaze3d.platform.InputConstants;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.FireVehicleEntity;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.fire.FireControlPayload;
import fr.modeminecraft.fire.FireHoseItem;
import fr.modeminecraft.registry.ModItems;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Côté client des sapeurs-pompiers : H sirène, L gyrophares, J mât, K stabilisateurs, R canon à eau, V jet ;
 * pupitre de l'échelle (avancer / reculer : lever / baisser, gauche / droite : tourner, saut / sprint : déployer /
 * rentrer), grimpe à l'échelle et jauges d'eau et de mousse.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class FireClient {
    private FireClient() {}

    private static boolean is(KeyMapping key, InputEvent.Key e) {
        return key.matches(e.getKey(), e.getScanCode());
    }

    private static void send(int action) {
        PacketDistributor.sendToServer(new FireControlPayload(action));
    }

    private static ItemStack hose(LocalPlayer p) {
        for (InteractionHand hand : InteractionHand.values()) {
            if (p.getItemInHand(hand).is(ModItems.FIRE_HOSE.get())) {
                return p.getItemInHand(hand);
            }
        }
        return ItemStack.EMPTY;
    }

    @SubscribeEvent
    public static void onKey(InputEvent.Key event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getAction() != InputConstants.PRESS || mc.player == null || mc.screen != null) {
            return;
        }
        boolean aboard = mc.player.getVehicle() instanceof FireVehicleEntity;
        if (is(ModKeyMappings.FIRE_JET, event) && (aboard || !hose(mc.player).isEmpty())) {
            send(FireControlPayload.JET);
        }
        if (!aboard) {
            return;
        }
        if (is(ModKeyMappings.SIREN, event)) {
            send(FireControlPayload.SIREN);
        } else if (is(ModKeyMappings.FIRE_BEACONS, event)) {
            send(FireControlPayload.BEACONS);
        } else if (is(ModKeyMappings.FIRE_MAST, event)) {
            send(FireControlPayload.MAST);
        } else if (is(ModKeyMappings.FIRE_STABILIZERS, event)) {
            send(FireControlPayload.STABILIZERS);
        } else if (is(ModKeyMappings.FIRE_MONITOR, event)) {
            send(FireControlPayload.MONITOR);
        }
    }

    /** Dans un engin, L allume les gyrophares : l'écran des progrès de Minecraft ne doit pas s'ouvrir. */
    @SubscribeEvent
    public static void onTickPre(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.getVehicle() instanceof FireVehicleEntity && ModKeyMappings.FIRE_BEACONS.same(mc.options.keyAdvancements)) {
            while (mc.options.keyAdvancements.consumeClick()) {
                // consommé
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null || mc.isPaused()) {
            return;
        }
        if (p.getVehicle() instanceof FireVehicleEntity v) {
            if (v.type() == VehicleEntity.Type.EPA && v.stabilized()) {
                var o = mc.options;
                int turn = (o.keyRight.isDown() ? 1 : 0) - (o.keyLeft.isDown() ? 1 : 0);
                int lift = (o.keyUp.isDown() ? 1 : 0) - (o.keyDown.isDown() ? 1 : 0);
                int extend = (o.keyJump.isDown() ? 1 : 0) - (o.keySprint.isDown() ? 1 : 0);
                if (turn != 0 || lift != 0 || extend != 0) {
                    PacketDistributor.sendToServer(new FireControlPayload(FireControlPayload.LADDER, turn, lift, extend));
                }
            }
        } else if (!p.isPassenger() && !p.isSpectator() && !p.getAbilities().flying) {
            climb(mc, p);
        }
    }

    /** L'échelle aérienne se grimpe comme une échelle : avancer ou sauter pour monter, s'accroupir pour s'arrêter. */
    private static void climb(Minecraft mc, LocalPlayer p) {
        for (FireVehicleEntity v : mc.level.getEntitiesOfClass(FireVehicleEntity.class, p.getBoundingBox().inflate(34))) {
            if (v.type() != VehicleEntity.Type.EPA || !v.stabilized() || v.ladderElevation() < 5) {
                continue;
            }
            Vec3 a = v.pivot(), dir = v.ladderDirection();
            Vec3 feet = p.position().add(0, 0.4, 0);
            double t = Math.max(0, Math.min(v.ladderLength(), feet.subtract(a).dot(dir)));
            if (a.add(dir.scale(t)).distanceTo(feet) > 1.3) {
                continue;
            }
            Vec3 m = p.getDeltaMovement();
            boolean up = mc.options.keyUp.isDown() || mc.options.keyJump.isDown();
            double vy = up ? 0.2 : mc.options.keyShift.isDown() ? 0 : Math.max(m.y, -0.12);
            p.setDeltaMovement(m.x * 0.8, vy, m.z * 0.8);
            p.fallDistance = 0;
            return;
        }
    }

    // ------------------------------------------------------------------ jauges
    private static void gauge(GuiGraphics g, int x, int y, String label, int value, int max, int color) {
        var font = Minecraft.getInstance().font;
        g.fill(x - 2, y - 11, x + 102, y + 8, 0x90000000);
        g.drawString(font, label + " " + value + " L", x, y - 9, 0xFFFFFF, false);
        g.fill(x, y + 1, x + 100, y + 5, 0xFF303030);
        g.fill(x, y + 1, x + Math.round(100f * value / max), y + 5, color);
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.options.hideGui) {
            return;
        }
        ItemStack hose = hose(p);
        FireVehicleEntity v = p.getVehicle() instanceof FireVehicleEntity f ? f : hose.isEmpty() ? null : FireHoseItem.truck(mc.level, p);
        if (v == null || v.type() == VehicleEntity.Type.VSAV) {
            return;
        }
        int x = 8, y = g.guiHeight() - 40;
        if (v.type() == VehicleEntity.Type.FPT) {
            gauge(g, x, y, "Eau", v.water(), FireVehicleEntity.MAX_WATER, 0xFF2F8CFF);
            gauge(g, x, y - 22, "Mousse", v.foam(), FireVehicleEntity.MAX_FOAM, 0xFFF0F0E0);
            y -= 44;
        }
        if (v.supply().isPresent() || v.supplyTruck() != null) {
            g.drawString(mc.font, Component.translatable("hud.modeminecraft.fire.supplied"), x, y - 9, 0x66FF66);
            y -= 12;
        }
        if (v.type() == VehicleEntity.Type.EPA) {
            g.drawString(mc.font, Component.translatable(v.stabilized() ? "hud.modeminecraft.fire.ladder" : "hud.modeminecraft.fire.no_stab",
                    Math.round(v.ladderElevation()), Math.round(v.ladderLength())), x, y - 9, v.stabilized() ? 0x66FF66 : 0xFFAA00);
            y -= 12;
        }
        if (!hose.isEmpty()) {
            g.drawString(mc.font, Component.translatable("message.modeminecraft.fire.jet."
                    + FireHoseItem.mode(hose).name().toLowerCase(java.util.Locale.ROOT)), x, y - 9, 0x80E0FF);
        }
    }
}
