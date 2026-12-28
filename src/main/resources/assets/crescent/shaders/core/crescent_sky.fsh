#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:globals.glsl>

layout(location = 0) in vec3 skyDir;
layout(location = 1) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

float hash(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }

float vnoise(vec3 p) {
    vec3 i = floor(p), f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash(i), hash(i + vec3(1, 0, 0)), f.x), mix(hash(i + vec3(0, 1, 0)), hash(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash(i + vec3(0, 0, 1)), hash(i + vec3(1, 0, 1)), f.x), mix(hash(i + vec3(0, 1, 1)), hash(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}

float fbm(vec3 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) { v += a * vnoise(p); p = p * 2.03 + 7.1; a *= 0.5; }
    return v;
}

vec3 stars(vec3 d, float scale, float density, float t) {
    vec3 p = d * scale, id = floor(p), f = fract(p) - 0.5;
    float h = hash(id);
    if (h > density) return vec3(0.0);
    vec3 o = vec3(hash(id + 11.0), hash(id + 23.0), hash(id + 37.0)) * 0.6 - 0.3;
    float r = length(f - o), twinkle = 0.65 + 0.35 * sin(t * (1.0 + 4.0 * hash(id + 5.0)) + h * 900.0);
    vec3 tint = mix(vec3(0.62, 0.82, 1.0), vec3(1.0, 0.82, 0.95), hash(id + 3.0));
    return tint * twinkle * smoothstep(0.17, 0.0, r) * (0.5 + 1.1 * hash(id + 71.0));
}

// Curtains of light: march up through a few flat layers and sample moving folded noise.
vec3 aurora(vec3 d, float t) {
    if (d.y < 0.04) return vec3(0.0);
    vec3 sum = vec3(0.0);
    for (int i = 0; i < 14; i++) {
        float k = float(i) / 14.0;
        vec2 p = d.xz * (0.85 + k * 0.55) / (d.y * 1.4 + 0.22);
        float warp = vnoise(vec3(p * 0.8, t * 0.05)) * 2.6;
        float band = 1.0 - abs(sin(p.x * 1.3 + warp + t * 0.06) * 0.9 + (vnoise(vec3(p.x * 2.4, p.y * 0.5, t * 0.09)) - 0.5) * 1.3);
        band = pow(clamp(band, 0.0, 1.0), 7.0);
        float rays = 0.45 + 0.55 * vnoise(vec3(p.x * 9.0 + warp * 2.0, p.y * 3.0, t * 0.35));
        vec3 col = mix(mix(vec3(0.10, 1.0, 0.72), vec3(0.18, 0.66, 1.0), smoothstep(0.0, 0.45, k)), vec3(0.86, 0.26, 1.0), smoothstep(0.35, 1.0, k));
        sum += col * band * rays * (1.0 - k * 0.72);
    }
    return sum * 0.185 * smoothstep(0.04, 0.30, d.y);
}

vec3 crescentSky(vec3 d, float t) {
    float up = clamp(d.y, 0.0, 1.0);
    vec3 horizon = vec3(0.240, 0.184, 0.525), mid = vec3(0.105, 0.070, 0.330), zenith = vec3(0.022, 0.016, 0.115);
    vec3 col = mix(horizon, mid, smoothstep(0.0, 0.30, up));
    col = mix(col, zenith, smoothstep(0.22, 0.95, up));

    // Nebula river across the sky
    vec3 q = d * 2.3 + vec3(0.0, t * 0.004, 0.0);
    float n = fbm(q + fbm(q * 1.6 + 3.0) * 1.3);
    float river = exp(-pow(dot(d, normalize(vec3(0.55, 0.42, -0.72))) * 2.3, 2.0));
    float cloud = smoothstep(0.42, 0.82, n) * (0.25 + river);
    col += mix(vec3(0.20, 0.10, 0.62), vec3(0.95, 0.28, 0.72), smoothstep(0.5, 0.8, fbm(q * 1.9 + 9.0))) * cloud * 0.62 * smoothstep(-0.02, 0.25, d.y);
    col += vec3(0.10, 0.42, 0.75) * smoothstep(0.55, 0.9, fbm(q * 2.7 - 4.0)) * river * 0.45;

    vec3 moonDir = normalize(vec3(0.34, 0.50, -0.80));
    vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), moonDir)), upv = cross(moonDir, right);
    float facing = dot(d, moonDir), radius = 0.200;
    vec2 m = vec2(dot(d, right), dot(d, upv)) / radius;
    float r = length(m), disc = facing > 0.0 ? smoothstep(1.0, 0.975, r) : 0.0;

    vec3 st = stars(d, 46.0, 0.17, t) + stars(d, 85.0, 0.16, t) * 0.75 + stars(d, 150.0, 0.07, t) * 0.5;
    st += stars(d, 120.0, 0.35 * river, t) * 0.6;
    col += st * smoothstep(-0.02, 0.18, d.y) * (1.0 - disc) * (1.0 - 0.6 * cloud);

    // The great crescent moon, with craters and earthshine on its dark side
    if (facing > 0.0) {
        float z = sqrt(max(0.0, 1.0 - r * r));
        vec3 nrm = vec3(m, z);
        float rough = fbm(nrm * 3.2 + 2.0) - 0.45, crater = 0.0;
        for (int i = 0; i < 9; i++) {
            float fi = float(i);
            vec3 c = normalize(vec3(sin(fi * 2.4) * 0.95, cos(fi * 1.7) * 0.85, 0.35 + 0.4 * fract(fi * 0.37)));
            float cr = 0.10 + 0.14 * fract(fi * 0.618), cd = length(nrm - c) / cr;
            crater += smoothstep(1.15, 1.0, cd) * smoothstep(0.55, 1.0, cd) * 0.30 - smoothstep(1.0, 0.0, cd) * 0.24;
        }
        float light = smoothstep(-0.06, 0.55, dot(nrm, normalize(vec3(-0.86, 0.16, -0.30))));
        vec3 surface = mix(vec3(1.0, 0.95, 0.80), vec3(0.66, 0.70, 0.96), smoothstep(-0.1, 0.25, rough)) * (0.92 + crater + rough * 0.4);
        vec3 moon = surface * light * 0.98 + surface * vec3(0.085, 0.075, 0.24) + vec3(0.25, 0.55, 1.0) * pow(1.0 - z, 3.0) * 0.32;
        col = mix(col, moon, disc);
        float halo = max(0.0, r - 1.0);
        col += (vec3(1.0, 0.90, 0.74) * exp(-halo * 5.0) * 0.40 + vec3(0.45, 0.40, 1.0) * exp(-halo * 1.25) * 0.24) * (1.0 - disc) * smoothstep(-0.05, 0.1, facing);
        // Thin crystal ring around the moon
        vec2 e = mat2(0.94, 0.34, -0.34, 0.94) * m; e.y *= 4.6;
        float ring = smoothstep(1.36, 1.44, length(e)) * smoothstep(2.05, 1.86, length(e)) * (0.45 + 0.55 * vnoise(vec3(length(e) * 26.0, 1.0, 2.0)));
        bool behind = e.y > 0.0 && r < 1.0;
        if (!behind) col += vec3(0.52, 0.86, 1.0) * ring * 0.50;
    }

    col += aurora(d, t) * (1.0 - disc * 0.85);

    // A shooting star every few seconds
    float slot = floor(t / 5.0), ph = fract(t / 5.0) * 5.0;
    vec3 a = normalize(vec3(hash(vec3(slot, 1.0, 2.0)) * 2.0 - 1.0, 0.45 + 0.4 * hash(vec3(slot, 4.0, 1.0)), hash(vec3(slot, 7.0, 5.0)) * 2.0 - 1.0));
    vec3 v = normalize(cross(a, vec3(0.3, 1.0, 0.2))), w = cross(a, v);
    vec2 s = vec2(dot(d, v) + 0.45 - ph * 0.9, dot(d, w));
    if (dot(d, a) > 0.0 && ph < 1.2) col += vec3(0.8, 0.95, 1.0) * smoothstep(0.0035, 0.0, abs(s.y)) * smoothstep(-0.28, 0.0, s.x) * step(s.x, 0.0) * smoothstep(1.2, 0.8, ph);

    // Melt into the fog colour at the horizon so distant land has no hard edge
    return mix(col, horizon, smoothstep(0.10, -0.03, d.y));
}

void main() {
    // GameTime runs from 0 to 1 over 24000 ticks, which is 1200 seconds.
    fragColor = vec4(crescentSky(normalize(skyDir), GameTime * 1200.0), 1.0);
}
