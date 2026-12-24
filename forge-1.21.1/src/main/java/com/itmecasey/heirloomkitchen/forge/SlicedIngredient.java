package com.itmecasey.heirloomkitchen.forge;

import com.itmecasey.heirloomkitchen.SlicedFood;
import com.itmecasey.heirloomkitchen.loader.Loader;
import com.mojang.serialization.MapCodec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.ingredients.AbstractIngredient;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;

/** Datapack ingredient {@code heirloomkitchen:sliced}, around {@link SlicedFood}. */
public final class SlicedIngredient extends AbstractIngredient {
    public static final MapCodec<SlicedIngredient> CODEC = Ingredient.CODEC_NONEMPTY.fieldOf("of")
            .xmap(SlicedIngredient::new, SlicedIngredient::food);
    public static final StreamCodec<RegistryFriendlyByteBuf, SlicedIngredient> STREAM_CODEC = Ingredient.CONTENTS_STREAM_CODEC
            .map(SlicedIngredient::new, SlicedIngredient::food);

    private final Ingredient of;

    public SlicedIngredient(Ingredient of) {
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
    public ItemStack[] getItems() {
        return new SlicedFood(of).stacks().toArray(ItemStack[]::new);
    }

    @Override
    public boolean isEmpty() {
        return false;
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> serializer() {
        return Loader.SLICED.get();
    }

    public static IIngredientSerializer<SlicedIngredient> serializerType() {
        return new IIngredientSerializer<SlicedIngredient>() {
            @Override
            public MapCodec<? extends SlicedIngredient> codec() {
                return CODEC;
            }

            @Override
            public void write(RegistryFriendlyByteBuf buffer, SlicedIngredient ingredient) {
                STREAM_CODEC.encode(buffer, ingredient);
            }

            @Override
            public SlicedIngredient read(RegistryFriendlyByteBuf buffer) {
                return STREAM_CODEC.decode(buffer);
            }
        };
    }
}
