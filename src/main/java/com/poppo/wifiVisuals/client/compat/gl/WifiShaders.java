package com.poppo.wifiVisuals.client.compat.gl;

import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.CompiledShader;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceManager;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.CompiledShader.Type;
import net.minecraft.client.gl.ShaderProgramDefinition.Sampler;
import net.minecraft.client.gl.ShaderProgramDefinition.Uniform;
import org.lwjgl.opengl.GL31;

@Environment(EnvType.CLIENT)
public final class WifiShaders {
   private static final Map<String, ShaderProgram> PROGRAMS = new HashMap();
   private static final Set<String> FAILED = new HashSet();
   private static final Pattern IMPORT = Pattern.compile("(?m)^\\s*#moj_import\\s*<([^>]+)>\\s*$");
   private static final Pattern VERSION = Pattern.compile("(?m)^\\s*#version[^\\n]*\\n");
   private static final Pattern STD_BLOCK = Pattern.compile(
      "layout\\s*\\(\\s*std140\\s*\\)\\s*uniform\\s+(DynamicTransforms|Projection|Fog|Globals)\\s*\\{[^}]*\\}\\s*;"
   );
   private static final Pattern BLOCK = Pattern.compile("uniform\\s+(\\w+)\\s*\\{");
   private static final Pattern SAMPLER = Pattern.compile("uniform\\s+sampler2D\\s+(\\w+)\\s*;");
   private static final String FOG = "// minecraft:fog.glsl for 1.21.4 (Move Visuals)\nuniform vec4 FogColor;\nuniform float FogStart;\nuniform float FogEnd;\nuniform int FogShape;\n#define FogEnvironmentalStart FogStart\n#define FogEnvironmentalEnd FogEnd\n#define FogRenderDistanceStart FogStart\n#define FogRenderDistanceEnd FogEnd\n#define FogSkyEnd FogEnd\n#define FogCloudsEnd FogEnd\nfloat linear_fog_value(float wifiDist, float wifiStart, float wifiEnd) {\n    if (wifiDist <= wifiStart) return 0.0;\n    if (wifiDist >= wifiEnd) return 1.0;\n    return (wifiDist - wifiStart) / (wifiEnd - wifiStart);\n}\nfloat total_fog_value(float wifiSph, float wifiCyl, float wifiEs, float wifiEe, float wifiRs, float wifiRe) {\n    return linear_fog_value(FogShape == 0 ? wifiSph : wifiCyl, wifiEs, wifiEe);\n}\nvec4 apply_fog(vec4 wifiIn, float wifiSph, float wifiCyl, float wifiEs, float wifiEe, float wifiRs, float wifiRe, vec4 wifiFog) {\n    float wifiV = total_fog_value(wifiSph, wifiCyl, wifiEs, wifiEe, wifiRs, wifiRe);\n    return vec4(mix(wifiIn.rgb, wifiFog.rgb, wifiV * wifiFog.a), wifiIn.a);\n}\nfloat fog_spherical_distance(vec3 wifiPos) {\n    return length(wifiPos);\n}\nfloat fog_cylindrical_distance(vec3 wifiPos) {\n    return max(length(wifiPos.xz), abs(wifiPos.y));\n}\n";
   private static final String DYNAMIC_TRANSFORMS = "// minecraft:dynamictransforms.glsl for 1.21.4 (Move Visuals)\nuniform mat4 ModelViewMat;\nuniform vec4 ColorModulator;\nuniform mat4 TextureMat;\n#define ModelOffset vec3(0.0)\n";
   private static final String PROJECTION = "// minecraft:projection.glsl for 1.21.4 (Move Visuals)\nuniform mat4 ProjMat;\nvec4 projection_from_position(vec4 wifiPosition) {\n    vec4 wifiP = wifiPosition * 0.5;\n    wifiP.xy = vec2(wifiP.x + wifiP.w, wifiP.y + wifiP.w);\n    wifiP.zw = wifiPosition.zw;\n    return wifiP;\n}\n";
   private static final String LIGHT = "// minecraft:light.glsl for 1.21.4 (Move Visuals)\nuniform vec3 Light0_Direction;\nuniform vec3 Light1_Direction;\nvec4 minecraft_mix_light(vec3 wifiA, vec3 wifiB, vec3 wifiN, vec4 wifiColor) {\n    float wifiL = max(0.0, dot(wifiA, wifiN)) + max(0.0, dot(wifiB, wifiN));\n    return vec4(wifiColor.rgb * min(1.0, wifiL * 0.6 + 0.4), wifiColor.a);\n}\n";
   private static final String GLOBALS = "// minecraft:globals.glsl for 1.21.4 (Move Visuals)\nuniform vec2 ScreenSize;\nuniform float GameTime;\nuniform float GlintAlpha;\n#define CameraBlockPos ivec3(0)\n#define CameraOffset vec3(0.0)\n#define MenuBlurRadius 0\n#define UseRgss 0\n";
   private static final String[][] STANDARD = new String[][]{
      {"ModelViewMat", "matrix4x4", "16", "1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1"},
      {"ProjMat", "matrix4x4", "16", "1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1"},
      {"TextureMat", "matrix4x4", "16", "1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1"},
      {"ColorModulator", "float", "4", "1,1,1,1"},
      {"FogStart", "float", "1", "0"},
      {"FogEnd", "float", "1", "1"},
      {"FogColor", "float", "4", "0,0,0,0"},
      {"FogShape", "int", "1", "0"},
      {"GameTime", "float", "1", "0"},
      {"ScreenSize", "float", "2", "1,1"},
      {"GlintAlpha", "float", "1", "1"},
      {"Light0_Direction", "float", "3", "0.2,1,-0.7"},
      {"Light1_Direction", "float", "3", "-0.2,1,0.7"}
   };

