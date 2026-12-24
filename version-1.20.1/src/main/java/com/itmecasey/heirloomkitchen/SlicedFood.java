package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.loader.Loader;
import java.util.stream.Stream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.heirloomkitchen.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Sliced food whose source matches {@code of}; the whole food does not count. The datapack ingredient
 * {@code heirloomkitchen:sliced} is each loader's own class around this.
 */
public record SlicedFood(Ingredient of) {
    /** The sliced form of one food, as a datapack recipe writes it, or null for any other ingredient. */
    public static SlicedFood inside(Ingredient ingredient) {
        Ingredient of = Loader.slicedOf(ingredient);
        return of == null ? null : new SlicedFood(of);
    }

    /** The foods installed that can be cut for this. */
    public Stream<Item> sources() {
        return com.itmecasey.heirloomkitchen.version.Mc.items(of)
                .filter(item -> Sliced.sliceable(new ItemStack(item)));
    }

    public boolean test(ItemStack stack) {
        return stack.is(Sliced.item()) && Sliced.source(stack) != null && of.test(Sliced.whole(stack));
    }

    /** What a recipe book shows. */
    public Stream<ItemStack> stacks() {
        return sources().map(item -> Sliced.of(new ItemStack(item)));
    }
}
