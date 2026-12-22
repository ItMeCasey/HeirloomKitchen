package com.itmecasey.heirloomkitchen.neoforge;

import com.mojang.serialization.MapCodec;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.display.SlotDisplay;
// core-bypass: Barely Core has no custom ingredient types
import net.neoforged.neoforge.common.crafting.ICustomIngredient;
// core-bypass: Barely Core has no custom ingredient types
import net.neoforged.neoforge.common.crafting.IngredientType;

/**
 * Datapack ingredient {@code heirloomkitchen:sliced}: sliced food whose source matches {@code of}. The whole food does not
 * count.
 */
public record SlicedIngredient(Ingredient of) implements ICustomIngredient {
    static final MapCodec<SlicedIngredient> CODEC = Ingredient.CODEC.fieldOf("of").xmap(SlicedIngredient::new, SlicedIngredient::of);
    static final StreamCodec<RegistryFriendlyByteBuf, SlicedIngredient> STREAM_CODEC = Ingredient.CONTENTS_STREAM_CODEC
            .map(SlicedIngredient::new, SlicedIngredient::of);

    /** The sliced form of one food, as a datapack recipe writes it. */
    public static SlicedIngredient inside(Ingredient ingredient) {
        return ingredient.getCustomIngredient() instanceof SlicedIngredient sliced ? sliced : null;
    }

    /** The foods installed that can be cut for this. */
    @SuppressWarnings("deprecation")
    public Stream<Holder<Item>> sources() {
        return of.items().filter(holder -> Sliced.sliceable(new ItemStack(holder)));
    }

    @Override
    public boolean test(ItemStack stack) {
        return stack.is(Sliced.item()) && Sliced.source(stack) != null && of.test(Sliced.whole(stack));
    }

    @Override
    public Stream<Holder<Item>> items() {
        return Stream.of(Sliced.item().builtInRegistryHolder());
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    public IngredientType<?> getType() {
        return KitchenContent.SLICED.get();
    }

    @Override
    public SlotDisplay display() {
        return new SlotDisplay.Composite(sources().<SlotDisplay>map(holder -> new SlotDisplay.ItemStackSlotDisplay(
                new ItemStackTemplate(Sliced.item().builtInRegistryHolder(), 1, DataComponentPatch.builder()
                        .set(KitchenContent.SOURCE.get(), BuiltInRegistries.ITEM.getKey(holder.value())).build()))).toList());
    }
}
