// Skies that fill the whole view: glowing matter in strong colours that keeps moving.
// Uses the helpers of the shader that includes it (hashes, value noise, fbm3, skyFrame, stars).

#if SKY < 0 || SKY == 38 || SKY == 39 || SKY == 42 || SKY == 43 || SKY == 45 || SKY == 47
const float TAU = 6.2831853;
#endif // SKY

#if SKY < 0 || SKY == 40 || SKY == 41
// The nearest cell of a 3D Voronoi pattern: xyz = its random numbers, w = about how far its border is;
// centre = the way from here to the middle of the cell.
vec4 cellAt(vec3 p, out vec3 centre) {
    vec3 ip = floor(p), fp = fract(p);
    float d1 = 9.0, d2 = 9.0;
    vec3 c1 = vec3(0.0), id = vec3(0.0);
    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
        vec3 g = vec3(float(x), float(y), float(z));
        vec3 h = hash33(ip + g);
        vec3 r = g + 0.05 + h * 0.9 - fp;
        float dd = dot(r, r);
        if (dd < d1) { d2 = d1; d1 = dd; c1 = r; id = h; }
        else if (dd < d2) d2 = dd;
    }
    centre = c1;
    return vec4(id, (sqrt(d2) - sqrt(d1)) * 0.6);
}
#endif // SKY

#if SKY < 0 || SKY == 40 || SKY == 42 || SKY == 44 || SKY == 45
// sparks carried by a wind: small glowing points, a new set in every cell
float sparks(vec3 d, float scale, vec3 wind, float chance, float time) {
    vec3 q = d * scale - wind;
    vec3 h = hash33(floor(q));
    if (h.x > chance) return 0.0;
    vec3 o = fract(q) - 0.5 - (h.yzx - 0.5) * 0.5;
    return exp(-dot(o, o) * 75.0) * (0.55 + 0.45 * sin(time * (3.0 + 6.0 * h.y) + h.z * 40.0));
}
#endif // SKY

#if SKY < 0 || SKY == 38
// a lightning bolt in the plane of the sky: jagged, brightest at its core, with two forks
float skyBolt(vec2 p, float seed, float top) {
    if (p.y > top || abs(p.x) > 0.6) return 0.0;
    float y = p.y;
    float x = (vnoise(vec2(y * 7.0, seed)) - 0.5) * 0.34 + (vnoise(vec2(y * 26.0, seed + 4.0)) - 0.5) * 0.09
            + (vnoise(vec2(y * 80.0, seed + 7.0)) - 0.5) * 0.02;
    float e = abs(p.x - x);
    float b = 0.0016 / (e + 0.0009) * smoothstep(0.35, 0.0, e);
    for (int i = 0; i < 2; i++) {
        float fi = float(i);
        float from = top * (0.72 - 0.34 * fi);
        float down = from - y;
        if (down < 0.0 || down > 0.34) continue;
        float s = i == 0 ? 1.0 : -1.0;
        float bx = x + s * down * (0.75 - down * 0.7) + (vnoise(vec2(y * 40.0, seed + 11.0 + fi)) - 0.5) * 0.07 * smoothstep(0.0, 0.1, down);
        float be = abs(p.x - bx);
        b += 0.0008 / (be + 0.0009) * smoothstep(0.2, 0.0, be) * (1.0 - down / 0.34);
    }
    return b;
}

