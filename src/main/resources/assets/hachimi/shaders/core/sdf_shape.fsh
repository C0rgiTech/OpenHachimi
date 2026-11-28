#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 shapeSize;
flat in vec4 radii;      // tl, tr, br, bl
flat in float innerRadius;

out vec4 fragColor;

// Rounded box, per-corner radii, y down.
float roundedBox(vec2 p, vec2 halfSize, vec4 r) {
    float rad = p.x > 0.0 ? (p.y > 0.0 ? r.z : r.y) : (p.y > 0.0 ? r.w : r.x);
    vec2 q = abs(p) - halfSize + rad;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - rad;
}

void main() {
    vec2 halfSize = shapeSize * 0.5;
    vec2 p = localPos - halfSize;
    float d = roundedBox(p, halfSize, min(radii, vec4(min(halfSize.x, halfSize.y))));
    if (innerRadius > 0.0) {
        d = max(d, innerRadius - length(p));
    }
    float aa = max(fwidth(d), 1.0e-4);
    float coverage = clamp(0.5 - d / aa, 0.0, 1.0);
    if (coverage <= 0.0) {
        discard;
    }
    vec4 color = vertexColor * ColorModulator;
    fragColor = vec4(color.rgb, color.a * coverage);
}
