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
        // the dev camera tour, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOMKITCHEN_TOUR") != null) {
            try {
                Class.forName("com.itmecasey.heirloomkitchen.ChopTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOMKITCHEN_TOUR is set but the tour is not in this build", e);
            }
        }
        // the dev check of the Jade tooltips, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOM_JADE") != null) {
            try {
                Class.forName("com.itmecasey.heirloomkitchen.JadeTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOM_JADE is set but the check is not in this build", e);
            }
        }
    }
}
