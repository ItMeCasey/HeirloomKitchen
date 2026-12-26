package com.itmecasey.heirloomkitchen.compat;

import java.nio.charset.StandardCharsets;
import java.io.InputStreamReader;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.ChoppingRecipe;
import com.itmecasey.heirloomkitchen.CookingRecipe;
import com.itmecasey.heirloomkitchen.KitchenContent;
import com.itmecasey.heirloomkitchen.KitchenShapeless;
import com.itmecasey.heirloomkitchen.Meal;
import com.itmecasey.heirloomkitchen.Sliced;
import com.itmecasey.heirloomkitchen.SlicedFood;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import com.itmecasey.heirloomkitchen.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/**
 * What every recipe viewer shows: the kitchen's recipes that can be made with what is installed, and the items that
 * cannot be had at all. The server works both out and sends them; no viewer classes are used here.
 */
public final class Pages {
    public static final int WIDTH = 140;
    public static final int HEIGHT = 50;
    public static final int SLOT = 18;
    public static final int OUTPUT_X = 116;
    public static final int OUTPUT_Y = 7;
    /** Every place a page can come from, in viewer order, with the block that stands for it. */
    public static final List<String> STATIONS = List.of("chopping", "butcher_block", "counter", "mixing_bowl", "stove", "oven", "grill", "smoker", "still",
            "rack", "barrel", "ice_box", "feast_table", "assembly");

    /** One recipe: what each slot accepts, the tool, the result and how long it takes. */
    public record Page(ResourceLocation id, String station, List<List<ItemStack>> inputs, ItemStack tool, ItemStack output, String time) {
    }

    private static List<Page> pages = List.of();
    private static List<ItemStack> hidden = List.of();

    private Pages() {
    }

    public static List<Page> pages() {
        return pages;
    }

    public static List<Page> pages(String station) {
        return pages.stream().filter(page -> page.station().equals(station)).toList();
    }

    public static List<ItemStack> hidden() {
        return hidden;
    }

    static void set(List<Page> sent, List<ItemStack> unobtainable) {
        pages = List.copyOf(sent);
        hidden = List.copyOf(unobtainable);
    }

    public static ResourceLocation category(String station) {
        return ResourceLocation.fromNamespaceAndPath(ModInfo.ID, station);
    }

    public static String block(String station) {
        return switch (station) {
            case "chopping", "butcher_block" -> "butcher_block";
            case "counter" -> "kitchen_counter";
            case "barrel" -> "cellar_barrel";
            case "smoker" -> "wood_smoker";
            case "rack" -> "aging_rack";
            case "assembly" -> "plate";
            default -> station;
        };
    }

    public static Component title(String station) {
        Component block = Component.translatable("block." + ModInfo.ID + "." + block(station));
        return station.equals("chopping") || station.equals("assembly") ? Component.translatable("gui." + ModInfo.ID + "." + station) : block;
    }

    private record Source(ResourceLocation id, List<Ingredient> ingredients, ItemStackTemplate result) {
    }

    /** The pages and the unobtainable items. */
    public record Collected(List<Page> pages, List<ItemStack> hidden) {
    }

