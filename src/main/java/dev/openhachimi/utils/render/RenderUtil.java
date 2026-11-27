/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render;

import dev.openhachimi.hud.DraggedHUDManager;
import dev.openhachimi.render.ClickGuiScreen;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.render.GradientRoundedRectRenderer;
import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.shader.RoundRectRender;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

public class RenderUtil {
    public static Object hudHover;
    private static final Map<Object, DraggedHUDManager.Draggable> DRAG_TOKENS;
    public static float deltaTime;
    private static long lastFrameTime;

    static {
        DRAG_TOKENS = new WeakHashMap<Object, DraggedHUDManager.Draggable>();
        deltaTime = 0.016f;
        lastFrameTime = System.currentTimeMillis();
    }

    private static float ratio(float value, float span) {
        if (span <= 0.0f) {
            return 0.0f;
        }
        float t = value / span;
        if (t < 0.0f) {
            return 0.0f;
        }
        return t > 1.0f ? 1.0f : t;
    }

    private static int multiplyAlpha(int color, float factor) {
        if (factor >= 1.0f) {
            return color;
        }
        if (factor <= 0.0f) {
            return color & 0xFFFFFF;
        }
        int alpha = (int)((float)(color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 0xFFFFFF;
    }

    public static void drawRect(GuiGraphics graphics, float x, float y, float width, float height, int color) {
        if (graphics == null || width <= 0.0f || height <= 0.0f) {
            return;
        }
        graphics.fill((int)x, (int)y, (int)(x + width), (int)(y + height), color);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static DraggedHUDManager.Draggable dragToken(Object owner) {
        Map<Object, DraggedHUDManager.Draggable> map = DRAG_TOKENS;
        synchronized (map) {
            DraggedHUDManager.Draggable token = DRAG_TOKENS.get(owner);
            if (token == null) {
                token = new DraggedHUDManager.Draggable(){};
                DRAG_TOKENS.put(owner, token);
            }
            return token;
        }
    }

    private static void fillRow(GuiGraphics graphics, int row, float left, float right, int topColor, int bottomColor, float spanLeft, float spanWidth) {
        float rightCover;
        float leftCover;
        int coreLeft = (int)Math.ceil(left);
        int coreRight = (int)Math.floor(right);
        if (coreRight > coreLeft) {
            if (topColor == bottomColor) {
                graphics.fill(coreLeft, row, coreRight, row + 1, topColor);
            } else {
                graphics.fillGradient(coreLeft, row, coreRight, row + 1, topColor, bottomColor);
            }
        }
        if ((leftCover = Math.min(1.0f, Math.max(0.0f, (float)coreLeft - left))) > 0.0f) {
            graphics.fill(coreLeft - 1, row, coreLeft, row + 1, RenderUtil.multiplyAlpha(topColor, leftCover));
        }
        if ((rightCover = Math.min(1.0f, Math.max(0.0f, right - (float)coreRight))) > 0.0f) {
            graphics.fill(coreRight, row, coreRight + 1, row + 1, RenderUtil.multiplyAlpha(topColor, rightCover));
        }
    }

    private static Matrix4f matrixOf(GuiGraphics graphics) {
        Matrix3x2fStack pose = graphics.pose();
        return new Matrix4f(pose.m00(), pose.m01(), 0.0f, 0.0f, pose.m10(), pose.m11(), 0.0f, 0.0f, 0.0f, 0.0f, 1.0f, 0.0f, pose.m20(), pose.m21(), 0.0f, 1.0f);
    }

    private static int lerpColor(int first, int second, float t) {
        int firstAlpha = first >>> 24 & 0xFF;
        int secondAlpha = second >>> 24 & 0xFF;
        int firstRed = first >> 16 & 0xFF;
        int secondRed = second >> 16 & 0xFF;
        int firstGreen = first >> 8 & 0xFF;
        int secondGreen = second >> 8 & 0xFF;
        int firstBlue = first & 0xFF;
        int secondBlue = second & 0xFF;
        int alpha = (int)((float)firstAlpha + (float)(secondAlpha - firstAlpha) * t);
        int red = (int)((float)firstRed + (float)(secondRed - firstRed) * t);
        int green = (int)((float)firstGreen + (float)(secondGreen - firstGreen) * t);
        int blue = (int)((float)firstBlue + (float)(secondBlue - firstBlue) * t);
        return alpha << 24 | red << 16 | green << 8 | blue;
    }

    private static boolean aaReady(GuiGraphics graphics) {
        return graphics != null && RenderContext.gfx() == graphics;
    }

    public static void drawImage(GuiGraphics graphics, Identifier resourceLocation, int x, int y, int width, int height, int color) {
        if (graphics == null || resourceLocation == null || width <= 0 || height <= 0) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, resourceLocation, x, y, 0.0f, 0.0f, width, height, width, height, color);
    }

    private static float insetFor(float midY, float top, float bottom, float radius) {
        float centerY;
        if (radius <= 0.0f) {
            return 0.0f;
        }
        if (midY < top + radius) {
            centerY = top + radius;
        } else if (midY > bottom - radius) {
            centerY = bottom - radius;
        } else {
            return 0.0f;
        }
        float dy = Math.abs(centerY - midY);
        if (dy >= radius) {
            return radius;
        }
        return radius - (float)Math.sqrt(Math.max(0.0f, radius * radius - dy * dy));
    }

    public static boolean isHovering(float x, float y, float width, float height, double mouseX, double mouseY) {
        return mouseX >= (double)x && mouseX <= (double)(x + width) && mouseY >= (double)y && mouseY <= (double)(y + height);
    }

    public static void drawGradientRoundedRect(GuiGraphics graphics, float x, float y, float width, float height, float radius, int firstColor, int secondColor, boolean horizontal) {
        if (graphics == null) {
            return;
        }
        if (width < 0.5f || height < 0.5f) {
            return;
        }
        float clampedRadius = Math.min(radius, Math.min(width, height) / 2.0f);
        if (clampedRadius < 0.0f) {
            clampedRadius = 0.0f;
        }
        if (RenderUtil.aaReady(graphics) && GradientRoundedRectRenderer.draw(RenderUtil.matrixOf(graphics), x, y, width, height, clampedRadius, firstColor, secondColor, horizontal ? 2 : 1)) {
            return;
        }
        RenderUtil.fillRounded(graphics, x, y, width, height, clampedRadius, firstColor, secondColor, horizontal ? 2 : 1);
    }

    private static void fillRowHorizontal(GuiGraphics graphics, int row, float left, float right, int firstColor, int secondColor, float spanLeft, float spanWidth) {
        int steps = Math.max(1, (int)Math.ceil(right - left));
        float step = (right - left) / (float)steps;
        for (int i = 0; i < steps; ++i) {
            float from = left + step * (float)i;
            float to = from + step;
            float mid = (from + to) * 0.5f;
            int color = RenderUtil.lerpColor(firstColor, secondColor, RenderUtil.ratio(mid - spanLeft, spanWidth));
            int fromInt = (int)Math.floor(from);
            int toInt = (int)Math.ceil(to);
            if (toInt <= fromInt) continue;
            graphics.fill(fromInt, row, toInt, row + 1, color);
        }
    }

    public static void updateDeltaTime() {
        long current = System.currentTimeMillis();
        deltaTime = (float)(current - lastFrameTime) / 1000.0f;
        lastFrameTime = current;
        if (deltaTime > 0.1f) {
            deltaTime = 0.1f;
        }
        if (deltaTime < 0.001f) {
            deltaTime = 0.001f;
        }
    }

    public static void drawRoundedImage(GuiGraphics graphics, Identifier resourceLocation, float x, float y, float width, float height, float radius, float uOffset, float vOffset, float uWidth, float vWidth, float texWidth, float texHeight) {
        if (graphics == null || resourceLocation == null || width < 0.5f || height < 0.5f) {
            return;
        }
        if (texWidth <= 0.0f || texHeight <= 0.0f || uWidth <= 0.0f || vWidth <= 0.0f) {
            return;
        }
        if (width == height && uWidth == vWidth && texWidth == texHeight && RenderUtil.aaReady(graphics) && RoundRectRender.roundedTexture(RenderUtil.matrixOf(graphics), resourceLocation, x, y, width, radius, uOffset / texWidth, vOffset / texHeight, uWidth / texWidth, 1.0f, 1.0f, 1.0f, 1.0f)) {
            return;
        }
        int destX = (int)Math.floor(x);
        int destY = (int)Math.floor(y);
        int destW = Math.round(width);
        int destH = Math.round(height);
        int srcW = Math.round(uWidth);
        int srcH = Math.round(vWidth);
        int texW = Math.round(texWidth);
        int texH = Math.round(texHeight);
        if (destW <= 0 || destH <= 0 || srcW <= 0 || srcH <= 0 || texW <= 0 || texH <= 0) {
            return;
        }
        graphics.blit(RenderPipelines.GUI_TEXTURED, resourceLocation, destX, destY, uOffset, vOffset, destW, destH, srcW, srcH, texW, texH, -1);
    }

    public static void drawRoundedRect(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
        if (graphics == null || width < 0.05f || height < 0.05f) {
            return;
        }
        if (width < 0.5f || height < 0.5f) {
            return;
        }
        float clamped = Math.min(radius, Math.min(width, height) / 2.0f);
        if (clamped < 0.0f) {
            clamped = 0.0f;
        }
        if (RenderUtil.aaReady(graphics) && GradientRoundedRectRenderer.draw(RenderUtil.matrixOf(graphics), x, y, width, height, clamped, color, color, 0)) {
            return;
        }
        RenderUtil.fillRounded(graphics, x, y, width, height, clamped, color, color, 0);
    }

    public static float animateSmooth(float current, float target, float speed) {
        float f;
        if (current == target) {
            return current;
        }
        float factor = 1.0f - (float)Math.exp(-speed * deltaTime);
        current += (target - current) * factor;
        if (Math.abs(target - f) < 0.001f) {
            return target;
        }
        return current;
    }

    private static void fillRounded(GuiGraphics graphics, float x, float y, float width, float height, float radius, int firstColor, int secondColor, int axis) {
        int rowStart = (int)Math.floor(y);
        int rowEnd = (int)Math.ceil(y + height);
        for (int row = rowStart; row < rowEnd; ++row) {
            float left;
            float midY = (float)row + 0.5f;
            float inset = RenderUtil.insetFor(midY, y, y + height, radius);
            float right = x + width - inset;
            if (right <= (left = x + inset)) continue;
            if (axis == 0) {
                RenderUtil.fillRow(graphics, row, left, right, firstColor, firstColor, x, width);
                continue;
            }
            if (axis == 1) {
                float top = RenderUtil.ratio((float)row - y, height);
                float bottom = RenderUtil.ratio((float)row + 1.0f - y, height);
                RenderUtil.fillRow(graphics, row, left, right, RenderUtil.lerpColor(firstColor, secondColor, top), RenderUtil.lerpColor(firstColor, secondColor, bottom), x, width);
                continue;
            }
            RenderUtil.fillRowHorizontal(graphics, row, left, right, firstColor, secondColor, x, width);
        }
    }

    public static float[] hudDragOffset(Minecraft mc, float x, float y, float anchorX, float anchorY, float width, float height, NumberSetting offsetX, NumberSetting offsetY, Object owner) {
        boolean inside;
        boolean screenOk;
        if (mc == null || mc.getWindow() == null) {
            return new float[]{x, y};
        }
        boolean bl = screenOk = mc.screen instanceof ChatScreen || mc.screen instanceof ClickGuiScreen;
        if (!screenOk) {
            hudHover = null;
            DraggedHUDManager.release();
            return new float[]{x, y};
        }
        double rawX = mc.mouseHandler.xpos() * (double)mc.getWindow().getGuiScaledWidth() / (double)mc.getWindow().getScreenWidth();
        double rawY = mc.mouseHandler.ypos() * (double)mc.getWindow().getGuiScaledHeight() / (double)mc.getWindow().getScreenHeight();
        boolean down = GLFW.glfwGetMouseButton((long)mc.getWindow().handle(), (int)0) == 1;
        DraggedHUDManager.updateMouse(rawX, rawY, down);
        DraggedHUDManager.Draggable token = RenderUtil.dragToken(owner);
        DraggedHUDManager.offer(token, x, y, width, height);
        boolean bl2 = inside = rawX >= (double)x && rawX <= (double)(x + width) && rawY >= (double)y && rawY <= (double)(y + height);
        Object object = inside ? owner : (hudHover = hudHover == owner ? null : hudHover);
        if (!DraggedHUDManager.isActive(token)) {
            return new float[]{x, y};
        }
        float nx = (float)rawX - DraggedHUDManager.grabOffsetX();
        float ny = (float)rawY - DraggedHUDManager.grabOffsetY();
        float maxX = (float)mc.getWindow().getGuiScaledWidth() - width - 2.0f;
        float maxY = (float)mc.getWindow().getGuiScaledHeight() - height - 2.0f;
        nx = Math.max(2.0f, Math.min(maxX, nx));
        ny = Math.max(2.0f, Math.min(maxY, ny));
        offsetX.set(Float.valueOf(nx - anchorX));
        offsetY.set(Float.valueOf(ny - anchorY));
        return new float[]{nx, ny};
    }
}

