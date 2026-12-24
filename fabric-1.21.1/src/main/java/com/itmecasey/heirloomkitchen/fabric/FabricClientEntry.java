package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        SeeThrough.register();
        HeirloomKitchenClient.init();
    }
}
