package com.itmecasey.heirloomkitchen;

import com.itmecasey.heirloomkitchen.ModInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/** The blocks with a menu: what each holds. */
public enum Station {
    STOVE("stove", true, true, 0),
    OVEN("oven", true, true, 0),
    GRILL("grill", true, true, 0),
    COUNTER("kitchen_counter", true, false, 0),
    BARREL("cellar_barrel", true, false, 9),
    SMOKER("wood_smoker", true, true, 0),
    STILL("still", true, true, 0),
    RACK("aging_rack", true, false, 18),
    ICE_BOX("ice_box", true, false, 18),
    FEAST_TABLE("feast_table", true, false, 0),
    LARDER("larder", false, false, 27),
    SPICE_RACK("spice_rack", false, false, 9);

    public final String block;
    public final boolean recipes;
    public final boolean fuel;
    public final int storage;

    Station(String block, boolean recipes, boolean fuel, int storage) {
        this.block = block;
        this.recipes = recipes;
        this.fuel = fuel;
        this.storage = storage;
    }

    /** Whether what it holds can be seen from outside; the barrel and the ice box are shut. */
    public boolean open() {
        return this != BARREL && this != ICE_BOX;
    }

    /** The name recipes call this station by. */
    public String id() {
        return switch (this) {
            case COUNTER -> "counter";
            case BARREL -> "barrel";
            case SMOKER -> "smoker";
            case RACK -> "rack";
            default -> block;
        };
    }

    public static Station of(Block block) {
        ResourceLocation id = BuiltInRegistries.BLOCK.getKey(block);
        if (id.getNamespace().equals(ModInfo.ID)) {
            for (Station station : values()) {
                if (station.block.equals(id.getPath())) {
                    return station;
                }
            }
        }
        return null;
    }
}
