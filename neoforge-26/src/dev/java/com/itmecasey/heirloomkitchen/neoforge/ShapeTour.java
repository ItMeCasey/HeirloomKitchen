package com.itmecasey.heirloomkitchen.neoforge;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.commands;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.server;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.shot;
import static com.itmecasey.heirloomkitchen.neoforge.ChopTour.then;

/**
 * Dev only: every block state with its outline under the crosshair, standing on the wheels, the crack overlay, the spice
 * rack, the tools in the player's own hand and the mixing bowl's viewer pages.
 */
public final class ShapeTour {
    private static int y;

    private ShapeTour() {
    }

    private static void log(String line) {
        System.out.println("KITCHEN-TOUR " + line);
    }

    private static BlockPos at() {
        return new BlockPos(0, y, 4);
    }

    private static void clear() {
        commands("fill -3 " + y + " 2 3 " + (y + 2) + " 6 minecraft:air", "kill @e[type=item]");
    }

    /** Stands the player so that their eyes are at {@code eye} and they look at {@code target}, hovering. */
    private static void look(Vec3 eye, Vec3 target) {
        Vec3 d = target.subtract(eye);
        double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
        double pitch = Math.toDegrees(-Math.atan2(d.y, Math.sqrt(d.x * d.x + d.z * d.z)));
        Minecraft mc = Minecraft.getInstance();
        mc.player.getAbilities().flying = true;
        mc.player.onUpdateAbilities();
        commands("tp @p " + eye.x + " " + (eye.y - mc.player.getEyeHeight()) + " " + eye.z + " " + yaw + " " + pitch);
    }

    private static Vec3 middle(BlockPos pos) {
        AABB best = null;
        Minecraft mc = Minecraft.getInstance();
        for (AABB box : mc.level.getBlockState(pos).getShape(mc.level, pos).toAabbs()) {
            if (best == null || box.getXsize() * box.getYsize() * box.getZsize() > best.getXsize() * best.getYsize() * best.getZsize()) {
                best = box;
            }
        }
        return best == null ? Vec3.atCenterOf(pos) : best.getCenter().add(pos.getX(), pos.getY(), pos.getZ());
    }

    /** One picture of a state with the crosshair on it. */
    private static void outline(String name, String block, String properties, boolean upper) {
        String id = "heirloomkitchen:" + block;
        boolean tool = Content.block(block) instanceof CounterToolBlock;
        boolean wheel = block.endsWith("_wheel");
        then(2, () -> {
            clear();
            if (tool) {
                commands("setblock 0 " + y + " 4 heirloomkitchen:kitchen_counter[facing=north]",
                        "setblock 0 " + (y + 1) + " 4 " + id + "[" + properties + "]");
            } else if (Content.block(block) instanceof TallStationBlock) {
                commands("setblock 0 " + y + " 4 " + id + "[" + properties + ",half=lower]",
                        "setblock 0 " + (y + 1) + " 4 " + id + "[" + properties + ",half=upper]");
            } else {
                commands("setblock 0 " + y + " 4 " + id + "[" + properties + "]");
            }
        });
        then(4, () -> {
            BlockPos pos = tool || upper ? at().above() : at();
            Vec3 centre = new Vec3(0.5, pos.getY() + 0.4, 4.5);
            look(centre.add(wheel ? new Vec3(-0.55, 1.25, -0.8) : new Vec3(-1.15, 0.85, -1.55)), middle(pos));
        });
        then(6, () -> {
            Minecraft mc = Minecraft.getInstance();
            BlockPos pos = tool || upper ? at().above() : at();
            boolean hit = mc.hitResult instanceof BlockHitResult result && result.getBlockPos().equals(pos);
            BlockState state = mc.level.getBlockState(pos);
            log("outline " + name + " " + state + " hit=" + hit + " bounds=" + state.getShape(mc.level, pos).bounds());
            shot(name);
        });
    }

