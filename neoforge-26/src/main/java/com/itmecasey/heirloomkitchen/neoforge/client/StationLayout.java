package com.itmecasey.heirloomkitchen.neoforge.client;

import com.itmecasey.heirloomkitchen.neoforge.KitchenBlockEntity;
import com.itmecasey.heirloomkitchen.neoforge.Station;
import net.minecraft.world.item.ItemStack;

/**
 * Where each open station shows what it holds. Places are in the block model's own units for a block facing north, so
 * they read against art/scripts/blocks.py; a two-block station runs on past 16. A closed station (the barrel, the ice
 * box) has no places.
 */
final class StationLayout {
    private StationLayout() {
    }

    /** Takes one stack to draw: its surface point, its width, whether it stands up, and whether to pile it by count. */
    interface Sink {
        void show(ItemStack stack, float x, float y, float z, float size, boolean standing, boolean piled);
    }

    static void lay(KitchenBlockEntity block, Sink sink) {
        switch (block.station()) {
            case COUNTER -> counter(block, sink);
            case STOVE -> stove(block, sink);
            case OVEN -> oven(block, sink);
            case GRILL -> grill(block, sink);
            case SMOKER -> smoker(block, sink);
            case STILL -> still(block, sink);
            case RACK -> rack(block, sink);
            case LARDER -> larder(block, sink);
            case FEAST_TABLE -> feast(block, sink);
            default -> {
            }
        }
    }

    private static ItemStack input(KitchenBlockEntity block, int i) {
        return block.getItem(KitchenBlockEntity.INPUT + i);
    }

    private static boolean prepping(KitchenBlockEntity block) {
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            if (!input(block, i).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /** The result slot, with the lots waiting behind it counted into its pile. */
    private static void result(KitchenBlockEntity block, Sink sink, float x, float y, float z, float size, boolean standing) {
        ItemStack out = block.getItem(KitchenBlockEntity.OUTPUT);
        sink.show(out, x, y, z, size, standing, true);
        // the next lots peek out beside it
        for (int i = 0; i < Math.min(2, block.waiting()); i++) {
            sink.show(block.waiting(i), x + (i == 0 ? size * 0.3F : -size * 0.3F), y + 0.1F * (i + 1), z + size * 0.2F,
                    size * 0.65F, standing, false);
        }
    }

    private static void leftover(KitchenBlockEntity block, Sink sink, float x, float y, float z, float size) {
        sink.show(block.getItem(KitchenBlockEntity.LEFTOVER), x, y, z, size, false, true);
    }

    private static void tool(KitchenBlockEntity block, Sink sink, float x, float y, float z, float size) {
        sink.show(block.getItem(KitchenBlockEntity.TOOL), x, y, z, size, true, false);
    }

    private static void counter(KitchenBlockEntity block, Sink sink) {
        String standing = StationRenderer.standingTool(block);
        if (standing.isEmpty()) {
            for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
                sink.show(input(block, i), 3.3F + i % 3 * 4.7F, 15.0F, 3.2F + i / 3 * 4.6F, 3.8F, false, true);
            }
            result(block, sink, 3.3F, 15.0F, 12.8F, 4.6F, false);
            leftover(block, sink, 12.7F, 15.0F, 12.8F, 3.8F);
            return;
        }
        // on the counter's corners, clear of the tool
        result(block, sink, 2.4F, 15.0F, 2.3F, 3.6F, false);
        leftover(block, sink, 13.6F, 15.0F, 2.3F, 3.2F);
        // inside the open tool; the churn has a lid
        float[][] ring = {{6.8F, 6.8F}, {9.2F, 7.0F}, {8.0F, 9.4F}, {6.6F, 8.8F}, {9.3F, 9.0F}, {8.0F, 6.6F}};
        float[][] left = {{6.8F, 7.2F}, {6.8F, 8.8F}, {7.8F, 6.8F}, {7.8F, 9.2F}, {6.4F, 8.0F}, {7.4F, 8.0F}};
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            ItemStack stack = input(block, i);
            switch (standing) {
                case "mixing_bowl" -> sink.show(stack, ring[i][0], 17.4F + i * 0.45F, ring[i][1], 3.8F, false, false);
                case "mortar_and_pestle" -> sink.show(stack, left[i][0], 18.4F + i * 0.3F, left[i][1], 3.0F, false, false);
                case "cheese_press" -> sink.show(stack, 8.0F + (i % 3 - 1) * 0.6F, 16.55F + i * 0.45F, 8.0F + (i / 3) * 0.6F, 6.0F, false, false);
                default -> {
                }
            }
        }
    }

