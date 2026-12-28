#version 330

// Move Visuals - ambient particles: procedural shapes (no textures), soft depth fade where they
// touch geometry, a gentle fade right in front of the camera and the same fog as the world.
uniform sampler2D DepthSampler;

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

in vec2 local;
flat in int shape;
flat in int variant;
in vec4 vertexColor;
in vec3 relPos;

out vec4 fragColor;

const int ORB = 0;
const int FLAKE = 1;
const int PETAL = 2;
const int LEAF = 3;
const int STAR = 4;
const int STREAK = 5;
const int MOTE = 6;
const int WING = 7;
const int BUBBLE = 8;
const int HEART = 9;
const int LANTERN = 10;
const int TRAIL = 11;
const int BOKEH = 12;
const int TILE = 13;
const int HEXF = 14;
const int STAR5 = 15;
const int FLAME = 16;
const int GLYPH = 17;
const int RUNE = 18;
const int NOTE = 19;
const int GLITCH = 20;
const int DANDELION = 21;
const int JELLY = 22;
const int SNOWFLAKE = 23;
const int NEBULA = 24;
const int LINE = 25;
const int CRYSTAL = 26;
const int PLASMA = 27;
const int SPIRAL = 28;
const int FAIRY = 29;
const int CONFETTI = 30;
const int BAT = 31;
const int GHOST = 32;
const int BALLOON = 33;
const int DRAGONFLY = 34;
const int PRISM_DROP = 35;
const int GINKGO = 36;
const int CRANE = 37;
const int PEARL_RING = 38;

float dot2(vec2 v) {
    return dot(v, v);
}

// signed distance to a heart: tip at (0, 0), lobes around y = 0.75
float sdHeart(vec2 p) {
    p.x = abs(p.x);
    if (p.y + p.x > 1.0) return sqrt(dot2(p - vec2(0.25, 0.75))) - sqrt(2.0) / 4.0;
    return sqrt(min(dot2(p - vec2(0.0, 1.0)), dot2(p - 0.5 * max(p.x + p.y, 0.0)))) * sign(p.x - p.y);
}

float hash2(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash2(i), b = hash2(i + vec2(1.0, 0.0)), c = hash2(i + vec2(0.0, 1.0)), d = hash2(i + vec2(1.0, 1.0));
    return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
}

float fbm(vec2 p) {
    float s = 0.0, k = 0.5;
    for (int i = 0; i < 4; i++) {
        s += k * vnoise(p);
        p = p * 2.03 + vec2(1.7, 9.2);
        k *= 0.5;
    }
    return s;
}

float sdSegment(vec2 p, vec2 a, vec2 b) {
    vec2 pa = p - a, ba = b - a;
    float h = clamp(dot(pa, ba) / dot(ba, ba), 0.0, 1.0);
    return length(pa - ba * h);
}

// regular hexagon (flat sides up and down) of inner radius r
float sdHex(vec2 p, float r) {
    const vec3 k = vec3(-0.866025404, 0.5, 0.577350269);
    p = abs(p);
    p -= 2.0 * min(dot(k.xy, p), 0.0) * k.xy;
    p -= vec2(clamp(p.x, -k.z * r, k.z * r), r);
    return length(p) * sign(p.y);
}

// five-pointed star: outer radius r, rf = how far in the inner corners sit
float sdStar5(vec2 p, float r, float rf) {
    const vec2 k1 = vec2(0.809016994375, -0.587785252292);
    const vec2 k2 = vec2(-k1.x, k1.y);
    p.x = abs(p.x);
    p -= 2.0 * max(dot(k1, p), 0.0) * k1;
    p -= 2.0 * max(dot(k2, p), 0.0) * k2;
    p.x = abs(p.x);
    p.y -= r;
    vec2 ba = rf * vec2(-k1.y, k1.x) - vec2(0.0, 1.0);
    float h = clamp(dot(p, ba) / dot(ba, ba), 0.0, r);
    return length(p - ba * h) * sign(p.y * ba.x - p.x * ba.y);
}

// an ellipse, roughly (good enough for soft shapes)
float sdEllipse(vec2 p, vec2 c, vec2 rad, float rot) {
    vec2 q = p - c;
    float cs = cos(rot), sn = sin(rot);
    q = vec2(cs * q.x + sn * q.y, -sn * q.x + cs * q.y);
    return (length(q / rad) - 1.0) * min(rad.x, rad.y);
}

float edgeMask(float d) {
    float aa = clamp(fwidth(d) * 0.7, 0.012, 0.12);
    return 1.0 - smoothstep(-aa, aa, d);
}

float sideOf(vec2 p, vec2 a, vec2 b) {
    vec2 edge = b - a;
    return dot(p - a, vec2(-edge.y, edge.x)) / length(edge);
}

float triangleMask(vec2 p, vec2 a, vec2 b, vec2 c) {
    float signOfArea = sign(sideOf(c, a, b));
    return edgeMask(max(max(-signOfArea * sideOf(p, a, b), -signOfArea * sideOf(p, b, c)),
            -signOfArea * sideOf(p, c, a)));
}

// the strokes runes are made of (a stave and its branches)
const vec4 RUNE_SEG[12] = vec4[12](
    vec4(0.0, 0.7, 0.42, 0.32), vec4(0.0, 0.7, -0.42, 0.32), vec4(0.0, 0.22, 0.42, -0.16), vec4(0.0, 0.22, -0.42, -0.16),
    vec4(0.0, -0.1, 0.42, 0.3), vec4(0.0, -0.1, -0.42, 0.3), vec4(0.42, 0.32, 0.0, -0.05), vec4(-0.42, 0.32, 0.0, -0.05),
    vec4(-0.42, 0.62, 0.42, -0.62), vec4(0.0, -0.7, 0.42, -0.3), vec4(0.0, -0.7, -0.42, -0.3), vec4(-0.42, 0.0, 0.42, 0.0)
);

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