// ---------------------------------------------------------------- plasma storm: violet clouds woven with lightning
vec3 plasmaStorm(vec3 d, float time) {
    float t = time * 0.05;
    vec3 p = d * 1.7;
    vec3 w = vec3(vnoise3(p + vec3(t, 0.0, 0.0)), vnoise3(p + vec3(7.3, t * 0.8, 2.1)), vnoise3(p + vec3(1.7, 4.4, -t))) - 0.5;
    vec3 cp = p * 1.5 + w * 1.7 + vec3(0.0, t * 0.5, 0.0);
    float body = fbm3(cp) / 0.9375;
    float curl = fbm3(cp * 2.3 + body * 2.4 + vec3(4.0, -t, 0.0)) / 0.9375;
    float puff = smoothstep(0.3, 0.74, body * 0.62 + curl * 0.38);
    vec3 col = mix(vec3(0.012, 0.005, 0.04), vec3(0.17, 0.045, 0.4), puff);
    col = mix(col, vec3(0.62, 0.13, 0.86), smoothstep(0.45, 0.95, puff) * 0.7);
    col += vec3(0.95, 0.3, 0.75) * pow(puff, 4.0) * smoothstep(0.45, 0.7, curl) * 0.55;
    col += vec3(0.05, 0.12, 0.42) * smoothstep(0.55, 0.2, body) * smoothstep(0.35, 0.65, curl);
    // arcs crawling over the clouds: the jagged zero lines of a noise, crackling patch by patch
    vec3 q = p * 1.15 + w * 1.5;
    vec3 jag = vec3(vnoise3(q * 7.0), vnoise3(q * 7.0 + 13.0), vnoise3(q * 16.0 + 5.0)) - 0.5;
    float n1 = vnoise3(q * 1.7 + jag * 0.22 + vec3(0.0, t * 1.6, 0.0)) - 0.5;
    float n2 = vnoise3(q * 2.9 + jag * 0.3 + vec3(9.0, 0.0, -t * 2.2)) - 0.5;
    float live = vnoise3(p * 1.4 + vec3(0.0, 0.0, time * 0.55));
    float crackle = 0.7 + 0.3 * sin(time * 17.0 + live * 40.0);
    // no thinner than a pixel, so they never break up into dots
    float w1 = fwidth(n1), w2 = fwidth(n2);
    float a1 = 0.014 / (max(abs(n1) - w1 * 0.6, 0.0) + 0.0045 + w1 * 0.15) * smoothstep(0.3, 0.68, live) * crackle;
    float a2 = 0.009 / (max(abs(n2) - w2 * 0.6, 0.0) + 0.0045 + w2 * 0.15) * smoothstep(0.62, 0.32, live);
    col += vec3(0.62, 0.3, 1.0) * a1 + vec3(0.25, 0.55, 1.0) * a2;
    col += vec3(0.95, 0.9, 1.0) * (a1 * a1 * 0.2 + a2 * a2 * 0.2);
    // bolts to the ground, three places in turn, each lighting the clouds around it
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float len = 1.5 + fi * 0.45;
        float at = time / len + fi * 0.37;
        float slot = floor(at), ft = (at - slot) * len;
        if (ft > 0.9) continue;
        float az = hash12(vec2(slot, 8.1 + fi * 3.0)) * TAU;
        float flash = exp(-ft * 4.0) * (0.6 + 0.4 * step(0.5, fract(ft * 9.0)));
        vec3 c = normalize(vec3(cos(az), 0.3, sin(az))), ce, cn;
        float k = dot(d, c);
        if (k < 0.2) continue;
        skyFrame(c, ce, cn);
        vec2 bp = vec2(dot(d, ce), dot(d, cn)) / k;
        col += vec3(0.55, 0.35, 1.0) * flash * exp(-dot(bp, bp) * 2.2) * (0.2 + puff * 0.8);
        float b = skyBolt(bp, slot + fi * 17.0, 0.55);
        col += (vec3(0.6, 0.4, 1.0) * min(b, 2.0) + vec3(1.0) * smoothstep(0.5, 1.3, b)) * flash * 1.5;
    }
    return col;
}
#else // left out
#define plasmaStorm(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 39
// ---------------------------------------------------------------- hyperspace: a jump through a tunnel of light
vec3 hyperspace(vec3 d, float time) {
    vec3 A = normalize(vec3(-0.35, 0.42, 0.88)), e, n;
    skyFrame(A, e, n);
    float along = dot(d, A);
    vec2 r2 = vec2(dot(d, e), dot(d, n));
    float rad = max(length(r2), 1e-4);
    float s = along / rad;               // how far down the tunnel this ray meets its wall
    float phi = atan(r2.y, r2.x);
    vec2 around = r2 / rad;
    // the wall: clouds of light torn into streaks
    float twist = s * 0.12;
    vec2 ar = vec2(around.x * cos(twist) - around.y * sin(twist), around.x * sin(twist) + around.y * cos(twist));
    float g = fbm3(vec3(ar * 2.6, s * 0.34 + time * 0.9)) / 0.9375;
    float g2 = vnoise3(vec3(ar * 7.0, s * 0.55 + time * 2.1));
    float wall = smoothstep(0.38, 0.8, g * 0.72 + g2 * 0.28);
    float near = 1.0 / (1.0 + s * s * 0.22);
    vec3 col = mix(vec3(0.004, 0.014, 0.08), vec3(0.02, 0.24, 0.95), wall) * (0.4 + 0.6 * near);
    col += vec3(0.1, 0.75, 1.0) * pow(wall, 3.0) * near * 0.55;
    col += vec3(0.3, 0.12, 0.85) * smoothstep(0.5, 0.85, g2) * wall * 0.5;
    // stars drawn out into lines
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float sectors = 70.0 + fi * 58.0;
        float x = phi / TAU * sectors;
        float cell = mod(floor(x), sectors);
        vec3 h = hash33(vec3(cell, fi * 7.0, 3.0));
        float zz = s * (0.32 + 0.1 * fi) + time * (0.75 + 0.8 * h.y) + h.z * 9.0;
        vec3 h2 = hash33(vec3(cell, fi * 7.0, floor(zz)));
        if (h2.x > 0.62) continue;
        float f = fract(zz);
        float len = 0.3 + 0.6 * h2.y;
        float streak = smoothstep(0.0, len, f) * smoothstep(len + 0.06, len, f);
        float across = (fract(x) - 0.5 - (h.x - 0.5) * 0.5) * rad / sectors * 70.0;
        float line = exp(-across * across * 420.0) + 0.16 * exp(-across * across * 34.0);
        vec3 c = mix(vec3(0.16, 0.45, 1.0), vec3(0.75, 0.93, 1.0), h2.z);
        c = mix(c, vec3(0.72, 0.45, 1.0), step(0.8, h2.z) * 0.8);
        col += c * line * streak * (1.5 - 0.3 * fi) * smoothstep(0.02, 0.35, rad);
    }
    // the bright mouth of the tunnel ahead, a dimmer one behind
    float ahead = acos(clamp(along, -1.0, 1.0));
    float flick = 0.94 + 0.06 * sin(time * 9.0);
    col += vec3(0.35, 0.65, 1.0) * exp(-ahead * 4.2) * 1.1 * flick;
    col += vec3(1.0) * exp(-ahead * ahead * 120.0) * 1.4 * flick;
    col += vec3(0.25, 0.3, 0.9) * exp(-(PI - ahead) * 3.5) * 0.6;
    return vec3(1.0) - exp(-col * 1.25);
}
#else // left out
#define hyperspace(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 40
// ---------------------------------------------------------------- magma: a dark crust breaking over molten rock
vec3 magmaSky(vec3 d, float time) {
    float t = time * 0.02;
    vec3 p = d * 3.1 + vec3(0.0, -t, 0.0);
    vec3 w = vec3(vnoise3(p * 2.1), vnoise3(p * 2.1 + 5.3), vnoise3(p * 2.1 + 9.1)) - 0.5;
    vec3 centre;
    vec4 c = cellAt(p + w * 0.75, centre);
    float rock = fbm3(p * 4.2 + c.xyz * 7.0) / 0.9375;
    // how hot this part of the crust is, slowly wandering; the horizon is always hot
    float heat = vnoise3(d * 1.6 + vec3(0.0, time * 0.05, 3.0)) * 0.75 + vnoise3(d * 3.7 - vec3(time * 0.07, 0.0, 0.0)) * 0.25;
    heat = clamp(heat * 1.35 - 0.12 + 0.16 * exp(-max(d.y, 0.0) * 5.0), 0.0, 1.0);
    float pulse = 0.85 + 0.15 * sin(time * 1.1 + heat * 9.0);
    float flow = vnoise3(p * 5.5 + vec3(0.0, time * 0.25, time * 0.1));
    float churn = fbm3(p * 3.1 + w * 3.0 + vec3(0.0, time * 0.12, -time * 0.05)) / 0.9375;
    float edge = c.w + (flow - 0.5) * 0.04 + (churn - 0.5) * 0.1;
    float crack = 1.0 - smoothstep(0.0, 0.05 + 0.13 * heat, edge);
    float glow = exp(-max(edge, 0.0) * (13.0 - 7.5 * heat));
    // thin veins across the plates
    float vein = abs(vnoise3(p * 3.4 + w * 2.0) - 0.5);
    float thin = 0.012 / (vein + 0.012) * smoothstep(0.35, 0.8, heat) * smoothstep(0.35, 0.0, edge);
    // the crust: rough stone lit from the cracks
    vec3 col = vec3(0.05, 0.028, 0.026) * (0.25 + 1.5 * rock * rock) * (0.7 + 0.6 * c.y);
    col += vec3(0.75, 0.09, 0.01) * glow * (0.25 + heat) * (0.3 + rock * 1.1) * pulse;
    col += vec3(1.0, 0.3, 0.03) * thin * 0.55;
    float melt = crack * (0.5 + 0.7 * heat) * (0.35 + 1.0 * churn + 0.35 * flow) * pulse;
    col = mix(col, vec3(1.0, 0.27, 0.015), smoothstep(0.08, 0.45, melt));
    col = mix(col, vec3(1.0, 0.68, 0.12), smoothstep(0.42, 0.78, melt));
    col = mix(col, vec3(1.0, 0.95, 0.7), smoothstep(0.84, 1.22, melt));
    col += vec3(1.0, 0.5, 0.12) * (sparks(d, 30.0, vec3(sin(time * 0.3) * 0.6, time * 0.9, 0.0), 0.03, time)
            + sparks(d, 52.0, vec3(0.0, time * 1.4, 4.0), 0.03, time)) * 1.7;
    return col;
}
#else // left out
#define magmaSky(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 41
// ---------------------------------------------------------------- crystal cave: the inside of a giant geode
vec3 crystalCave(vec3 d, float time) {
    vec3 p = d * 3.3 + 2.0;
    vec3 c0;
    vec4 c = cellAt(p, c0);
    vec3 fromC = -c0;
    // each crystal is cut into facets: the plane that sticks out furthest here is the one seen
    float best = -9.0, second = -9.0;
    vec3 nrm = vec3(0.0);
    for (int i = 0; i < 6; i++) {
        vec3 a = normalize(hash33(c.xyz * 91.0 + float(i) * 3.7) - 0.5);
        float k = dot(fromC, a) + 0.16 * hash13(c.xyz * 57.0 + float(i));
        if (k > best) { second = best; best = k; nrm = a; }
        else if (k > second) second = k;
    }
    float cut = best - second;
    // light that wanders through the cave, caught by the facets turned to it
    vec3 L = normalize(vec3(sin(time * 0.23), 0.55 + 0.3 * sin(time * 0.17), cos(time * 0.19)));
    vec3 L2 = normalize(vec3(cos(time * 0.13 + 2.0), 0.2, sin(time * 0.21 + 1.0)));
    float l1 = max(dot(nrm, L), 0.0), l2 = max(dot(nrm, L2), 0.0);
    // the colour of each crystal: amethyst to rose to ice blue
    float tone = clamp(vnoise3((p + c0) * 0.55 + 4.0) * 1.9 - 0.45 + (c.x - 0.5) * 0.55, 0.0, 1.0);
    vec3 gem = mix(vec3(0.36, 0.08, 0.95), vec3(0.95, 0.16, 0.72), smoothstep(0.2, 0.5, tone));
    gem = mix(gem, vec3(0.1, 0.62, 1.0), smoothstep(0.58, 0.85, tone));
    float inner = vnoise3(p * 2.2 + nrm * 3.0 + vec3(0.0, time * 0.12, 0.0));
    float breathe = 0.75 + 0.25 * sin(time * 0.7 + c.y * 20.0);
    vec3 col = gem * (0.1 + 0.55 * l1 * l1 + 0.3 * l2 + 0.42 * inner * inner * breathe);
    col += mix(gem, vec3(1.0), 0.55) * (pow(l1, 16.0) * 0.6 + pow(l2, 20.0) * 0.45);
    // rims of light along the cuts, deep shadow between the crystals
    col += mix(gem, vec3(0.9, 0.95, 1.0), 0.5) * exp(-cut * 42.0) * 0.55 * (0.4 + l1);
    col *= 0.12 + 0.88 * smoothstep(0.0, 0.13, c.w);
    col += gem * exp(-max(c.w, 0.0) * 16.0) * 0.16 * breathe;   // the light seeping out between them
    // glints
    vec3 h = hash33(floor(d * 46.0));
    if (h.x < 0.035) {
        vec3 o = fract(d * 46.0) - 0.5 - (h.yzx - 0.5) * 0.5;
        float tw = pow(max(sin(time * (0.7 + h.y * 1.4) + h.z * 40.0), 0.0), 8.0);
        col += vec3(0.95, 0.95, 1.0) * exp(-dot(o, o) * 90.0) * tw * 1.6;
    }
    return col;
}
#else // left out
#define crystalCave(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 42 || SKY == 46
// ---------------------------------------------------------------- jellyfish: lights of the deep sea
// Things that rise slowly all around: each stands a golden angle further round than the one before (turn = that angle
// as a direction, stepped by the caller, so the loops need no sines), h = its random numbers, life = 0 low .. 1 high.
// Gives its direction, and its size in w.
const mat2 GOLDEN = mat2(-0.7373688, 0.6754903, -0.6754903, -0.7373688);

