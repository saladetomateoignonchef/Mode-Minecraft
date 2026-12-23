package fr.modeminecraft.world.city;

import fr.modeminecraft.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** Construction d'un site militaire isolé, chunk par chunk (même hasard dans tous les chunks). */
public class OutpostPiece extends StructurePiece {
    private final String kind;
    private final int ox, oy, oz;
    private final long seed;

    public OutpostPiece(BoundingBox box, String kind, int ox, int oy, int oz, long seed) {
        super(ModStructures.OUTPOST_PIECE.get(), 0, box);
        this.kind = kind;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.seed = seed;
    }

    public OutpostPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.OUTPOST_PIECE.get(), tag);
        kind = tag.getString("Kind");
        ox = tag.getInt("OX");
        oy = tag.getInt("OY");
        oz = tag.getInt("OZ");
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Kind", kind);
        tag.putInt("OX", ox);
        tag.putInt("OY", oy);
        tag.putInt("OZ", oz);
        tag.putLong("Seed", seed);
    }

    public String kind() {
        return kind;
    }

    /** Position dans le monde d'un point du plan. */
    public BlockPos world(int[] local) {
        return new BlockPos(ox + local[0], oy + local[1], oz + local[2]);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        B b = new B(level, chunkBox, ox, oy, oz, RandomSource.create(seed), generator.getSeaLevel());
        boolean soviet = kind.endsWith("soviet");
        if (kind.startsWith("silo")) {
            OutpostBuildings.silo(b, soviet);
        } else if (kind.startsWith("bunker")) {
            OutpostBuildings.bunker(b, soviet);
        } else {
            OutpostBuildings.lab(b);
            if (generator instanceof fr.modeminecraft.world.map.MapChunkGenerator) {
                Landmarks.labWing(b);
            }
        }
    }
}
