// This file was made with Claude Code
package net.denlille.respawncontrol.client;

import net.denlille.respawncontrol.RespawnControl;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = RespawnControl.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class DeathScreenHandler {

    private static final String RESPAWN_KEY = "deathScreen.respawn";
    private static final long VANILLA_BUTTON_DELAY_MILLIS = 1000L;

    private static Screen trackedScreen;
    private static long screenOpenedAt;
    private static AbstractWidget respawnButton;
    private static Component originalMessage;
    private static boolean modified;

    private DeathScreenHandler() {}

    @SubscribeEvent
    public static void onInit(ScreenEvent.Init.Post event) {
        if (!(event.getScreen() instanceof DeathScreen screen)) return;

        if (trackedScreen != screen) {
            trackedScreen = screen;
            screenOpenedAt = System.currentTimeMillis();
        }
        respawnButton = null;
        modified = false;
        for (GuiEventListener listener : event.getListenersList()) {
            if (listener instanceof AbstractWidget widget && isRespawnButton(widget.getMessage())) {
                respawnButton = widget;
                originalMessage = widget.getMessage();
                break;
            }
        }
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Pre event) {
        if (event.getScreen() != trackedScreen || respawnButton == null) return;

        long remaining = ClientRespawnDelay.remainingMillis();
        if (remaining > 0) {
            respawnButton.active = false;
            respawnButton.setMessage(Component.literal(Long.toString((remaining + 999L) / 1000L)));
            modified = true;
        } else if (modified) {
            respawnButton.setMessage(originalMessage);
            if (System.currentTimeMillis() - screenOpenedAt >= VANILLA_BUTTON_DELAY_MILLIS) {
                respawnButton.active = true;
                modified = false;
            }
        }
    }

    private static boolean isRespawnButton(Component message) {
        return message.getContents() instanceof TranslatableContents contents && RESPAWN_KEY.equals(contents.getKey());
    }
}
