package com.itmecasey.heirloomkitchen.version;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;

/** Replaces the quads of an item layer, which versions keep differently. */
public final class LayerQuads {
    /** Changed quads by the quads they came from; a resource reload bakes new models and so starts over. */
    private final Map<ItemQuads, ItemQuads> changed = new IdentityHashMap<>();

    public void change(ItemStackRenderState.LayerRenderState layer, boolean block,
            BiFunction<List<BakedQuad>, Boolean, List<BakedQuad>> change) {
        layer.quads = changed.computeIfAbsent(layer.quads, quads -> ItemQuads.split(change.apply(quads.all(), block)));
    }
}
