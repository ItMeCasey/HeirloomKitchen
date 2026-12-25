package com.itmecasey.heirloomkitchen;

import com.google.gson.JsonObject;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.Container;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.level.Level;

/** What one item becomes on the butcher block, and how many chops it takes. Datapack type {@code heirloomkitchen:chopping}. */
public final class ChoppingRecipe extends SingleItemRecipe {
    private final int chops;

    public ChoppingRecipe(ResourceLocation id, Ingredient ingredient, ItemStack result, int chops) {
        super(ButcherContent.TYPE.get(), ButcherContent.SERIALIZER.get(), id, "", ingredient, result);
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
    public boolean matches(Container input, Level level) {
        return ingredient.test(input.getItem(0));
    }

    static final RecipeSerializer<ChoppingRecipe> SERIALIZER_TYPE = new RecipeSerializer<>() {
        @Override
        public ChoppingRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new ChoppingRecipe(id, Ingredient.fromJson(json.get("ingredient"), false), CookingRecipe.result(json).create(),
                    GsonHelper.getAsInt(json, "chops", 4));
        }

        @Override
        public ChoppingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new ChoppingRecipe(id, Ingredient.fromNetwork(buf), buf.readItem(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ChoppingRecipe recipe) {
            recipe.ingredient.toNetwork(buf);
            buf.writeItem(recipe.result);
            buf.writeVarInt(recipe.chops);
        }
    };

    /** Cut at the butcher block, so the recipe book does not list it. */
    @Override
    public boolean isSpecial() {
        return true;
    }
}
