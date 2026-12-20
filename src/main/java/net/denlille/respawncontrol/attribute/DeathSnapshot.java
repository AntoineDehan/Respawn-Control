// This file was made with Claude Code
package net.denlille.respawncontrol.attribute;

import net.denlille.respawncontrol.PlayerData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.registries.RegistryObject;

public record DeathSnapshot(
        double respawnTime,
        double bossRespawnTime,
        double respawnHealth,
        double respawnHunger,
        double respawnInvulnerability,
        double xpRetention,
        double respawnEffectDuration
) {

    public static final DeathSnapshot NEUTRAL = new DeathSnapshot(
            ModAttributes.DEFAULT, ModAttributes.DEFAULT, ModAttributes.DEFAULT, ModAttributes.DEFAULT,
            ModAttributes.DEFAULT, ModAttributes.DEFAULT, ModAttributes.DEFAULT);

    private static final String SNAPSHOT_KEY = "death_snapshot";

    public static DeathSnapshot capture(Player player) {
        return new DeathSnapshot(
                read(player, ModAttributes.RESPAWN_TIME),
                read(player, ModAttributes.BOSS_RESPAWN_TIME),
                read(player, ModAttributes.RESPAWN_HEALTH),
                read(player, ModAttributes.RESPAWN_HUNGER),
                read(player, ModAttributes.RESPAWN_INVULNERABILITY),
                read(player, ModAttributes.XP_RETENTION),
                read(player, ModAttributes.RESPAWN_EFFECT_DURATION)
        );
    }

    private static double read(Player player, RegistryObject<Attribute> attribute) {
        AttributeInstance instance = player.getAttribute(attribute.get());
        return instance != null ? instance.getValue() : ModAttributes.DEFAULT;
    }

    public void store(Player player) {
        PlayerData.get(player).put(SNAPSHOT_KEY, save());
    }

    public static boolean has(Player player) {
        return PlayerData.peek(player).contains(SNAPSHOT_KEY, Tag.TAG_COMPOUND);
    }

    public static DeathSnapshot get(Player player) {
        CompoundTag root = PlayerData.peek(player);
        if (!root.contains(SNAPSHOT_KEY, Tag.TAG_COMPOUND)) {
            return NEUTRAL;
        }
        return load(root.getCompound(SNAPSHOT_KEY));
    }

    public static void copy(Player from, Player to) {
        CompoundTag fromRoot = PlayerData.peek(from);
        if (fromRoot.contains(SNAPSHOT_KEY, Tag.TAG_COMPOUND)) {
            PlayerData.get(to).put(SNAPSHOT_KEY, fromRoot.getCompound(SNAPSHOT_KEY).copy());
        }
    }

    public static void clear(Player player) {
        PlayerData.peek(player).remove(SNAPSHOT_KEY);
    }

    private CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putDouble("respawn_time", respawnTime);
        tag.putDouble("boss_respawn_time", bossRespawnTime);
        tag.putDouble("respawn_health", respawnHealth);
        tag.putDouble("respawn_hunger", respawnHunger);
        tag.putDouble("respawn_invulnerability", respawnInvulnerability);
        tag.putDouble("xp_retention", xpRetention);
        tag.putDouble("respawn_effect_duration", respawnEffectDuration);
        return tag;
    }

    private static DeathSnapshot load(CompoundTag tag) {
        return new DeathSnapshot(
                readOrDefault(tag, "respawn_time"),
                readOrDefault(tag, "boss_respawn_time"),
                readOrDefault(tag, "respawn_health"),
                readOrDefault(tag, "respawn_hunger"),
                readOrDefault(tag, "respawn_invulnerability"),
                readOrDefault(tag, "xp_retention"),
                readOrDefault(tag, "respawn_effect_duration")
        );
    }

    private static double readOrDefault(CompoundTag tag, String key) {
        return tag.contains(key, Tag.TAG_DOUBLE) ? tag.getDouble(key) : ModAttributes.DEFAULT;
    }
}
