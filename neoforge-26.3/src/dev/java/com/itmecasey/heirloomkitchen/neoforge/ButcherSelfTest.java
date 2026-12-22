package com.itmecasey.heirloomkitchen.neoforge;

import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SingleRecipeInput;

/** Dev only, in the block's package so it can drive the block entity: lays food down, chops it and takes it back. */
public final class ButcherSelfTest {
    private ButcherSelfTest() {
    }

    public static void run(ServerLevel level, BiConsumer<String, Boolean> check) {
        BlockPos pos = new BlockPos(0, 210, 0);
        level.setBlockAndUpdate(pos, Content.block("butcher_block").defaultBlockState());
        boolean entity = level.getBlockEntity(pos) instanceof ButcherBlockEntity;
        check.accept("butcher block has its block entity", entity);
        if (!entity) {
            return;
        }
        ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
        chop(level, pos, block, new ItemStack(Items.APPLE), "sliced_apple", 1, check);
        chop(level, pos, block, new ItemStack(Content.item("cheddar_wheel")), "cheddar", 4, check);
        check.accept("a stick has no chopping recipe", level.recipeAccess()
                .getRecipeFor(ButcherContent.TYPE.get(), new SingleRecipeInput(new ItemStack(Items.STICK)), level).isEmpty());
        check.accept("the knife is tagged as a knife", new ItemStack(Content.item("knife")).is(ButcherContent.KNIVES));
    }

    private static void chop(ServerLevel level, BlockPos pos, ButcherBlockEntity block, ItemStack food, String expected, int count,
            BiConsumer<String, Boolean> check) {
        var recipe = level.recipeAccess().getRecipeFor(ButcherContent.TYPE.get(), new SingleRecipeInput(food), level);
        check.accept(expected + " has a chopping recipe", recipe.isPresent());
        if (recipe.isEmpty()) {
            return;
        }
        block.place(food, recipe.get().value().chops());
        for (int i = 0; i < 3; i++) {
            ButcherBlock.chop(level, pos, block);
        }
        boolean stillWhole = ItemStack.isSameItem(block.food(), food) && block.chops() == 3;
        ButcherBlock.chop(level, pos, block);
        ItemStack out = block.take();
        check.accept(expected + " x" + count + " after four chops", stillWhole
                && out.is(Content.item(expected)) && out.getCount() == count && block.food().isEmpty());
    }
}
