package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.Settings;
import com.mojang.serialization.MapCodec;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.common.conditions.ICondition;

/** Load condition {@code heirloomkitchen:easy_recipes}: true while the easy recipes option is on. */
public record EasyRecipesCondition() implements ICondition {
    public static final MapCodec<EasyRecipesCondition> CODEC = MapCodec.unit(new EasyRecipesCondition());

    @Override
    public boolean test(IContext context) {
        return Settings.easyRecipes.get();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }
}
