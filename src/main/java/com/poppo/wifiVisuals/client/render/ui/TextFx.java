package com.poppo.wifiVisuals.client.render.ui;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class TextFx {
   public static final float IN = 0.42F;
   public static final float OUT = 0.26F;

   private TextFx() {
   }

   public static float stagger(int n) {
      return Math.max(0.006F, Math.min(0.028F, 0.65F / Math.max(1, n)));
   }

   public static float in(DrawContext ctx, SdfFont f, String s, float x, float cy, float size, int left, int right, float t, int first, float stagger) {
      float total = Ui.width(f, s, size);
      int n = s.length();
      if (n == 0) {
         return 0.0F;
      }

      if (t >= (first + n) * stagger + 0.42F) {
         Ui.textMidGrad(ctx, f, s, x, cy, size, left, right);
         return total;
      }

      for (int i = 0; i < n; i++) {
         char ch = s.charAt(i);
         if (!Character.isWhitespace(ch)) {
            float lt = (t - (first + i) * stagger) / 0.42F;
            if (lt <= 0.0F) {
               break;
            }

            float k = Math.min(1.0F, lt);
            float back = Easing.outBack(k);
            String g = String.valueOf(ch);
            float cw = Ui.width(f, g, size);
            float px = x + Ui.width(f, s.substring(0, i + 1), size) - cw;
            float u0 = total > 0.0F ? (px - x) / total : 0.0F;
            float u1 = total > 0.0F ? (px + cw - x) / total : 1.0F;
            float bright = 0.65F * (1.0F - Easing.smooth(k));
            int c0 = Colors.mixWhite(Colors.lerp(left, right, u0), bright);
            int c1 = Colors.mixWhite(Colors.lerp(left, right, u1), bright);
            Ui.push(ctx);
            Ui.translate(ctx, px + cw * 0.5F, cy + (1.0F - back) * size * 0.6F);
            Ui.scale(ctx, Math.max(0.01F, 0.55F + 0.45F * back));
            Ui.pushAlpha(Easing.outCubic(Math.min(1.0F, k * 1.6F)));
            Ui.textMidGrad(ctx, f, g, -cw * 0.5F, 0.0F, size, c0, c1);
            Ui.popAlpha();
            Ui.pop(ctx);
         }
      }

      return total;
   }

   public static float in(DrawContext ctx, SdfFont f, String s, float x, float cy, float size, int left, int right, float t) {
      return in(ctx, f, s, x, cy, size, left, right, t, 0, stagger(s.length()));
   }

   public static void out(DrawContext ctx, SdfFont f, String s, float x, float cy, float size, int left, int right, float t, int first, float stagger) {
      int n = s.length();
      if (n != 0 && !(t >= (first + n) * stagger + 0.26F)) {
         if (t <= 0.0F) {
            Ui.textMidGrad(ctx, f, s, x, cy, size, left, right);
         } else {
            float total = Ui.width(f, s, size);

            for (int i = 0; i < n; i++) {
               char ch = s.charAt(i);
               if (!Character.isWhitespace(ch)) {
                  float k = Math.max(0.0F, Math.min(1.0F, (t - (first + i) * stagger) / 0.26F));
                  if (!(k >= 1.0F)) {
                     String g = String.valueOf(ch);
                     float cw = Ui.width(f, g, size);
                     float px = x + Ui.width(f, s.substring(0, i + 1), size) - cw;
                     float u0 = total > 0.0F ? (px - x) / total : 0.0F;
                     float u1 = total > 0.0F ? (px + cw - x) / total : 1.0F;
                     float e = Easing.smooth(k);
                     Ui.push(ctx);
                     Ui.translate(ctx, px + cw * 0.5F, cy - e * size * 0.7F);
                     Ui.scale(ctx, 1.0F - 0.25F * e);
                     Ui.pushAlpha(1.0F - e);
                     Ui.textMidGrad(ctx, f, g, -cw * 0.5F, 0.0F, size, Colors.lerp(left, right, u0), Colors.lerp(left, right, u1));
                     Ui.popAlpha();
                     Ui.pop(ctx);
                  }
               }
            }
         }
      }
   }

   public static void out(DrawContext ctx, SdfFont f, String s, float x, float cy, float size, int left, int right, float t) {
      out(ctx, f, s, x, cy, size, left, right, t, 0, stagger(s.length()) * 0.5F);
   }
}
