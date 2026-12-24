package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;

/** What differs between Minecraft versions. */
public final class Mc {
    public static final BlockSetType WOOD_SET = BlockSetType.OAK;

    private Mc() {
    }

    public static BlockBehaviour.Properties wood(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.WOOD);
    }

    public static BlockBehaviour.Properties grass(BlockBehaviour.Properties properties) {
        return properties.sound(SoundType.GRASS);
    }

    /** Leaves that drop blossom petals. */
    public static Block leaves(BlockBehaviour.Properties properties) {
        return new net.minecraft.world.level.block.CherryLeavesBlock(properties);
    }

    public static void rotate(PoseStack pose, Axis axis, float degrees) {
        pose.mulPose(axis.rotationDegrees(degrees));
    }

    public static boolean isFuel(net.minecraft.world.level.Level level, ItemStack stack) {
        return net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity.isFuel(stack);
    }

    /** Hunger and saturation as a food's numbers. */
    public static net.minecraft.world.food.FoodProperties food(int hunger, float saturation) {
        return new net.minecraft.world.food.FoodProperties.Builder().nutrition(hunger)
                .saturationMod(hunger == 0 ? 0 : saturation / (hunger * 2)).alwaysEat().build();
    }

    /** The bowl or bottle eating one of these leaves, or nothing. */
    public static ItemStack leftBehind(ItemStack stack) {
        var id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
        var ours = id.getNamespace().equals(ModInfo.ID) ? com.itmecasey.heirloomkitchen.Foods.all().get(id.getPath()) : null;
        if (ours != null && ours.container() != null) {
            return new ItemStack(com.itmecasey.heirloomkitchen.Content.item(ours.container()));
        }
        return stack.getItem() instanceof net.minecraft.world.item.BowlFoodItem
                || stack.getItem() instanceof net.minecraft.world.item.SuspiciousStewItem
                        ? new ItemStack(net.minecraft.world.item.Items.BOWL) : ItemStack.EMPTY;
    }

    /** Feeds a player these numbers. */
    public static void eat(net.minecraft.world.entity.player.Player player, int hunger, float saturation) {
        player.getFoodData().eat(hunger, hunger == 0 ? 0 : saturation / (hunger * 2));
    }

    /** Food that fills nothing by itself; the container is handed back by {@link #handBack}. */
    public static net.minecraft.world.food.FoodProperties.Builder plainFood(net.minecraft.world.item.Item container) {
        return new net.minecraft.world.food.FoodProperties.Builder().alwaysEat();
    }

    /** What is left after eating one: the container goes where the food was, or into the inventory. */
    public static ItemStack handBack(ItemStack left, ItemStack eaten, net.minecraft.world.entity.LivingEntity entity) {
        ItemStack back = leftBehind(eaten);
        if (back.isEmpty() || entity instanceof net.minecraft.world.entity.player.Player player && player.getAbilities().instabuild) {
            return left;
        }
        if (left.isEmpty()) {
            return back;
        }
        if (entity instanceof net.minecraft.world.entity.player.Player player) {
            give(player, back);
        }
        return left;
    }

    /** Into the inventory, or at the player's feet. */
    public static void give(net.minecraft.world.entity.player.Player player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    /** The items an ingredient takes. An empty tag stands in a barrier on one loader, which is no item at all here. */
    public static java.util.stream.Stream<net.minecraft.world.item.Item> items(net.minecraft.world.item.crafting.Ingredient ingredient) {
        return java.util.Arrays.stream(ingredient.getItems()).map(ItemStack::getItem)
                .filter(item -> item != net.minecraft.world.item.Items.BARRIER).distinct();
    }

    /** What a block drops when nothing in particular breaks it. For the self test. */
    public static java.util.List<ItemStack> drops(net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos) {
        return Block.getDrops(state, level, pos, null);
    }

    public static int light(net.minecraft.world.level.Level level, net.minecraft.core.BlockPos pos) {
        return net.minecraft.client.renderer.LevelRenderer.getLightColor(level, pos);
    }
}
