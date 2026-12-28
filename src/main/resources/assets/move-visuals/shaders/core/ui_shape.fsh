#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

in vec4 vertexColor;
in vec2 localPos;
flat in vec2 halfSize;
flat in float radius;
flat in int mode;
flat in float param;
flat in vec2 extra;

out vec4 fragColor;

const float TAU = 6.28318530718;

#moj_import <move-visuals:menu_backdrop.glsl>

float sdRoundBox(vec2 p, vec2 b, float r) {
    vec2 q = abs(p) - b + vec2(r);
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float cover(float d) {
    float aa = max(fwidth(d), 1e-4);
    return clamp(0.5 - d / aa, 0.0, 1.0);
}

void main() {
    if (mode == 6) {
        vec3 clockBytes = floor(vertexColor.rgb * 255.0 + 0.5);
        float seconds = dot(clockBytes, vec3(65536.0, 256.0, 1.0)) * 0.001;
        vec2 uv = localPos / max(halfSize, vec2(0.0625));
        float aspect = clamp(halfSize.x / max(halfSize.y, 1.0), 0.55, 3.0);
        vec2 p = vec2(uv.x * aspect, -uv.y);
        int palette = int(param * 8.0 + 0.5);
        int style = palette / 512;
        // Style 7 reserves the low byte for the first-run illustration.
        if (style == 7) {
            vec3 art = profileLandscape(p, palette & 255, seconds);
            fragColor = vec4(art, cover(sdRoundBox(localPos, halfSize, 8.0)) * vertexColor.a) * ColorModulator;
            return;
        }
        vec3 light = menuBackdrop(style, p, uv, seconds);
        if (style == 0) {
            bool rainbow = (palette & 256) != 0;
            float hue = rainbow ? fract(seconds * 0.092 + p.x * 0.113 + p.y * 0.075) : extra.x * 0.5 + 0.5;
            float saturation = rainbow ? 0.79 : clamp(extra.y * 0.5 + 0.5, 0.0, 1.0);
            float brightness = rainbow ? 1.0 : float(palette & 255) / 255.0;
            vec3 rgb = clamp(abs(fract(hue + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
            float filament = max(light.r, max(light.g, light.b));
            vec3 ink = mix(vec3(1.0), rgb, saturation * (1.0 - 0.24 * smoothstep(0.22, 0.78, filament)));
            light = ink * brightness * filament;
        }
        fragColor = vec4(light * (1.0 - radius * 0.01), vertexColor.a) * ColorModulator;
        return;
    }
    float alpha;
    if (mode == 4) {
        // arc: radius = ring radius, param = thickness, extra.x = start (half turns), extra.y = sweep (turns)
        float r = length(localPos);
        float half_t = param * 0.5;
        float ringD = abs(r - radius) - half_t;
        float sweep = clamp(extra.y, 0.0, 1.0);
        if (sweep >= 0.995) {
            alpha = cover(ringD);
        } else {
            float start = extra.x * 0.5;
            float ang = atan(localPos.y, localPos.x) / TAU;
            float rel = fract(ang - start + 2.0);
            float a0 = start * TAU;
            float a1 = (start + sweep) * TAU;
            vec2 c0 = vec2(cos(a0), sin(a0)) * radius;
            vec2 c1 = vec2(cos(a1), sin(a1)) * radius;
            float capD = min(length(localPos - c0), length(localPos - c1)) - half_t;
            float d = rel <= sweep ? min(ringD, capD) : capD;
            alpha = cover(d);
        }
    } else {
        float d = sdRoundBox(localPos, halfSize, min(radius, min(halfSize.x, halfSize.y)));
        if (mode == 0) {
            alpha = cover(d);
        } else if (mode == 1) {
            alpha = cover(d) - cover(d + param);
        } else if (mode == 2) {
            // soft shadow / glow, param = blur radius
            float s = max(param, 0.5);
            alpha = 0.5 - 0.5 * tanh(d / (s * 0.42));
        } else if (mode == 5) {
            // shine: a soft slanted band of light inside the box. param = where its middle is (0..512 -> -2..2 across
            // the box, -1 = left end, 1 = right end), extra.x = its half width, extra.y = its slant
            float slant = clamp(extra.y, 0.0, 1.0);
            float span = max(halfSize.x + halfSize.y * slant, 1e-3);
            float u = (localPos.x + localPos.y * slant) / span;
            float t = (u - (param / 128.0 - 2.0)) / max(extra.x, 0.005);
            alpha = cover(d) * exp(-t * t);
        } else {
            // inner glow along the edge, param = glow width
            float s = max(param, 0.5);
            alpha = cover(d) * clamp(1.0 + d / s, 0.0, 1.0);
            alpha *= alpha;
        }
    }
    vec4 color = vec4(vertexColor.rgb, vertexColor.a * alpha);
    if (color.a <= 0.002) {
        discard;
    }
    fragColor = color * ColorModulator;
}
