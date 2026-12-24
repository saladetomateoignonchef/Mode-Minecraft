package fr.modeminecraft.scenario;

import fr.modeminecraft.world.city.CityPlanner;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.util.List;
import java.util.Set;

/**
 * Vivres garantis des bases (US et URSS) : les livraisons demandées par l'officier des tâches doivent toujours être
 * faisables avec ce que contient la base. Stock de chaque objet : au moins 1,75 fois la plus grosse demande.
 * <ul>
 * <li>à la génération : garde-manger, four, caisses de rations et pommes de terre crues de la cantine, tonneau du
 * dortoir (34 pommes de terre cuites en tout) ;</li>
 * <li>en jeu : quand une livraison de vivres est en cours, le stock est complété une fois (mondes déjà générés et
 * tâches répétées).</li>
 * </ul>
 */
public final class MessStock {
    private MessStock() {}

    public record Stock(Item item, int count) {}

    /** Un conteneur de vivres : bâtiment, position locale, bloc, nom affiché, contenu garanti. */
    public record Spot(ScenarioSites.Site site, int x, int y, int z, Block block, String name, List<Stock> stock) {
        public BlockState state() {
            BlockState s = block.defaultBlockState();
            if (block instanceof BarrelBlock) {
                return s.setValue(BlockStateProperties.FACING, Direction.UP);
            }
            if (block instanceof ChestBlock) {
                return s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.EAST);
            }
            if (block instanceof FurnaceBlock) {
                return s.setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH).setValue(BlockStateProperties.LIT, true);
            }
            return s;
        }
    }

    /** Vivres que l'officier peut demander. */
    private static final Set<Item> FOOD = Set.of(Items.BAKED_POTATO, Items.COOKED_BEEF, Items.APPLE, Items.WHEAT);

    public static final List<Spot> SPOTS = List.of(
            new Spot(ScenarioSites.Site.CANTEEN, 8, 0, 2, Blocks.BARREL, "pantry", List.of(
                    new Stock(Items.BAKED_POTATO, 14), new Stock(Items.COOKED_BEEF, 32), new Stock(Items.APPLE, 32), new Stock(Items.WHEAT, 64))),
            new Spot(ScenarioSites.Site.CANTEEN, 7, 0, 2, Blocks.FURNACE, "stove", List.of(new Stock(Items.BAKED_POTATO, 7))),
            new Spot(ScenarioSites.Site.CANTEEN, 2, 0, 6, Blocks.CHEST, "rations", List.of(new Stock(Items.BAKED_POTATO, 8))),
            new Spot(ScenarioSites.Site.CANTEEN, 10, 0, 2, Blocks.BARREL, "raw", List.of(
                    new Stock(Items.POTATO, 24), new Stock(Items.COAL, 16))),
            new Spot(ScenarioSites.Site.DORMITORY, 24, 0, 2, Blocks.BARREL, "barracks", List.of(new Stock(Items.BAKED_POTATO, 5))));

    public static boolean isFood(Item item) {
        return FOOD.contains(item);
    }

    /** Case de sortie d'un four : seul emplacement rempli dans un four (entrée et combustible restent libres). */
    private static final int FURNACE_OUTPUT = 2;

    /** Complète un conteneur jusqu'au stock garanti (rien n'est retiré). */
    public static void fill(BaseContainerBlockEntity box, Spot spot) {
        boolean furnace = spot.block() instanceof FurnaceBlock;
        for (Stock s : spot.stock()) {
            int have = 0;
            for (int i = 0; i < box.getContainerSize(); i++) {
                if (box.getItem(i).is(s.item()) && (!furnace || i == FURNACE_OUTPUT)) {
                    have += box.getItem(i).getCount();
                }
            }
            int need = s.count() - have;
            for (int i = furnace ? FURNACE_OUTPUT : 0; need > 0 && i < (furnace ? FURNACE_OUTPUT + 1 : box.getContainerSize()); i++) {
                ItemStack in = box.getItem(i);
                if (in.isEmpty()) {
                    int n = Math.min(need, new ItemStack(s.item()).getMaxStackSize());
                    box.setItem(i, new ItemStack(s.item(), n));
                    need -= n;
                } else if (in.is(s.item())) {
                    int n = Math.min(need, in.getMaxStackSize() - in.getCount());
                    in.grow(n);
                    need -= n;
                }
            }
        }
        box.setChanged();
    }

    /** Nom affiché à l'ouverture (« Garde-manger », « Rations »...). */
    public static void name(BaseContainerBlockEntity box, Spot spot, net.minecraft.core.HolderLookup.Provider registries) {
        CompoundTag tag = box.saveWithoutMetadata(registries);
        tag.putString("CustomName", Component.Serializer.toJson(Component.translatable("container.modeminecraft.mess." + spot.name()), registries));
        box.loadWithComponents(tag, registries);
        box.setChanged();
    }

    /**
     * Réapprovisionne la base du joueur (mondes existants compris). Un conteneur manquant est posé seulement sur une
     * case vide ; un bloc posé à la place par un joueur est respecté. Faux si la zone n'est pas encore chargée.
     */
    public static boolean restock(ServerLevel level, CityPlanner.City city, Side side) {
        for (Spot spot : SPOTS) {
            BlockPos at = ScenarioSites.at(city, side, spot.site(), new int[]{spot.x(), spot.y(), spot.z()});
            if (!level.isLoaded(at)) {
                return false;
            }
        }
        for (Spot spot : SPOTS) {
            BlockPos at = ScenarioSites.at(city, side, spot.site(), new int[]{spot.x(), spot.y(), spot.z()});
            boolean placed = false;
            if (level.getBlockState(at).isAir()) {
                level.setBlock(at, spot.state(), Block.UPDATE_ALL);
                placed = true;
            }
            if (level.getBlockState(at).is(spot.block()) && level.getBlockEntity(at) instanceof BaseContainerBlockEntity box) {
                if (placed) {
                    name(box, spot, level.registryAccess());
                }
                fill(box, spot);
            }
        }
        return true;
    }

    /** Pour le contrôle : nombre d'exemplaires d'un objet dans les conteneurs de vivres de la base. */
    public static int count(ServerLevel level, CityPlanner.City city, Side side, Item item) {
        int total = 0;
        for (Spot spot : SPOTS) {
            BlockPos at = ScenarioSites.at(city, side, spot.site(), new int[]{spot.x(), spot.y(), spot.z()});
            level.getChunk(at.getX() >> 4, at.getZ() >> 4);
            if (level.getBlockEntity(at) instanceof BaseContainerBlockEntity box) {
                for (int i = 0; i < box.getContainerSize(); i++) {
                    if (box.getItem(i).is(item)) {
                        total += box.getItem(i).getCount();
                    }
                }
            }
        }
        return total;
    }
}
