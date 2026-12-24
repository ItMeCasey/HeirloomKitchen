package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.HeirloomKitchen;
import com.itmecasey.heirloomkitchen.ModInfo;
import net.neoforged.fml.common.Mod;

@Mod(ModInfo.ID)
public final class NeoForgeEntry {
    public NeoForgeEntry() {
        HeirloomKitchen.init();
    }
}
