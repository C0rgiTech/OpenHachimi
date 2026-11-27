/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.openhachimi.security.NativeOverlayBridge;
import java.nio.Buffer;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFWNativeWin32;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

public final class MsaaOverlayCapture {
    private static final MsaaOverlayCapture INSTANCE = new MsaaOverlayCapture();
    private static final int SAMPLES = 4;
    private long handle;
    private int msaaFbo = -1;
    private int msaaRbo = -1;
    private int resolveFbo = -1;
    private int resolveTex = -1;
    private int width;
    private int height;
    private boolean failed;
    private boolean excluded;
    private long lastAttachMs;
    private int[] buffer;

    private MsaaOverlayCapture() {
    }

    public void shutdown() {
        this.releaseFbos();
        if (this.handle != 0L) {
            try {
                NativeOverlayBridge.destroy(this.handle);
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            this.handle = 0L;
        }
        this.failed = false;
        this.excluded = false;
    }

    public static MsaaOverlayCapture get() {
        return INSTANCE;
    }

    public void begin() {
        GL30.glBindFramebuffer((int)36160, (int)this.msaaFbo);
        GL11.glViewport((int)0, (int)0, (int)this.width, (int)this.height);
        GL11.glClearColor((float)0.0f, (float)0.0f, (float)0.0f, (float)0.0f);
        GL11.glClear((int)16384);
        GL11.glEnable((int)3042);
        GL11.glBlendFunc((int)770, (int)771);
    }

    /*
     * WARNING - Removed try catching itself - possible behaviour change.
     */
    public void end() {
        try {
            GL30.glBindFramebuffer((int)36008, (int)this.msaaFbo);
            GL30.glBindFramebuffer((int)36009, (int)this.resolveFbo);
            GL30.glBlitFramebuffer((int)0, (int)0, (int)this.width, (int)this.height, (int)0, (int)0, (int)this.width, (int)this.height, (int)16384, (int)9728);
            GL30.glBindFramebuffer((int)36160, (int)this.resolveFbo);
            if (this.buffer == null || this.buffer.length < this.width * this.height) {
                this.restoreTarget();
                return;
            }
            IntBuffer pixels = MemoryUtil.memAllocInt((int)(this.width * this.height));
            try {
                GL11.glReadPixels((int)0, (int)0, (int)this.width, (int)this.height, (int)6408, (int)5121, (IntBuffer)pixels);
                int row = this.width;
                for (int y = 0; y < this.height; ++y) {
                    int src = (this.height - 1 - y) * row;
                    int dst = y * row;
                    for (int x = 0; x < this.width; ++x) {
                        int rgba = pixels.get(src + x);
                        int a = rgba >>> 24 & 0xFF;
                        int b = rgba >>> 16 & 0xFF;
                        int g = rgba >>> 8 & 0xFF;
                        int r = rgba & 0xFF;
                        if (a == 0) {
                            this.buffer[dst + x] = 0;
                            continue;
                        }
                        if (a < 255) {
                            r = Math.min(255, r * 255 / a);
                            g = Math.min(255, g * 255 / a);
                            b = Math.min(255, b * 255 / a);
                        }
                        this.buffer[dst + x] = a << 24 | r << 16 | g << 8 | b;
                    }
                }
            }
            finally {
                MemoryUtil.memFree((Buffer)pixels);
            }
            this.restoreTarget();
            NativeOverlayBridge.blit(this.handle, this.buffer, this.width, this.height);
        }
        catch (Throwable t) {
            this.failed = true;
            this.restoreTarget();
        }
    }

    public boolean prepare() {
        if (this.failed) {
            return false;
        }
        try {
            if (!NativeOverlayBridge.available()) {
                this.failed = true;
                this.shutdown();
                return false;
            }
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.getWindow() == null) {
                return false;
            }
            int w = mc.getWindow().getWidth();
            int h = mc.getWindow().getHeight();
            if (w <= 0 || h <= 0) {
                return false;
            }
            if (this.handle == 0L) {
                this.handle = NativeOverlayBridge.create(w, h);
                if (this.handle == 0L) {
                    this.failed = true;
                    return false;
                }
                this.excluded = NativeOverlayBridge.isExcluded(this.handle);
                if (!this.excluded) {
                    NativeOverlayBridge.destroy(this.handle);
                    this.handle = 0L;
                    this.failed = true;
                    return false;
                }
            }
            if (this.msaaFbo == -1 || w != this.width || h != this.height) {
                this.releaseFbos();
                if (!this.createFbos(w, h)) {
                    this.failed = true;
                    return false;
                }
                this.buffer = new int[w * h];
            }
            this.syncWindow(mc);
            return true;
        }
        catch (Throwable t) {
            this.failed = true;
            this.shutdown();
            return false;
        }
    }

