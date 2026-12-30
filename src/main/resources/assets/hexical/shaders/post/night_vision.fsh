#version 330
#extension GL_ARB_separate_shader_objects : require

uniform sampler2D InSampler;

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

void main() {
    vec3 color = texture(InSampler, texCoord).rgb;
    color *= 3.;
    color = mix(vec3(dot(color, vec3(.5))), color, .5);
    fragColor = vec4(color, 1.0);
}
