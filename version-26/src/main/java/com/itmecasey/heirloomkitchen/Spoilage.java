package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.loader.Loader;
import com.itmecasey.heirloomkitchen.ModInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Food carries the game time it was made, rounded down to a step so that it stacks. Cold storage moves that time forward,
 * which slows the age. Food is stamped when a player carries it or it lies in kitchen storage.
 */
public final class Spoilage {
    static final TagKey<Item> FRESH = tag("spoils/fresh");
    static final TagKey<Item> COOKED = tag("spoils/cooked");
    static final TagKey<Item> PRODUCE = tag("spoils/produce");

    private Spoilage() {
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ModInfo.ID, path));
    }

    /** A composed meal spoils as its ingredients do; everything else by its tag. */
    static int kind(ItemStack stack) {
        Meal meal = stack.get(KitchenContent.MEAL.get());
        if (meal != null) {
            return meal.spoil();
        }
        // sliced food goes off as the whole one does
        if (Sliced.source(stack) != null) {
            stack = Sliced.whole(stack);
        }
        return stack.is(FRESH) ? Meal.FRESH : stack.is(PRODUCE) ? Meal.PRODUCE : stack.is(COOKED) ? Meal.COOKED : Meal.KEEPS;
    }

    public static boolean spoils(ItemStack stack) {
        return kind(stack) != Meal.KEEPS;
    }

    private static long staleAfter(ItemStack stack) {
        int kind = kind(stack);
        return Settings.days(kind == Meal.FRESH ? Settings.freshStaleDays.get()
                : kind == Meal.PRODUCE ? Settings.produceStaleDays.get() : Settings.cookedStaleDays.get());
    }

    private static long compostAfter(ItemStack stack) {
        int kind = kind(stack);
        return Settings.days(kind == Meal.FRESH ? Settings.freshCompostDays.get()
                : kind == Meal.PRODUCE ? Settings.produceCompostDays.get() : Settings.cookedCompostDays.get());
    }

    public static long step() {
        return Settings.days(Settings.spoilStepDays.get());
    }

    public static boolean stale(ItemStack stack, long now) {
        Long made = stack.get(KitchenContent.MADE.get());
        return Settings.spoilage.get() && made != null && spoils(stack) && now - made >= staleAfter(stack);
    }

    /** Stamps unmarked food, moves marked food by {@code slowed} ticks, and returns what a stack has become. */
    public static ItemStack age(ItemStack stack, long now, long slowed) {
        if (!Settings.spoilage.get() || stack.isEmpty() || !spoils(stack)) {
            return stack;
        }
        Long made = stack.get(KitchenContent.MADE.get());
        if (made == null) {
            stack.set(KitchenContent.MADE.get(), now - Math.floorMod(now, step()));
            return stack;
        }
        if (slowed > 0) {
            made = Math.min(now, made + slowed);
            stack.set(KitchenContent.MADE.get(), made);
        }
        return now - made >= compostAfter(stack) ? compost(stack.getCount()) : stack;
    }

    private static ItemStack compost(int count) {
        Identifier id = Identifier.tryParse(Settings.compostItem.get());
        Item item = id != null && BuiltInRegistries.ITEM.containsKey(id) ? BuiltInRegistries.ITEM.getValue(id) : Items.BONE_MEAL;
        return new ItemStack(item, count);
    }

    /** The container a spoiled stack leaves behind, such as a bucket or a bowl. */
    public static ItemStack container(ItemStack spoiled) {
        Meal meal = spoiled.get(KitchenContent.MEAL.get());
        if (meal != null) {
            return meal.emptied().copyWithCount(spoiled.getCount());
        }
        ItemStackTemplate remainder = spoiled.getItem().getCraftingRemainder(spoiled);
        if (remainder != null) {
            return remainder.create().copyWithCount(spoiled.getCount());
        }
        var useRemainder = spoiled.get(net.minecraft.core.component.DataComponents.USE_REMAINDER);
        return useRemainder == null ? ItemStack.EMPTY : useRemainder.convertInto().create().copyWithCount(spoiled.getCount());
    }

    /** Once a second: stamps what every player carries or has open, and turns what is too old into compost. */
    static void tick(MinecraftServer server) {
        if (server.getTickCount() % 20 != 0) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            ServerLevel level = player.level();
            long now = level.getGameTime();
            long slowed = 0;
            boolean underground = player.getBlockY() < level.getSeaLevel()
                    && player.getBlockY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, player.getBlockX(), player.getBlockZ()) - 4;
            // once per step, so carried food still stacks
            if (underground) {
                var data = Loader.savedData(player);
                long saved = data.getLongOr(ModInfo.ID + "_cellar", 0L) + Math.round(20 * (1 - Settings.undergroundRate.get()));
                if (saved >= step()) {
                    slowed = step();
                    saved -= step();
                }
                data.putLong(ModInfo.ID + "_cellar", saved);
            }
            var inventory = player.getInventory();
            for (int i = 0; i < inventory.getContainerSize(); i++) {
                ItemStack stack = inventory.getItem(i);
                ItemStack aged = age(stack, now, slowed);
                if (aged != stack) {
                    ItemStack back = container(stack);
                    inventory.setItem(i, aged);
                    if (!back.isEmpty()) {
                        player.handleExtraItemsCreatedOnUse(back);
                    }
                }
            }
            for (Slot slot : player.containerMenu.slots) {
                if (slot.container != inventory && slot.hasItem() && slot.mayPickup(player) && !(slot.container instanceof KitchenBlockEntity)) {
                    ItemStack stack = slot.getItem();
                    ItemStack aged = age(stack, now, 0);
                    if (aged != stack) {
                        ItemStack back = container(stack);
                        slot.set(aged);
                        if (!back.isEmpty()) {
                            player.handleExtraItemsCreatedOnUse(back);
                        }
                    }
                }
            }
        }
    }
}
