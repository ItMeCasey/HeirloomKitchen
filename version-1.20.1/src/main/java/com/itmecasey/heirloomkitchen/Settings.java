package com.itmecasey.heirloomkitchen;

import com.itmecasey.barelycore.api.config.BarelyCoreConfigs;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/** Every number in the mod, editable in the config screen. */
public final class Settings {
    /** One dish's numbers; {@code buffs} is a list of {@code effect@level}, comma separated. */
    public record FoodNumbers(Supplier<Integer> hunger, Supplier<Double> saturation, Supplier<Double> minutes, Supplier<String> buffs) {
    }

    /** The buffs whose strength is an effect level. */
    static final List<String> LEVELED = List.of("minecraft:strength", "minecraft:speed", "minecraft:haste", "minecraft:resistance",
            "minecraft:jump_boost", "minecraft:luck", "minecraft:absorption");

    public static final Map<String, FoodNumbers> FOODS = new HashMap<>();
    private static final Map<String, Supplier<Double>> SECONDS = new LinkedHashMap<>();
    private static final Map<String, Supplier<Integer>> STROKES = new LinkedHashMap<>();
    private static final Map<String, Supplier<Integer>> AMPLIFIERS = new HashMap<>();
    private static final Map<String, Supplier<Integer>> PRICES = new HashMap<>();

    public static Supplier<Boolean> easyRecipes;
    public static Supplier<Boolean> eatWhenFull;
    public static Supplier<Boolean> buffTooltips;
    public static Supplier<Integer> fuelPerBatch;
    public static Supplier<Double> iceDays;
    public static Supplier<Integer> feastServings;
    public static Supplier<Double> seasonedBonus;
    public static Supplier<Integer> sliceChops;
    private static final Supplier<Double>[] STARS = newStars();
    public static Supplier<Integer> plateFoods;
    public static Supplier<Integer> bowlFoods;
    public static Supplier<Integer> cupAdditions;
    public static Supplier<Double> mealMinutes;
    public static Supplier<Integer> varietyGroups;
    public static Supplier<Double> varietyBonus;
    public static Supplier<Double> mealHunger;
    public static Supplier<Double> mealSaturation;
    public static Supplier<Integer> mealHungerCap;
    public static Supplier<Double> slowHunger1;
    public static Supplier<Double> slowHunger2;
    public static Supplier<Double> regenSeconds1;
    public static Supplier<Double> regenSeconds2;
    public static Supplier<Boolean> tipsiness;
    public static Supplier<Integer> tipsyDrinks;
    public static Supplier<Double> tipsyWindowSeconds;
    public static Supplier<Double> tipsyWobbleSeconds;
    public static Supplier<Boolean> spoilage;
    public static Supplier<Double> spoilStepDays;
    public static Supplier<Double> freshStaleDays;
    public static Supplier<Double> freshCompostDays;
    public static Supplier<Double> cookedStaleDays;
    public static Supplier<Double> cookedCompostDays;
    public static Supplier<Double> produceStaleDays;
    public static Supplier<Double> produceCompostDays;
    public static Supplier<Double> larderRate;
    public static Supplier<Double> cellarRate;
    public static Supplier<Double> undergroundRate;
    public static Supplier<Double> iceBoxRate;
    public static Supplier<String> compostItem;

    private Settings() {
    }

    @SuppressWarnings("unchecked")
    private static Supplier<Double>[] newStars() {
        return new Supplier[5];
    }

