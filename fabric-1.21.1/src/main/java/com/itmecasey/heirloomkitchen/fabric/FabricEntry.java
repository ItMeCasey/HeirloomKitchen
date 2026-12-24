package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.HeirloomKitchen;
import com.itmecasey.heirloomkitchen.loader.SpiceDrops;
import com.itmecasey.heirloomkitchen.loader.Trades;
import net.minecraft.world.entity.npc.VillagerProfession;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.api.ModInitializer;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.object.builder.v1.trade.TradeOfferHelper;

/** Fabric entry point for both sides. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        HeirloomKitchen.init();
        SpiceDrops.add();
        TradeOfferHelper.registerVillagerOffers(VillagerProfession.BUTCHER, 1,
                offers -> java.util.Collections.addAll(offers, Trades.butcher()));
        TradeOfferHelper.registerWanderingTraderOffers(1, offers -> java.util.Collections.addAll(offers, Trades.trader()));
    }
}
