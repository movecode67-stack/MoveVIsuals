#version 330

// Lyrics in the world: a clean bright core with a soft glow of its own colour, no dark outline.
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
    float glow = smoothstep(0.05, 0.5, d);
    glow = glow * glow * 0.42;
    // the letters themselves are lighter than their glow
    vec3 rgb = mix(vertexColor.rgb, mix(vertexColor.rgb, vec3(1.0), 0.6), fill);
    float a = max(fill, glow) * vertexColor.a;
    vec4 color = vec4(rgb, a) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
