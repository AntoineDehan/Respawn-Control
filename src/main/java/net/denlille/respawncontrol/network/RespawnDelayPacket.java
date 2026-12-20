// This file was made with Claude Code
package net.denlille.respawncontrol.network;

import net.denlille.respawncontrol.client.ClientRespawnDelay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record RespawnDelayPacket(long remainingMillis) {

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarLong(Math.max(0L, remainingMillis));
    }

    public static RespawnDelayPacket decode(FriendlyByteBuf buf) {
        return new RespawnDelayPacket(buf.readVarLong());
    }

    public void handle(Supplier<NetworkEvent.Context> context) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientRespawnDelay.set(remainingMillis));
    }
}
