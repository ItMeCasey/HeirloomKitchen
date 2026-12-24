package com.itmecasey.heirloomkitchen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Datapack type {@code heirloomkitchen:meal}: an empty plate, bowl, mug or glass and any foods, in any places of a crafting
 * grid. A recipe with a name of its own for the same grid wins.
 */
public final class MealRecipe extends CustomRecipe {
    private MealRecipe(net.minecraft.resources.ResourceLocation id) {
        super(id, net.minecraft.world.item.crafting.CraftingBookCategory.MISC);
    }

    private record Grid(ItemStack vessel, List<ItemStack> foods, boolean seasoned) {
    }

    static RecipeSerializer<MealRecipe> serializer() {
        return new RecipeSerializer<>() {
            @Override
            public MealRecipe fromJson(net.minecraft.resources.ResourceLocation id, com.google.gson.JsonObject json) {
                return new MealRecipe(id);
            }

            @Override
            public MealRecipe fromNetwork(net.minecraft.resources.ResourceLocation id, net.minecraft.network.FriendlyByteBuf buf) {
                return new MealRecipe(id);
            }

            @Override
            public void toNetwork(net.minecraft.network.FriendlyByteBuf buf, MealRecipe recipe) {
            }
        };
    }

    /** What a grid holds as a meal, or null when it is not one. */
    private static Grid read(CraftingContainer input) {
        ItemStack vessel = ItemStack.EMPTY;
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack stack : input.getItems()) {
            if (stack.isEmpty()) {
                continue;
            }
            if (vessel.isEmpty() && Meal.vessel(stack) != null) {
                vessel = stack;
            } else {
                rest.add(stack);
            }
        }
        if (vessel.isEmpty() || rest.isEmpty()) {
            return null;
        }
        Meal.Vessel kind = Meal.vessel(vessel);
        boolean seasoned = false;
        List<ItemStack> foods = new ArrayList<>();
        int drinks = 0;
        for (ItemStack stack : rest) {
            if (!seasoned && stack.is(CookingRecipe.SEASONINGS)) {
                seasoned = true;
            } else if (kind == Meal.Vessel.CUP && drinks == 0 && Meal.isDrink(stack)) {
                drinks++;
                foods.add(0, stack);
            } else if (Meal.isPlateable(stack)) {
                foods.add(stack);
            } else {
                return null;
            }
        }
        int most = switch (kind) {
            case PLATE -> Settings.plateFoods.get();
            case BOWL -> Settings.bowlFoods.get();
            case CUP -> 1 + Settings.cupAdditions.get();
        };
        if (foods.isEmpty() || foods.size() > most || kind == Meal.Vessel.CUP && drinks == 0) {
            return null;
        }
        return new Grid(vessel, foods, seasoned);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        if (read(input) == null) {
            return false;
        }
        if (level instanceof ServerLevel server) {
            for (RecipeHolder<?> holder : server.getServer().getRecipeManager().getRecipes()) {
                if (holder.value() instanceof CraftingRecipe other && !(other instanceof MealRecipe) && other.matches(input, level)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingContainer input, net.minecraft.core.RegistryAccess registries) {
        Grid grid = read(input);
        return grid == null ? ItemStack.EMPTY : Meal.compose(grid.vessel, grid.foods, grid.seasoned);
    }

    /** Buckets, bottles and bowls the foods came in are handed back. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        NonNullList<ItemStack> left = NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
        for (int slot = 0; slot < input.getContainerSize(); slot++) {
            ItemStack used = input.getItem(slot);
            ItemStack back = com.itmecasey.heirloomkitchen.loader.Loader.remainder(used);
            left.set(slot, back.isEmpty() ? com.itmecasey.heirloomkitchen.version.Mc.leftBehind(used) : back.copy());
        }
        return left;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer<MealRecipe> getSerializer() {
        return KitchenContent.MEAL_SERIALIZER.get();
    }
}
