package com.itmecasey.heirloomkitchen.compat.jei;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.KitchenContent;
import com.itmecasey.heirloomkitchen.Meal;
import com.itmecasey.heirloomkitchen.Sliced;
import com.itmecasey.heirloomkitchen.compat.Pages;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.recipe.advanced.ISimpleRecipeManagerPlugin;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

/**
 * JEI: the station recipes, and hiding what cannot be had. With BEI, which runs JEI plugins too, only the hiding is done
 * here; BEI's own plugin has the categories.
 */
@JeiPlugin
public class KitchenJeiPlugin implements IModPlugin {
    private static final Map<String, IRecipeType<Pages.Page>> TYPES = new HashMap<>();

    static {
        for (String station : Pages.STATIONS) {
            TYPES.put(station, IRecipeType.create(Pages.category(station), Pages.Page.class));
        }
    }

    private static boolean bei() {
        return BarelyCoreMods.isLoaded("bei");
    }

    /** BEI has its own categories for the stations; composed meals need this plugin's lookups, so they stay here. */
    private static boolean own(String station) {
        return !bei() || station.equals("assembly");
    }

    private static ItemStack block(String station) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Pages.category(Pages.block(station))));
    }

    @Override
    public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, "jei");
    }

    /** Every composed meal is one of three items; its contents tell them apart. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        ISubtypeInterpreter<ItemStack> contents = (stack, context) -> stack.get(KitchenContent.MEAL.get());
        ISubtypeInterpreter<ItemStack> source = (stack, context) -> Sliced.source(stack);
        registration.registerSubtypeInterpreter(Sliced.item(), source);
        for (Meal.Vessel vessel : Meal.Vessel.values()) {
            registration.registerSubtypeInterpreter(BuiltInRegistries.ITEM.getValue(Pages.category(vessel.item)), contents);
        }
    }

    /** Looking any plate up shows what went into that one. */
    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addSimpleRecipeManagerPlugin(TYPES.get("assembly"), new ISimpleRecipeManagerPlugin<Pages.Page>() {
            @Override
            public boolean isHandledInput(ITypedIngredient<?> input) {
                return false;
            }

            @Override
            public boolean isHandledOutput(ITypedIngredient<?> output) {
                return output.getIngredient() instanceof ItemStack stack && stack.has(KitchenContent.MEAL.get()) && !Pages.shown(stack);
            }

            @Override
            public List<Pages.Page> getRecipesForInput(ITypedIngredient<?> input) {
                return List.of();
            }

            @Override
            public List<Pages.Page> getRecipesForOutput(ITypedIngredient<?> output) {
                return isHandledOutput(output) ? List.of(Pages.meal((ItemStack) output.getIngredient())) : List.of();
            }

            @Override
            public List<Pages.Page> getAllRecipes() {
                return List.of();
            }
        });
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        for (String station : Pages.STATIONS) {
            if (own(station)) {
                registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper(), station));
            }
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        for (String station : Pages.STATIONS) {
            if (own(station)) {
                registration.addRecipes(TYPES.get(station), Pages.pages(station));
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        for (String station : Pages.STATIONS) {
            if (own(station)) {
                registration.addCraftingStation(TYPES.get(station), block(station).getItem());
                // the bowl stands on the counter
                if (station.equals("mixing_bowl")) {
                    registration.addCraftingStation(TYPES.get(station), block("counter").getItem());
                }
            }
        }
    }

    private static IJeiRuntime opened;

    /** For the dev check: opens one station's pages. */
    @SuppressWarnings("removal") // the replacement, getGuiRuntime, is not in the 26.1.2 JEI
    public static void show(String station) {
        opened.getRecipesGui().showTypes(java.util.List.of(TYPES.get(station)));
    }

    /** For the dev check: opens the recipes that make one item. */
    @SuppressWarnings("removal") // the replacement, getGuiRuntime, is not in the 26.1.2 JEI
    public static void showMaking(ItemStack stack) {
        opened.getRecipesGui().show(opened.getJeiHelpers().getFocusFactory()
                .createFocus(mezz.jei.api.recipe.RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        opened = runtime;
        if (!Pages.hidden().isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, Pages.hidden());
        }
    }

    private static final class Category implements IRecipeCategory<Pages.Page> {
        private final String station;
        private final IDrawable icon;

        Category(IGuiHelper gui, String station) {
            this.station = station;
            this.icon = gui.createDrawableItemStack(block(station));
        }

        @Override
        public IRecipeType<Pages.Page> getRecipeType() {
            return TYPES.get(station);
        }

        @Override
        public Component getTitle() {
            return Pages.title(station);
        }

        @Override
        public int getWidth() {
            return Pages.WIDTH;
        }

        @Override
        public int getHeight() {
            return Pages.HEIGHT;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Pages.Page page, IFocusGroup focuses) {
            if (!page.tool().isEmpty()) {
                builder.addInputSlot(3, 3).setStandardSlotBackground().add(page.tool());
            }
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addInputSlot(23 + i % 3 * Pages.SLOT, 3 + i / 3 * Pages.SLOT).setStandardSlotBackground()
                        .addItemStacks(page.inputs().get(i));
            }
            builder.addOutputSlot(Pages.OUTPUT_X + 1, Pages.OUTPUT_Y + 1).setStandardSlotBackground().add(page.output());
        }

        @Override
        public void createRecipeExtras(IRecipeExtrasBuilder builder, Pages.Page page, IFocusGroup focuses) {
            builder.addRecipeArrowWidget().setPosition(84, Pages.OUTPUT_Y);
        }

        @Override
        public void draw(Pages.Page page, IRecipeSlotsView slots, GuiGraphicsExtractor g, double mouseX, double mouseY) {
            g.text(Minecraft.getInstance().font, Pages.timeLine(page), 22, 40, 0xFF606060, false);
        }

        @Override
        public Identifier getIdentifier(Pages.Page page) {
            return page.id();
        }
    }
}
