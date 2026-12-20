// This file was made with Claude Code
package net.denlille.respawncontrol.attribute;

import net.denlille.respawncontrol.RespawnControl;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.RangedAttribute;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.List;

public final class ModAttributes {

    public static final double DEFAULT = 1.0;
    public static final double MIN = 0.0;
    public static final double MAX = 10.0;

    private static final DeferredRegister<Attribute> ATTRIBUTES =
            DeferredRegister.create(ForgeRegistries.ATTRIBUTES, RespawnControl.MODID);

    public static final RegistryObject<Attribute> RESPAWN_TIME = multiplier("respawn_time");
    public static final RegistryObject<Attribute> BOSS_RESPAWN_TIME = multiplier("boss_respawn_time");
    public static final RegistryObject<Attribute> RESPAWN_HEALTH = multiplier("respawn_health");
    public static final RegistryObject<Attribute> RESPAWN_HUNGER = multiplier("respawn_hunger");
    public static final RegistryObject<Attribute> RESPAWN_INVULNERABILITY = multiplier("respawn_invulnerability");
    public static final RegistryObject<Attribute> XP_RETENTION = multiplier("xp_retention");
    public static final RegistryObject<Attribute> RESPAWN_EFFECT_DURATION = multiplier("respawn_effect_duration");

    public static final List<RegistryObject<Attribute>> ALL = List.of(
            RESPAWN_TIME,
            BOSS_RESPAWN_TIME,
            RESPAWN_HEALTH,
            RESPAWN_HUNGER,
            RESPAWN_INVULNERABILITY,
            XP_RETENTION,
            RESPAWN_EFFECT_DURATION
    );

    private ModAttributes() {}

    private static RegistryObject<Attribute> multiplier(String name) {
        return ATTRIBUTES.register(name, () -> new RangedAttribute(
                "attribute.name." + RespawnControl.MODID + "." + name, DEFAULT, MIN, MAX).setSyncable(true));
    }

    public static void register(IEventBus modEventBus) {
        ATTRIBUTES.register(modEventBus);
        modEventBus.addListener(ModAttributes::onAttributeModification);
    }

    private static void onAttributeModification(EntityAttributeModificationEvent event) {
        for (RegistryObject<Attribute> attribute : ALL) {
            if (!event.has(EntityType.PLAYER, attribute.get())) {
                event.add(EntityType.PLAYER, attribute.get());
            }
        }
    }
}
