package com.itmecasey.heirloomkitchen.compat.emi;

import com.itmecasey.heirloomkitchen.KitchenContent;
import com.itmecasey.heirloomkitchen.Meal;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.Sliced;
import com.itmecasey.heirloomkitchen.compat.Pages;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.Comparison;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** EMI: the station recipes, and hiding what cannot be had. */
@EmiEntrypoint
public class KitchenEmiPlugin implements EmiPlugin {
    @Override
    public void register(EmiRegistry registry) {
        for (Meal.Vessel vessel : Meal.Vessel.values()) {
            registry.setDefaultComparison(EmiStack.of(BuiltInRegistries.ITEM.get(Pages.category(vessel.item))),
                    Comparison.compareData(stack -> stack.get(KitchenContent.MEAL.get())));
        }
        registry.setDefaultComparison(EmiStack.of(Sliced.item()), Comparison.compareData(stack -> Sliced.source(stack.getItemStack())));
        Map<String, EmiRecipeCategory> categories = new HashMap<>();
        for (String station : Pages.STATIONS) {
            EmiStack block = EmiStack.of(BuiltInRegistries.ITEM.get(Pages.category(Pages.block(station))));
            EmiRecipeCategory category = new EmiRecipeCategory(Pages.category(station), block) {
                @Override
                public Component getName() {
                    return Pages.title(station);
                }
            };
            categories.put(station, category);
            registry.addCategory(category);
            registry.addWorkstation(category, block);
            // the bowl stands on the counter
            if (station.equals("mixing_bowl")) {
                registry.addWorkstation(category, EmiStack.of(BuiltInRegistries.ITEM.get(Pages.category(Pages.block("counter")))));
            }
        }
        for (Pages.Page page : Pages.pages()) {
            registry.addRecipe(new PageRecipe(categories.get(page.station()), page));
        }
        for (ItemStack hidden : Pages.hidden()) {
            registry.removeEmiStacks(stack -> stack.getItemStack().is(hidden.getItem()));
        }
    }

    private static final class PageRecipe extends BasicEmiRecipe {
        private final Pages.Page page;

        PageRecipe(EmiRecipeCategory category, Pages.Page page) {
            super(category, ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "/" + page.id().getPath()), Pages.WIDTH, Pages.HEIGHT);
            this.page = page;
            if (!page.tool().isEmpty()) {
                catalysts.add(EmiStack.of(page.tool()));
            }
            page.inputs().forEach(slot -> inputs.add(EmiIngredient.of(slot.stream().map(EmiStack::of).toList())));
            outputs.add(EmiStack.of(page.output()));
        }

        @Override
        public void addWidgets(WidgetHolder widgets) {
            if (!page.tool().isEmpty()) {
                widgets.addSlot(EmiStack.of(page.tool()), 2, 2);
            }
            for (int i = 0; i < inputs.size(); i++) {
                widgets.addSlot(inputs.get(i), 22 + i % 3 * Pages.SLOT, 2 + i / 3 * Pages.SLOT);
            }
            widgets.addTexture(EmiTexture.EMPTY_ARROW, 84, Pages.OUTPUT_Y);
            widgets.addSlot(outputs.get(0), Pages.OUTPUT_X, Pages.OUTPUT_Y).recipeContext(this);
            widgets.addText(Pages.timeLine(page), 22, 40, 0xFF606060, false);
        }
    }
}
