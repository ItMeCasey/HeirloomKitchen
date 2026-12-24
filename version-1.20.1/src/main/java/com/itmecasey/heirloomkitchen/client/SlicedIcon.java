package com.itmecasey.heirloomkitchen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.color.item.ItemColors;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

/**
 * Draws sliced food from the whole food's own icon, whatever mod it comes from: the icon's quads are cut into strips that
 * are then pulled apart. A flat icon is cut on the slant, a block straight across.
 */
public final class SlicedIcon {
    private static final int SLICES = 4;
    /** Space between two slices, and how much the food shrinks to leave room for it, in shares of the icon. */
    private static final float GAP = 1.4F / 16;
    private static final float SCALE = 0.84F;

    private SlicedIcon() {
    }

    /** A corner of a quad being cut. */
    private record Corner(Vector3f at, float u, float v) {
    }

    public static void draw(ItemStack whole, ItemColors colors, ItemDisplayContext context, boolean leftHand, PoseStack pose,
            MultiBufferSource buffers, int light, int overlay) {
        BakedModel model = Minecraft.getInstance().getItemRenderer().getModel(whole, Minecraft.getInstance().level, null, 0);
        RandomSource random = RandomSource.create();
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction side : Direction.values()) {
            random.setSeed(42L);
            quads.addAll(model.getQuads(null, side, random));
        }
        random.setSeed(42L);
        quads.addAll(model.getQuads(null, null, random));
        if (quads.isEmpty()) {
            return;
        }
        boolean block = model.isGui3d();
        // flat icons run from corner to corner more often than not, so the cuts cross that
        Vector3f across = block ? new Vector3f(1, 0, 0) : new Vector3f(1, 1, 0).normalize();
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        // a flat icon's front and back cover its clear pixels too; its edges show where the food really is
        boolean edges = !block && quads.stream().anyMatch(SlicedIcon::edge);
        for (BakedQuad quad : quads) {
            if (edges && !edge(quad)) {
                continue;
            }
            for (Corner corner : corners(quad)) {
                float c = across.dot(corner.at());
                low = Math.min(low, c);
                high = Math.max(high, c);
            }
        }
        float width = (high - low) / SLICES;
        pose.pushPose();
        model.getTransforms().getTransform(context).apply(leftHand, pose);
        pose.translate(-0.5F, -0.5F, -0.5F);
        VertexConsumer buffer = buffers.getBuffer(ItemBlockRenderTypes.getRenderType(whole, true));
        for (BakedQuad quad : quads) {
            List<Corner> full = corners(quad);
            int tint = quad.isTinted() ? colors.getColor(whole, quad.getTintIndex()) | 0xFF000000 : -1;
            Direction face = quad.getDirection();
            for (int k = 0; k < SLICES; k++) {
                List<Corner> piece = full;
                if (k > 0) {
                    piece = clip(piece, across, low + k * width, 1);
                }
                if (k < SLICES - 1) {
                    piece = clip(piece, across, low + (k + 1) * width, -1);
                }
                if (piece.size() < 3) {
                    continue;
                }
                Vector3f shift = new Vector3f(across).mul((k - (SLICES - 1) / 2.0F) * GAP);
                List<Corner> moved = piece.stream().map(corner -> new Corner(new Vector3f(corner.at()).add(shift)
                        .sub(0.5F, 0.5F, 0.5F).mul(SCALE).add(0.5F, 0.5F, 0.5F), corner.u(), corner.v())).toList();
                // the cut polygon as a fan of quads
                for (int i = 1; i + 1 < moved.size(); i += 2) {
                    for (int n : new int[] {0, i, i + 1, Math.min(i + 2, moved.size() - 1)}) {
                        Corner at = moved.get(n);
                        buffer.vertex(pose.last().pose(), at.at().x, at.at().y, at.at().z).color(tint).uv(at.u(), at.v())
                                .overlayCoords(overlay).uv2(light)
                                .normal(pose.last().normal(), face.getStepX(), face.getStepY(), face.getStepZ()).endVertex();
                    }
                }
            }
        }
        pose.popPose();
    }

    /** A baked quad keeps eight numbers a corner: place, color, place on the atlas, light and normal. */
    private static List<Corner> corners(BakedQuad quad) {
        int[] data = quad.getVertices();
        List<Corner> corners = new ArrayList<>(4);
        for (int i = 0; i < 4; i++) {
            int at = i * 8;
            corners.add(new Corner(new Vector3f(Float.intBitsToFloat(data[at]), Float.intBitsToFloat(data[at + 1]),
                    Float.intBitsToFloat(data[at + 2])), Float.intBitsToFloat(data[at + 4]), Float.intBitsToFloat(data[at + 5])));
        }
        return corners;
    }

    private static boolean edge(BakedQuad quad) {
        return quad.getDirection() != Direction.NORTH && quad.getDirection() != Direction.SOUTH;
    }

    /** The part of a polygon on one side of a cut: {@code side} 1 keeps what is past it, -1 what is before it. */
    private static List<Corner> clip(List<Corner> polygon, Vector3f across, float at, int side) {
        List<Corner> kept = new ArrayList<>();
        for (int i = 0; i < polygon.size(); i++) {
            Corner a = polygon.get(i);
            Corner b = polygon.get((i + 1) % polygon.size());
            float da = (across.dot(a.at()) - at) * side;
            float db = (across.dot(b.at()) - at) * side;
            if (da >= 0) {
                kept.add(a);
            }
            if (da >= 0 != db >= 0) {
                float t = da / (da - db);
                kept.add(new Corner(new Vector3f(a.at()).lerp(b.at(), t), a.u() + (b.u() - a.u()) * t, a.v() + (b.v() - a.v()) * t));
            }
        }
        return kept;
    }
}
