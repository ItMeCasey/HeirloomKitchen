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

    /** A dish eaten or drunk. */
    public record Eaten(ServerPlayer player, String item, ItemStack stack) {
    }

    /** A batch a station finished. */
    public record Cooked(ServerLevel level, BlockPos pos, String item, ItemStack stack) {
    }

    private Scripts() {
    }

    public static void eaten(ServerPlayer player, ItemStack stack) {
        fire("dishEaten", new Eaten(player, id(stack), stack));
    }

    public static void cooked(ServerLevel level, BlockPos pos, ItemStack stack) {
        fire("dishCooked", new Cooked(level, pos, id(stack), stack));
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

        /** A dish's current numbers, or null: hunger, saturation, buffMinutes, buffs. */
        public Map<String, Object> food(String id) {
            Identifier name = Identifier.tryParse(id.contains(":") ? id : ModInfo.ID + ":" + id);
            Settings.FoodNumbers numbers = name != null && name.getNamespace().equals(ModInfo.ID) ? Settings.FOODS.get(name.getPath()) : null;
            return numbers == null ? null : Map.of("hunger", numbers.hunger().get(), "saturation", numbers.saturation().get(),
                    "buffMinutes", numbers.minutes().get(), "buffs", numbers.buffs().get());
        }

        public int grade(ItemStack stack) {
            return Grade.of(stack);
        }

        public boolean isStale(Level level, ItemStack stack) {
            return Spoilage.stale(stack, level.getGameTime());
        }

        public List<String> buffs(Level level, ItemStack stack) {
            return Buffs.of(stack, level.getGameTime()).stream().map(buff -> buff.effect().toString()).toList();
        }

        /**
         * A composed plate, bowl or cup: {@code vessel} is plate, empty_stew_bowl, empty_mug or empty_glass, and the list is
         * one id for each food; a cup's drink is picked out of them. Null when the vessel or a food is not one.
         */
        public ItemStack buildMeal(String vessel, List<String> foods) {
            ItemStack empty = stack(vessel.contains(":") ? vessel : "heirloomkitchen:" + vessel);
            List<ItemStack> parts = foods.stream().map(Api::stack).toList();
            if (Meal.vessel(empty) == null || parts.isEmpty()
                    || !parts.stream().allMatch(part -> Meal.isPlateable(part)
                            || Meal.vessel(empty) == Meal.Vessel.CUP && Meal.isDrink(part))) {
                return null;
            }
            return Meal.compose(empty, parts, false);
        }

        private static ItemStack stack(String id) {
            Identifier name = Identifier.tryParse(id);
            return name == null ? ItemStack.EMPTY : Meal.stack(name);
        }

        /** What a composed meal holds, or null: vessel, drink, foods, parts (main first), name, stars, seasoned. */
        public Map<String, Object> readMeal(ItemStack stack) {
            Meal meal = stack.get(KitchenContent.MEAL.get());
            if (meal == null) {
                return null;
            }
            return Map.of("vessel", meal.vessel().toString(), "drink", meal.drink().map(Identifier::toString).orElse(""),
                    "foods", meal.foods().stream().map(Identifier::toString).toList(),
                    "parts", meal.parts().stream().map(Identifier::toString).toList(), "name", meal.name().getString(),
                    "stars", Grade.of(stack), "seasoned", stack.has(KitchenContent.SEASONED.get()));
        }

        /** A station's contents, or null: station, recipe, servings, items, queue (lots behind the result, next first). */
        public Map<String, Object> stationAt(Level level, int x, int y, int z) {
            if (!(level.getBlockEntity(new BlockPos(x, y, z)) instanceof KitchenBlockEntity block)) {
                return null;
            }
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < block.getContainerSize(); i++) {
                items.add(block.getItem(i).copy());
            }
            return Map.of("station", block.station().id(), "recipe", block.recipeId(), "servings", block.servings(), "items", items,
                    "queue", block.queued());
        }
    }
}
