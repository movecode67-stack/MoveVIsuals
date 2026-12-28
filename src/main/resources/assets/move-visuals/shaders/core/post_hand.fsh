#version 330

// Hand Shader: one pass over the finished frame, right after the first-person hand. The game's depth buffer holds
// only the hand and its item at this point, so it is both the mask and a source of surface normals.
//   0 Glow       a soft halo around the hand and a bright inner edge
//   1 Glass      the world seen through the hand, bent and split at its faces, with a moving shine
//   2 Hologram   see-through light: scan lines, a sweeping band, colour fringes and rare glitches
//   3 Galaxy     drifting nebula and twinkling stars inside, a faint halo outside
//   4 Fire       flames rising off the hand, glowing cracks like embers inside
//   5 Rainbow    colours flowing over the hand and a rainbow halo around it

uniform sampler2D SceneSampler;   // the frame with the hand
uniform sampler2D DepthSampler;   // the hand's depth (1.0 where there is no hand)
uniform sampler2D BackSampler;    // the frame right before the hand (Glass, Hologram)

layout(std140) uniform WifiHand {
    vec4 Tint;     // rgb: colour, a: intensity
    vec4 Size;     // xy: one pixel in uv, z: pixel scale (height / 720), w: aspect (width / height)
    vec4 Params;   // x: animation time (s, times speed), y: style, z: halo radius (px), w: clarity
    vec4 Extra;    // x: 1 when BackSampler holds the picture before the hand, y: real time (s)
};

in vec2 texCoord;
out vec4 fragColor;

const float NEAR = 0.05;           // near plane of the hand's projection
const float TAN_HALF_FOV = 0.70;   // the hand is drawn with a 70 degree field of view
const float TAU = 6.2831853;

// ------------------------------------------------------------------------------------------------- helpers

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec2 hash22(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.xx + p3.yz) * p3.zy);
}

float noise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    mat2 m = mat2(1.6, 1.2, -1.2, 1.6);
    for (int i = 0; i < 5; ++i) {
        v += a * noise(p);
        p = m * p;
        a *= 0.5;
    }
    return v;
}

// Interleaved gradient noise: a per-pixel rotation that turns ring banding into fine, even grain.
float ign(vec2 px) {
    return fract(52.9829189 * fract(dot(px, vec2(0.06711056, 0.00583715))));
}

float luma(vec3 c) {
    return dot(c, vec3(0.2126, 0.7152, 0.0722));
}

// Screen-blend light onto a colour: bright areas stay below white, dark ones take the light fully.
vec3 addLight(vec3 base, vec3 light) {
    return 1.0 - (1.0 - base) * exp(-light);
}

// Fire colours: 0 dark red, then orange and yellow, 1 nearly white.
vec3 fireRamp(float x) {
    x = clamp(x, 0.0, 1.0);
    vec3 c = mix(vec3(0.35, 0.02, 0.0), vec3(1.0, 0.28, 0.02), smoothstep(0.0, 0.4, x));
    c = mix(c, vec3(1.0, 0.72, 0.12), smoothstep(0.35, 0.75, x));
    return mix(c, vec3(1.0, 0.97, 0.85), smoothstep(0.75, 1.0, x));
}

