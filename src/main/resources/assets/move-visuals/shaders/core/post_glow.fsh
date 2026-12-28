#version 330

// Move Visuals - Edge Glow. Glowing outlines around the world geometry (from the depth buffer),
// a glowing, tinted first-person hand (from the hand-only depth buffer) and an optional
// "marble" look: the scene in one golden tone with slowly flowing contour veins.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D HandDepthSampler;
// the depth of the terrain alone (before the entities were drawn), when GlowC.z >= 10
uniform sampler2D TerrainDepthSampler;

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
    vec4 GlowC;       // x = opacity, y = distance, z = targets (0 all, 1 blocks, 2 players) + 10 when the terrain depth is there, a = world edges on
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
    vec4 BoxExt[16];  // x = half height, y = 1 when the aura applies to it, w = 1 for a player
};

in vec2 texCoord;
out vec4 fragColor;

float hash13(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

float noise3(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash13(i), b = hash13(i + vec3(1.0, 0.0, 0.0));
    float c = hash13(i + vec3(0.0, 1.0, 0.0)), d = hash13(i + vec3(1.0, 1.0, 0.0));
    float e = hash13(i + vec3(0.0, 0.0, 1.0)), g = hash13(i + vec3(1.0, 0.0, 1.0));
    float h = hash13(i + vec3(0.0, 1.0, 1.0)), k = hash13(i + vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(a, b, f.x), mix(c, d, f.x), f.y), mix(mix(e, g, f.x), mix(h, k, f.x), f.y), f.z);
}

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

float lin(float d) {
    float z = d * 2.0 - 1.0;
    return ProjMat[3][2] / (z + ProjMat[2][2]);
}

// edges of the terrain alone (only blocks): the bodies in front of the walls are not in this depth
bool gTerrain = false;

float worldDepth(vec2 uv) {
    float d = gTerrain ? texture(TerrainDepthSampler, uv).r : texture(DepthSampler, uv).r;
    return d >= 0.99999 ? 1.0e4 : lin(d);
}

float handMask(vec2 uv) {
    return texture(HandDepthSampler, uv).r < 0.99999 ? 1.0 : 0.0;
}

const vec2 DIRS[8] = vec2[](vec2(1.0, 0.0), vec2(-1.0, 0.0), vec2(0.0, 1.0), vec2(0.0, -1.0),
                            vec2(0.707, 0.707), vec2(-0.707, 0.707), vec2(0.707, -0.707), vec2(-0.707, -0.707));

