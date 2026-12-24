package com.itmecasey.heirloomkitchen.forge;

import com.itmecasey.heirloomkitchen.SlicedFood;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.AbstractIngredient;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.CraftingHelper;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.IIngredientSerializer;

/** Datapack ingredient {@code heirloomkitchen:sliced}, around {@link SlicedFood}. */
public final class SlicedIngredient extends AbstractIngredient {
    public static final IIngredientSerializer<SlicedIngredient> SERIALIZER = new IIngredientSerializer<>() {
        @Override
        public SlicedIngredient parse(JsonObject json) {
            return new SlicedIngredient(Ingredient.fromJson(json.get("of"), false));
        }

        @Override
        public SlicedIngredient parse(FriendlyByteBuf buffer) {
            return new SlicedIngredient(Ingredient.fromNetwork(buffer));
        }

        @Override
        public void write(FriendlyByteBuf buffer, SlicedIngredient ingredient) {
            ingredient.of.toNetwork(buffer);
        }
    };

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
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return SERIALIZER;
    }

    @Override
    public JsonElement toJson() {
        JsonObject json = new JsonObject();
        json.addProperty("type", CraftingHelper.getID(SERIALIZER).toString());
        json.add("of", of.toJson());
        return json;
    }
}
