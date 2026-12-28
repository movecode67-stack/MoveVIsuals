#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec4 vertexColor;
in vec2 texCoord0;
flat in float edge;
flat in float softness;

out vec4 fragColor;

void main() {
    float d = texture(Sampler0, texCoord0).a;
    float w = max(fwidth(d) * 0.75, 1e-4);
    float a = smoothstep(edge - w - softness, edge + w, d);
    vec4 color = vec4(vertexColor.rgb, vertexColor.a * a);
    if (color.a <= 0.002) {
        discard;
    }
    fragColor = color * ColorModulator;
}
