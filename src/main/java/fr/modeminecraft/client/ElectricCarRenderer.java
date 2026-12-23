package fr.modeminecraft.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.modeminecraft.entity.ElectricCarEntity;
import fr.modeminecraft.entity.VehicleEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Voiture électrique : câble de recharge entre la borne et la trappe, et jauge de batterie au volant. */
public class ElectricCarRenderer extends VehicleRenderer {
    public ElectricCarRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(VehicleEntity v, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(v, yaw, partial, pose, buffers, light);
        if (!(v instanceof ElectricCarEntity car) || car.charger().isEmpty()) {
            return;
        }
        double r = Math.toRadians(car.getYRot());
        // du flanc de la borne à la trappe de charge, à l'arrière gauche
        Vec3 back = new Vec3(Math.sin(r), 0, -Math.cos(r)), left = new Vec3(Math.cos(r), 0, Math.sin(r));
        Vec3 port = back.scale(1.7).add(left.scale(0.98)).add(0, 0.85, 0);
        Vec3 socket = Vec3.atBottomCenterOf(car.charger().get()).subtract(car.getPosition(partial)).add(left.scale(0.35)).add(0, 0.7, 0);
        cord(pose, buffers, light, new ItemStack(car.type().item()), part("ev_sedan", "cable"), socket, port, 0.3);
    }

    /** Batterie : verte au-dessus de 40 %, orange jusqu'à 15 %, rouge clignotante en dessous. */
    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof ElectricCarEntity car)) {
            return;
        }
        float b = car.battery();
        int color = b > 40 ? 0xFF35D05A : b >= 15 ? 0xFFFFA020 : 0xFFE02A20;
        if (b < 15 && (mc.player.tickCount / 6) % 2 == 0) {
            color = 0xFF601410;
        }
        int x = 8, y = g.guiHeight() - 40;
        g.fill(x - 2, y - 11, x + 108, y + 10, 0x90000000);
        g.drawString(mc.font, "⚡ " + (int) Math.ceil(b) + " %  " + Math.round(Math.abs(car.speed()) * 72) + " km/h", x, y - 9, 0xFFFFFF, false);
        g.fill(x, y + 2, x + 100, y + 7, 0xFF303030);
        g.fill(x, y + 2, x + Math.round(b), y + 7, color);
        if (car.charger().isPresent()) {
            g.drawString(mc.font, Component.translatable("hud.modeminecraft.ev.charging"), x, y - 22, 0x66CCFF);
        } else if (b < 15) {
            g.drawString(mc.font, Component.translatable("hud.modeminecraft.ev.eco"), x, y - 22, 0xFF6050);
        }
    }
}
