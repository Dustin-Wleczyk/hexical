#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec2 offset = vec2(1.5 / InSize.x, 0.0);
    float red = texture(InSampler, texCoord + offset).r;
    float green = texture(InSampler, texCoord).g;
    float blue = texture(InSampler, texCoord - offset).b;
    fragColor = vec4(red, green, blue, 1.0);
}
