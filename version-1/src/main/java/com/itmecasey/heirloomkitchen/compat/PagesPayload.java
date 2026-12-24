package com.itmecasey.heirloomkitchen.compat;

import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
// core-bypass: BarelyCorePayloads takes vanilla payload types
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The viewer pages, sent when a player joins and when data packs reload. */
// core-bypass: the payload type itself; registering and sending go through BarelyCorePayloads
public record PagesPayload(List<Pages.Page> pages, List<ItemStack> hidden) implements CustomPacketPayload {
    // core-bypass: the payload type itself
    public static final CustomPacketPayload.Type<PagesPayload> TYPE =
            // core-bypass: BarelyCorePayloads takes vanilla payload types
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(ModInfo.ID, "pages"));

    private static final StreamCodec<RegistryFriendlyByteBuf, List<ItemStack>> STACKS = ItemStack.OPTIONAL_STREAM_CODEC
            .apply(ByteBufCodecs.list());

    private static final StreamCodec<RegistryFriendlyByteBuf, Pages.Page> PAGE = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC.cast(), Pages.Page::id, ByteBufCodecs.STRING_UTF8.cast(), Pages.Page::station,
            STACKS.apply(ByteBufCodecs.list()), Pages.Page::inputs, ItemStack.OPTIONAL_STREAM_CODEC, Pages.Page::tool,
            ItemStack.OPTIONAL_STREAM_CODEC, Pages.Page::output, ByteBufCodecs.STRING_UTF8.cast(), Pages.Page::time, Pages.Page::new);

    public static final StreamCodec<RegistryFriendlyByteBuf, PagesPayload> CODEC = StreamCodec.composite(
            PAGE.apply(ByteBufCodecs.list()), PagesPayload::pages, STACKS, PagesPayload::hidden, PagesPayload::new);

    public static void register() {
        BarelyCorePayloads.playToClient(TYPE, CODEC, (payload, player) -> Pages.set(payload.pages(), payload.hidden()));
    }

    public static void sendTo(ServerPlayer player) {
        Pages.Collected collected = Pages.collect(player.level().getServer());
        BarelyCorePayloads.sendToPlayer(player, new PagesPayload(collected.pages(), collected.hidden()));
    }

    @Override
    // core-bypass: the payload type itself
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
