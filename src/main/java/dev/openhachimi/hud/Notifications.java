/*
 * Decompiled with CFR.
 */
package dev.openhachimi.hud;

import dev.openhachimi.modules.NotificationModule;
import dev.openhachimi.modules.WatermarkModule;

public final class Notifications {

    private static void dispatch(String title, String message, NotificationType type, int duration) {
        WatermarkModule.postNotification(title, message, type, duration);
    }

    public static void showForced(String message, NotificationType type) {
        int duration = -1;
        NotificationModule config = NotificationModule.active();
        if (config != null) {
            duration = config.durationFor(type);
        }
        if (duration > 0 && duration < 1500) {
            duration = 1500;
        }
        Notifications.dispatch(Notifications.getTopText(type), message, type, duration);
    }

    public static void show(String message, NotificationType type, int duration) {
        Notifications.dispatch(Notifications.getTopText(type), message, type, duration);
    }

    public static void show(String message, NotificationType type) {
        Notifications.dispatch(Notifications.getTopText(type), message, type, -1);
    }

    private static String getTopText(NotificationType type) {
        if (type == NotificationType.WARNING) {
            return "Warning";
        }
        if (type == NotificationType.ERROR) {
            return "Error";
        }
        return "Hachimi";
    }

    public static void showToggle(String moduleName, boolean enabled) {
        NotificationModule config = NotificationModule.active();
        if (config == null) {
            return;
        }
        if (!((Boolean)config.toggleNotify.get()).booleanValue()) {
            return;
        }
        Notifications.dispatch(moduleName, enabled ? "Enabled" : "Disabled", enabled ? NotificationType.ENABLED : NotificationType.DISABLED, -1);
    }

    public enum NotificationType {
        INFO,
        WARNING,
        ERROR,
        NOTIFY,
        ENABLED,
        DISABLED
    }
}

