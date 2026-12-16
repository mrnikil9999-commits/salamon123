#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>

layout(location=0) in vec2 localPosition;
layout(location=1) flat in vec2 halfExtent;
layout(location=3) in vec4 fillColor;
layout(location=0) out vec4 OutColor;
uniform sampler2D Sampler0;

// Port of the original Zenith 'blur/fragment.fsh' 16-angle, 5-radius sample kernel.
// The old size / radius uniforms are now supplied by 26.3 vertex geometry,
// while pixel step derives from the source image for correct window resizing.
float squircleDistance(vec2 p, vec2 e) {
    vec2 d = abs(p) - e;
    vec2 q = max(d,0.0);
    return min(max(d.x,d.y),0.0)
         + pow(pow(q.x,2.45)+pow(q.y,2.45),1.0/2.45)-1.0;
}

void main() {
    float distance = squircleDistance(localPosition, halfExtent);
    float aa = max(fwidth(distance),0.00001);
    float cover = 1.0 - smoothstep(-aa * .5, aa * .5, distance);
    if(cover <= .001) discard;
    // The full-resolution input is already blurred by FOUR GPU passes:
    // two Zenith kawase_down followed by two kawase_up.
    // Only the SDF-masked island/card samples it: the world stays sharp.
    vec2 backdropUV = gl_FragCoord.xy / vec2(textureSize(Sampler0,0));
    vec3 blurred=texture(Sampler0,clamp(backdropUV,0.001,0.999)).rgb;
    vec3 glass=mix(blurred,fillColor.rgb,0.30);
    OutColor=vec4(glass,fillColor.a*cover)*ColorModulator;
}
