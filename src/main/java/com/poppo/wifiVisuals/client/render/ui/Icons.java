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
public final class Icons {
   private static final Identifier TEXTURE = WifiVisualsClient.id("textures/gui/icons.png");
   private static final Map<String, Integer> INDEX = new HashMap();
   private static int cell = 64;
   private static int spread = 8;
   private static int cols = 16;
   private static int w = 1024;
   private static int h = 512;
   private static boolean loaded;

   private Icons() {
   }

   private static void load() {
      if (!loaded) {
         loaded = true;

         try {
            InputStream in = Icons.class.getResourceAsStream("/assets/move-visuals/sdf/icons.json");

            label66: {
               try {
                  if (in == null) {
                     break label66;
                  }

                  JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                  cell = root.get("cell").getAsInt();
                  spread = root.get("spread").getAsInt();
                  cols = root.get("cols").getAsInt();
                  w = root.get("w").getAsInt();
                  h = root.get("h").getAsInt();

                  for (Entry<String, JsonElement> e : root.getAsJsonObject("icons").entrySet()) {
                     INDEX.put((String)e.getKey(), ((JsonElement)e.getValue()).getAsInt());
                  }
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

               return;
            }

            if (in != null) {
               in.close();
            }
         } catch (Exception ex) {
            WifiVisualsClient.LOGGER.error("Failed to load icon atlas", ex);
         }
      }
   }

   public static float[] uv(String name) {
      load();
      Integer i = (Integer)INDEX.get(name);
      if (i == null) {
         i = (Integer)INDEX.get("info");
      }

      if (i == null) {
         return null;
      }

      float ax = i % cols * cell;
      float ay = (float)(i / cols) * cell;
      return new float[]{ax / w, ay / h, (ax + cell) / w, (ay + cell) / h, (float)cell / (cell - 2 * spread)};
   }

   public static Identifier texture() {
      return TEXTURE;
   }
}
