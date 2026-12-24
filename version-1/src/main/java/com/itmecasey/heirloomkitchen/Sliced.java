package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/**
 * Sliced food is one item for every food there is. Its {@code heirloomkitchen:source} component names the food it was cut
 * from, and its name, icon, food values and spoiling are worked out from that.
 */
public final class Sliced {
    public static final String ITEM = "sliced_food";
    /** Things that can be cut although they are not eaten as they are, such as mushrooms. */
    private static final TagKey<Item> SLICEABLE = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "sliceable"));

    private Sliced() {
    }

    public static Item item() {
        return Content.item(ITEM);
    }

    /** The food a stack was sliced from, or null when it is not sliced food. */
    public static ResourceLocation source(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(KitchenContent.SOURCE.get());
    }

    /** One whole piece of the food a sliced stack came from, or the stack itself when it is not sliced. */
    public static ItemStack whole(ItemStack stack) {
        ResourceLocation source = source(stack);
        return source == null ? stack : new ItemStack(BuiltInRegistries.ITEM.get(source));
    }

    /** A food, by any mod, that a knife can cut: not a drink, not a meal, and not something served in a vessel. */
    public static boolean sliceable(ItemStack stack) {
        if (stack.isEmpty() || source(stack) != null || Meal.excluded(stack) || Meal.isDrink(stack) || stack.is(Items.POTION)
                || Meal.inVessel(stack)) {
            return false;
        }
        return stack.is(SLICEABLE) || stack.has(DataComponents.FOOD) || Meal.kitchenFood(stack.getItem()) != null;
    }

    private static java.lang.ref.WeakReference<RecipeManager> read = new java.lang.ref.WeakReference<>(null);
    private static List<Ingredient> wanted = List.of();

    /**
     * Whether any loaded recipe takes this food sliced, so there is a reason to cut it. Worked out from the recipes
     * themselves, so what datapacks and scripts add counts, tags included.
     */
    public static boolean used(MinecraftServer server, ItemStack food) {
        RecipeManager manager = server.getRecipeManager();
        // a reload makes a new recipe manager
        if (read.get() != manager) {
            wanted = takingSlices(manager);
            read = new java.lang.ref.WeakReference<>(manager);
        }
        ItemStack sliced = of(food);
        return wanted.stream().anyMatch(ingredient -> ingredient.test(sliced));
    }

    /** Every ingredient, of any recipe, that some sliced food could fill. */
    @SuppressWarnings("deprecation")
    private static List<Ingredient> takingSlices(RecipeManager manager) {
        List<Ingredient> found = new ArrayList<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            var recipe = holder.value();
            List<Ingredient> parts;
            if (recipe instanceof CookingRecipe made) {
                parts = made.ingredients().stream().map(CookingRecipe.Counted::ingredient).toList();
            } else if (recipe instanceof KitchenShapeless made) {
                parts = made.parts();
            } else {
                parts = recipe.getIngredients();
            }
            parts.stream().filter(part -> SlicedFood.inside(part) != null
                    || java.util.Arrays.stream(part.getItems()).anyMatch(stack -> stack.is(item()))).forEach(found::add);
        }
        return List.copyOf(found);
    }

    /** One sliced piece of a food, keeping its grade, seasoning and age. */
    public static ItemStack of(ItemStack food) {
        ItemStack sliced = new ItemStack(item());
        sliced.set(KitchenContent.SOURCE.get(), BuiltInRegistries.ITEM.getKey(food.getItem()));
        Long made = food.get(KitchenContent.MADE.get());
        if (made != null) {
            sliced.set(KitchenContent.MADE.get(), made);
        }
        return Grade.mark(sliced, Grade.of(food), food.has(KitchenContent.SEASONED.get()));
    }
}
