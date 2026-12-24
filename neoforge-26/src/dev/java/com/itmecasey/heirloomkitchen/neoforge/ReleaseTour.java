package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.compat.Pages;
import com.itmecasey.heirloomkitchen.neoforge.compat.jei.KitchenJeiPlugin;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;

import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.commands;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.server;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.shot;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.then;

/** Dev only: the in-game gallery captures, and every station's pages in the recipe viewer that is installed. */
public final class ReleaseTour {
    private static final String EASY = "string_cheese";
    private static int y;

    private ReleaseTour() {
    }

    private static ItemStack stack(String id) {
        return stack(id, 1);
    }

    private static ItemStack stack(String id, int count) {
        ItemStack stack = Meal.stack(Identifier.parse(id.contains(":") ? id : ModInfo.ID + ":" + id));
        if (stack.isEmpty()) {
            throw new IllegalArgumentException(id);
        }
        stack.setCount(count);
        return stack;
    }

    private static void log(String line) {
        System.out.println("KITCHEN-TOUR " + line);
    }

    private static void start(int width, int height) {
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            mc.getWindow().setWindowed(width, height);
            commands("time set noon", "weather clear", "gamerule advance_time false", "kill @e[type=!player]", "clear @p",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 14 minecraft:spruce_planks",
                    "fill -12 " + y + " 3 12 " + (y + 5) + " 3 minecraft:stone_bricks", "gamemode creative @p");
        });
        then(80, () -> {
            mc.gui.toastManager().clear();
            mc.options.guiScale().set(3);
            mc.player.getAbilities().flying = true;
            mc.player.onUpdateAbilities();
        });
    }

    private static KitchenBlockEntity station(MinecraftServer server, int x) {
        return (KitchenBlockEntity) server.overworld().getBlockEntity(new BlockPos(x, y, 2));
    }

    private static void fill(int x, int from, String... ids) {
        server(server -> {
            KitchenBlockEntity block = station(server, x);
            for (int i = 0; i < ids.length; i++) {
                if (!ids[i].isEmpty()) {
                    String[] parts = ids[i].split("\\*");
                    block.setItem(from + i, stack(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 1));
                }
            }
            block.sync();
        });
    }

    private static void place(int x, String block, boolean tall) {
        String at = "setblock " + x + " ";
        commands(at + y + " 2 heirloomkitchen:" + block + "[facing=north" + (tall ? ",half=lower]" : "]"));
        if (tall) {
            commands(at + (y + 1) + " 2 heirloomkitchen:" + block + "[facing=north,half=upper]");
        }
    }

    private static void screen(String name, int x) {
        then(20, () -> server(server -> {
            KitchenBlockEntity block = station(server, x);
            KitchenContent.MENU.open(server.getPlayerList().getPlayers().get(0), block.getDisplayName(),
                    new KitchenMenu.Open(block.getBlockPos(), block.station().ordinal()),
                    (id, inventory, player) -> block.createMenu(id, inventory, player));
        }));
        then(60, () -> {
            Minecraft.getInstance().gui.toastManager().clear();
            shot("gallery_" + name);
        });
        then(5, () -> Minecraft.getInstance().gui.setScreen(null));
    }

    static void gallery(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        start(2000, 744);
        then(10, () -> {
            mc.gui.hud.toggle();
            place(2, "kitchen_counter", false);
            place(1, "kitchen_counter", false);
            commands("setblock 2 " + (y + 1) + " 2 heirloomkitchen:mortar_and_pestle[facing=north]",
                    "setblock 1 " + (y + 1) + " 2 heirloomkitchen:mixing_bowl[facing=north]");
            place(0, "spice_rack", false);
            place(-1, "stove", false);
            fill(2, KitchenBlockEntity.INPUT, "minecraft:wheat*6");
            fill(2, KitchenBlockEntity.OUTPUT, "flour_sack*2");
            fill(1, KitchenBlockEntity.INPUT, "flour_sack", "minecraft:egg", "minecraft:sugar");
            fill(1, KitchenBlockEntity.OUTPUT, "cake_batter*2");
            fill(0, KitchenBlockEntity.STORAGE, "salt_jar", "cumin_jar", "nutmeg_jar", "paprika_jar", "clove_jar", "cinnamon_jar", "ginger_jar",
                    "saffron_jar", "turmeric_jar");
            fill(-1, KitchenBlockEntity.TOOL, "cooking_pot");
            fill(-1, KitchenBlockEntity.INPUT, "sliced/minecraft/brown_mushroom*6", "cream_jug*3", "empty_stew_bowl*3");
            fill(-1, KitchenBlockEntity.FUEL, "minecraft:coal*3");
            commands("tp @p 1.0 " + (y + 0.75) + " -0.4 0 26");
        });
        then(80, () -> shot("gallery_counter"));
        then(5, () -> {
            commands("fill -4 " + y + " 2 4 " + (y + 1) + " 2 minecraft:air", "kill @e[type=!player]");
            server(server -> {
                var level = server.overworld();
                for (int i = 0; i < 3; i++) {
                    BlockPos pos = new BlockPos(2 - i, y, 2);
                    level.setBlockAndUpdate(pos, Content.block("butcher_block").defaultBlockState());
                    ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
                    block.face(Direction.NORTH);
                    block.place(stack("minecraft:bread"), 4);
                    for (int n = 0; n < i * 2; n++) {
                        ButcherBlock.chop(level, pos, block);
                    }
                }
            });
            commands("tp @p 1.5 " + (y + 0.65) + " 0.2 0 38");
        });
        then(80, () -> shot("gallery_butcher_block"));
        then(5, () -> {
            commands("fill -4 " + y + " 2 4 " + (y + 1) + " 2 minecraft:air");
            place(3, "stove", false);
            place(1, "kitchen_counter", false);
            place(-1, "larder", true);
            place(-3, "aging_rack", true);
            fill(3, KitchenBlockEntity.TOOL, "cooking_pot");
            fill(3, KitchenBlockEntity.INPUT, "sliced/minecraft/brown_mushroom*6", "cream_jug*3", "empty_stew_bowl*3");
            fill(3, KitchenBlockEntity.FUEL, "minecraft:coal*3");
            fill(3, KitchenBlockEntity.OUTPUT, "mushroom_soup");
            fill(1, KitchenBlockEntity.INPUT, "cream_jug*4", "rennet*4");
            fill(1, KitchenBlockEntity.OUTPUT, "cream_cheese*2");
            fill(-1, KitchenBlockEntity.STORAGE, "cheddar*12", "butter*8", "yogurt*4", "minecraft:egg*16", "beef_stew", "apple_pie*2", "roast_chicken",
                    "croissant*6", "strawberry_jam*3", "orange_marmalade*2", "salami*5", "brie*4", "minecraft:carrot*20", "minecraft:beef*9", "cherry_pie",
                    "minecraft:apple*11", "cream_jug*4", "sourdough*3");
            fill(-3, KitchenBlockEntity.INPUT, "minecraft:porkchop*4", "salt*8");
            fill(-3, KitchenBlockEntity.OUTPUT, "prosciutto*2");
            fill(-3, KitchenBlockEntity.STORAGE, "gouda_wheel", "parmesan_wheel", "edam_wheel", "blue_cheese_wheel", "brie_wheel", "stilton_wheel", "salami*4",
                    "prosciutto*3", "dried_noodles*6", "swiss_wheel", "gruyere_wheel", "cheddar_wheel");
            commands("tp @p 0.5 " + y + " -2.5 0 8");
            server(server -> {
                var held = server.getPlayerList().getPlayers().get(0).getInventory();
                String[] carried = {"knife", "whisk", "minecraft:bread*5", "coffee", "cheeseburger*2", "", "", "", "", "minecraft:wheat*24", "minecraft:sugar*17",
                        "minecraft:egg*12", "minecraft:milk_bucket", "salt*9", "flour_sack*6", "minecraft:potato*21", "", "", "plate*8", "empty_mug*4",
                        "empty_stew_bowl*6"};
                for (int i = 0; i < carried.length; i++) {
                    if (!carried[i].isEmpty()) {
                        String[] parts = carried[i].split("\\*");
                        held.setItem(i, stack(parts[0], parts.length > 1 ? Integer.parseInt(parts[1]) : 1));
                    }
                }
            });
        });
        then(60, () -> shot("gallery_check"));
        screen("stove_screen", 3);
        screen("counter_screen", 1);
        screen("larder_screen", -1);
        screen("rack_screen", -3);
        done();
    }

    private static void bei(String name, Class<?>[] kinds, Object... values) {
        try {
            Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod(name, kinds).invoke(null, values);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void open(String station, String recipesOf) {
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new InventoryScreen(mc.player));
        if (BarelyCoreMods.isLoaded("bei")) {
            if (station != null) {
                bei("showCategories", new Class<?>[] {List.class}, List.of(ModInfo.ID + ":" + station));
            } else {
                bei("showRecipes", new Class<?>[] {ItemStack.class, boolean.class}, stack(recipesOf), false);
            }
        } else if (BarelyCoreMods.isLoaded("roughlyenoughitems")) {
            var search = me.shedaniel.rei.api.client.view.ViewSearchBuilder.builder();
            if (station != null) {
                search.addCategory(me.shedaniel.rei.api.common.category.CategoryIdentifier.of(Pages.category(station)));
            } else {
                search.addRecipesFor(me.shedaniel.rei.api.common.util.EntryStacks.of(stack(recipesOf)));
            }
            search.open();
        } else if (station != null) {
            KitchenJeiPlugin.show(station);
        } else {
            KitchenJeiPlugin.showMaking(stack(recipesOf));
        }
    }

    private static void easy(boolean on) {
        BarelyCoreConfigs.entries(ModInfo.ID).stream().filter(entry -> entry.name().equals("easyRecipes")).findFirst().orElseThrow().set(on);
        commands("reload");
    }

    private static void making(String name) {
        then(200, () -> server(server -> {
            long[] easy = {0, 0};
            server.getRecipeManager().getRecipes().forEach(holder -> {
                if (holder.value() instanceof KitchenShapeless made && made.easy()) {
                    easy[0]++;
                    easy[1] += made.display().size();
                }
            });
            log(name + ": easy recipes " + easy[0] + ", listed " + easy[1]);
        }));
        then(10, () -> open(null, EASY));
        then(40, () -> shot("viewer_" + name));
    }

    static void viewers(int floor) {
        y = floor;
        String viewer = BarelyCoreMods.isLoaded("bei") ? "bei" : BarelyCoreMods.isLoaded("roughlyenoughitems") ? "rei" : "jei";
        start(1280, 720);
        then(5, () -> easy(false));
        making(viewer + "_easy_off");
        then(5, () -> {
            List<String> hidden = Pages.hidden().stream().map(stack -> net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()).toList();
            log(Foods.all().size() + " dishes and drinks, " + Foods.all().keySet().stream().filter(dish -> !hidden.contains(dish)).count()
                    + " of them possible with what is installed");
        });
        for (String station : Pages.STATIONS) {
            then(5, () -> {
                log(viewer + " " + station + " pages=" + Pages.pages(station).size());
                open(station, null);
            });
            then(30, () -> {
                Minecraft.getInstance().gui.toastManager().clear();
                shot("viewer_" + viewer + "_" + station);
            });
        }
        then(5, () -> {
            Minecraft.getInstance().gui.setScreen(null);
            easy(true);
        });
        making(viewer + "_easy_on");
        then(5, () -> easy(false));
        then(100, () -> {
        });
        done();
    }

    private static void done() {
        then(20, () -> {
            log("DONE");
            Minecraft.getInstance().stop();
        });
    }
}
