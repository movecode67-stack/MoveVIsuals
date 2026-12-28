#version 330

// Soft ribbon: UV0.x runs across the strip (-1..1), UV0.y along it.
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 uv;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float x = abs(uv.x);
    float body = 1.0 - smoothstep(0.15, 1.0, x);
    float core = exp(-x * x * 18.0);
    vec4 color = vec4(mix(vertexColor.rgb, vec3(1.0), core * 0.45), vertexColor.a * (body * 0.75 + core * 0.5));
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    color.a *= (1.0 - fog) * ColorModulator.a;
    if (color.a < 0.003) {
        discard;
    }
    fragColor = color;
}
