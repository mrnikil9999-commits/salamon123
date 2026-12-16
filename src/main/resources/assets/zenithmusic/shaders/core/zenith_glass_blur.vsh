#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location=0) in vec3 Position;
layout(location=1) in vec2 UV0;
layout(location=2) in vec4 Color;
layout(location=0) out vec2 localPosition;
layout(location=1) flat out vec2 halfExtent;
layout(location=2) out vec2 backdropUV;
layout(location=3) out vec4 fillColor;

void main() {
    vec4 projected = ModelViewMat * vec4(Position,1.0);
    gl_Position = ProjMat * projected;
    localPosition = UV0;
    halfExtent = abs(UV0)-1.0;
    backdropUV = vec2(projected.x * ProjMat[0][0] * 0.5,
                      projected.y * -ProjMat[1][1] * 0.5);
    fillColor = Color;
}
