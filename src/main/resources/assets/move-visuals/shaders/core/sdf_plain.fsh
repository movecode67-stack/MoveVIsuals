#version 330

// Plain SDF shapes in the world (rounded bars): one colour, a crisp anti-aliased edge, no outline.
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float d = texture(Sampler0, texCoord0).a;
    float w = max(fwidth(d) * 0.75, 1e-4);
    float fill = smoothstep(0.5 - w, 0.5 + w, d);
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    vec4 color = vec4(vertexColor.rgb, fill * vertexColor.a * (1.0 - fog)) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
