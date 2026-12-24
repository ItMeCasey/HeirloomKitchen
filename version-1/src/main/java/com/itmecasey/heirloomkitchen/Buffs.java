package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.loader.Loader;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.script.Scripts;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/** One meal buff and one drink buff at a time, tipsiness, and the two effects vanilla does not have. */
public final class Buffs {
    /** One effect a dish gives, with its effect amplifier and length in ticks. */
    public record Buff(ResourceLocation effect, int amplifier, int ticks) {
    }

    private Buffs() {
    }

    /** The effects a stack gives now: config numbers, stretched by its grade and seasoning; none when stale. */
    public static List<Buff> of(ItemStack stack, long gameTime) {
        Meal meal = stack.get(KitchenContent.MEAL.get());
        if (meal != null) {
            return ofMeal(stack, meal, gameTime);
        }
        // sliced food gives what the whole one gives, with its own grade, seasoning and age
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(Sliced.whole(stack).getItem());
        Settings.FoodNumbers numbers = id.getNamespace().equals(ModInfo.ID) ? Settings.FOODS.get(id.getPath()) : null;
        List<Buff> buffs = new ArrayList<>();
        if (numbers == null || Spoilage.stale(stack, gameTime)) {
            return buffs;
        }
        double length = Settings.gradeLength(Grade.of(stack))
                * (stack.has(KitchenContent.SEASONED.get()) ? Settings.seasonedBonus.get() : 1.0);
        for (String word : numbers.buffs().get().split(",")) {
            String[] parts = word.trim().split("@");
            if (parts[0].isEmpty()) {
                continue;
            }
            ResourceLocation effect = ResourceLocation.tryParse(parts[0]);
            if (effect == null || !BuiltInRegistries.MOB_EFFECT.containsKey(effect)) {
                continue;
            }
            int level = parts.length > 1 && parts[1].equals("2") ? 2 : 1;
            double ticks = numbers.minutes().get() * 1200;
            int amplifier;
            if (parts[0].equals("minecraft:regeneration")) {
                ticks = (level == 2 ? Settings.regenSeconds2.get() : Settings.regenSeconds1.get()) * 20;
                amplifier = 0;
            } else {
                amplifier = Settings.amplifier(parts[0], level);
            }
            int rounded = (int) Math.round(ticks * length);
            if (rounded > 0) {
                buffs.add(new Buff(effect, amplifier, rounded));
            }
        }
        return buffs;
    }

    /** A composed meal's one buff: its main ingredient's group, longer for variety, stars and a spice. */
    private static List<Buff> ofMeal(ItemStack stack, Meal meal, long gameTime) {
        Meal.Group group = meal.buffGroup();
        if (group == null || Spoilage.stale(stack, gameTime)) {
            return List.of();
        }
        double length = Settings.gradeLength(Grade.of(stack))
                * (stack.has(KitchenContent.SEASONED.get()) ? Settings.seasonedBonus.get() : 1.0)
                * (meal.groups() >= Settings.varietyGroups.get() ? Settings.varietyBonus.get() : 1.0);
        int ticks = (int) Math.round(Settings.mealMinutes.get() * 1200 * length);
        return ticks <= 0 ? List.of() : List.of(new Buff(group.effect, Settings.amplifier(group.effect.toString(), 1), ticks));
    }

    /** Eating or drinking a composed meal: its parts' food added up, its buff in the meal or drink place. */
    static void eatMeal(ServerPlayer player, ItemStack stack) {
        Meal meal = stack.get(KitchenContent.MEAL.get());
        if (meal == null) {
            return;
        }
        player.getFoodData().eat(com.itmecasey.heirloomkitchen.version.Mc.food(meal.hunger(), meal.saturation()));
        long now = player.level().getGameTime();
        List<Buff> buffs = of(stack, now);
        if (!buffs.isEmpty()) {
            give(player, meal.kind() == Meal.Vessel.CUP ? "drink" : "meal", buffs, now);
        }
        if (meal.alcohol()) {
            drank(player, now);
        }
        Scripts.eaten(player, stack);
    }

    /** Eating a slice gives the whole dish's buffs, in the meal place; only food is ever sliced. */
    static void eatSliced(ServerPlayer player, ItemStack stack) {
        long now = player.level().getGameTime();
        List<Buff> buffs = of(stack, now);
        if (!buffs.isEmpty()) {
            give(player, "meal", buffs, now);
        }
    }

