#version 330

// SDF text in the world (damage numbers) with a dark outline and a soft coloured glow.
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
    float outline = smoothstep(0.33 - w, 0.33 + w, d);
    float glow = smoothstep(0.04, 0.33, d) * 0.38;
    vec3 rgb = mix(vec3(0.02, 0.03, 0.05), vertexColor.rgb, fill);
    rgb = mix(vertexColor.rgb, rgb, outline);
    float a = max(max(outline * 0.9, fill), glow);
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    vec4 color = vec4(rgb, a * vertexColor.a * (1.0 - fog)) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
