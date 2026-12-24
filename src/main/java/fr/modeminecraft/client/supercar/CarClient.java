package fr.modeminecraft.client.supercar;

import com.mojang.blaze3d.platform.InputConstants;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.supercar.CarActionPayload;
import fr.modeminecraft.supercar.CarModel;
import fr.modeminecraft.supercar.SupercarEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** Commandes au volant et tableau de bord des supercars. */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class CarClient {
    /** Touches actives seulement au volant (elles peuvent donc partager une lettre avec d'autres commandes). */
    private static final IKeyConflictContext DRIVING = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return Minecraft.getInstance().screen == null && driven() != null;
        }

        @Override
        public boolean conflicts(IKeyConflictContext other) {
            return this == other;
        }
    };
    private static final String CATEGORY = "key.categories." + ModeMinecraft.MODID;

    private static final KeyMapping[] KEYS = {
            key("car_engine", GLFW.GLFW_KEY_I), key("car_lights", GLFW.GLFW_KEY_L),
            // positions physiques : les touches « , » « ; » et « : » d'un clavier AZERTY
            key("car_left", GLFW.GLFW_KEY_M), key("car_right", GLFW.GLFW_KEY_COMMA), key("car_hazard", GLFW.GLFW_KEY_PERIOD),
            key("car_mode", GLFW.GLFW_KEY_G), key("car_horn", GLFW.GLFW_KEY_K), key("car_roof", GLFW.GLFW_KEY_H),
            key("car_esp", GLFW.GLFW_KEY_B)};

    private static KeyMapping key(String name, int code) {
        return new KeyMapping("key.modeminecraft." + name, DRIVING, InputConstants.Type.KEYSYM, code, CATEGORY);
    }

    public static void register(RegisterKeyMappingsEvent event) {
        for (KeyMapping k : KEYS) {
            event.register(k);
        }
    }

    private static boolean boostHeld;
    private static float temperature = 20, flow;
    private static float lastSpeed;

    /** La supercar conduite par le joueur local, ou null. */
    static SupercarEntity driven() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof SupercarEntity car && car.getControllingPassenger() == mc.player ? car : null;
    }

    public static boolean handbrake() {
        return Minecraft.getInstance().options.keyJump.isDown();
    }

    /** Au volant, L allume les phares : la touche vanilla des progrès (même lettre) est absorbée avant d'être traitée. */
    @SubscribeEvent
    public static void beforeTick(ClientTickEvent.Pre event) {
        Minecraft mc = Minecraft.getInstance();
        if (driven() != null && mc.options.keyAdvancements.getKey().equals(KEYS[CarActionPayload.LIGHTS].getKey())) {
            while (mc.options.keyAdvancements.consumeClick()) {
                // rien : les phares ont leur propre clic
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        SupercarEntity car = driven();
        if (car == null) {
            temperature = Math.max(20, temperature - 0.05f);
            flow = 0;
            return;
        }
        for (int i = 0; i < KEYS.length; i++) {
            while (KEYS[i].consumeClick()) {
                PacketDistributor.sendToServer(new CarActionPayload(i));
            }
        }
        boolean boost = mc.options.keySprint.isDown();
        if (boost && !boostHeld && car.model() == CarModel.STEALTH_HYPER) {
            PacketDistributor.sendToServer(new CarActionPayload(CarActionPayload.BOOST));
        }
        boostHeld = boost;
        boolean on = car.flag(SupercarEntity.ENGINE);
        temperature += ((on ? 88 + car.rpm / car.model().redline() * 16 : 20) - temperature) * 0.004f;
        // puissance instantanée estimée (kW) : accélération et traînée, récupération quand on lève le pied
        float v = Math.abs(car.speed);
        float a = v - lastSpeed;
        lastSpeed = v;
        float want = !on ? 0 : mc.player.zza > 0.1f ? 30 + v * 90 + Math.max(0, a) * 9000 : v > 0.15f ? -v * (car.model() == CarModel.LMDH_PROTO ? 140 : 70) : 2;
        flow += (want - flow) * 0.2f;
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !(mc.player.getVehicle() instanceof SupercarEntity car)) {
            return;
        }
        CarModel m = car.model();
        int w = g.guiWidth(), h = g.guiHeight();
        int x = w - 132, y = h - 92;
        g.fill(x, y, w - 4, h - 4, 0xB0101418);
        g.fill(x, y, w - 4, y + 1, 0xFF3AD0FF);
        int kmh = Math.round(Math.abs(car.syncedSpeed()) * 72);
        g.pose().pushPose();
        g.pose().translate(x + 6, y + 6, 0);
        g.pose().scale(2.4f, 2.4f, 1);
        g.drawString(mc.font, Integer.toString(kmh), 0, 0, 0xFFFFFFFF);
        g.pose().popPose();
        g.drawString(mc.font, "km/h", x + 6, y + 26, 0xFF8090A0);
        String mode = Component.translatable("hud.modeminecraft.car.mode." + car.mode()).getString();
        g.drawString(mc.font, mode, w - 8 - mc.font.width(mode), y + 5, car.mode() == 2 ? 0xFFFF4040 : car.mode() == 1 ? 0xFFFFB020 : 0xFF50E070);
        boolean on = car.flag(SupercarEntity.ENGINE);
        String gear = !on ? "P" : car.flag(SupercarEntity.REVERSE) ? "R" : m.electric ? "D" : Integer.toString(car.gear);
        g.pose().pushPose();
        g.pose().translate(w - 30, y + 16, 0);
        g.pose().scale(2.4f, 2.4f, 1);
        g.drawString(mc.font, gear, 0, 0, 0xFF3AD0FF);
        g.pose().popPose();
        int bx = x + 6, bw = 116;
        if (m.electric) {
            float level = car.level01();
            bar(g, bx, y + 40, bw, level, level < 0.2f ? 0xFFE04040 : level < 0.5f ? 0xFFF0B030 : 0xFF40D870);
            int range = Math.round(car.energy() / 100 * m.battery * 5.2f);
            g.drawString(mc.font, Math.round(car.energy()) + " %  " + range + " km", bx, y + 47, 0xFFD0E0F0);
            // flux d'énergie : orange en traction, vert en récupération
            int mid = bx + bw / 2;
            g.fill(bx, y + 59, bx + bw, y + 62, 0xFF202830);
            int len = (int) Mth.clamp(flow / 600 * bw / 2, -bw / 2, bw / 2);
            g.fill(len < 0 ? mid + len : mid, y + 59, len < 0 ? mid : mid + len, y + 62, len < 0 ? 0xFF40E080 : 0xFFFF9030);
            g.fill(mid, y + 57, mid + 1, y + 64, 0xFFFFFFFF);
            g.drawString(mc.font, Math.round(flow) + " kW", bx, y + 66, flow < 0 ? 0xFF40E080 : 0xFFFF9030);
        } else {
            float rpm = car.rpm / 9000f;
            for (int i = 0; i < 29; i++) {                                     // compte-tours à diodes jusqu'à 9 000
                int color = i / 29f > m.redline() / 9000f - 0.08f ? 0xFFFF3030 : i > 19 ? 0xFFFFB020 : 0xFF40D870;
                g.fill(bx + i * 4, y + 38, bx + i * 4 + 3, y + 45, i / 29f < rpm ? color : 0xFF202830);
            }
            g.drawString(mc.font, Math.round(car.rpm / 50) * 50 + " tr/min", bx, y + 47, 0xFFD0E0F0);
            bar(g, bx, y + 59, bw, car.level01(), car.level01() < 0.15f ? 0xFFE04040 : 0xFFF0C040);
            g.drawString(mc.font, Math.round(car.energy()) + " L   " + Math.round(temperature) + " °C", bx, y + 66, 0xFFD0E0F0);
        }
        String state = "";
        if (car.flag(SupercarEntity.IND_L) && (car.tickCount / 8) % 2 == 0) {
            state += "◀ ";
        }
        state += new String[]{"", "☼", "≡D", "≡D+"}[car.lights()];
        if (car.flag(SupercarEntity.IND_R) && (car.tickCount / 8) % 2 == 0) {
            state += " ▶";
        }
        g.drawString(mc.font, state, bx, y + 77, 0xFF80FF80);
        String warn = car.flag(SupercarEntity.BOOST) ? "OVERBOOST" : car.flag(SupercarEntity.ESP_OFF) ? "ESP OFF" : car.charging() ? "⚡ CHARGE" : "";
        g.drawString(mc.font, warn, w - 8 - mc.font.width(warn), y + 77, 0xFFFF9030);
        // écran central : cap du GPS, ou radar de recul en marche arrière
        String screen;
        if (car.flag(SupercarEntity.REVERSE) || car.speed < -0.01f) {
            float behind = behind(car);
            screen = behind > 5.9f ? "RECUL  > 6 m" : "RECUL  " + String.format(java.util.Locale.FRANCE, "%.1f m", behind);
        } else {
            String[] dirs = {"S", "SO", "O", "NO", "N", "NE", "E", "SE"};
            screen = "GPS " + dirs[Math.floorMod(Math.round(car.getYRot() / 45f), 8)] + "  " + car.getBlockX() + " / " + car.getBlockZ();
        }
        g.fill(x, y - 13, w - 4, y - 1, 0xA0081828);
        g.drawString(mc.font, screen, x + 6, y - 11, car.flag(SupercarEntity.REVERSE) ? 0xFFFFD040 : 0xFF80C8FF);
    }

    private static void bar(GuiGraphics g, int x, int y, int w, float v, int color) {
        g.fill(x, y, x + w, y + 5, 0xFF202830);
        g.fill(x, y, x + (int) (w * Mth.clamp(v, 0, 1)), y + 5, color);
    }

    /** Distance libre derrière la voiture (jusqu'à 6 m). */
    private static float behind(SupercarEntity car) {
        for (float d = 0; d < 6; d += 0.25f) {
            for (double side : new double[]{-0.8, 0, 0.8}) {
                Vec3 p = car.local(side, 0.5, -car.model().length / 2 - d);
                var pos = net.minecraft.core.BlockPos.containing(p);
                if (!car.level().getBlockState(pos).getCollisionShape(car.level(), pos).isEmpty()) {
                    return d;
                }
            }
        }
        return 6;
    }
}
