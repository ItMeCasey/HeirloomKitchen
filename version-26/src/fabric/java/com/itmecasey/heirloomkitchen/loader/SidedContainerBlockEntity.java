package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.version.SyncedContainerBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A station's inventory as this loader hands it to hoppers and pipes; nothing to add here. */
public abstract class SidedContainerBlockEntity extends SyncedContainerBlockEntity {
    protected SidedContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }
}
