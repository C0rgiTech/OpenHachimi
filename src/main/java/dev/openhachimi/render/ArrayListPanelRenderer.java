/*
 * Decompiled with CFR.
 */
package dev.openhachimi.render;

import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.WorldRenderUtil;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix4f;

public final class ArrayListPanelRenderer {
    public static final int MAX_ROWS = 96;

    private ArrayListPanelRenderer() {
    }

    public static boolean isAvailable() {
        return RenderContext.ready();
    }

    public static boolean stairs(Matrix4f pose, float[] rows, int count, float sigma, float glowSigma, int fill, int shadow, int accent, float accentWidth) {
        if (count <= 0) {
            return true;
        }
        GuiGraphics graphics = RenderContext.gfx();
        if (graphics == null || count > 96 || rows.length < count * 4) {
            return false;
        }
        int shadowAlpha = shadow >>> 24 & 0xFF;
        int accentAlpha = accent >>> 24 & 0xFF;
        float cornerRadius = Math.max(sigma, 0.0f) * 1.86f;
        for (int i = 0; i < count; ++i) {
            float x0 = Math.min(rows[i * 4], rows[i * 4 + 2]);
            float x1 = Math.max(rows[i * 4], rows[i * 4 + 2]);
            float y0 = Math.min(rows[i * 4 + 1], rows[i * 4 + 3]);
            float y1 = Math.max(rows[i * 4 + 1], rows[i * 4 + 3]);
            if (x1 - x0 < 0.4f || y1 - y0 < 0.4f) continue;
            if (shadowAlpha > 0) {
                float spread = Math.max(glowSigma, 0.5f);
                int glowColor = RenderContext.multiplyAlpha(shadow, 0.55f);
                WorldRenderUtil.box(pose, x0 - spread, y0 - spread, x1 - x0 + spread * 2.0f, y1 - y0 + spread * 2.0f, cornerRadius + spread, glowColor);
            }
            if (i == 0) {
                WorldRenderUtil.corners(pose, x0, y0, x1 - x0, y1 - y0, cornerRadius, cornerRadius, 0.0f, 0.0f, fill);
            } else if (i == count - 1) {
                WorldRenderUtil.corners(pose, x0, y0, x1 - x0, y1 - y0, 0.0f, 0.0f, cornerRadius, cornerRadius, fill);
            } else {
                graphics.fill((int)Math.floor(x0), (int)Math.floor(y0), (int)Math.ceil(x1), (int)Math.ceil(y1), fill);
            }
            if (accentAlpha <= 0 || !(accentWidth > 0.0f)) continue;
            float width = Math.max(accentWidth, 0.5f);
            graphics.fill((int)Math.ceil(x1 - width), (int)Math.floor(y0), (int)Math.ceil(x1), (int)Math.ceil(y1), accent);
        }
        return true;
    }
}

