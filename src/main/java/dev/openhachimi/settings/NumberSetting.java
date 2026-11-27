/*
 * Decompiled with CFR.
 */
package dev.openhachimi.settings;

import dev.openhachimi.settings.Setting;

public class NumberSetting
extends Setting<Float> {
    public float min;
    public float max;

    public NumberSetting(String name, float val, float min, float max) {
        super(name, Float.valueOf(val));
        this.min = min;
        this.max = max;
    }

    @Override
    public void set(Float val) {
        if (val == null) {
            return;
        }
        super.set(Float.valueOf(Math.max(this.min, Math.min(this.max, val.floatValue()))));
    }

    public float getPercent() {
        float percent = (((Float)this.value).floatValue() - this.min) / (this.max - this.min);
        return Math.max(0.0f, Math.min(1.0f, percent));
    }

    public void setPercent(float p) {
        p = Math.max(0.0f, Math.min(1.0f, p));
        this.value = Float.valueOf(this.min + (this.max - this.min) * p);
    }

    public void setByMouse(int mouseX, int x, int width) {
        float percent = (float)(mouseX - x) / (float)width;
        percent = Math.max(0.0f, Math.min(1.0f, percent));
        this.value = Float.valueOf(this.min + (this.max - this.min) * percent);
    }

    @Override
    public String getDisplay() {
        return String.format("%.2f", this.value);
    }

    @Override
    public void click(int mouseX, int mouseY, int x, int width) {
        float percent = (float)(mouseX - x) / (float)width;
        this.setPercent(percent);
    }
}

