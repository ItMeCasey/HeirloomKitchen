package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.client.MealItemModel;
import com.itmecasey.heirloomkitchen.neoforge.client.SlicedItemModel;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;

/** Our two item model types. */
public final class ItemModelTypes {
    private ItemModelTypes() {
    }

    public static void register(IEventBus bus) {
        bus.addListener((RegisterItemModelsEvent event) -> {
            event.register(Identifier.fromNamespaceAndPath(ModInfo.ID, "meal"), MealItemModel.Unbaked.CODEC);
            event.register(Identifier.fromNamespaceAndPath(ModInfo.ID, "sliced"), SlicedItemModel.Unbaked.CODEC);
        });
    }
}
