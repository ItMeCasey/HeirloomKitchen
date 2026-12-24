package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.EasyRecipesCondition;
import com.itmecasey.heirloomkitchen.neoforge.SlicedIngredient;
import java.util.function.Supplier;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.common.crafting.IngredientType;
// core-bypass: Barely Core does not offer this on this version
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What NeoForge does its own way: the sliced ingredient, the easy recipes condition and leftovers. */
public final class Loader {
    public static Supplier<IngredientType<SlicedIngredient>> SLICED;

    private Loader() {
    }

    public static void register() {
        SLICED = BarelyCoreRegistrations.register(ModInfo.ID, NeoForgeRegistries.Keys.INGREDIENT_TYPES, "sliced",
                name -> new IngredientType<>(SlicedIngredient.CODEC, SlicedIngredient.STREAM_CODEC));
        BarelyCoreRegistrations.register(ModInfo.ID, NeoForgeRegistries.Keys.CONDITION_CODECS, "easy_recipes",
                id -> EasyRecipesCondition.CODEC);
    }

    /** The food ingredient inside a sliced one, or null. */
    public static Ingredient slicedOf(Ingredient ingredient) {
        return ingredient.getCustomIngredient() instanceof SlicedIngredient sliced ? sliced.of() : null;
    }

    /** What is kept on a player between visits. */
    public static CompoundTag savedData(Player player) {
        return player.getPersistentData();
    }

    /** Whether using a stack in a recipe leaves something behind. */
    public static boolean hasRemainder(ItemStack stack) {
        return stack.hasCraftingRemainingItem();
    }

    public static ItemStack remainder(ItemStack stack) {
        return stack.hasCraftingRemainingItem() ? stack.getCraftingRemainingItem() : ItemStack.EMPTY;
    }
}
