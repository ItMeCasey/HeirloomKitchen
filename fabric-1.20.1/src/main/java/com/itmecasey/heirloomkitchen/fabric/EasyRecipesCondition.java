package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Settings;
import net.minecraft.resources.ResourceLocation;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;

/** Load condition {@code heirloomkitchen:easy_recipes}: true while the easy recipes option is on. */
public final class EasyRecipesCondition {
    private EasyRecipesCondition() {
    }

    public static void register() {
        ResourceConditions.register(new ResourceLocation(ModInfo.ID, "easy_recipes"), json -> Settings.easyRecipes.get());
    }
}
