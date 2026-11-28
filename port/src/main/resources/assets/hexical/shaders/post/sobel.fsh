#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

float luma(vec2 offset) {
    vec3 color = texture(InSampler, texCoord + offset / InSize).rgb;
    return dot(color, vec3(0.299, 0.587, 0.114));
}

void main() {
    float upperLeft = luma(vec2(-1.0, -1.0));
    float upper = luma(vec2(0.0, -1.0));
    float upperRight = luma(vec2(1.0, -1.0));
    float left = luma(vec2(-1.0, 0.0));
    float right = luma(vec2(1.0, 0.0));
    float lowerLeft = luma(vec2(-1.0, 1.0));
    float lower = luma(vec2(0.0, 1.0));
    float lowerRight = luma(vec2(1.0, 1.0));
    float horizontal = upperRight + 2.0 * right + lowerRight - upperLeft - 2.0 * left - lowerLeft;
    float vertical = lowerLeft + 2.0 * lower + lowerRight - upperLeft - 2.0 * upper - upperRight;
    fragColor = vec4(vec3(clamp(length(vec2(horizontal, vertical)), 0.0, 1.0)), 1.0);
}
