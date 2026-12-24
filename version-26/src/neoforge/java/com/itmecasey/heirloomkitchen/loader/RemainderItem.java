package com.itmecasey.heirloomkitchen.loader;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;

/** An item a recipe hands back. */
public class RemainderItem extends Item {
    public RemainderItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance stack) {
        return new ItemStackTemplate(this);
    }
}
