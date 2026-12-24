package com.itmecasey.heirloomkitchen.compat.jei;

import com.itmecasey.barelycore.api.compat.BarelyCoreMods;
import com.itmecasey.heirloomkitchen.KitchenContent;
import com.itmecasey.heirloomkitchen.Meal;
import com.itmecasey.heirloomkitchen.ModInfo;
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
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import mezz.jei.api.recipe.IFocus;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.advanced.IRecipeManagerPlugin;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IAdvancedRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/**
 * JEI: the station recipes, and hiding what cannot be had. With BEI, which runs JEI plugins too, only the composed meals
 * and the hiding are done here; BEI's own plugin has the categories.
 */
@JeiPlugin
public class KitchenJeiPlugin implements IModPlugin {
    private static final Map<String, RecipeType<Pages.Page>> TYPES = new HashMap<>();

    static {
        for (String station : Pages.STATIONS) {
            TYPES.put(station, new RecipeType<>(Pages.category(station), Pages.Page.class));
        }
    }

    private static boolean own(String station) {
        return !BarelyCoreMods.isLoaded("bei") || station.equals("assembly");
    }

    private static ItemStack block(String station) {
        return new ItemStack(BuiltInRegistries.ITEM.get(Pages.category(Pages.block(station))));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "jei");
    }

    /** Every composed meal is one of three items; its contents tell them apart. */
    @Override
    @SuppressWarnings({"deprecation", "removal"})
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        IIngredientSubtypeInterpreter<ItemStack> contents = (stack, context) -> String.valueOf(stack.get(KitchenContent.MEAL.get()));
        IIngredientSubtypeInterpreter<ItemStack> source = (stack, context) -> String.valueOf(Sliced.source(stack));
        registration.registerSubtypeInterpreter(Sliced.item(), source);
        for (Meal.Vessel vessel : Meal.Vessel.values()) {
            registration.registerSubtypeInterpreter(BuiltInRegistries.ITEM.get(Pages.category(vessel.item)), contents);
        }
    }

    /** Looking any plate up shows what went into that one. */
    @Override
    public void registerAdvanced(IAdvancedRegistration registration) {
        registration.addRecipeManagerPlugin(new IRecipeManagerPlugin() {
            private <V> ItemStack meal(IFocus<V> focus) {
                return focus.getRole() == RecipeIngredientRole.OUTPUT
                        && focus.getTypedValue().getIngredient() instanceof ItemStack stack
                        && stack.has(KitchenContent.MEAL.get()) && !Pages.shown(stack) ? stack : null;
            }

            @Override
            public <V> List<RecipeType<?>> getRecipeTypes(IFocus<V> focus) {
                return meal(focus) == null ? List.of() : List.of(TYPES.get("assembly"));
            }

            @Override
            @SuppressWarnings("unchecked")
            public <T, V> List<T> getRecipes(IRecipeCategory<T> category, IFocus<V> focus) {
                ItemStack stack = meal(focus);
                return stack != null && category.getRecipeType() == TYPES.get("assembly") ? (List<T>) List.of(Pages.meal(stack))
                        : List.of();
            }

            @Override
            public <T> List<T> getRecipes(IRecipeCategory<T> category) {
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
                registration.addRecipeCatalyst(block(station), TYPES.get(station));
                // the bowl stands on the counter
                if (station.equals("mixing_bowl")) {
                    registration.addRecipeCatalyst(block("counter"), TYPES.get(station));
                }
            }
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        if (!Pages.hidden().isEmpty()) {
            runtime.getIngredientManager().removeIngredientsAtRuntime(VanillaTypes.ITEM_STACK, Pages.hidden());
        }
    }

    private static final class Category implements IRecipeCategory<Pages.Page> {
        private final String station;
        private final IDrawable icon;
        private final IDrawable background;
        private final IDrawable slot;

        Category(IGuiHelper gui, String station) {
            this.station = station;
            this.icon = gui.createDrawableItemStack(block(station));
            this.background = gui.createBlankDrawable(Pages.WIDTH, Pages.HEIGHT);
            this.slot = gui.getSlotDrawable();
        }

        @Override
        public RecipeType<Pages.Page> getRecipeType() {
            return TYPES.get(station);
        }

        @Override
        public Component getTitle() {
            return Pages.title(station);
        }

        @Override
        @SuppressWarnings({"deprecation", "removal"})
        public IDrawable getBackground() {
            return background;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Pages.Page page, IFocusGroup focuses) {
            if (!page.tool().isEmpty()) {
                builder.addSlot(RecipeIngredientRole.INPUT, 3, 3).addItemStack(page.tool());
            }
            for (int i = 0; i < page.inputs().size(); i++) {
                builder.addSlot(RecipeIngredientRole.INPUT, 23 + i % 3 * Pages.SLOT, 3 + i / 3 * Pages.SLOT)
                        .addItemStacks(page.inputs().get(i));
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, Pages.OUTPUT_X + 1, Pages.OUTPUT_Y + 1).addItemStack(page.output());
        }

        @Override
        public void draw(Pages.Page page, IRecipeSlotsView slots, GuiGraphics g, double mouseX, double mouseY) {
            if (!page.tool().isEmpty()) {
                slot.draw(g, 2, 2);
            }
            for (int i = 0; i < page.inputs().size(); i++) {
                slot.draw(g, 22 + i % 3 * Pages.SLOT, 2 + i / 3 * Pages.SLOT);
            }
            slot.draw(g, Pages.OUTPUT_X, Pages.OUTPUT_Y);
            g.drawString(Minecraft.getInstance().font, "\u2192", 92, Pages.OUTPUT_Y + 5, 0xFF606060, false);
            g.drawString(Minecraft.getInstance().font, Pages.timeLine(page), 22, 40, 0xFF606060, false);
        }

        @Override
        public ResourceLocation getRegistryName(Pages.Page page) {
            return page.id();
        }
    }
}
