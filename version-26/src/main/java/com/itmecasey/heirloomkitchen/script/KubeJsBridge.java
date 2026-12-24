package com.itmecasey.heirloomkitchen.script;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import java.util.List;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.slf4j.LoggerFactory;

/**
 * With KubeJS installed, helper scripts put the API ModJS scripts get in {@code global.HeirloomKitchen} for startup scripts
 * and in {@code HeirloomKitchen} for server scripts. Nothing here is
 * compiled against KubeJS.
 */
public final class KubeJsBridge {
    private static final String STARTUP = "kubejs";
    private static final String SERVER = "kubejs-server";

    private KubeJsBridge() {
    }

    public static void install() {
        if (BarelyCoreMods.isLoaded("kubejs")) {
            writeHelpers(BarelyCoreMods.gameDir());
        }
    }

    /** Called by the startup helper each time startup scripts load: the listeners of the last load go. */
    public static Scripts.Api startupScripts() {
        Scripts.clear(STARTUP);
        return new Scripts.Api(STARTUP);
    }

    /** Called by the server helper each time server scripts load, ahead of the others: their old listeners go. */
    public static Scripts.Api serverScripts() {
        Scripts.clear(SERVER);
        return new Scripts.Api(SERVER);
    }

    /** Never overwrites a file that is already there. */
    public static void writeHelpers(Path gameDir) {
        helper(gameDir, "startup_scripts", "startupScripts");
        helper(gameDir, "server_scripts", "serverScripts");
    }

    private static void helper(Path gameDir, String folder, String method) {
        Path file = gameDir.resolve("kubejs").resolve(folder).resolve("heirloomkitchen.js");
        try {
            String load = "Java.loadClass('" + KubeJsBridge.class.getName() + "')." + method + "()\n";
            String head = "// priority: 1000000\n// Written by Heirloom Kitchen; never overwritten.\n";
            // server scripts cannot assign to global, so they get the name itself, as ModJS scripts do
            boolean server = folder.equals("server_scripts");
            String broken = head + "global.HeirloomKitchen = " + load;
            // 2026.12.2 wrote it with the class's old package
            String released = broken.replace(".heirloomkitchen.script.", ".heirloomkitchen.neoforge.script.");
            if (!Files.exists(file) || server && List.of(broken, released).contains(Files.readString(file, StandardCharsets.UTF_8))) {
                Files.createDirectories(file.getParent());
                // the priority makes it load before the scripts that add listeners
                Files.writeString(file, head + (server ? "const HeirloomKitchen = " : "global.HeirloomKitchen = ") + load, StandardCharsets.UTF_8);
            }
        } catch (IOException e) {
            LoggerFactory.getLogger("Heirloom Kitchen").warn("Could not write the KubeJS helper script: {}", e.toString());
        }
    }
}
