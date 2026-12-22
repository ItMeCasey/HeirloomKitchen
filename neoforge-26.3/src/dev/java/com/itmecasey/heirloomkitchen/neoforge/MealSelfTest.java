package com.itmecasey.heirloomkitchen.neoforge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;

/** The plate, bowl and cup builder, driven through the crafting recipes the server holds. */
public final class MealSelfTest {
    private MealSelfTest() {
    }

    private static ItemStack stack(String id) {
        Identifier name = Identifier.parse(id.contains(":") ? id : "heirloomkitchen:" + id);
        if (!BuiltInRegistries.ITEM.containsKey(name)) {
            throw new IllegalStateException("no item " + name);
        }
        return new ItemStack(BuiltInRegistries.ITEM.getValue(name));
    }

    private static CraftingInput grid(ItemStack... stacks) {
        List<ItemStack> slots = new ArrayList<>(List.of(stacks));
        while (slots.size() < 9) {
            slots.add(ItemStack.EMPTY);
        }
        return CraftingInput.of(3, 3, slots);
    }

    private static ItemStack craft(ServerLevel level, CraftingInput input) {
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static ItemStack craft(ServerLevel level, String... ids) {
        return craft(level, grid(java.util.Arrays.stream(ids).map(MealSelfTest::stack).toArray(ItemStack[]::new)));
    }

    private static boolean is(ItemStack made, String path) {
        return BuiltInRegistries.ITEM.getKey(made.getItem()).getPath().equals(path);
    }

    public static void run(ServerLevel level, BiConsumer<String, Boolean> check) {
        long now = level.getGameTime();
        ItemStack plate = craft(level, "plate", "roast_chicken", "mashed_potatoes", "garden_salad");
        Meal meal = plate.get(KitchenContent.MEAL.get());
        check.accept("a plate of three dishes composes", is(plate, "meal_plate") && meal != null && meal.parts().size() == 3);
        String name = plate.getHoverName().getString();
        check.accept("the plate is named main first: " + name, name.startsWith("Roast Chicken") && name.endsWith("Plate"));
        int hunger = 0;
        for (String part : List.of("roast_chicken", "mashed_potatoes", "garden_salad")) {
            hunger += Settings.FOODS.get(part).hunger().get();
        }
        check.accept("the plate's food adds up: " + meal.hunger() + " of " + hunger,
                meal.hunger() == Math.min(20, hunger) && meal.saturation() > 0);

        ItemStack two = craft(level, "plate", "minecraft:cooked_beef", "minecraft:baked_potato");
        List<Buffs.Buff> buffs = Buffs.of(two, now);
        check.accept("meat is the main one and gives strength: " + two.getHoverName().getString(),
                buffs.size() == 1 && buffs.get(0).effect().toString().equals("minecraft:strength"));
        ItemStack three = craft(level, "plate", "minecraft:carrot", "minecraft:cooked_beef", "minecraft:bread");
        check.accept("three food groups last longer: " + buffs.get(0).ticks() + " -> " + Buffs.of(three, now).get(0).ticks(),
                Buffs.of(three, now).get(0).ticks() > buffs.get(0).ticks());
        ItemStack spiced = craft(level, "plate", "minecraft:cooked_beef", "salt", "minecraft:baked_potato");
        check.accept("a spice adds a little", spiced.has(KitchenContent.SEASONED.get())
                && Buffs.of(spiced, now).get(0).ticks() > buffs.get(0).ticks());
        ItemStack starred = stack("minecraft:cooked_beef");
        starred.set(KitchenContent.GRADE.get(), 5);
        ItemStack graded = craft(level, grid(stack("plate"), starred));
        ItemStack plain = craft(level, "plate", "minecraft:cooked_beef");
        check.accept("grade stars carry and lengthen", graded.getOrDefault(KitchenContent.GRADE.get(), 1) == 5
                && Buffs.of(graded, now).get(0).ticks() > Buffs.of(plain, now).get(0).ticks());

        ItemStack bowl = craft(level, "empty_stew_bowl", "minecraft:cooked_salmon", "minecraft:bread", "minecraft:beetroot",
                "minecraft:sweet_berries");
        check.accept("a bowl of four composes, fish for water breathing: " + bowl.getHoverName().getString(), is(bowl, "meal_bowl")
                && Buffs.of(bowl, now).get(0).effect().toString().equals("minecraft:water_breathing"));
        ItemStack cup = craft(level, "empty_mug", "minecraft:sweet_berries", "minecraft:milk_bucket", "minecraft:apple");
        check.accept("a cup takes a drink and two additions: " + cup.getHoverName().getString(), is(cup, "meal_cup")
                && cup.get(KitchenContent.MEAL.get()).parts().get(0).toString().equals("minecraft:milk_bucket")
                && Buffs.of(cup, now).get(0).effect().toString().equals("minecraft:absorption"));
        CraftingInput milk = grid(stack("empty_mug"), stack("minecraft:milk_bucket"), stack("minecraft:apple"));
        var holder = level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, milk, level).orElseThrow();
        check.accept("the bucket comes back from the grid", holder.value().getRemainingItems(milk).stream()
                .anyMatch(left -> left.is(net.minecraft.world.item.Items.BUCKET)));
        check.accept("a cup with no drink is nothing", craft(level, "empty_mug", "minecraft:apple").isEmpty());
        check.accept("a plate of four is too many", craft(level, "plate", "minecraft:apple", "minecraft:apple", "minecraft:apple",
                "minecraft:apple").isEmpty());
        check.accept("a stick is no food", craft(level, "plate", "minecraft:stick").isEmpty());

        var use = plate.get(DataComponents.USE_REMAINDER);
        check.accept("the plate comes back after eating", use != null && is(use.convertInto().create(), "plate"));
        ItemStack left = plate.copy().finishUsingItem(level, net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level));
        check.accept("eating it leaves the plate", is(left, "plate"));
        var player = net.neoforged.neoforge.common.util.FakePlayerFactory.getMinecraft(level);
        player.removeAllEffects();
        player.getFoodData().setFoodLevel(0);
        Buffs.eatMeal(player, bowl);
        check.accept("eating fills and buffs", player.getFoodData().getFoodLevel() > 0 && !player.getActiveEffects().isEmpty());
        player.removeAllEffects();

        ItemStack old = bowl.copy();
        Spoilage.age(old, now, 0);
        check.accept("a bowl with fresh fish or bread spoils", Spoilage.spoils(old) && old.has(KitchenContent.MADE.get()));
        check.accept("and goes stale", Spoilage.stale(old, now + Settings.days(100)) && Buffs.of(old, now + Settings.days(100)).isEmpty());
        ItemStack compost = Spoilage.age(old, now + Settings.days(100), 0);
        check.accept("then compost, and the bowl is handed back", compost != old && is(Spoilage.container(old), "empty_stew_bowl"));
    }
}
