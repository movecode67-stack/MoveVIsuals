#version 330

// Move Visuals - sky probe (generated from sky.fsh, do not edit by hand).
// Renders the current custom sky into a small equirectangular texture that the wet floor reflects.
uniform sampler2D Sampler0;

layout(std140) uniform WifiFx {
    mat4 ProjMat;
    mat4 InvProjMat;
    mat4 ViewMat;
    mat4 InvViewMat;
    vec4 CameraPos;   // xyz = camera position (x / z wrapped), w = time in seconds
    vec4 Screen;      // xy = size in pixels, zw = 1 / size
    vec4 WetA;        // x = wetness, y = puddles, z = gloss, w = rain
    vec4 WetB;        // x = ripple strength, y = max distance, z = march steps, w = unused
    vec4 SkyColor;    // rgb = colour reflected where rays leave the screen, a = sun visibility
    vec4 SunDir;      // xyz = sun direction (world), w = moon visibility
    vec4 GlowA;       // rgb = edge colour, a = intensity
    vec4 GlowB;       // x = width (px), y = darken, z = hand fill, w = hand on
    vec4 GlowC;       // rgb = hand colour, a = world edges on
    vec4 GlowD;       // x = style (0 outline, 1 marble, 2 circuit), y = pattern scale, z = pattern speed, w = pattern strength
    vec4 FogA;        // rgb = fog colour, a = distance density per block
    vec4 FogB;        // x = start distance, y = mist base height (world y), z = mist falloff height, w = mist density per block
    vec4 FogC;        // x = wisps, y = wind speed, z = sun glow, w = render distance edge (0 = vanilla fog kept)
    vec4 FogD;        // x = sky amount, y = overall strength (0 = off), z = soft particle range, w = unused
    vec4 WetC;        // x = mirror (0 = puddles .. 1 = full mirror), y = reflect entities, z = terrain depth valid, w = reflection strength
    vec4 SkyProbe;    // x = 1 when the probe texture holds the custom sky, y = sky preset, z = its light, w = unused
    vec4 SkyTint;     // rgb = sky tint (CustomSky.tintRgb), a = rain
    vec4 AuraA;       // rgb = aura colour, a = intensity
    vec4 AuraB;       // x = style, y = width, z = fill, w = speed
    vec4 AuraC;       // rgb = second aura colour, a = unused
    vec4 Ripples[8];  // xyz = position relative to the camera, w = age in seconds (< 0 = unused)
    vec4 BoxPos[16];  // entity boxes: xyz = centre relative to the camera, w = half width (0 = unused)
    vec4 BoxExt[16];  // x = half height, y = 1 when the aura applies to it
};

in vec2 texCoord;

vec3 dir;
vec2 params;
vec4 tint;
vec3 sunDir;
vec4 FogColor = vec4(0.0);
vec4 ColorModulator = vec4(1.0);

out vec4 fragColor;

// The program of one sky (SKY_PRESET) is built from that sky alone: what the others need is behind "#if SKY ..." lines,
// which tools/shaders/make_sky_guards.py writes (run it after changing a sky). -1: every sky in one program.
#ifdef SKY_PRESET
#define SKY SKY_PRESET
#else
#define SKY -1
#endif

#if SKY < 0 || SKY == 26 || SKY == 39 || SKY == 45
const float PI = 3.14159265;
#endif // SKY

#if SKY < 0 || SKY == 0 || SKY == 4 || SKY == 5 || SKY == 7 || SKY == 8 || SKY == 9 || SKY == 12 || SKY == 16 || SKY == 17 || SKY == 18 || SKY == 19 || SKY == 20 || SKY == 21 || SKY == 28 || SKY == 30 || SKY == 42 || SKY == 45 || SKY == 47
// x * x: pow(x, 2.0) is undefined for x < 0 in GLSL (some drivers give NaN there) and costs a log and an exp
float sq(float x) {
    return x * x;
}
#endif // SKY

#if SKY < 0 || SKY == 1 || SKY == 9 || SKY == 12 || SKY == 14 || SKY == 15 || SKY == 16 || SKY == 17 || SKY == 20 || SKY == 23 || SKY == 26 || SKY == 28 || SKY == 29 || SKY == 30 || SKY == 33 || SKY == 34 || SKY == 35 || SKY == 36 || SKY == 37 || SKY == 38 || SKY == 39 || SKY == 40 || SKY == 41 || SKY == 42 || SKY == 43 || SKY == 44 || SKY == 45 || SKY == 46 || SKY == 47 || SKY == 99
float hash13(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}
#endif // SKY

#if SKY < 0 || SKY == 0 || SKY == 1 || SKY == 4 || SKY == 5 || SKY == 6 || SKY == 7 || SKY == 8 || SKY == 9 || SKY == 12 || SKY == 13 || SKY == 14 || SKY == 15 || SKY == 16 || SKY == 17 || SKY == 20 || SKY == 21 || SKY == 22 || SKY == 23 || SKY == 24 || SKY == 25 || SKY == 27 || SKY == 28 || SKY == 29 || SKY == 30 || SKY == 32 || SKY == 33 || SKY == 37 || SKY == 39 || SKY == 40 || SKY == 41 || SKY == 42 || SKY == 43 || SKY == 44 || SKY == 45 || SKY == 46 || SKY == 47
vec3 hash33(vec3 p3) {
    p3 = fract(p3 * vec3(0.1031, 0.1030, 0.0973));
    p3 += dot(p3, p3.yxz + 33.33);
    return fract((p3.xxy + p3.yxx) * p3.zyx);
}
#endif // SKY

#if SKY < 0 || SKY == 0 || SKY == 3 || SKY == 4 || SKY == 5 || SKY == 6 || SKY == 7 || SKY == 8 || SKY == 9 || SKY == 14 || SKY == 17 || SKY == 20 || SKY == 28
// triplanar weights of a direction: sharp, so mostly one or two planes show
vec3 triWeights(vec3 d) {
    vec3 w = d * d;
    w *= w;
    return w / (w.x + w.y + w.z);
}

// triplanar noise lookup, seamless on the sphere (the weights are worked out once for all octaves)
vec4 triSample(vec3 d, vec3 w, float scale) {
    return texture(Sampler0, d.yz * scale) * w.x + texture(Sampler0, d.zx * scale + 0.31) * w.y
            + texture(Sampler0, d.xy * scale + 0.67) * w.z;
}
#endif // SKY

#if SKY < 0 || SKY == 0 || SKY == 6 || SKY == 14 || SKY == 20
float tri(vec3 d, float scale, int ch) {
    vec4 r = triSample(d, triWeights(d), scale);
    return ch == 0 ? r.r : (ch == 1 ? r.g : (ch == 2 ? r.b : r.a));
}
#endif // SKY

#if SKY < 0 || SKY == 0 || SKY == 3 || SKY == 4 || SKY == 5 || SKY == 7 || SKY == 8 || SKY == 9 || SKY == 17 || SKY == 28
float fbm(vec3 d, float scale) {
    vec3 w = triWeights(d);
    return triSample(d, w, scale).r * 0.5 + triSample(d, w, scale * 2.03).g * 0.28
            + triSample(d, w, scale * 4.1).b * 0.14 + triSample(d, w, scale * 8.3).a * 0.08;
}
#endif // SKY

#if SKY < 0 || SKY == 0 || SKY == 1 || SKY == 4 || SKY == 5 || SKY == 6 || SKY == 7 || SKY == 8 || SKY == 9 || SKY == 12 || SKY == 13 || SKY == 15 || SKY == 16 || SKY == 17 || SKY == 20 || SKY == 21 || SKY == 23 || SKY == 24 || SKY == 28 || SKY == 29 || SKY == 30 || SKY == 33 || SKY == 37 || SKY == 45 || SKY == 46
vec3 stars(vec3 d, float density, float time) {
    vec3 col = vec3(0.0);
    for (int layer = 0; layer < 3; layer++) {
        float sc = layer == 0 ? 60.0 : (layer == 1 ? 120.0 : 220.0);
        vec3 p = d * sc;
        vec3 cell = floor(p);
        vec3 h = hash33(cell + float(layer) * 41.0);
        float chance = density * (layer == 0 ? 0.035 : (layer == 1 ? 0.07 : 0.12));
        if (h.x < chance) {
            vec3 c = cell + 0.3 + 0.4 * hash33(cell + 7.7);
            float dist = length(p - c);
            float size = mix(0.07, 0.15, h.y);
            float twinkle = 0.6 + 0.4 * sin(time * (1.2 + 3.5 * h.z) + h.y * 40.0);
            float core = smoothstep(size, 0.0, dist);
            float halo = exp(-dist * dist * 22.0) * 0.25;
            vec3 tintc = mix(vec3(0.7, 0.82, 1.0), vec3(1.0, 0.86, 0.72), h.z);
            float bright = layer == 0 ? 1.6 : (layer == 1 ? 1.0 : 0.6);
            col += tintc * (core + halo) * twinkle * bright;
        }
    }
    return col;
}
#else // left out
#define stars(d, density, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 1 || SKY == 99
// ---------------------------------------------------------------- aurora
// The colours of an aurora from its hem (fi = 0) up into its tall glow (fi = 1), for each style:
// 0 classic (green, a pink hem, violet-red tops), 1 arctic, 2 crimson, 3 violet, 4 pastel, 5 rainbow, 6 fire,
// 7 white (coloured by the tint).
vec3 auroraPalette(int style, float fi, float x, float t) {
    vec3 lo, mid, hi;
    if (style == 1) { lo = vec3(0.1, 1.0, 0.6); mid = vec3(0.1, 0.85, 0.95); hi = vec3(0.2, 0.45, 1.0); }
    else if (style == 2) { lo = vec3(1.0, 0.18, 0.32); mid = vec3(0.95, 0.12, 0.5); hi = vec3(0.5, 0.1, 0.85); }
    else if (style == 3) { lo = vec3(0.6, 0.35, 1.0); mid = vec3(0.35, 0.45, 1.0); hi = vec3(0.95, 0.3, 0.9); }
    else if (style == 4) { lo = vec3(0.55, 1.0, 0.82); mid = vec3(0.62, 0.78, 1.0); hi = vec3(1.0, 0.62, 0.86); }
    else if (style == 5) {
        vec3 c = 0.5 + 0.5 * cos(6.2832 * (x * 0.018 + t * 0.03 + fi * 0.35 + vec3(0.0, 0.33, 0.67)));
        lo = c; mid = c; hi = c.gbr;
    }
    else if (style == 6) { lo = vec3(1.0, 0.8, 0.25); mid = vec3(1.0, 0.42, 0.1); hi = vec3(0.85, 0.1, 0.3); }
    else if (style == 7) { lo = vec3(1.0); mid = vec3(0.9); hi = vec3(0.75); }
    else { lo = vec3(0.12, 1.0, 0.5); mid = vec3(0.2, 0.95, 0.72); hi = vec3(0.75, 0.22, 0.95); }
    vec3 c = mix(lo, mid, smoothstep(0.08, 0.4, fi));
    c = mix(c, hi, smoothstep(0.42, 0.95, fi));
    // the classic aurora has a thin pink hem when it is strong
    if (style == 0) c = mix(c, vec3(1.0, 0.35, 0.7), (1.0 - smoothstep(0.0, 0.05, fi)) * 0.55);
    return c;
}

// Northern lights: three folded curtains of light hanging in the sky, each with a sharp bright hem and a tall
// glow above it, combed into fine vertical rays that shimmer, with waves of light running along them.
// prm: x = style / 8, y = speed / 4, z = how much of the sky they cover (0..1).
vec3 auroraEx(vec3 d, float time, float strength, vec3 prm) {
    if (d.y < 0.0) return vec3(0.0);
    int style = int(prm.x * 8.0 + 0.5);
    float speed = max(0.05, prm.y * 4.0);
    float cover = 0.45 + clamp(prm.z, 0.0, 1.0) * 1.4;
    float t = time * speed;
    vec3 acc = vec3(0.0);
    float dither = hash13(vec3(gl_FragCoord.xy, floor(time * 30.0)));
    const int N = 26;
    vec2 ground = d.xz / max(d.y, 0.035);
    float spread = 2.9 * cover;
    for (int i = 0; i < N; i++) {
        float fi = (float(i) + dither) / float(N);
        float h = 1.0 + fi * 1.7;
        vec2 p = ground * h;
        // the same for the three curtains of this layer
        float width = 0.26 + fi * 0.55;
        float invW2 = 1.0 / (width * width);
        // a curtain strays at most 1.85 (fold) + 2.5 (wander) from its line and lights nothing further than 2.45
        // widths from itself (e > 6 below). Past the outer lines this layer is dark here, and so is every later one:
        // |p.y| grows with fi faster than that reach whenever it can get past it.
        float reach = 2.45 * width + 4.35;
        if (abs(p.y) > spread + reach) break;
        // a sharp, bright hem at the bottom, then a long glow fading upwards
        float vertical = smoothstep(0.0, 0.06, fi) * (exp(-fi * 2.4) + 0.12 * (1.0 - fi));
        vec3 c = vec3(-1.0);
        for (int k = 0; k < 3; k++) {
            float fk = float(k);
            float line = p.y - (fk - 1.0) * spread;
            if (abs(line) > reach) continue;   // this curtain cannot reach this pixel
            // a folded ribbon across the sky that slowly sways and drifts
            float wander = (texture(Sampler0, vec2(p.x * 0.017 + fk * 0.31, t * 0.0012 + fk * 0.21)).r - 0.5) * 5.0;
            float fold = sin(p.x * 0.21 + t * 0.03 + fk * 2.1) * 1.4 + sin(p.x * 0.53 - t * 0.05 + fk) * 0.45;
            float dy = line - fold - wander;
            float e = dy * dy * invW2;
            if (e > 6.0) continue;   // this curtain is not near this pixel (its light here is under 1/1000)
            float band = exp(-e);
            // fine rays combed upwards, a little slanted, shimmering
            float rx = p.x + dy * 0.12;
            float r1 = texture(Sampler0, vec2(rx * 0.41 + t * 0.011 + fk * 0.37, 0.3 + fk * 0.2)).b;
            float r2 = 0.5 + 0.5 * sin(rx * 7.3 + sin(rx * 2.1 + t * 0.4) * 3.0 + t * 0.9);
            float rays = 0.16 + 0.84 * smoothstep(0.25, 0.85, r1) * (0.55 + 0.45 * r2);
            // waves of light running along the curtain, and a quick flicker
            float surge = 0.55 + 0.45 * sin(p.x * 0.35 - t * 0.9 + fk * 1.7);
            surge *= 0.8 + 0.2 * sin(t * 2.3 + p.x * 0.9 + fk * 3.0);
            if (c.r < 0.0) c = auroraPalette(style, fi, p.x, t);
            float w = k == 1 ? 0.26 : 0.16;
            acc += c * band * rays * surge * vertical * w;
        }
    }
    // a faint airglow low over the horizon
    acc += auroraPalette(style, 0.05, 0.0, t) * 0.05 * exp(-d.y * 8.0);
    return acc * strength * smoothstep(0.0, 0.1, d.y) * 1.3;
}
#else // left out
#define auroraEx(d, time, strength, prm) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 1
vec3 aurora(vec3 d, float time, float strength) {
    return auroraEx(d, time, strength, vec3(0.0, 0.25, 0.5));
}
#endif // SKY

