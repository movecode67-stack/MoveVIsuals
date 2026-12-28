#version 330

// Move Visuals - Atmosphere. A cinematic sky-and-fog pass on the finished world, before the hand:
// a layer of height fog that lies in the valleys and drifts in slow sheets, coloured by a time-of-day palette
// (cool on the shadow side, warm towards the sun), a far haze that melts the edge of the world into the sky,
// light shafts from the sun, a soft sun flare and a rainbow opposite the sun.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
// the depth right before the entities and right after them (before the translucent terrain); without those copies
// both are the final depth and nothing is kept clear
uniform sampler2D TerrainDepthSampler;
uniform sampler2D EntityDepthSampler;
// the picture right before the entities and right after them; without those copies both are the scene (no effect)
uniform sampler2D TerrainColorSampler;
uniform sampler2D EntityColorSampler;

layout(std140) uniform WifiFx {
    mat4 ProjMat;
    mat4 InvProjMat;
    mat4 ViewMat;
    mat4 InvViewMat;
    vec4 CameraPos;   // xyz = camera position (x / z wrapped), w = time in seconds
    vec4 Screen;      // xy = size in pixels, zw = 1 / size
    vec4 WetA;
    vec4 WetB;
    vec4 SkyColor;
    vec4 SunDir;
    vec4 GlowA;
    vec4 GlowB;
    vec4 GlowC;
    vec4 GlowD;
    vec4 FogA;
    vec4 FogB;
    vec4 FogC;
    vec4 FogD;
    vec4 WetC;
    vec4 SkyProbe;
    vec4 SkyTint;
    vec4 AuraA;
    vec4 AuraB;
    vec4 AuraC;
    vec4 Ripples[8];
    vec4 BoxPos[16];
    vec4 BoxExt[16];
};

layout(std140) uniform WifiAtmo {
    vec4 Zenith;      // rgb = sky straight up, a = fog density (extinction per block at the bottom of the layer)
    vec4 HorizonWarm; // rgb = horizon towards the sun, a = bottom of the fog layer (world y)
    vec4 HorizonCool; // rgb = horizon away from the sun, a = layer falloff height (blocks)
    vec4 FogWarm;     // rgb = fog lit by the sun, a = drift (how much the fog breaks into sheets)
    vec4 FogCool;     // rgb = fog in shadow, a = softness (blur inside the fog)
    vec4 RayColor;    // rgb = light shafts / flare colour, a = light shaft strength
    vec4 Sun;         // xyz = direction to the sun (or moon), w = flare strength
    vec4 SunScreen;   // xy = sun position on screen (uv), z = on-screen visibility, w = sky recolour amount
    vec4 Bow;         // x = rainbow strength, y = rainbow radius (degrees), z = overall strength, w = render distance (blocks)
    vec4 Extra;       // x = how low the sun is (1 = on the horizon), y = night amount, z = time, w = edge haze on
};

in vec2 texCoord;
out vec4 fragColor;

float sat(float v) { return clamp(v, 0.0, 1.0); }

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

float hash13(vec3 p3) {
    p3 = fract(p3 * 0.1031);
    p3 += dot(p3, p3.zyx + 31.32);
    return fract((p3.x + p3.y) * p3.z);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    float a = hash13(i), b = hash13(i + vec3(1.0, 0.0, 0.0));
    float c = hash13(i + vec3(0.0, 1.0, 0.0)), d = hash13(i + vec3(1.0, 1.0, 0.0));
    float e = hash13(i + vec3(0.0, 0.0, 1.0)), g = hash13(i + vec3(1.0, 0.0, 1.0));
    float h = hash13(i + vec3(0.0, 1.0, 1.0)), k = hash13(i + vec3(1.0, 1.0, 1.0));
    return mix(mix(mix(a, b, f.x), mix(c, d, f.x), f.y), mix(mix(e, g, f.x), mix(h, k, f.x), f.y), f.z);
}

// three octaves, rotated against each other so the grid never shows; 0..1, mean ~0.5
float fbm(vec3 p) {
    float n = vnoise(p) * 0.55;
    p = vec3(p.z * 1.6 + p.x * 0.6, p.y * 1.9, p.x * 1.6 - p.z * 0.6) + 7.13;
    n += vnoise(p) * 0.3;
    p = vec3(p.z * 1.7 + p.x * 0.5, p.y * 2.0, p.x * 1.7 - p.z * 0.5) + 3.71;
    n += vnoise(p) * 0.15;
    return n;
}

// colours mixed in linear light look much richer than plain sRGB lerps (no muddy middle)
vec3 toLin(vec3 c) { return c * c; }
vec3 toGamma(vec3 c) { return sqrt(max(c, vec3(0.0))); }
vec3 mixLin(vec3 a, vec3 b, float t) { return toGamma(mix(toLin(a), toLin(b), sat(t))); }

