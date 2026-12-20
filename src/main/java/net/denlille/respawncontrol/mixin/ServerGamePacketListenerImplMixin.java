// This file was made with Claude Code
package net.denlille.respawncontrol.mixin;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.delay.RespawnDelay;
import net.denlille.respawncontrol.network.ModNetwork;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    @Shadow
    public ServerPlayer player;

    @Inject(
            method = "handleClientCommand",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true
    )
    private void respawncontrol$blockEarlyRespawn(ServerboundClientCommandPacket packet, CallbackInfo ci) {
        if (packet.getAction() != ServerboundClientCommandPacket.Action.PERFORM_RESPAWN) return;
        if (player.wonGame || player.getHealth() > 0.0F) return;

        long remaining = RespawnDelay.remainingMillis(player);
        if (remaining > 0) {
            RespawnControl.LOGGER.debug("Blocked early respawn of {} ({} ms left)", player.getGameProfile().getName(), remaining);
            ModNetwork.sendRespawnDelay(player, remaining);
            ci.cancel();
        }
    }
}
