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

/** Draws the food's icon lying on the block, parted where it has been chopped, and the knife coming down. */
public final class ButcherRenderer implements BlockEntityRenderer<ButcherBlockEntity, ButcherRenderer.State> {
    private static final float TOP = 14.0F / 16.0F + 0.005F;
    private static final float SIZE = 0.62F;
    private static final float STROKE_TICKS = 7.0F;

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        TextureAtlasSprite sprite;
        int chops;
        int needed;
        float stroke = -1.0F;
        final ItemStackRenderState knife = new ItemStackRenderState();
    }

    private final ItemModelResolver items;
    private ItemStack knife = ItemStack.EMPTY;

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
        state.facing = block.getBlockState().getValue(StationBlock.FACING);
        state.chops = block.chops();
        state.needed = block.needed();
        state.sprite = null;
        state.stroke = -1.0F;
        state.knife.clear();
        if (!block.food().isEmpty()) {
            ItemStackRenderState food = new ItemStackRenderState();
            items.updateForTopItem(food, block.food(), ItemDisplayContext.GUI, block.getLevel(), null, 0);
            Material.Baked material = food.pickParticleMaterial(block.getLevel().getRandom());
            state.sprite = material == null ? null : material.sprite();
        }
        float age = block.getLevel().getGameTime() - block.lastChop() + partialTicks;
        if (block.lastChop() > 0 && age >= 0 && age < STROKE_TICKS) {
            state.stroke = age / STROKE_TICKS;
            if (knife.isEmpty()) {
                knife = new ItemStack(Content.item("knife"));
            }
            items.updateForTopItem(state.knife, knife, ItemDisplayContext.FIXED, block.getLevel(), null, 1);
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.sprite == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, TOP, 0.5F);
        pose.rotateDegrees(Axis.YP, -state.facing.getOpposite().toYRot());
        // one strip per chop still to come, plus one; each chop so far has opened one gap
        int strips = state.needed + 1;
        TextureAtlasSprite sprite = state.sprite;
        int light = state.lightCoords;
        int cut = state.chops;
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
        if (state.stroke >= 0 && !state.knife.isEmpty()) {
            // down fast, up slower, at the newest cut
            float drop = state.stroke < 0.35F ? state.stroke / 0.35F : 1.0F - (state.stroke - 0.35F) / 0.65F;
            int done = state.needed == 0 ? 2 : state.chops;
            float x = ((float) done / Math.max(strips, 4) - 0.4F) * SIZE;
            pose.pushPose();
            pose.translate(x, 0.45F - 0.3F * drop, 0.0F);
            pose.rotateDegrees(Axis.YP, 90.0F);
            pose.rotateDegrees(Axis.ZP, -45.0F);
            pose.scale(0.55F, 0.55F, 0.55F);
            state.knife.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        pose.popPose();
    }

    private static void vertex(VertexConsumer buffer, PoseStack.Pose at, float x, float y, float z, float u, float v, int light) {
        buffer.addVertex(at, x, y, z).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0.0F, 1.0F, 0.0F);
    }
}
