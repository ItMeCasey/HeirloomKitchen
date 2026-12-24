package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.barelycore.api.loot.BarelyCoreLoot;
import net.minecraft.resources.Identifier;

/** The spices found in leaves and grass; the same tables NeoForge adds with its loot modifier files. */
public final class SpiceDrops {
    private SpiceDrops() {
    }

    public static void add() {
        BarelyCoreLoot.addTable(Identifier.parse("minecraft:blocks/jungle_leaves"), Identifier.parse("heirloomkitchen:extra/cloves_from_jungle_leaves"));
        BarelyCoreLoot.addTable(Identifier.parse("minecraft:blocks/short_grass"), Identifier.parse("heirloomkitchen:extra/cumin_from_grass"));
        BarelyCoreLoot.addTable(Identifier.parse("minecraft:blocks/tall_grass"), Identifier.parse("heirloomkitchen:extra/cumin_from_grass"));
        BarelyCoreLoot.addTable(Identifier.parse("minecraft:blocks/short_dry_grass"), Identifier.parse("heirloomkitchen:extra/cumin_from_grass"));
        BarelyCoreLoot.addTable(Identifier.parse("minecraft:blocks/tall_dry_grass"), Identifier.parse("heirloomkitchen:extra/cumin_from_grass"));
        BarelyCoreLoot.addTable(Identifier.parse("minecraft:blocks/jungle_leaves"), Identifier.parse("heirloomkitchen:extra/nutmeg_from_jungle_leaves"));
    }
}
