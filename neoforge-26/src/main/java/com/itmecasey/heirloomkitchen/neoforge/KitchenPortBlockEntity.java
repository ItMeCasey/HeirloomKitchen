package com.itmecasey.heirloomkitchen.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Holds nothing: it lets hoppers and pipes reach a station through a block that stands on it, the upper half of a tall one
 * or a bowl, churn or press on the counter.
 */
public final class KitchenPortBlockEntity extends BlockEntity {
    public KitchenPortBlockEntity(BlockPos pos, BlockState state) {
        super(KitchenContent.PORT.get(), pos, state);
    }

    /** The station underneath, or null when there is none. */
    KitchenBlockEntity station() {
        return level != null && level.getBlockEntity(worldPosition.below()) instanceof KitchenBlockEntity block ? block : null;
    }
}
