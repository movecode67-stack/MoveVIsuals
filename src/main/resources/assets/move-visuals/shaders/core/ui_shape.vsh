#version 330

// Move Visuals - analytic UI shapes (rounded boxes, strokes, soft shadows, arcs).
// The uniform blocks are copied from minecraft:dynamictransforms.glsl / projection.glsl.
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
in vec2 UV0;
in ivec2 UV1;
in ivec2 UV2;
in vec3 Normal;

out vec4 vertexColor;
out vec2 localPos;
flat out vec2 halfSize;
flat out float radius;
flat out int mode;
flat out float param;
flat out vec2 extra;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vertexColor = Color;
    localPos = UV0;
    halfSize = vec2(UV1) / 8.0;
    radius = float(UV2.x) / 8.0;
    mode = UV2.y / 4096;
    param = float(UV2.y - mode * 4096) / 8.0;
    extra = Normal.xy;
}
