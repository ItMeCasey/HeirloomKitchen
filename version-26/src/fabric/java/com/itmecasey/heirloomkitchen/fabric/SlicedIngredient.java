package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Sliced;
import com.itmecasey.heirloomkitchen.SlicedFood;
import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;

/** Datapack ingredient {@code heirloomkitchen:sliced}, around {@link SlicedFood}. */
public record SlicedIngredient(Ingredient of) implements CustomIngredient {
    public static final CustomIngredientSerializer<SlicedIngredient> SERIALIZER = new CustomIngredientSerializer<>() {
        @Override
        public Identifier getIdentifier() {
            return Identifier.fromNamespaceAndPath(ModInfo.ID, "sliced");
        }

        @Override
        public MapCodec<SlicedIngredient> getCodec() {
            return Ingredient.CODEC.fieldOf("of").xmap(SlicedIngredient::new, SlicedIngredient::of);
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SlicedIngredient> getStreamCodec() {
            return Ingredient.CONTENTS_STREAM_CODEC.map(SlicedIngredient::new, SlicedIngredient::of);
        }
    };

    @Override
    public boolean test(ItemStack stack) {
        return new SlicedFood(of).test(stack);
    }

    @Override
    public Stream<Holder<Item>> items() {
        return Stream.of(Sliced.item().builtInRegistryHolder());
    }

    @Override
    public boolean requiresTesting() {
        return true;
    }

    @Override
    public CustomIngredientSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public SlotDisplay display() {
        return new SlicedFood(of).display();
    }
}
