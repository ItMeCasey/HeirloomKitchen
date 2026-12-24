package com.itmecasey.heirloomkitchen.dev;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.KitchenSounds;
import java.nio.charset.StandardCharsets;
import net.minecraft.resources.ResourceLocation;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomkitchen.ButcherSelfTest;
import com.itmecasey.heirloomkitchen.Content;
import com.itmecasey.heirloomkitchen.KitchenSelfTest;
import com.itmecasey.heirloomkitchen.MealSelfTest;
import com.itmecasey.heirloomkitchen.ShapeSelfTest;
import com.itmecasey.heirloomkitchen.WhiskSelfTest;
import com.itmecasey.heirloomkitchen.TallStationBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;

/** Headless self test: runs on a real server at startup, prints SELFTEST lines and stops the server. Add a check per feature. */
public final class SelfTest {
    private static int failures;
    private static int ticks;

    private SelfTest() {
    }

    public static void install() {
        // the test builds in these chunks; dropped items only show once they are loaded, so it waits a moment
        BarelyCoreEvents.serverStarted(server -> {
            for (int x = 0; x <= 24; x++) {
                server.overworld().setChunkForced(x, 0, true);
            }
        });
        BarelyCoreEvents.serverTick(server -> {
            if (++ticks == 100) {
                run(server);
            }
        });
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    /** Every event is registered, has a subtitle, and every clip it names is in the mod. */
    private static void sounds() throws java.io.IOException {
        JsonObject events = asset("sounds.json");
        JsonObject lang = asset("lang/en_us.json");
        check(KitchenSounds.ALL.size() + " sound events match sounds.json", KitchenSounds.ALL.keySet().equals(events.keySet()));
        KitchenSounds.ALL.forEach((name, sound) -> {
            boolean ok = BuiltInRegistries.SOUND_EVENT.containsKey(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, name))
                    && events.has(name) && lang.has(events.getAsJsonObject(name).get("subtitle").getAsString());
            if (ok) {
                for (var entry : events.getAsJsonObject(name).getAsJsonArray("sounds")) {
                    JsonObject part = entry.getAsJsonObject();
                    ok &= SelfTest.class.getResource("/assets/" + ModInfo.ID + "/sounds/"
                            + ResourceLocation.parse(part.get("name").getAsString()).getPath() + ".ogg") != null;
                }
            }
            check("sound " + name + " is registered and its clips are in the mod", ok);
        });
    }

    private static JsonObject asset(String path) throws java.io.IOException {
        try (var in = SelfTest.class.getResourceAsStream("/assets/" + ModInfo.ID + "/" + path)) {
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static void run(MinecraftServer server) {
        DevTranslations.add();
        failures = 0;
        try {
            check("server started with " + ModInfo.ID + " loaded", server.overworld() != null);
            check(Content.BLOCKS.size() + " blocks registered",
                    !Content.BLOCKS.isEmpty() && Content.BLOCKS.stream().allMatch(b -> BuiltInRegistries.BLOCK.getKey(b.get()).getNamespace().equals(ModInfo.ID)));
            check(Content.ITEMS.size() + " items registered",
                    !Content.ITEMS.isEmpty() && Content.ITEMS.stream().allMatch(i -> BuiltInRegistries.ITEM.getKey(i.get()).getNamespace().equals(ModInfo.ID)));
            long facing = Content.BLOCKS.stream()
                    .filter(b -> b.get().getStateDefinition().getProperty("facing") != null)
                    .count();
            check(facing + " kitchen blocks face the player", facing == Content.BLOCKS.size());
            var level = server.overworld();
            long tall = 0;
            for (var holder : Content.BLOCKS) {
                if (holder.get() instanceof TallStationBlock block) {
                    BlockPos pos = new BlockPos((int) tall * 2, 200, 0);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                    level.setBlockAndUpdate(pos, block.defaultBlockState());
                    block.setPlacedBy(level, pos, block.defaultBlockState(), null, ItemStack.EMPTY);
                    boolean both = level.getBlockState(pos.above()).is(block);
                    level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
                    check(BuiltInRegistries.BLOCK.getKey(block).getPath() + " places two halves and breaks as one",
                            both && level.getBlockState(pos).isAir());
                    tall++;
                }
            }
            check(tall + " two-block stations", tall == 4);
            ButcherSelfTest.run(level, SelfTest::check);
            KitchenSelfTest.run(level, SelfTest::check);
            MealSelfTest.run(level, SelfTest::check);
            ShapeSelfTest.run(level, SelfTest::check);
            WhiskSelfTest.run(level, SelfTest::check);
            sounds();
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
