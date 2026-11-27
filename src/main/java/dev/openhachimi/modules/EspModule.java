/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.AntibotModule;
import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.TeamsModule;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.settings.ModeSetting;
import dev.openhachimi.utils.W2SUtil;
import java.awt.Color;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector2f;
import org.joml.Vector2fc;
import org.joml.Vector4d;
import org.joml.Vector4f;
import org.joml.Vector4fc;

public class EspModule
extends Module {
    private static final int[][] BOX_FACES = new int[][]{{0, 1, 2, 3}, {4, 5, 6, 7}, {0, 1, 5, 4}, {3, 2, 6, 7}, {0, 3, 7, 4}, {1, 2, 6, 5}};
    private static final int[][] BOX_EDGES = new int[][]{{0, 1}, {1, 2}, {2, 3}, {3, 0}, {4, 5}, {5, 6}, {6, 7}, {7, 4}, {0, 4}, {1, 5}, {2, 6}, {3, 7}};
    private static final float NEAR_W = 0.02f;
    private static final int POLY_CAP = 16;
    private final Vector4f[] nearPoly = new Vector4f[16];
    private final Vector2f[] screenPoly = new Vector2f[16];
    private final Vector2f[] clipPolyA = new Vector2f[16];
    private final Vector2f[] clipPolyB = new Vector2f[16];
    private final Vector4f edgeA = new Vector4f();
    private final BooleanSetting playersSetting = new BooleanSetting("Players", true);
    private final BooleanSetting showTeamSetting = new BooleanSetting("Show Team", true);
    private final BooleanSetting showBotsSetting = new BooleanSetting("Show Bots", true);
    private final BooleanSetting mobsSetting = new BooleanSetting("Mobs", false);
    private final BooleanSetting animalsSetting = new BooleanSetting("Animals", false);
    private final BooleanSetting itemsSetting = new BooleanSetting("Items", false);
    private final BooleanSetting arrowsSetting = new BooleanSetting("Arrows", true);
    private final BooleanSetting showHealthBarSetting = new BooleanSetting("Show Health Bar", true);
    private final ModeSetting healthBarPositionSetting = new ModeSetting("Health Bar Position", new String[]{"Bottom", "Top", "Left", "Right"}, "Bottom");
    private final BooleanSetting boxSetting = new BooleanSetting("Box", true);
    private final ModeSetting boxModeSetting = new ModeSetting("Box Mode", new String[]{"Outline", "Box", "3D", "Corners"}, "Outline");
    private final Map<Entity, ESPData> entityBoxPositions = new HashMap<Entity, ESPData>();
    private final List<Entity> visibleEntities = new ArrayList<Entity>();

    public EspModule() {
        super("ESP", Category.RENDER);
        this.subscribeRender2D(this::hRender2D);
        this.subscribeRender3D(this::hRender3D);
        for (int i = 0; i < 16; ++i) {
            this.nearPoly[i] = new Vector4f();
            this.screenPoly[i] = new Vector2f();
            this.clipPolyA[i] = new Vector2f();
            this.clipPolyB[i] = new Vector2f();
        }
        this.values.add(this.playersSetting);
        this.values.add(this.showTeamSetting);
        this.values.add(this.showBotsSetting);
        this.values.add(this.mobsSetting);
        this.values.add(this.animalsSetting);
        this.values.add(this.itemsSetting);
        this.values.add(this.arrowsSetting);
        this.values.add(this.showHealthBarSetting);
        this.values.add(this.healthBarPositionSetting);
        this.values.add(this.boxSetting);
        this.values.add(this.boxModeSetting);
    }

    @Override
    public void onDisable() {
        this.entityBoxPositions.clear();
        this.visibleEntities.clear();
        super.onDisable();
    }

    private void hRender3D() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        W2SUtil.updateMatrices();
        this.entityBoxPositions.clear();
        this.visibleEntities.clear();
        float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!this.shouldShowEntity(entity) || !this.isInRange(entity)) continue;
            this.visibleEntities.add(entity);
        }
        for (Entity entity : this.visibleEntities) {
            AABB aabb = this.getInterpolatedAABB(entity, partial);
            W2SUtil.clip((aabb.minX + aabb.maxX) * 0.5, (aabb.minY + aabb.maxY) * 0.5, (aabb.minZ + aabb.maxZ) * 0.5, this.edgeA);
            if (this.edgeA.w <= 0.02f) continue;
            Vec3[] corners = new Vec3[]{new Vec3(aabb.minX, aabb.minY, aabb.minZ), new Vec3(aabb.maxX, aabb.minY, aabb.minZ), new Vec3(aabb.maxX, aabb.minY, aabb.maxZ), new Vec3(aabb.minX, aabb.minY, aabb.maxZ), new Vec3(aabb.minX, aabb.maxY, aabb.minZ), new Vec3(aabb.maxX, aabb.maxY, aabb.minZ), new Vec3(aabb.maxX, aabb.maxY, aabb.maxZ), new Vec3(aabb.minX, aabb.maxY, aabb.maxZ)};
            Vector4f[] clipPoints = new Vector4f[8];
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -3.4028235E38f;
            float maxY = -3.4028235E38f;
            int valid = 0;
            for (int i = 0; i < corners.length; ++i) {
                Vec3 corner = corners[i];
                clipPoints[i] = W2SUtil.clip(corner.x, corner.y, corner.z, new Vector4f());
                if (clipPoints[i].w <= 0.02f) continue;
                Vector2f point = W2SUtil.clipToScreen(clipPoints[i], new Vector2f());
                minX = Math.min(minX, point.x);
                minY = Math.min(minY, point.y);
                maxX = Math.max(maxX, point.x);
                maxY = Math.max(maxY, point.y);
                ++valid;
            }
            for (int[] edge : BOX_EDGES) {
                boolean inB;
                Vector4f a = clipPoints[edge[0]];
                Vector4f b = clipPoints[edge[1]];
                boolean inA = a.w > 0.02f;
                boolean bl = inB = b.w > 0.02f;
                if (inA == inB) continue;
                float t = (0.02f - a.w) / (b.w - a.w);
                this.edgeA.set(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t, 0.02f);
                Vector2f point = W2SUtil.clipToScreen(this.edgeA, new Vector2f());
                minX = Math.min(minX, point.x);
                minY = Math.min(minY, point.y);
                maxX = Math.max(maxX, point.x);
                maxY = Math.max(maxY, point.y);
                ++valid;
            }
            if (valid == 0) continue;
            float screenW = mc.getWindow().getGuiScaledWidth();
            float screenH = mc.getWindow().getGuiScaledHeight();
            minX = Mth.clamp((float)minX, (float)0.0f, (float)screenW);
            minY = Mth.clamp((float)minY, (float)0.0f, (float)screenH);
            maxX = Mth.clamp((float)maxX, (float)0.0f, (float)screenW);
            maxY = Mth.clamp((float)maxY, (float)0.0f, (float)screenH);
            if (maxX - minX < 1.0f || maxY - minY < 1.0f) continue;
            int pad = 3;
            Vector4d box = new Vector4d((double)((int)(minX - (float)pad)), (double)((int)(minY - (float)pad)), (double)((int)(maxX - minX + (float)(pad * 2))), (double)((int)(maxY - minY + (float)(pad * 2))));
            this.entityBoxPositions.put(entity, new ESPData(box, clipPoints));
        }
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        if (this.entityBoxPositions.isEmpty()) {
            return;
        }
        for (Map.Entry<Entity, ESPData> entry : this.entityBoxPositions.entrySet()) {
            Vector4d v = entry.getValue().box2d;
            Vector4f[] clipPoints = entry.getValue().clipPoints;
            if (v.z <= 0.0 || v.w <= 0.0) continue;
            Entity entity = entry.getKey();
            Color color = entity instanceof Player ? Color.WHITE : Color.WHITE;
            float x1 = (float)v.x();
            float y1 = (float)v.y();
            float x2 = x1 + (float)v.z();
            float y2 = y1 + (float)v.w();
            if (((Boolean)this.boxSetting.get()).booleanValue()) {
                String mode = (String)this.boxModeSetting.get();
                if ("Outline".equals(mode)) {
                    this.drawFilledRect2D(graphics, x1, y1, x2, y2, color);
                } else if ("Box".equals(mode)) {
                    this.draw2DPlane(graphics, x1, y1, x2, y2, color);
                } else if ("3D".equals(mode)) {
                    this.draw3DBox2D(graphics, clipPoints, color);
                } else if ("Corners".equals(mode)) {
                    this.drawCornerBox(graphics, x1, y1, x2, y2, color);
                }
            }
            if (!(entity instanceof LivingEntity)) continue;
            LivingEntity le = (LivingEntity)entity;
            if (!((Boolean)this.showHealthBarSetting.get()).booleanValue()) continue;
            this.drawHealthBar(graphics, le, v, color);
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
            graphics.fill(coreLeft - 1, y, coreLeft, y + 1, EspModule.multiplyAlpha(color, leftCover));
        }
        if ((rightCover = Math.min(1.0f, Math.max(0.0f, right - (float)coreRight))) > 0.0f) {
            graphics.fill(coreRight, y, coreRight + 1, y + 1, EspModule.multiplyAlpha(color, rightCover));
        }
    }

    private void drawQuad(GuiGraphics graphics, float x1, float y1, float x2, float y2, Color color) {
        float left = Math.min(x1, x2);
        float right = Math.max(x1, x2);
        float top = Math.min(y1, y2);
        float bottom = Math.max(y1, y2);
        int x0 = (int)Math.floor(left);
        int y0 = (int)Math.floor(top);
        int x3 = (int)Math.ceil(right);
        int y3 = (int)Math.ceil(bottom);
        if (x3 <= x0) {
            x3 = x0 + 1;
        }
        if (y3 <= y0) {
            y3 = y0 + 1;
        }
        graphics.fill(x0, y0, x3, y3, color.getRGB());
    }

    private int clipAxis(Vector2f[] src, int count, boolean horizontal, float limit, boolean keepGreater, Vector2f[] dst) {
        int out = 0;
        for (int i = 0; i < count; ++i) {
            boolean nextInside;
            boolean curInside;
            float nextValue;
            Vector2f cur = src[i];
            Vector2f next = src[(i + 1) % count];
            float curValue = horizontal ? cur.x : cur.y;
            float f = nextValue = horizontal ? next.x : next.y;
            boolean bl = keepGreater ? curValue >= limit : (curInside = curValue <= limit);
            boolean bl2 = keepGreater ? nextValue >= limit : (nextInside = nextValue <= limit);
            if (curInside) {
                dst[out++].set((Vector2fc)cur);
            }
            if (curInside == nextInside) continue;
            float t = (limit - curValue) / (nextValue - curValue);
            dst[out++].set(cur.x + (next.x - cur.x) * t, cur.y + (next.y - cur.y) * t);
        }
        return out;
    }

    private boolean isInRange(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        double distSq = mc.player.distanceToSqr(entity);
        return distSq < 10000.0;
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
                Vector2f a = points[i];
                Vector2f b = points[(i + 1) % count];
                boolean bl = crosses = a.y <= sample && b.y > sample || b.y <= sample && a.y > sample;
                if (!crosses) continue;
                float t = (sample - a.y) / (b.y - a.y);
                hits[hitCount++] = a.x + (b.x - a.x) * t;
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
                EspModule.fillSpan(graphics, y, hits[i], hits[i + 1], color);
                i += 2;
            }
        }
    }

    private AABB getInterpolatedAABB(Entity entity, float partial) {
        double x = Mth.lerp((double)partial, (double)entity.xOld, (double)entity.getX());
        double y = Mth.lerp((double)partial, (double)entity.yOld, (double)entity.getY());
        double z = Mth.lerp((double)partial, (double)entity.zOld, (double)entity.getZ());
        AABB box = entity.getBoundingBox();
        double wX = (box.maxX - box.minX) / 2.0;
        double wY = box.maxY - box.minY;
        double wZ = (box.maxZ - box.minZ) / 2.0;
        return new AABB(x - wX, y, z - wZ, x + wX, y + wY, z + wZ);
    }

    private void drawFilledRect2D(GuiGraphics graphics, float x1, float y1, float x2, float y2, Color color) {
        this.drawQuad(graphics, x1 - 1.0f, y1, x1 + 0.5f, y2 + 0.5f, Color.BLACK);
        this.drawQuad(graphics, x1 - 1.0f, y1 - 0.5f, x2 + 0.5f, y1 + 1.0f, Color.BLACK);
        this.drawQuad(graphics, x2 - 0.5f, y1, x2 + 0.5f, y2 + 0.5f, Color.BLACK);
        this.drawQuad(graphics, x1 - 1.0f, y2 - 0.5f, x2 + 0.5f, y2 + 0.5f, Color.BLACK);
        this.drawQuad(graphics, x1 - 0.5f, y1, x1, y2, color);
        this.drawQuad(graphics, x1, y2 - 0.5f, x2, y2, color);
        this.drawQuad(graphics, x1, y1, x2, y1 + 0.5f, color);
        this.drawQuad(graphics, x2 - 0.5f, y1, x2, y2, color);
    }

    private void draw3DBox2D(GuiGraphics graphics, Vector4f[] clipPoints, Color color) {
        Minecraft mc = Minecraft.getInstance();
        float screenW = mc.getWindow().getGuiScaledWidth();
        float screenH = mc.getWindow().getGuiScaledHeight();
        Color fillColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), 30);
        for (int[] face : BOX_FACES) {
            int count = this.clipFaceNear(clipPoints, face);
            if (count < 3) continue;
            for (int i = 0; i < count; ++i) {
                W2SUtil.clipToScreen(this.nearPoly[i], this.screenPoly[i]);
            }
            if ((count = this.clipPolygonToScreen(this.screenPoly, count, screenW, screenH)) < 3) continue;
            this.fillPolygon(graphics, this.clipPolyA, count, fillColor.getRGB());
        }
    }

    private boolean shouldShowEntity(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player) {
            return false;
        }
        if (entity instanceof Player && ((Boolean)this.playersSetting.get()).booleanValue()) {
            Player p = (Player)entity;
            if (TeamsModule.isSameTeam((Entity)p) && !((Boolean)this.showTeamSetting.get()).booleanValue()) {
                return false;
            }
            return !AntibotModule.isBot((Entity)p) || (Boolean)this.showBotsSetting.get() != false;
        }
        if (entity instanceof Animal && ((Boolean)this.animalsSetting.get()).booleanValue()) {
            return true;
        }
        if (entity instanceof Mob && ((Boolean)this.mobsSetting.get()).booleanValue()) {
            return true;
        }
        if (entity instanceof ItemEntity && ((Boolean)this.itemsSetting.get()).booleanValue()) {
            return true;
        }
        return entity instanceof Arrow && (Boolean)this.arrowsSetting.get() != false;
    }

    private void drawCornerBox(GuiGraphics graphics, float x1, float y1, float x2, float y2, Color color) {
        float width = x2 - x1;
        float height = y2 - y1;
        float len = Math.min(width, height) * 0.28f;
        if (len > 9.0f) {
            len = 9.0f;
        }
        if (len < 3.0f) {
            len = 3.0f;
        }
        float thickness = 1.2f;
        this.drawBracket(graphics, x1, y1, x1 + len, y1 + thickness, color);
        this.drawBracket(graphics, x1, y1, x1 + thickness, y1 + len, color);
        this.drawBracket(graphics, x2 - len, y1, x2, y1 + thickness, color);
        this.drawBracket(graphics, x2 - thickness, y1, x2, y1 + len, color);
        this.drawBracket(graphics, x1, y2 - thickness, x1 + len, y2, color);
        this.drawBracket(graphics, x1, y2 - len, x1 + thickness, y2, color);
        this.drawBracket(graphics, x2 - len, y2 - thickness, x2, y2, color);
        this.drawBracket(graphics, x2 - thickness, y2 - len, x2, y2, color);
    }

    private Color getHealthColor(float fraction) {
        return Color.getHSBColor(Math.max(0.0f, fraction) / 3.0f, 1.0f, 1.0f);
    }

    private void drawHealthBar(GuiGraphics graphics, LivingEntity entity, Vector4d v, Color color) {
        float barY;
        float barX;
        float barH;
        float barW;
        float healthFrac;
        if (entity instanceof Player) {
            Player p = (Player)entity;
            healthFrac = Mth.clamp((float)(Math.min(p.getHealth(), p.getMaxHealth()) / p.getMaxHealth()), (float)0.0f, (float)1.0f);
        } else {
            healthFrac = Math.min(entity.getHealth() / entity.getMaxHealth(), 1.0f);
        }
        float x = (float)v.x();
        float y = (float)v.y();
        float right = x + (float)v.z();
        float bottom = y + (float)v.w();
        String position = (String)this.healthBarPositionSetting.get();
        if (position == null) {
            position = "Bottom";
        }
        if (position.equals("Top")) {
            barW = (float)v.z();
            barH = 2.0f;
            barX = x;
            barY = y - 4.0f;
        } else if (position.equals("Left")) {
            barW = 2.0f;
            barH = (float)v.w();
            barX = x - 4.0f;
            barY = y;
        } else if (position.equals("Right")) {
            barW = 2.0f;
            barH = (float)v.w();
            barX = right + 2.0f;
            barY = y;
        } else {
            barW = (float)v.z();
            barH = 2.0f;
            barX = x;
            barY = bottom + 2.0f;
        }
        this.drawQuad(graphics, barX - 0.6f, barY - 0.6f, barX + barW + 0.6f, barY + barH + 0.6f, Color.BLACK);
        this.drawQuad(graphics, barX, barY, barX + barW, barY + barH, color.darker().darker());
        Color healthColor = this.getHealthColor(healthFrac);
        if (position.equals("Left") || position.equals("Right")) {
            this.drawQuad(graphics, barX, barY + barH * (1.0f - healthFrac), barX + barW, barY + barH, healthColor);
        } else {
            this.drawQuad(graphics, barX, barY, barX + barW * healthFrac, barY + barH, healthColor);
        }
    }

    private void draw2DPlane(GuiGraphics graphics, float x1, float y1, float x2, float y2, Color color) {
        Color fillColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), 120);
        this.drawQuad(graphics, x1, y1, x2, y2, fillColor);
    }

    private void drawBracket(GuiGraphics graphics, float x1, float y1, float x2, float y2, Color color) {
        this.drawQuad(graphics, x1 - 0.6f, y1 - 0.6f, x2 + 0.6f, y2 + 0.6f, new Color(0, 0, 0, 170));
        this.drawQuad(graphics, x1, y1, x2, y2, color);
    }

    private static class ESPData {
        public Vector4d box2d;
        public Vector4f[] clipPoints;

        public ESPData(Vector4d box2d, Vector4f[] clipPoints) {
            this.box2d = box2d;
            this.clipPoints = clipPoints;
        }
    }

    public record Pair<A, B>(A first, B second) {
    }
}

