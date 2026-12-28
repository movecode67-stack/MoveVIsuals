#version 330

// Move Visuals - Wet Floor. Screen-space reflections on every horizontal surface on screen:
// puddles mirror the scene (torches, lamps, sky, players), wet ground gets a glossy sheen,
// rain drops and the player's steps / landings leave ripples.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D TerrainDepthSampler;
uniform sampler2D ProbeSampler;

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
    for (int i = 0; i < 4; i++) {
        v += vnoise(p) * a;
        p = p * 2.03 + vec2(17.1, 9.7);
        a *= 0.5;
    }
    return v;
}

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

vec3 viewPosAt(vec2 uv) {
    return viewPos(uv, texture(DepthSampler, uv).r);
}

vec2 project(vec3 p) {
    vec4 c = ProjMat * vec4(p, 1.0);
    return c.xy / c.w * 0.5 + 0.5;
}

// expanding rings from rain drops, returns a slope (xz) to bend the surface normal
vec2 rainRipples(vec2 p, float t) {
    vec2 acc = vec2(0.0);
    for (int layer = 0; layer < 2; layer++) {
        float sc = layer == 0 ? 1.5 : 2.6;
        vec2 q = p * sc + float(layer) * 7.31;
        vec2 cell = floor(q);
        for (int j = -1; j <= 1; j++) {
            for (int i = -1; i <= 1; i++) {
                vec2 c = cell + vec2(float(i), float(j));
                float h = hash12(c + float(layer) * 3.7);
                vec2 center = c + 0.15 + 0.7 * vec2(hash12(c + 3.1), hash12(c + 7.7));
                float period = 0.9 + h * 0.9;
                float age = fract(t / period + h) * period;
                vec2 dv = q - center;
                float r = length(dv);
                float wave = r - age * 0.9;
                float ring = sin(wave * 26.0) * exp(-wave * wave * 60.0) * (1.0 - age / period);
                acc += dv / max(r, 1e-4) * ring;
            }
        }
    }
    return acc * 0.22;
}

