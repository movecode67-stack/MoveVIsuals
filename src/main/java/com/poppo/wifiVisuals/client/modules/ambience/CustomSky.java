package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.StillPreview;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.SkyState;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.block.enums.CameraSubmersionType;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public class CustomSky extends Module implements StillPreview {
   public final ModeSetting preset = this.add(
      new ModeSetting(
         "preset",
         "black_hole",
         "cosmos",
         "aurora_night",
         "sunset",
         "dream",
         "deep_night",
         "black_hole",
         "nebula",
         "galaxy",
         "meteor_shower",
         "wormhole",
         "golden_clouds",
         "storm",
         "eclipse",
         "synthwave",
         "inferno",
         "golden_energy",
         "milky_way",
         "gas_giant",
         "starry_night",
         "rainbow",
         "blood_moon",
         "comet",
         "sakura",
         "neon_galaxy",
         "twin_suns",
         "underwater",
         "code_rain",
         "pixel_sky",
         "supernova",
         "void_rift",
         "frozen_night",
         "tropical_day",
         "toxic",
         "ender_void",
         "azure_meadow",
         "honey_stratus",
         "frost_halo",
         "opal_twilight",
         "plasma_storm",
         "hyperspace",
         "magma",
         "crystal_cave",
         "glowing_jellyfish",
         "emerald_cyclone",
         "soul_fire",
         "solar_flare",
         "sky_lanterns",
         "energy_shield"
      ) {
         @Override
         protected String sanitize(String v) {
            return super.sanitize("copper_squall".equals(v) ? "storm" : v);
         }
      }
   );
   public final NumberSetting brightness = this.add(new NumberSetting("brightness", 1.0, 0.3, 1.6, 0.05));
   public final ColorSetting tint = this.add(new ColorSetting("tint", -1));
   public final NumberSetting darkness = this.add(new NumberSetting("darkness", 0.0, 0.0, 0.95, 0.05));
   public final NumberSetting fogMatch = this.add(new NumberSetting("fog_match", 0.8, 0.0, 1.0, 0.05));
   private static final int[][] LOOK = new int[][]{
      {-138, 28},
      {0, 30},
      {-36, 46},
      {108, 22},
      {12, 38},
      {-150, 16},
      {-120, 38},
      {156, 22},
      {-156, 40},
      {156, 34},
      {-72, 16},
      {-36, 26},
      {-163, 38},
      {-180, 14},
      {36, 14},
      {178, 54},
      {-150, 22},
      {164, 24},
      {40, 44},
      {-175, 24},
      {-156, 22},
      {150, 28},
      {24, 50},
      {40, 18},
      {164, 12},
      {-60, 56},
      {84, 20},
      {108, 40},
      {-156, 22},
      {-156, 14},
      {-180, 26},
      {108, 38},
      {-144, 18},
      {-180, 60},
      {-180, 50},
      {40, 16},
      {-28, 36},
      {42, 30},
      {-48, 30},
      {24, 30},
      {-120, 14},
      {96, 56},
      {168, 36},
      {48, 30},
      {84, 14},
      {12, 30},
      {-168, 18},
      {120, 14}
   };
   public static final int OVERLAY_AURORA = 99;
   private static final Map<Integer, WorldDraw.Batch> WORLD_BATCHES = new HashMap();
   private static float[] params;

   private static WorldDraw.Batch worldBatch(int preset, boolean additive) {
      return (WorldDraw.Batch)WORLD_BATCHES.computeIfAbsent(
         additive ? -1 - preset : preset, k -> new WorldDraw.Batch(WorldPipelines.skyLayer(preset, additive), 16384)
      );
   }

   public CustomSky() {
      super("custom_sky", Category.AMBIENCE, "planet");
   }

   @Override
   public String suffix() {
      return this.preset.modeName(this.preset.get());
   }

   public float blend() {
      return 1.0F;
   }

   private static CustomSky instance() {
      return Wifi.modules() == null ? null : Wifi.modules().get(CustomSky.class);
   }

   private static boolean active() {
      CustomSky sky = instance();
      return sky != null && sky.isEnabled() && SkyState.overworldSky;
   }

   public static boolean renderSky() {
      return active();
   }

   public static void renderPass() {
      CustomSky sky = instance();
      if (sky != null && sky.isEnabled() && SkyState.overworldSky) {
         int preset = sky.preset.index();
         drawDome(worldBatch(preset, false), sky.skyParam(), sky.skyColor(SkyState.rain()));
      }
   }

   public float[] tintRgb() {
      int c = this.tint.color();
      float a = Colors.alpha(c) / 255.0F;
      return new float[]{1.0F + (Colors.red(c) / 255.0F - 1.0F) * a, 1.0F + (Colors.green(c) / 255.0F - 1.0F) * a, 1.0F + (Colors.blue(c) / 255.0F - 1.0F) * a};
   }

   public float light() {
      return Math.max(0.0F, Math.min(1.6F, this.brightness.f() * (1.0F - this.darkness.f())));
   }

   private int skyColor(float rain) {
      float[] t = this.tintRgb();
      return Colors.argb(Math.max(0.0F, Math.min(1.0F, rain)), t[0], t[1], t[2]);
   }

   private float skyParam() {
      return this.preset.index() + 0.25F + this.light() * 0.25F;
   }

   @Override
   public Play preview() {
      int[] look = LOOK[this.preset.index()];
      return new Plays.Over(Plays.sky(this, look[0], look[1])) {
         @Override
         public void sky(Stage s) {
            CustomSky.drawDome(CustomSky.worldBatch(CustomSky.this.preset.index(), false), CustomSky.this.skyParam(), CustomSky.this.skyColor(0.0F));
         }
      };
   }

   @Override
   public boolean hasStill(ModeSetting setting, String mode) {
      return setting == this.preset && SkyPictures.has(mode);
   }

   @Override
   public void drawStill(DrawContext ctx, ModeSetting setting, String mode, float x, float y, float w, float h, float alpha) {
      SkyPictures.draw(ctx, mode, this.look(), x, y, w, h, alpha);
   }

   @Override
   public void releaseStills() {
      SkyPictures.release();
   }

   public float[] horizonColor() {
      return switch ((String)this.preset.get()) {
         case "black_hole" -> new float[]{0.05F, 0.04F, 0.06F};
         case "nebula" -> new float[]{0.12F, 0.05F, 0.16F};
         case "galaxy", "cosmos" -> new float[]{0.05F, 0.05F, 0.11F};
         case "aurora_night" -> new float[]{0.03F, 0.07F, 0.1F};
         case "sunset" -> new float[]{0.95F, 0.58F, 0.4F};
         case "dream" -> new float[]{0.92F, 0.78F, 0.9F};
         case "meteor_shower" -> new float[]{0.06F, 0.08F, 0.14F};
         case "wormhole" -> new float[]{0.06F, 0.04F, 0.12F};
         case "golden_clouds" -> new float[]{0.98F, 0.64F, 0.48F};
         case "storm" -> new float[]{0.14F, 0.15F, 0.18F};
         case "eclipse" -> new float[]{0.06F, 0.06F, 0.1F};
         case "synthwave" -> new float[]{0.92F, 0.36F, 0.5F};
         case "inferno" -> new float[]{0.85F, 0.22F, 0.04F};
         case "golden_energy" -> new float[]{0.42F, 0.26F, 0.06F};
         case "milky_way" -> new float[]{0.03F, 0.04F, 0.07F};
         case "gas_giant" -> new float[]{0.05F, 0.05F, 0.1F};
         case "starry_night" -> new float[]{0.08F, 0.14F, 0.32F};
         case "rainbow" -> new float[]{0.74F, 0.85F, 0.95F};
         case "blood_moon" -> new float[]{0.2F, 0.03F, 0.03F};
         case "comet" -> new float[]{0.2F, 0.17F, 0.28F};
         case "sakura" -> new float[]{1.0F, 0.82F, 0.86F};
         case "neon_galaxy" -> new float[]{0.12F, 0.05F, 0.2F};
         case "twin_suns" -> new float[]{0.95F, 0.6F, 0.36F};
         case "underwater" -> new float[]{0.02F, 0.2F, 0.27F};
         case "code_rain" -> new float[]{0.0F, 0.06F, 0.02F};
         case "pixel_sky" -> new float[]{0.62F, 0.76F, 0.98F};
         case "supernova" -> new float[]{0.06F, 0.05F, 0.12F};
         case "void_rift" -> new float[]{0.05F, 0.02F, 0.08F};
         case "frozen_night" -> new float[]{0.2F, 0.28F, 0.42F};
         case "tropical_day" -> new float[]{0.7F, 0.88F, 0.98F};
         case "toxic" -> new float[]{0.4F, 0.52F, 0.07F};
         case "ender_void" -> new float[]{0.06F, 0.02F, 0.09F};
         case "azure_meadow" -> new float[]{0.69F, 0.85F, 0.96F};
         case "honey_stratus" -> new float[]{0.92F, 0.66F, 0.4F};
         case "frost_halo" -> new float[]{0.78F, 0.84F, 0.94F};
         case "opal_twilight" -> new float[]{0.36F, 0.65F, 0.68F};
         case "plasma_storm" -> new float[]{0.22F, 0.1F, 0.42F};
         case "hyperspace" -> new float[]{0.1F, 0.2F, 0.5F};
         case "magma" -> new float[]{0.7F, 0.32F, 0.08F};
         case "crystal_cave" -> new float[]{0.17F, 0.09F, 0.28F};
         case "glowing_jellyfish" -> new float[]{0.03F, 0.07F, 0.22F};
         case "emerald_cyclone" -> new float[]{0.04F, 0.32F, 0.23F};
         case "soul_fire" -> new float[]{0.06F, 0.5F, 0.82F};
         case "solar_flare" -> new float[]{0.42F, 0.13F, 0.04F};
         case "sky_lanterns" -> new float[]{0.45F, 0.13F, 0.24F};
         case "energy_shield" -> new float[]{0.1F, 0.1F, 0.3F};
         default -> new float[]{0.03F, 0.04F, 0.08F};
      };
   }

   public float[] reflectionColor() {
      return this.tinted(this.horizonColor());
   }

   public float[] tinted(float[] col) {
      float[] c = (float[])col.clone();
      this.look().apply(c);
      return c;
   }

   CustomSky.Look look() {
      float[] t = this.tintRgb();
      float v = Math.max(t[0], Math.max(t[1], t[2]));
      return v <= 0.0F
         ? new CustomSky.Look(0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
         : new CustomSky.Look(t[0] / v, t[1] / v, t[2] / v, 1.0F - Math.min(t[0], Math.min(t[1], t[2])) / v, this.light() * v);
   }

   private static float lum(float r, float g, float b) {
      return r * 0.299F + g * 0.587F + b * 0.114F;
   }

   public static void tintVanillaFog(Vector4f fog, Camera camera) {
      CustomSky sky = instance();
      if (sky != null && sky.isEnabled() && SkyState.overworldSky && fog != null && camera != null) {
         if (camera.getSubmersionType() == CameraSubmersionType.field_27888) {
            float k = sky.fogMatch.f();
            if (!(k <= 0.0F)) {
               float[] h = sky.reflectionColor();
               fog.x = fog.x + (h[0] - fog.x) * k;
               fog.y = fog.y + (h[1] - fog.y) * k;
               fog.z = fog.z + (h[2] - fog.z) * k;
            }
         }
      }
   }

   public static boolean replacesVanilla() {
      return active();
   }

   public static boolean hidesStars() {
      return active();
   }

   public static boolean hidesSun() {
      return active();
   }

   public static void drawOverlay(int presetId, int color) {
      drawDome(worldBatch(presetId, true), presetId, color);
   }

   public static void drawOverlay(int presetId, int color, float p0, float p1, float p2) {
      params = new float[]{p0, p1, p2};

      try {
         drawOverlay(presetId, color);
      } finally {
         params = null;
      }
   }

   private static void drawDome(WorldDraw.Batch b, float param, int color) {
      MinecraftClient mc = MinecraftClient.getInstance();
      float time = Frame.timeF();
      long tod = mc.world != null ? mc.world.getTimeOfDay() : 6000L;
      double ang = tod % 24000L / 24000.0 * Math.PI * 2.0;
      float sx = (float)Math.cos(ang);
      float sy = (float)Math.sin(ang);
      float sz = 0.15F;
      float len = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      sx /= len;
      sy /= len;
      sz /= len;
      if (params != null) {
         sx = params[0];
         sy = params[1];
         sz = params[2];
      }

      VertexConsumer vc = b.begin();
      float r = 16.0F;
      int n = 6;
      float[][] faces = new float[][]{
         {1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F, 0.0F, 1.0F, 0.0F},
         {-1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 0.0F},
         {0.0F, 1.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0F},
         {0.0F, -1.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F},
         {0.0F, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F},
         {0.0F, 0.0F, -1.0F, -1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F}
      };

      for (float[] f : faces) {
         for (int i = 0; i < n; i++) {
            for (int j = 0; j < n; j++) {
               float a0 = -1.0F + 2.0F * i / n;
               float a1 = -1.0F + 2.0F * (i + 1) / n;
               float b0 = -1.0F + 2.0F * j / n;
               float b1 = -1.0F + 2.0F * (j + 1) / n;
               put(vc, f, a0, b0, r, param, time, color, sx, sy, sz);
               put(vc, f, a0, b1, r, param, time, color, sx, sy, sz);
               put(vc, f, a1, b1, r, param, time, color, sx, sy, sz);
               put(vc, f, a1, b0, r, param, time, color, sx, sy, sz);
            }
         }
      }

      b.draw();
   }

   private static void put(VertexConsumer vc, float[] f, float a, float b, float r, float param, float time, int color, float sx, float sy, float sz) {
      float x = (f[0] + f[3] * a + f[6] * b) * r;
      float y = (f[1] + f[4] * a + f[7] * b) * r;
      float z = (f[2] + f[5] * a + f[8] * b) * r;
      vc.vertex(x, y, z).texture(param, time).color(color).normal(sx, sy, sz);
   }

   @Environment(EnvType.CLIENT)
   record Look(float hr, float hg, float hb, float sat, float light) {
      boolean plain() {
         return this.sat <= 0.002F && Math.abs(this.light - 1.0F) < 0.002F;
      }

      void apply(float[] c) {
         float r = c[0];
         float g = c[1];
         float b = c[2];
         if (this.sat > 0.002F) {
            float l = CustomSky.lum(r, g, b);
            float k = l - CustomSky.lum(this.hr, this.hg, this.hb);
            float cr = this.hr + k;
            float cg = this.hg + k;
            float cb = this.hb + k;
            float lo = Math.min(cr, Math.min(cg, cb));
            float hi = Math.max(cr, Math.max(cg, cb));
            if (lo < 0.0F) {
               float f = l / (l - lo);
               cr = l + (cr - l) * f;
               cg = l + (cg - l) * f;
               cb = l + (cb - l) * f;
            }

            if (hi > 1.0F) {
               float f = l >= 1.0F ? 0.0F : (1.0F - l) / (hi - l);
               cr = l + (cr - l) * f;
               cg = l + (cg - l) * f;
               cb = l + (cb - l) * f;
            }

            r += (cr - r) * this.sat;
            g += (cg - g) * this.sat;
            b += (cb - b) * this.sat;
         }

         c[0] = r * this.light;
         c[1] = g * this.light;
         c[2] = b * this.light;
      }
   }
}
