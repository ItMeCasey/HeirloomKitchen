package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.dev.DevPlayers;
import com.itmecasey.heirloomkitchen.script.Scripts;
import com.mojang.brigadier.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** Dev only: sliced food, what goes on a plate, and the tools that stand on the counter. */
final class SlicedSelfTest {
    private static ServerLevel level;
    private static BiConsumer<String, Boolean> check;

    private SlicedSelfTest() {
    }

    static void run(ServerLevel at, BiConsumer<String, Boolean> report) {
        level = at;
        check = report;
        recipesNeedSlices();
        anyFood();
        slicedBuffs();
        scriptIds();
        kubeHelpers();
        onlyFoodOnPlates();
        counterTools();
    }

    private static ItemStack stack(String id) {
        ResourceLocation name = new ResourceLocation(id.contains(":") ? id : "heirloomkitchen:" + id);
        if (!BuiltInRegistries.ITEM.containsKey(name)) {
            throw new IllegalStateException("no item " + name);
        }
        return new ItemStack(BuiltInRegistries.ITEM.get(name));
    }

    private static ItemStack sliced(String id) {
        return Sliced.of(stack(id));
    }

    private static net.minecraft.world.inventory.CraftingContainer grid(ItemStack... stacks) {
        List<ItemStack> slots = new ArrayList<>(List.of(stacks));
        while (slots.size() < 9) {
            slots.add(ItemStack.EMPTY);
        }
        return com.itmecasey.heirloomkitchen.dev.DevGrid.of(3, 3, slots);
    }

