package com.itmecasey.heirloomkitchen;

import net.minecraft.world.ItemInteractionResult;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;

/** The station blocks, one tall and one not, and the cheese wheel. */
public final class KitchenBlocks {
    private KitchenBlocks() {
    }

    public static final class Counter extends StationBlock implements EntityBlock {
        public Counter(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return new KitchenBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(level);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            return useHeld(held, level, pos, player);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return open(level, pos, player);
        }
    }

    public static final class Tall extends TallStationBlock implements EntityBlock {
        public Tall(Properties properties) {
            super(properties);
        }

        @Override
        public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
            return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new KitchenBlockEntity(pos, state) : new KitchenPortBlockEntity(pos, state);
        }

        @Override
        public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
            return ticker(level);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            return useHeld(held, level, lower(state, pos), player);
        }

        @Override
        protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            return open(level, lower(state, pos), player);
        }

        private static BlockPos lower(BlockState state, BlockPos pos) {
            return state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        }
    }

    private static <T extends BlockEntity> BlockEntityTicker<T> ticker(Level level) {
        if (level.isClientSide()) {
            return null;
        }
        return (at, pos, state, entity) -> {
            if (entity instanceof KitchenBlockEntity block) {
                block.serverTick((ServerLevel) at);
            }
        };
    }

    /** Right click with something: set a bowl, churn or press on top, work a whisk, set down a tool or a feast; otherwise it is as with an empty hand. */
    static ItemInteractionResult useHeld(ItemStack held, Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof KitchenBlockEntity block)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // placing the block is the item's own business
        if (block.station() == Station.COUNTER && Block.byItem(held.getItem()) instanceof CounterToolBlock) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION;
        }
        if (!player.isSecondaryUseActive()) {
            if (block.station() == Station.COUNTER && held.is(Content.item("whisk"))) {
                if (level instanceof ServerLevel server) {
                    block.match();
                    if (block.recipe() != null && block.recipe().time().equals("whisk")) {
                        block.stroke(server);
                    } else if (player instanceof ServerPlayer serverPlayer) {
                        openMenu(block, serverPlayer);
                    }
                }
                return ItemInteractionResult.SUCCESS;
            }
            if (block.station() == Station.COUNTER && held.is(KitchenBlockEntity.TOOLS) && block.tool().isEmpty()) {
                if (!level.isClientSide()) {
                    block.setItem(KitchenBlockEntity.TOOL, held.consumeAndReturn(1, player));
                    block.sync();
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 0.9F);
                }
                return ItemInteractionResult.SUCCESS;
            }
            if (block.station() == Station.FEAST_TABLE && block.servings() == 0 && held.is(Content.item("harvest_feast"))) {
                if (!level.isClientSide()) {
                    block.serve(held);
                    level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 0.8F);
                }
                return ItemInteractionResult.SUCCESS;
            }
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Empty hand: eat from a set table, work a mortar, churn or press that is ready; sneak to open the menu instead. */
    static InteractionResult open(Level level, BlockPos pos, Player player) {
        if (!(level.getBlockEntity(pos) instanceof KitchenBlockEntity block)) {
            return InteractionResult.PASS;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }
        ServerLevel server = serverPlayer.serverLevel();
        if (!player.isSecondaryUseActive()) {
            if (block.servings() > 0) {
                if (player.canEat(Settings.eatWhenFull.get())) {
                    Buffs.eat(serverPlayer, block.eatServing());
                    server.playSound(null, pos, SoundEvents.GENERIC_EAT, SoundSource.PLAYERS, 1.0F, 1.0F);
                }
                return InteractionResult.SUCCESS;
            }
            if (block.station() == Station.COUNTER && player.getMainHandItem().isEmpty() && block.readyByHand()
                    && !block.recipe().time().equals("whisk")) {
                block.stroke(server);
                return InteractionResult.SUCCESS;
            }
        }
        openMenu(block, serverPlayer);
        return InteractionResult.SUCCESS;
    }

    private static void openMenu(KitchenBlockEntity block, ServerPlayer player) {
        KitchenContent.MENU.open(player, block.getDisplayName(),
                new KitchenMenu.Open(block.getBlockPos(), block.station().ordinal()),
                (id, inventory, opener) -> block.createMenu(id, inventory, opener));
    }

    /** A wheel of cheese set down; a knife takes a quarter at a time. */
    public static final class Wheel extends StationBlock {
        public static final IntegerProperty SLICES = IntegerProperty.create("slices", 0, 3);

        public Wheel(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(SLICES, 0));
        }

        @Override
        protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            super.createBlockStateDefinition(builder);
            builder.add(SLICES);
        }

        @Override
        protected ItemInteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
                InteractionHand hand, BlockHitResult hit) {
            if (!held.is(ButcherContent.KNIVES)) {
                return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
            }
            if (!level.isClientSide()) {
                cut(state, level, pos);
            }
            return ItemInteractionResult.SUCCESS;
        }

        void cut(BlockState state, Level level, BlockPos pos) {
            String wheel = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(this).getPath();
            popResource(level, pos, new ItemStack(Content.item(wheel.substring(0, wheel.length() - "_wheel".length()))));
            if (level instanceof ServerLevel server) {
                KitchenSounds.play(server, pos, "cheese_cut");
            }
            int slices = state.getValue(SLICES) + 1;
            if (slices > 3) {
                level.removeBlock(pos, false);
            } else {
                level.setBlockAndUpdate(pos, state.setValue(SLICES, slices).setValue(STAGE, 1));
            }
        }
    }
}
