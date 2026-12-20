// This file was made with Claude Code
package net.denlille.respawncontrol.delay;

import net.denlille.respawncontrol.config.ModConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.Tags;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * Decides whether a death counts as a boss fight: a boss killed the player,
 * or a living boss is within the configured radius in the same dimension.
 */
public final class BossFightDetector {

    private BossFightDetector() {}

    public static boolean isBossFight(ServerPlayer player, DamageSource source) {
        if (!ModConfig.isBossFightEnabled()) return false;

        if (source != null && (isBoss(source.getEntity()) || isBoss(source.getDirectEntity()))) return true;
        // Indirect kills, e.g. knocked into the void by the dragon: vanilla keeps the
        // last mob that hurt the player for 100 ticks.
        if (isBoss(player.getLastHurtByMob())) return true;

        double radius = ModConfig.getBossRadiusBlocks();
        if (radius <= 0.0) return false;
        // Horizontal distance over the whole build height: deaths in the void or on top of
        // a tower still count, and large arenas (the dragon circles up to 60+ blocks out) fit.
        double radiusSqr = radius * radius;
        Level level = player.level();
        AABB area = new AABB(
                player.getX() - radius, level.getMinBuildHeight() - 64, player.getZ() - radius,
                player.getX() + radius, level.getMaxBuildHeight() + 64, player.getZ() + radius);
        return !level.getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && isBoss(entity) && horizontalDistanceSqr(entity, player) <= radiusSqr).isEmpty();
    }

    private static double horizontalDistanceSqr(Entity a, Entity b) {
        double dx = a.getX() - b.getX();
        double dz = a.getZ() - b.getZ();
        return dx * dx + dz * dz;
    }

    public static boolean isBoss(Entity entity) {
        if (entity == null) return false;
        if (entity.getType().is(Tags.EntityTypes.BOSSES)) return true;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && ModConfig.isExtraBoss(id);
    }
}
