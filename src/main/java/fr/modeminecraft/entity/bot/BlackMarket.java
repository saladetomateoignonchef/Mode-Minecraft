package fr.modeminecraft.entity.bot;

import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Marché noir : les marchands clandestins (égouts, souks, saloons, pontons) rachètent le butin en trop
 * (armes contre de l'or, insignes et or contre des émeraudes), vendent munitions et explosifs contre de l'or,
 * soins et cartes d'accès contre des émeraudes.
 */
final class BlackMarket {
    static MerchantOffers offers(RandomSource r) {
        List<MerchantOffer> sell = new ArrayList<>(List.of(
                arm("ammo_9mm", 32, 2), arm("ammo_556", 24, 2), arm("ammo_762", 20, 5), arm("shotgun_shell", 16, 4),
                sell("bandage", 4, 3), sell("first_aid_kit", 1, 6), sell("adrenaline_syringe", 1, 9), arm("tactical_battery", 4, 4),
                arm("frag_grenade", 2, 8), sell("blue_access_card", 1, 14), sell("red_access_card", 1, 28)));
        // reprise des armes : payée en or, toujours moins que le prix de l'armurier
        List<MerchantOffer> buy = new ArrayList<>(List.of(
                buyArm("glock17", 1), buyArm("beretta_m9", 1), buyArm("mp5", 2), buyArm("uzi", 2), buyArm("ak47", 4), buyArm("m4", 4),
                buyArm("ak74u", 2), buyArm("dragunov", 5), buyArm("remington_870", 3), buyArm("kar98k", 3),
                buy("falcon_insignia", 1, 12), new MerchantOffer(new ItemCost(Items.GOLD_INGOT, 3), new ItemStack(Items.EMERALD, 2), 16, 1, 0.05f)));
        MerchantOffers out = new MerchantOffers();
        java.util.Collections.shuffle(sell, new java.util.Random(r.nextLong()));
        java.util.Collections.shuffle(buy, new java.util.Random(r.nextLong()));
        sell.stream().limit(6).forEach(out::add);
        buy.stream().limit(5).forEach(out::add);
        // la carte noire : seulement contre un insigne du Faucon Blanc
        out.add(new MerchantOffer(new ItemCost(Items.EMERALD, 40), Optional.of(new ItemCost(HumanBotEntity.item("falcon_insignia"), 1)),
                new ItemStack(HumanBotEntity.item("black_access_card")), 2, 5, 0.05f));
        return out;
    }

    /** Armes, munitions, explosifs : lingots d'or uniquement. */
    private static MerchantOffer arm(String id, int count, int gold) {
        return new MerchantOffer(new ItemCost(Items.GOLD_INGOT, gold), new ItemStack(HumanBotEntity.item(id), count), 12, 2, 0.05f);
    }

    private static MerchantOffer buyArm(String id, int gold) {
        return new MerchantOffer(new ItemCost(HumanBotEntity.item(id), 1), new ItemStack(Items.GOLD_INGOT, gold), 8, 2, 0.05f);
    }

    private static MerchantOffer sell(String id, int count, int emeralds) {
        return new MerchantOffer(new ItemCost(Items.EMERALD, emeralds), new ItemStack(HumanBotEntity.item(id), count), 12, 2, 0.05f);
    }

    private static MerchantOffer buy(String id, int count, int emeralds) {
        return new MerchantOffer(new ItemCost(HumanBotEntity.item(id), count), new ItemStack(Items.EMERALD, emeralds), 8, 2, 0.05f);
    }

    private BlackMarket() {}
}
