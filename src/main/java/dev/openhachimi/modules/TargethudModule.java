/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.hud.RenderableHud;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.render.targethuds.DefaultTargetHUD;
import dev.openhachimi.render.targethuds.ModernTargetHUD;
import dev.openhachimi.render.targethuds.OpaiTargetHUD;
import dev.openhachimi.render.targethuds.SimpleTargetHUD;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.ModeSetting;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;

public class TargethudModule
extends Module {
    private final ModeSetting mode = new ModeSetting("Mode", new String[]{"Modern", "Default", "Simple", "Opai"}, "Simple");
    public final ModeSetting displayMode = new ModeSetting("Display Mode", new String[]{"Aim", "Attack", "None"}, "Aim");
    public final BooleanSetting showArmor = new BooleanSetting("Show Armor", true);
    public final ListSetting posX = new ListSetting("PosX", 100, 0, 2000);
    public final ListSetting posY = new ListSetting("PosY", 100, 0, 1000);
    private final RenderableHud modernHUD = new ModernTargetHUD();
    private final RenderableHud defaultHUD = new DefaultTargetHUD();
    private final RenderableHud simpleHUD = new SimpleTargetHUD();
    private final RenderableHud opaiHUD = new OpaiTargetHUD();

    public TargethudModule() {
        super("TargetHUD", Category.RENDER);
        this.subscribeRender2D(this::hRender2D);
        this.posX.setVisible(new Supplier<Boolean>(){

            @Override
            public Boolean get() {
                return false;
            }
        });
        this.posY.setVisible(new Supplier<Boolean>(){

            @Override
            public Boolean get() {
                return false;
            }
        });
        this.showArmor.setVisible(new Supplier<Boolean>(){

            @Override
            public Boolean get() {
                return TargethudModule.this.mode.isMode("Opai");
            }
        });
        this.values.add(this.mode);
        this.values.add(this.displayMode);
        this.values.add(this.showArmor);
        this.values.add(this.posX);
        this.values.add(this.posY);
    }

    private void hRender2D(GuiGraphics g, float partialTick) {
        if (this.mode.isMode("Modern")) {
            this.modernHUD.render(g, partialTick, this);
        } else if (this.mode.isMode("Default")) {
            this.defaultHUD.render(g, partialTick, this);
        } else if (this.mode.isMode("Opai")) {
            this.opaiHUD.render(g, partialTick, this);
        } else {
            this.simpleHUD.render(g, partialTick, this);
        }
    }
}

