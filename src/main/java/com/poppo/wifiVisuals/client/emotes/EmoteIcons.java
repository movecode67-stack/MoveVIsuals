package com.poppo.wifiVisuals.client.emotes;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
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
public final class EmoteIcons {
   private static final Map<String, Identifier> READY = new HashMap();

   private EmoteIcons() {
   }

   private static Identifier texture(String id, boolean small) {
      String name = "ikona_" + id + (small ? "_mala" : "");
      if (READY.containsKey(name)) {
         return (Identifier)READY.get(name);
      }

      Identifier out = null;

      try {
         InputStream in = EmoteIcons.class.getResourceAsStream("/assets/move-visuals/textures/emotki/" + name + ".png");

         try {
            if (in == null) {
               throw new IOException("Missing icon");
            }

            out = WifiVisualsClient.id("emotki/" + name);
            Mc.registerLinearTexture(out, NativeImage.read(in), "MoveVisuals emote");
         } catch (Throwable var8) {
            if (in != null) {
               try {
                  in.close();
               } catch (Throwable var7) {
                  var8.addSuppressed(var7);
               }
            }

            throw var8;
         }

         if (in != null) {
            in.close();
         }
      } catch (IOException | RuntimeException e) {
         WifiVisualsClient.LOGGER.error("Could not load the emote icon {}", id, e);
      }

      READY.put(name, out);
      return out;
   }

   public static void draw(DrawContext ctx, String id, float cx, float cy, float size, int argb) {
      double pixels = size * MinecraftClient.getInstance().getWindow().getScaleFactor();
      Identifier t = texture(id, pixels < 150.0);
      if (t != null && argb >>> 24 != 0) {
         Ui.push(ctx);
         Ui.translate(ctx, cx, cy);
         Gui.scale(ctx, size / 128.0F, size / 128.0F);
         Gui.texture(ctx, t, -64, -64, 128, 128, argb);
         Ui.pop(ctx);
      }
   }
}
