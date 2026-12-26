package com.itmecasey.heirloomkitchen.client;

import com.itmecasey.heirloomkitchen.version.Mc;
import com.itmecasey.heirloomkitchen.CounterToolBlock;
import com.itmecasey.heirloomkitchen.KitchenBlockEntity;
import com.itmecasey.heirloomkitchen.Station;
import com.itmecasey.heirloomkitchen.StationBlock;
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
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * What an open station holds, drawn as the items themselves (places in {@link StationLayout}), and the tool working on the
 * kitchen counter, the whisk in the mixing bowl and the jars on the spice rack.
 */
public final class StationRenderer implements BlockEntityRenderer<KitchenBlockEntity, StationRenderer.State> {
    private static final float STROKE_TICKS = 12.0F;
    /** The most items drawn for one station, piles included. */
    private static final int LIMIT = 72;

    /** One item to draw, placed in the block's own space after it has been turned to face the player. */
    private record Shown(ItemStackRenderState look, float x, float y, float z, float scale, boolean flat) {
    }

    public static final class State extends BlockEntityRenderState {
        Station station;
        Direction facing = Direction.NORTH;
        TextureAtlasSprite tool;
        TextureAtlasSprite whisk;
        String toolName = "";
        float stroke = -1.0F;
        float toolBack;
        final List<TextureAtlasSprite> jars = new ArrayList<>();
        final List<Shown> contents = new ArrayList<>();
        int contentLight;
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
        state.whisk = null;
        state.toolName = "";
        state.stroke = -1.0F;
        state.toolBack = 0.0F;
        state.jars.clear();
        state.contents.clear();
        contents(block, state);
        if (state.station == Station.COUNTER) {
            ItemStack tool = block.getItem(KitchenBlockEntity.TOOL);
            if (!tool.isEmpty()) {
                state.tool = icon(tool, block);
                state.toolName = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(tool.getItem()).getPath();
                // further back when food lies in front of it
                for (int i = 0; i < KitchenBlockEntity.INPUTS; i++) {
                    if (!block.getItem(KitchenBlockEntity.INPUT + i).isEmpty()) {
                        state.toolBack = -0.3F;
                    }
                }
            } else {
                // a bowl, churn or press is a block of its own
                state.toolName = standingTool(block);
            }
            float age = block.getLevel().getGameTime() - block.lastStroke() + partialTicks;
            if (block.lastStroke() > 0 && age >= 0 && age < STROKE_TICKS) {
                state.stroke = age / STROKE_TICKS;
                if (state.toolName.equals("mixing_bowl")) {
                    state.whisk = icon(new ItemStack(com.itmecasey.heirloomkitchen.Content.item("whisk")), block);
                }
            }
        } else if (state.station == Station.SPICE_RACK) {
            for (int i = 0; i < state.station.storage; i++) {
                ItemStack jar = block.getItem(KitchenBlockEntity.STORAGE + i);
                state.jars.add(jar.isEmpty() ? null : icon(jar, block));
            }
        }
    }

    /** The name of the bowl, churn, press or mortar standing on this counter, or nothing. */
    static String standingTool(KitchenBlockEntity block) {
        var above = block.getLevel().getBlockState(block.getBlockPos().above()).getBlock();
        return above instanceof CounterToolBlock ? net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(above).getPath() : "";
    }

    private void contents(KitchenBlockEntity block, State state) {
        Direction facing = state.facing;
        // lit from where it is looked at: above an open top, in front of an open front
        BlockPos from = switch (state.station) {
            case OVEN, SMOKER, STILL, RACK, LARDER -> block.getBlockPos().relative(facing);
            default -> block.getBlockPos().above();
        };
        state.contentLight = Mc.light(block.getLevel(), from);
        int[] placed = {0};
        StationLayout.lay(block, (stack, x, y, z, size, standing, piled) -> {
            if (stack.isEmpty() || state.contents.size() >= LIMIT) {
                return;
            }
            ItemStackRenderState look = new ItemStackRenderState();
            items.updateForTopItem(look, stack, ItemDisplayContext.FIXED, block.getLevel(), null, 0);
            // a flat icon is a pixel thick; a block, such as a cheese wheel, is drawn as itself
            boolean solid = look.usesBlockLight();
            float scale = size / (solid ? 8.0F : 16.0F);
            boolean flat = !solid && !standing;
            float lift = flat ? scale / 32.0F : (float) -look.getModelBoundingBox().minY * scale;
            float thick = size / 256.0F;
            // a hair apart from place to place, so that two that meet never share a plane
            float hair = 0.0006F * placed[0]++;
            int copies = !piled ? 1 : stack.getCount() >= 8 ? 3 : stack.getCount() > 1 ? 2 : 1;
            for (int i = 0; i < copies && state.contents.size() < LIMIT; i++) {
                float aside = i * size / 160.0F;
                float up = y / 16.0F + lift + (flat ? i * (thick + 0.001F) + hair : solid ? i * scale / 4.0F : 0.0F);
                float back = standing && !solid ? i * (thick + 0.001F) + hair : aside;
                // the block is turned by its facing, which puts the model's north-west at +x, +z
                state.contents.add(new Shown(look, (8.0F - x) / 16.0F - aside, up, (8.0F - z) / 16.0F - back, scale, flat));
            }
        });
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        boolean whisking = state.toolName.equals("mixing_bowl") && state.stroke >= 0;
        if (state.tool == null && state.jars.isEmpty() && state.contents.isEmpty() && !whisking) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        Mc.rotate(pose, Axis.YP, -state.facing.toYRot());
        for (Shown shown : state.contents) {
            pose.pushPose();
            pose.translate(shown.x(), shown.y(), shown.z());
            if (shown.flat()) {
                Mc.rotate(pose, Axis.XP, -90.0F);
            }
            pose.scale(shown.scale(), shown.scale(), shown.scale());
            shown.look().submit(pose, collector, state.contentLight, OverlayTexture.NO_OVERLAY, 0);
            pose.popPose();
        }
        if (state.tool != null) {
            // the tool stands on the counter top; a stroke presses it down
            float dip = state.stroke >= 0 ? (float) Math.sin(state.stroke * Math.PI) * 0.12F : 0.0F;
            standing(state, pose, collector, state.tool, 0.0F, 0.94F - dip, state.toolBack, state.toolBack < 0 ? 0.45F : 0.6F,
                    state.toolName.equals("whisk"));
        }
        if (whisking) {
            double turn = state.stroke * Math.PI * 4;
            standing(state, pose, collector, state.whisk, (float) Math.cos(turn) * 0.1F, 1.08F, (float) Math.sin(turn) * 0.1F, 0.5F, true);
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

    /** The two-block stations draw into their upper half. */
    // NeoForge asks the renderer for this; the other loaders do not
    public AABB getRenderBoundingBox(KitchenBlockEntity block) {
        BlockPos pos = block.getBlockPos();
        return new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1, pos.getY() + 2, pos.getZ() + 1);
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
