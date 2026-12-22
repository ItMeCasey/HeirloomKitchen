package com.itmecasey.heirloomkitchen.neoforge.script;

import com.itmecasey.heirloomkitchen.neoforge.Buffs;
import com.itmecasey.heirloomkitchen.neoforge.Grade;
import com.itmecasey.heirloomkitchen.neoforge.KitchenBlockEntity;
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

        /** The ids of every food and drink. */
        public List<String> foods() {
            return new ArrayList<>(Settings.FOODS.keySet());
        }

        /** A dish's current numbers, or null: hunger, saturation, buffMinutes, buffs. */
        public Map<String, Object> food(String id) {
            Settings.FoodNumbers numbers = Settings.FOODS.get(id.substring(id.indexOf(':') + 1));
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

        /** A station's contents, or null: station, recipe, servings, items. */
        public Map<String, Object> stationAt(Level level, int x, int y, int z) {
            if (!(level.getBlockEntity(new BlockPos(x, y, z)) instanceof KitchenBlockEntity block)) {
                return null;
            }
            List<ItemStack> items = new ArrayList<>();
            for (int i = 0; i < block.getContainerSize(); i++) {
                items.add(block.getItem(i).copy());
            }
            return Map.of("station", block.station().id(), "recipe", block.recipeId(), "servings", block.servings(), "items", items);
        }
    }
}
