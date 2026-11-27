/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils.player;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public class RayTraceUtil {
    public static HitResult pick(double pHitDistance, float pPartialTicks, boolean pHitFluids, float pYRot, float pXRot) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            return null;
        }
        Vec3 vec3 = mc.player.getEyePosition(pPartialTicks);
        Vec3 vec31 = RayTraceUtil.calculateViewVector(pXRot, pYRot);
        Vec3 vec32 = vec3.add(vec31.x * pHitDistance, vec31.y * pHitDistance, vec31.z * pHitDistance);
        return mc.level.clip(new ClipContext(vec3, vec32, ClipContext.Block.OUTLINE, pHitFluids ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, (Entity)mc.player));
    }

    public static HitResult rayTraceBlocks(Vec3 vec31, Vec3 vec32, boolean stopOnLiquid, boolean ignoreBlockWithoutBoundingBox, boolean returnLastUncollidableBlock, Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return null;
        }
        ClipContext.Block block = ignoreBlockWithoutBoundingBox ? ClipContext.Block.COLLIDER : (returnLastUncollidableBlock ? ClipContext.Block.VISUAL : ClipContext.Block.OUTLINE);
        ClipContext.Fluid fluid = stopOnLiquid ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE;
        return mc.level.clip(new ClipContext(vec31, vec32, block, fluid, entity));
    }

    public static EntityHitResult calculateIntercept(AABB instance, Vec3 from, Vec3 to) {
        Optional<Vec3> hit = instance.clip(from, to);
        return hit.map(vec3 -> new EntityHitResult(null, vec3)).orElse(null);
    }

    public static Vec3 calculateViewVector(float pXRot, float pYRot) {
        float f = pXRot * ((float)Math.PI / 180);
        float f1 = -pYRot * ((float)Math.PI / 180);
        float f2 = Mth.cos((double)f1);
        float f3 = Mth.sin((double)f1);
        float f4 = Mth.cos((double)f);
        float f5 = Mth.sin((double)f);
        return new Vec3((double)(f3 * f4), (double)(-f5), (double)(f2 * f4));
    }
}

