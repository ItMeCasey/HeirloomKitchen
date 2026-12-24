package com.itmecasey.heirloomkitchen.forge;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Settings;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.conditions.ICondition;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.conditions.IConditionSerializer;

/** Load condition {@code heirloomkitchen:easy_recipes}: true while the easy recipes option is on. */
public record EasyRecipesCondition() implements ICondition {
    private static final ResourceLocation ID = new ResourceLocation(ModInfo.ID, "easy_recipes");

    public static final IConditionSerializer<EasyRecipesCondition> SERIALIZER = new IConditionSerializer<>() {
        @Override
        public void write(JsonObject json, EasyRecipesCondition value) {
        }

        @Override
        public EasyRecipesCondition read(JsonObject json) {
            return new EasyRecipesCondition();
        }

        @Override
        public ResourceLocation getID() {
            return ID;
        }
    };

    @Override
    public ResourceLocation getID() {
        return ID;
    }

    @Override
    public boolean test(IContext context) {
        return Settings.easyRecipes.get();
    }
}
