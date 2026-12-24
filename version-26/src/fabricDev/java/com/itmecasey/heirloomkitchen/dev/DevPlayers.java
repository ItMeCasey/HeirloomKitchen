package com.itmecasey.heirloomkitchen.dev;

import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The stand-in player the self test acts with. */
public final class DevPlayers {
    /** Whether a lookup with no face finds nothing; other loaders hand out any container whole. */
    public static final boolean FACELESS_CLOSED = false;
    /** How a recipe on this loader asks for the meal on a plate, up to its components; null where it cannot. */
    public static final String PLATE_INGREDIENT = "\"fabric:type\":\"fabric:components\",\"base\":\"heirloomkitchen:meal_plate\"";

    private DevPlayers() {
    }

    public static ServerPlayer minecraft(ServerLevel level) {
        return FakePlayer.get(level);
    }
}
