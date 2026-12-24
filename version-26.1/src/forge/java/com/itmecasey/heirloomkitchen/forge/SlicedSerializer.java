package com.itmecasey.heirloomkitchen.forge;

import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;

/** How this Forge version wants an ingredient read and sent. */
public final class SlicedSerializer {
    private SlicedSerializer() {
    }

    public static IIngredientSerializer<SlicedIngredient> create() {
        return new IIngredientSerializer<SlicedIngredient>() {
            @Override
            public MapCodec<? extends SlicedIngredient> codec() {
                return SlicedIngredient.CODEC;
            }

            @Override
            public void write(RegistryFriendlyByteBuf buffer, SlicedIngredient ingredient) {
                SlicedIngredient.STREAM_CODEC.encode(buffer, ingredient);
            }

            @Override
            public SlicedIngredient read(RegistryFriendlyByteBuf buffer) {
                return SlicedIngredient.STREAM_CODEC.decode(buffer);
            }
        };
    }
}
