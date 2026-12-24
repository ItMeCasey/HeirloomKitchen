package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.SlicedFood;
import com.itmecasey.heirloomkitchen.loader.Loader;
import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.common.crafting.IngredientType;

/** Datapack ingredient {@code heirloomkitchen:sliced}: sliced food whose source matches {@code of}. */
public record SlicedIngredient(Ingredient of) implements ICustomIngredient {
    public static final MapCodec<SlicedIngredient> CODEC = Ingredient.CODEC_NONEMPTY.fieldOf("of")
            .xmap(SlicedIngredient::new, SlicedIngredient::of);
    public static final StreamCodec<RegistryFriendlyByteBuf, SlicedIngredient> STREAM_CODEC = Ingredient.CONTENTS_STREAM_CODEC
            .map(SlicedIngredient::new, SlicedIngredient::of);

    @Override
    public boolean test(ItemStack stack) {
        return new SlicedFood(of).test(stack);
    }

    @Override
    public Stream<ItemStack> getItems() {
        return new SlicedFood(of).stacks();
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return Loader.SLICED.get();
    }
}