#if SKY < 0 || SKY == 0
vec3 cosmos(vec3 d, float time) {
    vec3 base = mix(vec3(0.012, 0.01, 0.035), vec3(0.03, 0.02, 0.08), smoothstep(-0.3, 0.8, d.y));
    // milky band on a tilted great circle
    vec3 bandN = normalize(vec3(0.35, 0.6, 0.72));
    float band = exp(-sq(dot(d, bandN) / 0.22));
    float neb = fbm(d * 1.0 + vec3(time * 0.0007, 0.0, 0.0), 0.55);
    float neb2 = fbm(d.zyx, 0.9);
    vec3 nebCol = mix(vec3(0.35, 0.12, 0.6), vec3(0.08, 0.45, 0.75), neb2);
    nebCol = mix(nebCol, vec3(0.9, 0.35, 0.55), smoothstep(0.62, 0.8, neb) * 0.6);
    vec3 col = base + nebCol * pow(neb, 2.2) * (0.35 + 1.4 * band);
    col += vec3(0.9, 0.85, 1.0) * pow(band, 3.0) * pow(neb2, 3.0) * 0.6;
    col += stars(d, 1.0 + band * 2.5, time);
    // ringed planet
    vec3 P = normalize(vec3(0.62, 0.36, -0.7));
    vec3 T = normalize(cross(P, vec3(0.0, 1.0, 0.0)));
    vec3 B = cross(T, P);
    vec2 uv = vec2(dot(d, T), dot(d, B));
    float facing = dot(d, P);
    float R = 0.11;
    float tilt = 0.42;
    vec2 q = vec2(uv.x * cos(tilt) - uv.y * sin(tilt), uv.x * sin(tilt) + uv.y * cos(tilt));
    float ringR = length(vec2(q.x, q.y * 4.2));
    float ring = smoothstep(R * 1.35, R * 1.4, ringR) * (1.0 - smoothstep(R * 2.25, R * 2.3, ringR));
    ring *= 0.55 + 0.45 * sin(ringR * 260.0);
    float disc = 1.0 - smoothstep(R - 0.0015, R, length(uv));
    if (facing > 0.0) {
        bool front = q.y < 0.0;
        if (disc > 0.0) {
            vec3 nrm = normalize(vec3(uv / R, sqrt(max(0.0, 1.0 - dot(uv, uv) / (R * R)))));
            float light = clamp(dot(nrm, normalize(vec3(0.6, 0.5, 0.6))), 0.0, 1.0);
            float stripes = 0.5 + 0.5 * sin((uv.y / R) * 9.0 + tri(d, 6.0, 1) * 3.0);
            vec3 pc = mix(vec3(0.25, 0.18, 0.45), vec3(0.75, 0.55, 0.9), stripes) * (0.15 + 0.85 * light);
            col = mix(col, pc, disc);
            if (front) col = mix(col, vec3(0.85, 0.75, 1.0), ring * 0.65);
        } else {
            col += vec3(0.8, 0.7, 1.0) * ring * 0.55;
        }
        float atmo = smoothstep(R * 1.25, R, length(uv)) * (1.0 - disc);
        col += vec3(0.5, 0.4, 1.0) * atmo * 0.25;
    }
    // shooting stars
    float slot = floor(time / 4.0);
    vec3 r = hash33(vec3(slot, 3.1, 7.7));
    float tt = fract(time / 4.0) * 4.0;
    if (r.x > 0.35 && tt < 0.9) {
        vec3 a0 = normalize(vec3(r.y * 2.0 - 1.0, 0.45 + r.z * 0.4, r.x * 2.0 - 1.0));
        vec3 dirS = normalize(cross(a0, vec3(r.z - 0.5, 1.0, 0.3)));
        vec3 head = normalize(a0 + dirS * tt * 0.6);
        vec3 tail = normalize(a0 + dirS * max(0.0, tt * 0.6 - 0.18));
        vec3 seg = head - tail;
        float k = clamp(dot(d - tail, seg) / max(dot(seg, seg), 1e-6), 0.0, 1.0);
        float dist = length(d - (tail + seg * k));
        float s = smoothstep(0.003, 0.0, dist) * k * (1.0 - tt / 0.9);
        col += vec3(0.85, 0.9, 1.0) * s * 1.6;
    }
    return col;
}
#else // left out
#define cosmos(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 1
vec3 auroraNight(vec3 d, float time) {
    vec3 col = mix(vec3(0.01, 0.025, 0.05), vec3(0.02, 0.06, 0.12), smoothstep(-0.2, 0.9, d.y));
    col += stars(d, 0.9, time) * smoothstep(0.0, 0.2, d.y + 0.1);
    col += aurora(d, time, 1.0);
    return col;
}
#else // left out
#define auroraNight(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 2
vec3 sunset(vec3 d, float time, vec3 sun) {
    float y = d.y;
    vec3 top = vec3(0.16, 0.12, 0.38);
    vec3 mid = vec3(0.86, 0.38, 0.42);
    vec3 low = vec3(1.0, 0.66, 0.36);
    vec3 col = mix(low, mid, smoothstep(-0.05, 0.18, y));
    col = mix(col, top, smoothstep(0.15, 0.8, y));
    float sd = max(dot(d, normalize(sun)), 0.0);
    col += vec3(1.0, 0.62, 0.3) * pow(sd, 18.0) * 0.8 + vec3(1.0, 0.85, 0.6) * pow(sd, 400.0) * 2.0;
    vec2 cp = d.xz / max(y + 0.12, 0.05);
    float clouds = texture(Sampler0, cp * 0.035 + vec2(time * 0.0012, 0.0)).r * 0.65 + texture(Sampler0, cp * 0.09 + vec2(0.3, time * 0.0008)).g * 0.35;
    float cm = smoothstep(0.48, 0.72, clouds) * smoothstep(0.0, 0.12, y) * (1.0 - smoothstep(0.45, 0.85, y));
    vec3 cloudCol = mix(vec3(0.45, 0.22, 0.4), vec3(1.0, 0.6, 0.45), pow(sd, 3.0));
    col = mix(col, cloudCol, cm * 0.75);
    col = mix(col, vec3(0.25, 0.12, 0.2), smoothstep(0.0, -0.4, y));
    return col;
}
#else // left out
#define sunset(d, time, sun) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 3
vec3 dream(vec3 d, float time) {
    vec3 a = vec3(0.98, 0.76, 0.88);
    vec3 b = vec3(0.62, 0.75, 1.0);
    vec3 c = vec3(0.78, 0.66, 1.0);
    float n = fbm(d + vec3(time * 0.002, 0.0, 0.0), 0.4);
    vec3 col = mix(a, b, smoothstep(-0.1, 0.7, d.y + (n - 0.5) * 0.3));
    col = mix(col, c, smoothstep(0.6, 1.0, d.y));
    col += vec3(1.0) * pow(max(0.0, 1.0 - abs(d.y)), 12.0) * 0.15;
    return col;
}
#else // left out
#define dream(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 4
vec3 deepNight(vec3 d, float time) {
    vec3 col = mix(vec3(0.005, 0.008, 0.02), vec3(0.015, 0.025, 0.06), smoothstep(-0.2, 0.9, d.y));
    vec3 bandN = normalize(vec3(0.2, 0.75, -0.62));
    float band = exp(-sq(dot(d, bandN) / 0.16));
    float n = fbm(d * 1.3, 0.8);
    col += vec3(0.38, 0.42, 0.62) * band * (0.25 + pow(n, 1.8) * 1.6);
    col += vec3(0.8, 0.75, 0.9) * pow(band, 4.0) * pow(n, 3.0) * 0.8;
    col += stars(d, 1.4 + band * 3.0, time);
    return col;
}
#else // left out
#define deepNight(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- deep space (shared by the space skies)

#if SKY < 0 || SKY == 5 || SKY == 7 || SKY == 8 || SKY == 10 || SKY == 11 || SKY == 12 || SKY == 17 || SKY == 18 || SKY == 19 || SKY == 20 || SKY == 21 || SKY == 22 || SKY == 24 || SKY == 25 || SKY == 26 || SKY == 27 || SKY == 29 || SKY == 31 || SKY == 32 || SKY == 38 || SKY == 42 || SKY == 45 || SKY == 47
float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}
#endif // SKY

#if SKY < 0 || SKY == 5 || SKY == 7 || SKY == 10 || SKY == 11 || SKY == 12 || SKY == 17 || SKY == 18 || SKY == 19 || SKY == 20 || SKY == 21 || SKY == 22 || SKY == 24 || SKY == 25 || SKY == 27 || SKY == 29 || SKY == 31 || SKY == 32 || SKY == 38 || SKY == 42 || SKY == 45
float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y);
}
#endif // SKY

#if SKY < 0 || SKY == 5 || SKY == 7 || SKY == 9 || SKY == 17 || SKY == 28
vec3 spaceBackground(vec3 v, float time) {
    vec3 col = vec3(0.004, 0.005, 0.012);
    float cloud = smoothstep(0.38, 0.86, fbm(v, 0.9));
    if (cloud > 0.0) {
        vec3 neb = mix(vec3(0.16, 0.04, 0.24), vec3(0.03, 0.12, 0.28), fbm(v + 3.1, 2.2));
        col += neb * cloud * 0.5;
    }
    float band = exp(-sq(dot(v, normalize(vec3(0.3, 0.9, 0.3))) * 3.0));
    if (band > 0.001) col += vec3(0.18, 0.15, 0.22) * band * smoothstep(0.3, 0.8, fbm(v, 3.0)) * 0.55;
    col += stars(v, 1.6 + band * 2.2, time);
    return col;
}
#endif // SKY

// ---------------------------------------------------------------- black hole (gravitational lensing + accretion disk)

#if SKY < 0 || SKY == 5
vec3 diskColor(float t) {
    vec3 outer = vec3(0.95, 0.30, 0.06);
    vec3 mid = vec3(1.0, 0.64, 0.25);
    vec3 inner = vec3(1.0, 0.95, 0.84);
    return t < 0.5 ? mix(outer, mid, t * 2.0) : mix(mid, inner, t * 2.0 - 1.0);
}

vec3 blackHole(vec3 d, float time) {
    vec3 B = normalize(vec3(0.56, 0.30, -0.772));
    const float D = 15.0;          // distance to the hole, in Schwarzschild radii
    const float R_IN = 2.4;
    const float R_OUT = 10.5;
    vec3 P = B * D;
    vec3 Rt = normalize(cross(B, vec3(0.0, 1.0, 0.0)));
    vec3 Up = cross(Rt, B);
    vec3 N = normalize(Up * 0.975 - B * 0.22);   // disk almost edge-on, tilted toward the viewer
    vec3 ex = normalize(Rt - N * dot(Rt, N));
    vec3 ey = cross(N, ex);

    float cosA = clamp(dot(d, B), -1.0, 1.0);
    float ang = acos(cosA);
    if (ang > 0.86) {
        // weak field: background bent toward the hole (Einstein deflection 2 rs / b)
        float defl = min(2.0 / (D * sin(ang)), 0.35);
        vec3 k = normalize(cross(d, B));
        vec3 v = normalize(d * cos(defl) + cross(k, d) * sin(defl));
        return spaceBackground(v, time);
    }

    float tc = dot(P, d);
    vec3 pos = d * max(0.0, tc - 16.0);
    vec3 v = d;
    vec3 r = pos - P;
    vec3 hv = cross(r, v);
    float h2 = dot(hv, hv);
    vec3 col = vec3(0.0);
    float alpha = 0.0;
    float glow = 0.0;
    bool captured = false;
    float prevSide = dot(r, N);
    for (int i = 0; i < 180; i++) {
        float rl = length(r);
        if (rl < 1.0) { captured = true; break; }
        if (rl > 17.0 && dot(r, v) > 0.0) break;
        float dt = clamp(rl * 0.055, 0.01, 0.55);
        float rl2 = rl * rl;
        v += (-1.5 * h2 * r / (rl2 * rl2 * rl)) * dt;
        vec3 nr = r + v * dt;
        float side = dot(nr, N);
        if (side * prevSide < 0.0 && alpha < 0.995) {
            vec3 hit = mix(r, nr, prevSide / (prevSide - side));
            float rho = length(hit);
            if (rho > R_IN * 0.9 && rho < R_OUT) {
                float phi = atan(dot(hit, ey), dot(hit, ex));
                float swirl = phi + time * 2.2 / pow(rho, 1.5);
                float n = vnoise(vec2(rho * 3.5, 0.0) + vec2(cos(swirl), sin(swirl)) * 2.6);
                n = n * 0.6 + vnoise(vec2(rho * 9.0, 4.0) + vec2(cos(swirl * 2.0), sin(swirl * 2.0)) * 5.0) * 0.4;
                float temp = pow(clamp((R_OUT - rho) / (R_OUT - R_IN), 0.0, 1.0), 1.4);
                vec3 vel = normalize(cross(N, hit));
                float beam = max(1.0 + 0.8 * dot(vel, -normalize(v)), 0.12);
                float inten = (0.35 + 3.4 * temp * temp) * (0.45 + 0.9 * n) * beam * beam;
                float a = smoothstep(R_IN * 0.9, R_IN * 1.25, rho) * smoothstep(R_OUT, R_OUT * 0.68, rho);
                a = clamp(a * (0.45 + 0.5 * temp + 0.25 * n), 0.0, 1.0);
                col += (1.0 - alpha) * a * diskColor(temp) * inten;
                alpha += (1.0 - alpha) * a;
            }
        }
        if (rl < 3.2) glow += exp(-abs(rl - 1.5) * 7.0) * dt * 0.09;   // further out it adds nothing
        prevSide = side;
        r = nr;
    }
    vec3 bg = captured ? vec3(0.0) : spaceBackground(normalize(v), time);
    col += (1.0 - alpha) * bg;
    col += vec3(1.0, 0.72, 0.42) * glow * (1.0 - alpha * 0.6);
    return col;
}
#else // left out
#define blackHole(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- nebula (slowly flowing clouds)

#if SKY < 0 || SKY == 6 || SKY == 14 || SKY == 20
float softFbm(vec3 d, float scale) {
    return tri(d, scale, 0) * 0.62 + tri(d, scale * 2.03, 1) * 0.38;
}
#endif // SKY

#if SKY < 0 || SKY == 6
vec3 nebula(vec3 d, float time) {
    float t = time * 0.01;
    vec3 w = vec3(softFbm(d + vec3(t, 0.0, 0.0), 0.3), softFbm(d + vec3(0.0, t * 0.8, 3.1), 0.3), softFbm(d + vec3(5.2, 0.0, t * 0.6), 0.3));
    vec3 q = normalize(d + (w - 0.5) * 1.2);
    float n = softFbm(q, 0.4);
    float n2 = softFbm(normalize(d + (w.zxy - 0.5) * 1.5), 0.55);
    vec3 c = mix(vec3(0.42, 0.06, 0.52), vec3(0.03, 0.30, 0.62), smoothstep(0.38, 0.66, n2));
    c = mix(c, vec3(0.95, 0.36, 0.20), smoothstep(0.58, 0.8, n) * 0.55);
    float dens = smoothstep(0.34, 0.78, n);
    vec3 col = c * dens * 0.55;
    col += vec3(0.9, 0.7, 0.95) * pow(smoothstep(0.5, 0.85, n * n2 * 2.0), 4.0) * 0.35;
    if (dens > 0.0) col *= 1.0 - 0.5 * smoothstep(0.52, 0.78, softFbm(q + 7.0, 0.8)) * dens;
    col += stars(d, 1.8, time) * (1.0 - dens * 0.5);
    return col + vec3(0.006, 0.006, 0.016);
}
#else // left out
#define nebula(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- galaxy (a spiral galaxy rising over the horizon)

