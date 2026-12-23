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

/** Une parcelle d'une ville (un chunk) : route, bâtiment, place... construite par {@link CityGen}. */
public class CityPiece extends StructurePiece {
    private final String variant, type;
    private final int dx, dz, rad, baseY;
    private final long seed;
    private final boolean map;

    /** Genre de parcelle (« hospital », « cis »...). */
    public String plotType() {
        return type;
    }

    public CityPiece(BoundingBox box, String variant, String type, int dx, int dz, int rad, int baseY, long seed, boolean map) {
        super(ModStructures.CITY_PIECE.get(), 0, box);
        this.variant = variant;
        this.type = type;
        this.dx = dx;
        this.dz = dz;
        this.rad = rad;
        this.baseY = baseY;
        this.seed = seed;
        this.map = map;
    }

    public CityPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModStructures.CITY_PIECE.get(), tag);
        variant = tag.getString("Variant");
        type = tag.getString("Type");
        dx = tag.getInt("Dx");
        dz = tag.getInt("Dz");
        rad = tag.getInt("Rad");
        baseY = tag.getInt("BaseY");
        seed = tag.getLong("Seed");
        map = tag.getBoolean("Map");
    }

    static final String UNDERGROUND = "m_underground";

    /** Chunk (relatif à la ville) du coin du complexe de commandement : celui du bunker du Général. */
    static int[] complexAnchor(String variant) {
        return fr.modeminecraft.scenario.ScenarioSites.Site.GENERAL_BUNKER.anchor(
                variant.equals("soviet") ? fr.modeminecraft.scenario.Side.SOVIET : fr.modeminecraft.scenario.Side.US, true);
    }

    public String variant() {
        return variant;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("Variant", variant);
        tag.putString("Type", type);
        tag.putInt("Dx", dx);
        tag.putInt("Dz", dz);
        tag.putInt("Rad", rad);
        tag.putInt("BaseY", baseY);
        tag.putLong("Seed", seed);
        tag.putBoolean("Map", map);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                            BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        if (type.equals(UNDERGROUND)) {
            int[] a = complexAnchor(variant);
            B under = new B(level, chunkBox, getBoundingBox().minX() - (dx - a[0]) * 16, baseY, getBoundingBox().minZ() - (dz - a[1]) * 16,
                    RandomSource.create(seed ^ type.hashCode()), generator.getSeaLevel());
            CommandBunker.underground(under, variant.equals("soviet"));
            return;
        }
        CityLayout layout = new CityLayout(variant, rad, seed, map);
        CityLayout.Plot plot = layout.plot(dx, dz);
        if (plot == null) {
            return;
        }
        BoundingBox box = getBoundingBox();
        // origine du bâtiment (chunk d'ancrage pour les bâtiments sur plusieurs chunks)
        int ox = box.minX() - (dx - plot.ax()) * 16, oz = box.minZ() - (dz - plot.az()) * 16;
        RandomSource r = RandomSource.create(seed ^ (plot.ax() * 4987142L) ^ (plot.az() * 5947611L) ^ type.hashCode());
        B b = new B(level, chunkBox, ox, baseY, oz, r, generator.getSeaLevel());
        b.part(dx - plot.ax(), dz - plot.az(), plot.w() * 16, plot.h() * 16);
        CityGen.build(b, layout, plot, variant, dx, dz, rad);
        String kind = plot.type();
        if (!kind.equals("m_ghost")) {                                      // la mangrove hantée reste sombre et délabrée
            InteriorLights.apply(b, box.minY(), box.maxY());                // aucun intérieur sombre : pas de monstres vanilla
        }
        if (!kind.equals("car_park")) {                                    // ni appuis ni volets sur un parking
            Facade.apply(b, box.minX(), box.minZ(), box.minY(), box.maxY(),
                    kind.startsWith("barracks") || kind.equals("radar") || kind.startsWith("base") || kind.startsWith("command"),
                    variant.equals("soviet"));
        }
        // capitale stalinienne : métro luxueux sous l'avenue centrale, quelle que soit la parcelle au-dessus
        if (map && variant.equals("soviet") && (Metro.onLine(dx, dz) || dz == 0 && dx == Metro.FIRST - 1)) {
            B under = new B(level, chunkBox, box.minX(), baseY, box.minZ(), r, generator.getSeaLevel());
            if (Metro.onLine(dx, dz)) {
                Metro.build(under, dx, true);
            } else {
                Metro.bunker(under);
            }
        }
        // tour de brouillage sur le toit du palais du dictateur, de la base secrète (radar) et de la station polaire
        if (dx == plot.ax() && dz == plot.az() && (plot.type().equals("palace") || plot.type().equals("radar") || plot.type().equals("dome"))) {
            jammer(new B(level, chunkBox, box.minX(), baseY, box.minZ(), r, generator.getSeaLevel()));
        }
        // haut-parleurs d'annonces : bases militaires, cité sous dictature (palais, avenues)
        if (dx == plot.ax() && dz == plot.az() && (plot.type().startsWith("barracks") || plot.type().equals("palace") || plot.type().equals("radar")
                || plot.type().equals("avenue") && layout.hash(dx, dz, 21) < 0.25)) {
            loudspeaker(new B(level, chunkBox, box.minX(), baseY, box.minZ(), r, generator.getSeaLevel()));
        }
        // un transformateur haute tension par quartier (blocs de 3 x 3 chunks), dans une ruelle contre un mur
        if (Math.floorMod(dx, 3) == 1 && Math.floorMod(dz, 3) == 1
                && !plot.type().equals("parking") && !plot.type().equals("mil_hangar")) {   // jamais au milieu des véhicules
            transformer(new B(level, chunkBox, box.minX(), baseY, box.minZ(), r, generator.getSeaLevel()));
        }
    }

    private static final int[][] SPOTS = {{1, 1}, {14, 1}, {1, 14}, {14, 14}, {7, 1}, {1, 7}, {14, 7}, {7, 14}, {4, 4}, {11, 11}, {4, 11}, {11, 4}};

    private static void jammer(B b) {
        for (int[] c : new int[][]{{8, 8}, {4, 4}, {11, 11}, {4, 11}, {11, 4}}) {
            for (int y = 80; y >= -2; y--) {
                var s = b.get(c[0], y, c[1]);
                if (s.isAir()) {
                    continue;
                }
                if (s.isFaceSturdy(b.level, b.pos(c[0], y, c[1]), net.minecraft.core.Direction.UP) && b.get(c[0], y + 1, c[1]).isAir()
                        && b.get(c[0], y + 2, c[1]).isAir()) {
                    b.set(c[0], y + 1, c[1], fr.modeminecraft.registry.ModBlocks.JAMMER_TOWER.get().defaultBlockState());
                    return;
                }
                break;
            }
        }
    }

    /** Haut-parleur sur un mât, posé sur le point le plus haut d'un emplacement libre de la parcelle. */
    private static void loudspeaker(B b) {
        for (int[] c : new int[][]{{2, 2}, {13, 2}, {2, 13}, {13, 13}, {8, 8}}) {
            for (int y = 60; y >= -1; y--) {
                var s = b.get(c[0], y, c[1]);
                if (s.isAir()) {
                    continue;
                }
                if (s.isFaceSturdy(b.level, b.pos(c[0], y, c[1]), net.minecraft.core.Direction.UP) && b.get(c[0], y + 1, c[1]).isAir()) {
                    b.set(c[0], y + 1, c[1], net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState());
                    b.set(c[0], y + 2, c[1], net.minecraft.world.level.block.Blocks.IRON_BARS.defaultBlockState());
                    b.set(c[0], y + 3, c[1], fr.modeminecraft.registry.ModBlocks.AMBIENT_SPEAKER.get().defaultBlockState()
                            .setValue(fr.modeminecraft.block.city.AmbientSpeakerBlock.KIND, fr.modeminecraft.block.city.AmbientSpeakerBlock.Kind.LOUDSPEAKER)
                            .setValue(fr.modeminecraft.block.city.AmbientSpeakerBlock.FACING, net.minecraft.core.Direction.from2DDataValue(c[0] + c[1])));
                    return;
                }
                break;
            }
        }
    }

    private static void transformer(B b) {
        int[] best = null;
        net.minecraft.core.Direction bestFacing = net.minecraft.core.Direction.NORTH;
        int bestScore = 0;
        for (int[] c : SPOTS) {
            for (int y = -3; y <= 10; y++) {
                int x = c[0], z = c[1];
                if (!b.get(x, y, z).isAir() || !b.get(x, y + 1, z).isAir()
                        || !b.get(x, y - 1, z).isFaceSturdy(b.level, b.pos(x, y - 1, z), net.minecraft.core.Direction.UP)) {
                    continue;
                }
                boolean open = true;
                for (int k = 2; k <= 7 && open; k++) {
                    open = b.get(x, y + k, z).isAir();
                }
                net.minecraft.core.Direction facing = null;
                for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
                    if (b.get(x + d.getStepX(), y, z + d.getStepZ()).isSolid()) {
                        facing = d.getOpposite();                // dos au mur
                        break;
                    }
                }
                int score = (open ? 2 : 0) + (facing != null ? 1 : 0);
                if (score > bestScore) {
                    bestScore = score;
                    best = new int[]{x, y, z};
                    bestFacing = facing != null ? facing : net.minecraft.core.Direction.NORTH;
                }
                break;
            }
            if (bestScore == 3) {
                break;
            }
        }
        if (best != null && bestScore >= 2) {
            b.set(best[0], best[1], best[2], fr.modeminecraft.registry.ModBlocks.HIGH_VOLTAGE_TRANSFORMER.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, bestFacing));
        }
    }
}
