package fr.modeminecraft.world.moon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Traces durables d'un monde : empreintes de bottes (ni vent ni pluie pour les effacer) et balises radio. */
public class MoonData extends SavedData {
    private static final int MAX_PRINTS = 16000;

    public record Print(float x, float y, float z, byte yaw, boolean left) {}

    private final ArrayDeque<Print> prints = new ArrayDeque<>();
    private final Set<BlockPos> beacons = new LinkedHashSet<>();

    public static MoonData get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(MoonData::new, MoonData::load), "modeminecraft_moon");
    }

    private static MoonData load(CompoundTag tag, HolderLookup.Provider registries) {
        MoonData data = new MoonData();
        int[] p = tag.getIntArray("prints");
        for (int i = 0; i + 4 < p.length; i += 5) {
            data.prints.add(new Print(Float.intBitsToFloat(p[i]), Float.intBitsToFloat(p[i + 1]), Float.intBitsToFloat(p[i + 2]),
                    (byte) p[i + 3], p[i + 4] != 0));
        }
        for (long b : tag.getLongArray("beacons")) {
            data.beacons.add(BlockPos.of(b));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        int[] p = new int[prints.size() * 5];
        int i = 0;
        for (Print print : prints) {
            p[i++] = Float.floatToIntBits(print.x());
            p[i++] = Float.floatToIntBits(print.y());
            p[i++] = Float.floatToIntBits(print.z());
            p[i++] = print.yaw();
            p[i++] = print.left() ? 1 : 0;
        }
        tag.putIntArray("prints", p);
        tag.putLongArray("beacons", beacons.stream().mapToLong(BlockPos::asLong).toArray());
        return tag;
    }

    public void addPrint(ServerLevel level, Print print) {
        prints.add(print);
        while (prints.size() > MAX_PRINTS) {
            prints.poll();
        }
        setDirty();
        PacketDistributor.sendToPlayersInDimension(level, new MoonSyncPayload(false, List.of(), List.of(print)));
    }

    public void setBeacon(ServerLevel level, BlockPos pos, boolean present) {
        if (present ? beacons.add(pos.immutable()) : beacons.remove(pos)) {
            setDirty();
            PacketDistributor.sendToPlayersInDimension(level, snapshot());
        }
    }

    public MoonSyncPayload snapshot() {
        return new MoonSyncPayload(true, new ArrayList<>(beacons), new ArrayList<>(prints));
    }
}
