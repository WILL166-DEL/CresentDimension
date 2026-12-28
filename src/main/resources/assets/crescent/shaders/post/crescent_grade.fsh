#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;
uniform sampler2D BloomSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 fromCenter = texCoord - 0.5;
    float edge = dot(fromCenter, fromCenter);

    // A trace of lens fringing toward the corners
    vec2 shift = fromCenter * edge * 0.010;
    vec3 c = vec3(texture(InSampler, texCoord - shift).r, texture(InSampler, texCoord).g, texture(InSampler, texCoord + shift).b);

    vec3 bloom = texture(BloomSampler, texCoord).rgb;
    c = 1.0 - (1.0 - clamp(c, 0.0, 1.0)) * (1.0 - clamp(bloom * 0.85, 0.0, 1.0));

    // Moonlit grade: violet shadows, icy highlights, slightly richer colour
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c += vec3(0.030, 0.010, 0.070) * (1.0 - smoothstep(0.0, 0.45, luma));
    c = mix(c, c * vec3(0.94, 1.02, 1.10), smoothstep(0.35, 1.0, luma) * 0.6);
    c = mix(vec3(luma), c, 1.16);
    c = mix(c, c * c * (3.0 - 2.0 * c), 0.30);
    c *= 1.0 - edge * 0.55;
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
