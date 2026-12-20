// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.PlayerData;
import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.config.ModConfig;
import net.denlille.respawncontrol.delay.RespawnDelay;
import net.minecraft.network.protocol.game.ClientboundSetHealthPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RespawnStateHandler {

    private static final int MAX_FOOD = 20;

    private RespawnStateHandler() {}

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!player.isAlive()) return;

        if (PlayerData.isPendingRespawn(player)) {
            DeathSnapshot snapshot = DeathSnapshot.get(player);
            PlayerData.clearPendingRespawn(player);
            DeathSnapshot.clear(player);
            applyHealth(player, snapshot);
            applyHunger(player, snapshot);
        } else if (DeathSnapshot.has(player)) {
            DeathSnapshot.clear(player);
            RespawnDelay.clear(player);
            RespawnControl.LOGGER.debug("{} is alive without a pending respawn (revive mod or hardcore), dropped death snapshot",
                    player.getGameProfile().getName());
        }
    }

    private static void applyHealth(ServerPlayer player, DeathSnapshot snapshot) {
        double percent = ModConfig.getRespawnHealthPercent();
        double multiplier = snapshot.respawnHealth();
        if (percent == 100.0 && multiplier == 1.0) return;

        double fraction = Mth.clamp(percent / 100.0 * multiplier, 0.0, 1.0);
        player.setHealth((float) Math.max(1.0, player.getMaxHealth() * fraction));
    }

    private static void applyHunger(ServerPlayer player, DeathSnapshot snapshot) {
        int baseFood = ModConfig.getRespawnFoodLevel();
        double baseSaturation = ModConfig.getRespawnSaturation();
        double multiplier = snapshot.respawnHunger();
        if (baseFood == MAX_FOOD && baseSaturation == 5.0 && multiplier == 1.0) return;

        int food = Mth.clamp((int) Math.round(baseFood * multiplier), 0, MAX_FOOD);
        float saturation = (float) Mth.clamp(baseSaturation * multiplier, 0.0, food);
        FoodData foodData = player.getFoodData();
        foodData.setFoodLevel(food);
        foodData.setSaturation(saturation);
        player.connection.send(new ClientboundSetHealthPacket(player.getHealth(), food, saturation));
    }
}