    public static Collected collect(MinecraftServer server) {
        List<Source> sources = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            ResourceLocation id = holder.id();
            if (!id.getNamespace().equals(ModInfo.ID)) {
                continue;
            }
            var recipe = holder.value();
            if (recipe instanceof CookingRecipe made) {
                sources.add(new Source(id, made.ingredients().stream().map(CookingRecipe.Counted::ingredient).toList(), made.result()));
            } else if (recipe instanceof ChoppingRecipe made) {
                sources.add(new Source(id, List.of(made.input()), made.made()));
            } else if (recipe instanceof KitchenShapeless made) {
                if (!made.easy()) {
                    sources.add(new Source(id, made.parts(), made.made()));
                }
            } else if (recipe instanceof ShapelessRecipe made) {
                sources.add(new Source(id, made.getIngredients(), new ItemStackTemplate(made.getResultItem(server.registryAccess()))));
            } else if (recipe instanceof ShapedRecipe made) {
                sources.add(new Source(id, made.getIngredients().stream().filter(part -> !part.isEmpty()).toList(),
                        new ItemStackTemplate(made.getResultItem(server.registryAccess()))));
            }
        }
        Set<Item> results = new HashSet<>();
        sources.forEach(source -> results.add(source.result().create().getItem()));
        // a recipe its conditions kept out still says the kitchen makes that item, so it is hidden unless another one can
        gated().forEach(results::add);
        // everything the kitchen does not make is taken as obtainable; what it makes has to be reachable from that
        Set<Item> made = new HashSet<>();
        // cloves, nutmeg and cumin come from the world and from traders
        for (String found : List.of("cloves", "nutmeg", "cumin_seeds")) {
            made.add(BuiltInRegistries.ITEM.get(category(found)));
        }
        boolean grown = true;
        while (grown) {
            grown = false;
            for (Source source : sources) {
                Item result = source.result().create().getItem();
                if (!made.contains(result) && possible(source.ingredients(), results, made)) {
                    made.add(result);
                    grown = true;
                }
            }
        }
        List<ItemStack> hidden = results.stream().filter(item -> !made.contains(item)
                        && BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(ModInfo.ID))
                .map(ItemStack::new).toList();
        List<Page> pages = new ArrayList<>();
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            ResourceLocation id = holder.id();
            if (holder.value() instanceof CookingRecipe recipe) {
                List<List<ItemStack>> inputs = new ArrayList<>();
                for (CookingRecipe.Counted counted : recipe.ingredients()) {
                    inputs.add(stacks(counted.ingredient(), counted.count(), results, made));
                }
                ItemStack tool = recipe.tool().map(ItemStack::new)
                        .orElse(recipe.station().equals("butcher_block") ? new ItemStack(BuiltInRegistries.ITEM.get(category("knife"))) : ItemStack.EMPTY);
                // bowl work has a category of its own: the bowl is its station and the whisk the tool in hand
                String station = recipe.time().equals("whisk") ? "mixing_bowl" : recipe.station();
                if (station.equals("mixing_bowl")) {
                    tool = new ItemStack(BuiltInRegistries.ITEM.get(category("whisk")));
                }
                if (inputs.stream().noneMatch(List::isEmpty)) {
                    pages.add(new Page(id, station, inputs, tool, recipe.result().create(), time(recipe)));
                }
            } else if (holder.value() instanceof ChoppingRecipe recipe) {
                List<ItemStack> inputs = stacks(recipe.input(), 1, results, made);
                if (!inputs.isEmpty()) {
                    pages.add(new Page(id, "chopping", List.of(inputs), new ItemStack(BuiltInRegistries.ITEM.get(category("knife"))),
                            recipe.made().create(), ""));
                }
            }
        }
        pages.addAll(meals());
        pages.addAll(slicing(server, results, made));
        pages.sort(Comparator.<Page>comparingInt(page -> STATIONS.indexOf(page.station())).thenComparing(page -> page.id().toString()));
        return new Collected(pages, hidden);
    }

    /** The results of the recipes that carry load conditions. */
    private static List<Item> gated() {
        String path = "/assets/" + ModInfo.ID + "/gated.json";
        try (var stream = Pages.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("cannot read " + path);
            }
            return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray().asList().stream()
                    .map(id -> BuiltInRegistries.ITEM.get(ResourceLocation.parse(id.getAsString()))).toList();
        } catch (java.io.IOException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }

    /** A few example plates, bowls and cups, put together as the crafting grid would. */
    private static List<Page> meals() {
        String[][] examples = {{"plate", "heirloomkitchen:roast_duck", "minecraft:baked_potato", "heirloomkitchen:sourdough"},
                {"plate", "minecraft:cooked_beef", "minecraft:baked_potato", "heirloomkitchen:sliced/minecraft/carrot"},
                {"empty_stew_bowl", "minecraft:cooked_salmon", "minecraft:bread", "minecraft:beetroot", "minecraft:sweet_berries"},
                {"empty_mug", "minecraft:milk_bucket", "minecraft:sweet_berries"},
                {"empty_glass", "heirloomkitchen:apple_juice_glass", "minecraft:melon_slice", "minecraft:glow_berries"}};
        List<Page> pages = new ArrayList<>();
        for (int i = 0; i < examples.length; i++) {
            ItemStack vessel = new ItemStack(BuiltInRegistries.ITEM.get(category(examples[i][0])));
            List<ItemStack> foods = new ArrayList<>();
            for (int n = 1; n < examples[i].length; n++) {
                foods.add(Meal.stack(ResourceLocation.parse(examples[i][n])));
            }
            pages.add(meal(Meal.compose(vessel, foods, false)));
        }
        return pages;
    }

    /** The page that makes one particular composed meal, or null when the stack is not one. */
    public static Page meal(ItemStack stack) {
        Meal meal = stack.get(KitchenContent.MEAL.get());
        if (meal == null) {
            return null;
        }
        List<List<ItemStack>> inputs = new ArrayList<>();
        inputs.add(List.of(meal.emptied()));
        meal.parts().forEach(part -> inputs.add(List.of(Meal.stack(part))));
        if (stack.has(KitchenContent.SEASONED.get())) {
            inputs.add(BuiltInRegistries.ITEM.stream().map(ItemStack::new)
                    .filter(spice -> spice.is(CookingRecipe.SEASONINGS)).toList());
        }
        return new Page(category("assembly/" + Integer.toHexString(meal.toString().hashCode())), "assembly", inputs, ItemStack.EMPTY,
                stack.copyWithCount(1), "grid");
    }

    /** The example page that already shows this meal, if one does. */
    public static boolean shown(ItemStack stack) {
        Meal meal = stack.get(KitchenContent.MEAL.get());
        return pages("assembly").stream().anyMatch(page -> meal != null && meal.equals(page.output().get(KitchenContent.MEAL.get())));
    }

    /** The items an ingredient can come from: for sliced food, the foods that can be cut for it. */
    @SuppressWarnings("deprecation")
    private static Stream<Item> from(Ingredient ingredient) {
        SlicedFood sliced = SlicedFood.inside(ingredient);
        return sliced == null ? com.itmecasey.heirloomkitchen.version.Mc.items(ingredient) : sliced.sources();
    }

    private static boolean possible(List<Ingredient> ingredients, Set<Item> results, Set<Item> made) {
        return ingredients.stream().allMatch(ingredient -> from(ingredient).anyMatch(item -> !results.contains(item) || made.contains(item)));
    }

    private static List<ItemStack> stacks(Ingredient ingredient, int count, Set<Item> results, Set<Item> made) {
        boolean sliced = SlicedFood.inside(ingredient) != null;
        Map<Item, ItemStack> stacks = new LinkedHashMap<>();
        from(ingredient).filter(item -> !results.contains(item) || made.contains(item)).forEach(item -> {
            ItemStack stack = sliced ? Sliced.of(new ItemStack(item)) : new ItemStack(item);
            stack.setCount(count);
            stacks.put(item, stack);
        });
        return List.copyOf(stacks.values());
    }

    /** Every installed food the knife slices, which is every food some recipe takes sliced, one page each. */
    private static List<Page> slicing(MinecraftServer server, Set<Item> results, Set<Item> made) {
        List<Ingredient> own = server.getRecipeManager().getRecipes().stream().map(RecipeHolder::value)
                .filter(recipe -> recipe instanceof ChoppingRecipe).map(recipe -> ((ChoppingRecipe) recipe).input()).toList();
        ItemStack knife = new ItemStack(BuiltInRegistries.ITEM.get(category("knife")));
        List<Page> pages = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            ItemStack whole = new ItemStack(item);
            if (results.contains(item) && !made.contains(item) || !Sliced.sliceable(whole) || !Sliced.used(server, whole)
                    || own.stream().anyMatch(ingredient -> ingredient.test(whole))) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            pages.add(new Page(category("chopping/sliced/" + id.getNamespace() + "/" + id.getPath()), "chopping",
                    List.of(List.of(whole)), knife, Sliced.of(whole), ""));
        }
        return pages;
    }

    private static String time(CookingRecipe recipe) {
        if (recipe.handsOn() || recipe.time().equals("chop")) {
            return "hands";
        }
        int ticks = recipe.duration();
        return ticks >= 24000 ? "days:" + ticks / 24000 : ticks >= 1200 ? "minutes:" + ticks / 1200 : "seconds:" + ticks / 20;
    }

    /** The line a page shows for its time. */
    public static Component timeLine(Page page) {
        if (page.time().equals("grid")) {
            return Component.empty();
        }
        if (page.time().isEmpty() || page.time().equals("hands")) {
            return Component.translatable("gui." + ModInfo.ID + ".hands");
        }
        String[] parts = page.time().split(":");
        return Component.translatable("gui." + ModInfo.ID + "." + parts[0], parts[1]);
    }
}
