package fr.modeminecraft.world.city;

import com.mojang.serialization.MapCodec;
import fr.modeminecraft.registry.ModStructures;
import fr.modeminecraft.world.map.MapChunkGenerator;
import fr.modeminecraft.world.map.MapPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/** Campagne et lieux isolés de la carte dessinée (fermes, hameaux, front, grand nord...), à position fixe. */
public class CountrysideStructure extends Structure {
    public static final MapCodec<CountrysideStructure> CODEC = simpleCodec(CountrysideStructure::new);

    public CountrysideStructure(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.COUNTRYSIDE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        MapPlan.Rural r = ctx.chunkGenerator() instanceof MapChunkGenerator ? MapPlan.get().rural(ctx.chunkPos()) : null;
        if (r == null) {
            return Optional.empty();
        }
        long seed = ctx.random().nextLong();
        return Optional.of(new GenerationStub(new BlockPos(r.x() + r.size() / 2, r.y(), r.z() + r.size() / 2), b -> b.addPiece(
                new CountrysidePiece(new BoundingBox(r.x() - 1, r.y() - 34, r.z() - 1, r.x() + r.size(), r.y() + 48, r.z() + r.size()),
                        r.kind(), r.x(), r.y() + 1, r.z(), r.size(), r.rot(), seed))));
    }
}