   private WifiShaders() {
   }

   public static int binding(String block) {
      return switch (block) {
         case "WifiFx" -> 1;
         case "WifiAtmo" -> 2;
         case "WifiGlass" -> 3;
         case "WifiMotion" -> 4;
         case "WifiGrade" -> 5;
         case "WifiMesh" -> 7;
         default -> 6;
      };
   }

   public static ShaderProgram get(String vertex, String fragment, VertexFormat format, String formatName) {
      return get(vertex, fragment, format, formatName, "");
   }

   public static ShaderProgram get(String vertex, String fragment, VertexFormat format, String formatName, String define) {
      String key = vertex + "+" + fragment + "+" + formatName + (define.isEmpty() ? "" : "+" + define);
      ShaderProgram p = (ShaderProgram)PROGRAMS.get(key);
      if (p == null && !FAILED.contains(key)) {
         RenderSystem.assertOnRenderThread();

         try {
            p = build(key, vertex, fragment, format, define);
            PROGRAMS.put(key, p);
         } catch (Exception e) {
            FAILED.add(key);
            WifiVisualsClient.LOGGER.error("MoveVisuals could not build the shader {} / {}", new Object[]{vertex, fragment, e});
         }

         return p;
      } else {
         return p;
      }
   }

   public static void clear() {
      for (ShaderProgram p : PROGRAMS.values()) {
         try {
            p.close();
         } catch (RuntimeException var3) {
         }
      }

      PROGRAMS.clear();
      FAILED.clear();
   }

   private static ShaderProgram build(String key, String vertex, String fragment, VertexFormat format, String define) throws Exception {
      ResourceManager manager = MinecraftClient.getInstance().getResourceManager();
      Identifier vId = WifiVisualsClient.id("shaders/core/" + vertex + ".vsh");
      Identifier fId = WifiVisualsClient.id("shaders/core/" + fragment + ".fsh");
      String vSrc = process(read(manager.getResourceOrThrow(vId)), manager);
      String fSrc = withDefine(process(read(manager.getResourceOrThrow(fId)), manager), define);
      String both = vSrc + "\n" + fSrc;
      CompiledShader vs = CompiledShader.compile(vId, Type.VERTEX, vSrc);

      CompiledShader fs;
      try {
         fs = CompiledShader.compile(fId, Type.FRAGMENT, fSrc);
      } catch (Exception e) {
         vs.close();
         throw e;
      }

      ShaderProgram program;
      try {
         program = ShaderProgram.create(vs, fs, format);
      } finally {
         vs.close();
         fs.close();
      }

      try {
         program.set(uniforms(both), samplers(both));
         bindBlocks(program, both);
         return program;
      } catch (RuntimeException e) {
         program.close();
         throw e;
      }
   }

