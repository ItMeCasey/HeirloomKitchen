package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.HeirloomKitchen;
import com.itmecasey.heirloomkitchen.loader.SpiceDrops;
import net.fabricmc.api.ModInitializer;

/** Fabric entry point for both sides. */
public final class FabricEntry implements ModInitializer {
    @Override
    public void onInitialize() {
        HeirloomKitchen.init();
        SpiceDrops.add();
    }
}
