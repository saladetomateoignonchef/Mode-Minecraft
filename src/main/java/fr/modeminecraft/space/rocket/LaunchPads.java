package fr.modeminecraft.space.rocket;

import fr.modeminecraft.world.city.LaunchComplex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.ArrayList;
import java.util.List;

/** Les complexes de lancement du monde : origine, camp et palier atteint ; rétracte et remet les bras. */
public class LaunchPads extends SavedData {
    public static final class Pad {
        public final BlockPos origin;
        public final boolean soviet;
        public int stage;

        Pad(BlockPos origin, boolean soviet, int stage) {
            this.origin = origin;
            this.soviet = soviet;
            this.stage = stage;
        }

        /** Base de la fusée. */
        public BlockPos rocketBase() {
            return origin.offset(LaunchComplex.RX, LaunchComplex.RY, LaunchComplex.RZ);
        }
    }

    private final List<Pad> pads = new ArrayList<>();

    public static LaunchPads get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(LaunchPads::new, LaunchPads::load), "modeminecraft_launch_pads");
    }

    private static LaunchPads load(CompoundTag tag, HolderLookup.Provider registries) {
        LaunchPads data = new LaunchPads();
        for (Tag t : tag.getList("pads", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            data.pads.add(new Pad(BlockPos.of(c.getLong("origin")), c.getBoolean("soviet"), c.getInt("stage")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (Pad p : pads) {
            CompoundTag c = new CompoundTag();
            c.putLong("origin", p.origin.asLong());
            c.putBoolean("soviet", p.soviet);
            c.putInt("stage", p.stage);
            list.add(c);
        }
        tag.put("pads", list);
        return tag;
    }

    public List<Pad> all() {
        return pads;
    }

    public void put(BlockPos origin, boolean soviet, int stage) {
        for (Pad p : pads) {
            if (p.origin.equals(origin)) {
                p.stage = stage;
                setDirty();
                return;
            }
        }
        pads.add(new Pad(origin.immutable(), soviet, stage));
        setDirty();
    }

    /** Le complexe le plus proche de cette position (à l'horizontale), dans le rayon donné. */
    public Pad near(BlockPos pos, int radius) {
        Pad best = null;
        double d = (double) radius * radius;
        for (Pad p : pads) {
            BlockPos c = p.origin.offset(LaunchComplex.SIZE / 2, 0, LaunchComplex.SIZE / 2);
            double k = Math.pow(c.getX() - pos.getX(), 2) + Math.pow(c.getZ() - pos.getZ(), 2);
            if (k < d) {
                d = k;
                best = p;
            }
        }
        return best;
    }

    private static Pad at(ServerLevel level, BlockPos rocket) {
        for (Pad p : get(level).pads) {
            if (p.rocketBase().distSqr(rocket) < 9) {
                return p;
            }
        }
        return null;
    }

    public static void retractCrewArm(ServerLevel level, BlockPos rocket) {
        Pad p = at(level, rocket);
        if (p != null) {
            LaunchComplex.crewArm(level, p.origin, false);
        }
    }

    public static void retractFuelArms(ServerLevel level, BlockPos rocket) {
        Pad p = at(level, rocket);
        if (p != null) {
            LaunchComplex.fuelArms(level, p.origin, false);
        }
    }

    public static void restoreArms(ServerLevel level, BlockPos rocket) {
        Pad p = at(level, rocket);
        if (p != null) {
            LaunchComplex.crewArm(level, p.origin, true);
            LaunchComplex.fuelArms(level, p.origin, true);
        }
    }
}
