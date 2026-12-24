package com.itmecasey.heirloomkitchen;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Datapack type {@code heirloomkitchen:cooking}: what a station makes. {@code time} names a config time (or a number of
 * strokes for work done by hand); {@code ticks} sets an exact time instead.
 */
public record CookingRecipe(ResourceLocation id, String station, List<Counted> ingredients, Optional<Item> tool,
        ItemStackTemplate result, String time, int ticks) implements Recipe<CookingRecipe.Input> {
    public static final TagKey<Item> SEASONINGS = TagKey.create(Registries.ITEM,
            new ResourceLocation("heirloomkitchen", "seasonings"));

    public record Counted(Ingredient ingredient, int count) {
    }

    /** The station's input slots and its tool slot. */
    public static final class Input extends SimpleContainer {
        private final List<ItemStack> inputs;
        private final ItemStack tool;

        public Input(List<ItemStack> inputs, ItemStack tool) {
            super(inputs.toArray(ItemStack[]::new));
            this.inputs = inputs;
            this.tool = tool;
        }

        public List<ItemStack> inputs() {
            return inputs;
        }

        public ItemStack tool() {
            return tool;
        }
    }

    /** How many to take from each input slot, and which slot seasons the dish (-1: none). */
    public record Plan(int[] take, int seasoning) {
    }

    static ItemStackTemplate result(JsonObject json) {
        JsonObject made = GsonHelper.getAsJsonObject(json, "result");
        return new ItemStackTemplate(item(GsonHelper.getAsString(made, "id")), GsonHelper.getAsInt(made, "count", 1));
    }

    static Item item(String name) {
        return BuiltInRegistries.ITEM.getOptional(new ResourceLocation(name))
                .orElseThrow(() -> new com.google.gson.JsonSyntaxException("unknown item " + name));
    }

    static final RecipeSerializer<CookingRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public CookingRecipe fromJson(ResourceLocation id, JsonObject json) {
            List<Counted> ingredients = new ArrayList<>();
            for (JsonElement element : GsonHelper.getAsJsonArray(json, "ingredients")) {
                JsonObject one = element.getAsJsonObject();
                ingredients.add(new Counted(Ingredient.fromJson(one.get("ingredient"), false), GsonHelper.getAsInt(one, "count", 1)));
            }
            Optional<Item> tool = json.has("tool") ? Optional.of(item(GsonHelper.getAsString(json, "tool"))) : Optional.empty();
            return new CookingRecipe(id, GsonHelper.getAsString(json, "station"), ingredients, tool, result(json),
                    GsonHelper.getAsString(json, "time", "counter"), GsonHelper.getAsInt(json, "ticks", 0));
        }

        @Override
        public CookingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            String station = buf.readUtf();
            List<Counted> ingredients = new ArrayList<>();
            for (int n = buf.readVarInt(); n > 0; n--) {
                ingredients.add(new Counted(Ingredient.fromNetwork(buf), buf.readVarInt()));
            }
            Optional<Item> tool = buf.readOptional(b -> BuiltInRegistries.ITEM.get(b.readResourceLocation()));
            ItemStack made = buf.readItem();
            return new CookingRecipe(id, station, ingredients, tool, new ItemStackTemplate(made), buf.readUtf(), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, CookingRecipe recipe) {
            buf.writeUtf(recipe.station);
            buf.writeVarInt(recipe.ingredients.size());
            recipe.ingredients.forEach(counted -> {
                counted.ingredient().toNetwork(buf);
                buf.writeVarInt(counted.count());
            });
            buf.writeOptional(recipe.tool, (b, item) -> b.writeResourceLocation(BuiltInRegistries.ITEM.getKey(item)));
            buf.writeItem(recipe.result.create());
            buf.writeUtf(recipe.time);
            buf.writeVarInt(recipe.ticks);
        }
    };

    public int duration() {
        return ticks > 0 ? ticks : Settings.ticks(time);
    }

    public boolean handsOn() {
        return ticks <= 0 && Settings.handsOn(time);
    }

    public int units() {
        return ingredients.stream().mapToInt(Counted::count).sum();
    }

    private static long choices(Counted counted) {
        SlicedFood sliced = SlicedFood.inside(counted.ingredient());
        return com.itmecasey.heirloomkitchen.version.Mc.items(sliced == null ? counted.ingredient() : sliced.of()).count();
    }

    /** What to take from the slots, or null if they do not make this dish. */
    public Plan plan(Input input) {
        if (tool.isPresent() && !input.tool().is(tool.get())) {
            return null;
        }
        List<ItemStack> slots = input.inputs();
        int[] take = new int[slots.size()];
        // the pickiest ingredient first, so a broad one does not use up its item
        List<Counted> ordered = ingredients.stream()
                .sorted(Comparator.comparingLong(CookingRecipe::choices)).toList();
        for (Counted counted : ordered) {
            int need = counted.count();
            for (int slot = 0; slot < slots.size() && need > 0; slot++) {
                ItemStack stack = slots.get(slot);
                if (!stack.isEmpty() && counted.ingredient().test(stack)) {
                    int used = Math.min(need, stack.getCount() - take[slot]);
                    take[slot] += used;
                    need -= used;
                }
            }
            if (need > 0) {
                return null;
            }
        }
        int seasoning = -1;
        for (int slot = 0; slot < slots.size(); slot++) {
            if (take[slot] == 0 && !slots.get(slot).isEmpty()) {
                if (seasoning < 0 && slots.get(slot).is(SEASONINGS) && seasonable()) {
                    seasoning = slot;
                    take[slot] = 1;
                } else if (!spare(slots, take, slot)) {
                    return null;
                }
            }
        }
        return new Plan(take, seasoning);
    }

    /** More of a food the dish already takes, waiting in a second slot for the next batch. */
    private static boolean spare(List<ItemStack> slots, int[] take, int slot) {
        ItemStack stack = slots.get(slot);
        for (int other = 0; other < slots.size(); other++) {
            if (take[other] > 0 && ItemStack.isSameItem(slots.get(other), stack)
                    && java.util.Objects.equals(Sliced.source(slots.get(other)), Sliced.source(stack))) {
                return true;
            }
        }
        return false;
    }

    private boolean seasonable() {
        Foods.Food food = Foods.all().get(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.create().getItem()).getPath());
        return food != null && !food.drink() && !food.buffs().isEmpty();
    }

    @Override
    public boolean matches(Input input, Level level) {
        return plan(input) != null;
    }

    @Override
    public ItemStack assemble(Input input, RegistryAccess registries) {
        return result.create();
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return result.create();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return false;
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ResourceLocation getId() {
        return id;
    }

    @Override
    public RecipeSerializer<CookingRecipe> getSerializer() {
        return KitchenContent.COOKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<CookingRecipe> getType() {
        return KitchenContent.COOKING.get();
    }
}
