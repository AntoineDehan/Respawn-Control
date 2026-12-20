// This file was made with Claude Code
package net.denlille.respawncontrol.client;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.ModAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class TooltipColorHandler {

    private static final String PLUS_PREFIX = "attribute.modifier.plus.";
    private static final String TAKE_PREFIX = "attribute.modifier.take.";

    private TooltipColorHandler() {}

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        List<Component> lines = event.getToolTip();
        for (int i = 0; i < lines.size(); i++) {
            Component line = lines.get(i);
            if (!(line.getContents() instanceof TranslatableContents contents)) continue;

            String key = contents.getKey();
            boolean plus = key.startsWith(PLUS_PREFIX);
            boolean take = key.startsWith(TAKE_PREFIX);
            if (!plus && !take) continue;

            String attributeKey = attributeKey(contents.getArgs());
            if (attributeKey == null) continue;

            ChatFormatting color = colorFor(attributeKey, plus);
            if (color != null) {
                lines.set(i, line.copy().withStyle(color));
            }
        }
    }

    private static String attributeKey(Object[] args) {
        if (args.length < 2 || !(args[1] instanceof Component name)) return null;
        if (!(name.getContents() instanceof TranslatableContents contents)) return null;
        return contents.getKey();
    }

    private static ChatFormatting colorFor(String attributeKey, boolean plus) {
        if (attributeKey.equals(ModAttributes.RESPAWN_TIME.get().getDescriptionId())
                || attributeKey.equals(ModAttributes.BOSS_RESPAWN_TIME.get().getDescriptionId())) {
            return plus ? ChatFormatting.RED : ChatFormatting.BLUE;
        }
        if (attributeKey.equals(ModAttributes.RESPAWN_EFFECT_DURATION.get().getDescriptionId())) {
            return ChatFormatting.GRAY;
        }
        return null;
    }
}
