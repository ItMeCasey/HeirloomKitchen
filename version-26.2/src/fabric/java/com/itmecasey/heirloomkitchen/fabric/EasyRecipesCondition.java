package com.itmecasey.heirloomkitchen.fabric;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Settings;
import com.mojang.serialization.MapCodec;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceCondition;
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditionType;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.Identifier;

/** Load condition {@code heirloomkitchen:easy_recipes}: true while the easy recipes option is on. */
public record EasyRecipesCondition() implements ResourceCondition {
    public static final ResourceConditionType<EasyRecipesCondition> TYPE = ResourceConditionType.create(
            Identifier.fromNamespaceAndPath(ModInfo.ID, "easy_recipes"), MapCodec.unit(new EasyRecipesCondition()));

    @Override
    public ResourceConditionType<?> getType() {
        return TYPE;
    }

    @Override
    public boolean test(RegistryOps.RegistryInfoLookup registries) {
        return Settings.easyRecipes.get();
    }
}
