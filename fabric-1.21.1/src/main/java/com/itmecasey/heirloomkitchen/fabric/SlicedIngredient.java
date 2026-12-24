package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.SlicedFood;
import com.mojang.serialization.MapCodec;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;

/** Datapack ingredient {@code heirloomkitchen:sliced}, around {@link SlicedFood}. */
public record SlicedIngredient(Ingredient of) implements CustomIngredient {
    public static final CustomIngredientSerializer<SlicedIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override
        public ResourceLocation getIdentifier() {
            return ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "sliced");
        }

        @Override
        public MapCodec<SlicedIngredient> getCodec(boolean allowEmpty) {
            return Ingredient.CODEC_NONEMPTY.fieldOf("of").xmap(SlicedIngredient::new, SlicedIngredient::of);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SlicedIngredient> getPacketCodec() {
            return Ingredient.CONTENTS_STREAM_CODEC.map(SlicedIngredient::new, SlicedIngredient::of);
        }
    };

    @Override
    public boolean test(ItemStack stack) {
        return new SlicedFood(of).test(stack);
    }

    @Override
    public List<ItemStack> getMatchingStacks() {
        return new SlicedFood(of).stacks().toList();
    }

    @Override
    public boolean requiresTesting() {
        return true;
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {
        return SERIALIZER;
    }
}
