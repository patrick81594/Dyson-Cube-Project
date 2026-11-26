#version 330

#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>
#moj_import <minecraft:globals.glsl>

in vec3 Position;
in vec2 UV0;// x = intensity, y = per-endpoint seed source (dot of the segment centerline yz)
in vec4 Color;

out vec4 vColor;
out float vGlow;
out float vSpark;// drives bright spark pulses
out float vPhase;// general phase along the segment
out float vAlong;// normalized along-barrel position
out float vSeed;// stable random seed per segment
out float vIntensity;

float hash(float n){ return fract(sin(n)*43758.5453); }

void main() {
    float uTime = GameTime * 1200.0;// seconds (Globals.GameTime is the day fraction)
    float uIntensity = UV0.x;

    // base position
    vec4 viewPos = ModelViewMat * vec4(Position, 1.0);
    gl_Position = ProjMat * viewPos;

    // Pass through base color
    vColor = Color;
    vIntensity = uIntensity;

    // A little vertex-based shimmer to break up lines
    float t = uTime * 6.2831853;// tau seconds
    float phase = sin(dot(Position, vec3(3.1, 5.7, 2.3)) + t * 1.7);
    vGlow = 0.5 + 0.5 * phase;

    // Longitudinal phase along X helps us move spark highlights down the barrel
    float along = Position.x;
    vAlong = fract(along * 0.25);
    vPhase = fract(along * 0.75 + uTime * 0.8);

    // Stable seed per segment derived from the centerline YZ so parallel segments differ
    // (computed on the CPU so the quad's width offset does not change it)
    vSeed = hash(UV0.y);

    // Spark pulses: several narrow peaks over phase with slight seed offsets
    float s = 0.0;
    s += exp(-40.0 * pow(fract(vPhase + 0.03 + vSeed*0.11) - 0.5, 2.0));
    s += exp(-40.0 * pow(fract(vPhase + 0.41 + vSeed*0.07) - 0.5, 2.0));
    s += exp(-40.0 * pow(fract(vPhase + 0.77 + vSeed*0.19) - 0.5, 2.0));
    // scale by intensity for stronger sparks
    vSpark = clamp(s * (0.6 + 0.8 * uIntensity), 0.0, 3.0);
}
