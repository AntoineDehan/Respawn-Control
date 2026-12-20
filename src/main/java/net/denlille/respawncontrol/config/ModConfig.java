// This file was made with Claude Code
package net.denlille.respawncontrol.config;

import com.electronwill.nightconfig.core.Config;
import com.electronwill.nightconfig.core.file.CommentedFileConfig;
import net.denlille.respawncontrol.RespawnControl;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class ModConfig {

    private static final String CONFIG_FILENAME = "respawncontrol.toml";
    private static final String DEFAULT_RESOURCE = "/default-respawncontrol.toml";
    private static final Set<String> EFFECT_KEYS = Set.of("id", "duration_ticks", "amplifier", "chance");

    private static double respawnDelaySeconds;
    private static double minDelaySeconds;
    private static double maxDelaySeconds;
    private static boolean applyWithImmediateRespawn;

    private static boolean bossFightEnabled;
    private static double bossFightDelaySeconds;
    private static double bossRadiusBlocks;
    private static final Set<ResourceLocation> extraBosses = new HashSet<>();

    private static double respawnHealthPercent;

    private static int respawnFoodLevel;
    private static double respawnSaturation;

    private static double invulnerabilitySeconds;
    private static boolean breakOnAttack;

    private static double xpRetentionPercent;
    private static boolean dropLostXpAsOrbs;
    private static boolean applyWithKeepInventory;

    private static final Map<RespawnType, List<EffectSpec>> respawnEffects = new EnumMap<>(RespawnType.class);

    static {
        resetToDefaults();
    }

    private ModConfig() {}

    public static void load() {
        Path configPath = FMLPaths.CONFIGDIR.get().resolve(CONFIG_FILENAME);
        try {
            if (!Files.exists(configPath)) {
                Files.createDirectories(configPath.getParent());
                copyDefaultTo(configPath);
                RespawnControl.LOGGER.info("Created default config at {}", configPath);
            }
            parse(configPath);
            RespawnControl.LOGGER.info("Respawn Control config loaded: delay={}s [{}..{}], boss_fight={} (+{}s, {} blocks), health={}%, food={}, saturation={}, invulnerability={}s, xp_retention={}%, effect_profiles={}",
                    respawnDelaySeconds, minDelaySeconds, maxDelaySeconds,
                    bossFightEnabled, bossFightDelaySeconds, bossRadiusBlocks,
                    respawnHealthPercent, respawnFoodLevel, respawnSaturation,
                    invulnerabilitySeconds, xpRetentionPercent, respawnEffects.keySet());
        } catch (Exception e) {
            RespawnControl.LOGGER.error("Failed to load Respawn Control config — using defaults", e);
            resetToDefaults();
        }
    }

    private static void copyDefaultTo(Path target) throws Exception {
        try (InputStream in = ModConfig.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException("Bundled default config not found: " + DEFAULT_RESOURCE);
            }
            Files.copy(in, target);
        }
    }

    private static void resetToDefaults() {
        respawnDelaySeconds = 0.0;
        minDelaySeconds = 0.0;
        maxDelaySeconds = 300.0;
        applyWithImmediateRespawn = false;

        bossFightEnabled = false;
        bossFightDelaySeconds = 30.0;
        bossRadiusBlocks = 192.0;
        extraBosses.clear();

        respawnHealthPercent = 100.0;

        respawnFoodLevel = 20;
        respawnSaturation = 5.0;

        invulnerabilitySeconds = 0.0;
        breakOnAttack = true;

        xpRetentionPercent = 0.0;
        dropLostXpAsOrbs = true;
        applyWithKeepInventory = false;

        respawnEffects.clear();
    }

    private static void parse(Path configPath) {
        try (CommentedFileConfig file = CommentedFileConfig.builder(configPath).build()) {
            file.load();
            resetToDefaults();
            parseDelay(file);
            parseHealth(file);
            parseHunger(file);
            parseInvulnerability(file);
            parseExperience(file);
            parseRespawnEffects(file);
        }
    }

    private static void parseDelay(Config file) {
        Config delay = section(file, "delay");
        if (delay == null) return;

        respawnDelaySeconds = readDouble(delay, "respawn_delay_seconds", "delay", 0.0, 3600.0, respawnDelaySeconds);
        minDelaySeconds = readDouble(delay, "min_delay_seconds", "delay", 0.0, 3600.0, minDelaySeconds);
        maxDelaySeconds = readDouble(delay, "max_delay_seconds", "delay", 0.0, 3600.0, maxDelaySeconds);
        if (minDelaySeconds > maxDelaySeconds) {
            RespawnControl.LOGGER.warn("Config: delay.min_delay_seconds={} above max_delay_seconds={}, using max for both",
                    minDelaySeconds, maxDelaySeconds);
            minDelaySeconds = maxDelaySeconds;
        }
        applyWithImmediateRespawn = readBoolean(delay, "apply_with_immediate_respawn", "delay", applyWithImmediateRespawn);

        Config bossFight = readField(delay, "boss_fight", Config.class, "delay.boss_fight");
        if (bossFight == null) return;

        bossFightEnabled = readBoolean(bossFight, "enabled", "delay.boss_fight", bossFightEnabled);
        bossFightDelaySeconds = readDouble(bossFight, "boss_fight_delay_seconds", "delay.boss_fight", 0.0, 3600.0, bossFightDelaySeconds);
        bossRadiusBlocks = readDouble(bossFight, "radius_blocks", "delay.boss_fight", 0.0, 512.0, bossRadiusBlocks);

        List<?> rawBosses = readField(bossFight, "extra_bosses", List.class, "delay.boss_fight.extra_bosses");
        if (rawBosses != null) {
            for (Object raw : rawBosses) {
                if (!(raw instanceof String s)) {
                    RespawnControl.LOGGER.warn("Config: extra_bosses entry '{}' is not a string, skipping", raw);
                    continue;
                }
                ResourceLocation id = ResourceLocation.tryParse(s);
                if (id == null || !ForgeRegistries.ENTITY_TYPES.containsKey(id)) {
                    RespawnControl.LOGGER.warn("Config: unknown entity '{}' in extra_bosses, skipping", s);
                    continue;
                }
                extraBosses.add(id);
            }
        }
    }

    private static void parseHealth(Config file) {
        Config health = section(file, "health");
        if (health == null) return;
        respawnHealthPercent = readDouble(health, "respawn_health_percent", "health", 1.0, 100.0, respawnHealthPercent);
    }

    private static void parseHunger(Config file) {
        Config hunger = section(file, "hunger");
        if (hunger == null) return;
        respawnFoodLevel = (int) Math.round(readDouble(hunger, "respawn_food_level", "hunger", 0.0, 20.0, respawnFoodLevel));
        respawnSaturation = readDouble(hunger, "respawn_saturation", "hunger", 0.0, 20.0, respawnSaturation);
    }

    private static void parseInvulnerability(Config file) {
        Config invulnerability = section(file, "invulnerability");
        if (invulnerability == null) return;
        invulnerabilitySeconds = readDouble(invulnerability, "invulnerability_seconds", "invulnerability", 0.0, 300.0, invulnerabilitySeconds);
        breakOnAttack = readBoolean(invulnerability, "break_on_attack", "invulnerability", breakOnAttack);
    }

    private static void parseExperience(Config file) {
        Config experience = section(file, "experience");
        if (experience == null) return;
        xpRetentionPercent = readDouble(experience, "xp_retention_percent", "experience", 0.0, 100.0, xpRetentionPercent);
        dropLostXpAsOrbs = readBoolean(experience, "drop_lost_xp_as_orbs", "experience", dropLostXpAsOrbs);
        applyWithKeepInventory = readBoolean(experience, "apply_with_keep_inventory", "experience", applyWithKeepInventory);
    }

    private static void parseRespawnEffects(Config file) {
        Config profiles = readField(file, "respawn_effects", Config.class, "respawn_effects");
        if (profiles == null) {
            RespawnControl.LOGGER.info("Config: no respawn_effects defined, no effects will be applied on respawn");
            return;
        }

        Set<String> known = new HashSet<>();
        for (RespawnType type : RespawnType.values()) {
            known.add(type.key());
            if (!profiles.contains(type.key())) continue;

            List<?> rawEffects = readField(profiles, type.key(), List.class, "respawn_effects." + type.key());
            if (rawEffects == null) {
                RespawnControl.LOGGER.warn("Config: respawn_effects.{} is not a list, ignoring it", type.key());
                continue;
            }
            List<EffectSpec> effects = parseEffects(type.key(), rawEffects);
            respawnEffects.put(type, List.copyOf(effects));
            RespawnControl.LOGGER.info("Config: loaded respawn effect profile '{}' with {} effects", type.key(), effects.size());
        }

        for (Config.Entry entry : profiles.entrySet()) {
            if (!known.contains(entry.getKey())) {
                RespawnControl.LOGGER.warn("Config: unknown respawn_effects profile '{}' (expected default, bed, anchor or natural), skipping",
                        entry.getKey());
            }
        }
    }

    private static List<EffectSpec> parseEffects(String profile, List<?> rawEffects) {
        List<EffectSpec> result = new ArrayList<>();
        if (rawEffects == null) return result;

        for (Object raw : rawEffects) {
            if (!(raw instanceof Config rawEffect)) {
                RespawnControl.LOGGER.warn("Config: respawn_effects.{} entry is not a table, skipping", profile);
                continue;
            }
            try {
                EffectSpec spec = parseSingleEffect(profile, rawEffect);
                if (spec != null) result.add(spec);
            } catch (Exception e) {
                RespawnControl.LOGGER.warn("Config: respawn_effects.{} malformed effect, skipping: {}", profile, e.toString());
            }
        }
        return result;
    }

    private static EffectSpec parseSingleEffect(String profile, Config rawEffect) {
        String where = "respawn_effects." + profile;
        for (Config.Entry entry : rawEffect.entrySet()) {
            if (!EFFECT_KEYS.contains(entry.getKey())) {
                RespawnControl.LOGGER.warn("Config: {} effect has unknown key '{}', ignoring it", where, entry.getKey());
            }
        }
        String rawId = readField(rawEffect, "id", String.class, where + ".id");
        if (rawId == null) {
            RespawnControl.LOGGER.warn("Config: {} effect missing id, skipping", where);
            return null;
        }
        ResourceLocation id = ResourceLocation.tryParse(rawId);
        if (id == null || !ForgeRegistries.MOB_EFFECTS.containsKey(id)) {
            RespawnControl.LOGGER.warn("Config: {} unknown effect id '{}', skipping", where, rawId);
            return null;
        }

        int duration = readEffectInt(rawEffect, "duration_ticks", where, 1, 1_000_000, 100);
        int amplifier = readEffectInt(rawEffect, "amplifier", where, 0, 127, 0);
        int chance = readEffectInt(rawEffect, "chance", where, 0, 100, 100);

        return new EffectSpec(id, duration, amplifier, chance);
    }

    private static int readEffectInt(Config rawEffect, String key, String where, int min, int max, int fallback) {
        Number raw = readField(rawEffect, key, Number.class, where + "." + key);
        if (raw == null) return fallback;
        double value = raw.doubleValue();
        if (Double.isNaN(value)) {
            RespawnControl.LOGGER.warn("Config: {}.{} is not a number, using {}", where, key, fallback);
            return fallback;
        }
        return (int) Math.round(clamp(value, min, max, where + "." + key));
    }

    private static Config section(Config file, String name) {
        Config section = readField(file, name, Config.class, name);
        if (section == null) {
            RespawnControl.LOGGER.warn("Config: [{}] section missing or malformed, keeping defaults", name);
        }
        return section;
    }

    private static double readDouble(Config cfg, String key, String sectionName, double min, double max, double fallback) {
        String field = sectionName + "." + key;
        Number raw = readField(cfg, key, Number.class, field);
        return raw != null ? clamp(raw.doubleValue(), min, max, field) : fallback;
    }

    private static boolean readBoolean(Config cfg, String key, String sectionName, boolean fallback) {
        Boolean raw = readField(cfg, key, Boolean.class, sectionName + "." + key);
        return raw != null ? raw : fallback;
    }

    private static <T> T readField(Config cfg, String key, Class<T> type, String fieldName) {
        Object raw = cfg.get(key);
        if (raw == null) return null;
        if (!type.isInstance(raw)) {
            RespawnControl.LOGGER.warn("Config: '{}' has type {} but expected {}, using default",
                    fieldName, raw.getClass().getSimpleName(), type.getSimpleName());
            return null;
        }
        return type.cast(raw);
    }

    private static double clamp(double value, double min, double max, String field) {
        if (value < min) {
            RespawnControl.LOGGER.warn("Config: {}={} below min {}, clamping", field, value, min);
            return min;
        }
        if (value > max) {
            RespawnControl.LOGGER.warn("Config: {}={} above max {}, clamping", field, value, max);
            return max;
        }
        return value;
    }

    public static double getRespawnDelaySeconds() {
        return respawnDelaySeconds;
    }

    public static double getMinDelaySeconds() {
        return minDelaySeconds;
    }

    public static double getMaxDelaySeconds() {
        return maxDelaySeconds;
    }

    public static boolean isApplyWithImmediateRespawn() {
        return applyWithImmediateRespawn;
    }

    public static boolean isBossFightEnabled() {
        return bossFightEnabled;
    }

    public static double getBossFightDelaySeconds() {
        return bossFightDelaySeconds;
    }

    public static double getBossRadiusBlocks() {
        return bossRadiusBlocks;
    }

    public static boolean isExtraBoss(ResourceLocation entityId) {
        return extraBosses.contains(entityId);
    }

    public static double getRespawnHealthPercent() {
        return respawnHealthPercent;
    }

    public static int getRespawnFoodLevel() {
        return respawnFoodLevel;
    }

    public static double getRespawnSaturation() {
        return respawnSaturation;
    }

    public static double getInvulnerabilitySeconds() {
        return invulnerabilitySeconds;
    }

    public static boolean isBreakOnAttack() {
        return breakOnAttack;
    }

    public static double getXpRetentionPercent() {
        return xpRetentionPercent;
    }

    public static boolean isDropLostXpAsOrbs() {
        return dropLostXpAsOrbs;
    }

    public static boolean isApplyWithKeepInventory() {
        return applyWithKeepInventory;
    }

    public static List<EffectSpec> getRespawnEffects(RespawnType type) {
        List<EffectSpec> own = respawnEffects.get(type);
        if (own != null) return own;
        return respawnEffects.getOrDefault(RespawnType.DEFAULT, List.of());
    }
}
