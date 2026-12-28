#version 330

// A soft glow around an SDF shape in the world: fades out over the whole padding of the atlas.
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
    float g = smoothstep(0.0, 0.62, d);
    g *= g;
    float fog = total_fog_value(sphericalVertexDistance, cylindricalVertexDistance,
            FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd);
    vec4 color = vec4(vertexColor.rgb, g * vertexColor.a * (1.0 - fog)) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
