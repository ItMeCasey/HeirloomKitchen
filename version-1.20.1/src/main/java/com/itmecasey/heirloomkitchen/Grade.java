package com.itmecasey.heirloomkitchen;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Ingredient grades, 1 to 5 stars, read from this mod's component and by id from the other Heirloom mods'. */
public final class Grade {
    private static final List<ResourceLocation> OTHERS = List.of(new ResourceLocation("heirloomorchards", "flavor"),
            new ResourceLocation("heirloomfields", "grade"), new ResourceLocation("heirloompastures", "grade"));

    private Grade() {
    }

    public static int of(ItemStack stack) {
        Integer own = KitchenContent.GRADE.get(stack);
        if (own != null) {
            return own;
        }
        for (ResourceLocation id : OTHERS) {
            var tag = stack.getTag();
            if (tag != null && tag.contains(id.toString())) {
                int grade = tag.getInt(id.toString());
                return com.itmecasey.heirloomkitchen.Clamp.of(grade, 1, 5);
            }
        }
        return 1;
    }

    /** Marks a result with its grade and seasoning, as components and gray lines. */
    public static ItemStack mark(ItemStack stack, int stars, boolean seasoned) {
        List<Component> lines = new java.util.ArrayList<>();
        if (stars > 1) {
            KitchenContent.GRADE.set(stack, stars);
            lines.add(line(Component.literal("\u2605".repeat(stars) + "\u2606".repeat(5 - stars))));
        }
        if (seasoned) {
            KitchenContent.SEASONED.set(stack, true);
            lines.add(line(Component.translatable("food.heirloomkitchen.seasoned")));
        }
        if (!lines.isEmpty()) {
            com.itmecasey.heirloomkitchen.version.ItemData.lore(stack, lines);
        }
        return stack;
    }

    private static Component line(net.minecraft.network.chat.MutableComponent text) {
        return text.withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
    }
}
