#version 330

// Lyrics in the world without the glow: just the letters, with crisp edges.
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
    float w = max(fwidth(d) * 0.5, 1e-4);
    float fill = smoothstep(0.5 - w, 0.5 + w, d);
    vec3 rgb = mix(vertexColor.rgb, vec3(1.0), 0.35);
    vec4 color = vec4(rgb, fill * vertexColor.a) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
