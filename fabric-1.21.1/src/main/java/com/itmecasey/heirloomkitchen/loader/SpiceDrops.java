package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.ModInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;

/** The spices found in leaves and grass: our tables, rolled into the vanilla ones. */
public final class SpiceDrops {
    private static final String[][] DROPS = {
            {"minecraft:blocks/jungle_leaves", "cloves_from_jungle_leaves"},
            {"minecraft:blocks/jungle_leaves", "nutmeg_from_jungle_leaves"},
            {"minecraft:blocks/short_grass", "cumin_from_grass"},
            {"minecraft:blocks/tall_grass", "cumin_from_grass"}};

    private SpiceDrops() {
    }

    public static void add() {
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            for (String[] drop : DROPS) {
                if (key.location().toString().equals(drop[0])) {
                    table.withPool(LootPool.lootPool().add(NestedLootTable.lootTableReference(ResourceKey.create(
                            Registries.LOOT_TABLE, ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "extra/" + drop[1])))));
                }
            }
        });
    }
}
