package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.version.Mc;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what lies on the block, parted where it has been chopped: one food large, or each of the foods laid together. The
 * knife is the player's own.
 */
public final class ButcherRenderer implements BlockEntityRenderer<ButcherBlockEntity> {
    private static final float TOP = 14.0F / 16.0F + 0.005F;
    private static final float SIZE = 0.72F;
    private static final float SHARED = 0.27F;

    /** One food on the block: its icon, or its model for foods that are blocks, and where it lies. */
    private record Laid(ItemStack stack, TextureAtlasSprite sprite, BakedModel solid, float x, float z, float size) {
    }

    private final ItemRenderer items;

    public ButcherRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.getItemRenderer();
    }

    @Override
    public void render(ButcherBlockEntity block, float partialTicks, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        ItemStack food = block.food();
        if (food.isEmpty()) {
            return;
        }
        int cut = block.chops();
        int needed = block.needed();
        // sliced food lies there parted, drawn from the whole food's icon
        if (Sliced.source(food) != null) {
            needed = 4;
            cut = 4;
        }
        java.util.List<Laid> parts = new java.util.ArrayList<>();
        int count = 1 + block.extras().size();
        for (int i = 0; i < count; i++) {
            ItemStack stack = i == 0 ? food : block.extras().get(i - 1);
            BakedModel look = items.getModel(stack, block.getLevel(), null, 0);
            // alone in the middle; together in two rows of three
            float x = count == 1 ? 0.0F : (i % 3 - 1) * 0.31F;
            float z = count == 1 ? 0.0F : count <= 3 ? 0.0F : (i / 3 - 0.5F) * 0.34F;
            ItemStack whole = Sliced.whole(stack);
            parts.add(new Laid(stack, items.getModel(whole, block.getLevel(), null, 0).getParticleIcon(),
                    look.isGui3d() ? look : null, x, z, count == 1 ? SIZE : SHARED));
        }
        pose.pushPose();
        pose.translate(0.5F, TOP, 0.5F);
        Mc.rotate(pose, Axis.YP, -block.side().toYRot());
        // one strip per chop still to come, plus one; each chop so far has opened one gap
        int strips = needed + 1;
        for (Laid laid : parts) {
            float part = laid.size() / SIZE;
            pose.pushPose();
            pose.translate(laid.x(), 0.0F, laid.z());
            if (laid.solid() != null) {
                pose.translate(0.0F, 0.3F * part, 0.0F);
                pose.scale(0.6F * part, 0.6F * part, 0.6F * part);
                items.render(laid.stack(), ItemDisplayContext.NONE, false, pose, buffers, light, OverlayTexture.NO_OVERLAY, laid.solid());
            } else if (laid.sprite() != null) {
                TextureAtlasSprite sprite = laid.sprite();
                float size = laid.size();
                VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutoutNoCull(sprite.atlasLocation()));
                PoseStack.Pose at = pose.last();
                    float gap = 0.035F * part;
                    for (int i = 0; i < strips; i++) {
                        float from = (float) i / strips;
                        float to = (float) (i + 1) / strips;
                        float shift = (Math.min(i, cut) - cut / 2.0F) * gap;
                        float x0 = (from - 0.5F) * size + shift;
                        float x1 = (to - 0.5F) * size + shift;
                        float z = size / 2.0F;
                        float y = (i % 2) * 0.001F;
                        vertex(buffer, at, x0, y, -z, sprite.getU(16 * (from)), sprite.getV(16 * (0.0F)), light);
                        vertex(buffer, at, x0, y, z, sprite.getU(16 * (from)), sprite.getV(16 * (1.0F)), light);
                        vertex(buffer, at, x1, y, z, sprite.getU(16 * (to)), sprite.getV(16 * (1.0F)), light);
                        vertex(buffer, at, x1, y, -z, sprite.getU(16 * (to)), sprite.getV(16 * (0.0F)), light);
                    }
            }
            pose.popPose();
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose at, float x, float y, float z, float u, float v, int light) {
        buffer.vertex(at.pose(), x, y, z).color(255, 255, 255, 255).uv(u, v)
                .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light).normal(at.normal(), 0.0F, 1.0F, 0.0F).endVertex();
    }
}
