/*
 * Decompiled with CFR.
 */
package dev.openhachimi.modules;

import dev.openhachimi.modules.Category;
import dev.openhachimi.modules.Module;
import dev.openhachimi.modules.ModuleManager;
import dev.openhachimi.settings.BooleanSetting;
import dev.openhachimi.utils.ArrowProjectileProfile;
import dev.openhachimi.utils.PotionData;
import dev.openhachimi.utils.TargetHelper;
import dev.openhachimi.utils.ThrowableData;
import dev.openhachimi.utils.W2SUtil;
import dev.openhachimi.utils.player.RayTraceUtil;
import dev.openhachimi.utils.render.RenderContext;
import dev.openhachimi.utils.render.RenderUtil;
import dev.openhachimi.utils.render.WorldRenderUtil;
import dev.openhachimi.utils.rotation.RotationManager;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.Snowball;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.EggItem;
import net.minecraft.world.item.EnderpearlItem;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.SnowballItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector2f;

public class ProjectileModule
extends Module {
    private static final float PATH_THICKNESS = 2.0f;
    private static final int RING_SEGMENTS = 32;
    private final ArrowProjectileProfile arrowsColor = new ArrowProjectileProfile();
    private final PotionData potionsColor = new PotionData();
    private final TargetHelper enderPearlColor = new TargetHelper(Collections.singleton(ThrownEnderpearl.class), new Color(173, 12, 255));
    private final TargetHelper eggColor = new TargetHelper(Collections.singleton(ThrownEgg.class), new Color(255, 238, 154));
    private final TargetHelper snowballColor = new TargetHelper(Collections.singleton(Snowball.class), new Color(255, 255, 255));
    private final BooleanSetting showArrows = new BooleanSetting("Show Arrows", true);
    private final BooleanSetting showPearls = new BooleanSetting("Show Pearls", true);
    private final BooleanSetting showPotions = new BooleanSetting("Show Potions", false);
    private final BooleanSetting showEggs = new BooleanSetting("Show Eggs", false);
    private final BooleanSetting showSnowballs = new BooleanSetting("Show Snowballs", false);
    private final List<Segment> segments = new ArrayList<Segment>();
    private final List<Segment> markers = new ArrayList<Segment>();

    public ProjectileModule() {
        super("Projectile", Category.RENDER);
        this.subscribeRender3D(this::hRender3D);
        this.subscribeRender2D(this::hRender2D);
        this.values.add(this.showArrows);
        this.values.add(this.showPearls);
        this.values.add(this.showPotions);
        this.values.add(this.showEggs);
        this.values.add(this.showSnowballs);
    }

    private Path getPath(float partialTicks, Minecraft mc) {
        double pitch;
        double yaw;
        LocalPlayer player = mc.player;
        ArrayList<Vec3> path = new ArrayList<Vec3>();
        ItemStack stack = player.getMainHandItem();
        Item item = stack.getItem();
        if (stack.isEmpty() || !this.isThrowable(item)) {
            return null;
        }
        if (item instanceof BowItem && !((Boolean)this.showArrows.get()).booleanValue()) {
            return null;
        }
        if (item instanceof CrossbowItem && !((Boolean)this.showArrows.get()).booleanValue()) {
            return null;
        }
        if (item instanceof SnowballItem && !((Boolean)this.showSnowballs.get()).booleanValue()) {
            return null;
        }
        if (item instanceof EnderpearlItem && !((Boolean)this.showPearls.get()).booleanValue()) {
            return null;
        }
        if (item instanceof EggItem && !((Boolean)this.showEggs.get()).booleanValue()) {
            return null;
        }
        if (item instanceof SplashPotionItem && !((Boolean)this.showPotions.get()).booleanValue()) {
            return null;
        }
        if (item instanceof LingeringPotionItem && !((Boolean)this.showPotions.get()).booleanValue()) {
            return null;
        }
        boolean isBow = item instanceof BowItem || item instanceof CrossbowItem;
        double arrowPosX = player.xOld + (player.getX() - player.xOld) * (double)partialTicks;
        double arrowPosY = player.yOld + (player.getY() - player.yOld) * (double)partialTicks + (double)player.getEyeHeight() - 0.1;
        double arrowPosZ = player.zOld + (player.getZ() - player.zOld) * (double)partialTicks;
        if (RotationManager.isRotating) {
            yaw = Math.toRadians(RotationManager.targetYaw);
            pitch = Math.toRadians(RotationManager.targetPitch);
        } else {
            yaw = Math.toRadians(Mth.lerp((float)partialTicks, (float)player.yRotO, (float)player.getYRot()));
            pitch = Math.toRadians(Mth.lerp((float)partialTicks, (float)player.xRotO, (float)player.getXRot()));
        }
        arrowPosX -= Math.cos(yaw) * 0.16;
        arrowPosZ -= Math.sin(yaw) * 0.16;
        float pitchDifference = 0.0f;
        float motionFactor = 1.5f;
        float motionSlowdown = 0.99f;
        if (isBow) {
            float bowPower = (float)(72000 - player.getUseItemRemainingTicks()) / 20.0f;
            if ((bowPower = (bowPower * bowPower + bowPower * 2.0f) / 3.0f) > 1.0f || bowPower <= 0.1f) {
                bowPower = 1.0f;
            }
            motionFactor = bowPower * 3.0f;
        } else if (item instanceof FishingRodItem) {
            motionSlowdown = 0.92f;
        } else if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
            pitchDifference = -20.0f;
            motionFactor = 0.5f;
        }
        double arrowMotionX = -Math.sin(yaw) * Math.cos(pitch) * (isBow ? 1.0 : 0.4);
        double arrowMotionY = -Math.sin(pitch + Math.toRadians(pitchDifference)) * (isBow ? 1.0 : 0.4);
        double arrowMotionZ = Math.cos(yaw) * Math.cos(pitch) * (isBow ? 1.0 : 0.4);
        double arrowMotion = Math.sqrt(arrowMotionX * arrowMotionX + arrowMotionY * arrowMotionY + arrowMotionZ * arrowMotionZ);
        arrowMotionX /= arrowMotion;
        arrowMotionY /= arrowMotion;
        arrowMotionZ /= arrowMotion;
        arrowMotionX *= (double)motionFactor;
        arrowMotionY *= (double)motionFactor;
        arrowMotionZ *= (double)motionFactor;
        double gravity = this.getProjectileGravity(item);
        for (int i = 0; i < 1000; ++i) {
            Vec3 arrowPos = new Vec3(arrowPosX, arrowPosY, arrowPosZ);
            Vec3 postArrowPos = new Vec3(arrowPosX + arrowMotionX, arrowPosY + arrowMotionY, arrowPosZ + arrowMotionZ);
            path.add(arrowPos);
            ClipContext context = new ClipContext(arrowPos, postArrowPos, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, (Entity)mc.player);
            BlockHitResult clip = mc.level.clip(context);
            if (clip != null && clip.getType() != HitResult.Type.MISS) {
                return new Path(path, (HitResult)clip);
            }
            AABB aabb = new AABB(arrowPosX - 0.25, arrowPosY - 0.25, arrowPosZ - 0.25, arrowPosX + 0.25, arrowPosY + 0.25, arrowPosZ + 0.25);
            EntityHitResult entityHitResult = ProjectileUtil.getEntityHitResult((Level)mc.level, (Entity)player, (Vec3)arrowPos, (Vec3)postArrowPos, (AABB)aabb.expandTowards(new Vec3(arrowMotionX, arrowMotionY, arrowMotionZ)).inflate(1.0), entity -> entity != player && entity instanceof LivingEntity, (float)0.0f);
            if (entityHitResult != null && entityHitResult.getType() == HitResult.Type.ENTITY) {
                return new Path(path, (HitResult)entityHitResult);
            }
            arrowPosX += arrowMotionX;
            arrowPosY += arrowMotionY;
            arrowPosZ += arrowMotionZ;
            arrowMotionX *= (double)motionSlowdown;
            arrowMotionY *= (double)motionSlowdown;
            arrowMotionZ *= (double)motionSlowdown;
            arrowMotionY -= gravity;
        }
        return new Path(path, null);
    }

    @Override
    public void onDisable() {
        this.segments.clear();
        this.markers.clear();
    }

    private void hRender3D() {
        this.segments.clear();
        this.markers.clear();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        RenderLevelStageEvent event = ModuleManager.lastRenderEvent;
        if (event == null || event.getModelViewMatrix() == null) {
            return;
        }
        W2SUtil.updateMatrices();
        float partialTicks = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        for (Entity entity : mc.level.entitiesForRendering()) {
            Path activePath;
            ThrowableData data;
            if (!(entity instanceof Projectile) || (data = this.getProjectileDataByEntity(entity)) == null) continue;
            Color color = data.getColor(entity);
            if (color == null) {
                color = Color.WHITE;
            }
            if ((activePath = this.calculateActiveProjectilePath(entity, data, mc)) == null) continue;
            this.pushPath(activePath.getPath(), ProjectileModule.toArgb(color, 255));
            if (!(entity instanceof ThrownEnderpearl)) continue;
            this.pushMarker(activePath);
        }
        Path pathResult = this.getPath(partialTicks, mc);
        if (pathResult != null) {
            this.pushPath(pathResult.getPath(), ProjectileModule.toArgb(Color.WHITE, 255));
            ItemStack held = mc.player.getMainHandItem();
            if (!held.isEmpty() && held.getItem() instanceof EnderpearlItem) {
                this.pushMarker(pathResult);
            }
        }
    }

    private void hRender2D(GuiGraphics graphics, float partialTick) {
        if (this.segments.isEmpty() && this.markers.isEmpty()) {
            return;
        }
        Matrix4f pose = RenderContext.matrix();
        for (Segment segment : this.segments) {
            if (WorldRenderUtil.capsule(pose, segment.x1, segment.y1, segment.x2, segment.y2, segment.thickness, segment.color)) continue;
            this.drawFallback(graphics, segment);
        }
        for (Segment marker : this.markers) {
            if (WorldRenderUtil.capsule(pose, marker.x1, marker.y1, marker.x2, marker.y2, marker.thickness, marker.color)) continue;
            this.drawFallback(graphics, marker);
        }
    }

    private ThrowableData getProjectileDataByEntity(Entity entity) {
        if (entity.onGround()) {
            return null;
        }
        if (entity.getX() == entity.xOld && entity.getZ() == entity.zOld) {
            return null;
        }
        for (ThrowableData data : this.getProjectileInfos()) {
            if (!data.isTargetEntity(entity)) continue;
            return data;
        }
        return null;
    }

    private void drawFallback(GuiGraphics graphics, Segment segment) {
        float left = Math.min(segment.x1, segment.x2) - segment.thickness * 0.5f;
        float top = Math.min(segment.y1, segment.y2) - segment.thickness * 0.5f;
        float width = Math.abs(segment.x2 - segment.x1) + segment.thickness;
        float height = Math.abs(segment.y2 - segment.y1) + segment.thickness;
        RenderUtil.drawRect(graphics, left, top, width, height, segment.color);
    }

    private List<ThrowableData> getProjectileInfos() {
        ArrayList<ThrowableData> infos = new ArrayList<ThrowableData>();
        if (((Boolean)this.showArrows.get()).booleanValue()) {
            infos.add(this.arrowsColor);
        }
        if (((Boolean)this.showPotions.get()).booleanValue()) {
            infos.add(this.potionsColor);
        }
        if (((Boolean)this.showPearls.get()).booleanValue()) {
            infos.add(this.enderPearlColor);
        }
        if (((Boolean)this.showEggs.get()).booleanValue()) {
            infos.add(this.eggColor);
        }
        if (((Boolean)this.showSnowballs.get()).booleanValue()) {
            infos.add(this.snowballColor);
        }
        return infos;
    }

    private double getProjectileGravity(Item item) {
        if (item instanceof BowItem || item instanceof CrossbowItem) {
            return 0.05;
        }
        if (item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
            return 0.05;
        }
        if (item instanceof FishingRodItem) {
            return 0.04;
        }
        return 0.03;
    }

    private void pushMarker(Path pathResult) {
        Vector2f center;
        if (pathResult == null || pathResult.getResult() == null) {
            return;
        }
        HitResult hit = pathResult.getResult();
        if (hit.getType() == HitResult.Type.MISS) {
            return;
        }
        Vec3 hitPos = hit.getLocation();
        int r = 255;
        int g = 255;
        int b = 255;
        if (hit instanceof BlockHitResult) {
            boolean flat = ((BlockHitResult)hit).getDirection() == Direction.UP;
            r = flat ? 144 : 255;
            g = flat ? 238 : 255;
            int n = b = flat ? 144 : 255;
        }
        if ((center = W2SUtil.project(hitPos.x, hitPos.y, hitPos.z)) == null) {
            return;
        }
        this.addRing(center.x, center.y, 2.5f, 6.5f, r, g, b, 200);
    }

    private void addRing(float centerX, float centerY, float inner, float outer, int r, int g, int b, int alpha) {
        float thickness = Math.max(1.0f, outer - inner);
        float radius = (inner + outer) * 0.5f;
        int color = (alpha & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF;
        float previousX = centerX + radius;
        float previousY = centerY;
        for (int i = 1; i <= 32; ++i) {
            double angle = Math.PI * 2 * (double)i / 32.0;
            float x = centerX + (float)(Math.cos(angle) * (double)radius);
            float y = centerY + (float)(Math.sin(angle) * (double)radius);
            this.markers.add(new Segment(previousX, previousY, x, y, thickness, color));
            previousX = x;
            previousY = y;
        }
    }

    private void pushPath(List<Vec3> points, int color) {
        if (points == null || points.size() < 2) {
            return;
        }
        Vector2f previous = null;
        for (Vec3 point : points) {
            Vector2f current = W2SUtil.project(point.x, point.y, point.z);
            if (current == null) {
                previous = null;
                continue;
            }
            if (previous != null) {
                this.segments.add(new Segment(previous.x, previous.y, current.x, current.y, 2.0f, color));
            }
            previous = current;
        }
    }

    private static int toArgb(Color color, int alpha) {
        return (alpha & 0xFF) << 24 | (color.getRed() & 0xFF) << 16 | (color.getGreen() & 0xFF) << 8 | color.getBlue() & 0xFF;
    }

    private boolean isThrowable(Item item) {
        return item instanceof BowItem || item instanceof CrossbowItem || item instanceof SnowballItem || item instanceof EggItem || item instanceof EnderpearlItem || item instanceof SplashPotionItem || item instanceof LingeringPotionItem || item instanceof FishingRodItem || item instanceof TridentItem;
    }

    private Path calculateActiveProjectilePath(Entity entity, ThrowableData projectileInfo, Minecraft mc) {
        ArrayList<Vec3> out = new ArrayList<Vec3>();
        double posX = entity.getX();
        double posY = entity.getY();
        double posZ = entity.getZ();
        double motionX = entity.getDeltaMovement().x;
        double motionY = entity.getDeltaMovement().y;
        double motionZ = entity.getDeltaMovement().z;
        out.add(new Vec3(posX, posY, posZ));
        HitResult movingObj = null;
        for (int i = 0; i < 200; ++i) {
            float data1 = projectileInfo.getData1();
            float data2 = projectileInfo.getData2();
            AABB aabb = new AABB(posX - (double)data1, posY, posZ - (double)data1, posX + (double)data1, posY + (double)data2, posZ + (double)data1);
            Vec3 vec3 = new Vec3(posX, posY, posZ);
            Vec3 vec3WithMotion = new Vec3(posX + motionX, posY + motionY, posZ + motionZ);
            movingObj = RayTraceUtil.rayTraceBlocks(vec3, vec3WithMotion, false, entity instanceof Arrow, false, entity);
            if (movingObj != null && !movingObj.getType().equals((Object)HitResult.Type.MISS)) {
                vec3WithMotion = new Vec3(movingObj.getLocation().x, movingObj.getLocation().y, movingObj.getLocation().z);
            }
            List<Entity> candidates = mc.level.getEntities((Entity)mc.player, aabb.contract(motionX, motionY, motionZ).expandTowards(1.0, 1.0, 1.0));
            double lastMinDistance = 0.0;
            for (Entity candidate : candidates) {
                double distance;
                AABB candidateBox;
                EntityHitResult intercept;
                if (!(candidate instanceof LivingEntity) || candidate instanceof EnderMan || !candidate.isPickable() || candidate.equals((Object)mc.player) || (intercept = RayTraceUtil.calculateIntercept(candidateBox = candidate.getBoundingBox().expandTowards(0.3, 0.3, 0.3), vec3, vec3WithMotion)) == null || (distance = vec3.distanceTo(intercept.getLocation())) >= lastMinDistance && lastMinDistance != 0.0) continue;
                lastMinDistance = distance;
                movingObj = intercept;
            }
            posX += motionX;
            posY += motionY;
            posZ += motionZ;
            if (movingObj != null && !movingObj.getType().equals((Object)HitResult.Type.MISS)) {
                posX = movingObj.getLocation().x;
                posY = movingObj.getLocation().y;
                posZ = movingObj.getLocation().z;
                out.add(new Vec3(posX, posY, posZ));
                break;
            }
            if (posY < -128.0) break;
            motionX *= entity.isInWater() ? 0.8 : 0.99;
            double dampedY = motionY * (entity.isInWater() ? 0.8 : 0.99);
            motionZ *= entity.isInWater() ? 0.8 : 0.99;
            motionY = dampedY - (double)projectileInfo.getGravity();
            out.add(new Vec3(posX, posY, posZ));
        }
        return new Path(out, movingObj);
    }

    public static class Path {
        private final List<Vec3> path;
        private final HitResult result;

        public Path(List<Vec3> path, HitResult result) {
            this.path = path;
            this.result = result;
        }

        public List<Vec3> getPath() {
            return this.path;
        }

        public HitResult getResult() {
            return this.result;
        }
    }

    private static final class Segment {
        private final float x1;
        private final float y1;
        private final float x2;
        private final float y2;
        private final float thickness;
        private final int color;

        private Segment(float x1, float y1, float x2, float y2, float thickness, int color) {
            this.x1 = x1;
            this.y1 = y1;
            this.x2 = x2;
            this.y2 = y2;
            this.thickness = thickness;
            this.color = color;
        }
    }
}

