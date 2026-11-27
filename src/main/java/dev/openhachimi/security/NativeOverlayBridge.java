/*
 * Decompiled with CFR.
 */
package dev.openhachimi.security;

import dev.openhachimi.security.NativeLoader;

public final class NativeOverlayBridge {
    private static final byte[] S_0;
    private static final byte[] S_5EBBE341;
    private static final byte[] S_31E4319B;
    private static final byte[] S_3D191DAA;
    private static final byte[] S_2480B20E;
    private static final boolean AVAILABLE;
    private static final String WHY;

    private NativeOverlayBridge() {
    }

    static {
        boolean loaded;
        S_0 = new byte[0];
        S_5EBBE341 = new byte[]{44, 35, 54, 43, 52, 39, 29, 44, 45, 54, 29, 46, 45, 35, 38, 39, 38, 120};
        S_31E4319B = new byte[]{32, 43, 44, 38, 29, 36, 35, 43, 46, 39, 38, 120};
        S_3D191DAA = new byte[]{53, 38, 35, 29, 55, 44, 49, 55, 50, 50, 45, 48, 54, 39, 38};
        S_2480B20E = new byte[]{50, 48, 45, 32, 39, 29, 36, 35, 43, 46, 39, 38, 120};
        boolean ok = false;
        String why = "";
        try {
            loaded = NativeLoader.ensureLoaded();
        }
        catch (Throwable t2) {
            loaded = false;
        }
        if (!loaded || !NativeLoader.ready()) {
            why = "native_not_loaded:" + NativeLoader.loadError();
        } else {
            try {
                NativeLoader.registerOverlay(NativeOverlayBridge.class);
            }
            catch (Throwable t) {
                why = "bind_failed:" + t.getClass().getSimpleName();
            }
            try {
                ok = NativeOverlayBridge.supported();
                if (!ok) {
                    why = "wda_unsupported";
                }
            }
            catch (Throwable t) {
                ok = false;
                why = "probe_failed:" + t.getClass().getSimpleName();
            }
        }
        AVAILABLE = ok;
        WHY = why;
    }

    public static native void destroy(long var0);

    public static native long create(int var0, int var1);

    public static boolean available() {
        return AVAILABLE;
    }

    public static native boolean attach(long var0, long var2, int var4, int var5);

    public static String why() {
        return WHY;
    }

    public static native boolean supported();

    public static native boolean blit(long var0, int[] var2, int var3, int var4);

    public static native boolean hide(long var0);

    public static native boolean isExcluded(long var0);
}

