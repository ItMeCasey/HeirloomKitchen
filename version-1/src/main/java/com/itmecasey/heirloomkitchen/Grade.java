package com.itmecasey.heirloomkitchen;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

/** Ingredient grades, 1 to 5 stars, read from this mod's component and by id from the other Heirloom mods'. */
public final class Grade {
    private static final List<ResourceLocation> OTHERS = List.of(ResourceLocation.fromNamespaceAndPath("heirloomorchards", "flavor"),
            ResourceLocation.fromNamespaceAndPath("heirloomfields", "grade"), ResourceLocation.fromNamespaceAndPath("heirloompastures", "grade"));

    private Grade() {
    }

    public static int of(ItemStack stack) {
        Integer own = stack.get(KitchenContent.GRADE.get());
        if (own != null) {
            return own;
        }
        for (ResourceLocation id : OTHERS) {
            DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(id);
            if (type != null && stack.get(type) instanceof Integer grade) {
                return Math.clamp(grade, 1, 5);
            }
        }
        return 1;
    }

    /** Marks a result with its grade and seasoning, as components and gray lines. */
    public static ItemStack mark(ItemStack stack, int stars, boolean seasoned) {
        List<Component> lines = new java.util.ArrayList<>();
        if (stars > 1) {
            stack.set(KitchenContent.GRADE.get(), stars);
            lines.add(line(Component.literal("\u2605".repeat(stars) + "\u2606".repeat(5 - stars))));
        }
        if (seasoned) {
            stack.set(KitchenContent.SEASONED.get(), true);
            lines.add(line(Component.translatable("food.heirloomkitchen.seasoned")));
        }
        if (!lines.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(lines));
        }
        return stack;
    }

    private static Component line(net.minecraft.network.chat.MutableComponent text) {
        return text.withStyle(style -> style.withItalic(false).withColor(ChatFormatting.GRAY));
    }
}