vec4 riser(vec2 turn, vec3 h, float life, float low, float high, float stray, float size) {
    vec2 a = normalize(turn + vec2(-turn.y, turn.x) * (h.z - 0.5) * stray);
    float up = mix(low, high, life);
    return vec4(vec3(a.x, 0.0, a.y) * sqrt(1.0 - up * up) + vec3(0.0, up, 0.0), size);
}
#endif // SKY

#if SKY < 0 || SKY == 42
vec3 jelly(vec3 d, float time, float i, vec4 at) {
    vec3 h = hash33(vec3(i * 3.1, 7.0, i));
    float life = fract(time * (0.0045 + 0.004 * h.y) + h.x);
    vec3 c = at.xyz;
    float size = at.w, k = dot(d, c);
    vec3 e = normalize(vec3(-c.z, 0.0, c.x)), n = cross(e, c);
    vec2 u = vec2(dot(d, e), dot(d, n)) / (k * size);
    float lean = 0.28 * sin(time * 0.21 + i * 1.7);
    u = vec2(u.x * cos(lean) + u.y * sin(lean), u.y * cos(lean) - u.x * sin(lean));
    // the bell opens slowly and snaps shut
    float beat = sin(time * 1.35 + i * 2.3 + 0.6 * sin(time * 1.35 + i * 2.3));
    float W = 0.98 + 0.15 * beat, H = 0.86 - 0.13 * beat;
    vec3 tone = 0.5 + 0.5 * cos(TAU * (h.y * 0.75 + 0.48 + vec3(0.0, 0.36, 0.62)));
    tone = mix(tone, vec3(0.3, 0.75, 1.0), 0.25);
    vec3 col = vec3(0.0);
    float rim = -0.1 + 0.16 * sq(u.x / W) - 0.035 * abs(sin(u.x / W * 11.0));
    float r = length(vec2(u.x / W, max(u.y, 0.0) / H));
    float bell = smoothstep(1.0, 0.95, r) * smoothstep(rim - 0.03, rim + 0.02, u.y);
    if (bell > 0.0) {
        float lon = asin(clamp(u.x / (W * sqrt(max(1.0 - sq(max(u.y, 0.0) / H), 0.02))), -1.0, 1.0));
        float ribs = pow(abs(cos(lon * 5.0)), 18.0) * smoothstep(0.1, 0.6, r);
        float shell = 0.13 + 0.75 * pow(r, 5.0) + 0.32 * exp(-abs(u.y - rim) * 14.0);
        float heart = exp(-dot(u - vec2(0.0, 0.3), u - vec2(0.0, 0.3)) * 9.0);
        float lobes = exp(-sq((length((u - vec2(0.0, 0.34)) * vec2(1.0, 1.7)) - 0.3) / 0.075));
        col += tone * (shell + ribs * 0.35 + lobes * 0.55) * bell;
        col += mix(tone, vec3(1.0), 0.65) * heart * 0.75 * bell;
    }
    // arms and tentacles trailing below, waving
    float v = 0.06 - u.y;
    if (v > 0.0 && v < 3.3 && abs(u.x) < 1.6) {
        float fade = 1.0 - v / 3.3;
        for (int j = 0; j < 7; j++) {
            float fj = float(j) - 3.0;
            float len = 1.0 - 0.16 * abs(fj) - 0.1 * h.x;
            float x = fj * 0.27 * W * (1.0 - 0.16 * min(v, 1.6)) + sin(v * 2.7 - time * 1.2 + fj * 1.3 + i) * 0.075 * v;
            float dist = abs(u.x - x);
            col += tone * (0.013 / (dist + 0.013)) * smoothstep(0.3, 0.0, dist) * max(len * fade - 0.02, 0.0) * 0.6;
        }
        float frill = 0.15 * (1.0 - v * 0.36) * (1.0 + 0.45 * sin(v * 17.0 - time * 1.6));
        float ax = sin(v * 2.1 - time * 0.9 + i) * 0.1 * v;
        col += mix(tone, vec3(1.0, 0.85, 0.95), 0.4) * smoothstep(frill, frill * 0.25, abs(u.x - ax)) * max(1.0 - v / 2.1, 0.0) * 0.42;
    }
    // its light in the water
    float halo = exp(-dot(u - vec2(0.0, 0.15), u - vec2(0.0, 0.15)) * 0.9);
    col += tone * halo * 0.2;
    return col * smoothstep(0.0, 0.1, life) * smoothstep(1.0, 0.88, life) * mix(0.75, 1.15, h.z);
}