// silhouettes (depth jumps) and creases (second derivative) at a given radius in pixels
float edgesAt(vec2 uv, float c, float radius) {
    float e = 0.0;
    for (int i = 0; i < 4; i++) {
        vec2 o = DIRS[i * 2] * radius * Screen.zw;
        float a = worldDepth(uv + o);
        float b = worldDepth(uv - o);
        float jump = max(abs(a - c), abs(b - c)) / max(c, 0.6);
        float crease = abs(a + b - 2.0 * c) / max(c, 0.6);
        e = max(e, max(smoothstep(0.035, 0.11, jump), smoothstep(0.006, 0.03, crease) * 0.8));
    }
    return e;
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

// distance to one arm of a circuit trace: from the cell centre to the middle of one cell side
float arm(vec2 f, vec2 dir) {
    vec2 q = f - 0.5;
    float along = dot(q, dir);
    return along > 0.0 ? abs(dot(q, vec2(-dir.y, dir.x))) : length(q);
}

// circuit board: traces that run from cell to cell, solder pads, and light pulses travelling along them.
// returns x = trace, y = pad, z = pulse
vec3 circuit(vec2 p, float t) {
    vec2 g = floor(p), f = fract(p);
    // one bit per cell side, shared with the neighbour so traces continue across cells
    float r = step(0.42, hash12(g * 2.0 + vec2(1.0, 0.0)));
    float l = step(0.42, hash12(g * 2.0 + vec2(-1.0, 0.0)));
    float u = step(0.42, hash12(g * 2.0 + vec2(0.0, 1.0)));
    float d = step(0.42, hash12(g * 2.0 + vec2(0.0, -1.0)));
    float n = r + l + u + d;
    float dist = 9.0;
    if (r > 0.5) dist = min(dist, arm(f, vec2(1.0, 0.0)));
    if (l > 0.5) dist = min(dist, arm(f, vec2(-1.0, 0.0)));
    if (u > 0.5) dist = min(dist, arm(f, vec2(0.0, 1.0)));
    if (d > 0.5) dist = min(dist, arm(f, vec2(0.0, -1.0)));
    float aa = max(fwidth(p.x), fwidth(p.y)) * 1.2 + 0.004;
    float trace = 1.0 - smoothstep(0.035, 0.035 + aa, dist);
    // pads where a trace ends or branches
    float c = length(f - 0.5);
    float pad = (n == 1.0 || n == 3.0) ? (1.0 - smoothstep(0.11, 0.11 + aa, c)) * smoothstep(0.045, 0.045 + aa, c)
                                        + (1.0 - smoothstep(0.03, 0.03 + aa, c)) : 0.0;
    float h = hash12(g + 17.0);
    float pulse = pow(0.5 + 0.5 * sin((p.x + p.y) * 0.9 - t * 2.6 + h * 1.5), 14.0)
                + pow(0.5 + 0.5 * sin((p.x - p.y) * 0.6 + t * 1.7 + h * 3.0), 20.0) * 0.7;
    float fade = 1.0 - smoothstep(0.12, 0.36, aa);
    return vec3(trace, pad, pulse) * fade;
}

// 1 when a body (any, or only players) is right at this pixel or next to it: the nearest depth around the pixel
// is put back into the world and tested against the body boxes (a little wider for arms and held items), so the
// halo round a body counts too - but never the floor under its feet, nor the name tag above its head
float bodyNear(vec2 uv, float radius, bool players) {
    vec2 best = uv;
    float bd = texture(DepthSampler, uv).r;
    for (int i = 0; i < 8; i++) {
        vec2 o = uv + DIRS[i] * radius * Screen.zw;
        float d = texture(DepthSampler, o).r;
        if (d < bd) { bd = d; best = o; }
    }
    if (bd >= 0.99999) return 0.0;
    vec3 rel = mat3(InvViewMat) * viewPos(best, bd);
    float m = 0.0;
    for (int i = 0; i < 16; i++) {
        vec4 b = BoxPos[i];
        if (b.w <= 0.0) continue;
        if (players && BoxExt[i].w < 0.5) continue;
        vec3 q = rel - b.xyz;
        float hh = BoxExt[i].x;
        // the ground the body stands on is not the body
        if (q.y < -hh + 0.06) continue;
        float up = max(q.y - hh - 0.15, 0.0);
        vec2 side = max(abs(q.xz) - vec2(b.w + 0.3), vec2(0.0));
        float out_ = length(vec3(side.x, up, side.y));
        m = max(m, 1.0 - smoothstep(0.0, 0.12, out_));
    }
    return m;
}

// 1 when this pixel shows a body (players only, or any): something drawn in front of the terrain that lies
// inside a body box. Walls right next to a body are terrain, so they are never taken for it.
float bodyPixel(vec2 uv, bool players) {
    float d = texture(DepthSampler, uv).r;
    if (d >= 0.99999) return 0.0;
    if (texture(TerrainDepthSampler, uv).r - d < 2.0e-6) return 0.0;
    vec3 rel = mat3(InvViewMat) * viewPos(uv, d);
    for (int i = 0; i < 16; i++) {
        vec4 b = BoxPos[i];
        if (b.w <= 0.0) continue;
        if (players && BoxExt[i].w < 0.5) continue;
        vec3 q = rel - b.xyz;
        float hh = BoxExt[i].x;
        if (q.y < -hh - 0.05 || q.y > hh + 0.35) continue;
        if (abs(q.x) < b.w + 0.45 && abs(q.z) < b.w + 0.45) return 1.0;
    }
    return 0.0;
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float width = max(GlowB.x, 0.5);
    float hand = GlowB.w > 0.5 ? handMask(texCoord) : 0.0;
    float depth = texture(DepthSampler, texCoord).r;
    float sky = depth >= 0.99999 ? 1.0 : 0.0;
    float luma = dot(scene, vec3(0.299, 0.587, 0.114));

    vec3 col = scene;
    float range = max(GlowC.y, 8.0);
    // no limit: the far fade is gone, only the sky stays clean
    // targets: everything, only blocks (bodies cut out) or only players
    float tmask = 1.0;
    float target = mod(GlowC.z, 10.0);
    bool terrainOk = GlowC.z > 9.5;
    if (target > 0.5 && terrainOk) {
        if (target < 1.5) {
            // only blocks: the edges of the terrain alone, hidden where a body stands in front
            gTerrain = true;
            tmask = 1.0 - bodyPixel(texCoord, false);
        } else {
            // only players: a pixel of a player, or right next to one (its outline)
            float m = bodyPixel(texCoord, true);
            for (int i = 0; i < 8; i++) {
                if (m > 0.5) break;
                m = max(m, bodyPixel(texCoord + DIRS[i] * width * 3.0 * Screen.zw, true));
            }
            tmask = m;
        }
    } else if (target > 0.5) {
        float body = bodyNear(texCoord, width * 4.0, target > 1.5);
        tmask = target > 1.5 ? body : 1.0 - body;
    }

    if (GlowD.x > 0.5 && GlowD.x < 1.5) {
        // marble: one golden tone, bright blotches and dark contour veins flowing over every surface.
        // World pixels use their world position, the hand uses screen space.
        vec3 rel = mat3(InvViewMat) * viewPos(texCoord, min(depth, 0.9999));
        vec3 q = (rel + CameraPos.xyz) * GlowD.y;
        vec3 qh = vec3(texCoord * vec2(Screen.x * Screen.w, 1.0) * 3.2, 4.7);
        q = mix(q, qh, hand);
        float t = CameraPos.w * GlowD.z;
        float n = noise3(q + vec3(0.0, t * 0.35, t * 0.12)) * 0.62
                + noise3(q * 2.17 + vec3(5.2, -t * 0.27, 1.3)) * 0.28
                + noise3(q * 4.9 + vec3(9.1, t * 0.2, 2.4)) * 0.10;
        float v = n * 9.0;
        float fw = fwidth(v);
        float dl = 0.5 - abs(fract(v) - 0.5);
        float line = (1.0 - smoothstep(0.0, fw * 0.9 + 0.03, dl)) * (1.0 - smoothstep(0.35, 0.8, fw));
        vec3 gold = GlowA.rgb;
        vec3 toned = gold * (pow(max(luma, 0.0), 0.85) * 1.45 + 0.03);
        toned *= 0.62 + 0.75 * smoothstep(0.28, 0.82, n);
        toned *= 1.0 - line * 0.82;
        float far = smoothstep(range * 1.375, range * 0.56, length(rel));
        float k = GlowD.w * mix(far * tmask, 1.0, hand) * (1.0 - sky * (1.0 - hand));
        col = mix(col, toned, k);
        // the sky sinks into a deep, dark gold
        col = mix(col, gold * (luma * 0.35 + 0.015), sky * (1.0 - hand) * GlowD.w * 0.85 * step(target, 1.5));
    }

    if (GlowD.x > 1.5 && sky < 0.5) {
        // circuit: every surface becomes a dark glowing circuit board, laid out in world space
        vec3 vp = viewPos(texCoord, depth);
        vec3 rel = mat3(InvViewMat) * vp;
        vec3 nrm = abs(normalize(cross(dFdx(rel), dFdy(rel))));
        vec3 w = rel + CameraPos.xyz;
        vec2 plane = nrm.y > 0.6 ? w.xz : (nrm.x > nrm.z ? w.zy : w.xy);
        float t = CameraPos.w * GlowD.z;
        vec3 big = circuit(plane * GlowD.y * 6.0, t);
        vec3 fine = circuit(plane * GlowD.y * 18.0 + 31.7, t * 1.4);
        float far = smoothstep(range * 0.56, range * 0.15, length(rel)) * tmask;
        float lines = big.x * 0.55 + big.y * 0.9 + fine.x * 0.16 + fine.y * 0.2;
        float glowPulse = big.x * big.z * 2.2 + fine.x * fine.z * 0.6;
        float k = GlowD.w * far * (1.0 - hand);
        col = mix(col, col * 0.28 + GlowA.rgb * luma * 0.22, k);
        col += GlowA.rgb * lines * k * (0.35 + luma * 0.9) * GlowA.a;
        col += mix(GlowA.rgb, vec3(1.0), 0.45) * glowPulse * k * GlowA.a;
    }

    if (GlowC.a > 0.5) {
        float c = worldDepth(texCoord);
        float line = edgesAt(texCoord, c, width);
        float halo = edgesAt(texCoord, c, width * 3.0) * 0.45 + edgesAt(texCoord, c, width * 6.0) * 0.2;
        float far = c > 5000.0 ? 1.0 : smoothstep(range, range * 0.375, c);
        col *= 1.0 - GlowB.y * (1.0 - sky * 0.5);
        col += GlowA.rgb * (line + halo * 0.6) * GlowA.a * far * tmask * (1.0 - hand);
    }

    if (GlowB.w > 0.5) {
        // rim inside the hand and a soft halo around it
        float inner = 1.0, outer = 0.0, outer2 = 0.0;
        for (int i = 0; i < 8; i++) {
            vec2 o = DIRS[i] * Screen.zw;
            inner = min(inner, handMask(texCoord + o * width * 1.5));
            outer = max(outer, handMask(texCoord + o * width * 2.0));
            outer2 = max(outer2, handMask(texCoord + o * width * 7.0));
        }
        float rim = hand * (1.0 - inner);
        float halo = (1.0 - hand) * (outer * 0.8 + outer2 * 0.3);
        // details inside the hand (item edges) from the hand depth
        float hc = texture(HandDepthSampler, texCoord).r;
        float hx = texture(HandDepthSampler, texCoord + vec2(Screen.z * width, 0.0)).r;
        float hy = texture(HandDepthSampler, texCoord + vec2(0.0, Screen.w * width)).r;
        float detail = hand * smoothstep(0.0004, 0.002, abs(hx - hc) + abs(hy - hc)) * step(hx, 0.99999) * step(hy, 0.99999);
        vec3 tinted = GlowA.rgb * (0.25 + 0.95 * luma);
        if (GlowD.x < 0.5 || GlowD.x > 1.5) col = mix(col, tinted, hand * GlowB.z);
        col += GlowA.rgb * (rim * 1.6 + detail * 0.7 + halo * 0.55) * GlowA.a;
    }
    fragColor = vec4(mix(scene, col, clamp(GlowC.x, 0.0, 1.0)), 1.0);
}