#if SKY < 0 || SKY == 7
vec3 galaxy(vec3 d, float time) {
    vec3 col = spaceBackground(d, time) * 0.8;
    vec3 G = normalize(vec3(-0.45, 0.38, -0.81));
    vec3 Nn = normalize(vec3(-0.2, 0.75, -0.62));
    float denom = dot(d, Nn);
    if (abs(denom) > 1e-4) {
        float tP = dot(G, Nn) / denom;
        if (tP > 0.0) {
            vec3 off = d * tP - G;
            vec3 ex = normalize(cross(Nn, vec3(0.0, 0.0, 1.0)));
            vec3 ey = cross(Nn, ex);
            vec2 uv = vec2(dot(off, ex), dot(off, ey)) / 1.25;
            float r = length(uv);
            float a = atan(uv.y, uv.x);
            float spiral = a * 2.0 + log(r + 0.03) * 4.2 - time * 0.035;
            float arms = pow(0.5 + 0.5 * cos(spiral), 2.5);
            float n = vnoise(uv * 14.0 + vec2(cos(spiral), sin(spiral)));
            float disc = exp(-r * 3.0) * smoothstep(1.15, 0.55, r);
            vec3 armCol = mix(vec3(0.45, 0.62, 1.0), vec3(1.0, 0.78, 0.58), exp(-r * 4.5));
            vec3 g = armCol * disc * (0.18 + 1.5 * arms * (0.55 + 0.7 * n));
            g *= 1.0 - 0.55 * pow(0.5 + 0.5 * cos(spiral + 0.8), 8.0) * disc * 2.0;
            g += vec3(1.0, 0.9, 0.75) * exp(-r * r * 55.0) * 2.2;
            col += g;
        }
    }
    return col;
}
#else // left out
#define galaxy(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- helpers for the animated presets

#if SKY < 0 || SKY == 9 || SKY == 12 || SKY == 14 || SKY == 15 || SKY == 16 || SKY == 17 || SKY == 20 || SKY == 23 || SKY == 28 || SKY == 29 || SKY == 30 || SKY == 33 || SKY == 34 || SKY == 35 || SKY == 36 || SKY == 37 || SKY == 38 || SKY == 39 || SKY == 40 || SKY == 41 || SKY == 42 || SKY == 43 || SKY == 44 || SKY == 45 || SKY == 46 || SKY == 47
float vnoise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash13(i), hash13(i + vec3(1.0, 0.0, 0.0)), f.x),
                   mix(hash13(i + vec3(0.0, 1.0, 0.0)), hash13(i + vec3(1.0, 1.0, 0.0)), f.x), f.y),
               mix(mix(hash13(i + vec3(0.0, 0.0, 1.0)), hash13(i + vec3(1.0, 0.0, 1.0)), f.x),
                   mix(hash13(i + vec3(0.0, 1.0, 1.0)), hash13(i + vec3(1.0, 1.0, 1.0)), f.x), f.y), f.z);
}
#endif // SKY

#if SKY < 0 || SKY == 10 || SKY == 11 || SKY == 18 || SKY == 19 || SKY == 20 || SKY == 22 || SKY == 24 || SKY == 29 || SKY == 31 || SKY == 32
float fbm2(vec2 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 5; i++) {
        s += a * vnoise(p);
        p = p * 2.03 + vec2(1.7, 9.2);
        a *= 0.5;
    }
    return s;
}
#endif // SKY

#if SKY < 0 || SKY == 9 || SKY == 12 || SKY == 14 || SKY == 15 || SKY == 16 || SKY == 17 || SKY == 20 || SKY == 23 || SKY == 28 || SKY == 29 || SKY == 30 || SKY == 33 || SKY == 34 || SKY == 35 || SKY == 36 || SKY == 37 || SKY == 38 || SKY == 39 || SKY == 40 || SKY == 42 || SKY == 43 || SKY == 44 || SKY == 45 || SKY == 46
float fbm3(vec3 p) {
    float s = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) {
        s += a * vnoise3(p);
        p = p * 2.07 + vec3(1.7, 9.2, 4.1);
        a *= 0.5;
    }
    return s;
}
#endif // SKY

#if SKY < 0 || SKY == 8 || SKY == 9 || SKY == 10 || SKY == 11 || SKY == 12 || SKY == 13 || SKY == 18 || SKY == 20 || SKY == 21 || SKY == 22 || SKY == 27 || SKY == 28 || SKY == 30 || SKY == 38 || SKY == 39 || SKY == 43 || SKY == 45
// tangent-plane (gnomonic) frame around a direction on the sky
void skyFrame(vec3 c, out vec3 east, out vec3 north) {
    east = normalize(cross(vec3(0.0, 1.0, 0.0), c));
    north = cross(c, east);
}
#endif // SKY

#if SKY < 0 || SKY == 9
vec3 rotateAround(vec3 v, vec3 axis, float a) {
    return v * cos(a) + cross(axis, v) * sin(a) + axis * dot(axis, v) * (1.0 - cos(a));
}
#endif // SKY

// ---------------------------------------------------------------- meteor shower

#if SKY < 0 || SKY == 8
// Every meteor's period and phase (2.2 + hash12(vec2(i, 1.3)) * 3.2, hash12(vec2(i, 7.1))), worked out once.
const vec2 METEOR_TIMING[18] = vec2[](
    vec2(3.83472919, 0.374145508),
    vec2(5.37607431, 0.771972656),
    vec2(3.43359375, 0.763916016),
    vec2(3.73007822, 0.169433594),
    vec2(2.40468764, 0.813964844),
    vec2(5.21328163, 0.526855469),
    vec2(5.1328125, 0.146484375),
    vec2(4.75312519, 0.514648438),
    vec2(3.48125005, 0.471679688),
    vec2(3.95625019, 0.875),
    vec2(2.55522466, 0.529663086),
    vec2(4.1584959, 0.554443359),
    vec2(3.99804688, 0.720458984),
    vec2(4.60039043, 0.848632812),
    vec2(5.30859375, 0.763671875),
    vec2(2.2820313, 0.30078125),
    vec2(4.51249981, 0.294921875),
    vec2(4.9921875, 0.592773438));

vec3 meteor(vec3 d, float time, int i, vec3 radiant) {
    float id = float(i);
    float period = METEOR_TIMING[i].x;
    float ph = time / period + METEOR_TIMING[i].y;
    float n = floor(ph);
    float t = fract(ph) * period;
    float life = 0.5 + hash12(vec2(id, n + 0.5)) * 0.7;
    if (t > life) return vec3(0.0);
    vec3 r = hash33(vec3(id, n, 4.2));
    float az = r.x * 6.2832;
    float el = 0.25 + r.y * 0.95;
    vec3 c = normalize(vec3(cos(az) * cos(el), sin(el), sin(az) * cos(el)));
    float k = dot(d, c);
    if (k < 0.6) return vec3(0.0);
    vec3 east, north;
    skyFrame(c, east, north);
    // every meteor flies away from the radiant, like a real shower
    vec3 away = normalize((c - radiant) - c * dot(c - radiant, c) + vec3(1e-4));
    vec2 dir2 = normalize(vec2(dot(away, east), dot(away, north)));
    vec2 p = vec2(dot(d, east), dot(d, north)) / k;
    float prog = t / life;
    float speed = 0.75 + r.z * 0.7;
    vec2 head = dir2 * t * speed;
    float trail = 0.2 + 0.32 * r.x;
    vec2 a = head - dir2 * min(trail, t * speed + 0.001);
    vec2 ab = head - a;
    float s = clamp(dot(p - a, ab) / max(dot(ab, ab), 1e-7), 0.0, 1.0);
    vec2 q = p - (a + ab * s);
    float dist2 = dot(q, q);
    // further than 3 glow widths from the trail (and so from its head) it adds under 1/10000
    if (dist2 > 0.0067) return vec3(0.0);
    float fade = smoothstep(0.0, 0.1, prog) * (1.0 - smoothstep(0.6, 1.0, prog));
    float width = 0.0015 + 0.0028 * s;
    float core = exp(-dist2 / (width * width)) * s * s;
    float glow = exp(-dist2 / (width * width * 40.0)) * s * 0.22;
    vec2 hh = p - head;
    float flare = exp(-dot(hh, hh) / 0.00008) * 1.3;
    float bright = 0.8 + 1.4 * step(0.88, r.y);   // now and then a bright fireball
    vec3 col = mix(vec3(1.0, 0.5, 0.25), vec3(0.78, 0.9, 1.0), s);
    return col * (core * 1.7 + glow + flare) * fade * bright;
}

vec3 meteorShower(vec3 d, float time) {
    vec3 col = mix(vec3(0.004, 0.006, 0.02), vec3(0.018, 0.026, 0.075), smoothstep(-0.25, 0.9, d.y));
    col += vec3(0.05, 0.07, 0.12) * exp(-max(d.y, 0.0) * 9.0);
    vec3 bandN = normalize(vec3(-0.3, 0.7, 0.62));
    float band = exp(-sq(dot(d, bandN) / 0.18));
    float n = fbm(d * 1.2, 0.9);
    col += vec3(0.32, 0.36, 0.55) * band * (0.25 + pow(n, 1.8) * 1.4);
    col += vec3(0.85, 0.7, 0.9) * pow(band, 4.0) * pow(n, 3.0) * 0.7;
    col += stars(d, 1.6 + band * 2.5, time);
    if (d.y > -0.05) {
        vec3 radiant = normalize(vec3(0.35, 0.82, -0.45));
        for (int i = 0; i < 18; i++) col += meteor(d, time, i, radiant);
    }
    return col;
}
#else // left out
#define meteorShower(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- wormhole

#if SKY < 0 || SKY == 9
vec3 wormhole(vec3 d, float time) {
    vec3 C = normalize(vec3(-0.42, 0.6, -0.68));
    vec3 east, north;
    skyFrame(C, east, north);
    float k = dot(d, C);
    vec2 p = vec2(dot(d, east), dot(d, north)) / max(k, 0.02);
    float r = k > 0.0 ? length(p) : 100.0;
    float a = atan(p.y, p.x);
    const float R0 = 0.24;
    // the space around the throat is dragged into a slow whirl
    float drag = 1.6 * exp(-r * 2.4) + time * 0.04 * exp(-r * 3.0);
    float inside = smoothstep(R0 * 1.05, R0 * 0.88, r);
    vec3 bgDir = k > 0.0 ? rotateAround(d, C, drag) : d;
    vec3 col = inside < 1.0 ? spaceBackground(bgDir, time) * (0.7 + 0.3 * smoothstep(R0, R0 * 3.0, r)) : vec3(0.0);
    if (k <= 0.0) return col;
    // glowing spiral arms falling in
    float spiral = a * 3.0 - log(max(r, 1e-3)) * 5.0 + time * 1.1;
    float arms = pow(0.5 + 0.5 * sin(spiral), 5.0);
    float armFade = exp(-max(r - R0, 0.0) * 3.2) * smoothstep(R0 * 0.9, R0 * 1.15, r);
    vec3 armCol = mix(vec3(0.55, 0.2, 1.0), vec3(0.2, 0.85, 1.0), 0.5 + 0.5 * sin(spiral + 1.3 + time * 0.3));
    col += armCol * arms * armFade * 1.2 + armCol * armFade * 0.15;
    // the tunnel: streaks of light rushing towards you through a twisting throat
    if (inside > 0.0) {
        float depth = R0 / max(r, 1e-3);
        float tw = a + depth * 0.45 + time * 0.35;
        vec3 tp = vec3(cos(tw) * 2.2, sin(tw) * 2.2, depth * 1.4 - time * 2.6);
        float streaks = fbm3(tp);
        float energy = smoothstep(0.42, 0.85, streaks);
        vec3 tunnelCol = mix(vec3(0.15, 0.55, 1.0), vec3(1.0, 0.3, 0.85), 0.5 + 0.5 * sin(depth * 0.35 - time * 0.8));
        vec3 tunnel = tunnelCol * (0.25 + energy * 1.8) * (1.0 - exp(-depth * 0.3));
        tunnel += vec3(1.0, 0.95, 1.0) * exp(-r * r / (R0 * R0 * 0.012)) * 2.5;
        col = mix(col, tunnel, inside);
    }
    // bright, flickering event ring
    float ring = exp(-sq((r - R0) / (R0 * 0.07))) * (0.7 + 0.3 * sin(a * 7.0 - time * 3.0));
    col += vec3(0.85, 0.75, 1.0) * ring * 1.4;
    return col;
}
#else // left out
#define wormhole(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- golden clouds (anime golden hour)

#if SKY < 0 || SKY == 10 || SKY == 22
float cloudField(vec2 uv, float time) {
    vec2 w = vec2(fbm2(uv * 0.45 + vec2(time * 0.010, 0.0)), fbm2(uv * 0.45 + vec2(5.2, -time * 0.008)));
    return fbm2(uv * 1.1 + w * 1.6 + vec2(time * 0.028, time * 0.006));
}
#endif // SKY

#if SKY < 0 || SKY == 10
vec3 goldenClouds(vec3 d, float time, vec3 sunReal) {
    vec3 sunH = vec3(sunReal.x, 0.0, sunReal.z);
    sunH = dot(sunH, sunH) < 1e-4 ? vec3(1.0, 0.0, 0.0) : normalize(sunH);
    vec3 S = normalize(sunH * cos(0.13) + vec3(0.0, sin(0.13), 0.0));
    float y = d.y;
    vec3 dh = normalize(vec3(d.x, 0.0, d.z) + vec3(1e-5));
    float sunSide = 0.5 + 0.5 * dot(dh, sunH);
    vec3 zenith = vec3(0.10, 0.18, 0.46);
    vec3 mid = mix(vec3(0.52, 0.42, 0.78), vec3(0.85, 0.52, 0.62), sunSide);
    vec3 horizon = mix(vec3(0.96, 0.56, 0.62), vec3(1.0, 0.7, 0.36), sunSide * sunSide);
    vec3 col = mix(horizon, mid, smoothstep(0.0, 0.22, y));
    col = mix(col, zenith, smoothstep(0.2, 0.85, y));
    float sd = max(dot(d, S), 0.0);
    col += vec3(1.0, 0.62, 0.3) * pow(sd, 7.0) * 0.55 + vec3(1.0, 0.86, 0.6) * pow(sd, 90.0) * 0.8;
    // slow god rays fanning out of the sun
    vec3 se, sn;
    skyFrame(S, se, sn);
    float ra = atan(dot(d, sn), dot(d, se));
    float rays = pow(0.5 + 0.5 * sin(ra * 22.0 + vnoise(vec2(ra * 6.0, time * 0.15)) * 4.0), 3.0);
    col += vec3(1.0, 0.75, 0.45) * rays * pow(sd, 5.0) * 0.22 * step(0.0, y);
    // flowing clouds lit from the sun side, with silver linings
    if (y > -0.08) {
        vec2 uv = d.xz / (y + 0.16);
        float dens = cloudField(uv, time);
        vec2 toSun = normalize(sunH.xz) * 0.16;
        float densSun = cloudField(uv + toSun, time);
        float cover = smoothstep(0.43, 0.74, dens);
        float lit = clamp((dens - densSun) * 3.2 + 0.55, 0.0, 1.0);
        vec3 shadow = mix(vec3(0.38, 0.26, 0.5), vec3(0.62, 0.36, 0.5), sunSide);
        vec3 bright = mix(vec3(1.0, 0.72, 0.6), vec3(1.0, 0.82, 0.52), sunSide);
        vec3 cloud = mix(shadow, bright, lit);
        float edge = smoothstep(0.43, 0.55, dens) * (1.0 - smoothstep(0.55, 0.7, dens));
        cloud += vec3(1.0, 0.85, 0.6) * edge * pow(sd, 3.0) * 1.2;
        float fade = smoothstep(-0.08, 0.06, y) * (1.0 - smoothstep(0.55, 0.95, y) * 0.6);
        col = mix(col, cloud, cover * fade * 0.92);
    }
    col = mix(col, vec3(0.3, 0.16, 0.22), smoothstep(-0.02, -0.4, y));
    return col;
}
#else // left out
#define goldenClouds(d, time, sunReal) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- thunderstorm

