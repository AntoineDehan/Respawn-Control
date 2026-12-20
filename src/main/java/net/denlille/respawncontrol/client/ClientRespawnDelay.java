// This file was made with Claude Code
package net.denlille.respawncontrol.client;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.delay.RespawnDelay;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Client copy of the respawn delay, counted down on client ticks like the
 * server counts it on server ticks: it stops while the game is paused.
 */
@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientRespawnDelay {

    private static long remainingTicks = 0L;

    private ClientRespawnDelay() {}

    public static void set(long remainingMillis) {
        remainingTicks = remainingMillis > 0
                ? (remainingMillis + RespawnDelay.MILLIS_PER_TICK - 1) / RespawnDelay.MILLIS_PER_TICK
                : 0L;
    }

    public static long remainingMillis() {
        return remainingTicks * RespawnDelay.MILLIS_PER_TICK;
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || remainingTicks <= 0) return;
        if (Minecraft.getInstance().isPaused()) return;
        remainingTicks--;
    }

    @SubscribeEvent
    public static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
        remainingTicks = 0L;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        remainingTicks = 0L;
    }
}
