package com.itmecasey.heirloomkitchen.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What lies on a butcher block and how far it has been chopped. Synced to clients for drawing. */
public final class ButcherBlockEntity extends BlockEntity implements WorldlyContainer {
    /** The first food and up to five laid on it. */
    private static final int SLOTS = 6;
    private ItemStack food = ItemStack.EMPTY;
    /** Ingredients laid on top of the first, for dishes mixed on the block. */
    private final java.util.List<ItemStack> extras = new java.util.ArrayList<>();
    private int chops;
    private int needed;
    private long lastChop;
    /** What the knife last made here; while it is what lies on the block, hoppers and pipes may take it. */
    private ItemStack finished = ItemStack.EMPTY;
    /** Who last chopped, and which side of the block they stood on, so their arms and the cuts face them. */
    private int chopper = -1;
    private Direction side = Direction.NORTH;

    public ButcherBlockEntity(BlockPos pos, BlockState state) {
        super(ButcherContent.BLOCK_ENTITY.get(), pos, state);
    }

    public ItemStack food() {
        return food;
    }

    public java.util.List<ItemStack> extras() {
        return extras;
    }

    /** Everything on the block, the first food first. */
    java.util.List<ItemStack> all() {
        java.util.List<ItemStack> all = new java.util.ArrayList<>();
        if (!food.isEmpty()) {
            all.add(food);
            all.addAll(extras);
        }
        return all;
    }

    void add(ItemStack stack, int chopsNeeded) {
        extras.add(stack);
        chops = 0;
        needed = chopsNeeded;
        sync();
    }

    public int chops() {
        return chops;
    }

    /** Chops the food on the block still takes in total; 0 when it is cut or nothing can be done to it. */
    public int needed() {
        return needed;
    }

    public long lastChop() {
        return lastChop;
    }

    public int chopper() {
        return chopper;
    }

    public Direction side() {
        return side;
    }

    void face(Direction towards, int entityId) {
        side = towards;
        chopper = entityId;
    }

    void place(ItemStack stack, int chopsNeeded) {
        food = stack;
        finished = ItemStack.EMPTY;
        extras.clear();
        chops = 0;
        needed = chopsNeeded;
        lastChop = 0;
        sync();
    }

    /** One chop; on the last, the food becomes the result. */
    void chop(ItemStack result) {
        chops++;
        lastChop = level.getGameTime();
        if (chops >= needed) {
            food = result;
            extras.clear();
            chops = 0;
            needed = 0;
            finished = result.copy();
        }
        sync();
    }

    ItemStack take() {
        ItemStack taken = food;
        place(ItemStack.EMPTY, 0);
        return taken;
    }

    private void sync() {
        setChanged();
    }

    @Override
    public void setChanged() {
        if (food.isEmpty()) {
            finished = ItemStack.EMPTY;
        }
        super.setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
        }
    }

    private boolean done() {
        return !food.isEmpty() && extras.isEmpty() && ItemStack.isSameItemSameComponents(food, finished);
    }

    @Override
    public int getContainerSize() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        return food.isEmpty();
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }

    @Override
    public ItemStack getItem(int slot) {
        if (slot == 0) {
            return food;
        }
        return slot <= extras.size() ? extras.get(slot - 1) : ItemStack.EMPTY;
    }

    // None of the three below calls setChanged: a hopper or a pipe that changes its mind puts the stack straight back.
    @Override
    public void setItem(int slot, ItemStack stack) {
        int count = all().size();
        if (stack.isEmpty()) {
            if (slot == 0) {
                food = extras.isEmpty() ? ItemStack.EMPTY : extras.remove(0);
            } else if (slot < count) {
                extras.remove(slot - 1);
            }
        } else if (slot == 0) {
            food = stack;
        } else if (slot < count) {
            extras.set(slot - 1, stack);
        } else {
            extras.add(stack);
        }
        chops = 0;
        needed = done() || !(level instanceof ServerLevel server) ? 0 : ButcherBlock.needed(server, all());
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack there = getItem(slot);
        if (there.isEmpty() || amount <= 0) {
            return ItemStack.EMPTY;
        }
        ItemStack taken = there.split(amount);
        if (there.isEmpty()) {
            setItem(slot, ItemStack.EMPTY);
        }
        return taken;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        ItemStack there = getItem(slot);
        setItem(slot, ItemStack.EMPTY);
        return there;
    }

    @Override
    public boolean stillValid(Player player) {
        return false;
    }

    @Override
    public void clearContent() {
        place(ItemStack.EMPTY, 0);
    }

    @Override
    public int[] getSlotsForFace(Direction face) {
        return face == Direction.DOWN ? new int[] {0} : java.util.stream.IntStream.range(0, SLOTS).toArray();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        // one at a time, on top of what is there, and never onto a finished cut
        return level instanceof ServerLevel server && slot == all().size() && slot < SLOTS && !done()
                && ButcherBlock.takes(server, this, stack);
    }

    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face != Direction.DOWN && canPlaceItem(slot, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        return face == Direction.DOWN && slot == 0 && done();
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        food = input.read("food", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        chops = input.getIntOr("chops", 0);
        needed = input.getIntOr("needed", 0);
        lastChop = input.getLongOr("last_chop", 0L);
        chopper = input.getIntOr("chopper", -1);
        side = Direction.from2DDataValue(input.getIntOr("side", 0));
        finished = input.read("finished", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        extras.clear();
        input.read("extras", ItemStack.CODEC.listOf()).ifPresent(extras::addAll);
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        if (!food.isEmpty()) {
            output.store("food", ItemStack.CODEC, food);
        }
        if (!extras.isEmpty()) {
            output.store("extras", ItemStack.CODEC.listOf(), extras);
        }
        if (!finished.isEmpty()) {
            output.store("finished", ItemStack.CODEC, finished);
        }
        output.putInt("chops", chops);
        output.putInt("needed", needed);
        output.putLong("last_chop", lastChop);
        output.putInt("chopper", chopper);
        output.putInt("side", side.get2DDataValue());
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        if (level != null && !food.isEmpty()) {
            // not through super, which would drop the slots a second time
            all().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
    }
}
