/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render.shader;

import dev.openhachimi.utils.render.RenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix4f;

public final class RoundRectRender {
    private RoundRectRender() {
    }

    public static boolean isAvailable() {
        return RenderContext.ready();
    }

    public static boolean roundedTexture(Matrix4f pose, Identifier texture, float x, float y, float size, float radius, float u0, float v0, float uvSize, float tintR, float tintG, float tintB, float alpha) {
        if (texture == null || size < 0.5f || alpha <= 0.01f) {
            return true;
        }
        GuiGraphics graphics = RenderContext.gfx();
        if (graphics == null) {
            return false;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft == null || minecraft.getTextureManager() == null) {
            return false;
        }
        float region = uvSize <= 1.0E-4f ? 1.0f : uvSize;
        int pixels = Math.max(1, Math.round(size / region));
        int u = Math.round(u0 * (float)pixels);
        int v = Math.round(v0 * (float)pixels);
        int a = (int)(Math.max(0.0f, Math.min(1.0f, alpha)) * 255.0f);
        int r = (int)(Math.max(0.0f, Math.min(1.0f, tintR)) * 255.0f);
        int g = (int)(Math.max(0.0f, Math.min(1.0f, tintG)) * 255.0f);
        int b = (int)(Math.max(0.0f, Math.min(1.0f, tintB)) * 255.0f);
        int tint = a << 24 | r << 16 | g << 8 | b;
        int px = Math.round(x);
        int py = Math.round(y);
        int side = Math.max(1, Math.round(size));
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, px, py, (float)u, (float)v, side, side, pixels, pixels, tint);
        return true;
    }
}

