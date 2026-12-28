#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform CrescentBlur {
    vec2 Direction;
    float Spread;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 unit = Direction * Spread * (InSize.y / 1080.0) / InSize;
    vec3 sum = texture(InSampler, texCoord).rgb * 0.16;
    float total = 0.16;
    for (int i = 1; i <= 9; i++) {
        float w = exp(-float(i * i) / 32.0) * 0.16;
        sum += (texture(InSampler, texCoord + unit * float(i)).rgb + texture(InSampler, texCoord - unit * float(i)).rgb) * w;
        total += 2.0 * w;
    }
    fragColor = vec4(sum / total, 1.0);
}
