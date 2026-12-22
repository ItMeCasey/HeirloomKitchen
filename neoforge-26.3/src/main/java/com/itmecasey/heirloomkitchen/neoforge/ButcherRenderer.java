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
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Draws the food's icon lying on the block, parted where it has been chopped, and the knife coming down. */
public final class ButcherRenderer implements BlockEntityRenderer<ButcherBlockEntity, ButcherRenderer.State> {
    private static final float TOP = 14.0F / 16.0F + 0.005F;
    private static final float SIZE = 0.72F;
    private static final float STROKE_TICKS = 7.0F;
    /** How long the chopper's arms and knife stay after a stroke. */
    private static final float ARMS_TICKS = 30.0F;
    private static final float ARM_LENGTH = 0.62F;
    private static final float ARM_WIDTH = 0.2F;
    private static final float KNIFE = 0.75F;
    /** How high the knife's icon center sits when the cutting edge, about 0.18 of its size below it, meets the food. */
    private static final float EDGE = KNIFE * 0.177F;

    public static final class State extends BlockEntityRenderState {
        Direction facing = Direction.NORTH;
        TextureAtlasSprite sprite;
        /** The food as a model, for foods that are blocks; null when its flat icon is drawn. */
        ItemStackRenderState solid;
        int chops;
        int needed;
        float stroke = -1.0F;
        TextureAtlasSprite knife;
        Identifier skin;
        boolean slim;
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
        state.facing = block.side();
        state.skin = null;
        state.chops = block.chops();
        state.needed = block.needed();
        state.sprite = null;
        state.stroke = -1.0F;
        state.knife = null;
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
        float age = block.getLevel().getGameTime() - block.lastChop() + partialTicks;
        if (block.lastChop() > 0 && age >= 0 && age < ARMS_TICKS) {
            state.stroke = Math.min(1.0F, age / STROKE_TICKS);
            if (block.getLevel().getEntity(block.chopper()) instanceof AbstractClientPlayer player) {
                state.skin = player.getSkin().body().texturePath();
                state.slim = player.getSkin().model() == PlayerModelType.SLIM;
            }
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
        if (state.stroke >= 0 && state.knife != null) {
            knifeStroke(state, pose, collector, strips);
            if (state.skin != null) {
                arms(state, pose, collector, strips);
            }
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

    /** The chopper's two arms reaching in: the right one to the knife's handle, the left one holding the food still. */
    private static void arms(State state, PoseStack pose, SubmitNodeCollector collector, int strips) {
        float cut = state.needed == 0 ? 0.0F : ((float) state.chops / strips - 0.5F) * SIZE;
        float drop = state.stroke < 0.35F ? state.stroke / 0.35F : 1.0F - (state.stroke - 0.35F) / 0.65F;
        // the handle sits about 0.4 of the knife's size behind its center, on the same slant as the blade
        float back = 0.40F * KNIFE;
        Vector3f grip = new Vector3f(cut + 0.62F * back, EDGE + 0.22F * (1.0F - drop) + 0.03F, 0.78F * back);
        Vector3f hold = new Vector3f(Math.max(-0.34F, cut - 0.2F), ARM_WIDTH * 0.35F, 0.08F);
        int light = state.lightCoords;
        boolean slim = state.slim;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.skin), (at, buffer) -> {
            float width = slim ? ARM_WIDTH * 0.75F : ARM_WIDTH;
            int pixels = slim ? 3 : 4;
            // right arm, then its sleeve; left arm, then its sleeve: where each starts on a 64x64 skin
            arm(buffer, at, grip, new Vector3f(0.62F, 0.52F, 0.95F), width, pixels, 40, 16, light);
            arm(buffer, at, grip, new Vector3f(0.62F, 0.52F, 0.95F), width * 1.1F, pixels, 40, 32, light);
            arm(buffer, at, hold, new Vector3f(-0.62F, 0.52F, 0.95F), width, pixels, 32, 48, light);
            arm(buffer, at, hold, new Vector3f(-0.62F, 0.52F, 0.95F), width * 1.1F, pixels, 48, 48, light);
        });
    }

    /** A four-sided arm from the hand back towards the shoulder, wrapped in the skin's arm texture. */
    private static void arm(VertexConsumer buffer, PoseStack.Pose at, Vector3f hand, Vector3f shoulder, float width, int pixels,
            int u, int v, int light) {
        Vector3f along = new Vector3f(shoulder).sub(hand).normalize();
        Vector3f across = new Vector3f(along).cross(0.0F, 1.0F, 0.0F).normalize().mul(width / 2.0F);
        Vector3f over = new Vector3f(across).cross(along).normalize().mul(width / 2.0F);
        Vector3f end = new Vector3f(along).mul(ARM_LENGTH).add(hand);
        // corners round the arm: top right, top left, bottom left, bottom right, as seen from the shoulder
        Vector3f[] round = {
                new Vector3f(over).add(across), new Vector3f(over).sub(across),
                new Vector3f(over).negate().sub(across), new Vector3f(over).negate().add(across)};
        // the skin's strips for those four sides, in pixels from the arm's corner
        int[][] sides = {{4, pixels}, {4 + pixels, 4}, {8 + pixels, pixels}, {0, 4}};
        for (int i = 0; i < 4; i++) {
            Vector3f a = round[i];
            Vector3f b = round[(i + 1) % 4];
            float u0 = (u + sides[i][0]) / 64.0F;
            float u1 = (u + sides[i][0] + sides[i][1]) / 64.0F;
            // the shoulder end is the top of the strip, the hand the bottom
            corner(buffer, at, end, a, u0, (v + 4) / 64.0F, light);
            corner(buffer, at, hand, a, u0, (v + 16) / 64.0F, light);
            corner(buffer, at, hand, b, u1, (v + 16) / 64.0F, light);
            corner(buffer, at, end, b, u1, (v + 4) / 64.0F, light);
        }
        // the palm end and the shoulder end
        for (int i = 0; i < 4; i++) {
            float du = i == 0 || i == 3 ? pixels : 0;
            float dv = i < 2 ? 4 : 0;
            corner(buffer, at, hand, round[i], (u + 4 + pixels + du) / 64.0F, (v + dv) / 64.0F, light);
        }
        for (int i = 3; i >= 0; i--) {
            float du = i == 0 || i == 3 ? pixels : 0;
            float dv = i < 2 ? 0 : 4;
            corner(buffer, at, end, round[i], (u + 4 + du) / 64.0F, (v + dv) / 64.0F, light);
        }
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose at, Vector3f middle, Vector3f out, float u, float v, int light) {
        vertex(buffer, at, middle.x + out.x, middle.y + out.y, middle.z + out.z, u, v, light);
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
