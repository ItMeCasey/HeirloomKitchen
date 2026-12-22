package com.itmecasey.heirloomkitchen.neoforge;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/** Draws the food's icon lying on the block, parted where it has been chopped. The knife is the player's own. */
public final class ButcherRenderer implements BlockEntityRenderer<ButcherBlockEntity, ButcherRenderer.State> {
    private static final float TOP = 14.0F / 16.0F + 0.005F;
    private static final float SIZE = 0.72F;
    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        TextureAtlasSprite sprite;
        /** The food as a model, for foods that are blocks; null when its flat icon is drawn. */
        ItemStackRenderState solid;
        int chops;
        int needed;
    }

    private final ItemModelResolver items;

    public ButcherRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(ButcherBlockEntity block, State state, float partialTicks, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(block, state, partialTicks, camera, breaking);
        state.facing = block.side();
        state.chops = block.chops();
        state.needed = block.needed();
        state.sprite = null;
        state.solid = null;
        ItemStack food = block.food();
        if (!food.isEmpty()) {
            // sliced food lies there parted, drawn from the whole food's icon
            boolean sliced = Sliced.source(food) != null;
            if (sliced) {
                state.needed = 4;
                state.chops = 4;
            }
            ItemStack whole = Sliced.whole(food);
            ItemStackRenderState look = new ItemStackRenderState();
            items.updateForTopItem(look, food, ItemDisplayContext.NONE, block.getLevel(), null, 0);
            if (look.usesBlockLight()) {
                state.solid = look;
            }
            state.sprite = icon(whole, block.getLevel());
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.sprite == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, TOP, 0.5F);
        pose.rotateDegrees(Axis.YP, -state.facing.toYRot());
        // one strip per chop still to come, plus one; each chop so far has opened one gap
        int strips = state.needed + 1;
        TextureAtlasSprite sprite = state.sprite;
        int light = state.lightCoords;
        int cut = state.chops;
        if (state.solid != null) {
            pose.pushPose();
            pose.translate(0.0F, 0.3F, 0.0F);
            pose.scale(0.6F, 0.6F, 0.6F);
            state.solid.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        } else {
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(sprite.atlasLocation()), (at, buffer) -> {
            float gap = 0.035F;
            for (int i = 0; i < strips; i++) {
                float from = (float) i / strips;
                float to = (float) (i + 1) / strips;
                float shift = (Math.min(i, cut) - cut / 2.0F) * gap;
                float x0 = (from - 0.5F) * SIZE + shift;
                float x1 = (to - 0.5F) * SIZE + shift;
                float z = SIZE / 2.0F;
                float y = (i % 2) * 0.001F;
                vertex(buffer, at, x0, y, -z, sprite.getU(from), sprite.getV(0.0F), light);
                vertex(buffer, at, x0, y, z, sprite.getU(from), sprite.getV(1.0F), light);
                vertex(buffer, at, x1, y, z, sprite.getU(to), sprite.getV(1.0F), light);
                vertex(buffer, at, x1, y, -z, sprite.getU(to), sprite.getV(0.0F), light);
            }
            });
        }
        pose.popPose();
    }

    private TextureAtlasSprite icon(ItemStack stack, net.minecraft.world.level.Level level) {
        ItemStackRenderState state = new ItemStackRenderState();
        items.updateForTopItem(state, stack, ItemDisplayContext.GUI, level, null, 0);
        Material.Baked material = state.pickParticleMaterial(level.getRandom());
        return material == null ? null : material.sprite();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose at, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(at, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0.0F, 1.0F, 0.0F);
    }
}
