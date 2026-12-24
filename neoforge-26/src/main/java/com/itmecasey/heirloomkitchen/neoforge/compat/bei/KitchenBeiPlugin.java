package com.itmecasey.heirloomkitchen.neoforge.compat.bei;

import com.itmecasey.bei.api.BeiPlugin;
import com.itmecasey.bei.api.CardPainter;
import com.itmecasey.bei.api.CustomRecipe;
import com.itmecasey.bei.api.IBeiPlugin;
import com.itmecasey.bei.api.ICategoryRegistration;
import com.itmecasey.bei.api.IRecipeRegistration;
import com.itmecasey.bei.api.RecipeCategory;
import com.itmecasey.heirloomkitchen.neoforge.compat.Pages;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Barely Enough Items: one category per station. BEI finds this class by its annotation, so only BEI loads it. */
@BeiPlugin
public class KitchenBeiPlugin implements IBeiPlugin {
    private final Map<String, RecipeCategory> categories = new HashMap<>();

    static int inputX(int slot) {
        return 22 + slot % 3 * Pages.SLOT;
    }

    static int inputY(int slot) {
        return 2 + slot / 3 * Pages.SLOT;
    }

    @Override
    public void registerCategories(ICategoryRegistration registration) {
        for (String station : Pages.STATIONS) {
            if (station.equals("assembly")) {
                continue;
            }
            ItemStack block = new ItemStack(BuiltInRegistries.ITEM.getValue(Pages.category(Pages.block(station))));
            RecipeCategory.Builder builder = RecipeCategory.builder(Pages.category(station)).title(Pages.title(station))
                    .station(block).size(Pages.WIDTH, Pages.HEIGHT).input(2, 2);
            for (int i = 0; i < 6; i++) {
                builder.input(inputX(i), inputY(i));
            }
            RecipeCategory category = builder.output(Pages.OUTPUT_X, Pages.OUTPUT_Y).painter(new Time()).build();
            categories.put(station, category);
            registration.register(category);
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (Pages.Page page : Pages.pages()) {
            RecipeCategory category = categories.get(page.station());
            if (category == null) {
                continue;
            }
            CustomRecipe.Builder builder = CustomRecipe.builder().id(page.id().toString());
            if (page.tool().isEmpty()) {
                builder.emptyInput();
            } else {
                builder.input(page.tool());
            }
            for (int i = 0; i < 6; i++) {
                if (i < page.inputs().size()) {
                    builder.input(page.inputs().get(i));
                } else {
                    builder.emptyInput();
                }
            }
            registration.add(category, builder.output(page.output()).data(page).build());
        }
    }

    private static final class Time implements CardPainter {
        @Override
        public void paint(GuiGraphicsExtractor g, CustomRecipe recipe, int mouseX, int mouseY) {
            if (recipe.data() instanceof Pages.Page page) {
                g.text(Minecraft.getInstance().font, Pages.timeLine(page), inputX(0), 40, 0xFF606060, false);
            }
        }
    }
}
