package com.itmecasey.heirloomkitchen.neoforge.script;

import com.itmecasey.heirloomkitchen.script.Scripts;

/** The name the KubeJS helper scripts written by 2026.12.2 load; they are never overwritten. */
public final class KubeJsBridge {
    private KubeJsBridge() {
    }

    public static Scripts.Api startupScripts() {
        return com.itmecasey.heirloomkitchen.script.KubeJsBridge.startupScripts();
    }

    public static Scripts.Api serverScripts() {
        return com.itmecasey.heirloomkitchen.script.KubeJsBridge.serverScripts();
    }
}
