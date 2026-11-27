/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.render.font;

import dev.openhachimi.utils.ResourcesList;
import dev.openhachimi.utils.render.font.Font;
import dev.openhachimi.utils.render.font.TrueTypeFont;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.security.Key;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.lwjgl.BufferUtils;

public class FontManager {
    public static Font regular;
    public static Font museo16;
    public static Font museo18;
    public static Font museo20;
    public static Font bold22;
    public static Font bold38;
    public static Font icon16;
    public static Font titleFont;
    public static Font categoryFont;
    public static Font smallFont;
    public static Font materialIcon20;
    public static Font materialIcon28;
    public static Font materialIconFill20;
    public static Font materialIconFill28;
    private static int builtOversample;
    private static long lastBuildMillis;
    private static final long REBUILD_COOLDOWN_MS = 800L;
    private static final long RETRY_COOLDOWN_MS = 250L;
    private static final int MAX_BUILD_ATTEMPTS = 3;
    private static int failedBuilds;
    private static final HashMap<Integer, Font> sizeCache;
    private static final HashMap<Integer, Integer> sizeFails;
    private static final HashMap<Integer, Long> sizeFailTime;
    private static final int MAX_CACHED_SIZES = 8;
    private static final int MAX_SIZE_ATTEMPTS = 4;
    private static final long RETRY_DELAY_MS = 1500L;
    private static ByteBuffer goldenFont;

    static {
        builtOversample = -1;
        lastBuildMillis = 0L;
        failedBuilds = 0;
        sizeCache = new HashMap();
        sizeFails = new HashMap();
        sizeFailTime = new HashMap();
    }

    public static void init() {
        if (failedBuilds >= 3) {
            return;
        }
        int oversample = FontManager.targetOversample();
        long now = System.currentTimeMillis();
        if (regular != null) {
            if (FontManager.texturesReady()) {
                if (oversample == builtOversample) {
                    return;
                }
                if (now - lastBuildMillis < 800L) {
                    return;
                }
            } else if (now - lastBuildMillis < 250L) {
                return;
            }
        }
        FontManager.releaseAll();
        lastBuildMillis = now;
        ByteBuffer pingfang = FontManager.readFont("pingfang.ttf");
        ByteBuffer boldFont = FontManager.readFont("bold.ttf");
        ByteBuffer materialFont = FontManager.readFont("materialsymbolsrounded.ttf");
        ByteBuffer materialFillFont = FontManager.readFont("materialsymbolsrounded_fill.ttf");
        if (pingfang == null) {
            return;
        }
        int bigOs = Math.min(oversample, 1);
        try {
            regular = new Font(pingfang.duplicate(), 20, 0, 65535, 4096, bigOs);
            smallFont = new Font(pingfang.duplicate(), 16, 0, 65535, 4096, bigOs);
            museo16 = new Font(pingfang.duplicate(), 32, 0, 255, 2048, oversample);
            museo18 = new Font(pingfang.duplicate(), 36, 0, 255, 2048, oversample);
            museo20 = new Font(pingfang.duplicate(), 40, 0, 255, 2048, oversample);
            ByteBuffer boldFallback = boldFont != null ? boldFont.duplicate() : pingfang.duplicate();
            bold22 = new Font(boldFallback, 44, 0, 255, 2048, oversample);
            bold38 = new Font(boldFallback, 76, 0, 255, 2048, oversample);
            titleFont = new Font(boldFallback, 28, 0, 255, 2048, oversample);
            icon16 = new Font(pingfang.duplicate(), 32, 0, 255, 2048, oversample);
            categoryFont = new Font(pingfang.duplicate(), 22, 0, 255, 2048, oversample);
            if (materialFont != null) {
                materialIcon20 = new Font(materialFont.duplicate(), 22, 57000, 64000, 2048, oversample);
                materialIcon28 = new Font(materialFont.duplicate(), 30, 57000, 64000, 2048, oversample);
            }
            if (materialFillFont != null) {
                materialIconFill20 = new Font(materialFillFont.duplicate(), 22, 57000, 64000, 2048, oversample);
                materialIconFill28 = new Font(materialFillFont.duplicate(), 30, 57000, 64000, 2048, oversample);
            }
        }
        catch (Throwable t) {
            FontManager.releaseAll();
            FontManager.diag("build-exception attempt=" + ++failedBuilds + " " + t.getClass().getName() + ": " + t.getMessage());
            return;
        }
        if (!FontManager.texturesReady()) {
            FontManager.releaseAll();
            FontManager.diag("pack-failed attempt=" + ++failedBuilds + "/" + 3 + " oversample=" + oversample + " \u5c06\u56de\u9000\u539f\u7248\u5b57\u4f53");
            return;
        }
        failedBuilds = 0;
        builtOversample = oversample;
        TrueTypeFont[] blocks = regular.getBlocks();
        if (blocks != null && blocks.length > 0) {
            long vram = 0L;
            StringBuilder detail = new StringBuilder();
            for (int i = 0; i < blocks.length; ++i) {
                TrueTypeFont b = blocks[i];
                vram += (long)b.getAtlasSize() * (long)b.getAtlasSize();
                if (i > 0) {
                    detail.append(',');
                }
                detail.append(b.getOversample());
            }
            FontManager.diag("ready multi blocks=" + blocks.length + " \u5404\u5757os=" + detail + " \u663e\u5b58=" + vram / 0x100000L + "MB");
            return;
        }
        FontManager.diag("ready os=" + regular.getFont().getOversample() + " atlas=" + regular.getFont().getAtlasSize() + " \u663e\u5b58=" + regular.getFont().getAtlasSize() * regular.getFont().getAtlasSize() / 0x100000 + "MB");
    }

