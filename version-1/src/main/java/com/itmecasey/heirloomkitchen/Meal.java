package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Optional;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;

/**
 * A plate, bowl or cup put together from any foods. The component holds only what is in it, in one fixed form: the vessel,
 * a cup's drink, and the other foods sorted by id. The same ingredients always give the same component, so identical meals
 * stack, compare equal and can be named in commands, recipes and quests. Order on the plate, buffs, food values, name,
 * spoiling and icon are all worked out from it, so config changes reach meals already made.
 */
public record Meal(ResourceLocation vessel, Optional<ResourceLocation> drink, List<ResourceLocation> foods) {
    public Meal {
        foods = foods.stream().sorted(Comparator.comparing(ResourceLocation::toString)).toList();
    }

    public static final Codec<Meal> CODEC = RecordCodecBuilder.create(i -> i.group(
            ResourceLocation.CODEC.fieldOf("vessel").forGetter(Meal::vessel),
            ResourceLocation.CODEC.optionalFieldOf("drink").forGetter(Meal::drink),
            ResourceLocation.CODEC.listOf().optionalFieldOf("foods", List.of()).forGetter(Meal::foods)).apply(i, Meal::new));
    public static final StreamCodec<ByteBuf, Meal> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, Meal::vessel, ByteBufCodecs.optional(ResourceLocation.STREAM_CODEC), Meal::drink,
            ResourceLocation.STREAM_CODEC.apply(ByteBufCodecs.list()), Meal::foods, Meal::new);

    /** The ingredients, main one first: a cup's drink, then the most filling. */
    public List<ResourceLocation> parts() {
        List<ResourceLocation> parts = new ArrayList<>(foods);
        parts.sort(Comparator.<ResourceLocation>comparingDouble(part -> -values(stack(part))[0])
                .thenComparingInt(part -> {
                    Group group = group(stack(part));
                    return group == null ? Group.values().length : group.ordinal();
                })
                .thenComparing(ResourceLocation::toString));
        drink.ifPresent(liquid -> parts.add(0, liquid));
        return parts;
    }

    /** How a meal spoils, as raw meat and fish, fruit and vegetables, or a cooked dish does. */
    public static final int KEEPS = 0;
    public static final int FRESH = 1;
    public static final int PRODUCE = 2;
    public static final int COOKED = 3;

    public enum Vessel {
        PLATE("meal_plate"), BOWL("meal_bowl"), CUP("meal_cup");

        public final String item;

        Vessel(String item) {
            this.item = item;
        }
    }

    /** The food groups, and the buff the main ingredient's group gives. */
    public enum Group {
        MEAT("minecraft:strength"), FISH("minecraft:water_breathing"), GRAIN("heirloomkitchen:slow_hunger"),
        DAIRY("minecraft:absorption"), VEGETABLE("minecraft:resistance"), FRUIT("minecraft:speed");

        public final ResourceLocation effect;
        private final TagKey<Item> tag;

        Group(String effect) {
            this.effect = ResourceLocation.parse(effect);
            this.tag = tagKey("group/" + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    private static final TagKey<Item> FOODS = tagKey("meal/foods");
    private static final TagKey<Item> DRINKS = tagKey("meal/drinks");
    private static final TagKey<Item> EXCLUDED = tagKey("meal/excluded");
    /** Dishes that are a bowl, plate, jar or pot with food in it. */
    private static final TagKey<Item> IN_VESSEL = tagKey("meal/in_vessel");
    private static final String SLICED_PREFIX = "sliced/";

    private static TagKey<Item> tagKey(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath(ModInfo.ID, path));
    }

    /** Which vessel an empty item is, or null. */
    public static Vessel vessel(ItemStack stack) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        if (!id.getNamespace().equals(ModInfo.ID)) {
            return null;
        }
        return switch (id.getPath()) {
            case "plate" -> Vessel.PLATE;
            case "empty_stew_bowl" -> Vessel.BOWL;
            case "empty_mug", "empty_glass" -> Vessel.CUP;
            default -> null;
        };
    }

    public Vessel kind() {
        Vessel kind = vessel(new ItemStack(item(vessel)));
        return kind == null ? Vessel.PLATE : kind;
    }

    public static Item item(ResourceLocation id) {
        return BuiltInRegistries.ITEM.get(id);
    }

    /** An ingredient as a meal writes it down: an item id, or for sliced food {@code heirloomkitchen:sliced/<mod>/<food>}. */
    public static ResourceLocation idOf(ItemStack stack) {
        ResourceLocation source = Sliced.source(stack);
        return source == null ? BuiltInRegistries.ITEM.getKey(stack.getItem())
                : ResourceLocation.fromNamespaceAndPath(ModInfo.ID, SLICED_PREFIX + source.getNamespace() + "/" + source.getPath());
    }

    /** One of the ingredient an id of {@link #idOf} stands for. */
    public static ItemStack stack(ResourceLocation id) {
        if (id.getNamespace().equals(ModInfo.ID) && id.getPath().startsWith(SLICED_PREFIX)) {
            String rest = id.getPath().substring(SLICED_PREFIX.length());
            int cut = rest.indexOf('/');
            if (cut > 0) {
                return Sliced.of(new ItemStack(item(ResourceLocation.fromNamespaceAndPath(rest.substring(0, cut), rest.substring(cut + 1)))));
            }
        }
        return new ItemStack(item(id));
    }

    static Foods.Food kitchenFood(Item item) {
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(ModInfo.ID) ? Foods.all().get(id.getPath()) : null;
    }

    /** Whether a stack brings a vessel with it, so it cannot go on a plate or in a bowl or cup as a food. */
    public static boolean inVessel(ItemStack stack) {
        Foods.Food food = kitchenFood(stack.getItem());
        return stack.is(IN_VESSEL) || food != null && food.container() != null || !com.itmecasey.heirloomkitchen.version.Mc.leftBehind(stack).isEmpty()
                || com.itmecasey.heirloomkitchen.loader.Loader.hasRemainder(stack);
    }

    /** Only food goes on a plate, in a bowl or in with a drink: nothing that is or comes in a vessel. */
    public static boolean isPlateable(ItemStack stack) {
        return isFood(stack) && !inVessel(stack);
    }

    static boolean excluded(ItemStack stack) {
        return stack.isEmpty() || stack.is(EXCLUDED) || stack.has(KitchenContent.MEAL.get()) || vessel(stack) != null;
    }

    /** Something drunk, or a liquid: what a cup starts from. */
    public static boolean isDrink(ItemStack stack) {
        if (excluded(stack)) {
            return false;
        }
        if (stack.is(Items.POTION)) {
            var potion = stack.get(DataComponents.POTION_CONTENTS);
            return potion != null && potion.is(Potions.WATER);
        }
        if (stack.is(DRINKS)) {
            return true;
        }
        Foods.Food food = kitchenFood(stack.getItem());
        if (food != null) {
            return food.drink();
        }
        return stack.getUseAnimation() == UseAnim.DRINK && !stack.has(DataComponents.POTION_CONTENTS);
    }

    /** Something eaten: any mod's food, by its food component, or anything the foods tag adds. */
    public static boolean isFood(ItemStack stack) {
        if (excluded(stack) || isDrink(stack) || stack.is(Items.POTION)) {
            return false;
        }
        if (Sliced.source(stack) != null) {
            return isFood(Sliced.whole(stack));
        }
        return !stack.is(Sliced.item()) && (stack.is(FOODS) || stack.has(DataComponents.FOOD) || kitchenFood(stack.getItem()) != null);
    }

    public static Group group(ItemStack stack) {
        stack = Sliced.whole(stack);
        for (Group group : Group.values()) {
            if (stack.is(group.tag)) {
                return group;
            }
        }
        // a named dish counts as the group its own first buff stands for
        Settings.FoodNumbers numbers = kitchenFood(stack.getItem()) == null ? null
                : Settings.FOODS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
        if (numbers != null) {
            String first = numbers.buffs().get().split(",")[0].split("@")[0].trim();
            for (Group group : Group.values()) {
                if (group.effect.toString().equals(first)) {
                    return group;
                }
            }
        }
        return null;
    }

    /** What one of a stack fills: hunger and saturation, from our config or its food component. */
    public static float[] values(ItemStack stack) {
        stack = Sliced.whole(stack);
        if (kitchenFood(stack.getItem()) != null) {
            Settings.FoodNumbers numbers = Settings.FOODS.get(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath());
            if (numbers != null) {
                return new float[] {numbers.hunger().get(), numbers.saturation().get().floatValue()};
            }
        }
        FoodProperties food = stack.get(DataComponents.FOOD);
        return food == null ? new float[2] : new float[] {food.nutrition(), food.saturation()};
    }

    public int hunger() {
        float sum = 0;
        for (ResourceLocation part : parts()) {
            sum += values(stack(part))[0];
        }
        return Math.min(Settings.mealHungerCap.get(), Math.round(sum * Settings.mealHunger.get().floatValue()));
    }

    public float saturation() {
        float sum = 0;
        for (ResourceLocation part : parts()) {
            sum += values(stack(part))[1];
        }
        return Math.min(Settings.mealHungerCap.get(), sum * Settings.mealSaturation.get().floatValue());
    }

    /** The group that decides the buff: the main ingredient's, or the next one's that has a group. */
    public Group buffGroup() {
        for (ResourceLocation part : parts()) {
            Group group = group(stack(part));
            if (group != null) {
                return group;
            }
        }
        return null;
    }

    public long groups() {
        Set<Group> groups = parts().stream().map(part -> group(stack(part))).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        return groups.size();
    }

    /** As the ingredient that goes off soonest. */
    public int spoil() {
        int spoil = KEEPS;
        for (ResourceLocation part : parts()) {
            int own = Spoilage.kind(stack(part));
            if (own != KEEPS && staleDays(own) < staleDays(spoil)) {
                spoil = own;
            }
        }
        return spoil;
    }

    public boolean alcohol() {
        return parts().stream().anyMatch(part -> {
            Foods.Food food = kitchenFood(stack(part).getItem());
            return food != null && food.alcohol();
        });
    }

    private static double staleDays(int spoil) {
        return switch (spoil) {
            case FRESH -> Settings.freshStaleDays.get();
            case PRODUCE -> Settings.produceStaleDays.get();
            case COOKED -> Settings.cookedStaleDays.get();
            default -> Double.MAX_VALUE;
        };
    }

    /** The composed item for an empty vessel and one of each food; a cup's drink is picked out of them. */
    public static ItemStack compose(ItemStack vessel, List<ItemStack> foods, boolean seasoned) {
        Vessel kind = vessel(vessel);
        Optional<ResourceLocation> drink = kind != Vessel.CUP ? Optional.empty()
                : foods.stream().filter(Meal::isDrink).map(Meal::idOf)
                        .min(Comparator.comparing(ResourceLocation::toString));
        List<ResourceLocation> rest = new ArrayList<>(foods.stream().map(Meal::idOf).toList());
        drink.ifPresent(rest::remove);
        Long made = null;
        int stars = 0;
        for (ItemStack stack : foods) {
            Long age = stack.get(KitchenContent.MADE.get());
            if (age != null && (made == null || age < made)) {
                made = age;
            }
            stars += Grade.of(stack);
        }
        stars = Math.round((float) stars / foods.size());
        ItemStack result = new ItemStack(Content.item(kind.item));
        result.set(KitchenContent.MEAL.get(), new Meal(BuiltInRegistries.ITEM.getKey(vessel.getItem()), drink, rest));
        if (made != null) {
            result.set(KitchenContent.MADE.get(), made);
        }
        if (stars > 1) {
            result.set(KitchenContent.GRADE.get(), stars);
        }
        if (seasoned) {
            result.set(KitchenContent.SEASONED.get(), true);
        }
        return result;
    }

    /** The empty vessel, which is handed back. */
    public ItemStack emptied() {
        return new ItemStack(item(vessel));
    }

    /** A meal's lore: each ingredient's name, its stars and whether it is seasoned. */
    public List<Component> lines(ItemStack stack) {
        List<Component> lines = new ArrayList<>();
        for (ResourceLocation part : parts()) {
            lines.add(gray(partName(part).copy()));
        }
        int stars = Grade.of(stack);
        if (stars > 1) {
            lines.add(gray(Component.literal("\u2605".repeat(stars) + "\u2606".repeat(5 - stars))));
        }
        if (stack.has(KitchenContent.SEASONED.get())) {
            lines.add(gray(Component.translatable("food.heirloomkitchen.seasoned")));
        }
        return lines;
    }

    private static Component gray(net.minecraft.network.chat.MutableComponent text) {
        return text.withStyle(style -> style.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY));
    }

    private static final Set<String> PLAIN = Set.of("milk_bucket", "water_bucket", "potion", "honey_bottle", "cow_milk_bottle",
            "goat_milk_bottle", "sheep_milk_bottle", "buffalo_milk_bottle", "apple_juice_glass", "grape_juice_glass",
            "orange_juice_glass");

    /** An ingredient as a dish names it: the milk, not the bucket it came in. */
    private static Component partName(ResourceLocation part) {
        return PLAIN.contains(part.getPath()) ? Component.translatable("meal.heirloomkitchen.part." + part.getPath())
                : stack(part).getHoverName();
    }

    /** "Roast Chicken with Mashed Potatoes and Salad Plate", or a count of the rest when that would run too long. */
    public Component name() {
        List<Component> names = parts().stream().map(Meal::partName).toList();
        Component holder = Component.translatable("meal.heirloomkitchen." + vessel.getPath().replace("empty_", "").replace("stew_", ""));
        if (names.size() == 1) {
            return Component.translatable("meal.heirloomkitchen.one", names.get(0), holder);
        }
        if (names.stream().mapToInt(name -> name.getString().length()).sum() > 48) {
            return Component.translatable("meal.heirloomkitchen.more", names.get(0), holder, names.size() - 1);
        }
        Component sides = names.get(1);
        for (int i = 2; i < names.size(); i++) {
            sides = Component.translatable(i == names.size() - 1 ? "meal.heirloomkitchen.and" : "meal.heirloomkitchen.comma",
                    sides, names.get(i));
        }
        return Component.translatable("meal.heirloomkitchen.with", names.get(0), sides, holder);
    }
}
