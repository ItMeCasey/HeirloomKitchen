package com.itmecasey.heirloomkitchen.neoforge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The outline and collision of each block state, built from the boxes of its model in shapes.json (scripts/shapes.py). */
public final class ModelShapes {
    private static final JsonObject MODELS = load();
    private static final Map<BlockState, VoxelShape> CACHE = new ConcurrentHashMap<>();

    private ModelShapes() {
    }

    public static VoxelShape of(BlockState state) {
        return CACHE.computeIfAbsent(state, ModelShapes::build);
    }

    private static VoxelShape build(BlockState state) {
        boolean tall = state.hasProperty(TallStationBlock.HALF);
        int lift = tall && state.getValue(TallStationBlock.HALF) == DoubleBlockHalf.UPPER ? 16 : 0;
        Direction facing = state.getValue(StationBlock.FACING);
        int quarters = facing == Direction.EAST ? 1 : facing == Direction.SOUTH ? 2 : facing == Direction.WEST ? 3 : 0;
        VoxelShape shape = Shapes.empty();
        for (JsonElement element : model(state)) {
            JsonArray a = element.getAsJsonArray();
            double[] box = new double[6];
            for (int i = 0; i < 6; i++) {
                box[i] = a.get(i).getAsDouble();
            }
            // each block of a two-block station has the part of the model inside it
            if (tall) {
                box[1] = Math.max(box[1] - lift, 0);
                box[4] = Math.min(box[4] - lift, 16);
                if (box[4] <= box[1]) {
                    continue;
                }
            }
            for (int q = 0; q < quarters; q++) {
                box = new double[] {16 - box[5], box[1], box[0], 16 - box[2], box[4], box[3]};
            }
            shape = Shapes.joinUnoptimized(shape, part(box[0], box[1], box[2], box[3], box[4], box[5]),
                    net.minecraft.world.phys.shapes.BooleanOp.OR);
        }
        return shape.optimize();
    }

    /** The boxes of the model a state shows, in model units, facing north. */
    public static JsonArray model(BlockState state) {
        String name = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath()
                + (state.getValue(StationBlock.STAGE) == 1 ? "_busy" : "_idle");
        return MODELS.getAsJsonArray(name);
    }

    /** A cheese wheel set on the butcher block, drawn at 0.6 of its size on the block's top; see ButcherRenderer. */
    static VoxelShape onButcherBlock(BlockState wheel) {
        VoxelShape shape = Shapes.empty();
        for (JsonElement element : model(wheel)) {
            JsonArray a = element.getAsJsonArray();
            double[] box = new double[6];
            for (int i = 0; i < 6; i++) {
                double v = a.get(i).getAsDouble();
                box[i] = i % 3 == 1 ? 14 + 0.6 * v : 8 + 0.6 * (v - 8);
            }
            shape = Shapes.joinUnoptimized(shape, part(box[0], box[1], box[2], box[3], box[4], box[5]),
                    net.minecraft.world.phys.shapes.BooleanOp.OR);
        }
        return shape.optimize();
    }

    private static VoxelShape part(double x0, double y0, double z0, double x1, double y1, double z1) {
        return Shapes.box(x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16);
    }

    private static JsonObject load() {
        try (InputStream in = ModelShapes.class.getResourceAsStream("/assets/" + ModInfo.ID + "/shapes.json")) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
