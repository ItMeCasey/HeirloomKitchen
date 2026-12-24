package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Settings;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;

/** Load condition {@code heirloomkitchen:easy_recipes}: true while the easy recipes option is on. */
public record EasyRecipesCondition() implements ResourceCondition {
    public static final ResourceConditionType<EasyRecipesCondition> TYPE = ResourceConditionType.create(
            ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "easy_recipes"), MapCodec.unit(new EasyRecipesCondition()));

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(HolderLookup.Provider registries) {
        return Settings.easyRecipes.get();
    }
}
