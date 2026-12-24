package com.itmecasey.heirloomkitchen.neoforge;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The outline and collision of each block state: one box of the model's average size. Many boxes to a block make the game
 * slow, so thin parts that stick out (pipes, chimneys, handles) are left out.
 */
public final class ModelShapes {
    /** {x0, y0, z0, x1, y1, z1} in model units, facing north; a two-block station's box runs on past 16. */
    private static final Map<String, double[]> BOXES = Map.ofEntries(
            box("butcher_block", 0, 0, 0, 16, 14, 16),
            box("stove", 0, 0, 0, 16, 14, 16),
            box("oven", 0, 0, 0, 16, 15, 16),
            box("grill", 0.5, 0, 0.5, 15.5, 11, 15.5),
            box("kitchen_counter", 0, 0, 0, 16, 15, 16),
            box("cellar_barrel", 1, 0, 1, 15, 15, 15),
            box("wood_smoker", 1.5, 0, 2, 14.5, 29, 14),
            box("still", 0.5, 0, 3, 15.5, 11, 13),
            box("aging_rack", 0, 0, 0, 16, 32, 16),
            box("ice_box", 0.5, 0, 0.5, 15.5, 32, 15.5),
            box("larder", 0.5, 0, 1, 15.5, 32, 15.5),
            box("feast_table", 0, 0, 0, 16, 13, 16),
            box("spice_rack", 0, 0, 11, 16, 16, 16),
            // the counter tools stand a pixel down, on the counter's top
            box("mixing_bowl", 3.5, -1, 3.5, 12.5, 4.5, 12.5),
            box("butter_churn", 4, -1, 4, 12, 10, 12),
            box("cheese_press", 2, -1, 3, 14, 14, 13),
            box("mortar_and_pestle", 4.5, -1, 4.5, 11.5, 5, 11.5));
    /** Every cheese wheel, whole or cut: the wedge taken out lies beside the rest, inside the same box. */
    private static final double[] WHEEL = {2, 0, 2, 14, 7, 14};
    private static final Map<BlockState, VoxelShape> CACHE = new ConcurrentHashMap<>();

    private ModelShapes() {
    }

    private static Map.Entry<String, double[]> box(String id, double... box) {
        return Map.entry(id, box);
    }

    public static VoxelShape of(BlockState state) {
        return CACHE.computeIfAbsent(state, ModelShapes::build);
    }

    private static VoxelShape build(BlockState state) {
        String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
        double[] box = (id.endsWith("_wheel") ? WHEEL : BOXES.get(id)).clone();
        // each block of a two-block station has the part of the box inside it
        if (state.hasProperty(TallStationBlock.HALF)) {
            int lift = state.getValue(TallStationBlock.HALF) == DoubleBlockHalf.UPPER ? 16 : 0;
            box[1] = Math.max(box[1] - lift, 0);
            box[4] = Math.min(box[4] - lift, 16);
        }
        Direction facing = state.getValue(StationBlock.FACING);
        int quarters = facing == Direction.EAST ? 1 : facing == Direction.SOUTH ? 2 : facing == Direction.WEST ? 3 : 0;
        for (int q = 0; q < quarters; q++) {
            box = new double[] {16 - box[5], box[1], box[0], 16 - box[2], box[4], box[3]};
        }
        return part(box[0], box[1], box[2], box[3], box[4], box[5]);
    }

    /** A cheese wheel set on the butcher block, drawn at 0.6 of its size on the block's top; see ButcherRenderer. */
    static VoxelShape onButcherBlock() {
        return part(8 + 0.6 * (WHEEL[0] - 8), 14 + 0.6 * WHEEL[1], 8 + 0.6 * (WHEEL[2] - 8),
                8 + 0.6 * (WHEEL[3] - 8), 14 + 0.6 * WHEEL[4], 8 + 0.6 * (WHEEL[5] - 8));
    }

    private static VoxelShape part(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Shapes.box(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16);
    }
}
