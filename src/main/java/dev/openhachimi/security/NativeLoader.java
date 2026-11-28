/*
 * Decompiled with CFR.
 */
package dev.openhachimi.security;

import dev.openhachimi.utils.ResourcesList;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.Map;

public final class NativeLoader {
    private static final String DLL_PATH = null;
    private static volatile boolean ready;
    private static volatile String loadError;
    private static File tempFile;

    private NativeLoader() {
    }

    static {
        ready = false;
        loadError = "not_attempted";
        tempFile = null;
    }

    public static synchronized boolean load() {
        if (ready) {
            return true;
        }
        byte[] image = NativeLoader.readImage();
        if (image == null || image.length < 64) {
            int size = -1;
            try {
                size = ResourcesList.resources.size();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            loadError = "resource_missing(res=" + size + ")";
            return false;
        }
        try {
            File tmp = File.createTempFile("hxn", ".dll", new File(System.getProperty("java.io.tmpdir", ".")));
            tmp.deleteOnExit();
            try (FileOutputStream out = new FileOutputStream(tmp);){
                out.write(image);
            }
            System.load(tmp.getAbsolutePath());
            tempFile = tmp;
        }
        catch (Throwable t) {
            loadError = t.getClass().getSimpleName() + ":" + t.getMessage();
            return false;
        }
        NativeLoader.bindAll();
        ready = true;
        loadError = "";
        return true;
    }

    public static synchronized boolean ensureLoaded() {
        if (ready) {
            return true;
        }
        return NativeLoader.load();
    }

    public static synchronized void unload() {
        if (tempFile != null && tempFile.exists()) {
            try {
                tempFile.delete();
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            tempFile = null;
        }
    }

    public static String loadError() {
        return loadError;
    }

    public static int guardCheck() {
        try {
            return NativeLoader.nGuardCheck();
        }
        catch (Throwable t) {
            return 0;
        }
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    private static byte[] readImage() {
        try (InputStream in = NativeLoader.class.getResourceAsStream("/assets/hachimi/native/hachimi.dll")) {
            if (in != null) {
                ByteArrayOutputStream out = new ByteArrayOutputStream(131072);
                byte[] buf = new byte[65536];
                int n;
                while ((n = in.read(buf)) > 0) {
                    out.write(buf, 0, n);
                }
                return out.toByteArray();
            }
        } catch (Throwable ignored) {
        }

        try {
            byte[] image = ResourcesList.resources.get("assets/hachimi/native/hachimi.dll");
            if (image != null && image.length > 64) {
                return image;
            }
            image = ResourcesList.resources.get("/assets/hachimi/native/hachimi.dll");
            if (image != null && image.length > 64) {
                return image;
            }
        } catch (Throwable ignored) {
        }

        try {
            for (Map.Entry<String, byte[]> entry : ResourcesList.resources.entrySet()) {
                String name = entry.getKey();
                byte[] image = entry.getValue();
                if (name != null && name.toLowerCase().endsWith("hachimi.dll") && image != null && image.length > 64) {
                    return image;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }
    public static int guardScore() {
        if (!ready) {
            return -1;
        }
        return NativeLoader.guardCheck();
    }

    private static void bindAll() {
        try {
            NativeLoader.registerNative(NativeLoader.class);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            NativeLoader.registerCrypt(Class.forName("dev.openhachimi.security.NativeStringUtil"));
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        try {
            NativeLoader.registerGuard(Class.forName("dev.openhachimi.security.IntegrityCheck"));
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static long hash64(byte[] data, long seed) {
        try {
            return NativeLoader.nHash64(data, seed);
        }
        catch (Throwable t) {
            return 0L;
        }
    }

    private static native long nHash64(byte[] var0, long var1);

    public static void registerOverlay(Class<?> self) {
        try {
            NativeLoader.nRegisterOverlay(self);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    public static boolean ready() {
        return ready;
    }

    private static native void registerCrypt(Class<?> var0);

    private static native void registerGuard(Class<?> var0);

    private static native void nRegisterOverlay(Class<?> var0);

    private static native void registerNative(Class<?> var0);

    private static native int nGuardCheck();
}

