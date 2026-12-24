package com.itmecasey.heirloomkitchen.neoforge;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.function.BiConsumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Every state's outline and collision: one box, the same for both, inside the model its blockstate names. */
public final class ShapeSelfTest {
    private ShapeSelfTest() {
    }

    public static void run(ServerLevel level, BiConsumer<String, Boolean> check) throws IOException {
        BlockPos pos = new BlockPos(0, 210, 16);
        for (var holder : Content.BLOCKS) {
            Block block = holder.get();
            String id = BuiltInRegistries.BLOCK.getKey(block).getPath();
            JsonObject variants = asset("blockstates/" + id + ".json").getAsJsonObject("variants");
            String wrong = "";
            for (BlockState state : block.getStateDefinition().getPossibleStates()) {
                VoxelShape shape = state.getShape(level, pos);
                if (shape.toAabbs().size() != 1) {
                    wrong = "not one box: " + state;
                } else if (Shapes.joinIsNotEmpty(shape, state.getCollisionShape(level, pos), BooleanOp.NOT_SAME)) {
                    wrong = "collision differs from outline: " + state;
                } else if (!within(shape.bounds(), expected(variants, state))) {
                    wrong = state + " is " + shape.bounds() + " but its model is " + expected(variants, state);
                }
                if (!wrong.isEmpty()) {
                    break;
                }
            }
            check.accept(id + " outline and collision are one box inside its model in every state " + wrong, wrong.isEmpty());
        }
        // a cheese wheel on the butcher block is part of the block's shape
        level.setBlockAndUpdate(pos, Content.block("butcher_block").defaultBlockState());
        ButcherBlockEntity board = (ButcherBlockEntity) level.getBlockEntity(pos);
        double bare = level.getBlockState(pos).getShape(level, pos).max(Direction.Axis.Y);
        board.place(new ItemStack(Content.item("cheddar_wheel")), 4);
        BlockState laid = level.getBlockState(pos);
        check.accept("a cheese wheel on the butcher block raises its outline and collision", bare < 0.9
                && laid.getShape(level, pos).max(Direction.Axis.Y) > 1.1
                && laid.getCollisionShape(level, pos).max(Direction.Axis.Y) > 1.1);
        check.accept("the block and the wheel on it are two boxes at most", laid.getShape(level, pos).toAabbs().size() <= 2);
        board.take();
        // the counter keeps its plain look under a tool, so its clutter does not poke through
        level.setBlockAndUpdate(pos, Content.block("kitchen_counter").defaultBlockState());
        level.setBlockAndUpdate(pos.above(), Content.block("mortar_and_pestle").defaultBlockState());
        KitchenBlockEntity counter = (KitchenBlockEntity) level.getBlockEntity(pos);
        counter.setItem(KitchenBlockEntity.INPUT, new ItemStack(Items.WHEAT, 6));
        counter.serverTick(level);
        check.accept("a counter with a tool on it keeps its plain look", level.getBlockState(pos).getValue(StationBlock.STAGE) == 0);
        counter.clearContent();
        level.setBlockAndUpdate(pos.above(), Blocks.AIR.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
    }

    private static boolean within(AABB a, AABB b) {
        double slack = 0.55 / 16;
        return a.minX > b.minX - slack && a.minY > b.minY - slack && a.minZ > b.minZ - slack
                && a.maxX < b.maxX + slack && a.maxY < b.maxY + slack && a.maxZ < b.maxZ + slack;
    }

    /** The bounds of the model shown for a state, turned as the blockstate turns it; the upper half shows the lower one's model. */
    private static AABB expected(JsonObject variants, BlockState state) throws IOException {
        boolean upper = state.hasProperty(TallStationBlock.HALF) && state.getValue(TallStationBlock.HALF) == DoubleBlockHalf.UPPER;
        BlockState drawn = upper ? state.setValue(TallStationBlock.HALF, DoubleBlockHalf.LOWER) : state;
        JsonObject variant = variants.entrySet().stream().filter(entry -> matches(entry.getKey(), drawn)).findFirst().orElseThrow()
                .getValue().getAsJsonObject();
        int quarters = variant.has("y") ? variant.get("y").getAsInt() / 90 : 0;
        double[] out = {99, 99, 99, -99, -99, -99};
        for (JsonElement element : asset("models/" + variant.get("model").getAsString().split(":")[1] + ".json").getAsJsonArray("elements")) {
            JsonObject e = element.getAsJsonObject();
            double[] part = {99, 99, 99, -99, -99, -99};
            for (int corner = 0; corner < 8; corner++) {
                double[] p = new double[3];
                for (int i = 0; i < 3; i++) {
                    p[i] = e.getAsJsonArray((corner >> i & 1) == 0 ? "from" : "to").get(i).getAsDouble();
                }
                if (e.has("rotation")) {
                    // the only rotated elements are the smoker's roof boards, turned about z
                    JsonObject r = e.getAsJsonObject("rotation");
                    JsonArray origin = r.getAsJsonArray("origin");
                    double turn = Math.toRadians(r.get("angle").getAsDouble());
                    double dx = p[0] - origin.get(0).getAsDouble();
                    double dy = p[1] - origin.get(1).getAsDouble();
                    p[0] = origin.get(0).getAsDouble() + dx * Math.cos(turn) - dy * Math.sin(turn);
                    p[1] = origin.get(1).getAsDouble() + dx * Math.sin(turn) + dy * Math.cos(turn);
                }
                for (int q = 0; q < quarters; q++) {
                    p = new double[] {16 - p[2], p[1], p[0]};
                }
                for (int i = 0; i < 3; i++) {
                    part[i] = Math.min(part[i], p[i]);
                    part[i + 3] = Math.max(part[i + 3], p[i]);
                }
            }
            // each block of a two-block station has only what is inside it
            if (state.hasProperty(TallStationBlock.HALF)) {
                int lift = upper ? 16 : 0;
                part[1] = Math.max(part[1] - lift, 0);
                part[4] = Math.min(part[4] - lift, 16);
                if (part[4] <= part[1]) {
                    continue;
                }
            }
            for (int i = 0; i < 3; i++) {
                out[i] = Math.min(out[i], part[i]);
                out[i + 3] = Math.max(out[i + 3], part[i + 3]);
            }
        }
        return new AABB(out[0] / 16, out[1] / 16, out[2] / 16, out[3] / 16, out[4] / 16, out[5] / 16);
    }

    private static boolean matches(String variant, BlockState state) {
        for (String pair : variant.split(",")) {
            String[] part = pair.split("=");
            var property = state.getBlock().getStateDefinition().getProperty(part[0]);
            if (property == null || !state.getValue(property).toString().equals(part[1])) {
                return false;
            }
        }
        return true;
    }

    private static JsonObject asset(String path) throws IOException {
        try (var in = ShapeSelfTest.class.getResourceAsStream("/assets/" + ModInfo.ID + "/" + path)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }
}
