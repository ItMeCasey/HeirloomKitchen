package com.itmecasey.heirloomkitchen.neoforge.client;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.KitchenContent;
import com.itmecasey.heirloomkitchen.neoforge.Sliced;
import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
// core-bypass: Barely Core has no item model registration
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import org.joml.Matrix4fc;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Draws sliced food from the whole food's own icon, whatever mod it comes from: the icon's quads are cut into strips that
 * are then pulled apart. A flat icon is cut on the slant, a block straight across.
 */
public final class SlicedItemModel implements ItemModel {
    private static final int SLICES = 4;
    /** Space between two slices, and how much the food shrinks to leave room for it, in shares of the icon. */
    private static final float GAP = 1.4F / 16;
    private static final float SCALE = 0.84F;

    /** Cut quads by the quads they were cut from; a resource reload bakes new models and so starts over. */
    private final Map<ItemQuads, ItemQuads> cut = new IdentityHashMap<>();
    public record Unbaked() implements ItemModel.Unbaked {
        public static final MapCodec<Unbaked> CODEC = MapCodec.unit(new Unbaked());

        @Override
        public MapCodec<Unbaked> type() {
            return CODEC;
        }

        @Override
        public void resolveDependencies(ResolvableModel.Resolver resolver) {
        }

        @Override
        public ItemModel bake(ItemModel.BakingContext context, Matrix4fc transformation) {
            return new SlicedItemModel();
        }
    }

    public static void register(RegisterItemModelsEvent event) {
        event.register(Identifier.fromNamespaceAndPath(ModInfo.ID, "sliced"), Unbaked.CODEC);
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext context,
            @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        output.appendModelIdentityElement(this);
        Identifier source = item.get(KitchenContent.SOURCE.get());
        // a blank one, given without a food, looks like sliced bread
        ItemStack whole = source == null ? new ItemStack(Items.BREAD) : Sliced.whole(item);
        output.appendModelIdentityElement(source == null ? this : source);
        int from = output.activeLayerCount;
        resolver.appendItemLayers(output, whole, context, level, owner, seed);
        for (int n = from; n < output.activeLayerCount; n++) {
            var layer = output.layers[n];
            boolean block = layer.usesBlockLight;
            layer.quads = cut.computeIfAbsent(layer.quads, quads -> slice(quads, block));
        }
    }

    /** A corner of a quad being cut. */
    private record Corner(Vector3f at, float u, float v) {
    }

    private static ItemQuads slice(ItemQuads quads, boolean block) {
        if (quads.isEmpty()) {
            return quads;
        }
        // flat icons run from corner to corner more often than not, so the cuts cross that
        Vector3f across = block ? new Vector3f(1, 0, 0) : new Vector3f(1, 1, 0).normalize();
        float low = Float.MAX_VALUE;
        float high = -Float.MAX_VALUE;
        // a flat icon's front and back cover its clear pixels too; its edges show where the food really is
        boolean edges = !block && quads.all().stream().anyMatch(SlicedItemModel::edge);
        for (BakedQuad quad : quads.all()) {
            if (edges && !edge(quad)) {
                continue;
            }
            for (int i = 0; i < 4; i++) {
                float c = across.dot(quad.position(i));
                low = Math.min(low, c);
                high = Math.max(high, c);
            }
        }
        float width = (high - low) / SLICES;
        List<BakedQuad> out = new ArrayList<>();
        for (BakedQuad quad : quads.all()) {
            List<Corner> whole = new ArrayList<>(4);
            for (int i = 0; i < 4; i++) {
                long uv = quad.packedUV(i);
                whole.add(new Corner(new Vector3f(quad.position(i)), UVPair.unpackU(uv), UVPair.unpackV(uv)));
            }
            for (int k = 0; k < SLICES; k++) {
                List<Corner> piece = whole;
                if (k > 0) {
                    piece = clip(piece, across, low + k * width, 1);
                }
                if (k < SLICES - 1) {
                    piece = clip(piece, across, low + (k + 1) * width, -1);
                }
                if (piece.size() < 3 || flat(piece, quad)) {
                    continue;
                }
                Vector3f shift = new Vector3f(across).mul((k - (SLICES - 1) / 2.0F) * GAP);
                List<Corner> moved = piece.stream().map(corner -> new Corner(new Vector3f(corner.at()).add(shift)
                        .sub(0.5F, 0.5F, 0.5F).mul(SCALE).add(0.5F, 0.5F, 0.5F), corner.u(), corner.v())).toList();
                for (int i = 1; i + 1 < moved.size(); i += 2) {
                    out.add(quad(quad, moved.get(0), moved.get(i), moved.get(i + 1), moved.get(Math.min(i + 2, moved.size() - 1))));
                }
            }
        }
        return ItemQuads.split(out);
    }

    private static boolean edge(BakedQuad quad) {
        return quad.direction() != Direction.NORTH && quad.direction() != Direction.SOUTH;
    }

    /** Whether what is left of a quad has no area, because it only touched the slice. */
    private static boolean flat(List<Corner> piece, BakedQuad from) {
        Vector3f area = new Vector3f();
        Vector3f first = piece.get(0).at();
        for (int i = 1; i + 1 < piece.size(); i++) {
            area.add(new Vector3f(piece.get(i).at()).sub(first).cross(new Vector3f(piece.get(i + 1).at()).sub(first)));
        }
        return area.lengthSquared() < 1.0E-10F;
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

    private static BakedQuad quad(BakedQuad like, Corner a, Corner b, Corner c, Corner d) {
        return new BakedQuad(a.at(), b.at(), c.at(), d.at(), UVPair.pack(a.u(), a.v()), UVPair.pack(b.u(), b.v()),
                UVPair.pack(c.u(), c.v()), UVPair.pack(d.u(), d.v()), like.direction(), like.materialInfo());
    }
}
