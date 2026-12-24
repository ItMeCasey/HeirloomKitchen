package com.itmecasey.heirloomkitchen.version;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.Slot;

/** A slot, whose constructor differs between Minecraft versions. */
public class BaseSlot extends Slot {
    public BaseSlot(Container container, int index, int x, int y) {
        super(container, index, x, y, Section.CONTAINER);
    }
}