   private static void bindBlocks(ShaderProgram program, String src) {
      int id = program.getGlRef();
      Matcher m = BLOCK.matcher(src);
      Set<String> seen = new HashSet();

      while (m.find()) {
         String name = m.group(1);
         if (seen.add(name)) {
            int index = GL31.glGetUniformBlockIndex(id, name);
            if (index != -1) {
               GL31.glUniformBlockBinding(id, index, binding(name));
            }
         }
      }
   }

   static String withDefine(String src, String define) {
      if (define.isEmpty()) {
         return src;
      }

      String line = "#define " + define + "\n";
      Matcher v = VERSION.matcher(src);
      return v.find() ? src.substring(0, v.end()) + line + src.substring(v.end()) : line + src;
   }

   static String process(String src, ResourceManager manager) throws IOException {
      Set<String> done = new HashSet();
      StringBuilder out = new StringBuilder();
      Matcher m = IMPORT.matcher(src);

      int last;
      for (last = 0; m.find(); last = m.end()) {
         out.append(src, last, m.start());
         out.append(include(m.group(1).trim(), done, manager));
      }

      out.append(src.substring(last));
      String s = out.toString();
      Matcher b = STD_BLOCK.matcher(s);
      StringBuilder out2 = new StringBuilder();

      for (last = 0; b.find(); last = b.end()) {
         out2.append(s, last, b.start());

         String file = switch (b.group(1)) {
            case "DynamicTransforms" -> "minecraft:dynamictransforms.glsl";
            case "Projection" -> "minecraft:projection.glsl";
            case "Fog" -> "minecraft:fog.glsl";
            default -> "minecraft:globals.glsl";
         };
         out2.append(include(file, done, manager));
      }

      out2.append(s.substring(last));
      return out2.toString();
   }

