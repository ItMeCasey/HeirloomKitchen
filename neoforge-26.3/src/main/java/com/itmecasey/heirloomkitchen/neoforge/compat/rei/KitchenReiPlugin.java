package com.itmecasey.heirloomkitchen.neoforge.compat.rei;

import com.itmecasey.heirloomkitchen.neoforge.KitchenContent;
import com.itmecasey.heirloomkitchen.neoforge.Meal;
import com.itmecasey.heirloomkitchen.neoforge.compat.Pages;
import me.shedaniel.rei.api.client.registry.display.DynamicDisplayGenerator;
import me.shedaniel.rei.api.common.entry.EntryStack;
import me.shedaniel.rei.api.common.entry.comparison.ItemComparatorRegistry;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.DisplaySerializer;
import me.shedaniel.rei.api.common.display.basic.BasicDisplay;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import me.shedaniel.rei.forge.REIPluginClient;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** REI: the station recipes, and hiding what cannot be had. REI finds this class by its annotation. */
@REIPluginClient
public class KitchenReiPlugin implements REIClientPlugin {
    private static CategoryIdentifier<PageDisplay> id(String station) {
        return CategoryIdentifier.of(Pages.category(station));
    }

    private static ItemStack block(String station) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Pages.category(Pages.block(station))));
    }

    @Override
    public void registerCategories(CategoryRegistry registry) {
        for (String station : Pages.STATIONS) {
            registry.add(new Category(station));
            registry.configure(id(station), config -> config.addWorkstations(EntryStacks.of(block(station))));
            // the bowl stands on the counter
            if (station.equals("mixing_bowl")) {
                registry.configure(id(station), config -> config.addWorkstations(EntryStacks.of(block("counter"))));
            }
        }
    }

    @Override
    public void registerDisplays(DisplayRegistry registry) {
        for (Meal.Vessel vessel : Meal.Vessel.values()) {
            ItemComparatorRegistry.getInstance().register(
                    (context, stack) -> java.util.Objects.hashCode(stack.get(KitchenContent.MEAL.get())),
                    BuiltInRegistries.ITEM.getValue(Pages.category(vessel.item)));
        }
        Pages.pages().forEach(page -> registry.add(new PageDisplay(page)));
        // looking up any composed meal shows what went into that one
        registry.registerDisplayGenerator(id("assembly"), new DynamicDisplayGenerator<PageDisplay>() {
            @Override
            public java.util.Optional<java.util.List<PageDisplay>> getRecipeFor(EntryStack<?> entry) {
                return entry.getValue() instanceof ItemStack stack && stack.has(KitchenContent.MEAL.get()) && !Pages.shown(stack)
                        ? java.util.Optional.of(java.util.List.of(new PageDisplay(Pages.meal(stack)))) : java.util.Optional.empty();
            }
        });
    }

    @Override
    public void registerEntries(EntryRegistry registry) {
        for (ItemStack hidden : Pages.hidden()) {
            registry.removeEntryIf(entry -> entry.getValue() instanceof ItemStack stack && stack.is(hidden.getItem()));
        }
    }

    /** One recipe as REI sees it. */
    static final class PageDisplay extends BasicDisplay {
        /** These displays never travel, so the serializer only exists because REI asks every display for one. */
        private static final DisplaySerializer<PageDisplay> SERIALIZER = DisplaySerializer.of(
                MapCodec.unit(() -> {
                    throw new UnsupportedOperationException("client-side only");
                }),
                StreamCodec.of((buf, display) -> {
                    throw new UnsupportedOperationException("client-side only");
                }, buf -> {
                    throw new UnsupportedOperationException("client-side only");
                }),
                false);

        final Pages.Page page;

        PageDisplay(Pages.Page page) {
            super(inputs(page), List.of(EntryIngredients.of(page.output())), Optional.of(page.id()));
            this.page = page;
        }

        /** The tool first, then the ingredients. */
        private static List<EntryIngredient> inputs(Pages.Page page) {
            List<EntryIngredient> inputs = new ArrayList<>();
            inputs.add(page.tool().isEmpty() ? EntryIngredient.empty() : EntryIngredients.of(page.tool()));
            page.inputs().forEach(input -> inputs.add(EntryIngredients.ofItemStacks(input)));
            return inputs;
        }

        @Override
        public CategoryIdentifier<?> getCategoryIdentifier() {
            return id(page.station());
        }

        @Override
        public DisplaySerializer<? extends PageDisplay> getSerializer() {
            return SERIALIZER;
        }
    }

    private static final class Category implements DisplayCategory<PageDisplay> {
        private final String station;

        Category(String station) {
            this.station = station;
        }

        @Override
        public CategoryIdentifier<? extends PageDisplay> getCategoryIdentifier() {
            return id(station);
        }

        @Override
        public Component getTitle() {
            return Pages.title(station);
        }

        @Override
        public Renderer getIcon() {
            return EntryStacks.of(block(station));
        }

        @Override
        public int getDisplayHeight() {
            return Pages.HEIGHT + 8;
        }

        @Override
        public int getDisplayWidth(PageDisplay display) {
            return Pages.WIDTH + 8;
        }

        @Override
        public List<Widget> setupDisplay(PageDisplay display, Rectangle bounds) {
            List<Widget> widgets = new ArrayList<>();
            widgets.add(Widgets.createRecipeBase(bounds));
            int ox = bounds.x + 4;
            int oy = bounds.y + 4;
            List<EntryIngredient> inputs = display.getInputEntries();
            for (int i = 0; i < inputs.size(); i++) {
                int x = i == 0 ? 3 : 23 + (i - 1) % 3 * Pages.SLOT;
                int y = i == 0 ? 3 : 3 + (i - 1) / 3 * Pages.SLOT;
                widgets.add(Widgets.createSlot(new Point(ox + x, oy + y)).entries(inputs.get(i)).markInput());
            }
            widgets.add(Widgets.createArrow(new Point(ox + 84, oy + Pages.OUTPUT_Y)));
            widgets.add(Widgets.createSlot(new Point(ox + Pages.OUTPUT_X + 1, oy + Pages.OUTPUT_Y + 1))
                    .entries(display.getOutputEntries().get(0)).markOutput());
            widgets.add(Widgets.createLabel(new Point(ox + 22, oy + 40), Pages.timeLine(display.page)).leftAligned().noShadow());
            return widgets;
        }
    }
}
