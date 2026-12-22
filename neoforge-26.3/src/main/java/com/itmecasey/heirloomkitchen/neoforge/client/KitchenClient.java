package com.itmecasey.heirloomkitchen.neoforge.client;

import com.itmecasey.barelycore.api.client.BarelyCoreClient;
import com.itmecasey.heirloomkitchen.neoforge.Buffs;
import com.itmecasey.heirloomkitchen.neoforge.KitchenContent;
import com.itmecasey.heirloomkitchen.neoforge.Settings;
import com.itmecasey.heirloomkitchen.neoforge.Sliced;
import com.itmecasey.heirloomkitchen.neoforge.Spoilage;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

/** The client half: the station screen, the counter and spice rack drawing, and a dish's lines. */
public final class KitchenClient {
    private KitchenClient() {
    }

    public static void init() {
        BarelyCoreClient.screen(KitchenContent.MENU, KitchenScreen::new);
        BarelyCoreClient.blockEntityRenderer(() -> KitchenContent.STATION.get(), StationRenderer::new);
        BarelyCoreClient.itemTooltip((stack, context, flag, lines) -> {
            var meal = stack.get(KitchenContent.MEAL.get());
            if (meal != null) {
                lines.addAll(1, meal.lines(stack));
            }
            lines(stack, lines);
        });
    }

    /** The buffs a dish gives, as a potion lists its effects, and whether it has gone stale. */
    private static void lines(ItemStack stack, List<Component> lines) {
        var level = Minecraft.getInstance().level;
        if (level == null || !stack.has(KitchenContent.MEAL.get()) && !Settings.FOODS.containsKey(BuiltInRegistries.ITEM.getKey(Sliced.whole(stack).getItem()).getPath())
                && !Spoilage.spoils(stack)) {
            return;
        }
        if (Spoilage.stale(stack, level.getGameTime())) {
            lines.add(Component.translatable("food.heirloomkitchen.stale").withStyle(ChatFormatting.DARK_GREEN));
            return;
        }
        if (!Settings.buffTooltips.get()
                || !BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals("heirloomkitchen")) {
            return;
        }
        for (Buffs.Buff buff : Buffs.of(stack, level.getGameTime())) {
            var effect = BuiltInRegistries.MOB_EFFECT.getValue(buff.effect());
            MutableComponent line = effect.getDisplayName().copy();
            if (buff.amplifier() > 0) {
                line.append(" ").append(Component.translatable("potion.potency." + buff.amplifier()));
            }
            int seconds = buff.ticks() / 20;
            line.append(" (" + seconds / 60 + ":" + (seconds % 60 < 10 ? "0" : "") + seconds % 60 + ")");
            lines.add(line.withStyle(ChatFormatting.BLUE));
        }
    }
}
