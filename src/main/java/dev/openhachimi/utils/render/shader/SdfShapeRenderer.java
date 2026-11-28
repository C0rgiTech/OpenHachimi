package dev.openhachimi.utils.render.shader;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.blaze3d.vertex.VertexFormatElement;
import dev.openhachimi.utils.render.RenderContext;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.state.GuiElementRenderState;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.jspecify.annotations.Nullable;

/**
 * GPU signed-distance shapes for the GUI: rounded rects (per-corner radii, gradients), rings and capsules.
 * Each shape is submitted as one GuiElementRenderState quad; the fragment shader computes coverage,
 * so edges are anti-aliased at framebuffer resolution regardless of GUI scale.
 */
public final class SdfShapeRenderer {
    private static final float MARGIN = 1.0f;

    public static final VertexFormat FORMAT = VertexFormat.builder()
            .add("Position", VertexFormatElement.POSITION)
            .add("Color", VertexFormatElement.COLOR)
            .add("UV0", VertexFormatElement.UV0)
            .add("UV1", VertexFormatElement.UV1)
            .add("UV2", VertexFormatElement.UV2)
            .add("LineWidth", VertexFormatElement.LINE_WIDTH)
            .build();

    public static final RenderPipeline PIPELINE = RenderPipeline.builder(RenderPipelines.GUI_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("hachimi", "pipeline/sdf_shape"))
            .withVertexShader(Identifier.fromNamespaceAndPath("hachimi", "core/sdf_shape"))
            .withFragmentShader(Identifier.fromNamespaceAndPath("hachimi", "core/sdf_shape"))
            .withVertexFormat(FORMAT, VertexFormat.Mode.QUADS)
            .build();

    private static boolean disabled;

    private SdfShapeRenderer() {
    }

    /** Disables the shader path (e.g. after a pipeline error) so callers fall back to CPU rasterizing. */
    public static void disable() {
        disabled = true;
    }

    public static boolean available() {
        return !disabled && RenderContext.gfx() != null;
    }

    /**
     * Rounded rectangle. axis 0 = solid colorA, 1 = vertical gradient (top A to bottom B),
     * 2 = horizontal gradient (left A to right B).
     */
    public static boolean roundedRect(float x, float y, float width, float height, float topLeft, float topRight, float bottomRight, float bottomLeft, int colorA, int colorB, int axis) {
        if (width <= 0.0f || height <= 0.0f || !Float.isFinite(x) || !Float.isFinite(y) || !Float.isFinite(width) || !Float.isFinite(height)) {
            return true;
        }
        int c00 = colorA;
        int c10 = colorA;
        int c11 = colorA;
        int c01 = colorA;
        if (axis == 1) {
            float t0 = -MARGIN / height;
            float t1 = 1.0f + MARGIN / height;
            c00 = c10 = RenderContext.lerpColor(colorA, colorB, clamp01(t0));
            c01 = c11 = RenderContext.lerpColor(colorA, colorB, clamp01(t1));
        } else if (axis != 0) {
            float t0 = -MARGIN / width;
            float t1 = 1.0f + MARGIN / width;
            c00 = c01 = RenderContext.lerpColor(colorA, colorB, clamp01(t0));
            c10 = c11 = RenderContext.lerpColor(colorA, colorB, clamp01(t1));
        }
        return SdfShapeRenderer.submit(x, y, 1.0f, 0.0f, width, height, packRadii(topLeft, topRight), packRadii(bottomRight, bottomLeft), 0.0f, c00, c10, c11, c01);
    }

    /** Filled disc (inner <= 0) or ring. */
    public static boolean ring(float centerX, float centerY, float inner, float outer, int color) {
        if (outer <= 0.0f) {
            return true;
        }
        int packed = packRadii(outer, outer);
        return SdfShapeRenderer.submit(centerX - outer, centerY - outer, 1.0f, 0.0f, outer * 2.0f, outer * 2.0f, packed, packed, Math.max(inner, 0.0f), color, color, color, color);
    }

