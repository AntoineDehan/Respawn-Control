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

/**
 * Respawn delay counted in server ticks: it only runs while the server ticks
 * and the player is connected, so it freezes on disconnect and on the
 * single-player pause menu, then resumes where it stopped.
 */
public final class RespawnDelay {

    public static final long MILLIS_PER_TICK = 50L;

    private static final String TICKS_KEY = "respawn_delay_ticks";
    private static final String AUTO_RESPAWN_KEY = "respawn_delay_auto";
    /** Wall-clock end time written by earlier builds; removed when seen. */
    private static final String LEGACY_END_KEY = "respawn_delay_end";

    private RespawnDelay() {}

    public static void start(ServerPlayer player, DeathSnapshot snapshot, boolean bossFight) {
        int delayTicks = computeDelayTicks(player, snapshot, bossFight);
        CompoundTag data = PlayerData.get(player);
        data.remove(LEGACY_END_KEY);
        if (delayTicks > 0) {
            data.putInt(TICKS_KEY, delayTicks);
            if (isImmediateRespawn(player)) {
                data.putBoolean(AUTO_RESPAWN_KEY, true);
            } else {
                data.remove(AUTO_RESPAWN_KEY);
            }
        } else {
            data.remove(TICKS_KEY);
            data.remove(AUTO_RESPAWN_KEY);
        }
        ModNetwork.sendRespawnDelay(player, delayTicks * MILLIS_PER_TICK);
        RespawnControl.LOGGER.debug("Respawn delay for {}: {} ticks (boss fight: {})",
                player.getGameProfile().getName(), delayTicks, bossFight);
    }

    public static int remainingTicks(ServerPlayer player) {
        CompoundTag data = PlayerData.peek(player);
        if (!data.contains(TICKS_KEY)) return 0;
        return Mth.clamp(data.getInt(TICKS_KEY), 0, maxTicks());
    }

    public static long remainingMillis(ServerPlayer player) {
        return remainingTicks(player) * MILLIS_PER_TICK;
    }

    /** Counts one server tick down; the key is removed when the delay ends. */
    public static void tick(ServerPlayer player) {
        CompoundTag data = PlayerData.peek(player);
        if (!data.contains(TICKS_KEY)) return;
        int remaining = remainingTicks(player) - 1;
        if (remaining > 0) {
            data.putInt(TICKS_KEY, remaining);
        } else {
            data.remove(TICKS_KEY);
        }
    }

    public static void clear(ServerPlayer player) {
        CompoundTag data = PlayerData.peek(player);
        boolean hadDelay = data.contains(TICKS_KEY) || data.contains(AUTO_RESPAWN_KEY);
        data.remove(TICKS_KEY);
        data.remove(AUTO_RESPAWN_KEY);
        data.remove(LEGACY_END_KEY);
        if (hadDelay) ModNetwork.sendRespawnDelay(player, 0L);
    }

    public static boolean isWaitingForAutoRespawn(ServerPlayer player) {
        return PlayerData.peek(player).getBoolean(AUTO_RESPAWN_KEY);
    }

    public static void clearAutoRespawn(ServerPlayer player) {
        PlayerData.peek(player).remove(AUTO_RESPAWN_KEY);
    }

    private static int computeDelayTicks(ServerPlayer player, DeathSnapshot snapshot, boolean bossFight) {
        if (player.getServer() != null && player.getServer().isHardcore()) return 0;
        if (isImmediateRespawn(player) && !ModConfig.isApplyWithImmediateRespawn()) return 0;

        double seconds = ModConfig.getRespawnDelaySeconds() * snapshot.respawnTime();
        if (bossFight) seconds += ModConfig.getBossFightDelaySeconds() * snapshot.bossRespawnTime();
        seconds = Mth.clamp(seconds, ModConfig.getMinDelaySeconds(), ModConfig.getMaxDelaySeconds());
        return (int) Math.round(seconds * 20.0);
    }

    private static int maxTicks() {
        return (int) Math.round(ModConfig.getMaxDelaySeconds() * 20.0);
    }

    private static boolean isImmediateRespawn(ServerPlayer player) {
        return player.level().getGameRules().getBoolean(GameRules.RULE_DO_IMMEDIATE_RESPAWN);
    }
}
