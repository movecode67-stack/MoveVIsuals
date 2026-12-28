package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
final class LanguageSwitch {
   private LanguageSwitch() {
   }

   static void draw(DrawContext ctx, float x, float y, float w, float h, float mx, float my) {
      Ui.rect(ctx, x, y, w, h, h * 0.29F, -1525937140);
      Ui.stroke(ctx, x, y, w, h, h * 0.29F, 0.7F, 654311423);

      for (int i = 0; i < 2; i++) {
         float left = x + i * w / 2.0F;
         boolean selected = i == 0 == Lang.polish();
         boolean hot = Ui.hover(mx, my, left, y, w / 2.0F, h);
         if (selected || hot) {
            Ui.rect(ctx, left + 2.0F, y + 2.0F, w / 2.0F - 4.0F, h - 4.0F, h * 0.29F - 1.0F, selected ? -13092808 : 536870911);
         }

         Ui.textCenter(ctx, Fonts.BOLD, i == 0 ? "PL" : "EN", left + w / 4.0F, y + h / 2.0F, Math.min(h * 0.37F, 8.0F), !selected && !hot ? -4737097 : -1);
      }
   }
}
