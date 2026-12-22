package com.itmecasey.heirloomkitchen.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleItemRecipe;

/** What one item becomes on the butcher block, and how many chops it takes. Datapack type {@code heirloomkitchen:chopping}. */
public final class ChoppingRecipe extends SingleItemRecipe {
    public static final MapCodec<ChoppingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(r -> r.commonInfo),
            Ingredient.CODEC.fieldOf("ingredient").forGetter(ChoppingRecipe::input),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(ChoppingRecipe::result),
            Codec.intRange(1, 16).optionalFieldOf("chops", 4).forGetter(ChoppingRecipe::chops)
    ).apply(i, ChoppingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChoppingRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, r -> r.commonInfo,
            Ingredient.CONTENTS_STREAM_CODEC, ChoppingRecipe::input,
            ItemStackTemplate.STREAM_CODEC, ChoppingRecipe::result,
            ByteBufCodecs.VAR_INT, ChoppingRecipe::chops,
            ChoppingRecipe::new);

    private final int chops;

    public ChoppingRecipe(Recipe.CommonInfo info, Ingredient ingredient, ItemStackTemplate result, int chops) {
        super(info, ingredient, result);
        this.chops = chops;
    }

    public ItemStackTemplate made() {
        return result();
    }

    public int chops() {
        return chops;
    }

    @Override
    public RecipeSerializer<ChoppingRecipe> getSerializer() {
        return ButcherContent.SERIALIZER.get();
    }

    @Override
    public RecipeType<ChoppingRecipe> getType() {
        return ButcherContent.TYPE.get();
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
