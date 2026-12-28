float backdropHash(vec2 p) {
    vec3 h = fract(vec3(p.xyx) * vec3(0.1031, 0.11369, 0.13787));
    h += dot(h, h.yzx + 19.19);
    return fract((h.x + h.y) * h.z);
}

float backdropSquare(float value) {
    return value * value;
}

float backdropNoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(backdropHash(i), backdropHash(i + vec2(1.0, 0.0)), f.x),
               mix(backdropHash(i + vec2(0.0, 1.0)), backdropHash(i + 1.0), f.x), f.y);
}

float backdropFbm(vec2 p) {
    const mat2 turn = mat2(1.60, -1.20, 1.20, 1.60);
    float value = 0.55 * backdropNoise(p);
    p = turn * p + 4.3;
    value += 0.27 * backdropNoise(p);
    p = turn * p + 4.3;
    value += 0.12 * backdropNoise(p);
    return value + 0.06 * backdropNoise(turn * p + 4.3);
}

float backdropStars(vec2 p, float time, float spread, float cutoff) {
    vec2 coord = p * spread;
    vec2 cell = floor(coord);
    float value = backdropHash(cell + 19.3);
    if (value < cutoff) return 0.0;
    vec2 offset = vec2(backdropHash(cell + 41.7), backdropHash(cell + 3.4));
    vec2 delta = fract(coord) - (0.25 + offset * 0.50);
    float star = exp2(-dot(delta, delta) * mix(210.0, 85.0, offset.x));
    return star * (0.42 + 0.58 * pow(0.5 + 0.5 * sin(time * (1.0 + offset.y) + value * 57.0), 2.0));
}

vec3 backdropGold(vec2 p, float time) {
    const mat2 tilt = mat2(0.93, -0.36, 0.36, 0.93);
    vec2 q = tilt * p;
    vec2 drift = vec2(time * 0.084, -time * 0.047);
    vec2 bend = vec2(backdropFbm(q * 1.28 + drift), backdropFbm(q * 1.22 - drift + 7.1)) - 0.5;
    float silk = backdropFbm(q * vec2(1.42, 2.06) + 2.7 * bend + drift);
    float detail = backdropFbm(q * vec2(2.04, 3.18) - 1.64 * bend - drift * 0.67 + 12.3);
    float ribbons = q.y * 2.8 + sin(q.x * 2.1 + time * 0.19) * 0.76 + silk * 2.8;
    float veil = exp2(-4.8 * backdropSquare(sin(ribbons * 1.41 - time * 0.23)));
    float contour = pow(1.0 - abs(sin(silk * 25.0 + ribbons * 0.57)), 5.0);
    float threads = pow(1.0 - abs(sin(detail * 26.0 + silk * 6.0)), 8.0);
    float body = smoothstep(0.29, 0.76, silk) * (0.30 + 0.70 * veil);
    vec3 col = vec3(0.046, 0.021, 0.009);
    col += vec3(0.52, 0.24, 0.047) * body * (0.62 + veil * 0.45);
    col += vec3(1.0, 0.65, 0.20) * contour * (0.08 + veil * 0.29 + body * 0.20);
    col += vec3(1.0, 0.88, 0.62) * threads * (0.038 + body * 0.18);
    vec2 glow = (p - vec2(0.94 + 0.26 * sin(time * 0.22), 0.05 + 0.19 * cos(time * 0.27))) * vec2(0.70, 1.36);
    col += vec3(0.22, 0.10, 0.022) * exp2(-1.07 * dot(glow, glow));
    col += vec3(0.94, 0.70, 0.38) * backdropStars(q + vec2(time * 0.020, -time * 0.048), time, 37.0, 0.945) * 0.44;
    return col;
}

vec3 backdropAurora(vec2 p, float time) {
    vec3 col = mix(vec3(0.018, 0.024, 0.076), vec3(0.024, 0.097, 0.132), exp2(-3.5 * backdropSquare(p.y + 0.60)));
    col += vec3(0.47, 0.58, 0.83) * backdropStars(p + vec2(time * 0.008, 0.0), time, 52.0, 0.943) * 0.56;
    for (int i = 0; i < 3; i++) {
        float layer = float(i);
        float x = p.x + layer * 0.38;
        float phase = time * (0.18 + 0.035 * layer) + layer * 2.8;
        float fold = 0.24 * sin(1.9 * x - phase) + 0.16 * sin(3.2 * x + phase * 0.65);
        float lower = p.y + 0.56 + layer * 0.20 - fold + p.x * (0.17 - layer * 0.11);
        float veil = smoothstep(-0.025, 0.09, lower) * exp2(-2.65 * max(0.0, lower));
        float pleat = pow(0.5 + 0.5 * sin(x * 24.0 + 4.2 * sin(x * 5.5 + phase) - lower * 8.2), 2.0);
        float shimmer = 0.22 + 0.78 * backdropNoise(vec2(x * 9.0 - phase, layer * 4.1));
        vec3 top = mix(vec3(0.27, 0.12, 0.57), vec3(0.12, 0.29, 0.73), layer * 0.5);
        vec3 green = mix(vec3(0.12, 0.72, 0.47), vec3(0.09, 0.65, 0.76), layer * 0.5);
        vec3 color = mix(green, top, smoothstep(0.11, 0.74, lower));
        float hem = exp2(-240.0 * backdropSquare(lower - 0.038));
        col += color * (veil * (0.24 + pleat * 0.39) + hem * 0.19) * shimmer;
    }
    return col;
}

