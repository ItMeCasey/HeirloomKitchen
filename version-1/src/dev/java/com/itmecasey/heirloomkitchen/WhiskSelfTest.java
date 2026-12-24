package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.compat.Pages;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Blocks;

/** Dev only: every mixing bowl recipe can be whisked on a counter, shows in the viewers and keeps its tools in a grid. */
public final class WhiskSelfTest {
    private WhiskSelfTest() {
    }

    @SuppressWarnings("deprecation")
    public static void run(ServerLevel level, BiConsumer<String, Boolean> check) {
        BlockPos pos = new BlockPos(0, 210, 24);
        List<String> made = new ArrayList<>();
        List<String> wrong = new ArrayList<>();
        List<String> needMore = new ArrayList<>();
        for (RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes()) {
            if (!(holder.value() instanceof CookingRecipe recipe) || !recipe.time().equals("whisk")) {
                continue;
            }
            String name = holder.id().getPath().replace("cooking/", "");
            List<ItemStack> inputs = new ArrayList<>();
            for (CookingRecipe.Counted counted : recipe.ingredients()) {
                SlicedFood slices = SlicedFood.inside(counted.ingredient());
                var items = slices == null ? com.itmecasey.heirloomkitchen.version.Mc.items(counted.ingredient()) : slices.sources();
                items.findFirst().ifPresent(item -> inputs.add(slices == null ? new ItemStack(item, counted.count())
                        : Sliced.of(new ItemStack(item)).copyWithCount(counted.count())));
            }
            if (inputs.size() < recipe.ingredients().size()) {
                needMore.add(name);
                continue;
            }
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
            level.setBlockAndUpdate(pos, Content.block("kitchen_counter").defaultBlockState());
            level.setBlockAndUpdate(pos.above(), Content.block("mixing_bowl").defaultBlockState());
            KitchenBlockEntity counter = (KitchenBlockEntity) level.getBlockEntity(pos);
            for (int i = 0; i < inputs.size(); i++) {
                counter.setItem(KitchenBlockEntity.INPUT + i, inputs.get(i));
            }
            counter.serverTick(level);
            for (int i = 0; i < 20 && counter.getItem(KitchenBlockEntity.OUTPUT).isEmpty(); i++) {
                counter.match();
                counter.stroke(level);
            }
            ItemStack out = counter.getItem(KitchenBlockEntity.OUTPUT);
            (out.is(recipe.result().create().getItem()) ? made : wrong).add(name);
            counter.clearContent();
            level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        }
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        System.out.println("WHISK made " + made + " need other mods " + needMore);
        check.accept(made.size() + " mixing bowl recipes are whisked on the counter, " + needMore.size() + " wait for other mods"
                + (wrong.isEmpty() ? "" : ": " + wrong), wrong.isEmpty() && made.size() + needMore.size() == 17);
        var pages = Pages.collect(level.getServer()).pages().stream().filter(page -> page.station().equals("mixing_bowl")).toList();
        System.out.println("WHISK pages " + pages.stream().map(page -> page.id().getPath()).toList());
        check.accept("the viewers show " + pages.size() + " mixing bowl pages, each with the whisk in hand", pages.stream().map(page -> page.output().getItem()).distinct().count() >= 8
                && pages.stream().anyMatch(page -> page.output().is(Content.item("bread_dough")))
                && pages.stream().allMatch(page -> page.tool().is(Content.item("whisk"))));
        var easy = level.getServer().getRecipeManager().getRecipes().stream()
                .filter(holder -> holder.value() instanceof KitchenShapeless shaped && shaped.easy()
                        && shaped.parts().stream().anyMatch(part -> part.test(new ItemStack(Content.item("mixing_bowl")))))
                .map(holder -> (KitchenShapeless) holder.value()).toList();
        long waiting = KitchenSelfTest.waiting.stream().filter(recipe -> recipe.get("ingredients").toString().contains("heirloomkitchen:mixing_bowl\"")).count();
        check.accept(easy.size() + " easy grid recipes keep both the bowl and the whisk, " + waiting + " wait for other mods", easy.size() + waiting == 17 && (Settings.easyRecipes.get() || easy.isEmpty())
                && easy.stream().allMatch(shaped -> shaped.parts().stream().anyMatch(part -> part.test(new ItemStack(Content.item("whisk"))))));
    }
}