    static void register() {
        var b = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.SYNCED, ModInfo.ID + "-server.toml");
        // one value for the whole game: it decides which recipes load, which happens before a world's own settings are read
        var game = BarelyCoreConfigs.builder(ModInfo.ID, BarelyCoreConfigs.Side.LOCAL, ModInfo.ID + "-common.toml");
        game.push("cooking");
        easyRecipes = game.comment("Recipes made with a prep tool also craft in a crafting grid, keeping the tool").define("easyRecipes", false);
        game.pop();
        game.register();
        b.push("cooking");
        fuelPerBatch = b.comment("Burn time one batch uses; coal burns 1600, so 200 gives eight batches").define("fuelPerBatch", 200, 1, 100000);
        iceDays = b.comment("Days one block of ice lasts in the ice box").define("iceDays", 1.0, 0.001, 1000.0);
        sliceChops = b.comment("Knife strokes to slice a food on the butcher block").define("sliceChops", 4, 1, 16);
        seasonedBonus = b.comment("Buff length multiplier for a dish with an extra spice").define("seasonedBonus", 1.25, 1.0, 10.0);
        for (int star = 1; star <= 5; star++) {
            double[] defaults = {1.0, 1.1, 1.25, 1.4, 1.5};
            STARS[star - 1] = b.comment("Buff length multiplier at an average ingredient grade of " + star)
                    .define("grade" + star + "Length", defaults[star - 1], 0.1, 10.0);
        }
        b.pop();
        b.push("meals");
        plateFoods = b.comment("Most foods on a plate").define("plateFoods", 3, 1, 8);
        bowlFoods = b.comment("Most foods in a bowl").define("bowlFoods", 4, 1, 8);
        cupAdditions = b.comment("Most additions to a cup's drink").define("cupAdditions", 2, 0, 7);
        mealMinutes = b.comment("Minutes a composed meal's buff lasts").define("buffMinutes", 5.0, 0.0, 1000.0);
        varietyGroups = b.comment("Different food groups that lengthen the buff").define("varietyGroups", 3, 1, 6);
        varietyBonus = b.comment("Buff length multiplier for that variety").define("varietyBonus", 1.5, 1.0, 10.0);
        mealHunger = b.comment("Multiplier on the hunger the ingredients add up to").define("hungerMultiplier", 1.0, 0.0, 10.0);
        mealSaturation = b.comment("Multiplier on the saturation the ingredients add up to").define("saturationMultiplier", 1.0, 0.0, 10.0);
        mealHungerCap = b.comment("Most hunger and saturation one composed meal gives").define("cap", 20, 1, 20);
        b.pop();
        b.push("times");
        String[][] times = {{"counter", "10"}, {"stove", "10"}, {"grill", "10"}, {"oven", "20"}, {"smoker", "60"}, {"still", "180"},
                {"drying", "300"}, {"pickles", "1200"}, {"beer", "2400"}, {"wine", "4800"}, {"cheese_fresh", "1200"},
                {"cheese_hard", "3600"}, {"ice_box", "10"}, {"feast", "10"}, {"evaporate", "60"}};
        for (String[] time : times) {
            SECONDS.put(time[0], b.comment("Seconds for one " + time[0] + " batch").define(time[0] + "Seconds", Double.parseDouble(time[1]), 0.05, 1000000.0));
        }
        String[][] strokes = {{"whisk", "6"}, {"mortar", "4"}, {"churn", "8"}, {"press", "5"}};
        for (String[] stroke : strokes) {
            STROKES.put(stroke[0], b.comment("Strokes for one " + stroke[0] + " batch").define(stroke[0] + "Strokes", Integer.parseInt(stroke[1]), 1, 100));
        }
        b.pop();
        b.push("eating");
        eatWhenFull = b.comment("Food can be eaten when the hunger bar is full").define("eatWhenFull", false);
        buffTooltips = b.comment("Show a dish's buffs on the item").define("buffTooltips", true);
        feastServings = b.comment("Servings in one harvest feast set on the feast table").define("feastServings", 8, 1, 64);
        slowHunger1 = b.comment("Share of hunger drain slower hunger I removes").define("slowHunger1", 0.25, 0.0, 1.0);
        slowHunger2 = b.comment("Share of hunger drain slower hunger II removes").define("slowHunger2", 0.5, 0.0, 1.0);
        regenSeconds1 = b.comment("Seconds of regeneration from a level I dish").define("regenerationSeconds1", 20.0, 0.0, 3600.0);
        regenSeconds2 = b.comment("Seconds of regeneration from a level II dish").define("regenerationSeconds2", 40.0, 0.0, 3600.0);
        for (String effect : LEVELED) {
            String name = effect.substring(effect.indexOf(':') + 1);
            for (int level = 1; level <= 2; level++) {
                AMPLIFIERS.put(effect + level, b.comment("Effect amplifier of " + name + " level " + level)
                        .define(name + level + "Amplifier", level - 1, 0, 20));
            }
        }
        b.pop();
        b.push("tipsy");
        tipsiness = b.comment("Several drinks in a short time wobble the screen").define("enabled", true);
        tipsyDrinks = b.comment("Alcoholic drinks that bring on the wobble").define("drinks", 3, 1, 100);
        tipsyWindowSeconds = b.comment("Seconds those drinks must fall within").define("windowSeconds", 120.0, 1.0, 100000.0);
        tipsyWobbleSeconds = b.comment("Seconds the wobble lasts").define("wobbleSeconds", 10.0, 1.0, 3600.0);
        b.pop();
        b.push("spoilage");
        spoilage = b.comment("Whether food spoils").define("enabled", true);
        spoilStepDays = b.comment("Food's age is counted in steps this long, so that food stacks").define("stepDays", 1.0, 0.01, 100.0);
        freshStaleDays = b.comment("Days until raw meat, fish and milk lose their buff").define("freshStaleDays", 6.0, 0.01, 10000.0);
        freshCompostDays = b.comment("Days until raw meat, fish and milk turn to compost").define("freshCompostDays", 12.0, 0.01, 10000.0);
        cookedStaleDays = b.comment("Days until cooked dishes lose their buff").define("cookedStaleDays", 9.0, 0.01, 10000.0);
        cookedCompostDays = b.comment("Days until cooked dishes turn to compost").define("cookedCompostDays", 18.0, 0.01, 10000.0);
        produceStaleDays = b.comment("Days until fruit and vegetables lose their buff").define("produceStaleDays", 15.0, 0.01, 10000.0);
        produceCompostDays = b.comment("Days until fruit and vegetables turn to compost").define("produceCompostDays", 30.0, 0.01, 10000.0);
        larderRate = b.comment("How fast time passes for food in a larder").define("larderRate", 0.5, 0.0, 1.0);
        cellarRate = b.comment("How fast time passes for food in a cellar barrel").define("cellarBarrelRate", 0.5, 0.0, 1.0);
        undergroundRate = b.comment("How fast time passes for carried or larder food underground").define("undergroundRate", 0.5, 0.0, 1.0);
        iceBoxRate = b.comment("How fast time passes for food in an ice box with ice").define("iceBoxRate", 0.25, 0.0, 1.0);
        compostItem = b.comment("What spoiled food turns into; bone meal if this item does not exist").define("compostItem", "heirloomfields:compost");
        b.pop();
        b.push("trades");
        String[][] prices = {{"salt_butcher", "1", "4 salt from a butcher"}, {"spice_butcher", "1", "2 spices from a butcher"},
                {"salt_trader", "2", "4 salt from a wandering trader"}, {"spice_trader", "3", "2 spices from a wandering trader"}};
        for (String[] price : prices) {
            PRICES.put(price[0], b.comment("Emeralds for " + price[2]).define(price[0], Integer.parseInt(price[1]), 1, 64));
        }
        b.pop();
        b.push("food");
        for (var entry : Foods.all().entrySet()) {
            Foods.Food food = entry.getValue();
            b.push(entry.getKey());
            FOODS.put(entry.getKey(), new FoodNumbers(
                    b.comment("Hunger, in half drumsticks").define("hunger", food.hunger(), 0, 20),
                    b.comment("Saturation").define("saturation", (double) food.saturation(), 0.0, 20.0),
                    b.comment("Minutes the buffs last").define("buffMinutes", (double) food.minutes(), 0.0, 1000.0),
                    b.comment("Buffs as effect@level, comma separated").define("buffs", food.buffs())));
            b.pop();
        }
        b.pop();
        b.register();
    }

    public static int ticks(String time) {
        Supplier<Double> seconds = SECONDS.get(time);
        return (int) Math.max(1, Math.round((seconds == null ? 10.0 : seconds.get()) * 20));
    }

    public static boolean handsOn(String time) {
        return STROKES.containsKey(time);
    }

    public static int strokes(String time) {
        Supplier<Integer> strokes = STROKES.get(time);
        return strokes == null ? 1 : strokes.get();
    }

    public static int amplifier(String effect, int level) {
        Supplier<Integer> amplifier = AMPLIFIERS.get(effect + com.itmecasey.heirloomkitchen.Clamp.of(level, 1, 2));
        return amplifier == null ? level - 1 : amplifier.get();
    }

    public static double gradeLength(int stars) {
        return STARS[com.itmecasey.heirloomkitchen.Clamp.of(stars, 1, 5) - 1].get();
    }

    public static int price(String name) {
        Supplier<Integer> price = PRICES.get(name);
        return price == null ? 1 : price.get();
    }

    public static long days(double days) {
        return Math.max(1L, Math.round(days * 24000));
    }
}
