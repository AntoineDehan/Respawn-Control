// This file was made with Claude Code
package net.denlille.respawncontrol.network;

import net.denlille.respawncontrol.RespawnControl;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {

    private static final String PROTOCOL_VERSION = "1";

    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(RespawnControl.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private ModNetwork() {}

    public static void register() {
        CHANNEL.messageBuilder(RespawnDelayPacket.class, 0, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(RespawnDelayPacket::encode)
                .decoder(RespawnDelayPacket::decode)
                .consumerMainThread(RespawnDelayPacket::handle)
                .add();
    }

    public static void sendRespawnDelay(ServerPlayer player, long remainingMillis) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new RespawnDelayPacket(remainingMillis));
    }
}
