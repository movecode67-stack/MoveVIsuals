#version 330

// Move Visuals - Color Grading: sharpness, clarity (local contrast, the "HDR" look), saturation, vibrance, extra
// brightness, contrast, a colour tint, split toning (one colour in the shadows, another in the highlights), warmth and
// a vignette over the whole frame.
uniform sampler2D SceneSampler;

layout(std140) uniform WifiGrade {
    vec4 GradeA;   // x = saturation (1 = unchanged), y = brightness (0 = unchanged), z = contrast (1 = unchanged), w = vibrance
    vec4 GradeB;   // x = warmth (-1 .. 1), y = shadow lift, z = strength (0 .. 1), w = vignette (0 .. 1)
    vec4 GradeC;   // rgb = tint colour, a = tint strength (0 .. 1)
    vec4 GradeD;   // rgb = colour of the shadows (split toning), a = split toning strength (0 .. 1)
    vec4 GradeE;   // rgb = colour of the highlights (split toning), a = clarity (0 .. 1)
    vec4 GradeF;   // x = sharpness (0 .. 1), y = daylight palette (0 .. 1), zw = unused
};

in vec2 texCoord;
out vec4 fragColor;

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

// a coloured filter in front of the lens: the colour changes, the brightness stays where it was
vec3 tintBy(vec3 c, vec3 t, float k) {
    if (k <= 0.0) return c;
    float l = luma(c);
    vec3 tn = t / max(luma(t), 0.12);
    vec3 f = c * mix(vec3(1.0), tn, k);
    f *= l / max(luma(f), 1e-4);
    // a colour too strong to be that bright is made paler instead (same brightness, nothing burns out)
    float mx = max(max(f.r, f.g), f.b);
    if (mx > 1.0) f = mix(f, vec3(l), (mx - 1.0) / max(mx - l, 1e-4));
    return f;
}

void main() {
    vec3 src = texture(SceneSampler, texCoord).rgb;
    vec3 c = src;
    vec2 texel = 1.0 / vec2(textureSize(SceneSampler, 0));

    // sharpness: the difference to the four neighbours is added again (crisper edges and block textures)
    if (GradeF.x > 0.0) {
        vec3 n = texture(SceneSampler, texCoord + vec2(texel.x, 0.0)).rgb + texture(SceneSampler, texCoord - vec2(texel.x, 0.0)).rgb
                + texture(SceneSampler, texCoord + vec2(0.0, texel.y)).rgb + texture(SceneSampler, texCoord - vec2(0.0, texel.y)).rgb;
        c = max(c + (c - n * 0.25) * GradeF.x * 1.6, vec3(0.0));
    }
    // clarity: each pixel against the average brightness around it, the difference made bigger - mid tones get
    // depth and detail without the darks or the lights clipping
    if (GradeE.a > 0.0) {
        // two rings around the pixel, sized by the screen height (the same look at any resolution)
        float around = 0.0;
        vec2 aspect = vec2(texel.x / texel.y, 1.0);
        for (int i = 0; i < 8; i++) {
            float an = float(i) * 0.785398 + 0.39;
            vec2 o = vec2(cos(an), sin(an)) * aspect;
            around += luma(texture(SceneSampler, texCoord + o * 0.006).rgb) + luma(texture(SceneSampler, texCoord + o * 0.015).rgb);
        }
        around /= 16.0;
        float lc = luma(c);
        // big steps (a bright cloud against the sky) are boosted less than fine detail, so no dark halos appear
        float d = lc - around;
        d = d / (1.0 + abs(d) * 6.0);
        float lifted = clamp(lc + d * GradeE.a * 3.0 * 4.0 * lc * (1.0 - lc), 0.0, 1.0);
        c *= lifted / max(lc, 1e-4);
    }

    // extra brightness: lifts the darks and the mid tones, the highlights never clip
    float b = GradeA.y;
    if (b >= 0.0) c = vec3(1.0) - pow(max(vec3(1.0) - c, vec3(0.0)), vec3(1.0 + b));
    else c *= 1.0 + b;
    // shadow lift: only the darkest parts get brighter
    c += GradeB.y * 0.18 * pow(max(vec3(1.0) - c, vec3(0.0)), vec3(4.0));

    // contrast around the mid grey
    c = (c - 0.5) * GradeA.z + 0.5;
    c = clamp(c, 0.0, 1.0);

    // saturation for everything, vibrance mostly for the dull colours (skin and sky stay natural)
    float l = luma(c);
    c = mix(vec3(l), c, GradeA.x);
    float sat = max(max(c.r, c.g), c.b) - min(min(c.r, c.g), c.b);
    c = mix(vec3(l), c, 1.0 + GradeA.w * (1.0 - sat) * 1.2);
    c = max(c, vec3(0.0));

    if (GradeF.y > 0.0) {
        // Keep the correction tied to the source hues so a saturation adjustment cannot shift the masks.
        float foliage = smoothstep(0.025, 0.18, src.g - src.r) * smoothstep(0.06, 0.26, src.g - src.b);
        foliage *= smoothstep(0.22, 0.43, src.g);
        float sky = smoothstep(0.04, 0.14, src.b - src.r) * smoothstep(0.52, 0.82, src.b);
        sky *= smoothstep(0.46, 0.73, src.g) * (1.0 - smoothstep(0.21, 0.38, src.b - src.g));
        float greenLift = 0.066 * (1.0 - 0.68 * smoothstep(0.68, 0.81, src.g));
        float redCut = 0.103 + 0.027 * (1.0 - smoothstep(0.64, 0.69, src.g));
        c += GradeF.y * (foliage * vec3(-redCut, greenLift, -0.198) + sky * vec3(-0.10, -0.017, 0.016));
        c = max(c, vec3(0.0));
    }

    // the tint over the whole picture
    c = tintBy(c, GradeC.rgb, GradeC.a);
    // split toning: the shadows take one colour, the highlights another
    if (GradeD.a > 0.0) {
        float lt = luma(c);
        float shadowW = 1.0 - smoothstep(0.05, 0.55, lt);
        float lightW = smoothstep(0.35, 0.95, lt);
        c = tintBy(c, GradeD.rgb, GradeD.a * shadowW);
        c = tintBy(c, GradeE.rgb, GradeD.a * lightW);
    }

    // warmth: towards orange or towards blue
    float w = GradeB.x;
    c *= vec3(1.0 + 0.12 * w, 1.0 + 0.02 * w, 1.0 - 0.14 * w);

    // vignette: darker towards the corners
    if (GradeB.w > 0.0) {
        vec2 d = (texCoord - 0.5) * vec2(1.25, 1.0);
        float v = smoothstep(0.45, 1.0, length(d) * 1.25);
        c *= 1.0 - GradeB.w * 0.8 * v * v;
    }

    c = clamp(c, 0.0, 1.0);
    fragColor = vec4(mix(src, c, GradeB.z), 1.0);
}
