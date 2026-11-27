/*
 * Decompiled with CFR.
 */
package dev.openhachimi.utils;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector2f;
import org.joml.Vector3f;
import org.joml.Vector4f;

public class W2SUtil {
    private static final Matrix4f modelViewMatrix = new Matrix4f();
    private static final Matrix4f projectionMatrix = new Matrix4f();
    private static final Vector4f viewport = new Vector4f();
    private static final Vector4f tempVec4a = new Vector4f();
    private static final Vector4f tempVec4b = new Vector4f();
    private static final Vector3f tempVec3 = new Vector3f();
    private static final Quaternionf tempQuat = new Quaternionf();
    private static boolean captured;

    public static Vector2f project(double worldX, double worldY, double worldZ) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cameraPos = camera.position();
        tempVec3.set((float)(worldX - cameraPos.x), (float)(worldY - cameraPos.y), (float)(worldZ - cameraPos.z));
        tempQuat.set((Quaternionfc)camera.rotation()).conjugate();
        tempVec3.rotate((Quaternionfc)tempQuat);
        W2SUtil.tempVec3.x = -W2SUtil.tempVec3.x;
        tempVec4b.set(W2SUtil.tempVec3.x, W2SUtil.tempVec3.y, -W2SUtil.tempVec3.z, 1.0f);
        projectionMatrix.transform(tempVec4b);
        if (W2SUtil.tempVec4b.w <= 0.0f) {
            return null;
        }
        float ndcX = W2SUtil.tempVec4b.x / W2SUtil.tempVec4b.w;
        float ndcY = W2SUtil.tempVec4b.y / W2SUtil.tempVec4b.w;
        if (Float.isNaN(ndcX) || Float.isNaN(ndcY) || ndcX < -1.2f || ndcX > 1.2f || ndcY < -1.2f || ndcY > 1.2f) {
            return null;
        }
        float screenX = viewport.x() + (1.0f + ndcX) * viewport.z() / 2.0f;
        float screenY = viewport.y() + (1.0f - ndcY) * viewport.w() / 2.0f;
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale == 0.0) {
            guiScale = 1.0;
        }
        screenX = (float)((double)screenX / guiScale);
        screenY = (float)((double)screenY / guiScale);
        return new Vector2f(screenX, screenY);
    }

    public static Vector4f clip(double worldX, double worldY, double worldZ, Vector4f dest) {
        Minecraft mc = Minecraft.getInstance();
        Camera camera = mc.gameRenderer.getMainCamera();
        Vec3 cameraPos = camera.position();
        tempVec3.set((float)(worldX - cameraPos.x), (float)(worldY - cameraPos.y), (float)(worldZ - cameraPos.z));
        tempQuat.set((Quaternionfc)camera.rotation()).conjugate();
        tempVec3.rotate((Quaternionfc)tempQuat);
        W2SUtil.tempVec3.x = -W2SUtil.tempVec3.x;
        dest.set(W2SUtil.tempVec3.x, W2SUtil.tempVec3.y, -W2SUtil.tempVec3.z, 1.0f);
        return projectionMatrix.transform(dest);
    }

    public static void setMatrices(Matrix4f view, Matrix4f projection) {
        if (view != null) {
            modelViewMatrix.set((Matrix4fc)view);
        }
        if (projection != null) {
            projectionMatrix.set((Matrix4fc)projection);
        }
        captured = view != null && projection != null;
        W2SUtil.refreshViewport();
    }

    public static void updateMatrices() {
        W2SUtil.refreshViewport();
        if (captured) {
            return;
        }
        try {
            modelViewMatrix.set((Matrix4fc)RenderSystem.getModelViewMatrix());
        }
        catch (Throwable throwable) {
            // empty catch block
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc != null && mc.gameRenderer != null) {
            try {
                projectionMatrix.set((Matrix4fc)mc.gameRenderer.getProjectionMatrix((float)((Integer)mc.options.fov().get()).intValue()));
            }
            catch (Throwable throwable) {
                // empty catch block
            }
        }
    }

    public static Vector2f clipToScreen(Vector4f clip, Vector2f dest) {
        Minecraft mc = Minecraft.getInstance();
        double guiScale = mc.getWindow().getGuiScale();
        if (guiScale <= 0.0) {
            guiScale = 1.0;
        }
        float ndcX = clip.x / clip.w;
        float ndcY = clip.y / clip.w;
        float screenX = viewport.x() + (1.0f + ndcX) * viewport.z() / 2.0f;
        float screenY = viewport.y() + (1.0f - ndcY) * viewport.w() / 2.0f;
        dest.set((float)((double)screenX / guiScale), (float)((double)screenY / guiScale));
        return dest;
    }

    private static void refreshViewport() {
        Window window;
        Minecraft mc = Minecraft.getInstance();
        Window window2 = window = mc == null ? null : mc.getWindow();
        if (window == null) {
            viewport.set(0.0f, 0.0f, 854.0f, 480.0f);
            return;
        }
        viewport.set(0.0f, 0.0f, (float)window.getWidth(), (float)window.getHeight());
    }
}

