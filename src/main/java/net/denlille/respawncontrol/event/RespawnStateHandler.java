// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.PlayerData;
import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.config.ModConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.food.FoodData;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RespawnStateHandler {

    private static final String INVULNERABLE_TICKS_KEY = "invulnerable_ticks";
    private static final double MAX_INVULNERABILITY_SECONDS = 300.0;
    private static final int MAX_FOOD = 20;

    private RespawnStateHandler() {}

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        DeathSnapshot snapshot = DeathSnapshot.get(player);
        double seconds = Math.min(ModConfig.getInvulnerabilitySeconds() * snapshot.respawnInvulnerability(), MAX_INVULNERABILITY_SECONDS);
        setInvulnerableTicks(player, (int) Math.round(seconds * 20.0));
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (!(event.player instanceof ServerPlayer player)) return;
        if (!player.isAlive()) return;

        if (DeathSnapshot.has(player)) {
            DeathSnapshot snapshot = DeathSnapshot.get(player);
            DeathSnapshot.clear(player);
            applyHealth(player, snapshot);
            applyHunger(player, snapshot);
        }

        int ticks = getInvulnerableTicks(player);
        if (ticks > 0) {
            setInvulnerableTicks(player, ticks - 1);
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (ModConfig.isBreakOnAttack()
                && event.getSource().getEntity() instanceof ServerPlayer attacker
                && attacker != event.getEntity()
                && getInvulnerableTicks(attacker) > 0) {
            setInvulnerableTicks(attacker, 0);
        }

        if (event.getEntity() instanceof ServerPlayer target
                && getInvulnerableTicks(target) > 0
                && !event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            event.setCanceled(true);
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
    }

    private static int getInvulnerableTicks(ServerPlayer player) {
        return PlayerData.peek(player).getInt(INVULNERABLE_TICKS_KEY);
    }

    private static void setInvulnerableTicks(ServerPlayer player, int ticks) {
        if (ticks > 0) {
            PlayerData.get(player).putInt(INVULNERABLE_TICKS_KEY, ticks);
        } else {
            CompoundTag data = PlayerData.peek(player);
            data.remove(INVULNERABLE_TICKS_KEY);
        }
    }
}
