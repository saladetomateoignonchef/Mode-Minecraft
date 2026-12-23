package fr.modeminecraft.world.map;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.List;
import java.util.stream.Stream;

/** Biomes de la carte dessinée : la liste vient du type de monde, leur emplacement de la carte. */
public class MapBiomeSource extends BiomeSource {
    public static final MapCodec<MapBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.listOf().fieldOf("biomes").forGetter(s -> s.biomes)).apply(i, MapBiomeSource::new));

    private final List<Holder<Biome>> biomes;

    public MapBiomeSource(List<Holder<Biome>> biomes) {
        this.biomes = biomes;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return biomes.stream();
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return byIndex()[MapPlan.get().biome(QuartPos.toBlock(x) + 2, QuartPos.toBlock(z) + 2)];
    }

    private volatile Holder<Biome>[] byIndex;

    /** Le biome de ce nom s'il fait partie du monde (les mondes anciens n'ont pas les biomes ajoutés depuis). */
    private Holder<Biome> find(String name, Holder<Biome> fallback) {
        return biomes.stream().filter(b -> b.unwrapKey().map(k -> k.location().getPath().equals(name)).orElse(false))
                .findFirst().orElse(fallback);
    }

    /** Biomes dans l'ordre des numéros de la carte, retrouvés par leur nom (absent de la liste : le premier). */
    @SuppressWarnings("unchecked")
    private Holder<Biome>[] byIndex() {
        Holder<Biome>[] got = byIndex;
        if (got == null) {
            List<String> names = MapPlan.get().biomeNames;
            got = new Holder[names.size()];
            for (int i = 0; i < got.length; i++) {
                got[i] = find(names.get(i), find(names.get(i).equals("haunted_mangrove") ? "mangrove_swamp" : "plains", biomes.get(0)));
            }
            byIndex = got;
        }
        return got;
    }
}
