package com.itmecasey.heirloomkitchen.neoforge;

import java.lang.reflect.Field;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.commands;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.server;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.shot;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.then;

/** Dev only: every block that holds something, pictured empty, partly filled and full; hoppers, a chunk reload and wheels. */
public final class HoldTour {
    private static final String[] FOODS = {"cheddar", "salami", "butter", "minecraft:apple", "flour_sack", "minecraft:carrot"};
    private static int y;

    private HoldTour() {
    }

    private static BlockPos at() {
        return new BlockPos(0, y, 4);
    }

    private static ItemStack stack(String id, int count) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id.contains(":") ? id : "heirloomkitchen:" + id)));
        stack.setCount(Math.min(count, stack.getMaxStackSize()));
        return stack;
    }

    private static KitchenBlockEntity station(MinecraftServer server) {
        return (KitchenBlockEntity) server.overworld().getBlockEntity(at());
    }

    private static void look(Vec3 eye, Vec3 target) {
        Vec3 d = target.subtract(eye);
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
        double pitch = Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        Minecraft mc = Minecraft.getInstance();
        mc.player.getAbilities().flying = true;
        mc.player.onUpdateAbilities();
        commands("tp @p " + eye.x + " " + (eye.y - mc.player.getEyeHeight()) + " " + eye.z + " " + yaw + " " + pitch);
    }

    /** Three quarters from above, for open tops; or nearly straight on, for open fronts. */
    private static void view(String kind) {
        switch (kind) {
            case "top" -> look(new Vec3(-0.15, y + 2.15, 3.35), new Vec3(0.5, y + 0.9, 4.45));
            case "front" -> look(new Vec3(0.2, y + 1.15, 2.7), new Vec3(0.5, y + 0.5, 4.4));
            case "tall" -> look(new Vec3(-0.1, y + 1.85, 2.0), new Vec3(0.5, y + 1.0, 4.4));
            default -> look(new Vec3(0.15, y + 1.0, 3.0), new Vec3(0.5, y + 0.5, 4.8));
        }
    }

    /** A second, close picture of the places that are small in the first one. */
    private static void close(String name) {
        then(2, () -> {
            switch (name) {
                case "still" -> look(new Vec3(-0.1, y + 0.75, 3.35), new Vec3(0.2, y + 0.1, 4.15));
                case "larder" -> look(new Vec3(0.4, y + 1.75, 3.15), new Vec3(0.5, y + 1.5, 4.3));
                case "smoker" -> look(new Vec3(0.4, y + 0.7, 3.0), new Vec3(0.5, y + 0.4, 4.4));
                default -> look(new Vec3(0.35, y + 2.45, 3.85), new Vec3(0.5, y + 1.1, 4.5));
            }
        });
    }

    private static void place(String block, boolean tall, String tool, String kind) {
        then(5, () -> {
            commands("fill -3 " + y + " 3 3 " + (y + 3) + " 6 minecraft:air", "kill @e[type=item]");
            String id = "heirloomkitchen:" + block + "[facing=north";
            if (tall) {
                commands("setblock 0 " + y + " 4 " + id + ",half=lower]", "setblock 0 " + (y + 1) + " 4 " + id + ",half=upper]");
            } else {
                commands("setblock 0 " + y + " 4 " + id + "]");
            }
            if (tool != null) {
                commands("setblock 0 " + (y + 1) + " 4 heirloomkitchen:" + tool + "[facing=north]");
            }
            view(kind);
        });
    }

    /** {@code inputs} ingredients of {@code count} each; when full, the result, returns, tool, fuel and waiting lots too. */
    private static void fill(int inputs, int count, boolean full, String tool, String fuel) {
        then(10, () -> server(server -> {
            KitchenBlockEntity block = station(server);
            for (int i = 0; i < inputs; i++) {
                block.setItem(KitchenBlockEntity.INPUT + i, stack(FOODS[i], count));
            }
            if (full) {
                block.setItem(KitchenBlockEntity.OUTPUT, stack("apple_pie", 16));
                block.setItem(KitchenBlockEntity.LEFTOVER, stack("empty_stew_bowl", 3));
                if (tool != null) {
                    block.setItem(KitchenBlockEntity.TOOL, stack(tool, 1));
                }
                if (fuel != null) {
                    block.setItem(KitchenBlockEntity.FUEL, stack(fuel, 12));
                }
                queue(block, stack("cheddar_wheel", 1), stack("beef_stew", 2));
            }
        }));
    }

    @SuppressWarnings("unchecked")
    private static void queue(KitchenBlockEntity block, ItemStack... lots) {
        try {
            Field field = KitchenBlockEntity.class.getDeclaredField("queue");
            field.setAccessible(true);
            ((List<ItemStack>) field.get(block)).addAll(List.of(lots));
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        block.setChanged();
    }

    private static void station(String name, String block, boolean tall, String counterTool, String kind, String tool, String fuel) {
        place(block, tall, counterTool, kind);
        then(15, () -> shot(name + "_0_empty"));
        fill(2, 1, false, null, null);
        then(15, () -> shot(name + "_1_part"));
        fill(6, 12, true, tool, fuel);
        then(20, () -> shot(name + "_2_full"));
        if (name.equals("still") || name.equals("smoker") || name.equals("grill") || name.startsWith("counter_m")) {
            close(name);
            then(15, () -> shot(name + "_3_close"));
        }
    }

    private static void storage(String name, String block, boolean tall, String kind, String[] things) {
        place(block, tall, null, kind);
        then(15, () -> shot(name + "_0_empty"));
        for (int count : new int[] {3, things.length}) {
            then(10, () -> server(server -> {
                for (int i = 0; i < count; i++) {
                    station(server).setItem(KitchenBlockEntity.STORAGE + i, stack(things[i], 1 + i * 2));
                }
            }));
            then(20, () -> shot(name + (count == 3 ? "_1_part" : "_2_full")));
        }
        if (tall) {
            close(name);
            then(15, () -> shot(name + "_3_close"));
        }
    }

    /** Food put in through the block's own screen, as a player does it. */
    private static void menu(String block) {
        place(block, true, null, "tall");
        then(10, () -> server(server -> {
            var player = server.getPlayerList().getPlayers().get(0);
            player.getInventory().setItem(9, stack("salami", 5));
            player.getInventory().setItem(10, stack("apple_pie", 3));
        }));
        then(10, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gameMode.useItemOn(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.phys.BlockHitResult(
                    new Vec3(0.5, y + 0.5, 4.1), net.minecraft.core.Direction.NORTH, new net.minecraft.core.BlockPos(0, y, 4), false));
        });
        then(20, () -> {
            Minecraft mc = Minecraft.getInstance();
            var menu = mc.player.containerMenu;
            for (var slot : List.copyOf(menu.slots)) {
                if (slot.container == mc.player.getInventory() && slot.hasItem()) {
                    mc.gameMode.handleContainerInput(menu.containerId, slot.index, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, mc.player);
                }
            }
        });
        then(10, () -> shot("menu_" + block + "_screen"));
        then(2, () -> Minecraft.getInstance().player.closeContainer());
        then(20, () -> shot("menu_" + block));
    }

    private static void butcher() {
        place("butcher_block", false, null, "top");
        then(15, () -> shot("butcher_0_empty"));
        for (int count : new int[] {1, 3, 6}) {
            then(10, () -> server(server -> {
                ButcherBlockEntity block = (ButcherBlockEntity) server.overworld().getBlockEntity(at());
                block.place(stack(FOODS[3], 1), 4);
                for (int i = 1; i < count; i++) {
                    block.add(stack(FOODS[i - 1], 1), 4);
                }
            }));
            then(20, () -> shot("butcher_" + count + "_foods"));
        }
        then(10, () -> server(server -> ((ButcherBlockEntity) server.overworld().getBlockEntity(at())).place(stack("cheddar_wheel", 1), 4)));
        then(20, () -> shot("butcher_wheel"));
    }

    private static void feast() {
        station("feast_prep", "feast_table", false, null, "top", "knife", null);
        place("feast_table", false, null, "top");
        then(10, () -> server(server -> station(server).serve(stack("harvest_feast", 1))));
        then(30, () -> shot("feast_served_8"));
        then(5, () -> server(server -> {
            for (int i = 0; i < 6; i++) {
                station(server).eatServing();
            }
        }));
        then(20, () -> shot("feast_served_2"));
    }

    private static void hoppers() {
        place("grill", false, null, "top");
        then(10, () -> {
            commands("setblock 0 " + (y + 1) + " 4 minecraft:hopper[facing=down]");
            server(server -> ((net.minecraft.world.level.block.entity.HopperBlockEntity) server.overworld().getBlockEntity(at().above()))
                    .setItem(0, stack("cheddar", 3)));
        });
        then(60, () -> {
            commands("setblock 0 " + (y + 1) + " 4 minecraft:air");
        });
        then(15, () -> shot("hopper_in"));
        // chunk reload: far enough away that the client forgets the chunk, then back
        then(5, () -> commands("tp @p 2000.0 " + (y + 2) + " 2000.0"));
        then(100, () -> view("top"));
        then(100, () -> shot("after_reload"));
        then(5, () -> server(server -> station(server).setItem(KitchenBlockEntity.INPUT, ItemStack.EMPTY)));
        then(20, () -> shot("after_take"));
    }

    private static void wheels() {
        then(5, () -> {
            commands("fill -3 " + y + " 3 3 " + (y + 3) + " 6 minecraft:air");
            for (int i = 0; i < 4; i++) {
                commands("setblock " + (2 - i) + " " + y + " 4 heirloomkitchen:cheddar_wheel[facing=north,slices=" + i + "]");
            }
            look(new Vec3(0.5, y + 1.8, 2.5), new Vec3(0.5, y + 0.2, 4.5));
        });
        then(30, () -> shot("wheels_0_to_3_taken"));
    }

    static void plan(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            mc.getWindow().setWindowed(1280, 720);
            mc.gui.hud.toggle();
            commands("time set noon", "weather clear", "gamerule advance_time false", "kill @e[type=!player]", "clear @p",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 14 minecraft:smooth_stone", "gamemode creative @p");
        });
        then(40, () -> mc.gui.toastManager().clear());
        station("counter", "kitchen_counter", false, null, "top", "knife", null);
        for (String tool : List.of("mixing_bowl", "mortar_and_pestle", "cheese_press", "butter_churn")) {
            station("counter_" + tool, "kitchen_counter", false, tool, "top", null, null);
        }
        butcher();
        station("stove", "stove", false, null, "top", "cooking_pot", "minecraft:coal");
        station("oven", "oven", false, null, "oven", null, "minecraft:coal");
        station("grill", "grill", false, null, "top", null, "minecraft:coal");
        station("smoker", "wood_smoker", true, null, "tall", null, "minecraft:coal");
        station("still", "still", false, null, "top", null, "minecraft:coal");
        station("rack", "aging_rack", true, null, "tall", null, null);
        then(10, () -> server(server -> {
            for (int i = 0; i < Station.RACK.storage; i++) {
                station(server).setItem(KitchenBlockEntity.STORAGE + i, stack(new String[] {"cheddar_wheel", "salami", "gouda", "brie_wheel",
                    "prosciutto", "stilton", "edam_wheel", "parmesan", "swiss"}[i % 9], 1 + i % 3));
            }
        }));
        then(20, () -> shot("rack_3_storage"));
        then(2, () -> look(new Vec3(2.0, y + 2.1, 2.6), new Vec3(0.5, y + 1.0, 4.5)));
        then(15, () -> shot("rack_4_side"));
        menu("aging_rack");
        menu("larder");
        feast();
        storage("larder", "larder", true, "tall", new String[] {"beef_stew", "salt_jar", "cheddar", "salami", "apple_pie", "butter",
            "flour_sack", "cheddar_wheel", "red_wine", "cumin_jar", "cheesecake", "pretzel", "minecraft:apple"});
        storage("spice_rack", "spice_rack", false, "front", new String[] {"salt_jar", "cumin_jar", "nutmeg_jar", "paprika_jar",
            "clove_jar", "cinnamon_jar", "ginger_jar", "saffron_jar", "turmeric_jar"});
        for (String closed : List.of("cellar_barrel", "ice_box")) {
            place(closed, closed.equals("ice_box"), null, "tall");
            fill(6, 12, true, null, null);
            then(20, () -> shot("closed_" + closed));
        }
        hoppers();
        wheels();
        then(20, () -> {
            System.out.println("KITCHEN-TOUR DONE");
            mc.stop();
        });
    }
}
