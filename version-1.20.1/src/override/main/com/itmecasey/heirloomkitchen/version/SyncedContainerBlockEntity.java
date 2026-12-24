package com.itmecasey.heirloomkitchen.version;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A block entity whose contents the client sees. */
public abstract class SyncedContainerBlockEntity extends net.minecraft.world.level.block.entity.BaseContainerBlockEntity {
    protected SyncedContainerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    protected void loadAdditional(ValueInput input) {
    }

    protected void saveAdditional(ValueOutput output) {
    }

    /** What the block lets go of as it is broken; the block calls this. */
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null) {
            net.minecraft.world.Containers.dropContents(level, pos, this);
        }
    }

    protected abstract net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> getItems();

    protected abstract void setItems(net.minecraft.core.NonNullList<net.minecraft.world.item.ItemStack> items);

    // later versions work all of these out from the list
    @Override
    public net.minecraft.world.item.ItemStack getItem(int slot) {
        return getItems().get(slot);
    }

    @Override
    public boolean isEmpty() {
        return getItems().stream().allMatch(net.minecraft.world.item.ItemStack::isEmpty);
    }

    @Override
    public net.minecraft.world.item.ItemStack removeItem(int slot, int amount) {
        var taken = net.minecraft.world.ContainerHelper.removeItem(getItems(), slot, amount);
        if (!taken.isEmpty()) {
            setChanged();
        }
        return taken;
    }

    @Override
    public net.minecraft.world.item.ItemStack removeItemNoUpdate(int slot) {
        return net.minecraft.world.ContainerHelper.takeItem(getItems(), slot);
    }

    @Override
    public void setItem(int slot, net.minecraft.world.item.ItemStack stack) {
        getItems().set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(net.minecraft.world.entity.player.Player player) {
        return net.minecraft.world.Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        getItems().clear();
    }

    /** How long this stack burns, in ticks; 0 when it is no fuel. */
    protected int burnTime(net.minecraft.server.level.ServerLevel level, net.minecraft.world.item.ItemStack stack) {
        return net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.getFuel().getOrDefault(stack.getItem(), 0);
    }

    @Override
    public final void load(CompoundTag tag) {
        super.load(tag);
        loadAdditional(new ValueInput(tag, null));
    }

    @Override
    protected final void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveAdditional(new ValueOutput(tag, null));
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag() {
        return saveWithoutMetadata();
    }
}
