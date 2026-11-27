/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ListSetting;
import dev.openhachimi.settings.NumberSetting;
import dev.openhachimi.utils.W2SUtil;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.block.entity.EnderChestBlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public class ChestespModule
extends Module {
    private static final float NEAR_W = 0.02f;
    private static final int POLY_CAP = 16;
    private static final int[][] BOX_FACES = new int[][]{{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
    private static final int[] UNOPENED_RGB = new int[]{61, 214, 140};
    private static final int[] OPENED_RGB = new int[]{232, 77, 90};
    private final BooleanSetting chests = new BooleanSetting("Chests", true);
    private final BooleanSetting enderChests = new BooleanSetting("Ender Chests", true);
    private final BooleanSetting barrels = new BooleanSetting("Barrels", true);
    private final BooleanSetting shulkers = new BooleanSetting("Shulker Boxes", true);
    private final BooleanSetting hoppers = new BooleanSetting("Hoppers", true);
    private final BooleanSetting droppers = new BooleanSetting("Droppers", true);
    private final BooleanSetting dispensers = new BooleanSetting("Dispensers", true);
    private final BooleanSetting furnaces = new BooleanSetting("Furnaces", true);
    private final BooleanSetting brewingStands = new BooleanSetting("Brewing Stands", true);
    private final BooleanSetting lecterns = new BooleanSetting("Lecterns", true);
    private final ListSetting range = new ListSetting("Range", 64, 8, 256);
    private final NumberSetting alpha = new NumberSetting("Alpha", 0.35f, 0.05f, 1.0f);
    private final Set<BlockPos> openedOnce = new HashSet<BlockPos>();
    private final Map<BlockPos, AABB> boxes = new HashMap<BlockPos, AABB>();
    private final Vector4f[] nearPoly = new Vector4f[16];
    private final Vector2f[] screenPoly = new Vector2f[16];
    private final Vector2f[] clipPolyA = new Vector2f[16];
    private final Vector2f[] clipPolyB = new Vector2f[16];
    private final Vector4f edgeA = new Vector4f();
    private final double[] cornerX = new double[8];
    private final double[] cornerY = new double[8];
    private final double[] cornerZ = new double[8];
    private final Vector4f[] scratchClip = new Vector4f[8];
    private int renderCount;
    private final List<ClipBox> renderList;

    public ChestespModule() {
        super("ChestESP", Category.RENDER);
        int i;
        for (i = 0; i < 8; ++i) {
            this.scratchClip[i] = new Vector4f();
        }
        this.renderList = new ArrayList<ClipBox>();
        this.subscribeRender2D(this::hRender2D);
        this.subscribeRender3D(this::hRender3D);
        this.subscribeWorldChange(this::hWorldChange);
        for (i = 0; i < 16; ++i) {
            this.nearPoly[i] = new Vector4f();
            this.screenPoly[i] = new Vector2f();
            this.clipPolyA[i] = new Vector2f();
            this.clipPolyB[i] = new Vector2f();
        }
        this.values.add(this.chests);
        this.values.add(this.enderChests);
        this.values.add(this.barrels);
        this.values.add(this.shulkers);
        this.values.add(this.hoppers);
        this.values.add(this.droppers);
        this.values.add(this.dispensers);
        this.values.add(this.furnaces);
        this.values.add(this.brewingStands);
        this.values.add(this.lecterns);
        this.values.add(this.range);
        this.values.add(this.alpha);
    }

    private AABB boxFor(Minecraft mc, BlockEntity be, BlockPos pos) {
        return new AABB(pos);
    }

    @Override
    public void onEnable() {
        this.boxes.clear();
        this.renderCount = 0;
    }

    @Override
    public void onDisable() {
        this.boxes.clear();
        this.renderCount = 0;
    }

    private void hRender3D() {
        Minecraft mc = Minecraft.getInstance();
        this.boxes.clear();
        this.renderCount = 0;
        if (mc.level == null || mc.player == null) {
            return;
        }
        W2SUtil.updateMatrices();
        int limit = (Integer)this.range.get();
        double limitSq = (double)limit * (double)limit;
        Vec3 eye = mc.player.getEyePosition();
        int cx = (int)Math.floor(eye.x);
        int cy = (int)Math.floor(eye.y);
        int cz = (int)Math.floor(eye.z);
        int chunkRadius = (limit >> 4) + 1;
        int pcx = cx >> 4;
        int pcz = cz >> 4;
        for (int chx = pcx - chunkRadius; chx <= pcx + chunkRadius; ++chx) {
            for (int chz = pcz - chunkRadius; chz <= pcz + chunkRadius; ++chz) {
                LevelChunk chunk = mc.level.getChunkSource().getChunk(chx, chz, false);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntitiesPos()) {
                    AABB box;
                    BlockEntity be;
                    if (eye.distanceToSqr((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5) > limitSq || (be = chunk.getBlockEntity(pos)) == null || !this.shouldShow(be) || (box = this.boxFor(mc, be, pos)) == null) continue;
                    if (this.isOpened(be, pos)) {
                        this.openedOnce.add(pos);
                    }
                    this.boxes.put(pos, box);
                    this.collectClip(box, pos);
                }
            }
        }
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        if (this.renderCount == 0) {
            return;
        }
        try {
            this.drawAll(graphics);
        }
        catch (Throwable throwable) {
            // empty catch block
        }
    }

    private boolean shouldShow(BlockEntity be) {
        BlockEntityType type = be.getType();
        if (type == BlockEntityType.CHEST) {
            return (Boolean)this.chests.get();
        }
        if (type == BlockEntityType.ENDER_CHEST) {
            return (Boolean)this.enderChests.get();
        }
        if (type == BlockEntityType.BARREL) {
            return (Boolean)this.barrels.get();
        }
        if (type == BlockEntityType.SHULKER_BOX) {
            return (Boolean)this.shulkers.get();
        }
        if (type == BlockEntityType.HOPPER) {
            return (Boolean)this.hoppers.get();
        }
        if (type == BlockEntityType.DROPPER) {
            return (Boolean)this.droppers.get();
        }
        if (type == BlockEntityType.DISPENSER) {
            return (Boolean)this.dispensers.get();
        }
        if (type == BlockEntityType.FURNACE || type == BlockEntityType.BLAST_FURNACE || type == BlockEntityType.SMOKER) {
            return (Boolean)this.furnaces.get();
        }
        if (type == BlockEntityType.BREWING_STAND) {
            return (Boolean)this.brewingStands.get();
        }
        if (type == BlockEntityType.LECTERN) {
            return (Boolean)this.lecterns.get();
        }
        return false;
    }

    private void drawAll(GuiGraphics graphics) {
        float a = ((Float)this.alpha.get()).floatValue();
        int alpha = Mth.clamp((int)Math.round(a * 255.0f), (int)1, (int)255);
        Color closedColor = new Color(UNOPENED_RGB[0], UNOPENED_RGB[1], UNOPENED_RGB[2], alpha);
        Color openedColor = new Color(OPENED_RGB[0], OPENED_RGB[1], OPENED_RGB[2], alpha);
        Minecraft mc = Minecraft.getInstance();
        float screenW = mc.getWindow().getGuiScaledWidth();
        float screenH = mc.getWindow().getGuiScaledHeight();
        for (int ci = 0; ci < this.renderCount; ++ci) {
            ClipBox cb = this.renderList.get(ci);
            Color fill = this.openedOnce.contains(cb.pos) ? openedColor : closedColor;
            int rgb = fill.getRGB();
            for (int[] face : BOX_FACES) {
                int count = this.clipFaceNear(cb.points, face);
                if (count < 3) continue;
                for (int i = 0; i < count; ++i) {
                    W2SUtil.clipToScreen(this.nearPoly[i], this.screenPoly[i]);
                }
                if ((count = this.clipPolygonToScreen(this.screenPoly, count, screenW, screenH)) < 3) continue;
                this.fillPolygon(graphics, this.clipPolyA, count, rgb);
            }
        }
    }

    private boolean isOpened(BlockEntity be, BlockPos pos) {
        if (!(be instanceof ChestBlockEntity) || be instanceof EnderChestBlockEntity) {
            return false;
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) {
                return false;
            }
            return ChestBlockEntity.getOpenCount((BlockGetter)mc.level, (BlockPos)pos) > 0;
        }
        catch (Throwable ignored) {
            return false;
        }
    }

    private static void fillSpan(GuiGraphics graphics, int y, float x0, float x1, int color) {
        float rightCover;
        float leftCover;
        if (graphics == null || x1 <= x0) {
            return;
        }
        if (color >>> 24 == 0) {
            return;
        }
        float left = Math.min(x0, x1);
        float right = Math.max(x0, x1);
        int coreLeft = (int)Math.ceil(left);
        int coreRight = (int)Math.floor(right);
        if (coreRight > coreLeft) {
            graphics.fill(coreLeft, y, coreRight, y + 1, color);
        }
        if ((leftCover = Math.min(1.0f, Math.max(0.0f, (float)coreLeft - left))) > 0.0f) {
            graphics.fill(coreLeft - 1, y, coreLeft, y + 1, ChestespModule.multiplyAlpha(color, leftCover));
        }
        if ((rightCover = Math.min(1.0f, Math.max(0.0f, right - (float)coreRight))) > 0.0f) {
            graphics.fill(coreRight, y, coreRight + 1, y + 1, ChestespModule.multiplyAlpha(color, rightCover));
        }
    }

    private int clipAxis(Vector2f[] src, int count, boolean xAxis, float bound, boolean keepGreater, Vector2f[] dst) {
        if (count == 0) {
            return 0;
        }
        int out = 0;
        for (int i = 0; i < count; ++i) {
            float denom;
            boolean nextIn;
            boolean curIn;
            float nextVal;
            Vector2f cur = src[i];
            Vector2f next = src[(i + 1) % count];
            float curVal = xAxis ? cur.x : cur.y;
            float f = nextVal = xAxis ? next.x : next.y;
            boolean bl = keepGreater ? curVal >= bound : (curIn = curVal <= bound);
            boolean bl2 = keepGreater ? nextVal >= bound : (nextIn = nextVal <= bound);
            if (curIn) {
                dst[out++].set((Vector2fc)cur);
            }
            if (curIn == nextIn || Math.abs(denom = nextVal - curVal) < 1.0E-6f) continue;
            float t = (bound - curVal) / denom;
            dst[out++].set(cur.x + (next.x - cur.x) * t, cur.y + (next.y - cur.y) * t);
        }
        return out;
    }

    private static int multiplyAlpha(int color, float factor) {
        if (factor >= 1.0f) {
            return color;
        }
        if (factor <= 0.0f) {
            return color & 0xFFFFFF;
        }
        int alpha = (int)((float)(color >>> 24 & 0xFF) * factor);
        return alpha << 24 | color & 0xFFFFFF;
    }

    private void hWorldChange() {
        this.boxes.clear();
        this.renderCount = 0;
    }

    private void collectClip(AABB aabb, BlockPos pos) {
        ClipBox cb;
        W2SUtil.clip((aabb.minX + aabb.maxX) * 0.5, (aabb.minY + aabb.maxY) * 0.5, (aabb.minZ + aabb.maxZ) * 0.5, this.edgeA);
        if (this.edgeA.w <= 0.02f) {
            return;
        }
        this.cornerX[0] = aabb.minX;
        this.cornerY[0] = aabb.minY;
        this.cornerZ[0] = aabb.minZ;
        this.cornerX[1] = aabb.maxX;
        this.cornerY[1] = aabb.minY;
        this.cornerZ[1] = aabb.minZ;
        this.cornerX[2] = aabb.maxX;
        this.cornerY[2] = aabb.minY;
        this.cornerZ[2] = aabb.maxZ;
        this.cornerX[3] = aabb.minX;
        this.cornerY[3] = aabb.minY;
        this.cornerZ[3] = aabb.maxZ;
        this.cornerX[4] = aabb.minX;
        this.cornerY[4] = aabb.maxY;
        this.cornerZ[4] = aabb.minZ;
        this.cornerX[5] = aabb.maxX;
        this.cornerY[5] = aabb.maxY;
        this.cornerZ[5] = aabb.minZ;
        this.cornerX[6] = aabb.maxX;
        this.cornerY[6] = aabb.maxY;
        this.cornerZ[6] = aabb.maxZ;
        this.cornerX[7] = aabb.minX;
        this.cornerY[7] = aabb.maxY;
        this.cornerZ[7] = aabb.maxZ;
        int valid = 0;
        for (int i = 0; i < 8; ++i) {
            W2SUtil.clip(this.cornerX[i], this.cornerY[i], this.cornerZ[i], this.scratchClip[i]);
            if (this.scratchClip[i].w <= 0.02f) continue;
            ++valid;
        }
        if (valid == 0) {
            return;
        }
        if (this.renderCount < this.renderList.size()) {
            cb = this.renderList.get(this.renderCount);
        } else {
            cb = new ClipBox();
            this.renderList.add(cb);
        }
        cb.pos = pos;
        for (int i = 0; i < 8; ++i) {
            cb.points[i].set((Vector4fc)this.scratchClip[i]);
        }
        ++this.renderCount;
    }

    private int clipFaceNear(Vector4f[] clipPoints, int[] face) {
        int out = 0;
        int size = face.length;
        for (int i = 0; i < size; ++i) {
            boolean nextInside;
            Vector4f cur = clipPoints[face[i]];
            Vector4f next = clipPoints[face[(i + 1) % size]];
            boolean curInside = cur.w > 0.02f;
            boolean bl = nextInside = next.w > 0.02f;
            if (curInside) {
                this.nearPoly[out++].set((Vector4fc)cur);
            }
            if (curInside == nextInside) continue;
            float t = (0.02f - cur.w) / (next.w - cur.w);
            this.nearPoly[out++].set(cur.x + (next.x - cur.x) * t, cur.y + (next.y - cur.y) * t, cur.z + (next.z - cur.z) * t, 0.02f);
        }
        return out;
    }

    private int clipPolygonToScreen(Vector2f[] src, int count, float screenW, float screenH) {
        for (int i = 0; i < count; ++i) {
            this.clipPolyA[i].set((Vector2fc)src[i]);
        }
        int n = this.clipAxis(this.clipPolyA, count, true, 0.0f, true, this.clipPolyB);
        n = this.clipAxis(this.clipPolyB, n, true, screenW, false, this.clipPolyA);
        n = this.clipAxis(this.clipPolyA, n, false, 0.0f, true, this.clipPolyB);
        n = this.clipAxis(this.clipPolyB, n, false, screenH, false, this.clipPolyA);
        return n;
    }

    private void fillPolygon(GuiGraphics graphics, Vector2f[] points, int count, int color) {
        if (count < 3 || color >>> 24 == 0) {
            return;
        }
        float minY = Float.MAX_VALUE;
        float maxY = -3.4028235E38f;
        for (int i = 0; i < count; ++i) {
            minY = Math.min(minY, points[i].y);
            maxY = Math.max(maxY, points[i].y);
        }
        int yStart = (int)Math.floor(minY);
        int yEnd = (int)Math.ceil(maxY);
        float[] hits = new float[count];
        for (int y = yStart; y < yEnd; ++y) {
            int i;
            float sample = (float)y + 0.5f;
            int hitCount = 0;
            for (i = 0; i < count; ++i) {
                boolean crosses;
                Vector2f p0 = points[i];
                Vector2f p1 = points[(i + 1) % count];
                boolean bl = crosses = p0.y <= sample && p1.y > sample || p1.y <= sample && p0.y > sample;
                if (!crosses) continue;
                float t = (sample - p0.y) / (p1.y - p0.y);
                hits[hitCount++] = p0.x + (p1.x - p0.x) * t;
            }
            for (i = 1; i < hitCount; ++i) {
                float value = hits[i];
                int j;
                for (j = i - 1; j >= 0 && hits[j] > value; --j) {
                    hits[j + 1] = hits[j];
                }
                hits[j + 1] = value;
            }
            i = 0;
            while (i + 1 < hitCount) {
                ChestespModule.fillSpan(graphics, y, hits[i], hits[i + 1], color);
                i += 2;
            }
        }
    }

    private static final class ClipBox {
        final Vector4f[] points = new Vector4f[8];
        BlockPos pos;

        ClipBox() {
            for (int i = 0; i < 8; ++i) {
                this.points[i] = new Vector4f();
            }
        }
    }
}

