/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.hud.Notifications;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.utils.ColorValue;
import java.util.function.Supplier;

public class NotificationModule
extends Module {
    public final BooleanSetting toggleNotify = new BooleanSetting("Toggle Notify", true);
    public final ListSetting infoDuration = new ListSetting("Display Time", 2000, 500, 10000);
    public final ColorValue backgroundTop = new ColorValue("Background Top", 0x343438);
    public final ColorValue backgroundBottom = new ColorValue("Background Bottom", 0x1C1C1F);
    public final ListSetting backgroundAlpha = new ListSetting("Background Alpha", 218, 0, 255);
    public final BooleanSetting rectangleCustom = new BooleanSetting("Rectangle Custom", false);
    public final ColorValue rectangleColor = new ColorValue("Rectangle Color", 3906559);
    public final ColorValue borderColor = new ColorValue("Border Color", 0xFFFFFF);
    public final ListSetting borderAlpha = new ListSetting("Border Alpha", 54, 0, 255);
    public final ListSetting shadowAlpha = new ListSetting("Shadow Alpha", 24, 0, 255);
    public final ColorValue titleColor = new ColorValue("Title Color", 0xF5F5F7);
    public final ColorValue textColor = new ColorValue("Text Color", 11447986);
    public final ListSetting textAlpha = new ListSetting("Text Alpha", 205, 0, 255);

    public NotificationModule() {
        super("Notification", Category.RENDER);
        this.values.add(this.toggleNotify);
        this.values.add(this.infoDuration);
        this.values.add(this.backgroundTop);
        this.values.add(this.backgroundBottom);
        this.values.add(this.backgroundAlpha);
        this.values.add(this.rectangleCustom);
        this.values.add(this.rectangleColor);
        this.values.add(this.borderColor);
        this.values.add(this.borderAlpha);
        this.values.add(this.shadowAlpha);
        this.values.add(this.titleColor);
        this.values.add(this.textColor);
        this.values.add(this.textAlpha);
        this.rectangleColor.setVisible(new Supplier<Boolean>(){

            @Override
            public Boolean get() {
                return (Boolean)NotificationModule.this.rectangleCustom.get();
            }
        });
    }

    public static NotificationModule active() {
        Module module = ModuleManager.getModule("Notification");
        if (module instanceof NotificationModule && module.enabled) {
            return (NotificationModule)module;
        }
        return null;
    }

    public int durationFor(Notifications.NotificationType type) {
        int duration = (Integer)this.infoDuration.get();
        if (type == Notifications.NotificationType.WARNING) {
            duration = 5000;
        } else if (type == Notifications.NotificationType.ERROR) {
            duration = 10000;
        }
        return duration;
    }
}

