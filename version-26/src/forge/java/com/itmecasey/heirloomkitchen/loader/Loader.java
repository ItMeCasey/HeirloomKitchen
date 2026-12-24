package com.itmecasey.heirloomkitchen.loader;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.forge.EasyRecipesCondition;
import com.itmecasey.heirloomkitchen.forge.SlicedIngredient;
import com.itmecasey.heirloomkitchen.forge.SlicedSerializer;
import java.util.function.Supplier;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core has no custom ingredient types
import net.minecraftforge.common.crafting.ingredients.IIngredientSerializer;
// core-bypass: Barely Core has no custom ingredient types or load conditions
import net.minecraftforge.registries.ForgeRegistries;

/** What Forge does its own way: the sliced ingredient and the easy recipes condition. */
public final class Loader {
    public static Supplier<IIngredientSerializer<SlicedIngredient>> SLICED;

    private Loader() {
    }

    public static void register() {
        SLICED = BarelyCoreRegistrations.register(ModInfo.ID, ForgeRegistries.Keys.INGREDIENT_SERIALIZERS, "sliced",
                name -> SlicedSerializer.create());
        BarelyCoreRegistrations.register(ModInfo.ID, ForgeRegistries.Keys.CONDITION_SERIALIZERS, "easy_recipes",
                id -> EasyRecipesCondition.CODEC);
    }

    /** The food ingredient inside a sliced one, or null. */
    public static Ingredient slicedOf(Ingredient ingredient) {
        return ingredient instanceof SlicedIngredient sliced ? sliced.food() : null;
    }

    /** What is kept on a player between visits. */
    public static CompoundTag savedData(Player player) {
        return player.getPersistentData();
    }
}