#if SKY < 0 || SKY == 11
vec3 storm(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.08, 0.09, 0.11), vec3(0.03, 0.035, 0.05), smoothstep(-0.1, 0.8, y));
    // lightning: random strikes with flicker
    float slot = floor(time / 1.9);
    float ft = time - slot * 1.9;
    float hs = hash12(vec2(slot, 3.3));
    float flash = 0.0;
    if (hs > 0.42) flash = exp(-ft * 7.5) * (0.55 + 0.45 * step(0.5, fract(ft * 13.0))) * step(ft, 0.6);
    float az = hash12(vec2(slot, 8.1)) * 6.2832;
    vec3 c = normalize(vec3(cos(az), 0.18, sin(az)));
    vec3 ce, cn;
    skyFrame(c, ce, cn);
    float k = dot(d, c);
    vec2 bp = vec2(dot(d, ce), dot(d, cn)) / max(k, 0.05);
    float near = k > 0.0 ? exp(-dot(bp, bp) * 1.2) : 0.0;
    // racing, churning cloud deck
    if (y > -0.1) {
        vec2 uv = d.xz / (y + 0.12);
        vec2 w = vec2(fbm2(uv * 0.6 + time * 0.05), fbm2(uv * 0.6 + 3.7 - time * 0.04));
        float dens = fbm2(uv * 1.4 + w * 2.2 + vec2(time * 0.09, time * 0.03));
        float dens2 = fbm2(uv * 3.1 - w + vec2(time * 0.16, 0.0));
        float cloud = smoothstep(0.3, 0.75, dens * 0.75 + dens2 * 0.25);
        vec3 cc = mix(vec3(0.05, 0.055, 0.07), vec3(0.2, 0.21, 0.25), cloud);
        cc += vec3(0.55, 0.6, 0.85) * flash * (0.25 + near * 1.6) * cloud;
        col = mix(col, cc, smoothstep(-0.1, 0.05, y));
    }
    col += vec3(0.4, 0.45, 0.6) * flash * 0.18;
    // the bolt itself: a jagged line from the clouds down to the horizon
    if (flash > 0.0 && k > 0.0 && bp.y < 0.55 && bp.y > -0.25) {
        float yy = bp.y;
        float x = (vnoise(vec2(yy * 9.0, slot)) - 0.5) * 0.22 + (vnoise(vec2(yy * 34.0, slot + 4.0)) - 0.5) * 0.05;
        float dist = abs(bp.x - x);
        float bolt = exp(-dist * dist / 0.0000045) * 2.5 + exp(-dist * dist / 0.0006) * 0.4;
        // a forked branch
        float bx = x + (yy - 0.25) * 0.35 * sign(hs - 0.7) + (vnoise(vec2(yy * 40.0, slot + 9.0)) - 0.5) * 0.04;
        float bd = abs(bp.x - bx);
        bolt += (exp(-bd * bd / 0.000003) * 1.6 + exp(-bd * bd / 0.0004) * 0.25) * step(yy, 0.25) * step(0.02, yy);
        col += vec3(0.75, 0.82, 1.0) * bolt * flash;
    }
    return col;
}
#else // left out
#define storm(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- eclipse

#if SKY < 0 || SKY == 12
vec3 eclipse(vec3 d, float time) {
    vec3 col = mix(vec3(0.01, 0.012, 0.03), vec3(0.03, 0.045, 0.09), smoothstep(-0.2, 0.8, d.y));
    col += vec3(0.08, 0.06, 0.06) * exp(-max(d.y, 0.0) * 7.0);
    col += stars(d, 1.1, time) * 0.8;
    vec3 E = normalize(vec3(0.25, 0.58, -0.78));
    vec3 east, north;
    skyFrame(E, east, north);
    float k = dot(d, E);
    if (k <= 0.0) return col;
    vec2 p = vec2(dot(d, east), dot(d, north)) / k;
    float r = length(p);
    float a = atan(p.y, p.x);
    const float R = 0.075;
    float pulse = 0.88 + 0.12 * sin(time * 0.5);
    float h = max(r - R, 0.0);
    // corona: radial streamers that slowly turn and breathe
    float stream = fbm3(vec3(cos(a) * 2.8, sin(a) * 2.8, time * 0.04));
    float stream2 = vnoise(vec2(a * 9.549 + 40.0, time * 0.08));
    float corona = exp(-h / (R * (0.35 + 0.9 * stream))) * (0.5 + 1.5 * sq(stream) + 0.4 * stream2);
    col += vec3(0.85, 0.9, 1.0) * corona * pulse * 1.3;
    col += vec3(0.5, 0.6, 0.9) * exp(-h / (R * 2.2)) * 0.25;
    // pink chromosphere with prominences
    float prom = smoothstep(0.55, 0.85, vnoise(vec2(a * 4.77 + 10.0, time * 0.12)));
    float chrom = exp(-sq(h / (R * (0.025 + 0.08 * prom))));
    col += vec3(1.0, 0.32, 0.5) * chrom * (0.6 + prom) * 1.4;
    // the diamond ring flaring as the moon slides
    float fa = time * 0.06;
    vec2 fp = vec2(cos(fa), sin(fa)) * R * 1.01;
    vec2 fq = p - fp;
    float flare = exp(-dot(fq, fq) / (R * R * 0.004)) * 3.0;
    flare += (exp(-abs(fq.x) / (R * 0.02)) * exp(-abs(fq.y) / (R * 0.8)) + exp(-abs(fq.y) / (R * 0.02)) * exp(-abs(fq.x) / (R * 0.8))) * 0.5;
    col += vec3(1.0, 0.97, 0.9) * flare * (0.65 + 0.35 * sin(time * 1.7));
    float disk = 1.0 - smoothstep(R * 0.992, R * 1.004, r);
    col = mix(col, vec3(0.0), disk);
    return col;
}
#else // left out
#define eclipse(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- synthwave

#if SKY < 0 || SKY == 13
vec3 synthwave(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(1.0, 0.42, 0.42), vec3(0.62, 0.08, 0.48), smoothstep(0.0, 0.2, y));
    col = mix(col, vec3(0.12, 0.03, 0.24), smoothstep(0.18, 0.62, y));
    col = mix(col, vec3(0.03, 0.01, 0.08), smoothstep(0.6, 1.0, y));
    col += stars(d, 1.2, time) * smoothstep(0.25, 0.6, y);
    // the big striped sun
    vec3 S = normalize(vec3(0.0, 0.17, -1.0));
    vec3 east, north;
    skyFrame(S, east, north);
    float k = dot(d, S);
    if (k > 0.0) {
        vec2 p = vec2(dot(d, east), dot(d, north)) / k;
        float r = length(p);
        const float SR = 0.24;
        float disc = 1.0 - smoothstep(SR - 0.004, SR, r);
        vec3 sunCol = mix(vec3(1.0, 0.18, 0.55), vec3(1.0, 0.86, 0.3), smoothstep(-SR, SR * 0.8, p.y));
        float band = fract((p.y + time * 0.03) * 11.0);
        float gap = smoothstep(0.1, -0.16, p.y) * 0.62;
        float stripe = step(gap, band);
        col = mix(col, sunCol * 1.2, disc * stripe);
        col += vec3(1.0, 0.25, 0.6) * exp(-max(r - SR, 0.0) * 9.0) * 0.45 * (1.0 - disc);
    }
    // neon horizon line
    col += vec3(1.0, 0.35, 0.8) * exp(-abs(y) * 70.0) * 0.9;
    // scrolling neon grid on the ground below the horizon
    float below = smoothstep(0.0, -0.02, y);
    vec2 g = d.xz / max(-y, 0.012);
    g.y += time * 1.6;
    vec2 gf = abs(fract(g * 0.5) - 0.5);
    vec2 gw = fwidth(g * 0.5);
    float lx = 1.0 - smoothstep(0.0, gw.x * 1.6, gf.x);
    float lz = 1.0 - smoothstep(0.0, gw.y * 1.6, gf.y);
    float grid = max(lx, lz) * (1.0 - smoothstep(0.0, 0.5, max(gw.x, gw.y)));
    vec3 ground = mix(vec3(0.06, 0.0, 0.1), vec3(0.18, 0.02, 0.2), smoothstep(-0.3, 0.0, y));
    ground += vec3(1.0, 0.2, 0.85) * grid * 1.3;
    col = mix(col, ground, below);
    return col;
}
#else // left out
#define synthwave(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- inferno (a sky on fire: rolling flames, smoke and rising embers)

#if SKY < 0 || SKY == 14
vec3 inferno(vec3 d, float time) {
    float t = time * 0.06;
    vec3 p = d * 2.3 + vec3(0.0, -t * 1.5, 0.0);
    float w1 = fbm3(p + vec3(t * 0.3, 0.0, 0.0));
    float w2 = fbm3(p * 1.9 + vec3(4.0, -t * 1.1, w1 * 2.0));
    float f = fbm3(p * 1.3 + vec3(w1, w2, -w1) * 1.7) / 0.9375;
    float h = clamp(d.y, -0.2, 1.0);
    // hottest at the horizon, torn dark gaps towards the zenith
    float heat = f * (1.36 - h * 0.66) + (1.0 - smoothstep(0.0, 0.5, h)) * 0.14;
    vec3 col = vec3(0.025, 0.0, 0.0);
    col = mix(col, vec3(0.42, 0.015, 0.0), smoothstep(0.34, 0.56, heat));
    col = mix(col, vec3(1.0, 0.24, 0.02), smoothstep(0.55, 0.74, heat));
    col = mix(col, vec3(1.0, 0.70, 0.20), smoothstep(0.74, 0.92, heat));
    col = mix(col, vec3(1.0, 0.96, 0.78), smoothstep(0.93, 1.1, heat));
    float smoke = softFbm(normalize(d + vec3(0.0, t * 0.25, 0.0)), 0.5);
    col *= 1.0 - 0.5 * smoothstep(0.48, 0.8, smoke) * smoothstep(0.05, 0.6, h);
    // embers drifting upwards, flickering
    for (int i = 0; i < 2; i++) {
        float sc = 34.0 + float(i) * 27.0;
        vec3 q = d * sc + vec3(sin(time * 0.3 + float(i)) * 0.6, -time * (0.8 + 0.5 * float(i)), float(i) * 13.0);
        vec3 cell = floor(q);
        float pick = hash13(cell + 3.7);
        if (pick > 0.972) {
            vec3 o = fract(q) - 0.5 - (hash33(cell) - 0.5) * 0.5;
            float e = exp(-dot(o, o) * 70.0) * (0.55 + 0.45 * sin(time * 9.0 + pick * 90.0));
            col += vec3(1.0, 0.55, 0.15) * e * 1.6;
        }
    }
    return col;
}
#else // left out
#define inferno(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- golden energy (flowing silk of light on deep gold)

#if SKY < 0 || SKY == 15
vec3 goldenEnergy(vec3 d, float time) {
    float t = time * 0.035;
    vec3 p = d * 1.6;
    vec3 w = vec3(fbm3(p + vec3(t, 0.0, 0.0)), fbm3(p + vec3(3.1, t * 0.7, 0.0)), fbm3(p + vec3(0.0, 5.7, -t)));
    float f = fbm3(p * 1.2 + (w - 0.5) * 3.2 + vec3(0.0, t * 0.5, 0.0)) / 0.9375;
    float g = fbm3(p * 2.3 + (w.zxy - 0.5) * 2.5 - vec3(t, 0.0, 0.0)) / 0.9375;
    // silky filaments along the contour lines of the flow
    float l1 = pow(1.0 - abs(sin(f * 20.0)), 5.0);
    float l2 = pow(1.0 - abs(sin(g * 14.0 + f * 6.0)), 9.0);
    float body = smoothstep(0.32, 0.72, f);
    vec3 gold = vec3(1.0, 0.70, 0.20);
    vec3 col = vec3(0.085, 0.036, 0.004) * (0.45 + body * 1.4);
    col += gold * body * body * 0.5;
    col += gold * l1 * (0.12 + body * 0.95) * 0.85;
    col += vec3(1.0, 0.93, 0.70) * l2 * (0.15 + body) * 0.8;
    vec3 heart = normalize(vec3(0.2, 0.75, -0.6));
    float core = max(dot(d, heart), 0.0);
    col += vec3(1.0, 0.82, 0.42) * (pow(core, 5.0) * 0.45 + pow(core, 60.0) * 0.9);
    col += stars(d, 1.1, time) * vec3(1.0, 0.86, 0.55) * (1.0 - body) * 0.8;
    return col;
}
#else // left out
#define goldenEnergy(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- shared helpers for the newer skies

#if SKY < 0 || SKY == 17
// a sphere seen from the origin: centre direction c at distance 1, angular radius ar; returns the distance to the
// near surface (or -1) and the surface normal
float sphereHit(vec3 d, vec3 c, float ar, out vec3 n) {
    float sr = sin(ar);
    float tc = dot(d, c);
    float d2 = 1.0 - tc * tc;
    n = vec3(0.0, 0.0, 1.0);
    if (tc <= 0.0 || d2 >= sr * sr) return -1.0;
    float t = tc - sqrt(sr * sr - d2);
    n = (d * t - c) / sr;
    return t;
}
#endif // SKY

