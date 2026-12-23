package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.heirloomkitchen.ModInfo;
import com.itmecasey.heirloomkitchen.neoforge.script.Scripts;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.CookingFuel;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.level.storage.loot.providers.number.ints.ResolvableInt;

/**
 * One block entity for every station: a tool slot, six ingredients, fuel (ice in the ice box), the result, returned
 * containers and then storage. A batch cooks or ages on a timer, or takes strokes by hand, and never burns.
 */
public final class KitchenBlockEntity extends BaseContainerBlockEntity implements WorldlyContainer {
    public static final int TOOL = 0;
    public static final int INPUT = 1;
    public static final int INPUTS = 6;
    public static final int FUEL = 7;
    public static final int OUTPUT = 8;
    public static final int LEFTOVER = 9;
    public static final int STORAGE = 10;
    public static final TagKey<Item> TOOLS = tag("tools");
    public static final TagKey<Item> ICE = tag("ice");
    public static final TagKey<Item> JARS = tag("spice_jars");
    private static final int STORAGE_INTERVAL = 100;
    /** Ticks between looks for a change in what is drawn. */
    private static final int SHOW_INTERVAL = 4;
    /** Most lots that wait behind the result slot. */
    public static final int QUEUE = 8;

    private final Station station;
    private NonNullList<ItemStack> items;
    private boolean dirty = true;
    private int lastShown;
    private Item matchedTool;
    private RecipeHolder<CookingRecipe> recipe;
    private String recipeId = "";
    private long progress;
    private int strokes;
    private long lastTick;
    private long lastStroke;
    private int fuel;
    private long iceLeft;
    private long saved;
    private int servings;
    /** Finished lots that differ from the one in the result slot, oldest first. */
    private final List<ItemStack> queue = new ArrayList<>();

