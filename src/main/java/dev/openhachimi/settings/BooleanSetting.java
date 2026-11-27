/*
 * Decompiled with CFR.
 */
package dev.openhachimi.settings;

import dev.openhachimi.settings.Setting;

public class BooleanSetting
extends Setting<Boolean> {
    public float animOffset = 0.0f;
    public float animAlpha = 0.0f;

    public BooleanSetting(String name, boolean val) {
        super(name, val);
    }

    @Override
    public String getDisplay() {
        return (Boolean)this.value != false ? "ON" : "OFF";
    }

    @Override
    public void click(int mX, int mY, int w, int x) {
        this.value = (Boolean)this.value == false;
    }
}

