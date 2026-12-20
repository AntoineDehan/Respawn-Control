// This file was made with Claude Code
package net.denlille.respawncontrol;

import com.mojang.logging.LogUtils;
import net.denlille.respawncontrol.attribute.ModAttributes;
import net.denlille.respawncontrol.config.ModConfig;
import net.denlille.respawncontrol.network.ModNetwork;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(RespawnControl.MODID)
public class RespawnControl {

    public static final String MODID = "respawncontrol";
    public static final Logger LOGGER = LogUtils.getLogger();

    public RespawnControl() {
        IEventBus modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModAttributes.register(modEventBus);
        ModNetwork.register();
        modEventBus.addListener(this::commonSetup);
        LOGGER.info("Respawn Control loading...");
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        event.enqueueWork(ModConfig::load);
        LOGGER.info("Respawn Control common setup complete");
    }
}
