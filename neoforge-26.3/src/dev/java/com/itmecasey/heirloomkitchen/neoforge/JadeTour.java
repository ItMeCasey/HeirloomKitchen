package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.io.IOException;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.level.storage.LevelStorageSource;

/** Dev only: looks at one block of each kind with Jade installed and takes a picture of its tooltip. */
public final class JadeTour {
    private static final String WORLD = "jade_check";
    private static final String[] NAMES = {"stove"};
    private static boolean loading;
    private static int ticks;
    private static int y;

    private JadeTour() {
    }

    public static void install() {
        BarelyCoreClient.tick(JadeTour::tick);
    }

    private static void tick(Minecraft mc) {
        if (!loading) {
            if (mc.gui.overlay() == null && mc.level == null && mc.gui.screen() != null && ++ticks > 20) {
                start(mc);
            }
            return;
        }
        var server = mc.getSingleplayerServer();
        if (mc.level == null || mc.player == null || server == null || ++ticks < 60) {
            return;
        }
        if (ticks == 60) {
            y = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING, 0, 0);
            mc.getWindow().setWindowed(1600, 900);
            run("time set noon", "weather clear", "kill @e[type=!player]", "clear @p");
        }
        // one block at a time: look, wait for the server's lines, take the picture
        int step = ticks - 80;
        if (step < 0) {
            return;
        }
        int i = step / 80;
        if (i >= NAMES.length) {
            System.out.println("JADE-CHECK DONE");
            mc.stop();
            return;
        }
        BlockPos pos = new BlockPos(i * 4, y, 3);
        if (step % 80 == 0) {
            run("tp @p " + (i * 4 + 0.5) + " " + y + " 1.3 0 38");
            server.execute(() -> setup(server.overworld(), pos, i));
        } else if (step % 80 == 60) {
            Screenshot.grab(mc.gameDirectory, "jade_" + NAMES[i] + ".png", mc.gameRenderer.mainRenderTarget(), 1,
                    message -> System.out.println("JADE-CHECK saved " + NAMES[i]));
        }
    }

    private static void setup(ServerLevel level, BlockPos pos, int i) {
        level.setBlockAndUpdate(pos, BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("heirloomkitchen", "stove")).defaultBlockState());
        KitchenBlockEntity stove = (KitchenBlockEntity) level.getBlockEntity(pos);
        stove.setItem(KitchenBlockEntity.TOOL, item("cooking_pot"));
        stove.setItem(KitchenBlockEntity.INPUT, KitchenSelfTest.cut("minecraft:brown_mushroom", 2));
        stove.setItem(KitchenBlockEntity.INPUT + 1, item("cream_jug"));
        stove.setItem(KitchenBlockEntity.INPUT + 2, item("empty_stew_bowl"));
        stove.setItem(KitchenBlockEntity.FUEL, new ItemStack(Items.COAL));
    }

    private static ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("heirloomkitchen", name)));
    }

    private static void run(String... lines) {
        var server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            for (String line : lines) {
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack().withSuppressedOutput(), line);
            }
        });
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
        ticks = 0;
        mc.createWorldOpenFlows().createFreshLevel(WORLD, new LevelSettings(WORLD, GameType.SURVIVAL,
                new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                new WorldOptions(0L, false, false), registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), new TitleScreen());
    }
}
