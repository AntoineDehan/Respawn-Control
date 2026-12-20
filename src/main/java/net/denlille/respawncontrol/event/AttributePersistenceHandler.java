// This file was made with Claude Code
package net.denlille.respawncontrol.event;

import net.denlille.respawncontrol.RespawnControl;
import net.denlille.respawncontrol.attribute.ModAttributes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AttributePersistenceHandler {

    private AttributePersistenceHandler() {}

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;

        for (RegistryObject<Attribute> attribute : ModAttributes.ALL) {
            AttributeInstance from = event.getOriginal().getAttribute(attribute.get());
            AttributeInstance to = player.getAttribute(attribute.get());
            if (from == null || to == null) continue;
            copyPermanent(from, to);
        }
    }

    private static void copyPermanent(AttributeInstance from, AttributeInstance to) {
        to.setBaseValue(from.getBaseValue());

        CompoundTag saved = from.save();
        ListTag modifiers = saved.getList("Modifiers", Tag.TAG_COMPOUND);
        for (int i = 0; i < modifiers.size(); i++) {
            AttributeModifier modifier = AttributeModifier.load(modifiers.getCompound(i));
            if (modifier != null && to.getModifier(modifier.getId()) == null) {
                to.addPermanentModifier(modifier);
            }
        }
    }
}
