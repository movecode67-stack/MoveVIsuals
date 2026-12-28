#if SKY < 0 || SKY == 34
// Shared by the visible sky and the equirectangular reflection probe.
vec3 azureMeadow(vec3 d, float time) {
    float altitude = max(d.y, 0.0);
    vec3 col = mix(vec3(0.69, 0.85, 0.96), vec3(0.33, 0.65, 0.94), pow(altitude, 0.58));
    // A world-aligned cloud deck with square steps in its silhouette.
    vec2 deck = d.xz / max(altitude + 0.13, 0.16) + time * vec2(0.011, -0.006);
    vec2 tile = floor(deck * 24.0) / 24.0;
    float clouds = fbm3(vec3(tile * 1.25, 3.4));
    float cover = smoothstep(0.49, 0.56, clouds) * smoothstep(0.015, 0.22, altitude);
    vec3 cloudColor = mix(vec3(0.70, 0.81, 0.94), vec3(0.99, 0.98, 0.97), smoothstep(0.52, 0.67, clouds));
    return mix(col, cloudColor, cover * 0.92);
}
#else // left out
#define azureMeadow(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 35
vec3 honeyStratus(vec3 d, float time) {
    float altitude = max(d.y, 0.0);
    vec3 sun = normalize(vec3(-0.68, 0.17, 0.72));
    float light = max(dot(d, sun), 0.0);
    vec3 col = mix(vec3(0.92, 0.66, 0.40), vec3(0.40, 0.56, 0.72), smoothstep(0.0, 0.72, altitude));
    col += vec3(0.20, 0.10, 0.033) * pow(light, 11.0);
    vec3 coord = d * vec3(5.5, 33.0, 5.5) + vec3(time * 0.017, 1.5, -time * 0.008);
    float bank = fbm3(coord);
    float cover = smoothstep(0.43, 0.67, bank) * smoothstep(0.0, 0.07, altitude);
    vec3 cloudColor = mix(vec3(0.64, 0.38, 0.36), vec3(1.0, 0.82, 0.57), 0.30 + 0.65 * pow(light, 4.0));
    col = mix(col, cloudColor, cover * 0.86);
    float disc = smoothstep(0.9977, 0.9982, light);
    return mix(col, vec3(1.0, 0.94, 0.75), disc * (1.0 - cover * 0.55));
}
#else // left out
#define honeyStratus(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 36
vec3 frostHalo(vec3 d, float time) {
    float altitude = max(d.y, 0.0);
    vec3 sun = normalize(vec3(0.46, 0.42, 0.78));
    float light = clamp(dot(d, sun), -1.0, 1.0);
    float angle = acos(light);
    vec3 col = mix(vec3(0.78, 0.84, 0.94), vec3(0.39, 0.52, 0.81), pow(altitude, 0.72));
    float veil = fbm3(d * vec3(9.0, 25.0, 9.0) + vec3(2.4, 0.0, time * 0.011));
    col = mix(col, vec3(0.78, 0.86, 0.95), smoothstep(0.39, 0.71, veil) * 0.57);
    float arc = exp(-abs(angle - 0.384) * 49.0);
    vec3 refracted = mix(vec3(1.0, 0.76, 0.64), vec3(0.54, 0.86, 1.0), smoothstep(0.37, 0.415, angle));
    col += refracted * arc * 0.32;
    vec3 lateral = normalize(cross(vec3(0.0, 1.0, 0.0), sun));
    float sundog = pow(max(dot(d, normalize(sun + lateral * 0.41)), 0.0), 145.0)
                 + pow(max(dot(d, normalize(sun - lateral * 0.41)), 0.0), 145.0);
    col += vec3(0.26, 0.24, 0.16) * sundog + vec3(0.23, 0.23, 0.19) * exp(-angle * 6.5);
    return mix(col, vec3(0.99, 0.99, 0.96), smoothstep(0.9981, 0.9988, light));
}
#else // left out
#define frostHalo(d, time) vec3(0.0)
#endif // SKY

#if SKY < 0 || SKY == 37
vec3 opalTwilight(vec3 d, float time) {
    float altitude = max(d.y, 0.0);
    vec3 col = mix(vec3(0.36, 0.65, 0.68), vec3(0.14, 0.15, 0.35), smoothstep(0.0, 0.64, altitude));
    float veil = fbm3(d * vec3(8.0, 31.0, 8.0) + vec3(-time * 0.016, 5.0, 0.0));
    float wisps = smoothstep(0.49, 0.71, veil) * smoothstep(0.03, 0.16, altitude);
    col += mix(vec3(0.30, 0.10, 0.18), vec3(0.12, 0.17, 0.27), altitude) * wisps;
    vec3 moon = normalize(vec3(-0.20, 0.51, 0.84));
    float md = dot(d, moon);
    float lit = smoothstep(0.9981, 0.9984, md);
    float dark = smoothstep(0.9981, 0.9984, dot(d, normalize(moon + vec3(0.026, 0.018, 0.0))));
    col += stars(d, 0.9, time) * smoothstep(0.11, 0.65, altitude) * (1.0 - wisps) * 0.36;
    col += vec3(0.055, 0.09, 0.12) * pow(max(md, 0.0), 77.0);
    return mix(col, vec3(0.74, 0.94, 1.0), lit * (1.0 - dark) * (1.0 - 0.5 * wisps));
}
#else // left out
#define opalTwilight(d, time) vec3(0.0)
#endif // SKY

vec3 weatherSky(int preset, vec3 d, float time) {
    if (preset == 34) return azureMeadow(d, time);
    if (preset == 35) return honeyStratus(d, time);
    if (preset == 36) return frostHalo(d, time);
    return opalTwilight(d, time);
}
