package com.itmecasey.heirloomkitchen.neoforge;

import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;

import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.commands;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.server;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.shot;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.then;

/** Dev only: the pictures for sliced food, isometric block icons, plates of food only and the tools on the counter. */
public final class TodoTour {
    private static int y;

    private TodoTour() {
    }

    private static ItemStack stack(String id) {
        return Meal.stack(Identifier.parse(id.contains(":") ? id : "heirloomkitchen:" + id));
    }

    private static ItemStack slice(String id) {
        return Sliced.of(stack(id));
    }

    private static ItemStack meal(String vessel, String... foods) {
        return Meal.compose(stack(vessel), java.util.Arrays.stream(foods).map(TodoTour::stack).toList(), false);
    }

    private static List<ItemStack> meals() {
        return List.of(meal("plate", "minecraft:cooked_beef", "heirloomkitchen:sliced/minecraft/carrot", "heirloomkitchen:sourdough"),
                meal("plate", "heirloomkitchen:roast_duck", "minecraft:baked_potato"),
                meal("plate", "heirloomkitchen:sliced/minecraft/apple", "heirloomkitchen:sliced/heirloomkitchen/cheddar"),
                meal("empty_stew_bowl", "minecraft:cooked_salmon", "minecraft:bread", "heirloomkitchen:sliced/minecraft/beetroot"),
                meal("empty_mug", "minecraft:milk_bucket", "minecraft:cookie"),
                meal("empty_glass", "heirloomkitchen:apple_juice_glass", "minecraft:sweet_berries"));
    }

