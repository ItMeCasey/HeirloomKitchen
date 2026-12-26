package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.version.BaseSlot;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Every station's menu; which slots it has follows from the station. */
public final class KitchenMenu extends AbstractContainerMenu {
    public record Open(BlockPos pos, int station) {
        public static final com.itmecasey.barelycore.api.network.PayloadCodec<Open> CODEC = com.itmecasey.barelycore.api.network.PayloadCodec.of(
                (buf, open) -> {
                    buf.writeBlockPos(open.pos());
                    buf.writeVarInt(open.station());
                }, buf -> new Open(buf.readBlockPos(), buf.readVarInt()));
    }

    private final Container container;
    private final ContainerData data;
    public final Station station;
    /** Height of the part above the player's inventory. */
    public final int top;
    private final int blockSlots;
    private final net.minecraft.world.level.Level level;

    private static Station station(int index) {
        Station[] values = Station.values();
        return values[Math.max(0, Math.min(index, values.length - 1))];
    }

    static KitchenMenu fromNetwork(int id, Inventory inventory, Open open) {
        Station station = station(open.station());
        return new KitchenMenu(id, inventory, new SimpleContainer(KitchenBlockEntity.STORAGE + station.storage),
                new SimpleContainerData(2), open);
    }

    KitchenMenu(int id, Inventory inventory, Container container, ContainerData data, Open open) {
        super(KitchenContent.MENU.type(), id);
        this.level = inventory.player.level();
        this.container = container;
        this.data = data;
        this.station = station(open.station());
        int rows = (station.storage + 8) / 9;
        int storageTop = station.recipes ? 76 : 18;
        this.top = storageTop + rows * 18 + (rows > 0 ? 4 : 0);
        if (station.recipes) {
            add(KitchenBlockEntity.TOOL, 8, 18);
            for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
                add(KitchenBlockEntity.INPUT + i, 34 + i % 3 * 18, 18 + i / 3 * 18);
            }
            if (station.fuel || station == Station.ICE_BOX) {
                add(KitchenBlockEntity.FUEL, 8, 54);
            }
            add(KitchenBlockEntity.OUTPUT, 130, 27);
            add(KitchenBlockEntity.LEFTOVER, 152, 54);
        }
        for (int i = 0; i < station.storage; i++) {
            add(KitchenBlockEntity.STORAGE + i, 8 + i % 9 * 18, storageTop + i / 9 * 18);
        }
        blockSlots = slots.size();
        for (int i = 0; i < 27; i++) {
            addSlot(new net.minecraft.world.inventory.Slot(inventory, i + 9, 8 + i % 9 * 18, top + 9 + i / 9 * 18));
        }
        for (int i = 0; i < 9; i++) {
            addSlot(new net.minecraft.world.inventory.Slot(inventory, i, 8 + i * 18, top + 9 + 58));
        }
        addDataSlots(data);
    }

    private void add(int index, int x, int y) {
        addSlot(new BaseSlot(container, index, x, y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return KitchenBlockEntity.accepts(level, station, getContainerSlot(), stack);
            }

            @Override
            public void setChanged() {
                super.setChanged();
                if (container instanceof KitchenBlockEntity block) {
                    block.sync();
                }
            }
        });
    }

    public int progress() {
        return data.get(0);
    }

    public int batches() {
        return data.get(1);
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        if (index < blockSlots) {
            if (!moveItemStackTo(stack, blockSlots, slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!toBlock(stack)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    /** A tool to the tool slot, fuel or ice to its slot, the rest to the ingredients and then storage. */
    private boolean toBlock(ItemStack stack) {
        boolean tool = stack.is(KitchenBlockEntity.TOOLS);
        boolean burns = KitchenBlockEntity.accepts(level, station, KitchenBlockEntity.FUEL, stack);
        boolean moved = false;
        for (int pass = 0; pass < 3 && !moved; pass++) {
            for (int i = 0; i < blockSlots; i++) {
                int slot = slots.get(i).getContainerSlot();
                boolean wanted = pass == 0 ? tool && slot == KitchenBlockEntity.TOOL || !tool && burns && slot == KitchenBlockEntity.FUEL
                        : pass == 1 ? slot >= KitchenBlockEntity.INPUT && slot < KitchenBlockEntity.FUEL
                        : slot >= KitchenBlockEntity.STORAGE;
                if (wanted && slots.get(i).mayPlace(stack)) {
                    moved |= moveItemStackTo(stack, i, i + 1, false);
                }
            }
        }
        return moved;
    }
}
