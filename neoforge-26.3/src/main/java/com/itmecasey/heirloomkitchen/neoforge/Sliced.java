package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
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
            Identifier.fromNamespaceAndPath(ModInfo.ID, "sliceable"));

    private Sliced() {
    }

    public static Item item() {
        return Content.item(ITEM);
    }

    /** The food a stack was sliced from, or null when it is not sliced food. */
    public static Identifier source(ItemStack stack) {
        return stack.isEmpty() ? null : stack.get(KitchenContent.SOURCE.get());
    }

    /** One whole piece of the food a sliced stack came from, or the stack itself when it is not sliced. */
    public static ItemStack whole(ItemStack stack) {
        Identifier source = source(stack);
        return source == null ? stack : new ItemStack(BuiltInRegistries.ITEM.getValue(source));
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
    private static boolean readEasy;

    /**
     * Whether any loaded recipe takes this food sliced, so there is a reason to cut it. Worked out from the recipes
     * themselves, so what datapacks and scripts add counts, tags included.
     */
    public static boolean used(MinecraftServer server, ItemStack food) {
        RecipeManager manager = server.getRecipeManager();
        boolean easy = Settings.easyRecipes.get();
        // a reload makes a new recipe manager
        if (read.get() != manager || readEasy != easy) {
            wanted = takingSlices(manager, easy);
            read = new java.lang.ref.WeakReference<>(manager);
            readEasy = easy;
        }
        ItemStack sliced = of(food);
        return wanted.stream().anyMatch(ingredient -> ingredient.test(sliced));
    }

    /** Every ingredient, of any recipe, that some sliced food could fill. */
    @SuppressWarnings("deprecation")
    private static List<Ingredient> takingSlices(RecipeManager manager, boolean easy) {
        List<Ingredient> found = new ArrayList<>();
        for (RecipeHolder<?> holder : manager.getRecipes()) {
            List<Ingredient> parts = switch (holder.value()) {
                case CookingRecipe made -> made.ingredients().stream().map(CookingRecipe.Counted::ingredient).toList();
                case KitchenShapeless made -> made.easy() && !easy ? List.of() : made.parts();
                case Recipe<?> other -> other.placementInfo().ingredients();
            };
            parts.stream().filter(part -> SlicedIngredient.inside(part) != null
                    || part.items().anyMatch(item -> item.value() == item())).forEach(found::add);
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
