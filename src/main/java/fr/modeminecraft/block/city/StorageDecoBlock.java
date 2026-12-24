package fr.modeminecraft.block.city;

import fr.modeminecraft.block.police.FacingDecoBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.VoxelShape;

import javax.annotation.Nullable;

/**
 * Meuble de rangement (armoire, casier, caisse, réfrigérateur...) : un clic l'ouvre sur 27 cases. Placé par la génération
 * du monde, il contient un butin selon son usage ; posé par un joueur, il est vide.
 */
public class StorageDecoBlock extends FacingDecoBlock implements EntityBlock {
    private final ResourceKey<LootTable> loot;

    public StorageDecoBlock(Properties props, VoxelShape shape, String lootTable) {
        super(props, shape);
        loot = ResourceKey.create(Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath("modeminecraft", "chests/" + lootTable));
    }

    /** La table de butin d'un rangement, ou null si ce décor n'en est pas un. */
    @Nullable
    public static String lootFor(String id) {
        return switch (id) {
            case "wardrobe", "dresser", "nightstand", "open_wardrobe", "dishes_counter", "kitchen_counter", "wedding_chest",
                 "treasure_chest_deco", "laundry_basket", "shoes_by_door", "fridge", "american_fridge", "mini_fridge", "drink_fridge",
                 "freezer_chest", "cooler_box" -> "city_house";
            case "filing_cabinet", "archive_cabinet", "evidence_lockers", "ledger_desk", "office_desk", "colonel_desk", "general_desk",
                 "patron_desk", "smuggler_desk", "officer_field_desk", "guard_desk" -> "city_office";
            case "code_safe", "wall_safe", "safe_deposit_wall", "sultan_coffer", "money_trunks", "cash_suitcase_d", "cash_duffel_bags",
                 "dollar_pallet" -> "city_safe";
            case "supermarket_shelf", "display_case", "shopping_cart", "market_stall", "spice_stall", "px_shelf", "canned_goods_shelf",
                 "bookshelf", "field_manual_shelf" -> "city_shop";
            case "snack_vending_us", "news_vending_box" -> "city_vending";
            case "medical_cabinet", "medical_jars", "soviet_med_cabinet", "remedy_cabinet", "herb_jars", "herbalist_shelf" -> "hospital_pharmacy";
            case "locker_us_metal", "locker_su_metal", "locker_us_metal_open", "locker_su_metal_open", "soldier_locker", "footlocker_us",
                 "sea_bag", "military_rucksack", "soldier_suitcase", "gear_lockers", "supply_cache", "airdrop_crate", "toolbox",
                 "weapon_locker", "rifle_rack", "m4_rack", "ak_wall_rack", "rpg_cartel_rack", "rpg_rack", "desert_rifle_rack",
                 "ammo_crate_stack", "ammo_crates_us", "ammo_sacks", "grenade_crates", "ammo_belt_crates", "militia_crates",
                 "contraband_crate_stack", "smuggler_crates" -> "military_base";
            case "crate_stack", "broken_crates", "cargo_bales", "grain_sack_pile", "berry_basket", "mushroom_baskets", "leaf_sacks",
                 "mailbox", "school_locker", "miner_locker", "suitcase_pile", "baggage_cart", "mine_cart", "mine_cart_wreck",
                 "overturned_cart", "dog_sled", "wrecked_pickup", "rusted_car_wreck", "wrecked_car_shell" -> "camp_supplies";
            case "ice_cream_cart", "hotdog_cart" -> "city_vending";
            default -> null;
        };
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        StorageDecoBlockEntity be = new StorageDecoBlockEntity(pos, state);
        be.setLootTable(loot);
        return be;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (level.getBlockEntity(pos) instanceof StorageDecoBlockEntity be) {
            be.setLootTable((ResourceKey<LootTable>) null);
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide && level.getBlockEntity(pos) instanceof StorageDecoBlockEntity be) {
            player.openMenu(be);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        Containers.dropContentsOnDestroy(state, newState, level, pos);
        super.onRemove(state, level, pos, newState, moved);
    }
}
