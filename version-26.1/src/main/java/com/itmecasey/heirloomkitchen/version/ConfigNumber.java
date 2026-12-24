package com.itmecasey.heirloomkitchen.version;

import com.itmecasey.heirloomkitchen.neoforge.Settings;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.providers.number.NumberProvider;

/** A trade price read from the config: {@code {"type": "heirloomkitchen:config", "name": "salt_trader"}}. */
public record ConfigNumber(String name) implements NumberProvider {
    public static final MapCodec<ConfigNumber> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.STRING.fieldOf("name").forGetter(ConfigNumber::name)).apply(i, ConfigNumber::new));

    @Override
    public float getFloat(LootContext context) {
        return Settings.price(name);
    }

    @Override
    public MapCodec<ConfigNumber> codec() {
        return CODEC;
    }
}
