package com.itmecasey.heirloomkitchen.neoforge;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;

/** The mod's two item kinds with behavior of their own: dishes and prep tools. */
public final class KitchenItems {
    private KitchenItems() {
    }

    /** Food or drink. Its hunger, saturation and buffs come from the config, so they are given here rather than by a component. */
    public static final class Dish extends Item {
        private final String id;

        public Dish(String id, Properties properties) {
            super(properties);
            this.id = id;
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            if (!Foods.all().get(id).drink() && !player.canEat(Settings.eatWhenFull.get())) {
                return InteractionResult.FAIL;
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack eaten = stack.copyWithCount(1);
            ItemStack left = super.finishUsingItem(stack, level, entity);
            if (entity instanceof ServerPlayer player) {
                Buffs.eat(player, eaten);
            }
            return left;
        }
    }

    /** A plate, bowl or cup made of other foods. */
    public static final class Composed extends Item {
        public Composed(Properties properties) {
            super(properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            Meal meal = stack.get(KitchenContent.MEAL.get());
            return meal == null ? super.getName(stack) : meal.name();
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            Meal meal = player.getItemInHand(hand).get(KitchenContent.MEAL.get());
            if (meal == null || meal.kind() != Meal.Vessel.CUP && !player.canEat(Settings.eatWhenFull.get())) {
                return InteractionResult.FAIL;
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack eaten = stack.copyWithCount(1);
            Meal meal = eaten.get(KitchenContent.MEAL.get());
            ItemStack left = super.finishUsingItem(stack, level, entity);
            if (entity instanceof ServerPlayer player) {
                Buffs.eatMeal(player, eaten);
            }
            // the vessel comes back, whichever way the meal was made
            if (meal == null || entity instanceof Player player && player.hasInfiniteMaterials()) {
                return left;
            }
            if (left.isEmpty()) {
                return meal.emptied();
            }
            if (entity instanceof Player player) {
                player.handleExtraItemsCreatedOnUse(meal.emptied());
            }
            return left;
        }
    }

    /** A prep tool: a recipe uses it and hands it back. */
    public static final class Tool extends Item {
        public Tool(Properties properties) {
            super(properties);
        }

        @Override
        public ItemStackTemplate getCraftingRemainder(ItemInstance stack) {
            return new ItemStackTemplate(this);
        }
    }
}
