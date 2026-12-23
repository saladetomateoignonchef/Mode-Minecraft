package fr.modeminecraft.world.map;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Densité du terrain dessiné : positive (plein) sous la surface de la carte, négative (vide ou eau) au-dessus. */
public record MapDensity() implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<MapDensity> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(new MapDensity()));

    @Override
    public double compute(FunctionContext context) {
        return Mth.clamp((MapPlan.get().surface(context.blockX(), context.blockZ()) - context.blockY()) / 4.0, -1, 1);
    }

    @Override
    public double minValue() {
        return -1;
    }

    @Override
    public double maxValue() {
        return 1;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
