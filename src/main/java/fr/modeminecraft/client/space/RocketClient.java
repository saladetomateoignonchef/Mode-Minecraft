package fr.modeminecraft.client.space;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModParticles;
import fr.modeminecraft.space.rocket.LunarRocketEntity;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import org.joml.Matrix4f;

import java.util.Set;
import java.util.WeakHashMap;

/** Effets de la fusée (fumées, vapeurs, secousses), instruments du cockpit et cinématique du voyage. */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class RocketClient {
    private static final Set<LunarRocketEntity> ROCKETS = java.util.Collections.newSetFromMap(new WeakHashMap<>());
    private static final ResourceLocation MOON_GLOBE = ModeMinecraft.id("textures/environment/moon_globe.png");
    private static final ResourceLocation MOON_MINERAL = ModeMinecraft.id("textures/environment/moon_mineral.png");
    private static final ResourceLocation EARTH = ModeMinecraft.id("textures/environment/earth_phases.png");
    private static boolean jumpWasDown;

    public static void effects(LunarRocketEntity rocket) {
        ROCKETS.add(rocket);
        Level level = rocket.level();
        RandomSource r = level.random;
        double x = rocket.getX(), y = rocket.getY(), z = rocket.getZ();
        boolean moon = rocket.onMoon();
        float thrust = LunarRocketRenderer.thrust(rocket);
        // vapeurs cryogéniques qui coulent le long de la coque
        if (!moon && rocket.build() >= 3 && rocket.state() <= LunarRocketEntity.COUNTDOWN) {
            int n = rocket.build() >= 5 ? 3 : 1;
            for (int i = 0; i < n; i++) {
                float a = r.nextFloat() * Mth.TWO_PI;
                double h = r.nextBoolean() ? 23.5 : r.nextBoolean() ? 30.5 : 4 + r.nextDouble() * 18;
                smoke(level, ParticleTypes.CLOUD, x + Mth.cos(a) * 2.4, y + h, z + Mth.sin(a) * 2.4,
                        Mth.cos(a) * 0.015, -0.07, Mth.sin(a) * 0.015);
            }
        }
        // déluge : murs de vapeur blanche trois secondes avant l'allumage
        if (!moon && rocket.state() == LunarRocketEntity.COUNTDOWN && rocket.timer() <= 120) {
            for (int i = 0; i < 24; i++) {
                double dx = -12 + r.nextDouble() * 26, side = r.nextBoolean() ? -13 : 13;
                smoke(level, ParticleTypes.CLOUD, x + dx, y - 0.5 + r.nextDouble(), z + side, (r.nextDouble() - 0.5) * 0.1,
                        0.12 + r.nextDouble() * 0.2, -Math.signum(side) * 0.05);
            }
        }
        if (thrust <= 0) {
            return;
        }
        if (moon) {
            double alt = y - rocket.ground();
            if (rocket.state() != LunarRocketEntity.DESCENT && y > level.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                    Mth.floor(x), Mth.floor(z)) + 30) {
                return;
            }
            if (alt < 35) {
                for (int i = 0; i < 40; i++) {
                    float a = r.nextFloat() * Mth.TWO_PI;
                    double speed = 0.25 + r.nextDouble() * 0.55;
                    smoke(level, ModParticles.LUNAR_DUST.get(), x + Mth.cos(a) * 3, Math.min(y, rocket.ground() + 0.2) + 0.1,
                            z + Mth.sin(a) * 3, Mth.cos(a) * speed, 0.05 + r.nextDouble() * 0.12, Mth.sin(a) * speed);
                }
            }
            return;
        }
        // fumée d'échappement : chassée par les deux bouts du carneau au sol, traînée en vol
        if (rocket.state() == LunarRocketEntity.COUNTDOWN || nearGround(rocket)) {
            double floor = floor(rocket);                                        // fond du carneau, ou sol nu
            for (int i = 0; i < 48 * thrust; i++) {
                double side = r.nextBoolean() ? 1 : -1;
                smoke(level, i % 3 == 0 ? ParticleTypes.CLOUD : ParticleTypes.CAMPFIRE_COSY_SMOKE, x + side * (6 + r.nextDouble() * 9),
                        floor + r.nextDouble() * 3, z + (r.nextDouble() - 0.5) * 5, side * (0.3 + r.nextDouble() * 1.1),
                        0.02 + r.nextDouble() * 0.1, (r.nextDouble() - 0.5) * 0.12);
                smoke(level, ParticleTypes.FLAME, x + side * (5 + r.nextDouble() * 8), floor + r.nextDouble(),
                        z + (r.nextDouble() - 0.5) * 4, side * 0.6, 0.02, (r.nextDouble() - 0.5) * 0.1);
            }
        }
        if (rocket.state() == LunarRocketEntity.ASCENT) {
            for (int i = 0; i < 10; i++) {
                smoke(level, i % 2 == 0 ? ParticleTypes.CAMPFIRE_SIGNAL_SMOKE : ParticleTypes.LARGE_SMOKE,
                        x + (r.nextDouble() - 0.5) * 5, y - 9 - r.nextDouble() * 8, z + (r.nextDouble() - 0.5) * 5,
                        (r.nextDouble() - 0.5) * 0.15, -0.25, (r.nextDouble() - 0.5) * 0.15);
            }
        }
    }

    private static boolean nearGround(LunarRocketEntity rocket) {
        int ground = rocket.level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING,
                Mth.floor(rocket.getX()) + 8, Mth.floor(rocket.getZ()) + 8);
        return rocket.getY() - ground < 45;
    }

    /** Première surface solide sous la fusée (le fond du carneau sur un pas de tir). */
    private static double floor(LunarRocketEntity rocket) {
        BlockPos.MutableBlockPos p = new BlockPos.MutableBlockPos();
        int top = Mth.floor(rocket.getY()) - 1;
        for (int k = 0; k < 50; k++) {
            p.set(Mth.floor(rocket.getX()), top - k, Mth.floor(rocket.getZ()));
            if (!rocket.level().getBlockState(p).isAir()) {
                return p.getY() + 1.2;
            }
        }
        return rocket.getY() - 6;
    }

    private static void smoke(Level level, ParticleOptions type, double x, double y, double z, double vx, double vy, double vz) {
        level.addParticle(type, true, x, y, z, vx, vy, vz);
    }

    private static LunarRocketEntity riding() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.player.getVehicle() instanceof LunarRocketEntity r ? r : null;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LunarRocketEntity rocket = riding();
        boolean down = mc.options.keyJump.isDown();
        if (rocket != null && down && !jumpWasDown && mc.screen == null && rocket.state() == LunarRocketEntity.IDLE) {
            mc.setScreen(new CockpitScreen(rocket));
        }
        jumpWasDown = down;
        if (rocket == null) {
            CockpitScreen.reset();
        }
    }

    @SubscribeEvent
    public static void onCamera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.isPaused()) {
            return;
        }
        float shake = 0;
        for (LunarRocketEntity rocket : ROCKETS) {
            if (rocket.isRemoved() || rocket.level() != mc.level) {
                continue;
            }
            float thrust = LunarRocketRenderer.thrust(rocket);
            double d = Math.sqrt(rocket.distanceToSqr(mc.player));
            if (thrust > 0 && d < 160) {
                float k = thrust * (float) (1 - d / 160);
                shake = Math.max(shake, mc.player.getVehicle() == rocket ? k * (rocket.onMoon() ? 0.5f : 1f) : k * 1.4f);
            }
        }
        if (shake > 0) {
            float t = mc.player.tickCount + (float) event.getPartialTick();
            event.setPitch(event.getPitch() + Mth.sin(t * 11.3f) * Mth.sin(t * 3.7f) * 0.9f * shake);
            event.setYaw(event.getYaw() + Mth.sin(t * 9.1f + 2) * Mth.sin(t * 4.3f) * 0.6f * shake);
            event.setRoll(event.getRoll() + Mth.sin(t * 13.7f + 1) * 0.5f * shake);
        }
    }

    // ------------------------------------------------------------------ instruments et cinématique

    /** Habitacle vu de l'intérieur : montants rivetés autour de la verrière et planche de bord. */
    public static void renderFrame(GuiGraphics g, DeltaTracker delta) {
        LunarRocketEntity rocket = riding();
        Minecraft mc = Minecraft.getInstance();
        if (rocket == null || !mc.options.getCameraType().isFirstPerson()) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        int dark = 0xFF222830, edge = 0xFF5A6672, rivet = 0xFF9AA6B2;
        for (int y = 0; y < h; y += 2) {                                       // montants latéraux évasés vers le bas
            int side = w / 14 + y * w / 14 / h;
            g.fill(0, y, side, y + 2, dark);
            g.fill(side - 2, y, side, y + 2, edge);
            g.fill(w - side, y, w, y + 2, dark);
            g.fill(w - side, y, w - side + 2, y + 2, edge);
            if (y % 24 == 8) {
                g.fill(side - 8, y, side - 6, y + 2, rivet);
                g.fill(w - side + 6, y, w - side + 8, y + 2, rivet);
            }
        }
        g.fill(0, 0, w, h / 12, dark);
        g.fill(w / 14, h / 12, w - w / 14, h / 12 + 2, edge);
        g.fill(0, h - 46, w, h, dark);                                          // planche de bord
        g.fill(0, h - 48, w, h - 46, edge);
        for (int i = 0; i < 6; i++) {
            int x = w / 2 - 150 + i * 18 + (i > 2 ? 210 : 0);
            boolean on = (rocket.tickCount / 8 + i) % 3 != 0;
            g.fill(x, h - 34, x + 8, h - 26, on ? (i % 2 == 0 ? 0xFF38E060 : 0xFFE8BA28) : 0xFF3A424C);
        }
    }

    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        LunarRocketEntity rocket = riding();
        Minecraft mc = Minecraft.getInstance();
        if (rocket == null) {
            return;
        }
        int w = g.guiWidth(), h = g.guiHeight();
        if (rocket.state() == LunarRocketEntity.TRANSIT) {
            transit(g, rocket, delta.getGameTimeDeltaPartialTick(false), w, h);
            return;
        }
        if (mc.options.hideGui || mc.screen instanceof CockpitScreen) {
            return;
        }
        Font font = mc.font;
        int x = 8, y = h / 2 - 46;
        g.fill(x - 4, y - 6, x + 118, y + 96, 0xB0101418);
        g.renderOutline(x - 4, y - 6, 122, 102, 0xFF4A5662);
        int altitude = rocket.state() <= LunarRocketEntity.COUNTDOWN ? 0 : Math.max(0, (int) Math.round(rocket.getY() - rocket.ground()));
        int speed = (int) Math.round((rocket.getY() - rocket.yo) * 20);
        g.drawString(font, Component.translatable("hud.modeminecraft.rocket.altitude", altitude), x, y, 0xFF9CF0B0);
        g.drawString(font, Component.translatable("hud.modeminecraft.rocket.speed", speed), x, y + 11, 0xFF9CF0B0);
        g.drawString(font, Component.translatable("hud.modeminecraft.rocket.fuel", rocket.fuel()), x, y + 22,
                rocket.fuel() < 30 ? 0xFFFF5A4A : 0xFF9CF0B0);
        g.fill(x, y + 33, x + 108, y + 37, 0xFF2A323A);
        g.fill(x, y + 33, x + rocket.fuel() * 108 / 100, y + 37, rocket.fuel() < 30 ? 0xFFE04030 : 0xFFE8BA28);
        String[] lights = {"O2", "PRESSURE", "FUEL", "ENGINES READY"};
        for (int i = 0; i < 4; i++) {
            boolean on = CockpitScreen.switched(i) || rocket.state() != LunarRocketEntity.IDLE;
            g.fill(x, y + 43 + i * 11, x + 7, y + 50 + i * 11, on ? 0xFF38E060 : 0xFF54301C);
            g.drawString(font, lights[i], x + 12, y + 43 + i * 11, on ? 0xFFE8F0F8 : 0xFF808890);
        }
        float throttle = LunarRocketRenderer.thrust(rocket);
        g.fill(x + 104, y + 43, x + 110, y + 87, 0xFF2A323A);
        g.fill(x + 104, y + 87 - (int) (44 * throttle), x + 110, y + 87, 0xFFFF8A30);
        if (rocket.state() == LunarRocketEntity.COUNTDOWN) {
            String t = "T-" + (rocket.timer() + 19) / 20;
            g.pose().pushPose();
            g.pose().translate(w / 2f, h / 4f, 0);
            g.pose().scale(4, 4, 1);
            g.drawCenteredString(font, t, 0, 0, 0xFFFFD040);
            g.pose().popPose();
        } else if (rocket.state() == LunarRocketEntity.IDLE) {
            g.drawCenteredString(font, Component.translatable("hud.modeminecraft.rocket.panel", mc.options.keyJump.getTranslatedKeyMessage()),
                    w / 2, h - 64, 0xFFE8F0F8);
        } else if (rocket.state() == LunarRocketEntity.DESCENT && rocket.onMoon()) {
            g.drawCenteredString(font, Component.translatable("hud.modeminecraft.rocket.steer"), w / 2, h - 64, 0xFFE8F0F8);
        }
    }

    /** Écran du voyage : la Lune grandit, passe en analyse spectrale puis en relief gris ; au retour, la Terre. */
    private static void transit(GuiGraphics g, LunarRocketEntity rocket, float partialTick, int w, int h) {
        float p = Mth.clamp(1 - (rocket.timer() - partialTick) / LunarRocketEntity.TRANSIT_TICKS, 0, 1);
        g.fill(0, 0, w, h, 0xFF000000);
        RandomSource r = RandomSource.create(71);
        for (int i = 0; i < 500; i++) {
            int sx = r.nextInt(w), sy = r.nextInt(h), c = 90 + r.nextInt(165);
            g.fill(sx, sy, sx + 1, sy + 1, 0xFF000000 | c << 16 | c << 8 | c);
        }
        Component caption;
        g.flush();
        if (rocket.toMoon()) {
            float zoom = p < 0.75f ? p / 0.75f : 1;
            float radius = h * (0.10f + 0.30f * zoom * zoom) + (p > 0.75f ? h * 3.2f * (float) Math.pow((p - 0.75f) / 0.25f, 2) : 0);
            float spin = 2.75f + (p - 0.5f) * 1.6f;            // les mers (minéraux) face à nous à mi-course
            float mineral = Mth.clamp((p - 0.3f) / 0.12f, 0, 1) * Mth.clamp((0.75f - p) / 0.12f, 0, 1);
            globe(g, MOON_GLOBE, w / 2f, h / 2f, radius, spin, 1f);
            if (mineral > 0) {
                globe(g, MOON_MINERAL, w / 2f, h / 2f, radius, spin, mineral);
            }
            caption = Component.translatable(p < 0.3f ? "screen.modeminecraft.rocket.transit_moon"
                    : p < 0.75f ? "screen.modeminecraft.rocket.transit_mineral" : "screen.modeminecraft.rocket.transit_orbit");
        } else {
            int size = (int) (h * (0.2f + 0.9f * p * p));
            RenderSystem.enableBlend();
            g.blit(EARTH, w / 2 - size / 2, h / 2 - size / 2, size, size, 384, 0, 384, 384, 1536, 768);
            RenderSystem.disableBlend();
            caption = Component.translatable("screen.modeminecraft.rocket.transit_earth");
        }
        g.drawCenteredString(Minecraft.getInstance().font, caption, w / 2, h - 30, 0xFFE8F0F8);
        g.fill(w / 4, h - 16, w * 3 / 4, h - 14, 0xFF303840);
        g.fill(w / 4, h - 16, w / 4 + (int) (w / 2 * p), h - 14, 0xFFE8BA28);
        float fade = Math.max(1 - p / 0.06f, (p - 0.94f) / 0.06f);
        if (fade > 0) {
            g.fill(0, 0, w, h, (int) (Math.min(1, fade) * 255) << 24);
        }
    }

    /** Globe en projection orthographique, éclairé de trois quarts. */
    private static void globe(GuiGraphics g, ResourceLocation texture, float cx, float cy, float radius, float spin, float alpha) {
        RenderSystem.setShaderTexture(0, texture);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.disableDepthTest();
        Matrix4f m = g.pose().last().pose();
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int lat = 48, lon = 96, a = (int) (alpha * 255);
        int quads = 0;
        for (int j = 0; j < lat; j++) {
            for (int i = 0; i < lon; i++) {
                float[][] corners = new float[4][];
                boolean visible = false;
                int[][] offsets = {{0, 0}, {1, 0}, {1, 1}, {0, 1}};
                for (int k = 0; k < 4; k++) {
                    float u = (i + offsets[k][0]) / (float) lon, v = (j + offsets[k][1]) / (float) lat;
                    float theta = u * Mth.TWO_PI - spin, phi = Mth.HALF_PI - v * Mth.PI;
                    float nx = Mth.cos(phi) * Mth.sin(theta), ny = Mth.sin(phi), nz = Mth.cos(phi) * Mth.cos(theta);
                    float light = Mth.clamp(nx * -0.45f + ny * 0.3f + nz * 0.84f, 0.04f, 1f);
                    visible |= nz > 0;
                    corners[k] = new float[]{cx + nx * radius, cy - ny * radius, u, v, light, nz};
                }
                if (!visible) {
                    continue;
                }
                for (float[] c : corners) {
                    int shade = (int) (c[4] * 255);
                    buffer.addVertex(m, c[0], c[1], 0).setUv(c[2], c[3]).setColor(shade, shade, shade, a);
                }
                quads++;
            }
        }
        if (quads > 0) {
            BufferUploader.drawWithShader(buffer.buildOrThrow());
        }
        RenderSystem.enableDepthTest();
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }

    private RocketClient() {}
}
