package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.heirloomkitchen.neoforge.Settings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.ValidationContext;
import net.minecraft.world.level.storage.loot.providers.number.ints.ContextIntProvider;

/** A trade price read from the config: {@code {"type": "heirloomkitchen:config", "name": "salt_trader"}}. */
public record ConfigNumber(String name) implements ContextIntProvider {
    public static final MapCodec<ConfigNumber> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(ConfigNumber::name)).apply(i, ConfigNumber::new));

    @Override
    public int getIntUnsafe(LootContext context) {
        return Settings.price(name);
    }

    @Override
    public MapCodec<ConfigNumber> codec() {
        return CODEC;
    }

    @Override
    public void validate(ValidationContext context) {
    }
}
