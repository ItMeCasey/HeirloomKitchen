package com.itmecasey.heirloomkitchen.forge;

import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;

/** How this Forge version wants an ingredient read and sent. */
public final class SlicedSerializer {
    private SlicedSerializer() {
    }

    public static IIngredientSerializer<SlicedIngredient> create() {
        return IIngredientSerializer.simple(SlicedIngredient.CODEC, SlicedIngredient.STREAM_CODEC);
    }
}
