package com.itmecasey.heirloomkitchen.mixin;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.MealItemModel;
import com.itmecasey.heirloomkitchen.client.SlicedItemModel;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds our two item model types. */
@Mixin(ItemModels.class)
public abstract class ItemModelsMixin {
    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void heirloomkitchen$models(WritableRegistry<MapCodec<? extends ItemModel.Unbaked>> registry, CallbackInfo callback) {
        Registry.register(registry, Identifier.fromNamespaceAndPath(ModInfo.ID, "meal"), MealItemModel.Unbaked.CODEC);
        Registry.register(registry, Identifier.fromNamespaceAndPath(ModInfo.ID, "sliced"), SlicedItemModel.Unbaked.CODEC);
    }
}
