package com.itmecasey.heirloomkitchen.neoforge;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.barelycore.api.registration.BarelyCoreTabs;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ButtonBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.PressurePlateBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.UntintedParticleLeavesBlock;
import net.minecraft.world.level.block.sounds.AmbientLeavesBlockSoundPlayer;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;

/** Registers everything listed in {@code content.json}, which scripts/gen_assets.py writes from the art. Mechanics live with their blocks. */
public final class Content {
    private static final java.util.Set<String> TOOLS = java.util.Set.of("knife", "cheese_knife", "cooking_pot", "kettle",
            "whisk", "fermenting_crock", "mortar_and_pestle");
    public static final List<Supplier<Block>> BLOCKS = new ArrayList<>();
    public static final List<Supplier<Item>> ITEMS = new ArrayList<>();

    private Content() {
    }

    public static void register() {
        JsonObject content = read();
        for (JsonElement element : content.getAsJsonArray("blocks")) {
            JsonObject entry = element.getAsJsonObject();
            String id = entry.get("id").getAsString();
            String type = entry.get("type").getAsString();
            int stages = entry.has("stages") ? entry.get("stages").getAsInt() : 1;
            Supplier<Block> block = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK, id,
                    name -> create(id, type, stages, BlockBehaviour.Properties.of().setId(ResourceKey.create(Registries.BLOCK, name))));
            BLOCKS.add(block);
            if (id.equals("butcher_block")) {
                ButcherContent.register(block);
            }
            if (type.equals("countertool")) {
                item(id, properties -> new KitchenItems.CounterTool(block.get(), properties.useBlockDescriptionPrefix().stacksTo(1)));
            } else if (entry.get("item").getAsBoolean()) {
                item(id, properties -> new BlockItem(block.get(), properties.useBlockDescriptionPrefix()));
            }
        }
        // the empties first: dishes and jars name them as what comes back
        List<String> names = new ArrayList<>();
        content.getAsJsonArray("items").forEach(element -> names.add(element.getAsString()));
        names.sort(java.util.Comparator.comparing(name -> !name.startsWith("empty_")));
        names.forEach(Content::food);
        // not in ITEMS: the blank one is not a food anyone picks from a list
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, Sliced.ITEM, name -> new KitchenItems.SlicedFood(
                new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name))
                        .component(DataComponents.CONSUMABLE, Consumables.DEFAULT_FOOD)));
        for (Meal.Vessel vessel : Meal.Vessel.values()) {
            BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, vessel.item, name -> {
                Item.Properties properties = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name)).stacksTo(16)
                        .component(DataComponents.CONSUMABLE,
                                vessel == Meal.Vessel.CUP ? Consumables.DEFAULT_DRINK : Consumables.DEFAULT_FOOD);
                return new KitchenItems.Composed(properties);
            });
        }
        BarelyCoreTabs.register(ModInfo.ID, "main", Component.translatable("itemGroup." + ModInfo.ID),
                () -> ITEMS.get(0).get(), output -> ITEMS.forEach(item -> output.accept(item.get())));
    }

    private static void food(String id) {
        Foods.Food food = Foods.all().get(id);
        if (food != null) {
            item(id, properties -> {
                properties.component(DataComponents.CONSUMABLE, food.drink() ? Consumables.DEFAULT_DRINK : Consumables.DEFAULT_FOOD);
                if (food.container() != null) {
                    properties.usingConvertsTo(item(food.container())).stacksTo(16);
                    // a drink poured into another recipe leaves its container
                    if (food.drink()) {
                        properties.craftRemainder(item(food.container()));
                    }
                }
                return new KitchenItems.Dish(id, properties);
            });
        } else if (TOOLS.contains(id)) {
            item(id, properties -> new KitchenItems.Tool(properties.stacksTo(1)));
        } else if (id.endsWith("_jar") && !id.startsWith("empty_")) {
            item(id, properties -> new Item(properties.craftRemainder(item("empty_spice_jar"))));
        } else {
            item(id, Item::new);
        }
    }

    public static Block block(String path) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, path));
    }

    /** A registered item by its path, for code that needs one in particular. */
    public static Item item(String path) {
        return BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath(ModInfo.ID, path));
    }

    private static void item(String id, Function<Item.Properties, Item> factory) {
        ITEMS.add(BarelyCoreRegistrations.register(ModInfo.ID, Registries.ITEM, id,
                name -> factory.apply(new Item.Properties().setId(ResourceKey.create(Registries.ITEM, name)))));
    }

    private static Block create(String id, String type, int stages, BlockBehaviour.Properties base) {
        BlockBehaviour.Properties wood = base.strength(2.0F, 3.0F).sound(SoundType.WOOD);
        return switch (type) {
            case "cube" -> new Block(wood);
            case "pillar" -> new RotatedPillarBlock(wood);
            case "leaves" -> new UntintedParticleLeavesBlock(0.0F, ParticleTypes.CHERRY_LEAVES, AmbientLeavesBlockSoundPlayer.noAmbientSound(),
                    base.strength(0.2F).sound(SoundType.GRASS).randomTicks().noOcclusion());
            case "plant" -> new PlantBlock(base.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion());
            case "stairs" -> new StairBlock(Blocks.OAK_PLANKS.defaultBlockState(), wood) { };
            case "slab" -> new SlabBlock(wood);
            case "fence" -> new FenceBlock(wood);
            case "fence_gate" -> new FenceGateBlock(WoodType.OAK, wood);
            case "button" -> new ButtonBlock(BlockSetType.OAK, 30, base.noCollision().strength(0.5F)) { };
            case "pressure_plate" -> new PressurePlateBlock(BlockSetType.OAK, wood.noCollision()) { };
            case "door" -> new DoorBlock(BlockSetType.OAK, wood.noOcclusion()) { };
            case "trapdoor" -> new TrapDoorBlock(BlockSetType.OAK, wood.noOcclusion()) { };
            case "staged" -> StagedBlock.of(stages, wood.noOcclusion());
            case "station" -> id.equals("butcher_block") ? new ButcherBlock(wood.noOcclusion())
                    : id.endsWith("_wheel") ? new KitchenBlocks.Wheel(wood.noOcclusion()) : new KitchenBlocks.Counter(wood.noOcclusion());
            case "countertool" -> new CounterToolBlock(id, wood.noOcclusion());
            case "tall" -> new KitchenBlocks.Tall(wood.noOcclusion());
            case "crop" -> StagedBlock.of(stages, base.noCollision().instabreak().sound(SoundType.GRASS).noOcclusion());
            default -> throw new IllegalStateException("content.json has an unknown block type: " + type);
        };
    }

    private static JsonObject read() {
        String path = "/assets/" + ModInfo.ID + "/content.json";
        try (InputStream in = Content.class.getResourceAsStream(path);
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException | NullPointerException e) {
            throw new IllegalStateException("cannot read " + path, e);
        }
    }
}
