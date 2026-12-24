package com.itmecasey.heirloomkitchen.mixin;

import com.itmecasey.heirloomkitchen.KitchenContent;
import com.itmecasey.heirloomkitchen.Sliced;
import com.itmecasey.heirloomkitchen.client.MealIcon;
import com.itmecasey.heirloomkitchen.client.SlicedIcon;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws composed meals and sliced food from the pieces they are made of. */
@Mixin(ItemRenderer.class)
public abstract class ItemRendererMixin {
    @Shadow
    @Final
    private ItemColors itemColors;

    @Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void heirloomkitchen$food(ItemStack stack, ItemDisplayContext context, boolean leftHand, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay, BakedModel model, CallbackInfo callback) {
        if (stack.isEmpty()) {
            return;
        }
        var meal = stack.get(KitchenContent.MEAL.get());
        if (meal != null) {
            MealIcon.draw(meal, context, leftHand, pose, buffers, light, overlay);
            callback.cancel();
        } else if (Sliced.source(stack) != null) {
            SlicedIcon.draw(Sliced.whole(stack), itemColors, context, leftHand, pose, buffers, light, overlay);
            callback.cancel();
        }
    }
}
