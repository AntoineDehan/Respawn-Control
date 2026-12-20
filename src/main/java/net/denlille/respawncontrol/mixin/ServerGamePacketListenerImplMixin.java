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
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ServerGamePacketListenerImpl.class)
public abstract class ServerGamePacketListenerImplMixin {

    /** Minimum gap between two resends of the remaining delay, in server ticks. */
    @Unique
    private static final int RESPAWNCONTROL$RESEND_INTERVAL_TICKS = 20;

    @Shadow
    public ServerPlayer player;

    @Unique
    private int respawncontrol$lastResendTick = Integer.MIN_VALUE;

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
        if (remaining <= 0) return;
        ci.cancel();

        // With doImmediateRespawn the client asks every tick and the server respawns
        // the player itself when the delay ends: nothing to tell the client.
        if (RespawnDelay.isWaitingForAutoRespawn(player)) return;

        int now = player.server.getTickCount();
        if (now - respawncontrol$lastResendTick < RESPAWNCONTROL$RESEND_INTERVAL_TICKS) return;
        respawncontrol$lastResendTick = now;
        RespawnControl.LOGGER.debug("Blocked early respawn of {} ({} ms left)", player.getGameProfile().getName(), remaining);
        ModNetwork.sendRespawnDelay(player, remaining);
    }
}
