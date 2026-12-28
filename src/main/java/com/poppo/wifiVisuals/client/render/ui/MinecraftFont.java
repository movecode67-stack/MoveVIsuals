package com.poppo.wifiVisuals.client.render.ui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Mc;
import java.awt.Font;
import java.io.BufferedReader;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.resource.ResourceFactory;

@Environment(EnvType.CLIENT)
public final class MinecraftFont {
   private static final Identifier TEXTURE = WifiVisualsClient.id("dynamic/minecraft_font");
   private static final int ATLAS_W = 2048;
   private static final int ATLAS_H = 1024;
   private static SdfFont font;
   private static String builtFor;
   private static String building;
   private static boolean gaveUp;
   private static long nextPackCheck;
   private static volatile MinecraftFont.Built built;
   private static volatile boolean workerFailed;

   private MinecraftFont() {
   }

   public static SdfFont get() {
      try {
         long now = System.currentTimeMillis();
         if (now >= nextPackCheck) {
            nextPackCheck = now + 1500L;
            String packs = packs();
            if (!packs.equals(builtFor) && !packs.equals(building) && !gaveUp) {
               building = packs;
               workerFailed = false;
               start(packs);
            }
         }

         if (workerFailed) {
            workerFailed = false;
            building = null;
            if (font == null) {
               gaveUp = true;
            }
         }

         MinecraftFont.Built b = built;
         if (b != null) {
            built = null;
            font = upload(b);
            builtFor = b.packs();
            building = null;
         }
      } catch (Throwable t) {
         building = null;
         if (font == null) {
            gaveUp = true;
         }

         WifiVisualsClient.LOGGER.warn("The Minecraft font could not be prepared, another font is used instead", t);
      }

      return font;
   }

   public static boolean unavailable() {
      return gaveUp;
   }

   private static String packs() {
      return "vanilla";
   }

   private static void start(String packs) throws Exception {
      ResourceFactory rm = MinecraftClient.getInstance().getDefaultResourcePack().getFactory();
      List<Object> order = new ArrayList();
      Map<Integer, Float> spaces = new HashMap();
      readFont(rm, Identifier.ofVanilla("font/default.json"), order, spaces, 0);
      if (order.isEmpty()) {
         throw new IllegalStateException("the game's font has nothing this can draw");
      }

      if (!spaces.containsKey(32)) {
         spaces.put(32, 4.0F);
      }

      Thread worker = new Thread(() -> {
         try {
            List<PixelFontSdf.Source> sources = new ArrayList();

            for (Object o : order) {
               if (o instanceof PixelFontSdf.Sheet s) {
                  sources.add(s);
               } else if (o instanceof MinecraftFont.TtfSpec t) {
                  try {
                     Font f = Font.createFont(0, new ByteArrayInputStream(t.data()));
                     sources.add(new PixelFontSdf.Outline(f, t.size(), t.shiftX(), t.shiftY(), t.skip()));
                  } catch (Throwable e) {
                     WifiVisualsClient.LOGGER.warn("Skipping a TrueType font of the game", e);
                  }
               }
            }

            PixelFontSdf.Atlas atlas = PixelFontSdf.build(sources, 2048, 1024);
            Map<Integer, float[]> glyphs = new HashMap(atlas.glyphs);

            for (Entry<Integer, Float> e : spaces.entrySet()) {
               glyphs.putIfAbsent((Integer)e.getKey(), new float[]{(Float)e.getValue() / 10.0F});
            }

            NativeImage image = new NativeImage(atlas.width, atlas.height, false);

            for (int y = 0; y < atlas.height; y++) {
               for (int x = 0; x < atlas.width; x++) {
                  Mc.setArgb(image, x, y, (atlas.alpha[y * atlas.width + x] & 255) << 24 | 16777215);
               }
            }

            built = new MinecraftFont.Built(image, glyphs, packs);
         } catch (Throwable t) {
            workerFailed = true;
            WifiVisualsClient.LOGGER.warn("The Minecraft font could not be prepared, another font is used instead", t);
         }
      }, "move-visuals-minecraft-font");
      worker.setDaemon(true);
      worker.setPriority(1);
      worker.start();
   }

   private static void readFont(ResourceFactory rm, Identifier file, List<Object> order, Map<Integer, Float> spaces, int depth) {
      if (depth <= 6) {
         Optional<Resource> res = rm.getResource(file);
         if (!res.isEmpty()) {
            JsonObject root;
            try {
               BufferedReader reader = ((Resource)res.get()).getReader();

               try {
                  root = JsonParser.parseReader(reader).getAsJsonObject();
               } catch (Throwable var12) {
                  if (reader != null) {
                     try {
                        reader.close();
                     } catch (Throwable var10) {
                        var12.addSuppressed(var10);
                     }
                  }

                  throw var12;
               }

               if (reader != null) {
                  reader.close();
               }
            } catch (Exception e) {
               WifiVisualsClient.LOGGER.debug("Skipping font file {}", file, e);
               return;
            }

            if (root.has("providers")) {
               for (JsonElement el : root.getAsJsonArray("providers")) {
                  try {
                     provider(rm, el.getAsJsonObject(), order, spaces, depth);
                  } catch (Exception e) {
                     WifiVisualsClient.LOGGER.debug("Skipping a font provider in {}", file, e);
                  }
               }
            }
         }
      }
   }

