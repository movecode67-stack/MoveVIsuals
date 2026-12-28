package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.io.IOException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ServerInfo;

@Environment(EnvType.CLIENT)
final class ProfileIcons {
   private static final int SIZE = 64;
   private static final Map<String, Identifier> LOADED = new HashMap();
   private static final Set<String> FAILED = new HashSet();

   private ProfileIcons() {
   }

   static Identifier texture(String key, byte[] png) {
      if (!key.isEmpty() && png != null) {
         Identifier known = (Identifier)LOADED.get(key);
         if (known == null && !FAILED.contains(key)) {
            NativeImage image = null;

            try {
               if (ServerInfo.validateFavicon(png) != null) {
                  image = NativeImage.read(png);
                  if (image.getWidth() == 64 && image.getHeight() == 64) {
                     Identifier id = WifiVisualsClient.id("dynamic/profile_icon_" + key);
                     Mc.registerLinearTexture(id, image, "Profile server icon");
                     LOADED.put(key, id);
                     return id;
                  }
               }
            } catch (IOException | RuntimeException e) {
               WifiVisualsClient.LOGGER.debug("Could not show a profile's server icon", e);
            }

            if (image != null) {
               image.close();
            }

            FAILED.add(key);
            return null;
         } else {
            return known;
         }
      } else {
         return null;
      }
   }

   static void draw(DrawContext ctx, Identifier texture, float x, float y, float size) {
      int alpha = Math.max(0, Math.min(255, Math.round(Ui.alpha() * 255.0F)));
      Ui.push(ctx);
      Ui.translate(ctx, x, y);
      Ui.scale(ctx, size / 64.0F, size / 64.0F);
      Gui.texture(ctx, texture, 0, 0, 64, 64, alpha << 24 | 16777215);
      Ui.pop(ctx);
   }

   static void keepOnly(Set<String> keys) {
      LOADED.entrySet().removeIf(entry -> {
         if (keys.contains(entry.getKey())) {
            return false;
         }

         MinecraftClient.getInstance().getTextureManager().destroyTexture((Identifier)entry.getValue());
         return true;
      });
      FAILED.retainAll(keys);
   }
}
