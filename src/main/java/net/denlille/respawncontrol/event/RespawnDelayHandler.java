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

import java.util.List;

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
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;

        List<ServerPlayer> players = List.copyOf(event.getServer().getPlayerList().getPlayers());
        for (ServerPlayer player : players) {
            if (player.isAlive() || player.hasDisconnected()) continue;
            // Only ticks while the server runs and the player is online, so the
            // delay freezes on disconnect and on the single-player pause menu.
            RespawnDelay.tick(player);
            if (!RespawnDelay.isWaitingForAutoRespawn(player)) continue;
            if (RespawnDelay.remainingMillis(player) > 0) continue;
            if (player.connection.player != player) continue;

            RespawnDelay.clearAutoRespawn(player);
            player.connection.handleClientCommand(
                    new ServerboundClientCommandPacket(ServerboundClientCommandPacket.Action.PERFORM_RESPAWN));
        }
    }
}
