/*
 * Decompiled with CFR.
 */
package dev.openhachimi.settings;

import com.mojang.blaze3d.platform.InputConstants;
import dev.openhachimi.settings.Setting;

public class EnumSetting
extends Setting<Integer> {
    public float animHover;

    public EnumSetting(String name, int key) {
        super(name, key);
    }

    public static String name(int key) {
        if (key == 0) {
            return "None";
        }
        try {
            return InputConstants.Type.KEYSYM.getOrCreate(key).getDisplayName().getString();
        }
        catch (Throwable throwable) {
            return "None";
        }
    }

    @Override
    public void set(Integer val) {
        this.value = val;
    }

    @Override
    public String getDisplay() {
        return EnumSetting.name((Integer)this.value);
    }

    @Override
    public void setUnchecked(Integer val) {
        if (val == null) {
            return;
        }
        this.value = val;
    }

    @Override
    public void click(int mouseX, int mouseY, int x, int width) {
    }
}

