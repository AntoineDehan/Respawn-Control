// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.delay.RespawnDelay;
import net.denlille.respawncontrol.network.ModNetwork;
import net.minecraft.network.protocol.game.ServerboundClientCommandPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RespawnDelayHandler {

    private RespawnDelayHandler() {}

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (player.isAlive()) return;

        long remaining = RespawnDelay.remainingMillis(player);
        if (remaining > 0) {
            ModNetwork.sendRespawnDelay(player, remaining);
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (player.isAlive() || !RespawnDelay.isWaitingForAutoRespawn(player)) return;
        if (RespawnDelay.remainingMillis(player) > 0) return;

        RespawnDelay.clearAutoRespawn(player);
        player.server.execute(() -> {
            if (player.connection.player == player && !player.isAlive()) {
                player.connection.handleClientCommand(
                        new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
            }
        });
    }
}
