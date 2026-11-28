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

    /** Signed distance (local GUI units) from a point to a shape; negative inside. */
    public interface Shape {
        float distance(float x, float y);
    }

    /** Fill color at a local GUI-space point. */
    public interface Shade {
        int color(float x, float y);
    }

    private static int[] runX0 = new int[64];
    private static int[] runX1 = new int[64];
    private static int[] runColor = new int[64];
    private static int runCount;
    private static int[] prevX0 = new int[64];
    private static int[] prevX1 = new int[64];
    private static int[] prevColor = new int[64];
    private static int prevCount;

    /**
     * Rasterizes a signed-distance shape at physical (framebuffer) pixel resolution with
     * one-pixel analytic anti-aliasing, instead of one GUI-pixel row at a time.
     * Covers the local-space box [minX,maxX]x[minY,maxY]. If {@code shade} is null the fill
     * is {@code color}; otherwise colors are sampled per device row, and also every
     * {@code chunkGuiPx} GUI pixels horizontally when that is > 0.
     * Returns false (draws nothing) when the pose is rotated/flipped, so callers can fall back.
     */
    public static boolean fillShape(float minX, float minY, float maxX, float maxY, Shape shape, Shade shade, int color, float chunkGuiPx) {
        GuiGraphics graphics = active;
        if (graphics == null || shape == null) {
            return false;
        }
        Matrix3x2fStack pose;
        try {
            pose = graphics.pose();
        }
        catch (Throwable t) {
            return false;
        }
        if (pose == null || Math.abs(pose.m01()) > 1.0E-4f || Math.abs(pose.m10()) > 1.0E-4f) {
            return false;
        }
        float gs = RenderContext.guiScale();
        float sx = pose.m00() * gs;
        float sy = pose.m11() * gs;
        if (sx <= 1.0E-4f || sy <= 1.0E-4f) {
            return false;
        }
        float tx = pose.m20() * gs;
        float ty = pose.m21() * gs;
        int x0 = (int)Math.floor(minX * sx + tx) - 1;
        int x1 = (int)Math.ceil(maxX * sx + tx) + 1;
        int y0 = (int)Math.floor(minY * sy + ty) - 1;
        int y1 = (int)Math.ceil(maxY * sy + ty) + 1;
        if (x1 <= x0 || y1 <= y0 || (long)(x1 - x0) * (long)(y1 - y0) > 16000000L) {
            return false;
        }
        float distScale = (sx + sy) * 0.5f;
        float skipScale = Math.min(sx, sy);
        int chunk = chunkGuiPx > 0.0f ? Math.max(1, Math.round(chunkGuiPx * sx)) : 0;
        int baseAlpha = color >>> 24 & 0xFF;
        pose.pushMatrix();
        try {
            pose.identity();
            pose.scale(1.0f / gs, 1.0f / gs);
            prevCount = 0;
            int blockTop = y0;
            for (int py = y0; py < y1; ++py) {
                float cy = ((float)py + 0.5f - ty) / sy;
                runCount = 0;
                int rowColor = color;
                int rowAlpha = baseAlpha;
                if (shade != null && chunk == 0) {
                    rowColor = shade.color((minX + maxX) * 0.5f, cy);
                    rowAlpha = rowColor >>> 24 & 0xFF;
                }
                int px = x0;
                while (px < x1) {
                    float cx = ((float)px + 0.5f - tx) / sx;
                    float local = shape.distance(cx, cy);
                    float d = local * distScale;
                    float bound = local * skipScale;
                    int n = 1;
                    float coverage;
                    if (d >= 0.5f) {
                        n = Math.max(1, (int)(bound - 0.5f) + 1);
                        px += n;
                        continue;
                    }
                    if (d <= -0.5f) {
                        coverage = 1.0f;
                        n = Math.max(1, (int)(-bound - 0.5f) + 1);
                    } else {
                        coverage = 0.5f - d;
                    }
                    if (px + n > x1) {
                        n = x1 - px;
                    }
                    int c = rowColor;
                    int a = rowAlpha;
                    if (shade != null && chunk > 0) {
                        int chunkEnd = x0 + ((px - x0) / chunk + 1) * chunk;
                        if (px + n > chunkEnd) {
                            n = chunkEnd - px;
                        }
                        float mid = ((float)px + (float)n * 0.5f - tx) / sx;
                        c = shade.color(mid, cy);
                        a = c >>> 24 & 0xFF;
                    }
                    int alpha = coverage >= 1.0f ? a : Math.round((float)a * coverage);
                    if (alpha > 0) {
                        RenderContext.pushRun(px, px + n, alpha << 24 | c & 0xFFFFFF);
                    }
                    px += n;
                }
                if (!RenderContext.sameAsPrevious()) {
                    RenderContext.flushBlock(graphics, blockTop, py);
                    RenderContext.swapRuns();
                    blockTop = py;
                }
            }
            RenderContext.flushBlock(graphics, blockTop, y1);
            prevCount = 0;
        }
        finally {
            pose.popMatrix();
        }
        return true;
    }

    private static void pushRun(int from, int to, int argb) {
        if (runCount > 0 && runX1[runCount - 1] == from && runColor[runCount - 1] == argb) {
            runX1[runCount - 1] = to;
            return;
        }
        if (runCount == runX0.length) {
            runX0 = java.util.Arrays.copyOf(runX0, runCount * 2);
            runX1 = java.util.Arrays.copyOf(runX1, runCount * 2);
            runColor = java.util.Arrays.copyOf(runColor, runCount * 2);
        }
        runX0[runCount] = from;
        runX1[runCount] = to;
        runColor[runCount] = argb;
        ++runCount;
    }

    private static boolean sameAsPrevious() {
        if (runCount != prevCount) {
            return false;
        }
        for (int i = 0; i < runCount; ++i) {
            if (runX0[i] != prevX0[i] || runX1[i] != prevX1[i] || runColor[i] != prevColor[i]) {
                return false;
            }
        }
        return true;
    }

    private static void swapRuns() {
        int[] t = prevX0;
        prevX0 = runX0;
        runX0 = t;
        t = prevX1;
        prevX1 = runX1;
        runX1 = t;
        t = prevColor;
        prevColor = runColor;
        runColor = t;
        prevCount = runCount;
    }

    private static void flushBlock(GuiGraphics graphics, int top, int bottom) {
        if (bottom <= top) {
            return;
        }
        for (int i = 0; i < prevCount; ++i) {
            graphics.fill(prevX0[i], top, prevX1[i], bottom, prevColor[i]);
        }
    }

    /** Rounded box with per-corner radii (y down), local coordinates. */
    public static float roundedBoxDistance(float px, float py, float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft) {
        float halfW = width * 0.5f;
        float halfH = height * 0.5f;
        float dx = px - (x + halfW);
        float dy = py - (y + halfH);
        float r = dx > 0.0f ? (dy > 0.0f ? bottomRight : topRight) : (dy > 0.0f ? bottomLeft : topLeft);
        float qx = Math.abs(dx) - halfW + r;
        float qy = Math.abs(dy) - halfH + r;
        float ox = Math.max(qx, 0.0f);
        float oy = Math.max(qy, 0.0f);
        return (float)Math.sqrt(ox * ox + oy * oy) + Math.min(Math.max(qx, qy), 0.0f) - r;
    }

    public static float distanceToRoundedBox(float x, float y, float centerX, float centerY, float halfW, float halfH, float radius) {
        float qx = Math.abs(x - centerX) - halfW + radius;
        float qy = Math.abs(y - centerY) - halfH + radius;
        float outside = (float)Math.sqrt(Math.max(qx, 0.0f) * Math.max(qx, 0.0f) + Math.max(qy, 0.0f) * Math.max(qy, 0.0f));
        return outside + Math.min(Math.max(qx, qy), 0.0f) - radius;
    }
}

