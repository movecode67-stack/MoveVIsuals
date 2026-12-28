package com.poppo.wifiVisuals.client.cosmetics;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Shade {
   private Shade() {
   }

   public static int ramp(int dark, int body, int accent, float tone) {
      return tone <= 0.5F ? mix(dark, body, Math.max(0.0F, tone) * 2.0F) : mix(body, accent, Math.min(1.0F, (tone - 0.5F) * 2.0F));
   }

   public static int shade(
      int base, int glowColor, float glow, float shine, double nx, double ny, double nz, double vx, double vy, double vz, float bright, float alpha
   ) {
      double facing = nx * vx + ny * vy + nz * vz;
      if (facing < 0.0) {
         nx = -nx;
         ny = -ny;
         nz = -nz;
         facing = -facing;
      }

      double lx = vx * 0.7;
      double ly = vy * 0.7 + 0.85;
      double lz = vz * 0.7;
      double ll = Math.sqrt(lx * lx + ly * ly + lz * lz);
      lx /= ll;
      ly /= ll;
      lz /= ll;
      double lambert = nx * lx + ny * ly + nz * lz;
      double diffuse = Math.max(0.0, (lambert + 0.25) / 1.25);
      double sky = 0.36 + 0.16 * ny;
      double hx = lx + vx;
      double hy = ly + vy;
      double hz = lz + vz;
      double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
      double h1 = hl < 1.0E-9 ? 0.0 : Math.max(0.0, (nx * hx + ny * hy + nz * hz) / hl);
      double h2 = h1 * h1;
      double h4 = h2 * h2;
      double h8 = h4 * h4;
      double h16 = h8 * h8;
      double h32 = h16 * h16;
      double spec = (h8 * (1.0F - shine) + h32 * shine) * shine;
      double back = 1.0 - facing;
      double rim = back * back * back * 0.42;
      double light = (sky + diffuse * 0.78) * bright;
      int br = base >> 16 & 0xFF;
      int bg = base >> 8 & 0xFF;
      int bb = base & 0xFF;
      int gr = glowColor >> 16 & 0xFF;
      int gg = glowColor >> 8 & 0xFF;
      int gb = glowColor & 0xFF;
      double r = br * light + (br * 0.6 + 102.0) * rim * bright + 255.0 * spec * 0.9 * bright + gr * glow;
      double g = bg * light + (bg * 0.6 + 102.0) * rim * bright + 255.0 * spec * 0.9 * bright + gg * glow;
      double b = bb * light + (bb * 0.6 + 102.0) * rim * bright + 255.0 * spec * 0.9 * bright + gb * glow;
      int a = (int)Math.round(255.0F * Math.max(0.0F, Math.min(1.0F, alpha)) * ((base >>> 24 & 0xFF) / 255.0));
      return a << 24 | clamp(r) << 16 | clamp(g) << 8 | clamp(b);
   }

   private static int clamp(double v) {
      return v <= 200.0 ? (int)Math.max(0.0, v) : (int)Math.min(255.0, 200.0 + 55.0 * (1.0 - Math.exp(-(v - 200.0) / 55.0)));
   }

   public static int mix(int a, int b, float t) {
      int ar = a >> 16 & 0xFF;
      int ag = a >> 8 & 0xFF;
      int ab = a & 0xFF;
      int aa = a >>> 24 & 0xFF;
      int br = b >> 16 & 0xFF;
      int bg = b >> 8 & 0xFF;
      int bb = b & 0xFF;
      int ba = b >>> 24 & 0xFF;
      return Math.round(aa + (ba - aa) * t) << 24 | Math.round(ar + (br - ar) * t) << 16 | Math.round(ag + (bg - ag) * t) << 8 | Math.round(ab + (bb - ab) * t);
   }

   public static int scale(int c, float k) {
      int r = Math.min(255, Math.round((c >> 16 & 0xFF) * k));
      int g = Math.min(255, Math.round((c >> 8 & 0xFF) * k));
      int b = Math.min(255, Math.round((c & 0xFF) * k));
      return c & 0xFF000000 | r << 16 | g << 8 | b;
   }
}
