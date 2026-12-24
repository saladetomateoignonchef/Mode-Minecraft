package fr.modeminecraft.client.winter;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

/** L'hiver nucléaire vu par le joueur : ciel gris ocre, brouillard, cendres et blizzard, panneau d'objectif. */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class WinterClient {
    private static CompoundTag state = new CompoundTag();
    private static int ticks;

    private WinterClient() {}

    public static void receive(CompoundTag data) {
        state = data;
    }

    /** Intensité de l'hiver (0 : aucun, 5 : tempête), seulement sur Terre. */
    public static int winter(Level level) {
        return level != null && level.dimension() == Level.OVERWORLD ? state.getInt("Winter") : 0;
    }

    /** Ciel : d'un gris ocre chargé de cendres à un blanc sale de tempête, assombri selon l'heure. */
    public static Vec3 sky(Vec3 vanilla, int winter) {
        double light = Mth.clamp(vanilla.z * 1.1, 0.04, 1.0);
        Vec3 ash = winter <= 1 ? new Vec3(0.55, 0.47, 0.34) : winter == 2 ? new Vec3(0.50, 0.47, 0.42)
                : winter == 3 ? new Vec3(0.45, 0.46, 0.47) : new Vec3(0.40, 0.42, 0.46);
        return ash.scale(light);
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        Minecraft mc = Minecraft.getInstance();
        int winter = winter(mc.level);
        if (winter > 0 && event.getCamera().getFluidInCamera() == net.minecraft.world.level.material.FogType.NONE) {
            float light = Mth.clamp(Math.max(event.getBlue(), event.getRed()) * 1.1f, 0.03f, 1f);
            Vec3 c = sky(new Vec3(light, light, light), winter);
            event.setRed((float) c.x * 1.08f);
            event.setGreen((float) c.y * 1.08f);
            event.setBlue((float) c.z * 1.08f);
        }
    }

    @SubscribeEvent
    public static void onFog(ViewportEvent.RenderFog event) {
        Minecraft mc = Minecraft.getInstance();
        int winter = winter(mc.level);
        if (winter > 0 && event.getType() == net.minecraft.world.level.material.FogType.NONE && mc.player != null
                && mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, mc.player.blockPosition().above()) > 4) {
            float far = switch (winter) {
                case 1 -> 180f;
                case 2 -> 160f;
                case 3 -> 140f;
                case 4 -> 125f;
                default -> 110f;
            };
            if (mc.player.getVehicle() != null) {
                far *= 2;
            }
            if (far < event.getFarPlaneDistance()) {
                event.setFarPlaneDistance(far);
                event.setNearPlaneDistance(far * 0.12f);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        int winter = winter(level);
        if (winter <= 0 || mc.player == null || mc.isPaused()) {
            return;
        }
        ticks++;
        RandomSource r = level.random;
        Vec3 eye = mc.gameRenderer.getMainCamera().getPosition();
        double wind = 0.02 + 0.07 * Math.max(0, winter - 2);
        int ash = winter == 1 ? 60 : 36, snow = Math.max(0, winter - 1) * 16;
        for (int i = 0; i < ash + snow; i++) {
            double x = eye.x + (r.nextDouble() - 0.5) * 36, y = eye.y + (r.nextDouble() - 0.3) * 16, z = eye.z + (r.nextDouble() - 0.5) * 36;
            BlockPos pos = BlockPos.containing(x, y, z);
            if (level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ()) > y) {
                continue;                                              // à l'abri : sous un toit ou sous terre
            }
            if (i < ash) {
                level.addParticle(i % 3 == 0 ? ParticleTypes.WHITE_ASH : ParticleTypes.ASH, x, y, z, 0, 0, 0);
            } else {
                level.addParticle(ParticleTypes.SNOWFLAKE, x, y, z, wind + r.nextDouble() * wind, -0.08 - r.nextDouble() * 0.08, wind * 0.4);
            }
        }
        if (winter >= 2 && ticks % 90 == 1 && level.getHeight(Heightmap.Types.MOTION_BLOCKING, mc.player.getBlockX(), mc.player.getBlockZ()) <= eye.y + 1) {
            mc.getSoundManager().play(new SimpleSoundInstance(ModSounds.WIND_LOOP.get().getLocation(), SoundSource.WEATHER,
                    0.25f + 0.12f * winter, 0.8f + r.nextFloat() * 0.3f, r, false, 0,
                    net.minecraft.client.resources.sounds.SoundInstance.Attenuation.NONE, 0, 0, 0, true));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        state = new CompoundTag();
    }

    /** Panneau d'objectif à gauche de l'écran, avec direction et distance. */
    public static void renderHud(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options.hideGui || mc.level == null || mc.player == null || !state.contains("Quest") || mc.screen != null
                || mc.level.dimension() != Level.OVERWORLD || mc.getDebugOverlay().showDebugScreen()
                || mc.player.getVehicle() instanceof fr.modeminecraft.space.rocket.LunarRocketEntity) {
            return;
        }
        int quest = state.getInt("Quest");
        ListTag lines = state.getList("Lines", Tag.TAG_COMPOUND);
        var font = mc.font;
        int width = 150;
        java.util.List<net.minecraft.util.FormattedCharSequence> text = new java.util.ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            CompoundTag line = lines.getCompound(i);
            Component arg = Component.translatable(line.getString("Arg"));
            Component c = line.contains("Need")
                    ? Component.translatable(line.getString("Key"), arg, line.getInt("Have"), line.getInt("Need"))
                    : Component.translatable(line.getString("Key"), arg);
            text.addAll(font.split(c, width - 8));
        }
        String where = null;
        BlockPos pos = NbtUtils.readBlockPos(state, "Pos").orElse(null);
        if (pos != null) {
            double dx = pos.getX() + 0.5 - mc.player.getX(), dz = pos.getZ() + 0.5 - mc.player.getZ();
            float angle = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getViewYRot(1f));
            String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            where = arrows[Math.floorMod(Math.round(angle / 45f), 8)] + "  " + (int) Math.hypot(dx, dz) + " m";
        }
        var title = font.split(Component.translatable("campaign.modeminecraft.hud.title", quest,
                Component.translatable("quest.modeminecraft.winter.q" + quest)), width - 8);
        int x = 4, y = g.guiHeight() / 2 - 40;
        int height = (title.size() + text.size()) * 10 + (where != null ? 11 : 0) + 8;
        g.fill(x, y, x + width, y + height, 0x90101010);
        g.fill(x, y, x + 2, y + height, 0xFFE0A030);
        int row = y + 4;
        for (var t : title) {
            g.drawString(font, t, x + 6, row, 0xFFFFD070);
            row += 10;
        }
        for (var t : text) {
            g.drawString(font, t, x + 6, row, 0xFFE0E0E0);
            row += 10;
        }
        if (where != null) {
            g.drawString(font, where, x + 6, row + 1, 0xFF80E0FF);
        }
    }
}
