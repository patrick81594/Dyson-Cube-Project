#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

in vec3 Position;
in vec2 UV0;// x = intensity
in vec4 Color;

out vec4 vColor;
out float vX;
out vec2 vRC;// radial coords (y,z) for beam falloff
out float vIntensity;

void main(){
    vec4 viewPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPos;

    vColor = Color;

    // Pass along longitudinal and radial info (CPU already applied the pose)
    vX = Position.x;
    vRC = Position.yz;
    vIntensity = UV0.x;
}
