package fr.modeminecraft.client.audio;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.audio.Audio;
import fr.modeminecraft.entity.VehicleEntity;
import fr.modeminecraft.entity.military.MilType;
import fr.modeminecraft.entity.military.MilVehicleEntity;
import fr.modeminecraft.entity.monorail.MonorailCarEntity;
import fr.modeminecraft.entity.monorail.MonorailLine;
import fr.modeminecraft.entity.train.MesaTrainCarEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

import java.util.HashMap;
import java.util.Map;

/**
 * Moteurs à couches : ralenti, charge et haut régime sont trois enregistrements distincts, fondus selon le régime (la
 * hauteur de chaque couche ne varie que de quelques pour cent). Doppler pour les engins rapides, couches d'appoint
 * (chenilles, tourelle, postcombustion, souffle du rotor, trains) et sons ponctuels (démarrage, freins à air, bip de
 * recul, train d'atterrissage, verrière, alarme de décrochage, double bang).
 */
@EventBusSubscriber(modid = ModeMinecraft.MODID, value = Dist.CLIENT)
public final class EngineRigs {
    /** Vitesse du son en blocs par tick (340 m/s). */
    private static final double SOUND_SPEED = 17;

    /** Une boucle positionnelle dont le volume et la hauteur sont pilotés de l'extérieur. */
    private static final class Layer extends AbstractTickableSoundInstance {
        private float targetVolume, targetPitch = 1;
        private int age, fed;

