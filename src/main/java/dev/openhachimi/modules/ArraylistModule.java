/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.render.ArrayListPanelRenderer;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.RenderUtil;
import dev.openhachimi.utils.render.WorldRenderUtil;
import dev.openhachimi.utils.render.font.Font;
import dev.openhachimi.utils.render.font.FontManager;
import java.awt.Color;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.DoubleUnaryOperator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public class ArraylistModule
extends Module {
    private static final float OPAI_FONT_SIZE = 9.08f;
    private static final float OPAI_ROW_HEIGHT = 12.0f;
    private static final float OPAI_LEFT_PAD = 3.0f;
    private static final float OPAI_RIGHT_PAD = 2.0f;
    private static final float OPAI_EDGE_WIDTH = 1.0f;
    private static final float OPAI_EDGE_INSET = 0.5f;
    private static final float OPAI_TOP_INSET = 0.25f;
    private static final float OPAI_RADIUS = 5.0f;
    private static final float OPAI_STAIR_SNAP = 3.0f;
    private static final int OPAI_BACKGROUND = -871362544;
    private static final int OPAI_TEXT = -1;
    private static final int OPAI_ACCENT = -4471809;
    private static final float OPAI_CORNER_RADIUS = 2.7f;
    private static final float OPAI_GLOW_SIGMA = 1.1f;
    private static final int OPAI_GLOW_ALPHA = 44;
    private final NumberSetting offsetX = new NumberSetting("Offset X", 0.0f, -4000.0f, 4000.0f);
    private final NumberSetting offsetY = new NumberSetting("Offset Y", 0.0f, -4000.0f, 4000.0f);
    private final BooleanSetting showSuffix = new BooleanSetting("Show Suffix", true);
    private final BooleanSetting background = new BooleanSetting("Background", true);
    private final BooleanSetting glow = new BooleanSetting("Glow", true);
    private final BooleanSetting important = new BooleanSetting("Important", true);
    private final NumberSetting size = new NumberSetting("Size", 1.0f, 0.5f, 2.0f);
    private final ModeSetting theme = new ModeSetting("Style", new String[]{"Rainbow", "Curora", "Sunset", "Ocean", "Cotton Candy", "Lavender", "Peach", "Mint", "Cyberpunk", "Drift"}, "Drift");
    private final NumberSetting stairSnap = new NumberSetting("Stair Snap", 3.0f, 0.0f, 24.0f);
    private final BooleanSetting rightEdge = new BooleanSetting("Right Edge", true);
    private final Map<Module, Row> rowStates = new IdentityHashMap<Module, Row>();

    public ArraylistModule() {
        super("ArrayList", Category.RENDER);
        this.subscribeRender2D(this::hRender2D);
        this.offsetX.setVisible(() -> false);
        this.offsetY.setVisible(() -> false);
        this.values.add(this.offsetX);
        this.values.add(this.offsetY);
        this.values.add(this.showSuffix);
        this.values.add(this.background);
        this.values.add(this.glow);
        this.values.add(this.important);
        this.values.add(this.size);
        this.values.add(this.theme);
        this.values.add(this.stairSnap);
        this.values.add(this.rightEdge);
    }

    private String displayName(Module module) {
        String name = module.name;
        if (!((Boolean)this.showSuffix.get()).booleanValue()) {
            return name;
        }
        String suffix = null;
        for (int i = 0; i < module.values.size(); ++i) {
            if (!(module.values.get(i) instanceof ModeSetting)) continue;
            suffix = (String)((ModeSetting)module.values.get(i)).get();
            break;
        }
        if (suffix == null || suffix.isBlank()) {
            return name;
        }
        return name + " " + suffix.trim();
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getWindow() == null) {
            return;
        }
        float scale = ((Float)this.size.get()).floatValue();
        Font font = FontManager.regular;
        float opaiFontScale = font == null ? 1.0f : 9.08f * scale / (float)font.getHeight();
        List<Row> rows = this.updateRows(scale, opaiFontScale, true);
        this.renderOpai(graphics, mc, rows, scale, opaiFontScale);
    }

    private void renderOpai(GuiGraphics graphics, Minecraft mc, List<Row> rows, float scale, float fontScale) {
        Row row;
        int i;
        Font font = FontManager.regular;
        if (font == null) {
            return;
        }
        float rowHeight = 12.0f * scale;
        float boxWidth = 0.0f;
        float boxHeight = 0.0f;
        for (int i2 = 0; i2 < rows.size(); ++i2) {
            Row row2 = rows.get(i2);
            float progress = row2.progress();
            if (progress <= 0.01f) continue;
            boxWidth = Math.max(boxWidth, row2.opaiWidth);
            boxHeight += rowHeight * progress;
        }
        if (boxWidth <= 0.0f || boxHeight <= 0.0f) {
            return;
        }
        float anchorX = (float)mc.getWindow().getGuiScaledWidth() - 0.5f * scale - boxWidth;
        float anchorY = 0.25f * scale;
        float x = anchorX + ((Float)this.offsetX.get()).floatValue();
        float y = anchorY + ((Float)this.offsetY.get()).floatValue();
        float[] dragged = RenderUtil.hudDragOffset(mc, x, y, anchorX, anchorY, boxWidth, boxHeight, this.offsetX, this.offsetY, this);
        float right = dragged[0] + boxWidth;
        float cursorY = dragged[1];
        ArrayList<Placed> placed = new ArrayList<Placed>();
        float snapPx = ((Float)this.stairSnap.get()).floatValue() * scale;
        float[] rowWidths = new float[rows.size()];
        float prevWidth = -1.0f;
        for (i = 0; i < rows.size(); ++i) {
            boolean visible;
            row = rows.get(i);
            float w = row.opaiWidth;
            boolean bl = visible = row.progress() > 0.01f;
            if (visible && prevWidth > 0.0f && prevWidth - w <= snapPx) {
                w = prevWidth;
            }
            rowWidths[i] = w;
            if (!visible) continue;
            prevWidth = w;
        }
        for (i = 0; i < rows.size(); ++i) {
            row = rows.get(i);
            float progress = row.progress();
            if (progress <= 0.01f) continue;
            float width = rowWidths[i];
            float nextWidth = 0.0f;
            for (int j = i + 1; j < rows.size(); ++j) {
                if (rows.get(j).progress() <= 0.01f) continue;
                nextWidth = rowWidths[j];
                break;
            }
            float radius = Math.min(5.0f * scale, Math.max(0.0f, width - nextWidth));
            float slide = (width + 8.0f * scale) * (1.0f - progress);
            placed.add(new Placed(row, right - width + slide, cursorY, width, rowHeight, radius, progress));
            cursorY += rowHeight * progress;
        }
        if (placed.isEmpty()) {
            return;
        }
        if (!this.drawOpaiPanel(graphics, placed, scale)) {
            this.drawOpaiRowsFallback(graphics, placed, scale);
        }
        float textOffset = (rowHeight - (float)font.getHeight() * fontScale) / 2.0f;
        for (int i3 = 0; i3 < placed.size(); ++i3) {
            Placed item = placed.get(i3);
            int alpha = Math.round(255.0f * item.progress) << 24;
            float textY = item.y + textOffset;
            float textX = item.x + 3.0f * scale;
            this.drawLabel(graphics, font, item.row.opaiName, alpha | 0xFFFFFF, textX, textY, fontScale);
            if (item.row.opaiSuffix.isEmpty()) continue;
            float suffixX = textX + (item.row.opaiNameWidth + item.row.opaiGap) * fontScale;
            int suffixColor = alpha | this.colorForPosition(i3, Math.max(1, placed.size() - 1)) & 0xFFFFFF;
            this.drawLabel(graphics, font, item.row.opaiSuffix, suffixColor, suffixX, textY, fontScale);
        }
    }

    private void drawLabel(GuiGraphics graphics, Font font, String text, int color, float x, float y, float fontScale) {
        if (text == null || text.isEmpty()) {
            return;
        }
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(fontScale, fontScale);
        font.drawString(graphics, text, 0.0, 0.0, color, false);
        graphics.pose().popMatrix();
    }

    private List<Row> updateRows(float scale, float fontScale, boolean opai) {
        Font font = FontManager.regular;
        for (Module module : ModuleManager.modules) {
            if (module == this || module.name == null || module.name.isEmpty() || !module.canBeEnabled) {
                this.rowStates.remove(module);
                continue;
            }
            if (((Boolean)module.invisible.get()).booleanValue()) {
                Row hiddenRow = this.rowStates.get(module);
                if (hiddenRow == null) continue;
                hiddenRow.setTargetVisible(false);
                continue;
            }
            if (((Boolean)this.important.get()).booleanValue() && module.category == Category.RENDER) {
                this.rowStates.remove(module);
                continue;
            }
            Row row = this.rowStates.get(module);
            if (module.enabled) {
                if (row == null) {
                    row = new Row(module);
                    this.rowStates.put(module, row);
                }
                String displayName = this.displayName(module);
                float textWidth = font != null && !displayName.isEmpty() ? (float)font.getStringWidth(displayName) : 0.0f;
                row.updateMetrics(displayName, textWidth, textWidth);
                String opaiName = ArraylistModule.spacedName(module.name);
                String opaiSuffix = this.opaiSuffix(module);
                float nameWidth = font == null ? 0.0f : (float)font.getStringWidth(opaiName);
                float gap = opaiSuffix.isEmpty() || font == null ? 0.0f : (float)font.getStringWidth(" ");
                float suffixWidth = font == null ? 0.0f : (float)font.getStringWidth(opaiSuffix);
                float opaiWidth = 6.0f * scale + (nameWidth + gap + suffixWidth) * fontScale;
                row.updateOpaiMetrics(opaiName, opaiSuffix, nameWidth, gap, opaiWidth);
                row.setTargetVisible(true);
                continue;
            }
            if (row == null) continue;
            row.setTargetVisible(false);
        }
        for (Row row : this.rowStates.values()) {
            row.tick();
        }
        this.rowStates.values().removeIf(Row::isFinishedRemoving);
        ArrayList<Row> rows = new ArrayList<Row>(this.rowStates.values());
        rows.sort((a, b) -> Float.compare(b.opaiWidth, a.opaiWidth));
        return rows;
    }

    private static String spacedName(String name) {
        return name.replaceAll("([A-Z]+)([A-Z][a-z])", "$1 $2").replaceAll("([a-z0-9])([A-Z])", "$1 $2");
    }

    private static float easeInPow3(double t) {
        return (float)Math.pow(t, 3.0);
    }

    private String opaiSuffix(Module module) {
        if (!((Boolean)this.showSuffix.get()).booleanValue()) {
            return "";
        }
        String name = module.name;
        if ("HUD".equals(name) || "ClickGUI".equals(name) || "Theme".equals(name)) {
            return "";
        }
        if ("KillAura".equals(name)) {
            for (int i = 0; i < module.values.size(); ++i) {
                if (!(module.values.get(i) instanceof ModeSetting)) continue;
                ModeSetting setting = (ModeSetting)module.values.get(i);
                for (String mode : setting.getModes()) {
                    if (!"AutoBlock".equals(mode)) continue;
                    return ((String)setting.get()).trim();
                }
            }
            return "";
        }
        for (int i = 0; i < module.values.size(); ++i) {
            if (!(module.values.get(i) instanceof ModeSetting)) continue;
            String value = (String)((ModeSetting)module.values.get(i)).get();
            return value == null ? "" : value.trim();
        }
        return "";
    }

    private float pixelSnap() {
        double scale = Minecraft.getInstance().getWindow().getGuiScale();
        return scale <= 0.0 ? 1.0f : (float)(1.0 / scale);
    }

    private static int themeColor(String name, double position, float saturation, float brightness) {
        float[][] colors = ArrayListThemeColors.get(name);
        if (colors.length == 0) {
            return -1;
        }
        if ((position %= 1.0) < 0.0) {
            position += 1.0;
        }
        double scaledPos = position * (double)(colors.length - 1);
        int index = (int)Math.floor(scaledPos);
        double fraction = scaledPos - (double)index;
        fraction = fraction * fraction * (3.0 - 2.0 * fraction);
        if (index >= colors.length - 1) {
            float[] c = colors[colors.length - 1];
            return Color.getHSBColor(c[0], c[1] * saturation / 100.0f, c[2] * brightness / 100.0f).getRGB();
        }
        float[] c2 = colors[index + 1];
        float hue2 = c2[0];
        float[] c1 = colors[index];
        float hue1 = c1[0];
        float hueDiff = hue2 - hue1;
        if (Math.abs(hueDiff) > 0.5f) {
            if (hueDiff > 0.0f) {
                hue1 += 1.0f;
            } else {
                hue2 += 1.0f;
            }
        }
        float hue = (float)((double)(hue1 + (hue2 - hue1) * (float)fraction) % 1.0);
        float sat = (float)((double)(c1[1] + (c2[1] - c1[1]) * (float)fraction));
        float bri = (float)((double)(c1[2] + (c2[2] - c1[2]) * (float)fraction));
        sat = Math.min(1.0f, sat * saturation / 100.0f);
        bri = Math.min(1.0f, bri * brightness / 100.0f);
        return Color.getHSBColor(hue, sat, bri).getRGB();
    }

    private static void drawRounded(GuiGraphics graphics, float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft, int color) {
        if (width < 0.5f || height < 0.5f) {
            return;
        }
        WorldRenderUtil.corners(RenderContext.matrix(), x, y, width, height, topLeft, topRight, bottomRight, bottomLeft, color);
    }

    private int colorForPosition(int rowIndex, int maxRowIndex) {
        int speed = 5;
        int offset = rowIndex * 77;
        String themeName = (String)this.theme.get();
        double position = (double)((System.currentTimeMillis() / (long)speed + (long)offset) % 1000L) / 1000.0;
        return ArraylistModule.themeColor(themeName, position, 90.0f, 100.0f);
    }

    private boolean drawOpaiPanel(GuiGraphics graphics, List<Placed> placed, float scale) {
        int count = placed.size();
        if (count > 96) {
            return false;
        }
        float[] rows = new float[count * 4];
        for (int i = 0; i < count; ++i) {
            Placed item = placed.get(i);
            rows[i * 4] = item.x;
            rows[i * 4 + 1] = item.y;
            rows[i * 4 + 2] = item.x + item.width;
            rows[i * 4 + 3] = item.y + item.height * item.progress;
        }
        int fill = (Boolean)this.background.get() != false ? -871362544 : 0x101010;
        int shadow = (Boolean)this.glow.get() != false ? 0x2C000000 : 0;
        float sigma = 2.7f * scale / 1.86f;
        int edgeColor = (Boolean)this.rightEdge.get() != false ? -4471809 : 0;
        return ArrayListPanelRenderer.stairs(RenderContext.matrix(), rows, count, sigma, 1.1f * scale, fill, shadow, edgeColor, 1.0f * scale);
    }

    private void drawOpaiRowsFallback(GuiGraphics graphics, List<Placed> placed, float scale) {
        int alpha;
        Placed item;
        int i;
        if (((Boolean)this.glow.get()).booleanValue()) {
            for (i = 0; i < placed.size(); ++i) {
                item = placed.get(i);
                alpha = Math.round(44.0f * item.progress) << 24;
                if (alpha <= 0) continue;
                WorldRenderUtil.glowCorners(RenderContext.matrix(), item.x, item.y, item.width, item.height, 0.0f, 0.0f, 0.0f, item.radius, 1.1f * scale, alpha);
            }
        }
        if (((Boolean)this.background.get()).booleanValue()) {
            for (i = 0; i < placed.size(); ++i) {
                item = placed.get(i);
                alpha = Math.round(204.0f * item.progress) << 24;
                ArraylistModule.drawRounded(graphics, item.x, item.y, item.width, item.height, 0.0f, 0.0f, 0.0f, item.radius, alpha | 0x101010);
            }
        }
        for (i = 0; i < placed.size(); ++i) {
            item = placed.get(i);
            alpha = Math.round(255.0f * item.progress) << 24;
            if (!((Boolean)this.rightEdge.get()).booleanValue()) continue;
            ArraylistModule.drawRounded(graphics, item.x + item.width - 1.0f * scale, item.y, 1.0f * scale, item.height, 0.0f, 0.0f, 0.0f, 0.0f, alpha | 0xBBC3FF);
        }
    }

    private static float easeOutPow3(double t) {
        return (float)(1.0 - Math.pow(1.0 - t, 3.0));
    }

    private static float easeOutSine(double t) {
        return (float)Math.sin(t * Math.PI / 2.0);
    }

    private static final class Row {
        final Module module;
        final Timer progress = new Timer();
        String name = "";
        String opaiName = "";
        String opaiSuffix = "";
        float rowWidth;
        float opaiNameWidth;
        float opaiGap;
        float opaiWidth;
        boolean targetVisible;

        Row(Module module) {
            this.module = module;
            this.progress.setCurrent(0.0f);
        }

        void tick() {
            this.progress.tick();
        }

        float progress() {
            return Math.max(0.0f, Math.min(1.0f, this.progress.value()));
        }

        void setTargetVisible(boolean visible) {
            if (this.targetVisible == visible) {
                return;
            }
            this.targetVisible = visible;
            float current = this.progress.value();
            this.progress.setFrom(current);
            this.progress.setTo(visible ? 1.0f : 0.0f);
            this.progress.setStart(System.currentTimeMillis());
            this.progress.setDuration(visible ? 240.0f : 180.0f);
            this.progress.setEasing(visible ? ArraylistModule::easeOutPow3 : ArraylistModule::easeInPow3);
        }

        void updateOpaiMetrics(String name, String suffix, float nameWidth, float gap, float width) {
            this.opaiName = name;
            this.opaiSuffix = suffix;
            this.opaiNameWidth = nameWidth;
            this.opaiGap = gap;
            this.opaiWidth = width;
        }

        void updateMetrics(String displayName, float textWidth, float rowWidth) {
            this.name = displayName;
            this.rowWidth = rowWidth;
        }

        boolean isFinishedRemoving() {
            return !this.targetVisible && this.progress() <= 0.01f && this.progress.done();
        }
    }

    private static final class Placed {
        final Row row;
        final float x;
        final float y;
        final float width;
        final float height;
        final float radius;
        final float progress;

        Placed(Row row, float x, float y, float width, float height, float radius, float progress) {
            this.row = row;
            this.x = x;
            this.y = y;
            this.width = width;
            this.height = height;
            this.radius = radius;
            this.progress = progress;
        }
    }

    private static final class ArrayListThemeColors {
        private static final float[][] DRIFT = new float[][]{{0.6f, 0.65f, 0.9f}, {0.65f, 0.55f, 0.95f}, {0.7f, 0.5f, 1.0f}, {0.75f, 0.55f, 0.95f}, {0.68f, 0.6f, 0.9f}, {0.6f, 0.65f, 0.9f}};
        private static final float[][] RAINBOW = new float[][]{{0.0f, 0.5f, 1.0f}, {0.17f, 0.5f, 1.0f}, {0.33f, 0.5f, 1.0f}, {0.5f, 0.5f, 1.0f}, {0.67f, 0.5f, 1.0f}, {0.83f, 0.5f, 1.0f}, {1.0f, 0.5f, 1.0f}};
        private static final float[][] AURORA = new float[][]{{0.45f, 0.7f, 1.0f}, {0.52f, 0.6f, 1.0f}, {0.72f, 0.55f, 0.95f}, {0.82f, 0.5f, 0.9f}, {0.9f, 0.55f, 0.95f}, {0.45f, 0.7f, 1.0f}};
        private static final float[][] SUNSET = new float[][]{{0.98f, 0.7f, 1.0f}, {0.05f, 0.75f, 1.0f}, {0.12f, 0.65f, 1.0f}, {0.15f, 0.5f, 1.0f}, {0.95f, 0.55f, 0.95f}, {0.98f, 0.7f, 1.0f}};
        private static final float[][] OCEAN = new float[][]{{0.57f, 0.8f, 0.9f}, {0.53f, 0.7f, 0.95f}, {0.5f, 0.6f, 1.0f}, {0.47f, 0.55f, 0.95f}, {0.43f, 0.5f, 0.9f}, {0.57f, 0.8f, 0.9f}};
        private static final float[][] COTTON = new float[][]{{0.92f, 0.4f, 1.0f}, {0.88f, 0.35f, 1.0f}, {0.8f, 0.3f, 1.0f}, {0.7f, 0.35f, 1.0f}, {0.6f, 0.4f, 1.0f}, {0.92f, 0.4f, 1.0f}};
        private static final float[][] LAVENDER = new float[][]{{0.75f, 0.5f, 0.9f}, {0.78f, 0.45f, 0.95f}, {0.82f, 0.4f, 1.0f}, {0.85f, 0.35f, 1.0f}, {0.8f, 0.45f, 0.95f}, {0.75f, 0.5f, 0.9f}};
        private static final float[][] PEACH = new float[][]{{0.05f, 0.5f, 1.0f}, {0.08f, 0.45f, 1.0f}, {0.1f, 0.4f, 1.0f}, {0.98f, 0.45f, 1.0f}, {0.95f, 0.5f, 1.0f}, {0.05f, 0.5f, 1.0f}};
        private static final float[][] MINT = new float[][]{{0.42f, 0.55f, 0.95f}, {0.45f, 0.5f, 1.0f}, {0.48f, 0.45f, 1.0f}, {0.5f, 0.4f, 0.95f}, {0.47f, 0.5f, 1.0f}, {0.42f, 0.55f, 0.95f}};
        private static final float[][] CYBER = new float[][]{{0.85f, 0.75f, 1.0f}, {0.9f, 0.7f, 1.0f}, {0.95f, 0.65f, 0.95f}, {0.55f, 0.75f, 1.0f}, {0.5f, 0.7f, 1.0f}, {0.85f, 0.75f, 1.0f}};

        private ArrayListThemeColors() {
        }

        static float[][] get(String name) {
            String key;
            switch (key = name.toLowerCase(Locale.ROOT)) {
                case "rainbow": {
                    return RAINBOW;
                }
                case "aurora": 
                case "curora": {
                    return AURORA;
                }
                case "sunset": {
                    return SUNSET;
                }
                case "ocean": {
                    return OCEAN;
                }
                case "cotton candy": {
                    return COTTON;
                }
                case "lavender": {
                    return LAVENDER;
                }
                case "peach": {
                    return PEACH;
                }
                case "mint": {
                    return MINT;
                }
                case "cyberpunk": {
                    return CYBER;
                }
            }
            return DRIFT;
        }
    }

    static final class Timer {
        private float value;
        private float from;
        private float to;
        private long start;
        private float durationMs = 1.0f;
        private DoubleUnaryOperator easing = t -> t;

        Timer() {
        }

        boolean done() {
            return (float)((double)System.currentTimeMillis() - (double)this.start) >= this.durationMs;
        }

        float value() {
            return this.value;
        }

        void tick() {
            float t = (float)((double)System.currentTimeMillis() - (double)this.start) / this.durationMs;
            if (t < 0.0f) {
                t = 0.0f;
            }
            if (t > 1.0f) {
                t = 1.0f;
            }
            this.value = (float)((double)this.from + ((double)this.to - (double)this.from) * this.easing.applyAsDouble(t));
        }

        void setStart(long t) {
            this.start = t;
        }

        void setFrom(float v) {
            this.from = v;
            this.value = v;
        }

        void animate(float target, float durationSec, DoubleUnaryOperator easingFn) {
            this.from = this.value;
            this.to = target;
            this.durationMs = Math.max(1.0f, durationSec * 1000.0f);
            this.start = System.currentTimeMillis();
            this.easing = easingFn;
        }

        void setCurrent(float v) {
            this.value = v;
            this.from = v;
            this.to = v;
        }

        void setEasing(DoubleUnaryOperator e) {
            this.easing = e;
        }

        void setTo(float v) {
            this.to = v;
        }

        void setDuration(float ms) {
            this.durationMs = Math.max(1.0f, ms);
        }
    }
}

