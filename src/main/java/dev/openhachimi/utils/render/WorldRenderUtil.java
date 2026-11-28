/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render;

import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.shader.SdfShapeRenderer;
import org.joml.Matrix4f;

public final class WorldRenderUtil {
    private static final int DISC_STEPS = 40;

    private WorldRenderUtil() {
    }

    private static float sqrt(float value) {
        return (float)Math.sqrt(Math.max(value, 0.0f));
    }

    public static boolean box(Matrix4f pose, float x, float y, float width, float height, float radius, int color) {
        if (width < 0.05f || height < 0.05f || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float maxRadius = Math.min(width, height) * 0.5f;
        float r = WorldRenderUtil.clampRadius(radius, maxRadius);
        WorldRenderUtil.roundedRect(x, y, width, height, r, r, r, r, color, color, 0);
        return true;
    }

    private static float clamp01(float value) {
        if (value < 0.0f) {
            return 0.0f;
        }
        if (value > 1.0f) {
            return 1.0f;
        }
        return value;
    }

    public static boolean ring(Matrix4f pose, float centerX, float centerY, float inner, float outer, int color) {
        if (outer <= 0.0f || outer <= inner || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float innerRadius = Math.max(inner, 0.0f);
        if (SdfShapeRenderer.available() && SdfShapeRenderer.ring(centerX, centerY, innerRadius, outer, color)) {
            return true;
        }
        RenderContext.Shape shape = (px, py) -> {
            float dx = px - centerX;
            float dy = py - centerY;
            float dist = (float)Math.sqrt(dx * dx + dy * dy);
            return innerRadius > 0.0f ? Math.max(dist - outer, innerRadius - dist) : dist - outer;
        };
        if (RenderContext.fillShape(centerX - outer, centerY - outer, centerX + outer, centerY + outer, shape, null, color, 0.0f)) {
            return true;
        }
        int top = (int)Math.floor(centerY - outer);
        int bottom = (int)Math.ceil(centerY + outer);
        for (int y = top; y < bottom; ++y) {
            float dy = (float)y + 0.5f - centerY;
            float dy2 = dy * dy;
            if (dy2 >= outer * outer) continue;
            float halfOuter = WorldRenderUtil.sqrt(outer * outer - dy2);
            if (innerRadius <= 0.0f || Math.abs(dy) >= innerRadius) {
                RenderContext.row(y, centerX - halfOuter, centerX + halfOuter, color);
                continue;
            }
            float halfInner = WorldRenderUtil.sqrt(innerRadius * innerRadius - dy2);
            RenderContext.row(y, centerX - halfOuter, centerX - halfInner, color);
            RenderContext.row(y, centerX + halfInner, centerX + halfOuter, color);
        }
        return true;
    }

    public static boolean capsule(Matrix4f pose, float x1, float y1, float x2, float y2, float thickness, int color) {
        if (thickness <= 0.0f || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float radius = thickness * 0.5f;
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        if (SdfShapeRenderer.available() && SdfShapeRenderer.capsule(x1, y1, x2, y2, radius, color)) {
            return true;
        }
        if (length < 0.001f) {
            WorldRenderUtil.disc(x1, y1, radius, color);
            return true;
        }
        RenderContext.Shape shape = (px, py) -> {
            float t = ((px - x1) * dx + (py - y1) * dy) / (length * length);
            t = t < 0.0f ? 0.0f : (t > 1.0f ? 1.0f : t);
            float ex = px - (x1 + dx * t);
            float ey = py - (y1 + dy * t);
            return (float)Math.sqrt(ex * ex + ey * ey) - radius;
        };
        if (RenderContext.fillShape(Math.min(x1, x2) - radius, Math.min(y1, y2) - radius, Math.max(x1, x2) + radius, Math.max(y1, y2) + radius, shape, null, color, 0.0f)) {
            return true;
        }
        float nx = -dy / length * radius;
        float ny = dx / length * radius;
        float[] xs = new float[]{x1 + nx, x2 + nx, x2 - nx, x1 - nx};
        float[] ys = new float[]{y1 + ny, y2 + ny, y2 - ny, y1 - ny};
        WorldRenderUtil.fillConvex(xs, ys, 4, color);
        WorldRenderUtil.disc(x1, y1, radius, color);
        WorldRenderUtil.disc(x2, y2, radius, color);
        return true;
    }

    private static void disc(float centerX, float centerY, float radius, int color) {
        if (radius <= 0.0f) {
            return;
        }
        if (SdfShapeRenderer.available() && SdfShapeRenderer.ring(centerX, centerY, 0.0f, radius, color)) {
            return;
        }
        RenderContext.Shape shape = (px, py) -> {
            float dx = px - centerX;
            float dy = py - centerY;
            return (float)Math.sqrt(dx * dx + dy * dy) - radius;
        };
        if (RenderContext.fillShape(centerX - radius, centerY - radius, centerX + radius, centerY + radius, shape, null, color, 0.0f)) {
            return;
        }
        int top = (int)Math.floor(centerY - radius);
        int bottom = (int)Math.ceil(centerY + radius);
        for (int row = top; row < bottom; ++row) {
            float dy = (float)row + 0.5f - centerY;
            if (Math.abs(dy) >= radius) continue;
            float half = WorldRenderUtil.sqrt(radius * radius - dy * dy);
            RenderContext.row(row, centerX - half, centerX + half, color);
        }
    }

    private static void fillConvex(float[] xs, float[] ys, int count, int color) {
        float minY = Float.MAX_VALUE;
        float maxY = -3.4028235E38f;
        for (int i = 0; i < count; ++i) {
            minY = Math.min(minY, ys[i]);
            maxY = Math.max(maxY, ys[i]);
        }
        int top = (int)Math.floor(minY);
        int bottom = (int)Math.ceil(maxY);
        for (int row = top; row < bottom; ++row) {
            float sampleY = (float)row + 0.5f;
            float lo = Float.MAX_VALUE;
            float hi = -3.4028235E38f;
            boolean any = false;
            for (int i = 0; i < count; ++i) {
                float t;
                int j = (i + 1) % count;
                float y1 = ys[j];
                float y0 = ys[i];
                if (Math.abs(y1 - y0) < 1.0E-6f || (t = (sampleY - y0) / (y1 - y0)) < 0.0f || t > 1.0f) continue;
                float xHit = xs[i] + (xs[j] - xs[i]) * t;
                lo = Math.min(lo, xHit);
                hi = Math.max(hi, xHit);
                any = true;
            }
            if (!any || hi <= lo) continue;
            RenderContext.row(row, lo, hi, color);
        }
    }

    public static boolean arc(Matrix4f pose, float centerX, float centerY, float inner, float outer, float startDeg, float endDeg, int color) {
        if (outer <= 0.0f || outer <= inner || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float sweep = endDeg - startDeg;
        if (sweep < 0.0f) {
            sweep += 360.0f;
        }
        if (sweep >= 359.0f) {
            return WorldRenderUtil.ring(pose, centerX, centerY, inner, outer, color);
        }
        float thickness = (outer - inner) * 0.5f;
        if (thickness < 0.35f) {
            thickness = 0.35f;
        }
        float radius = (outer + inner) * 0.5f;
        int segments = Math.max(3, (int)Math.ceil(sweep / 9.0f));
        float previousX = 0.0f;
        float previousY = 0.0f;
        for (int i = 0; i <= segments; ++i) {
            double angle = Math.toRadians(startDeg + sweep * ((float)i / (float)segments));
            float px = centerX + (float)(Math.cos(angle) * (double)radius);
            float py = centerY + (float)(Math.sin(angle) * (double)radius);
            if (i > 0) {
                WorldRenderUtil.capsule(pose, previousX, previousY, px, py, thickness * 2.0f, color);
            }
            previousX = px;
            previousY = py;
        }
        return true;
    }

    public static boolean isAvailable() {
        return RenderContext.ready();
    }

    public static boolean glow(Matrix4f pose, float x, float y, float width, float height, float radius, float sigma, int color) {
        int layers;
        if (width < 0.05f || height < 0.05f || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float spread = Math.max(sigma * 3.2f, 1.0f);
        for (int i = layers = 7; i >= 1; --i) {
            float t = (float)i / (float)layers;
            float expand = spread * t;
            float alpha = (1.0f - t) * (1.0f - t) * 0.55f + 0.06f;
            int layerColor = RenderContext.multiplyAlpha(color, alpha);
            WorldRenderUtil.roundedRect(x - expand, y - expand, width + expand * 2.0f, height + expand * 2.0f, radius + expand * 0.6f, radius + expand * 0.6f, radius + expand * 0.6f, radius + expand * 0.6f, layerColor, layerColor, 0);
        }
        return true;
    }

    public static boolean corners(Matrix4f pose, float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft, int color) {
        if (width < 0.05f || height < 0.05f || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float maxRadius = Math.min(width, height) * 0.5f;
        WorldRenderUtil.roundedRect(x, y, width, height, WorldRenderUtil.clampRadius(topLeft, maxRadius), WorldRenderUtil.clampRadius(topRight, maxRadius), WorldRenderUtil.clampRadius(bottomRight, maxRadius), WorldRenderUtil.clampRadius(bottomLeft, maxRadius), color, color, 0);
        return true;
    }

    public static boolean glowCorners(Matrix4f pose, float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft, float sigma, int color) {
        int layers;
        if (width < 0.05f || height < 0.05f || color >>> 24 == 0 || !RenderContext.ready()) {
            return false;
        }
        float spread = Math.max(sigma * 3.2f, 1.0f);
        for (int i = layers = 7; i >= 1; --i) {
            float t = (float)i / (float)layers;
            float expand = spread * t;
            float alpha = (1.0f - t) * (1.0f - t) * 0.55f + 0.06f;
            int layerColor = RenderContext.multiplyAlpha(color, alpha);
            WorldRenderUtil.roundedRect(x - expand, y - expand, width + expand * 2.0f, height + expand * 2.0f, topLeft + expand * 0.6f, topRight + expand * 0.6f, bottomRight + expand * 0.6f, bottomLeft + expand * 0.6f, layerColor, layerColor, 0);
        }
        return true;
    }

    private static float clampRadius(float value, float max) {
        if (value < 0.0f) {
            return 0.0f;
        }
        if (value > max) {
            return max;
        }
        return value;
    }

    private static void roundedRect(float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft, int colorA, int colorB, int axis) {
        if (SdfShapeRenderer.available() && SdfShapeRenderer.roundedRect(x, y, width, height, topLeft, topRight, bottomRight, bottomLeft, colorA, colorB, axis)) {
            return;
        }
        RenderContext.Shape shape = (px, py) -> RenderContext.roundedBoxDistance(px, py, x, y, width, height, topLeft, topRight, bottomRight, bottomLeft);
        RenderContext.Shade shade = null;
        float chunk = 0.0f;
        if (axis == 1) {
            float spanHeight = Math.max(height, 0.001f);
            shade = (px, py) -> RenderContext.lerpColor(colorA, colorB, WorldRenderUtil.clamp01((py - y) / spanHeight));
        } else if (axis != 0) {
            float spanWidth = Math.max(width, 0.001f);
            shade = (px, py) -> RenderContext.lerpColor(colorA, colorB, WorldRenderUtil.clamp01((px - x) / spanWidth));
            chunk = 1.0f;
        }
        if (RenderContext.fillShape(x, y, x + width, y + height, shape, shade, colorA, chunk)) {
            return;
        }
        WorldRenderUtil.roundedRectRows(x, y, width, height, topLeft, topRight, bottomRight, bottomLeft, colorA, colorB, axis);
    }

    private static void roundedRectRows(float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft, int colorA, int colorB, int axis) {
        int top = (int)Math.floor(y);
        int bottom = (int)Math.ceil(y + height);
        float bottomEdge = y + height;
        float rightEdge = x + width;
        for (int row = top; row < bottom; ++row) {
            float cy = (float)row + 0.5f - y;
            float left = x;
            if (cy < topLeft && topLeft > 0.0f) {
                float d = topLeft - cy;
                left = x + topLeft - WorldRenderUtil.sqrt(Math.max(topLeft * topLeft - d * d, 0.0f));
            } else if (cy > height - bottomLeft && bottomLeft > 0.0f) {
                float d = cy - (height - bottomLeft);
                left = x + bottomLeft - WorldRenderUtil.sqrt(Math.max(bottomLeft * bottomLeft - d * d, 0.0f));
            }
            float right = rightEdge;
            if (cy < topRight && topRight > 0.0f) {
                float d = topRight - cy;
                right = rightEdge - topRight + WorldRenderUtil.sqrt(Math.max(topRight * topRight - d * d, 0.0f));
            } else if (cy > height - bottomRight && bottomRight > 0.0f) {
                float d = cy - (height - bottomRight);
                right = rightEdge - bottomRight + WorldRenderUtil.sqrt(Math.max(bottomRight * bottomRight - d * d, 0.0f));
            }
            if (right <= left) continue;
            if (axis == 0) {
                RenderContext.row(row, left, right, colorA);
                continue;
            }
            if (axis == 1) {
                float spanTop = y;
                float spanHeight = Math.max(bottomEdge - spanTop, 0.001f);
                float t = ((float)row + 0.5f - spanTop) / spanHeight;
                RenderContext.row(row, left, right, RenderContext.lerpColor(colorA, colorB, WorldRenderUtil.clamp01(t)));
                continue;
            }
            RenderContext.rowGradient(row, left, right, x, rightEdge, colorA, colorB);
        }
    }

    public static boolean boxGradient(Matrix4f pose, float x, float y, float width, float height, float radius, int color1, int color2, int axis) {
        if (width < 0.05f || height < 0.05f || !RenderContext.ready()) {
            return false;
        }
        float maxRadius = Math.min(width, height) * 0.5f;
        float r = WorldRenderUtil.clampRadius(radius, maxRadius);
        WorldRenderUtil.roundedRect(x, y, width, height, r, r, r, r, color1, color2, axis);
        return true;
    }
}

