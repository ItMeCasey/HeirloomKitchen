package com.itmecasey.heirloomkitchen.neoforge.client;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.KitchenContent;
import com.itmecasey.heirloomkitchen.neoforge.Meal;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.serialization.MapCodec;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.resources.model.ResolvableModel;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
// core-bypass: Barely Core has no item model registration
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;
import org.joml.Matrix4f;
import org.joml.Matrix3f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * Draws a composed meal from the pieces it is made of: the vessel, a liquid colored from the contents in a bowl or cup, and
 * a small copy of each ingredient's own icon in a fixed place. No picture per combination.
 */
public final class MealItemModel implements ItemModel {
    /** Where one small icon goes on the 16 by 16 picture (pixels from the lower left), and how large. */
    private record Spot(float x, float y, float size) {
    }

    private static final Map<Meal.Vessel, List<List<Spot>>> SPOTS = Map.of(
            Meal.Vessel.PLATE, List.of(
                    List.of(new Spot(8, 9, 10)),
                    List.of(new Spot(5.5F, 9, 8.5F), new Spot(10.5F, 8.5F, 8)),
                    List.of(new Spot(8, 7.5F, 8), new Spot(4.75F, 10.5F, 7), new Spot(11.25F, 10.5F, 7))),
            Meal.Vessel.BOWL, List.of(
                    List.of(new Spot(8, 10.5F, 9)),
                    List.of(new Spot(5.5F, 10.5F, 7.5F), new Spot(10.5F, 10.5F, 7)),
                    List.of(new Spot(8, 9.5F, 7), new Spot(4.75F, 11, 6), new Spot(11.25F, 11, 6)),
                    List.of(new Spot(6, 9.5F, 6.5F), new Spot(10, 9.5F, 6), new Spot(4, 12, 5.5F), new Spot(12, 12, 5.5F))),
            // a cup's drink is its color, not the bucket or glass it came in; only the additions show, above the rim
            Meal.Vessel.CUP, List.of(
                    List.of(new Spot(9.5F, 12, 7)),
                    List.of(new Spot(11, 12, 6.5F), new Spot(5, 12.5F, 6.5F))));

