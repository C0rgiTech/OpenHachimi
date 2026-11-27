/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.hud.Notifications;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.security.NativeLoader;
import dev.openhachimi.security.NativeOverlayBridge;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.utils.render.MsaaOverlayCapture;
import java.util.Locale;

public class OBSBypassModule
extends Module {
    private static OBSBypassModule INSTANCE;
    private final ModeSetting mode = new ModeSetting("Mode", new String[]{"Overlay", "Off"}, "Overlay");
    private final BooleanSetting hide3d = new BooleanSetting("Hide 3D While Capturing", false);
    private static long lastProbeMs;
    private static boolean lastProbe;

    public OBSBypassModule() {
        super("OBSBypass", Category.RENDER);
        INSTANCE = this;
        this.values.add(this.mode);
        this.values.add(this.hide3d);
    }

    public static OBSBypassModule instance() {
        return INSTANCE;
    }

    @Override
    public void onEnable() {
        if (!NativeOverlayBridge.available()) {
            try {
                Notifications.show("OBSBypass \u4e0d\u53ef\u7528\uff1a" + OBSBypassModule.availableReason(), Notifications.NotificationType.WARNING, 8000);
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    @Override
    public void onDisable() {
        try {
            MsaaOverlayCapture.get().shutdown();
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static MsaaOverlayCapture overlay() {
        return MsaaOverlayCapture.get();
    }

    public boolean suppress3d() {
        return this.enabled && Boolean.TRUE.equals(this.hide3d.get()) && OBSBypassModule.captureRunning();
    }

    public boolean diverting() {
        return this.enabled && this.overlayMode() && NativeOverlayBridge.available();
    }

    public static boolean captureRunning() {
        long now = System.currentTimeMillis();
        if (now - lastProbeMs < 2000L) {
            return lastProbe;
        }
        lastProbeMs = now;
        boolean found = false;
        try {
            found = ProcessHandle.allProcesses().anyMatch(ph -> ph.info().command().map(c -> {
                String s = c.toLowerCase(Locale.ROOT);
                return s.endsWith("obs64.exe") || s.endsWith("obs32.exe") || s.endsWith("streamlabs obs.exe") || s.contains("obs-studio");
            }).orElse(false));
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        lastProbe = found;
        return found;
    }

    public static String unavailableReason() {
        return NativeOverlayBridge.why() + " / " + NativeLoader.loadError();
    }

    public boolean overlayMode() {
        return !"Off".equals(this.mode.get());
    }

    public static String availableReason() {
        return NativeOverlayBridge.why() + " / " + NativeLoader.loadError();
    }
}

