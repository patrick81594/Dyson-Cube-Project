#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;// x = valid flag (1.0 valid, 0.0 invalid)
in vec4 Color;

out vec4 vColor;
out vec3 vWorldPos;
out vec2 vParams;

void main() {
    // Pass through camera-relative position (CPU already applied the pose) for procedural effects
    vWorldPos = Position;
    gl_Position = ProjMat * ModelViewMat * vec4(Position, 1.0);
    vColor = Color;
    vParams = UV0;
}
