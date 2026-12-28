// Move Visuals, Minecraft 1.21.4 edition.
// The mod's shaders are written for 1.21.11 and import this file, which 1.21.4 does not have. Minecraft 1.21.4
// reads every shader source of every resource pack when resources load and stops on an import it cannot find,
// so the name is provided here. The mod itself puts the 1.21.4 version of these uniforms in place when it builds
// its shaders (see WifiShaders); vanilla never uses this file.
uniform mat4 ModelViewMat;
uniform vec4 ColorModulator;
uniform mat4 TextureMat;
#define ModelOffset vec3(0.0)