// A saturated rainbow colour for a hue in [0, 1).
vec3 spectrum(float hue) {
    return clamp(abs(fract(hue + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
}

// ------------------------------------------------------------------------------------------------- the hand

bool inside(vec2 uv) {
    return all(greaterThanEqual(uv, vec2(0.0))) && all(lessThanEqual(uv, vec2(1.0)))
            && texture(DepthSampler, uv).r < 0.99999;
}

float handAt(vec2 uv) {
    return inside(uv) ? 1.0 : 0.0;
}

// Distance from the eye in view units, or -1 outside the hand.
float viewDepth(vec2 uv) {
    if (any(lessThan(uv, vec2(0.0))) || any(greaterThan(uv, vec2(1.0)))) return -1.0;
    float d = texture(DepthSampler, uv).r;
    return d < 0.99999 ? NEAR / max(1.0 - d, 1.0e-6) : -1.0;
}

// The slope between two neighbours, ignoring one that lies on another surface (the item in front of the arm).
float slopeOf(float c, float minus, float plus, out float jump) {
    bool m = minus > 0.0 && abs(minus - c) < c * 0.06;
    bool p = plus > 0.0 && abs(plus - c) < c * 0.06;
    jump = ((minus > 0.0 && !m) || (plus > 0.0 && !p)) ? 1.0 : 0.0;
    if (m && p) return (plus - minus) * 0.5;
    if (p) return plus - c;
    if (m) return c - minus;
    return 0.0;
}

// Surface normal of the hand from its depth (view space, +z towards the eye). seam: 1 on edges between surfaces.
vec3 handNormal(vec2 uv, float c, out float seam) {
    vec2 px = Size.xy * max(1.0, Size.z);
    float jx, jy;
    float dx = slopeOf(c, viewDepth(uv - vec2(px.x, 0.0)), viewDepth(uv + vec2(px.x, 0.0)), jx);
    float dy = slopeOf(c, viewDepth(uv - vec2(0.0, px.y)), viewDepth(uv + vec2(0.0, px.y)), jy);
    seam = max(jx, jy);
    float unit = c * 2.0 * TAN_HALF_FOV * px.y;   // view units covered by the step at this distance
    vec2 slope = clamp(vec2(dx, dy) / max(unit, 1.0e-6), vec2(-3.0), vec2(3.0));
    return normalize(vec3(-slope, 1.0));
}

// Distance in pixels from uv to the nearest pixel of the hand, searched outwards up to maxR (maxR + 1: none).
// Each ring is turned and pushed out a little per pixel, so the steps between rings melt into fine grain.
float handDistance(vec2 uv, float maxR) {
    float spin = ign(gl_FragCoord.xy) * TAU;
    float jitter = ign(gl_FragCoord.yx + 7.0);
    for (int ring = 0; ring < 14; ++ring) {
        float r = maxR * (float(ring) + jitter) / 14.0;
        int dirs = 8 + ring * 2;
        for (int i = 0; i < 36; ++i) {
            if (i >= dirs) break;
            float a = spin + float(i) * (TAU / float(dirs)) + float(ring) * 0.37;
            if (inside(uv + vec2(cos(a), sin(a)) * r * Size.xy)) return r;
        }
    }
    return maxR + 1.0;
}

// A thin edge: 1 on the hand's outline, fading inwards within r pixels.
float innerEdge(vec2 uv, float r) {
    float spin = ign(gl_FragCoord.xy + 17.0) * TAU;
    float out_ = 0.0;
    for (int i = 0; i < 8; ++i) {
        float a = spin + float(i) * (TAU / 8.0);
        out_ += 1.0 - handAt(uv + vec2(cos(a), sin(a)) * r * Size.xy);
    }
    return clamp(out_ / 8.0 * 2.2, 0.0, 1.0);
}

// Quick test: is there any hand within r pixels? Most of the screen stops here.
bool nearHand(vec2 uv, float r) {
    for (int i = 0; i < 12; ++i) {
        float a = float(i) * (TAU / 12.0);
        if (inside(uv + vec2(cos(a), sin(a)) * r * Size.xy)) return true;
        if (inside(uv + vec2(cos(a), sin(a)) * r * 0.5 * Size.xy)) return true;
    }
    return false;
}

vec3 backdrop(vec2 uv) {
    return Extra.x > 0.5 ? texture(BackSampler, uv).rgb : texture(SceneSampler, uv).rgb * 0.35;
}

// ------------------------------------------------------------------------------------------------- styles

vec3 glow(vec3 scene, bool hand, float edge, float dist, float reach) {
    float I = Tint.a;
    float breathe = 0.93 + 0.07 * sin(Extra.y * 1.6);
    vec3 tint = Tint.rgb;
    vec3 hot = mix(tint, vec3(1.0), 0.6);
    if (hand) {
        // a bright line along the outline, a wash of the colour, and the light parts of the texture glowing
        vec3 light = hot * edge * 0.9 + tint * (0.12 + 0.35 * pow(luma(scene), 2.0));
        return addLight(scene, light * I * breathe);
    }
    float x = clamp(dist / reach, 0.0, 1.0);
    float soft = exp(-x * x * 3.2) * (1.0 - x * x);             // the wide halo, gone at the reach
    float core = exp(-dist / (1.6 * max(1.0, Size.z)));          // a hot rim right at the outline
    vec3 light = tint * soft * 2.1 + hot * core * 1.1;
    return addLight(scene, light * I * breathe);
}

vec3 glass(vec3 scene, vec2 uv, vec3 n, float seam, float edge) {
    float I = Tint.a, t = Params.x, clarity = Params.w;
    vec3 tint = Tint.rgb;
    // refraction: the world behind, shifted by the face's tilt and split into its colours at the edges
    vec2 bend = n.xy * vec2(1.0 / Size.w, 1.0) * (0.045 + 0.025 * I);
    vec2 frost = Size.xy * 1.2 * Size.z;
    vec3 seen;
    seen.r = backdrop(uv - bend * 1.00).r;
    seen.g = backdrop(uv - bend * 1.10).g;
    seen.b = backdrop(uv - bend * 1.22).b;
    seen = seen * 0.6 + 0.1 * (backdrop(uv - bend + vec2(frost.x, 0.0)) + backdrop(uv - bend - vec2(frost.x, 0.0))
            + backdrop(uv - bend + vec2(0.0, frost.y)) + backdrop(uv - bend - vec2(0.0, frost.y)));
    vec3 body = seen * mix(vec3(1.0), tint, 0.28) * 1.04;
    // the hand and the item stay readable: their own picture shows faintly, their texture as relief
    float keep = 0.06 + (1.0 - clarity) * 0.8;
    body = mix(body, scene, keep) + (luma(scene) - 0.45) * 0.12;

    float facing = clamp(n.z, 0.0, 1.0);
    float fresnel = pow(1.0 - facing, 2.2);
    vec3 L = normalize(vec3(-0.45, 0.62, 0.64));
    float spec = pow(max(dot(reflect(-L, n), vec3(0.0, 0.0, 1.0)), 0.0), 48.0);
    // a band of light that slides diagonally over the glass every few seconds
    vec2 sp = vec2(uv.x * Size.w, uv.y);
    float pos = fract(t * 0.14) * 3.4 - 1.2;
    float d = (sp.x * 0.62 + sp.y * 0.78) - pos;
    float sweep = exp(-d * d * 220.0) * 0.9 + exp(-(d - 0.06) * (d - 0.06) * 900.0) * 0.5;

    vec3 rim = mix(tint, vec3(1.0), 0.7);
    // a thin-film shimmer at grazing angles, like the edge of real glass
    vec3 film = 0.5 + 0.5 * cos(TAU * (fresnel * 1.3 + sp.x * 0.35 + vec3(0.0, 0.33, 0.67)));
    vec3 light = rim * (fresnel * 0.75 + edge * 1.0 + seam * 0.3) + film * fresnel * 0.45
            + vec3(1.0) * (spec * 1.5 + sweep * (0.4 + 0.6 * fresnel));
    return addLight(body, light * I);
}

vec3 hologram(vec3 scene, vec2 uv, vec3 n, float seam, float edge) {
    float I = Tint.a, t = Params.x, clarity = Params.w;
    vec3 tint = Tint.rgb;
    // rare glitches: a few rows slide sideways for a moment
    float burst = step(0.9, hash12(vec2(floor(t * 6.0), 3.7)));
    float row = floor(uv.y * 48.0);
    float slide = (hash12(vec2(row, floor(t * 24.0))) - 0.5) * 0.03 * burst * step(0.55, hash12(vec2(row, 9.1)));
    vec2 at = uv + vec2(slide, 0.0);
    vec2 fringe = vec2(Size.x * 2.5 * Size.z, 0.0);
    float lr = luma(texture(SceneSampler, at + fringe).rgb) * handAt(at + fringe);
    float lg = luma(texture(SceneSampler, at).rgb) * handAt(at);
    float lb = luma(texture(SceneSampler, at - fringe).rgb) * handAt(at - fringe);
    vec3 lum = vec3(lr, lg, lb);

    float scan = 0.7 + 0.3 * sin(gl_FragCoord.y * 3.14159 / (1.6 * max(1.0, Size.z)));
    float band = exp(-pow((fract(uv.y * 0.9 - t * 0.35) - 0.5) * 7.0, 2.0));
    float flicker = 0.9 + 0.1 * noise(vec2(t * 14.0, 1.3));
    float fresnel = pow(1.0 - clamp(n.z, 0.0, 1.0), 1.8);

    vec3 holo = tint * (0.08 + lum * 1.45) + vec3(1.0) * pow(lum, vec3(3.0)) * 0.3;
    holo = holo * scan * flicker + tint * band * 0.6;
    holo += mix(tint, vec3(1.0), 0.3) * (edge * 1.25 + fresnel * 0.8 + seam * 0.35);
    vec3 behind = backdrop(uv) * mix(0.1, 0.62, clarity);
    return behind + holo * I * mix(1.0, 0.75, clarity);
}

vec3 galaxy(vec3 scene, vec2 uv, vec3 n, float seam, float edge) {
    float I = Tint.a, t = Params.x;
    vec3 tint = Tint.rgb;
    vec2 sp = vec2(uv.x * Size.w, uv.y);
    // the sky moves a little with the surface's tilt, so faces of the item read as separate panes
    vec2 p = sp * 3.0 + n.xy * 0.22 + vec2(t * 0.025, t * 0.012);
    float a = fbm(p * 1.2 + vec2(0.0, t * 0.03));
    float b = fbm(p * 2.6 - vec2(t * 0.02, 0.0) + a * 1.7);
    vec3 deep = vec3(0.015, 0.02, 0.07);
    vec3 nebula = mix(deep, vec3(0.20, 0.06, 0.36), smoothstep(0.32, 0.78, a));
    nebula += tint * pow(b, 3.0) * 1.6;
    nebula += vec3(0.95, 0.32, 0.62) * pow(a * b, 2.2) * 1.1;

    vec3 stars = vec3(0.0);
    for (int layer = 0; layer < 3; ++layer) {
        float scale = 22.0 + float(layer) * 26.0;
        vec2 q = (sp + n.xy * 0.03 * float(layer + 1)) * scale + vec2(t * 0.15 * float(layer + 1), 0.0);
        vec2 cell = floor(q), f = fract(q);
        float pick = hash12(cell + float(layer) * 31.0);
        if (pick > 0.86) {
            vec2 pos = 0.2 + 0.6 * hash22(cell + 11.0);
            float px = length(f - pos) * 720.0 * Size.z / scale;   // distance in screen pixels
            float size = (0.7 + 0.5 * float(2 - layer) + 0.6 * hash12(cell + 2.0)) * Size.z;
            float twinkle = 0.55 + 0.45 * sin(t * (2.0 + pick * 4.0) + pick * 40.0);
            float core = exp(-px * px / (size * size)) + 0.25 * exp(-px * px / (9.0 * size * size));
            vec3 hue = mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.9, 0.8), hash12(cell + 5.0));
            stars += hue * core * twinkle * (0.6 + float(layer) * 0.35);
        }
    }

    float shade = 0.55 + 0.75 * luma(scene);   // the texture of the hand and the item still shows
    vec3 space = nebula * shade + stars;
    space = mix(space, scene, 0.08);
    float fresnel = pow(1.0 - clamp(n.z, 0.0, 1.0), 2.0);
    vec3 rim = mix(tint, vec3(0.85, 0.6, 1.0), 0.35);
    return addLight(space, rim * (edge * 0.9 + fresnel * 0.6 + seam * 0.25) * I);
}

// Flames outside the hand: tongues of fire that rise and flicker. dist: to the hand, lift: to the hand seen from a
// little higher up (flames lean upwards), reach: their full height.
vec3 flames(vec3 scene, vec2 uv, float dist, float lift, float reach) {
    float t = Params.x;
    vec2 sp = vec2(uv.x * Size.w, uv.y);
    float d = min(dist, lift);
    // fine rising noise, stretched upwards: where it is strong the fire reaches far, so it breaks into tongues
    float n = fbm(vec2(sp.x * 26.0, sp.y * 11.0 - t * 3.0));
    float m = noise(vec2(sp.x * 60.0, sp.y * 24.0 - t * 5.0));
    float x = d / reach;
    float tall = smoothstep(0.32, 0.68, n);              // 1: a tongue reaches all the way, 0: hardly leaves the edge
    float f = (1.0 - x) - (1.0 - tall) * 0.88 + (m - 0.5) * 0.1;
    if (f <= 0.0) return scene;
    float heat = clamp(f * 2.2, 0.0, 1.0);
    vec3 fire = fireRamp(heat * 0.86);
    float alpha = smoothstep(0.0, 0.18, f);
    return addLight(scene, fire * alpha * 2.0 * Tint.a);
}

vec3 fire(vec3 scene, vec2 uv, vec3 n, float seam, float edge) {
    float t = Params.x, I = Tint.a;
    vec2 sp = vec2(uv.x * Size.w, uv.y);
    // the hand smoulders: its own picture darkened, with glowing cracks that slowly move
    vec3 charred = scene * vec3(0.42, 0.3, 0.26);
    vec2 q = sp * 7.0 + n.xy * 0.4 + vec2(0.0, -t * 0.25);
    float ridge = 1.0 - abs(fbm(q) * 2.0 - 1.0);
    float cracks = pow(ridge, 10.0);
    float pulse = 0.75 + 0.25 * sin(t * 3.0 + fbm(q * 0.5) * 6.0);
    float glow = cracks * pulse + edge * 0.9 + pow(1.0 - clamp(n.z, 0.0, 1.0), 2.0) * 0.4 + seam * 0.2;
    // brighter near the bottom of the screen, where the hand is held over the heat
    glow += (1.0 - smoothstep(0.0, 0.6, uv.y)) * 0.12;
    return addLight(charred, fireRamp(0.3 + glow * 0.55) * glow * 0.95 * I);
}

vec3 rainbow(vec3 scene, vec2 uv, vec3 n, float seam, float edge) {
    float t = Params.x, I = Tint.a;
    vec2 sp = vec2(uv.x * Size.w, uv.y);
    // colours flow diagonally over the hand, bent a little by its faces
    float hue = fract(sp.x * 1.5 + sp.y * 1.0 - t * 0.3 + n.x * 0.08 + fbm(sp * 3.0 + t * 0.1) * 0.12);
    vec3 col = spectrum(hue);
    float l = luma(scene);
    vec3 body = col * (0.3 + 0.95 * l);                 // the texture still reads through the colours
    body = mix(scene, body, clamp(0.55 + 0.35 * I, 0.0, 1.0));
    float fresnel = pow(1.0 - clamp(n.z, 0.0, 1.0), 2.0);
    // a soft white shine that runs along with the colours
    float shine = exp(-pow((fract(sp.x * 0.7 - sp.y * 0.45 - t * 0.3) - 0.5) * 9.0, 2.0)) * 0.35;
    vec3 rim = spectrum(fract(hue + 0.33));
    return addLight(body, (rim * (edge * 1.1 + fresnel * 0.6 + seam * 0.25) + vec3(1.0) * shine) * I);
}

// ------------------------------------------------------------------------------------------------- main

void main() {
    vec4 frame = texture(SceneSampler, texCoord);
    vec3 scene = frame.rgb;
    int style = int(Params.y + 0.5);
    float radius = max(Params.z, 1.0);
    bool hand = inside(texCoord);
    // Glow, Galaxy: a halo outside the hand. Glass, Hologram: a narrow one.
    float reach = (style == 0) ? radius * 3.2 : (style == 3 ? radius * 2.4 : (style == 2 ? radius * 1.6 : radius));
    if (style == 4) reach = radius * 6.0;      // flames
    if (style == 5) reach = radius * 3.0;      // rainbow halo
    // flames lean up: a pixel also looks for the hand a little below itself
    vec2 below = vec2(0.0, reach * 0.55) * Size.xy;
    bool close = nearHand(texCoord, reach) || (style == 4 && nearHand(texCoord - below, reach));
    if (!hand && !close) {
        fragColor = vec4(scene, frame.a);
        return;
    }

    if (!hand && style == 4) {
        float dist = handDistance(texCoord, reach);
        float lift = handDistance(texCoord - below, reach) + reach * 0.12;
        fragColor = vec4(flames(scene, texCoord, dist, lift, reach), frame.a);
        return;
    }

    if (!hand) {
        float dist = handDistance(texCoord, reach);
        if (dist > reach) {
            fragColor = vec4(scene, frame.a);
            return;
        }
        if (style == 0) {
            fragColor = vec4(glow(scene, false, 0.0, dist, reach), frame.a);
            return;
        }
        float x = dist / reach;
        float soft = exp(-x * x * 4.0) * (1.0 - x);
        float core = exp(-dist / (1.2 * max(1.0, Size.z)));
        vec3 tint = Tint.rgb;
        vec3 light;
        if (style == 1) light = mix(tint, vec3(1.0), 0.75) * (core * 0.35 + soft * 0.12);           // glass
        else if (style == 2) light = tint * (soft * 0.55 + core * 0.6);                              // hologram
        else if (style == 5) {                                                                       // rainbow
            vec2 sp = vec2(texCoord.x * Size.w, texCoord.y);
            vec3 hue = spectrum(fract(sp.x * 1.5 + sp.y * 1.0 - Params.x * 0.3));
            light = hue * (soft * 1.6 + core * 0.9);
        }
        else light = mix(tint, vec3(0.62, 0.32, 1.0), 0.45) * (soft * 0.85 + core * 0.45);        // galaxy
        fragColor = vec4(addLight(scene, light * Tint.a), frame.a);
        return;
    }

    float c = viewDepth(texCoord);
    float seam;
    vec3 n = handNormal(texCoord, c, seam);
    float edge = innerEdge(texCoord, max(1.5, radius * 0.28));

    vec3 color;
    if (style == 1) color = glass(scene, texCoord, n, seam, edge);
    else if (style == 2) color = hologram(scene, texCoord, n, seam, edge);
    else if (style == 3) color = galaxy(scene, texCoord, n, seam, edge);
    else if (style == 4) color = fire(scene, texCoord, n, seam, edge);
    else if (style == 5) color = rainbow(scene, texCoord, n, seam, edge);
    else color = glow(scene, true, edge, 0.0, reach);
    fragColor = vec4(color, frame.a);
}
