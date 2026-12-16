#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

layout(location = 0) in vec2 localPosition;
layout(location = 1) flat in vec2 halfExtent;
layout(location = 2) in vec4 fillColor;

layout(location = 0) out vec4 OutColor;

// Superellipse shape and smoothstep edge from original Zenith squircle/fragment.fsh.
// Distances use radius-normalized local coordinates, supplied per vertex instead of
// the deprecated 1.21.8 Size/Radius/CornerSmoothness uniforms.
float superellipseDistance(vec2 p, vec2 extent, float n) {
    vec2 d = abs(p) - extent;
    vec2 q = max(d, vec2(0.0));
    float lp = pow(pow(q.x, n) + pow(q.y, n), 1.0 / n);
    return min(max(d.x, d.y), 0.0) + lp - 1.0;
}

void main() {
    float dist = superellipseDistance(localPosition, halfExtent, 2.45);
    float aa = max(fwidth(dist), 0.00001);
    float coverage = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);
    if (coverage <= 0.001) discard;
    OutColor = vec4(fillColor.rgb, fillColor.a * coverage) * ColorModulator;
}
