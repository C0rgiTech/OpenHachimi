/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render.shader;

import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.WorldRenderUtil;
import org.joml.Matrix4f;

public final class LiquidGlassRender {
    private LiquidGlassRender() {
    }

    public static boolean isAvailable() {
        return RenderContext.ready();
    }

    public static boolean draw(Matrix4f pose, float x, float y, float width, float height, float radius, int tint) {
        int alpha = tint >>> 24 & 0xFF;
        if (alpha <= 0 || width < 0.5f || height < 0.5f || !RenderContext.ready()) {
            return false;
        }
        if (!WorldRenderUtil.box(pose, x, y, width, height, radius, tint)) {
            return false;
        }
        int highlight = RenderContext.multiplyAlpha(0xFFFFFF | alpha << 24, 0.18f);
        WorldRenderUtil.corners(pose, x, y, width, Math.min(height * 0.5f, height), radius, radius, 0.0f, 0.0f, highlight);
        return true;
    }
}

