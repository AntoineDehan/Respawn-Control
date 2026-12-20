// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.PlayerData;
import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.delay.BossFightDetector;
import net.denlille.respawncontrol.delay.RespawnDelay;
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
        ExperienceHandler.resetDeathXpState(player);
        RespawnDelay.start(player, snapshot, BossFightDetector.isBossFight(player, event.getSource()));
        RespawnControl.LOGGER.debug("Captured death snapshot for {}: {}", player.getGameProfile().getName(), snapshot);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onDeathCancelled(LivingDeathEvent event) {
        if (!event.isCanceled()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        DeathSnapshot.clear(player);
        RespawnDelay.clear(player);
        RespawnControl.LOGGER.debug("Death of {} was cancelled by another mod, dropped death snapshot", player.getGameProfile().getName());
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        DeathSnapshot.copy(event.getOriginal(), player);
        if (player.getServer() != null && player.getServer().isHardcore()) return;
        PlayerData.markPendingRespawn(player);
        RespawnControl.LOGGER.debug("Restored death snapshot for {}: {}", player.getGameProfile().getName(), DeathSnapshot.get(player));
    }
}
