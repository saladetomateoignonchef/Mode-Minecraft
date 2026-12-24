package fr.modeminecraft.client.nature;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.client.CityAmbience;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

/**
 * Paysage sonore hors des villes : le vent forcit avec l'altitude, le bayou bruisse d'insectes et de grenouilles, et un
 * silence pesant règne sur la mangrove hantée, le champ de bataille et la zone d'exclusion (ni musique ni bruits de
 * fond). Le ressac et la glace qui craque sont joués par NatureClient et IceSounds.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class Soundscape {
    private static Loop wind, bayou, blizzard, sand;
    private static boolean silent;

    private static ResourceKey<Biome> mod(String id) {
        return ResourceKey.create(Registries.BIOME, ModeMinecraft.id(id));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || mc.isPaused()) {
            return;
        }
        BlockPos pos = mc.player.blockPosition();
        Holder<Biome> biome = mc.level.getBiome(pos);
        boolean earth = mc.level.dimension() == net.minecraft.world.level.Level.OVERWORLD;
        silent = earth && (biome.is(mod("haunted_mangrove")) || biome.is(mod("great_war")) || biome.is(mod("exclusion_zone")));
        boolean wild = earth && CityAmbience.variant().isEmpty() && mc.level.canSeeSky(pos.above());
        float windy = wild && !silent ? Mth.clamp((float) (mc.player.getY() - 90) / 90f, 0f, 0.7f) : 0f;
        float swamp = earth && (biome.is(mod("bayou")) || biome.is(Biomes.MANGROVE_SWAMP)) ? 0.55f : 0f;
        wind = update(wind, ModSounds.WIND_LOOP.get(), windy);
        bayou = update(bayou, ModSounds.BAYOU_NIGHT.get(), swamp);
        float shelter = mc.level.canSeeSky(pos.above()) ? 1f : 0.3f;
        blizzard = update(blizzard, fr.modeminecraft.audio.Audio.event("biome.blizzard"), NatureClient.blizzardLevel() * 0.8f * shelter);
        sand = update(sand, fr.modeminecraft.audio.Audio.event("biome.sandstorm"), NatureClient.sandLevel() * 0.8f * shelter);
        // mouettes sur les côtes et les ports, corbeaux sur le champ de bataille (jamais dans les bases)
        var random = mc.level.random;
        if (earth && !CityAmbience.military() && mc.level.canSeeSky(pos.above()) && mc.level.isDay()) {
            boolean coast = biome.is(net.minecraft.tags.BiomeTags.IS_BEACH) || biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN);
            boolean war = biome.is(mod("great_war"));
            if ((coast && random.nextInt(260) == 0) || (war && random.nextInt(320) == 0)) {
                double a = random.nextDouble() * Math.PI * 2, r = 8 + random.nextDouble() * 20;
                mc.level.playLocalSound(mc.player.getX() + Math.cos(a) * r, mc.player.getY() + 6 + random.nextInt(8),
                        mc.player.getZ() + Math.sin(a) * r, war ? ModSounds.CROW_CAW.get() : fr.modeminecraft.audio.Audio.event("biome.gulls"),
                        SoundSource.AMBIENT, 1.4f, 0.9f + random.nextFloat() * 0.2f, false);
            }
        }
    }

    private static Loop update(Loop loop, SoundEvent sound, float target) {
        if (loop != null && loop.isStopped()) {
            loop = null;
        }
        if (loop == null && target > 0.02f) {
            loop = new Loop(sound);
            Minecraft.getInstance().getSoundManager().play(loop);
        }
        if (loop != null) {
            loop.target = target;
        }
        return loop;
    }

    @SubscribeEvent
    public static void onPlay(PlaySoundEvent event) {
        SoundInstance s = event.getSound();
        if (silent && s != null && (s.getSource() == SoundSource.MUSIC || s.getSource() == SoundSource.AMBIENT
                && !s.getLocation().getNamespace().equals(ModeMinecraft.MODID))) {
            event.setSound(null);
        }
    }

    /** Boucle qui suit le joueur et dont le volume glisse vers la cible. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private float target;

        private Loop(SoundEvent sound) {
            super(sound, SoundSource.AMBIENT, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.relative = true;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.02f;
        }

        @Override
        public void tick() {
            volume += Mth.clamp(target - volume, -0.01f, 0.01f);
            if (target <= 0f && volume <= 0.001f || Minecraft.getInstance().level == null) {
                stop();
            }
        }
    }

    private Soundscape() {}
}
