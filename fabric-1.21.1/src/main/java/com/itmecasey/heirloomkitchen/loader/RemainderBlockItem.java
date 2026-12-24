package com.itmecasey.heirloomkitchen.loader;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;

/** An item a recipe hands back. */
public class RemainderBlockItem extends BlockItem {
    public RemainderBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public ItemStack getRecipeRemainder(ItemStack stack) {
        return new ItemStack(this);
    }
}
