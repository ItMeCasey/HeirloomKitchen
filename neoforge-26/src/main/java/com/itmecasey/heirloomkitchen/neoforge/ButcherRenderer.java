package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.version.Mc;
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

/**
 * Draws what lies on the block, parted where it has been chopped: one food large, or each of the foods laid together. The
 * knife is the player's own.
 */
public final class ButcherRenderer implements BlockEntityRenderer<ButcherBlockEntity, ButcherRenderer.State> {
    private static final float TOP = 14.0F / 16.0F + 0.005F;
    private static final float SIZE = 0.72F;
    private static final float SHARED = 0.27F;

    /** One food on the block: its icon, or its model for foods that are blocks, and where it lies. */
    private record Laid(TextureAtlasSprite sprite, ItemStackRenderState solid, float x, float z, float size) {
    }

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        final java.util.List<Laid> laid = new java.util.ArrayList<>();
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
        state.laid.clear();
        ItemStack food = block.food();
        if (food.isEmpty()) {
            return;
        }
        // sliced food lies there parted, drawn from the whole food's icon
        if (Sliced.source(food) != null) {
            state.needed = 4;
            state.chops = 4;
        }
        int count = 1 + block.extras().size();
        for (int i = 0; i < count; i++) {
            ItemStack stack = i == 0 ? food : block.extras().get(i - 1);
            ItemStackRenderState look = new ItemStackRenderState();
            items.updateForTopItem(look, stack, ItemDisplayContext.NONE, block.getLevel(), null, 0);
            ItemStackRenderState solid = look.usesBlockLight() ? look : null;
            // alone in the middle; together in two rows of three
            float x = count == 1 ? 0.0F : (i % 3 - 1) * 0.31F;
            float z = count == 1 ? 0.0F : count <= 3 ? 0.0F : (i / 3 - 0.5F) * 0.34F;
            state.laid.add(new Laid(icon(Sliced.whole(stack), block.getLevel()), solid, x, z, count == 1 ? SIZE : SHARED));
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.laid.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, TOP, 0.5F);
        Mc.rotate(pose, Axis.YP, -state.facing.toYRot());
        // one strip per chop still to come, plus one; each chop so far has opened one gap
        int strips = state.needed + 1;
        int light = state.lightCoords;
        int cut = state.chops;
        for (Laid laid : state.laid) {
            float part = laid.size() / SIZE;
            pose.pushPose();
            pose.translate(laid.x(), 0.0F, laid.z());
            if (laid.solid() != null) {
                pose.translate(0.0F, 0.3F * part, 0.0F);
                pose.scale(0.6F * part, 0.6F * part, 0.6F * part);
                laid.solid().submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            } else if (laid.sprite() != null) {
                TextureAtlasSprite sprite = laid.sprite();
                float size = laid.size();
                collector.submitCustomGeometry(pose, RenderTypes.entityCutout(sprite.atlasLocation()), (at, buffer) -> {
                    float gap = 0.035F * part;
                    for (int i = 0; i < strips; i++) {
                        float from = (float) i / strips;
                        float to = (float) (i + 1) / strips;
                        float shift = (Math.min(i, cut) - cut / 2.0F) * gap;
                        float x0 = (from - 0.5F) * size + shift;
                        float x1 = (to - 0.5F) * size + shift;
                        float z = size / 2.0F;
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
