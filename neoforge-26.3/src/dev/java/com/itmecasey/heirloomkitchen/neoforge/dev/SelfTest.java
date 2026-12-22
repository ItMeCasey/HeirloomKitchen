package com.itmecasey.heirloomkitchen.neoforge.dev;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.barelycore.api.event.BarelyCoreEvents;
import com.itmecasey.heirloomkitchen.neoforge.Content;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;

/** Headless self test: runs on a real server at startup, prints SELFTEST lines and stops the server. Add a check per feature. */
public final class SelfTest {
    private static int failures;

    private SelfTest() {
    }

    public static void install() {
        BarelyCoreEvents.serverStarted(SelfTest::run);
    }

    private static void check(String name, boolean ok) {
        if (!ok) {
            failures++;
        }
        System.out.println("SELFTEST " + (ok ? "PASS " : "FAIL ") + name);
    }

    private static void run(MinecraftServer server) {
        failures = 0;
        try {
            check("server started with " + ModInfo.ID + " loaded", server.overworld() != null);
            check(Content.BLOCKS.size() + " blocks registered",
                    !Content.BLOCKS.isEmpty() && Content.BLOCKS.stream().allMatch(b -> BuiltInRegistries.BLOCK.getKey(b.get()).getNamespace().equals(ModInfo.ID)));
            check(Content.ITEMS.size() + " items registered",
                    !Content.ITEMS.isEmpty() && Content.ITEMS.stream().allMatch(i -> BuiltInRegistries.ITEM.getKey(i.get()).getNamespace().equals(ModInfo.ID)));
            long facing = Content.BLOCKS.stream()
                    .filter(b -> b.get().getStateDefinition().getProperty("facing") != null
                            && b.get().getStateDefinition().getPossibleStates().size() == 8)
                    .count();
            check(facing + " kitchen blocks face four ways with two looks", facing == Content.BLOCKS.size());
        } catch (Throwable t) {
            t.printStackTrace();
            check("self test threw " + t, false);
        }
        System.out.println("SELFTEST DONE failures=" + failures);
        server.halt(false);
    }
}
