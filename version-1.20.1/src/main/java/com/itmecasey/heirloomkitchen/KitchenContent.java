package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.loader.Loader;
import com.itmecasey.heirloomkitchen.version.Mc;
import com.itmecasey.barelycore.api.menu.BarelyCoreMenu;
import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import com.mojang.serialization.Codec;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The components, recipe types, effects, block entity and menu. */
public final class KitchenContent {
    public static final com.itmecasey.heirloomkitchen.version.ItemData<Integer> GRADE =
            new com.itmecasey.heirloomkitchen.version.ItemData<>("grade", Codec.intRange(1, 5));
    public static final com.itmecasey.heirloomkitchen.version.ItemData<Boolean> SEASONED =
            new com.itmecasey.heirloomkitchen.version.ItemData<>("seasoned", Codec.BOOL);
    /** The game time food counts its age from. */
    public static final com.itmecasey.heirloomkitchen.version.ItemData<Long> MADE =
            new com.itmecasey.heirloomkitchen.version.ItemData<>("made", Codec.LONG);
    public static Supplier<RecipeType<CookingRecipe>> COOKING;
    public static Supplier<RecipeSerializer<CookingRecipe>> COOKING_SERIALIZER;
    public static Supplier<RecipeSerializer<ShapelessRecipe>> SHAPELESS_SERIALIZER;
    public static final com.itmecasey.heirloomkitchen.version.ItemData<Meal> MEAL =
            new com.itmecasey.heirloomkitchen.version.ItemData<>("meal", Meal.CODEC);
    /** The food a piece of sliced food was cut from. */
    public static final com.itmecasey.heirloomkitchen.version.ItemData<ResourceLocation> SOURCE =
            new com.itmecasey.heirloomkitchen.version.ItemData<>("source", ResourceLocation.CODEC);
    public static Supplier<RecipeSerializer<MealRecipe>> MEAL_SERIALIZER;
    public static Supplier<BlockEntityType<KitchenBlockEntity>> STATION;
    public static Supplier<BlockEntityType<KitchenPortBlockEntity>> PORT;
    public static BarelyCoreMenu<KitchenMenu, KitchenMenu.Open> MENU;

    private KitchenContent() {
    }

    static void register() {
        Loader.register();
        MEAL_SERIALIZER = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "meal", name -> MealRecipe.serializer());
        COOKING = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_TYPE, "cooking",
                name -> new RecipeType<CookingRecipe>() {
                    @Override
                    public String toString() {
                        return name.toString();
                    }
                });
        COOKING_SERIALIZER = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "cooking",
                name -> CookingRecipe.SERIALIZER);
        SHAPELESS_SERIALIZER = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "shapeless",
                name -> KitchenShapeless.serializer());
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.MOB_EFFECT, "slow_hunger", name -> (MobEffect) new Buffs.SlowHunger());
        BarelyCoreRegistrations.register(ModInfo.ID, Registries.MOB_EFFECT, "warmth", name -> (MobEffect) new Buffs.Warmth());
        STATION = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "station",
                name -> BarelyCoreRegistrations.blockEntityType(KitchenBlockEntity::new, Content.BLOCKS.stream().map(Supplier::get)
                        .filter(block -> Station.of(block) != null).toArray(Block[]::new)));
        PORT = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "port",
                name -> BarelyCoreRegistrations.blockEntityType(KitchenPortBlockEntity::new, Content.BLOCKS.stream().map(Supplier::get)
                        .filter(block -> block instanceof TallStationBlock || block instanceof CounterToolBlock).toArray(Block[]::new)));
        MENU = BarelyCoreMenu.register(ModInfo.ID, "station", KitchenMenu.Open.CODEC, KitchenMenu::fromNetwork);
    }
}
