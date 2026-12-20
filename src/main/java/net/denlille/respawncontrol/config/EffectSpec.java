// This file was made with Claude Code
package net.denlille.respawncontrol.config;

import net.minecraft.resources.ResourceLocation;

public record EffectSpec(
        ResourceLocation id,
        int durationTicks,
        int amplifier,
        int chance
) {}