    private static void stove(KitchenBlockEntity block, Sink sink) {
        // cooking on the left burner, the pot or kettle on the right one
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            sink.show(input(block, i), 4.5F + (i % 2 == 0 ? -1.0F : 1.0F), 15.05F + i * 0.35F, 6.0F + (i / 2 - 1) * 1.1F, 3.4F, false, false);
        }
        tool(block, sink, 11.5F, 14.8F, 6.0F, 6.0F);
        result(block, sink, 4.5F, 14.0F, 12.0F, 5.0F, false);
        leftover(block, sink, 8.5F, 14.0F, 1.8F, 3.0F);
    }

    private static void oven(KitchenBlockEntity block, Sink sink) {
        // two rows on the floor of the oven, seen through the mouth, the fire behind them
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            sink.show(input(block, i), 6.0F + i % 3 * 2.0F + (i / 3) * 0.6F, 5.0F, 8.4F - (i / 3) * 3.0F, 2.8F, true, true);
        }
        result(block, sink, 8.8F, 5.0F, 2.4F, 4.2F, true);
        tool(block, sink, 6.0F, 5.0F, 2.4F, 3.0F);
        sink.show(block.getItem(KitchenBlockEntity.FUEL), 10.6F, 5.0F, 10.4F, 2.4F, true, false);
        leftover(block, sink, 5.2F, 5.0F, 10.4F, 2.4F);
    }

    private static void grill(KitchenBlockEntity block, Sink sink) {
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            sink.show(input(block, i), 4.8F + i % 3 * 3.2F, 9.6F, 3.4F + i / 3 * 3.4F, 2.8F, false, true);
        }
        result(block, sink, 6.0F, 9.6F, 10.4F, 3.6F, false);
        leftover(block, sink, 10.4F, 9.6F, 10.4F, 3.0F);
        tool(block, sink, 8.0F, 11.0F, 14.2F, 4.0F);
        // among the coals, under the bars
        sink.show(block.getItem(KitchenBlockEntity.FUEL), 8.0F, 4.0F, 6.0F, 5.0F, false, true);
    }

    private static void smoker(KitchenBlockEntity block, Sink sink) {
        // three hang from the rail, three more lie on the grate below them
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            if (i < 3) {
                sink.show(input(block, i), 5.2F + i * 2.8F, 17.2F, 6.8F, 4.6F, true, true);
            } else {
                sink.show(input(block, i), 4.8F + (i - 3) * 3.2F, 9.6F, 10.0F, 2.8F, false, true);
            }
        }
        result(block, sink, 6.0F, 9.6F, 5.2F, 4.0F, false);
        leftover(block, sink, 10.6F, 9.6F, 5.2F, 3.0F);
        tool(block, sink, 8.0F, 9.6F, 11.8F, 3.6F);
        sink.show(block.getItem(KitchenBlockEntity.FUEL), 8.0F, 4.1F, 3.4F, 3.4F, true, true);
    }

    /** The pot is sealed; what has run off into the glass jar shows. */
    private static void still(KitchenBlockEntity block, Sink sink) {
        sink.show(block.getItem(KitchenBlockEntity.OUTPUT), 13.0F, 0.45F, 2.5F, 2.7F, true, true);
        for (int i = 0; i < Math.min(2, block.waiting()); i++) {
            sink.show(block.waiting(i), 12.6F + i * 0.8F, 0.4F, 1.8F + i * 1.5F, 1.6F, true, false);
        }
    }

    /** All five shelves, three across and two deep: storage on the top one and the two lowest, what ages in the middle, what is done above it. */
    private static void rack(KitchenBlockEntity block, Sink sink) {
        for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
            shelf(sink, input(block, i), 13.8F, i);
        }
        shelf(sink, block.getItem(KitchenBlockEntity.OUTPUT), 19.8F, 0);
        // the last place on that shelf is for returned containers
        for (int i = 0; i < Math.min(4, block.waiting()); i++) {
            shelf(sink, block.waiting(i), 19.8F, i + 1);
        }
        shelf(sink, block.getItem(KitchenBlockEntity.LEFTOVER), 19.8F, 5);
        // the front of each storage shelf fills before the back of any
        float[] shelves = {25.8F, 7.8F, 1.8F};
        for (int i = 0; i < Station.RACK.storage; i++) {
            shelf(sink, block.getItem(KitchenBlockEntity.STORAGE + i), shelves[i / 3 % 3], i % 3 + i / 9 * 3);
        }
    }

    /** One of a shelf's six places, the front three first. */
    private static void shelf(Sink sink, ItemStack stack, float y, int place) {
        sink.show(stack, 3.8F + place % 3 * 4.2F, y, place < 3 ? 4.0F : 10.6F, 4.4F, true, true);
    }

    /** Behind the wire mesh: the top shelves, filled from the first slots. */
    private static void larder(KitchenBlockEntity block, Sink sink) {
        float[] across = {4.3F, 6.3F, 9.7F, 11.7F};
        int shown = 0;
        for (int i = 0; i < Station.LARDER.storage && shown < 12; i++) {
            ItemStack stack = block.getItem(KitchenBlockEntity.STORAGE + i);
            if (!stack.isEmpty()) {
                sink.show(stack, across[shown % 4], 25.6F - shown / 4 * 5.0F - (shown / 8), 4.2F, 3.4F, true, true);
                shown++;
            }
        }
    }

    private static void feast(KitchenBlockEntity block, Sink sink) {
        if (block.servings() > 0) {
            sink.show(block.served(), 8.0F, 13.7F, 8.0F, 7.0F, true, false);
            // one portion round the table for each serving left, as many as there is room for
            float[][] places = {{2.6F, 3.2F}, {13.4F, 8.0F}, {2.6F, 8.0F}, {13.4F, 3.2F}, {8.0F, 2.4F}, {13.4F, 12.8F}, {8.0F, 13.6F},
                {4.6F, 13.6F}};
            for (int i = 0; i < Math.min(places.length, block.servings()); i++) {
                sink.show(block.served(), places[i][0], 13.2F, places[i][1], 3.0F, false, false);
            }
            return;
        }
        if (prepping(block)) {
            for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
                sink.show(input(block, i), 4.0F + i % 3 * 4.0F, 13.2F, 4.0F + i / 3 * 4.0F, 3.2F, false, true);
            }
        }
        result(block, sink, 8.0F, 13.2F, 13.0F, 4.6F, false);
        leftover(block, sink, 13.4F, 13.2F, 8.0F, 3.4F);
        tool(block, sink, 2.8F, 13.2F, 5.0F, 5.0F);
    }
}
