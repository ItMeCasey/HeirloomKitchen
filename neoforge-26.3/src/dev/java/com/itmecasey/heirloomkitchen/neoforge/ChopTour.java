package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Dev only: opens a fresh flat world, chops food on butcher blocks, lines the stations up, saves screenshots and quits. */
public final class ChopTour {
    private static final String WORLD = "kitchen_tour";

    private record Step(int delay, Runnable action) {
    }

    private static final Deque<Step> STEPS = new ArrayDeque<>();
    private static boolean loading;
    private static boolean planned;
    private static int idle;
    private static int wait;
    private static int y;

    private ChopTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(ChopTour::tick);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++idle > 20) {
                start(mc);
            }
        } else if (!planned) {
            if (mc.level != null && mc.player != null && mc.gui.screen() == null && mc.getSingleplayerServer() != null && ++idle > 60) {
                y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
                planned = true;
                plan();
            }
        } else if (wait > 0) {
            wait--;
        } else if (!STEPS.isEmpty()) {
            STEPS.poll().action().run();
            wait = STEPS.isEmpty() ? 0 : STEPS.peek().delay();
        }
    }

    private static void start(Minecraft mc) {
        mc.options.pauseOnLostFocus = false;
        LevelStorageSource source = mc.getLevelSource();
        if (source.levelExists(WORLD)) {
            try (LevelStorageSource.LevelStorageAccess access = source.createAccess(WORLD)) {
                access.deleteLevel();
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        }
        loading = true;
        idle = 0;
        mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.CREATIVE,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }

    private static void plan() {
        Minecraft mc = Minecraft.getInstance();
        then(0, () -> {
            mc.gui.hud.toggle();
            commands("time set noon", "weather clear", "kill @e[type=!player]", "clear @p",
                    "fill -12 " + (y - 1) + " -6 12 " + (y - 1) + " 8 minecraft:smooth_stone");
        });
        then(10, () -> {
            for (int i = 0; i < 4; i++) {
                commands("setblock " + (i - 2) + " " + y + " 2 heirloomkitchen:butcher_block[facing=north]");
            }
            // looking south and down at the four blocks
            commands("setblock 0 " + y + " 0 minecraft:barrier", "tp @p 0.0 " + (y + 1) + " 0.6 0 46");
        });
        // left to right on screen is +x to -x: whole apple, apple after two chops, cheese wheel after one, cut salami
        then(30, () -> server(server -> {
            put(server, 1, Items.APPLE.getDefaultInstance(), 0);
            put(server, 0, Items.APPLE.getDefaultInstance(), 2);
            put(server, -1, new ItemStack(Content.item("cheddar_wheel")), 1);
            put(server, -2, new ItemStack(Content.item("salami")), 4);
        }));
        then(30, () -> shot("chop_stages"));
        then(5, () -> server(server -> chop(server, 0)));
        then(2, () -> shot("chop_stroke"));
        // a lone block, seen low and square to the blade
        then(20, () -> {
            commands("setblock 8 " + y + " 2 heirloomkitchen:butcher_block[facing=north]", "tp @p 9.75 " + y + " 1.5 51 27");
            server(server -> put(server, 8, Items.APPLE.getDefaultInstance(), 0));
        });
        then(40, () -> server(server -> chop(server, 8)));
        then(1, () -> shot("knife_raised"));
        then(40, () -> server(server -> chop(server, 8)));
        then(3, () -> shot("knife_down"));
        // as the player chopping sees it
        then(10, () -> commands("tp @p 8.5 " + y + " 0.85 0 48"));
        then(30, () -> server(server -> chop(server, 8)));
        then(3, () -> shot("player_view"));
        then(20, () -> {
            String[] names = {"spice_rack", "larder", "wood_smoker", "ice_box", "aging_rack", "stove", "oven", "grill",
                    "kitchen_counter", "cellar_barrel", "still", "feast_table", "cheddar_wheel", "brie_wheel"};
            for (int i = 0; i < names.length; i++) {
                int x = i < 7 ? 6 - i * 2 : 6 - (i - 7) * 2;
                int z = i < 7 ? 3 : 6;
                String at = x + " " + y + " " + z;
                commands("setblock " + at + " heirloomkitchen:" + names[i] + "[facing=north]");
                if (i >= 1 && i <= 4) {
                    commands("setblock " + x + " " + (y + 1) + " " + z + " heirloomkitchen:" + names[i] + "[facing=north,half=upper]");
                }
            }
            commands("fill -2 " + y + " 2 1 " + y + " 2 minecraft:air", "setblock 8 " + y + " 2 minecraft:air", "tp @p 0.0 " + (y + 1) + " -1.0 0 14");
        });
        then(60, () -> shot("stations"));
        then(20, () -> {
            System.out.println("KITCHEN-TOUR DONE");
            mc.stop();
        });
    }

    private static void put(MinecraftServer server, int x, ItemStack food, int chops) {
        var level = server.overworld();
        BlockPos pos = new BlockPos(x, y, 2);
        ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
        block.place(food, 4);
        for (int i = 0; i < chops; i++) {
            ButcherBlock.chop(level, pos, block);
        }
    }

    private static void chop(MinecraftServer server, int x) {
        BlockPos pos = new BlockPos(x, y, 2);
        ButcherBlockEntity block = (ButcherBlockEntity) server.overworld().getBlockEntity(pos);
        block.face(net.minecraft.core.Direction.NORTH, server.getPlayerList().getPlayers().get(0).getId());
        ButcherBlock.chop(server.overworld(), pos, block);
    }

    private static void then(int delay, Runnable action) {
        STEPS.add(new Step(delay, action));
    }

    private static void server(Consumer<MinecraftServer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> action.accept(server));
    }

    private static void commands(String... lines) {
        server(server -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                message -> System.out.println("KITCHEN-TOUR saved " + name));
    }
}