    private static ItemStack craft(ItemStack... stacks) {
        net.minecraft.world.inventory.CraftingContainer input = grid(stacks);
        return level.getServer().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, level)
                .map(holder -> holder.assemble(input, level.registryAccess())).orElse(ItemStack.EMPTY);
    }

    @SuppressWarnings("deprecation")
    private static void recipesNeedSlices() {
        int ingredients = 0;
        int recipes = 0;
        List<String> wrong = new ArrayList<>();
        for (net.minecraft.world.item.crafting.Recipe<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            List<Ingredient> parts = holder instanceof CookingRecipe cooked
                    ? cooked.ingredients().stream().map(CookingRecipe.Counted::ingredient).toList()
                    : holder instanceof KitchenShapeless shaped ? shaped.parts() : List.of();
            boolean any = false;
            for (Ingredient part : parts) {
                SlicedFood slices = SlicedFood.inside(part);
                if (slices == null) {
                    continue;
                }
                any = true;
                ingredients++;
                slices.sources().forEach(source -> {
                    ItemStack whole = new ItemStack(source);
                    if (part.test(whole) || !part.test(Sliced.of(whole))) {
                        wrong.add(holder.getId() + " " + whole.getHoverName().getString());
                    }
                });
            }
            recipes += any ? 1 : 0;
        }
        long waiting = KitchenSelfTest.waiting.stream().filter(recipe -> recipe.toString().contains("heirloomkitchen:sliced\"")).count();
        check.accept(recipes + " recipes take " + ingredients + " sliced ingredients, never the whole food, " + waiting + " wait for other mods"
                + (wrong.isEmpty() ? "" : ": " + wrong), recipes + waiting == 50 && wrong.isEmpty());
        ItemStack whole = craft(stack("minecraft:bread"), stack("minecraft:cooked_cod"), stack("mayonnaise"));
        ItemStack cut = craft(sliced("minecraft:bread"), sliced("minecraft:cooked_cod"), stack("mayonnaise"));
        check.accept("whole bread and fish make no fish sandwich", whole.isEmpty()
                || !whole.is(stack("fish_sandwich").getItem()));
        check.accept("sliced bread and sliced fish do", cut.is(stack("fish_sandwich").getItem()));
        check.accept("a whole cheese makes no cheese and crackers",
                !craft(stack("cheddar"), stack("hardtack")).is(stack("cheese_and_crackers").getItem()));
        check.accept("a slice of the wrong food makes none either",
                !craft(sliced("gouda"), stack("hardtack")).is(stack("cheese_and_crackers").getItem()));
    }

    private static void anyFood() {
        check.accept("a knife could cut any food: a cookie, a steak, a croissant", Sliced.sliceable(stack("minecraft:cookie"))
                && Sliced.sliceable(stack("minecraft:cooked_beef")) && Sliced.sliceable(stack("croissant")));
        check.accept("mushrooms too, for the soups", Sliced.sliceable(stack("minecraft:brown_mushroom")));
        check.accept("not drinks, soups, golden apples, plates, sticks or slices", !Sliced.sliceable(stack("minecraft:milk_bucket"))
                && !Sliced.sliceable(stack("mushroom_soup")) && !Sliced.sliceable(stack("minecraft:mushroom_stew"))
                && !Sliced.sliceable(stack("minecraft:golden_apple")) && !Sliced.sliceable(stack("plate"))
                && !Sliced.sliceable(stack("minecraft:stick")) && !Sliced.sliceable(sliced("minecraft:apple")));
        ItemStack apple = stack("minecraft:apple");
        KitchenContent.GRADE.set(apple, 4);
        ItemStack slices = Sliced.of(apple);
        check.accept("sliced food keeps its source and grade and is named for it: " + slices.getHoverName().getString(),
                slices.getHoverName().getString().equals("Sliced Apple") && Grade.of(slices) == 4
                        && Sliced.source(slices).toString().equals("minecraft:apple"));
        ServerPlayer player = DevPlayers.minecraft(level);
        player.getFoodData().setFoodLevel(2);
        sliced("minecraft:cooked_beef").finishUsingItem(level, player);
        check.accept("eating sliced steak fills as steak does: " + player.getFoodData().getFoodLevel(),
                player.getFoodData().getFoodLevel() == 10);
        check.accept("sliced steak spoils as steak does", Spoilage.spoils(sliced("minecraft:cooked_beef"))
                && !Spoilage.spoils(sliced("salami")));
        try {
            ItemStack given = stackOf(net.minecraft.commands.arguments.item.ItemParser.parseForItem(
                    net.minecraft.core.registries.BuiltInRegistries.ITEM.asLookup(), new StringReader(
                    "heirloomkitchen:sliced_food{'heirloomkitchen:source':'minecraft:apple'}")));
            check.accept("sliced food written for /give equals the chopped one",
                    ItemStack.isSameItemSameTags(given, sliced("minecraft:apple")));
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            check.accept("sliced food written for /give parses: " + e.getMessage(), false);
        }
        onlyWantedSlices(player);
    }

    /** A food is cut only while a loaded recipe takes it sliced. */
    @SuppressWarnings("deprecation")
    private static void onlyWantedSlices(ServerPlayer player) {
        var server = level.getServer();
        List<String> wanted = new ArrayList<>();
        List<String> refused = new ArrayList<>();
        for (var item : BuiltInRegistries.ITEM) {
            ItemStack whole = new ItemStack(item);
            if (Sliced.sliceable(whole)) {
                (Sliced.used(server, whole) ? wanted : refused).add(BuiltInRegistries.ITEM.getKey(item).toString());
            }
        }
        System.out.println("SLICING wanted " + wanted.size() + " " + wanted);
        System.out.println("SLICING refused " + refused.size() + " " + refused);
        // every food some kitchen recipe asks for sliced can still be cut
        List<String> lost = new ArrayList<>();
        for (net.minecraft.world.item.crafting.Recipe<?> holder : server.getRecipeManager().getRecipes()) {
            List<Ingredient> parts = holder instanceof CookingRecipe cooked
                    ? cooked.ingredients().stream().map(CookingRecipe.Counted::ingredient).toList()
                    : holder instanceof KitchenShapeless shaped && !shaped.easy() ? shaped.parts() : List.of();
            for (Ingredient part : parts) {
                SlicedFood slices = SlicedFood.inside(part);
                if (slices != null) {
                    slices.sources().filter(source -> !Sliced.used(server, new ItemStack(source)))
                            .forEach(source -> lost.add(source.toString()));
                }
            }
        }
        check.accept("every food a recipe takes sliced can be cut, " + wanted.size() + " of them" + (lost.isEmpty() ? "" : ": " + lost),
                !wanted.isEmpty() && lost.isEmpty() && wanted.contains("minecraft:bread"));
        check.accept("foods no recipe takes sliced are not cut, " + refused.size() + " of them",
                refused.contains("minecraft:cookie") && !Sliced.used(server, stack("minecraft:cookie")));
        BlockPos pos = new BlockPos(0, 206, 0);
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(2)).forEach(ItemEntity::discard);
        level.setBlockAndUpdate(pos, Content.block("butcher_block").defaultBlockState());
        ButcherBlockEntity block = (ButcherBlockEntity) level.getBlockEntity(pos);
        ItemStack cookie = stack("minecraft:cookie");
        check.accept("the block and hoppers refuse a cookie", !ButcherBlock.lay(level, pos, block, cookie, player)
                && !block.canPlaceItem(0, cookie) && !block.canPlaceItemThroughFace(0, cookie, net.minecraft.core.Direction.UP)
                && cookie.getCount() == 1 && block.food().isEmpty());
        boolean laid = ButcherBlock.lay(level, pos, block, stack("minecraft:bread"), player);
        for (int i = 0; i < 4; i++) {
            ButcherBlock.chop(level, pos, block);
        }
        ItemStack out = block.take();
        check.accept("and slice bread, which sandwiches take", laid && ItemStack.isSameItemSameTags(out, sliced("minecraft:bread")));
        check.accept("cheese wheels still come apart by their own recipe", ButcherBlock.takes(level, block, stack("cheddar_wheel")));
        var pages = com.itmecasey.heirloomkitchen.compat.Pages.collect(server).pages();
        List<String> shown = pages.stream().flatMap(page -> java.util.stream.Stream.concat(page.inputs().stream().flatMap(List::stream),
                java.util.stream.Stream.of(page.output())))
                .filter(stack -> Sliced.source(stack) != null && !Sliced.used(server, Sliced.whole(stack)))
                .map(stack -> Sliced.source(stack).toString()).distinct().toList();
        check.accept("the viewer pages show no slices nothing takes" + (shown.isEmpty() ? "" : ": " + shown), shown.isEmpty());
    }

    private static void slicedBuffs() {
        long now = level.getGameTime();
        ItemStack dish = Grade.mark(stack("beef_stew"), 5, true);
        ItemStack slice = Sliced.of(dish);
        List<Buffs.Buff> wanted = Buffs.of(dish, now);
        check.accept("a sliced dish has the whole dish's buffs, grade and seasoning", !wanted.isEmpty() && Buffs.of(slice, now).equals(wanted));
        ServerPlayer player = DevPlayers.minecraft(level);
        player.removeAllEffects();
        com.itmecasey.heirloomkitchen.loader.Loader.savedData(player).remove("heirloomkitchen");
        player.getFoodData().setFoodLevel(2);
        slice.finishUsingItem(level, player);
        check.accept("eating it gives them", player.hasEffect(MobEffects.DAMAGE_BOOST)
                && player.getEffect(MobEffects.DAMAGE_BOOST).getDuration() == wanted.get(0).ticks());
        Buffs.eat(player, stack("sourdough"));
        check.accept("and they take the meal buff's place", !player.hasEffect(MobEffects.DAMAGE_BOOST));
        check.accept("a sliced vanilla food gives no buff", Buffs.of(sliced("minecraft:apple"), now).isEmpty());
        player.removeAllEffects();
    }

    private static void kubeHelpers() {
        try {
            java.nio.file.Path game = java.nio.file.Files.createTempDirectory("hk-kubejs");
            com.itmecasey.heirloomkitchen.script.KubeJsBridge.writeHelpers(game);
            java.nio.file.Path kube = game.resolve("kubejs");
            check.accept("the KubeJS helpers give the global and reset on reload",
                    java.nio.file.Files.readString(kube.resolve("startup_scripts/heirloomkitchen.js")).contains("startupScripts()")
                    && java.nio.file.Files.readString(kube.resolve("server_scripts/heirloomkitchen.js")).contains("serverScripts()")
                    && com.itmecasey.heirloomkitchen.script.KubeJsBridge.serverScripts().on("dishEaten", event -> {}));
        } catch (java.io.IOException e) {
            check.accept("the KubeJS helpers were written " + e, false);
        }
        com.itmecasey.heirloomkitchen.script.KubeJsBridge.serverScripts();
    }

    private static void scriptIds() {
        Scripts.Api api = new Scripts.Api("SERVER");
        List<String> ids = api.foods();
        check.accept("scripts get " + ids.size() + " full dish ids", ids.size() == Foods.all().size()
                && ids.stream().allMatch(id -> BuiltInRegistries.ITEM.containsKey(new ResourceLocation(id)) && id.startsWith("heirloomkitchen:")));
        check.accept("and read a dish by them, not another mod's", api.food("heirloomkitchen:beef_stew") != null
                && api.food("beef_stew") != null && api.food("minecraft:beef_stew") == null);
    }

    private static void onlyFoodOnPlates() {
        for (String vessel : List.of("plate", "empty_stew_bowl")) {
            List<String> taken = new ArrayList<>();
            for (String thing : List.of("plate", "empty_stew_bowl", "empty_mug", "mashed_potatoes", "garden_salad", "harvest_feast", "butter", "roast_chicken",
                    "mushroom_soup", "strawberry_jam", "minecraft:mushroom_stew", "minecraft:milk_bucket", "minecraft:bowl")) {
                ItemStack made = craft(stack(vessel), stack("minecraft:apple"), stack(thing));
                if (KitchenContent.MEAL.has(made)) {
                    taken.add(thing);
                }
            }
            ItemStack meal = craft(stack("plate"), stack("minecraft:bread"));
            if (KitchenContent.MEAL.has(craft(stack(vessel), stack("minecraft:apple"), meal))) {
                taken.add("a composed plate");
            }
            check.accept("no vessels or dishes in vessels go on a " + vessel + (taken.isEmpty() ? "" : ": " + taken), taken.isEmpty());
        }
        check.accept("a cup takes no second drink", !KitchenContent.MEAL.has(craft(stack("empty_mug"), stack("minecraft:milk_bucket"),
                stack("apple_juice_glass"))));
        check.accept("a cup takes no bowl of salad", !KitchenContent.MEAL.has(craft(stack("empty_mug"), stack("minecraft:milk_bucket"),
                stack("garden_salad"))));
        ItemStack plate = craft(stack("plate"), sliced("minecraft:carrot"), stack("minecraft:cooked_beef"));
        check.accept("sliced food goes on a plate: " + plate.getHoverName().getString(), KitchenContent.MEAL.has(plate)
                && plate.getHoverName().getString().contains("Sliced Carrot")
                && KitchenContent.MEAL.get(plate).foods().stream().anyMatch(id -> id.getPath().equals("sliced/minecraft/carrot")));
    }

    private static void counterTools() {
        BlockPos pos = new BlockPos(0, 202, 4);
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).forEach(ItemEntity::discard);
        level.setBlockAndUpdate(pos, Content.block("kitchen_counter").defaultBlockState());
        KitchenBlockEntity counter = (KitchenBlockEntity) level.getBlockEntity(pos);
        for (String tool : List.of("mixing_bowl", "butter_churn", "cheese_press", "mortar_and_pestle")) {
            Block block = Content.block(tool);
            level.setBlockAndUpdate(pos.above(), block.defaultBlockState());
            var shape = level.getBlockState(pos.above()).getShape(level, pos.above());
            check.accept(tool + " stands on the counter, smaller than a block, and is its tool",
                    level.getBlockState(pos.above()).canSurvive(level, pos.above()) && counter.tool().is(block.asItem())
                            && shape.bounds().getXsize() < 1 && shape.bounds().minY == -1 / 16.0
                            && !counter.canPlaceItem(KitchenBlockEntity.TOOL, stack(tool)));
            check.accept(tool + " stays off the floor", !block.defaultBlockState().canSurvive(level, pos.above(3)));
        }
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        counter.setItem(KitchenBlockEntity.TOOL, stack("butter_churn"));
        counter.serverTick(level);
        check.accept("a churn left in the slot is set on the counter", level.getBlockState(pos.above())
                .is(Content.block("butter_churn")) && counter.getItem(KitchenBlockEntity.TOOL).isEmpty());
        level.destroyBlock(pos, true);
        check.accept("breaking the counter drops what stood on it", level.getBlockState(pos.above()).isAir()
                && level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).stream()
                        .anyMatch(item -> item.getItem().is(stack("butter_churn").getItem())));
        level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3)).forEach(ItemEntity::discard);
        ItemStack kept = craft(stack("minecraft:wheat"), stack("minecraft:wheat"));
        check.accept("a counter tool is handed back by a recipe grid",
                !com.itmecasey.heirloomkitchen.loader.Loader.remainder(stack("mixing_bowl")).isEmpty() && kept.isEmpty());
    }

    private static ItemStack stackOf(net.minecraft.commands.arguments.item.ItemParser.ItemResult made) {
        ItemStack stack = new ItemStack(made.item());
        stack.setTag(made.nbt());
        return stack;
    }
}
