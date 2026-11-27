/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.AutosoupModule;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import net.minecraft.client.Minecraft;

public class AutosprintModule
extends Module {
    Minecraft mc = Minecraft.getInstance();

    public AutosprintModule() {
        super("AutoSprint", Category.MOVEMENT);
        this.subscribeTick(this::hTick);
    }

    @Override
    public void onDisable() {
        this.mc.options.keySprint.setDown(false);
    }

    private void hTick() {
        if (AutosoupModule.SPRINT_LOCK) {
            this.mc.options.keySprint.setDown(false);
            if (this.mc.player != null) {
                this.mc.player.setSprinting(false);
            }
            return;
        }
        if (this.mc.player != null && this.mc.player.input.hasForwardImpulse() && !this.mc.player.isSprinting()) {
            this.mc.options.keySprint.setDown(true);
            this.mc.options.toggleSprint().set(false);
        }
    }
}

