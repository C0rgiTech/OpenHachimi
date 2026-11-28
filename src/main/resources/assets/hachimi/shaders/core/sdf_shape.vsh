#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
layout(std140) uniform Projection {
    mat4 ProjMat;
};

in vec3 Position;
in vec4 Color;
in vec2 UV0;      // shape-local position (GUI units, origin = shape top-left)
in ivec2 UV1;     // shape size * 8
in ivec2 UV2;     // corner radii * 2, packed: x = tl | tr << 8, y = br | bl << 8
in float LineWidth; // ring inner radius (0 = filled)

out vec4 vertexColor;
out vec2 localPos;
flat out vec2 shapeSize;
flat out vec4 radii;
flat out float innerRadius;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    localPos = UV0;
    shapeSize = vec2(UV1) / 8.0;
    radii = vec4(float(UV2.x & 255), float((UV2.x >> 8) & 255), float(UV2.y & 255), float((UV2.y >> 8) & 255)) * 0.5;
    innerRadius = LineWidth;
}
