#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
layout(location = 0) in vec2 localPosition;
layout(location = 1) flat in vec2 halfExtent;
layout(location = 2) in vec4 fillColor;
layout(location = 0) out vec4 OutColor;
uniform sampler2D Sampler0;

// Original Zenith 1.21.8 rounded texture shape and smoothstep edge,
// ported to Minecraft 26.3's vertex-parameter ABI / ShaderC.
float squircle(vec2 p, vec2 e) {
    vec2 d = abs(p) - e;
    vec2 positive = max(d, vec2(0.0));
    return min(max(d.x, d.y), 0.0) + pow(pow(positive.x, 2.45) + pow(positive.y, 2.45), 1.0 / 2.45) - 1.0;
}
void main() {
    float dist = squircle(localPosition, halfExtent);
    float aa = max(fwidth(dist), 0.00001);
    float alpha = 1.0 - smoothstep(-aa * 0.5, aa * 0.5, dist);
    if (alpha <= 0.001) discard;
    vec2 uv = (localPosition + halfExtent + 1.0) / (2.0 * (halfExtent + 1.0));
    OutColor = texture(Sampler0, uv) * fillColor * vec4(1.0,1.0,1.0,alpha) * ColorModulator;
}
