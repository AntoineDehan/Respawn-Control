// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.PlayerData;
import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.config.ModConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ExperienceHandler {

    private static final String XP_HANDLED_BY_OTHER_KEY = "xp_handled_by_other_mod";

    private ExperienceHandler() {}

    static void resetDeathXpState(Player player) {
        PlayerData.peek(player).remove(XP_HANDLED_BY_OTHER_KEY);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST, receiveCanceled = true)
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!appliesXpLoss(player)) return;

        if (event.isCanceled() || event.getDroppedExperience() != event.getOriginalExperience()) {
            PlayerData.get(player).putBoolean(XP_HANDLED_BY_OTHER_KEY, true);
            RespawnControl.LOGGER.debug("Another mod changed the XP drop of {}, leaving XP to it", player.getGameProfile().getName());
            return;
        }

        if (!ModConfig.isDropLostXpAsOrbs()) {
            event.setDroppedExperience(0);
            return;
        }

        long total = totalPoints(player);
        long lost = total - keptPoints(total, DeathSnapshot.get(player));
        int vanillaDrop = Math.min(player.experienceLevel * 7, 100);
        event.setDroppedExperience((int) Math.max(0, Math.min(vanillaDrop, lost)));
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Player original = event.getOriginal();
        if (!appliesXpLoss(original)) return;
        if (PlayerData.peek(original).getBoolean(XP_HANDLED_BY_OTHER_KEY)) return;
        if (!hasVanillaRestoredXp(original, player)) {
            RespawnControl.LOGGER.debug("Another mod restored the XP of {}, leaving XP to it", player.getGameProfile().getName());
            return;
        }

        long total = totalPoints(original);
        long kept = keptPoints(total, DeathSnapshot.get(original));
        if (kept >= total) {
            player.experienceLevel = original.experienceLevel;
            player.experienceProgress = original.experienceProgress;
            player.totalExperience = original.totalExperience;
        } else {
            setPoints(player, kept, original.experienceLevel);
        }
    }

    private static boolean appliesXpLoss(Player player) {
        if (player.isSpectator()) return false;
        boolean keepInventory = player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        return !keepInventory || ModConfig.isApplyWithKeepInventory();
    }

    private static boolean hasVanillaRestoredXp(Player original, Player player) {
        boolean keepInventory = original.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        if (keepInventory) {
            return player.experienceLevel == original.experienceLevel
                    && player.experienceProgress == original.experienceProgress;
        }
        return player.experienceLevel == 0 && player.experienceProgress == 0.0F;
    }

    private static long keptPoints(long total, DeathSnapshot snapshot) {
        double fraction = Mth.clamp(ModConfig.getXpRetentionPercent() / 100.0 * snapshot.xpRetention(), 0.0, 1.0);
        return (long) Math.floor(total * fraction);
    }

    private static void setPoints(Player player, long points, int maxLevel) {
        int low = 0;
        int high = Math.max(0, maxLevel);
        while (low < high) {
            int mid = (int) (((long) low + high + 1) / 2);
            if (pointsAtLevel(mid) <= points) {
                low = mid;
            } else {
                high = mid - 1;
            }
        }
        long remaining = points - pointsAtLevel(low);
        player.experienceLevel = low;
        player.experienceProgress = (float) Mth.clamp((double) remaining / xpNeededForNextLevel(low), 0.0, 0.99999);
        player.totalExperience = (int) Math.min(points, Integer.MAX_VALUE);
    }

    static long totalPoints(Player player) {
        long base = pointsAtLevel(player.experienceLevel);
        long progress = Math.round((double) player.experienceProgress * xpNeededForNextLevel(player.experienceLevel));
        return base > Long.MAX_VALUE - progress ? Long.MAX_VALUE : base + progress;
    }

    static long pointsAtLevel(int level) {
        double l = Math.max(0, level);
        if (level <= 16) return Math.round(l * l + 6 * l);
        if (level <= 31) return Math.round(2.5 * l * l - 40.5 * l + 360);
        return Math.round(4.5 * l * l - 162.5 * l + 2220);
    }

    static long xpNeededForNextLevel(int level) {
        if (level >= 30) return 112L + (level - 30L) * 9L;
        if (level >= 15) return 37L + (level - 15L) * 5L;
        return 7L + level * 2L;
    }
}
