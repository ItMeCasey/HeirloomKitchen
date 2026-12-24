package com.itmecasey.heirloomkitchen;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** A stack a recipe makes. Later versions have a class for this; here it is a stack that is only ever copied. */
public record ItemStackTemplate(ItemStack stack) {
    public static final Codec<ItemStackTemplate> CODEC = ItemStack.STRICT_CODEC.xmap(ItemStackTemplate::new, ItemStackTemplate::stack);
    public static final StreamCodec<RegistryFriendlyByteBuf, ItemStackTemplate> STREAM_CODEC = ItemStack.STREAM_CODEC
            .map(ItemStackTemplate::new, ItemStackTemplate::stack);

    public ItemStackTemplate(Item item, int count) {
        this(new ItemStack(item, count));
    }

    public ItemStackTemplate(Item item) {
        this(new ItemStack(item));
    }

    public ItemStack create() {
        return stack.copy();
    }
}
