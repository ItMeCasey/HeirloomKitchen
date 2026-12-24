package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.client.HeirloomKitchenClient;
import com.itmecasey.heirloomkitchen.version.ItemModelTypes;
import net.fabricmc.api.ClientModInitializer;

/** Fabric entry point for the client, which runs after {@link FabricEntry}. */
public final class FabricClientEntry implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemModelTypes.register();
        HeirloomKitchenClient.init();
    }
}
