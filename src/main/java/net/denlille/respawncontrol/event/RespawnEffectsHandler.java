// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.PlayerData;
import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.DeathSnapshot;
import net.denlille.respawncontrol.config.EffectSpec;
import net.denlille.respawncontrol.config.ModConfig;
import net.denlille.respawncontrol.config.RespawnType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.RespawnAnchorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RespawnEffectsHandler {

    private static final long MAX_EFFECT_TICKS = 1_000_000L;

    private RespawnEffectsHandler() {}

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent event) {
        if (event.isEndConquered()) return;
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        if (!PlayerData.isPendingRespawn(player)) return;

        RespawnType type = detectRespawnType(player);
        List<EffectSpec> effects = ModConfig.getRespawnEffects(type);
        RespawnControl.LOGGER.debug("{} respawned with type {}, {} effects to roll",
                player.getGameProfile().getName(), type.key(), effects.size());
        if (effects.isEmpty()) return;

        double multiplier = DeathSnapshot.get(player).respawnEffectDuration();
        for (EffectSpec spec : effects) {
            applyEffect(player, spec, multiplier);
        }
    }

    static RespawnType detectRespawnType(ServerPlayer player) {
        BlockPos respawnPos = player.getRespawnPosition();
        if (respawnPos == null) return RespawnType.NATURAL;

        Level level = player.level();
        if (player.getRespawnDimension() != level.dimension() || !level.isLoaded(respawnPos)) return RespawnType.DEFAULT;

        BlockState state = level.getBlockState(respawnPos);
        if (state.is(BlockTags.BEDS) || state.getBlock() instanceof BedBlock || state.isBed(level, respawnPos, player)) {
            return RespawnType.BED;
        }
        if (state.getBlock() instanceof RespawnAnchorBlock) return RespawnType.ANCHOR;
        return RespawnType.DEFAULT;
    }

    private static void applyEffect(ServerPlayer player, EffectSpec spec, double multiplier) {
        if (spec.chance() < 100 && player.getRandom().nextInt(100) >= spec.chance()) return;

        MobEffect effect = ForgeRegistries.MOB_EFFECTS.getValue(spec.id());
        if (effect == null) return;

        if (effect.isInstantenous()) {
            effect.applyInstantenousEffect(null, null, player, spec.amplifier(), 1.0);
            return;
        }

        long duration = Math.min(Math.round(spec.durationTicks() * multiplier), MAX_EFFECT_TICKS);
        if (duration <= 0) return;

        player.addEffect(new MobEffectInstance(effect, (int) duration, spec.amplifier()));
    }
}