    /** Line segment with round caps. */
    public static boolean capsule(float x1, float y1, float x2, float y2, float radius, int color) {
        if (radius <= 0.0f) {
            return true;
        }
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float)Math.sqrt(dx * dx + dy * dy);
        float ux = 1.0f;
        float uy = 0.0f;
        if (length > 1.0E-4f) {
            ux = dx / length;
            uy = dy / length;
        }
        // Shape-local frame: u along the segment, v across it; origin at the start cap's outer corner.
        float originX = x1 - ux * radius + uy * radius;
        float originY = y1 - uy * radius - ux * radius;
        int packed = packRadii(radius, radius);
        return SdfShapeRenderer.submit(originX, originY, ux, uy, length + radius * 2.0f, radius * 2.0f, packed, packed, 0.0f, color, color, color, color);
    }

    private static boolean submit(float originX, float originY, float ux, float uy, float width, float height, int radiiTop, int radiiBottom, float inner, int c00, int c10, int c11, int c01) {
        GuiGraphics graphics = RenderContext.gfx();
        if (disabled || graphics == null) {
            return false;
        }
        if (((c00 | c10 | c11 | c01) >>> 24) == 0) {
            return true;
        }
        try {
            Matrix3x2f pose = new Matrix3x2f((Matrix3x2fc)graphics.pose());
            ShapeState state = new ShapeState(pose, graphics.peekScissorStack(), originX, originY, ux, uy, width, height, radiiTop, radiiBottom, inner, c00, c10, c11, c01);
            if (state.bounds != null) {
                graphics.submitGuiElementRenderState(state);
            }
            return true;
        }
        catch (Throwable t) {
            disabled = true;
            return false;
        }
    }

    private static int packRadii(float first, float second) {
        int a = Math.max(0, Math.min(255, Math.round(first * 2.0f)));
        int b = Math.max(0, Math.min(255, Math.round(second * 2.0f)));
        return a | b << 8;
    }

    private static float clamp01(float value) {
        return value < 0.0f ? 0.0f : (value > 1.0f ? 1.0f : value);
    }

    private static final class ShapeState implements GuiElementRenderState {
        private final Matrix3x2f pose;
        private final @Nullable ScreenRectangle scissor;
        private final @Nullable ScreenRectangle bounds;
        private final float originX;
        private final float originY;
        private final float ux;
        private final float uy;
        private final float width;
        private final float height;
        private final int sizeX;
        private final int sizeY;
        private final int radiiTop;
        private final int radiiBottom;
        private final float inner;
        private final int c00;
        private final int c10;
        private final int c11;
        private final int c01;

        ShapeState(Matrix3x2f pose, @Nullable ScreenRectangle scissor, float originX, float originY, float ux, float uy, float width, float height, int radiiTop, int radiiBottom, float inner, int c00, int c10, int c11, int c01) {
            this.pose = pose;
            this.scissor = scissor;
            this.originX = originX;
            this.originY = originY;
            this.ux = ux;
            this.uy = uy;
            this.width = width;
            this.height = height;
            this.sizeX = Math.min(32767, Math.round(width * 8.0f));
            this.sizeY = Math.min(32767, Math.round(height * 8.0f));
            this.radiiTop = radiiTop;
            this.radiiBottom = radiiBottom;
            this.inner = inner;
            this.c00 = c00;
            this.c10 = c10;
            this.c11 = c11;
            this.c01 = c01;
            float minX = Float.MAX_VALUE;
            float minY = Float.MAX_VALUE;
            float maxX = -Float.MAX_VALUE;
            float maxY = -Float.MAX_VALUE;
            float[] us = {-MARGIN, width + MARGIN};
            float[] vs = {-MARGIN, height + MARGIN};
            for (float u : us) {
                for (float v : vs) {
                    float px = this.worldX(u, v);
                    float py = this.worldY(u, v);
                    minX = Math.min(minX, px);
                    minY = Math.min(minY, py);
                    maxX = Math.max(maxX, px);
                    maxY = Math.max(maxY, py);
                }
            }
            int left = (int)Math.floor(minX);
            int top = (int)Math.floor(minY);
            int right = (int)Math.ceil(maxX);
            int bottom = (int)Math.ceil(maxY);
            ScreenRectangle local = new ScreenRectangle(left, top, Math.max(1, right - left), Math.max(1, bottom - top)).transformMaxBounds((Matrix3x2fc)pose);
            this.bounds = scissor == null ? local : local.intersection(scissor);
        }

        private float worldX(float u, float v) {
            return this.originX + this.ux * u - this.uy * v;
        }

        private float worldY(float u, float v) {
            return this.originY + this.uy * u + this.ux * v;
        }

        @Override
        public void buildVertices(VertexConsumer consumer) {
            this.vertex(consumer, -MARGIN, -MARGIN, this.c00);
            this.vertex(consumer, -MARGIN, this.height + MARGIN, this.c01);
            this.vertex(consumer, this.width + MARGIN, this.height + MARGIN, this.c11);
            this.vertex(consumer, this.width + MARGIN, -MARGIN, this.c10);
        }

        private void vertex(VertexConsumer consumer, float u, float v, int color) {
            consumer.addVertexWith2DPose((Matrix3x2fc)this.pose, this.worldX(u, v), this.worldY(u, v))
                    .setColor(color)
                    .setUv(u, v)
                    .setUv1(this.sizeX, this.sizeY)
                    .setUv2(this.radiiTop, this.radiiBottom)
                    .setLineWidth(this.inner);
        }

        @Override
        public RenderPipeline pipeline() {
            return PIPELINE;
        }

        @Override
        public TextureSetup textureSetup() {
            return TextureSetup.noTexture();
        }

        @Override
        public @Nullable ScreenRectangle scissorArea() {
            return this.scissor;
        }

        @Override
        public @Nullable ScreenRectangle bounds() {
            return this.bounds;
        }
    }
}
