package com.poppo.wifiVisuals.client.render.ui;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;

@Environment(EnvType.CLIENT)
public final class SdfFont {
   private final String name;
   private final Identifier texture;
   private boolean loaded;
   private float ascent = 0.97F;
   private float descent = 0.24F;
   private float cap = 0.73F;
   private float xHeight = 0.55F;
   private final SdfFont.Glyph[] low = new SdfFont.Glyph[9216];
   private final Map<Integer, SdfFont.Glyph> high = new HashMap();
   private final Map<Integer, Float> kerning = new HashMap();
   private SdfFont.Glyph fallback;

   public SdfFont(String name) {
      this.name = name;
      this.texture = WifiVisualsClient.id("textures/font/" + name + ".png");
   }

   private SdfFont(String name, Identifier texture) {
      this.name = name;
      this.texture = texture;
   }

   public static SdfFont runtime(String name, Identifier texture, float ascent, float descent, float cap, float xHeight, Map<Integer, SdfFont.Glyph> glyphs) {
      SdfFont f = new SdfFont(name, texture);
      f.loaded = true;
      f.ascent = ascent;
      f.descent = descent;
      f.cap = cap;
      f.xHeight = xHeight;

      for (Entry<Integer, SdfFont.Glyph> e : glyphs.entrySet()) {
         int cp = (Integer)e.getKey();
         if (cp >= 0 && cp < f.low.length) {
            f.low[cp] = (SdfFont.Glyph)e.getValue();
         } else {
            f.high.put(cp, (SdfFont.Glyph)e.getValue());
         }
      }

      f.fallback = f.low[63] != null ? f.low[63] : new SdfFont.Glyph(0.5F, false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
      return f;
   }

   public String name() {
      return this.name;
   }

   public Identifier texture() {
      return this.texture;
   }

   public boolean has(int cp) {
      this.ensureLoaded();
      return (cp >= 0 && cp < this.low.length ? this.low[cp] : (SdfFont.Glyph)this.high.get(cp)) != null;
   }

   private void ensureLoaded() {
      if (!this.loaded) {
         this.loaded = true;
         String path = "/assets/move-visuals/sdf/" + this.name + ".json";

         try {
            InputStream in = SdfFont.class.getResourceAsStream(path);

            try {
               if (in == null) {
                  throw new IllegalStateException("missing " + path);
               }

               JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
               int em = root.get("em").getAsInt();
               float aw = root.get("atlasW").getAsFloat();
               float ah = root.get("atlasH").getAsFloat();
               this.ascent = root.get("ascent").getAsFloat();
               this.descent = root.get("descent").getAsFloat();
               if (root.has("cap")) {
                  this.cap = root.get("cap").getAsFloat();
               }

               if (root.has("xh")) {
                  this.xHeight = root.get("xh").getAsFloat();
               }

               for (JsonElement e : root.getAsJsonArray("glyphs")) {
                  JsonObject g = e.getAsJsonObject();
                  int cp = g.get("cp").getAsInt();
                  float adv = g.get("adv").getAsFloat();
                  SdfFont.Glyph glyph;
                  if (g.has("ax")) {
                     float pw = g.get("pw").getAsFloat();
                     float ph = g.get("ph").getAsFloat();
                     float ax = g.get("ax").getAsFloat();
                     float ay = g.get("ay").getAsFloat();
                     glyph = new SdfFont.Glyph(
                        adv, true, g.get("pl").getAsFloat(), g.get("pt").getAsFloat(), pw, ph, ax / aw, ay / ah, (ax + pw * em) / aw, (ay + ph * em) / ah
                     );
                  } else {
                     glyph = new SdfFont.Glyph(adv, false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
                  }

                  if (cp < this.low.length) {
                     this.low[cp] = glyph;
                  } else {
                     this.high.put(cp, glyph);
                  }
               }

               JsonObject kern = root.getAsJsonObject("kerning");

               for (Entry<String, JsonElement> k : kern.entrySet()) {
                  String pair = (String)k.getKey();
                  if (pair.length() == 2) {
                     this.kerning.put(pair.charAt(0) << 16 | pair.charAt(1), ((JsonElement)k.getValue()).getAsFloat());
                  }
               }
            } catch (Throwable var19) {
               if (in != null) {
                  try {
                     in.close();
                  } catch (Throwable var18) {
                     var19.addSuppressed(var18);
                  }
               }

               throw var19;
            }

            if (in != null) {
               in.close();
            }
         } catch (Exception ex) {
            WifiVisualsClient.LOGGER.error("Failed to load font {}", this.name, ex);
         }

         this.fallback = this.glyph(63);
         if (this.fallback == null) {
            this.fallback = new SdfFont.Glyph(0.5F, false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
         }
      }
   }

   public SdfFont.Glyph glyph(int cp) {
      this.ensureLoaded();
      SdfFont.Glyph g = cp >= 0 && cp < this.low.length ? this.low[cp] : (SdfFont.Glyph)this.high.get(cp);
      return g != null ? g : this.fallback;
   }

   public float kern(char a, char b) {
      Float k = (Float)this.kerning.get(a << 16 | b);
      return k == null ? 0.0F : k;
   }

   public float width(String s, float size) {
      if (s != null && !s.isEmpty()) {
         this.ensureLoaded();
         float w = 0.0F;
         char prev = 0;

         for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (prev != 0) {
               w += this.kern(prev, c) * size;
            }

            w += this.glyph(c).adv() * size;
            prev = c;
         }

         return w;
      } else {
         return 0.0F;
      }
   }

   public float ascent() {
      this.ensureLoaded();
      return this.ascent;
   }

   public float descent() {
      this.ensureLoaded();
      return this.descent;
   }

   public float cap() {
      this.ensureLoaded();
      return this.cap;
   }

   public float xHeight() {
      this.ensureLoaded();
      return this.xHeight;
   }

   @Environment(EnvType.CLIENT)
   public record Glyph(float adv, boolean visible, float pl, float pt, float pw, float ph, float u0, float v0, float u1, float v1) {
   }
}
