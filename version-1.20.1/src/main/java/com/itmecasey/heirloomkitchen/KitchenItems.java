package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.loader.RemainderBlockItem;
import com.itmecasey.heirloomkitchen.loader.RemainderItem;
import com.itmecasey.heirloomkitchen.script.Scripts;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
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
        public UseAnim getUseAnimation(ItemStack stack) {
            return Foods.all().get(id).drink() ? UseAnim.DRINK : UseAnim.EAT;
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            if (!Foods.all().get(id).drink() && !player.canEat(com.itmecasey.heirloomkitchen.Settings.eatWhenFull.get())) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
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
            return com.itmecasey.heirloomkitchen.version.Mc.handBack(left, eaten, entity);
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
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            if (Sliced.source(stack) == null || Meal.values(Sliced.whole(stack))[0] <= 0 || !player.canEat(com.itmecasey.heirloomkitchen.Settings.eatWhenFull.get())) {
                return InteractionResultHolder.pass(stack);
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack eaten = stack.copyWithCount(1);
            ItemStack left = super.finishUsingItem(stack, level, entity);
            if (entity instanceof ServerPlayer player && Sliced.source(eaten) != null) {
                float[] values = Meal.values(Sliced.whole(eaten));
                com.itmecasey.heirloomkitchen.version.Mc.eat(player, Math.round(values[0]), values[1]);
                // raw chicken is still raw when it is cut up
                FoodProperties raw = Sliced.whole(eaten).getItem().getFoodProperties();
                if (raw != null) {
                    for (var effect : raw.getEffects()) {
                        if (level.random.nextFloat() < effect.getSecond()) {
                            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(effect.getFirst ()));
                        }
                    }
                }
                Buffs.eatSliced(player, eaten);
                Scripts.eaten(player, eaten);
            }
            return left;
        }
    }

    /** A mixing bowl, churn, press or mortar: stands on the kitchen counter, and a recipe in the grid hands it back. */
    public static final class CounterTool extends RemainderBlockItem {
        public CounterTool(Block block, Properties properties) {
            super(block, properties);
        }
    }

    /** A plate, bowl or cup made of other foods. */
    public static final class Composed extends Item {
        @Override
        public void verifyTagAfterLoad(net.minecraft.nbt.CompoundTag tag) {
            var written = tag.get("heirloomkitchen:meal");
            if (written != null) {
                Meal.CODEC.parse(net.minecraft.nbt.NbtOps.INSTANCE, written).result()
                        .flatMap(meal -> Meal.CODEC.encodeStart(net.minecraft.nbt.NbtOps.INSTANCE, meal).result())
                        .ifPresent(sorted -> tag.put("heirloomkitchen:meal", sorted));
            }
        }

        public Composed(Properties properties) {
            super(properties);
        }

        @Override
        public UseAnim getUseAnimation(ItemStack stack) {
            Meal meal = KitchenContent.MEAL.get(stack);
            return meal != null && meal.kind() == Meal.Vessel.CUP ? UseAnim.DRINK : UseAnim.EAT;
        }

        @Override
        public Component getName(ItemStack stack) {
            Meal meal = KitchenContent.MEAL.get(stack);
            return meal == null ? super.getName(stack) : meal.name();
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            Meal meal = KitchenContent.MEAL.get(player.getItemInHand(hand));
            if (meal == null || meal.kind() != Meal.Vessel.CUP && !player.canEat(com.itmecasey.heirloomkitchen.Settings.eatWhenFull.get())) {
                return InteractionResultHolder.fail(player.getItemInHand(hand));
            }
            return super.use(level, player, hand);
        }

        @Override
        public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
            ItemStack eaten = stack.copyWithCount(1);
            Meal meal = KitchenContent.MEAL.get(eaten);
            ItemStack left = super.finishUsingItem(stack, level, entity);
            if (entity instanceof ServerPlayer player) {
                Buffs.eatMeal(player, eaten);
            }
            // the vessel comes back, whichever way the meal was made
            if (meal == null || entity instanceof Player player && player.getAbilities().instabuild) {
                return left;
            }
            if (left.isEmpty()) {
                return meal.emptied();
            }
            if (entity instanceof Player player) {
                com.itmecasey.heirloomkitchen.version.Mc.give(player, meal.emptied());
            }
            return left;
        }
    }

    /** A prep tool: a recipe uses it and hands it back. */
    public static final class Tool extends RemainderItem {
        public Tool(Properties properties) {
            super(properties);
        }
    }
}