vec3 jellyfishSky(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.002, 0.01, 0.06), vec3(0.008, 0.07, 0.23), smoothstep(-0.4, 0.45, y));
    col = mix(col, vec3(0.02, 0.16, 0.36), smoothstep(0.45, 1.0, y));
    // currents, and faint light from far above
    float cur = fbm3(d * 2.2 + vec3(time * 0.02, -time * 0.012, 0.0)) / 0.9375;
    col += vec3(0.03, 0.12, 0.34) * smoothstep(0.42, 0.8, cur) * 0.75;
    col += vec3(0.16, 0.04, 0.32) * smoothstep(0.55, 0.25, cur) * 0.35;
    float ang = atan(d.z, d.x);
    float rays = vnoise(vec2(abs(ang) * 7.0 + time * 0.05, 1.0)) * vnoise(vec2(abs(ang) * 17.0 - time * 0.04, 6.0));
    col += vec3(0.1, 0.4, 0.62) * rays * rays * smoothstep(0.05, 0.8, y) * smoothstep(0.995, 0.85, y) * 0.9;
    // only the two nearest ones can show here
    vec2 near = vec2(7.0), who = vec2(-1.0), turn = vec2(1.0, 0.0);
    vec4 first = vec4(0.0), next = vec4(0.0);
    for (int i = 0; i < 17; i++) {
        vec3 h = hash33(vec3(float(i) * 3.1, 7.0, float(i)));
        vec4 at = riser(turn, h, fract(time * (0.0045 + 0.004 * h.y) + h.x), -0.4, 0.965, 0.8, mix(0.07, 0.21, h.z * h.z));
        float m = (1.0 - dot(d, at.xyz)) / (at.w * at.w);
        if (m < near.x) { near = vec2(m, near.x); who = vec2(float(i), who.x); next = first; first = at; }
        else if (m < near.y) { near.y = m; who.y = float(i); next = at; }
        turn = GOLDEN * turn;
    }
    if (who.x >= 0.0) col += jelly(d, time, who.x, first);
    if (who.y >= 0.0) col += jelly(d, time, who.y, next);
    // plankton
    col += vec3(0.25, 0.95, 0.85) * sparks(d, 38.0, vec3(sin(time * 0.1) * 0.8, time * 0.16, 0.0), 0.06, time * 0.4) * 0.8;
    col += vec3(0.4, 0.6, 1.0) * sparks(d, 66.0, vec3(0.0, time * 0.22, 9.0), 0.08, time * 0.4) * 0.7;
    return col;
}
#else // left out
#define jellyfishSky(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 43
// ---------------------------------------------------------------- emerald cyclone: the eye of a giant storm
vec3 emeraldCyclone(vec3 d, float time) {
    vec3 C = normalize(vec3(-0.62, 0.55, 0.72)), e, n;
    skyFrame(C, e, n);
    float th = acos(clamp(dot(d, C), -1.0, 1.0));
    float lr = log(th + 0.05);
    float phi = atan(dot(d, n), dot(d, e));
    // the arms wind around the eye and turn together, the finer clouds a little faster
    float a = phi + lr * 2.3 + time * 0.075;
    float b = phi + lr * 1.1 + time * 0.11;
    vec3 P = vec3(cos(a) * 1.7, sin(a) * 1.7, lr * 2.4 + time * 0.03);
    float big = fbm3(P * 1.15) / 0.9375;
    float fine = nfbm(vec3(cos(b) * 3.6, sin(b) * 3.6, lr * 4.0) + big * 2.6) / 0.96875;
    float dens = big * 0.55 + fine * 0.45;
    // the side of each cloud turned to the eye is lit
    float dl = fbm3(vec3(P.xy, P.z - 0.3) * 1.15) / 0.9375;
    float lit = max((big - dl) * 3.6 + (fine - 0.44) * 3.8 + 0.3, 0.0);
    lit = 1.6 * (1.0 - exp(-lit * 0.85));
    float cloud = smoothstep(0.32, 0.6, dens);
    float reach = 0.4 + 0.8 * exp(-th * 1.05);
    vec3 col = mix(vec3(0.0, 0.028, 0.055), vec3(0.006, 0.1, 0.095), cloud);
    col += vec3(0.02, 0.74, 0.46) * lit * cloud * reach;
    col += vec3(0.62, 1.0, 0.5) * lit * lit * lit * cloud * reach * reach * 0.42;
    // light breaking through the gaps between the arms
    float gap = smoothstep(0.42, 0.25, dens);
    col += vec3(0.0, 0.5, 0.78) * gap * reach * 0.85;
    // the eye, and its light on everything near
    float eye = smoothstep(0.17, 0.05, th + (fine - 0.5) * 0.2);
    col += vec3(0.2, 1.0, 0.62) * exp(-th * 6.0) * 0.6;
    col = mix(col, vec3(0.8, 1.0, 0.88), eye);
    // lightning inside the clouds
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        float len = 1.2 + 0.45 * fi;
        float at = time / len + fi * 0.41;
        float slot = floor(at), ft = (at - slot) * len;
        vec3 h = hash33(vec3(slot, fi, 5.0));
        if (h.x < 0.2 || ft > 0.7) continue;
        float ta = 0.5 + h.y * 1.4, pa = h.z * TAU;
        vec3 q = C * cos(ta) + (e * cos(pa) + n * sin(pa)) * sin(ta);
        float near = exp(-(1.0 - dot(d, q)) * 8.0);
        float flash = exp(-ft * 5.0) * (0.55 + 0.45 * step(0.5, fract(ft * 12.0)));
        float vein = abs(vnoise3(d * 5.0 + vec3(slot, 0.0, 0.0) + (vnoise3(d * 24.0) - 0.5) * 0.7) - 0.5);
        float line = 0.012 / (vein + 0.006) * near * near;
        col += (vec3(0.3, 1.0, 0.8) * near * (0.2 + cloud * 0.8) + vec3(0.9, 1.0, 0.95) * line * flash * 1.6) * flash;
    }
    return col;
}
#else // left out
#define emeraldCyclone(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 44
// ---------------------------------------------------------------- soul fire: walls of blue flame
vec3 soulFire(vec3 d, float time) {
    float y = d.y;
    vec3 dh = d / max(length(d.xz), 0.12);
    float t = time * 0.5;
    // tongues: warped noise blown upwards, full of dark gaps and hot threads
    vec3 p = vec3(dh.x * 2.7, y * 2.0 - t * 1.1, dh.z * 2.7);
    vec3 w = vec3(vnoise3(p * 1.3 + 3.0), vnoise3(p * 1.3 + 8.0), vnoise3(p * 1.3 + 14.0)) - 0.5;
    float f1 = fbm3(p * 1.5 + w * 2.0) / 0.9375;
    float f2 = fbm3(vec3(p.x, p.y * 0.62 - t * 0.7, p.z) * 3.1 + w * 3.4 + f1 * 1.5) / 0.9375;
    float tall = 0.42 + 0.95 * smoothstep(0.25, 0.8, vnoise3(vec3(dh.x * 2.6, time * 0.16, dh.z * 2.6)));
    float f = f1 * 0.5 + f2 * 0.5;
    float up = max(y + 0.04, 0.0) / tall;
    float fire = 0.6 + (f - 0.48) * 3.4 - up * 0.92 + 0.12 * exp(-up * 6.0);
    float thread = 0.02 / (abs(f2 - 0.52) + 0.02) * smoothstep(0.1, 0.55, fire);
    vec3 col = mix(vec3(0.0, 0.016, 0.06), vec3(0.006, 0.004, 0.03), smoothstep(0.0, 0.8, y));
    // pale smoke above the flames
    float smoke = fbm3(d * 2.2 + w * 0.3 + vec3(0.0, -time * 0.06, 0.0)) / 0.9375;
    col += mix(vec3(0.01, 0.16, 0.3), vec3(0.1, 0.05, 0.34), smoothstep(0.2, 0.9, y)) * smoothstep(0.4, 0.78, smoke);
    col = mix(col, vec3(0.05, 0.03, 0.42), smoothstep(-0.12, 0.14, fire));
    col = mix(col, vec3(0.0, 0.26, 0.86), smoothstep(0.1, 0.42, fire));
    col = mix(col, vec3(0.0, 0.72, 0.92), smoothstep(0.42, 0.76, fire));
    col = mix(col, vec3(0.5, 1.0, 0.96), smoothstep(0.78, 1.1, fire));
    col = mix(col, vec3(0.95, 1.0, 1.0), smoothstep(1.1, 1.5, fire));
    col += vec3(0.15, 0.75, 0.95) * thread * 0.45;
    col += vec3(0.3, 0.85, 1.0) * (sparks(d, 28.0, vec3(sin(time * 0.4) * 0.7, time * 1.5, 0.0), 0.04, time)
            + sparks(d, 47.0, vec3(0.0, time * 2.1, 6.0), 0.04, time)) * 1.8;
    return col;
}
#else // left out
#define soulFire(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 45
// ---------------------------------------------------------------- solar flare: a huge sun hanging close
vec3 solarFlare(vec3 d, float time) {
    vec3 S = normalize(vec3(-0.12, 0.46, 0.88)), e, n;
    skyFrame(S, e, n);
    float th = acos(clamp(dot(d, S), -1.0, 1.0));
    vec2 q = vec2(dot(d, e), dot(d, n));
    vec2 a = q / max(length(q), 1e-4);
    const float R = 0.47;
    float r = th / R;
    float out1 = max(r - 1.0, 0.0);
    // the solar wind: streamers blown out over the whole sky, torn by turbulence
    float swirl = fbm3(d * 2.6 + vec3(0.0, time * 0.03, 0.0)) / 0.9375;
    float ray = fbm3(vec3(a * 2.6, out1 * 0.45 - time * 0.09) + (swirl - 0.5) * 1.1) / 0.9375;
    float ray2 = vnoise3(vec3(a * 10.0, out1 * 0.8 - time * 0.2) + swirl * 2.0);
    float wind = smoothstep(0.34, 0.76, ray * 0.7 + ray2 * 0.3);
    vec3 col = vec3(0.03, 0.004, 0.008) + vec3(0.2, 0.018, 0.03) * smoothstep(0.35, 0.75, swirl);
    col += vec3(1.0, 0.46, 0.1) * exp(-out1 * 4.5) * 0.8;
    col += vec3(1.0, 0.24, 0.03) * wind * (exp(-out1 * 1.0) * 1.1 + 0.34);
    col += vec3(1.0, 0.7, 0.3) * wind * wind * exp(-out1 * 1.9) * 0.55;
    // bright threads in it
    col += vec3(1.0, 0.38, 0.08) * (0.007 / (abs(ray - 0.5) + 0.01)) * (exp(-out1 * 0.6) * 0.6 + 0.4);
    if (r < 1.0) {
        // its boiling face
        float z = sqrt(1.0 - r * r);
        float turn = time * 0.012;
        vec3 nn = vec3(a.x * r * cos(turn) + z * sin(turn), a.y * r, z * cos(turn) - a.x * r * sin(turn));
        vec3 p = nn * 4.2;
        float w1 = fbm3(p + vec3(0.0, time * 0.05, 0.0));
        float f = fbm3(p * 1.7 + w1 * 2.8 - vec3(time * 0.04, 0.0, 0.0)) / 0.9375;
        float grain = vnoise3(nn * 26.0 + w1 * 6.0 + time * 0.25);
        float heat = f * 1.15 + (grain - 0.5) * 0.22 + 0.1 + (1.0 - z) * 0.1;
        vec3 face = mix(vec3(0.34, 0.025, 0.0), vec3(0.98, 0.24, 0.01), smoothstep(0.3, 0.56, heat));
        face = mix(face, vec3(1.0, 0.62, 0.08), smoothstep(0.55, 0.76, heat));
        face = mix(face, vec3(1.0, 0.96, 0.68), smoothstep(0.78, 1.0, heat));
        face += vec3(1.0, 0.42, 0.06) * pow(1.0 - z, 2.0) * 0.45;
        col = mix(face, col + face * 0.4, smoothstep(0.985, 1.0, r));
    }
    // loops of fire standing on its rim
    float phi = atan(a.y, a.x);
    for (int i = 0; i < 7; i++) {
        float fi = float(i);
        float len = 11.0 + fi * 2.3;
        float at = time / len + fi * 0.37;
        float slot = floor(at), life = at - slot;
        vec3 h = hash33(vec3(slot, fi, 2.0));
        float dp = phi - (h.x - 0.5) * TAU;
        dp -= TAU * floor(dp / TAU + 0.5);
        vec2 u = vec2(dp, r - 1.0);
        float ww = 0.15 + 0.17 * h.y, hh = (0.16 + 0.3 * h.z) * sin(PI * min(life * 1.3, 1.0));
        if (abs(u.x) > ww * 2.2 || u.y > hh * 2.0 || u.y < -0.05 || hh < 0.02) continue;
        float rough = vnoise(vec2(dp * 14.0 + fi * 9.0, u.y * 13.0 - time * 0.35)) - 0.5;
        float fray = vnoise(vec2(dp * 40.0, u.y * 38.0 - time * 0.9 + fi)) - 0.5;
        float m = length(vec2(u.x / ww + rough * 0.2, u.y / hh)) + fray * 0.12;
        float arc = exp(-sq((m - 0.95) / 0.1)) + 0.45 * exp(-sq((m - 0.66) / 0.06)) + 0.1 * smoothstep(1.0, 0.5, m);
        col += (vec3(1.0, 0.32, 0.04) * arc + vec3(1.0, 0.75, 0.35) * arc * arc * 0.5) * smoothstep(-0.05, 0.0, u.y)
                * (1.0 - smoothstep(0.75, 1.0, life)) * (0.75 + 0.7 * (fray + 0.5)) * 1.1;
    }
    col += stars(d, 1.1, time) * smoothstep(0.35, 1.6, out1) * (1.0 - wind * 0.8) * vec3(1.0, 0.8, 0.65) * 0.9;
    col += vec3(1.0, 0.45, 0.12) * sparks(d, 34.0, -S * time * 1.1, 0.035, time) * 1.5;
    return col;
}
#else // left out
#define solarFlare(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 46
// ---------------------------------------------------------------- sky lanterns: a night festival
// u: 1 = the lantern's height. Returns its light: x = the paper, y = the flame inside, z = the glow around it
vec3 lantern(vec2 u, float h, float time) {
    float tilt = 0.12 * sin(time * 0.6 + h * 40.0);
    u = vec2(u.x + u.y * tilt, u.y);
    float wide = 0.3 + 0.1 * smoothstep(-0.5, 0.3, u.y) - 0.12 * smoothstep(0.36, 0.5, u.y);
    float body = smoothstep(0.03, -0.03, abs(u.x) - wide) * smoothstep(0.53, 0.47, abs(u.y));
    float ribs = 1.0 - 0.22 * smoothstep(0.8, 1.0, abs(cos(u.y * 12.5)));
    float glow = 0.45 + 0.75 * exp(-dot(u - vec2(0.0, -0.32), u - vec2(0.0, -0.32)) * 3.4);
    float flame = body * exp(-dot(u - vec2(0.0, -0.4), u - vec2(0.0, -0.4)) * 22.0);
    return vec3(body * ribs * glow, flame, exp(-dot(u, u) * 1.1));
}

