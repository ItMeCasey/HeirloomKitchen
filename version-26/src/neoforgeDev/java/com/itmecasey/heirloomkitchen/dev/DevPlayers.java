package com.itmecasey.heirloomkitchen.dev;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

/** The stand-in player the self test acts with. */
public final class DevPlayers {
    /** Whether a lookup with no face finds nothing; other loaders hand out any container whole. */
    public static final boolean FACELESS_CLOSED = true;
    /** How a recipe on this loader asks for the meal on a plate, up to its components; null where it cannot. */
    public static final String PLATE_INGREDIENT = "\"neoforge:ingredient_type\":\"neoforge:components\",\"items\":\"heirloomkitchen:meal_plate\"";

    private DevPlayers() {
    }

    public static ServerPlayer minecraft(ServerLevel level) {
        return FakePlayerFactory.getMinecraft(level);
    }
}
