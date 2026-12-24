package com.itmecasey.heirloomkitchen.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomkitchen.ButcherContent;
import com.itmecasey.heirloomkitchen.ButcherRenderer;
import com.itmecasey.heirloomkitchen.ModInfo;

/** What every loader runs on the client. */
public final class HeirloomKitchenClient {
    private HeirloomKitchenClient() {
    }

    public static void init() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.blockEntityRenderer(() -> ButcherContent.BLOCK_ENTITY.get(), ButcherRenderer::new);
        KitchenClient.init();
    }
}
