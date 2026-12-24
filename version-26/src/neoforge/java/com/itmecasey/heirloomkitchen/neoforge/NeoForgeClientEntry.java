package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
import com.itmecasey.heirloomkitchen.version.ItemModelTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry(IEventBus bus) {
        // core-bypass: Barely Core has no item model registration; meals and sliced food draw their own icons
        ItemModelTypes.register(bus);
        HeirloomKitchenClient.init();
    }
}
