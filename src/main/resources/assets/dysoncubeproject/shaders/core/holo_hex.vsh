#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;// x = hex size, y = 1.0 to add the camera position (world anchored), 0.0 to use raw position
in vec4 Color;

out vec4 vColor;
out vec3 vWorldPos;
out vec2 vParams;

void main() {
    vWorldPos = Position;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vColor = Color;
    vParams = UV0;
}
