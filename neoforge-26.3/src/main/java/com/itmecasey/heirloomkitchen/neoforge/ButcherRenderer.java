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
    private static final float SIZE = 0.72F;
    private static final float STROKE_TICKS = 7.0F;
    private static final float KNIFE = 0.75F;
    /** How high the knife's icon center sits when the cutting edge, about 0.18 of its size below it, meets the food. */
    private static final float EDGE = KNIFE * 0.177F;

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        TextureAtlasSprite sprite;
        int chops;
        int needed;
        float stroke = -1.0F;
        TextureAtlasSprite knife;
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
        state.knife = null;
        if (!block.food().isEmpty()) {
            state.sprite = icon(block.food(), block.getLevel());
        }
        float age = block.getLevel().getGameTime() - block.lastChop() + partialTicks;
        if (block.lastChop() > 0 && age >= 0 && age < STROKE_TICKS) {
            state.stroke = age / STROKE_TICKS;
            if (knife.isEmpty()) {
                knife = new ItemStack(Content.item("knife"));
            }
            state.knife = icon(knife, block.getLevel());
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
        if (state.stroke >= 0 && state.knife != null) {
            knifeStroke(state, pose, collector, strips);
        }
        pose.popPose();
    }

    /**
     * The knife's icon stood upright along the cut. The icon runs from the handle at its bottom left to the tip at its top
     * right, so turning it 45 degrees lays the blade level with the rounded cutting edge underneath.
     */
    private static void knifeStroke(State state, PoseStack pose, SubmitNodeCollector collector, int strips) {
        TextureAtlasSprite sprite = state.knife;
        int light = state.lightCoords;
        // down fast, up slower
        float drop = state.stroke < 0.35F ? state.stroke / 0.35F : 1.0F - (state.stroke - 0.35F) / 0.65F;
        float x = state.needed == 0 ? 0.0F : ((float) state.chops / strips - 0.5F) * SIZE;
        float lift = 0.22F * (1.0F - drop);
        // the tip leads and the heel rocks down after it
        double rock = Math.toRadians(18.0F * (1.0F - drop));
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(sprite.atlasLocation()), (at, buffer) -> {
            float[][] corners = {{0.0F, 0.0F}, {0.0F, 1.0F}, {1.0F, 1.0F}, {1.0F, 0.0F}};
            for (float[] c : corners) {
                float right = c[0] - 0.5F;
                float up = 0.5F - c[1];
                float along = (right + up) * 0.7071F * KNIFE;
                float high = (up - right) * 0.7071F * KNIFE;
                float a = (float) (along * Math.cos(rock) + high * Math.sin(rock));
                float h = (float) (high * Math.cos(rock) - along * Math.sin(rock));
                // handle near the player's right hand, tip away: mostly along the cut, turned enough to see the blade
                vertex(buffer, at, x - 0.62F * a, EDGE + lift + h, -0.78F * a, sprite.getU(c[0]), sprite.getV(c[1]), light);
            }
        });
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
