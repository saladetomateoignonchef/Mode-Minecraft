package fr.modeminecraft.client.audio;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.mixin.client.ChannelAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FogType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundSourceEvent;
import net.neoforged.neoforge.client.event.sound.PlayStreamingSourceEvent;
import org.lwjgl.openal.AL10;
import org.lwjgl.openal.ALC10;
import org.lwjgl.openal.EXTEfx;

/**
 * Acoustique selon le contexte : sous l'eau tout est étouffé ; à bord d'un habitacle fermé (avion, char, voiture) les
 * bruits extérieurs passent par la coque ; dans une pièce fermée (bunker, tunnel, hangar, parking couvert) une
 * réverbération proportionnelle au volume, plus longue sur le béton et le métal. Utilise l'extension EFX d'OpenAL :
 * si elle est absente, les sons restent simplement secs. (Le vide lunaire est géré par MoonClient.)
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class Acoustics {
    private static volatile boolean underwater, cabin;
    /** Réverbération : durée en secondes, 0 dehors. */
    private static volatile float decay;
    private static volatile boolean hard;
    private static int filter, effect, slot;
    private static boolean unavailable;
    private static float applied = -1;
    /** Boucles en cours (moteurs, vent...) : leur filtre suit les changements de contexte. */
    private static final java.util.Map<SoundInstance, Integer> LOOPS = new java.util.concurrent.ConcurrentHashMap<>();
    private static boolean appliedHard;

    public static boolean underwater() {
        return underwater;
    }

    public static boolean cabin() {
        return cabin;
    }

    public static float reverbSeconds() {
        return decay;
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.level == null || p == null) {
            underwater = cabin = false;
            decay = 0;
            return;
        }
        underwater = mc.gameRenderer.getMainCamera().getFluidInCamera() == FogType.WATER;
        cabin = enclosed(p);
        if (p.tickCount % 8 == 0) {
            room(mc, p);
            LOOPS.entrySet().removeIf(e -> !mc.getSoundManager().isActive(e.getKey()));
            LOOPS.forEach(Acoustics::apply);
        }
    }

    /** Le joueur est-il dans un habitacle fermé ? */
    private static boolean enclosed(LocalPlayer p) {
        Entity ride = p.getVehicle();
        if (ride instanceof MilVehicleEntity v) {
            MilType.Seat s = v.seat(p);
            return s != null && s.enclosed();
        }
        if (ride instanceof VehicleEntity v) {
            return switch (v.type()) {
                case QUAD, TRACTOR, JEEP -> false;
                default -> true;
            };
        }
        return ride instanceof fr.modeminecraft.supercar.SupercarEntity
                || ride instanceof fr.modeminecraft.entity.train.MesaTrainCarEntity
                || ride instanceof fr.modeminecraft.entity.monorail.MonorailCarEntity;
    }

    private static final Vec3[] RAYS = rays();

    private static Vec3[] rays() {
        Vec3[] out = new Vec3[13];
        out[0] = new Vec3(0, 1, 0);
        for (int i = 0; i < 8; i++) {
            double a = i * Math.PI / 4;
            out[i + 1] = new Vec3(Math.cos(a), 0.12, Math.sin(a)).normalize();
        }
        for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2 + 0.4;
            out[i + 9] = new Vec3(Math.cos(a), 1, Math.sin(a)).normalize();
        }
        return out;
    }

    /** Sonde la pièce par des rayons : un plafond et des murs tout autour = espace clos. */
    private static void room(Minecraft mc, LocalPlayer p) {
        Vec3 eye = p.getEyePosition();
        int walls = 0, roof = 0, stony = 0, hits = 0;
        double total = 0;
        for (int i = 0; i < RAYS.length; i++) {
            BlockHitResult r = mc.level.clip(new ClipContext(eye, eye.add(RAYS[i].scale(34)), ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, p));
            if (r.getType() == HitResult.Type.MISS) {
                continue;
            }
            hits++;
            total += r.getLocation().distanceTo(eye);
            if (i == 0 || i >= 9) {
                roof++;
            } else {
                walls++;
            }
            if (hardSurface(mc.level.getBlockState(r.getBlockPos()), r.getBlockPos())) {
                stony++;
            }
        }
        if (roof >= 3 && walls >= 6) {
            float size = (float) (total / hits);
            hard = stony * 2 > hits;
            decay = Math.min(4.5f, 0.35f + size * (hard ? 0.17f : 0.07f));
        } else {
            decay = 0;
        }
    }

    private static boolean hardSurface(BlockState s, BlockPos pos) {
        SoundType t = s.getSoundType();
        if (t == SoundType.METAL || t == SoundType.COPPER || t == SoundType.NETHERITE_BLOCK || t == SoundType.STONE
                || t == SoundType.DEEPSLATE || t == SoundType.DEEPSLATE_BRICKS) {
            return true;
        }
        return net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath().contains("concrete");
    }

    @SubscribeEvent
    public static void onSource(PlaySoundSourceEvent event) {
        int source = ((ChannelAccessor) event.getChannel()).modeminecraft$source();
        if (event.getSound() instanceof net.minecraft.client.resources.sounds.TickableSoundInstance) {
            LOOPS.put(event.getSound(), source);
        }
        apply(event.getSound(), source);
    }

    @SubscribeEvent
    public static void onStream(PlayStreamingSourceEvent event) {
        apply(event.getSound(), ((ChannelAccessor) event.getChannel()).modeminecraft$source());
    }

    /** Sources recyclées par le jeu : on règle (ou remet à zéro) le filtre et la réverbération à chaque lecture. */
    static void apply(SoundInstance sound, int source) {
        if (unavailable || sound == null) {
            return;
        }
        try {
            if (!prepare()) {
                return;
            }
            SoundSource cat = sound.getSource();
            String path = sound.getLocation().getPath();
            boolean interior = cat == SoundSource.MUSIC || cat == SoundSource.MASTER || cat == SoundSource.VOICE
                    || path.startsWith("ui.") || path.startsWith("radio") || path.startsWith("eva.") || path.startsWith("air.")
                    || path.startsWith("geiger");
            float gain = 1, gainHf = 1;
            if (!interior && underwater) {
                gain = 0.6f;
                gainHf = 0.04f;
            } else if (!interior && cabin) {
                gain = 0.75f;
                gainHf = 0.14f;
            }
            if (gainHf < 1) {
                EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAIN, gain);
                EXTEfx.alFilterf(filter, EXTEfx.AL_LOWPASS_GAINHF, gainHf);
                AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, filter);
            } else {
                AL10.alSourcei(source, EXTEfx.AL_DIRECT_FILTER, EXTEfx.AL_FILTER_NULL);
            }
            boolean wet = !interior && !sound.isRelative() && decay > 0 && !underwater;
            org.lwjgl.openal.AL11.alSource3i(source, EXTEfx.AL_AUXILIARY_SEND_FILTER, wet ? slot : EXTEfx.AL_EFFECTSLOT_NULL, 0,
                    EXTEfx.AL_FILTER_NULL);
            AL10.alGetError();                                      // ne pas laisser d'erreur au moteur du jeu
        } catch (Throwable t) {
            unavailable = true;
            ModeMinecraft.LOGGER.warn("Acoustique avancée désactivée : {}", t.toString());
        }
    }

    /** Crée (ou recrée après un rechargement du moteur sonore) le filtre et la réverbération. */
    private static boolean prepare() {
        long context = ALC10.alcGetCurrentContext();
        if (context == 0 || !ALC10.alcIsExtensionPresent(ALC10.alcGetContextsDevice(context), "ALC_EXT_EFX")) {
            return false;
        }
        if (filter == 0 || !EXTEfx.alIsFilter(filter) || !EXTEfx.alIsAuxiliaryEffectSlot(slot)) {
            filter = EXTEfx.alGenFilters();
            EXTEfx.alFilteri(filter, EXTEfx.AL_FILTER_TYPE, EXTEfx.AL_FILTER_LOWPASS);
            effect = EXTEfx.alGenEffects();
            EXTEfx.alEffecti(effect, EXTEfx.AL_EFFECT_TYPE, EXTEfx.AL_EFFECT_REVERB);
            slot = EXTEfx.alGenAuxiliaryEffectSlots();
            applied = -1;
        }
        float d = decay;
        if (d > 0 && (Math.abs(d - applied) > 0.2f || hard != appliedHard)) {
            applied = d;
            appliedHard = hard;
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_TIME, d);
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAIN, hard ? 0.45f : 0.25f);
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_GAINHF, hard ? 0.8f : 0.45f);
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_DECAY_HFRATIO, hard ? 0.9f : 0.55f);
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_REFLECTIONS_DELAY, Math.min(0.08f, d * 0.02f));
            EXTEfx.alEffectf(effect, EXTEfx.AL_REVERB_LATE_REVERB_DELAY, Math.min(0.08f, d * 0.022f));
            EXTEfx.alAuxiliaryEffectSloti(slot, EXTEfx.AL_EFFECTSLOT_EFFECT, effect);
        }
        AL10.alGetError();
        return true;
    }

    private Acoustics() {}
}