    private static final Map<Identifier, Integer> COLORS = new ConcurrentHashMap<>();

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
            return new MealItemModel();
        }
    }

    public static void register(RegisterItemModelsEvent event) {
        event.register(Identifier.fromNamespaceAndPath(ModInfo.ID, "meal"), Unbaked.CODEC);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(ModInfo.ID, path);
    }

    @Override
    public void update(ItemStackRenderState output, ItemStack item, ItemModelResolver resolver, ItemDisplayContext context,
            @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        output.appendModelIdentityElement(this);
        Meal meal = item.get(KitchenContent.MEAL.get());
        if (meal == null) {
            // a blank one looks like its vessel
            Identifier self = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item.getItem());
            String vessel = self.getPath().equals("meal_bowl") ? "empty_stew_bowl" : self.getPath().equals("meal_cup") ? "empty_mug" : "plate";
            resolver.appendItemLayers(output, new ItemStack(Meal.item(id(vessel))), context, level, owner, seed);
            return;
        }
        output.appendModelIdentityElement(meal);
        Meal.Vessel kind = meal.kind();
        int start = output.activeLayerCount;
        resolver.appendItemLayers(output, new ItemStack(Meal.item(meal.vessel())), context, level, owner, seed);
        if (output.activeLayerCount == start) {
            return;
        }
        // everything else is placed on the vessel's picture, so it follows the vessel in the hand, on the ground and in a frame
        var vessel = output.layers[start].itemTransform;
        if (kind != Meal.Vessel.PLATE) {
            liquid(output, meal, resolver, context, level, owner, seed, vessel);
        }
        List<Identifier> parts = meal.parts();
        if (meal.drink().isPresent()) {
            parts = parts.subList(1, parts.size());
        }
        if (parts.isEmpty()) {
            return;
        }
        List<List<Spot>> table = SPOTS.get(kind);
        List<Spot> spots = table.get(Math.min(parts.size(), table.size()) - 1);
        // the last first, so the main one lies on top
        for (int i = parts.size() - 1; i >= 0; i--) {
            Spot spot = spots.get(Math.min(i, spots.size() - 1));
            float shift = i < spots.size() ? 0 : (i - spots.size() + 1) * 2.0F;
            ItemStack part = Meal.stack(parts.get(i));
            int from = output.activeLayerCount;
            resolver.appendItemLayers(output, part, ItemDisplayContext.GUI, level, owner, seed);
            for (int n = from; n < output.activeLayerCount; n++) {
                var layer = output.layers[n];
                // a block stands proud of the picture; a flat icon is pressed thin and lies on it, so it stays put when
                // the vessel is seen from the side
                float depth = layer.usesBlockLight ? 0.75F : 0.54F + (parts.size() - i) * 0.012F;
                layer.itemTransform = place(vessel, context.leftHand(), layer, (spot.x() + shift) / 16, spot.y() / 16, depth,
                        spot.size() / 16, layer.usesBlockLight ? 1 : 0.15F);
                layer.localTransform.identity();
                layer.setUsesBlockLight(false);
            }
        }
    }

    /**
     * One transform that is the vessel's, then a place and size on it, then the part's own inventory look. It has to be an
     * item transform: a scale given as a plain matrix leaves the normals too short and draws the icon dark.
     */
    private static ItemTransform place(ItemTransform vessel, boolean leftHand, ItemStackRenderState.LayerRenderState layer, float x,
            float y, float z, float size, float thickness) {
        PoseStack pose = new PoseStack();
        vessel.apply(leftHand, pose.last());
        pose.last().translate(x, y, z);
        pose.last().scale(size, size, size * thickness);
        layer.itemTransform.apply(false, pose.last());
        Matrix4f all = new Matrix4f(pose.last().pose()).mul(layer.localTransform);
        Matrix3f linear = new Matrix3f(all);
        Vector3f scale = new Vector3f(linear.getColumn(0, new Vector3f()).length(), linear.getColumn(1, new Vector3f()).length(),
                linear.getColumn(2, new Vector3f()).length());
        Vector3f turn = new Matrix3f(linear).scale(1 / scale.x, 1 / scale.y, 1 / scale.z).getNormalizedRotation(new Quaternionf())
                .getEulerAnglesXYZ(new Vector3f()).mul((float) (180 / Math.PI));
        Vector3f move = linear.transform(new Vector3f(0.5F, 0.5F, 0.5F)).add(all.m30(), all.m31(), all.m32());
        if (leftHand) {
            // applying mirrors these again
            move.x = -move.x;
            turn.y = -turn.y;
            turn.z = -turn.z;
        }
        return new ItemTransform(turn, move, scale);
    }

    private void liquid(ItemStackRenderState output, Meal meal, ItemModelResolver resolver, ItemDisplayContext context,
            @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed, ItemTransform vessel) {
        String shape = meal.kind() == Meal.Vessel.BOWL ? "bowl" : meal.vessel().getPath().equals("empty_glass") ? "glass" : "mug";
        ItemStack marker = new ItemStack(Items.STICK);
        marker.set(DataComponents.ITEM_MODEL, id("meal_liquid_" + shape));
        int from = output.activeLayerCount;
        resolver.appendItemLayers(output, marker, context, level, owner, seed);
        int color = color(output, meal, resolver, level, owner, seed);
        output.appendModelIdentityElement(color);
        for (int n = from; n < output.activeLayerCount; n++) {
            var layer = output.layers[n];
            layer.tintLayers().add(color);
            layer.itemTransform = vessel;
            layer.localTransform.translate(0, 0, 0.012F);
        }
    }

    /** A cup takes its drink's color; a bowl mixes all of its contents. */
    private int color(ItemStackRenderState output, Meal meal, ItemModelResolver resolver, @Nullable ClientLevel level,
            @Nullable ItemOwner owner, int seed) {
        int red = 0;
        int green = 0;
        int blue = 0;
        List<Identifier> parts = meal.parts();
        int count = meal.kind() == Meal.Vessel.CUP ? 1 : Math.max(1, parts.size());
        for (int i = 0; i < count; i++) {
            int color = color(parts.get(i), resolver, level, owner, seed);
            red += color >> 16 & 0xFF;
            green += color >> 8 & 0xFF;
            blue += color & 0xFF;
        }
        return 0xFF000000 | red / count << 16 | green / count << 8 | blue / count;
    }

    /** The average color of an item's own picture. */
    private int color(Identifier item, ItemModelResolver resolver, @Nullable ClientLevel level, @Nullable ItemOwner owner, int seed) {
        Integer known = COLORS.get(item);
        if (known != null) {
            return known;
        }
        int color = 0xB08050;
        ItemStackRenderState scratch = new ItemStackRenderState();
        resolver.appendItemLayers(scratch, Meal.stack(item), ItemDisplayContext.GUI, level, owner, seed);
        var particle = scratch.isEmpty() ? null : scratch.layers[0].particleMaterial;
        if (particle != null) {
            Identifier sprite = particle.sprite().contents().name();
            Identifier file = Identifier.fromNamespaceAndPath(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
            var resource = Minecraft.getInstance().getResourceManager().getResource(file);
            if (resource.isPresent()) {
                try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                    long red = 0;
                    long green = 0;
                    long blue = 0;
                    long pixels = 0;
                    for (int x = 0; x < image.getWidth(); x++) {
                        for (int y = 0; y < image.getHeight(); y++) {
                            int argb = image.getPixel(x, y);
                            // the dark outline would muddy every color
                            if (argb >>> 24 > 128 && (argb >> 16 & 0xFF) + (argb >> 8 & 0xFF) + (argb & 0xFF) > 150) {
                                red += argb >> 16 & 0xFF;
                                green += argb >> 8 & 0xFF;
                                blue += argb & 0xFF;
                                pixels++;
                            }
                        }
                    }
                    if (pixels > 0) {
                        color = (int) (red / pixels << 16 | green / pixels << 8 | blue / pixels);
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("cannot read " + file, e);
                }
            }
        }
        COLORS.put(item, color);
        return color;
    }
}
