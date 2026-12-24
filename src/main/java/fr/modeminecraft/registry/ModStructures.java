package fr.modeminecraft.registry;

import fr.modeminecraft.ModeMinecraft;
import fr.modeminecraft.world.city.CityPiece;
import fr.modeminecraft.world.city.CityStructure;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Structures du mod : les villes (une par famille de biome, variantes tirées au hasard). */
public final class ModStructures {
    public static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, ModeMinecraft.MODID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, ModeMinecraft.MODID);
    public static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, ModeMinecraft.MODID);

    public static final DeferredHolder<StructureType<?>, StructureType<CityStructure>> CITY = TYPES.register("city", () -> () -> CityStructure.CODEC);
    public static final DeferredHolder<StructureType<?>, StructureType<fr.modeminecraft.world.city.CampStructure>> CAMP =
            TYPES.register("camp", () -> () -> fr.modeminecraft.world.city.CampStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CAMP_PIECE = PIECES.register("camp_piece",
            () -> (StructurePieceType) fr.modeminecraft.world.city.CampPiece::new);
    /** Sites militaires isolés : silo nucléaire, bunker de commandement, laboratoire secret. */
    public static final DeferredHolder<StructureType<?>, StructureType<fr.modeminecraft.world.city.OutpostStructure>> OUTPOST =
            TYPES.register("outpost", () -> () -> fr.modeminecraft.world.city.OutpostStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> OUTPOST_PIECE = PIECES.register("outpost_piece",
            () -> (StructurePieceType) fr.modeminecraft.world.city.OutpostPiece::new);
    public static final net.minecraft.tags.TagKey<net.minecraft.world.level.levelgen.structure.Structure> OUTPOSTS =
            net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.STRUCTURE, ModeMinecraft.id("outposts"));
    /** Structures maritimes : plateforme offshore, porte-avions, base navale. */
    public static final DeferredHolder<StructureType<?>, StructureType<fr.modeminecraft.world.city.NavalStructure>> NAVAL =
            TYPES.register("naval", () -> () -> fr.modeminecraft.world.city.NavalStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> NAVAL_PIECE = PIECES.register("naval_piece",
            () -> (StructurePieceType) fr.modeminecraft.world.city.NavalPiece::new);
    /** Campagne de la carte « Guerre froide ». */
    public static final DeferredHolder<StructureType<?>, StructureType<fr.modeminecraft.world.city.CountrysideStructure>> COUNTRYSIDE =
            TYPES.register("countryside", () -> () -> fr.modeminecraft.world.city.CountrysideStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> COUNTRYSIDE_PIECE = PIECES.register("countryside_piece",
            () -> (StructurePieceType) fr.modeminecraft.world.city.CountrysidePiece::new);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> CITY_PIECE = PIECES.register("city_piece",
            () -> (StructurePieceType) CityPiece::new);

    /** Placement des villes en districts (mégapoles de plus de 17 chunks de côté). */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>,
            net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<fr.modeminecraft.world.city.CityPlacement>> CITY_PLACEMENT =
            PLACEMENTS.register("city_grid", () -> () -> fr.modeminecraft.world.city.CityPlacement.CODEC);

    /** Lieux à position fixe de la carte « Guerre froide ». */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<?>,
            net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType<fr.modeminecraft.world.map.MapPlacement>> MAP_PLACEMENT =
            PLACEMENTS.register("map_site", () -> () -> fr.modeminecraft.world.map.MapPlacement.CODEC);

    public static final DeferredRegister<net.minecraft.world.level.levelgen.feature.Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, ModeMinecraft.MODID);
    /** Routes entre les villes d'un même biome. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.road.RoadFeature> ROAD =
            FEATURES.register("road", fr.modeminecraft.world.road.RoadFeature::new);
    /** Voies ferrées entre les villes frontières du Mesa. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.rail.RailFeature> RAIL =
            FEATURES.register("rail", fr.modeminecraft.world.rail.RailFeature::new);
    /** Raccord progressif du relief autour des villes (anneau de 24 blocs). */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.road.CityBlendFeature> CITY_BLEND =
            FEATURES.register("city_blend", fr.modeminecraft.world.road.CityBlendFeature::new);

    /** Décors de nature (troncs creux, cairns, ruines, épaves...) posés hors des villes selon le biome. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.nature.NatureDecorFeature> NATURE_DECOR =
            FEATURES.register("nature_decor", fr.modeminecraft.world.nature.NatureDecorFeature::new);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.nature.OrganicTreeFeature> ORGANIC_TREE =
            FEATURES.register("organic_tree", fr.modeminecraft.world.nature.OrganicTreeFeature::new);
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.nature.GroundCoverFeature> GROUND_COVER =
            FEATURES.register("ground_cover", fr.modeminecraft.world.nature.GroundCoverFeature::new);

    /** Sources chaudes et geysers des biomes froids et montagneux. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.nature.HotSpringFeature> HOT_SPRING =
            FEATURES.register("hot_spring", fr.modeminecraft.world.nature.HotSpringFeature::new);
    /** Banquise fracturée et icebergs des océans froids. */
    public static final DeferredHolder<net.minecraft.world.level.levelgen.feature.Feature<?>, fr.modeminecraft.world.nature.IceFloeFeature> ICE_FLOE =
            FEATURES.register("ice_floe", fr.modeminecraft.world.nature.IceFloeFeature::new);

    private ModStructures() {}
}
