package com.itmecasey.heirloomkitchen.version;

import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;

/** Replaces the quads of an item layer, which versions keep differently. */
public final class LayerQuads {
    public void change(ItemStackRenderState.LayerRenderState layer, boolean block,
            BiFunction<List<BakedQuad>, Boolean, List<BakedQuad>> change) {
        List<BakedQuad> quads = layer.prepareQuadList();
        List<BakedQuad> changed = change.apply(List.copyOf(quads), block);
        quads.clear();
        quads.addAll(changed);
    }
}
