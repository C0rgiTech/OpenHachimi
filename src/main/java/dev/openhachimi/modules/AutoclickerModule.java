/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import java.lang.reflect.Field;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.HitResult;
import org.lwjgl.glfw.GLFW;

public class AutoclickerModule
extends Module {
    private static final Minecraft mc = Minecraft.getInstance();
    private static Field missTimeField;
    private static long lastClickTime;
    private final ListSetting cps = new ListSetting("CPS", 20, 1, 30);
    private final BooleanSetting onlyAttack = new BooleanSetting("OnlyAttack", true);

    public AutoclickerModule() {
        super("AutoClicker", Category.COMBAT);
        this.subscribeTick(this::hTick);
        this.values.add(this.cps);
        this.values.add(this.onlyAttack);
    }

    static {
        try {
            missTimeField = Minecraft.class.getDeclaredField("f_91078_");
            missTimeField.setAccessible(true);
        }
        catch (NoSuchFieldException noSuchFieldException) {
            try {
                missTimeField = Minecraft.class.getDeclaredField("missTime");
                missTimeField.setAccessible(true);
            }
            catch (Exception exception) {
                // empty catch block
            }
        }
    }

    @Override
    public void onEnable() {
        lastClickTime = 0L;
    }

    @Override
    public void onDisable() {
        lastClickTime = 0L;
    }

    private void hTick() {
        int clicksPerSecond;
        if (AutoclickerModule.mc.player == null || AutoclickerModule.mc.level == null) {
            return;
        }
        if (AutoclickerModule.mc.screen != null) {
            return;
        }
        if (!this.attackKeyDown()) {
            return;
        }
        if (((Boolean)this.onlyAttack.get()).booleanValue()) {
            if (AutoclickerModule.mc.gameMode == null || AutoclickerModule.mc.gameMode.isDestroying()) {
                return;
            }
            HitResult hitResult = AutoclickerModule.mc.hitResult;
            if (hitResult == null || hitResult.getType() != HitResult.Type.ENTITY) {
                return;
            }
        }
        if ((clicksPerSecond = ((Integer)this.cps.get()).intValue()) <= 0) {
            return;
        }
        long interval = 1000L / (long)clicksPerSecond;
        long now = System.currentTimeMillis();
        if (now - lastClickTime < interval) {
            return;
        }
        this.clearMissTime();
        KeyMapping.click((InputConstants.Key)AutoclickerModule.mc.options.keyAttack.getKey());
        lastClickTime = now;
    }

    private boolean attackKeyDown() {
        if (AutoclickerModule.mc.options.keyAttack.isDown()) {
            return true;
        }
        InputConstants.Key bound = AutoclickerModule.mc.options.keyAttack.getKey();
        if (bound.getType() == InputConstants.Type.MOUSE) {
            return GLFW.glfwGetMouseButton((long)mc.getWindow().handle(), (int)bound.getValue()) == 1;
        }
        return InputConstants.isKeyDown((Window)mc.getWindow(), (int)bound.getValue());
    }

    private void clearMissTime() {
        if (missTimeField == null) {
            return;
        }
        try {
            missTimeField.setInt(mc, 0);
        }
        catch (Exception exception) {
            // empty catch block
        }
    }
}

