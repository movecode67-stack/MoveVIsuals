#version 330

// Move Visuals - Player Glow. Players and mobs are cut out of the frame with the depth buffer
// (everything drawn after the terrain, inside an entity box) and get a glowing silhouette:
// a soft neon outline, licking flames, crackling electricity, a hologram or a crystal body.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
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
out vec4 fragColor;

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise(vec2 p) {
    vec2 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), f.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), f.x), f.y);
}

float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 3; i++) {
        v += vnoise(p) * a;
        p = p * 2.07 + vec2(13.1, 7.7);
        a *= 0.5;
    }
    return v / 0.875;
}

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

// true when a camera-relative position lies on the body of entity i: inside its hitbox (a little wider for arms
// and held items), but not on the floor under its feet and not on the name tag / hologram above its head
bool onBody(vec3 rel, int i, float side) {
    vec4 b = BoxPos[i];
    vec3 q = rel - b.xyz;
    float hh = BoxExt[i].x;
    if (q.y < -hh + 0.06 || q.y > hh + 0.12) return false;
    return abs(q.x) < b.w + side && abs(q.z) < b.w + side;
}

// 1 when the pixel shows the body of an entity the glow applies to
float mask(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    if (d >= 0.99999) return 0.0;
    if (texture(TerrainDepthSampler, uv).r - d < 5.0e-7) return 0.0;
    vec3 rel = mat3(InvViewMat) * viewPos(uv, d);
    for (int i = 0; i < 16; i++) {
        if (BoxPos[i].w <= 0.0 || BoxExt[i].y < 0.5) continue;
        if (onBody(rel, i, 0.34)) return 1.0;
    }
    return 0.0;
}

const vec2 RING[12] = vec2[](
    vec2(1.0, 0.0), vec2(0.866, 0.5), vec2(0.5, 0.866), vec2(0.0, 1.0), vec2(-0.5, 0.866), vec2(-0.866, 0.5),
    vec2(-1.0, 0.0), vec2(-0.866, -0.5), vec2(-0.5, -0.866), vec2(0.0, -1.0), vec2(0.5, -0.866), vec2(0.866, -0.5));

