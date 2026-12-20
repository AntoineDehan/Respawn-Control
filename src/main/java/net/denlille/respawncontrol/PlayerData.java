// This file was made with Claude Code
package net.denlille.respawncontrol;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;

public final class PlayerData {

    private static final String ROOT_KEY = RespawnControl.MODID;

    private PlayerData() {}

    public static CompoundTag get(Player player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(ROOT_KEY, Tag.TAG_COMPOUND)) {
            data.put(ROOT_KEY, new CompoundTag());
        }
        return data.getCompound(ROOT_KEY);
    }

    public static CompoundTag peek(Player player) {
        return player.getPersistentData().getCompound(ROOT_KEY);
    }
}
