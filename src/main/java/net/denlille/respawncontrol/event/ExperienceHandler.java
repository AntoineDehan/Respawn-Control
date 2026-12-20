// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.config.ModConfig;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ExperienceHandler {

    private ExperienceHandler() {}

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        if (!event.isWasDeath()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        Player original = event.getOriginal();
        if (!appliesXpLoss(original)) return;

        long total = totalPoints(original);
        long kept = keptPoints(total, DeathSnapshot.get(original));

        player.experienceLevel = 0;
        player.experienceProgress = 0.0F;
        player.totalExperience = 0;
        if (kept > 0) {
            player.giveExperiencePoints((int) Math.min(kept, Integer.MAX_VALUE));
        }
    }

    @SubscribeEvent
    public static void onExperienceDrop(LivingExperienceDropEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!appliesXpLoss(player)) return;

        if (!ModConfig.isDropLostXpAsOrbs()) {
            event.setDroppedExperience(0);
            return;
        }

        long total = totalPoints(player);
        long lost = total - keptPoints(total, DeathSnapshot.get(player));
        int vanillaDrop = Math.min(player.experienceLevel * 7, 100);
        event.setDroppedExperience((int) Math.max(0, Math.min(vanillaDrop, lost)));
    }

    private static boolean appliesXpLoss(Player player) {
        if (player.isSpectator()) return false;
        boolean keepInventory = player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        return !keepInventory || ModConfig.isApplyWithKeepInventory();
    }

    static double retentionFraction(DeathSnapshot snapshot) {
        return Mth.clamp(ModConfig.getXpRetentionPercent() / 100.0 * snapshot.xpRetention(), 0.0, 1.0);
    }

    private static long keptPoints(long total, DeathSnapshot snapshot) {
        return (long) Math.floor(total * retentionFraction(snapshot));
    }

    static long totalPoints(Player player) {
        return pointsAtLevel(player.experienceLevel)
                + Math.round(player.experienceProgress * player.getXpNeededForNextLevel());
    }

    static long pointsAtLevel(int level) {
        double l = Math.max(0, level);
        if (level <= 16) return Math.round(l * l + 6 * l);
        if (level <= 31) return Math.round(2.5 * l * l - 40.5 * l + 360);
        return Math.round(4.5 * l * l - 162.5 * l + 2220);
    }
}