#if SKY < 0 || SKY == 19
// 0 = violet .. 1 = red
vec3 spectrum(float t) {
    float h = clamp(1.0 - t, 0.0, 1.0) * 0.78;
    vec3 k = clamp(abs(fract(vec3(h) + vec3(0.0, 2.0 / 3.0, 1.0 / 3.0)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
    return k * k * (3.0 - 2.0 * k);
}
#endif // SKY

// ---------------------------------------------------------------- milky way (the galaxy's glowing core arching over the sky)

#if SKY < 0 || SKY == 16
vec3 milkyWay(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.014, 0.02, 0.045), vec3(0.004, 0.006, 0.018), smoothstep(-0.1, 0.9, y));
    // faint airglow over the horizon: green, with a warm rim right at it
    col += vec3(0.012, 0.035, 0.022) * exp(-sq((y - 0.08) / 0.09));
    col += vec3(0.04, 0.022, 0.03) * exp(-max(y, 0.0) * 14.0);
    // the galaxy's frame: its core low over the horizon, its band climbing over the whole sky
    vec3 C = normalize(vec3(0.3, 0.3, -0.9));
    vec3 Nn = normalize(cross(C, normalize(vec3(0.38, 0.92, 0.1))));
    vec3 E = cross(Nn, C);
    float b = asin(clamp(dot(d, Nn), -1.0, 1.0));
    float l = atan(dot(d, E), dot(d, C));
    float core = exp(-l * l / 0.4);
    float width = 0.11 + 0.14 * core;
    float band = exp(-b * b / (width * width));
    float halo = exp(-b * b / (width * width * 7.0));
    float lane = 0.0;
    // far from the band its light is under 1/3000: nothing to compute there
    if (band > 1e-4 || halo > 1e-3) {
        // clumpy clouds of stars
        float clouds = fbm3(vec3(l * 5.0, b * 12.0, 1.7));
        float fine = fbm3(vec3(l * 20.0, b * 48.0, 3.1));
        float lum = band * (0.3 + 1.3 * smoothstep(0.3, 0.72, clouds) + 0.5 * smoothstep(0.35, 0.7, fine)) * (0.5 + 2.1 * core)
                + halo * 0.14 * (0.6 + core);
        // the dark rift of dust along its middle, torn into filaments, and dark nebulae
        // (the wobble is under 0.03 and the lane under 0.05 wide: beyond 0.23 it is gone)
        if (abs(b) < 0.23) {
            float wob = (fbm3(vec3(l * 6.0, 2.0, 4.0)) - 0.47) * 0.05;
            lane = exp(-sq((b - 0.004 - wob) / (0.017 + 0.03 * core)));
            if (lane > 1e-4) {
                float dust = smoothstep(0.3, 0.62, fbm3(vec3(l * 9.0, b * 30.0, 8.3)));
                lum *= 1.0 - 0.9 * lane * (0.4 + 0.6 * dust);
            }
        }
        if (band > 1e-3) lum *= 1.0 - 0.5 * smoothstep(0.55, 0.74, fbm3(vec3(l * 12.0, b * 20.0, 5.0))) * band;
        if (core > 1e-3) {
            float ridge = 1.0 - abs(fbm3(vec3(l * 9.0, b * 20.0, 2.2)) * 2.0 - 0.94);
            lum *= 1.0 - 0.3 * smoothstep(0.88, 0.99, ridge) * core;
        }
        col += mix(vec3(0.62, 0.73, 1.0), vec3(1.0, 0.8, 0.54), core) * lum * 0.5;
        // a few pink star-forming nebulae close to the plane
        if (band > 1e-3) {
            float pink = smoothstep(0.74, 0.88, vnoise3(vec3(l * 15.0, b * 32.0, 11.0))) * band * (1.0 - lane * 0.8);
            col += vec3(0.95, 0.3, 0.45) * pink * 0.3 * (0.4 + core);
        }
    }
    // the bulge
    col += vec3(1.0, 0.78, 0.5) * exp(-(l * l + b * b * 3.0) / 0.08) * 0.45 * (1.0 - lane * 0.7);
    col += stars(d, 1.3 + band * 4.0, time);
    // fine star dust where the band is
    vec3 q = d * 380.0;
    vec3 cell = floor(q);
    float h = hash13(cell + 5.0);
    if (h > 1.0 - 0.3 * band) col += vec3(0.85, 0.88, 1.0) * smoothstep(0.45, 0.0, length(fract(q) - 0.5)) * 0.45;
    // now and then a shooting star
    float slot = floor(time / 5.0);
    vec3 r = hash33(vec3(slot, 9.1, 2.7));
    float tt = fract(time / 5.0) * 5.0;
    if (r.x > 0.45 && tt < 0.8) {
        vec3 a0 = normalize(vec3(r.y * 2.0 - 1.0, 0.5 + r.z * 0.4, r.x * 2.0 - 1.0));
        vec3 dirS = normalize(cross(a0, vec3(r.z - 0.5, 1.0, 0.3)));
        vec3 head = normalize(a0 + dirS * tt * 0.7);
        vec3 tail = normalize(a0 + dirS * max(0.0, tt * 0.7 - 0.2));
        vec3 seg = head - tail;
        float kk = clamp(dot(d - tail, seg) / max(dot(seg, seg), 1e-6), 0.0, 1.0);
        float dist = length(d - (tail + seg * kk));
        col += vec3(0.85, 0.92, 1.0) * smoothstep(0.0025, 0.0, dist) * kk * (1.0 - tt / 0.8) * 1.8;
    }
    return col;
}
#else // left out
#define milkyWay(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- gas giant (a huge banded planet rising, rings and moons)

#if SKY < 0 || SKY == 17
vec3 gasGiant(vec3 d, float time) {
    vec3 P = normalize(vec3(-0.5, -0.06, -0.86));
    const float AR = 0.62;
    float sR = sin(AR);
    vec3 axis = normalize(vec3(0.3, 1.0, 0.12));
    vec3 L = normalize(vec3(0.8, 0.35, -0.2));
    vec3 n;
    float hitT = sphereHit(d, P, AR, n);
    float tc = dot(d, P);
    float rad = sqrt(max(0.0, 1.0 - tc * tc));
    float cover = hitT > 0.0 ? 1.0 - smoothstep(sR - 0.0012, sR, rad) : 0.0;
    // where the planet covers the sky completely, the space behind it is never seen
    vec3 col = cover < 1.0 ? spaceBackground(d, time) * 0.85 : vec3(0.0);
    // a glow of atmosphere around the disc, on the lit side
    if (tc > 0.0) {
        vec3 rim = normalize(d - P * tc);
        float edge = max(rad - sR, 0.0);
        col += vec3(0.5, 0.68, 1.0) * exp(-edge * 55.0) * 0.45 * smoothstep(-0.4, 0.6, dot(rim, L));
    }
    if (hitT > 0.0) {
        float lat = asin(clamp(dot(n, axis), -1.0, 1.0));
        vec3 a1 = normalize(cross(axis, vec3(0.0, 0.0, 1.0)));
        vec3 a2 = cross(axis, a1);
        // the bands turn at different speeds
        float lon = atan(dot(n, a2), dot(n, a1)) + time * (0.006 + 0.004 * sin(lat * 6.0));
        vec3 sp = vec3(cos(lon) * cos(lat), sin(lat), sin(lon) * cos(lat));
        float turb = fbm3(sp * 4.0 + vec3(0.0, 0.0, time * 0.004)) - 0.47;
        float turb2 = fbm3(sp * 11.0 + 3.0) - 0.47;
        float bc = lat * 10.0 + turb * 1.6 + turb2 * 0.5;
        float b1 = 0.5 + 0.5 * sin(bc);
        float b2 = 0.5 + 0.5 * sin(bc * 2.6 + 1.3);
        vec3 surf = mix(vec3(0.74, 0.46, 0.3), vec3(0.96, 0.87, 0.72), b1);
        surf = mix(surf, vec3(0.5, 0.28, 0.22), smoothstep(0.72, 1.0, b2) * 0.65);
        surf = mix(surf, vec3(1.0, 0.97, 0.9), smoothstep(0.88, 1.0, b1) * 0.45);
        surf = mix(surf, vec3(0.55, 0.62, 0.75), smoothstep(0.75, 1.0, abs(lat) / 1.5) * 0.6);
        // a great storm, swirling
        vec2 sc = vec2(sin(lon - 2.3) * 1.0, lat + 0.3);
        float st = exp(-(sc.x * sc.x / 0.025 + sc.y * sc.y / 0.004));
        float swirl = 0.5 + 0.5 * sin(atan(sc.y * 2.4, sc.x) * 2.0 + length(sc * vec2(1.0, 2.4)) * 40.0 - time * 0.4);
        surf = mix(surf, mix(vec3(0.78, 0.3, 0.2), vec3(0.95, 0.55, 0.38), swirl), st * 0.9);
        float lit = dot(n, L);
        float day = smoothstep(-0.12, 0.45, lit);
        float view = max(dot(n, -d), 0.0);
        vec3 planet = surf * (0.015 + 1.05 * day) * (0.35 + 0.65 * pow(view, 0.4));
        planet += vec3(0.45, 0.62, 1.0) * pow(1.0 - view, 4.0) * smoothstep(-0.25, 0.3, lit) * 0.8;
        col = mix(col, planet, cover);
    }
    // the rings, in the plane of its equator; the planet hides them behind it and throws its shadow on them
    float denom = dot(d, axis);
    if (abs(denom) > 1e-4) {
        float tR = dot(P, axis) / denom;
        if (tR > 0.0 && (hitT < 0.0 || tR < hitT)) {
            vec3 hp = d * tR - P;
            float rr = length(hp) / sR;
            if (rr > 1.2 && rr < 2.4) {
                float ringN = vnoise(vec2(rr * 36.0, 1.0)) * 0.55 + vnoise(vec2(rr * 150.0, 2.0)) * 0.45;
                float a = smoothstep(1.2, 1.28, rr) * smoothstep(2.4, 2.25, rr) * (0.3 + 0.7 * ringN);
                a *= 1.0 - 0.9 * exp(-sq((rr - 1.82) / 0.035));
                float along = dot(hp, L);
                float off = length(hp - L * along);
                float shadow = (along < 0.0 && off < sR) ? 0.12 : 1.0;
                vec3 rc = mix(vec3(0.62, 0.52, 0.44), vec3(0.95, 0.86, 0.72), ringN) * shadow;
                col = mix(col, rc, clamp(a, 0.0, 1.0) * 0.85);
            }
        }
    }
    // two moons, one of them in front of the planet
    vec3 mn;
    vec3 M1 = normalize(vec3(-0.22, 0.42, -0.88));
    float m1 = sphereHit(d, M1, 0.035, mn);
    if (m1 > 0.0) {
        float lt = smoothstep(-0.1, 0.35, dot(mn, L));
        float tex = 0.75 + 0.25 * vnoise(mn.xy * 9.0 + 4.0);
        col = vec3(0.82, 0.8, 0.78) * tex * (0.02 + lt);
    }
    vec3 M2 = normalize(vec3(-0.78, 0.28, -0.56));
    float m2 = sphereHit(d, M2, 0.018, mn);
    if (m2 > 0.0) {
        float lt = smoothstep(-0.1, 0.35, dot(mn, L));
        col = vec3(0.9, 0.72, 0.55) * (0.02 + lt) * (0.8 + 0.2 * vnoise(mn.xy * 12.0));
    }
    return col;
}
#else // left out
#define gasGiant(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- starry night (swirling brush strokes and haloed stars)

#if SKY < 0 || SKY == 18
vec2 nightFlow(vec2 p, float time) {
    // a calm current from left to right with slow waves, and three big whirls
    vec2 v = vec2(1.0, 0.35 * sin(p.x * 0.7 + time * 0.05) + 0.25 * sin(p.y * 1.3 - time * 0.04));
    vec2 c1 = vec2(-0.5, 0.9), c2 = vec2(1.1, 0.35), c3 = vec2(-1.8, -0.5);
    vec2 q = p - c1;
    v += vec2(-q.y, q.x) * 4.0 * exp(-dot(q, q) / 0.6);
    q = p - c2;
    v += vec2(q.y, -q.x) * 3.2 * exp(-dot(q, q) / 0.4);
    q = p - c3;
    v += vec2(-q.y, q.x) * 2.6 * exp(-dot(q, q) / 0.35);
    return v;
}

// The 11 big stars of the starry night: direction and size (w), and the random numbers they are made from
// (xyz = hash33(vec3(i, 2.3, 7.9)), w = the cosine of 20 sizes). They never change, so they are worked out once
// here and not again for every pixel.
const vec4 NIGHT_STAR_DIR[11] = vec4[](
    vec4(0.209128067, 0.708052099, 0.674483299, 0.0277382806),
    vec4(0.455854207, 0.823343873, 0.338085532, 0.0327089839),
    vec4(-0.328203768, 0.312816381, 0.891307116, 0.0329580083),
    vec4(0.337190777, 0.51217258, -0.789925158, 0.0284462906),
    vec4(-0.501286924, 0.70083493, -0.507485807, 0.0191835947),
    vec4(-0.0234748796, 0.859932244, -0.509868264, 0.0251894537),
    vec4(0.45492515, 0.447938293, 0.769671619, 0.0264687501),
    vec4(0.558033943, 0.69009912, -0.460826755, 0.0229824223),
    vec4(0.851817369, 0.226726979, -0.472230941, 0.0347597674),
    vec4(-0.0207153279, 0.53638047, 0.843722045, 0.0218007825),
    vec4(-0.399116129, 0.612414598, 0.682388961, 0.0214394536));
const vec4 NIGHT_STAR_RND[11] = vec4[](
    vec4(0.202148438, 0.666748047, 0.586914062, 0.850024),
    vec4(0.1015625, 0.879150391, 0.835449219, 0.793547),
    vec4(0.306152344, 0.115478516, 0.847900391, 0.790507),
    vec4(0.814208984, 0.373779297, 0.622314453, 0.842480),
    vec4(0.625976562, 0.654785156, 0.159179688, 0.927296),
    vec4(0.742675781, 0.958984375, 0.459472656, 0.875760),
    vec4(0.165039062, 0.287597656, 0.5234375, 0.863123),
    vec4(0.890136719, 0.637207031, 0.349121094, 0.896209),
    vec4(0.919433594, 0.0102539062, 0.937988281, 0.767929),
    vec4(0.25390625, 0.407226562, 0.290039062, 0.906442),
    vec4(0.334228516, 0.516601562, 0.271972656, 0.909470));

vec3 starryNight(vec3 d, float time) {
    float y = d.y;
    vec2 p = d.xz / (max(y, -0.3) + 0.55) * 1.4;
    float drift = time * 0.02;
    vec2 v = nightFlow(p, time);
    vec2 vd = normalize(v + 1e-4);
    vec2 vp = vec2(-vd.y, vd.x);
    // short thick brush dashes laid along the flow, in two coats
    float along = dot(p, vd), across = dot(p, vp);
    float dash = texture(Sampler0, vec2(along * 1.3 - drift, across * 7.0) + 0.37).r;
    float dash2 = texture(Sampler0, vec2(along * 2.1 + 0.5 - drift * 1.3, across * 12.0)).g;
    float strokes = mix(0.5, dash * 0.6 + dash2 * 0.4, smoothstep(-0.02, 0.3, y));
    float whirl = smoothstep(1.2, 3.4, length(v));
    // the great double spiral
    vec2 q = p - vec2(-0.5, 0.9);
    float spiral = 0.5 + 0.5 * sin(atan(q.y, q.x) * 2.0 - log(length(q) + 0.05) * 5.0 - time * 0.15);
    float spiralMask = exp(-dot(q, q) / 0.55);
    float tone = fbm2(p * 0.55 + vec2(drift, 0.0)) * 0.55 + whirl * 0.38 + (strokes - 0.5) * 0.55 + spiral * spiralMask * 0.35;
    vec3 col = mix(vec3(0.03, 0.07, 0.26), vec3(0.08, 0.22, 0.58), smoothstep(0.12, 0.42, tone));
    col = mix(col, vec3(0.16, 0.42, 0.66), smoothstep(0.42, 0.62, tone));
    col = mix(col, vec3(0.45, 0.7, 0.82), smoothstep(0.62, 0.8, tone));
    col = mix(col, vec3(0.9, 0.95, 0.9), smoothstep(0.8, 0.98, tone));
    col = mix(col, vec3(0.98, 0.88, 0.5), smoothstep(0.86, 1.04, tone) * max(whirl, spiralMask) * 0.65);
    // darker towards the horizon, like hills at night
    col *= 0.5 + 0.5 * smoothstep(-0.15, 0.3, y);
    // big stars in rings of yellow light
    for (int i = 0; i < 11; i++) {
        vec4 star = NIGHT_STAR_DIR[i];
        vec4 r = NIGHT_STAR_RND[i];
        float cd = dot(d, star.xyz);
        if (cd < r.w) continue;   // over 20 sizes away its glow is under 1/3000
        float ang = acos(min(cd, 1.0));
        float size = star.w;
        float pulse = 0.8 + 0.2 * sin(time * (0.7 + r.z) + r.x * 20.0);
        float x = ang / size;
        float rings = 0.0;
        for (int k = 1; k <= 3; k++) rings += exp(-sq((x - float(k) * 1.3) / 0.28)) * (1.1 - float(k) * 0.25);
        vec3 sc = mix(vec3(1.0, 0.86, 0.38), vec3(0.95, 0.97, 0.85), r.y * 0.6);
        col = mix(col, vec3(1.0, 0.98, 0.88), smoothstep(0.9, 0.35, x));
        col += sc * (rings * 0.45 * pulse + exp(-x * 0.35) * 0.3);
    }
    // the crescent moon in its great orange halo
    vec3 M = normalize(vec3(0.75, 0.48, -0.45));
    float am = acos(clamp(dot(d, M), -1.0, 1.0));
    vec3 e1, e2;
    skyFrame(M, e1, e2);
    vec2 mp = vec2(dot(d, e1), dot(d, e2));
    const float MR = 0.05;
    float disc = smoothstep(MR, MR * 0.9, am);
    float bite = smoothstep(MR * 0.78, MR * 0.9, length(mp - vec2(-MR * 0.42, MR * 0.18)));
    col += vec3(1.0, 0.7, 0.22) * (exp(-sq((am - MR * 2.0) / (MR * 0.45))) * 0.55
            + exp(-sq((am - MR * 3.1) / (MR * 0.35))) * 0.3 + exp(-am / (MR * 2.6)) * 0.4);
    col = mix(col, vec3(1.0, 0.86, 0.35), disc * bite);
    return col;
}
#else // left out
#define starryNight(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- rainbow day (blue sky, cumulus and a double rainbow)

#if SKY < 0 || SKY == 19
vec3 rainbowDay(vec3 d, float time) {
    float y = d.y;
    vec3 S = normalize(vec3(0.18, 0.34, 1.0));
    vec3 col = mix(vec3(0.74, 0.86, 0.97), vec3(0.18, 0.45, 0.88), pow(smoothstep(-0.05, 0.95, y), 0.55));
    float sd = max(dot(d, S), 0.0);
    col += vec3(1.0, 0.94, 0.8) * (pow(sd, 5.0) * 0.22 + pow(sd, 700.0) * 3.0);
    // the bows around the point opposite the sun: the primary (red outside), the fainter secondary (reversed)
    float deg = degrees(acos(clamp(dot(d, -S), -1.0, 1.0)));
    float above = smoothstep(-0.01, 0.06, y);
    float p1 = (deg - 40.2) / 2.4;
    float m1 = smoothstep(-0.08, 0.08, p1) * smoothstep(1.08, 0.92, p1);
    float p2 = (53.8 - deg) / 3.6;
    float m2 = smoothstep(-0.08, 0.08, p2) * smoothstep(1.08, 0.92, p2) * 0.45;
    vec3 bow = spectrum(p1) * m1 + spectrum(p2) * m2;
    float bowMask = m1 + m2;
    // brighter inside the bow, darker between the two (Alexander's band)
    col *= 1.0 + 0.1 * smoothstep(40.5, 25.0, deg) * above;
    col *= 1.0 - 0.1 * smoothstep(42.6, 44.5, deg) * smoothstep(50.5, 48.5, deg) * above;
    float bowA = above * (0.55 + 0.45 * smoothstep(0.75, 0.15, y));
    col = mix(col, col * 0.55 + bow * 0.75, bowMask * bowA * 0.55);
    // fluffy cumulus drifting by, white on top, blue-grey underneath
    if (y > -0.06) {
        vec2 uv = d.xz / (y + 0.12) * 0.55 + vec2(time * 0.012, time * 0.004);
        float base = fbm2(uv * 0.8);
        float puff = fbm2(uv * 3.0 + base * 1.8);
        float dens = base * 0.6 + puff * 0.48;
        vec2 toSun = normalize(S.xz + 1e-4) * 0.08;
        float dens2 = fbm2((uv + toSun) * 0.8) * 0.6 + fbm2((uv + toSun) * 3.0 + base * 1.8) * 0.48;
        float cover = smoothstep(0.56, 0.66, dens);
        float lit = clamp((dens - dens2) * 4.0 + 0.6, 0.0, 1.0);
        float core = smoothstep(0.6, 0.85, dens);
        vec3 cloud = mix(vec3(0.62, 0.68, 0.78), vec3(1.0, 0.99, 0.97), lit * (1.0 - core * 0.45));
        cloud += vec3(1.0, 0.96, 0.85) * smoothstep(0.55, 0.6, dens) * (1.0 - smoothstep(0.6, 0.66, dens)) * sq(sd) * 0.5;
        float fade = smoothstep(-0.04, 0.08, y) * (1.0 - 0.4 * smoothstep(0.5, 0.95, y));
        col = mix(col, cloud, cover * fade);
    }
    col = mix(col, vec3(0.7, 0.8, 0.9), smoothstep(-0.02, -0.35, y));
    return col;
}
#else // left out
#define rainbowDay(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- blood moon (a huge red moon over a crimson night)

#if SKY < 0 || SKY == 20
vec3 bloodMoon(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.26, 0.035, 0.03), vec3(0.06, 0.01, 0.014), smoothstep(-0.05, 0.55, y));
    col = mix(col, vec3(0.012, 0.004, 0.008), smoothstep(0.5, 1.0, y));
    col += stars(d, 0.8, time) * vec3(1.0, 0.72, 0.68) * smoothstep(0.08, 0.45, y);
    // a thin red veil drifting over the whole sky
    float veil = softFbm(normalize(d + vec3(time * 0.004, 0.0, 0.0)), 0.6);
    col += vec3(0.22, 0.02, 0.03) * smoothstep(0.45, 0.8, veil) * smoothstep(-0.05, 0.4, y) * (1.0 - smoothstep(0.5, 1.0, y) * 0.6);
    vec3 M = normalize(vec3(0.38, 0.34, -0.86));
    vec3 east, north;
    skyFrame(M, east, north);
    float k = dot(d, M);
    if (k > 0.0) {
        vec2 p = vec2(dot(d, east), dot(d, north)) / k;
        float r = length(p);
        const float R = 0.21;
        float pulse = 0.92 + 0.08 * sin(time * 0.6);
        float h = max(r - R, 0.0);
        col += vec3(0.95, 0.16, 0.05) * exp(-h * 5.0) * 0.45 * pulse + vec3(1.0, 0.34, 0.12) * exp(-h * 30.0) * 0.5;
        if (r < R * 1.02) {
            vec2 q = p / R;
            float z = sqrt(max(0.0, 1.0 - dot(q, q)));
            vec3 nm = vec3(q, z);
            float maria = smoothstep(0.42, 0.62, fbm3(nm * 2.3 + vec3(3.0, 1.0, 0.0)));
            // craters: rings in a scattered grid
            float crater = 0.0;
            vec2 g = q * 4.5;
            vec2 gi = floor(g);
            for (int j = -1; j <= 1; j++) {
                for (int i = -1; i <= 1; i++) {
                    vec2 c = gi + vec2(float(i), float(j));
                    vec3 hh = hash33(vec3(c, 13.0));
                    if (hh.z > 0.55) continue;
                    vec2 cp = c + 0.2 + 0.6 * hh.xy;
                    float cr = 0.12 + 0.25 * hh.z;
                    float dd = length(g - cp) / cr;
                    crater += -0.35 * smoothstep(1.0, 0.6, dd) + 0.25 * exp(-sq((dd - 1.0) / 0.18));
                }
            }
            float shade = 0.5 + 0.5 * z;
            vec3 mc = mix(vec3(1.0, 0.33, 0.16), vec3(0.5, 0.08, 0.05), maria) * shade * (1.0 + crater * 0.5);
            // the umbra: the earth's shadow darkens one side
            mc *= 0.62 + 0.38 * smoothstep(-0.9, 0.7, q.x * 0.8 + q.y * 0.6);
            float disc = 1.0 - smoothstep(R * 0.992, R * 1.004, r);
            col = mix(col, mc * 1.1, disc);
        }
    }
    // thin clouds drifting across, lit red by the moon
    if (y > -0.05) {
        vec2 uv = d.xz / (y + 0.15);
        float c = fbm2(uv * 0.65 + vec2(time * 0.018, time * 0.006));
        float c2 = fbm2(uv * 2.2 - vec2(time * 0.03, 0.0));
        float wisp = smoothstep(0.48, 0.78, c * 0.75 + c2 * 0.3) * smoothstep(0.0, 0.14, y);
        float nearMoon = pow(max(dot(d, M), 0.0), 10.0);
        vec3 cc = mix(vec3(0.1, 0.015, 0.02), vec3(0.95, 0.25, 0.1), nearMoon);
        col = mix(col, cc, wisp * 0.78);
    }
    return col;
}
#else // left out
#define bloodMoon(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- comet (a great comet over the twilight)

