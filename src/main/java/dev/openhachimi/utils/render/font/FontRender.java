/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render.font;

import dev.openhachimi.utils.render.font.FontChar;
import dev.openhachimi.utils.render.font.GlyphLayout;
import java.nio.ByteBuffer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

public class FontRender {
    private final FontChar font;

    public FontRender(ByteBuffer buffer, int fontHeight, int from, int to, int atlasSize) {
        this.font = new FontChar(buffer, fontHeight, from, to, atlasSize);
    }

    public FontChar getFont() {
        return this.font;
    }

    public int getHeight() {
        return (int)this.font.getHeight();
    }

    public float drawString(GuiGraphics guiGraphics, String text, double x, double y, int color) {
        return this.drawString(guiGraphics, text, x, y, color, false);
    }

    public float drawString(GuiGraphics guiGraphics, String text, double x, double y, int color, boolean shadow) {
        Identifier texture;
        if (text == null) {
            return 0.0f;
        }
        if ((color & 0xFC000000) == 0) {
            color |= 0xFF000000;
        }
        if (shadow) {
            color = (color & 0xFCFCFC) >> 2 | color & 0xFF000000;
        }
        if ((texture = this.font.id()) == null) {
            return (float)x;
        }
        int atlas = this.font.getAtlasSize();
        double baseY = y + (double)(this.font.getAscent() * this.font.getScale());
        double penX = x;
        int from = this.font.getFrom();
        GlyphLayout[] charData = this.font.getCharData();
        for (int i = 0; i < text.length(); ++i) {
            GlyphLayout m;
            int idx = text.charAt(i) - from;
            if (idx < 0 || idx >= charData.length) {
                idx = 0;
            }
            if ((m = charData[idx]) == null) continue;
            float glyphX = (float)(penX + (double)m.x0);
            float glyphY = (float)(baseY + (double)m.y0);
            int glyphW = Math.round(m.x1 - m.x0);
            int glyphH = Math.round(m.y1 - m.y0);
            if (glyphW > 0 && glyphH > 0) {
                int px = (int)Math.floor(glyphX);
                int py = (int)Math.floor(glyphY);
                guiGraphics.pose().pushMatrix();
                guiGraphics.pose().translate(glyphX - (float)px, glyphY - (float)py);
                guiGraphics.blit(RenderPipelines.GUI_TEXTURED, texture, px, py, m.u0 * (float)atlas, m.v0 * (float)atlas, glyphW, glyphH, atlas, atlas, color);
                guiGraphics.pose().popMatrix();
            }
            penX += (double)m.xAdvance;
        }
        return (float)penX;
    }

    public int getStringWidth(String text) {
        return (int)Math.round(this.font.getWidth(text));
    }

    public float drawStringWithShadow(GuiGraphics guiGraphics, String text, double x, double y, int color) {
        float w1 = this.drawString(guiGraphics, text, x + 0.5, y + 0.5, color, true);
        float w2 = this.drawString(guiGraphics, text, x, y, color, false);
        return Math.max(w1, w2);
    }
}

