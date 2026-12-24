package com.itmecasey.heirloomkitchen.forge;

import com.itmecasey.heirloomkitchen.HeirloomKitchen;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
import com.itmecasey.heirloomkitchen.loader.SpiceDrops;
import com.itmecasey.heirloomkitchen.version.ItemModelTypes;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLEnvironment;

/** Forge entry point. */
@Mod(ModInfo.ID)
public final class ForgeEntry {
    public ForgeEntry() {
        HeirloomKitchen.init();
        SpiceDrops.add();
        if (FMLEnvironment.dist == Dist.CLIENT) {
            ItemModelTypes.register();
            HeirloomKitchenClient.init();
        }
    }
}
