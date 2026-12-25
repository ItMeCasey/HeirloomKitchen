package com.itmecasey.heirloomkitchen.mixin;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.client.MealItemModel;
import com.itmecasey.heirloomkitchen.client.SlicedItemModel;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModels;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds our two item model types. */
@Mixin(ItemModels.class)
public abstract class ItemModelsMixin {
    @Shadow
    @Final
    private static ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ItemModel.Unbaked>> ID_MAPPER;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void heirloomkitchen$models(CallbackInfo callback) {
        ID_MAPPER.put(Identifier.fromNamespaceAndPath(ModInfo.ID, "meal"), MealItemModel.Unbaked.CODEC);
        ID_MAPPER.put(Identifier.fromNamespaceAndPath(ModInfo.ID, "sliced"), SlicedItemModel.Unbaked.CODEC);
    }
}