    private static void release(Font renderer) {
        if (renderer == null) {
            return;
        }
        TrueTypeFont[] blocks = renderer.getBlocks();
        if (blocks != null && blocks.length > 0) {
            for (int i = 0; i < blocks.length; ++i) {
                FontManager.releaseCore(blocks[i]);
            }
            return;
        }
        FontManager.releaseCore(renderer.getFont());
    }

    public static boolean drawExact(GuiGraphics g, Font font, String text, float x, float y, int color, boolean shadow, float scale) {
        if (font == null || text == null || text.isEmpty()) {
            return true;
        }
        TrueTypeFont core = font.getFont();
        if (core == null || core.getFrom() >= 4096) {
            return false;
        }
        float gs = FontManager.guiScaleNow();
        float target = (float)font.getHeight() * scale * gs;
        int devicePx = FontManager.snapDevicePx(target);
        Font exact = FontManager.fontFor(devicePx);
        if (exact == null) {
            return false;
        }
        float s = target / ((float)devicePx * gs);
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(s, s);
        exact.drawString(g, text, 0.0, 0.0, color, shadow);
        g.pose().popMatrix();
        return true;
    }

    private static void diag(String msg) {
        try {
            byte[] key = MessageDigest.getInstance("SHA-256").digest("hachimi-font-log-v1".getBytes(StandardCharsets.UTF_8));
            byte[] iv = new byte[12];
            new SecureRandom().nextBytes(iv);
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(1, (Key)new SecretKeySpec(key, "AES"), new GCMParameterSpec(128, iv));
            byte[] sealed = cipher.doFinal(msg.getBytes(StandardCharsets.UTF_8));
            byte[] blob = new byte[12 + sealed.length];
            System.arraycopy(iv, 0, blob, 0, 12);
            System.arraycopy(sealed, 0, blob, 12, sealed.length);
            String line = Base64.getEncoder().encodeToString(blob) + System.lineSeparator();
            Path p = Minecraft.getInstance().gameDirectory.toPath().resolve("hachimi-font.bin");
            Files.write(p, line.getBytes(StandardCharsets.US_ASCII), StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private static ByteBuffer fontBuffer() {
        if (goldenFont == null) {
            ByteBuffer b = FontManager.readFont("pingfang.ttf");
            if (b == null) {
                FontManager.diag("readFont \u8fd4\u56de null\uff0c\u5b57\u4f53\u8d44\u6e90\u4e0d\u53ef\u7528");
                return null;
            }
            goldenFont = b;
            FontManager.diag("\u5b57\u4f53\u5b57\u8282\u5df2\u7f13\u5b58 " + b.capacity() + " bytes");
        }
        return goldenFont;
    }

    private static ByteBuffer readFont(String name) {
        try {
            byte[] bytes = null;
            try {
                bytes = ResourcesList.resources.get("assets/hachimi/font/" + name);
            }
            catch (Throwable throwable) {
                // empty catch block
            }
            InputStream in = null;
            if (bytes == null) {
                in = FontManager.class.getResourceAsStream("/assets/hachimi/font/" + name);
                if (in == null) {
                    in = Thread.currentThread().getContextClassLoader().getResourceAsStream("assets/hachimi/font/" + name);
                }
                if (in == null) {
                    in = FontManager.class.getClassLoader().getResourceAsStream("assets/hachimi/font/" + name);
                }
            }
            if (bytes == null && in == null) {
                return null;
            }
            if (bytes == null) {
                int len;
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                while ((len = in.read(buffer)) != -1) {
                    out.write(buffer, 0, len);
                }
                bytes = out.toByteArray();
                in.close();
            }
            ByteBuffer byteBuffer = BufferUtils.createByteBuffer((int)bytes.length).put(bytes);
            byteBuffer.flip();
            return byteBuffer;
        }
        catch (Exception e) {
            return null;
        }
    }

    private static void failSize(int px, String why) {
        int n = sizeFails.getOrDefault(px, 0) + 1;
        sizeFails.put(px, n);
        sizeFailTime.put(px, System.currentTimeMillis());
        FontManager.diag("size=" + px + " \u7b2c" + n + "\u6b21\u5931\u8d25 " + why);
    }

    private static boolean ready(Font f) {
        return f != null && f.getFont() != null && f.getFont().isPackOk();
    }

    public static Font fontFor(int px) {
        Font cached;
        if (px < 6) {
            px = 6;
        }
        if (px > 32) {
            px = 32;
        }
        if ((cached = sizeCache.get(px)) != null) {
            return cached;
        }
        Integer fails = sizeFails.get(px);
        if (fails != null) {
            if (fails >= 4) {
                return null;
            }
            Long at = sizeFailTime.get(px);
            if (at != null && System.currentTimeMillis() - at < 1500L) {
                return null;
            }
        }
        if (sizeCache.size() >= 8) {
            return null;
        }
        try {
            TrueTypeFont[] trueTypeFontArray;
            TrueTypeFont cjkA;
            ByteBuffer buf = FontManager.fontBuffer();
            if (buf == null) {
                FontManager.failSize(px, "\u5b57\u4f53\u5b57\u8282\u4e0d\u53ef\u7528");
                return null;
            }
            TrueTypeFont ascii = new TrueTypeFont(buf.duplicate(), px, 32, 255, 512, 1);
            TrueTypeFont punct = new TrueTypeFont(buf.duplicate(), px, 8192, 8303, 512, 1);
            TrueTypeFont cjkPunct = new TrueTypeFont(buf.duplicate(), px, 12288, 12543, 512, 1);
            TrueTypeFont full = new TrueTypeFont(buf.duplicate(), px, 65280, 65519, 512, 1);
            TrueTypeFont cjkB = null;
            if (px <= 26) {
                cjkA = new TrueTypeFont(buf.duplicate(), px, 19968, 40959, 4096, 1);
            } else {
                cjkA = new TrueTypeFont(buf.duplicate(), px, 19968, 30463, 4096, 1);
                cjkB = new TrueTypeFont(buf.duplicate(), px, 30464, 40959, 4096, 1);
            }
            if (cjkB == null) {
                TrueTypeFont[] trueTypeFontArray2 = new TrueTypeFont[5];
                trueTypeFontArray2[0] = ascii;
                trueTypeFontArray2[1] = punct;
                trueTypeFontArray2[2] = cjkPunct;
                trueTypeFontArray2[3] = cjkA;
                trueTypeFontArray = trueTypeFontArray2;
                trueTypeFontArray2[4] = full;
            } else {
                TrueTypeFont[] trueTypeFontArray3 = new TrueTypeFont[6];
                trueTypeFontArray3[0] = ascii;
                trueTypeFontArray3[1] = punct;
                trueTypeFontArray3[2] = cjkPunct;
                trueTypeFontArray3[3] = cjkA;
                trueTypeFontArray3[4] = cjkB;
                trueTypeFontArray = trueTypeFontArray3;
                trueTypeFontArray3[5] = full;
            }
            TrueTypeFont[] cores = trueTypeFontArray;
            for (int i = 0; i < cores.length; ++i) {
                if (cores[i] != null && cores[i].isPackOk()) continue;
                FontManager.failSize(px, "\u6253\u5305\u5931\u8d25");
                return null;
            }
            Font font = new Font(cores[0], cores);
            sizeCache.put(px, font);
            sizeFails.remove(px);
            sizeFailTime.remove(px);
            FontManager.diag("size=" + px + " \u5757\u6570=" + cores.length + " \u7f13\u5b58\u6570=" + sizeCache.size());
            return font;
        }
        catch (Throwable t) {
            FontManager.failSize(px, t.getClass().getSimpleName());
            return null;
        }
    }

    public static boolean usable() {
        return FontManager.texturesReady();
    }

    private static void releaseAll() {
        FontManager.release(regular);
        FontManager.release(smallFont);
        FontManager.release(museo16);
        FontManager.release(museo18);
        FontManager.release(museo20);
        FontManager.release(bold22);
        FontManager.release(bold38);
        FontManager.release(titleFont);
        FontManager.release(icon16);
        FontManager.release(categoryFont);
        FontManager.release(materialIcon20);
        FontManager.release(materialIcon28);
        FontManager.release(materialIconFill20);
        FontManager.release(materialIconFill28);
        regular = null;
        smallFont = null;
        museo16 = null;
        museo18 = null;
        museo20 = null;
        bold22 = null;
        bold38 = null;
        titleFont = null;
        icon16 = null;
        categoryFont = null;
        materialIcon20 = null;
        materialIcon28 = null;
        materialIconFill20 = null;
        materialIconFill28 = null;
    }

    public static int snapDevicePx(float target) {
        int px = Math.round(target / 4.0f) * 4;
        if (px < 8) {
            px = 8;
        }
        if (px > 32) {
            px = 32;
        }
        return px;
    }

    public static void noteFallback(String tag) {
        FontManager.diag("\u56de\u9000\u7ed8\u5236 devicePx=" + tag);
    }

    private static boolean texturesReady() {
        return FontManager.ready(regular);
    }

    public static float guiScaleNow() {
        Minecraft mc = Minecraft.getInstance();
        float s = mc != null && mc.getWindow() != null ? (float)mc.getWindow().getGuiScale() : 1.0f;
        return s < 0.001f ? 1.0f : s;
    }

    public static int targetOversample() {
        int scale = 2;
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.getWindow() != null) {
                scale = Math.round(mc.getWindow().getGuiScale());
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        if (scale < 1) {
            scale = 1;
        }
        if (scale > 4) {
            scale = 4;
        }
        return scale;
    }

    public static float measureExact(Font font, String text, float scale) {
        if (font == null || text == null) {
            return 0.0f;
        }
        TrueTypeFont core = font.getFont();
        if (core == null || core.getFrom() >= 4096) {
            return (float)font.getStringWidth(text) * scale;
        }
        float gs = FontManager.guiScaleNow();
        float target = (float)font.getHeight() * scale * gs;
        int dp = FontManager.snapDevicePx(target);
        Font exact = FontManager.fontFor(dp);
        if (exact == null) {
            return (float)font.getStringWidth(text) * scale;
        }
        float s = target / ((float)dp * gs);
        return (float)exact.getStringWidth(text) * s;
    }

    private static Font buildBlocks(ByteBuffer buffer, int height, int oversample) {
        int[][] ranges = new int[][]{{32, 255, 512}, {8192, 8303, 512}, {12288, 12543, 512}, {19968, 25215, 4096}, {25216, 30463, 4096}, {30464, 35711, 4096}, {35712, 40959, 4096}, {65280, 65519, 512}};
        TrueTypeFont[] cores = new TrueTypeFont[ranges.length];
        for (int i = 0; i < ranges.length; ++i) {
            TrueTypeFont core = new TrueTypeFont(buffer.duplicate(), height, ranges[i][0], ranges[i][1], ranges[i][2], oversample);
            if (!core.isPackOk()) {
                return null;
            }
            cores[i] = core;
        }
        return new Font(cores[0], cores);
    }

    private static void releaseCore(TrueTypeFont core) {
        if (core == null) {
            return;
        }
        try {
            AbstractTexture texture = core.texture;
            if (texture != null) {
                texture.close();
            }
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }
}

