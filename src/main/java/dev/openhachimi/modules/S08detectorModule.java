/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.hud.Notifications;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundPlayerPositionPacket;

public class S08detectorModule
extends Module {
    private long lastFlagTick = -1L;

    public S08detectorModule() {
        super("S08Detector", Category.MISC);
        this.subscribeIncoming(this::hIncomingPacket);
    }

    private boolean hIncomingPacket(Packet<?> packet) {
        if (packet instanceof ClientboundPlayerPositionPacket) {
            long currentTick;
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.level != null && (currentTick = mc.level.getGameTime()) != this.lastFlagTick) {
                Notifications.show("Detected S08!", Notifications.NotificationType.NOTIFY, 1000);
                this.lastFlagTick = currentTick;
            }
        }
        return false;
    }
}