vec3 backdropNebula(vec2 p, float time) {
    vec2 q = mat2(0.86, -0.51, 0.51, 0.86) * p;
    vec2 warp = vec2(backdropFbm(q * 1.62 - time * vec2(0.069, 0.031)),
                     backdropFbm(q * 1.56 + time * vec2(0.038, -0.053) + 8.2)) - 0.5;
    float smoke = backdropFbm(q * vec2(1.38, 2.70) + warp * 2.4 + vec2(time * 0.047, 0.0));
    float lane = q.y + 0.24 * sin(q.x * 1.65 + time * 0.20) + warp.y * 0.89;
    float cloud = exp2(-2.97 * lane * lane) * smoothstep(0.24, 0.81, smoke);
    float seam = exp2(-14.0 * backdropSquare(lane + 0.17 * sin(q.x * 2.7 + time * 0.31)));
    float dust = 1.0 - seam * smoothstep(0.36, 0.66, smoke) * 0.70;
    vec3 spectral = mix(vec3(0.25, 0.14, 0.74), vec3(0.73, 0.20, 0.64), smoothstep(-0.96, 1.14, q.x));
    vec3 col = vec3(0.030, 0.021, 0.080);
    col += spectral * cloud * dust * (0.73 + 0.18 * sin(time * 0.58 + q.x * 1.3));
    col += vec3(0.27, 0.50, 0.91) * cloud * cloud * dust * (0.27 + 0.73 * warp.x * warp.x);
    col += vec3(0.80, 0.72, 1.0) * backdropStars(p + vec2(time * 0.013, -time * 0.008), time, 39.0, 0.957) * 0.62;
    col += vec3(0.50, 0.63, 1.0) * backdropStars(p - vec2(time * 0.010, 0.0), time, 69.0, 0.946) * 0.31;
    return col;
}

vec3 backdropMidnight(vec2 p, float time) {
    vec2 pool = p - vec2(1.02 * sin(time * 0.17), 0.26 * cos(time * 0.23));
    vec3 col = mix(vec3(0.020, 0.027, 0.048), vec3(0.063, 0.087, 0.145), smoothstep(-1.0, 1.0, p.y));
    col += vec3(0.037, 0.079, 0.108) * exp2(-1.48 * dot(pool, pool));
    col += vec3(0.25, 0.43, 0.59) * backdropStars(p + vec2(time * 0.013, 0.0), time, 40.0, 0.978) * 0.18;
    return col;
}

vec3 backdropPlasma(vec2 p, float time) {
    vec2 q = mat2(0.82, -0.57, 0.57, 0.82) * p;
    vec2 shift = vec2(time * 0.12, -time * 0.085);
    float mist = backdropFbm(q * 1.55 + shift);
    vec3 col = vec3(0.019, 0.023, 0.074) + vec3(0.10, 0.031, 0.18) * mist * mist;
    for (int i = 0; i < 3; i++) {
        float layer = float(i);
        float lane = q.y + (layer - 1.0) * 0.31;
        float flow = q.x * (3.2 + layer * 0.70) + layer * 14.0;
        float bend = backdropNoise(vec2(flow, time * (0.57 + layer * 0.08))) - 0.5;
        float jitter = backdropNoise(vec2(flow * 4.6, time * 0.94 + layer)) - 0.5;
        float filament = lane + 0.35 * bend + 0.07 * jitter + 0.13 * sin(q.x * 3.5 + time * 0.51 + layer);
        float glow = exp2(-23.0 * filament * filament);
        float core = exp2(-14300.0 * filament * filament);
        float flash = 0.43 + 0.57 * backdropNoise(vec2(q.x * 1.5 - time * 1.1, layer + 7.0));
        vec3 color = i == 1 ? vec3(0.78, 0.20, 0.54) : vec3(0.13, 0.46, 0.98);
        col += color * (glow * (0.21 + layer * 0.06) + core * 0.76) * flash;
        col += vec3(0.64, 0.78, 0.99) * core * core * flash * 0.21;
    }
    col += vec3(0.55, 0.67, 0.95) * backdropStars(q + shift * 0.52, time, 45.0, 0.976) * 0.38;
    return col;
}

