package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
final class DeckStyle {
   static final int TEXT = -723724;
   static final int TEXT_2 = -4473925;
   static final int TEXT_3 = -8026747;
   static final int MUTED = -10790053;
   static final int ON_ACCENT = -15856114;
   static final int GLASS_TOP = 1776411;
   static final int GLASS_BOTTOM = 921102;
   static final int FIELD = 268435455;
   static final int FIELD_HOVER = 452984831;
   static final int HAIRLINE = 385875967;
   static final int TRACK = -14079703;

   private DeckStyle() {
   }

   static int accent(float t, float alpha) {
      return Colors.withAlpha(Theme.accent(t), alpha);
   }

   static int white(float alpha) {
      return Colors.withAlpha(16777215, alpha);
   }

   static int black(float alpha) {
      return Colors.withAlpha(0, alpha);
   }

   static void tileBackdrop(DrawContext ctx, float x, float y, float w, float h, float radius, float hover, float active, float pulse) {
      Ui.shadow(ctx, x, y + 3.0F + 2.0F * hover, w, h, radius, 12.0F + 6.0F * hover, black(0.36F + 0.1F * hover));
      float glow = (0.17F + 0.1F * hover + 0.4F * pulse) * active;
      if (glow > 0.01F) {
         Ui.shadow(ctx, x, y, w, h, radius, 10.0F + 5.0F * hover + 14.0F * pulse, accent(0.0F, glow));
      }

      Ui.gradV(ctx, x, y, w, h, radius, Colors.withAlpha(1776411, 0.9F), Colors.withAlpha(921102, 0.93F));
      if (active > 0.01F) {
         int color = Theme.accent(0.0F);
         float a = 0.2F * active;
         Ui.rect4(
            ctx,
            x,
            y,
            w,
            h,
            radius,
            Colors.withAlpha(color, a),
            Colors.withAlpha(color, a * 0.5F),
            Colors.withAlpha(color, 0.0F),
            Colors.withAlpha(color, a * 0.5F)
         );
      }
   }

   static void tileIcon(DrawContext ctx, float x, float y, String icon, int idle, float active) {
      if (active > 0.01F) {
         Ui.shadow(ctx, x, y, 26.0F, 26.0F, 8.0F, 7.0F, accent(0.0F, 0.45F * active));
      }

      Ui.rect(ctx, x, y, 26.0F, 26.0F, 8.0F, white(0.06F));
      Ui.stroke(ctx, x, y, 26.0F, 26.0F, 8.0F, 1.0F, white(0.05F));
      if (active > 0.01F) {
         Ui.pushAlpha(active);
         Ui.rect4(ctx, x, y, 26.0F, 26.0F, 8.0F, Theme.accent(0.0F), Theme.accent(0.2F), Theme.accent(0.4F), Theme.accent(0.2F));
         Ui.popAlpha();
      }

      Ui.icon(ctx, icon, x + 6.5F, y + 6.5F, 13.0F, Colors.lerp(idle, -15856114, active));
   }

   static void glass(DrawContext ctx, float x, float y, float w, float h, float r, float opacity, float shadow) {
      if (shadow > 0.01F) {
         Ui.shadow(ctx, x, y + 3.0F, w, h, r, 16.0F, black(0.42F * shadow));
      }

      Ui.gradV(ctx, x, y, w, h, r, Colors.withAlpha(1776411, opacity), Colors.withAlpha(921102, Math.min(1.0F, opacity + 0.04F)));
      Ui.stroke(ctx, x, y, w, h, r, 1.0F, 385875967);
      float inset = Math.min(r + 4.0F, w * 0.3F);
      float half = (w - inset * 2.0F) / 2.0F;
      Ui.gradH(ctx, x + inset, y, half, 1.0F, 0.5F, white(0.0F), white(0.13F));
      Ui.gradH(ctx, x + inset + half, y, half, 1.0F, 0.5F, white(0.13F), white(0.0F));
   }

   static void toggle(DrawContext ctx, float x, float y, float w, float h, float k, float hover) {
      float r = h / 2.0F;
      if (k > 0.01F) {
         Ui.shadow(ctx, x, y, w, h, r, 5.0F, accent(0.0F, 0.34F * k));
      }

      Ui.rect(ctx, x, y, w, h, r, -14079703);
      if (k < 0.99F) {
         Ui.stroke(ctx, x, y, w, h, r, 1.0F, white(0.07F * (1.0F - k)));
      }

      if (k > 0.01F) {
         Ui.pushAlpha(k);
         Ui.gradH(ctx, x, y, w, h, r, Theme.accent(0.0F), Theme.accent(0.35F));
         Ui.popAlpha();
      }

      if (hover > 0.01F) {
         Ui.rect(ctx, x, y, w, h, r, white(0.07F * hover));
      }

      float kr = r - 1.8F;
      float travel = w - 2.0F * r;
      float stretch = (float)Math.sin(Math.PI * Easing.clamp01(k)) * travel * 0.42F;
      float kx = x + r + travel * Easing.smooth(k);
      Ui.shadow(ctx, kx - kr - stretch / 2.0F, y + r - kr + 0.6F, kr * 2.0F + stretch, kr * 2.0F, kr, 2.5F, black(0.35F));
      Ui.rect(ctx, kx - kr - stretch / 2.0F, y + r - kr, kr * 2.0F + stretch, kr * 2.0F, kr, Colors.lerp(-7105645, -1, k));
   }

   static void chip(DrawContext ctx, float x, float y, float w, float h, float hover) {
      Ui.rect(ctx, x, y, w, h, Math.min(4.0F, h / 2.0F), Colors.lerp(268435455, 452984831, hover));
      Ui.stroke(ctx, x, y, w, h, Math.min(4.0F, h / 2.0F), 1.0F, white(0.05F));
   }
}
