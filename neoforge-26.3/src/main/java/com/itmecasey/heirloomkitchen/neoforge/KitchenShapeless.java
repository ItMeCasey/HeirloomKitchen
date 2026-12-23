package com.itmecasey.heirloomkitchen.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.level.Level;

/**
 * Datapack type {@code heirloomkitchen:shapeless}: a shapeless recipe whose dish takes the average grade of its
 * ingredients. One marked {@code easy} only works with the easy recipes option.
 */
public final class KitchenShapeless extends ShapelessRecipe {
    private final boolean easy;
    private final ItemStackTemplate made;
    private final List<Ingredient> parts;

    public KitchenShapeless(boolean easy, ItemStackTemplate result, List<Ingredient> ingredients) {
        super(new Recipe.CommonInfo(true), new CraftingRecipe.CraftingBookInfo(CraftingBookCategory.MISC, ""), result, ingredients);
        this.easy = easy;
        this.made = result;
        this.parts = ingredients;
    }

    public boolean easy() {
        return easy;
    }

    public ItemStackTemplate made() {
        return made;
    }

    public List<Ingredient> parts() {
        return parts;
    }

    private static final MapCodec<KitchenShapeless> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("easy", false).forGetter(KitchenShapeless::easy),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(KitchenShapeless::made),
            Codec.lazyInitialized(() -> Ingredient.CODEC.listOf(1, 9)).fieldOf("ingredients").forGetter(KitchenShapeless::parts))
            .apply(i, KitchenShapeless::new));

    private static final StreamCodec<RegistryFriendlyByteBuf, KitchenShapeless> STREAM = StreamCodec.composite(
            ByteBufCodecs.BOOL, KitchenShapeless::easy, ItemStackTemplate.STREAM_CODEC, KitchenShapeless::made,
            Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), KitchenShapeless::parts, KitchenShapeless::new);

    static RecipeSerializer<ShapelessRecipe> serializer() {
        return new RecipeSerializer<>(CODEC.xmap(recipe -> (ShapelessRecipe) recipe, recipe -> (KitchenShapeless) recipe),
                STREAM.map(recipe -> (ShapelessRecipe) recipe, recipe -> (KitchenShapeless) recipe));
    }

    @Override
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return KitchenContent.SHAPELESS_SERIALIZER.get();
    }

    /** Whether the grid takes this recipe now: an easy one only with the option on. */
    public boolean active() {
        if (!easy) {
            return true;
        }
        try {
            return Settings.easyRecipes.get();
        } catch (IllegalStateException e) {
            // recipes are read once before the server's config file is
            return false;
        }
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        return active() && super.matches(input, level);
    }

    /** What the recipe book and recipe viewers list; nothing while the grid would not take it. */
    @Override
    public List<RecipeDisplay> display() {
        return active() ? super.display() : List.of();
    }

    @Override
    public ItemStack assemble(CraftingInput input) {
        ItemStack stack = super.assemble(input);
        int units = 0;
        int stars = 0;
        for (ItemStack used : input.items()) {
            if (!used.isEmpty()) {
                units++;
                stars += Grade.of(used);
            }
        }
        return units == 0 || !Foods.all().containsKey(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())
                ? stack : Grade.mark(stack, Math.round((float) stars / units), false);
    }
}
