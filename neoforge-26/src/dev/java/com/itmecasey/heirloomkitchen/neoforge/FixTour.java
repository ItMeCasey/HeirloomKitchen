package com.itmecasey.heirloomkitchen.neoforge;

import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.HopperBlockEntity;

import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.commands;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.server;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.shot;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.then;

/** Dev only: batches that differ waiting at a counter, and a sliced dish's tooltip and buffs, in a real client. */
public final class FixTour {
    private static int y;

    private FixTour() {
    }

    private static ItemStack stack(String id) {
        return Meal.stack(Identifier.parse(id.contains(":") ? id : "heirloomkitchen:" + id));
    }

    private static void log(String line) {
        System.out.println("KITCHEN-TOUR " + line);
    }

    private static String describe(ItemStack stack) {
        return stack.isEmpty() ? "empty" : stack.getCount() + " " + BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()
                + " stars=" + Grade.of(stack);
    }

    private static KitchenBlockEntity counter(net.minecraft.server.MinecraftServer server) {
        return (KitchenBlockEntity) server.overworld().getBlockEntity(new BlockPos(0, y, 2));
    }

    private static void load(int stars) {
        server(server -> {
            ItemStack flour = Grade.mark(stack("flour_sack"), stars, false);
            counter(server).setItem(KitchenBlockEntity.INPUT, flour);
            counter(server).setItem(KitchenBlockEntity.INPUT + 1, stack("butter"));
        });
    }

    private static void slots(String when) {
        server(server -> log(when + ": result=" + describe(counter(server).getItem(KitchenBlockEntity.OUTPUT))
                + " input=" + describe(counter(server).getItem(KitchenBlockEntity.INPUT))
                + " queue=" + counter(server).queued().stream().map(FixTour::describe).toList()));
    }

    private static void open() {
        server(server -> {
            KitchenBlockEntity block = counter(server);
            KitchenContent.MENU.open(server.getPlayerList().getPlayers().get(0), block.getDisplayName(),
                    new KitchenMenu.Open(block.getBlockPos(), block.station().ordinal()),
                    (id, inventory, player) -> block.createMenu(id, inventory, player));
        });
    }

