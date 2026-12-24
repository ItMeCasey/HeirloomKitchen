package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.client.MealItemModel;
import com.itmecasey.heirloomkitchen.neoforge.client.SlicedItemModel;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.renderer.item.ItemModel;
import net.neoforged.bus.api.IEventBus;

/** Our two item model types. */
public final class ItemModelTypes {
    private ItemModelTypes() {
    }

    public static void register(IEventBus bus) {
        BarelyCoreRegistrations.<MapCodec<? extends ItemModel.Unbaked>, MapCodec<? extends ItemModel.Unbaked>>register(
                ModInfo.ID, ClientRegistries.ITEM_MODEL_TYPE, "meal", name -> MealItemModel.Unbaked.CODEC);
        BarelyCoreRegistrations.<MapCodec<? extends ItemModel.Unbaked>, MapCodec<? extends ItemModel.Unbaked>>register(
                ModInfo.ID, ClientRegistries.ITEM_MODEL_TYPE, "sliced", name -> SlicedItemModel.Unbaked.CODEC);
    }
}
