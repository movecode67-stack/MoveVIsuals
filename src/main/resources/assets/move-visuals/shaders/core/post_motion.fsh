#version 330

// Move Visuals - Motion blur. Every pixel is put back where it was on screen one frame ago (from the depth buffer
// and last frame's camera), and the image is smeared along that path. Runs on the world only, before the hand.
uniform sampler2D SceneSampler;
uniform sampler2D DepthSampler;

layout(std140) uniform WifiFx {
    mat4 ProjMat;
    mat4 InvProjMat;
    mat4 ViewMat;
    mat4 InvViewMat;
    vec4 CameraPos;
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

layout(std140) uniform WifiMotion {
    mat4 PrevViewProj; // last frame: camera relative world -> clip
    vec4 Moved;        // xyz = how far the camera moved since last frame (now - before), w = blur scale
    vec4 Settings;     // x = samples, y = longest smear (uv), zw = unused
};

in vec2 texCoord;
out vec4 fragColor;

vec3 viewPos(vec2 uv, float d) {
    vec4 v = InvProjMat * vec4(uv * 2.0 - 1.0, d * 2.0 - 1.0, 1.0);
    return v.xyz / v.w;
}

void main() {
    vec3 scene = texture(SceneSampler, texCoord).rgb;
    if (Moved.w <= 0.0) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    float depth = texture(DepthSampler, texCoord).r;
    bool sky = depth >= 0.99999;
    vec3 rel = mat3(InvViewMat) * viewPos(texCoord, sky ? 0.9995 : depth);
    // the sky is infinitely far away: only turning the camera moves it on screen
    vec3 before = sky ? rel : rel + Moved.xyz;
    vec4 clip = PrevViewProj * vec4(before, 1.0);
    if (clip.w <= 1e-4) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    vec2 prevUv = clip.xy / clip.w * 0.5 + 0.5;
    vec2 vel = (texCoord - prevUv) * Moved.w;
    float len = length(vel);
    float maxLen = Settings.y;
    if (len > maxLen) vel *= maxLen / len;
    if (length(vel * Screen.xy) < 0.75) {
        fragColor = vec4(scene, 1.0);
        return;
    }
    int n = int(Settings.x);
    float ign = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    vec3 acc = vec3(0.0);
    float total = 0.0;
    for (int i = 0; i < 24; i++) {
        if (i >= n) break;
        float f = (float(i) + ign) / float(n) - 0.5;
        vec2 uv = clamp(texCoord - vel * f, vec2(0.001), vec2(0.999));
        // centre samples weigh a little more: a soft shutter
        float w = 1.0 - abs(f) * 0.6;
        acc += texture(SceneSampler, uv).rgb * w;
        total += w;
    }
    fragColor = vec4(acc / max(total, 1e-4), 1.0);
}
