package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.loader.Loader;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;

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
    @SuppressWarnings("deprecation")
    public Stream<Holder<Item>> sources() {
        return of.items().filter(holder -> Sliced.sliceable(new ItemStack(holder)));
    }

    public boolean test(ItemStack stack) {
        return stack.is(Sliced.item()) && Sliced.source(stack) != null && of.test(Sliced.whole(stack));
    }

    /** What a recipe book shows. */
    public SlotDisplay display() {
        return new SlotDisplay.Composite(sources().<SlotDisplay>map(holder -> new SlotDisplay.ItemStackSlotDisplay(
                new ItemStackTemplate(Sliced.item().builtInRegistryHolder(), 1, DataComponentPatch.builder()
                        .set(KitchenContent.SOURCE.get(), BuiltInRegistries.ITEM.getKey(holder.value())).build()))).toList());
    }
}
