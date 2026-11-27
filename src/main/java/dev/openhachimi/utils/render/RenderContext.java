/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;

public final class RenderContext {
    private static GuiGraphics active;
    private static final Matrix4f IDENTITY;

    private RenderContext() {
    }

    static {
        IDENTITY = new Matrix4f();
    }

    public static void begin(GuiGraphics graphics) {
        active = graphics;
    }

    public static void end() {
        active = null;
    }

    public static GuiGraphics gfx() {
        return active;
    }

    public static float scaleOf(Matrix4f matrix) {
        float scaleY;
        if (matrix == null) {
            return 1.0f;
        }
        float scaleX = (float)Math.sqrt(matrix.m00() * matrix.m00() + matrix.m01() * matrix.m01());
        float scale = Math.max(scaleX, scaleY = (float)Math.sqrt(matrix.m10() * matrix.m10() + matrix.m11() * matrix.m11()));
        if (scale < 1.0E-4f) {
            scale = 1.0f;
        }
        return scale;
    }

    public static boolean ready() {
        return active != null;
    }

    public static void row(int y, float x0, float x1, int color) {
        float rightCover;
        float leftCover;
        GuiGraphics graphics = active;
        if (graphics == null || x1 <= x0) {
            return;
        }
        if (color >>> 24 == 0) {
            return;
        }
        float left = Math.min(x0, x1);
        float right = Math.max(x0, x1);
        int coreLeft = (int)Math.ceil(left);
        int coreRight = (int)Math.floor(right);
        if (coreRight > coreLeft) {
            graphics.fill(coreLeft, y, coreRight, y + 1, color);
        }
        if ((leftCover = Math.min(1.0f, Math.max(0.0f, (float)coreLeft - left))) > 0.0f) {
            graphics.fill(coreLeft - 1, y, coreLeft, y + 1, RenderContext.multiplyAlpha(color, leftCover));
        }
        if ((rightCover = Math.min(1.0f, Math.max(0.0f, right - (float)coreRight))) > 0.0f) {
            graphics.fill(coreRight, y, coreRight + 1, y + 1, RenderContext.multiplyAlpha(color, rightCover));
        }
    }

    public static int multiplyAlpha(int color, float factor) {
        if (factor >= 1.0f) {
            return color;
        }
        if (factor <= 0.0f) {
            return color & 0xFFFFFF;
        }
        int alpha = (int)((float)(color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 0xFFFFFF;
    }

    public static int lerpColor(int a, int b, float t) {
        int aa = a >>> 24 & 0xFF;
        int ba = b >>> 24 & 0xFF;
        int ar = a >> 16 & 0xFF;
        int br = b >> 16 & 0xFF;
        int ag = a >> 8 & 0xFF;
        int bg = b >> 8 & 0xFF;
        int ab = a & 0xFF;
        int bb = b & 0xFF;
        int ra = (int)((float)aa + (float)(ba - aa) * t);
        int rr = (int)((float)ar + (float)(br - ar) * t);
        int rg = (int)((float)ag + (float)(bg - ag) * t);
        int rb = (int)((float)ab + (float)(bb - ab) * t);
        return ra << 24 | rr << 16 | rg << 8 | rb;
    }

    public static Matrix4f matrix() {
        Matrix3x2fStack pose;
        GuiGraphics graphics = active;
        if (graphics == null) {
            return IDENTITY;
        }
        try {
            pose = graphics.pose();
        }
        catch (Throwable t) {
            return IDENTITY;
        }
        if (pose == null) {
            return IDENTITY;
        }
        return new Matrix4f(pose.m00(), pose.m01(), 0.0f, 0.0f, pose.m10(), pose.m11(), 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, pose.m20(), pose.m21(), 0.0f, 1.0f);
    }

    public static float guiScale() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getWindow() == null) {
            return 1.0f;
        }
        float scale = mc.getWindow().getGuiScale();
        return scale < 1.0E-4f ? 1.0f : scale;
    }

    public static void rowGradient(int y, float x0, float x1, float spanLeft, float spanRight, int colorA, int colorB) {
        GuiGraphics graphics = active;
        if (graphics == null || x1 <= x0) {
            return;
        }
        float total = spanRight - spanLeft;
        if (total <= 0.0f) {
            RenderContext.row(y, x0, x1, colorA);
            return;
        }
        int steps = Math.max(1, (int)Math.ceil(x1 - x0));
        float step = (x1 - x0) / (float)steps;
        for (int i = 0; i < steps; ++i) {
            float from = x0 + step * (float)i;
            float to = from + step;
            float t = ((from + to) * 0.5f - spanLeft) / total;
            if (t < 0.0f) {
                t = 0.0f;
            }
            if (t > 1.0f) {
                t = 1.0f;
            }
            int color = RenderContext.lerpColor(colorA, colorB, t);
            int fromInt = (int)Math.floor(from);
            int toInt = (int)Math.ceil(to);
            if (toInt <= fromInt) continue;
            graphics.fill(fromInt, y, toInt, y + 1, color);
        }
    }

    public static float distanceToRoundedBox(float x, float y, float centerX, float centerY, float halfW, float halfH, float radius) {
        float qx = Math.abs(x - centerX) - halfW + radius;
        float qy = Math.abs(y - centerY) - halfH + radius;
        float outside = (float)Math.sqrt(Math.max(qx, 0.0f) * Math.max(qx, 0.0f) + Math.max(qy, 0.0f) * Math.max(qy, 0.0f));
        return outside + Math.min(Math.max(qx, qy), 0.0f) - radius;
    }
}

