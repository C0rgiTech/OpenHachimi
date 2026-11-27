/*
 * Decompiled with CFR.
 */
package dev.openhachimi.render;

import dev.openhachimi.config.ConfigLoadManager;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.modules.OBSBypassModule;
import dev.openhachimi.utils.ClickGUIRenderHelper;
import dev.openhachimi.utils.render.MsaaOverlayCapture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public class ClickGuiScreen
extends Screen {

    public ClickGuiScreen() {
        super((Component)Component.literal((String)"GuiConfigMenu"));
    }

    public void onClose() {
        super.onClose();
        ClickGUIRenderHelper.finishEdit();
        ClickGUIRenderHelper.isOpen = false;
        Module clickGui = ModuleManager.getModule("ClickGui");
        if (clickGui != null && clickGui.enabled) {
            clickGui.enabled = false;
        }
        ConfigLoadManager.getInstance().saveConfig();
    }

    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
        try {
            if (this.minecraft == null) {
                ClickGUIRenderHelper.isOpen = false;
                return;
            }
            super.render(g, mouseX, mouseY, partialTicks);
            OBSBypassModule obs = OBSBypassModule.instance();
            if (obs != null && obs.diverting()) {
                boolean composed = false;
                try {
                    composed = ModuleManager.renderOverlayComposite(g, mouseX, mouseY, partialTicks);
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
                if (composed) {
                    return;
                }
            } else {
                try {
                    MsaaOverlayCapture.get().ensureClosed();
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
            ClickGUIRenderHelper.onRender2D(g, mouseX, mouseY);
        }
        catch (Throwable error) {
            ClickGUIRenderHelper.isOpen = false;
        }
    }

    public boolean isPauseScreen() {
        return false;
    }

    public boolean charTyped(CharacterEvent event) {
        if (ClickGUIRenderHelper.onCharTyped((char)event.codepoint())) {
            return true;
        }
        return super.charTyped(event);
    }

    public boolean keyPressed(KeyEvent event) {
        if (ClickGUIRenderHelper.onKeyPressed(event.key())) {
            return true;
        }
        return super.keyPressed(event);
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        ClickGUIRenderHelper.handleMouseReleased(event.button(), (int)event.x(), (int)event.y());
        return super.mouseReleased(event);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (ClickGUIRenderHelper.handleMousePressed(event.button(), (int)event.x(), (int)event.y())) {
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        ClickGUIRenderHelper.handleScroll(scrollY, (int)mouseX, (int)mouseY);
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}