        private Layer(String name) {
            super(Audio.event(name), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
            this.looping = true;
            this.delay = 0;
            this.attenuation = Attenuation.NONE;
            this.volume = 0.01f;
        }

        @Override
        public void tick() {
            if (++age - fed > 3) {
                targetVolume = 0;                                       // plus personne ne la pilote : elle s'éteint
            }
            volume += Mth.clamp(targetVolume - volume, -0.08f, 0.08f);
            pitch += Mth.clamp(targetPitch - pitch, -0.05f, 0.05f);
            if (targetVolume <= 0 && volume <= 0.012f || Minecraft.getInstance().level == null) {
                stop();
            }
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        private void move(Vec3 at) {
            x = at.x;
            y = at.y;
            z = at.z;
        }
    }

    private static final Map<String, Layer> LAYERS = new HashMap<>();
    /** État précédent de chaque engin : vitesse, orientation de tourelle, train sorti, distance à l'auditeur... */
    private static final class Memory {
        float speed, turret, distance = -1;
        boolean gearUp, known;
        Vec3 pos;
        int boom, seen;
        boolean diving;
    }

    private static final Map<Integer, Memory> MEMORY = new HashMap<>();
    private static int clock, aboard = -1;
    private static boolean chimeOpen;

    /** Règle (ou crée) la boucle « key » : volume déjà atténué par la distance. */
    private static void drive(String key, String sound, Vec3 at, float volume, float pitch) {
        Layer l = LAYERS.get(key);
        if (l != null && l.isStopped()) {
            l = null;
        }
        if (l == null) {
            if (volume < 0.015f) {
                return;
            }
            l = new Layer(sound);
            l.targetPitch = pitch;
            LAYERS.put(key, l);
            l.move(at);
            Minecraft.getInstance().getSoundManager().play(l);
        }
        l.fed = l.age;
        l.targetVolume = Math.min(1, volume);
        l.targetPitch = pitch;
        l.move(at);
    }

    private static float falloff(Vec3 ear, Vec3 at, float range) {
        float k = 1 - (float) ear.distanceTo(at) / range;
        return k <= 0 ? 0 : k * (float) Math.sqrt(k);
    }

    private static float smooth(float x, float from, float to) {
        float k = Mth.clamp((x - from) / (to - from), 0, 1);
        return k * k * (3 - 2 * k);
    }

    /** Trois couches fondues à puissance constante selon le régime (0 à 1). */
    private static void engine(int id, String bank, Vec3 at, float volume, float rpm, float doppler) {
        float up = smooth(rpm, 0.08f, 0.45f), top = smooth(rpm, 0.5f, 0.9f);
        float idle = 1 - up, load = up * (1 - top);
        drive(id + "/idle", bank + ".idle", at, volume * (float) Math.sqrt(idle) * 0.8f, (0.96f + rpm * 0.2f) * doppler);
        drive(id + "/load", bank + ".load", at, volume * (float) Math.sqrt(load), (0.92f + rpm * 0.14f) * doppler);
        drive(id + "/high", bank + ".high", at, volume * (float) Math.sqrt(top), (0.9f + rpm * 0.12f) * doppler);
    }

    /** Effet Doppler : appliqué au-delà d'environ 100 km/h de vitesse relative. */
    private static float doppler(Vec3 ear, Vec3 earMove, Vec3 at, Vec3 move) {
        Vec3 to = ear.subtract(at);
        if (to.lengthSqr() < 1 || move.subtract(earMove).lengthSqr() < 1.4 * 1.4) {
            return 1;
        }
        double radial = move.subtract(earMove).dot(to.normalize());
        return (float) Mth.clamp(SOUND_SPEED / (SOUND_SPEED - radial), 0.7, 1.4);
    }

    private static void shot(String name, Vec3 at, Vec3 ear, float range, float volume) {
        SoundRouter.positional(name, SoundSource.NEUTRAL, at, volume * falloff(ear, at, range), 1f, 0);
    }

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (mc.level == null || p == null) {
            LAYERS.clear();
            MEMORY.clear();
            aboard = -1;
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        clock++;
        LAYERS.values().removeIf(Layer::isStopped);
        Vec3 ear = mc.gameRenderer.getMainCamera().getPosition();
        Entity ride = p.getRootVehicle() == p ? null : p.getRootVehicle();
        Vec3 earMove = ride == null ? Vec3.ZERO : ride.position().subtract(ride.xo, ride.yo, ride.zo);
        MesaTrainCarEntity train = null;
        MonorailCarEntity mono = null;
        for (Entity e : mc.level.entitiesForRendering()) {
            double d2 = e.position().distanceToSqr(ear);
            if (d2 > 400 * 400) {
                continue;
            }
            if (e instanceof MilVehicleEntity v) {
                military(mc, v, ear, earMove, ride == v);
            } else if (e instanceof VehicleEntity v) {
                civil(mc, v, ear, earMove);
            } else if (e instanceof MesaTrainCarEntity c && (train == null || d2 < train.position().distanceToSqr(ear))) {
                train = c;
            } else if (e instanceof MonorailCarEntity c && (mono == null || d2 < mono.position().distanceToSqr(ear))) {
                mono = c;
            }
        }
        if (train != null) {
            train(mc, train, ear);
        }
        if (mono != null) {
            monorail(mono, ear);
        }
        canopy(p, ride);
        if (clock % 100 == 0) {
            MEMORY.values().removeIf(m -> clock - m.seen > 100);
        }
    }

    // ------------------------------------------------------------------ véhicules militaires
    private static boolean running(MilVehicleEntity v) {
        boolean player = v.getControllingPassenger() instanceof net.minecraft.world.entity.player.Player;
        boolean moving = Math.abs(v.speed()) > 0.03f || !v.onGround() && (v.type().heli() || v.type().plane());
        return v.type().heli() ? v.rotor() > 0.05f && (player || moving) : player || v.getControllingPassenger() != null && moving;
    }

    private static float range(MilVehicleEntity v) {
        return v.type().jet() ? 340 : v.type().plane() ? 260 : v.type().heli() ? 230 : v.type().submarine() ? 45
                : v.type().naval() ? 240 : v.type().tracked() ? 130 : 90;
    }

    private static void military(Minecraft mc, MilVehicleEntity v, Vec3 ear, Vec3 earMove, boolean own) {
        MilType t = v.type();
        Memory m = MEMORY.computeIfAbsent(v.getId(), i -> new Memory());
        m.seen = clock;
        Vec3 at = v.position().add(0, 1.5, 0);
        Vec3 move = v.position().subtract(v.xo, v.yo, v.zo);
        String bank = "vehicle." + t.id;
        float speed = v.speed(), sp = Math.min(1, Math.abs(speed) / Math.max(0.01f, t.maxSpeed()));
        float range = range(v), fall = falloff(ear, at, range), dop = doppler(ear, earMove, at, move);
        boolean running = running(v) && !v.isRemoved();
        if (running) {
            float rpm = t.heli() ? v.rotor() * 0.8f + sp * 0.2f : t.plane() ? v.rotor() * 0.45f + sp * 0.55f : sp;
            float loud = t.submarine() ? 0.35f + sp * 0.4f : t.health >= 400 || t.plane() || t.heli() ? 1f : 0.75f;
            engine(v.getId(), bank, at, loud * fall, rpm, dop);
            if (t.tracked()) {
                drive(v.getId() + "/tracks", bank + ".tracks", at, smooth(sp, 0.02f, 0.5f) * fall, (0.85f + sp * 0.3f) * dop);
            }
            if (t.jet() && v.is(MilVehicleEntity.AFTERBURNER)) {
                drive(v.getId() + "/ab", bank + ".afterburner", at, falloff(ear, at, 420), dop);
            }
            if (t.heli() && v.rotor() > 0.5f) {
                int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, v.getBlockX(), v.getBlockZ());
                float low = 1 - Mth.clamp((float) (v.getY() - ground) / 15f, 0, 1);
                drive(v.getId() + "/wash", "air.ground_wash", new Vec3(v.getX(), ground, v.getZ()), low * v.rotor() * falloff(ear, at, 70), 1);
            }
        }
        float turret = v.turret(1);
        if (m.known) {
            if (t.tracked() && t.geo().turret() != null && Math.abs(Mth.wrapDegrees(turret - m.turret)) > 0.35f) {
                drive(v.getId() + "/turret", bank + ".turret", at, 0.7f * falloff(ear, at, 40), 1);
            }
            // démarrage des réacteurs et des moteurs à hélices
            if (t.plane() && v.rotor() > 0.005f && v.rotor() < 0.2f && m.boom != -1 && running) {
                shot(bank + ".start", at, ear, range, 0.9f);
                m.boom = -1;
            } else if (m.boom == -1 && v.rotor() <= 0.005f) {
                m.boom = 0;
            }
            if (t.chassis == MilType.Chassis.WHEELS) {
                if (Math.abs(m.speed) > 0.035f && Math.abs(speed) <= 0.035f) {
                    shot(bank + ".airbrake", at, ear, 45, 0.8f);
                }
                if (speed < -0.02f && clock % 14 == 0) {
                    shot(bank + ".backup", at, ear, 50, 0.7f);
                }
            }
            if (own && t.plane()) {
                if (m.gearUp != v.is(MilVehicleEntity.GEAR_UP)) {
                    shot("air.gear", at, ear, 60, 0.9f);
                }
                // décrochage : en l'air, sous la vitesse de portance
                if (v.seatOf(mc.player) == 0 && !v.onGround() && speed < t.maxSpeed() * 0.48f && clock % 20 == 0) {
                    SoundRouter.positional("air.stall", SoundSource.PLAYERS, mc.player.getEyePosition(), 0.6f, 1, 0);
                }
            }
            // passage supersonique d'un avion : silence relatif puis double bang au plus près
            float dist = (float) ear.distanceTo(at);
            if (!own && t.jet() && m.distance >= 0 && dist > m.distance && m.boom > 0 && speed >= Math.min(t.maxSpeed() * 0.9f, 3.7f)
                    && dist < 140) {
                SoundRouter.positional("air.double_boom", SoundSource.NEUTRAL, at, 1f - dist / 200f, 1, (int) (dist / 17f));
                m.boom = -200;
            }
            if (!own && t.jet() && m.boom >= 0) {
                m.boom = m.distance >= 0 && dist < m.distance ? 1 : m.boom;
            } else if (t.jet() && m.boom < -1) {
                m.boom++;
            }
            m.distance = dist;
        }
        // coque : clapot des vedettes rapides, grincements des sous-marins en plongée
        if (t.naval() && !t.submarine() && t.id.startsWith("mercenary") && sp > 0.45f && mc.level.random.nextInt(14) == 0) {
            shot("naval.hull_slap", at, ear, 70, sp);
        }
        if (t.submarine()) {
            boolean diving = move.y < -0.02;                            // début de plongée : purge des ballasts
            if (diving && !m.diving && m.known) {
                shot("naval.ballast", at, ear, 70, 1f);
            }
            m.diving = diving;
        }
        if (t.submarine() && v.isUnderWater() && ear.distanceToSqr(at) < 40 * 40 && mc.level.random.nextInt(220) == 0) {
            SoundRouter.positional("naval.hull_creak", SoundSource.NEUTRAL, at, 0.7f, 0.85f + mc.level.random.nextFloat() * 0.3f, 0);
        }
        m.speed = speed;
        m.turret = turret;
        m.gearUp = v.is(MilVehicleEntity.GEAR_UP);
        m.known = true;
    }

