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
    vec2 texel = 1.0 / vec2(textureSize(Sampler0,0));
    // Original Zenith glass: high-quality radial kernel with a soft dark wash.
    // Sample exactly the screen pixel covered by this fragment.
    // The old shader forgot the +0.5 clip-space UV offset, which sampled
    // unrelated parts of the render target and made glass look solid.
    // gl_FragCoord uses the current GPU framebuffer coordinate convention,
    // keeping the source aligned on OpenGL and Vulkan.
    vec2 backdropUV = gl_FragCoord.xy / vec2(textureSize(Sampler0,0));
    vec3 sum = texture(Sampler0, clamp(backdropUV,0.001,0.999)).rgb;
    const float tau = 6.28318530718;
    const float stepAngle = tau/16.0;
    const float blurRadius = 12.0;
    for(int dir=0; dir<16; dir++) {
        float a=float(dir)*stepAngle;
        vec2 vec=vec2(cos(a),sin(a))*texel*blurRadius;
        for(int ring=1; ring<=5; ring++) {
            sum += texture(Sampler0,clamp(backdropUV+vec*(float(ring)/5.0),0.001,0.999)).rgb;
        }
    }
    vec3 avg = sum / 81.0;
    vec3 glass = mix(avg,fillColor.rgb,0.30);
    OutColor = vec4(glass, fillColor.a * cover) * ColorModulator;
}
