/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render;

import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.WorldRenderUtil;
import org.joml.Matrix4f;

public final class GradientRoundedRectRenderer {
    private GradientRoundedRectRenderer() {
    }

    public static boolean isAvailable() {
        return RenderContext.ready();
    }

    public static boolean draw(Matrix4f pose, float x, float y, float width, float height, float radius, int color1, int color2, int gradientAxis) {
        if (width < 0.05f || height < 0.05f) {
            return false;
        }
        return WorldRenderUtil.boxGradient(pose, x, y, width, height, radius, color1, color2, gradientAxis);
    }
}

