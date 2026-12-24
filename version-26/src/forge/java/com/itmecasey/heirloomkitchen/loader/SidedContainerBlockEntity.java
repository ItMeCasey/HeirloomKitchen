package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.version.SyncedContainerBlockEntity;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
// core-bypass: Forge's container answers for its items before Barely Core's lookup is asked, without its faces
import net.minecraftforge.common.capabilities.Capability;
// core-bypass: see above
import net.minecraftforge.common.capabilities.ForgeCapabilities;
// core-bypass: see above
import net.minecraftforge.common.util.LazyOptional;
// core-bypass: see above
import net.minecraftforge.items.wrapper.SidedInvWrapper;

/** A station's inventory as hoppers and pipes reach it: each face sees only its own slots. */
public abstract class SidedContainerBlockEntity extends SyncedContainerBlockEntity {
    private final Map<Direction, LazyOptional<?>> faces = new EnumMap<>(Direction.class);

    protected SidedContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
        if (capability == ForgeCapabilities.ITEM_HANDLER && side != null && !isRemoved() && this instanceof WorldlyContainer sided) {
            return faces.computeIfAbsent(side, face -> LazyOptional.of(() -> new SidedInvWrapper(sided, face))).cast();
        }
        return super.getCapability(capability, side);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        faces.values().forEach(LazyOptional::invalidate);
        faces.clear();
    }
}
