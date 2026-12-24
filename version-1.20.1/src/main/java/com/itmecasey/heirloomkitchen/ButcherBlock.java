package com.itmecasey.heirloomkitchen;

import net.minecraft.world.InteractionResult;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Right-click with a food to lay it down, with a knife to chop it, with an empty hand to pick it up. */
public final class ButcherBlock extends StationBlock implements EntityBlock {
    public ButcherBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ButcherBlockEntity(pos, state);
    }

    /** A cheese wheel lying on the block stands well above it, so it is part of the outline and collision. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        VoxelShape shape = super.getShape(state, level, pos, context);
        if (level.getBlockEntity(pos) instanceof ButcherBlockEntity block
                && Block.byItem(block.food().getItem()) instanceof KitchenBlocks.Wheel) {
            return Shapes.or(shape, ModelShapes.onButcherBlock());
        }
        return shape;
    }

    private InteractionResult useItemOn(ItemStack held, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButcherBlockEntity block)) {
            return null;
        }
        boolean knife = held.is(ButcherContent.KNIVES);
        if (!(level instanceof ServerLevel server)) {
            // the server decides; swing when it can plausibly do something
            return knife && block.needed() > 0 || !knife && !held.isEmpty()
                    ? InteractionResult.SUCCESS : null;
        }
        if (knife && !block.food().isEmpty()) {
            if (block.needed() > 0) {
                block.face(player.getDirection().getOpposite());
                chop(server, pos, block);
            }
            return InteractionResult.SUCCESS;
        }
        if (!held.isEmpty() && lay(server, pos, block, held, player)) {
            return InteractionResult.SUCCESS;
        }
        return null;
    }

    /** Puts one of a stack on the block, if it can be chopped or belongs with what is there. */
    static boolean lay(ServerLevel server, BlockPos pos, ButcherBlockEntity block, ItemStack held, Player player) {
        if (!takes(server, block, held)) {
            return false;
        }
        List<ItemStack> with = block.all();
        with.add(held);
        boolean first = with.size() == 1;
        if (first) {
            block.face(player == null ? Direction.NORTH : player.getDirection().getOpposite());
        }
        ItemStack one = com.itmecasey.heirloomkitchen.Clamp.consumeAndReturn(held, player);
        List<ItemStack> now = new ArrayList<>(with.subList(0, with.size() - 1));
        now.add(one);
        int needed = needed(server, now);
        if (first) {
            block.place(one, needed);
        } else {
            block.add(one, needed);
        }
        server.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, 1.0F, 0.9F);
        return true;
    }

    /** Whether this can go on the block: it can be chopped by itself, or belongs with what is there. */
    static boolean takes(ServerLevel server, ButcherBlockEntity block, ItemStack held) {
        List<ItemStack> with = block.all();
        with.add(held);
        return with.size() == 1 && cut(server, held).isPresent()
                || block.chops() == 0 && mixes(server).anyMatch(made -> covers(made, with));
    }

    /** Knife strokes what lies on the block takes; 0 when it cannot be cut as it is. */
    static int needed(ServerLevel server, List<ItemStack> items) {
        if (items.isEmpty()) {
            return 0;
        }
        if (mix(server, items).isPresent()) {
            return Settings.sliceChops.get();
        }
        return items.size() == 1 ? cut(server, items.get(0)).map(Cut::chops).orElse(0) : 0;
    }

    private static Stream<CookingRecipe> mixes(ServerLevel level) {
        return level.getServer().getRecipeManager().getRecipes().stream()
                .filter(value -> value instanceof CookingRecipe made && made.station().equals("butcher_block"))
                .map(value -> (CookingRecipe) value);
    }

    /** Whether each item fills its own ingredient of a recipe, with or without others still missing. */
    private static boolean covers(CookingRecipe made, List<ItemStack> items) {
        List<CookingRecipe.Counted> open = new ArrayList<>(made.ingredients());
        for (ItemStack item : items) {
            Optional<CookingRecipe.Counted> fill = open.stream().filter(counted -> counted.ingredient().test(item)).findFirst();
            if (fill.isEmpty()) {
                return false;
            }
            open.remove(fill.get());
        }
        return true;
    }

    private static Optional<CookingRecipe> mix(ServerLevel level, List<ItemStack> items) {
        return mixes(level).filter(made -> made.ingredients().size() == items.size() && covers(made, items)).findFirst();
    }

    private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof ButcherBlockEntity block) || block.food().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide()) {
            for (ItemStack taken : block.all()) {
                if (!player.getInventory().add(taken)) {
                    popResource(level, pos.above(), taken);
                }
            }
            block.take();
        }
        return InteractionResult.SUCCESS;
    }

    /** What the knife makes of one food, and in how many strokes. */
    private record Cut(ItemStack result, int chops) {
    }

    /** A chopping recipe's result if there is one for the food, otherwise it comes off sliced, if a recipe takes it so. */
    private static Optional<Cut> cut(ServerLevel level, ItemStack food) {
        Optional<ChoppingRecipe> recipe = level.getRecipeManager()
                .getRecipeFor(ButcherContent.TYPE.get(), new net.minecraft.world.SimpleContainer(food), level);
        if (recipe.isPresent()) {
            ChoppingRecipe made = recipe.get();
            return Optional.of(new Cut(made.assemble(new net.minecraft.world.SimpleContainer(food), level.registryAccess()), made.chops()));
        }
        return Sliced.sliceable(food) && Sliced.used(level.getServer(), food)
                ? Optional.of(new Cut(Sliced.of(food), Settings.sliceChops.get())) : Optional.empty();
    }

    /** One knife stroke: sound, crumbs, and the cut result on the last one. */
    static void chop(ServerLevel level, BlockPos pos, ButcherBlockEntity block) {
        ItemStack food = block.food();
        Optional<CookingRecipe> mixed = mix(level, block.all());
        Optional<Cut> cut = block.extras().isEmpty() ? cut(level, food) : Optional.empty();
        if (mixed.isEmpty() && cut.isEmpty()) {
            return; // the recipe was removed by a reload; the food stays until picked up
        }
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, food.copy()),
                pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 8, 0.18, 0.05, 0.18, 0.04);
        KitchenSounds.play(level, pos, "chop");
        KitchenSounds.play(level, pos, "chop_board");
        block.chop(mixed.isPresent() ? mixed.get().result().create() : cut.orElseThrow().result());
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand,
            BlockHitResult hit) {
        InteractionResult result = useItemOn(player.getItemInHand(hand), state, level, pos, player, hand, hit);
        if (result != null) {
            return result;
        }
        return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
    }
}
