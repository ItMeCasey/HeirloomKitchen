package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.MealItemModel;
import com.itmecasey.heirloomkitchen.client.SlicedItemModel;
import com.itmecasey.heirloomkitchen.mixin.ItemModelsAccessor;
import net.minecraft.resources.Identifier;

/** Our two item model types. */
public final class ItemModelTypes {
    private ItemModelTypes() {
    }

    public static void register() {
        ItemModelsAccessor.types().put(Identifier.fromNamespaceAndPath(ModInfo.ID, "meal"), MealItemModel.Unbaked.CODEC);
        ItemModelsAccessor.types().put(Identifier.fromNamespaceAndPath(ModInfo.ID, "sliced"), SlicedItemModel.Unbaked.CODEC);
    }
}