void main() {
    vec2 p = local;
    float r = length(p);
    vec3 col = vertexColor.rgb;
    float a = 0.0;
    float fragZ = -(ViewMat * vec4(relPos, 1.0)).z;

    if (shape == ORB) {
        // hot core inside a wide soft halo
        float core = exp(-r * r * 26.0);
        float halo = exp(-r * r * 5.0) * (1.0 - smoothstep(0.75, 1.0, r));
        a = halo * 0.5 + core;
        col = mix(col, vec3(1.0), core * 0.55);
    } else if (shape == MOTE) {
        a = exp(-r * r * 4.5) * (1.0 - smoothstep(0.8, 1.0, r));
        col = mix(col, vec3(1.0), exp(-r * r * 20.0) * 0.4);
    } else if (shape == FLAKE) {
        // close flakes are out of focus: larger, softer, fainter (bokeh)
        float bokeh = 1.0 - smoothstep(0.7, 2.6, fragZ);
        float inner = mix(0.42, -0.35, bokeh);
        a = 1.0 - smoothstep(inner, 1.0, r);
        a *= mix(0.95, 0.42, bokeh);
        a += exp(-r * r * 12.0) * 0.25 * (1.0 - bokeh);
    } else if (shape == PETAL) {
        // sakura petal: rounded teardrop, narrow at the base, with a small notch at the tip
        float y = p.y;
        float w = 0.74 * sqrt(max(1.0 - y * y, 0.0)) * (0.55 + 0.45 * (y * 0.5 + 0.5));
        float body = smoothstep(0.0, 0.07, w - abs(p.x));
        float notch = smoothstep(-0.03, 0.03, y - 0.74 - abs(p.x) * 1.7);
        a = body * (1.0 - notch);
        float centre = 1.0 - abs(p.x) / max(w, 0.02);
        col *= 0.86 + 0.2 * centre;
        col = mix(col, vec3(1.0, 0.96, 0.97), smoothstep(-0.1, -0.95, y) * 0.55);
    } else if (shape == LEAF) {
        // pointed leaf with a midrib and side veins
        float y = p.y;
        float w = 0.56 * (1.0 - y * y) * (0.8 + 0.2 * (1.0 - y));
        float body = smoothstep(0.0, 0.06, w - abs(p.x));
        float stem = (1.0 - smoothstep(0.025, 0.05, abs(p.x))) * step(y, -0.7) * step(-1.0, y);
        a = max(body, stem);
        float rib = 1.0 - smoothstep(0.012, 0.035, abs(p.x));
        float veins = 1.0 - smoothstep(0.0, 0.07, abs(fract((y - abs(p.x) * 0.9) * 4.5) - 0.5) - 0.38);
        float centre = 1.0 - abs(p.x) / max(w, 0.02);
        col *= 0.78 + 0.3 * centre;
        col *= 1.0 - (rib * 0.32 + veins * 0.16 * body);
    } else if (shape == STAR) {
        float core = exp(-r * r * 30.0);
        float rays = exp(-abs(p.x) * 16.0) * exp(-abs(p.y) * 2.6) + exp(-abs(p.y) * 16.0) * exp(-abs(p.x) * 2.6);
        float glow = exp(-r * r * 6.0) * 0.3;
        a = core + rays * 0.75 + glow;
        col = mix(col, vec3(1.0), core * 0.7);
    } else if (shape == WING) {
        // butterfly wing: x from the body (-1) to the tip (1), y from the back (-1) to the front (1)
        vec2 q = vec2(p.x * 0.5 + 0.5, p.y);
        // forewing: long, swept forward towards the tip; hindwing: rounder, behind it
        vec2 fq = q - vec2(0.5, 0.22);
        fq = mat2(0.9, -0.44, 0.44, 0.9) * fq;
        vec2 f = fq / vec2(0.56, 0.36);
        vec2 hq = q - vec2(0.33, -0.36);
        hq = mat2(0.94, 0.34, -0.34, 0.94) * hq;
        vec2 h = hq / vec2(0.34, 0.46);
        float fore = 1.0 - length(f);
        float hind = 1.0 - length(h);
        float m = max(fore, hind);
        a = smoothstep(0.0, 0.07, m) * step(0.0, q.x);
        float border = 1.0 - smoothstep(0.07, 0.2, m);
        float spots = border * smoothstep(0.6, 0.95, sin(atan(f.y, f.x) * 13.0)) * smoothstep(0.03, 0.09, m) * step(0.0, fore - hind);
        float veins = 1.0 - smoothstep(0.0, 0.05, abs(fract(atan(p.y, q.x + 0.12) * 2.4) - 0.5) - 0.43);
        col *= 0.72 + 0.45 * (1.0 - q.x);
        col *= 1.0 - veins * 0.3 * (1.0 - border);
        col = mix(col, col * 0.12, border);
        col = mix(col, vec3(1.0), spots * 0.85);
    } else if (shape == BUBBLE) {
        // soap bubble: thin iridescent film, bright rim and a window highlight
        float rim = smoothstep(0.6, 0.97, r) * (1.0 - smoothstep(0.97, 1.0, r));
        float ang = atan(p.y, p.x);
        float hue = fract(r * 1.6 + ang * 0.16 + CameraPos.w * 0.12);
        vec3 film = 0.5 + 0.5 * cos(6.2832 * (hue + vec3(0.0, 0.33, 0.67)));
        col = mix(vec3(1.0), film, 0.7) * vertexColor.rgb;
        vec2 hp = p - vec2(-0.36, 0.4);
        vec2 hp2 = p - vec2(0.32, -0.36);
        float spec = exp(-dot(hp, hp) * 38.0) * 1.1 + exp(-dot(hp2, hp2) * 110.0) * 0.45;
        a = (0.05 + rim * 0.85 + spec) * (1.0 - smoothstep(0.985, 1.0, r));
        col = mix(col, vec3(1.0), clamp(spec, 0.0, 1.0));
    } else if (shape == HEART) {
        vec2 q = vec2(p.x * 0.66, p.y * 0.6 + 0.52);
        float d = sdHeart(q);
        float body = 1.0 - smoothstep(-0.012, 0.012, d);
        float glow = exp(-max(d, 0.0) * 16.0) * 0.45;
        a = body + glow * (1.0 - body);
        col *= 0.78 + 0.42 * smoothstep(0.0, -0.25, d);
        vec2 hl = q - vec2(-0.22, 0.8);
        col = mix(col, vec3(1.0), exp(-dot(hl, hl) * 70.0) * 0.7 * body);
    } else if (shape == LANTERN) {
        // sky lantern: paper body glowing from the flame at its opening, soft halo around it
        float y = p.y;
        float w = 0.6 + 0.12 * y;
        float d = max(abs(p.x) - w, abs(y - 0.02) - 0.82);
        float body = 1.0 - smoothstep(-0.03, 0.03, d);
        vec3 paper = mix(vec3(1.0, 0.88, 0.58), vec3(1.0, 0.45, 0.14), smoothstep(-0.8, 0.8, y));
        float flame = exp(-(p.x * p.x * 26.0 + (y + 0.6) * (y + 0.6) * 34.0));
        float ribs = 1.0 - smoothstep(0.0, 0.05, abs(fract(p.x / max(w, 0.1) * 1.5 + 0.5) - 0.5) - 0.44);
        paper *= 1.0 - ribs * 0.25;
        paper = mix(paper, vec3(1.0, 0.97, 0.8), flame);
        float halo = exp(-max(d, 0.0) * 6.0) * 0.4;
        a = body * 0.92 + halo * (1.0 - body);
        col = mix(vec3(1.0, 0.55, 0.2), paper, body) * vertexColor.rgb;
    } else if (shape == TRAIL) {
        float across = exp(-p.x * p.x * 4.5);
        a = across * 0.85;
        col = mix(col, vec3(1.0), exp(-p.x * p.x * 30.0) * 0.4);
    } else if (shape == BOKEH) {
        // out-of-focus light: flat disc with a slightly brighter rim
        float disc = 1.0 - smoothstep(0.86, 1.0, r);
        float rim = smoothstep(0.55, 0.95, r) * disc;
        a = disc * 0.42 + rim * 0.33;
    } else if (shape == TILE) {
        // a hologram tile: square outline with brighter corners, a faint 3x3 grid inside and a scan line running over it
        vec2 q = abs(p);
        float box = max(q.x, q.y);
        float edge = abs(box - 0.78);
        float line = 1.0 - smoothstep(0.015, 0.06, edge);
        float glow = exp(-edge * 13.0) * 0.45;
        float inside = 1.0 - smoothstep(0.76, 0.8, box);
        float corner = smoothstep(0.5, 0.62, min(q.x, q.y)) * line;
        float grid = (1.0 - smoothstep(0.008, 0.03, abs(q.x - 0.26))) + (1.0 - smoothstep(0.008, 0.03, abs(q.y - 0.26)));
        float scanY = (fract(CameraPos.w * 0.45 + float(variant) * 0.137) * 2.0 - 1.0) * 0.8;
        float scan = exp(-(p.y - scanY) * (p.y - scanY) * 90.0) * inside;
        a = line * 0.8 + glow * (1.0 - line) + corner * 0.7 + min(grid, 1.0) * 0.22 * inside + inside * 0.07 + scan * 0.45;
        a *= 1.0 - smoothstep(0.93, 1.0, box);
        col = mix(col, vec3(1.0), corner * 0.5 + scan * 0.35);
    } else if (shape == HEXF) {
        // a honeycomb cell: hexagon outline, glowing corners and an inner hexagon that breathes
        float d = sdHex(p, 0.7);
        float line = 1.0 - smoothstep(0.012, 0.05, abs(d));
        float glow = exp(-abs(d) * 11.0) * 0.4;
        float inner = 1.0 - smoothstep(0.008, 0.03, abs(sdHex(p, 0.42)));
        float pulse = 0.5 + 0.5 * sin(CameraPos.w * 2.1 + float(variant) * 0.9);
        float fill = (1.0 - smoothstep(-0.02, 0.0, d)) * (0.05 + 0.12 * pulse);
        float corners = 0.0;
        for (int i = 0; i < 6; i++) {
            float an = 0.5236 + float(i) * 1.0472;
            vec2 c = vec2(cos(an), sin(an)) * 0.808;
            corners += exp(-dot(p - c, p - c) * 140.0);
        }
        a = line * 0.75 + glow * (1.0 - line) + inner * 0.25 * pulse + fill + corners * 0.8;
        a *= 1.0 - smoothstep(0.92, 1.0, r);
        col = mix(col, vec3(1.0), clamp(corners, 0.0, 1.0) * 0.6);
    } else if (shape == STAR5) {
        // a five-pointed star with a soft glow and a hot centre
        float d = sdStar5(p, 0.62, 0.42);
        float body = 1.0 - smoothstep(-0.015, 0.02, d);
        float glow = exp(-max(d, 0.0) * 8.0) * 0.5;
        float core = exp(-r * r * 28.0);
        a = body * (0.7 + 0.3 * (1.0 - smoothstep(0.0, 0.45, r))) + glow * (1.0 - body) + core * 0.5;
        a *= 1.0 - smoothstep(0.85, 1.0, r);
        col = mix(col, vec3(1.0), core * 0.6 + body * 0.18);
    } else if (shape == FLAME) {
        // a will-o'-wisp: a cold flame licking upwards, a bright heart at its base and a soft halo
        float tt = CameraPos.w * 3.0 + float(variant) * 1.7;
        vec2 q = p;
        q.x += sin(q.y * 3.2 + tt * 2.1) * 0.09 * (q.y + 1.0) * 0.5;
        float yy = q.y + 0.35;
        float w = q.y < -0.35 ? sqrt(max(0.42 * 0.42 - yy * yy, 0.0)) : 0.42 * pow(max(1.0 - yy / 1.25, 0.0), 1.3);
        w *= 0.82 + 0.36 * vnoise(vec2(q.x * 4.0, q.y * 3.0 - tt * 1.4));
        float d = abs(q.x) - w;
        float body = (1.0 - smoothstep(-0.1, 0.05, d)) * (1.0 - smoothstep(0.55, 0.95, q.y));
        float heart = exp(-(q.x * q.x * 18.0 + (q.y + 0.4) * (q.y + 0.4) * 12.0));
        float halo = exp(-r * r * 3.0) * 0.3;
        a = body * 0.7 + heart * 0.75 + halo * (1.0 - body);
        a *= 1.0 - smoothstep(0.9, 1.0, r);
        col = mix(col, vec3(1.0), heart * 0.65);
    } else if (shape == GLYPH) {
        // a character of falling code: 5 x 7 round dots, which ones light up depends on the variant
        vec2 g = (p * 0.5 + 0.5) * vec2(5.0, 7.0);
        vec2 cell = floor(g);
        float lit = step(0.56, hash2(cell + float(variant) * vec2(7.13, 3.71)));
        // every glyph keeps a spine, so it reads as a character and not as noise
        lit = max(lit, step(abs(cell.x - 2.0), 0.0) * step(0.35, hash2(vec2(cell.y, float(variant)))));
        float dotD = length(fract(g) - 0.5);
        float px = (1.0 - smoothstep(0.24, 0.42, dotD)) * lit;
        float inside = step(0.0, g.x) * step(g.x, 5.0) * step(0.0, g.y) * step(g.y, 7.0);
        a = px * inside + exp(-r * r * 2.5) * 0.08;
        col = mix(col, vec3(1.0), px * 0.25);
    } else if (shape == RUNE) {
        // a glowing rune in a thin circle: a stave and branches chosen by the variant
        float d = 9.0;
        int n = 0;
        for (int i = 0; i < 12; i++) {
            if (hash2(vec2(float(variant), float(i))) > 0.72) {
                d = min(d, sdSegment(p, RUNE_SEG[i].xy, RUNE_SEG[i].zw));
                n++;
            }
        }
        if (n == 0) {
            int j = variant - (variant / 12) * 12;
            d = min(d, sdSegment(p, RUNE_SEG[j].xy, RUNE_SEG[j].zw));
        }
        if (hash2(vec2(float(variant), 31.0)) > 0.2) d = min(d, sdSegment(p, vec2(0.0, 0.7), vec2(0.0, -0.7)));
        float stroke = 1.0 - smoothstep(0.035, 0.07, d);
        float glow = exp(-d * 12.0) * 0.5;
        float ring = 1.0 - smoothstep(0.012, 0.035, abs(r - 0.88));
        float ticks = ring * smoothstep(0.6, 0.9, sin(atan(p.y, p.x) * 12.0 + float(variant)));
        a = stroke + glow * (1.0 - stroke) + ring * 0.45 + ticks * 0.4 + exp(-r * r * 3.0) * 0.06;
        a *= 1.0 - smoothstep(0.95, 1.0, r);
        col = mix(col, vec3(1.0), stroke * 0.35);
    } else if (shape == NOTE) {
        // a music note: an eighth note, or (odd variants) two beamed ones
        float d;
        if (variant - (variant / 2) * 2 == 0) {
            d = sdEllipse(p, vec2(-0.2, -0.55), vec2(0.27, 0.19), 0.4);
            d = min(d, sdSegment(p, vec2(0.05, -0.5), vec2(0.05, 0.72)) - 0.05);
            d = min(d, sdSegment(p, vec2(0.05, 0.72), vec2(0.38, 0.38)) - 0.06);
            d = min(d, sdSegment(p, vec2(0.38, 0.38), vec2(0.32, 0.1)) - 0.045);
        } else {
            d = sdEllipse(p, vec2(-0.52, -0.58), vec2(0.23, 0.16), 0.4);
            d = min(d, sdEllipse(p, vec2(0.36, -0.44), vec2(0.23, 0.16), 0.4));
            d = min(d, sdSegment(p, vec2(-0.31, -0.54), vec2(-0.31, 0.55)) - 0.045);
            d = min(d, sdSegment(p, vec2(0.57, -0.4), vec2(0.57, 0.7)) - 0.045);
            d = min(d, sdSegment(p, vec2(-0.31, 0.5), vec2(0.57, 0.65)) - 0.08);
        }
        float body = 1.0 - smoothstep(-0.01, 0.02, d);
        float glow = exp(-max(d, 0.0) * 12.0) * 0.45;
        a = body + glow * (1.0 - body);
        a *= 1.0 - smoothstep(0.92, 1.0, max(abs(p.x), abs(p.y)));
        col = mix(col, vec3(1.0), body * 0.3);
    } else if (shape == GLITCH) {
        // a broken piece of the screen: bands that jump sideways, red / blue split edges and scan lines
        float ts = floor(CameraPos.w * 14.0 + float(variant) * 3.1);
        float bands = 3.0 + float(variant - (variant / 4) * 4);
        float band = floor((p.y * 0.5 + 0.5) * bands);
        float shift = (hash2(vec2(band, ts)) - 0.5) * 0.5 * step(0.5, hash2(vec2(band + 9.0, ts)));
        float on = step(0.16, hash2(vec2(band, ts + 77.0)));
        float split = 0.08 + 0.1 * hash2(vec2(ts, 3.0));
        float x = p.x + shift;
        float mR = 1.0 - smoothstep(0.8, 0.88, abs(x + split));
        float mG = 1.0 - smoothstep(0.8, 0.88, abs(x));
        float mB = 1.0 - smoothstep(0.8, 0.88, abs(x - split));
        float scan = 0.65 + 0.35 * step(0.5, fract(p.y * bands * 2.5));
        float ends = 1.0 - smoothstep(0.88, 1.0, abs(p.y));
        col = vec3(mR, mG, mB) * (0.45 + 0.55 * vertexColor.rgb) * 1.15;
        a = max(mR, max(mG, mB)) * on * scan * ends * 0.9;
    } else if (shape == DANDELION) {
        // a dandelion seed: a fine parachute of hairs on a thin stalk, the seed hanging below
        vec2 c = vec2(0.0, 0.1);
        vec2 q = p - c;
        float rd = length(q);
        float ang = atan(q.y, q.x);
        const float A0 = -0.35, A1 = 3.4916, N = 15.0;
        float stp = (A1 - A0) / (N - 1.0);
        float k = clamp(floor((ang - A0) / stp + 0.5), 0.0, N - 1.0);
        float ak = A0 + k * stp;
        float L = 0.78;
        float rayD = rd * abs(sin(ang - ak));
        float ray = (1.0 - smoothstep(0.006, 0.022, rayD)) * step(rd, L) * step(0.0, cos(ang - ak));
        float inArc = smoothstep(A0 - 0.25, A0, ang) * (1.0 - smoothstep(A1, A1 + 0.25, ang));
        float tuft = exp(-(rd - L * 0.93) * (rd - L * 0.93) * 120.0) * inArc * 0.45;
        float stalk = (1.0 - smoothstep(0.008, 0.024, sdSegment(p, vec2(0.0, 0.1), vec2(0.0, -0.62))));
        float seed = 1.0 - smoothstep(-0.01, 0.02, sdEllipse(p, vec2(0.0, -0.74), vec2(0.06, 0.15), 0.0));
        a = max(max(ray * 0.75, tuft), max(stalk * 0.8, seed));
        col = mix(col, col * vec3(0.7, 0.62, 0.5), seed);
        a *= 1.0 - smoothstep(0.92, 1.0, r);
    } else if (shape == JELLY) {
        // a glowing jellyfish: a pulsing bell with a bright rim and wavy tentacles below it
        float ph = CameraPos.w * 1.7 + float(variant) * 0.73;
        float pulse = 0.5 + 0.5 * sin(ph);
        vec2 bc = vec2(0.0, 0.16);
        vec2 rr = vec2(0.6 - 0.12 * pulse, 0.46 + 0.08 * pulse);
        vec2 q = (p - bc) / rr;
        float bellD = length(q) - 1.0;
        float lip = q.y + 0.18 + 0.05 * sin(q.x * 16.0);
        float bell = (1.0 - smoothstep(-0.06, 0.04, bellD)) * smoothstep(-0.04, 0.06, lip);
        float rim = exp(-abs(bellD) * 14.0) * smoothstep(-0.04, 0.06, lip);
        vec2 gq = q - vec2(0.0, 0.25);
        float heart = exp(-dot(gq, gq) * 3.0) * bell;
        float tent = 0.0;
        float yTop = bc.y - rr.y * 0.15;
        for (int i = 0; i < 5; i++) {
            float fx = (float(i) - 2.0) * 0.2 * (1.0 - 0.2 * pulse);
            float along = yTop - p.y;
            float x = fx + sin(along * 7.0 - ph * 2.0 + float(i) * 1.3) * 0.07 * along;
            float dd = abs(p.x - x);
            float t1 = (1.0 - smoothstep(0.01, 0.035, dd)) * step(0.0, along) * (1.0 - smoothstep(0.55, 1.05, along));
            tent = max(tent, t1);
        }
        a = bell * (0.28 + 0.45 * heart) + rim * 0.65 + tent * 0.5;
        a *= 1.0 - smoothstep(0.94, 1.0, max(abs(p.x), abs(p.y)));
        col = mix(col, vec3(1.0), clamp(rim * 0.35 + heart * 0.3, 0.0, 1.0));
    } else if (shape == SNOWFLAKE) {
        // a six-armed snow crystal: a hexagon in the middle, every arm with three pairs of side branches
        float sector = 1.0471976;
        float an = atan(p.y, p.x);
        float a6 = mod(an + sector * 0.5, sector) - sector * 0.5;
        vec2 q = vec2(cos(a6), abs(sin(a6))) * r;
        float h1 = hash2(vec2(float(variant), 1.0)), h2 = hash2(vec2(float(variant), 2.0));
        float d = sdSegment(q, vec2(0.0), vec2(0.86, 0.0));
        vec2 dir = vec2(0.5, 0.866);
        d = min(d, sdSegment(q, vec2(0.28 + 0.06 * h1, 0.0), vec2(0.28 + 0.06 * h1, 0.0) + (0.2 + 0.1 * h2) * dir));
        d = min(d, sdSegment(q, vec2(0.5, 0.0), vec2(0.5, 0.0) + (0.17 + 0.07 * h1) * dir));
        d = min(d, sdSegment(q, vec2(0.69, 0.0), vec2(0.69, 0.0) + 0.1 * dir));
        d = min(d, abs(sdHex(p, 0.15 + 0.05 * h2)));
        float body = 1.0 - smoothstep(0.022, 0.048, d);
        float glow = exp(-d * 16.0) * 0.25;
        a = body * 0.95 + glow * (1.0 - body);
        a *= 1.0 - smoothstep(0.92, 1.0, r);
        col *= 0.9 + 0.2 * (1.0 - r);
    } else if (shape == NEBULA) {
        // a soft cloud of cosmic gas whose colour shifts inside it
        vec2 o = vec2(float(variant) * 3.7, float(variant) * 1.9);
        float n = fbm(p * 1.5 + o + vec2(CameraPos.w * 0.02, 0.0));
        float n2 = fbm(p * 2.8 - o * 0.5);
        float mask = exp(-r * r * 2.0) * (1.0 - smoothstep(0.7, 1.0, r));
        float dens = smoothstep(0.3, 0.8, n) * mask;
        col = mix(col, col.gbr, n2 * 0.5) * (0.85 + 0.6 * dens);
        a = dens + mask * 0.06;
    } else if (shape == LINE) {
        // a thin even line (x across, y along) with soft ends
        float body = 1.0 - smoothstep(0.25, 1.0, abs(p.x));
        float core = exp(-p.x * p.x * 18.0);
        a = (body * 0.55 + core * 0.5) * (1.0 - smoothstep(0.82, 1.0, abs(p.y)));
    } else if (shape == CRYSTAL) {
        // a floating crystal shard: a long gem, its facets lit differently, a shine sliding over it
        float y = p.y;
        float w = 0.5 * pow(max(1.0 - abs(y), 0.0), 0.75) * (y > 0.0 ? 1.0 : 0.85);
        float d = abs(p.x) - w;
        float body = 1.0 - smoothstep(-0.03, 0.02, d);
        float facet = (p.x > 0.0 ? 0.78 : 1.12) * (y > 0.2 ? 1.12 : (y < -0.2 ? 0.82 : 1.0));
        float edges = exp(-abs(p.x) * 45.0) * 0.5 + exp(-abs(abs(y) - 0.2) * 40.0) * 0.25;
        float s = fract(CameraPos.w * 0.22 + float(variant) * 0.137) * 3.2 - 1.6;
        float sh = (y + p.x * 0.6 - s) * 5.0;
        float shine = exp(-sh * sh);
        float glow = exp(-max(d, 0.0) * 12.0) * 0.35 * (1.0 - smoothstep(0.85, 1.0, abs(y)));
        a = body * 0.82 + glow * (1.0 - body);
        col = col * facet + vec3(1.0) * (edges + shine * 0.7) * body;
        a *= 1.0 - smoothstep(0.95, 1.0, abs(y));
    } else if (shape == PLASMA) {
        // a ball of plasma: a hot core and arcs of lightning crackling out of it, jumping about
        float T = CameraPos.w;
        float core = exp(-r * r * 22.0);
        float glow = exp(-r * r * 4.0) * 0.35;
        float sr = (r - 0.32) * 14.0;
        float shell = exp(-sr * sr) * 0.35;
        float arcs = 0.0;
        float ang = atan(p.y, p.x);
        for (int i = 0; i < 4; i++) {
            float fi = float(i);
            float tick = floor(T * 9.0 + fi * 3.7 + float(variant));
            float base = hash2(vec2(fi + float(variant) * 0.31, tick)) * 6.2832;
            float jag = (vnoise(vec2(r * 9.0, tick * 1.7 + fi * 5.0)) - 0.5) * 0.9;
            float da = abs(mod(ang - base - jag * 0.5 + 3.14159, 6.28318) - 3.14159);
            float len = 0.55 + 0.4 * hash2(vec2(tick, fi + 4.0));
            float dr = da * r * 22.0;
            arcs += exp(-dr * dr) * smoothstep(0.12, 0.25, r) * (1.0 - smoothstep(len - 0.1, len, r));
        }
        a = core + glow + shell + arcs * 0.9;
        a *= 1.0 - smoothstep(0.85, 1.0, r);
        col = mix(col, vec3(1.0), clamp(core * 0.8 + arcs * 0.5, 0.0, 1.0));
    } else if (shape == SPIRAL) {
        // a tiny spiral galaxy: a bright bulge and two arms of stars winding round it, turning slowly
        float spin = CameraPos.w * (0.25 + 0.2 * hash2(vec2(float(variant), 5.0)));
        float ang = atan(p.y, p.x) - spin;
        float lr = log(max(r, 0.02));
        float arm = pow(0.5 + 0.5 * cos(2.0 * ang + 4.0 * lr), 3.0);
        float disc = exp(-r * 3.2) * (1.0 - smoothstep(0.8, 1.0, r));
        float dust = vnoise(p * 9.0 + float(variant));
        float bulge = exp(-r * r * 30.0);
        float stars = step(0.93, hash2(floor(p * 40.0) + float(variant))) * disc * 1.5;
        a = disc * (0.15 + arm * 0.75 * (0.6 + 0.4 * dust)) + bulge * 0.9 + stars;
        col = mix(col, vec3(1.0, 0.92, 0.8), clamp(bulge * 0.8 + stars * 0.5, 0.0, 1.0));
        col = mix(col, col.brg, smoothstep(0.2, 0.8, r) * 0.35);
    } else if (shape == FAIRY) {
        // a fairy: a glowing little body and four see-through wings beating fast
        float T = CameraPos.w * 22.0 + float(variant) * 1.3;
        float flap = 0.55 + 0.45 * sin(T);
        vec2 q = vec2(abs(p.x), p.y);
        vec2 u = (q - vec2(0.38 * flap, 0.22)) / vec2(0.34 * flap + 0.04, 0.3);
        vec2 l = (q - vec2(0.28 * flap, -0.2)) / vec2(0.24 * flap + 0.03, 0.2);
        float lu = length(u), ll = length(l);
        float wu = 1.0 - smoothstep(0.85, 1.0, lu);
        float wl = 1.0 - smoothstep(0.85, 1.0, ll);
        float wings = max(wu, wl);
        float wrim = max(smoothstep(0.65, 0.95, lu) * wu, smoothstep(0.65, 0.95, ll) * wl);
        float body = exp(-(p.x * p.x * 60.0 + p.y * p.y * 14.0));
        float glow = exp(-r * r * 6.0) * 0.4;
        a = body * 1.2 + glow + wings * 0.28 + wrim * 0.35;
        col = mix(col, vec3(1.0), clamp(body * 0.7 + wrim * 0.4, 0.0, 1.0));
        a *= 1.0 - smoothstep(0.9, 1.0, max(abs(p.x), abs(p.y)));
    } else if (shape == CONFETTI) {
        // a strip of confetti: a small rectangle with a metallic glint that flickers as it turns
        float box = max(abs(p.x) / 0.6, abs(p.y));
        a = 1.0 - smoothstep(0.88, 1.0, box);
        float glint = pow(0.5 + 0.5 * sin(CameraPos.w * 6.0 + float(variant) * 2.3 + p.y * 2.0), 8.0);
        col = col * (0.85 + 0.25 * p.x) + vec3(1.0) * glint * 0.45;
    } else if (shape == BAT) {
        // a bat: a small body with ears, glowing eyes, and two jagged wings beating up and down
        float T = CameraPos.w * 14.0 + float(variant) * 1.7;
        vec2 q = vec2(abs(p.x), p.y);
        vec2 w = vec2(q.x, q.y - sin(T) * 0.35 * q.x);
        float top = 0.18 + 0.12 * sin(w.x * 3.1);
        float bottom = -0.05 - 0.22 * w.x + 0.12 * abs(sin(w.x * 9.0));
        float wing = step(0.08, w.x) * step(w.x, 0.95) * smoothstep(bottom - 0.02, bottom + 0.02, w.y)
                * (1.0 - smoothstep(top - 0.02, top + 0.02, w.y));
        float body = 1.0 - smoothstep(-0.02, 0.02, sdEllipse(p, vec2(0.0, 0.0), vec2(0.14, 0.24), 0.0));
        float ears = 1.0 - smoothstep(-0.01, 0.02, sdSegment(q, vec2(0.06, 0.18), vec2(0.1, 0.36)) - 0.035);
        a = max(wing, max(body, ears));
        vec2 ev = q - vec2(0.05, 0.08);
        float eye = exp(-dot(ev, ev) * 900.0);
        col = mix(col, vec3(1.0, 0.25, 0.2), eye);
        a *= 1.0 - smoothstep(0.95, 1.0, max(abs(p.x), abs(p.y)));
    } else if (shape == GHOST) {
        // a little ghost: a round head, a hem that ripples, two dark eyes and a mouth that opens and closes
        float T = CameraPos.w * 3.0 + float(variant);
        float hem = -0.62 + 0.09 * sin(p.x * 11.0 + T * 2.0);
        float head = length(p - vec2(0.0, 0.15)) - 0.55;
        float sides = abs(p.x) - 0.55;
        float d = p.y > 0.15 ? head : max(sides, hem - p.y);
        float body = 1.0 - smoothstep(-0.03, 0.03, d);
        float glow = exp(-max(d, 0.0) * 10.0) * 0.35;
        vec2 e = vec2(abs(p.x) - 0.2, p.y - 0.2);
        float eyes = 1.0 - smoothstep(0.07, 0.1, length(e / vec2(1.0, 1.4)));
        float mouth = (1.0 - smoothstep(0.05, 0.08, length((p - vec2(0.0, -0.05)) / vec2(1.0, 1.3)))) * (0.5 + 0.5 * sin(T * 0.7));
        float face = max(eyes, mouth) * body;
        a = max(body * 0.78 + glow * (1.0 - body), face);
        col = mix(col, vec3(0.06, 0.07, 0.12), face);
        a *= 1.0 - smoothstep(0.95, 1.0, max(abs(p.x), abs(p.y)));
    } else if (shape == BALLOON) {
        // a party balloon on its string: a shiny round body, a knot, the string swaying below
        float d = sdEllipse(p, vec2(0.0, 0.42), vec2(0.86, 0.5), 0.0);
        float body = 1.0 - smoothstep(-0.02, 0.02, d);
        float knot = 1.0 - smoothstep(-0.01, 0.02, sdSegment(p, vec2(-0.06, -0.12), vec2(0.06, -0.12)) - 0.03);
        float sx = sin(p.y * 6.0 + CameraPos.w * 2.0 + float(variant)) * 0.08 * (-p.y);
        float str = (1.0 - smoothstep(0.01, 0.03, abs(p.x - sx))) * step(p.y, -0.1) * step(-1.0, p.y) * 0.8;
        vec2 hl = (p - vec2(-0.32, 0.62)) / vec2(1.0, 0.55);
        float spec = exp(-dot(hl, hl) * 30.0);
        float shade = 0.65 + 0.45 * clamp(-d / 0.4, 0.0, 1.0);
        a = max(body, max(knot, str));
        col = col * mix(1.0, shade, body);
        col = mix(col, vec3(1.0), spec * body * 0.8);
        col = mix(col, vec3(0.85), str * (1.0 - body));
    } else if (shape == DRAGONFLY) {
        vec2 q = vec2(abs(p.x), p.y);
        float flap = 0.39 + 0.61 * abs(sin(CameraPos.w * 23.0 + float(variant)));
        q.x /= flap;
        float fore = sdEllipse(q, vec2(0.47, 0.24), vec2(0.45, 0.15), 0.32);
        float rear = sdEllipse(q, vec2(0.43, 0.00), vec2(0.40, 0.17), -0.34);
        float wings = edgeMask(min(fore, rear));
        float vein = min(sdSegment(q, vec2(0.03, 0.08), vec2(0.86, 0.37)),
                sdSegment(q, vec2(0.03, 0.08), vec2(0.77, -0.12)));
        float glint = 0.38 + 0.32 * sin(q.x * 6.0 + q.y * 3.0 + CameraPos.w * 2.5);
        float abdomen = sdEllipse(p, vec2(0.0, -0.18), vec2(0.071, 0.52), 0.0);
        float head = length(q - vec2(0.071, 0.34)) - 0.10;
        float body = edgeMask(min(abdomen, head));
        vec3 membrane = mix(col * 0.62, vec3(0.76, 0.96, 1.0) * max(col.g, col.b), glint);
        membrane *= 0.90 + 0.15 * edgeMask(vein - 0.027);
        col = mix(membrane, col * (0.70 + 0.25 * cos(p.y * 30.0)), body);
        a = mix(wings * (0.54 + 0.19 * glint), 1.0, body);
    } else if (shape == PRISM_DROP) {
        float width = 0.56 - 0.52 * abs(p.y + 0.08);
        float crystal = edgeMask(max(abs(p.x) - width, abs(p.y) - 0.76));
        float facet = smoothstep(-0.06, 0.05, p.x + p.y * 0.08);
        vec3 spectrum = 0.66 + 0.34 * cos(vec3(0.0, 2.09, 4.18) + p.y * 3.6 + float(variant) * 0.63);
        float flash = exp(-abs(p.x + 0.16 - p.y * 0.07) * 17.0) * exp(-abs(p.y + 0.25) * 2.5);
        col = mix(col * 0.48, mix(spectrum * max(col.g, col.b), col, 0.65), facet);
        col = mix(col, vec3(max(col.g, col.b)), flash * 0.85);
        a = crystal * (0.78 + 0.22 * flash);
    } else if (shape == GINKGO) {
        vec2 q = p * vec2(1.19, 1.0) - vec2(0.0, -0.56);
        float fanAngle = atan(abs(q.x), max(q.y, 0.0001));
        float radius = 1.23 - 0.13 * cos(fanAngle * 14.0) - 0.11 * exp(-fanAngle * 25.0);
        float fan = edgeMask(max(length(q * vec2(1.03, 1.0)) - radius, (fanAngle - 1.13) * length(q)));
        fan *= edgeMask(-q.y);
        float stem = edgeMask(sdSegment(p, vec2(0.0, -0.49), vec2(-0.10, -0.90)) - 0.028);
        float veins = pow(0.5 + 0.5 * cos(atan(q.x, max(q.y, 0.0001)) * 66.0), 6.0);
        float shade = mix(0.67, 1.08, smoothstep(-0.56, 0.47, p.y));
        col *= mix(0.71, shade - 0.13 * veins, fan);
        a = max(fan, stem);
    } else if (shape == CRANE) {
        float glide = sin(CameraPos.w * 2.6 + float(variant));
        vec2 body = vec2(-0.15, -0.11), keel = vec2(0.26, -0.38);
        vec2 nose = vec2(-0.47, 0.43), collar = vec2(0.03, -0.24);
        vec2 tail = vec2(0.91, 0.23);
        float farWing = triangleMask(p, body, vec2(-0.24, 0.82 - glide * 0.14), vec2(0.52, 0.21));
        float tailMask = triangleMask(p, body, tail, keel);
        float neck = max(triangleMask(p, body, nose, vec2(-0.33, 0.45)),
                triangleMask(p, body, vec2(-0.33, 0.45), collar));
        float head = triangleMask(p, nose, vec2(-0.70, 0.31), vec2(-0.34, 0.46));
        float nearWing = triangleMask(p, vec2(0.50, 0.14), vec2(-0.31, -0.77 + glide * 0.17), keel);
        float fold = triangleMask(p, body, keel, vec2(0.50, 0.14));
        vec3 paper = col;
        col = paper * 0.70;
        col = mix(col, paper * 0.88, tailMask);
        col = mix(col, paper * 1.08, max(head, neck));
        col = mix(col, paper * 0.63, nearWing);
        col = mix(col, paper * 1.04, fold);
        a = max(max(farWing, tailMask), max(max(neck, head), max(nearWing, fold)));
    } else if (shape == PEARL_RING) {
        float phase = CameraPos.w * 1.55 + float(variant) * 0.79;
        float angle = atan(p.y, p.x) + phase;
        float ring = edgeMask(abs(r - 0.67) - 0.043);
        col *= 0.85 + 0.15 * cos(angle + vec3(0.0, 2.09, 4.18));
        if (variant < 100) {
            float pearl = pow(0.5 + 0.5 * cos(angle * 3.0), 18.0);
            float halo = exp(-abs(r - 0.67) * 20.0) * 0.32;
            a = ring * (0.47 + 0.53 * pearl) + halo;
            col = mix(col, vec3(0.96, 0.94, 1.0), pearl * 0.82);
        } else {
            a = ring * 0.7;
        }
    } else {
        // STREAK: x across, y along the motion (y = 1 is the head)
        float across = exp(-p.x * p.x * 7.0);
        float along = smoothstep(-1.0, 0.55, p.y) * (1.0 - smoothstep(0.75, 1.0, p.y));
        float head = exp(-(p.x * p.x * 9.0 + (p.y - 0.62) * (p.y - 0.62) * 22.0));
        a = across * along * 0.75 + head;
        col = mix(col, vec3(1.0, 0.95, 0.85), head * 0.5);
    }

    a *= vertexColor.a;
    if (a < 0.003) {
        discard;
    }

    // soft particles: fade where the sprite meets geometry
    vec2 uv = gl_FragCoord.xy * Screen.zw;
    float sd = texture(DepthSampler, uv).r;
    if (sd < 0.99999) {
        float sceneZ = -viewPos(uv, sd).z;
        a *= clamp((sceneZ - fragZ) / max(FogD.z, 0.01), 0.0, 1.0);
    }
    a *= smoothstep(0.12, 0.45, fragZ);

    // the same fog as the world (analytic, without the swirling wisps)
    if (FogD.y > 0.001) {
        float dist = length(relPos);
        float y = CameraPos.y + relPos.y;
        float H = max(FogB.z, 0.25);
        float mist = (exp(-max(y - FogB.y, 0.0) / H) + exp(-max(CameraPos.y - FogB.y, 0.0) / H)) * 0.5;
        float T = (FogA.a * max(dist - FogB.x, 0.0) + FogB.w * mist * dist) * FogD.y;
        float trans = exp(-T);
        bool glowing = shape != FLAKE && shape != PETAL && shape != LEAF && shape != WING && shape != BUBBLE && shape != HEART
                && shape != DANDELION && shape != SNOWFLAKE && shape != CONFETTI && shape != BAT && shape != GHOST
                && shape != BALLOON && shape != DRAGONFLY && shape != PRISM_DROP && shape != GINKGO && shape != CRANE
                && (shape != PEARL_RING || variant < 100);
        if (glowing) a *= trans;
        else col = mix(FogA.rgb, col, trans);
    }

    if (a < 0.003) {
        discard;
    }
    fragColor = vec4(col, min(a, 1.0));
}
