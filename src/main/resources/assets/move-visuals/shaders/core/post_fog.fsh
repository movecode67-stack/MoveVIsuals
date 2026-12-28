#version 330

// Move Visuals - Fog. Distance haze plus a ray-marched ground mist that drifts with the wind,
// lit by the sun (forward scattering) and the moon. Runs on the finished world, before the hand.
uniform sampler2D SceneSampler;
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

// soft, slowly rolling wisps; mean value ~0.5
float wisps(vec3 p, float t) {
    vec3 drift = vec3(t * 1.1, t * 0.08, t * 0.55) * FogC.y;
    float n = noise3(p * vec3(0.075, 0.16, 0.075) - drift * 0.075) * 0.68;
    n += noise3(p * vec3(0.21, 0.36, 0.21) - drift * 0.23 + 11.7) * 0.32;
    return n;
}

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

float mistDensity(float y) {
    return exp(-max(y - FogB.y, 0.0) / max(FogB.z, 0.25));
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    if (FogD.y <= 0.001) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    float depth = texture(DepthSampler, texCoord).r;
    bool sky = depth >= 0.99999;
    vec3 rel = mat3(InvViewMat) * viewPos(texCoord, sky ? 0.9995 : depth);
    vec3 dir = normalize(rel);
    float dist = sky ? 1.0e5 : length(rel);
    float time = CameraPos.w;
    float camY = CameraPos.y;
    float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));

    // distance haze
    float edge = FogC.w;
    float T = 0.0;
    if (!sky) {
        T += FogA.a * max(dist - FogB.x, 0.0);
        if (edge > 0.0) T += smoothstep(edge * 0.7, edge * 0.97, dist) * 6.0;
    } else {
        // the horizon gets the same haze as terrain at the far edge, fading upwards
        float horizon = exp(-max(dir.y, 0.0) * 14.0);
        float far = edge > 0.0 ? edge : 192.0;
        T += FogA.a * far * horizon * FogD.x;
        if (edge > 0.0) T += smoothstep(0.06, -0.03, dir.y) * 6.0;
    }

    // ground mist, ray marched close to the camera so it can swirl
    float m = FogB.w;
    if (m > 0.0) {
        float marchEnd = min(dist, 160.0);
        const int N = 12;
        float mist = 0.0;
        float prev = 0.0;
        for (int i = 0; i < N; i++) {
            float a = (float(i) + ign) / float(N);
            float s = marchEnd * a * a;
            float b = (float(i) + 1.0) / float(N);
            float ds = marchEnd * b * b - prev;
            prev = marchEnd * b * b;
            vec3 p = dir * s;
            float y = camY + p.y;
            float dens = mistDensity(y);
            if (dens < 0.004) continue;
            vec3 w = p + CameraPos.xyz;
            float n = FogC.x > 0.0 ? wisps(w, time) : 0.5;
            // carve the mist into rolling banks instead of a flat sheet
            dens *= mix(1.0, smoothstep(0.22, 0.78, n) * 2.0, FogC.x);
            mist += dens * ds * smoothstep(0.0, 2.5, s);
        }
        // beyond the marched range: analytic height-fog integral
        if (dist > marchEnd) {
            float ye = camY + dir.y * marchEnd;
            float rest = sky ? 1.0e5 : dist - marchEnd;
            float H = max(FogB.z, 0.25);
            float tail;
            if (dir.y > 0.002) {
                float below = max(FogB.y - ye, 0.0);
                float sBelow = min(below / dir.y, rest);
                tail = sBelow + H / dir.y * exp(-max(ye - FogB.y, 0.0) / H) * (1.0 - exp(-max(rest - sBelow, 0.0) * dir.y / H));
            } else {
                tail = mistDensity(ye) * min(rest, 2400.0);
            }
            mist += tail;
        }
        T += m * mist * (sky ? FogD.x : 1.0);
    }

    T *= FogD.y;

    // in-scattering: bright forward lobe towards the sun, a cool one towards the moon
    float cosS = dot(dir, SunDir.xyz);
    float g = 0.62;
    float hgSun = (1.0 - g * g) / pow(1.0 + g * g - 2.0 * g * cosS, 1.5);
    float hgMoon = (1.0 - g * g) / pow(1.0 + g * g + 2.0 * g * cosS, 1.5);
    vec3 fogCol = FogA.rgb;
    fogCol += FogA.rgb * vec3(1.0, 0.78, 0.52) * hgSun * 0.16 * FogC.z * SkyColor.a;
    fogCol += vec3(0.55, 0.65, 0.9) * hgMoon * 0.025 * FogC.z * SunDir.w;

    float trans = exp(-T);
    vec3 col = mix(fogCol, scene, trans);
    col += (ign - 0.5) / 255.0;
    fragColor = vec4(col, 1.0);
}
