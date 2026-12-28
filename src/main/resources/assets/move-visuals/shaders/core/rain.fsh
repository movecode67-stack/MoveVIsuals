#version 330

// Glassy rain streak. UV0.x across the drop (-1..1), UV0.y from tail (0) to head (1).
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 uv;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    float x = abs(uv.x);
    float across = 1.0 - smoothstep(0.25, 1.0, x);
    float core = exp(-x * x * 9.0);
    float along = smoothstep(0.0, 0.8, uv.y) * (1.0 - smoothstep(0.93, 1.0, uv.y));
    float head = smoothstep(0.7, 0.95, uv.y) * (1.0 - smoothstep(0.95, 1.0, uv.y));
    float a = (across * 0.55 + core * 0.45) * along + head * core * 0.35;
    vec3 col = vertexColor.rgb * (0.72 + 0.55 * core) + vec3(0.12) * head;
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    vec4 color = vec4(col, vertexColor.a * a * (1.0 - fog * 0.85)) * ColorModulator;
    if (color.a < 0.003) {
        discard;
    }
    fragColor = color;
}