    /** Puts the game's own idea of the mouse over an inventory slot; the desktop cursor is not touched. */
    private static void hover(int index) {
        Minecraft mc = Minecraft.getInstance();
        AbstractContainerScreen<?> screen = (AbstractContainerScreen<?>) mc.gui.screen();
        var slot = screen.getMenu().slots.stream()
                .filter(s -> s.container == mc.player.getInventory() && s.getContainerSlot() == index).findFirst().orElseThrow();
        double scale = (double) mc.getWindow().getScreenWidth() / mc.getWindow().getGuiScaledWidth();
        try {
            for (String[] axis : new String[][] {{"xpos", "x"}, {"ypos", "y"}}) {
                Field field = mc.mouseHandler.getClass().getDeclaredField(axis[0]);
                field.setAccessible(true);
                field.setDouble(mc.mouseHandler, scale * (axis[1].equals("x") ? corner(screen, "leftPos") + slot.x + 8
                        : corner(screen, "topPos") + slot.y + 8));
            }
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static int corner(AbstractContainerScreen<?> screen, String name) throws ReflectiveOperationException {
        Field field = AbstractContainerScreen.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.getInt(screen);
    }

    private static void tooltip(int index) {
        Minecraft mc = Minecraft.getInstance();
        ItemStack stack = mc.player.getInventory().getItem(index);
        log("tooltip " + index + ": " + stack.getTooltipLines(Item.TooltipContext.of(mc.level), mc.player, TooltipFlag.NORMAL)
                .stream().map(line -> line.getString()).toList());
    }

    private static void effects(String when) {
        server(server -> {
            ServerPlayer player = server.getPlayerList().getPlayers().get(0);
            log(when + ": food=" + player.getFoodData().getFoodLevel() + " effects=" + player.getActiveEffects().stream()
                    .map(e -> e.getEffect().getRegisteredName() + " amp " + e.getAmplifier() + " ticks " + e.getDuration()).toList()
                    + " held=" + describe(player.getMainHandItem()));
        });
    }

    private static HopperBlockEntity hopperAt(net.minecraft.server.MinecraftServer server, int x, int height) {
        return (HopperBlockEntity) server.overworld().getBlockEntity(new BlockPos(x, height, 3));
    }

    private static void put(net.minecraft.server.MinecraftServer server, int x, int height, ItemStack... contents) {
        for (int i = 0; i < contents.length; i++) {
            hopperAt(server, x, height).setItem(i, contents[i]);
        }
    }

    static void plan(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            commands("time set noon", "weather clear", "kill @e[type=!player]", "clear @p",
                    "fill -6 " + (y - 1) + " -4 6 " + (y - 1) + " 6 minecraft:smooth_stone",
                    "setblock 0 " + y + " 2 heirloomkitchen:kitchen_counter[facing=north]",
                    "tp @p 0.0 " + y + " 0.3 0 30");
        });
        then(20, () -> load(1));
        then(260, () -> slots("first plain batch"));
        then(1, () -> load(1));
        then(260, () -> slots("second plain batch (should merge)"));
        then(1, () -> load(5));
        then(260, () -> slots("five star flour batch (should queue)"));
        then(1, FixTour::open);
        then(30, () -> shot("fix_queue_behind"));
        then(5, () -> {
            mc.gui.setScreen(null);
            server(server -> counter(server).setItem(KitchenBlockEntity.OUTPUT, ItemStack.EMPTY));
        });
        then(20, () -> slots("after emptying the result slot (next lot up)"));
        then(1, FixTour::open);
        then(30, () -> shot("fix_queue_promoted"));
        // a dish sliced the way a player does it, on the butcher block
        then(5, () -> {
            mc.gui.setScreen(null);
            commands("setblock 2 " + y + " 2 heirloomkitchen:butcher_block[facing=north]");
            server(server -> {
                var level = server.overworld();
                ServerPlayer player = server.getPlayerList().getPlayers().get(0);
                player.setGameMode(GameType.SURVIVAL);
                player.getInventory().clearContent();
                BlockPos pos = new BlockPos(2, y, 2);
                ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
                String[] dishes = {"apple_pie", "salami"};
                for (int i = 0; i < dishes.length; i++) {
                    boolean laid = ButcherBlock.lay(level, pos, block, Grade.mark(stack(dishes[i]), 5, false), player);
                    for (int n = 0; n < Settings.sliceChops.get(); n++) {
                        ButcherBlock.chop(level, pos, block);
                    }
                    ItemStack out = block.take();
                    log("chopped " + dishes[i] + ": laid=" + laid + " got " + describe(out) + " from " + Sliced.source(out));
                    player.getInventory().setItem(i, out);
                }
                player.getInventory().setItem(2, Grade.mark(stack("apple_pie"), 5, false));
                player.getFoodData().setFoodLevel(4);
                player.removeAllEffects();
            });
        });
        then(20, () -> {
            mc.player.getInventory().setSelectedSlot(0);
            mc.gui.setScreen(new InventoryScreen(mc.player));
        });
        then(10, () -> {
            mc.gui.toastManager().clear();
            hover(0);
        });
        then(10, () -> {
            tooltip(0);
            tooltip(2);
            shot("fix_tooltip_sliced_pie");
        });
        then(5, () -> hover(1));
        then(10, () -> {
            tooltip(1);
            shot("fix_tooltip_sliced_salami");
        });
        then(5, () -> {
            mc.gui.setScreen(null);
            effects("before eating");
        });
        then(10, () -> {
            mc.options.keyUse.setDown(true);
            mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND);
        });
        then(50, () -> {
            mc.options.keyUse.setDown(false);
            effects("after eating the sliced pie");
        });
        then(10, () -> mc.gui.setScreen(new InventoryScreen(mc.player)));
        then(20, () -> {
            mc.gui.toastManager().clear();
            shot("fix_effects");
        });
        then(5, () -> server(server -> {
            var api = new com.itmecasey.heirloomkitchen.neoforge.script.Scripts.Api("SERVER");
            log("script foods: " + api.foods().size() + " ids, first " + api.foods().get(0)
                    + ", food(first) " + api.food(api.foods().get(0)));
        }));
        // hoppers on the game's own ticks: a tall smoker fed through its top half, a churned counter and a butcher block
        then(5, () -> {
            mc.gui.setScreen(null);
            server(server -> server.getPlayerList().getPlayers().get(0).setGameMode(GameType.CREATIVE));
            commands("fill -6 " + y + " -4 6 " + (y + 4) + " 8 minecraft:air",
                    "setblock -3 " + (y + 1) + " 3 heirloomkitchen:wood_smoker[facing=north,half=lower]",
                    "setblock -3 " + (y + 2) + " 3 heirloomkitchen:wood_smoker[facing=north,half=upper]",
                    "setblock -3 " + y + " 3 minecraft:hopper",
                    "setblock -3 " + (y + 3) + " 3 minecraft:hopper[facing=down]",
                    "setblock -4 " + (y + 2) + " 3 minecraft:hopper[facing=east]",
                    "setblock 0 " + (y + 1) + " 3 heirloomkitchen:kitchen_counter[facing=north]",
                    "setblock 0 " + (y + 2) + " 3 heirloomkitchen:butter_churn[facing=north]",
                    "setblock 0 " + (y + 3) + " 3 minecraft:hopper[facing=down]",
                    "setblock 2 " + (y + 1) + " 3 heirloomkitchen:butcher_block[facing=north]",
                    "setblock 2 " + y + " 3 minecraft:hopper",
                    "setblock 2 " + (y + 2) + " 3 minecraft:hopper[facing=down]",
                    "tp @p -0.5 " + (y + 1) + " -2.0 0 0");
        });
        then(10, () -> server(server -> {
            put(server, -3, y + 3, stack("minecraft:beef"), stack("salt"));
            put(server, -4, y + 2, stack("minecraft:coal"));
            put(server, 0, y + 3, stack("minecraft:milk_bucket"));
            put(server, 2, y + 2, stack("cheddar_wheel"));
        }));
        then(40, () -> server(server -> {
            var level = server.overworld();
            BlockPos pos = new BlockPos(2, y + 1, 3);
            for (int i = 0; i < 4; i++) {
                ButcherBlock.chop(level, pos, (ButcherBlockEntity) level.getBlockEntity(pos));
            }
            log("counter under churn holds " + describe(((KitchenBlockEntity) level.getBlockEntity(new BlockPos(0, y + 1, 3)))
                    .getItem(KitchenBlockEntity.INPUT)));
        }));
        then(20, () -> shot("fix_hoppers"));
        then(1400, () -> server(server -> {
            log("smoker's bottom hopper: " + describe(hopperAt(server, -3, y).getItem(0)));
            log("butcher block's bottom hopper: " + describe(hopperAt(server, 2, y).getItem(0)));
        }));
        then(20, () -> {
            log("DONE");
            mc.stop();
        });
    }
}