   private static void provider(ResourceFactory rm, JsonObject p, List<Object> order, Map<Integer, Float> spaces, int depth) throws Exception {
      String type = p.has("type") ? p.get("type").getAsString() : "";
      if (type.startsWith("minecraft:")) {
         type = type.substring("minecraft:".length());
      }

      switch (type) {
         case "reference": {
            Identifier id = Identifier.of(p.get("id").getAsString());
            readFont(rm, Identifier.of(id.getNamespace(), "font/" + id.getPath() + ".json"), order, spaces, depth + 1);
            break;
         }
         case "space":
            for (Entry<String, JsonElement> e : p.getAsJsonObject("advances").entrySet()) {
               if (!((String)e.getKey()).isEmpty()) {
                  spaces.putIfAbsent(((String)e.getKey()).codePointAt(0), ((JsonElement)e.getValue()).getAsFloat());
               }
            }
            break;
         case "bitmap":
            PixelFontSdf.Sheet s = readSheet(rm, p);
            if (s != null) {
               order.add(s);
            }
            break;
         case "ttf": {
            Identifier id = Identifier.of(p.get("file").getAsString());
            Optional<Resource> res = rm.getResource(Identifier.of(id.getNamespace(), "font/" + id.getPath()));
            if (res.isEmpty()) {
               return;
            }

            InputStream in = ((Resource)res.get()).getInputStream();

            byte[] data;
            try {
               data = in.readAllBytes();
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

            float size = p.has("size") ? p.get("size").getAsFloat() : 11.0F;
            float sx = 0.0F;
            float sy = 0.0F;
            if (p.has("shift")) {
               JsonArray sh = p.getAsJsonArray("shift");
               sx = sh.get(0).getAsFloat();
               sy = sh.get(1).getAsFloat();
            }

            Set<Integer> skip = new HashSet();
            if (p.has("skip")) {
               JsonElement sk = p.get("skip");
               if (sk.isJsonArray()) {
                  for (JsonElement e : sk.getAsJsonArray()) {
                     e.getAsString().codePoints().forEach(skip::add);
                  }
               } else {
                  sk.getAsString().codePoints().forEach(skip::add);
               }
            }

            order.add(new MinecraftFont.TtfSpec(data, size, sx, sy, skip));
         }
      }
   }

   private static PixelFontSdf.Sheet readSheet(ResourceFactory rm, JsonObject p) throws Exception {
      Identifier id = Identifier.of(p.get("file").getAsString());
      Optional<Resource> res = rm.getResource(Identifier.of(id.getNamespace(), "textures/" + id.getPath()));
      if (res.isEmpty()) {
         return null;
      }

      JsonArray rows = p.getAsJsonArray("chars");
      int[][] chars = new int[rows.size()][];

      for (int r = 0; r < chars.length; r++) {
         chars[r] = rows.get(r).getAsString().codePoints().toArray();
      }

      float height = p.has("height") ? p.get("height").getAsFloat() : 8.0F;
      int ascent = p.has("ascent") ? p.get("ascent").getAsInt() : 7;
      InputStream in = ((Resource)res.get()).getInputStream();

      PixelFontSdf.Sheet var20;
      try {
         NativeImage img = NativeImage.read(in);

         try {
            int w = img.getWidth();
            int h = img.getHeight();
            boolean[] on = new boolean[w * h];

            for (int y = 0; y < h; y++) {
               for (int x = 0; x < w; x++) {
                  on[y * w + x] = Mc.argb(img, x, y) >>> 24 > 25;
               }
            }

            var20 = new PixelFontSdf.Sheet(w, h, on, chars, height, ascent);
         } catch (Throwable var17) {
            if (img != null) {
               try {
                  img.close();
               } catch (Throwable var16) {
                  var17.addSuppressed(var16);
               }
            }

            throw var17;
         }

         if (img != null) {
            img.close();
         }
      } catch (Throwable var18) {
         if (in != null) {
            try {
               in.close();
            } catch (Throwable var15) {
               var18.addSuppressed(var15);
            }
         }

         throw var18;
      }

      if (in != null) {
         in.close();
      }

      return var20;
   }

   private static SdfFont upload(MinecraftFont.Built b) {
      Mc.registerLinearTexture(TEXTURE, b.image(), "MoveVisuals minecraft font");
      Map<Integer, SdfFont.Glyph> glyphs = new HashMap();

      for (Entry<Integer, float[]> e : b.glyphs().entrySet()) {
         float[] g = (float[])e.getValue();
         glyphs.put(
            (Integer)e.getKey(),
            g.length < 9
               ? new SdfFont.Glyph(g[0], false, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F)
               : new SdfFont.Glyph(g[0], true, g[1], g[2], g[3], g[4], g[5], g[6], g[7], g[8])
         );
      }

      float pad = 0.15F;
      float[] hg = (float[])b.glyphs().get(72);
      float[] xg = (float[])b.glyphs().get(120);
      float cap = hg != null && hg.length >= 9 ? hg[2] - pad : 0.7F;
      float xh = xg != null && xg.length >= 9 ? xg[2] - pad : 0.5F;
      return SdfFont.runtime("minecraft", TEXTURE, Math.max(0.9F, cap + 0.2F), 0.2F, cap, xh, glyphs);
   }

   @Environment(EnvType.CLIENT)
   private record Built(NativeImage image, Map<Integer, float[]> glyphs, String packs) {
   }

   @Environment(EnvType.CLIENT)
   private record TtfSpec(byte[] data, float size, float shiftX, float shiftY, Set<Integer> skip) {
   }
}
