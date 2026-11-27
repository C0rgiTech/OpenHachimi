/*
 * Decompiled with CFR.
 */
package dev.openhachimi.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.TextureFormat;
import java.nio.ByteBuffer;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.resources.Identifier;

public class DynamicTexture2D
extends AbstractTexture {
    private static final AtomicInteger SEQ = new AtomicInteger();
    private static final int USAGE = 5;
    private static final int BAND_ROWS = 64;
    private volatile boolean uploaded;
    private volatile boolean failed;
    private Identifier location;
    private ByteBuffer pending;
    private final int width;
    private final int height;
    private final Format format;
    private final Filter filterMin;
    private final Filter filterMag;

    public DynamicTexture2D(int width, int height, byte[] data, Format format, Filter filterMin, Filter filterMag) {
        this(width, height, DynamicTexture2D.toBuffer(data), format, filterMin, filterMag);
    }

    public DynamicTexture2D(int width, int height, ByteBuffer buffer, Format format, Filter filterMin, Filter filterMag) {
        this.width = width;
        this.height = height;
        this.format = format;
        this.filterMin = filterMin;
        this.filterMag = filterMag;
        if (buffer != null) {
            ByteBuffer copy = buffer.duplicate();
            copy.rewind();
            this.pending = copy;
        }
        if (RenderSystem.isOnRenderThread()) {
            this.upload();
        }
    }

    private synchronized void register() {
        if (this.location != null || !this.uploaded) {
            return;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null) {
                return;
            }
            Identifier key = Identifier.fromNamespaceAndPath((String)"hachimi", (String)("glyph_atlas/" + SEQ.incrementAndGet()));
            mc.getTextureManager().register(key, (AbstractTexture)this);
            this.location = key;
        }
        catch (Throwable throwable) {
            this.failed = true;
            this.uploaded = false;
        }
    }

    public Identifier id() {
        if (!this.uploaded && !this.failed) {
            this.upload();
        }
        if (this.uploaded && this.location == null) {
            this.register();
        }
        return this.location;
    }

    public void close() {
        this.pending = null;
        this.uploaded = false;
        this.location = null;
        super.close();
    }

    private static ByteBuffer toBuffer(byte[] data) {
        ByteBuffer buffer = ByteBuffer.allocateDirect(data.length);
        buffer.put(data);
        buffer.flip();
        return buffer;
    }

    private void writeBands(CommandEncoder encoder, ByteBuffer data) {
        int components = this.format.components();
        int limit = data.capacity();
        int bandRows = Math.min(64, this.height);
        ByteBuffer band = ByteBuffer.allocateDirect(this.width * bandRows * 4);
        for (int rowStart = 0; rowStart < this.height; rowStart += bandRows) {
            int rows = Math.min(bandRows, this.height - rowStart);
            band.clear();
            for (int row = 0; row < rows; ++row) {
                int pixelRow = rowStart + row;
                for (int col = 0; col < this.width; ++col) {
                    int base = (pixelRow * this.width + col) * components;
                    if (base + components > limit) {
                        band.put((byte)-1).put((byte)-1).put((byte)-1).put((byte)0);
                        continue;
                    }
                    if (components == 1) {
                        band.put((byte)-1).put((byte)-1).put((byte)-1).put(data.get(base));
                        continue;
                    }
                    if (components == 3) {
                        band.put(data.get(base)).put(data.get(base + 1)).put(data.get(base + 2)).put((byte)-1);
                        continue;
                    }
                    band.put(data.get(base)).put(data.get(base + 1)).put(data.get(base + 2)).put(data.get(base + 3));
                }
            }
            band.flip();
            encoder.writeToTexture(this.texture, band, NativeImage.Format.RGBA, 0, 0, 0, rowStart, this.width, rows);
        }
    }

    public boolean isUploaded() {
        return this.id() != null;
    }

    private synchronized void upload() {
        if (this.uploaded || this.failed) {
            return;
        }
        ByteBuffer data = this.pending;
        if (data == null) {
            this.failed = true;
            return;
        }
        try {
            GpuDevice device = RenderSystem.tryGetDevice();
            if (device == null) {
                return;
            }
            FilterMode min = this.filterMin == Filter.Nearest ? FilterMode.NEAREST : FilterMode.LINEAR;
            FilterMode mag = this.filterMag == Filter.Nearest ? FilterMode.NEAREST : FilterMode.LINEAR;
            this.texture = device.createTexture("hachimi glyph atlas", 5, TextureFormat.RGBA8, this.width, this.height, 1, 1);
            this.sampler = RenderSystem.getSamplerCache().getSampler(AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, min, mag, false);
            this.textureView = device.createTextureView(this.texture);
            if (this.textureView == null) {
                this.failed = true;
                this.pending = null;
                return;
            }
            this.writeBands(device.createCommandEncoder(), data);
            this.pending = null;
            this.uploaded = true;
        }
        catch (Throwable throwable) {
            this.failed = true;
            this.pending = null;
        }
    }

    public enum Format {
        A(1),
        RGB(3),
        RGBA(4);

        private final int components;

        private Format(int components) {
            this.components = components;
        }

        public int toOpenGL() {
            if (this == A) {
                return 6403;
            }
            if (this == RGB) {
                return 6407;
            }
            return this == RGBA ? 6408 : 0;
        }

        public int components() {
            return this.components;
        }
    }

    public enum Filter {
        Nearest,
        Linear;

        public int toOpenGL() {
            return this == Nearest ? 9728 : 9729;
        }
    }
}

