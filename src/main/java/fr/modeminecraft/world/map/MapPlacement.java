package fr.modeminecraft.world.map;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.modeminecraft.registry.ModStructures;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.List;
import java.util.Optional;

/**
 * Placement à positions fixes : les lieux d'un groupe de la carte (« cities », « outposts », « naval », « camps », « rural »).
 * Dérive de random_spread pour que la recherche de structures (/locate) les trouve. Les structures de la carte
 * refusent de se générer dans les autres mondes.
 */
public class MapPlacement extends RandomSpreadStructurePlacement {
    public static final MapCodec<MapPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("group").forGetter(p -> p.group)).apply(i, MapPlacement::new));
    private static final int CELL = 8;

    private final String group;

    public MapPlacement(String group) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0f, 0, Optional.empty(), CELL, CELL / 2, RandomSpreadType.LINEAR);
        this.group = group;
    }

    private List<MapPlan.Site> sites() {
        MapPlan plan = MapPlan.get();
        return switch (group) {
            case "outposts" -> plan.outposts;
            case "naval" -> plan.naval;
            default -> plan.camps;
        };
    }

    @Override
    public ChunkPos getPotentialStructureChunk(long seed, int x, int z) {
        int rx = Math.floorDiv(x, CELL), rz = Math.floorDiv(z, CELL);
        Iterable<ChunkPos> chunks = group.equals("rural") ? MapPlan.get().rural.keySet()
                : group.equals("cities") ? MapPlan.get().cities.stream().map(MapPlan.CitySite::center).toList()
                : sites().stream().map(MapPlan.Site::chunk).toList();
        for (ChunkPos c : chunks) {
            if (Math.floorDiv(c.x, CELL) == rx && Math.floorDiv(c.z, CELL) == rz) {
                return c;
            }
        }
        return new ChunkPos(rx * CELL, rz * CELL);
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        if (group.equals("rural")) {
            return MapPlan.get().rural(new ChunkPos(x, z)) != null;
        }
        if (!group.equals("cities")) {
            if (group.equals("naval")) {                        // le porte-avions 1:1 a aussi un départ à sa poupe et à son étrave
                for (int k : new int[]{-1, 1}) {
                    MapPlan.Site s = MapPlan.siteAt(sites(), new ChunkPos(x - k * fr.modeminecraft.world.city.NavalStructure.CARRIER_SPLIT, z));
                    if (s != null && s.kind().equals("carrier")) {
                        return true;
                    }
                }
            }
            return MapPlan.siteAt(sites(), new ChunkPos(x, z)) != null;
        }
        return MapPlan.get().cities.stream().anyMatch(c -> district(c.center(), x, z) != null);
    }

    /** Si ce chunk est le départ d'un district de la ville centrée en `center` : {i, j}, sinon null. */
    public static int[] district(ChunkPos center, int x, int z) {
        int ox = x - center.x, oz = z - center.z;
        if (ox % MapPlan.DISTRICT != 0 || oz % MapPlan.DISTRICT != 0 || Math.abs(ox) > MapPlan.DISTRICT || Math.abs(oz) > MapPlan.DISTRICT) {
            return null;
        }
        return new int[]{ox / MapPlan.DISTRICT, oz / MapPlan.DISTRICT};
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModStructures.MAP_PLACEMENT.get();
    }
}
