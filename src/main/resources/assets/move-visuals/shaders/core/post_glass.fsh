#version 330

// Move Visuals - Glass Outline. Players (and mobs) turn into glass: a thin see-through coat over the body itself
// (the skin still shows, tinted, with the world faintly visible through it), a fine bright outline around the
// figure and soft highlights gliding over it. Where you hit them, a wave of light runs out from the point of
// impact over the whole body like a ripple on water, bends the glass as it passes and leaves it coloured behind.
// The body is cut out of the frame with the depth buffer: what the entity pass drew (the body, its armour and what
// it holds) and nothing drawn after it. With GlassE.z = 1 the same shader draws Hit Wave: the waves alone, no glass.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;
uniform sampler2D TerrainDepthSampler;
uniform sampler2D EntityDepthSampler;  // the depth right after the entity pass (valid when GlassE.y = 1)
uniform sampler2D BehindSampler;   // the frame as it was before the entities were drawn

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
    vec4 BoxPos[16];  // entity boxes: xyz = centre relative to the camera, w = half width (0 = unused)
    vec4 BoxExt[16];  // x = half height, y = 1 when the aura applies to it, z = 1 when it wears glass
};

layout(std140) uniform WifiGlass {
    vec4 GlassA;       // rgb = glass tint, a = intensity (0 = off)
    vec4 GlassB;       // x = outline width (blocks), y = refraction, z = body tint, w = shine
    vec4 GlassC;       // rgb = second wave colour, a = how far a wave runs (blocks)
    vec4 GlassD;       // x = wave life (s), y = colour left behind a wave, z = edge brightness, w = 1 when BehindSampler is valid
    vec4 GlassE;       // x = see-through, y = 1 when EntityDepthSampler is valid, z = 1 for the waves alone (Hit Wave)
    vec4 Hits[8];      // xyz = where you hit, relative to the camera, w = age in seconds (< 0 = unused)
    vec4 HitColor[8];  // rgb = colour of that wave, a = its strength
};

in vec2 texCoord;
out vec4 fragColor;

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

bool onBody(vec3 rel, int i, float side, float up) {
    vec4 b = BoxPos[i];
    vec3 q = rel - b.xyz;
    float hh = BoxExt[i].x;
    if (q.y < -hh + 0.04 || q.y > hh + up) return false;
    return abs(q.x) < b.w + side && abs(q.z) < b.w + side;
}

// this pass is for box i: glass (flag bit 1) or, for Hit Wave, the waves alone (flag bit 2)
bool wears(int i) {
    float f = BoxExt[i].z;
    return GlassE.z > 0.5 ? f >= 1.5 : mod(f, 2.0) >= 0.5;
}

// the box of the entity this pixel shows, or -1
int bodyBox(vec2 uv) {
    float d = texture(DepthSampler, uv).r;
    if (d >= 0.99999) return -1;
    float td = texture(TerrainDepthSampler, uv).r;
    float side = 0.34, up = 0.12;
    if (GlassE.y > 0.5) {
        // exactly what the entity pass drew - the body, its armour, what it holds - and only where nothing drawn
        // later (water, effects round it) is in front of it; so the whole body, arms and sword too, and nothing else
        float ed = texture(EntityDepthSampler, uv).r;
        if (td - ed < 5.0e-7) return -1;
        if (d < ed - 1.0e-7) return -1;
        side = 1.15;
        up = 0.3;
    } else if (td - d < 5.0e-7) {
        return -1;
    }
    vec3 rel = mat3(InvViewMat) * viewPos(uv, d);
    for (int i = 0; i < 16; i++) {
        if (BoxPos[i].w <= 0.0 || !wears(i)) continue;
        if (onBody(rel, i, side, up)) return i;
    }
    return -1;
}

const vec2 RING[12] = vec2[](
    vec2(1.0, 0.0), vec2(0.866, 0.5), vec2(0.5, 0.866), vec2(0.0, 1.0), vec2(-0.5, 0.866), vec2(-0.866, 0.5),
    vec2(-1.0, 0.0), vec2(-0.866, -0.5), vec2(-0.5, -0.866), vec2(0.0, -1.0), vec2(0.5, -0.866), vec2(0.866, -0.5));

// thin bright bands that glide over the glass
float swirl(vec2 uv, float t) {
    float v = sin(uv.x * 2.0 + sin(uv.y * 3.0 + t * 0.8) * 1.5 + t * 0.6);
    return smoothstep(0.93, 1.0, v);
}

