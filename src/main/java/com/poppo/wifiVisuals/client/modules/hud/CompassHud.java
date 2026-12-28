package com.poppo.wifiVisuals.client.modules.hud;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.hud.HudModule;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public class CompassHud extends HudModule {
   private static final String[] NAMES = new String[]{"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

   public CompassHud() {
      super("compass_hud", "compass", 4, 0.0F, 6.0F);
      this.usePanelStyle();
   }

   @Override
   public void draw(DrawContext ctx, float tickDelta, boolean editor) {
      float w = 160.0F;
      float h = 18.0F;
      this.size(w, h);
      if (mc.player != null) {
         float yaw = mc.player.getYaw(tickDelta);
         Glass.panel(ctx, 0.0F, 0.0F, w, h, 7.0F);
         Ui.pushScissor(ctx, 2.0F, 0.0F, w - 4.0F, h);
         float pxPerDeg = w / 150.0F;
         float center = w / 2.0F;

         for (int deg = -180; deg <= 540; deg += 15) {
            float rel = deg - (yaw % 360.0F + 360.0F) % 360.0F;
            if (rel > 180.0F) {
               rel -= 360.0F;
            }

            if (rel < -180.0F) {
               rel += 360.0F;
            }

            float x = center + rel * pxPerDeg;
            if (!(x < -10.0F) && !(x > w + 10.0F)) {
               float edge = 1.0F - Math.min(1.0F, Math.abs(rel) / 75.0F);
               int idx = Math.floorMod(deg, 360) / 45;
               if (Math.floorMod(deg, 45) == 0) {
                  String n = NAMES[idx];
                  boolean major = n.length() == 1;
                  int c = n.equals("N") ? Theme.accent(0.0F) : (major ? -1184275 : -6842473);
                  Ui.textCenter(ctx, major ? Fonts.BOLD : Fonts.REGULAR, n, x, h / 2.0F, major ? 7.2F : 5.8F, Colors.fade(c, 0.25F + 0.75F * edge));
               } else {
                  Ui.rect(ctx, x - 0.4F, h / 2.0F - 2.0F, 0.8F, 4.0F, 0.4F, Colors.fade(1442840575, edge));
               }
            }
         }

         Ui.popScissor(ctx);
         Ui.rect(ctx, center - 0.6F, 1.5F, 1.2F, 3.0F, 0.6F, Theme.accent(0.0F));
         Ui.shadow(ctx, center - 0.6F, 1.5F, 1.2F, 3.0F, 0.6F, 4.0F, Colors.withAlpha(Theme.accent(0.0F), 0.6F));
      }
   }
}