    /** Permille done, batches of fuel left, and whether the batch is made by hand. */
    final ContainerData data = new ContainerData() {
        @Override
        public int get(int index) {
            if (index == 1) {
                return Math.min(Short.MAX_VALUE, fuel / Math.max(1, Settings.fuelPerBatch.get()));
            }
            CookingRecipe made = recipe == null ? null : recipe.value();
            if (made == null) {
                return 0;
            }
            return (int) (made.handsOn() ? strokes * 1000L / Settings.strokes(made.time())
                    : Math.min(1000, progress * 1000 / made.duration()));
        }

        @Override
        public void set(int index, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public KitchenBlockEntity(BlockPos pos, BlockState state) {
        super(KitchenContent.STATION.get(), pos, state);
        Station of = Station.of(state.getBlock());
        station = of == null ? Station.COUNTER : of;
        items = NonNullList.withSize(STORAGE + station.storage, ItemStack.EMPTY);
    }

    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ModInfo.ID, path));
    }

    public Station station() {
        return station;
    }

    /** How far along the batch is, 0 to 1. */
    public float fraction() {
        return data.get(0) / 1000.0F;
    }

    public int servings() {
        return servings;
    }

    public long lastStroke() {
        return lastStroke;
    }

    public String recipeId() {
        return recipeId;
    }

    public CookingRecipe recipe() {
        return recipe == null ? null : recipe.value();
    }

    public CookingRecipe.Input input() {
        List<ItemStack> inputs = new ArrayList<>(INPUTS);
        for (int i = 0; i < INPUTS; i++) {
            inputs.add(items.get(INPUT + i));
        }
        return new CookingRecipe.Input(inputs, tool());
    }

    /** The tool in use: the bowl, churn or press standing on this counter, otherwise what is in the tool slot. */
    public ItemStack tool() {
        if (station == Station.COUNTER && level != null
                && level.getBlockState(worldPosition.above()).getBlock() instanceof CounterToolBlock standing) {
            return new ItemStack(standing);
        }
        return items.get(TOOL);
    }

    /** Finds what the slots make now: the recipe using the most, preferring one that uses the tool. */
    public void match() {
        if (!(level instanceof ServerLevel server)) {
            return;
        }
        dirty = false;
        matchedTool = tool().getItem();
        RecipeHolder<CookingRecipe> best = null;
        CookingRecipe.Input input = input();
        if (station.recipes && input.inputs().stream().anyMatch(stack -> !stack.isEmpty())) {
            for (RecipeHolder<?> holder : server.getServer().getRecipeManager().getRecipes()) {
                if (holder.value() instanceof CookingRecipe made && made.station().equals(station.id()) && made.plan(input) != null
                        && (best == null || made.units() * 2 + (made.tool().isPresent() ? 1 : 0)
                                > best.value().units() * 2 + (best.value().tool().isPresent() ? 1 : 0))) {
                    @SuppressWarnings("unchecked")
                    RecipeHolder<CookingRecipe> found = (RecipeHolder<CookingRecipe>) holder;
                    best = found;
                }
            }
        }
        recipe = best;
        String id = best == null ? "" : best.id().identifier().toString();
        if (!id.equals(recipeId)) {
            // nothing burns and nothing carries over to another dish
            recipeId = id;
            progress = 0;
            strokes = 0;
        }
    }

    @Override
    public void setChanged() {
        dirty = true;
        super.setChanged();
    }

    /** The slots changed, or a tool was set on or taken off the counter. */
    private boolean stale() {
        return dirty || station == Station.COUNTER && tool().getItem() != matchedTool;
    }

    /** Whether a hand-worked batch is waiting. */
    public boolean readyByHand() {
        if (stale()) {
            match();
        }
        return recipe != null && recipe.value().handsOn() && fits();
    }

    /** One stroke of the prep tool; the last one makes the batch. */
    public void stroke(ServerLevel server) {
        if (!readyByHand()) {
            return;
        }
        strokes++;
        lastStroke = server.getGameTime();
        String time = recipe.value().time();
        KitchenSounds.play(server, worldPosition, time.equals("whisk") || time.equals("churn") || time.equals("press") ? time : "mortar");
        server.sendParticles(ParticleTypes.POOF, worldPosition.getX() + 0.5, worldPosition.getY() + 1.05, worldPosition.getZ() + 0.5,
                2, 0.15, 0.02, 0.15, 0.005);
        BlockState standing = server.getBlockState(worldPosition.above());
        if (standing.getBlock() instanceof CounterToolBlock tool) {
            tool.work(server, worldPosition.above(), standing);
        }
        if (strokes >= Settings.strokes(time)) {
            craft(server);
        }
        setChanged();
        server.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    /** Copies of the lots waiting behind the result slot, the next one first. */
    public List<ItemStack> queued() {
        return queue.stream().map(ItemStack::copy).toList();
    }

    /** How many lots wait behind the result slot. */
    public int waiting() {
        return queue.size();
    }

    /** A waiting lot, the next one first; for drawing, so it is the lot itself and is only to be looked at. */
    public ItemStack waiting(int index) {
        return queue.get(index);
    }

    /** The feast set on this table, or an empty stack. */
    public ItemStack served() {
        return served.isEmpty() && servings > 0 ? new ItemStack(Content.item("harvest_feast")) : served;
    }

    /** The lot a new batch could join: the last one waiting, or the result slot when none is. */
    private ItemStack newest() {
        return queue.isEmpty() ? items.get(OUTPUT) : queue.get(queue.size() - 1);
    }

    private static boolean joins(ItemStack lot, ItemStack made) {
        return ItemStack.isSameItemSameComponents(lot, made) && lot.getCount() + made.getCount() <= lot.getMaxStackSize();
    }

    /** Whether the batch in the slots has somewhere to go: only a full queue can stop it. */
    private boolean fits() {
        if (queue.size() < QUEUE) {
            return true;
        }
        CookingRecipe.Plan plan = recipe.value().plan(input());
        return plan != null && joins(newest(), finished(plan));
    }

    /** Joins a finished batch to the newest lot when it is exactly the same, and makes a new lot of it otherwise. */
    private void deposit(ItemStack result) {
        ItemStack last = newest();
        if (!last.isEmpty() && joins(last, result)) {
            last.grow(result.getCount());
        } else if (queue.isEmpty() && last.isEmpty()) {
            items.set(OUTPUT, result);
        } else {
            queue.add(result);
        }
    }

    /**
     * Moves the next lot up once the result slot is empty. Done on the tick rather than as the slot empties, because a
     * hopper that cannot place what it took puts it straight back.
     */
    private void promote() {
        if (items.get(OUTPUT).isEmpty() && !queue.isEmpty()) {
            items.set(OUTPUT, queue.remove(0));
            super.setChanged();
        }
    }

    /** The dish these ingredients make, graded and seasoned by them and stamped with its day. */
    private ItemStack finished(CookingRecipe.Plan plan) {
        CookingRecipe made = recipe.value();
        ItemStack result = made.result().create();
        int units = 0;
        int stars = 0;
        for (int i = 0; i < INPUTS; i++) {
            if (i != plan.seasoning()) {
                units += plan.take()[i];
                stars += plan.take()[i] * Grade.of(items.get(INPUT + i));
            }
        }
        if (units > 0 && !made.time().equals("chop")) {
            Grade.mark(result, Math.round((float) stars / units), plan.seasoning() >= 0);
        }
        // stamped now, so that it compares equal to a batch already waiting from the same day
        return Spoilage.age(result, level.getGameTime(), 0);
    }

    /** Takes the ingredients and puts the dish in the result slot, graded by what went in. */
    private void craft(ServerLevel server) {
        CookingRecipe.Plan plan = recipe.value().plan(input());
        if (plan == null || !fits()) {
            return;
        }
        ItemStack result = finished(plan);
        List<ItemStack> back = new ArrayList<>();
        for (int i = 0; i < INPUTS; i++) {
            ItemStack stack = items.get(INPUT + i);
            for (int n = 0; n < plan.take()[i]; n++) {
                ItemStackTemplate remainder = stack.getItem().getCraftingRemainder(stack);
                if (remainder != null) {
                    back.add(remainder.create());
                }
            }
            stack.shrink(plan.take()[i]);
        }
        deposit(result);
        back.forEach(this::giveBack);
        progress = 0;
        strokes = 0;
        dirty = true;
        Scripts.cooked(server, worldPosition, result);
    }

    private void giveBack(ItemStack stack) {
        ItemStack there = items.get(LEFTOVER);
        if (there.isEmpty()) {
            items.set(LEFTOVER, stack);
        } else if (ItemStack.isSameItemSameComponents(there, stack) && there.getCount() < there.getMaxStackSize()) {
            there.grow(1);
        } else {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), stack);
        }
    }

    void serverTick(ServerLevel server) {
        long now = server.getGameTime();
        long elapsed = lastTick == 0 ? 1 : Math.max(1, now - lastTick);
        lastTick = now;
        promote();
        if (now % STORAGE_INTERVAL == 0) {
            keep(server, now);
        }
        // a bowl, churn or press left in the tool slot by an earlier build is set on the counter
        if (station == Station.COUNTER && Block.byItem(items.get(TOOL).getItem()) instanceof CounterToolBlock standing
                && server.getBlockState(worldPosition.above()).isAir()) {
            server.setBlockAndUpdate(worldPosition.above(), standing.defaultBlockState()
                    .setValue(StationBlock.FACING, getBlockState().getValue(StationBlock.FACING)));
            items.set(TOOL, ItemStack.EMPTY);
            sync();
        }
        boolean busy = false;
        if (station == Station.ICE_BOX) {
            busy = chill(elapsed);
        }
        if (station.recipes) {
            if (stale()) {
                match();
            }
            if (recipe != null && !recipe.value().handsOn() && fits() && powered(server)
                    && (station != Station.ICE_BOX || iceLeft > 0)) {
                busy = true;
                KitchenSounds.working(server, worldPosition, station);
                // long batches go on while the chunk is away
                progress += Math.min(elapsed, recipe.value().duration());
                if (progress >= recipe.value().duration()) {
                    if (station.fuel) {
                        fuel -= Math.min(fuel, Settings.fuelPerBatch.get());
                    }
                    craft(server);
                    super.setChanged();
                } else if (now % 20 == 0) {
                    super.setChanged();
                }
            }
        }
        if (station == Station.FEAST_TABLE) {
            busy = servings > 0;
        }
        busy(server, busy);
        // hoppers, menus, batches and spoilage all change what is drawn; one look covers them
        if (now % SHOW_INTERVAL == 0) {
            int look = shown();
            if (look != lastShown) {
                lastShown = look;
                sync();
            }
        }
    }

    /** A number that changes with what a client draws here; a closed station's never does. */
    private int shown() {
        if (!station.open()) {
            return 0;
        }
        int look = servings;
        for (ItemStack stack : items) {
            look = 31 * look + (stack.isEmpty() ? 0 : 31 * ItemStack.hashItemAndComponents(stack) + stack.getCount());
        }
        for (ItemStack stack : queue) {
            look = 31 * look + 31 * ItemStack.hashItemAndComponents(stack) + stack.getCount();
        }
        return look;
    }

    /** Burns fuel only when there is something to cook. */
    private boolean powered(ServerLevel server) {
        if (!station.fuel || fuel >= Settings.fuelPerBatch.get()) {
            return true;
        }
        ItemStack stack = items.get(FUEL);
        while (!stack.isEmpty() && fuel < Settings.fuelPerBatch.get()) {
            int burn = ResolvableInt.getFromItem(stack, DataComponents.COOKING_FUEL, CookingFuel::burnTime, getLootContext(server, stack), 0);
            if (burn <= 0) {
                break;
            }
            ItemStackTemplate remainder = stack.getItem().getCraftingRemainder(stack);
            fuel += burn;
            stack.shrink(1);
            if (remainder != null) {
                giveBack(remainder.create());
            }
            super.setChanged();
        }
        return fuel >= Settings.fuelPerBatch.get();
    }

    private boolean chill(long elapsed) {
        iceLeft = Math.max(0, iceLeft - elapsed);
        if (iceLeft == 0 && items.get(FUEL).is(ICE)) {
            items.get(FUEL).shrink(1);
            iceLeft = Settings.days(Settings.iceDays.get());
            super.setChanged();
        }
        return false;
    }

    /** Ages what is inside, slower in cold storage. */
    private void keep(ServerLevel server, long now) {
        double rate = switch (station) {
            case LARDER -> Settings.larderRate.get();
            case BARREL -> Settings.cellarRate.get();
            case ICE_BOX -> iceLeft > 0 ? Settings.iceBoxRate.get() : 1.0;
            default -> 1.0;
        };
        if (station == Station.LARDER && worldPosition.getY() < server.getSeaLevel()
                && worldPosition.getY() < server.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, worldPosition.getX(), worldPosition.getZ()) - 4) {
            rate *= Settings.undergroundRate.get();
        }
        age(now, Math.round(STORAGE_INTERVAL * (1 - rate)));
    }

    /** Public for the self test: ages every slot, banking {@code slowed} ticks until they make a whole step. */
    public void age(long now, long slowed) {
        saved += slowed;
        long shift = 0;
        if (saved >= Spoilage.step()) {
            shift = saved - saved % Spoilage.step();
            saved -= shift;
        }
        for (int i = 0; i < items.size(); i++) {
            // an ingredient with no date yet gets none here, or the next one from a hopper could not stack onto it
            if (i < INPUT || i >= FUEL || items.get(i).has(KitchenContent.MADE.get())) {
                items.set(i, aged(items.get(i), now, shift));
            }
        }
        long by = shift;
        queue.replaceAll(lot -> aged(lot, now, by));
    }

    /** One stack after aging, leaving its bowl or bucket behind if it spoiled. */
    private ItemStack aged(ItemStack stack, long now, long shift) {
        ItemStack aged = Spoilage.age(stack, now, shift);
        if (aged != stack) {
            ItemStack back = Spoilage.container(stack);
            if (!back.isEmpty()) {
                Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY() + 1, worldPosition.getZ(), back);
            }
        }
        if (aged != stack || shift > 0 && !stack.isEmpty()) {
            super.setChanged();
        }
        return aged;
    }

    private void busy(ServerLevel server, boolean busy) {
        BlockState state = getBlockState();
        // a bowl, churn or press standing on the counter is where the work shows; the counter's own clutter would poke through it
        int stage = busy && !(server.getBlockState(worldPosition.above()).getBlock() instanceof CounterToolBlock) ? 1 : 0;
        if (state.hasProperty(StationBlock.STAGE) && state.getValue(StationBlock.STAGE) != stage) {
            server.setBlock(worldPosition, state.setValue(StationBlock.STAGE, stage), 2);
            BlockState above = server.getBlockState(worldPosition.above());
            if (state.getBlock() instanceof TallStationBlock && above.is(state.getBlock())) {
                server.setBlock(worldPosition.above(), above.setValue(StationBlock.STAGE, stage), 2);
            }
        }
    }

    /** Sets a harvest feast on the table. */
    boolean serve(ItemStack feast) {
        if (station != Station.FEAST_TABLE || servings > 0 || !feast.is(Content.item("harvest_feast"))) {
            return false;
        }
        served = feast.copyWithCount(1);
        servings = Settings.feastServings.get();
        feast.shrink(1);
        super.setChanged();
        return true;
    }

    private ItemStack served = ItemStack.EMPTY;

    /** One serving from the table, or an empty stack. */
    public ItemStack eatServing() {
        if (servings <= 0) {
            return ItemStack.EMPTY;
        }
        servings--;
        super.setChanged();
        return served.isEmpty() ? new ItemStack(Content.item("harvest_feast")) : served.copy();
    }

    @Override
    public void preRemoveSideEffects(BlockPos pos, BlockState state) {
        super.preRemoveSideEffects(pos, state);
        if (level != null) {
            queue.forEach(lot -> Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), lot));
            queue.clear();
        }
        // an untouched feast can be carried off again
        if (level != null && servings >= Settings.feastServings.get() && !served.isEmpty()) {
            Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), served);
        }
    }

    @Override
    public void clearContent() {
        super.clearContent();
        queue.clear();
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block." + ModInfo.ID + "." + station.block);
    }

    @Override
    protected NonNullList<ItemStack> getItems() {
        return items;
    }

    @Override
    protected void setItems(NonNullList<ItemStack> items) {
        this.items = items;
    }

    @Override
    public int getContainerSize() {
        return STORAGE + station.storage;
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new KitchenMenu(id, inventory, this, data, new KitchenMenu.Open(worldPosition, station.ordinal()));
    }

    /** What may go into a slot. */
    public static boolean accepts(Station station, int slot, ItemStack stack) {
        if (slot == TOOL) {
            return station.recipes && stack.is(TOOLS) && !(Block.byItem(stack.getItem()) instanceof CounterToolBlock);
        }
        if (slot < FUEL) {
            return station.recipes;
        }
        if (slot == FUEL) {
            return station.fuel ? stack.has(DataComponents.COOKING_FUEL) : station == Station.ICE_BOX && stack.is(ICE);
        }
        if (slot < STORAGE) {
            return false;
        }
        return slot - STORAGE < station.storage && (station != Station.SPICE_RACK || stack.is(JARS));
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return accepts(station, slot, stack);
    }

    /**
     * Bottom takes what is made, top feeds ingredients, sides feed fuel and tools; storage is open on every face, but the
     * aging rack's only on its sides, or what waits to age would run straight through to a hopper below.
     */
    @Override
    public int[] getSlotsForFace(Direction face) {
        // a bowl, churn or press stands on the counter, so it takes its ingredients from the sides too
        boolean fed = face == Direction.UP || station == Station.COUNTER && face != Direction.DOWN;
        return java.util.stream.IntStream.range(0, getContainerSize()).filter(slot -> slot >= STORAGE
                && (station != Station.RACK || face.getAxis().isHorizontal()) || slot < STORAGE && (face == Direction.DOWN ? slot == OUTPUT || slot == LEFTOVER
                        : fed && slot >= INPUT && slot < FUEL || face != Direction.UP && (slot == FUEL || slot == TOOL))).toArray();
    }

    /**
     * Hoppers and pipes do not spread one stack's worth over several ingredient slots, which would leave no room for the
     * other ingredients. Food of another day or grade cannot stack and takes its own slot.
     */
    @Override
    public boolean canPlaceItemThroughFace(int slot, ItemStack stack, Direction face) {
        if (!canPlaceItem(slot, stack)) {
            return false;
        }
        if (slot >= INPUT && slot < FUEL && items.get(slot).isEmpty()) {
            for (int other = INPUT; other < FUEL; other++) {
                if (ItemStack.isSameItemSameComponents(items.get(other), stack)) {
                    return false;
                }
            }
        }
        return true;
    }

    @Override
    public boolean canTakeItemThroughFace(int slot, ItemStack stack, Direction face) {
        return slot == OUTPUT || slot == LEFTOVER || slot >= STORAGE;
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        items = NonNullList.withSize(getContainerSize(), ItemStack.EMPTY);
        ContainerHelper.loadAllItems(input, items);
        queue.clear();
        input.listOrEmpty("queue", ItemStack.CODEC).forEach(queue::add);
        recipeId = input.getStringOr("recipe", "");
        progress = input.getLongOr("progress", 0L);
        strokes = input.getIntOr("strokes", 0);
        lastTick = input.getLongOr("last_tick", 0L);
        lastStroke = input.getLongOr("last_stroke", 0L);
        fuel = input.getIntOr("fuel", 0);
        iceLeft = input.getLongOr("ice", 0L);
        saved = input.getLongOr("saved", 0L);
        servings = input.getIntOr("servings", 0);
        served = input.read("served", ItemStack.CODEC).orElse(ItemStack.EMPTY);
        dirty = true;
    }

    @Override
    protected void saveAdditional(ValueOutput output) {
        super.saveAdditional(output);
        ContainerHelper.saveAllItems(output, items);
        var lots = output.list("queue", ItemStack.CODEC);
        queue.forEach(lots::add);
        output.putString("recipe", recipeId);
        output.putLong("progress", progress);
        output.putInt("strokes", strokes);
        output.putLong("last_tick", lastTick);
        output.putLong("last_stroke", lastStroke);
        output.putInt("fuel", fuel);
        output.putLong("ice", iceLeft);
        output.putLong("saved", saved);
        output.putInt("servings", servings);
        if (!served.isEmpty()) {
            output.store("served", ItemStack.CODEC, served);
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    /** Clients draw what an open station holds. */
    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    /** Keeps watching clients up to date when what they draw changes. */
    void sync() {
        if (level != null && !level.isClientSide() && station.open()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    public static boolean isContainer(Container container) {
        return container instanceof KitchenBlockEntity;
    }
}
