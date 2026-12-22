package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.UseRemainder;

/**
 * A plate, bowl or cup put together from any foods: what it is in, what is on it (the main one first) and how it spoils.
 * Buffs, food values, name and icon are all worked out from these, so config changes reach dishes already made.
 */
public record Meal(Identifier vessel, List<Identifier> parts, int spoil, boolean alcohol) {
    public static final Codec<Meal> CODEC = RecordCodecBuilder.create(i -> i.group(
            Identifier.CODEC.fieldOf("vessel").forGetter(Meal::vessel),
            Identifier.CODEC.listOf().fieldOf("parts").forGetter(Meal::parts),
            Codec.INT.optionalFieldOf("spoil", 0).forGetter(Meal::spoil),
            Codec.BOOL.optionalFieldOf("alcohol", false).forGetter(Meal::alcohol)).apply(i, Meal::new));
    public static final StreamCodec<ByteBuf, Meal> STREAM_CODEC = StreamCodec.composite(
            Identifier.STREAM_CODEC, Meal::vessel, Identifier.STREAM_CODEC.apply(ByteBufCodecs.list()), Meal::parts,
            ByteBufCodecs.VAR_INT, Meal::spoil, ByteBufCodecs.BOOL, Meal::alcohol, Meal::new);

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

        public final Identifier effect;
        private final TagKey<Item> tag;

