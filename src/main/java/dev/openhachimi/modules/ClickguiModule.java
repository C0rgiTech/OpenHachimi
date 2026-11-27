/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.render.ClickGuiScreen;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.ClickGUIRenderHelper;
import dev.openhachimi.utils.ColorValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;

public class ClickguiModule
extends Module {
    public final ModeSetting theme = new ModeSetting("Theme", ClickGUIRenderHelper.THEMES, ClickGUIRenderHelper.THEMES[0]);
    public final ModeSetting fontMode = new ModeSetting("Font", new String[]{"Custom", "Vanilla"}, "Custom");
    public final NumberSetting blur = new NumberSetting("Blur", 3.0f, 0.1f, 8.0f);
    public final NumberSetting opacity = new NumberSetting("Opacity", 1.0f, 0.0f, 1.0f);
    public final NumberSetting brightness = new NumberSetting("Brightness", 1.0f, 0.2f, 2.0f);
    public final ColorValue pillColor = new ColorValue("Pill Color", 0xF2FBFF);
    public final NumberSetting pillAlpha = new NumberSetting("Pill Alpha", 1.0f, 0.0f, 1.0f);
    public final ColorValue toggleOffColor = new ColorValue("Toggle Off", 10134445);
    public final NumberSetting logoBrightness = new NumberSetting("Logo Brightness", 1.0f, 0.2f, 2.5f);
    public final NumberSetting logoBackBrightness = new NumberSetting("Logo Back", 1.0f, 0.2f, 2.5f);
    public final NumberSetting categoryBrightness = new NumberSetting("Category Bright", 1.0f, 0.2f, 2.5f);
    public final NumberSetting pillBrightness = new NumberSetting("Chip Bright", 1.0f, 0.2f, 2.5f);
    public final BooleanSetting barHook = new BooleanSetting("Bar Hooks", true);

    public ClickguiModule() {
        super("ClickGui", Category.RENDER);
        this.key = 77;
        this.values.add(this.theme);
        this.values.add(this.blur);
        this.values.add(this.opacity);
        this.values.add(this.brightness);
        this.values.add(this.pillColor);
        this.values.add(this.pillAlpha);
        this.values.add(this.toggleOffColor);
        this.values.add(this.logoBrightness);
        this.values.add(this.logoBackBrightness);
        this.values.add(this.categoryBrightness);
        this.values.add(this.pillBrightness);
        this.values.add(this.barHook);
    }

    @Override
    public void onEnable() {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            this.enabled = false;
            return;
        }
        ClickGUIRenderHelper.isOpen = true;
        if (mc.screen instanceof ClickGuiScreen) {
            return;
        }
        this.openScreen(mc);
    }

    @Override
    public void onDisable() {
        final Minecraft mc = Minecraft.getInstance();
        ClickGUIRenderHelper.isOpen = false;
        if (mc == null) {
            return;
        }
        Runnable task = new Runnable(){

            @Override
            public void run() {
                try {
                    if (mc.screen instanceof ClickGuiScreen) {
                        mc.setScreen((Screen)null);
                    }
                }
                catch (Throwable throwable) {
                    // empty catch block
                }
            }
        };
        if (mc.isSameThread()) {
            task.run();
        } else {
            mc.execute(task);
        }
    }

    private void openScreen(final Minecraft mc) {
        Runnable task = new Runnable(){

            @Override
            public void run() {
                try {
                    if (mc.screen instanceof ClickGuiScreen) {
                        return;
                    }
                    mc.setScreen((Screen)new ClickGuiScreen());
                }
                catch (Throwable error) {
                    ClickGUIRenderHelper.isOpen = false;
                    ClickguiModule.this.enabled = false;
                }
            }
        };
        if (mc.isSameThread()) {
            task.run();
        } else {
            mc.execute(task);
        }
    }
}