// forward-scattering lobe (Henyey-Greenstein)
float phase(float mu, float g) {
    float g2 = g * g;
    return (1.0 - g2) / pow(max(1.0 + g2 - 2.0 * g * mu, 1e-4), 1.5);
}

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

// how much fog a ray meets: integral of exp(-(y - bottom) / H) along the ray (analytic, no marching)
float layerDepth(float y0, float dy, float len) {
    float H = max(HorizonCool.a, 1.0);
    float e0 = exp(-clamp((y0 - HorizonWarm.a) / H, -1.2, 60.0));
    if (abs(dy) < 1e-3) return e0 * len;
    float k = dy / H;
    float run = (1.0 - exp(clamp(-k * len, -60.0, 60.0))) / k;
    return clamp(e0 * run, 0.0, len * 3.4);
}

vec3 spectrum(float t) {
    t = sat(t);
    vec3 c = mix(vec3(0.56, 0.32, 0.92), vec3(0.24, 0.48, 1.0), sat(t * 4.0));
    c = mix(c, vec3(0.28, 0.9, 0.5), sat(t * 4.0 - 1.0));
    c = mix(c, vec3(1.0, 0.9, 0.32), sat(t * 4.0 - 2.0));
    c = mix(c, vec3(1.0, 0.3, 0.24), sat(t * 4.0 - 3.0));
    return c;
}

// the sky gradient of the palette: cool overhead and away from the sun, warm and bright towards it
vec3 paletteSky(vec3 dir, float mu) {
    float up = sat(dir.y);
    vec3 c = mixLin(HorizonCool.rgb, Zenith.rgb, pow(up, 0.55));
    float band = pow(1.0 - up, 3.0);
    float sunSide = pow(sat(mu * 0.5 + 0.5), 2.6);
    c = mixLin(c, HorizonWarm.rgb, sunSide * (0.25 + 0.75 * band) * (0.55 + 0.45 * Extra.x));
    c += RayColor.rgb * phase(mu, 0.7) * 0.04 * (0.4 + 0.6 * Extra.x);
    // below the horizon the sky sinks into the cool fog colour
    c = mix(c, FogCool.rgb, sat(-dir.y * 3.0) * 0.8);
    return c;
}

// light shafts: march from the pixel towards the sun on screen and count how much open sky lies on the way
float shafts(vec2 uv, float jitter) {
    const int N = 22;
    vec2 delta = (SunScreen.xy - uv) / float(N);
    vec2 p = uv + delta * jitter;
    float sum = 0.0, w = 1.0, total = 0.0;
    for (int i = 0; i < N; i++) {
        vec2 s = clamp(p, vec2(0.001), vec2(0.999));
        sum += step(0.99999, texture(DepthSampler, s).r) * w;
        total += w;
        w *= 0.94;
        p += delta;
    }
    return sum / max(total, 1e-4);
}

const vec2 DISK[6] = vec2[6](vec2(0.0, 1.0), vec2(0.866, 0.5), vec2(0.866, -0.5),
                              vec2(0.0, -1.0), vec2(-0.866, -0.5), vec2(-0.866, 0.5));

