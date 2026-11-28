#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec2 UV0;
layout(location = 2) in vec4 Color;
layout(location = 3) in vec3 Normal;

layout(location = 0) out vec2 fragUV;
layout(location = 1) out vec2 quadSize;
layout(location = 2) out vec3 offset;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    fragUV = UV0;
    quadSize = max(Color.rg * 16.0, vec2(1.0));
    offset = Normal;
}
