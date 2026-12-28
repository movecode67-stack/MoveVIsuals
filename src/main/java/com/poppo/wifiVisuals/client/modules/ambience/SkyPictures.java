package com.poppo.wifiVisuals.client.modules.ambience;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
final class SkyPictures {
   private static final int W = 400;
   private static final int H = 225;
   private static final int PER_FRAME = 2;
   private static final Map<String, Identifier> READY = new HashMap();
   private static double frame = -1.0;
   private static int read;

   private SkyPictures() {
   }

   private static String path(String sky) {
      return "/assets/move-visuals/textures/gui/skies/" + sky + ".png";
   }

   static boolean has(String sky) {
      return !READY.containsKey(sky) || READY.get(sky) != null;
   }

   private static Identifier texture(String sky, CustomSky.Look look) {
      if (READY.containsKey(sky)) {
         return (Identifier)READY.get(sky);
      }

      if (frame != Frame.time()) {
         frame = Frame.time();
         read = 0;
      }

      if (read++ >= 2) {
         return null;
      }

      Identifier out = null;

      try {
         InputStream in = SkyPictures.class.getResourceAsStream(path(sky));

         try {
            if (in == null) {
               throw new IOException("Missing picture");
            }

            out = WifiVisualsClient.id("skies/" + sky);
            NativeImage image = NativeImage.read(in);
            if (!look.plain()) {
               recolour(image, look);
            }

            Mc.registerLinearTexture(out, image, "MoveVisuals sky");
         } catch (Throwable var7) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var6) {
                  var7.addSuppressed(var6);
               }
            }

            throw var7;
         }

         if (in != null) {
            in.close();
         }
      } catch (IOException | RuntimeException e) {
         out = null;
         WifiVisualsClient.LOGGER.warn("No picture of the sky {}", sky, e);
      }

      READY.put(sky, out);
      return out;
   }

   private static void recolour(NativeImage image, CustomSky.Look look) {
      float[] c = new float[3];

      for (int y = 0; y < image.getHeight(); y++) {
         for (int x = 0; x < image.getWidth(); x++) {
            int argb = Mc.argb(image, x, y);
            c[0] = (argb >> 16 & 0xFF) / 255.0F;
            c[1] = (argb >> 8 & 0xFF) / 255.0F;
            c[2] = (argb & 0xFF) / 255.0F;
            look.apply(c);
            Mc.setArgb(image, x, y, Colors.argb(1.0F, Math.min(1.0F, c[0]), Math.min(1.0F, c[1]), Math.min(1.0F, c[2])));
         }
      }
   }

   static void draw(DrawContext ctx, String sky, CustomSky.Look look, float x, float y, float w, float h, float alpha) {
      Identifier t = texture(sky, look);
      int argb = Colors.argb(alpha * Ui.alpha(), 1.0F, 1.0F, 1.0F);
      if (t != null && argb >>> 24 != 0) {
         Ui.push(ctx);
         Ui.translate(ctx, x, y);
         Gui.scale(ctx, w / 400.0F, h / 225.0F);
         Gui.texture(ctx, t, 0, 0, 400, 225, argb);
         Ui.pop(ctx);
      }
   }

   static void release() {
      for (Identifier id : READY.values()) {
         if (id != null) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(id);
         }
      }

      READY.clear();
   }
}
