package com.itmecasey.heirloomkitchen.dev;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/** The stand-in player the self test acts with. */
public final class DevPlayers {
    /** Whether a lookup with no face finds nothing; other loaders hand out any container whole. */
    public static final boolean FACELESS_CLOSED = false;
    /** How a recipe on this loader asks for the meal on a plate, up to its components; null where it cannot. */
    public static final String PLATE_INGREDIENT = null;

    private static ServerPlayer player;

    private DevPlayers() {
    }

    /** Forge has no fake player: one never added to the server does the same. */
    public static ServerPlayer minecraft(ServerLevel level) {
        if (player == null || player.level() != level) {
            var profile = new GameProfile(UUID.randomUUID(), "kitchen-test");
            var server = new ServerPlayer(level.getServer(), level, profile, ClientInformation.createDefault());
            // what it is sent stays queued on a connection that never opens
            new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), server,
                    CommonListenerCookie.createInitial(profile, false));
            player = server;
        }
        return player;
    }
}
