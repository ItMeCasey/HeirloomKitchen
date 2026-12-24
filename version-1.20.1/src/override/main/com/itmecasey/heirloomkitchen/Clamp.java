package com.itmecasey.heirloomkitchen;

/** Small things later versions have built in. */
public final class Clamp {
    private Clamp() {
    }

    public static void consume(net.minecraft.world.item.ItemStack stack, int count, net.minecraft.world.entity.player.Player player) {
        if (player == null || !player.getAbilities().instabuild) {
            stack.shrink(count);
        }
    }

    public static int of(long value, int min, int max) {
        return (int) Math.min(max, Math.max(min, value));
    }

    public static float of(double value, float min, float max) {
        return (float) Math.min(max, Math.max(min, value));
    }

    public static int ceilDiv(int a, int b) {
        return -Math.floorDiv(-a, b);
    }

    public static double of(double value, double min, double max) {
        return Math.min(max, Math.max(min, value));
    }

    /** One of a stack, kept by a player who builds freely. */
    public static net.minecraft.world.item.ItemStack consumeAndReturn(net.minecraft.world.item.ItemStack stack,
            net.minecraft.world.entity.player.Player player) {
        net.minecraft.world.item.ItemStack one = stack.copyWithCount(1);
        consume(stack, 1, player);
        return one;
    }
}
