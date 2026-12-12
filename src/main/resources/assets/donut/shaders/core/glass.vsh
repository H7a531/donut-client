#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:dynamictransforms.glsl>
#include <minecraft:projection.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec4 Color;
layout(location = 2) in vec2 UV0;
layout(location = 3) in ivec2 UV1;
layout(location = 4) in ivec2 UV2;

layout(location = 0) out vec4 vertexColor;
layout(location = 1) out vec2 localPosition;
layout(location = 2) out vec2 sceneUV;
layout(location = 3) flat out vec2 panelSize;
layout(location = 4) flat out float cornerRadius;
layout(location = 5) flat out float frost;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    sceneUV = gl_Position.xy / gl_Position.w * 0.5 + 0.5;
    vertexColor = Color * ColorModulator;
    localPosition = UV0;
    panelSize = vec2(UV1) / 16.0;
    cornerRadius = float(UV2.x) / 64.0;
    frost = float(UV2.y) / 1024.0;
}
