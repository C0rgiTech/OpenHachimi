/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render.shader;

import org.joml.Matrix4f;

public final class GlassEffectStub {
    public static final float CONTROL_GAIN = 3.0f;

    private GlassEffectStub() {
    }

    public static void prepare(float level) {
    }

    public static boolean control(Matrix4f pose, float x, float y, float width, float height, float radius, int tint, float fade, float hover, float panelBrightness) {
        return false;
    }

    public static boolean isAvailable() {
        return false;
    }

    public static boolean panel(Matrix4f pose, float x, float y, float width, float height, float radius, int tint, float fade, float opacity, float brightness) {
        return false;
    }

    public static boolean isReady() {
        return false;
    }
}

