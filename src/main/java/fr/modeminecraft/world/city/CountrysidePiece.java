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

/** Construction d'un lieu de campagne, chunk par chunk (même hasard dans tous les chunks). */
public class CountrysidePiece extends StructurePiece {
    private final String kind;
    private final int ox, oy, oz, size, rot;
    private final long seed;

    public CountrysidePiece(BoundingBox box, String kind, int ox, int oy, int oz, int size, int rot, long seed) {
        super(ModStructures.COUNTRYSIDE_PIECE.get(), 0, box);
        this.kind = kind;
        this.ox = ox;
        this.oy = oy;
        this.oz = oz;
        this.size = size;
        this.rot = rot;
        this.seed = seed;
    }

    public CountrysidePiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.COUNTRYSIDE_PIECE.get(), tag);
        kind = tag.getString("Kind");
        ox = tag.getInt("OX");
        oy = tag.getInt("OY");
        oz = tag.getInt("OZ");
        size = tag.getInt("Size");
        rot = tag.getInt("Rot");
        seed = tag.getLong("Seed");
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Kind", kind);
        tag.putInt("OX", ox);
        tag.putInt("OY", oy);
        tag.putInt("OZ", oz);
        tag.putInt("Size", size);
        tag.putInt("Rot", rot);
        tag.putLong("Seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        B b = new B(level, chunkBox, ox, oy, oz, RandomSource.create(seed), generator.getSeaLevel());
        if (kind.equals("great_war")) {
            GreatWar.build(b);
        } else if (!BiomeSites.build(b, kind) && !WildSites.build(b, kind, rot) && !Landmarks.build(b, kind, size, rot)) {
            new Countryside(b, size, rot).build(kind);
        }
    }
}