float luma(vec3 c) {
    return dot(c, vec3(0.299, 0.587, 0.114));
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;

    // only pixels near an entity in glass do any work
    vec2 ndc = texCoord * 2.0 - 1.0;
    float dist = 1.0e9;
    for (int i = 0; i < 16; i++) {
        vec4 b = BoxPos[i];
        if (b.w <= 0.0 || !wears(i)) continue;
        vec3 c = mat3(ViewMat) * b.xyz;
        float R = max(BoxExt[i].x, b.w) * 1.5 + 1.2;
        if (c.z > -0.3) {
            if (length(b.xyz) < R + 1.0) dist = min(dist, max(length(b.xyz), 0.6));
            continue;
        }
        vec4 cp = ProjMat * vec4(c, 1.0);
        vec2 cn = cp.xy / cp.w;
        vec2 ext = R * vec2(ProjMat[0][0], ProjMat[1][1]) / -c.z;
        if (abs(ndc.x - cn.x) < ext.x && abs(ndc.y - cn.y) < ext.y) dist = min(dist, -c.z);
    }
    if (dist > 1.0e8 || GlassA.a <= 0.0) {
        fragColor = vec4(scene, 1.0);
        return;
    }

    vec2 px = Screen.zw;
    float pxPerBlock = ProjMat[1][1] / dist * Screen.y * 0.5;
    float wpx = GlassB.x > 0.0 ? clamp(GlassB.x * pxPerBlock, 1.2, 24.0) : 0.0;
    float time = CameraPos.w;
    float power = clamp(GlassA.a, 0.0, 1.0);
    vec3 tint = GlassA.rgb;
    vec3 light = mix(tint, vec3(1.0), 0.72);

    int box = bodyBox(texCoord);
    float m = box >= 0 ? 1.0 : 0.0;
    bool waveOnly = GlassE.z > 0.5;
    if (waveOnly && m < 0.5) {
        fragColor = vec4(scene, 1.0);
        return;
    }

    // the nearest silhouette edge: towards the body for a pixel outside, towards the air for one inside
    float R = max(wpx, 3.5);
    float near = 1.0e9;
    vec2 dir = vec2(0.0);
    int other = -1;
    for (int k = 1; k <= (waveOnly ? 0 : 3); k++) {
        float r = R * float(k) / 3.0;
        for (int i = 0; i < 12; i++) {
            int b = bodyBox(texCoord + RING[i] * r * px);
            if ((b >= 0) != (box >= 0)) {
                near = min(near, r);
                dir += RING[i] / float(k);
                if (b >= 0 && other < 0) other = b;
            }
        }
    }
    if (m < 0.5 && (near > wpx || other < 0)) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    vec2 dn = length(dir) > 1.0e-4 ? normalize(dir) : vec2(0.0, 1.0);

    // the point of the body this pixel belongs to (for an outline pixel: the body right next to it)
    vec2 bodyUv = m > 0.5 ? texCoord : texCoord + dn * (near + 1.5) * px;
    int bodyIdx = m > 0.5 ? box : other;
    float bodyDepth = texture(DepthSampler, bodyUv).r;
    vec3 bodyVp = viewPos(bodyUv, min(bodyDepth, 0.99999));
    vec3 bodyRel = mat3(InvViewMat) * bodyVp;

    // ---- waves: a bright ring runs out from every hit over the body of whoever was hit
    vec3 waveLight = vec3(0.0);
    vec3 stain = vec3(0.0);
    float stainA = 0.0;
    vec2 bend = vec2(0.0);
    for (int i = 0; i < 8; i++) {
        float age = Hits[i].w;
        if (age < 0.0 || age > GlassD.x || HitColor[i].a <= 0.0) continue;
        // only on the body that was hit (the hit point lies on or right next to its box)
        vec4 bb = BoxPos[bodyIdx];
        vec3 hq = Hits[i].xyz - bb.xyz;
        if (abs(hq.x) > bb.w + 0.45 || abs(hq.z) > bb.w + 0.45 || abs(hq.y) > BoxExt[bodyIdx].x + 0.45) continue;
        float life = clamp(age / GlassD.x, 0.0, 1.0);
        float reach = GlassC.a;
        // the front runs out fast and slows down as it spreads
        float run = clamp(age / GlassD.x, 0.0, 1.0);
        float front = reach * (1.0 - pow(1.0 - run, 1.8));
        float d = length(bodyRel - Hits[i].xyz);
        float width = 0.05 + 0.09 * front / max(reach, 0.01);
        float x = (d - front) / width;
        float ring = exp(-x * x);
        // a softer second ring follows the first one
        float front2 = front * 0.62;
        float x2 = (d - front2) / (width * 1.4);
        float ring2 = exp(-x2 * x2) * 0.4 * smoothstep(0.05, 0.25, run);
        float fade = pow(1.0 - life, 1.4) * HitColor[i].a;
        // a flash right where the hit landed
        float spot = exp(-d * d / 0.012) * (1.0 - smoothstep(0.0, 0.18, age));
        vec3 c1 = HitColor[i].rgb, c2 = GlassC.rgb;
        vec3 ringCol = mix(c1, vec3(1.0), 0.55);
        waveLight += ringCol * (ring + ring2) * fade + vec3(1.0) * spot * 1.4;
        // the glass the wave has passed over stays coloured for a moment, from the first colour to the second
        float behind = 1.0 - smoothstep(front - width * 2.5, front + width * 0.5, d);
        float a = behind * GlassD.y * pow(1.0 - life, 1.2) * HitColor[i].a;
        stain += mix(c1, c2, clamp(d / max(reach, 0.01), 0.0, 1.0)) * a;
        stainA += a;
        // the ring bends what is under it, pushing it outwards on the screen
        vec3 hv = mat3(ViewMat) * Hits[i].xyz;
        if (hv.z < -0.05) {
            vec4 hc = ProjMat * vec4(hv, 1.0);
            vec2 huv = hc.xy / hc.w * 0.5 + 0.5;
            vec2 away = texCoord - huv;
            float al = length(away * Screen.xy);
            if (al > 0.5) bend += normalize(away * Screen.xy) * (-x * ring) * 3.5 * fade;
        }
    }
    float waveSum = luma(waveLight);
    if (stainA > 1.0e-3) stain /= stainA;
    stainA = clamp(stainA, 0.0, 1.0);

    if (waveOnly) {
        // ---- Hit Wave: the body as it is, the waves running over it, the colour they leave and the flash
        vec3 skin = texture(SceneSampler, texCoord + bend * px).rgb;
        vec3 body = mix(skin, stain * (0.35 + 0.9 * luma(skin)) + stain * 0.2, stainA * 0.85);
        fragColor = vec4(body + waveLight * 0.9 * GlassA.a, 1.0);
        return;
    }

    vec3 col;
    if (m < 0.5) {
        // ---- the outline: a fine band of glass hugging the figure, brightest at the body
        float t = clamp(1.0 - near / max(wpx, 1.0e-3), 0.0, 1.0);    // 1 at the body, 0 at the outer edge
        // something nearer than the body (a block in front of it) is not outlined
        float depth = texture(DepthSampler, texCoord).r;
        vec3 vp = viewPos(texCoord, min(depth, 0.99999));
        float inFront = step(bodyVp.z + 0.2, vp.z) * step(depth, 0.99998);
        float cover = smoothstep(0.0, 0.35, t) * (1.0 - inFront);
        vec2 off = dn * (1.0 - t) * GlassB.y * wpx * 0.6 * px;
        vec3 behind = texture(SceneSampler, texCoord + off).rgb;
        vec3 pane = behind * (0.9 + 0.1 * tint);
        float line = smoothstep(0.25, 0.9, t);
        vec3 edgeCol = mix(light, mix(stain, vec3(1.0), 0.35), stainA * 0.8);
        pane += edgeCol * (0.25 + 0.75 * line) * 0.75 * GlassD.z;
        pane += waveLight * 0.9;
        col = mix(scene, pane, cover * power);
    } else {
        // ---- the body in glass
        vec3 skin = texture(SceneSampler, texCoord + bend * px).rgb;
        vec3 vp = viewPos(texCoord, min(texture(DepthSampler, texCoord).r, 0.99999));
        vec3 nrm = normalize(cross(dFdx(vp), dFdy(vp)));
        if (dot(nrm, vp) > 0.0) nrm = -nrm;
        float fres = pow(1.0 - clamp(abs(nrm.z), 0.0, 1.0), 2.0);
        // the world behind the body, bent a little by the glass
        vec3 world = skin;
        if (GlassD.w > 0.5) {
            vec2 refr = (nrm.xy * GlassB.y * 0.018 + bend * px * 2.0);
            world = texture(BehindSampler, texCoord + refr).rgb;
        }
        vec3 glass = mix(skin, world, GlassE.x * (1.0 - 0.5 * fres));
        // the glass colour washes over the skin, but its light and dark (the face, the clothes) stay readable
        float l = luma(glass);
        vec3 tinted = tint * (0.1 + 1.25 * l) + glass * 0.12;
        glass = mix(glass, tinted, GlassB.z);
        // a light edge just inside the outline, a little fresnel, a highlight and slow gliding bands
        float rim = near < R ? 1.0 - near / R : 0.0;
        vec2 suv = texCoord * vec2(Screen.x * Screen.w, 1.0) * Screen.y / max(pxPerBlock, 1.0);
        float band = swirl(suv * 2.2, time * max(GlassB.w, 0.05));
        float spec = pow(max(dot(nrm, normalize(vec3(-0.35, 0.6, 0.72))), 0.0), 24.0);
        // the colour and the see-through are what the settings say; the intensity sets how bright the glass shines
        glass += (light * (rim * rim * 0.4 * GlassD.z + fres * 0.16) + vec3(1.0) * (band * 0.12 + spec * 0.22) * GlassB.w) * power;
        // the colour a wave leaves behind, then the wave itself
        glass = mix(glass, stain * (0.35 + 0.9 * luma(glass)) + stain * 0.2, stainA * 0.85);
        col = glass + waveLight * 0.85;
    }
    fragColor = vec4(col, 1.0);
}
