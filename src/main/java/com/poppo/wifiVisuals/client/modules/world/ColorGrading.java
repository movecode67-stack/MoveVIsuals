package com.poppo.wifiVisuals.client.modules.world;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.setting.Setting;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class ColorGrading extends Module {
   private static final int W = -1;
   private static final String VIVID = "cg_vivid";
   private static final ColorGrading.Look[] LOOKS = new ColorGrading.Look[]{
      new ColorGrading.Look("cg_vivid", 1.5F, 0.0F, 0.3F, 1.1F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1, 0.0F, -1, -1, 0.0F, 1.0F),
      new ColorGrading.Look("cg_cinematic", 0.9F, -0.05F, -0.1F, 1.2F, 0.15F, 0.1F, 0.05F, 0.08F, 0.3F, -20368, 0.1F, -14712938, -20368, 0.3F, 0.0F),
      new ColorGrading.Look("cg_pvp", 1.25F, 0.3F, 0.35F, 1.08F, 0.45F, 0.65F, 0.5F, 0.0F, 0.0F, -1, 0.0F, -1, -1, 0.0F, 0.0F),
      new ColorGrading.Look("cg_bright", 1.15F, 0.6F, 0.2F, 1.0F, 0.2F, 0.2F, 0.85F, 0.05F, 0.0F, -1, 0.0F, -1, -1, 0.0F, 0.0F),
      new ColorGrading.Look("cg_warm", 1.2F, 0.1F, 0.2F, 1.05F, 0.1F, 0.1F, 0.15F, 0.45F, 0.15F, -20368, 0.12F, -1, -1, 0.0F, 0.0F),
      new ColorGrading.Look("cg_cold", 0.95F, 0.1F, 0.15F, 1.06F, 0.2F, 0.1F, 0.2F, -0.45F, 0.15F, -7354113, 0.15F, -1, -1, 0.0F, 0.0F)
   };
   private final List<ColorGrading.Look> mine = new ArrayList();
   private int nextMine = 1;
   private String applied = "custom";
   private final Setting<String> saved = (this.<Setting<String>>add(new Setting<String>("saved_presets", "") {
      @Override
      public JsonElement toJson() {
         JsonObject o = new JsonObject();
         o.addProperty("next", ColorGrading.this.nextMine);
         JsonArray list = new JsonArray();

         for (ColorGrading.Look l : ColorGrading.this.mine) {
            JsonObject e = new JsonObject();
            e.addProperty("id", l.id());
            e.add("v", l.toJson());
            list.add(e);
         }

         o.add("list", list);
         return o;
      }

      @Override
      public void fromJson(JsonElement element) {
         ColorGrading.this.mine.clear();
         ColorGrading.this.nextMine = 1;

         try {
            if (element != null && element.isJsonObject()) {
               JsonObject o = element.getAsJsonObject();
               if (o.has("next")) {
                  ColorGrading.this.nextMine = Math.max(1, o.get("next").getAsInt());
               }

               if (o.has("list")) {
                  for (JsonElement e : o.getAsJsonArray("list")) {
                     JsonObject eo = e.getAsJsonObject();
                     ColorGrading.Look l = ColorGrading.Look.fromJson(eo.get("id").getAsString(), eo.getAsJsonArray("v"));
                     if (l != null && l.id().startsWith("my_")) {
                        ColorGrading.this.mine.add(l);
                     }
                  }
               }
            }
         } catch (RuntimeException var7) {
         }

         ColorGrading.this.refreshModes();
      }

      @Override
      public void reset() {
      }
   })).visibleIf(() -> false);
   private static final String MINE = "my_";
   private final List<String> presetModes = new ArrayList(baseModes());
   public final ModeSetting preset = this.add(new ModeSetting("preset", "custom", this.presetModes) {
      public void set(String value) {
         super.set(value);
         ColorGrading.this.applied = this.get();
         ColorGrading.Look look = ColorGrading.this.look(this.get());
         if (look != null) {
            ColorGrading.this.apply(look);
         }
      }

      @Override
      public void fromJson(JsonElement element) {
         super.fromJson(element);
         ColorGrading.this.applied = this.get();
      }

      @Override
      public String modeName(String mode) {
         return mode != null && mode.startsWith("my_") ? ColorGrading.this.mineName(mode) : super.modeName(mode);
      }
   });
   public final NumberSetting saturation = this.add(percent("saturation", 1.3, 0.0, 2.5));
   public final NumberSetting vibrance = this.add(percent("vibrance", 0.25, -1.0, 1.0));
   public final NumberSetting contrast = this.add(percent("contrast", 1.05, 0.5, 1.6));
   public final NumberSetting brightness = this.add(percent("brightness", 0.25, -0.6, 1.5));
   public final NumberSetting tintStrength = this.add(percent("tint_strength", 0.0, 0.0, 1.0));
   public final ColorSetting tint = this.add(new ColorSetting("tint", -23460).section("wifi.section.tint"));
   public final ColorSetting shadowTint = this.add(new ColorSetting("shadow_tint", -14708824));
   public final ColorSetting highlightTint = this.add(new ColorSetting("highlight_tint", -23460));
   public final NumberSetting split = this.add(new NumberSetting("split", 0.0, 0.0, 1.0, 0.01));
   public final NumberSetting shadows = this.add(new NumberSetting("shadows", 0.2, 0.0, 1.0, 0.01).section("wifi.section.details"));
   public final NumberSetting clarity = this.add(new NumberSetting("clarity", 0.0, 0.0, 1.0, 0.01));
   public final NumberSetting sharpness = this.add(new NumberSetting("sharpness", 0.0, 0.0, 1.0, 0.01));
   public final NumberSetting warmth = this.add(new NumberSetting("warmth", 0.0, -1.0, 1.0, 0.01));
   public final NumberSetting vignette = this.add(new NumberSetting("vignette", 0.0, 0.0, 1.0, 0.01));
   public final NumberSetting strength = this.add(new NumberSetting("strength", 1.0, 0.0, 1.0, 0.01));
   private final NumberSetting daylightPalette = this.add(new NumberSetting("daylight_palette", 0.0, 0.0, 1.0, 0.01)).visibleIf(() -> false);
   public final BoolSetting savePreset = this.add((new BoolSetting("save_preset", false) {
      public void set(Boolean v) {
         if (Boolean.TRUE.equals(v)) {
            ColorGrading.this.saveCurrent();
         }

         super.set(false);
      }
   }).section("wifi.section.my_presets"));
   public final BoolSetting deletePreset = (this.add(new BoolSetting("delete_preset", false) {
      public void set(Boolean v) {
         if (Boolean.TRUE.equals(v)) {
            ColorGrading.this.deleteCurrent();
         }

         super.set(false);
      }
   })).visibleIf(() -> this.preset.get().startsWith("my_"));

   public ColorGrading() {
      super("color_grading", Category.WORLD, "palette");
   }

   public static int vividHudColor(int argb) {
      float r = (argb >> 16 & 0xFF) / 255.0F;
      float g = (argb >> 8 & 0xFF) / 255.0F;
      float b = (argb & 0xFF) / 255.0F;
      if (r == g && g == b) {
         return argb;
      }

      float red = clamp((r - 0.5F) * 1.1F + 0.5F);
      float green = clamp((g - 0.5F) * 1.1F + 0.5F);
      float blue = clamp((b - 0.5F) * 1.1F + 0.5F);
      float luma = red * 0.2126F + green * 0.7152F + blue * 0.0722F;
      float saturation = 1.5F * (Math.max(red, Math.max(green, blue)) - Math.min(red, Math.min(green, blue)));
      float gain = 1.5F * (1.0F + 0.36F * (1.0F - saturation));
      float foliage = smooth(0.025F, 0.18F, g - r) * smooth(0.06F, 0.26F, g - b) * smooth(0.22F, 0.43F, g);
      float sky = smooth(0.04F, 0.14F, b - r) * smooth(0.52F, 0.82F, b) * smooth(0.46F, 0.73F, g) * (1.0F - smooth(0.21F, 0.38F, b - g));
      float greenLift = 0.066F * (1.0F - 0.68F * smooth(0.68F, 0.81F, g));
      float redCut = 0.103F + 0.027F * (1.0F - smooth(0.64F, 0.69F, g));
      red = Math.max(0.0F, luma + (red - luma) * gain) - foliage * redCut - sky * 0.1F;
      green = Math.max(0.0F, luma + (green - luma) * gain) + foliage * greenLift - sky * 0.017F;
      blue = Math.max(0.0F, luma + (blue - luma) * gain) - foliage * 0.198F + sky * 0.016F;
      return argb & 0xFF000000 | Math.round(clamp(red) * 255.0F) << 16 | Math.round(clamp(green) * 255.0F) << 8 | Math.round(clamp(blue) * 255.0F);
   }

   private static float clamp(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static float smooth(float min, float max, float value) {
      float x = clamp((value - min) / (max - min));
      return x * x * (3.0F - 2.0F * x);
   }

   private static NumberSetting percent(String id, double value, double min, double max) {
      return new NumberSetting(id, value, min, max, 0.01) {
         @Override
         public String format() {
            return Math.round(this.d() * 100.0) + "%";
         }
      };
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   @Override
   public String suffix() {
      return this.preset.is("custom") ? Math.round(this.saturation.d() * 100.0) + "%" : this.preset.modeName(this.preset.get());
   }

   @Override
   public void onTick() {
      this.checkPreset();
   }

   private static List<String> baseModes() {
      List<String> l = new ArrayList();
      l.add("custom");

      for (ColorGrading.Look look : LOOKS) {
         l.add(look.id());
      }

      return l;
   }

   private void refreshModes() {
      this.presetModes.clear();
      this.presetModes.addAll(baseModes());

      for (ColorGrading.Look l : this.mine) {
         this.presetModes.add(l.id());
      }
   }

   private String mineName(String id) {
      try {
         return Lang.get("wifi.module.color_grading.my_preset", Integer.parseInt(id.substring("my_".length())));
      } catch (NumberFormatException e) {
         return id;
      }
   }

   private ColorGrading.Look look(String id) {
      if (id == null) {
         return null;
      }

      for (ColorGrading.Look l : LOOKS) {
         if (l.id().equals(id)) {
            return l;
         }
      }

      for (ColorGrading.Look l : this.mine) {
         if (l.id().equals(id)) {
            return l;
         }
      }

      return null;
   }

   private ColorGrading.Look fromSliders(String id) {
      return new ColorGrading.Look(
         id,
         this.saturation.f(),
         this.brightness.f(),
         this.vibrance.f(),
         this.contrast.f(),
         this.clarity.f(),
         this.sharpness.f(),
         this.shadows.f(),
         this.warmth.f(),
         this.vignette.f(),
         this.tint.color(0.0F),
         this.tintStrength.f(),
         this.shadowTint.color(0.0F),
         this.highlightTint.color(0.0F),
         this.split.f(),
         this.daylightPalette.f()
      );
   }

   public ColorGrading.Look current() {
      String p = this.preset.get();
      if (!p.equals(this.applied)) {
         ColorGrading.Look l = this.look(p);
         return l != null ? l : this.fromSliders("custom");
      } else {
         this.checkPreset();
         return this.fromSliders(this.preset.get());
      }
   }

   private void saveCurrent() {
      ColorGrading.Look l = this.fromSliders("my_" + this.nextMine++);
      this.mine.add(l);
      this.refreshModes();
      Wifi.markDirty();
      this.preset.set(l.id());
   }

   private void deleteCurrent() {
      String id = this.preset.get();
      if (id.startsWith("my_")) {
         this.mine.removeIf(l -> l.id().equals(id));
         this.refreshModes();
         Wifi.markDirty();
         this.preset.set("custom");
      }
   }

   private void apply(ColorGrading.Look l) {
      this.saturation.set((double)l.saturation());
      this.brightness.set((double)l.brightness());
      this.vibrance.set((double)l.vibrance());
      this.contrast.set((double)l.contrast());
      this.clarity.set((double)l.clarity());
      this.sharpness.set((double)l.sharpness());
      this.shadows.set((double)l.shadows());
      this.warmth.set((double)l.warmth());
      this.vignette.set((double)l.vignette());
      this.tintStrength.set((double)l.tintStrength());
      this.split.set((double)l.split());
      this.daylightPalette.set((double)l.daylightPalette());
      if (l.tintStrength() > 0.0F) {
         setColor(this.tint, l.tint());
      }

      if (l.split() > 0.0F) {
         setColor(this.shadowTint, l.shadowTint());
         setColor(this.highlightTint, l.highlightTint());
      }
   }

   private static void setColor(ColorSetting s, int argb) {
      s.setFollowTheme(false);
      s.set(argb);
   }

   public void checkPreset() {
      ColorGrading.Look l = this.look(this.preset.get());
      if (l != null && l.id().equals(this.applied)) {
         if ("cg_vivid".equals(l.id()) && this.daylightPalette.f() == 0.0F) {
            this.apply(l);
         } else if (!this.matches(l)) {
            this.preset.set("custom");
         }
      }
   }

   private boolean matches(ColorGrading.Look l) {
      return near(this.saturation, l.saturation())
         && near(this.brightness, l.brightness())
         && near(this.vibrance, l.vibrance())
         && near(this.contrast, l.contrast())
         && near(this.clarity, l.clarity())
         && near(this.sharpness, l.sharpness())
         && near(this.shadows, l.shadows())
         && near(this.warmth, l.warmth())
         && near(this.vignette, l.vignette())
         && near(this.tintStrength, l.tintStrength())
         && near(this.split, l.split())
         && near(this.daylightPalette, l.daylightPalette())
         && (l.tintStrength() <= 0.0F || sameColor(this.tint, l.tint()))
         && (l.split() <= 0.0F || sameColor(this.shadowTint, l.shadowTint()) && sameColor(this.highlightTint, l.highlightTint()));
   }

   private static boolean near(NumberSetting s, float v) {
      return Math.abs(s.f() - v) < 0.006F;
   }

   private static boolean sameColor(ColorSetting s, int argb) {
      return !s.followsTheme() && (s.get() | 0xFF000000) == (argb | 0xFF000000);
   }

   public static float[] rgb(ColorSetting s) {
      return rgb(s.color(0.0F));
   }

   public static float[] rgb(int c) {
      return new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F};
   }

   @Environment(EnvType.CLIENT)
   public record Look(
      String id,
      float saturation,
      float brightness,
      float vibrance,
      float contrast,
      float clarity,
      float sharpness,
      float shadows,
      float warmth,
      float vignette,
      int tint,
      float tintStrength,
      int shadowTint,
      int highlightTint,
      float split,
      float daylightPalette
   ) {
      ColorGrading.Look withId(String newId) {
         return new ColorGrading.Look(
            newId,
            this.saturation,
            this.brightness,
            this.vibrance,
            this.contrast,
            this.clarity,
            this.sharpness,
            this.shadows,
            this.warmth,
            this.vignette,
            this.tint,
            this.tintStrength,
            this.shadowTint,
            this.highlightTint,
            this.split,
            this.daylightPalette
         );
      }

      JsonArray toJson() {
         JsonArray a = new JsonArray();

         for (float f : new float[]{
            this.saturation,
            this.brightness,
            this.vibrance,
            this.contrast,
            this.clarity,
            this.sharpness,
            this.shadows,
            this.warmth,
            this.vignette,
            this.tintStrength,
            this.split
         }) {
            a.add(f);
         }

         a.add(this.tint);
         a.add(this.shadowTint);
         a.add(this.highlightTint);
         a.add(this.daylightPalette);
         return a;
      }

      static ColorGrading.Look fromJson(String id, JsonArray a) {
         if (a != null && a.size() >= 14) {
            float[] f = new float[11];

            for (int i = 0; i < 11; i++) {
               f[i] = a.get(i).getAsFloat();
            }

            return new ColorGrading.Look(
               id,
               f[0],
               f[1],
               f[2],
               f[3],
               f[4],
               f[5],
               f[6],
               f[7],
               f[8],
               a.get(11).getAsInt(),
               f[9],
               a.get(12).getAsInt(),
               a.get(13).getAsInt(),
               f[10],
               a.size() > 14 ? a.get(14).getAsFloat() : 0.0F
            );
         } else {
            return null;
         }
      }
   }
}
