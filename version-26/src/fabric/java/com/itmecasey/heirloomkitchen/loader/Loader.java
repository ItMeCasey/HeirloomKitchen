package com.itmecasey.heirloomkitchen.loader;

import com.itmecasey.heirloomkitchen.KitchenPortBlockEntity;
// core-bypass: see the fallback below
import net.fabricmc.fabric.api.transfer.v1.item.ContainerStorage;
// core-bypass: see the fallback below
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import com.itmecasey.barelycore.api.entity.BarelyCoreEntities;
import com.itmecasey.heirloomkitchen.ModInfo;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.player.Player;
import com.itmecasey.heirloomkitchen.fabric.EasyRecipesCondition;
import com.itmecasey.heirloomkitchen.fabric.SlicedIngredient;
// core-bypass: Barely Core has no custom ingredient types
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredientSerializer;
// core-bypass: Barely Core has no load conditions
import net.fabricmc.fabric.api.resource.conditions.v1.ResourceConditions;
import net.minecraft.world.item.crafting.Ingredient;

/** What Fabric does its own way: the sliced ingredient and the easy recipes condition. */
public final class Loader {
    private static BarelyCoreEntities.Data<CompoundTag> saved;

    private Loader() {
    }

    public static void register() {
        CustomIngredientSerializer.register(SlicedIngredient.SERIALIZER);
        ResourceConditions.register(EasyRecipesCondition.TYPE);
        // core-bypass: Fabric keeps one item lookup per block, and both halves of a tall station are one block, so
        // Barely Core's lookup for the upper half is never asked; this answers for it
        ItemStorage.SIDED.registerFallback((level, pos, state, entity, side) ->
                side != null && entity instanceof KitchenPortBlockEntity port && port.station() != null
                        ? ContainerStorage.of(port.station(), side) : null);
        saved = BarelyCoreEntities.data(ModInfo.ID, "saved", CompoundTag.CODEC, ByteBufCodecs.COMPOUND_TAG.cast());
    }

    /** The food ingredient inside a sliced one, or null. */
    public static Ingredient slicedOf(Ingredient ingredient) {
        return ingredient.getCustomIngredient() instanceof SlicedIngredient sliced ? sliced.of() : null;
    }

    /** What is kept on a player between visits. */
    public static CompoundTag savedData(Player player) {
        CompoundTag tag = saved.get(player);
        if (tag == null) {
            tag = new CompoundTag();
            saved.set(player, tag);
        }
        return tag;
    }
}
