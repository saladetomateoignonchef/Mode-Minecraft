package fr.modeminecraft.audio;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.network.SoundBankPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Accès aux banques sonores (tools/generate_audio.py). Les événements (une banque par arme et par véhicule) ne sont pas
 * enregistrés un par un : ils sont désignés par leur nom dans sounds.json.
 */
public final class Audio {
    private static final Map<String, SoundEvent> EVENTS = new ConcurrentHashMap<>();
    /** Portée maximale d'un son lointain (blocs). */
    public static final float MAX_RANGE = 420;

    public static SoundEvent event(String name) {
        return EVENTS.computeIfAbsent(name, n -> SoundEvent.createVariableRangeEvent(ModeMinecraft.id(n)));
    }

    /** Son proche ordinaire (manipulations, mécanique) : positionnel, porté 16 blocs x volume. */
    public static void play(Level level, double x, double y, double z, String name, SoundSource source, float volume, float pitch) {
        level.playSound(null, x, y, z, event(name), source, volume, pitch);
    }

    public static void play(Level level, BlockPos pos, String name, SoundSource source, float volume, float pitch) {
        play(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, name, source, volume, pitch);
    }

    /**
     * Détonation à trois couches (proche, moyenne, lointaine) : chaque joueur entend la couche qui correspond à sa
     * distance, avec le retard de propagation. La banque est « nom » + _close, _mid ou _far.
     */
    public static void layered(Level level, Vec3 pos, String bank, float range, float volume, float pitch, int sourceId) {
        send(level, pos, new SoundBankPayload(bank, pos.x, pos.y, pos.z, volume, pitch, range, sourceId, true), range);
    }

    /** Un seul son, mais audible jusqu'à « range » blocs (corne de brume, tir silencieux, double bang...). */
    public static void far(Level level, Vec3 pos, String name, float range, float volume, float pitch, int sourceId) {
        send(level, pos, new SoundBankPayload(name, pos.x, pos.y, pos.z, volume, pitch, range, sourceId, false), range);
    }

    private static void send(Level level, Vec3 pos, SoundBankPayload payload, float range) {
        if (level instanceof ServerLevel server) {
            for (ServerPlayer p : server.players()) {
                if (p.position().distanceToSqr(pos) <= (double) range * range) {
                    PacketDistributor.sendToPlayer(p, payload);
                }
            }
        }
    }

    private Audio() {}
}
