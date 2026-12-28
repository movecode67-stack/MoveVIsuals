package com.poppo.wifiVisuals.client.hud;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class Glass {
   private static boolean liquid;

   private Glass() {
   }

   static boolean setLiquid(boolean next) {
      boolean previous = liquid;
      liquid = next;
      return previous;
   }

   public static void panel(DrawContext ctx, float x, float y, float w, float h, float r) {
      panel(ctx, x, y, w, h, r, true);
   }

   public static void panel(DrawContext ctx, float x, float y, float w, float h, float r, boolean effects) {
      panel(ctx, x, y, w, h, r, effects, liquid);
   }

   public static void panel(DrawContext ctx, float x, float y, float w, float h, float r, boolean effects, boolean liquid) {
      float op = Theme.glassOpacity();
      if (effects && Theme.shadows()) {
         Ui.shadow(ctx, x, y + 1.5F, w, h, r, 9.0F, Colors.withAlpha(0, 0.42F * op));
      }

      if (liquid) {
         int tint = Theme.mix(0.36F);
         Ui.gradV(ctx, x, y, w, h, r, Colors.withAlpha(Colors.lerp(-12895429, tint, 0.26F), 0.68F * op), Colors.withAlpha(789516, 0.88F * op));
         Ui.stroke4(ctx, x, y, w, h, r, 1.0F, -1493172225, Colors.withAlpha(tint, 0.52F), 721420287, Colors.withAlpha(tint, 0.43F));
         if (h > 5.0F && w > 5.0F) {
            Ui.stroke(ctx, x + 1.2F, y + 1.2F, w - 2.4F, h - 2.4F, Math.max(1.0F, r - 1.2F), 0.6F, 872415231);
         }
      } else {
         Ui.gradV(ctx, x, y, w, h, r, Colors.withAlpha(1710618, 0.86F * op), Colors.withAlpha(986895, 0.9F * op));
         Ui.stroke(ctx, x, y, w, h, r, 1.0F, Colors.withAlpha(16777215, 0.075F));
      }

      if (effects) {
         shine(ctx, x, y, w, h, r);
      }
   }

   public static void shine(DrawContext ctx, float x, float y, float w, float h, float r) {
      float k = Theme.shineAt();
      if (!Float.isNaN(k) && !(w < 4.0F) && !(h < 4.0F)) {
         float[] a = Gui.toScreen(ctx, x, y + h * 0.5F);
         float[] b = Gui.toScreen(ctx, x + w, y + h * 0.5F);
         float scale = (b[0] - a[0]) / w;
         if (!(Math.abs(scale) < 1.0E-4F)) {
            float sw = ctx.getScaledWindowWidth();
            float light = (-0.15F + 1.3F * k) * sw;
            float slant = 0.55F;
            float span = w * 0.5F + h * 0.5F * slant;
            float centre = (light - (a[0] + b[0]) * 0.5F) / scale / span;
            float px = 1.0F / Math.abs(scale) / span;
            float core = 2.2F * px;
            if (!(centre < -1.0F - 4.0F * core) && !(centre > 1.0F + 4.0F * core)) {
               Ui.shine(ctx, x, y, w, h, r, centre, core, slant, Colors.withAlpha(16777215, 0.9F));
            }
         }
      }
   }

   public static void accentPanel(DrawContext ctx, float x, float y, float w, float h, float r) {
      panel(ctx, x, y, w, h, r);
      float inset = Math.min(r + 2.0F, w * 0.3F);
      Ui.gradH(ctx, x + inset, y, (w - inset * 2.0F) * 0.5F, 1.2F, 0.6F, Colors.withAlpha(Theme.accent(0.0F), 0), Theme.accent(0.0F));
      Ui.gradH(ctx, x + w * 0.5F, y, (w - inset * 2.0F) * 0.5F, 1.2F, 0.6F, Theme.accent(0.5F), Colors.withAlpha(Theme.accent(0.5F), 0));
   }
}
