/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.player;

import net.minecraft.world.entity.player.Player;

public final class PlayerPhaseContext {
    public final Phase phase;
    public final Player player;

    public PlayerPhaseContext(Phase phase, Player player) {
        this.phase = phase;
        this.player = player;
    }

    public enum Phase {
        START,
        END
    }
}

