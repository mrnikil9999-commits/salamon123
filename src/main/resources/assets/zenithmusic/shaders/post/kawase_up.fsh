#version 330
#extension GL_ARB_separate_shader_objects : require

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};
layout(std140) uniform ZenithKawaseConfig {
    float Offset;
};

// Derived directly from Zenith 1.21.8
// shaders/core/kawase_up/fragment.fsh.
// This original 1.21.8 source uses the same weighted eight-point kernel
// in both stages; the source resolution and Offset differ for each pass.
// Preserve the original eight positions and 12-point weighting.
void main() {
    vec2 uv=texCoord;
    vec2 halfpixel=vec2(0.5)/InSize;
    vec2 p=halfpixel*Offset;

    vec3 sum=texture(InSampler,clamp(uv+vec2(-p.x*2.0,0.0),0.0,1.0)).rgb;
    sum+=texture(InSampler,clamp(uv+vec2(-p.x, p.y),0.0,1.0)).rgb*2.0;
    sum+=texture(InSampler,clamp(uv+vec2(0.0, p.y*2.0),0.0,1.0)).rgb;
    sum+=texture(InSampler,clamp(uv+vec2( p.x, p.y),0.0,1.0)).rgb*2.0;
    sum+=texture(InSampler,clamp(uv+vec2( p.x*2.0,0.0),0.0,1.0)).rgb;
    sum+=texture(InSampler,clamp(uv+vec2( p.x,-p.y),0.0,1.0)).rgb*2.0;
    sum+=texture(InSampler,clamp(uv+vec2(0.0,-p.y*2.0),0.0,1.0)).rgb;
    sum+=texture(InSampler,clamp(uv+vec2(-p.x,-p.y),0.0,1.0)).rgb*2.0;
    fragColor=vec4(sum/12.0,1.0);
}
