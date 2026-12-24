package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.SlicedFood;
import com.google.gson.JsonObject;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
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
            return new ResourceLocation(ModInfo.ID, "sliced");
        }

        @Override
        public SlicedIngredient read(JsonObject json) {
            return new SlicedIngredient(Ingredient.fromJson(json.get("of"), false));
        }

        @Override
        public void write(JsonObject json, SlicedIngredient ingredient) {
            json.add("of", ingredient.of.toJson());
        }

        @Override
        public SlicedIngredient read(FriendlyByteBuf buffer) {
            return new SlicedIngredient(Ingredient.fromNetwork(buffer));
        }

        @Override
        public void write(FriendlyByteBuf buffer, SlicedIngredient ingredient) {
            ingredient.of.toNetwork(buffer);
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