#if SKY < 0 || SKY == 21
vec3 cometSky(vec3 d, float time) {
    float y = d.y;
    vec3 Sd = normalize(vec3(-0.86, 0.0, -0.5));
    vec3 dh = normalize(vec3(d.x, 0.0, d.z) + vec3(1e-5));
    float sunSide = pow(0.5 + 0.5 * dot(dh, Sd), 2.5);
    vec3 col = mix(vec3(0.1, 0.13, 0.27), vec3(0.012, 0.018, 0.06), smoothstep(0.0, 0.7, y));
    float glowY = exp(-pow(max(y - 0.02, 0.0) / 0.09, 1.3)) * smoothstep(-0.25, 0.02, y);
    col += mix(vec3(0.05, 0.13, 0.17), vec3(0.78, 0.33, 0.12), sunSide) * glowY * (0.4 + 0.55 * sunSide);
    col += vec3(0.42, 0.2, 0.36) * sunSide * exp(-sq((y - 0.14) / 0.14)) * 0.22;
    col += stars(d, 1.3, time) * smoothstep(0.04, 0.35, y);
    vec3 H = normalize(vec3(-0.25, 0.4, -0.88));
    vec3 east, north;
    skyFrame(H, east, north);
    float k = dot(d, H);
    if (k > 0.0) {
        vec2 p = vec2(dot(d, east), dot(d, north)) / k * 0.58;
        // the tails point away from the sun
        vec2 ax = normalize(vec2(dot(-Sd, east), dot(-Sd, north)) + vec2(0.0, 0.25));
        vec2 ay = vec2(-ax.y, ax.x);
        vec2 q = vec2(dot(p, ax), dot(p, ay));
        float r2 = dot(p, p);
        col += vec3(0.55, 0.95, 0.85) * exp(-r2 / 0.0012) * 0.9 + vec3(1.0) * exp(-r2 / 0.00005) * 2.2;
        col += vec3(0.35, 0.75, 0.7) * exp(-sqrt(r2) * 22.0) * 0.35;
        if (q.x > -0.01) {
            float t = max(q.x, 0.0);
            // the ion tail: straight, narrow and blue, with streamers moving out
            float wi = 0.005 + t * 0.045;
            float ion = exp(-q.y * q.y / (wi * wi)) * exp(-t * 1.3) * smoothstep(-0.01, 0.02, q.x);
            float str = 0.55 + 0.45 * vnoise(vec2(q.y / wi * 2.5, t * 7.0 - time * 0.5));
            col += vec3(0.32, 0.58, 1.0) * ion * str * 1.2;
            // the dust tail: curving away, wide and golden-white, with fine striae
            float bend = t * t * 0.42;
            float yc = q.y - bend;
            float wd = 0.012 + t * 0.15;
            float dust = exp(-yc * yc / (wd * wd)) * exp(-t * 1.6) * smoothstep(-0.01, 0.03, q.x);
            float striae = 0.72 + 0.28 * sin(yc / wd * 7.0 + t * 2.0);
            col += vec3(1.0, 0.9, 0.74) * dust * striae * 1.05;
        }
    }
    return col;
}
#else // left out
#define cometSky(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- sakura (a pastel spring sky with drifting petals)

#if SKY < 0 || SKY == 22
vec3 petals(vec3 d, float time, vec3 col) {
    vec3 east, north;
    skyFrame(d, east, north);
    for (int layer = 0; layer < 2; layer++) {
        float sc = layer == 0 ? 12.0 : 21.0;
        vec3 q = d * sc + vec3(time * (0.9 - 0.3 * float(layer)), -time * (0.45 - 0.15 * float(layer)), time * 0.25 + float(layer) * 17.0);
        vec3 cell = floor(q);
        vec3 h = hash33(cell + float(layer) * 31.0);
        if (h.x > 0.1) continue;
        vec3 o = fract(q) - 0.5 - (h - 0.5) * 0.4;
        vec2 o2 = vec2(dot(o, east), dot(o, north));
        float a = time * (1.0 + h.y * 2.0) + h.z * 6.28;
        o2 = vec2(o2.x * cos(a) - o2.y * sin(a), o2.x * sin(a) + o2.y * cos(a));
        // a petal: an oval with a little notch at its tip, flipping as it turns
        float flip = 0.45 + 0.55 * abs(sin(time * (0.8 + h.z) + h.x * 30.0));
        vec2 e = o2 / vec2(0.24, 0.13 * flip);
        float shape = 1.0 - smoothstep(0.8, 1.0, dot(e, e));
        shape *= smoothstep(0.02, 0.07, length(o2 - vec2(0.24, 0.0)));
        vec3 pc = mix(vec3(1.0, 0.62, 0.76), vec3(1.0, 0.9, 0.94), smoothstep(0.2, -0.15, o2.x) * flip);
        col = mix(col, pc, shape * (layer == 0 ? 0.95 : 0.7));
    }
    return col;
}

vec3 sakuraSky(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(1.0, 0.84, 0.87), vec3(0.8, 0.76, 0.98), smoothstep(0.0, 0.62, y));
    col = mix(col, vec3(0.56, 0.64, 0.96), smoothstep(0.6, 1.0, y));
    vec3 S = normalize(vec3(0.5, 0.3, -0.8));
    float sd = max(dot(d, S), 0.0);
    col += vec3(1.0, 0.95, 0.9) * (pow(sd, 8.0) * 0.22 + pow(sd, 300.0) * 1.1);
    if (y > -0.05) {
        vec2 uv = d.xz / (y + 0.18) * 0.8;
        float c = cloudField(uv, time * 0.6);
        float c2 = cloudField(uv + normalize(S.xz) * 0.12, time * 0.6);
        float cover = smoothstep(0.46, 0.72, c) * smoothstep(-0.03, 0.1, y) * (1.0 - 0.5 * smoothstep(0.6, 0.95, y));
        float lit = clamp((c - c2) * 3.0 + 0.6, 0.0, 1.0);
        vec3 cc = mix(vec3(0.92, 0.72, 0.86), vec3(1.0, 0.97, 0.98), lit);
        col = mix(col, cc, cover * 0.85);
    }
    col = mix(col, vec3(0.95, 0.78, 0.84), smoothstep(-0.02, -0.3, y));
    return petals(d, time, col);
}
#else // left out
#define sakuraSky(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- neon galaxy (a vivid pink and violet nebula band, dark dust clouds, aurora)

