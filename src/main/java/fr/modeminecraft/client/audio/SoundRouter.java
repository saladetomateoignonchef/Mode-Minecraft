package fr.modeminecraft.client.audio;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.audio.Audio;
import fr.modeminecraft.client.space.MoonClient;
import fr.modeminecraft.item.gun.GunItem;
import fr.modeminecraft.item.melee.MeleeWeaponItem;
import fr.modeminecraft.network.SoundBankPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

import java.util.ArrayDeque;

/**
 * Lecture des sons selon la distance (couches proche 0-35 m, moyenne 35-120 m, lointaine au-delà, avec le retard de
 * propagation d'environ 0,3 s par 100 blocs) et remplacement des sons génériques : explosions, pas selon la surface,
 * coups d'épée du jeu d'origine.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class SoundRouter {
    /** Explosions déjà jouées par nos banques : le son d'origine au même endroit est supprimé. */
    private record Blast(Vec3 pos, long tick) {}

    private static final ArrayDeque<Blast> BLASTS = new ArrayDeque<>();

    public static void play(SoundBankPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        Vec3 at = new Vec3(p.x(), p.y(), p.z());
        if (p.bank().startsWith("explosion.")) {
            BLASTS.add(new Blast(at, mc.level.getGameTime()));
            while (BLASTS.size() > 24) {
                BLASTS.poll();
            }
        }
        float d = (float) mc.gameRenderer.getMainCamera().getPosition().distanceTo(at);
        if (d > p.range()) {
            return;
        }
        int delay = d > 35 ? (int) (d / 17f) : 0;                    // le son voyage à 340 m/s
        if (!p.layered()) {
            emit(p.bank(), p, p.volume() * (1 - 0.9f * d / p.range()), delay);
            return;
        }
        float fade = ramp(d, 28, 45), farMix = p.range() <= 90 ? 0 : ramp(d, 100, 140);
        float close = 1 - fade, mid = fade * (1 - farMix);
        if (close > 0.02f) {
            emit(p.bank() + "_close", p, p.volume() * close * (1 - 0.45f * Math.min(1, d / 45f)), delay);
        }
        if (mid > 0.02f) {
            emit(p.bank() + "_mid", p, p.volume() * mid * (1 - 0.6f * d / Math.max(p.range(), 140)), delay);
        }
        float far = fade * farMix;
        if (far > 0.02f) {
            emit(p.bank() + "_far", p, p.volume() * far * (1 - 0.8f * ramp(d, 140, p.range())), delay);
        }
    }

    private static float ramp(float d, float from, float to) {
        return Mth.clamp((d - from) / Math.max(1, to - from), 0, 1);
    }

    private static void emit(String name, SoundBankPayload p, float volume, int delay) {
        positional(name, SoundSource.PLAYERS, new Vec3(p.x(), p.y(), p.z()), Math.min(1, volume), p.pitch(), delay);
    }

    /** Son placé dans le monde (panoramique), dont le volume est déjà calculé : pas d'atténuation du jeu. */
    public static void positional(String name, SoundSource source, Vec3 at, float volume, float pitch, int delay) {
        if (volume < 0.01f) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        SimpleSoundInstance s = new SimpleSoundInstance(Audio.event(name).getLocation(), source, volume, pitch,
                SoundInstance.createUnseededRandom(), false, 0, SoundInstance.Attenuation.NONE, at.x, at.y, at.z, false);
        if (delay > 0) {
            mc.getSoundManager().playDelayed(s, delay);
        } else {
            mc.getSoundManager().play(s);
        }
    }

    // ------------------------------------------------------------------ remplacement des sons génériques
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onPlay(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        Minecraft mc = Minecraft.getInstance();
        if (s == null || mc.level == null) {
            return;
        }
        var id = s.getLocation();
        if (!id.getNamespace().equals("minecraft")) {
            return;
        }
        String path = id.getPath();
        if (path.equals("entity.generic.explode")) {
            long now = mc.level.getGameTime();
            for (Blast b : BLASTS) {
                if (now - b.tick < 15 && b.pos.distanceToSqr(s.getX(), s.getY(), s.getZ()) < 16) {
                    event.setSound(null);
                    return;
                }
            }
        } else if (path.startsWith("entity.player.attack.")) {
            for (Player p : mc.level.players()) {
                var item = p.getMainHandItem().getItem();
                if ((item instanceof MeleeWeaponItem || item instanceof GunItem) && p.distanceToSqr(s.getX(), s.getY(), s.getZ()) < 4) {
                    event.setSound(null);                               // nos armes ont leurs propres sons
                    return;
                }
            }
        } else if (path.endsWith(".step")) {
            String surface = surface(mc, BlockPos.containing(s.getX(), s.getY() - 0.2, s.getZ()));
            if (surface != null) {
                float volume = surface.equals("metal") ? 0.4f : 0.32f;
                event.setSound(new SimpleSoundInstance(Audio.event("step." + surface).getLocation(), s.getSource(), volume,
                        0.92f + mc.level.random.nextFloat() * 0.16f, SoundInstance.createUnseededRandom(), false, 0,
                        SoundInstance.Attenuation.LINEAR, s.getX(), s.getY(), s.getZ(), false));
            }
        }
    }

    /** Surface particulière sous les pieds (sinon null : le pas habituel du bloc). */
    private static String surface(Minecraft mc, BlockPos pos) {
        if (MoonClient.onMoon()) {
            return "regolith";
        }
        BlockState s = mc.level.getBlockState(pos);
        if (s.isAir()) {
            pos = pos.below();
            s = mc.level.getBlockState(pos);
        }
        String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
        if (s.is(Blocks.SNOW) || s.is(Blocks.SNOW_BLOCK) || s.is(Blocks.POWDER_SNOW)
                || mc.level.getBlockState(pos.above()).is(Blocks.SNOW)) {
            return "snow";
        }
        if (s.is(Blocks.MUD) || s.is(Blocks.MUDDY_MANGROVE_ROOTS) || id.contains("mud") && !id.contains("brick")) {
            return "mud";
        }
        if (s.is(Blocks.GRAVEL) || id.contains("gravel")) {
            return "gravel";
        }
        SoundType t = s.getSoundType();
        if (t == SoundType.METAL || t == SoundType.COPPER || t == SoundType.NETHERITE_BLOCK || t == SoundType.CHAIN
                || t == SoundType.COPPER_GRATE || t == SoundType.ANVIL) {
            return "metal";
        }
        if ((t == SoundType.WOOD || t == SoundType.NETHER_WOOD) && mc.level.isRainingAt(pos.above())) {
            return "wet_wood";
        }
        return null;
    }

    private SoundRouter() {}
}
