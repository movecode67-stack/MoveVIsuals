package com.poppo.wifiVisuals.client.render.world;

import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.gl.WifiShaders;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.ShaderProgramKeys;
import net.minecraft.client.gl.ShaderProgramKey;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.RenderPhase;

import net.minecraft.util.TriState;
import net.minecraft.client.render.RenderLayer.MultiPhaseParameters;
import net.minecraft.client.render.RenderLayer.MultiPhaseParameters.Builder;
import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.RenderPhase.Cull;
import net.minecraft.client.render.RenderPhase.DepthTest;
import net.minecraft.client.render.RenderPhase.Texture;
import net.minecraft.client.render.RenderPhase.Transparency;
import net.minecraft.client.render.RenderPhase.WriteMaskState;


@Environment(EnvType.CLIENT)
public final class WorldPipelines {
   public static final Identifier FX_TEXTURE = WifiVisualsClient.id("textures/fx/fx.png");
   public static final Identifier NOISE_TEXTURE = WifiVisualsClient.id("textures/fx/noise.png");
   public static final Identifier SQUARE_TEXTURE = WifiVisualsClient.id("textures/fx/square.png");
   public static final Identifier FONT_TEXTURE = WifiVisualsClient.id("textures/font/inter_display.png");
   public static final Identifier PILL_TEXTURE = WifiVisualsClient.id("textures/fx/pill.png");
   private static final Transparency TRANSLUCENT = new Transparency("wifi_translucent", () -> {
      RenderSystem.enableBlend();
      RenderSystem.blendFuncSeparate(770, 771, 1, 771);
   }, () -> {
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
   });
   private static final Transparency ADDITIVE = new Transparency("wifi_additive", () -> {
      RenderSystem.enableBlend();
      RenderSystem.blendFunc(770, 1);
   }, () -> {
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
   });
   private static final DepthTest LEQUAL = new DepthTest("<=", 515);
   private static final DepthTest ALWAYS = new DepthTest("always", 519);
   private static final WriteMaskState COLOR_ONLY = new WriteMaskState(true, false);
   private static final WriteMaskState COLOR_DEPTH = new WriteMaskState(true, true);
   private static final Cull NO_CULL = new Cull(false);
   private static final WorldPipelines.Kind FX = new WorldPipelines.Kind("fx", "fx", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind FX_COLOR = new WorldPipelines.Kind("fx_color", "fx_color", VertexFormats.POSITION_COLOR, "pc", ShaderProgramKeys.field_53876);
   private static final WorldPipelines.Kind RIBBON = new WorldPipelines.Kind("ribbon", "ribbon", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind RAIN = new WorldPipelines.Kind("rain", "rain", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind SKY = new WorldPipelines.Kind("sky", "sky", VertexFormats.POSITION_TEXTURE_COLOR_NORMAL, "ptcn", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind SDF = new WorldPipelines.Kind("sdf_world", "sdf_world", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind LYRICS = new WorldPipelines.Kind(
      "lyrics_world", "lyrics_world", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880
   );
   private static final WorldPipelines.Kind SDF_PLAIN = new WorldPipelines.Kind("sdf_world", "sdf_plain", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind SDF_SOFT = new WorldPipelines.Kind("sdf_world", "sdf_soft", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880);
   private static final WorldPipelines.Kind LYRICS_SHARP = new WorldPipelines.Kind(
      "lyrics_world", "lyrics_sharp", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880
   );
   private static final WorldPipelines.Kind LYRICS_FILL = new WorldPipelines.Kind(
      "lyrics_world", "lyrics_fill", VertexFormats.POSITION_TEXTURE_COLOR, "ptc", ShaderProgramKeys.field_53880
   );
   public static final RenderLayer FX_ADD_LAYER = layer("fx_add", FX, FX_TEXTURE, ADDITIVE, LEQUAL, COLOR_ONLY, false);
   public static final RenderLayer FX_ALPHA_LAYER = layer("fx_alpha", FX, FX_TEXTURE, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer FX_ADD_XRAY_LAYER = layer("fx_add_xray", FX, FX_TEXTURE, ADDITIVE, ALWAYS, COLOR_ONLY, false);
   public static final RenderLayer FX_ALPHA_XRAY_LAYER = layer("fx_alpha_xray", FX, FX_TEXTURE, TRANSLUCENT, ALWAYS, COLOR_ONLY, true);
   public static final RenderLayer SQUARE_LAYER = layer("square_add", FX, SQUARE_TEXTURE, ADDITIVE, LEQUAL, COLOR_ONLY, false);
   public static final RenderLayer SQUARE_XRAY_LAYER = layer("square_add_xray", FX, SQUARE_TEXTURE, ADDITIVE, ALWAYS, COLOR_ONLY, false);
   public static final RenderLayer VOXEL_LAYER = layer("voxel", FX_COLOR, null, TRANSLUCENT, LEQUAL, COLOR_DEPTH, false);
   public static final RenderLayer COLOR_ADD_LAYER = layer("color_add", FX_COLOR, null, ADDITIVE, LEQUAL, COLOR_ONLY, false);
   public static final RenderLayer COLOR_ALPHA_LAYER = layer("color_alpha", FX_COLOR, null, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer RIBBON_LAYER = layer("ribbon", RIBBON, null, ADDITIVE, LEQUAL, COLOR_ONLY, false);
   public static final RenderLayer RAIN_LAYER = layer("rain", RAIN, null, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer SKY_LAYER = layer("sky", SKY, NOISE_TEXTURE, TRANSLUCENT, LEQUAL, COLOR_ONLY, false);
   public static final RenderLayer SKY_ADD_LAYER = layer("sky_add", SKY, NOISE_TEXTURE, ADDITIVE, LEQUAL, COLOR_ONLY, false);
   private static final Map<Integer, RenderLayer> SKY_PRESET_LAYERS = new HashMap();
   public static final RenderLayer SDF_TEXT_LAYER = layer("sdf_text", SDF, FONT_TEXTURE, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer PILL_XRAY_LAYER = layer("pill_xray", SDF_PLAIN, PILL_TEXTURE, TRANSLUCENT, ALWAYS, COLOR_ONLY, true);
   public static final RenderLayer PILL_SOFT_XRAY_LAYER = layer("pill_soft_xray", SDF_SOFT, PILL_TEXTURE, TRANSLUCENT, ALWAYS, COLOR_ONLY, true);
   public static final RenderLayer PILL_LAYER = layer("pill", SDF_PLAIN, PILL_TEXTURE, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer PILL_GLOW_LAYER = layer("pill_glow", SDF_SOFT, PILL_TEXTURE, ADDITIVE, LEQUAL, COLOR_ONLY, false);
   public static final RenderLayer PILL_SOFT_LAYER = layer("pill_soft", SDF_SOFT, PILL_TEXTURE, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer LYRICS_TEXT_LAYER = layer("lyrics_text", LYRICS, FONT_TEXTURE, TRANSLUCENT, LEQUAL, COLOR_ONLY, true);
   public static final RenderLayer LYRICS_TEXT_XRAY_LAYER = layer("lyrics_text_xray", LYRICS, FONT_TEXTURE, TRANSLUCENT, ALWAYS, COLOR_ONLY, true);
   private static final Map<String, RenderLayer> LYRICS_LAYERS = new HashMap();
   public static final RenderLayer TEXT_BACKGROUND_NO_DEPTH_LAYER = RenderLayer.of(
      "wifi_text_background_no_depth",
      VertexFormats.POSITION_COLOR_LIGHT,
      DrawMode.field_27382,
      1536,
      false,
      true,
      MultiPhaseParameters.builder()
         .program(RenderPhase.TEXT_BACKGROUND_PROGRAM)
         .texture(RenderPhase.NO_TEXTURE)
         .transparency(RenderPhase.TRANSLUCENT_TRANSPARENCY)
         .lightmap(RenderPhase.ENABLE_LIGHTMAP)
         .writeMaskState(RenderPhase.COLOR_MASK)
         .build(false)
   );
   private static final Map<Identifier, RenderLayer> SDF_LAYERS = new HashMap();
   private static final Map<Identifier, RenderLayer> SDF_PLAIN_LAYERS = new HashMap();
   private static final Map<Identifier, RenderLayer> SKIN_LAYERS = new HashMap();
   private static final Map<Identifier, RenderLayer> PANEL_XRAY_SDF = new HashMap();
   private static final Map<Identifier, RenderLayer> PANEL_XRAY_TEXTURE = new HashMap();

   private WorldPipelines() {
   }

   private static net.minecraft.client.render.RenderPhase.ShaderProgram program(WorldPipelines.Kind k) {
      return new WorldPipelines.Program(k);
   }

   private static RenderLayer layer(
      String name, WorldPipelines.Kind k, Identifier texture, Transparency blend, DepthTest depth, WriteMaskState write, boolean translucent
   ) {
      return layer(name, k, texture, blend, depth, write, translucent, true);
   }

   private static RenderLayer layer(
      String name, WorldPipelines.Kind k, Identifier texture, Transparency blend, DepthTest depth, WriteMaskState write, boolean translucent, boolean blur
   ) {
      Builder b = MultiPhaseParameters.builder().program(program(k)).transparency(blend).depthTest(depth).writeMaskState(write).cull(NO_CULL);
      if (texture != null) {
         b.texture(new Texture(texture, blur ? TriState.field_52394 : TriState.field_52395, false));
      }

      return RenderLayer.of("wifi_" + name, k.format(), DrawMode.field_27382, 1536, false, translucent, b.build(false));
   }

   public static RenderLayer skyLayer(int preset, boolean additive) {
      if (preset < 0) {
         return additive ? SKY_ADD_LAYER : SKY_LAYER;
      }

      int key = additive ? -1 - preset : preset;
      RenderLayer layer = (RenderLayer)SKY_PRESET_LAYERS.get(key);
      if (layer == null) {
         WorldPipelines.Kind k = new WorldPipelines.Kind(SKY.vertex(), SKY.fragment(), SKY.format(), SKY.formatName(), SKY.fallback(), "SKY_PRESET " + preset);
         layer = layer((additive ? "sky_add_" : "sky_") + preset, k, NOISE_TEXTURE, additive ? ADDITIVE : TRANSLUCENT, LEQUAL, COLOR_ONLY, false);
         SKY_PRESET_LAYERS.put(key, layer);
      }

      return layer;
   }

   public static RenderLayer lyricsLayer(Identifier fontTexture, boolean xray) {
      return lyricsLayer(fontTexture, xray, false);
   }

   public static RenderLayer lyricsLayer(Identifier fontTexture, boolean xray, boolean sharp) {
      if (!sharp && FONT_TEXTURE.equals(fontTexture)) {
         return xray ? LYRICS_TEXT_XRAY_LAYER : LYRICS_TEXT_LAYER;
      }

      String name = (sharp ? "lyrics_sharp_" : "lyrics_text_") + (xray ? "xray_" : "") + fontTexture.getPath().replace('/', '_').replace('.', '_');
      WorldPipelines.Kind kind = sharp ? LYRICS_SHARP : LYRICS;
      return (RenderLayer)LYRICS_LAYERS.computeIfAbsent(name, n -> layer(n, kind, fontTexture, TRANSLUCENT, xray ? ALWAYS : LEQUAL, COLOR_ONLY, true));
   }

   public static RenderLayer lyricsFillLayer(Identifier fontTexture) {
      String name = "lyrics_fill_" + fontTexture.getPath().replace('/', '_').replace('.', '_');
      return (RenderLayer)LYRICS_LAYERS.computeIfAbsent(name, n -> layer(n, LYRICS_FILL, fontTexture, TRANSLUCENT, LEQUAL, COLOR_ONLY, true));
   }

   public static RenderLayer sdfPlainLayer(Identifier atlas, boolean throughWalls) {
      return !throughWalls
         ? sdfPlainLayer(atlas)
         : (RenderLayer)PANEL_XRAY_SDF.computeIfAbsent(
            atlas, t -> layer("sdfp_xray_" + t.toString().replace(':', '_'), SDF_PLAIN, t, TRANSLUCENT, ALWAYS, COLOR_ONLY, true)
         );
   }

   public static RenderLayer skinLayer(Identifier texture, boolean throughWalls) {
      return !throughWalls
         ? skinLayer(texture)
         : (RenderLayer)PANEL_XRAY_TEXTURE.computeIfAbsent(
            texture, t -> layer("tex_xray_" + t.toString().replace(':', '_'), FX, t, TRANSLUCENT, ALWAYS, COLOR_ONLY, false)
         );
   }

   public static RenderLayer sdfPlainLayer(Identifier atlas) {
      return (RenderLayer)SDF_PLAIN_LAYERS.computeIfAbsent(
         atlas, t -> layer("sdfp_" + t.getPath().replace('/', '_').replace('.', '_'), SDF_PLAIN, t, TRANSLUCENT, LEQUAL, COLOR_ONLY, true)
      );
   }

   public static RenderLayer skinLayer(Identifier texture) {
      return (RenderLayer)SKIN_LAYERS.computeIfAbsent(
         texture,
         t -> layer("tex_" + t.getNamespace() + "_" + t.getPath().replace('/', '_').replace('.', '_'), FX, t, TRANSLUCENT, LEQUAL, COLOR_ONLY, true, false)
      );
   }

   public static RenderLayer sdfLayer(Identifier atlas) {
      return FONT_TEXTURE.equals(atlas)
         ? SDF_TEXT_LAYER
         : (RenderLayer)SDF_LAYERS.computeIfAbsent(
            atlas, t -> layer("sdf_" + t.getPath().replace('/', '_').replace('.', '_'), SDF, t, TRANSLUCENT, LEQUAL, COLOR_ONLY, true)
         );
   }

   static {
      WifiVisualsClient.LOGGER.debug("MoveVisuals world layers ready");
   }

   @Environment(EnvType.CLIENT)
   private record Kind(String vertex, String fragment, VertexFormat format, String formatName, ShaderProgramKey fallback, String define) {
      Kind(String vertex, String fragment, VertexFormat format, String formatName, ShaderProgramKey fallback) {
         this(vertex, fragment, format, formatName, fallback, "");
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Program extends net.minecraft.client.render.RenderPhase.ShaderProgram {
      private final WorldPipelines.Kind kind;

      Program(WorldPipelines.Kind kind) {
         this.kind = kind;
      }

      public void startDrawing() {
         net.minecraft.client.gl.ShaderProgram p = WifiShaders.get(this.kind.vertex(), this.kind.fragment(), this.kind.format(), this.kind.formatName(), this.kind.define());
         if (p != null) {
            RenderSystem.setShader(p);
         } else {
            RenderSystem.setShader(this.kind.fallback());
         }
      }

      public String toString() {
         return "wifi_shader[" + this.kind.vertex() + "/" + this.kind.fragment() + (this.kind.define().isEmpty() ? "" : " " + this.kind.define()) + "]";
      }
   }
}
