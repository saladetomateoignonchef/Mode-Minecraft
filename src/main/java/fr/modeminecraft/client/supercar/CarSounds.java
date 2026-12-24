package fr.modeminecraft.client.supercar;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.supercar.CarModel;
import fr.modeminecraft.supercar.SupercarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Mixeur des supercars : pour chaque voiture proche, des boucles superposées (ralenti, bas, moyens, rupteur ; onduleur,
 * récupération, pneus, turbo…) dont le volume et la hauteur suivent le régime. Variante étouffée dans l'habitacle fermé,
 * variante réverbérée sous un plafond (tunnel, parking), effet Doppler au passage.
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class CarSounds {
    private static final float[] LAYER_RPM = {1050, 2700, 5300, 7800};
    private static final String[] LAYERS = {"idle", "low", "mid", "high"};

    private static final class Car {
        final SupercarEntity car;
        final Map<String, Loop> loops = new HashMap<>();
        int upshifts, downshifts, pops, cooling, blink;
        boolean engine, wingUp;
        float turbo, doppler = 1, lastSpeed;

        Car(SupercarEntity car) {
            this.car = car;
            upshifts = car.upshifts;
            downshifts = car.downshifts;
            pops = car.pops;
            engine = car.flag(SupercarEntity.ENGINE);
        }
    }

    private static final Map<Integer, Car> CARS = new HashMap<>();
    private static final Map<String, SoundEvent> EVENTS = new HashMap<>();

    private static SoundEvent event(String name) {
        return EVENTS.computeIfAbsent(name, n -> SoundEvent.createVariableRangeEvent(ModeMinecraft.id("supercar." + n)));
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            CARS.clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        for (SupercarEntity car : mc.level.getEntitiesOfClass(SupercarEntity.class, mc.player.getBoundingBox().inflate(150))) {
            CARS.computeIfAbsent(car.getId(), id -> new Car(car));
        }
        CARS.values().removeIf(c -> c.car.isRemoved() || c.car.level() != mc.level || c.car.distanceTo(mc.player) > 160);
        CARS.values().forEach(CarSounds::mix);
    }

    private static void one(Car c, String name, float volume, float pitch) {
        Vec3 p = c.car.position();
        Minecraft.getInstance().getSoundManager().play(new SimpleSoundInstance(event(name), SoundSource.NEUTRAL, volume, pitch,
                RandomSource.create(), p.x, p.y + 0.6, p.z));
    }

    private static void loop(Car c, String name, float volume, float pitch) {
        Loop l = c.loops.get(name);
        if (l == null || l.isStopped()) {
            if (volume < 0.02f) {
                return;
            }
            l = new Loop(c, event(name));
            c.loops.put(name, l);
            l.target = volume;
            l.targetPitch = pitch;
            Minecraft.getInstance().getSoundManager().play(l);
        }
        l.target = volume;
        l.targetPitch = pitch;
        l.fresh = 3;
    }

    private static void mix(Car c) {
        Minecraft mc = Minecraft.getInstance();
        SupercarEntity car = c.car;
        CarModel m = car.model();
        float v = Math.abs(car.syncedSpeed());
        boolean on = car.flag(SupercarEntity.ENGINE);
        float load = car.throttle() > 0 ? 1 : 0;
        // Doppler au-delà de 150 km/h (vitesse du son : 17 blocs par tick)
        Vec3 away = car.position().subtract(mc.player.position());
        Vec3 moved = car.position().subtract(car.xo, car.yo, car.zo);
        float target = 1;
        if (v > 2.08f && away.lengthSqr() > 1 && !car.hasPassenger(mc.player)) {
            double radial = moved.dot(away.normalize());
            target = (float) Mth.clamp(17 / (17 + radial), 0.75, 1.35);
        }
        c.doppler += (target - c.doppler) * 0.4f;
        boolean cabin = car.hasPassenger(mc.player) && mc.options.getCameraType().isFirstPerson() && !car.flag(SupercarEntity.DOOR_L)
                && !car.flag(SupercarEntity.DOOR_R) && !(m.softTop() && car.flag(SupercarEntity.ROOF_OPEN));
        String var = cabin ? "_int" : "";
        boolean echo = !cabin && ceiling(car);

        if (m.electric) {
            if (on) {
                String whine = m == CarModel.LMDH_PROTO ? "ev.racing_whine" : "ev.inverter_whine";
                float pitch = (0.55f + car.rpm / 16000f * 1.25f) * c.doppler;
                float volume = v < 0.02f ? 0.08f : Math.min(0.75f, 0.2f + v / m.maxSpeed() * 0.5f + load * 0.25f);
                loop(c, whine + var, volume, pitch);
                if (echo) {
                    loop(c, whine + "_rev", volume * 0.7f, pitch);
                }
                loop(c, "ev.regen_loop", load == 0 && v > 0.2f ? Math.min(0.6f, v * 0.25f) : 0, (0.7f + v * 0.2f) * c.doppler);
                loop(c, "ev.avas_loop", v > 0.02f && v < 0.42f ? 0.45f : 0, 0.85f + v * 0.7f);
            }
            var plug = car.plug().orElse(null);
            loop(c, "ev.fastcharge_fan_loop", plug != null && car.level01() < 1 ? 0.6f : 0, 1);
        } else {
            String family = m == CarModel.TORO_SV ? "v12" : m == CarModel.AERO_SPIDER ? "v8" : "flat";
            float rpm = car.rpm;
            if (on || rpm > 300) {
                for (int i = 0; i < 4; i++) {
                    // fondu enchaîné entre les couches voisines
                    float at = LAYER_RPM[i];
                    float low = i == 0 ? 0 : LAYER_RPM[i - 1], high = i == 3 ? 20000 : LAYER_RPM[i + 1];
                    float w = rpm <= at ? i == 0 ? 1 : Mth.clamp((rpm - low) / (at - low), 0, 1)
                            : i == 3 ? 1 : Mth.clamp((high - rpm) / (high - at), 0, 1);
                    float volume = (float) Math.sqrt(w) * (i == 0 ? 0.55f : 0.6f + 0.35f * load) * (car.mode() == 0 ? 0.65f : 1f)
                            * Math.min(1, rpm / 700);
                    float pitch = Mth.clamp(rpm / at, 0.55f, 1.6f) * c.doppler;
                    loop(c, family + "." + LAYERS[i] + var, volume, pitch);
                    if (echo) {
                        loop(c, family + "." + LAYERS[i] + "_rev", volume * 0.7f, pitch);
                    }
                }
                loop(c, "ice.limiter", car.flag(SupercarEntity.BURNOUT) && rpm > m.redline() * 0.7f ? 0.7f : 0, 1);
            }
            if (m.turbo) {
                float boost = on && load > 0 ? Mth.clamp((rpm - 2000) / 4500, 0, 1) : 0;
                if (c.turbo > 0.55f && boost < 0.1f) {
                    one(c, "ice.blowoff", 0.9f, 1);
                }
                c.turbo += (boost - c.turbo) * (boost > c.turbo ? 0.08f : 0.5f);
                loop(c, "ice.turbo_spool", c.turbo * 0.45f, (0.6f + c.turbo * 0.9f) * c.doppler);
            }
            if (car.upshifts != c.upshifts && on) {
                one(c, "ice.gear_upshift_crack", car.mode() == 0 ? 0.5f : 1f, 0.95f + car.getRandom().nextFloat() * 0.1f);
            }
            if (car.downshifts != c.downshifts && on && v > 0.3f) {
                one(c, "ice.gear_downshift_blip", car.mode() == 0 ? 0.4f : 0.9f, 1);
            }
            if (car.pops != c.pops && on) {
                one(c, "ice.exhaust_pops", car.mode() == 2 ? 1f : 0.7f, 0.85f + car.getRandom().nextFloat() * 0.3f);
            }
            if (c.engine && !on) {
                c.cooling = 300;                                              // cliquetis de refroidissement : 15 s
            }
            if (on) {
                c.cooling = 0;
            } else if (c.cooling > 0 && --c.cooling % 11 == 0 && car.getRandom().nextFloat() < c.cooling / 260f) {
                one(c, "ice.cooling_tick", 0.5f, 0.8f + car.getRandom().nextFloat() * 0.5f);
            }
        }
        c.upshifts = car.upshifts;
        c.downshifts = car.downshifts;
        c.pops = car.pops;
        c.engine = on;
        // ---- pneus, sol, freins, aileron, clignotants
        float roll = Mth.clamp((v - 0.15f) / 2.5f, 0, 1);
        String surface = car.wet ? "tire.wet_spray" : car.offroad ? "tire.gravel_crunch" : "tire.roll_asphalt";
        loop(c, surface, car.offroad || car.wet ? Math.min(0.8f, v) : roll * (m.electric ? 0.75f : 0.45f), 0.8f + roll * 0.5f);
        loop(c, "tire.screech_drift", car.flag(SupercarEntity.BURNOUT) || car.slip > 0.1f && v > 0.25f
                ? Math.min(0.9f, 0.3f + car.slip * 2) : 0, 0.95f + car.slip * 0.3f);
        if (car.flag(SupercarEntity.BRAKING) && v > 0.25f && v < 0.6f && c.lastSpeed >= 0.6f) {
            one(c, "brake_whistle", 0.4f, 1);
        }
        c.lastSpeed = v;
        boolean wing = car.wing > 0.1f;
        if (wing != c.wingUp && v > 0.5f) {
            one(c, "aero_wing_deploy", 0.6f, wing ? 1f : 0.85f);
        }
        c.wingUp = wing;
        // clignotants : le déclic ne s'entend que dans l'habitacle
        if (car.hasPassenger(mc.player) && (car.flag(SupercarEntity.IND_L) || car.flag(SupercarEntity.IND_R)) && car.tickCount % 8 == 0) {
            one(c, "blinker", 0.5f, car.tickCount % 16 == 0 ? 1.1f : 0.9f);
        }
        c.loops.values().removeIf(Loop::isStopped);
    }

    /** Plafond au-dessus de la voiture (à moins de 8 blocs) : tunnel, parking, pont. */
    private static boolean ceiling(SupercarEntity car) {
        BlockPos.MutableBlockPos p = car.blockPosition().mutable();
        for (int i = 0; i < 8; i++) {
            p.move(0, i == 0 ? 2 : 1, 0);
            if (!car.level().getBlockState(p).getCollisionShape(car.level(), p).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private static final class Loop extends AbstractTickableSoundInstance {
        private final Car owner;
        float target, targetPitch = 1;
        int fresh = 3;

        Loop(Car owner, SoundEvent event) {
            super(event, SoundSource.NEUTRAL, RandomSource.create());
            this.owner = owner;
            this.looping = true;
            this.delay = 0;
            this.attenuation = SoundInstance.Attenuation.LINEAR;
            this.volume = 0.02f;
            follow();
        }

        private void follow() {
            x = owner.car.getX();
            y = owner.car.getY() + 0.6;
            z = owner.car.getZ();
        }

        @Override
        public void tick() {
            if (owner.car.isRemoved() || Minecraft.getInstance().level != owner.car.level()) {
                stop();
                return;
            }
            float want = --fresh > 0 ? target : 0;
            volume += (want - volume) * 0.45f;
            pitch = Mth.clamp(targetPitch, 0.5f, 2f);
            if (want < 0.02f && volume < 0.02f) {
                stop();
                return;
            }
            follow();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }
    }
}
