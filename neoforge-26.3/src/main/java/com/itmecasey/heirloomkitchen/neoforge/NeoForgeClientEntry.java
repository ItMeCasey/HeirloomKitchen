package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.client.KitchenClient;
import com.itmecasey.heirloomkitchen.neoforge.client.MealItemModel;
import com.itmecasey.heirloomkitchen.neoforge.client.SlicedItemModel;
import net.neoforged.api.distmarker.Dist;
// core-bypass: Barely Core has no item model registration
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry(IEventBus bus) {
        // core-bypass: Barely Core has no item model registration; the composed meal's icon is its own model type
        bus.addListener(MealItemModel::register);
        // core-bypass: Barely Core has no item model registration; sliced food's icon is its own model type
        bus.addListener(SlicedItemModel::register);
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
        // the dev check of the Jade tooltips, only in builds made with -PdevTools
        if (System.getenv("HEIRLOOM_JADE") != null) {
            try {
                Class.forName("com.itmecasey.heirloomkitchen.neoforge.JadeTour").getMethod("install").invoke(null);
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException("HEIRLOOM_JADE is set but the check is not in this build", e);
            }
        }
    }
}
