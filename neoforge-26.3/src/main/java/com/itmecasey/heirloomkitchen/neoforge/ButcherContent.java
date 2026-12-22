package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** The butcher block's block entity, recipe type and knife tag. */
public final class ButcherContent {
    public static final TagKey<Item> KNIVES = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(ModInfo.ID, "knives"));
    public static Supplier<BlockEntityType<ButcherBlockEntity>> BLOCK_ENTITY;
    public static Supplier<RecipeType<ChoppingRecipe>> TYPE;
    public static Supplier<RecipeSerializer<ChoppingRecipe>> SERIALIZER;

    private ButcherContent() {
    }

    static void register(Supplier<? extends net.minecraft.world.level.block.Block> block) {
        BLOCK_ENTITY = BarelyCoreRegistrations.register(ModInfo.ID, Registries.BLOCK_ENTITY_TYPE, "butcher_block",
                name -> BarelyCoreRegistrations.blockEntityType(ButcherBlockEntity::new, block.get()));
        TYPE = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_TYPE, "chopping",
                name -> new RecipeType<ChoppingRecipe>() {
                    @Override
                    public String toString() {
                        return name.toString();
                    }
                });
        SERIALIZER = BarelyCoreRegistrations.register(ModInfo.ID, Registries.RECIPE_SERIALIZER, "chopping",
                name -> new RecipeSerializer<>(ChoppingRecipe.CODEC, ChoppingRecipe.STREAM_CODEC));
    }
}
