package com.itmecasey.heirloomkitchen.dev;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

/** The stand-in player the self test acts with: the loader's own fake player, found by name so this file serves all three. */
public final class DevPlayers {
    /** Whether a lookup with no face finds nothing. */
    public static final boolean FACELESS_CLOSED = false;
    /** How a recipe asks for the meal on a plate, up to its components; null where it cannot. */
    public static final String PLATE_INGREDIENT = null;

    private DevPlayers() {
    }

    public static ServerPlayer minecraft(ServerLevel level) {
        for (String[] found : new String[][] {{"net.neoforged.neoforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.minecraftforge.common.util.FakePlayerFactory", "getMinecraft"},
                {"net.fabricmc.fabric.api.entity.FakePlayer", "get"}}) {
            try {
                return (ServerPlayer) Class.forName(found[0]).getMethod(found[1], ServerLevel.class).invoke(null, level);
            } catch (ClassNotFoundException e) {
                // another loader's
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
        // Forge has none any more: a player that is never added to the server does the same here
        var profile = new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(), "kitchen-test");
        var made = new net.minecraft.server.level.ServerPlayer(level.getServer(), level, profile,
                net.minecraft.server.level.ClientInformation.createDefault());
        // gives the player a connection that goes nowhere, so what is sent to it is dropped
        new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND), made,
                net.minecraft.server.network.CommonListenerCookie.createInitial(profile, false));
        return made;
    }
}
