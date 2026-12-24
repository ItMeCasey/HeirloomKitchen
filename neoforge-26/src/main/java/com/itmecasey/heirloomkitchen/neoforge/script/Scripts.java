package com.itmecasey.heirloomkitchen.neoforge.script;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.Buffs;
import com.itmecasey.heirloomkitchen.neoforge.Grade;
import com.itmecasey.heirloomkitchen.neoforge.KitchenBlockEntity;
import com.itmecasey.heirloomkitchen.neoforge.KitchenContent;
import com.itmecasey.heirloomkitchen.neoforge.Meal;
import com.itmecasey.heirloomkitchen.neoforge.Settings;
import com.itmecasey.heirloomkitchen.neoforge.Spoilage;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** What scripts can see and do, and the events they can listen to. No scripting mod's classes are used here. */
public final class Scripts {
    private static final Logger LOG = LoggerFactory.getLogger("Heirloom Kitchen");
    /** Listeners per script type, so that a server reload leaves startup listeners alone. */
    private static final Map<String, Map<String, List<Consumer<Object>>>> LISTENERS = new ConcurrentHashMap<>();
    static final List<String> EVENTS = List.of("dishEaten", "dishCooked");

    // Everything handed to scripts has public fields, which a script reads as event.item or meal.foods; a record's
    // accessors or a map's entries would not read that way.

    /** A dish eaten or drunk. */
    public static final class Eaten {
        public final ServerPlayer player;
        public final String item;
        public final ItemStack stack;

        Eaten(ServerPlayer player, ItemStack stack) {
            this.player = player;
            this.item = id(stack);
            this.stack = stack.copy();
        }
    }

    /** A batch a station finished. */
    public static final class Cooked {
        public final ServerLevel level;
        public final BlockPos pos;
        public final String item;
        public final ItemStack stack;

        Cooked(ServerLevel level, BlockPos pos, ItemStack stack) {
            this.level = level;
            this.pos = pos;
            this.item = id(stack);
            this.stack = stack.copy();
        }
    }

    /** A dish's current numbers. */
    public static final class Food {
        public final int hunger;
        public final double saturation;
        public final double buffMinutes;
        public final String buffs;

        Food(Settings.FoodNumbers numbers) {
            this.hunger = numbers.hunger().get();
            this.saturation = numbers.saturation().get();
            this.buffMinutes = numbers.minutes().get();
            this.buffs = numbers.buffs().get();
        }
    }

    /** What a composed meal holds; {@code drink} is empty for a plate or bowl. */
    public static final class MealView {
        public final String vessel;
        public final String drink;
        public final List<String> foods;
        public final List<String> parts;
        public final String name;
        public final int stars;
        public final boolean seasoned;

        MealView(Meal meal, ItemStack stack) {
            this.vessel = meal.vessel().toString();
            this.drink = meal.drink().map(Identifier::toString).orElse("");
            this.foods = meal.foods().stream().map(Identifier::toString).toList();
            this.parts = meal.parts().stream().map(Identifier::toString).toList();
            this.name = meal.name().getString();
            this.stars = Grade.of(stack);
            this.seasoned = stack.has(KitchenContent.SEASONED.get());
        }
    }

    /** A station's contents, as copies. */
    public static final class StationView {
        public final String station;
        public final String recipe;
        public final int servings;
        public final List<ItemStack> items;
        public final List<ItemStack> queue;

