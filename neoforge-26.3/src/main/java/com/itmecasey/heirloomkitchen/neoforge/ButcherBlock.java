package com.itmecasey.heirloomkitchen.neoforge;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Right-click with a food to lay it down, with a knife to chop it, with an empty hand to pick it up. */
public final class ButcherBlock extends StationBlock implements EntityBlock {
    public ButcherBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ButcherBlockEntity(pos, state);
    }

    @Override
    protected InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButcherBlockEntity block)) {
            return InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        boolean knife = held.is(ButcherContent.KNIVES);
        if (!(level instanceof ServerLevel server)) {
            // the server decides; swing when it can plausibly do something
            return knife && block.needed() > 0 || block.food().isEmpty() && !held.isEmpty()
                    ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
        }
        if (knife && !block.food().isEmpty()) {
            if (block.needed() > 0) {
                block.face(player.getDirection().getOpposite(), player.getId());
                chop(server, pos, block);
            }
            return InteractionResult.SUCCESS_SERVER;
        }
        if (block.food().isEmpty() && !held.isEmpty()) {
            Optional<RecipeHolder<ChoppingRecipe>> recipe = recipe(server, held);
            if (recipe.isPresent()) {
                block.face(player.getDirection().getOpposite(), -1);
                block.place(held.consumeAndReturn(1, player), recipe.get().value().chops());
                server.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 0.9F);
                return InteractionResult.SUCCESS_SERVER;
            }
        }
        return InteractionResult.TRY_WITH_EMPTY_HAND;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButcherBlockEntity block) || block.food().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            ItemStack taken = block.take();
            if (!player.getInventory().add(taken)) {
                popResource(level, pos.above(), taken);
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static Optional<RecipeHolder<ChoppingRecipe>> recipe(ServerLevel level, ItemStack food) {
        return level.recipeAccess().getRecipeFor(ButcherContent.TYPE.get(), new SingleRecipeInput(food), level);
    }

    /** One knife stroke: sound, crumbs, and the cut result on the last one. */
    static void chop(ServerLevel level, BlockPos pos, ButcherBlockEntity block) {
        ItemStack food = block.food();
        Optional<RecipeHolder<ChoppingRecipe>> recipe = recipe(level, food);
        if (recipe.isEmpty()) {
            return; // the recipe was removed by a reload; the food stays until picked up
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, ItemStackTemplate.fromNonEmptyStack(food)),
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.18, 0.05, 0.18, 0.04);
        level.playSound(null, pos, SoundEvents.PUMPKIN_CARVE, SoundSource.BLOCKS, 0.7F, 1.4F);
        level.playSound(null, pos, SoundEvents.WOOD_HIT, SoundSource.BLOCKS, 1.0F, 0.8F);
        block.chop(recipe.get().value().assemble(new SingleRecipeInput(food)));
    }
}
