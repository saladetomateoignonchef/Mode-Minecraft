package fr.modeminecraft.world.city;

import fr.modeminecraft.world.map.MapChunkGenerator;
import fr.modeminecraft.world.map.MapPlan;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import fr.modeminecraft.registry.ModStructures;
import fr.modeminecraft.world.road.RoadNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * Sites militaires isolés, hors des villes (3 x 3 chunks) : silo nucléaire et bunker de chaque camp, laboratoire secret.
 * Le genre ({@code kind}) fixe le plan et le camp : « silo_us », « silo_soviet », « bunker_us », « bunker_soviet »,
 * « secret_lab ». Aucun n'est posé sur l'eau, en terrain trop pentu, près d'une ville ou en travers d'une route.
 */
public class OutpostStructure extends Structure {
    public static final MapCodec<OutpostStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(settingsCodec(i),
            Codec.STRING.fieldOf("kind").forGetter(s -> s.kind),
            Codec.BOOL.optionalFieldOf("map", false).forGetter(s -> s.map)).apply(i, OutpostStructure::new));
    public static final int SIZE = 48, DEPTH = 34;

    private final String kind;
    /** Lieu à position fixe de la carte dessinée. */
    private final boolean map;

    public OutpostStructure(StructureSettings settings, String kind, boolean map) {
        super(settings);
        this.kind = kind;
        this.map = map;
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.OUTPOST.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        ChunkPos cp = ctx.chunkPos();
        int cx = cp.getMiddleBlockX(), cz = cp.getMiddleBlockZ();
        var gen = ctx.chunkGenerator();
        if (map) {
            MapPlan.Site site = gen instanceof MapChunkGenerator ? MapPlan.siteAt(MapPlan.get().outposts, cp) : null;
            return site == null || !site.kind().equals(kind) ? Optional.empty() : stub(ctx, cx, site.y() + 1, cz);
        }
        int half = kind.startsWith("silo") ? 20 : 12;
        int min = Integer.MAX_VALUE, max = Integer.MIN_VALUE;
        for (int dx = -half; dx <= half; dx += half / 2) {
            for (int dz = -half; dz <= half; dz += half / 2) {
                int floor = gen.getFirstOccupiedHeight(cx + dx, cz + dz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
                int surf = gen.getFirstOccupiedHeight(cx + dx, cz + dz, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
                if (surf > floor + 1 || floor <= gen.getSeaLevel()) {
                    return Optional.empty();                               // eau
                }
                min = Math.min(min, floor);
                max = Math.max(max, floor);
            }
        }
        if (max - min > (kind.startsWith("silo") ? 8 : 10)) {
            return Optional.empty();                                       // trop pentu
        }
        // niveau de marche : au-dessus du sol au centre
        int baseY = gen.getFirstOccupiedHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState()) + 1;
        if (baseY - DEPTH <= ctx.heightAccessor().getMinBuildHeight()) {
            return Optional.empty();
        }
        var env = new CityPlanner.Env(ctx.seed(), gen, ctx.randomState(), ctx.heightAccessor(), ctx.registryAccess());
        if (CityPlanner.cityAt(env, cx, cz, 80) != null || crossesRoad(env, cp, cx, cz)) {
            return Optional.empty();
        }
        return stub(ctx, cx, baseY, cz);
    }

    private Optional<GenerationStub> stub(GenerationContext ctx, int cx, int baseY, int cz) {
        long seed = ctx.random().nextLong();
        int ox = cx - SIZE / 2, oz = cz - SIZE / 2;
        int wide = map && kind.equals("secret_lab") ? 40 : 0;                // laboratoire agrandi vers l'est
        return Optional.of(new GenerationStub(new BlockPos(cx, baseY, cz), b ->
                b.addPiece(new OutpostPiece(new BoundingBox(ox, baseY - DEPTH, oz, ox + SIZE - 1 + wide, baseY + 24, oz + SIZE - 1),
                        kind, ox, baseY, oz, seed))));
    }

    private static boolean crossesRoad(CityPlanner.Env env, ChunkPos cp, int cx, int cz) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                for (RoadNetwork.Path p : RoadNetwork.pathsNear(env, new ChunkPos(cp.x + i, cp.z + j))) {
                    for (int k = 0; k < p.size(); k += 6) {
                        if (Math.abs(p.xs()[k] - cx) < 28 && Math.abs(p.zs()[k] - cz) < 28) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }
}
