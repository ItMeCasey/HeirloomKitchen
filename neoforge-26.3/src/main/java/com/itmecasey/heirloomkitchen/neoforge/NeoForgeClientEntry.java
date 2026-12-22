package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomkitchen.ModInfo;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

@Mod(value = ModInfo.ID, dist = Dist.CLIENT)
public final class NeoForgeClientEntry {
    public NeoForgeClientEntry() {
        BarelyCoreClient.blockEntityRenderer(() -> ButcherContent.BLOCK_ENTITY.get(), ButcherRenderer::new);
    }
}