    /** What eating or drinking one of a dish does: hunger, buffs and, for alcohol, the count toward a wobble. */
    public static void eat(ServerPlayer player, ItemStack stack) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        Foods.Food food = Foods.all().get(id);
        Settings.FoodNumbers numbers = Settings.FOODS.get(id);
        if (food == null || numbers == null) {
            return;
        }
        player.getFoodData().eat(com.itmecasey.heirloomkitchen.version.Mc.food(numbers.hunger().get(), numbers.saturation().get().floatValue()));
        long now = player.level().getGameTime();
        List<Buff> buffs = of(stack, now);
        if (!buffs.isEmpty()) {
            give(player, food.drink() ? "drink" : "meal", buffs, now);
        }
        if (food.alcohol()) {
            drank(player, now);
        }
        Scripts.eaten(player, stack);
    }

    private static CompoundTag data(Player player) {
        CompoundTag all = Loader.savedData(player);
        CompoundTag mine = all.getCompound(ModInfo.ID);
        all.put(ModInfo.ID, mine);
        return mine;
    }

    private static Holder<MobEffect> holder(ResourceLocation id) {
        return BuiltInRegistries.MOB_EFFECT.getHolder(id).orElseThrow();
    }

    /** Puts a new set of buffs in a slot, ending the ones the slot gave before and keeping the other slot's. */
    private static void give(ServerPlayer player, String slot, List<Buff> buffs, long now) {
        CompoundTag data = data(player);
        String other = slot.equals("meal") ? "drink" : "meal";
        List<Buff> kept = read(data.getString(other), now);
        for (Buff old : read(data.getString(slot), now)) {
            MobEffectInstance active = player.getEffect(holder(old.effect()));
            // only take back what a dish gave, not a stronger potion or beacon
            if (active != null && active.getAmplifier() <= old.amplifier() && active.getDuration() <= old.ticks() + 40) {
                player.removeEffect(holder(old.effect()));
            }
        }
        for (Buff buff : kept) {
            add(player, buff);
        }
        StringBuilder written = new StringBuilder();
        for (Buff buff : buffs) {
            add(player, buff);
            written.append(buff.effect()).append(' ').append(buff.amplifier()).append(' ').append(now + buff.ticks()).append(';');
        }
        data.putString(slot, written.toString());
    }

    private static void add(ServerPlayer player, Buff buff) {
        player.addEffect(new MobEffectInstance(holder(buff.effect()), buff.ticks(), buff.amplifier()));
    }

    /** A slot's buffs that have not run out, with the ticks each has left. */
    private static List<Buff> read(String written, long now) {
        List<Buff> buffs = new ArrayList<>();
        for (String entry : written.split(";")) {
            String[] parts = entry.split(" ");
            if (parts.length == 3) {
                long left = Long.parseLong(parts[2]) - now;
                if (left > 0) {
                    buffs.add(new Buff(ResourceLocation.parse(parts[0]), Integer.parseInt(parts[1]), (int) left));
                }
            }
        }
        return buffs;
    }

    private static void drank(ServerPlayer player, long now) {
        CompoundTag data = data(player);
        long window = Math.round(Settings.tipsyWindowSeconds.get() * 20);
        StringBuilder times = new StringBuilder();
        int count = 1;
        for (String time : data.getString("drinks").split(";")) {
            if (!time.isEmpty() && now - Long.parseLong(time) <= window) {
                times.append(time).append(';');
                count++;
            }
        }
        data.putString("drinks", times.append(now).append(';').toString());
        if (Settings.tipsiness.get() && count >= Settings.tipsyDrinks.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.CONFUSION, (int) Math.round(Settings.tipsyWobbleSeconds.get() * 20), 0, false, false, true));
        }
    }

    /** Slower hunger: takes back a share of the exhaustion gathered since the last tick. */
    static final class SlowHunger extends MobEffect {
        private final Map<UUID, Float> last = new HashMap<>();

        SlowHunger() {
            super(MobEffectCategory.BENEFICIAL, 0xC98F4A);
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            if (entity instanceof Player player) {
                float now = player.getFoodData().getExhaustionLevel();
                Float before = last.get(player.getUUID());
                if (before != null && now > before) {
                    float share = (float) (double) (amplifier > 0 ? Settings.slowHunger2.get() : Settings.slowHunger1.get());
                    float back = (now - before) * share;
                    now -= back;
                    player.getFoodData().addExhaustion(-back);
                }
                last.put(player.getUUID(), now);
            }
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int remaining, int amplifier) {
            return true;
        }
    }

    /** No freezing: powder snow and cold never build up. */
    static final class Warmth extends MobEffect {
        Warmth() {
            super(MobEffectCategory.BENEFICIAL, 0xE0663A);
        }

        @Override
        public boolean applyEffectTick(LivingEntity entity, int amplifier) {
            entity.setTicksFrozen(0);
            return true;
        }

        @Override
        public boolean shouldApplyEffectTickThisTick(int remaining, int amplifier) {
            return true;
        }
    }
}
