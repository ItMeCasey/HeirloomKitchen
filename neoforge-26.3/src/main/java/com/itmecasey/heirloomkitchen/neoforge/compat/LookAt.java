package com.itmecasey.heirloomkitchen.neoforge.compat;

import com.itmecasey.heirloomkitchen.neoforge.KitchenBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** What an info overlay says about this mod's blocks, worked out on the server and shared by Show Me What This Is and Jade. */
public final class LookAt {
    /** One line: text, a bar when {@code fraction} is not below 0, or an item with its name. */
    public record Row(Component text, float fraction, int color, ItemStack item) {
        public static final StreamCodec<RegistryFriendlyByteBuf, List<Row>> LIST_CODEC = StreamCodec.composite(
                ComponentSerialization.STREAM_CODEC, Row::text, ByteBufCodecs.FLOAT, Row::fraction, ByteBufCodecs.INT, Row::color,
                ItemStack.OPTIONAL_STREAM_CODEC, Row::item, Row::new).apply(ByteBufCodecs.list());

        static Row text(Component text) {
            return new Row(text, -1, 0, ItemStack.EMPTY);
        }

        static Row bar(Component text, double fraction, int color) {
            return new Row(text, (float) Math.min(1.0, fraction), color, ItemStack.EMPTY);
        }

        static Row item(ItemStack stack) {
            return new Row(stack.getHoverName(), -1, 0, stack.copy());
        }
    }

    private LookAt() {
    }

    /** Whether there is anything to ask the server about. */
    public static boolean covers(BlockState state, BlockEntity entity) {
        return entity instanceof KitchenBlockEntity;
    }

    /** What a station is making and how far along. */
    public static List<Row> block(Level level, BlockPos pos, BlockEntity entity) {
        List<Row> rows = new ArrayList<>();
        if (entity instanceof KitchenBlockEntity block && block.recipe() != null) {
            rows.add(Row.bar(block.recipe().result().create().getHoverName(), block.fraction(), 0xC98F4A));
        }
        return rows;
    }
}
