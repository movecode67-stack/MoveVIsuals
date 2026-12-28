#version 330

// Lyrics in the world, only their letters: exactly the bright core of lyrics_world, without the soft glow around it.
// The lines shown through walls are drawn once more with it over Fog and Atmosphere, where they can be seen.
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>

uniform sampler2D Sampler0;

in float sphericalVertexDistance;
in float cylindricalVertexDistance;
in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

void main() {
    // the solid parts of the letters (their 3D sides, shadows) come with U + 2: their colour is used exactly as given
    bool solid = texCoord0.x > 1.5;
    vec2 uv = solid ? texCoord0 - vec2(2.0, 0.0) : texCoord0;
    float d = texture(Sampler0, uv).a;
    float w = max(fwidth(d) * 0.75, 1e-4);
    float fill = smoothstep(0.5 - w, 0.5 + w, d);
    vec3 rgb = solid ? vertexColor.rgb : mix(vertexColor.rgb, mix(vertexColor.rgb, vec3(1.0), 0.6), fill);
    vec4 color = vec4(rgb, fill * vertexColor.a) * ColorModulator;
    if (color.a < 0.004) {
        discard;
    }
    fragColor = color;
}
