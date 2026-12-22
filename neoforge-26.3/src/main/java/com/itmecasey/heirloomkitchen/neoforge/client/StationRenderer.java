package com.itmecasey.heirloomkitchen.neoforge.client;

import com.itmecasey.heirloomkitchen.neoforge.CounterToolBlock;
import com.itmecasey.heirloomkitchen.neoforge.KitchenBlockEntity;
import com.itmecasey.heirloomkitchen.neoforge.Station;
import com.itmecasey.heirloomkitchen.neoforge.StationBlock;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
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

/** The tool lying on the kitchen counter and working, the whisk in the mixing bowl, and the jars on the spice rack. */
public final class StationRenderer implements BlockEntityRenderer<KitchenBlockEntity, StationRenderer.State> {
    private static final float STROKE_TICKS = 12.0F;

    public static final class State extends BlockEntityRenderState {
        Station station;
        Direction facing = Direction.NORTH;
        TextureAtlasSprite tool;
        String toolName = "";
        float stroke = -1.0F;
        final List<TextureAtlasSprite> jars = new ArrayList<>();
    }

    private final ItemModelResolver items;

    public StationRenderer(BlockEntityRendererProvider.Context context) {
        this.items = context.itemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(KitchenBlockEntity block, State state, float partialTicks, Vec3 camera,
            ModelFeatureRenderer.CrumblingOverlay breaking) {
        BlockEntityRenderer.super.extractRenderState(block, state, partialTicks, camera, breaking);
        state.station = block.station();
        state.facing = block.getBlockState().hasProperty(StationBlock.FACING)
                ? block.getBlockState().getValue(StationBlock.FACING) : Direction.NORTH;
        state.tool = null;
        state.toolName = "";
        state.stroke = -1.0F;
        state.jars.clear();
        if (state.station == Station.COUNTER) {
            ItemStack tool = block.tool();
            if (!tool.isEmpty()) {
                // a bowl, churn or press is a block of its own
                state.tool = net.minecraft.world.level.block.Block.byItem(tool.getItem()) instanceof CounterToolBlock
                        ? null : icon(tool, block);
                state.toolName = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath();
            }
            float age = block.getLevel().getGameTime() - block.lastStroke() + partialTicks;
            if (block.lastStroke() > 0 && age >= 0 && age < STROKE_TICKS) {
                state.stroke = age / STROKE_TICKS;
            }
        } else if (state.station == Station.SPICE_RACK) {
            for (int i = 0; i < state.station.storage; i++) {
                ItemStack jar = block.getItem(KitchenBlockEntity.STORAGE + i);
                state.jars.add(jar.isEmpty() ? null : icon(jar, block));
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean whisking = state.toolName.equals("mixing_bowl") && state.stroke >= 0;
        if (state.tool == null && state.jars.isEmpty() && !whisking) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.rotateDegrees(Axis.YP, -state.facing.toYRot());
        if (state.tool != null) {
            // the tool stands on the counter top; a stroke presses it down
            float dip = state.stroke >= 0 ? (float) Math.sin(state.stroke * Math.PI) * 0.12F : 0.0F;
            standing(state, pose, collector, state.tool, 0.0F, 0.94F - dip, 0.0F, 0.6F, state.toolName.equals("whisk"));
        }
        if (whisking) {
            double turn = state.stroke * Math.PI * 4;
            TextureAtlasSprite whisk = icon(new ItemStack(com.itmecasey.heirloomkitchen.neoforge.Content.item("whisk")), null);
            standing(state, pose, collector, whisk, (float) Math.cos(turn) * 0.1F, 1.08F, (float) Math.sin(turn) * 0.1F, 0.5F, true);
        }
        // three shelves of three jars on the front of the rack
        for (int i = 0; i < state.jars.size(); i++) {
            TextureAtlasSprite jar = state.jars.get(i);
            if (jar != null) {
                // shelf tops are at 11.3, 6.3 and 1.3 pixels; the rack hangs on the back of its block
                standing(state, pose, collector, jar, (i % 3 - 1) * 0.27F, (11.3F - i / 3 * 5.0F) / 16.0F - 0.02F, -0.3125F, 0.26F, false);
            }
        }
        pose.popPose();
    }

    private static void standing(State state, PoseStack pose, SubmitNodeCollector collector, TextureAtlasSprite sprite, float x,
            float bottom, float z, float size, boolean turned) {
        if (sprite == null) {
            return;
        }
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutoutCull(sprite.atlasLocation()), (at, buffer) -> {
            float half = size / 2;
            // both sides, so it shows from anywhere, each culled from behind: two faces in one place that were both drawn
            // would flicker between lit and shaded
            quad(buffer, at, x - half, x + half, bottom, bottom + size, z, sprite, light, false, turned);
            quad(buffer, at, x - half, x + half, bottom, bottom + size, z, sprite, light, true, turned);
        });
    }

    private static void quad(VertexConsumer buffer, PoseStack.Pose at, float x0, float x1, float y0, float y1, float z,
            TextureAtlasSprite sprite, int light, boolean back, boolean turned) {
        float[][] corners = {{x0, y1, 0, 0}, {x0, y0, 0, 1}, {x1, y0, 1, 1}, {x1, y1, 1, 0}};
        for (int i = 0; i < 4; i++) {
            float[] c = corners[back ? 3 - i : i];
            buffer.addVertex(at, c[0], c[1], z).setColor(255, 255, 255, 255).setUv(sprite.getU(turned ? 1 - c[2] : c[2]), sprite.getV(turned ? 1 - c[3] : c[3]))
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(at, 0.0F, 1.0F, 0.0F);
        }
    }

    private TextureAtlasSprite icon(ItemStack stack, KitchenBlockEntity block) {
        var level = block == null ? net.minecraft.client.Minecraft.getInstance().level : block.getLevel();
        ItemStackRenderState state = new ItemStackRenderState();
        items.updateForTopItem(state, stack, ItemDisplayContext.GUI, level, null, 0);
        Material.Baked material = state.pickParticleMaterial(level.getRandom());
        return material == null ? null : material.sprite();
    }
}
