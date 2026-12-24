package fr.modeminecraft.lab;

import fr.modeminecraft.ModeMinecraft;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/** Laboratoire secret : blocs interactifs, matériaux de salle blanche, échantillons et tenue de chercheur. */
public final class LabRegistry {
    private LabRegistry() {}

    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModeMinecraft.MODID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModeMinecraft.MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ModeMinecraft.MODID);
    /** Tous les objets du laboratoire, dans l'ordre d'affichage (onglets créatifs). */
    public static final List<DeferredItem<? extends Item>> ALL = new ArrayList<>();

    // ------------------------------------------------------------------ matériaux de la salle blanche
    public static final DeferredBlock<Block> EPOXY_FLOOR = block("lab_epoxy_floor", p -> new Block(p), hard(MapColor.SNOW));
    public static final DeferredBlock<Block> WALL_PANEL = block("lab_wall_panel", p -> new Block(p), hard(MapColor.SNOW));
    public static final DeferredBlock<Block> WINDOW = block("lab_window",
            p -> new net.minecraft.world.level.block.TransparentBlock(p),
            hard(MapColor.NONE).noOcclusion().sound(SoundType.GLASS).isViewBlocking((s, l, pos) -> false)
                    .isSuffocating((s, l, pos) -> false));
    public static final DeferredBlock<Block> CEILING = block("lab_ceiling_panel", p -> new Block(p), hard(MapColor.QUARTZ));
    public static final DeferredBlock<Block> CEILING_LIGHT = block("lab_ceiling_light", LabBlocks.CeilingLight::new,
            hard(MapColor.SNOW).lightLevel(s -> switch (s.getValue(LabBlocks.LIGHT)) {
                case WHITE -> 15;
                case UV -> 11;
                case OFF -> 0;
            }));
    public static final DeferredBlock<Block> HEPA_VENT = block("lab_hepa_vent", LabBlocks.HepaVent::new, hard(MapColor.METAL));
    public static final DeferredBlock<Block> PIPES = block("lab_pipes", LabBlocks.Pipes::new, hard(MapColor.METAL).noOcclusion());

    // ------------------------------------------------------------------ objets interactifs
    public static final DeferredBlock<Block> BENCH = block("block_lab_bench", p -> new LabBlocks.Bench(p), furniture());
    public static final DeferredBlock<Block> BENCH_DRAWERS = block("block_lab_bench_drawers", LabBlocks.Drawers::new, furniture());
    public static final DeferredBlock<Block> MICROSCOPE = block("block_lab_microscope", LabBlocks.Microscope::new, furniture());
    public static final DeferredBlock<Block> GLASSWARE = block("block_lab_glassware_set", LabBlocks.Glassware::new,
            furniture().sound(SoundType.GLASS));
    public static final DeferredBlock<Block> FUME_HOOD = block("block_lab_fume_hood", LabBlocks.FumeHood::new, furniture());
    public static final DeferredBlock<Block> CENTRIFUGE = block("block_lab_centrifuge", LabBlocks.Centrifuge::new, furniture());
    public static final DeferredBlock<Block> LAPTOP = block("block_lab_laptop", LabBlocks.Laptop::new, furniture());
    public static final DeferredBlock<Block> WALL_MONITOR = block("block_lab_wall_monitor", LabBlocks.WallMonitor::new,
            furniture().lightLevel(s -> s.getValue(LabBlocks.POWERED) ? 8 : 0));
    public static final DeferredBlock<Block> LIGHT_SWITCH = block("block_lab_light_switch", LabBlocks.LightSwitch::new,
            furniture().noCollission());
    public static final DeferredBlock<Block> AIRLOCK_DOOR = block("lab_airlock_door", LabBlocks.AirlockDoor::new,
            hard(MapColor.METAL).noOcclusion());
    public static final DeferredBlock<Block> MIST_NOZZLE = block("lab_mist_nozzle", LabBlocks.MistNozzle::new,
            hard(MapColor.METAL).noOcclusion().noCollission());
    public static final DeferredBlock<Block> WARDROBE = block("lab_wardrobe", p -> new LabBlocks.TallStorage(p, "lab_wardrobe"), furniture());
    public static final DeferredBlock<Block> REAGENT_SHELF = block("lab_reagent_shelf",
            p -> new LabBlocks.Storage(p, 6, 16, "lab_reagents"), furniture());
    public static final DeferredBlock<Block> BIOSAFE = block("lab_biometric_safe", LabBlocks.BioSafe::new,
            furniture().strength(50f, 1200f));
    public static final DeferredBlock<Block> SERVER_RACK = block("lab_server_rack", LabBlocks.ServerRack::new,
            furniture().lightLevel(s -> 4));

    /** Moitié haute des meubles de deux blocs (sans objet). */
    public static final DeferredBlock<Block> UPPER = BLOCKS.registerBlock("lab_upper_part", LabBlocks.Upper::new,
            furniture().noOcclusion().noLootTable());

    // ------------------------------------------------------------------ objets
    public static final DeferredItem<Item> SYRINGE = item("sample_syringe", () -> new LabItems.Syringe(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> BLOOD_SAMPLE = item("blood_sample", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> BLOOD_PLASMA = item("blood_plasma", () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<Item> ISOTOPE = item("isotope_sample",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.RARE)));
    public static final DeferredItem<Item> REPORT = item("lab_report",
            () -> new LabItems.Report(new Item.Properties().stacksTo(1)));
    public static final DeferredItem<Item> MORPHINE = item("morphine",
            () -> new LabItems.Morphine(new Item.Properties().stacksTo(8).rarity(Rarity.UNCOMMON)));
    public static final DeferredItem<ArmorItem> LAB_COAT = item("lab_coat", () -> new ArmorItem(
            fr.modeminecraft.registry.ModArmorMaterials.LAB_COAT, ArmorItem.Type.CHESTPLATE,
            new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(8))));

    // ------------------------------------------------------------------ entités de bloc
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LabBlockEntities.Store>> STORE =
            BLOCK_ENTITIES.register("lab_storage", () -> BlockEntityType.Builder.of(LabBlockEntities.Store::new,
                    BENCH_DRAWERS.get(), WARDROBE.get(), REAGENT_SHELF.get(), BIOSAFE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LabBlockEntities.Spinner>> SPINNER =
            BLOCK_ENTITIES.register("lab_centrifuge", () -> BlockEntityType.Builder.of(LabBlockEntities.Spinner::new,
                    CENTRIFUGE.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<LabBlockEntities.Mist>> MIST =
            BLOCK_ENTITIES.register("lab_mist", () -> BlockEntityType.Builder.of(LabBlockEntities.Mist::new,
                    MIST_NOZZLE.get()).build(null));

    private static BlockBehaviour.Properties hard(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color).strength(2f, 6f).sound(SoundType.METAL);
    }

    private static BlockBehaviour.Properties furniture() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(1.5f, 4f).sound(SoundType.METAL).noOcclusion();
    }

    private static DeferredBlock<Block> block(String id, Function<BlockBehaviour.Properties, ? extends Block> make,
                                              BlockBehaviour.Properties props) {
        DeferredBlock<Block> b = BLOCKS.register(id, () -> make.apply(props));
        DeferredItem<BlockItem> i = ITEMS.registerSimpleBlockItem(b);
        ALL.add(i);
        return b;
    }

    private static <T extends Item> DeferredItem<T> item(String id, java.util.function.Supplier<T> s) {
        DeferredItem<T> i = ITEMS.register(id, s);
        ALL.add(i);
        return i;
    }

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        BLOCK_ENTITIES.register(bus);
    }
}
