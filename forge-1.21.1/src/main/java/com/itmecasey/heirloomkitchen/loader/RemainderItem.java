package com.itmecasey.heirloomkitchen.loader;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;

/** An item a recipe hands back. */
public class RemainderItem extends Item {
    public RemainderItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean hasCraftingRemainingItem(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack getCraftingRemainingItem(ItemStack stack) {
        return new ItemStack(this);
    }
}
