package fr.modeminecraft.client;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.registry.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/** Hélices des drones. Les moteurs des véhicules (couches ralenti / charge / haut régime) sont dans client/audio/EngineRigs. */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class VehicleSounds {
    static final Map<Integer, Rotors> DRONES = new HashMap<>();

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            DRONES.clear();
            return;
        }
        DRONES.values().removeIf(Rotors::isStopped);
        for (var d : mc.level.getEntitiesOfClass(fr.modeminecraft.entity.drone.DroneEntity.class, mc.player.getBoundingBox().inflate(40))) {
            if (d.rotorsRunning() && !DRONES.containsKey(d.getId())) {
                Rotors r = new Rotors(d);
                DRONES.put(d.getId(), r);
                mc.getSoundManager().play(r);
            }
        }
    }

    /**
     * Hélices d'un drone : boucle parfaite (drone_rotor_loop), fondu d'entrée et de sortie, hauteur selon la vitesse ;
     * on n'entend donc jamais le début ni la fin du fichier. Hélices silencieuses : -70 %.
     */
    static final class Rotors extends AbstractTickableSoundInstance {
        private final fr.modeminecraft.entity.drone.DroneEntity drone;
        private final float base;
        private float fade;
        private boolean ending;

        Rotors(fr.modeminecraft.entity.drone.DroneEntity d) {
            super(ModSounds.DRONE_ROTOR_LOOP.get(), SoundSource.NEUTRAL, RandomSource.create());
            this.drone = d;
            this.looping = true;
            this.delay = 0;
            this.attenuation = SoundInstance.Attenuation.LINEAR;
            this.base = switch (d.droneType()) {
                case HORNET -> 1.9f;
                case FPV -> 1.5f;
                case REAPER -> 0.7f;
                default -> 1.0f;
            };
            this.volume = 0.01f;
            this.pitch = base;
            this.x = d.getX();
            this.y = d.getY();
            this.z = d.getZ();
        }

        @Override
        public void tick() {
            if (drone.isRemoved() || !drone.rotorsRunning()) {
                ending = true;
            }
            fade = Mth.clamp(fade + (ending ? -0.1f : 0.08f), 0, 1);
            if (ending && fade <= 0) {
                stop();
                return;
            }
            x = drone.getX();
            y = drone.getY();
            z = drone.getZ();
            float speed = (float) Mth.clamp(drone.getDeltaMovement().length() / Math.max(0.1, drone.droneType().speed), 0, 1);
            pitch = base * (0.88f + speed * 0.3f);
            float loud = (float) Mth.clamp(drone.noiseRadius() / 16.0, 0.12, 1.6);
            volume = Math.max(0.001f, fade * loud * (0.75f + speed * 0.35f));
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }

    private VehicleSounds() {}
}
