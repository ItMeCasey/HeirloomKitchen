package com.itmecasey.heirloomkitchen;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** What one item becomes on the butcher block, and how many chops it takes. Datapack type {@code heirloomkitchen:chopping}. */
public final class ChoppingRecipe extends SingleItemRecipe {
    public static final MapCodec<ChoppingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(ChoppingRecipe::input),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(ChoppingRecipe::made),
            Codec.intRange(1, 16).optionalFieldOf("chops", 4).forGetter(ChoppingRecipe::chops)
    ).apply(i, ChoppingRecipe::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChoppingRecipe> STREAM_CODEC = StreamCodec.composite(
            Ingredient.CONTENTS_STREAM_CODEC, ChoppingRecipe::input,
            ItemStackTemplate.STREAM_CODEC, ChoppingRecipe::made,
            ByteBufCodecs.VAR_INT, ChoppingRecipe::chops,
            ChoppingRecipe::new);

    private final int chops;

    public ChoppingRecipe(Ingredient ingredient, ItemStackTemplate result, int chops) {
        super(ButcherContent.TYPE.get(), ButcherContent.SERIALIZER.get(), "", ingredient, result.create());
        this.chops = chops;
    }

    public Ingredient input() {
        return ingredient;
    }

    public ItemStackTemplate made() {
        return new ItemStackTemplate(result);
    }

    public int chops() {
        return chops;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ButcherContent.SERIALIZER.get();
    }

    /** Cut at the butcher block, so the recipe book does not list it. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