// rings left by the player's steps and landings
vec2 stepRipples(vec3 rel) {
    vec2 acc = vec2(0.0);
    for (int i = 0; i < 8; i++) {
        vec4 rp = Ripples[i];
        if (rp.w < 0.0 || rp.w > 2.6) continue;
        vec3 dv = rel - rp.xyz;
        if (abs(dv.y) > 0.9) continue;
        float r = length(dv.xz);
        float wave = r - rp.w * 2.4;
        float ring = sin(wave * 10.0) * exp(-wave * wave * 5.0) * exp(-rp.w * 1.5);
        acc += dv.xz / max(r, 1e-3) * ring * 0.9;
    }
    return acc;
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

bool inEntityBox(vec3 rel) {
    for (int i = 0; i < 16; i++) {
        if (BoxPos[i].w <= 0.0) continue;
        if (onBody(rel, i, 0.3)) return true;
    }
    return false;
}

// true when this pixel belongs to an entity (it was drawn after the terrain and lies inside an entity box)
bool entityPixel(vec2 uv, float d, vec3 rel) {
    if (WetC.z < 0.5) return false;
    if (texture(TerrainDepthSampler, uv).r - d < 5.0e-7) return false;
    return inEntityBox(rel);
}

// depth the reflection rays collide with: the whole scene, or the terrain behind entities when they are not reflected
float marchDepth(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    if (WetC.y < 0.5 && WetC.z > 0.5) {
        float t = texture(TerrainDepthSampler, uv).r;
        if (t - d > 5.0e-7 && inEntityBox(mat3(InvViewMat) * viewPos(uv, d))) return t;
    }
    return d;
}

vec3 probe(vec3 d) {
    vec2 uv = vec2(atan(d.z, d.x) / 6.2831853 + 0.5, asin(clamp(d.y, -1.0, 1.0)) / 3.14159265 + 0.5);
    return texture(ProbeSampler, uv).rgb;
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    float depth = texture(DepthSampler, texCoord).r;
    if (depth >= 0.99999 || WetA.x <= 0.002) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    vec3 vp = viewPos(texCoord, depth);
    float dist = length(vp);
    if (dist > WetB.y) {
        fragColor = vec4(scene, 1.0);
        return;
    }

    // surface normal from the depth buffer, using the smoother side to avoid edge artefacts
    vec2 px = Screen.zw;
    vec3 pr = viewPosAt(texCoord + vec2(px.x, 0.0));
    vec3 pl = viewPosAt(texCoord - vec2(px.x, 0.0));
    vec3 pu = viewPosAt(texCoord + vec2(0.0, px.y));
    vec3 pd = viewPosAt(texCoord - vec2(0.0, px.y));
    vec3 dx = abs(pr.z - vp.z) < abs(vp.z - pl.z) ? pr - vp : vp - pl;
    vec3 dy = abs(pu.z - vp.z) < abs(vp.z - pd.z) ? pu - vp : vp - pd;
    vec3 nView = normalize(cross(dx, dy));
    if (dot(nView, vp) > 0.0) nView = -nView;
    mat3 toWorld = mat3(InvViewMat);
    vec3 nWorld = toWorld * nView;
    float up = smoothstep(0.86, 0.97, nWorld.y);
    if (up <= 0.0) {
        fragColor = vec4(scene, 1.0);
        return;
    }

    vec3 rel = toWorld * vp;             // position relative to the camera
    // heads, shoulders and backs of players and mobs are not a floor
    if (entityPixel(texCoord, depth, rel)) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    vec3 world = rel + CameraPos.xyz;    // world position (wrapped, only used for patterns)
    float time = CameraPos.w;
    float wet = WetA.x;
    float rain = WetA.w;
    float mirror = WetC.x;

    // puddles: large soft blobs that grow with the wetness and the rain; the mirror style floods everything
    float n = fbm(world.xz * 0.11) * 0.75 + fbm(world.xz * 0.43 + 5.0) * 0.25;
    float cover = clamp(WetA.y * (0.55 + 0.45 * rain) * wet, 0.0, 1.0);
    float puddle = smoothstep(0.66 - cover * 0.42, 0.70 - cover * 0.40, n);
    puddle = mix(puddle, 1.0, mirror);

    // ripples bend the normal
    vec2 slope = vec2(0.0);
    if (rain > 0.01) slope += rainRipples(world.xz, time) * rain * WetB.x * (0.35 + 0.65 * puddle);
    slope += stepRipples(rel) * WetB.x;
    // a very gentle swell so a mirror floor still feels like water, rougher on damp ground
    slope += (vec2(vnoise(world.xz * 5.0), vnoise(world.xz * 5.0 + 9.0)) - 0.5) * 0.04 * (1.0 - puddle);
    slope += (vec2(vnoise(world.xz * 0.9 + time * 0.25), vnoise(world.xz * 0.9 - time * 0.21 + 4.0)) - 0.5) * 0.012 * puddle;
    vec3 nW = normalize(vec3(slope.x, 1.0, slope.y));
    vec3 nV = normalize(mat3(ViewMat) * nW);

    vec3 viewDir = normalize(vp);
    vec3 R = reflect(viewDir, nV);
    vec3 Rw = toWorld * R;

    // what the sky looks like in the reflected direction: the real custom sky (probe) or the vanilla sky colour
    vec3 skyRefl;
    if (SkyProbe.x > 0.5) {
        vec3 d = normalize(vec3(Rw.x, max(Rw.y, 0.02), Rw.z));
        skyRefl = probe(d);
    } else {
        float horizon = clamp(Rw.y, 0.0, 1.0);
        skyRefl = SkyColor.rgb * mix(1.15, 0.75, horizon);
    }
    float sun = pow(max(dot(Rw, SunDir.xyz), 0.0), 900.0) * 30.0 * SkyColor.a
              + pow(max(dot(Rw, SunDir.xyz), 0.0), 60.0) * 0.6 * SkyColor.a;
    float moon = pow(max(dot(Rw, -SunDir.xyz), 0.0), 1200.0) * 6.0 * SunDir.w;
    if (SkyProbe.x < 0.5) skyRefl += vec3(1.0, 0.92, 0.78) * sun + vec3(0.75, 0.82, 1.0) * moon;

    // screen-space ray march
    int steps = int(WetB.z);
    float stepLen = clamp(dist * 0.035, 0.06, 0.9);
    vec3 p = vp + nV * 0.03;
    vec3 prev = p;
    float hit = 0.0;
    vec2 hitUV = vec2(0.0);
    float jitter = hash12(texCoord * Screen.xy + fract(time) * 37.0);
    p += R * stepLen * jitter;
    for (int i = 0; i < 64; i++) {
        if (i >= steps) break;
        prev = p;
        p += R * stepLen;
        stepLen *= 1.11;
        vec2 uv = project(p);
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0 || p.z > -0.05) break;
        float sd = marchDepth(uv);
        if (sd >= 0.99999) continue;
        vec3 sp = viewPos(uv, sd);
        float behind = sp.z - p.z;
        if (behind > 0.0 && behind < max(0.5, stepLen * 2.5)) {
            vec3 a = prev, b = p;
            for (int k = 0; k < 6; k++) {
                vec3 m = (a + b) * 0.5;
                vec2 muv = project(m);
                if (viewPos(muv, marchDepth(muv)).z > m.z) b = m; else a = m;
            }
            hitUV = project(b);
            hit = 1.0;
            break;
        }
    }
    // entities are not reflected: a hit that shows an entity on screen cannot be used
    if (hit > 0.0 && WetC.y < 0.5 && WetC.z > 0.5) {
        float fd = texture(DepthSampler, hitUV).r;
        if (entityPixel(hitUV, fd, mat3(InvViewMat) * viewPos(hitUV, fd))) hit = 0.0;
    }

    vec3 refl = skyRefl;
    float blur = (1.0 - puddle) * 0.012 + length(slope) * 0.01;
    if (hit > 0.0) {
        vec2 e = min(hitUV, 1.0 - hitUV);
        float edge = smoothstep(0.0, 0.07, min(e.x, e.y));
        // rough (non-puddle) wet ground gets a softer, blurred reflection
        vec3 hc = texture(SceneSampler, hitUV).rgb * 0.4;
        hc += texture(SceneSampler, hitUV + vec2(blur, 0.0)).rgb * 0.15;
        hc += texture(SceneSampler, hitUV - vec2(blur, 0.0)).rgb * 0.15;
        hc += texture(SceneSampler, hitUV + vec2(0.0, blur)).rgb * 0.15;
        hc += texture(SceneSampler, hitUV - vec2(0.0, blur)).rgb * 0.15;
        refl = mix(skyRefl, hc, edge);
    } else {
        // the ray reached the sky: when that part of the sky is on screen, mirror the real pixels
        // (sun, moon, clouds, the animated sky) instead of an approximation
        vec2 far = project(vp + R * 600.0);
        if (R.z < -0.02 && far.x > 0.0 && far.x < 1.0 && far.y > 0.0 && far.y < 1.0) {
            float fd = texture(DepthSampler, far).r;
            vec2 e = min(far, 1.0 - far);
            float edge = smoothstep(0.0, 0.08, min(e.x, e.y));
            if (fd >= 0.99999 || length(viewPos(far, fd)) > dist + 24.0) {
                vec3 sc = texture(SceneSampler, far).rgb * 0.5;
                sc += texture(SceneSampler, far + vec2(blur + px.x, 0.0)).rgb * 0.25;
                sc += texture(SceneSampler, far - vec2(blur + px.x, 0.0)).rgb * 0.25;
                refl = mix(skyRefl, sc, edge);
            }
        }
    }

    float cosT = clamp(dot(-viewDir, nV), 0.0, 1.0);
    float fresnel = 0.03 + 0.97 * pow(1.0 - cosT, 5.0);
    float gloss = WetA.z;
    float strength = WetC.w;
    float wetAmount = mix(fresnel * 0.55, mix(0.35, 0.95, fresnel), puddle) * 1.15;
    // a polished floor: the ground stays visible, the reflection grows towards grazing angles
    float mirrorAmount = mix(0.3, 0.85, fresnel);
    float k = mix(0.5 + strength * 1.1, strength * 2.0, mirror);
    float amount = clamp(mix(wetAmount, mirrorAmount, mirror) * wet * gloss * k, 0.0, 0.9);

    vec3 base = scene * mix(1.0, 0.72, wet * (0.35 + 0.45 * puddle) * (1.0 - 0.5 * mirror));
    // reflected light sources stay bright (cheap highlight boost); the sky is mirrored as it is
    vec3 lit = refl * (1.0 + 0.35 * hit * max(max(refl.r, refl.g), refl.b));
    vec3 outc = mix(base, lit, amount);

    float fade = up * (1.0 - smoothstep(WetB.y * 0.6, WetB.y, dist));
    fragColor = vec4(mix(scene, outc, fade), 1.0);
}
