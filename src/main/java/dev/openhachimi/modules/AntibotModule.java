/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

public class AntibotModule
extends Module {

    public AntibotModule() {
        super("AntiBot", Category.MISC);
    }

    public static boolean isBot(Entity entity) {
        if (!(entity instanceof Player)) {
            return false;
        }
        AntibotModule antiBot = ModuleManager.getModule(AntibotModule.class);
        if (antiBot != null && antiBot.enabled && Minecraft.getInstance().getConnection() != null) {
            return !Minecraft.getInstance().getConnection().getOnlinePlayerIds().contains(entity.getUUID());
        }
        return false;
    }
}

