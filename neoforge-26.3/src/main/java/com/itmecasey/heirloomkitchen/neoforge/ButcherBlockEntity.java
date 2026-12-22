package com.itmecasey.heirloomkitchen.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/** What lies on a butcher block and how far it has been chopped. Synced to clients for drawing. */
public final class ButcherBlockEntity extends BlockEntity {
    private ItemStack food = ItemStack.EMPTY;
    /** Ingredients laid on top of the first, for dishes mixed on the block. */
    private final java.util.List<ItemStack> extras = new java.util.ArrayList<>();
    private int chops;
    private int needed;
    private long lastChop;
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
        level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), 3);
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
            all().forEach(stack -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stack));
        }
    }
}
