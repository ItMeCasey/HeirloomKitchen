package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.ModInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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
