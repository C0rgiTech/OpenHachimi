/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;

public class DisablebossbarModule
extends Module {
    public static DisablebossbarModule instance;

    public DisablebossbarModule() {
        super("DisableBossBar", Category.RENDER);
        instance = this;
    }

    public static boolean active() {
        DisablebossbarModule module = instance;
        return module != null && module.enabled;
    }
}

