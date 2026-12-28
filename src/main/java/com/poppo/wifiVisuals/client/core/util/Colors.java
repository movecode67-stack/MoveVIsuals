package com.poppo.wifiVisuals.client.core.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Colors {
   private Colors() {
   }

   public static int alpha(int c) {
      return c >>> 24;
   }

   public static int red(int c) {
      return c >> 16 & 0xFF;
   }

   public static int green(int c) {
      return c >> 8 & 0xFF;
   }

   public static int blue(int c) {
      return c & 0xFF;
   }

   public static int argb(int a, int r, int g, int b) {
      return clamp255(a) << 24 | clamp255(r) << 16 | clamp255(g) << 8 | clamp255(b);
   }

   public static int argb(float a, float r, float g, float b) {
      return argb(Math.round(a * 255.0F), Math.round(r * 255.0F), Math.round(g * 255.0F), Math.round(b * 255.0F));
   }

   public static int rgb(int rgb) {
      return 0xFF000000 | rgb & 16777215;
   }

   public static int withAlpha(int c, int a) {
      return clamp255(a) << 24 | c & 16777215;
   }

   public static int withAlpha(int c, float a) {
      return withAlpha(c, Math.round(a * 255.0F));
   }

   public static int fade(int c, float f) {
      return f >= 1.0F ? c : withAlpha(c, Math.round(alpha(c) * Math.max(0.0F, f)));
   }

   public static int lerp(int a, int b, float t) {
      t = Math.max(0.0F, Math.min(1.0F, t));
      return argb(
         Math.round(alpha(a) + (alpha(b) - alpha(a)) * t),
         Math.round(red(a) + (red(b) - red(a)) * t),
         Math.round(green(a) + (green(b) - green(a)) * t),
         Math.round(blue(a) + (blue(b) - blue(a)) * t)
      );
   }

   public static int brightness(int c, float f) {
      return argb(alpha(c), Math.round(red(c) * f), Math.round(green(c) * f), Math.round(blue(c) * f));
   }

   public static int multiply(int c, int tint) {
      return argb(alpha(c) * alpha(tint) / 255, red(c) * red(tint) / 255, green(c) * green(tint) / 255, blue(c) * blue(tint) / 255);
   }

   public static int mixWhite(int c, float t) {
      return lerp(c, withAlpha(16777215, alpha(c)), t);
   }

   public static int hsv(float h, float s, float v, int alpha) {
      h -= (float)Math.floor(h);
      int i = (int)(h * 6.0F);
      float f = h * 6.0F - i;
      float p = v * (1.0F - s);
      float q = v * (1.0F - f * s);
      float t = v * (1.0F - (1.0F - f) * s);
      float r;
      float g;
      float b;
      switch (i % 6) {
         case 0:
            r = v;
            g = t;
            b = p;
            break;
         case 1:
            r = q;
            g = v;
            b = p;
            break;
         case 2:
            r = p;
            g = v;
            b = t;
            break;
         case 3:
            r = p;
            g = q;
            b = v;
            break;
         case 4:
            r = t;
            g = p;
            b = v;
            break;
         default:
            r = v;
            g = p;
            b = q;
      }

      return argb(alpha, Math.round(r * 255.0F), Math.round(g * 255.0F), Math.round(b * 255.0F));
   }

   public static float[] toHsv(int c) {
      float r = red(c) / 255.0F;
      float g = green(c) / 255.0F;
      float b = blue(c) / 255.0F;
      float max = Math.max(r, Math.max(g, b));
      float min = Math.min(r, Math.min(g, b));
      float d = max - min;
      float h = 0.0F;
      if (d > 1.0E-6F) {
         if (max == r) {
            h = (g - b) / d % 6.0F;
         } else if (max == g) {
            h = (b - r) / d + 2.0F;
         } else {
            h = (r - g) / d + 4.0F;
         }

         h /= 6.0F;
         if (h < 0.0F) {
            h++;
         }
      }

      float s = max <= 0.0F ? 0.0F : d / max;
      return new float[]{h, s, max};
   }

   public static float luminance(int c) {
      return (0.2126F * red(c) + 0.7152F * green(c) + 0.0722F * blue(c)) / 255.0F;
   }

   private static int clamp255(int v) {
      return v < 0 ? 0 : Math.min(255, v);
   }
}
