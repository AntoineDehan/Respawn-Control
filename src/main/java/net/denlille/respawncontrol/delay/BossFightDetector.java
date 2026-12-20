// This file was made with Claude Code
package net.denlille.respawncontrol.delay;

import net.denlille.respawncontrol.config.ModConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
        double radiusSqr = radius * radius;
        AABB area = player.getBoundingBox().inflate(radius);
        return !player.level().getEntitiesOfClass(LivingEntity.class, area,
                entity -> entity.isAlive() && isBoss(entity) && entity.distanceToSqr(player) <= radiusSqr).isEmpty();
    }

    public static boolean isBoss(Entity entity) {
        if (entity == null) return false;
        if (entity.getType().is(Tags.EntityTypes.BOSSES)) return true;
        ResourceLocation id = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return id != null && ModConfig.isExtraBoss(id);
    }
}
