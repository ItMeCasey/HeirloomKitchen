package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.forge.EasyRecipesCondition;
import com.itmecasey.heirloomkitchen.forge.SlicedIngredient;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.common.crafting.CraftingHelper;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.eventbus.api.EventPriority;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.registries.RegisterEvent;
// core-bypass: Barely Core does not offer this on this version
import net.minecraftforge.registries.ForgeRegistries;

/** What Forge does its own way: the sliced ingredient, the easy recipes condition and leftovers. */
public final class Loader {
    private Loader() {
    }

    public static void register() {
        // the two are not registries here; they are added while the recipe serializers are
        // core-bypass: Core has no custom ingredients or load conditions here
        FMLJavaModLoadingContext.get().getModEventBus().addListener(EventPriority.NORMAL, false, RegisterEvent.class, event -> {
            if (event.getRegistryKey().equals(ForgeRegistries.Keys.RECIPE_SERIALIZERS)) {
                CraftingHelper.register(new ResourceLocation(ModInfo.ID, "sliced"), SlicedIngredient.SERIALIZER);
                CraftingHelper.register(EasyRecipesCondition.SERIALIZER);
            }
        });
    }

    /** The food ingredient inside a sliced one, or null. */
    public static Ingredient slicedOf(Ingredient ingredient) {
        return ingredient instanceof SlicedIngredient sliced ? sliced.food() : null;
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
