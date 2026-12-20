// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class DeathSnapshotHandler {

    private DeathSnapshotHandler() {}

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        DeathSnapshot snapshot = DeathSnapshot.capture(player);
        snapshot.store(player);
        RespawnControl.LOGGER.debug("Captured death snapshot for {}: {}", player.getGameProfile().getName(), snapshot);
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        DeathSnapshot.copy(event.getOriginal(), player);
        RespawnControl.LOGGER.debug("Restored death snapshot for {}: {}", player.getGameProfile().getName(), DeathSnapshot.get(player));
    }
}