    /** Ouverture / fermeture de la verrière quand on monte dans un avion de chasse ou qu'on en descend. */
    private static void canopy(LocalPlayer p, Entity ride) {
        int now = ride instanceof MilVehicleEntity v && v.type().jet() ? ride.getId() : -1;
        if (now != aboard) {
            aboard = now;
            SoundRouter.positional("air.canopy", SoundSource.PLAYERS, p.getEyePosition(), 0.5f, 1, 0);
        }
    }

    // ------------------------------------------------------------------ véhicules civils
    private static void civil(Minecraft mc, VehicleEntity v, Vec3 ear, Vec3 earMove) {
        Memory m = MEMORY.computeIfAbsent(v.getId(), i -> new Memory());
        m.seen = clock;
        Vec3 at = v.position().add(0, 0.8, 0);
        float speed = v.speed(), sp = Mth.clamp(Math.abs(speed) / v.type().maxSpeed, 0, 1);
        String bank = "vehicle." + v.type().id;
        boolean heavy = v.type() == VehicleEntity.Type.BUS || v.type() == VehicleEntity.Type.FPT || v.type() == VehicleEntity.Type.EPA
                || v.type() == VehicleEntity.Type.ARMORED_TRUCK;
        if (v.getControllingPassenger() != null && !v.isRemoved()) {
            boolean electric = v instanceof fr.modeminecraft.entity.ElectricCarEntity;
            float loud = electric ? (sp < 0.03f ? 0.03f : 0.15f + sp * 0.35f) : heavy ? 0.85f : 0.65f;
            float fall = falloff(ear, at, heavy ? 80 : electric ? 35 : 60);
            engine(v.getId(), bank, at, loud * fall, sp, doppler(ear, earMove, at, v.position().subtract(v.xo, v.yo, v.zo)));
            if (electric && Math.abs(speed) > 0.02f && Math.abs(speed) < 0.35f && clock % 24 == 0) {   // avertisseur piéton
                mc.level.playLocalSound(at.x, at.y, at.z, fr.modeminecraft.registry.ModSounds.EV_AVAS.get(), SoundSource.NEUTRAL, 0.5f, 1f, false);
            }
        }
        // crissement des pneus : virage serré ou coup de frein à vive allure
        boolean skid = sp > 0.6f && (Math.abs(v.steering()) > 0.7f || m.known && Math.abs(m.speed) - Math.abs(speed) > 0.025f);
        if (skid && v.onGround()) {
            var ground = mc.level.getBlockState(v.blockPosition().below());
            boolean loose = ground.is(net.minecraft.tags.BlockTags.DIRT) || ground.is(net.minecraft.tags.BlockTags.SAND)
                    || ground.is(net.minecraft.world.level.block.Blocks.GRAVEL) || ground.is(net.minecraft.tags.BlockTags.SNOW);
            drive(v.getId() + "/skid", loose ? "tire.gravel_crunch" : "tire.screech_drift", v.position(), 0.7f * falloff(ear, at, 60), 1);
        }
        if (m.known && heavy) {
            if (Math.abs(m.speed) > 0.035f && Math.abs(speed) <= 0.035f) {
                shot(bank + ".airbrake", at, ear, 40, 0.7f);
            }
            if (speed < -0.02f && clock % 14 == 0) {
                shot(bank + ".backup", at, ear, 45, 0.7f);
            }
        }
        m.speed = speed;
        m.known = true;
    }

