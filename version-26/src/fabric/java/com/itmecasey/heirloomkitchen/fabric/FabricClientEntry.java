package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client, which runs after {@link FabricEntry}. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        HeirloomKitchenClient.init();
    }
}
