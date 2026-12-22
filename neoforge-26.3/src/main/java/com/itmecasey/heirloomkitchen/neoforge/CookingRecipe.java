package com.itmecasey.heirloomkitchen.neoforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * Datapack type {@code heirloomkitchen:cooking}: what a station makes. {@code time} names a config time (or a number of
 * strokes for work done by hand); {@code ticks} sets an exact time instead.
 */
public record CookingRecipe(String station, List<Counted> ingredients, Optional<Item> tool, ItemStackTemplate result, String time,
        int ticks) implements Recipe<CookingRecipe.Input> {
    public static final TagKey<Item> SEASONINGS = TagKey.create(Registries.ITEM,
            Identifier.fromNamespaceAndPath("heirloomkitchen", "seasonings"));

    public record Counted(Ingredient ingredient, int count) {
        static final Codec<Counted> CODEC = RecordCodecBuilder.create(i -> i.group(
                Ingredient.CODEC.fieldOf("ingredient").forGetter(Counted::ingredient),
                Codec.intRange(1, 64).optionalFieldOf("count", 1).forGetter(Counted::count)).apply(i, Counted::new));
        static final StreamCodec<RegistryFriendlyByteBuf, Counted> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, Counted::ingredient, ByteBufCodecs.VAR_INT, Counted::count, Counted::new);
    }

    /** The station's input slots and its tool slot. */
    public record Input(List<ItemStack> inputs, ItemStack tool) implements RecipeInput {
        @Override
        public ItemStack getItem(int slot) {
            return inputs.get(slot);
        }

        @Override
        public int size() {
            return inputs.size();
        }
    }

    /** How many to take from each input slot, and which slot seasons the dish (-1: none). */
    public record Plan(int[] take, int seasoning) {
    }

    public static final MapCodec<CookingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("station").forGetter(CookingRecipe::station),
            Counted.CODEC.listOf(1, 6).fieldOf("ingredients").forGetter(CookingRecipe::ingredients),
            Item.CODEC.xmap(holder -> holder.value(), item -> item.builtInRegistryHolder()).optionalFieldOf("tool").forGetter(CookingRecipe::tool),
            ItemStackTemplate.CODEC.fieldOf("result").forGetter(CookingRecipe::result),
            Codec.STRING.optionalFieldOf("time", "counter").forGetter(CookingRecipe::time),
            Codec.INT.optionalFieldOf("ticks", 0).forGetter(CookingRecipe::ticks)).apply(i, CookingRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, CookingRecipe> STREAM_CODEC = StreamCodec.of(
            (buf, recipe) -> {
                buf.writeUtf(recipe.station);
                buf.writeVarInt(recipe.ingredients.size());
                recipe.ingredients.forEach(counted -> Counted.STREAM_CODEC.encode(buf, counted));
                ByteBufCodecs.optional(Item.STREAM_CODEC).encode(buf, recipe.tool.map(Item::builtInRegistryHolder));
                ItemStackTemplate.STREAM_CODEC.encode(buf, recipe.result);
                buf.writeUtf(recipe.time);
                buf.writeVarInt(recipe.ticks);
            },
            buf -> {
                String station = buf.readUtf();
                List<Counted> ingredients = new ArrayList<>();
                for (int n = buf.readVarInt(); n > 0; n--) {
                    ingredients.add(Counted.STREAM_CODEC.decode(buf));
                }
                Optional<Item> tool = ByteBufCodecs.optional(Item.STREAM_CODEC).decode(buf).map(holder -> holder.value());
                return new CookingRecipe(station, ingredients, tool, ItemStackTemplate.STREAM_CODEC.decode(buf), buf.readUtf(), buf.readVarInt());
            });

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
        SlicedIngredient sliced = SlicedIngredient.inside(counted.ingredient());
        return (sliced == null ? counted.ingredient() : sliced.of()).items().count();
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
        Foods.Food food = Foods.all().get(net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(result.item().value()).getPath());
        return food != null && !food.drink() && !food.buffs().isEmpty();
    }

    @Override
    public boolean matches(Input input, Level level) {
        return plan(input) != null;
    }

    @Override
    public ItemStack assemble(Input input) {
        return result.create();
    }

    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public boolean showNotification() {
        return false;
    }

    @Override
    public String group() {
        return "";
    }

    @Override
    public RecipeSerializer<CookingRecipe> getSerializer() {
        return KitchenContent.COOKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<CookingRecipe> getType() {
        return KitchenContent.COOKING.get();
    }

    @Override
    public PlacementInfo placementInfo() {
        return PlacementInfo.NOT_PLACEABLE;
    }

    @Override
    public RecipeBookCategory recipeBookCategory() {
        return RecipeBookCategories.CRAFTING_MISC;
    }
}