#if SKY < 0 || SKY == 23 || SKY == 43
// value noise fbm whose octaves are turned against each other (and against the world axes),
// so no straight lattice edges show where it is thresholded
float nfbm(vec3 p) {
    const mat3 m = mat3(0.0, 0.8, 0.6, -0.8, 0.36, -0.48, -0.6, -0.48, 0.64);
    float s = 0.0, a = 0.5;
    p = m * p;
    for (int i = 0; i < 5; i++) {
        s += a * vnoise3(p);
        p = m * p * 2.02 + vec3(1.7, 9.2, 4.1);
        a *= 0.5;
    }
    return s;
}
#endif // SKY

#if SKY < 0 || SKY == 23
vec3 neonGalaxy(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.035, 0.04, 0.13), vec3(0.008, 0.01, 0.045), smoothstep(-0.1, 0.85, y));
    float t = time * 0.004;
    // a band of glowing gas across the sky, meandering a little
    vec3 wp = d * 1.5 + vec3(t, 0.0, 0.0);
    vec3 wq = vec3(vnoise3(wp), vnoise3(wp + 5.2), vnoise3(wp + 9.7)) - 0.5;
    vec3 q = normalize(d + wq * 0.4);
    vec3 Nn = normalize(vec3(0.532, 0.81, 0.249));
    float bl = dot(q, Nn);
    float band = exp(-bl * bl / 0.05);
    vec3 np = q * 3.2 + vec3(0.0, t, 0.0);
    float n = nfbm(np);
    float g = band * 1.0 + (n - 0.48) * 1.6 - 0.32;
    float dens = smoothstep(0.0, 0.7, g);
    col += vec3(0.16, 0.24, 0.9) * smoothstep(-0.25, 0.25, g) * (1.0 - dens) * 0.3;
    float dk = 0.0;
    // the gas's colour, relief and dust only where there is gas
    if (g > 0.0) {
        // billowy relief: the side of each puff facing the band's core is lit
        float nl = nfbm(np - Nn * (bl / (abs(bl) + 0.06)) * 0.09);
        float lit = clamp((n - nl) * 7.0, -1.0, 1.0);
        // blue, violet and hot pink regions along the band, pink-white where it is densest
        float cn = fbm3(q * 1.7 + vec3(20.0, 3.0, 7.0));
        vec3 c = mix(vec3(0.12, 0.3, 1.0), vec3(0.55, 0.22, 1.0), smoothstep(0.38, 0.47, cn));
        c = mix(c, vec3(1.0, 0.12, 0.62), smoothstep(0.47, 0.56, cn));
        c = mix(c, vec3(1.0, 0.55, 0.88), smoothstep(0.55, 0.95, g) * 0.55);
        col += c * dens * (0.95 + lit * 0.35);
        // puffy clouds of dark dust in front of the glow, with glowing rims
        float dmask = smoothstep(0.05, 0.45, g);
        if (dmask > 0.0) {
            float dust = nfbm(q * 4.2 + vec3(30.0, 11.0, 5.0));
            dk = smoothstep(0.56, 0.66, dust) * dmask;
            float rim = smoothstep(0.5, 0.57, dust) * (1.0 - smoothstep(0.57, 0.64, dust)) * dmask;
            col += c * rim * 0.2;
            col = mix(col, vec3(0.06, 0.02, 0.1) + c * 0.05, dk * 0.88);
        }
    }
    // stars, a few of them big with a soft glow
    col += stars(d, 1.5, time) * (1.0 - dk * 0.85) * 1.2;
    vec3 sp = d * 24.0;
    vec3 cell = floor(sp);
    vec3 h = hash33(cell + 21.0);
    if (h.x < 0.05) {
        vec3 o = fract(sp) - 0.5 - (h - 0.5) * 0.5;
        float r2 = dot(o, o);
        float tw = 0.75 + 0.25 * sin(time * (1.0 + h.z * 2.0) + h.y * 30.0);
        col += mix(vec3(0.8, 0.85, 1.0), vec3(1.0, 0.85, 0.95), h.z) * (exp(-r2 * 900.0) * 1.4 + exp(-r2 * 60.0) * 0.18) * tw * (1.0 - dk * 0.8);
    }
    // green aurora curtains standing low over part of the horizon
    vec3 dh = normalize(vec3(d.x, 0.0, d.z) + vec3(1e-5));
    float side = smoothstep(0.2, 0.8, dot(dh, normalize(vec3(-0.75, 0.0, -0.66))));
    if (side > 0.0 && y > -0.08) {
        float az = atan(d.z, d.x);
        float foot = 0.0 + 0.02 * sin(az * 5.0 + time * 0.12) + 0.012 * sin(az * 11.0 - time * 0.07);
        float hgt = 0.2 + 0.08 * sin(az * 3.0 + time * 0.05);
        float u = (y - foot) / hgt;
        float curtain = smoothstep(-0.2, 0.05, u) * exp(-max(u, 0.0) * 2.2);
        // whole numbers of texture repeats around the circle, so there is no seam behind the curtains
        float rays = texture(Sampler0, vec2(az * (10.0 / 6.2831853) + time * 0.004, 0.37)).g * 0.6 + texture(Sampler0, vec2(az * (26.0 / 6.2831853) - time * 0.003, 0.71)).b * 0.4;
        rays = 0.35 + 0.65 * smoothstep(0.3, 0.75, rays);
        vec3 ac = mix(vec3(0.15, 1.0, 0.4), vec3(0.1, 0.8, 0.85), smoothstep(0.3, 0.85, u));
        ac = mix(ac, vec3(0.35, 0.35, 1.0), smoothstep(0.75, 1.3, u));
        col += ac * curtain * rays * side * (1.0 + 0.5 * exp(-max(u, 0.0) * 6.0)) * smoothstep(-0.08, 0.0, y);
    }
    // magenta glow along the horizon
    col += vec3(0.85, 0.12, 0.55) * exp(-max(y, 0.0) * 10.0) * 0.22 * (1.0 - side * 0.4);
    return col;
}
#else // left out
#define neonGalaxy(d, time) vec3(0.0)
#endif // SKY

// ================================================================ presets 24..33

#if SKY < 0 || SKY == 24 || SKY == 31 || SKY == 32
// a sun (or any bright star) at direction S: a disc of angular radius `size` and a soft glow around it
vec3 sunGlow(vec3 d, vec3 S, float size, vec3 core, vec3 glow) {
    float ang = acos(clamp(dot(d, S), -1.0, 1.0));
    float disc = 1.0 - smoothstep(size * 0.9, size, ang);
    float halo = exp(-ang / size * 0.9) * 0.55 + exp(-ang * 3.0) * 0.25;
    return core * disc + glow * halo;
}
#endif // SKY

// ---------------------------------------------------------------- twin suns (a desert dusk with two suns)

#if SKY < 0 || SKY == 24
vec3 twinSuns(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.98, 0.62, 0.34), vec3(0.55, 0.32, 0.45), smoothstep(0.0, 0.35, y));
    col = mix(col, vec3(0.12, 0.10, 0.26), smoothstep(0.3, 0.95, y));
    col = mix(col, vec3(0.62, 0.36, 0.22), smoothstep(0.02, -0.25, y));
    vec3 A = normalize(vec3(-0.55, 0.10, -0.83));
    vec3 B = normalize(vec3(-0.30, 0.17, -0.95));
    col += sunGlow(d, A, 0.055, vec3(1.6, 1.25, 0.8), vec3(1.0, 0.55, 0.25));
    col += sunGlow(d, B, 0.035, vec3(1.5, 1.05, 0.9), vec3(0.95, 0.45, 0.35));
    // dust drifting in bands low over the horizon
    float band = fbm2(vec2(atan(d.z, d.x) * 3.0 + time * 0.01, y * 14.0));
    col = mix(col, col * vec3(1.08, 0.9, 0.78), smoothstep(0.4, 0.8, band) * smoothstep(0.35, 0.0, abs(y - 0.06)) * 0.6);
    col += stars(d, 0.35, time) * smoothstep(0.55, 0.95, y) * 0.6;
    return col;
}
#else // left out
#define twinSuns(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- underwater (looking up from the sea floor)

#if SKY < 0 || SKY == 25
vec3 underwaterSky(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.0, 0.05, 0.09), vec3(0.02, 0.32, 0.42), smoothstep(-0.4, 0.9, y));
    if (y > 0.0) {
        // the waves overhead: rippling caustics, and the bright window straight up
        vec2 uv = d.xz / (y + 0.08) * 1.4;
        float w1 = vnoise(uv * 2.2 + vec2(time * 0.35, time * 0.2));
        float w2 = vnoise(uv * 3.1 - vec2(time * 0.27, -time * 0.31));
        float caustic = pow(1.0 - abs(w1 - w2), 7.0);
        col += vec3(0.35, 0.8, 0.85) * caustic * smoothstep(0.1, 0.8, y) * 0.55;
        col += vec3(0.5, 0.85, 0.9) * smoothstep(0.82, 0.98, y) * 0.5;
    }
    // shafts of light slanting down
    float ang = atan(d.z, d.x);
    float rays = vnoise(vec2(ang * 9.0 + time * 0.08, 0.0)) * vnoise(vec2(ang * 23.0 - time * 0.05, 3.0));
    col += vec3(0.25, 0.6, 0.65) * rays * rays * smoothstep(-0.3, 0.5, y) * (1.0 - smoothstep(0.5, 0.95, y)) * 0.8;
    // bubbles rising
    vec3 bp = d * 60.0 - vec3(0.0, time * 0.9, 0.0);
    vec3 h = hash33(floor(bp));
    if (h.x < 0.05) {
        float dist = length(fract(bp) - 0.5 - (h.yzx - 0.5) * 0.5);
        float r = 0.08 + 0.06 * h.y;
        col += vec3(0.6, 0.9, 1.0) * (smoothstep(r, r * 0.6, dist) - smoothstep(r * 0.6, 0.0, dist) * 0.6) * 0.7;
    }
    return col;
}
#else // left out
#define underwaterSky(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- code rain (green glyphs falling on black)

#if SKY < 0 || SKY == 26
vec3 codeRain(vec3 d, float time) {
    float ang = atan(d.z, d.x) / (2.0 * PI) + 0.5;
    float hgt = d.y / max(length(d.xz), 0.05);
    const float COLS = 160.0;
    float cx = floor(ang * COLS);
    float seed = hash12(vec2(cx, 7.0));
    float gy = hgt / 0.06;
    float row = floor(gy);
    float fall = time * (0.6 + 1.6 * seed) * 6.0 + seed * 100.0;
    float trailLen = 14.0 + 16.0 * hash12(vec2(cx, 3.0));
    float period = trailLen + 20.0 + 30.0 * seed;
    float k = mod(row + fall, period);
    float trail = k < trailLen ? 1.0 - k / trailLen : 0.0;
    float head = k < 1.0 ? 1.0 : 0.0;
    // the glyph: a 5 x 7 grid of random dots that changes now and then
    vec2 f = vec2(fract(ang * COLS), fract(gy));
    vec2 g = floor(f * vec2(5.0, 7.0));
    float change = floor(time * (2.0 + 6.0 * seed) + hash12(vec2(cx, row)) * 10.0);
    float bit = step(0.5, hash13(vec3(g, cx * 31.0 + row * 7.0 + change)));
    float inside = step(0.12, f.x) * step(f.x, 0.88) * step(0.08, f.y) * step(f.y, 0.92);
    float fade = 1.0 - smoothstep(0.75, 0.98, abs(d.y));
    vec3 col = vec3(0.0, 0.015, 0.005) + vec3(0.0, 0.08, 0.03) * (1.0 - abs(d.y));
    col += (vec3(0.1, 1.0, 0.35) * pow(trail, 1.5) + vec3(0.8, 1.0, 0.85) * head) * bit * inside * fade;
    return col;
}
#else // left out
#define codeRain(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- pixel sky (blocky clouds, a square sun and moon)

#if SKY < 0 || SKY == 27
vec3 pixelSky(vec3 d, float time, vec3 sun) {
    float y = d.y;
    float yq = floor(y * 24.0) / 24.0;
    vec3 S = normalize(sun);
    float day = smoothstep(-0.15, 0.15, S.y);
    vec3 dayCol = mix(vec3(0.62, 0.78, 1.0), vec3(0.36, 0.56, 0.98), smoothstep(0.0, 0.8, yq));
    vec3 nightCol = mix(vec3(0.06, 0.08, 0.18), vec3(0.02, 0.03, 0.08), smoothstep(0.0, 0.8, yq));
    vec3 col = mix(nightCol, dayCol, day);
    // square stars at night
    vec3 sp = d * 90.0;
    vec3 sh = hash33(floor(sp) + 3.0);
    vec3 sf = abs(fract(sp) - 0.5);
    if (sh.x < 0.02 && max(sf.x, max(sf.y, sf.z)) < 0.2) col += vec3(0.9) * (1.0 - day) * step(0.0, y);
    // a square sun, and the square moon opposite
    for (int i = 0; i < 2; i++) {
        vec3 C = i == 0 ? S : -S;
        float k = dot(d, C);
        if (k <= 0.0) continue;
        vec3 east, north;
        skyFrame(C, east, north);
        vec2 p = vec2(dot(d, east), dot(d, north)) / k;
        float m = max(abs(p.x), abs(p.y));
        vec3 c = i == 0 ? vec3(1.6, 1.5, 1.0) : vec3(0.85, 0.88, 0.95);
        col = mix(col, c, step(m, i == 0 ? 0.09 : 0.06));
        col += c * 0.25 * (1.0 - smoothstep(0.09, 0.25, m)) * (i == 0 ? day : 1.0 - day);
    }
    // blocky clouds, sliding by
    if (y > 0.02) {
        vec2 uv = d.xz / y * 4.0 + vec2(time * 0.15, 0.0);
        vec2 cell = floor(uv);
        float c = step(0.58, vnoise(cell * 0.35 + 11.0));
        vec3 cc = mix(vec3(0.2, 0.22, 0.3), vec3(1.0), day);
        col = mix(col, cc, c * 0.92 * smoothstep(0.02, 0.15, y));
    }
    return col;
}
#else // left out
#define pixelSky(d, time, sun) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- supernova (a star blowing apart, again and again)