    private static Object bei(String type, String name, Class<?>[] kinds, Object... values) {
        try {
            return Class.forName("com.itmecasey.bei.client." + type).getMethod(name, kinds).invoke(null, values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void inventory() {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new InventoryScreen(mc.player));
    }

    private static void items(MinecraftServer server) {
        ServerPlayer player = server.getPlayerList().getPlayers().get(0);
        var held = player.getInventory();
        held.clearContent();
        String[] sliced = {"minecraft:apple", "minecraft:carrot", "minecraft:bread", "minecraft:cooked_beef", "minecraft:salmon",
                "minecraft:melon_slice", "cheddar", "croissant", "minecraft:brown_mushroom"};
        for (int i = 0; i < sliced.length; i++) {
            held.setItem(i, slice(sliced[i]));
        }
        String[] whole = {"minecraft:apple", "minecraft:carrot", "minecraft:bread", "minecraft:cooked_beef", "minecraft:salmon",
                "minecraft:melon_slice", "cheddar", "croissant", "minecraft:brown_mushroom"};
        for (int i = 0; i < whole.length; i++) {
            held.setItem(9 + i, stack(whole[i]));
        }
        String[] blocks = {"mixing_bowl", "butter_churn", "cheese_press", "mortar_and_pestle", "cheddar_wheel", "brie_wheel",
                "kitchen_counter", "spice_rack", "larder"};
        for (int i = 0; i < blocks.length; i++) {
            held.setItem(18 + i, stack(blocks[i]));
        }
        List<ItemStack> meals = meals();
        for (int i = 0; i < meals.size(); i++) {
            held.setItem(27 + i, meals.get(i));
        }
    }

    private static KitchenBlockEntity counter(MinecraftServer server, int x) {
        return (KitchenBlockEntity) server.overworld().getBlockEntity(new BlockPos(x, y, 2));
    }

    static void plan(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            commands("time set noon", "weather clear", "kill @e[type=!player]",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 8 minecraft:smooth_stone", "tp @p 0.0 " + y + " -1.0 0 10");
            server(server -> {
                server.getPlayerList().getPlayers().get(0).setGameMode(GameType.SURVIVAL);
                items(server);
            });
        });
        then(40, TodoTour::inventory);
        then(40, () -> mc.gui.toastManager().clear());
        then(10, () -> shot("todo_icons"));
        then(5, () -> {
            bei("ViewerFacade", "setSearchText", new Class<?>[] {String.class}, "sliced");
        });
        then(30, () -> {
            System.out.println("KITCHEN-TOUR bei lists for 'sliced': " + bei("ViewerFacade", "filtered", new Class<?>[0]));
            mc.gui.toastManager().clear();
            shot("todo_bei_search");
        });
        then(5, () -> {
            bei("ViewerFacade", "setSearchText", new Class<?>[] {String.class}, "");
            bei("ViewerFacade", "showRecipes", new Class<?>[] {ItemStack.class, boolean.class}, slice("minecraft:apple"), false);
        });
        then(30, () -> shot("todo_bei_sliced_apple_made"));
        then(5, () -> {
            inventory();
            bei("ViewerFacade", "showRecipes", new Class<?>[] {ItemStack.class, boolean.class}, stack("fish_sandwich"), false);
        });
        then(30, () -> shot("todo_bei_fish_sandwich"));
        then(5, () -> {
            inventory();
            bei("ViewerFacade", "showRecipes", new Class<?>[] {ItemStack.class, boolean.class}, stack("cheeseburger"), false);
        });
        then(30, () -> shot("todo_bei_cheeseburger"));
        then(5, () -> {
            inventory();
            bei("ViewerFacade", "showRecipes", new Class<?>[] {ItemStack.class, boolean.class}, stack("minecraft:apple"), true);
        });
        then(30, () -> shot("todo_bei_apple_uses"));
        // the counter tools: resting, then mid stroke
        then(5, () -> {
            mc.gui.setScreen(null);
            mc.gui.hud.toggle();
            for (int x = -2; x <= 1; x++) {
                commands("setblock " + x + " " + y + " 2 heirloomkitchen:kitchen_counter[facing=north]");
            }
            commands("setblock 1 " + (y + 1) + " 2 heirloomkitchen:mixing_bowl[facing=north]",
                    "setblock 0 " + (y + 1) + " 2 heirloomkitchen:butter_churn[facing=north]",
                    "setblock -1 " + (y + 1) + " 2 heirloomkitchen:cheese_press[facing=north]",
                    "setblock -2 " + (y + 1) + " 2 heirloomkitchen:mortar_and_pestle[facing=north]",
                    "gamemode creative @p", "tp @p -0.2 " + (y + 0.9) + " 0.1 0 30");
            server(server -> {
                counter(server, 1).setItem(KitchenBlockEntity.INPUT, stack("minecraft:egg"));
                counter(server, 1).setItem(KitchenBlockEntity.INPUT + 1, stack("heirloomorchards:olive_oil"));
                counter(server, 1).setItem(KitchenBlockEntity.INPUT + 2, stack("heirloomorchards:lemon_juice"));
                counter(server, 0).setItem(KitchenBlockEntity.INPUT, stack("minecraft:milk_bucket"));
                counter(server, -1).setItem(KitchenBlockEntity.INPUT, stack("curds"));
                counter(server, -1).setItem(KitchenBlockEntity.INPUT + 1, stack("salt"));
                ItemStack wheat = stack("minecraft:wheat");
                wheat.setCount(3);
                counter(server, -2).setItem(KitchenBlockEntity.INPUT, wheat);
            });
        });
        then(40, () -> shot("todo_counter_tools"));
        then(5, () -> server(server -> {
            counter(server, 0).stroke(server.overworld());
            counter(server, -1).stroke(server.overworld());
            counter(server, -2).stroke(server.overworld());
            counter(server, 1).stroke(server.overworld());
        }));
        then(4, () -> shot("todo_counter_working"));
        // sliced food lying on butcher blocks
        then(20, () -> {
            commands("fill -3 " + y + " 2 2 " + (y + 1) + " 2 minecraft:air");
            for (int x = -2; x <= 1; x++) {
                commands("setblock " + x + " " + y + " 2 heirloomkitchen:butcher_block[facing=north]");
            }
            commands("tp @p 0.0 " + (y + 0.9) + " 0.4 0 45");
            server(server -> {
                String[] foods = {"minecraft:apple", "minecraft:bread", "minecraft:cooked_beef"};
                for (int i = 0; i < foods.length; i++) {
                    ((ButcherBlockEntity) server.overworld().getBlockEntity(new BlockPos(1 - i, y, 2))).place(slice(foods[i]), 0);
                }
                ((ButcherBlockEntity) server.overworld().getBlockEntity(new BlockPos(-2, y, 2))).place(stack("cheddar_wheel"), 4);
            });
        });
        then(40, () -> shot("todo_butcher_sliced"));
        // meals in frames
        then(10, () -> {
            commands("fill -5 " + y + " 2 5 " + (y + 2) + " 2 minecraft:air",
                    "fill -4 " + y + " 3 4 " + (y + 2) + " 3 minecraft:stripped_oak_log", "tp @p 0.0 " + y + " 0.3 0 0");
            server(server -> {
                List<ItemStack> meals = meals();
                for (int i = 0; i < meals.size(); i++) {
                    ItemFrame frame = new ItemFrame(server.overworld(), new BlockPos(2 - i % 3 * 2, y + 1 + (i < 3 ? 1 : 0), 2),
                            Direction.NORTH);
                    frame.setItem(meals.get(i), false);
                    server.overworld().addFreshEntity(frame);
                }
            });
        });
        then(40, () -> shot("todo_meals"));
        then(10, () -> {
            System.out.println("KITCHEN-TOUR DONE");
            mc.stop();
        });
    }
}
