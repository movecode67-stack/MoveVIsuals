package com.poppo.wifiVisuals.client.hud;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.Wifi;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.modules.hud.FloatingHud;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ChatScreen;

@Environment(EnvType.CLIENT)
public final class HudClicks {
   private HudClicks() {
   }

   public static boolean active() {
      return MinecraftClient.getInstance().currentScreen instanceof ChatScreen;
   }

   public static float[] mouse(HudModule hud) {
      MinecraftClient mc = MinecraftClient.getInstance();
      double mx = Mc.mouseX();
      double my = Mc.mouseY();
      float sw = mc.getWindow().getScaledWidth();
      float sh = mc.getWindow().getScaledHeight();
      float s = hud.scale.f();
      return new float[]{(float)((mx - hud.screenX(sw)) / s), (float)((my - hud.screenY(sh)) / s)};
   }

   public static boolean click(double mx, double my) {
      if (Wifi.modules() != null && active()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.options.hudHidden) {
            return false;
         }

         FloatingHud island = FloatingHud.get();
         if (island != null && island.clickMedia(mx, my)) {
            return true;
         }

         float sw = mc.getWindow().getScaledWidth();
         float sh = mc.getWindow().getScaledHeight();

         for (Module m : Wifi.modules().all()) {
            if (m instanceof HudModule hud && m instanceof HudClicks.Clickable c && hud.isEnabled() && hud.shouldRender() && !FloatingHud.holds(hud)) {
               float x = hud.screenX(sw);
               float y = hud.screenY(sh);
               float s = hud.scale.f();
               if (!(mx < x)
                  && !(my < y)
                  && !(mx > x + hud.scaledWidth())
                  && !(my > y + hud.scaledHeight())
                  && c.click((float)((mx - x) / s), (float)((my - y) / s))) {
                  return true;
               }
            }
         }

         return false;
      } else {
         return false;
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Clickable {
      boolean click(float var1, float var2);
   }
}
