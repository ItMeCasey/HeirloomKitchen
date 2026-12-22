package com.itmecasey.heirloomkitchen.neoforge;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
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
    private static final MealRecipe INSTANCE = new MealRecipe();

    private record Grid(ItemStack vessel, List<ItemStack> foods, boolean seasoned) {
    }

    static RecipeSerializer<MealRecipe> serializer() {
        return new RecipeSerializer<>(MapCodec.unit(INSTANCE), StreamCodec.unit(INSTANCE));
    }

    /** What a grid holds as a meal, or null when it is not one. */
    private static Grid read(CraftingInput input) {
        ItemStack vessel = ItemStack.EMPTY;
        List<ItemStack> rest = new ArrayList<>();
        for (ItemStack stack : input.items()) {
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
            } else if (Meal.isFood(stack) || kind == Meal.Vessel.CUP && Meal.isDrink(stack)) {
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
    public boolean matches(CraftingInput input, Level level) {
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
    public ItemStack assemble(CraftingInput input) {
        Grid grid = read(input);
        return grid == null ? ItemStack.EMPTY : Meal.compose(grid.vessel, grid.foods, grid.seasoned);
    }

    /** Buckets, bottles and bowls the foods came in are handed back. */
    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        NonNullList<ItemStack> left = CraftingRecipe.defaultCraftingReminder(input);
        for (int slot = 0; slot < input.size(); slot++) {
            var use = input.getItem(slot).get(DataComponents.USE_REMAINDER);
            if (left.get(slot).isEmpty() && use != null) {
                left.set(slot, use.convertInto().create());
            }
        }
        return left;
    }

    @Override
    public RecipeSerializer<MealRecipe> getSerializer() {
        return KitchenContent.MEAL_SERIALIZER.get();
    }
}
