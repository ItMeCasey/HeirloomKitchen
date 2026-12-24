package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.ModInfo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.NestedLootTable;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.event.LootTableLoadEvent;

/** The spices found in leaves and grass: our tables, rolled into the vanilla ones. */
public final class SpiceDrops {
    private static final String[][] DROPS = {
            {"minecraft:blocks/jungle_leaves", "cloves_from_jungle_leaves"},
            {"minecraft:blocks/jungle_leaves", "nutmeg_from_jungle_leaves"},
            {"minecraft:blocks/short_grass", "cumin_from_grass"},
            {"minecraft:blocks/tall_grass", "cumin_from_grass"}};

    private SpiceDrops() {
    }

    public static void add(LootTableLoadEvent event) {
        for (String[] drop : DROPS) {
            if (event.getName().toString().equals(drop[0])) {
                event.getTable().addPool(LootPool.lootPool().name(ModInfo.ID + ":" + drop[1])
                        .add(NestedLootTable.lootTableReference(ResourceKey.create(Registries.LOOT_TABLE,
                                ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "extra/" + drop[1])))).build());
            }
        }
    }
}
