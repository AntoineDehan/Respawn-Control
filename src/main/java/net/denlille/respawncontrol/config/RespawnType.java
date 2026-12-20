// This file was made with Claude Code
package net.denlille.respawncontrol.config;

public enum RespawnType {
    DEFAULT("default"),
    BED("bed"),
    ANCHOR("anchor"),
    NATURAL("natural");

    private final String key;

    RespawnType(String key) {
        this.key = key;
    }

    public String key() {
        return key;
    }
}
