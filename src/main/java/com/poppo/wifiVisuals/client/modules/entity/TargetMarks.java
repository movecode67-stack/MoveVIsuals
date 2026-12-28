package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class TargetMarks {
   private TargetMarks() {
   }

   static void comets(TargetMarks.Mark m) {
      Shapes.frame((c, age, k, dt) -> {
         for (int g = 0; g < 4; g++) {
            double dir = g % 2 == 0 ? 1.0 : -1.0;
            double t = m.time * (4.3 + 0.5 * g) * dir + g * 2.1;
            double y = m.p.y + m.h * (0.09 + 0.3 * g) + (g == 0 ? 0.02 : 0.05) * m.h * Math.sin(m.time * 1.5 + g * 1.9);
            double r = (m.hw + 0.34 + 0.1 * Math.sin(m.time * 1.1 + g)) * m.sz * (g == 0 ? 1.18 : 1.0) * (1.0 + 0.38 * m.flash);
            double lean = (g == 0 ? 0.25 : 1.0) * (0.24 + 0.1 * Math.sin(m.time * 0.8 + g * 1.4));
            double round = m.time * 0.7 + g * 1.7;
            Vec3d n = new Vec3d(Math.sin(lean) * Math.cos(round), Math.cos(lean), Math.sin(lean) * Math.sin(round));
            Vec3d[] b = Shapes.basis(n);
            Vec3d o = new Vec3d(m.p.x, y, m.p.z);
            Vec3d last = null;
            int segs = 44;
            double tail = 4.9;
            float lw = 0.0F;
            int lc = 0;
            int lg = 0;

            for (int i = 0; i <= segs; i++) {
               float f = 1.0F - (float)i / segs;
               double a = t - dir * tail * i / segs;
               Vec3d q = o.add(b[0].multiply(Math.cos(a) * r)).add(b[1].multiply(Math.sin(a) * r));
               float w = (0.005F + 0.032F * (float)Math.pow(f, 0.7)) * m.sz;
               float al = m.bright((float)Math.pow(f, 0.85));
               int col = m.col.at(g / 4.0F + (1.0F - f) * 0.35F, 1.0F);
               int core = Colors.fade(Colors.mixWhite(col, 0.35F + 0.5F * f), al);
               int glow = Colors.fade(col, 0.36F * al);
               if (last != null) {
                  c.ribbon(last, q, lw * 5.2F, w * 5.2F, lg, glow);
                  c.ribbon(last, q, lw, w, lc, core);
               }

               if (i == 0) {
                  c.sprite(Sprite.GLOW, q.x, q.y, q.z, 0.34F * m.sz, 0.0F, Colors.fade(col, 0.75F * al));
                  c.sprite(Sprite.CORE, q.x, q.y, q.z, 0.1F * m.sz, 0.0F, Colors.fade(-1, al));
               }

               last = q;
               lw = w;
               lc = core;
               lg = glow;
            }
         }
      });
   }

   static void corners(TargetMarks.Mark m, double turn, float grow) {
      Shapes.frame((c, age, k, dt) -> {
         double gap = 0.12 * m.sz + grow + 0.025 * Math.sin(m.time * 2.6) + 0.14 * m.flash;
         double half = m.hw + gap;
         double low = 0.05 * m.sz;
         double high = m.h + gap * 0.9;
         double cos = Math.cos(turn);
         double sin = Math.sin(turn);
         double bar = 0.034 * m.sz;
         double len = half * 0.56;
         double tall = (high - low) * 0.2;

         for (int i = 0; i < 8; i++) {
            int sx = (i & 1) == 0 ? -1 : 1;
            int sy = (i & 2) == 0 ? -1 : 1;
            int sz = (i & 4) == 0 ? -1 : 1;
            int col = Colors.lerp(m.col.at(i / 8.0F, 1.0F), -1, 0.12F + 0.6F * m.flash);
            double x = sx * half;
            double y = sy < 0 ? low : high;
            double z = sz * half;
            float a = Math.min(1.0F, m.vis);
            box(c, m, cos, sin, x - sx * len / 2.0, y, z, len / 2.0 + bar, bar, bar, col, a);
            box(c, m, cos, sin, x, y - sy * (tall / 2.0 + bar), z, bar, tall / 2.0, bar, col, a);
            box(c, m, cos, sin, x, y, z - sz * (len / 2.0 + bar), bar, bar, len / 2.0, col, a);
            double wx = m.p.x + x * cos + z * sin;
            double wz = m.p.z - x * sin + z * cos;
            c.sprite(Sprite.GLOW, wx, m.p.y + y, wz, 0.42F * m.sz, 0.0F, m.col.at(i / 8.0F, m.bright(0.42F)));
            float run = (float)((m.time * 0.55 + i * 0.125) % 1.0);
            if (sx < 0) {
               glint(c, m, cos, sin, x, y, z, -x, y, z, run, len);
            }

            if (sz < 0) {
               glint(c, m, cos, sin, x, y, z, x, y, -z, (run + 0.33F) % 1.0F, len);
            }
         }
      });
   }

   private static void box(
      Shapes.Ctx c, TargetMarks.Mark m, double cos, double sin, double x, double y, double z, double hx, double hy, double hz, int color, float a
   ) {
      double[][] p = new double[8][];

      for (int i = 0; i < 8; i++) {
         double px = x + ((i & 1) == 0 ? -hx : hx);
         double py = y + ((i & 2) == 0 ? -hy : hy);
         double pz = z + ((i & 4) == 0 ? -hz : hz);
         p[i] = new double[]{m.p.x + px * cos + pz * sin, m.p.y + py, m.p.z - px * sin + pz * cos};
      }

      side(c, p, 2, 3, 7, 6, Colors.fade(Colors.mixWhite(color, 0.25F), a));
      side(c, p, 0, 1, 5, 4, Colors.fade(Colors.brightness(color, 0.55F), a));
      side(c, p, 0, 1, 3, 2, Colors.fade(Colors.brightness(color, 0.86F), a));
      side(c, p, 4, 5, 7, 6, Colors.fade(Colors.brightness(color, 0.86F), a));
      side(c, p, 0, 2, 6, 4, Colors.fade(Colors.brightness(color, 0.72F), a));
      side(c, p, 1, 3, 7, 5, Colors.fade(Colors.brightness(color, 0.72F), a));
   }

   private static void side(Shapes.Ctx c, double[][] p, int a, int b, int d, int e, int color) {
      c.quad(p[a][0], p[a][1], p[a][2], p[b][0], p[b][1], p[b][2], p[d][0], p[d][1], p[d][2], p[e][0], p[e][1], p[e][2], color);
   }

   private static void glint(
      Shapes.Ctx c, TargetMarks.Mark m, double cos, double sin, double x0, double y0, double z0, double x1, double y1, double z1, float t, double margin
   ) {
      Vec3d a = place(m, cos, sin, x0, y0, z0);
      Vec3d b = place(m, cos, sin, x1, y1, z1);
      double from = margin / a.distanceTo(b);
      double u = from + (1.0 - 2.0 * from) * t;
      if (!(from >= 0.5)) {
         Vec3d q = a.lerp(b, Math.max(from, u - 0.16));
         Vec3d e = a.lerp(b, u);
         float al = m.bright(0.8F * (float)Math.sin(Math.PI * t));
         c.ribbon(q, e, 0.002F, 0.01F * m.sz, m.col.at(t, 0.0F), Colors.mixWhite(m.col.at(t, al), 0.4F));
      }
   }

   private static Vec3d place(TargetMarks.Mark m, double cos, double sin, double x, double y, double z) {
      return new Vec3d(m.p.x + x * cos + z * sin, m.p.y + y, m.p.z - x * sin + z * cos);
   }

   static void electric(TargetMarks.Mark m) {
      Shapes.frame((c, age, k, dt) -> {
         double beat = m.time * 15.0F;
         int n0 = (int)Math.floor(beat);
         float mix = Easing.smooth((float)(beat - n0));
         int segs = 52;
         Vec3d[][] loop = new Vec3d[3][segs + 1];

         for (int g = 0; g < 3; g++) {
            double y = m.p.y + m.h * (0.16 + 0.34 * g) + 0.07 * m.h * Math.sin(m.time * 1.3 + g * 2.2);
            double r = (m.hw + 0.3) * m.sz * (1.0 + 0.25 * m.flash);
            double wild = 0.055 + 0.09 * m.flash;
            double lean = 0.22 * Math.sin(m.time * 0.9 + g * 2.4);
            double leanZ = 0.22 * Math.cos(m.time * 1.1 + g * 1.3);

            for (int i = 0; i <= segs; i++) {
               int j = i % segs;
               double a = (Math.PI * 2) * i / segs;
               double off = rnd(g, n0, j) * (1.0F - mix) + rnd(g, n0 + 1, j) * mix;
               double up = rnd(g + 9, n0, j) * (1.0F - mix) + rnd(g + 9, n0 + 1, j) * mix;
               double x = Math.cos(a) * (r + off * wild);
               double z = Math.sin(a) * (r + off * wild);
               loop[g][i] = new Vec3d(m.p.x + x, y + up * wild * 1.3 + x * lean + z * leanZ, m.p.z + z);
            }

            float flick = 0.72F + 0.28F * (float)rnd(g + 20, n0, 1);
            int col = m.col.at(g / 3.0F, 1.0F);
            line(c, loop[g], 0.012F * m.sz, col, m.bright(flick));
         }

         Random r = new Random(n0 * 31L + 7L);

         for (int i = 0; i < 3 + (m.flash > 0.2F ? 4 : 0); i++) {
            int g = r.nextInt(2);
            int at = r.nextInt(segs);
            int to = Math.floorMod(at + r.nextInt(9) - 4, segs);
            Vec3d a = loop[g][at];
            Vec3d b = loop[g + 1][to];
            Vec3d[] arc = new Vec3d[7];

            for (int j = 0; j < 7; j++) {
               double u = j / 6.0;
               double s = 0.1 * Math.sin(Math.PI * u);
               arc[j] = a.lerp(b, u).add((r.nextDouble() - 0.5) * 2.0 * s, (r.nextDouble() - 0.5) * s, (r.nextDouble() - 0.5) * 2.0 * s);
            }

            int col = m.col.at(0.5F, 1.0F);
            line(c, arc, 0.009F * m.sz, col, m.bright(0.9F * (1.0F - mix * 0.7F)));
            c.sprite(Sprite.GLINT, b.x, b.y, b.z, 0.22F * m.sz, i, Colors.fade(Colors.mixWhite(col, 0.6F), m.bright(1.0F - mix)));
         }
      });
   }

   private static void line(Shapes.Ctx c, Vec3d[] p, float w, int col, float a) {
      int glow = Colors.fade(col, 0.26F * a);
      int core = Colors.fade(Colors.mixWhite(col, 0.65F), a);

      for (int i = 1; i < p.length; i++) {
         c.ribbon(p[i - 1], p[i], w * 5.5F, w * 5.5F, glow, glow);
         c.ribbon(p[i - 1], p[i], w, w, core, core);
      }
   }

   private static double rnd(int strand, int step, int i) {
      long v = strand * -7046029254386353131L + step * -4417276706812531889L + i * 1609587929392839161L;
      v = (v ^ v >>> 30) * -4658895280553007687L;
      v = (v ^ v >>> 27) * -7723592293110705685L;
      return ((v ^ v >>> 31) >>> 11) * 1.110223E-16F * 2.0 - 1.0;
   }

   static void helix(TargetMarks.Mark m) {
      Shapes.frame((c, age, k, dt) -> {
         int segs = 60;
         double turns = 1.55;
         double spin = m.time * 1.9;
         double r = (m.hw + 0.26) * m.sz * (1.0 + 0.3 * m.flash);
         double y0 = m.p.y - 0.02;
         double tall = m.h * 1.08;

         for (int g = 0; g < 2; g++) {
            Vec3d last = null;
            int lc = 0;
            int lg = 0;

            for (int i = 0; i <= segs; i++) {
               double u = (double)i / segs;
               Vec3d q = strand(m, u, g, turns, spin, r, y0, tall);
               float al = m.bright((float)Math.pow(Math.sin(Math.PI * Math.min(1.0, Math.max(0.0, 0.04 + 0.92 * u))), 0.55));
               float wave = 0.5F + 0.5F * (float)Math.sin(u * 14.0 - m.time * 7.0F + g * Math.PI);
               int col = m.col.at((float)u, 1.0F);
               int core = Colors.fade(Colors.mixWhite(col, 0.25F + 0.6F * wave), al);
               int glow = Colors.fade(col, (0.16F + 0.2F * wave) * al);
               if (last != null) {
                  c.ribbon(last, q, 0.105F * m.sz, 0.105F * m.sz, lg, glow);
                  c.ribbon(last, q, 0.02F * m.sz, 0.02F * m.sz, lc, core);
               }

               last = q;
               lc = core;
               lg = glow;
            }
         }

         int rungs = 11;
         double climb = m.time * 0.09 % (1.0 / rungs);

         for (int i = 0; i < rungs; i++) {
            double u = (double)i / rungs + climb;
            Vec3d a = strand(m, u, 0, turns, spin, r, y0, tall);
            Vec3d b = strand(m, u, 1, turns, spin, r, y0, tall);
            float al = m.bright((float)Math.pow(Math.sin(Math.PI * u), 0.8));
            int col = m.col.at((float)u, 1.0F);
            Vec3d mid = a.add(b).multiply(0.5);
            double open = Math.min(0.9, (m.hw + 0.02) / r);

            for (Vec3d e : new Vec3d[]{a, b}) {
               Vec3d in = mid.lerp(e, open);
               c.ribbon(e, in, 0.05F * m.sz, 0.02F * m.sz, Colors.fade(col, 0.3F * al), Colors.fade(col, 0.0F));
               c.ribbon(e, in, 0.012F * m.sz, 0.005F * m.sz, Colors.fade(Colors.mixWhite(col, 0.5F), al), Colors.fade(col, 0.1F * al));
               c.sprite(Sprite.GLOW, e.x, e.y, e.z, 0.19F * m.sz, 0.0F, Colors.fade(col, 0.8F * al));
               c.sprite(Sprite.CORE, e.x, e.y, e.z, 0.062F * m.sz, 0.0F, Colors.fade(-1, al));
            }
         }
      });
   }

   private static Vec3d strand(TargetMarks.Mark m, double u, int g, double turns, double spin, double r, double y0, double tall) {
      double a = u * turns * (Math.PI * 2) + spin + g * Math.PI;
      double w = r * (0.86 + 0.14 * Math.sin(Math.PI * u));
      return new Vec3d(m.p.x + Math.cos(a) * w, y0 + tall * u, m.p.z + Math.sin(a) * w);
   }

   @Environment(EnvType.CLIENT)
   record Mark(Vec3d p, float h, float hw, float time, float sz, float vis, float flash, TargetMarks.Tint col) {
      float bright(float a) {
         return Math.min(1.0F, a * this.vis * (1.0F + 0.8F * this.flash));
      }
   }

   @Environment(EnvType.CLIENT)
   interface Tint {
      int at(float var1, float var2);
   }
}
