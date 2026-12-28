#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;
in vec4 Color;
in vec3 Normal;

out vec3 dir;
out vec2 params;
out vec4 tint;
out vec3 sunDir;

void main() {
    // .xyww puts the dome exactly on the far plane: with a LEQUAL depth test it only covers pixels
    // where nothing else was drawn, so it replaces any sky (vanilla or resource-pack skyboxes) but never terrain
    gl_Position = (ProjMat * ModelViewMat * vec4(Position, 1.0)).xyww;
    dir = Position;
    params = UV0;
    tint = Color;
    sunDir = Normal;
}
