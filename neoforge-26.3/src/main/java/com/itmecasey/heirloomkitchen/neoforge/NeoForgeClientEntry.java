package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.client.KitchenClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry() {
        BarelyCoreClient.configScreen(ModInfo.ID);
        BarelyCoreClient.blockEntityRenderer(() -> ButcherContent.BLOCK_ENTITY.get(), ButcherRenderer::new);
        KitchenClient.init();
        // the dev camera tour, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOMKITCHEN_TOUR") != null) {
            try {
                Class.forName("com.itmecasey.heirloomkitchen.neoforge.ChopTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOMKITCHEN_TOUR is set but the tour is not in this build", e);
            }
        }
    }
}
