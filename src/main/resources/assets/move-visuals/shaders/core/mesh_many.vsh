#version 330

// Cosmetics drawn by the graphics card (compat.MeshGpu): the model lies there, every frame only its bones are sent.
// Light and fog as in the game's own shader for bodies (core/entity).
#moj_import <minecraft:light.glsl>
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
#moj_import <minecraft:projection.glsl>

layout(std140) uniform WifiMesh {
    vec4 CosmeticLight; // block and sky light (0-15)
    vec4 CosmeticBones[192]; // 3 rows of a matrix for each bone
};

in vec3 Position;
in vec2 UV0;
in vec4 Color; // r: the number of the bone
in vec3 Normal;

uniform sampler2D Sampler2;

out float sphericalVertexDistance;
out float cylindricalVertexDistance;
out vec4 vertexFront;
out vec4 vertexBack;
out vec2 texCoord0;

void main() {
    int b = int(Color.r * 255.0 + 0.5) * 3;
    vec4 r0 = CosmeticBones[b], r1 = CosmeticBones[b + 1], r2 = CosmeticBones[b + 2];
    vec4 v = vec4(Position, 1.0);
    vec3 p = vec3(dot(r0, v), dot(r1, v), dot(r2, v));
    vec3 n = normalize(vec3(dot(r0.xyz, Normal), dot(r1.xyz, Normal), dot(r2.xyz, Normal)) + vec3(0.0, 1.0e-7, 0.0));
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
    sphericalVertexDistance = fog_spherical_distance(p);
    cylindricalVertexDistance = fog_cylindrical_distance(p);
    vec4 lit = texelFetch(Sampler2, ivec2(CosmeticLight.xy + 0.5), 0);
    vertexFront = minecraft_mix_light(Light0_Direction, Light1_Direction, n, vec4(1.0)) * lit;
#ifdef PER_FACE_LIGHTING
    vertexBack = minecraft_mix_light(Light0_Direction, Light1_Direction, -n, vec4(1.0)) * lit;
#else
    vertexBack = vertexFront;
#endif
    texCoord0 = UV0;
}
