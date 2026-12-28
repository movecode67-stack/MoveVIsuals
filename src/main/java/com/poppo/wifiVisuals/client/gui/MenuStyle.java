package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.Updater;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.modules.client.Theme;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Identifier;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class MenuStyle {
   private static final Identifier BRAND = WifiVisualsClient.id("textures/gui/brand.png");
   static final int WINDOW_TOP = -150073837;
   static final int WINDOW_BOTTOM = -100005362;
   static final int WINDOW_MID = -99939568;
   static final int BORDER = 402653183;
   static final int LINE = 218103807;
   static final int CARD = 134217727;
   static final int CARD_BORDER = 167772159;
   static final int FIELD = 201326591;
   static final int FIELD_HOVER = 335544319;
   static final int TEXT = -921103;
   static final int TEXT_2 = -5987164;
   static final int TEXT_3 = -9342607;
   static final int MUTED = -11513776;
   static final int ICON_OFF = -10987432;
   static final int NAME_OFF = -9408400;
   static final int SWITCH_OFF = -14803426;
   static final int KNOB_ON = -460552;
   static final int KNOB_OFF = -10921639;
   private static final float TAG_SIZE = 4.6F;
   private static final float TAG_H = 9.0F;
   private static final float TAG_PAD = 4.0F;
   private static final float TAG_DOT = 6.0F;

   private MenuStyle() {
   }

   public static void logo(DrawContext ctx, float x, float y, float side) {
      Ui.push(ctx);
      Ui.translate(ctx, x, y);
      Ui.scale(ctx, side / 64.0F, side / 64.0F);
      Gui.texture(ctx, BRAND, 0, 0, 64, 64, Colors.withAlpha(16777215, Ui.alpha()));
      Ui.pop(ctx);
   }

   static int windowAccent() {
      return Colors.mixWhite(Theme.mix(0.3F), 0.19F);
   }

   static int windowAccentDim() {
      return Colors.lerp(-9342607, windowAccent(), 0.52F);
   }

   static void toggle(DrawContext ctx, float x, float y, float w, float h, float k, float hover) {
      float r = h / 2.0F;
      int on = windowAccent();
      if (k > 0.01F) {
         Ui.shadow(ctx, x, y, w, h, r, 5.0F, Colors.withAlpha(on, 0.2F * k));
      }

      Ui.rect(ctx, x, y, w, h, r, Colors.lerp(-14803426, on, k));
      if (k < 0.99F) {
         Ui.stroke(ctx, x, y, w, h, r, 1.0F, Colors.withAlpha(16777215, 0.05F * (1.0F - k)));
      }

      if (hover > 0.01F) {
         Ui.rect(ctx, x, y, w, h, r, Colors.withAlpha(16777215, 0.06F * hover));
      }

      float kr = r - 1.7F;
      float kx = x + r + (w - 2.0F * r) * Easing.smooth(k);
      Ui.circle(ctx, kx, y + r, kr, Colors.lerp(-10921639, -460552, k));
   }

   static float caps(DrawContext ctx, SdfFont font, String s, float x, float cy, float size, float tracking, int color) {
      String u = s.toUpperCase(Locale.ROOT);
      float cx = x;

      for (int i = 0; i < u.length(); i++) {
         cx += Ui.textMid(ctx, font, String.valueOf(u.charAt(i)), cx, cy, size, color) + tracking;
      }

      return u.isEmpty() ? 0.0F : cx - x - tracking;
   }

   static float caps(DrawContext ctx, String s, float x, float cy, float size, float tracking, int color) {
      return caps(ctx, Fonts.BOLD, s, x, cy, size, tracking, color);
   }

   static float capsWidth(SdfFont font, String s, float size, float tracking) {
      String u = s.toUpperCase(Locale.ROOT);
      float w = 0.0F;

      for (int i = 0; i < u.length(); i++) {
         w += Ui.width(font, String.valueOf(u.charAt(i)), size) + tracking;
      }

      return u.isEmpty() ? 0.0F : w - tracking;
   }

   static float capsWidth(String s, float size, float tracking) {
      return capsWidth(Fonts.BOLD, s, size, tracking);
   }

   private static String versionLabel() {
      String version = Updater.ownVersion();
      return version.isEmpty() ? "" : "v" + version;
   }

   static float versionTagWidth() {
      String label = versionLabel();
      return label.isEmpty() ? 0.0F : Ui.width(Fonts.BOLD, label, 4.6F) + 8.0F + (newerVersion() ? 6.0F : 0.0F);
   }

   static float versionTag(DrawContext ctx, float x, float cy, int accent, boolean hover) {
      String label = versionLabel();
      if (label.isEmpty()) {
         return 0.0F;
      }

      boolean newer = newerVersion();
      float w = versionTagWidth();
      float y = cy - 4.5F;
      Ui.rect(ctx, x, y, w, 9.0F, 4.5F, hover ? 335544319 : 201326591);
      Ui.stroke(ctx, x, y, w, 9.0F, 4.5F, 1.0F, Colors.withAlpha(accent, newer ? 0.6F : (hover ? 0.3F : 0.16F)));
      float tx = x + 4.0F;
      if (newer) {
         Ui.circleGlow(ctx, tx + 1.6F, cy, 1.4F, 4.0F, Colors.withAlpha(accent, 0.5F));
         Ui.circle(ctx, tx + 1.6F, cy, 1.5F, accent);
         tx += 6.0F;
      }

      Ui.textMid(ctx, Fonts.BOLD, label, tx, cy, 4.6F, !newer && !hover ? -5987164 : -921103);
      return w;
   }

   static String versionTip() {
      String own = Updater.ownVersion();
      if (Updater.installing()) {
         String next = Updater.installingVersion();
         return next != null ? Lang.get("wifi.ui.version.installing", next) : Lang.get("wifi.ui.version.installing_any");
      } else if (Updater.outdated()) {
         String latest = Updater.latestVersion();
         return latest != null ? Lang.get("wifi.ui.version.newer", own, latest) : Lang.get("wifi.ui.version.newer_any", own);
      } else {
         return Lang.get(Updater.upToDate() ? "wifi.ui.version.latest" : "wifi.ui.version", own);
      }
   }

   private static boolean newerVersion() {
      return Updater.outdated() || Updater.installing();
   }
}
