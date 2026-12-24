package com.itmecasey.heirloomkitchen.dev;

import java.util.List;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** A crafting grid with things in it. */
public final class DevGrid {
    private DevGrid() {
    }

    public static CraftingContainer of(int width, int height, List<ItemStack> items) {
        var grid = new TransientCraftingContainer(new AbstractContainerMenu(null, -1) {
            @Override
            public ItemStack quickMoveStack(Player player, int slot) {
                return ItemStack.EMPTY;
            }

            @Override
            public boolean stillValid(Player player) {
                return false;
            }
        }, width, height);
        for (int i = 0; i < items.size(); i++) {
            grid.setItem(i, items.get(i));
        }
        return grid;
    }
}
