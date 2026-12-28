#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

// Keeps only the bright and strongly coloured parts: crystals, runes, the moon and the aurora.
void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float peak = max(c.r, max(c.g, c.b)), low = min(c.r, min(c.g, c.b));
    float glow = smoothstep(0.62, 1.0, peak) * (0.35 + 0.65 * smoothstep(0.1, 0.55, peak - low));
    fragColor = vec4(c * glow, 1.0);
}