vec3 backdropSolar(vec2 p, float time) {
    vec2 q = p - vec2(0.78 + sin(time * 0.16) * 0.083, 0.10);
    float distanceToSun = length(q);
    float a = atan(q.y, q.x);
    float flare = backdropFbm(vec2(cos(a), sin(a)) * 3.4 + vec2(time * 0.13, -time * 0.065));
    const float radius = 0.51;
    float edge = distanceToSun - radius;
    float turbulentCorona = exp2(-8.0 * abs(edge) / (0.27 + flare * flare * 1.54));
    float rim = exp2(-980.0 * backdropSquare(edge + 0.007 * sin(a * 21.0 + time * .62)));
    float loop = sin(a * 9.0 - time * 0.46 + flare * 6.4);
    float arc = exp2(-76.0 * backdropSquare(edge - 0.15 - 0.105 * loop));
    arc *= smoothstep(0.46, 0.80, flare) * (0.33 + 0.67 * backdropSquare(loop));
    float outer = smoothstep(-0.036, 0.018, edge);
    vec3 col = vec3(0.034, 0.012, 0.022);
    col += vec3(0.38, 0.069, 0.077) * exp2(-1.78 * dot(p - vec2(0.37, 0.05), p - vec2(0.37, 0.05)));
    col += vec3(0.99, 0.24, 0.070) * turbulentCorona * outer * (0.37 + flare * 0.51);
    col += vec3(0.61, 0.14, 0.077) * arc * outer;
    col = mix(vec3(0.018, 0.008, 0.017), col, outer);
    col += vec3(0.92, 0.55, 0.24) * rim * (0.23 + 0.48 * flare);
    col += vec3(0.94, 0.49, 0.23) * backdropStars(p + vec2(-time * 0.036, time * 0.019), time, 34.0, 0.977) * outer * 0.54;
    return col;
}

vec3 backdropChrome(vec2 p, float time) {
    vec2 q = mat2(0.93, -0.36, 0.36, 0.93) * p;
    float warp = 0.80 * sin(q.x * 2.0 - time * 0.40) + 0.52 * sin(q.x * 3.9 + q.y * 2.4 + time * 0.34);
    float roll = q.y * 4.3 + warp + 0.46 * sin(q.x * 4.6 + time * 0.51);
    float sheet = sin(roll - time * 0.31) + 0.35 * sin(roll * 1.82 + q.x * 1.33);
    float reflection = 0.5 + 0.5 * sin(sheet * 4.8 + q.x * 0.54);
    float edge = pow(reflection, 10.0);
    float broad = smoothstep(0.13, 0.93, reflection);
    vec3 pearl = mix(vec3(0.34, 0.47, 0.70), vec3(0.53, 0.31, 0.58), 0.5 + 0.5 * sin(q.x * 1.1 - q.y * 3.5 + time * 0.21));
    float mask = 0.33 + 0.67 * smoothstep(0.04, 1.15, abs(q.x) + abs(q.y) * 0.66);
    vec3 col = vec3(0.024, 0.032, 0.071) + pearl * broad * (0.18 + mask * 0.22);
    col += mix(pearl, vec3(0.83, 0.89, 0.99), 0.70) * edge * (0.12 + 0.38 * mask);
    col += pearl * pow(0.5 + 0.5 * sin(roll + 1.2), 3.0) * 0.071;
    return col;
}

