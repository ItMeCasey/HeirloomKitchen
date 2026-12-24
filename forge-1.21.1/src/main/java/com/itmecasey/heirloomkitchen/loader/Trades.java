package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Settings;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;

/** What the butcher and the wandering trader sell: spices, at the prices in the config. */
public final class Trades {
    private Trades() {
    }

    public static VillagerTrades.ItemListing offer(String item, int count, String price) {
        return (trader, random) -> new MerchantOffer(new ItemCost(Items.EMERALD, Settings.price(price)),
                new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, item)), count),
                12, 1, 0.05F);
    }

    public static VillagerTrades.ItemListing[] butcher() {
        return new VillagerTrades.ItemListing[] {offer("salt", 4, "salt_butcher"), offer("cloves", 2, "spice_butcher"),
                offer("cumin_seeds", 2, "spice_butcher"), offer("nutmeg", 2, "spice_butcher")};
    }

    public static VillagerTrades.ItemListing[] trader() {
        return new VillagerTrades.ItemListing[] {offer("salt", 4, "salt_trader"), offer("cloves", 2, "spice_trader"),
                offer("cumin_seeds", 2, "spice_trader"), offer("nutmeg", 2, "spice_trader")};
    }
}
