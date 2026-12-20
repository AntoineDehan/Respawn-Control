// This file was made with Claude Code
package net.denlille.respawncontrol.client;

import net.denlille.respawncontrol.RespawnControl;
import net.minecraft.Util;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class ClientRespawnDelay {

    private static long endMillis = 0L;

    private ClientRespawnDelay() {}

    public static void set(long remainingMillis) {
        endMillis = remainingMillis > 0 ? Util.getMillis() + remainingMillis : 0L;
    }

    public static long remainingMillis() {
        if (endMillis == 0L) return 0L;
        return Math.max(0L, endMillis - Util.getMillis());
    }

    @SubscribeEvent
    public static void onRespawn(ClientPlayerNetworkEvent.Clone event) {
        endMillis = 0L;
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        endMillis = 0L;
    }
}
