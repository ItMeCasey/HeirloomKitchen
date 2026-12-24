package com.itmecasey.heirloomkitchen.client;

import com.itmecasey.heirloomkitchen.Meal;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/**
 * Draws a composed meal from the pieces it is made of: the vessel, a liquid colored from the contents in a bowl or cup, and
 * a small copy of each ingredient's own icon in a fixed place. No picture per combination.
 */
public final class MealIcon {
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

    private static final Map<ResourceLocation, Integer> COLORS = new ConcurrentHashMap<>();

    private MealIcon() {
    }

    public static void draw(Meal meal, ItemDisplayContext context, boolean leftHand, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        ItemRenderer items = Minecraft.getInstance().getItemRenderer();
        var level = Minecraft.getInstance().level;
        ItemStack vessel = new ItemStack(Meal.item(meal.vessel()));
        BakedModel model = items.getModel(vessel, level, null, 0);
        Meal.Vessel kind = meal.kind();
        pose.pushPose();
        // everything is placed on the vessel's picture, so it follows the vessel in the hand, on the ground and in a frame
        model.getTransforms().getTransform(context).apply(leftHand, pose);
        pose.pushPose();
        pose.translate(0.0F, 0.0F, 0.0F);
        items.render(vessel, ItemDisplayContext.NONE, false, pose, buffers, light, overlay, model);
        pose.popPose();
        pose.translate(-0.5F, -0.5F, -0.5F);
        if (kind != Meal.Vessel.PLATE) {
            liquid(meal, pose, buffers, light, overlay);
        }
        List<ResourceLocation> parts = meal.parts();
        if (meal.drink().isPresent()) {
            parts = parts.subList(1, parts.size());
        }
        if (!parts.isEmpty()) {
            List<List<Spot>> table = SPOTS.get(kind);
            List<Spot> spots = table.get(Math.min(parts.size(), table.size()) - 1);
            // the last first, so the main one lies on top
            for (int i = parts.size() - 1; i >= 0; i--) {
                Spot spot = spots.get(Math.min(i, spots.size() - 1));
                float shift = i < spots.size() ? 0 : (i - spots.size() + 1) * 2.0F;
                ItemStack part = Meal.stack(parts.get(i));
                BakedModel look = items.getModel(part, level, null, 0);
                // a block stands proud of the picture; a flat icon is pressed thin and lies on it, so it stays put when
                // the vessel is seen from the side
                float depth = look.isGui3d() ? 0.75F : 0.54F + (parts.size() - i) * 0.012F;
                float size = spot.size() / 16;
                pose.pushPose();
                pose.translate((spot.x() + shift) / 16, spot.y() / 16, depth);
                pose.scale(size, size, size * (look.isGui3d() ? 1 : 0.15F));
                items.render(part, ItemDisplayContext.GUI, false, pose, buffers, light, overlay, look);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ModInfo.ID, path);
    }

    /** The liquid's picture, tinted, just off both faces of the vessel. */
    private static void liquid(Meal meal, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        String shape = meal.kind() == Meal.Vessel.BOWL ? "bowl" : meal.vessel().getPath().equals("empty_glass") ? "glass" : "mug";
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(id("item/meal_liquid_" + shape));
        VertexConsumer buffer = buffers.getBuffer(RenderType.entityCutout(sprite.atlasLocation()));
        int color = color(meal);
        float[][] corners = {{0, 1}, {0, 0}, {1, 0}, {1, 1}};
        for (boolean back : new boolean[] {false, true}) {
            float z = back ? 0.5F - 0.044F : 0.5F + 0.044F;
            for (int i = 0; i < 4; i++) {
                float[] c = corners[back ? 3 - i : i];
                buffer.addVertex(pose.last(), c[0], c[1], z).setColor(color).setUv(sprite.getU(c[0]), sprite.getV(1 - c[1]))
                        .setOverlay(overlay).setLight(light).setNormal(pose.last(), 0.0F, 0.0F, back ? -1.0F : 1.0F);
            }
        }
    }

    /** A cup takes its drink's color; a bowl mixes all of its contents. */
    private static int color(Meal meal) {
        int red = 0;
        int green = 0;
        int blue = 0;
        List<ResourceLocation> parts = meal.parts();
        int count = meal.kind() == Meal.Vessel.CUP ? 1 : Math.max(1, parts.size());
        for (int i = 0; i < count; i++) {
            int color = color(parts.get(i));
            red += color >> 16 & 0xFF;
            green += color >> 8 & 0xFF;
            blue += color & 0xFF;
        }
        return 0xFF000000 | red / count << 16 | green / count << 8 | blue / count;
    }

    /** The average color of an item's own picture. */
    private static int color(ResourceLocation item) {
        Integer known = COLORS.get(item);
        if (known != null) {
            return known;
        }
        int color = 0xB08050;
        Minecraft mc = Minecraft.getInstance();
        ResourceLocation sprite = mc.getItemRenderer().getModel(Meal.stack(item), mc.level, null, 0).getParticleIcon().contents().name();
        ResourceLocation file = ResourceLocation.fromNamespaceAndPath(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
        var resource = mc.getResourceManager().getResource(file);
        if (resource.isPresent()) {
            try (InputStream in = resource.get().open(); NativeImage image = NativeImage.read(in)) {
                long red = 0;
                long green = 0;
                long blue = 0;
                long pixels = 0;
                for (int x = 0; x < image.getWidth(); x++) {
                    for (int y = 0; y < image.getHeight(); y++) {
                        // blue and red are the other way round here
                        int abgr = image.getPixelRGBA(x, y);
                        int r = abgr & 0xFF;
                        int g = abgr >> 8 & 0xFF;
                        int b = abgr >> 16 & 0xFF;
                        // the dark outline would muddy every color
                        if (abgr >>> 24 > 128 && r + g + b > 150) {
                            red += r;
                            green += g;
                            blue += b;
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
        COLORS.put(item, color);
        return color;
    }
}
