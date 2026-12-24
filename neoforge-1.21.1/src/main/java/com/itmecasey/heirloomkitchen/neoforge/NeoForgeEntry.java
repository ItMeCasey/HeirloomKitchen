package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.HeirloomKitchen;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
import com.itmecasey.heirloomkitchen.loader.Trades;
import net.minecraft.world.entity.npc.VillagerProfession;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.fml.common.Mod;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.fml.loading.FMLEnvironment;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.common.NeoForge;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.event.village.WandererTradesEvent;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        HeirloomKitchen.init();
        // core-bypass: Core has no loot or trade events here
        NeoForge.EVENT_BUS.addListener((VillagerTradesEvent event) -> {
            if (event.getType() == VillagerProfession.BUTCHER) {
                java.util.Collections.addAll(event.getTrades().get(1), Trades.butcher());
            }
        });
        // core-bypass: Core has no loot or trade events here
        NeoForge.EVENT_BUS.addListener((WandererTradesEvent event) ->
                java.util.Collections.addAll(event.getGenericTrades(), Trades.trader()));
        if (FMLEnvironment.dist.isClient()) {
            HeirloomKitchenClient.init();
        }
    }
}