   private static String include(String name, Set<String> done, ResourceManager manager) throws IOException {
      if (!done.add(name)) {
         return "\n";
      }

      String text = switch (name) {
         case "minecraft:fog.glsl", "fog.glsl" -> "// minecraft:fog.glsl for 1.21.4 (Move Visuals)\nuniform vec4 FogColor;\nuniform float FogStart;\nuniform float FogEnd;\nuniform int FogShape;\n#define FogEnvironmentalStart FogStart\n#define FogEnvironmentalEnd FogEnd\n#define FogRenderDistanceStart FogStart\n#define FogRenderDistanceEnd FogEnd\n#define FogSkyEnd FogEnd\n#define FogCloudsEnd FogEnd\nfloat linear_fog_value(float wifiDist, float wifiStart, float wifiEnd) {\n    if (wifiDist <= wifiStart) return 0.0;\n    if (wifiDist >= wifiEnd) return 1.0;\n    return (wifiDist - wifiStart) / (wifiEnd - wifiStart);\n}\nfloat total_fog_value(float wifiSph, float wifiCyl, float wifiEs, float wifiEe, float wifiRs, float wifiRe) {\n    return linear_fog_value(FogShape == 0 ? wifiSph : wifiCyl, wifiEs, wifiEe);\n}\nvec4 apply_fog(vec4 wifiIn, float wifiSph, float wifiCyl, float wifiEs, float wifiEe, float wifiRs, float wifiRe, vec4 wifiFog) {\n    float wifiV = total_fog_value(wifiSph, wifiCyl, wifiEs, wifiEe, wifiRs, wifiRe);\n    return vec4(mix(wifiIn.rgb, wifiFog.rgb, wifiV * wifiFog.a), wifiIn.a);\n}\nfloat fog_spherical_distance(vec3 wifiPos) {\n    return length(wifiPos);\n}\nfloat fog_cylindrical_distance(vec3 wifiPos) {\n    return max(length(wifiPos.xz), abs(wifiPos.y));\n}\n";
         case "minecraft:dynamictransforms.glsl", "dynamictransforms.glsl" -> "// minecraft:dynamictransforms.glsl for 1.21.4 (Move Visuals)\nuniform mat4 ModelViewMat;\nuniform vec4 ColorModulator;\nuniform mat4 TextureMat;\n#define ModelOffset vec3(0.0)\n";
         case "minecraft:projection.glsl", "projection.glsl" -> "// minecraft:projection.glsl for 1.21.4 (Move Visuals)\nuniform mat4 ProjMat;\nvec4 projection_from_position(vec4 wifiPosition) {\n    vec4 wifiP = wifiPosition * 0.5;\n    wifiP.xy = vec2(wifiP.x + wifiP.w, wifiP.y + wifiP.w);\n    wifiP.zw = wifiPosition.zw;\n    return wifiP;\n}\n";
         case "minecraft:globals.glsl", "globals.glsl" -> "// minecraft:globals.glsl for 1.21.4 (Move Visuals)\nuniform vec2 ScreenSize;\nuniform float GameTime;\nuniform float GlintAlpha;\n#define CameraBlockPos ivec3(0)\n#define CameraOffset vec3(0.0)\n#define MenuBlurRadius 0\n#define UseRgss 0\n";
         case "minecraft:light.glsl", "light.glsl" -> "// minecraft:light.glsl for 1.21.4 (Move Visuals)\nuniform vec3 Light0_Direction;\nuniform vec3 Light1_Direction;\nvec4 minecraft_mix_light(vec3 wifiA, vec3 wifiB, vec3 wifiN, vec4 wifiColor) {\n    float wifiL = max(0.0, dot(wifiA, wifiN)) + max(0.0, dot(wifiB, wifiN));\n    return vec4(wifiColor.rgb * min(1.0, wifiL * 0.6 + 0.4), wifiColor.a);\n}\n";
         default -> null;
      };
      if (text != null) {
         return text;
      }

      Identifier id = Identifier.of(name.contains(":") ? name : "minecraft:" + name);
      Resource r = manager.getResourceOrThrow(id.withPrefixedPath("shaders/include/"));
      String inner = VERSION.matcher(read(r)).replaceAll("");
      return process(inner, manager) + "\n";
   }

   private static List<Uniform> uniforms(String src) {
      List<Uniform> out = new ArrayList();

      for (String[] u : STANDARD) {
         Pattern decl = Pattern.compile("uniform\\s+\\w+\\s+" + u[0] + "\\s*;");
         if (decl.matcher(src).find()) {
            String rest = decl.matcher(src).replaceAll("");
            if (Pattern.compile("\\b" + u[0] + "\\b").matcher(rest).find()) {
               List<Float> values = new ArrayList();

               for (String v : u[3].split(",")) {
                  values.add(Float.parseFloat(v));
               }

               out.add(new Uniform(u[0], u[1], Integer.parseInt(u[2]), values));
            }
         }
      }

      return out;
   }

   private static List<Sampler> samplers(String src) {
      Set<String> names = new LinkedHashSet();
      Matcher m = SAMPLER.matcher(src);

      while (m.find()) {
         names.add(m.group(1));
      }

      List<Sampler> out = new ArrayList();

      for (String n : names) {
         out.add(new Sampler(n));
      }

      return out;
   }

   private static String read(Resource r) throws IOException {
      InputStream in = r.getInputStream();

      String var2;
      try {
         var2 = new String(in.readAllBytes(), StandardCharsets.UTF_8);
      } catch (Throwable var5) {
         if (in != null) {
            try {
               in.close();
            } catch (Throwable var4) {
               var5.addSuppressed(var4);
            }
         }

         throw var5;
      }

      if (in != null) {
         in.close();
      }

      return var2;
   }

   private static String sanitize(String s) {
      return s.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9_]", "_");
   }
}