#if SKY < 0 || SKY == 28
vec3 supernovaSky(vec3 d, float time) {
    vec3 col = spaceBackground(d, time) * 0.6 + stars(d, 1.0, time);
    vec3 N = normalize(vec3(0.45, 0.42, -0.79));
    float c = clamp(dot(d, N), -1.0, 1.0);
    float ang = acos(c);
    float t = fract(time / 40.0);
    float R = 0.05 + t * 0.55;
    float shellW = 0.02 + 0.05 * t;
    // the wobble is 0..0.08: further than 4.5 widths from that range the shell adds nothing
    if (abs(ang - R - 0.04) < 0.04 + shellW * 4.5) {
        float wob = fbm3(d * 6.0 + vec3(time * 0.05)) * 0.08;
        float shell = exp(-sq((ang - R - wob) / shellW));
        col += mix(vec3(1.0, 0.85, 0.6), vec3(0.4, 0.5, 1.0), t) * shell * (1.2 - t) * 1.4;
    }
    float inside = smoothstep(R + 0.02, R - 0.1, ang);
    if (inside > 0.0) {
        col += vec3(1.0, 0.35, 0.55) * smoothstep(0.55, 0.85, fbm3(d * 14.0 + vec3(0.0, time * 0.03, 0.0))) * inside * (1.0 - t) * 1.2;
        col += vec3(0.4, 0.7, 1.0) * smoothstep(0.6, 0.9, fbm3(d * 9.0 + 3.0)) * inside * 0.5;
    }
    // the core: a flash at the start, then a pulsar with its two beams
    float pulse = 0.6 + 0.4 * sin(time * 9.0);
    col += vec3(0.85, 0.92, 1.0) * exp(-ang * 60.0) * (2.0 + 6.0 * exp(-t * 40.0)) * pulse;
    vec3 east, north;
    skyFrame(N, east, north);
    vec2 p = vec2(dot(d, east), dot(d, north));
    float a = time * 1.5;
    float across = dot(p, vec2(-sin(a), cos(a)));
    col += vec3(0.6, 0.8, 1.0) * exp(-across * across * 3600.0) * exp(-length(p) * 6.0) * step(0.0, c) * 0.8;
    col += vec3(0.9, 0.85, 1.0) * exp(-t * 60.0) * 0.6;
    return col;
}
#else // left out
#define supernovaSky(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- void rift (a glowing crack across the sky)

#if SKY < 0 || SKY == 29
vec3 voidRift(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.05, 0.02, 0.08), vec3(0.01, 0.0, 0.02), smoothstep(-0.1, 0.9, y));
    col += stars(d, 0.6, time) * vec3(0.8, 0.7, 1.0) * 0.7;
    vec3 A = normalize(vec3(0.2, 0.9, 0.35));
    vec3 B = normalize(cross(A, vec3(1.0, 0.0, 0.0)));
    vec3 C = cross(A, B);
    float s = dot(d, A);
    float u = atan(dot(d, B), dot(d, C));
    float jag = (fbm2(vec2(u * 6.0, time * 0.05)) - 0.5) * 0.12 + (vnoise(vec2(u * 40.0, time * 0.3)) - 0.5) * 0.02;
    float width = 0.012 + 0.03 * smoothstep(0.3, 0.8, fbm2(vec2(u * 2.0 + 5.0, time * 0.03)));
    float dist = abs(s - jag);
    float flick = 0.85 + 0.15 * sin(time * 7.0 + u * 13.0);
    col += vec3(0.55, 0.15, 1.0) * exp(-dist * 6.0) * 0.5;
    col += vec3(0.85, 0.35, 1.0) * exp(-dist / (width * 3.0)) * flick;
    float wisp = fbm3(d * 5.0 + vec3(time * 0.08, 0.0, -time * 0.05));
    col += vec3(0.45, 0.1, 0.8) * smoothstep(0.55, 0.85, wisp) * exp(-dist * 4.0) * 0.8;
    col = mix(col, vec3(1.0, 0.92, 1.0), smoothstep(width, width * 0.2, dist));
    return col;
}
#else // left out
#define voidRift(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- frozen night (a cold moon with its halo, snow)

#if SKY < 0 || SKY == 30
vec3 frozenNight(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.16, 0.24, 0.38), vec3(0.03, 0.06, 0.14), smoothstep(-0.05, 0.7, y));
    col += stars(d, 0.9, time) * vec3(0.8, 0.9, 1.0) * smoothstep(0.05, 0.4, y);
    vec3 M = normalize(vec3(-0.3, 0.45, -0.84));
    float ang = acos(clamp(dot(d, M), -1.0, 1.0));
    const float R = 0.045;
    col += vec3(0.6, 0.75, 1.0) * exp(-max(ang - R, 0.0) * 18.0) * 0.35;
    // the 22 degree halo of ice crystals around the moon
    col += vec3(0.75, 0.85, 1.0) * exp(-sq((ang - 0.384) / 0.018)) * 0.22;
    if (ang < R) {
        vec3 east, north;
        skyFrame(M, east, north);
        vec2 q = vec2(dot(d, east), dot(d, north)) / sin(R);
        float z = sqrt(max(0.0, 1.0 - dot(q, q)));
        float maria = smoothstep(0.45, 0.65, fbm3(vec3(q, z) * 3.0));
        col = mix(vec3(0.92, 0.96, 1.0), vec3(0.7, 0.76, 0.86), maria) * (0.75 + 0.25 * z);
    }
    col += vec3(0.25, 0.35, 0.5) * (1.0 - smoothstep(0.0, 0.25, abs(y))) * 0.4;
    // snow drifting down
    vec3 sp = d * 45.0 + vec3(time * 0.6, time * 1.4, time * 0.3);
    vec3 h = hash33(floor(sp) + 5.0);
    if (h.x < 0.08) {
        float dist = length(fract(sp) - 0.5 - (h.yzx - 0.5) * 0.5);
        col += vec3(0.9, 0.95, 1.0) * smoothstep(0.09, 0.0, dist) * 0.8;
    }
    return col;
}
#else // left out
#define frozenNight(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- tropical day (deep blue, fluffy clouds)

#if SKY < 0 || SKY == 31
vec3 tropicalDay(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.62, 0.86, 0.98), vec3(0.12, 0.48, 0.92), smoothstep(0.0, 0.7, y));
    col = mix(col, vec3(0.78, 0.9, 0.98), 1.0 - smoothstep(0.0, 0.12, abs(y)));
    vec3 S = normalize(vec3(0.3, 0.75, -0.6));
    col += sunGlow(d, S, 0.03, vec3(2.0, 1.9, 1.6), vec3(0.6, 0.54, 0.36));
    if (y > 0.0) {
        vec2 uv = d.xz / (y + 0.12) * 0.9 + vec2(time * 0.012, time * 0.004);
        float n = fbm2(uv * 1.3);
        float cloud = smoothstep(0.5, 0.72, n * 0.8 + fbm2(uv * 4.5 + 3.0) * 0.3);
        vec3 cc = mix(vec3(0.72, 0.78, 0.86), vec3(1.0), smoothstep(0.45, 0.9, n));
        cc += vec3(0.25, 0.2, 0.1) * pow(max(dot(d, S), 0.0), 6.0);
        col = mix(col, cc, cloud * smoothstep(0.0, 0.1, y) * 0.95);
    }
    return col;
}
#else // left out
#define tropicalDay(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- toxic (acid-green clouds, a sickly sun, spores)

#if SKY < 0 || SKY == 32
vec3 toxicSky(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.42, 0.55, 0.06), vec3(0.06, 0.12, 0.03), smoothstep(-0.05, 0.75, y));
    vec2 uv = d.xz / (abs(y) + 0.2);
    float n = fbm2(uv * 0.8 + vec2(time * 0.02, -time * 0.015) + fbm2(uv * 1.5 - time * 0.01) * 1.2);
    col = mix(col, vec3(0.55, 0.85, 0.1), smoothstep(0.45, 0.85, n) * 0.55);
    col = mix(col, vec3(0.03, 0.06, 0.02), smoothstep(0.55, 0.3, n) * 0.35 * smoothstep(0.0, 0.5, y));
    vec3 S = normalize(vec3(0.6, 0.3, -0.74));
    col += sunGlow(d, S, 0.05, vec3(0.85, 1.4, 0.3), vec3(0.45, 0.9, 0.1));
    vec3 sp = d * 55.0 - vec3(0.0, time * 0.8, 0.0);
    vec3 h = hash33(floor(sp) + 9.0);
    if (h.x < 0.05) {
        float dist = length(fract(sp) - 0.5 - (h.yzx - 0.5) * 0.5);
        col += vec3(0.6, 1.0, 0.2) * smoothstep(0.12, 0.0, dist) * (0.5 + 0.5 * sin(time * 3.0 + h.y * 30.0));
    }
    return col;
}
#else // left out
#define toxicSky(d, time) vec3(0.0)
#endif // SKY

// ---------------------------------------------------------------- ender void (the End's purple and teal swirl)

#if SKY < 0 || SKY == 33
vec3 enderVoid(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.06, 0.02, 0.09), vec3(0.01, 0.01, 0.03), smoothstep(-0.2, 0.8, y));
    vec3 q = d * 2.2;
    float a = time * 0.03;
    q.xz = mat2(cos(a), -sin(a), sin(a), cos(a)) * q.xz;
    col += vec3(0.32, 0.08, 0.42) * smoothstep(0.45, 0.8, fbm3(q + vec3(0.0, time * 0.02, 0.0))) * 0.9;
    col += vec3(0.04, 0.32, 0.3) * smoothstep(0.5, 0.85, fbm3(q * 1.7 + vec3(5.0, -time * 0.015, 2.0))) * 0.6;
    col += stars(d, 0.7, time) * vec3(0.85, 0.75, 1.0) * 0.8;
    vec3 sp = d * 80.0 + vec3(time * 0.4, time * 0.25, -time * 0.3);
    vec3 h = hash33(floor(sp) + 21.0);
    if (h.x < 0.05) {
        float dist = length(fract(sp) - 0.5 - (h.yzx - 0.5) * 0.5);
        vec3 pc = mix(vec3(0.3, 1.0, 0.85), vec3(0.75, 0.35, 1.0), h.z);
        col += pc * smoothstep(0.1, 0.0, dist) * (0.5 + 0.5 * sin(time * 2.5 + h.y * 40.0));
    }
    return col;
}
#else // left out
#define enderVoid(d, time) vec3(0.0)
#endif // SKY

#moj_import <move-visuals:sky_weather.glsl>
#moj_import <move-visuals:sky_wonders.glsl>

// The tint as picked: its hue recolours the sky, as strongly as the colour is saturated (white keeps the sky's own
// colours, a full colour gives all of it that hue), and its brightness darkens the sky. light = Brightness x
// (1 - Darkness). CustomSky.tinted does the same for the fog and the reflections.
vec3 tintSky(vec3 col, vec3 tintCol, float light) {
    float v = max(max(tintCol.r, tintCol.g), tintCol.b);
    if (v <= 0.0) return vec3(0.0);
    float sat = 1.0 - min(min(tintCol.r, tintCol.g), tintCol.b) / v;
    if (sat > 0.002) {
        // the sky's own light in the tint's hue (the "color" blend mode: hue and saturation of the tint, luminance of
        // the sky), pulled towards grey where that would leave 0..1 and white where the sky is brighter than white
        const vec3 W = vec3(0.299, 0.587, 0.114);
        vec3 hue = tintCol / v;
        float l = dot(col, W);
        vec3 c = hue + (l - dot(hue, W));
        float lo = min(min(c.r, c.g), c.b), hi = max(max(c.r, c.g), c.b);
        if (lo < 0.0) c = l + (c - l) * (l / (l - lo));
        if (hi > 1.0) c = l + (c - l) * (l >= 1.0 ? 0.0 : (1.0 - l) / (hi - l));
        col = mix(col, c, sat);
    }
    return col * (v * light);
}

void skyMain() {
    vec3 d = normalize(dir);
#ifdef SKY_PRESET
    // built for the one sky in use: every other sky drops out of the program, which then runs much faster
    // (with all of them in, the card keeps room for the heaviest one whatever sky it draws)
    const int preset = SKY_PRESET;
#else
    int preset = int(params.x);
#endif
    float time = params.y;
    vec3 col;
    // the custom sky is always fully opaque (it must win over resource-pack skies);
    // tint.a carries the rain level for it, or the blend for the additive aurora overlay (preset 99)
    float alpha = 1.0;
    if (preset == 0) col = cosmos(d, time);
    else if (preset == 1) col = auroraNight(d, time);
    else if (preset == 2) col = sunset(d, time, sunDir);
    else if (preset == 3) col = dream(d, time);
    else if (preset == 4) col = deepNight(d, time);
    else if (preset == 5) col = blackHole(d, time);
    else if (preset == 6) col = nebula(d, time);
    else if (preset == 7) col = galaxy(d, time);
    else if (preset == 8) col = meteorShower(d, time);
    else if (preset == 9) col = wormhole(d, time);
    else if (preset == 10) col = goldenClouds(d, time, sunDir);
    else if (preset == 11) col = storm(d, time);
    else if (preset == 12) col = eclipse(d, time);
    else if (preset == 13) col = synthwave(d, time);
    else if (preset == 14) col = inferno(d, time);
    else if (preset == 15) col = goldenEnergy(d, time);
    else if (preset == 16) col = milkyWay(d, time);
    else if (preset == 17) col = gasGiant(d, time);
    else if (preset == 18) col = starryNight(d, time);
    else if (preset == 19) col = rainbowDay(d, time);
    else if (preset == 20) col = bloodMoon(d, time);
    else if (preset == 21) col = cometSky(d, time);
    else if (preset == 22) col = sakuraSky(d, time);
    else if (preset == 23) col = neonGalaxy(d, time);
    else if (preset == 24) col = twinSuns(d, time);
    else if (preset == 25) col = underwaterSky(d, time);
    else if (preset == 26) col = codeRain(d, time);
    else if (preset == 27) col = pixelSky(d, time, sunDir);
    else if (preset == 28) col = supernovaSky(d, time);
    else if (preset == 29) col = voidRift(d, time);
    else if (preset == 30) col = frozenNight(d, time);
    else if (preset == 31) col = tropicalDay(d, time);
    else if (preset == 32) col = toxicSky(d, time);
    else if (preset == 33) col = enderVoid(d, time);
    else if (preset >= 34 && preset <= 37) col = weatherSky(preset, d, time);
    else if (preset >= 38 && preset <= 47) col = wonderSky(preset, d, time);
    else if (preset == 99) { col = auroraEx(d, time, 1.0, sunDir); alpha = tint.a; }
    else col = stars(d, 1.2, time);
    bool space = preset == 5 || preset == 6 || preset == 7 || preset == 8 || preset == 9 || preset == 12 || preset == 16 || preset == 17 || preset == 28;
    if (space) col = vec3(1.0) - exp(-col * 1.35);   // HDR tone map for the space skies
    if (preset == 99) col *= tint.rgb;   // the overlay's colour
    else col = tintSky(col, tint.rgb, (fract(params.x) - 0.25) * 4.0);
    if (preset != 99) {
        // rain darkens and greys the sky a little, it never lets another sky through
        float rain = tint.a;
        float l = dot(col, vec3(0.299, 0.587, 0.114));
        col = mix(col, vec3(l) * 0.75, rain * 0.45) * (1.0 - rain * 0.3);
        // melt the horizon into the fog colour (the vanilla fog is tinted to this sky's horizon)
        float h = 1.0 - smoothstep(0.0, 0.22, abs(d.y + 0.02));
        col = mix(col, FogColor.rgb, h * 0.35 * FogColor.a * step(d.y, 0.25));
    }
    fragColor = vec4(col, alpha) * ColorModulator;
}

void main() {
    float lon = (texCoord.x - 0.5) * 6.2831853;
    float lat = (texCoord.y - 0.5) * 3.14159265;
    dir = vec3(cos(lat) * cos(lon), sin(lat), cos(lat) * sin(lon));
    // the preset and, in the fraction, the light: the same as the dome's first texture coordinate (CustomSky.skyParam)
    params = vec2(SkyProbe.y + 0.25 + SkyProbe.z * 0.25, CameraPos.w);
    tint = SkyTint;
    sunDir = SunDir.xyz;
    skyMain();
}
