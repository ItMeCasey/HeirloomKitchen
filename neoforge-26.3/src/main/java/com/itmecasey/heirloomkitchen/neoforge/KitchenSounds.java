package com.itmecasey.heirloomkitchen.neoforge;

import com.itmecasey.barelycore.api.registration.BarelyCoreRegistrations;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** The mod's sound events. assets sounds.json plays each with Minecraft's own sounds, pitched. */
public final class KitchenSounds {
    /** Every event by its name in sounds.json. */
    public static final Map<String, Supplier<SoundEvent>> ALL = new LinkedHashMap<>();

    private KitchenSounds() {
    }

    static void register() {
        for (String id : new String[] {"whisk", "churn", "press", "mortar", "chop", "chop_board", "cheese_cut",
                "stove", "grill", "still", "smoker"}) {
            ALL.put(id, BarelyCoreRegistrations.register(ModInfo.ID, Registries.SOUND_EVENT, id, SoundEvent::createVariableRangeEvent));
        }
    }

    static void play(ServerLevel level, BlockPos pos, String id) {
        level.playSound(null, pos, ALL.get(id).get(), SoundSource.BLOCKS, 1.0F, 0.95F + level.getRandom().nextFloat() * 0.1F);
    }

    /** Called each tick a station is working: now and then, its own noise. Each block keeps its own beat. */
    static void working(ServerLevel level, BlockPos pos, Station station) {
        String id;
        int every;
        switch (station) {
            case STOVE -> {
                id = "stove";
                every = 50;
            }
            case GRILL -> {
                id = "grill";
                every = 40;
            }
            case STILL -> {
                id = "still";
                every = 120;
            }
            case SMOKER -> {
                id = "smoker";
                every = 60;
            }
            default -> {
                return;
            }
        }
        if (Math.floorMod(level.getGameTime() + pos.asLong(), every) == 0) {
            play(level, pos, id);
        }
    }
}
