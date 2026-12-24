package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.dev.DevPlayers;
import com.itmecasey.heirloomkitchen.version.Mc;
import net.minecraft.tags.TagKey;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomkitchen.compat.Pages;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.trading.VillagerTrade;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.phys.AABB;

/** Dev only, in the block's package: drives every station and rule on a real server. */
public final class KitchenSelfTest {
    private static ServerLevel level;
    private static BiConsumer<String, Boolean> check;
    private static int site;

    private KitchenSelfTest() {
    }

    public static void run(ServerLevel at, BiConsumer<String, Boolean> report) {
        level = at;
        check = report;
        site = 0;
        recipesLoad();
        timedStations();
        handWork();
        butcherMix();
        cheese();
        dishesAndBuffs();
        grades();
        mixedBatches();
        spoiling();
        storage();
        feast();
        craftingAndEasy();
        lootAndTrades();
        viewers();
        SlicedSelfTest.run(level, check);
        AutomationSelfTest.run(level, check);
    }

    private static ItemStack stack(String id, int count) {
        Identifier name = id.contains(":") ? Identifier.parse(id) : Identifier.fromNamespaceAndPath("heirloomkitchen", id);
        if (!BuiltInRegistries.ITEM.containsKey(name)) {
            throw new IllegalStateException("no item " + name);
        }
        return new ItemStack(BuiltInRegistries.ITEM.getValue(name), count);
    }

    /** So many slices of a food. */
    static ItemStack cut(String id, int count) {
        ItemStack sliced = Sliced.of(stack(id, 1));
        sliced.setCount(count);
        return sliced;
    }

    /** A fresh station on its own spot, with whatever an earlier run left there cleared away. */
    private static KitchenBlockEntity place(String block) {
        BlockPos pos = new BlockPos(20 + site++ * 3, 220, 0);
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
        Block placed = Content.block(block);
        level.setBlockAndUpdate(pos, placed.defaultBlockState());
        if (placed instanceof TallStationBlock tall) {
            tall.setPlacedBy(level, pos, placed.defaultBlockState(), null, ItemStack.EMPTY);
        }
        return (KitchenBlockEntity) level.getBlockEntity(pos);
    }

    private static void fill(KitchenBlockEntity block, String tool, ItemStack... inputs) {
        if (tool != null) {
            block.setItem(KitchenBlockEntity.TOOL, stack(tool, 1));
        }
        for (int i = 0; i < inputs.length; i++) {
            block.setItem(KitchenBlockEntity.INPUT + i, inputs[i]);
        }
    }

    /** Runs a station for a number of its own ticks. */
    private static void tick(KitchenBlockEntity block, int ticks) {
        for (int i = 0; i < ticks; i++) {
            block.serverTick(level);
        }
    }

    private static ItemStack out(KitchenBlockEntity block) {
        return block.getItem(KitchenBlockEntity.OUTPUT);
    }

    private static boolean is(ItemStack stack, String id) {
        return stack.is(stack(id, 1).getItem());
    }

    private static void recipesLoad() {
        var stream = KitchenSelfTest.class.getResourceAsStream("/assets/heirloomkitchen/recipes.json");
        List<String> wanted = JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonArray()
                .asList().stream().map(element -> element.getAsString()).toList();
        var loaded = level.getServer().getRecipeManager().getRecipes().stream()
                .map(holder -> holder.id().identifier().toString()).collect(Collectors.toSet());
        var missing = wanted.stream().filter(id -> !loaded.contains(id) && !leftOut(json(id))).toList();
        check.accept(wanted.size() + " datapack recipes load or wait for another mod" + (missing.isEmpty() ? "" : ", missing " + missing),
                missing.isEmpty());
        waiting = wanted.stream().filter(id -> !loaded.contains(id)).map(KitchenSelfTest::json).toList();
    }

    /** The shipped recipes whose conditions kept them from loading. */
    static List<JsonObject> waiting = List.of();

