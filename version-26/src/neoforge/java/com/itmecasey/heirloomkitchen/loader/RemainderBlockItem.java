package com.itmecasey.heirloomkitchen.loader;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.Block;

/** An item a recipe hands back. */
public class RemainderBlockItem extends BlockItem {
    public RemainderBlockItem(Block block, Properties properties) {
        super(block, properties);
    }

    @Override
    public ItemStackTemplate getCraftingRemainder(ItemInstance stack) {
        return new ItemStackTemplate(this);
    }
}
