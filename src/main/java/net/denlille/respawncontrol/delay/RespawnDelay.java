// This file was made with Claude Code
package net.denlille.respawncontrol.delay;

import net.denlille.respawncontrol.PlayerData;
import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.config.ModConfig;
import net.denlille.respawncontrol.network.ModNetwork;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.level.GameRules;

public final class RespawnDelay {

    private static final String END_KEY = "respawn_delay_end";
    private static final String AUTO_RESPAWN_KEY = "respawn_delay_auto";

    private RespawnDelay() {}

    public static void start(ServerPlayer player, DeathSnapshot snapshot, boolean bossFight) {
        long delayMillis = computeDelayMillis(player, snapshot, bossFight);
        CompoundTag data = PlayerData.get(player);
        if (delayMillis > 0) {
            data.putLong(END_KEY, System.currentTimeMillis() + delayMillis);
            if (isImmediateRespawn(player)) {
                data.putBoolean(AUTO_RESPAWN_KEY, true);
            } else {
                data.remove(AUTO_RESPAWN_KEY);
            }
        } else {
            data.remove(END_KEY);
            data.remove(AUTO_RESPAWN_KEY);
        }
        ModNetwork.sendRespawnDelay(player, delayMillis);
        RespawnControl.LOGGER.debug("Respawn delay for {}: {} ms (boss fight: {})", player.getGameProfile().getName(), delayMillis, bossFight);
    }

    public static long remainingMillis(ServerPlayer player) {
        CompoundTag data = PlayerData.peek(player);
        if (!data.contains(END_KEY)) return 0L;
        long remaining = Math.max(0L, data.getLong(END_KEY) - System.currentTimeMillis());
        return Math.min(remaining, Math.round(ModConfig.getMaxDelaySeconds() * 1000.0));
    }

    public static void clear(ServerPlayer player) {
        CompoundTag data = PlayerData.peek(player);
        if (!data.contains(END_KEY) && !data.contains(AUTO_RESPAWN_KEY)) return;
        data.remove(END_KEY);
        data.remove(AUTO_RESPAWN_KEY);
        ModNetwork.sendRespawnDelay(player, 0L);
    }

    public static boolean isWaitingForAutoRespawn(ServerPlayer player) {
        return PlayerData.peek(player).getBoolean(AUTO_RESPAWN_KEY);
    }

    public static void clearAutoRespawn(ServerPlayer player) {
        PlayerData.peek(player).remove(AUTO_RESPAWN_KEY);
    }

    private static long computeDelayMillis(ServerPlayer player, DeathSnapshot snapshot, boolean bossFight) {
        if (player.getServer() != null && player.getServer().isHardcore()) return 0L;
        if (isImmediateRespawn(player) && !ModConfig.isApplyWithImmediateRespawn()) return 0L;

        double seconds = ModConfig.getRespawnDelaySeconds() * snapshot.respawnTime();
        if (bossFight) seconds += ModConfig.getBossFightDelaySeconds() * snapshot.bossRespawnTime();
        seconds = Mth.clamp(seconds, ModConfig.getMinDelaySeconds(), ModConfig.getMaxDelaySeconds());
        return Math.round(seconds * 1000.0);
    }

    private static boolean isImmediateRespawn(ServerPlayer player) {
        return player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN);
    }
}
