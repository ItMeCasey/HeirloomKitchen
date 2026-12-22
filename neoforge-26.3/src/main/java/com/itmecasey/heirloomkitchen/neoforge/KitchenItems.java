package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.neoforge.script.Scripts;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/** The mod's items with behavior of their own: dishes, sliced food, composed meals and prep tools. */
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

    /** Any food cut up: one item, told apart by what it was cut from. It fills as much as the whole piece. */
    public static final class SlicedFood extends Item {
        public SlicedFood(Properties properties) {
            super(properties);
        }

        @Override
        public Component getName(ItemStack stack) {
            return Sliced.source(stack) == null ? super.getName(stack)
                    : Component.translatable("food.heirloomkitchen.sliced", Sliced.whole(stack).getHoverName());
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (Sliced.source(stack) == null || Meal.values(Sliced.whole(stack))[0] <= 0 || !player.canEat(Settings.eatWhenFull.get())) {
                return InteractionResult.PASS;
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack eaten = stack.copyWithCount(1);
            ItemStack left = super.finishUsingItem(stack, level, entity);
            if (entity instanceof ServerPlayer player && Sliced.source(eaten) != null) {
                float[] values = Meal.values(Sliced.whole(eaten));
                player.getFoodData().eat(new FoodProperties(Math.round(values[0]), values[1], false));
                // raw chicken is still raw when it is cut up
                var consumable = Sliced.whole(eaten).get(DataComponents.CONSUMABLE);
                if (consumable != null) {
                    consumable.onConsumeEffects().forEach(effect -> effect.apply(level, eaten, player));
                }
                Buffs.eatSliced(player, eaten);
                Scripts.eaten(player, eaten);
            }
            return left;
        }
    }

    /** A mixing bowl, churn, press or mortar: stands on the kitchen counter, and a recipe in the grid hands it back. */
    public static final class CounterTool extends BlockItem {
        public CounterTool(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public ItemStackTemplate getCraftingRemainder(ItemInstance stack) {
            return new ItemStackTemplate(this);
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
