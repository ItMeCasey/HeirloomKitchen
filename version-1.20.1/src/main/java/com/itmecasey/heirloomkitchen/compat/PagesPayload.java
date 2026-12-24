package com.itmecasey.heirloomkitchen.compat;

import com.itmecasey.barelycore.api.network.BarelyCorePayload;
import com.itmecasey.barelycore.api.network.BarelyCorePayloads;
import com.itmecasey.barelycore.api.network.PayloadCodec;
import com.itmecasey.barelycore.api.network.PayloadType;
import com.itmecasey.heirloomkitchen.ModInfo;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** The viewer pages, sent when a player joins and when data packs reload. */
public record PagesPayload(List<Pages.Page> pages, List<ItemStack> hidden) implements BarelyCorePayload {
    public static final PayloadType<PagesPayload> TYPE = new PayloadType<>(new ResourceLocation(ModInfo.ID, "pages"));

    public static final PayloadCodec<PagesPayload> CODEC = PayloadCodec.of((buf, payload) -> {
        buf.writeCollection(payload.pages(), PagesPayload::write);
        buf.writeCollection(payload.hidden(), FriendlyByteBuf::writeItem);
    }, buf -> new PagesPayload(buf.readList(PagesPayload::read), buf.readList(FriendlyByteBuf::readItem)));

    private static void write(FriendlyByteBuf buf, Pages.Page page) {
        buf.writeResourceLocation(page.id());
        buf.writeUtf(page.station());
        buf.writeCollection(page.inputs(), (b, choices) -> b.writeCollection(choices, FriendlyByteBuf::writeItem));
        buf.writeItem(page.tool());
        buf.writeItem(page.output());
        buf.writeUtf(page.time());
    }

    private static Pages.Page read(FriendlyByteBuf buf) {
        return new Pages.Page(buf.readResourceLocation(), buf.readUtf(), buf.readList(b -> b.readList(FriendlyByteBuf::readItem)),
                buf.readItem(), buf.readItem(), buf.readUtf());
    }

    public static void register() {
        BarelyCorePayloads.playToClient(TYPE, CODEC, (payload, player) -> Pages.set(payload.pages(), payload.hidden()));
    }

    public static void sendTo(ServerPlayer player) {
        Pages.Collected collected = Pages.collect(player.serverLevel().getServer());
        BarelyCorePayloads.sendToPlayer(player, new PagesPayload(collected.pages(), collected.hidden()));
    }

    @Override
    public PayloadType<PagesPayload> type() {
        return TYPE;
    }
}