// First-run illustrations share a pixel grid, with motion in card space only.
vec3 profileOcean(vec2 p, float t) {
    vec3 cyan = vec3(0.39, 1.0, 0.94);
    float h = clamp((p.y + 0.93) * 0.55, 0.0, 1.0);
    float ray = (p.x + 0.48) / (1.66 - p.y);
    float light = backdropNoise(vec2(ray * 9.0, t * 0.6));
    light += 0.36 * backdropNoise(vec2(ray * 42.0, t));
    float surf = backdropFbm(p * vec2(3.0, 13.0) + vec2(t * 0.35, 0.0));
    vec3 col = mix(vec3(0.007,0.07,0.23), vec3(0.0,0.64,0.84), h*h);
    col += cyan * (0.46 * light * h + smoothstep(0.6,1.0,h) * smoothstep(0.35,0.85,surf));
    // Shelves of rock with a band of light on the upper edge.
    for (int i = 0; i < 3; i++) {
        float layer = float(i);
        float x = floor(p.x * (16.0 - 3.0 * layer)) / (16.0 - 3.0 * layer);
        float rise = pow(abs(x + 0.18 * cos(4.0 * layer)) * 0.72, 2.0);
        float ridge = -0.78 - layer * 0.2 + rise * 0.52 + 0.31 * backdropNoise(vec2(x * 3.8, layer * 7.0));
        vec3 rock = mix(vec3(0.012,0.26,0.39),vec3(0.014,0.047,0.12),0.50 * layer);
        if (p.y < ridge) col = rock + cyan * 0.105 * step(ridge - 0.04, p.y);
    }
    // A small school crossing the sunbeams, with a notched tail on each fish.
    for (int i = 0; i < 7; i++) {
        float id = float(i);
        float k = backdropHash(vec2(id,3.0));
        vec2 fish = vec2(0.56 * sin(t*0.50) + (id-3.0)*0.20,
                         0.04 + k*0.58 + 0.045*sin(t*2.7 + id*2.0));
        vec2 q = (p - fish) * (0.72 + k*0.63);
        q.x *= cos(t*0.50) < 0.0 ? -1.0 : 1.0;
        if (dot(q * vec2(12.0,28.0), q * vec2(12.0,28.0)) < 1.0 ||
                (q.x < -0.04 && q.x > -0.12 && abs(q.y) < -0.6*(q.x+0.039)))
            col = vec3(0.02,0.18,0.31);
    }
    // Faceted crystal clusters on the two sides of the trench.
    for (int i = 0; i < 8; i++) {
        float k = float(i % 4);
        float side = i < 4 ? -1.0 : 1.0;
        float len = 0.33 + 0.55 * backdropHash(vec2(1.0 + k,side));
        vec2 q = p - vec2(side * (0.76 + k*0.16), -1.0);
        q.x += (0.32 - k * 0.19) * side * q.y;
        float w = min(0.102, (len - q.y) * 0.54);
        if (abs(q.x) < w) {
            vec3 gem = mix(vec3(0.075,0.21,0.57), cyan, q.y / len);
            if (q.x > 0.015) gem *= 0.65;
            if (abs(q.x) > w - 0.016) gem += vec3(0.17,0.33,0.45);
            col = gem;
        }
    }
    return col;
}

vec3 profileSkyline(vec2 p, vec3 sky, float t) {
    vec3 col = sky;
    for (int i = 0; i < 3; i++) {
        float layer = float(i);
        float bx = p.x * (8.0 - layer * 2.0) + 0.32 * layer;
        float block = backdropHash(vec2(floor(bx),layer + 9.0));
        float nearEdge = smoothstep(0.4,1.55,abs(p.x));
        float roof = -0.47 - layer * 0.13 + block * (0.34 + 0.62*nearEdge);
        float dx = abs(fract(bx) - 0.5);
        vec3 wall = mix(vec3(0.35,0.084,0.42),vec3(0.035,0.031,0.13),0.5*layer);
        if (p.y < roof && dx < 0.47) {
            col = wall;
            vec2 win = vec2(bx * 4.0, p.y * 16.0);
            float seed = backdropHash(floor(win) + layer);
            if (seed > 0.69 && fract(win.x) < 0.42 && fract(win.y) < 0.40)
                col += mix(vec3(0.11,0.63,0.94),vec3(0.99,0.25,0.51),step(0.81,seed)) * (0.4 + layer*0.2);
            if (p.y > roof - 0.021) col += vec3(0.7,0.15,0.45);
        }
        if (block > 0.66 && dx < 0.055 && p.y >= roof && p.y < roof + 0.18)
            col = p.y < roof + 0.15 ? wall : vec3(1.0,0.29,0.52);
    }
    // Thin reflections in the harbour.
    if (p.y < -0.69) {
        float ripple = backdropNoise(p * vec2(5.5,50.0) + vec2(t,0.0));
        float glow = exp(-2.6 * abs(p.x + 0.33 + (ripple - 0.5) * 0.78));
        col = vec3(0.05,0.04,0.16) + vec3(1.0,0.23,0.65) * glow * (0.22 + 0.7 * step(0.47,ripple));
        col += vec3(0.16,0.12,0.4) * step(0.71,ripple);
    }
    return col;
}