    /** Drops the player onto the block and logs how far above its floor they come to rest. */
    private static void stand(String block) {
        then(2, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:" + block);
        });
        then(3, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.getAbilities().flying = false;
            mc.player.onUpdateAbilities();
            commands("tp @p 0.5 " + (y + 1.3) + " 4.5 0 60");
        });
        then(30, () -> log("stands on " + block + " at " + (Minecraft.getInstance().player.getY() - y) * 16 + " pixels"));
    }

    private static void mining(boolean down) {
        Minecraft mc = Minecraft.getInstance();
        try {
            // the game mines for itself while attack is held and it believes it has the mouse; the desktop cursor is not touched
            Field grabbed = mc.mouseHandler.getClass().getDeclaredField("mouseGrabbed");
            grabbed.setAccessible(true);
            grabbed.setBoolean(mc.mouseHandler, down);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
        mc.options.keyAttack.setDown(down);
    }

    private static void mine(String name, String block, int stage) {
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:" + block + "[facing=north,stage=" + stage + "]", "gamemode survival @p");
            look(new Vec3(-0.05, y + 1.45, 3.7), new Vec3(0.45, y + 0.4, 4.45));
        });
        then(4, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.player.getAbilities().flying = true;
            mc.player.onUpdateAbilities();
        });
        then(4, () -> mining(true));
        for (int tick : new int[] {12, 24, 36}) {
            then(12, () -> {
                log("mining " + name + " at tick " + tick + " destroying=" + Minecraft.getInstance().gameMode.isDestroying());
                shot(name + "_" + tick);
            });
        }
        then(1, () -> mining(false));
    }

    /** The game's own right click, with whatever the crosshair is on. */
    private static void use() {
        try {
            Method method = Minecraft.class.getDeclaredMethod("startUseItem");
            method.setAccessible(true);
            method.invoke(Minecraft.getInstance());
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void hold(String item) {
        commands("item replace entity @p weapon.mainhand with heirloomkitchen:" + item);
    }

    /** Right clicks what is under the crosshair and takes pictures through the swing, from the player's eyes or in front. */
    private static void swing(String name, CameraType view) {
        then(10, () -> Minecraft.getInstance().options.setCameraType(view));
        then(10, () -> {
            shot(name + "_ready");
            use();
        });
        then(2, () -> {
            log(name + " clicked");
            shot(name + "_swing1");
        });
        then(1, () -> shot(name + "_swing2"));
        then(10, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
    }

    private static void hands() {
        for (String tool : List.of("knife", "cheese_knife", "whisk")) {
            then(5, () -> {
                clear();
                commands("gamemode creative @p");
                hold(tool);
                look(new Vec3(0.5, y + 1.6, 2.5), new Vec3(0.5, y + 1.4, 5));
            });
            then(20, () -> shot("hand_" + tool + "_first"));
            then(1, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            then(10, () -> shot("hand_" + tool + "_front"));
            then(1, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_BACK));
            then(10, () -> shot("hand_" + tool + "_back"));
            then(1, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        }
        then(5, () -> {
            commands("clear @p", "give @p heirloomkitchen:knife", "give @p heirloomkitchen:cheese_knife", "give @p heirloomkitchen:whisk");
        });
        then(10, () -> Minecraft.getInstance().gui.setScreen(new InventoryScreen(Minecraft.getInstance().player)));
        then(10, () -> {
            Minecraft.getInstance().gui.toastManager().clear();
            shot("icons_inventory");
        });
        then(5, () -> Minecraft.getInstance().gui.setScreen(null));
        // chopping bread with each knife, first and third person, and cutting a placed wheel
        for (String knife : List.of("knife", "cheese_knife")) {
            for (CameraType view : new CameraType[] {CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_FRONT, CameraType.THIRD_PERSON_BACK}) {
                then(5, () -> {
                    clear();
                    commands("setblock 0 " + y + " 4 heirloomkitchen:butcher_block[facing=north]");
                    server(server -> ((ButcherBlockEntity) server.overworld().getBlockEntity(at())).place(new ItemStack(Items.BREAD), 4));
                    hold(knife);
                    look(new Vec3(0.5, y + 1.8, 3.1), new Vec3(0.5, y + 0.85, 4.5));
                });
                swing("chop_" + knife + "_" + view.name().toLowerCase(java.util.Locale.ROOT), view);
                then(1, () -> log("chops now " + ((ButcherBlockEntity) Minecraft.getInstance().level.getBlockEntity(at())).chops()));
            }
        }
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:cheddar_wheel[facing=north]");
            hold("cheese_knife");
            look(new Vec3(0.5, y + 1.6, 3.2), new Vec3(0.5, y + 0.4, 4.4));
        });
        swing("cut_wheel", CameraType.FIRST_PERSON);
        // whisking in the bowl
        for (CameraType view : new CameraType[] {CameraType.FIRST_PERSON, CameraType.THIRD_PERSON_FRONT}) {
            then(5, () -> {
                clear();
                commands("setblock 0 " + y + " 4 heirloomkitchen:kitchen_counter[facing=north]",
                        "setblock 0 " + (y + 1) + " 4 heirloomkitchen:mixing_bowl[facing=north]");
                server(server -> {
                    KitchenBlockEntity counter = (KitchenBlockEntity) server.overworld().getBlockEntity(at());
                    counter.setItem(KitchenBlockEntity.INPUT, new ItemStack(Content.item("flour_sack")));
                    counter.setItem(KitchenBlockEntity.INPUT + 1, new ItemStack(Items.EGG));
                    counter.setItem(KitchenBlockEntity.INPUT + 2, new ItemStack(Items.SUGAR));
                });
                hold("whisk");
                look(new Vec3(0.5, y + 2.2, 3.2), new Vec3(0.5, y + 1.05, 4.5));
            });
            swing("whisk_" + view.name().toLowerCase(java.util.Locale.ROOT), view);
        }
        // the flat tool lying in a counter's tool slot
        for (String tool : List.of("knife", "cheese_knife", "whisk")) {
            then(5, () -> {
                clear();
                commands("setblock 0 " + y + " 4 heirloomkitchen:kitchen_counter[facing=north]", "clear @p");
                server(server -> {
                    KitchenBlockEntity counter = (KitchenBlockEntity) server.overworld().getBlockEntity(at());
                    counter.setItem(KitchenBlockEntity.TOOL, new ItemStack(Content.item(tool)));
                    counter.sync();
                });
                look(new Vec3(0.5, y + 1.6, 3.0), new Vec3(0.5, y + 1.2, 4.5));
            });
            then(15, () -> shot("counter_slot_" + tool));
        }
    }

    private static void viewer(String name, String item, boolean usage) {
        then(5, () -> {
            Minecraft mc = Minecraft.getInstance();
            mc.gui.setScreen(new InventoryScreen(mc.player));
            try {
                Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showRecipes", Item.class, boolean.class)
                        .invoke(null, Content.item(item), usage);
            } catch (ReflectiveOperationException e) {
                log("no BEI: " + e);
            }
        });
        then(20, () -> {
            Minecraft.getInstance().gui.toastManager().clear();
            shot(name);
        });
        then(2, () -> Minecraft.getInstance().gui.setScreen(null));
    }

    /** A short second look: the mixing bowl's own category, and the crack overlay close up beside a plain block. */
    static void cracks(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            mc.getWindow().setWindowed(1280, 720);
            commands("time set noon", "weather clear", "gamerule advance_time false", "kill @e[type=!player]", "clear @p",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 14 minecraft:smooth_stone", "gamemode creative @p");
        });
        then(80, () -> {
            mc.gui.toastManager().clear();
            mc.gui.setScreen(new InventoryScreen(mc.player));
            try {
                Class.forName("com.itmecasey.bei.client.ViewerFacade").getMethod("showCategories", List.class)
                        .invoke(null, List.of("heirloomkitchen:mixing_bowl"));
            } catch (ReflectiveOperationException e) {
                log("no BEI: " + e);
            }
        });
        then(20, () -> shot("viewer_category_bowl"));
        then(2, () -> {
            mc.gui.setScreen(null);
            mc.gui.hud.toggle();
        });
        for (String[] wheel : new String[][] {{"cheddar_wheel", "0"}, {"cheddar_wheel", "1"}, {"brie_wheel", "0"}}) {
            String name = "crack_" + wheel[0] + "_" + wheel[1];
            then(5, () -> {
                clear();
                commands("setblock 0 " + y + " 4 heirloomkitchen:" + wheel[0] + "[facing=north,stage=" + wheel[1] + "]",
                        "setblock -1 " + y + " 4 minecraft:orange_terracotta");
            });
            // from above, then square to the front, so each face can be read
            then(5, () -> look(new Vec3(0.0, y + 2.1, 3.6), new Vec3(0.0, y + 0.45, 4.5)));
            then(20, () -> server(server -> {
                server.overworld().destroyBlockProgress(9100, at(), 4);
                server.overworld().destroyBlockProgress(9101, at().west(), 4);
            }));
            then(10, () -> shot(name + "_top"));
            then(2, () -> look(new Vec3(0.5, y + 0.8, 2.9), new Vec3(0.5, y + 0.35, 4.5)));
            then(10, () -> shot(name + "_front"));
            then(2, () -> server(server -> {
                server.overworld().destroyBlockProgress(9100, at(), -1);
                server.overworld().destroyBlockProgress(9101, at().west(), -1);
            }));
            then(5, () -> shot(name + "_clean"));
        }
        then(20, () -> {
            log("DONE");
            mc.stop();
        });
    }

    /** The play-test report's three subjects: the spice rack close up, the cleaver on the block, and the knives in hand. */
    static void report(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            mc.getWindow().setWindowed(1280, 720);
            commands("time set noon", "weather clear", "gamerule advance_time false", "kill @e[type=!player]", "clear @p",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 14 minecraft:smooth_stone", "gamemode creative @p");
        });
        then(80, () -> {
            mc.gui.toastManager().clear();
            mc.gui.hud.toggle();
        });
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:spice_rack[facing=north]");
            server(server -> {
                KitchenBlockEntity rack = (KitchenBlockEntity) server.overworld().getBlockEntity(at());
                String[] jars = {"salt_jar", "cumin_jar", "nutmeg_jar", "paprika_jar", "clove_jar", "cinnamon_jar", "ginger_jar",
                        "saffron_jar", "turmeric_jar"};
                for (int i = 0; i < jars.length; i++) {
                    rack.setItem(KitchenBlockEntity.STORAGE + i, new ItemStack(Content.item(jars[i])));
                }
                rack.sync();
            });
        });
        then(10, () -> look(new Vec3(0.5, y + 0.55, 3.7), new Vec3(0.5, y + 0.5, 4.9)));
        then(10, () -> shot("spice_front"));
        then(2, () -> look(new Vec3(-0.25, y + 0.95, 3.85), new Vec3(0.55, y + 0.45, 4.85)));
        then(10, () -> shot("spice_left"));
        then(2, () -> look(new Vec3(1.3, y + 0.7, 3.9), new Vec3(0.45, y + 0.5, 4.85)));
        then(10, () -> shot("spice_right"));
        then(2, () -> look(new Vec3(0.9, y + 1.0, 2.0), new Vec3(0.5, y + 0.5, 4.9)));
        then(10, () -> shot("spice_far"));
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:butcher_block[facing=north]");
        });
        then(10, () -> look(new Vec3(2.2, y + 1.1, 4.3), new Vec3(1.0, y + 0.65, 4.5)));
        then(10, () -> shot("cleaver_side"));
        then(2, () -> mc.gui.hud.toggle());
        hands();
        then(20, () -> {
            log("DONE");
            mc.stop();
        });
    }

    static void plan(int floor) {
        y = floor;
        Minecraft mc = Minecraft.getInstance();
        List<String> blocks = new ArrayList<>();
        Content.BLOCKS.forEach(holder -> blocks.add(BuiltInRegistries.BLOCK.getKey(holder.get()).getPath()));
        then(0, () -> {
            mc.getWindow().setWindowed(1280, 720);
            mc.options.highContrastBlockOutline().set(true);
            commands("time set noon", "weather clear", "kill @e[type=!player]", "clear @p",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 14 minecraft:smooth_stone");
        });
        then(60, () -> mc.gui.toastManager().clear());
        viewer("viewer_uses_whisk", "whisk", true);
        viewer("viewer_uses_bowl", "mixing_bowl", true);
        viewer("viewer_uses_bowl_other", "mixing_bowl", false);
        hands();
        String[] sides = {"north", "east", "south", "west"};
        for (String block : blocks) {
            Block made = Content.block(block);
            for (int stage = 0; stage < 2; stage++) {
                for (String side : sides) {
                    // stations: both looks facing north, and the busy look turned each way; cheese: every look every way
                    if (!block.endsWith("_wheel") && stage == 0 && !side.equals("north")) {
                        continue;
                    }
                    String properties = "facing=" + side + ",stage=" + stage;
                    outline("o_" + block + "_" + side + "_" + stage, block, properties, false);
                    if (made instanceof TallStationBlock) {
                        outline("o_" + block + "_" + side + "_" + stage + "_upper", block, properties, true);
                    }
                }
            }
            if (made instanceof KitchenBlocks.Wheel) {
                for (int slices = 2; slices <= 3; slices++) {
                    outline("o_" + block + "_slices_" + slices, block, "facing=north,stage=1,slices=" + slices, false);
                }
            }
        }
        blocks.stream().filter(block -> block.endsWith("_wheel")).forEach(ShapeTour::stand);
        // a wheel on the butcher block
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:butcher_block[facing=north]");
            server(server -> ((ButcherBlockEntity) server.overworld().getBlockEntity(at()))
                    .place(new ItemStack(Content.item("cheddar_wheel")), 4));
        });
        then(10, () -> look(new Vec3(-0.6, y + 2.0, 3.2), new Vec3(0.5, y + 1.05, 4.5)));
        then(10, () -> {
            log("butcher with cheese bounds=" + mc.level.getBlockState(at()).getShape(mc.level, at()).bounds());
            shot("butcher_cheese");
        });
        // the counter at work under a mortar
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:kitchen_counter[facing=north]",
                    "setblock 0 " + (y + 1) + " 4 heirloomkitchen:mortar_and_pestle[facing=north]");
            server(server -> ((KitchenBlockEntity) server.overworld().getBlockEntity(at()))
                    .setItem(KitchenBlockEntity.INPUT, new ItemStack(Items.WHEAT, 6)));
        });
        then(10, () -> look(new Vec3(-0.6, y + 2.2, 3.0), new Vec3(0.5, y + 1.05, 4.5)));
        then(10, () -> shot("counter_under_mortar"));
        // the spice rack, full
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:spice_rack[facing=north]");
            server(server -> {
                KitchenBlockEntity rack = (KitchenBlockEntity) server.overworld().getBlockEntity(at());
                String[] jars = {"salt_jar", "cumin_jar", "nutmeg_jar", "paprika_jar", "clove_jar", "cinnamon_jar", "ginger_jar",
                        "saffron_jar", "turmeric_jar"};
                for (int i = 0; i < jars.length; i++) {
                    rack.setItem(KitchenBlockEntity.STORAGE + i, new ItemStack(Content.item(jars[i])));
                }
                rack.sync();
            });
        });
        then(10, () -> look(new Vec3(0.5, y + 0.55, 3.7), new Vec3(0.5, y + 0.5, 4.9)));
        then(10, () -> shot("spice_front"));
        then(5, () -> look(new Vec3(-0.25, y + 0.95, 3.85), new Vec3(0.55, y + 0.45, 4.85)));
        then(10, () -> shot("spice_angle"));
        then(5, () -> look(new Vec3(0.9, y + 1.0, 2.0), new Vec3(0.5, y + 0.5, 4.9)));
        then(10, () -> shot("spice_far"));
        // the roof of the smoker, where the two boards cross
        then(5, () -> {
            clear();
            commands("setblock 0 " + y + " 4 heirloomkitchen:wood_smoker[facing=north,half=lower]",
                    "setblock 0 " + (y + 1) + " 4 heirloomkitchen:wood_smoker[facing=north,half=upper]");
        });
        then(10, () -> look(new Vec3(0.3, y + 2.0, 3.0), new Vec3(0.5, y + 1.75, 4.1)));
        then(10, () -> shot("smoker_roof"));
        // the crack overlay: really mining two looks of a wheel, then every wheel cracked at once
        mine("mine_whole", "cheddar_wheel", 0);
        mine("mine_cut", "cheddar_wheel", 1);
        then(5, () -> {
            commands("fill -12 " + y + " 2 12 " + (y + 3) + " 14 minecraft:air", "gamemode creative @p", "kill @e[type=!player]");
            int i = 0;
            for (String block : blocks) {
                if (block.endsWith("_wheel")) {
                    commands("setblock " + (i % 5 * 2 - 4) + " " + y + " " + (4 + i / 5 * 2) + " heirloomkitchen:" + block
                            + "[stage=" + (i % 2) + "]");
                    i++;
                }
            }
        });
        then(10, () -> {
            look(new Vec3(0.5, y + 4.6, 2.2), new Vec3(0.5, y, 7.5));
            server(server -> {
                for (int i = 0; i < 20; i++) {
                    server.overworld().destroyBlockProgress(9000 + i, new BlockPos(i % 5 * 2 - 4, y, 4 + i / 5 * 2), 7);
                }
            });
        });
        then(10, () -> shot("cracks_all"));
        then(5, () -> server(server -> server.overworld().destroyBlock(new BlockPos(0, y, 4), false)));
        then(3, () -> shot("break_particles"));
        then(20, () -> {
            log("DONE");
            mc.stop();
        });
    }
}
