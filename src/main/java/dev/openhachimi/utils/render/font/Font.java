/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render.font;

import dev.openhachimi.modules.ClickguiModule;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.utils.render.font.Glyph;
import dev.openhachimi.utils.render.font.TrueTypeFont;
import java.awt.Color;
import java.nio.ByteBuffer;
import java.util.Objects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class Font {
    private final TrueTypeFont font;
    private final TrueTypeFont[] blocks;
    private final int[] colorCode = new int[32];

    public Font(ByteBuffer buffer, int height, int charRangeFrom, int charRangeTo, int textureSize, int oversample) {
        this.font = new TrueTypeFont(buffer, height, charRangeFrom, charRangeTo, textureSize, oversample);
        this.blocks = null;
        this.setupMinecraftColorcodes();
    }

    public Font(ByteBuffer buffer, int height, int charRangeFrom, int charRangeTo, int textureSize) {
        this(buffer, height, charRangeFrom, charRangeTo, textureSize, 2);
    }

    public Font(TrueTypeFont primary, TrueTypeFont[] blocks) {
        this.font = primary;
        this.blocks = blocks;
        this.setupMinecraftColorcodes();
    }

    private boolean useVanilla() {
        if (this.font == null) {
            return true;
        }
        if (!this.font.isPackOk()) {
            return true;
        }
        return ModuleManager.getModule(ClickguiModule.class) != null && ModuleManager.getModule(ClickguiModule.class).fontMode.isMode("Vanilla");
    }

    private boolean useBlocks() {
        return this.blocks != null && this.blocks.length > 0;
    }

    private void drawGlyph(GuiGraphics graphics, TrueTypeFont blk, Glyph c, double renderX, double renderY, int color) {
        Identifier texture = blk.id();
        if (texture == null) {
            return;
        }
        float glyphX = (float)(renderX + (double)c.x0);
        float glyphY = (float)(renderY + (double)c.y0);
        int glyphW = Math.round(c.x1 - c.x0);
        int glyphH = Math.round(c.y1 - c.y0);
        if (glyphW <= 0 || glyphH <= 0) {
            return;
        }
        int atlas = blk.getAtlasSize();
        int px = (int)Math.floor(glyphX);
        int py = (int)Math.floor(glyphY);
        graphics.pose().pushMatrix();
        graphics.pose().translate(glyphX - (float)px, glyphY - (float)py);
        graphics.blit(RenderPipelines.GUI_TEXTURED, texture, px, py, c.u0 * (float)atlas, c.v0 * (float)atlas, glyphW, glyphH, atlas, atlas, color);
        graphics.pose().popMatrix();
    }

    private TrueTypeFont blockFor(int code) {
        if (!this.useBlocks()) {
            return this.font;
        }
        TrueTypeFont[] arr = this.blocks;
        for (int i = 0; i < arr.length; ++i) {
            TrueTypeFont b = arr[i];
            if (b == null || code < b.getFrom() || code > b.getTo()) continue;
            return b;
        }
        return this.font;
    }

    private boolean glyphReady() {
        return this.font != null && this.font.id() != null;
    }

    public TrueTypeFont[] getBlocks() {
        return this.blocks;
    }

    public TrueTypeFont getFont() {
        return this.font;
    }

    public int getHeight() {
        return (int)this.font.getHeight();
    }

    public float drawString(GuiGraphics graphics, String text, double x, double y, int color) {
        return this.drawString(graphics, text, x, y, color, false);
    }

    public float drawString(GuiGraphics graphics, String text, double x, double y, int color, boolean shadow) {
        if (text == null) {
            return 0.0f;
        }
        if (this.useVanilla() || !this.glyphReady()) {
            return this.drawVanilla(graphics, text, x, y, color, shadow);
        }
        if ((color & 0xFC000000) == 0) {
            color |= 0xFF000000;
        }
        if (shadow) {
            color = (color & 0xFCFCFC) >> 2 | color & 0xFF000000;
        }
        Color currentColor = new Color(color, true);
        double renderY = y + (double)(this.font.getAscent() * this.font.getScale());
        double renderX = x;
        int size = text.length();
        for (int i = 0; i < size; ++i) {
            char code = text.charAt(i);
            if (code == '\u00a7' && i + 1 < size) {
                char ctrl = text.charAt(i + 1);
                if ((ctrl == 'x' || ctrl == 'X') && i + 13 < size && TrueTypeFont.isLegacyHexColorSequence(text, i)) {
                    int rgb;
                    if (!shadow && (rgb = TrueTypeFont.parseLegacyHexColor(text, i)) != -1) {
                        currentColor = new Color(rgb);
                    }
                    i += 13;
                    continue;
                }
                int colorIndex = "0123456789abcdefklmnor".indexOf(Character.toLowerCase(ctrl));
                if (colorIndex < 16 && colorIndex >= 0 && !shadow) {
                    int colorcode = this.colorCode[colorIndex];
                    currentColor = new Color(colorcode);
                } else if (colorIndex == 21 && !shadow) {
                    currentColor = new Color(color, true);
                }
                ++i;
                continue;
            }
            TrueTypeFont blk = this.blockFor(code);
            Glyph c = blk.metricsFor(code);
            if (c == null) continue;
            this.drawGlyph(graphics, blk, c, renderX, renderY, currentColor.getRGB());
            renderX += (double)c.xAdvance;
        }
        return (float)renderX;
    }

    public int getStringWidth(String text) {
        if (text == null) {
            return 0;
        }
        if (this.useVanilla()) {
            double d = this.font.getHeight();
            Objects.requireNonNull(Minecraft.getInstance().font);
            float scale = (float)(d / 9.0);
            return (int)((float)Minecraft.getInstance().font.width(text) * scale);
        }
        if (!this.useBlocks()) {
            return (int)Math.round(this.font.getWidth(text));
        }
        double width = 0.0;
        for (int i = 0; i < text.length(); ++i) {
            Glyph m = this.blockFor(text.charAt(i)).metricsFor(text.charAt(i));
            if (m == null) continue;
            width += (double)m.xAdvance;
        }
        return (int)Math.round(width);
    }

    private float vanillaScale() {
        double d = this.font.getHeight();
        Objects.requireNonNull(Minecraft.getInstance().font);
        float scale = (float)(d / 9.0);
        return scale < 0.05f ? 0.05f : scale;
    }

    public float drawStringWithShadow(GuiGraphics graphics, String text, double x, double y, int color) {
        if (this.useVanilla() || !this.glyphReady()) {
            return this.drawVanilla(graphics, text, x, y, color, true);
        }
        float shadowWidth = this.drawString(graphics, text, x + 0.5, y + 0.5, color, true);
        return Math.max(shadowWidth, this.drawString(graphics, text, x, y, color, false));
    }

    private void setupMinecraftColorcodes() {
        for (int index = 0; index < 32; ++index) {
            int noClue = (index >> 3 & 1) * 85;
            int red = (index >> 2 & 1) * 170 + noClue;
            int green = (index >> 1 & 1) * 170 + noClue;
            int blue = (index >> 0 & 1) * 170 + noClue;
            if (index == 6) {
                red += 85;
            }
            if (index >= 16) {
                red /= 4;
                green /= 4;
                blue /= 4;
            }
            this.colorCode[index] = (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
        }
    }

    private float drawVanilla(GuiGraphics graphics, String text, double x, double y, int color, boolean shadow) {
        float scale = this.vanillaScale();
        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        graphics.drawString(Minecraft.getInstance().font, text, (int)(x / (double)scale), (int)(y / (double)scale), color, shadow);
        graphics.pose().popMatrix();
        return (float)(x + (double)Minecraft.getInstance().font.width(text) * (double)scale);
    }
}