    // ------------------------------------------------------------------ trains
    private static void train(Minecraft mc, MesaTrainCarEntity c, Vec3 ear) {
        Memory m = MEMORY.computeIfAbsent(c.getId(), i -> new Memory());
        m.seen = clock;
        float speed = Math.abs(c.trainSpeed()), sp = Math.min(1, speed / 0.6f);
        Vec3 at = c.position().add(0, 0.5, 0);
        drive("train/rails", "train.rails", at, smooth(sp, 0.02f, 0.4f) * falloff(ear, at, 110), 0.75f + sp * 0.45f);
        // freinage en gare : crissement quand la vitesse passe sous le seuil en ralentissant
        if (m.known && m.speed >= 0.16f && speed < 0.16f) {
            shot("train.brake", at, ear, 90, 1f);
        }
        m.speed = speed;
        m.known = true;
    }

    private static void monorail(MonorailCarEntity c, Vec3 ear) {
        double time = c.time(0);
        float sp = (float) (MonorailLine.speed(time) / Math.max(0.01, MonorailLine.speed(MonorailLine.DWELL + MonorailLine.MOVE / 2.0)));
        Vec3 at = c.position().add(0, 1, 0);
        drive("monorail", "train.monorail", at, smooth(sp, 0.02f, 0.3f) * falloff(ear, at, 60), 0.85f + sp * 0.3f);
        boolean open = MonorailLine.doors(time) > 0.01f;
        if (open != chimeOpen) {
            chimeOpen = open;
            shot("train.chime", at, ear, 40, 0.9f);
        }
    }

    private EngineRigs() {}
}
