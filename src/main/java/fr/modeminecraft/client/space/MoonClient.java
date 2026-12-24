package fr.modeminecraft.client.space;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModParticles;
import fr.modeminecraft.world.moon.MoonData;
import fr.modeminecraft.world.moon.MoonPhysics;
import fr.modeminecraft.world.moon.MoonSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * La surface lunaire côté joueur : empreintes striées, gerbes de poussière, horizon net (aucun brouillard) et silence
 * du vide — seuls restent les sons du scaphandre et, très étouffés, ceux transmis par le sol sous les pieds.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class MoonClient {
    private static final ResourceLocation PRINT = ModeMinecraft.id("textures/environment/lunar_print.png");
    private static final List<MoonData.Print> PRINTS = new ArrayList<>();
    private static final List<BlockPos> BEACONS = new ArrayList<>();
    private static final Map<UUID, Double> FALLING = new HashMap<>();

    public static void receive(MoonSyncPayload payload) {
        if (payload.reset()) {
            PRINTS.clear();
            BEACONS.clear();
            BEACONS.addAll(payload.beacons());
        }
        PRINTS.addAll(payload.prints());
        if (PRINTS.size() > 16000) {
            PRINTS.subList(0, PRINTS.size() - 16000).clear();
        }
    }

    /** La balise la plus proche (pour l'affichage du casque), ou null. */
    static BlockPos nearestBeacon(Vec3 from) {
        BlockPos best = null;
        double d = Double.MAX_VALUE;
        for (BlockPos p : BEACONS) {
            double k = from.distanceToSqr(Vec3.atCenterOf(p));
            if (k < d) {
                d = k;
                best = p;
            }
        }
        return best;
    }

    public static boolean onMoon() {
        ClientLevel level = Minecraft.getInstance().level;
        return level != null && level.dimension() == MoonPhysics.MOON;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!onMoon() || mc.isPaused()) {
            FALLING.clear();
            return;
        }
        RandomSource r = mc.level.random;
        for (Player p : mc.level.players()) {
            double vy = p.getY() - p.yo;
            if (!p.onGround()) {
                FALLING.merge(p.getUUID(), Math.min(0, vy), Math::min);
                continue;
            }
            Double fall = FALLING.remove(p.getUUID());
            double dx = p.getX() - p.xo, dz = p.getZ() - p.zo;
            if (fall != null && fall < -0.12) {                             // atterrissage : gerbe en couronne
                for (int i = 0; i < 26; i++) {
                    double a = r.nextDouble() * Math.PI * 2, s = 0.04 + r.nextDouble() * 0.06;
                    mc.level.addParticle(ModParticles.LUNAR_DUST.get(), p.getX() + Math.cos(a) * 0.3, p.getY() + 0.05,
                            p.getZ() + Math.sin(a) * 0.3, Math.cos(a) * s, 0.03, Math.sin(a) * s);
                }
            } else if (dx * dx + dz * dz > 0.004 && p.tickCount % 5 == 0) {      // pas : quelques grains rejetés en arrière
                for (int i = 0; i < 3; i++) {
                    mc.level.addParticle(ModParticles.LUNAR_DUST.get(), p.getX() + (r.nextDouble() - 0.5) * 0.3, p.getY() + 0.05,
                            p.getZ() + (r.nextDouble() - 0.5) * 0.3, -dx * 0.3, 0.02, -dz * 0.3);
                }
            }
        }
    }

    /** Vide spatial : pas de son porté par l'air. */
    @SubscribeEvent
    public static void onSound(PlaySoundEvent event) {
        SoundInstance sound = event.getSound();
        Minecraft mc = Minecraft.getInstance();
        if (sound == null || !onMoon() || mc.player == null) {
            return;
        }
        ResourceLocation id = sound.getLocation();
        String path = id.getPath();
        boolean mine = id.getNamespace().equals(ModeMinecraft.MODID) && (path.startsWith("eva.") || path.startsWith("rocket")
                || path.startsWith("radio") || path.equals("step.regolith"));
        if (mine || path.startsWith("ui.")) {
            return;                                                             // dans le casque ou dans les menus
        }
        SoundSource source = sound.getSource();
        double d = mc.player.position().distanceToSqr(sound.getX(), sound.getY(), sound.getZ());
        if ((source == SoundSource.BLOCKS || source == SoundSource.PLAYERS) && d < 12) {
            // transmis par les semelles et la combinaison : grave et sourd
            event.setSound(new SimpleSoundInstance(SoundEvent.createVariableRangeEvent(id).getLocation(), source, 0.18f, 0.5f,
                    SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.LINEAR,
                    sound.getX(), sound.getY(), sound.getZ(), false));
        } else {
            event.setSound(null);
        }
    }

    /** Aucune atmosphère : l'horizon gris tranche net sur le noir. */
    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        if (onMoon()) {
            event.setNearPlaneDistance(10000);
            event.setFarPlaneDistance(20000);
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public static void onRender(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_CUTOUT_BLOCKS || PRINTS.isEmpty()) {
            return;
        }
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) {
            return;
        }
        Vec3 cam = event.getCamera().getPosition();
        Matrix4f m = new Matrix4f(event.getModelViewMatrix());
        BufferBuilder buffer = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        int count = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (MoonData.Print p : PRINTS) {
            double dx = p.x() - cam.x, dz = p.z() - cam.z;
            if (dx * dx + dz * dz > 64 * 64) {
                continue;
            }
            pos.set(p.x(), p.y() + 0.05, p.z());
            float light = Math.max(0.12f, Math.max(LevelRenderer.getLightColor(level, pos) >> 20 & 15, 0) / 15f);
            float yaw = (p.yaw() & 0xFF) / 256f * (float) (Math.PI * 2);
            float fx = -(float) Math.sin(yaw) * 0.22f, fz = (float) Math.cos(yaw) * 0.22f;       // vers l'avant
            float sx = (float) Math.cos(yaw) * 0.11f, sz = (float) Math.sin(yaw) * 0.11f;        // en travers
            float x = (float) dx, y = (float) (p.y() - cam.y), z = (float) dz;
            float u0 = p.left() ? 0 : 1, u1 = 1 - u0;
            int c = (int) (255 * light);
            int color = 0xFF000000 | c << 16 | c << 8 | c;
            buffer.addVertex(m, x + fx - sx, y, z + fz - sz).setUv(u0, 0).setColor(color);
            buffer.addVertex(m, x - fx - sx, y, z - fz - sz).setUv(u0, 1).setColor(color);
            buffer.addVertex(m, x - fx + sx, y, z - fz + sz).setUv(u1, 1).setColor(color);
            buffer.addVertex(m, x + fx + sx, y, z + fz + sz).setUv(u1, 0).setColor(color);
            count++;
        }
        var mesh = buffer.build();
        if (mesh == null || count == 0) {
            return;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.enablePolygonOffset();
        RenderSystem.polygonOffset(-1, -10);
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PRINT);
        BufferUploader.drawWithShader(mesh);
        RenderSystem.disablePolygonOffset();
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private MoonClient() {}
}
