#version 330
#extension GL_ARB_separate_shader_objects : require
#include <minecraft:dynamictransforms.glsl>

layout(location=0) in vec2 texCoord;
layout(location=1) in vec4 fillColor;
layout(location=0) out vec4 OutColor;
uniform sampler2D Sampler0;

float median3(vec3 c) { return max(min(c.r,c.g),min(max(c.r,c.g),c.b)); }
void main() {
    // Exact Zenith MTSDF mix, smoothness and gamma from
    // assets/zenith/shaders/core/msdf_font/fragment.fsh.
    vec4 sampleColor=texture(Sampler0,texCoord);
    float msdfDist=median3(sampleColor.rgb);
    float mtsdfDist=mix(msdfDist,sampleColor.a,0.28);
    float dist=mtsdfDist-0.5+0.10;
    vec2 unitRange=vec2(10.0)/vec2(textureSize(Sampler0,0));
    vec2 screenTexSize=vec2(1.0)/max(fwidth(texCoord),vec2(0.000001));
    float pixelRange=max(0.5*dot(unitRange,screenTexSize),1.0);
    float alpha=pow(smoothstep(-0.34,0.34,dist*pixelRange),0.8);
    if(alpha < 0.001) discard;
    OutColor=vec4(fillColor.rgb,fillColor.a*alpha)*ColorModulator;
}
