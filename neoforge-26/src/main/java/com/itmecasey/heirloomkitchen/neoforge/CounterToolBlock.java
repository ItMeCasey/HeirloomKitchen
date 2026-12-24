package com.itmecasey.heirloomkitchen.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A mixing bowl, butter churn, cheese press or mortar and pestle standing on the kitchen counter. The counter below does the work with it as
 * its tool; clicking the tool is clicking the counter. The counter's top is a pixel under the block, so the model and so
 * the shape reach a pixel down.
 */
public final class CounterToolBlock extends StationBlock implements EntityBlock {
    private static final int WORK_TICKS = 8;

    CounterToolBlock(Properties properties) {
        super(properties);
    }

    /** A way in from above and beside for hoppers and pipes, which the tool would otherwise block. */
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new KitchenPortBlockEntity(pos, state);
    }

    /** Shows the stroke for a moment. */
    void work(ServerLevel level, BlockPos pos, BlockState state) {
        level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_CLIENTS);
        level.scheduleTick(pos, this, WORK_TICKS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        level.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_CLIENTS);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return Station.of(level.getBlockState(pos.below()).getBlock()) == Station.COUNTER;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
            Direction side, BlockPos neighbourPos, BlockState neighbour, RandomSource random) {
        if (side == Direction.DOWN && !canSurvive(state, level, pos)) {
            return Blocks.AIR.defaultBlockState();
        }
        return super.updateShape(state, level, ticks, pos, side, neighbourPos, neighbour, random);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        return KitchenBlocks.use(held, level, pos.below(), player);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        return KitchenBlocks.open(level, pos.below(), player);
    }
}
