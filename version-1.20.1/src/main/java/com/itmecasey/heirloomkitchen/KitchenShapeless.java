package com.itmecasey.heirloomkitchen;

import java.util.List;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.heirloomkitchen.ItemStackTemplate;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * Datapack type {@code heirloomkitchen:shapeless}: a shapeless recipe whose dish takes the average grade of its
 * ingredients. One marked {@code easy} carries the easy recipes load condition.
 */
public final class KitchenShapeless extends ShapelessRecipe {
    private final boolean easy;
    private final ItemStackTemplate made;
    private final List<Ingredient> parts;

    public KitchenShapeless(net.minecraft.resources.ResourceLocation id, boolean easy, ItemStackTemplate result, List<Ingredient> ingredients) {
        super(id, "", CraftingBookCategory.MISC, result.create(), net.minecraft.core.NonNullList.of(Ingredient.EMPTY, ingredients.toArray(Ingredient[]::new)));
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

    static RecipeSerializer<ShapelessRecipe> serializer() {
        return new RecipeSerializer<>() {
            @Override
            public ShapelessRecipe fromJson(net.minecraft.resources.ResourceLocation id, com.google.gson.JsonObject json) {
                java.util.List<Ingredient> parts = new java.util.ArrayList<>();
                net.minecraft.util.GsonHelper.getAsJsonArray(json, "ingredients").forEach(part -> parts.add(Ingredient.fromJson(part, false)));
                return new KitchenShapeless(id, net.minecraft.util.GsonHelper.getAsBoolean(json, "easy", false), CookingRecipe.result(json), parts);
            }

            @Override
            public ShapelessRecipe fromNetwork(net.minecraft.resources.ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
                boolean easy = buf.readBoolean();
                ItemStackTemplate made = new ItemStackTemplate(buf.readItem());
                return new KitchenShapeless(id, easy, made, buf.readList(Ingredient::fromNetwork));
            }

            @Override
            public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, ShapelessRecipe recipe) {
                KitchenShapeless ours = (KitchenShapeless) recipe;
                buf.writeBoolean(ours.easy);
                buf.writeItem(ours.made.create());
                buf.writeCollection(ours.parts, (b, part) -> part.toNetwork(b));
            }
        };
    }

    @Override
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return KitchenContent.SHAPELESS_SERIALIZER.get();
    }

    @Override
    public ItemStack assemble(CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        ItemStack stack = super.assemble(input, registries);
        int units = 0;
        int stars = 0;
        for (ItemStack used : input.getItems()) {
            if (!used.isEmpty()) {
                units++;
                stars += Grade.of(used);
            }
        }
        return units == 0 || !Foods.all().containsKey(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath())
                ? stack : Grade.mark(stack, Math.round((float) stars / units), false);
    }
}