vec3 skyLanterns(vec3 d, float time) {
    float y = d.y;
    vec3 col = mix(vec3(0.27, 0.05, 0.2), vec3(0.13, 0.035, 0.27), smoothstep(-0.02, 0.24, y));
    col = mix(col, vec3(0.026, 0.022, 0.13), smoothstep(0.12, 0.6, y));
    col += vec3(1.0, 0.34, 0.1) * exp(-max(y, 0.0) * 14.0) * 0.32;
    // soft clouds that catch the glow from below
    float cl = fbm3(vec3(d.x * 1.8, y * 4.2, d.z * 1.8) + vec3(time * 0.012, 0.0, 0.0)) / 0.9375;
    col += mix(vec3(0.6, 0.19, 0.26), vec3(0.2, 0.1, 0.42), smoothstep(0.02, 0.35, y)) * smoothstep(0.44, 0.8, cl) * 0.5;
    col += stars(d, 1.2, time) * smoothstep(0.15, 0.55, y) * (1.0 - smoothstep(0.45, 0.75, cl) * 0.7);
    vec3 e = normalize(vec3(-d.z, 0.0, d.x) + 1e-5), n = cross(e, d);
    n *= sign(n.y + 1e-4);
    // far lanterns, layer by layer
    for (int i = 0; i < 4; i++) {
        float fi = float(i);
        float sc = 27.0 - fi * 5.2;
        vec3 q = d * sc - vec3(sin(time * 0.05 + fi) * 0.7, time * (0.09 + 0.03 * fi), fi * 7.0);
        vec3 h = hash33(floor(q) + fi * 31.0);
        if (h.x > 0.2) continue;
        vec3 o = fract(q) - 0.5 - (h.yzx - 0.5) * vec3(0.36, 0.2, 0.36);
        float show = smoothstep(0.42, 0.2, abs(dot(o, d))) * smoothstep(0.95, 0.6, y);
        vec3 l = lantern(vec2(dot(o, e), dot(o, n)) / 0.38, h.y, time);
        float fl = 0.88 + 0.12 * sin(time * 5.0 + h.z * 50.0);
        col = mix(col, vec3(1.0, 0.43, 0.09) * l.x * 1.15 * fl, min(l.x * 1.6, 1.0) * show * 0.95);
        col += (vec3(1.0, 0.85, 0.5) * l.y * 0.8 + vec3(1.0, 0.36, 0.08) * l.z * 0.3 * smoothstep(0.5, 0.2, length(o))) * show * fl;
    }
    // a few close ones: only the two nearest can show here
    vec2 near = vec2(3.0), who = vec2(-1.0), turn = vec2(1.0, 0.0);
    vec4 first = vec4(0.0), next = vec4(0.0);
    for (int i = 0; i < 13; i++) {
        vec3 h = hash33(vec3(float(i), 3.0, float(i) * 1.7));
        vec4 at = riser(turn, h, fract(time * (0.008 + 0.005 * h.y) + h.x), -0.2, 0.93, 0.8, mix(0.09, 0.22, h.z * h.z));
        float m = (1.0 - dot(d, at.xyz)) / (at.w * at.w);
        if (m < near.x) { near = vec2(m, near.x); who = vec2(float(i), who.x); next = first; first = at; }
        else if (m < near.y) { near.y = m; who.y = float(i); next = at; }
        turn = GOLDEN * turn;
    }
    for (int i = 0; i < 2; i++) {
        float fi = i == 0 ? who.y : who.x;
        if (fi < 0.0) continue;
        vec3 h = hash33(vec3(fi, 3.0, fi * 1.7));
        vec4 at = i == 0 ? next : first;
        vec3 ce = normalize(vec3(-at.z, 0.0, at.x)), cn = cross(ce, at.xyz);
        vec3 l = lantern(vec2(dot(d, ce), dot(d, cn)) / (dot(d, at.xyz) * at.w), h.y, time);
        float show = smoothstep(1.0, 0.85, fract(time * (0.008 + 0.005 * h.y) + h.x));
        float fl = 0.9 + 0.1 * sin(time * 4.0 + fi * 7.0) * sin(time * 2.7 + fi);
        vec3 paper = mix(vec3(1.0, 0.42, 0.08), vec3(1.0, 0.25, 0.12), h.y);
        col = mix(col, paper * l.x * 1.25 * fl, min(l.x * 1.6, 1.0) * show);
        col += (vec3(1.0, 0.86, 0.5) * l.y + vec3(1.0, 0.36, 0.08) * l.z * 0.34) * show * fl;
    }
    return col;
}
#else // left out
#define skyLanterns(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 47
// ---------------------------------------------------------------- energy shield: a dome of glowing hexagons
vec3 energyShield(vec3 d, float time) {
    float th = acos(clamp(d.y, -1.0, 1.0));
    vec2 uv = d.xz / max(length(d.xz), 1e-4) * th * 7.5;
    const vec2 s = vec2(1.0, 1.7320508);
    vec4 hc = floor(vec4(uv, uv - vec2(0.5, 1.0)) / s.xyxy) + 0.5;
    vec4 h4 = vec4(uv - hc.xy * s, uv - (hc.zw + 0.5) * s);
    vec2 g = dot(h4.xy, h4.xy) < dot(h4.zw, h4.zw) ? h4.xy : h4.zw;
    vec2 id = dot(h4.xy, h4.xy) < dot(h4.zw, h4.zw) ? hc.xy : hc.zw + 0.5;
    vec2 ag = abs(g);
    float edge = 0.5 - max(dot(ag, s * 0.5), ag.x);
    vec2 mid = id * s / 7.5;            // the middle of this cell
    float mt = length(mid);
    vec3 md = vec3(mid / max(mt, 1e-4) * sin(mt), cos(mt)).xzy;
    float rnd = hash12(id + 3.0);
    float flow = vnoise3(md * 2.0 + vec3(0.0, time * 0.12, 0.0));
    vec3 tone = mix(vec3(0.0, 0.55, 1.0), vec3(0.75, 0.1, 1.0), smoothstep(0.3, 0.7, flow));
    vec3 col = mix(vec3(0.004, 0.01, 0.045), tone * 0.12, smoothstep(0.9, 0.0, d.y));
    float hit = 0.0;
    for (int i = 0; i < 4; i++) {
        float len = 3.1 + 0.8 * float(i);
        float at = time / len + float(i) * 0.29;
        float slot = floor(at), ft = (at - slot) * len;
        vec3 h = hash33(vec3(slot, float(i), 9.0));
        float az = h.x * TAU, y = 0.08 + 0.75 * h.y;
        vec3 c = vec3(cos(az) * sqrt(1.0 - y * y), y, sin(az) * sqrt(1.0 - y * y));
        float a = acos(clamp(dot(md, c), -1.0, 1.0));
        float ring = exp(-sq((a - ft * 0.55) / 0.09)) * exp(-ft * 1.0);
        hit += ring + exp(-a * a * 60.0) * exp(-ft * 2.2) * 1.4;
    }
    float idle = pow(max(sin(time * (0.4 + rnd * 0.8) + rnd * 50.0), 0.0), 6.0) * 0.28;
    float lines = 0.012 / (edge + 0.012) + exp(-edge * 11.0) * 0.4;
    col += tone * lines * (0.3 + 0.45 * flow + hit * 1.6);
    col += mix(tone, vec3(0.8, 0.95, 1.0), 0.35) * (idle + hit * 0.65) * (0.35 + 0.65 * smoothstep(0.5, 0.0, edge));
    col += vec3(0.9, 0.97, 1.0) * hit * smoothstep(0.03, 0.0, edge) * 0.8;
    return col;
}
#else // left out
#define energyShield(d, time) vec3(0.0)
#endif // SKY

vec3 wonderSky(int preset, vec3 d, float time) {
    if (preset == 38) return plasmaStorm(d, time);
    if (preset == 39) return hyperspace(d, time);
    if (preset == 40) return magmaSky(d, time);
    if (preset == 41) return crystalCave(d, time);
    if (preset == 42) return jellyfishSky(d, time);
    if (preset == 43) return emeraldCyclone(d, time);
    if (preset == 44) return soulFire(d, time);
    if (preset == 45) return solarFlare(d, time);
    if (preset == 46) return skyLanterns(d, time);
    return energyShield(d, time);
}