        Group(String effect) {
            this.effect = Identifier.parse(effect);
            this.tag = tagKey("group/" + name().toLowerCase(java.util.Locale.ROOT));
        }
    }

    private static final TagKey<Item> FOODS = tagKey("meal/foods");
    private static final TagKey<Item> DRINKS = tagKey("meal/drinks");
    private static final TagKey<Item> EXCLUDED = tagKey("meal/excluded");

    private static TagKey<Item> tagKey(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ModInfo.ID, path));
    }

    /** Which vessel an empty item is, or null. */
    public static Vessel vessel(ItemStack stack) {
        Identifier id = BuiltInRegistries.ITEM.getKey(stack.getItem());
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

    public static Item item(Identifier id) {
        return BuiltInRegistries.ITEM.getValue(id);
    }

    private static Foods.Food kitchenFood(Item item) {
        Identifier id = BuiltInRegistries.ITEM.getKey(item);
        return id.getNamespace().equals(ModInfo.ID) ? Foods.all().get(id.getPath()) : null;
    }

    private static boolean excluded(ItemStack stack) {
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
        var consumable = stack.get(DataComponents.CONSUMABLE);
        return consumable != null && consumable.animation() == ItemUseAnimation.DRINK && !stack.has(DataComponents.POTION_CONTENTS);
    }

    /** Something eaten: any mod's food, by its food component, or anything the foods tag adds. */
    public static boolean isFood(ItemStack stack) {
        if (excluded(stack) || isDrink(stack) || stack.is(Items.POTION)) {
            return false;
        }
        return stack.is(FOODS) || stack.has(DataComponents.FOOD) || kitchenFood(stack.getItem()) != null;
    }

    public static Group group(Item item) {
        ItemStack stack = new ItemStack(item);
        for (Group group : Group.values()) {
            if (stack.is(group.tag)) {
                return group;
            }
        }
        // a named dish counts as the group its own first buff stands for
        Settings.FoodNumbers numbers = kitchenFood(item) == null ? null : Settings.FOODS.get(BuiltInRegistries.ITEM.getKey(item).getPath());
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

    /** What one of an item fills: hunger and saturation, from our config or its food component. */
    public static float[] values(Item item) {
        if (kitchenFood(item) != null) {
            Settings.FoodNumbers numbers = Settings.FOODS.get(BuiltInRegistries.ITEM.getKey(item).getPath());
            if (numbers != null) {
                return new float[] {numbers.hunger().get(), numbers.saturation().get().floatValue()};
            }
        }
        FoodProperties food = new ItemStack(item).get(DataComponents.FOOD);
        return food == null ? new float[2] : new float[] {food.nutrition(), food.saturation()};
    }

    public int hunger() {
        float sum = 0;
        for (Identifier part : parts) {
            sum += values(item(part))[0];
        }
        return Math.min(Settings.mealHungerCap.get(), Math.round(sum * Settings.mealHunger.get().floatValue()));
    }

    public float saturation() {
        float sum = 0;
        for (Identifier part : parts) {
            sum += values(item(part))[1];
        }
        return Math.min(Settings.mealHungerCap.get(), sum * Settings.mealSaturation.get().floatValue());
    }

    /** The group that decides the buff: the main ingredient's, or the next one's that has a group. */
    public Group buffGroup() {
        for (Identifier part : parts) {
            Group group = group(item(part));
            if (group != null) {
                return group;
            }
        }
        return null;
    }

    public long groups() {
        Set<Group> groups = parts.stream().map(part -> group(item(part))).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        return groups.size();
    }

    private static int spoilOf(ItemStack stack) {
        Meal made = stack.get(KitchenContent.MEAL.get());
        if (made != null) {
            return made.spoil;
        }
        return stack.is(Spoilage.FRESH) ? FRESH : stack.is(Spoilage.PRODUCE) ? PRODUCE : stack.is(Spoilage.COOKED) ? COOKED : KEEPS;
    }

    private static double staleDays(int spoil) {
        return switch (spoil) {
            case FRESH -> Settings.freshStaleDays.get();
            case PRODUCE -> Settings.produceStaleDays.get();
            case COOKED -> Settings.cookedStaleDays.get();
            default -> Double.MAX_VALUE;
        };
    }

    /**
     * The composed item for a vessel and what goes in it, main first. {@code foods} are one of each, in grid order; for a cup
     * the drink comes first.
     */
    public static ItemStack compose(ItemStack vessel, List<ItemStack> foods, boolean seasoned) {
        Vessel kind = vessel(vessel);
        List<ItemStack> ordered = new ArrayList<>(foods);
        // the most filling is the main one; a cup is named for its drink
        Comparator<ItemStack> filling = Comparator.<ItemStack>comparingDouble(stack -> -values(stack.getItem())[0])
                .thenComparingInt(stack -> {
                    Group group = group(stack.getItem());
                    return group == null ? Group.values().length : group.ordinal();
                });
        ordered.subList(kind == Vessel.CUP ? 1 : 0, ordered.size()).sort(filling);
        int spoil = KEEPS;
        Long made = null;
        boolean alcohol = false;
        int stars = 0;
        for (ItemStack stack : ordered) {
            int own = spoilOf(stack);
            if (own != KEEPS && staleDays(own) < staleDays(spoil)) {
                spoil = own;
            }
            Long age = stack.get(KitchenContent.MADE.get());
            if (age != null && (made == null || age < made)) {
                made = age;
            }
            Foods.Food food = kitchenFood(stack.getItem());
            alcohol |= food != null && food.alcohol();
            stars += Grade.of(stack);
        }
        stars = Math.round((float) stars / ordered.size());
        ItemStack result = new ItemStack(Content.item(kind.item));
        Meal meal = new Meal(BuiltInRegistries.ITEM.getKey(vessel.getItem()),
                ordered.stream().map(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())).toList(), spoil, alcohol);
        result.set(KitchenContent.MEAL.get(), meal);
        result.set(DataComponents.USE_REMAINDER, new UseRemainder(new ItemStackTemplate(vessel.getItem())));
        if (made != null) {
            result.set(KitchenContent.MADE.get(), made);
        }
        List<Component> lines = new ArrayList<>();
        for (ItemStack stack : ordered) {
            lines.add(gray(partName(BuiltInRegistries.ITEM.getKey(stack.getItem())).copy()));
        }
        if (stars > 1) {
            result.set(KitchenContent.GRADE.get(), stars);
            lines.add(gray(Component.literal("\u2605".repeat(stars) + "\u2606".repeat(5 - stars))));
        }
        if (seasoned) {
            result.set(KitchenContent.SEASONED.get(), true);
            lines.add(gray(Component.translatable("food.heirloomkitchen.seasoned")));
        }
        result.set(DataComponents.LORE, new ItemLore(lines));
        return result;
    }

    private static Component gray(net.minecraft.network.chat.MutableComponent text) {
        return text.withStyle(style -> style.withItalic(false).withColor(net.minecraft.ChatFormatting.GRAY));
    }

    private static final Set<String> PLAIN = Set.of("milk_bucket", "water_bucket", "potion", "honey_bottle", "cow_milk_bottle",
            "goat_milk_bottle", "sheep_milk_bottle", "buffalo_milk_bottle", "apple_juice_glass", "grape_juice_glass",
            "orange_juice_glass");

    /** An ingredient as a dish names it: the milk, not the bucket it came in. */
    private static Component partName(Identifier part) {
        return PLAIN.contains(part.getPath()) ? Component.translatable("meal.heirloomkitchen.part." + part.getPath())
                : new ItemStack(item(part)).getHoverName();
    }

    /** "Roast Chicken with Mashed Potatoes and Salad Plate", or a count of the rest when that would run too long. */
    public Component name() {
        List<Component> names = parts.stream().map(Meal::partName).toList();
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