vec3 softScene(vec2 uv, float radiusPx, float rot) {
    vec3 c = texture(SceneSampler, uv).rgb;
    if (radiusPx < 0.6) return c;
    float cs = cos(rot), sn = sin(rot);
    mat2 m = mat2(cs, sn, -sn, cs);
    vec3 acc = c * 0.28;
    for (int i = 0; i < 6; i++) {
        vec2 o = m * DISK[i] * radiusPx * (i % 2 == 0 ? 1.0 : 0.55) * Screen.zw;
        acc += texture(SceneSampler, clamp(uv + o, vec2(0.001), vec2(0.999))).rgb * 0.12;
    }
    return acc;
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float strength = Bow.z;
    if (strength <= 0.001) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    float depth = texture(DepthSampler, texCoord).r;
    float skyPix = step(0.99999, depth);
    vec3 rel = mat3(InvViewMat) * viewPos(texCoord, skyPix > 0.5 ? 0.9995 : depth);
    vec3 dir = normalize(rel);
    float dist = skyPix > 0.5 ? 4000.0 : length(rel);
    vec3 cam = CameraPos.xyz;
    float time = Extra.z;
    float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float range = max(Bow.w, 48.0);

    // --- how thick the fog is along this ray
    float density = Zenith.a;
    float drift = FogWarm.a;
    vec3 wind = vec3(time * 0.9, time * 0.05, time * 0.4);
    float probeDist = clamp(min(dist, 160.0) * 0.45, 5.0, 90.0);
    vec3 probe = cam + dir * probeDist;
    float big = fbm(probe * vec3(0.035, 0.07, 0.035) - wind * 0.035);
    float sheets = vnoise(vec3(probe.x * 0.06, probe.y * 0.2, probe.z * 0.06) + wind * 0.05);
    float lumps = mix(1.0, mix(0.45, 1.6, sat(big * 0.75 + sheets * 0.45 - 0.1)), drift);
    float optical = density * lumps * layerDepth(cam.y, dir.y, min(dist, 1600.0));
    // a light haze in the air at any height, so far hills fade even above the fog layer
    optical += density * 0.12 * min(dist, 900.0) * (skyPix > 0.5 ? 0.35 * pow(1.0 - sat(dir.y), 4.0) : 1.0);
    float fog = 1.0 - exp(-optical);
    fog *= smoothstep(0.0, 6.0, dist);

    // low sheets of mist sliding over the ground near you
    if (skyPix < 0.5 && drift > 0.0) {
        vec3 wp = cam + rel;
        vec3 q = vec3(wp.x * 0.045 - time * 0.16, wp.y * 0.09, wp.z * 0.045 + time * 0.07);
        float flow = fbm(q);
        float band = exp(-abs(wp.y - (HorizonWarm.a + HorizonCool.a * 0.25)) / max(HorizonCool.a * 0.35, 1.0));
        float near = smoothstep(4.0, 16.0, dist) * (1.0 - smoothstep(range * 0.5, range * 0.9, dist));
        float sheet = smoothstep(0.48, 0.74, flow) * band * near;
        fog = max(fog, sheet * drift * (0.25 + 0.6 * sat(density * 18.0)));
    }
    fog = sat(fog * strength);

    // what the entity pass drew in front of the terrain - bodies, name tags, holograms, the 3D items of the marks
    // next to players - and nothing translucent covers: it stays clear of the fog (holograms stay readable at any
    // usual distance; only very far away the fog takes part of it back)
    float terrainD = texture(TerrainDepthSampler, texCoord).r;
    float entityD = texture(EntityDepthSampler, texCoord).r;
    float front = (1.0 - skyPix) * step(entityD + 1e-7, terrainD) * step(entityD - 1e-7, depth);
    float clear = front * (1.0 - 0.5 * smoothstep(160.0, 320.0, dist));

    // what the entity pass drew without depth - the text of holograms and name tags - shows as a change of the
    // picture between before and after the entities. A plain darkening that keeps the hue (shadows, the dark boxes
    // behind name tags) is left to the fog; a new colour or a brighter one (letters) stays clear.
    vec3 tc = texture(TerrainColorSampler, texCoord).rgb;
    vec3 ec = texture(EntityColorSampler, texCoord).rgb;
    vec3 dc = ec - tc;
    float changed = smoothstep(0.03, 0.09, max(max(abs(dc.r), abs(dc.g)), abs(dc.b)));
    vec3 tn = tc / max(max(tc.r, max(tc.g, tc.b)), 0.02);
    vec3 en = ec / max(max(ec.r, max(ec.g, ec.b)), 0.02);
    vec3 dn = abs(en - tn);
    float letters = max(smoothstep(0.02, 0.07, max(max(dc.r, dc.g), dc.b)), smoothstep(0.08, 0.22, max(max(dn.r, dn.g), dn.b)));
    // and nothing drawn later (water, particles) covered it again
    vec3 later = abs(scene - ec);
    float kept = 1.0 - smoothstep(0.08, 0.25, max(max(later.r, later.g), later.b));
    clear = max(clear, changed * letters * kept);
    fog *= 1.0 - clear;

    // --- colours
    vec3 sun = normalize(Sun.xyz);
    float mu = dot(dir, sun);
    vec3 skyCol = paletteSky(dir, mu);
    float lit = pow(sat(mu * 0.5 + 0.5), 2.6) * (0.35 + 0.65 * Extra.x);
    vec3 fogCol = mixLin(mix(FogCool.rgb * 0.94, FogCool.rgb * 1.06, sat(dir.y * 2.0 + 0.5)), FogWarm.rgb, lit);
    float horizonGlow = pow(sat(1.0 - abs(dir.y) * 1.25), 2.2);
    fogCol += RayColor.rgb * phase(mu, 0.55) * 0.07 * (0.35 + 0.65 * Extra.x) * horizonGlow;
    fogCol /= 1.0 + max(luma(fogCol) - 0.86, 0.0) * 2.2;   // keep the brightest part from clipping

    // --- far haze: the edge of the world melts into the sky
    float farHaze = Extra.w * smoothstep(range * 0.5, range * 0.94, dist) * (1.0 - skyPix) * (1.0 - clear);
    farHaze *= mix(0.7, 1.0, pow(1.0 - sat(dir.y), 3.0));

    // --- compose
    float blurDrive = max(fog, farHaze * 0.6);
    float rot = hash12(gl_FragCoord.xy) * 6.2831853;
    vec3 col = softScene(texCoord, FogCool.a * 6.0 * blurDrive, rot);
    float skyBlend = SunScreen.w * (0.35 + 0.65 * pow(1.0 - sat(dir.y), 2.4));
    col = mix(col, skyCol, skyPix * skyBlend * strength);
    // things inside the fog lose a little warmth before they disappear (aerial perspective)
    col *= mix(vec3(1.0), vec3(0.9, 0.94, 1.03), fog * 0.35);
    col = mix(col, fogCol, fog);
    col = mix(col, skyCol, farHaze * 0.9 * strength);
    // a touch of the palette's light over the horizon, even in clear air
    col += skyCol * horizonGlow * density * 3.0 * (1.0 - skyPix * 0.4) * strength * (1.0 - clear);

    // --- light shafts and the sun flare
    vec3 light = vec3(0.0);
    if (RayColor.a > 0.001 && SunScreen.z > 0.001) {
        float m = shafts(texCoord, ign);
        float towards = pow(sat(mu * 0.5 + 0.5), 3.2);
        float rays = m * towards * SunScreen.z * RayColor.a * 1.9;
        rays *= 0.55 + 0.45 * sat(fog + skyPix + farHaze);
        light += RayColor.rgb * rays;
    }
    if (Sun.w > 0.001) {
        float ang2 = max(2.0 * (1.0 - mu), 0.0);
        float disc = exp(-ang2 * 2400.0);
        float bloom = exp(-ang2 * 90.0) * 0.35;
        // a thin horizontal streak through the sun (anamorphic flare)
        vec3 viewDir = normalize((ViewMat * vec4(dir, 0.0)).xyz);
        vec3 viewSun = normalize((ViewMat * vec4(sun, 0.0)).xyz);
        float dy = viewDir.y - viewSun.y;
        float dx = viewDir.x - viewSun.x;
        float streak = exp(-dy * dy * 2600.0) * exp(-abs(dx) * 2.4) * step(0.0, mu);
        float canvas = sat(skyPix + farHaze);
        float vis = Sun.w * (0.35 + 0.65 * Extra.x) * (1.0 - Extra.y * 0.5);
        light += RayColor.rgb * (disc * 1.2 * canvas + bloom * mix(0.35, 1.0, canvas) + streak * 0.35) * vis;
    }
    light = clamp(light * strength * (1.0 - clear * 0.75), 0.0, 1.0);
    col = 1.0 - (1.0 - clamp(col, 0.0, 1.0)) * (1.0 - light);   // screen blend

    // --- rainbow, opposite the sun
    if (Bow.x > 0.001) {
        float ang = degrees(acos(clamp(dot(dir, -sun), -1.0, 1.0)));
        float radius = Bow.y;
        float width = radius * 0.08;
        float inner = radius - width;
        float canvas = sat(skyPix + farHaze * 0.8) * smoothstep(-0.02, 0.08, dir.y) * (1.0 - fog * 0.85);
        float presence = canvas * Bow.x * strength;
        if (presence > 0.001) {
            // brighter sky inside the bow, the bow itself, and a faint second band outside it
            col += vec3(0.95, 0.97, 1.0) * (1.0 - smoothstep(inner - 7.0, inner + 0.5, ang)) * 0.04 * presence;
            float t = (ang - inner) / width;
            if (t > 0.0 && t < 1.0) {
                float b = sin(t * 3.14159265);
                col += mix(spectrum(t), vec3(1.0), 0.18) * b * b * 0.55 * presence;
            }
            float outer = radius * 1.22;
            float t2 = (outer + width * 1.5 - ang) / (width * 1.5);
            if (t2 > 0.0 && t2 < 1.0) {
                float b = sin(t2 * 3.14159265);
                col += mix(spectrum(t2), vec3(1.0), 0.3) * b * b * 0.14 * presence;
            }
        }
    }

    col /= 1.0 + max(luma(col) - 0.98, 0.0) * 1.5;
    // bodies, name tags and holograms keep exactly their own colours (no sky tint, no light shafts, no rainbow)
    col = mix(col, scene, clear);
    col += (hash12(gl_FragCoord.xy + 17.31) - 0.5) / 160.0;   // dither: no banding in the smooth gradients
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
