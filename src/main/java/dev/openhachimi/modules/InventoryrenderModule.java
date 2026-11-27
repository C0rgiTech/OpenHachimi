/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.hud.DraggedHUDManager;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.RenderUtil;
import dev.openhachimi.utils.render.WorldRenderUtil;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

public class InventoryrenderModule
extends Module {
    private static final int COLUMNS = 9;
    private static final int ROWS = 3;
    private static final int HOTBAR_START = 0;
    private static final int INVENTORY_START = 9;
    private static final float RADIUS = 6.0f;
    private static final float SLOT_RADIUS = 3.5f;
    private static final float PADDING = 5.0f;
    private static final float SLOT_GAP = 2.0f;
    private static final float HOTBAR_GAP = 6.0f;
    private static final float RIM = 1.0f;
    public final ListSetting posX = new ListSetting("X", 20, 0, 4000);
    public final ListSetting posY = new ListSetting("Y", 20, 0, 4000);
    public final ListSetting slotSize = new ListSetting("Slot Size", 24, 16, 48);
    public final NumberSetting opacity = new NumberSetting("Opacity", 0.45f, 0.05f, 1.0f);
    public final BooleanSetting lightTheme = new BooleanSetting("Light Background", false);
    public final BooleanSetting showCounts = new BooleanSetting("Show Item Counts", true);
    private static final DraggedHUDManager.Draggable OWNER = new DraggedHUDManager.Draggable(){};

    public InventoryrenderModule() {
        super("InventoryRender", Category.RENDER);
        this.subscribeRender2D(this::hRender2D);
        this.values.add(this.posX);
        this.values.add(this.posY);
        this.values.add(this.slotSize);
        this.values.add(this.opacity);
        this.values.add(this.lightTheme);
        this.values.add(this.showCounts);
    }

    private static float hit(double mouseX, double mouseY, float gridX, float slotY, float size, float step) {
        if (mouseY < (double)slotY || mouseY > (double)(slotY + size)) {
            return -1.0f;
        }
        for (int col = 0; col < 9; ++col) {
            float slotX = gridX + (float)col * step;
            if (!(mouseX >= (double)slotX) || !(mouseX <= (double)(slotX + size))) continue;
            return slotX;
        }
        return -1.0f;
    }

    private static void rounded(GuiGraphics graphics, float x, float y, float width, float height, float radius, int color) {
        if (!WorldRenderUtil.box(RenderContext.matrix(), x, y, width, height, radius, color)) {
            RenderUtil.drawRoundedRect(graphics, x, y, width, height, radius, color);
        }
    }

    private static void drawSlots(GuiGraphics graphics, Minecraft mc, float gridX, float gridY, float size, float step, int rows, int startIndex, int slotColor, boolean counts) {
        for (int row = 0; row < rows; ++row) {
            for (int col = 0; col < 9; ++col) {
                float slotX = gridX + (float)col * step;
                float slotY = gridY + (float)row * step;
                InventoryrenderModule.rounded(graphics, slotX, slotY, size, size, 3.5f, slotColor);
                ItemStack stack = mc.player.getInventory().getItem(startIndex + row * 9 + col);
                if (stack.isEmpty()) continue;
                float offset = (size - 16.0f) * 0.5f;
                int itemX = Math.round(slotX + offset);
                int itemY = Math.round(slotY + offset);
                graphics.renderItem(stack, itemX, itemY);
                if (!counts) continue;
                graphics.renderItemDecorations(mc.font, stack, itemX, itemY);
            }
        }
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return;
        }
        float size = ((Integer)this.slotSize.get()).floatValue();
        float op = ((Float)this.opacity.get()).floatValue();
        boolean light = (Boolean)this.lightTheme.get();
        boolean counts = (Boolean)this.showCounts.get();
        float step = size + 2.0f;
        float gridW = 9.0f * step - 2.0f;
        float invH = 3.0f * step - 2.0f;
        float panelW = gridW + 10.0f;
        float panelH = 10.0f + invH + 6.0f + size;
        float x = ((Integer)this.posX.get()).floatValue();
        float y = ((Integer)this.posY.get()).floatValue();
        if (mc.screen != null) {
            float[] drag = InventoryrenderModule.handleDrag(mc, x, y, panelW, panelH);
            x = drag[0];
            y = drag[1];
            this.posX.set(Math.round(x));
            this.posY.set(Math.round(y));
        } else {
            DraggedHUDManager.release();
        }
        int panelAlpha = Math.round(255.0f * op);
        int panelRgb = light ? 0xECECEC : 0x101010;
        int rimRgb = light ? 0 : 0xFFFFFF;
        int slotRgb = light ? 0 : 0xFFFFFF;
        int slotAlpha = Math.round((float)(light ? 18 : 26) * Math.min(1.0f, op * 1.4f));
        int rimAlpha = Math.round((float)(light ? 28 : 22) * op);
        float gridX = x + 5.0f;
        float gridY = y + 5.0f;
        float hotY = gridY + invH + 6.0f;
        InventoryrenderModule.rounded(graphics, x - 1.0f, y - 1.0f, panelW + 2.0f, panelH + 2.0f, 7.0f, rimAlpha << 24 | rimRgb);
        InventoryrenderModule.rounded(graphics, x, y, panelW, panelH, 6.0f, panelAlpha << 24 | panelRgb);
        int slotColor = slotAlpha << 24 | slotRgb;
        InventoryrenderModule.drawSlots(graphics, mc, gridX, gridY, size, step, 3, 9, slotColor, counts);
        InventoryrenderModule.drawSlots(graphics, mc, gridX, hotY, size, step, 1, 0, slotColor, counts);
        float divY = gridY + invH + 3.0f;
        int divAlpha = Math.round((float)(light ? 26 : 18) * op);
        WorldRenderUtil.capsule(RenderContext.matrix(), gridX + 2.0f, divY, gridX + gridW - 2.0f, divY, 0.5f, divAlpha << 24 | rimRgb);
        InventoryrenderModule.highlight(graphics, mc, gridX, gridY, size, step, light, op, invH, hotY);
    }

    private static float[] handleDrag(Minecraft mc, float x, float y, float width, float height) {
        double mouseX = mc.mouseHandler.xpos() * (double)mc.getWindow().getGuiScaledWidth() / (double)mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * (double)mc.getWindow().getGuiScaledHeight() / (double)mc.getWindow().getScreenHeight();
        boolean down = GLFW.glfwGetMouseButton((long)mc.getWindow().handle(), (int)0) == 1;
        DraggedHUDManager.updateMouse(mouseX, mouseY, down);
        DraggedHUDManager.offer(OWNER, x - 5.0f, y - 5.0f, width + 10.0f, height + 10.0f);
        if (!DraggedHUDManager.isActive(OWNER)) {
            return new float[]{x, y};
        }
        return new float[]{(float)mouseX - DraggedHUDManager.grabOffsetX(), (float)mouseY - DraggedHUDManager.grabOffsetY()};
    }

    private static void highlight(GuiGraphics graphics, Minecraft mc, float gridX, float gridY, float size, float step, boolean light, float op, float invH, float hotY) {
        double mouseX = mc.mouseHandler.xpos() * (double)mc.getWindow().getGuiScaledWidth() / (double)mc.getWindow().getScreenWidth();
        double mouseY = mc.mouseHandler.ypos() * (double)mc.getWindow().getGuiScaledHeight() / (double)mc.getWindow().getScreenHeight();
        int hoverAlpha = Math.round((float)(light ? 32 : 30) * op);
        int hoverColor = hoverAlpha << 24 | (light ? 0 : 0xFFFFFF);
        for (int row = 0; row < 3; ++row) {
            float slotY = gridY + (float)row * step;
            float hit = InventoryrenderModule.hit(mouseX, mouseY, gridX, slotY, size, step);
            if (!(hit >= 0.0f)) continue;
            InventoryrenderModule.rounded(graphics, hit, slotY, size, size, 3.5f, hoverColor);
            return;
        }
        float hit = InventoryrenderModule.hit(mouseX, mouseY, gridX, hotY, size, step);
        if (hit >= 0.0f) {
            InventoryrenderModule.rounded(graphics, hit, hotY, size, size, 3.5f, hoverColor);
        }
    }
}