    private static JsonObject json(String id) {
        String[] name = id.split(":");
        var stream = KitchenSelfTest.class.getResourceAsStream("/data/" + name[0] + "/recipe/" + name[1] + ".json");
        return JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8)).getAsJsonObject();
    }

    /** Whether one of the tags a recipe's conditions ask for has nothing in it. Each loader writes them its own way. */
    private static boolean leftOut(JsonObject recipe) {
        List<JsonObject> conditions = new java.util.ArrayList<>();
        for (String key : new String[] {"neoforge:conditions", "fabric:load_conditions", "forge:condition"}) {
            var found = recipe.get(key);
            if (found == null) {
                continue;
            }
            if (found.isJsonObject() && found.getAsJsonObject().has("values")) {
                found = found.getAsJsonObject().get("values");
            }
            var each = found.isJsonArray() ? found.getAsJsonArray().asList() : List.of(found);
            each.forEach(one -> conditions.add(one.getAsJsonObject()));
        }
        return !conditions.stream().allMatch(KitchenSelfTest::holds);
    }

    private static boolean holds(JsonObject condition) {
        String type = condition.get(condition.has("type") ? "type" : "condition").getAsString();
        return switch (type.substring(type.indexOf(':') + 1)) {
            case "easy_recipes" -> Settings.easyRecipes.get();
            case "not" -> !holds(condition.getAsJsonObject("value"));
            case "or" -> condition.getAsJsonArray("values").asList().stream().anyMatch(each -> holds(each.getAsJsonObject()));
            case "item_exists" -> BuiltInRegistries.ITEM.containsKey(Identifier.parse(condition.get("item").getAsString()));
            case "tag_empty" -> !filled(condition.get("tag").getAsString());
            case "tags_populated" -> filled(condition.getAsJsonArray("values").get(0).getAsString());
            default -> throw new IllegalStateException("unknown condition " + type);
        };
    }

    private static boolean filled(String tag) {
        return BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(tag))).iterator().hasNext();
    }

    private static void timedStations() {
        KitchenBlockEntity stove = place("stove");
        fill(stove, "cooking_pot", stack("minecraft:carrot", 1), stack("minecraft:potato", 1), stack("minecraft:beef", 1));
        stove.match();
        check.accept("stove finds no stew without onion and bowl", stove.recipe() == null);
        fill(stove, "cooking_pot", cut("minecraft:brown_mushroom", 2), stack("cream_jug", 1), stack("empty_stew_bowl", 1));
        stove.match();
        check.accept("stove finds mushroom soup", stove.recipeId().endsWith("mushroom_soup"));
        tick(stove, 250);
        check.accept("stove waits for fuel", out(stove).isEmpty());
        stove.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 1));
        tick(stove, 199);
        check.accept("soup is not done early", out(stove).isEmpty());
        tick(stove, 5);
        check.accept("soup is done after its 10 seconds", is(out(stove), "mushroom_soup") && stove.getItem(KitchenBlockEntity.INPUT).isEmpty());
        check.accept("the pot stays and coal is good for seven more", is(stove.getItem(KitchenBlockEntity.TOOL), "cooking_pot")
                && stove.data.get(1) == 7);
        tick(stove, 1000);
        check.accept("a finished dish never burns", is(out(stove), "mushroom_soup") && out(stove).getCount() == 1);

        KitchenBlockEntity oven = place("oven");
        fill(oven, null, stack("pie_dough", 1), cut("minecraft:apple", 2), stack("minecraft:sugar", 1), stack("salt", 1));
        oven.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 1));
        tick(oven, 401);
        check.accept("oven bakes apple pie with an extra spice, seasoned", is(out(oven), "apple_pie")
                && out(oven).has(KitchenContent.SEASONED.get()));

        KitchenBlockEntity smoker = place("wood_smoker");
        fill(smoker, null, stack("minecraft:beef", 1), stack("salt", 1));
        smoker.setItem(KitchenBlockEntity.FUEL, stack("minecraft:lava_bucket", 1));
        tick(smoker, 1201);
        check.accept("smoker makes jerky and returns the lava's bucket", is(out(smoker), "beef_jerky")
                && smoker.getItem(KitchenBlockEntity.LEFTOVER).is(Items.BUCKET));

        KitchenBlockEntity barrel = place("cellar_barrel");
        fill(barrel, null, stack("minecraft:honey_bottle", 1), stack("minecraft:honey_bottle", 1), stack("minecraft:water_bucket", 1),
                stack("empty_wine_bottle", 1));
        barrel.match();
        check.accept("barrel takes mead for four days", barrel.recipe() != null && barrel.recipe().duration() == 4 * 24000);

        KitchenBlockEntity still = place("still");
        still.match();
        fill(still, null, stack("minecraft:sugar", 2), stack("minecraft:water_bucket", 1), stack("empty_brandy_bottle", 1));
        still.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 1));
        tick(still, 3601);
        check.accept("still distills young rum", is(out(still), "young_rum"));

        KitchenBlockEntity rack = place("aging_rack");
        fill(rack, null, stack("young_cheddar_wheel", 1));
        rack.match();
        check.accept("rack ages a hard cheese three days", rack.recipe() != null && rack.recipe().duration() == 3 * 24000);
        fill(rack, null, stack("pasta_sheets", 1));
        tick(rack, 6001);
        check.accept("rack dries noodles in five minutes", is(out(rack), "dried_noodles"));

        KitchenBlockEntity box = place("ice_box");
        fill(box, null, stack("minecraft:milk_bucket", 1), stack("minecraft:sugar", 1), stack("minecraft:cocoa_beans", 1));
        tick(box, 250);
        check.accept("ice box needs ice", out(box).isEmpty());
        box.setItem(KitchenBlockEntity.FUEL, stack("minecraft:ice", 1));
        tick(box, 202);
        check.accept("ice box freezes chocolate ice cream", is(out(box), "chocolate_ice_cream")
                && box.getItem(KitchenBlockEntity.LEFTOVER).is(Items.BUCKET));

        KitchenBlockEntity counter = place("kitchen_counter");
        fill(counter, null, stack("cream_jug", 1), stack("rennet", 1));
        tick(counter, 201);
        check.accept("counter makes cream cheese by itself", is(out(counter), "cream_cheese"));
    }

    /** Sets a bowl, churn or press on a counter. */
    private static void stand(KitchenBlockEntity counter, String tool) {
        level.setBlockAndUpdate(counter.getBlockPos().above(), Content.block(tool).defaultBlockState());
    }

    private static void handWork() {
        KitchenBlockEntity counter = place("kitchen_counter");
        stand(counter, "mortar_and_pestle");
        fill(counter, null, stack("minecraft:wheat", 3));
        tick(counter, 500);
        check.accept("hand work does not finish by itself", out(counter).isEmpty() && counter.readyByHand());
        for (int i = 0; i < 4; i++) {
            counter.stroke(level);
        }
        check.accept("four strokes of the mortar grind flour", is(out(counter), "flour_sack")
                && is(counter.tool(), "mortar_and_pestle"));
        KitchenBlockEntity churn = place("kitchen_counter");
        stand(churn, "butter_churn");
        fill(churn, null, stack("minecraft:milk_bucket", 1));
        for (int i = 0; i < 8; i++) {
            churn.stroke(level);
        }
        check.accept("eight strokes of the churn work milk and return the bucket", !out(churn).isEmpty()
                && churn.getItem(KitchenBlockEntity.LEFTOVER).is(Items.BUCKET));
        KitchenBlockEntity press = place("kitchen_counter");
        stand(press, "cheese_press");
        fill(press, null, stack("curds", 1), stack("salt", 1));
        for (int i = 0; i < 5; i++) {
            press.stroke(level);
        }
        check.accept("the press makes a young wheel", BuiltInRegistries.ITEM.getKey(out(press).getItem()).getPath().startsWith("young_"));
    }

    private static void butcherMix() {
        BlockPos pos = new BlockPos(0, 214, 0);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
        level.setBlockAndUpdate(pos, Content.block("butcher_block").defaultBlockState());
        ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
        ServerPlayer player = DevPlayers.minecraft(level);
        ItemStack pork = stack("minecraft:porkchop", 1);
        ItemStack herbs = stack("dried_herbs_jar", 1);
        boolean laid = ButcherBlock.lay(level, pos, block, pork, player) && ButcherBlock.lay(level, pos, block, herbs, player)
                && ButcherBlock.lay(level, pos, block, stack("salt", 1), player);
        check.accept("the butcher block takes three ingredients", laid && block.extras().size() == 2 && block.needed() == 4);
        for (int i = 0; i < 4; i++) {
            ButcherBlock.chop(level, pos, block);
        }
        check.accept("and chops them into sausages", is(block.food(), "pork_sausages") && block.extras().isEmpty());
        block.take();
        check.accept("a stick cannot be laid on it", !ButcherBlock.lay(level, pos, block, stack("minecraft:stick", 1), player));
    }

    private static void cheese() {
        BlockPos pos = new BlockPos(0, 218, 0);
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).forEach(ItemEntity::discard);
        level.setBlockAndUpdate(pos, Content.block("cheddar_wheel").defaultBlockState());
        KitchenBlocks.Wheel wheel = (KitchenBlocks.Wheel) Content.block("cheddar_wheel");
        wheel.cut(level.getBlockState(pos), level, pos);
        check.accept("a knife takes a quarter of a placed wheel", level.getBlockState(pos).getValue(KitchenBlocks.Wheel.SLICES) == 1);
        var drops = Mc.drops(level.getBlockState(pos), level, pos);
        check.accept("a cut wheel drops its three quarters", drops.size() == 1 && is(drops.get(0), "cheddar") && drops.get(0).getCount() == 3);
        for (int i = 0; i < 3; i++) {
            wheel.cut(level.getBlockState(pos), level, pos);
        }
        check.accept("the fourth cut finishes the wheel", level.getBlockState(pos).isAir());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).forEach(ItemEntity::discard);
    }

    private static ServerPlayer fresh() {
        ServerPlayer player = DevPlayers.minecraft(level);
        player.removeAllEffects();
        com.itmecasey.heirloomkitchen.loader.Loader.savedData(player).remove("heirloomkitchen");
        player.getFoodData().setFoodLevel(2);
        player.getFoodData().setSaturation(0);
        return player;
    }

    private static void dishesAndBuffs() {
        ServerPlayer player = fresh();
        Buffs.eat(player, stack("beef_stew", 1));
        check.accept("beef stew gives 10 hunger, 13 saturation capped at the hunger", player.getFoodData().getFoodLevel() == 12
                && player.getFoodData().getSaturationLevel() == 12.0F);
        check.accept("beef stew gives Strength II for 5 minutes", player.hasEffect(MobEffects.STRENGTH)
                && player.getEffect(MobEffects.STRENGTH).getAmplifier() == 1 && player.getEffect(MobEffects.STRENGTH).getDuration() == 6000);
        Buffs.eat(player, stack("black_tea", 1));
        check.accept("a drink buff joins the meal buff", player.hasEffect(MobEffects.HASTE) && player.hasEffect(MobEffects.STRENGTH));
        Buffs.eat(player, stack("sourdough", 1));
        var slow = BuiltInRegistries.MOB_EFFECT.get(Identifier.fromNamespaceAndPath("heirloomkitchen", "slow_hunger")).orElseThrow();
        check.accept("a second meal replaces the first and keeps the drink", !player.hasEffect(MobEffects.STRENGTH)
                && player.hasEffect(slow) && player.hasEffect(MobEffects.HASTE));
        ItemStack starred = Grade.mark(stack("beef_stew", 1), 5, false);
        check.accept("five stars stretch 5 minutes to 7.5", Buffs.of(starred, level.getGameTime()).get(0).ticks() == 9000);
        check.accept("regeneration lasts only 20 seconds", Buffs.of(stack("honey_drops", 1), level.getGameTime()).get(0).ticks() == 400);
        player = fresh();
        Buffs.eat(player, stack("harvest_feast", 1));
        check.accept("the harvest feast gives all four buffs", player.getActiveEffects().size() == 4);
        player = fresh();
        Buffs.eat(player, stack("red_wine", 1));
        Buffs.eat(player, stack("red_wine", 1));
        boolean sober = !player.hasEffect(MobEffects.NAUSEA);
        Buffs.eat(player, stack("red_wine", 1));
        check.accept("the third drink wobbles the screen for 10 seconds", sober && player.hasEffect(MobEffects.NAUSEA)
                && player.getEffect(MobEffects.NAUSEA).getDuration() == 200);
        player = fresh();
        ItemStack bowl = stack("mushroom_soup", 1).finishUsingItem(level, player);
        var after = stack("mushroom_soup", 1).get(net.minecraft.core.component.DataComponents.USE_REMAINDER);
        check.accept("eating a soup counts and leaves its bowl", player.getFoodData().getFoodLevel() > 2 && after != null
                && is(bowl, "empty_stew_bowl"));
        player.removeAllEffects();
    }

    private static void grades() {
        KitchenBlockEntity counter = place("kitchen_counter");
        ItemStack cream = Grade.mark(stack("cream_jug", 1), 5, false);
        fill(counter, null, cream, stack("rennet", 1));
        tick(counter, 201);
        check.accept("ingredient grades average into the result", Grade.of(out(counter)) == 3);
    }

    /** A finished batch only joins a lot that is exactly the same; anything else queues behind the result slot. */
    private static void mixedBatches() {
        KitchenBlockEntity counter = place("kitchen_counter");
        dough(counter, 1);
        ItemStack first = out(counter).copy();
        dough(counter, 1);
        check.accept("an identical batch joins the one waiting", out(counter).getCount() == first.getCount() * 2
                && counter.queued().isEmpty());
        ItemStack waiting = out(counter).copy();
        dough(counter, 5);
        check.accept("a better batch queues behind it, grades unchanged", ItemStack.matches(out(counter), waiting)
                && counter.queued().size() == 1 && Grade.of(counter.queued().get(0)) == 3
                && counter.getItem(KitchenBlockEntity.INPUT).isEmpty());
        dough(counter, 5);
        check.accept("a batch like the last lot joins it", counter.queued().size() == 1 && counter.queued().get(0).getCount() == 2);
        dough(counter, 1);
        check.accept("a batch like the slot but not the last lot goes to the back", out(counter).getCount() == 2
                && counter.queued().size() == 2 && Grade.of(counter.queued().get(1)) == 1);
        counter.removeItem(KitchenBlockEntity.OUTPUT, 1);
        tick(counter, 2);
        check.accept("taking some of a lot moves nothing up", out(counter).getCount() == 1 && counter.queued().size() == 2);
        counter.removeItem(KitchenBlockEntity.OUTPUT, 1);
        tick(counter, 2);
        check.accept("emptying the slot moves the oldest lot up", Grade.of(out(counter)) == 3 && out(counter).getCount() == 2
                && counter.queued().size() == 1);

        // a lot from another day is another lot
        counter.clearContent();
        check.accept("clearing a station clears its queue", counter.queued().isEmpty() && out(counter).isEmpty());
        dough(counter, 1);
        Long today = out(counter).get(KitchenContent.MADE.get());
        if (today != null) {
            out(counter).set(KitchenContent.MADE.get(), today - Spoilage.step());
            dough(counter, 1);
            check.accept("a new day's batch queues and neither date changes",
                    out(counter).get(KitchenContent.MADE.get()) == today - Spoilage.step()
                            && counter.queued().size() == 1 && counter.queued().get(0).get(KitchenContent.MADE.get()).equals(today));
        }

        KitchenBlockEntity oven = place("oven");
        oven.setItem(KitchenBlockEntity.FUEL, stack("minecraft:coal", 3));
        for (int i = 0; i <= KitchenBlockEntity.QUEUE; i++) {
            pie(oven, i % 2 == 0);
        }
        check.accept("nine differing batches fill the slot and eight lots", out(oven).getCount() == 1
                && oven.queued().size() == KitchenBlockEntity.QUEUE && oven.queued().stream().allMatch(lot -> lot.getCount() == 1));
        int fuel = oven.data.get(1);
        pie(oven, false);
        check.accept("a full queue stops a differing batch and spends no fuel", oven.queued().size() == KitchenBlockEntity.QUEUE
                && oven.data.get(1) == fuel && !oven.getItem(KitchenBlockEntity.INPUT).isEmpty());
        pie(oven, true);
        check.accept("but a batch like the last lot still joins it", oven.queued().get(KitchenBlockEntity.QUEUE - 1).getCount() == 2);
        var tag = oven.saveWithFullMetadata(level.registryAccess());
        var loaded = (KitchenBlockEntity) net.minecraft.world.level.block.entity.BlockEntity.loadStatic(oven.getBlockPos(),
                oven.getBlockState(), tag, level.registryAccess());
        check.accept("the queue is saved and loaded", loaded != null && same(loaded.queued(), oven.queued()));

        // a hopper underneath
        List<ItemStack> lots = oven.queued();
        BlockPos below = oven.getBlockPos().below();
        level.setBlockAndUpdate(below, Blocks.HOPPER.defaultBlockState());
        HopperBlockEntity hopper = (HopperBlockEntity) level.getBlockEntity(below);
        for (int i = 0; i < hopper.getContainerSize(); i++) {
            hopper.setItem(i, stack("minecraft:stick", 64));
        }
        HopperBlockEntity.suckInItems(level, hopper);
        tick(oven, 2);
        check.accept("a full hopper takes nothing and loses no lot", out(oven).getCount() == 1 && same(oven.queued(), lots));
        hopper.clearContent();
        HopperBlockEntity.suckInItems(level, hopper);
        tick(oven, 2);
        check.accept("a hopper empties the slot and the next lot moves up", !hopper.getItem(0).isEmpty()
                && ItemStack.matches(out(oven), lots.get(0)) && oven.queued().size() == lots.size() - 1);
        level.setBlockAndUpdate(below, Blocks.AIR.defaultBlockState());

        // age and spoil as stored food does
        long now = level.getGameTime();
        long before = oven.queued().get(0).get(KitchenContent.MADE.get());
        oven.age(now + 5 * Spoilage.step(), Spoilage.step());
        check.accept("queued lots age with the station", oven.queued().get(0).get(KitchenContent.MADE.get()) == before + Spoilage.step());
        int pies = count(oven.queued());
        oven.age(now + Settings.days(100), 0);
        check.accept("and spoil into compost, none lost", oven.queued().stream().noneMatch(lot -> lot.is(stack("apple_pie", 1).getItem()))
                && count(oven.queued()) == pies);

        KitchenBlockEntity broken = place("kitchen_counter");
        dough(broken, 1);
        dough(broken, 5);
        dough(broken, 1);
        BlockPos at = broken.getBlockPos();
        level.destroyBlock(at, true);
        var dough = level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(3)).stream().map(ItemEntity::getItem)
                .filter(item -> is(item, "cream_cheese")).toList();
        check.accept("breaking a station drops every lot as its own stack", dough.size() == 3
                && dough.stream().filter(item -> Grade.of(item) == 3).count() == 1);

        KitchenBlockEntity mortar = place("kitchen_counter");
        stand(mortar, "mortar_and_pestle");
        mortar.setItem(KitchenBlockEntity.OUTPUT, Grade.mark(stack("flour_sack", 1), 5, false));
        fill(mortar, null, stack("minecraft:wheat", 3));
        for (int i = 0; i < 4; i++) {
            mortar.stroke(level);
        }
        check.accept("hand work queues behind a different stack", Grade.of(out(mortar)) == 5 && mortar.queued().size() == 1);
    }

    private static void dough(KitchenBlockEntity counter, int stars) {
        fill(counter, null, Grade.mark(stack("cream_jug", 1), stars, false), stack("rennet", 1));
        tick(counter, 201);
    }

    private static void pie(KitchenBlockEntity oven, boolean seasoned) {
        fill(oven, null, stack("pie_dough", 1), cut("minecraft:apple", 2), stack("minecraft:sugar", 1),
                seasoned ? stack("salt", 1) : ItemStack.EMPTY);
        tick(oven, 401);
    }

    private static boolean same(List<ItemStack> a, List<ItemStack> b) {
        return a.size() == b.size() && java.util.stream.IntStream.range(0, a.size()).allMatch(i -> ItemStack.matches(a.get(i), b.get(i)));
    }

    private static int count(List<ItemStack> stacks) {
        return stacks.stream().mapToInt(ItemStack::getCount).sum();
    }

    private static void spoiling() {
        long day = 24000;
        long now = 100 * day;
        ItemStack beef = Spoilage.age(stack("minecraft:beef", 3), now, 0);
        check.accept("raw meat is stamped with its day", beef.get(KitchenContent.MADE.get()) == now);
        check.accept("it loses its buff after 6 days", !Spoilage.stale(beef, now + 5 * day) && Spoilage.stale(beef, now + 6 * day));
        ItemStack old = Spoilage.age(beef, now + 12 * day, 0);
        check.accept("and is compost after 12", old.is(Items.BONE_MEAL) && old.getCount() == 3);
        ItemStack stew = Spoilage.age(stack("beef_stew", 1), now, 0);
        check.accept("a stale dish gives no buff", Buffs.of(stew, now + 9 * day).isEmpty() && !Buffs.of(stew, now + 8 * day).isEmpty());
        check.accept("jerky, wine and cheese keep forever", !Spoilage.spoils(stack("beef_jerky", 1))
                && !Spoilage.spoils(stack("red_wine", 1)) && !Spoilage.spoils(stack("cheddar", 1)));
        ItemStack milk = Spoilage.age(stack("minecraft:milk_bucket", 1), now, 0);
        check.accept("spoiled milk leaves its bucket", Spoilage.container(milk).is(Items.BUCKET));
    }

    private static void storage() {
        long now = level.getGameTime();
        long made = now - Math.floorMod(now, Spoilage.step()) - 10 * Spoilage.step();
        for (String[] kind : new String[][] {{"larder", "0.5"}, {"cellar_barrel", "0.5"}, {"ice_box", "0.25"}}) {
            KitchenBlockEntity block = place(kind[0]);
            ItemStack fruit = stack("minecraft:apple", 1);
            fruit.set(KitchenContent.MADE.get(), made);
            block.setItem(KitchenBlockEntity.STORAGE, fruit);
            double rate = Double.parseDouble(kind[1]);
            block.age(now, Math.round(4 * Spoilage.step() * (1 - rate)));
            long moved = block.getItem(KitchenBlockEntity.STORAGE).get(KitchenContent.MADE.get()) - made;
            check.accept("four days in the " + kind[0] + " age food " + (int) (4 * rate), moved == 4 * Spoilage.step() * (1 - rate));
        }
        KitchenBlockEntity rack = place("spice_rack");
        check.accept("the spice rack takes only jars", rack.canPlaceItem(KitchenBlockEntity.STORAGE, stack("salt_jar", 1))
                && !rack.canPlaceItem(KitchenBlockEntity.STORAGE, stack("salt", 1)));
        KitchenBlockEntity shelves = place("aging_rack");
        check.accept("an aging rack has eighteen places to store things, reached from its sides only", shelves.getContainerSize() == KitchenBlockEntity.STORAGE + 18
                && shelves.getSlotsForFace(net.minecraft.core.Direction.NORTH).length == 18 + 2
                && java.util.Arrays.stream(shelves.getSlotsForFace(net.minecraft.core.Direction.UP)).allMatch(slot -> slot < KitchenBlockEntity.STORAGE)
                && java.util.Arrays.stream(shelves.getSlotsForFace(net.minecraft.core.Direction.DOWN)).allMatch(slot -> slot < KitchenBlockEntity.STORAGE));
        KitchenBlockEntity larder = place("larder");
        larder.setItem(KitchenBlockEntity.STORAGE, stack("minecraft:apple", 5));
        BlockPos pos = larder.getBlockPos();
        level.destroyBlock(pos.above(), true);
        var dropped = level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).stream().map(ItemEntity::getItem).toList();
        check.accept("breaking a larder drops itself and its food", dropped.stream().anyMatch(s -> is(s, "larder"))
                && dropped.stream().anyMatch(s -> s.is(Items.APPLE)));
    }

    private static void feast() {
        KitchenBlockEntity table = place("feast_table");
        ItemStack feast = stack("harvest_feast", 1);
        boolean set = table.serve(feast);
        check.accept("a harvest feast is set on the table", set && feast.isEmpty() && table.servings() == 8);
        ServerPlayer player = fresh();
        Buffs.eat(player, table.eatServing());
        check.accept("a serving gives the feast's buffs and leaves seven", player.getActiveEffects().size() == 4 && table.servings() == 7);
        player.removeAllEffects();
    }

    private static ItemStack craft(ItemStack... items) {
        List<ItemStack> grid = new java.util.ArrayList<>(List.of(items));
        while (grid.size() < 9) {
            grid.add(ItemStack.EMPTY);
        }
        CraftingInput input = CraftingInput.of(3, 3, grid);
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> ((CraftingRecipe) holder.value()).assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static void craftingAndEasy() {
        ItemStack board = craft(cut("cheddar", 1), stack("hardtack", 1));
        check.accept("cheese and crackers is made at a crafting table", is(board, "cheese_and_crackers"));
        check.accept("a knife is crafted", is(craft(ItemStack.EMPTY, stack("minecraft:iron_ingot", 1), ItemStack.EMPTY,
                stack("minecraft:stick", 1)), "knife"));
        check.accept("easy recipes are off by default", craft(stack("minecraft:wheat", 3), stack("minecraft:wheat", 1),
                stack("minecraft:wheat", 1), stack("mortar_and_pestle", 1)).isEmpty());
        var tool = stack("whisk", 1);
        check.accept("a prep tool is handed back", tool.getCraftingRemainder() != null && tool.getCraftingRemainder().create().is(tool.getItem()));
        check.accept("a spice jar returns empty", is(stack("salt_jar", 1).getCraftingRemainder().create(), "empty_spice_jar"));
    }

    private static void lootAndTrades() {
        int missing = 0;
        for (var holder : Content.BLOCKS) {
            Block block = holder.get();
            var drops = Mc.drops(block.defaultBlockState(), level, BlockPos.ZERO);
            if (drops.stream().noneMatch(s -> s.is(block.asItem()))) {
                missing++;
                System.out.println("SELFTEST no drop: " + BuiltInRegistries.BLOCK.getKey(block));
            }
        }
        check.accept("every block drops itself", missing == 0);
        var lower = Content.block("larder").defaultBlockState()
                .setValue(TallStationBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
        check.accept("the upper half of a larder drops nothing", Mc.drops(lower, level, BlockPos.ZERO).isEmpty());
        java.util.Set<String> found = new java.util.HashSet<>();
        for (Block plant : new Block[] {Blocks.JUNGLE_LEAVES, Blocks.SHORT_GRASS}) {
            for (int i = 0; i < 3000; i++) {
                Mc.drops(plant.defaultBlockState(), level, BlockPos.ZERO)
                        .forEach(s -> found.add(BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()));
            }
        }
        check.accept("nutmeg, cloves and cumin are found in leaves and grass",
                found.contains("nutmeg") && found.contains("cloves") && found.contains("cumin_seeds"));
        var tables = level.getServer().reloadableRegistries();
        for (String extra : new String[] {"nutmeg_from_jungle_leaves", "cloves_from_jungle_leaves", "cumin_from_grass"}) {
            var key = net.minecraft.resources.ResourceKey.create(Registries.LOOT_TABLE,
                    Identifier.fromNamespaceAndPath("heirloomkitchen", "extra/" + extra));
            check.accept(extra + " has its loot table", tables.getLootTable(key) != net.minecraft.world.level.storage.loot.LootTable.EMPTY);
        }
        var trades = level.registryAccess().lookupOrThrow(Registries.VILLAGER_TRADE);
        long ours = trades.keySet().stream().filter(id -> id.getNamespace().equals("heirloomkitchen")).count();
        check.accept("eight spice and salt trades load", ours == 8);
        for (String tag : new String[] {"butcher/level_1", "wandering_trader/common"}) {
            var key = net.minecraft.tags.TagKey.create(Registries.VILLAGER_TRADE, Identifier.withDefaultNamespace(tag));
            long in = trades.get(key).map(set -> set.stream()
                    .filter(holder -> holder.unwrapKey().orElseThrow().identifier().getNamespace().equals("heirloomkitchen")).count()).orElse(0L);
            check.accept("four of ours are in " + tag, in == 4);
        }
        check.accept("the trader charges more than the butcher", Settings.price("salt_trader") == 2 && Settings.price("salt_butcher") == 1);
    }

    private static void viewers() {
        Pages.Collected collected = Pages.collect(level.getServer());
        var hidden = collected.hidden().stream().map(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getPath()).collect(Collectors.toSet());
        check.accept(collected.pages().size() + " viewer pages, " + hidden.size() + " items hidden without the other mods",
                collected.pages().size() > 100 && !hidden.isEmpty());
        check.accept("dishes that need absent mods are hidden", hidden.contains("tomato_soup") && hidden.contains("margherita_pizza")
                && hidden.contains("black_pepper_jar"));
        check.accept("dishes of vanilla things are not", !hidden.contains("cheddar") && !hidden.contains("apple_pie")
                && !hidden.contains("salt") && !hidden.contains("rum") && !hidden.contains("clove_jar"));
        System.out.println("SELFTEST hidden " + hidden.stream().sorted().collect(Collectors.joining(" ")));
    }
}
