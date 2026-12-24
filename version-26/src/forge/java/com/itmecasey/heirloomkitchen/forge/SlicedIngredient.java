package com.itmecasey.heirloomkitchen.forge;

import com.itmecasey.heirloomkitchen.Sliced;
import com.itmecasey.heirloomkitchen.SlicedFood;
import com.itmecasey.heirloomkitchen.loader.Loader;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderSet;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
import net.minecraftforge.common.crafting.ingredients.AbstractIngredient;
import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;

/** Datapack ingredient {@code heirloomkitchen:sliced}, around {@link SlicedFood}. */
public final class SlicedIngredient extends AbstractIngredient {
    public static final MapCodec<SlicedIngredient> CODEC = Ingredient.CODEC.fieldOf("of")
            .xmap(SlicedIngredient::new, SlicedIngredient::food);
    public static final StreamCodec<RegistryFriendlyByteBuf, SlicedIngredient> STREAM_CODEC = Ingredient.CONTENTS_STREAM_CODEC
            .map(SlicedIngredient::new, SlicedIngredient::food);

    private final Ingredient of;

    public SlicedIngredient(Ingredient of) {
        super(HolderSet.direct(Sliced.item().builtInRegistryHolder()));
        this.of = of;
    }

    public Ingredient food() {
        return of;
    }

    @Override
    public boolean test(ItemStack stack) {
        return stack != null && new SlicedFood(of).test(stack);
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> serializer() {
        return Loader.SLICED.get();
    }

    @Override
    public SlotDisplay display() {
        return new SlicedFood(of).display();
    }
}