        StationView(KitchenBlockEntity block) {
            this.station = block.station().id();
            this.recipe = block.recipeId();
            this.servings = block.servings();
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < block.getContainerSize(); i++) {
                items.add(block.getItem(i).copy());
            }
            this.items = items;
            this.queue = block.queued();
        }
    }

    private Scripts() {
    }

    public static void eaten(ServerPlayer player, ItemStack stack) {
        fire("dishEaten", new Eaten(player, stack));
    }

    public static void cooked(ServerLevel level, BlockPos pos, ItemStack stack) {
        fire("dishCooked", new Cooked(level, pos, stack));
    }

    private static String id(ItemStack stack) {
        return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
    }

    private static void fire(String name, Object event) {
        for (Consumer<Object> listener : LISTENERS.values().stream()
                .flatMap(type -> type.getOrDefault(name, List.of()).stream()).toList()) {
            try {
                listener.accept(event);
            } catch (RuntimeException | LinkageError e) {
                LOG.error("A script's {} listener failed: {}", name, e.toString());
            }
        }
    }

    static void clear(String type) {
        LISTENERS.remove(type);
    }

    /** The {@code HeirloomKitchen} global. */
    public static final class Api {
        private final String type;

        public Api(String type) {
            this.type = type;
        }

        public boolean on(String name, Consumer<Object> listener) {
            if (!EVENTS.contains(name)) {
                LOG.warn("HeirloomKitchen has no event {}", name);
                return false;
            }
            LISTENERS.computeIfAbsent(type, key -> new ConcurrentHashMap<>())
                    .computeIfAbsent(name, key -> new CopyOnWriteArrayList<>()).add(listener);
            return true;
        }

        /** The full ids of every food and drink, such as {@code heirloomkitchen:beef_stew}, sorted. */
        public List<String> foods() {
            return Settings.FOODS.keySet().stream().sorted().map(path -> ModInfo.ID + ":" + path).toList();
        }

        /** A dish's current numbers, or null. */
        public Food food(String id) {
            Identifier name = Identifier.tryParse(id.contains(":") ? id : ModInfo.ID + ":" + id);
            Settings.FoodNumbers numbers = name != null && name.getNamespace().equals(ModInfo.ID) ? Settings.FOODS.get(name.getPath()) : null;
            return numbers == null ? null : new Food(numbers);
        }

        // a stack here is the game's own, as events give it, or an id or Item.of(...)
        public int grade(Object stack) {
            return Grade.of(stackOf(stack));
        }

        public boolean isStale(Level level, Object stack) {
            return Spoilage.stale(stackOf(stack), level.getGameTime());
        }

        public List<String> buffs(Level level, Object stack) {
            return Buffs.of(stackOf(stack), level.getGameTime()).stream().map(buff -> buff.effect().toString()).toList();
        }

        /**
         * A composed plate, bowl or cup: {@code vessel} is plate, empty_stew_bowl, empty_mug or empty_glass, and the list is
         * one id for each food; a cup's drink is picked out of them. Null when the vessel or a food is not one, or a cup has
         * no drink or two.
         */
        public ItemStack buildMeal(String vessel, List<?> foods) {
            ItemStack empty = stack(vessel.contains(":") ? vessel : "heirloomkitchen:" + vessel);
            List<ItemStack> parts = foods.stream().map(Api::stackOf).toList();
            boolean cup = Meal.vessel(empty) == Meal.Vessel.CUP;
            if (Meal.vessel(empty) == null || parts.isEmpty()
                    || !parts.stream().allMatch(part -> Meal.isPlateable(part) || cup && Meal.isDrink(part))
                    || cup && parts.stream().filter(Meal::isDrink).count() != 1) {
                return null;
            }
            return Meal.compose(empty, parts, false);
        }

        private static ItemStack stackOf(Object value) {
            if (value instanceof ItemStack stack) {
                return stack;
            }
            if (value == null) {
                return ItemStack.EMPTY;
            }
            if (!(value instanceof CharSequence)) {
                try {
                    // ModJS's Item.of(...) names an item and a count
                    return stack(String.valueOf(value.getClass().getMethod("id").invoke(value)));
                } catch (ReflectiveOperationException e) {
                    return ItemStack.EMPTY;
                }
            }
            // text joined in a script is not a String
            return stack(value.toString());
        }

        private static ItemStack stack(String id) {
            Identifier name = Identifier.tryParse(id);
            return name == null ? ItemStack.EMPTY : Meal.stack(name);
        }

        /** What a composed meal holds, or null. */
        public MealView readMeal(Object value) {
            ItemStack stack = stackOf(value);
            Meal meal = stack.get(KitchenContent.MEAL.get());
            return meal == null ? null : new MealView(meal, stack);
        }

        /** The station there, or null. */
        public StationView stationAt(Level level, int x, int y, int z) {
            return level.getBlockEntity(new BlockPos(x, y, z)) instanceof KitchenBlockEntity block ? new StationView(block) : null;
        }
    }
}
