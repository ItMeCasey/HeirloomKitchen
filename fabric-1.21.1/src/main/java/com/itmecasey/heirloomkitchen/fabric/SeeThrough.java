package com.itmecasey.heirloomkitchen.fabric;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
// core-bypass: Barely Core has no render layers
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;

/** Forge and NeoForge read a block's layer from its model. Fabric has to be told. */
final class SeeThrough {
    private SeeThrough() {
    }

    static void register() {
        try (Reader in = new InputStreamReader(SeeThrough.class.getResourceAsStream("/assets/heirloomkitchen/render_layers.json"),
                StandardCharsets.UTF_8)) {
            for (var entry : JsonParser.parseReader(in).getAsJsonObject().entrySet()) {
                String[] id = entry.getKey().split(":");
                RenderType type = switch (entry.getValue().getAsString()) {
                    case "translucent" -> RenderType.translucent();
                    case "cutout_mipped" -> RenderType.cutoutMipped();
                    default -> RenderType.cutout();
                };
                // core-bypass: see the import
                BlockRenderLayerMap.INSTANCE.putBlock(BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath(id[0], id[1])), type);
            }
        } catch (IOException e) {
            throw new IllegalStateException("could not read the render layers", e);
        }
    }
}
