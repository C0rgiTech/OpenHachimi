/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import java.lang.reflect.Field;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.LivingEntity;

public class NojumpdelayModule
extends Module {
    private Field jumpDelayField;

    public NojumpdelayModule() {
        super("NoJumpDelay", Category.MOVEMENT);
        this.subscribeTick(this::hTick);
        try {
            this.jumpDelayField = LivingEntity.class.getDeclaredField("f_20954_");
            this.jumpDelayField.setAccessible(true);
        }
        catch (Exception e) {
            try {
                this.jumpDelayField = LivingEntity.class.getDeclaredField("noJumpDelay");
                this.jumpDelayField.setAccessible(true);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }

    private void hTick() {
        if (Minecraft.getInstance().player != null && this.jumpDelayField != null) {
            try {
                this.jumpDelayField.setInt(Minecraft.getInstance().player, 0);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }
}

