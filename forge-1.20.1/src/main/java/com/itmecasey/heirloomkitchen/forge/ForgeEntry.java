package com.itmecasey.heirloomkitchen.forge;

import com.itmecasey.heirloomkitchen.HeirloomKitchen;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
import com.itmecasey.heirloomkitchen.loader.SpiceDrops;
import com.itmecasey.heirloomkitchen.loader.Trades;
import net.minecraft.world.entity.npc.VillagerProfession;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.api.distmarker.Dist;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.MinecraftForge;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.event.village.VillagerTradesEvent;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.event.village.WandererTradesEvent;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.fml.common.Mod;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. */
@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        HeirloomKitchen.init();
        // core-bypass: Core has no loot or trade events here
        MinecraftForge.EVENT_BUS.addListener(SpiceDrops::add);
        // core-bypass: Core has no loot or trade events here
        MinecraftForge.EVENT_BUS.addListener((VillagerTradesEvent event) -> {
            if (event.getType() == VillagerProfession.BUTCHER) {
                java.util.Collections.addAll(event.getTrades().get(1), Trades.butcher());
            }
        });
        // core-bypass: Core has no loot or trade events here
        MinecraftForge.EVENT_BUS.addListener((WandererTradesEvent event) ->
                java.util.Collections.addAll(event.getGenericTrades(), Trades.trader()));
        if (FMLEnvironment.dist == Dist.CLIENT) {
            HeirloomKitchenClient.init();
        }
    }
}