    private void syncWindow(Minecraft mc) {
        long now = System.currentTimeMillis();
        if (now - this.lastAttachMs < 150L) {
            return;
        }
        this.lastAttachMs = now;
        try {
            long game = GLFWNativeWin32.glfwGetWin32Window((long)mc.getWindow().handle());
            if (game != 0L) {
                NativeOverlayBridge.attach(this.handle, game, this.width, this.height);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private boolean createFbos(int w, int h) {
        boolean ok;
        this.msaaFbo = GL30.glGenFramebuffers();
        this.msaaRbo = GL30.glGenRenderbuffers();
        GL30.glBindRenderbuffer((int)36161, (int)this.msaaRbo);
        GL30.glRenderbufferStorageMultisample((int)36161, (int)4, (int)32856, (int)w, (int)h);
        GL30.glBindFramebuffer((int)36160, (int)this.msaaFbo);
        GL30.glFramebufferRenderbuffer((int)36160, (int)36064, (int)36161, (int)this.msaaRbo);
        boolean bl = ok = GL30.glCheckFramebufferStatus((int)36160) == 36053;
        if (ok) {
            this.resolveFbo = GL30.glGenFramebuffers();
            this.resolveTex = GL11.glGenTextures();
            GL11.glBindTexture((int)3553, (int)this.resolveTex);
            GL11.glTexImage2D((int)3553, (int)0, (int)32856, (int)w, (int)h, (int)0, (int)6408, (int)5121, (ByteBuffer)null);
            GL11.glTexParameteri((int)3553, (int)10241, (int)9729);
            GL11.glTexParameteri((int)3553, (int)10240, (int)9729);
            GL30.glBindFramebuffer((int)36160, (int)this.resolveFbo);
            GL30.glFramebufferTexture2D((int)36160, (int)36064, (int)3553, (int)this.resolveTex, (int)0);
            ok = GL30.glCheckFramebufferStatus((int)36160) == 36053;
        }
        GL30.glBindFramebuffer((int)36160, (int)0);
        GL30.glBindRenderbuffer((int)36161, (int)0);
        GL11.glBindTexture((int)3553, (int)0);
        if (!ok) {
            this.releaseFbos();
            return false;
        }
        this.width = w;
        this.height = h;
        return true;
    }

    private void releaseFbos() {
        if (this.msaaFbo != -1) {
            GL30.glDeleteFramebuffers((int)this.msaaFbo);
            this.msaaFbo = -1;
        }
        if (this.msaaRbo != -1) {
            GL30.glDeleteRenderbuffers((int)this.msaaRbo);
            this.msaaRbo = -1;
        }
        if (this.resolveFbo != -1) {
            GL30.glDeleteFramebuffers((int)this.resolveFbo);
            this.resolveFbo = -1;
        }
        if (this.resolveTex != -1) {
            GL11.glDeleteTextures((int)this.resolveTex);
            this.resolveTex = -1;
        }
    }

    public boolean usable() {
        return !this.failed && this.handle != 0L && this.excluded;
    }

    public void ensureClosed() {
        if (this.handle != 0L || this.msaaFbo != -1) {
            this.shutdown();
        }
    }

    private void restoreTarget() {
        try {
            GL30.glBindFramebuffer((int)36160, (int)0);
            RenderTarget main = Minecraft.getInstance().getMainRenderTarget();
            if (main != null) {
                GL11.glViewport((int)0, (int)0, (int)main.width, (int)main.height);
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }
}