vec3 profileLandscape(vec2 pos, int scene, float time) {
    vec2 p = floor(pos * 50.0) / 50.0;
    float t = time * 0.3;
    float seed = backdropHash(floor(pos * 50.0));
    float twinkle = seed > 0.995 ? 0.55 + 0.42 * sin(seed * 3600.0 + time * 1.8) : 0.0;
    if (scene == 0) return profileOcean(p, t) + twinkle * vec3(0.45,0.88,1.0);
    bool neon = scene == 1;
    vec3 zenith = neon ? vec3(0.095,0.035,0.31) : vec3(0.29,0.09,0.22);
    vec3 horizon = neon ? vec3(0.96,0.23,0.61) : vec3(1.0,0.59,0.16);
    vec3 light = neon ? vec3(1.0,0.71,0.97) : vec3(1.0,0.96,0.62);
    float h = clamp(0.21 + p.y * 0.85, 0.0, 1.0);
    vec3 col = mix(horizon, zenith, sqrt(h));
    float haze = backdropFbm(p * vec2(2.4,5.0) + vec2(t * 0.25, 0.0));
    col += light * (0.32 * smoothstep(0.45,0.82,haze) + twinkle);
    vec2 sun = p - vec2(neon ? -0.33 : 0.29, neon ? 0.23 : 0.13);
    float d = length(sun);
    col += light * 0.45 * exp(-3.2 * d);
    if (d < 0.39 && (!neon || sun.y > 0.0 || fract(sun.y * 12.0) > 0.35))
        col = mix(light, vec3(1.0), clamp(0.3 + sun.y, 0.0, 1.0));
    if (neon) {
        float orbit = length(vec2(sun.x, (sun.y - sun.x * 0.36) * 4.8));
        if (orbit > 0.65 && orbit < 0.72 && (d > 0.39 || sun.y < sun.x * 0.36)) col += vec3(0.43,0.29,0.78);
        return profileSkyline(p, col, t);
    }
    for (int i = 0; i < 3; i++) {
        float layer = float(i);
        float x = floor(p.x * (22.0 - 4.0 * layer)) / (22.0 - 4.0 * layer);
        float edge = abs(x + 0.14 * sin(layer * 4.0));
        float n = backdropNoise(vec2(x * 3.4, 17.0 * layer));
        float ridge = -0.53 - 0.19 * layer + 0.37 * edge + n * 0.32;
        vec3 rock = mix(zenith * 0.49 + horizon * 0.17, vec3(0.025,0.045,0.11), layer * 0.46);
        if (p.y < ridge) col = rock;
        if (p.y < ridge && p.y > ridge - 0.04) col += light * 0.14;
        // Stagger the trees independently of the rock grid.
        float bx = p.x * (7.0 - layer*1.6) + layer*0.2;
        float tree = backdropHash(vec2(floor(bx),layer));
        float height = (0.15 + tree * 0.42) * (0.40 + layer * 0.39);
        float stem = (p.y - ridge) / height;
        float dx = abs(fract(bx) - 0.5);
        float spread = (1.0-stem) * 0.47 * (1.0 - 0.42 * fract(stem * 4.0));
        if (edge > 0.58 && stem > 0.0 && stem < 1.0 && dx < spread) col = rock;
        // A winding river catches the last sunlight in the valley.
        if (i == 2 && p.y < -0.5) {
            float depth = -p.y - 0.50;
            float bend = 0.13 + depth * sin(depth * 19.0) * 0.51;
            float ripple = backdropNoise(p * vec2(8.0, 60.0) + vec2(t*0.8, 0.0));
            if (abs(p.x - bend) < 0.035 + depth * (0.38 + ripple*0.25))
                col = mix(vec3(0.52,0.19,0.27),light, clamp(ripple + 0.34 - depth*1.45,0.0,1.0));
        }
    }
    if (p.y < -0.29) col += light * twinkle;
    return col;
}

vec3 menuBackdrop(int style, vec2 p, vec2 uv, float time) {
    vec3 light;
    if (style == 0) light = backdropGold(p, time);
    else if (style == 1) light = backdropAurora(p, time);
    else if (style == 2) light = backdropNebula(p, time);
    else if (style == 4) light = backdropPlasma(p, time);
    else if (style == 5) light = backdropSolar(p, time);
    else if (style == 6) light = backdropChrome(p, time);
    else light = backdropMidnight(p, time);
    float edge = smoothstep(0.50, 1.6, length(uv * vec2(0.93, 1.0)));
    float center = exp2(-1.85 * dot(uv * vec2(1.20, 0.96), uv * vec2(1.20, 0.96)));
    float dither = (backdropHash(gl_FragCoord.xy) - 0.5) / 255.0;
    float mono = dot(light, vec3(0.299, 0.587, 0.114));
    return max(vec3(0.0), vec3(mono) * (1.0 - 0.24 * edge - 0.20 * center) + dither);
}
