package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.dev.DevPlayers;
import com.itmecasey.barelycore.api.compat.BarelyCoreItemStorage;
import com.itmecasey.barelycore.api.compat.BarelyCoreTransfers;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

/** Dev only: items moved by real hoppers, and by the storage lookup other mods' pipes use. */
final class AutomationSelfTest {
    private static ServerLevel level;
    private static BiConsumer<String, Boolean> check;
    private static int site;
    private static final List<HopperBlockEntity> HOPPERS = new ArrayList<>();

    private AutomationSelfTest() {
    }

    static void run(ServerLevel at, BiConsumer<String, Boolean> report) {
        level = at;
        check = report;
        site = 0;
        oven();
        tallStations();
        counter();
        storage();
        butcher();
        pipes();
    }

    private static ItemStack stack(String id, int count) {
        ResourceLocation name = ResourceLocation.parse(id.contains(":") ? id : "heirloomkitchen:" + id);
        if (!BuiltInRegistries.ITEM.containsKey(name)) {
            throw new IllegalStateException("no item " + name);
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(name), count);
    }

    private static ItemStack slices(int count) {
        ItemStack sliced = Sliced.of(stack("minecraft:apple", 1));
        sliced.setCount(count);
        return sliced;
    }

    /** A block on a fresh spot with air around it. */
    private static BlockPos place(String block) {
        HOPPERS.clear();
        BlockPos pos = new BlockPos(20 + site++ * 6, 232, 10);
        // what an earlier run of this test left on the ground is not this run's
        level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(pos).inflate(3))
                .forEach(net.minecraft.world.entity.Entity::discard);
        for (BlockPos each : BlockPos.betweenClosed(pos.offset(-1, -1, 0), pos.offset(1, 2, 0))) {
            level.setBlockAndUpdate(each, Blocks.AIR.defaultBlockState());
        }
        Block placed = Content.block(block);
        level.setBlockAndUpdate(pos, placed.defaultBlockState());
        if (placed instanceof TallStationBlock tall) {
            tall.setPlacedBy(level, pos, placed.defaultBlockState(), null, ItemStack.EMPTY);
        }
        return pos;
    }

    private static HopperBlockEntity hopper(BlockPos pos, Direction facing, ItemStack... contents) {
        level.setBlockAndUpdate(pos, Blocks.HOPPER.defaultBlockState().setValue(HopperBlock.FACING, facing));
        HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(pos);
        for (int i = 0; i < contents.length; i++) {
            hopper.setItem(i, contents[i]);
        }
        HOPPERS.add(hopper);
        return hopper;
    }

    private static void tick(BlockEntity station, int ticks) {
        for (int i = 0; i < ticks; i++) {
            for (HopperBlockEntity hopper : HOPPERS) {
                HopperBlockEntity.pushItemsTick(level, hopper.getBlockPos(), level.getBlockState(hopper.getBlockPos()), hopper);
            }
            if (station instanceof KitchenBlockEntity block) {
                block.serverTick(level);
            }
        }
    }

    private static int count(HopperBlockEntity hopper, String id) {
        int count = 0;
        for (int i = 0; i < hopper.getContainerSize(); i++) {
            if (hopper.getItem(i).is(stack(id, 1).getItem())) {
                count += hopper.getItem(i).getCount();
            }
        }
        return count;
    }

    private static void oven() {
        BlockPos pos = place("oven");
        KitchenBlockEntity oven = (KitchenBlockEntity) level.getBlockEntity(pos);
        HopperBlockEntity top = hopper(pos.above(), Direction.DOWN, stack("pie_dough", 2), slices(4), stack("minecraft:sugar", 2));
        hopper(pos.west(), Direction.EAST, stack("minecraft:coal", 1));
        HopperBlockEntity bottom = hopper(pos.below(), Direction.DOWN);
        tick(oven, 1600);
        check.accept("hoppers feed an oven from the top and side and empty it from below: " + count(bottom, "apple_pie") + " pies",
                count(bottom, "apple_pie") == 2 && top.isEmpty() && oven.queued().isEmpty());

        pos = place("oven");
        oven = (KitchenBlockEntity) level.getBlockEntity(pos);
        oven.setItem(KitchenBlockEntity.OUTPUT, Grade.mark(stack("apple_pie", 1), 5, false));
        oven.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 1));
        oven.setItem(KitchenBlockEntity.INPUT, stack("pie_dough", 1));
        oven.setItem(KitchenBlockEntity.INPUT + 1, slices(2));
        oven.setItem(KitchenBlockEntity.INPUT + 2, stack("minecraft:sugar", 1));
        tick(oven, 401);
        int waiting = oven.queued().size();
        bottom = hopper(pos.below(), Direction.DOWN);
        tick(oven, 40);
        check.accept("a hopper drains the queue too", waiting == 1 && count(bottom, "apple_pie") == 2 && oven.queued().isEmpty()
                && oven.getItem(KitchenBlockEntity.OUTPUT).isEmpty());

        pos = place("oven");
        oven = (KitchenBlockEntity) level.getBlockEntity(pos);
        oven.setItem(KitchenBlockEntity.TOOL, stack("cooking_pot", 1));
        oven.setItem(KitchenBlockEntity.INPUT, stack("minecraft:carrot", 3));
        oven.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 3));
        bottom = hopper(pos.below(), Direction.DOWN);
        tick(oven, 80);
        check.accept("a hopper takes no ingredient, tool or fuel", bottom.isEmpty()
                && oven.getItem(KitchenBlockEntity.INPUT).getCount() == 3 && !oven.getItem(KitchenBlockEntity.TOOL).isEmpty()
                && oven.getItem(KitchenBlockEntity.FUEL).getCount() == 3);

        pos = place("oven");
        oven = (KitchenBlockEntity) level.getBlockEntity(pos);
        hopper(pos.above(), Direction.DOWN, stack("minecraft:sugar", 64), stack("minecraft:sugar", 10));
        tick(oven, 700);
        int slots = 0;
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            slots += oven.getItem(KitchenBlockEntity.INPUT + i).isEmpty() ? 0 : 1;
        }
        check.accept("a hopper gives one food one ingredient slot", slots == 1
                && oven.getItem(KitchenBlockEntity.INPUT).getCount() == 64);

        // a lot from another day takes its own slot and does not stop the recipe
        pos = place("oven");
        oven = (KitchenBlockEntity) level.getBlockEntity(pos);
        ItemStack old = slices(1);
        old.set(KitchenContent.MADE.get(), 0L);
        oven.setItem(KitchenBlockEntity.INPUT, stack("pie_dough", 1));
        oven.setItem(KitchenBlockEntity.INPUT + 1, old);
        oven.setItem(KitchenBlockEntity.INPUT + 2, stack("minecraft:sugar", 1));
        hopper(pos.above(), Direction.DOWN, slices(3));
        oven.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 1));
        tick(oven, 600);
        check.accept("food of two days is cooked from two slots, the spare left for later",
                !oven.getItem(KitchenBlockEntity.OUTPUT).isEmpty()
                        && oven.getItem(KitchenBlockEntity.INPUT + 3).getCount() + oven.getItem(KitchenBlockEntity.INPUT + 1).getCount() == 2);
    }

    private static void tallStations() {
        BlockPos pos = place("wood_smoker");
        KitchenBlockEntity smoker = (KitchenBlockEntity) level.getBlockEntity(pos);
        HopperBlockEntity top = hopper(pos.above(2), Direction.DOWN, stack("minecraft:beef", 1), stack("salt", 1));
        hopper(pos.above().west(), Direction.EAST, stack("minecraft:coal", 1));
        HopperBlockEntity bottom = hopper(pos.below(), Direction.DOWN);
        tick(smoker, 1400);
        check.accept("a tall station is fed through its upper half", top.isEmpty() && count(bottom, "beef_jerky") == 1);

        for (String block : new String[] {"larder", "ice_box"}) {
            pos = place(block);
            KitchenBlockEntity store = (KitchenBlockEntity) level.getBlockEntity(pos);
            HopperBlockEntity in = hopper(pos.above(2), Direction.DOWN, stack("minecraft:stick", 2));
            tick(store, 30);
            bottom = hopper(pos.below(), Direction.DOWN);
            if (block.equals("larder")) {
                tick(store, 40);
                check.accept("a larder is filled from above and emptied from below", in.isEmpty() && count(bottom, "minecraft:stick") == 2);
            } else {
                hopper(pos.west(), Direction.EAST, stack("minecraft:ice", 1));
                tick(store, 20);
                check.accept("an ice box takes food from above and ice from the side", in.isEmpty() && HOPPERS.get(2).isEmpty());
            }
        }

        pos = place("aging_rack");
        KitchenBlockEntity rack = (KitchenBlockEntity) level.getBlockEntity(pos);
        hopper(pos.above(2), Direction.DOWN, stack("pasta_sheets", 1));
        bottom = hopper(pos.below(), Direction.DOWN);
        tick(rack, 6100);
        check.accept("an aging rack runs on hoppers", count(bottom, "dried_noodles") == 1);
    }

    private static void counter() {
        BlockPos pos = place("kitchen_counter");
        KitchenBlockEntity counter = (KitchenBlockEntity) level.getBlockEntity(pos);
        level.setBlockAndUpdate(pos.above(), Content.block("butter_churn").defaultBlockState());
        HopperBlockEntity over = hopper(pos.above(2), Direction.DOWN, stack("minecraft:milk_bucket", 1));
        tick(counter, 20);
        check.accept("a hopper above a standing churn feeds the counter", over.isEmpty()
                && counter.getItem(KitchenBlockEntity.INPUT).is(stack("minecraft:milk_bucket", 1).getItem()));

        pos = place("kitchen_counter");
        counter = (KitchenBlockEntity) level.getBlockEntity(pos);
        hopper(pos.west(), Direction.EAST, stack("cream_jug", 1), stack("rennet", 1));
        HopperBlockEntity bottom = hopper(pos.below(), Direction.DOWN);
        tick(counter, 300);
        check.accept("a hopper beside a counter feeds it", count(bottom, "cream_cheese") == 1);

        pos = place("cellar_barrel");
        KitchenBlockEntity barrel = (KitchenBlockEntity) level.getBlockEntity(pos);
        hopper(pos.above(), Direction.DOWN, stack("minecraft:honey_bottle", 2), stack("minecraft:water_bucket", 1),
                stack("empty_wine_bottle", 1));
        tick(barrel, 40);
        barrel.match();
        check.accept("a barrel takes mead from one hopper", barrel.recipe() != null);
    }

    private static void storage() {
        BlockPos pos = place("spice_rack");
        KitchenBlockEntity rack = (KitchenBlockEntity) level.getBlockEntity(pos);
        HopperBlockEntity top = hopper(pos.above(), Direction.DOWN, stack("salt", 1), stack("salt_jar", 1));
        tick(rack, 30);
        HopperBlockEntity bottom = hopper(pos.below(), Direction.DOWN);
        tick(rack, 30);
        check.accept("a spice rack takes and gives only jars", count(top, "salt") == 1 && count(bottom, "salt_jar") == 1);
    }

    private static void butcher() {
        BlockPos pos = place("butcher_block");
        ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
        HopperBlockEntity top = hopper(pos.above(), Direction.DOWN, stack("cheddar_wheel", 2));
        HopperBlockEntity bottom = hopper(pos.below(), Direction.DOWN);
        tick(block, 40);
        check.accept("a hopper lays one food on the butcher block and cannot take it back uncut",
                count(top, "cheddar_wheel") == 1 && bottom.isEmpty() && block.needed() == 4);
        for (int i = 0; i < 4; i++) {
            ButcherBlock.chop(level, pos, block);
        }
        tick(block, 80);
        check.accept("once chopped a hopper takes the pieces and lays the next: " + count(bottom, "cheddar"),
                count(bottom, "cheddar") == 4 && top.isEmpty() && block.needed() == 4);

        pos = place("butcher_block");
        block = (ButcherBlockEntity) level.getBlockEntity(pos);
        hopper(pos.above(), Direction.DOWN, stack("minecraft:apple", 1));
        bottom = hopper(pos.below(), Direction.DOWN);
        tick(block, 20);
        for (int i = 0; i < 4; i++) {
            ButcherBlock.chop(level, pos, block);
        }
        for (int i = 0; i < bottom.getContainerSize(); i++) {
            bottom.setItem(i, stack("minecraft:stick", 64));
        }
        tick(block, 40);
        bottom.clearContent();
        tick(block, 40);
        check.accept("a slice waits out a full hopper and then moves", count(bottom, "sliced_food") == 1 && block.isEmpty());

        pos = place("butcher_block");
        block = (ButcherBlockEntity) level.getBlockEntity(pos);
        hopper(pos.west(), Direction.EAST, stack("minecraft:porkchop", 1), stack("dried_herbs_jar", 1), stack("salt", 1));
        tick(block, 60);
        check.accept("a hopper lays a mix on the block", block.extras().size() == 2 && block.needed() == 4);
    }

    /** What an item pipe sees: the storage of one face. */
    private static void pipes() {
        BlockPos pos = place("oven");
        KitchenBlockEntity oven = (KitchenBlockEntity) level.getBlockEntity(pos);
        oven.setItem(KitchenBlockEntity.TOOL, stack("cooking_pot", 1));
        oven.setItem(KitchenBlockEntity.INPUT, stack("minecraft:carrot", 3));
        oven.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 3));
        boolean clean = true;
        for (Direction side : Direction.values()) {
            clean &= drain(pos, side) == 0;
        }
        check.accept("a pipe takes no ingredient, tool or fuel from any face", clean);
        oven.setItem(KitchenBlockEntity.OUTPUT, stack("apple_pie", 2));
        oven.setItem(KitchenBlockEntity.LEFTOVER, stack("minecraft:bucket", 1));
        check.accept("a pipe takes the result and the container from below only", drain(pos, Direction.UP) == 0
                && drain(pos, Direction.NORTH) == 0 && drain(pos, Direction.DOWN) == 3);
        check.accept("there is no storage without a face",
                !DevPlayers.FACELESS_CLOSED || BarelyCoreTransfers.items(level, pos, null) == null);

        pos = place("larder");
        BarelyCoreItemStorage upper = BarelyCoreTransfers.items(level, pos.above(), Direction.NORTH);
        check.accept("a pipe reaches a tall station through its upper half", upper != null
                && upper.insert(stack("minecraft:apple", 5), false).isEmpty()
                && ((KitchenBlockEntity) level.getBlockEntity(pos)).getItem(KitchenBlockEntity.STORAGE).getCount() == 5);

        pos = place("butcher_block");
        ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
        BarelyCoreItemStorage above = BarelyCoreTransfers.items(level, pos, Direction.UP);
        above.insert(stack("minecraft:apple", 1), true);
        check.accept("a pipe's trial insert leaves the butcher block empty", block.isEmpty());
        above.insert(stack("minecraft:apple", 1), false);
        check.accept("a pipe lays food but takes nothing uncut", !block.isEmpty() && drain(pos, Direction.DOWN) == 0);
        for (int i = 0; i < 4; i++) {
            ButcherBlock.chop(level, pos, block);
        }
        BarelyCoreItemStorage below = BarelyCoreTransfers.items(level, pos, Direction.DOWN);
        for (int i = 0; i < below.size(); i++) {
            below.extract(i, 64, true);
        }
        check.accept("and after a trial takes the slice", drain(pos, Direction.DOWN) == 1 && block.isEmpty());
    }

    /** Takes all a face gives up and says how many items that was. */
    private static int drain(BlockPos pos, Direction side) {
        BarelyCoreItemStorage storage = BarelyCoreTransfers.items(level, pos, side);
        int taken = 0;
        for (int i = 0; storage != null && i < storage.size(); i++) {
            taken += storage.extract(i, 64, false).getCount();
        }
        return taken;
    }
}