// how close the silhouette is: 1 right at it, 0 at `radius` pixels away
float halo(vec2 uv, float radius) {
    float g = 0.0;
    for (int k = 1; k <= 3; k++) {
        float r = radius * float(k) / 3.0;
        float hit = 0.0;
        for (int i = 0; i < 12; i++) hit = max(hit, mask(uv + RING[i] * r * Screen.zw));
        g = max(g, hit * (1.0 - float(k - 1) / 3.0));
    }
    return g;
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    vec3 vp = viewPos(texCoord, min(depth, 0.99999));
    vec3 nrm = normalize(cross(dFdx(vp), dFdy(vp)));
    float crease = smoothstep(0.25, 0.9, length(fwidth(nrm)));

    // only pixels near a glowing entity do any work
    vec2 ndc = texCoord * 2.0 - 1.0;
    float dist = 1.0e9;
    for (int i = 0; i < 16; i++) {
        vec4 b = BoxPos[i];
        if (b.w <= 0.0 || BoxExt[i].y < 0.5) continue;
        vec3 c = mat3(ViewMat) * b.xyz;
        float R = max(BoxExt[i].x, b.w) * 1.6 + 1.2;
        if (c.z > -0.3) {
            if (length(b.xyz) < R + 1.0) dist = min(dist, max(length(b.xyz), 0.6));
            continue;
        }
        vec4 cp = ProjMat * vec4(c, 1.0);
        vec2 cn = cp.xy / cp.w;
        vec2 ext = R * vec2(ProjMat[0][0], ProjMat[1][1]) / -c.z;
        if (abs(ndc.x - cn.x) < ext.x && abs(ndc.y - cn.y) < ext.y) dist = min(dist, -c.z);
    }
    if (dist > 1.0e8 || AuraA.a <= 0.0) {
        fragColor = vec4(scene, 1.0);
        return;
    }

    float pxPerBlock = ProjMat[1][1] / dist * Screen.y * 0.5;
    float wpx = clamp(AuraB.y * 0.035 * pxPerBlock, 1.5, 70.0);
    float t = CameraPos.w * AuraB.w;
    int style = int(AuraB.x + 0.5);
    vec3 cA = AuraA.rgb, cB = AuraC.rgb;
    float power = AuraA.a;
    float luma = dot(scene, vec3(0.299, 0.587, 0.114));
    vec2 px = Screen.zw;
    vec2 asp = vec2(Screen.x * Screen.w, 1.0);

    float m = mask(texCoord);
    // crisp rim just inside the silhouette
    float inner = 1.0;
    for (int i = 0; i < 12; i += 2) inner = min(inner, mask(texCoord + RING[i] * max(wpx * 0.22, 1.2) * px));
    float rim = m * (1.0 - inner);

    vec3 col = scene;
    if (style == 0) {
        // soft neon outline
        float g = (1.0 - m) * halo(texCoord, wpx * 1.6);
        col = mix(col, cA * (0.3 + luma * 0.9), m * AuraB.z);
        col += mix(cA, vec3(1.0), 0.55) * rim * 1.5 * power;
        col += cA * g * g * 1.25 * power + cB * g * 0.3 * power;
    } else if (style == 1) {
        // flames licking upwards from the silhouette
        float flame = 0.0, heat = 0.0;
        float H = wpx * 9.0;
        vec2 fuv = texCoord * asp * Screen.y / max(wpx, 1.0) * 0.11;
        float n1 = fbm(fuv * 1.0 + vec2(0.0, -t * 1.9));
        float n2 = fbm(fuv * 2.3 + vec2(4.0, -t * 3.1));
        if (m < 0.5) {
            for (int i = 1; i <= 14; i++) {
                float k = float(i) / 14.0;
                float wob = (n2 - 0.5) * wpx * 3.2 * k;
                if (mask(texCoord + vec2(wob, -H * k) * px) > 0.5) {
                    float shape = smoothstep(k * 0.9 - 0.25, k * 0.9 + 0.15, n1 * 0.8 + n2 * 0.4);
                    flame = shape * (1.0 - k * k);
                    heat = 1.0 - k;
                    break;
                }
            }
        }
        float g = (1.0 - m) * halo(texCoord, wpx * 1.1);
        vec3 fire = mix(cB, cA, smoothstep(0.0, 0.65, heat));
        fire = mix(fire, vec3(1.0, 0.97, 0.88), smoothstep(0.72, 1.0, heat) * 0.8);
        col = mix(col, cA * (0.25 + luma), m * AuraB.z);
        col += fire * flame * 1.7 * power;
        col += cA * g * g * 0.9 * power;
        col += mix(cA, vec3(1.0), 0.6) * rim * (1.1 + 0.5 * n1) * power;
    } else if (style == 2) {
        // crackling electricity: a jagged outline that re-rolls many times per second, with thin arcs
        float st = floor(t * 16.0);
        vec2 q = texCoord * asp * Screen.y / max(wpx, 1.0);
        vec2 jit = vec2(vnoise(q * 0.9 + st * 7.1), vnoise(q * 0.9 + st * 3.3 + 20.0)) - 0.5;
        vec2 juv = texCoord + jit * wpx * 2.2 * px;
        float g = halo(juv, wpx * 1.3);
        float mj = mask(juv);
        float out1 = (1.0 - m) * g;
        float arcN = abs(vnoise(q * 0.55 + st * 1.7) - 0.5) + abs(vnoise(q * 1.3 - st * 2.9) - 0.5) * 0.5;
        float arc = (1.0 - smoothstep(0.0, 0.045, arcN)) * halo(texCoord, wpx * 3.2) * (1.0 - m);
        float flick = 0.65 + 0.35 * hash12(vec2(st, 3.0));
        col = mix(col, cA * (0.3 + luma), m * AuraB.z);
        col += mix(cA, vec3(1.0), 0.7) * (rim * 1.3 + abs(mj - m) * 1.2) * power * flick;
        col += cA * out1 * out1 * 1.3 * power * flick;
        col += mix(cB, vec3(1.0), 0.5) * arc * 1.8 * power * flick;
    } else if (style == 3) {
        // hologram: tinted body, moving scan-lines, a bright sweep and small horizontal glitches
        float gl = step(0.965, hash12(vec2(floor(texCoord.y * Screen.y / 6.0), floor(t * 9.0))));
        vec2 guv = texCoord + vec2(gl * 10.0 * px.x, 0.0);
        float mg = mask(guv);
        vec3 sc = texture(SceneSampler, guv).rgb;
        float l2 = dot(sc, vec3(0.299, 0.587, 0.114));
        float scan = 0.5 + 0.5 * sin(texCoord.y * Screen.y * 1.1 - t * 9.0);
        float wy = (mat3(InvViewMat) * vp).y + CameraPos.y;
        float sweep = exp(-pow((fract(wy * 0.45 - t * 0.4) - 0.5) * 9.0, 2.0));
        float fill = max(AuraB.z, 0.55);
        vec3 body = cA * (0.18 + l2 * 1.15) * (0.72 + 0.28 * scan) + cB * sweep * 0.7 + mix(cA, vec3(1.0), 0.5) * crease * 0.6;
        col = mix(col, body, mg * fill);
        float g = (1.0 - m) * halo(texCoord, wpx * 1.2);
        col += mix(cA, vec3(1.0), 0.5) * rim * 1.2 * power;
        col += cA * g * g * 0.8 * power * (0.8 + 0.2 * scan);
    } else {
        // crystal: a translucent gem body with bright facet edges
        float fres = pow(1.0 - abs(nrm.z), 2.0);
        float facet = hash12(floor(nrm.xy * 3.0 + 0.5) + floor(nrm.z * 3.0)) * 0.5 + 0.5;
        float sparkle = pow(vnoise(texCoord * Screen.xy * 0.35 + t * 2.0), 12.0) * 2.0;
        float fill = max(AuraB.z, 0.6);
        vec3 body = mix(cB, cA, facet) * (0.22 + luma * 0.75) + vec3(1.0) * (fres * 0.55 + sparkle * 0.5) + mix(cA, vec3(1.0), 0.7) * crease * 0.9;
        col = mix(col, body, m * fill);
        float g = (1.0 - m) * halo(texCoord, wpx * 1.2);
        col += mix(cA, vec3(1.0), 0.75) * rim * 1.6 * power;
        col += cA * g * g * 0.9 * power;
    }
    fragColor = vec4(col, 1.0);
}
