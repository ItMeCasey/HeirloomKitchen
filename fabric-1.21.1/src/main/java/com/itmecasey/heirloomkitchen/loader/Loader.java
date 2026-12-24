package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.fabric.EasyRecipesCondition;
import com.itmecasey.heirloomkitchen.fabric.SlicedIngredient;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
// core-bypass: Barely Core does not offer this on this version
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;

/** What Fabric does its own way: the sliced ingredient, the easy recipes condition and leftovers. */
public final class Loader {
    private static final java.util.Map<java.util.UUID, CompoundTag> SAVED = new java.util.HashMap<>();

    private Loader() {
    }

    public static void register() {
        CustomIngredientSerializer.register(SlicedIngredient.SERIALIZER);
        ResourceConditions.register(EasyRecipesCondition.TYPE);
    }

    /** The food ingredient inside a sliced one, or null. */
    public static Ingredient slicedOf(Ingredient ingredient) {
        return ingredient.getCustomIngredient() instanceof SlicedIngredient sliced ? sliced.of() : null;
    }

    /** What is kept on a player while the server runs: how far their food has aged underground. */
    public static CompoundTag savedData(Player player) {
        return SAVED.computeIfAbsent(player.getUUID(), id -> new CompoundTag());
    }

    /** Whether using a stack in a recipe leaves something behind. */
    public static boolean hasRemainder(ItemStack stack) {
        return !stack.getRecipeRemainder().isEmpty();
    }

    public static ItemStack remainder(ItemStack stack) {
        return stack.getRecipeRemainder();
    }
}
