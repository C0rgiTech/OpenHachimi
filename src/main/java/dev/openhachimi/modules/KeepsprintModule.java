/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.event.EventRegistrar;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;

public class KeepsprintModule
extends Module {

    public KeepsprintModule() {
        super("KeepSprint", Category.MOVEMENT);
        this.subscribeAttackSlowdown(this::hAttackSlowdown);
    }

    private void hAttackSlowdown(EventRegistrar.AttackSlowdownEvent event) {
        event.setCanceled(true);
    }
}

