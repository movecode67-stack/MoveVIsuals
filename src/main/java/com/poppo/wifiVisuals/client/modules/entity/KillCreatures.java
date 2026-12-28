package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Arrays;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillCreatures {
   private static final Random R = new Random();
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   private static final float PX = 0.0625F;
   static final int PX_F = 1;
   static final int NX_F = 2;
   static final int PY_F = 4;
   static final int NY_F = 8;
   static final int PZ_F = 16;
   static final int NZ_F = 32;
   static final int ALL = 63;
   static final KillCreatures.Water SEA = new KillCreatures.Water(-15779226, -13730373, -6629644, -1115905, false);
   static final KillCreatures.Water ABYSS = new KillCreatures.Water(-16382963, -12899736, -7309354, -2832650, true);
   private static int segment;

   private KillCreatures() {
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static float range(float t, float a, float b) {
      return clamp01((t - a) / (b - a));
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static int mul(int c, float f) {
      int r = Math.min(255, (int)((c >> 16 & 0xFF) * f));
      int g = Math.min(255, (int)((c >> 8 & 0xFF) * f));
      int b = Math.min(255, (int)((c & 0xFF) * f));
      return c & 0xFF000000 | r << 16 | g << 8 | b;
   }

   private static int hash(int x, int y, int z) {
      int h = x * 73856093 ^ y * 19349663 ^ z * 83492791;
      h ^= h >>> 13;
      h *= 1540483477;
      return h ^ h >>> 15;
   }

   private static int grain(int c, int x, int y, int z) {
      return mul(c, 0.92F + 0.12F * ((hash(x, y, z) & 0xFF) / 255.0F));
   }

   private static float vnoise(float x, float z) {
      int xi = (int)Math.floor(x);
      int zi = (int)Math.floor(z);
      float fx = x - xi;
      float fz = z - zi;
      fx = fx * fx * (3.0F - 2.0F * fx);
      fz = fz * fz * (3.0F - 2.0F * fz);
      float a = (hash(xi, 0, zi) & 65535) / 65535.0F;
      float b = (hash(xi + 1, 0, zi) & 65535) / 65535.0F;
      float c = (hash(xi, 0, zi + 1) & 65535) / 65535.0F;
      float d = (hash(xi + 1, 0, zi + 1) & 65535) / 65535.0F;
      return lerp(lerp(a, b, fx), lerp(c, d, fx), fz);
   }

   private static float shade(double nx, double ny, double nz) {
      return (float)Math.max(0.45, Math.min(1.0, 0.75 + 0.25 * ny + 0.06 * nx + 0.03 * nz));
   }

   static float[] euler(float yaw, float pitch, float roll) {
      float cy = (float)Math.cos(yaw);
      float sy = (float)Math.sin(yaw);
      float cp = (float)Math.cos(pitch);
      float sp = (float)Math.sin(pitch);
      float cr = (float)Math.cos(roll);
      float sr = (float)Math.sin(roll);
      return new float[]{
         cy * cr + sy * sp * sr, -cy * sr + sy * sp * cr, sy * cp, cp * sr, cp * cr, -sp, -sy * cr + cy * sp * sr, sy * sr + cy * sp * cr, cy * cp
      };
   }

   static float[] pitchX(float a) {
      float c = (float)Math.cos(a);
      float s = (float)Math.sin(a);
      return new float[]{1.0F, 0.0F, 0.0F, 0.0F, c, -s, 0.0F, s, c};
   }

   static float[] yawY(float a) {
      float c = (float)Math.cos(a);
      float s = (float)Math.sin(a);
      return new float[]{c, 0.0F, s, 0.0F, 1.0F, 0.0F, -s, 0.0F, c};
   }

   static float[] rollZ(float a) {
      float c = (float)Math.cos(a);
      float s = (float)Math.sin(a);
      return new float[]{c, -s, 0.0F, s, c, 0.0F, 0.0F, 0.0F, 1.0F};
   }

   static float[] mulM(float[] a, float[] b) {
      float[] r = new float[9];

      for (int i = 0; i < 3; i++) {
         for (int j = 0; j < 3; j++) {
            r[i * 3 + j] = a[i * 3] * b[j] + a[i * 3 + 1] * b[3 + j] + a[i * 3 + 2] * b[6 + j];
         }
      }

      return r;
   }

   static float[] basis(Vec3d forward, Vec3d upHint) {
      Vec3d z = forward.normalize();
      Vec3d x = upHint.crossProduct(z);
      if (x.lengthSquared() < 1.0E-8) {
         x = new Vec3d(1.0, 0.0, 0.0).crossProduct(z);
      }

      x = x.normalize();
      Vec3d y = z.crossProduct(x);
      return new float[]{
         (float)x.x,
         (float)y.x,
         (float)z.x,
         (float)x.y,
         (float)y.y,
         (float)z.y,
         (float)x.z,
         (float)y.z,
         (float)z.z
      };
   }

   static Vec3d at(Vec3d p, float[] m, float s, float x, float y, float z) {
      float k = s * 0.0625F;
      return new Vec3d(
         p.x + k * (m[0] * x + m[1] * y + m[2] * z),
         p.y + k * (m[3] * x + m[4] * y + m[5] * z),
         p.z + k * (m[6] * x + m[7] * y + m[8] * z)
      );
   }

   private static float yawOf(Vec3d d) {
      return (float)Math.atan2(d.x, d.z);
   }

   static boolean inCircle(int x, int z, float r) {
      float cx = x + 0.5F;
      float cz = z + 0.5F;
      return cx * cx + cz * cz <= r * r;
   }

   static float angleOf(int x, int z) {
      return (float)Math.atan2(z + 0.5F, x + 0.5F);
   }

   static void box(Shapes.Ctx c, Vec3d o, Vec3d a, Vec3d b, Vec3d q, float texel, KillCreatures.Skin skin, float alpha) {
      Vec3d[] ax = new Vec3d[]{a, b, q};
      double[] len = new double[]{a.length() * 2.0, b.length() * 2.0, q.length() * 2.0};
      int[] cnt = new int[3];

      for (int i = 0; i < 3; i++) {
         cnt[i] = Math.max(1, (int)Math.round(len[i] / texel));
      }

      for (int f = 0; f < 6; f++) {
         int axis = f / 2;
         Vec3d n = ax[axis].normalize().multiply(f % 2 == 0 ? 1.0 : -1.0);
         int ua = axis == 0 ? 2 : 0;
         int va = axis == 1 ? 2 : 1;
         Vec3d U = ax[ua].multiply(2.0);
         Vec3d V = ax[va].multiply(2.0);
         Vec3d origin = o.add(n.multiply(ax[axis].length())).subtract(ax[ua]).subtract(ax[va]);
         int nu = cnt[ua];
         int nv = cnt[va];
         float sh = shade(n.x, n.y, n.z);

         for (int u = 0; u < nu; u++) {
            for (int v = 0; v < nv; v++) {
               int col = skin.at(f, u, v, nu, nv);
               if (col >>> 24 != 0) {
                  col = mul(col, sh);
                  if (alpha < 0.999F) {
                     col = Colors.fade(col, alpha);
                  }

                  Vec3d p0 = origin.add(U.multiply((double)u / nu)).add(V.multiply((double)v / nv));
                  Vec3d du = U.multiply(1.0 / nu);
                  Vec3d dv = V.multiply(1.0 / nv);
                  Vec3d p1 = p0.add(du);
                  Vec3d p2 = p1.add(dv);
                  Vec3d p3 = p0.add(dv);
                  c.quad(
                     p0.x,
                     p0.y,
                     p0.z,
                     p1.x,
                     p1.y,
                     p1.z,
                     p2.x,
                     p2.y,
                     p2.z,
                     p3.x,
                     p3.y,
                     p3.z,
                     col
                  );
               }
            }
         }
      }
   }

   static void body(Shapes.Ctx c, Voxels.Body b, double dx, double dy, double dz, float alpha) {
      float half = b.pixel * 0.5F;

      for (int i = 0; i < b.count; i++) {
         c.cube(b.x[i] + dx, b.y[i] + dy, b.z[i] + dz, half, b.yaw, 0.0F, alpha < 0.999F ? Colors.fade(b.color[i], alpha) : b.color[i]);
      }
   }

   static void water(Shapes.Ctx c, Vec3d o, float r, float t, KillCreatures.Water w, KillCreatures.Ripples rip, float spin) {
      if (!(r < 0.06F)) {
         float tile = 0.0625F;
         float half = tile * 0.5F;
         int n = (int)Math.ceil(r / tile) + 3;
         double y = o.y + 0.012;
         double bx = Math.floor(o.x / tile) * tile + half;
         double bz = Math.floor(o.z / tile) * tile + half;
         int frame = (int)(t * 6.0F);
         double[] rx = new double[24];
         double[] rz = new double[24];
         float[] rr = new float[24];
         float[] ra = new float[24];
         int rn = 0;
         if (rip != null) {
            for (int i = 0; i < 24; i++) {
               float life = 0.5F + rip.size[i] * 0.35F;
               float age = t - rip.t0[i];
               if (!(age < 0.0F) && !(age >= life)) {
                  rx[rn] = rip.x[i];
                  rz[rn] = rip.z[i];
                  rr[rn] = rip.size[i] * Easing.outCubic(age / life);
                  ra[rn++] = 1.0F - age / life;
               }
            }
         }

         for (int i = -n; i <= n; i++) {
            for (int j = -n; j <= n; j++) {
               double x = bx + i * tile;
               double z = bz + j * tile;
               double dx = x - o.x;
               double dz = z - o.z;
               float d = (float)Math.sqrt(dx * dx + dz * dz);
               if (!(d > r + tile * 3.0F)) {
                  int gx = (int)Math.floor(x / tile);
                  int gz = (int)Math.floor(z / tile);
                  if (d > r) {
                     if ((hash(gx, 11, gz) & 3) != 0) {
                        c.quad(x - half, y, z - half, x + half, y, z - half, x + half, y, z + half, x - half, y, z + half, 1174405120);
                     }
                  } else {
                     float ang = (float)Math.atan2(dz, dx);
                     float q = d / r;
                     int col = Colors.lerp(w.shallow(), w.deep(), (float)Math.pow(1.0F - q, 0.9F));
                     float lit;
                     if (w.swirl()) {
                        float arm = (float)Math.sin((ang + (1.0F - q) * 3.4F + spin) * 3.0F);
                        lit = (arm > 0.8F ? 0.75F : (arm > 0.45F ? 0.32F : 0.0F)) * Math.min(1.0F, q * 1.6F);
                     } else {
                        float v = 0.5F
                           * (vnoise(gx * 0.2F + t * 0.8F, gz * 0.2F - t * 0.35F) + vnoise(gx * 0.31F - t * 0.55F + 17.0F, gz * 0.31F + t * 0.7F + 5.0F));
                        lit = v > 0.66F ? 0.72F : (v > 0.58F ? 0.33F : 0.0F);
                     }

                     col = Colors.lerp(col, w.light(), lit);

                     for (int k = 0; k < rn; k++) {
                        double ex = x - rx[k];
                        double ez = z - rz[k];
                        float e = (float)Math.sqrt(ex * ex + ez * ez);
                        if (Math.abs(e - rr[k]) < tile * 0.75F) {
                           col = Colors.lerp(col, w.foam(), 0.8F * ra[k]);
                        } else if (Math.abs(e - rr[k] * 0.62F) < tile * 0.5F) {
                           col = Colors.lerp(col, w.light(), 0.45F * ra[k]);
                        }
                     }

                     float edge = r - tile * (1.2F + 1.8F * vnoise((float)dx / r * 3.0F + t * 1.4F, (float)dz / r * 3.0F + 3.7F));
                     if (d > edge) {
                        col = (hash(gx, frame, gz) & 7) == 0 ? w.light() : w.foam();
                     } else if (d > edge - tile * 1.5F && (hash(gx, frame / 2, gz) & 3) == 0) {
                        col = Colors.lerp(col, w.foam(), 0.7F);
                     } else if ((hash(gx, frame / 3, gz) & 511) == 0) {
                        col = w.foam();
                     }

                     c.quad(x - half, y, z - half, x + half, y, z - half, x + half, y, z + half, x - half, y, z + half, col);
                  }
               }
            }
         }
      }
   }

   private static void splash(Vec3d p, float s, int n, float up, int color) {
      for (int i = 0; i < n; i++) {
         double a = R.nextDouble() * Math.PI * 2.0;
         double v = 0.6 + R.nextDouble() * 2.2;
         Fx.spawn()
            .at(p.x + Math.cos(a) * 0.25 * s, p.y + 0.05, p.z + Math.sin(a) * 0.25 * s)
            .vel(Math.cos(a) * v * s, (up * 0.5 + R.nextDouble() * up) * s, Math.sin(a) * v * s)
            .gravity(13.0F)
            .drag(0.97F)
            .sprite(Sprite.SQUARE)
            .additive(false)
            .size((0.06F + R.nextFloat() * 0.05F) * s, 0.03F * s)
            .spin(R.nextFloat() * 6.0F, (R.nextFloat() - 0.5F) * 8.0F)
            .life(0.6F + R.nextFloat() * 0.5F)
            .color(Colors.lerp(color, -1, R.nextFloat() * 0.5F))
            .fade(0.0F, 0.3F)
            .collide();
      }
   }

   private static Vec3d randomDir() {
      double u = R.nextDouble() * 2.0 - 1.0;
      double th = R.nextDouble() * Math.PI * 2.0;
      double q = Math.sqrt(1.0 - u * u);
      return new Vec3d(q * Math.cos(th), u, q * Math.sin(th));
   }

   private static void chain(Shapes.Ctx c, Vec3d[] p, float[] r, Vec3d side, float texel, KillCreatures.Skin skin, float alpha) {
      Vec3d[] sides = new Vec3d[p.length];
      Arrays.fill(sides, side);
      chain(c, p, r, sides, texel, skin, alpha);
   }

   private static void chain(Shapes.Ctx c, Vec3d[] p, float[] r, Vec3d[] sides, float texel, KillCreatures.Skin skin, float alpha) {
      for (int i = 0; i + 1 < p.length; i++) {
         Vec3d a = p[i];
         Vec3d b = p[i + 1];
         Vec3d t = b.subtract(a);
         double len = t.length();
         if (!(len < 1.0E-6) && !(r[i] <= 5.0E-4F)) {
            t = t.multiply(1.0 / len);
            Vec3d side = sides[i].add(sides[i + 1]);
            Vec3d s = side.subtract(t.multiply(side.dotProduct(t)));
            if (s.lengthSquared() < 1.0E-8) {
               s = Math.abs(t.y) < 0.9 ? UP.crossProduct(t) : new Vec3d(1.0, 0.0, 0.0);
            }

            s = s.normalize();
            Vec3d q = t.crossProduct(s);
            double rr = (r[i] + r[i + 1]) * 0.5;
            segment = i;
            box(c, a.add(b).multiply(0.5), s.multiply(rr), t.multiply(len * 0.5 * 1.1), q.multiply(rr), texel, skin, alpha);
         }
      }
   }

   private static void smoke(Vec3d p, float s, int n) {
      for (int i = 0; i < n; i++) {
         Vec3d d = randomDir();
         Fx.spawn()
            .at(p.x + d.x * 0.3 * s, p.y + Math.abs(d.y) * 0.4 * s, p.z + d.z * 0.3 * s)
            .vel(d.x * 1.6 * s, 0.4 + Math.abs(d.y) * 1.2 * s, d.z * 1.6 * s)
            .drag(0.86F)
            .gravity(-0.8F)
            .sprite(Sprite.SMOKE)
            .additive(false)
            .size((0.3F + R.nextFloat() * 0.25F) * s, 0.55F * s)
            .spin(R.nextFloat() * 6.0F, (R.nextFloat() - 0.5F) * 3.0F)
            .life(0.55F + R.nextFloat() * 0.4F)
            .color(Colors.lerp(-4604732, -1183757, R.nextFloat()))
            .fade(0.02F, 0.4F);
      }
   }

   @Environment(EnvType.CLIENT)
   interface Fill {
      int at(int var1, int var2, int var3);
   }

   @Environment(EnvType.CLIENT)
   static final class Flytrap extends Shapes.Shape {
      static final float DUR = 4.4F;
      static final float GROW = 0.25F;
      static final float LUNGE = 0.9F;
      static final float SNAP = 1.05F;
      static final float GULP = 2.25F;
      static final float WITHER = 2.85F;
      private static final float DEPTH = 14.0F;
      private static final KillCreatures.Model UPPER = lobe(1);
      private static final KillCreatures.Model LOWER = lobe(-1);
      private static final KillCreatures.Model LEAF = new KillCreatures.Model();
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final KillVictim victim;
      final Vec3d base;
      final Vec3d root;
      final Vec3d away;
      final float s;
      final float h;
      final float[] leafYaw;
      boolean snapped;
      boolean gulped;

      private static KillCreatures.Model lobe(int side) {
         int green = -11756996;
         int vein = -12680144;
         int rim = -5845426;
         int inner = -3591096;
         int deep = -6873041;
         int spike = -1904730;
         int out = side > 0 ? 2 : 3;
         int in = side > 0 ? 3 : 2;
         KillCreatures.Skin dish = (f, u, v, nu, nv) -> {
            if (f == in) {
               return (KillCreatures.hash(u, v, f) & 0xFF) < 40 ? deep : inner;
            } else if (f != out) {
               return rim;
            } else {
               return u != 0 && u != nu - 1 && v != nv - 1 ? (u % 3 == 1 ? vein : green) : rim;
            }
         };
         KillCreatures.Model m = new KillCreatures.Model();
         float y0 = side > 0 ? 0.0F : -2.0F;
         m.box(-7.0F, y0, 0.0F, 14, 2, 7, dish);
         m.box(-6.0F, y0, 7.0F, 12, 2, 4, dish);
         m.box(-4.0F, y0, 11.0F, 8, 2, 3, dish);
         m.box(-5.0F, side > 0 ? 2.0F : -3.0F, 1.0F, 10, 1, 8, (f, u, v, nu, nv) -> f == out ? (u % 3 == 1 ? vein : green) : green);
         float sy = side > 0 ? 0.0F : -1.0F;

         for (int i = 0; i < 4; i++) {
            float x = -3.5F + i * 2 + (side > 0 ? 0 : 1);
            if (!(x > 3.5F)) {
               m.box(x, sy, 14.0F, 1, 1, 4, 63, (f, u, v, nu, nv) -> spike, KillCreatures.pitchX(side > 0 ? 0.25F : -0.25F), x, sy, 14.0F);
            }
         }

         for (int sx = -1; sx <= 1; sx += 2) {
            for (int i = 0; i < 3; i++) {
               float z = 1 + i * 3 + (side > 0 ? 0.0F : 1.5F);
               float x = sx > 0 ? 7.0F : -11.0F;
               m.box(x, sy, z, 4, 1, 1, 63, (f, u, v, nu, nv) -> spike, KillCreatures.rollZ(sx * (side > 0 ? -0.25F : 0.25F)), sx * 7, sy, z);
            }
         }

         return m;
      }

      Flytrap(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(4.4F);
         this.k = k;
         this.b = k.body();
         this.victim = new KillVictim(this.b, skin);
         this.s = k.s();
         this.h = k.h();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         this.away = k.away();
         this.root = this.base.add(this.away.multiply(0.8 * this.s));
         this.leafYaw = new float[5];
         float a0 = KillCreatures.R.nextFloat() * 6.28F;

         for (int i = 0; i < this.leafYaw.length; i++) {
            this.leafYaw[i] = a0 + i * 1.2566F + (KillCreatures.R.nextFloat() - 0.5F) * 0.4F;
         }
      }

      private Vec3d[] head(float t) {
         Vec3d hoverP = this.base.add(this.away.multiply(0.15 * this.s)).add(0.0, this.h + 1.2 * this.s, 0.0);
         Vec3d inside = this.base.add(0.0, this.h * 0.5, 0.0);
         Vec3d bite = inside.add(this.away.multiply(0.5 * this.s)).add(0.0, 0.4 * this.s, 0.0);
         Vec3d p;
         if (t < 0.9F) {
            float grow = Easing.outBack(KillCreatures.range(t, 0.25F, 0.9F));
            Vec3d from = this.root.add(0.0, -0.2 * this.s, 0.0);
            p = from.add(hoverP.subtract(from).multiply(grow)).add(0.0, 0.08 * this.s * Math.sin(t * 5.0F), 0.0);
         } else if (t < 2.25F) {
            p = hoverP.add(bite.subtract(hoverP).multiply(Easing.smooth(KillCreatures.range(t, 0.9F, 1.05F))));
            if (t > 1.05F) {
               p = p.add(0.0, 0.06 * this.s * Math.abs(Math.sin((t - 1.05F) * 9.0)) * (1.0F - KillCreatures.range(t, 1.05F, 2.25F)), 0.0);
            }
         } else {
            float g = Easing.smooth(KillCreatures.range(t, 2.25F, 2.65F));
            p = bite.add(hoverP.add(0.0, 0.2 * this.s, 0.0).subtract(bite).multiply(g));
         }

         float wither = Easing.smooth(KillCreatures.range(t, 2.85F, 4.2000003F));
         p = p.add(0.0, -wither * (this.h + 1.6 * this.s), 0.0);
         Vec3d dir = (t < 2.25F ? inside : inside.add(0.0, 0.2, 0.0)).subtract(p);
         if (t >= 2.25F) {
            dir = dir.add(0.0, 1.4 * Easing.smooth(KillCreatures.range(t, 2.25F, 2.75F)), 0.0);
         }

         if (dir.lengthSquared() < 1.0E-6) {
            dir = new Vec3d(0.0, -1.0, 0.0);
         }

         return new Vec3d[]{p, dir.normalize()};
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         float wither = Easing.smooth(KillCreatures.range(t, 2.85F, 4.2000003F));
         int tint = wither > 0.01F ? Colors.withAlpha(-9741766, wither * 0.85F) : 0;
         float fade = 1.0F - KillCreatures.range(t, 4.05F, 4.4F);
         float leafGrow = Easing.outBack(KillCreatures.range(t, 0.0F, 0.4F)) * (1.0F - wither * 0.6F);
         if (leafGrow > 0.01F) {
            for (float ly : this.leafYaw) {
               LEAF.draw(
                  c,
                  this.root.add(0.0, 0.05, 0.0),
                  KillCreatures.euler(ly, -0.35F + wither * 0.5F, 0.0F),
                  this.s * 1.2F * leafGrow,
                  fade,
                  null,
                  0.0F,
                  0.0F,
                  0.0F,
                  tint
               );
            }
         }

         Vec3d[] hd = this.head(t);
         Vec3d hinge = hd[0];
         Vec3d dir = hd[1];
         if (t > 0.25F) {
            Vec3d r0 = this.root.add(0.0, -0.25 * this.s, 0.0);
            Vec3d c1 = r0.add(0.0, (this.h + 1.2 * this.s) * 0.9, 0.0);
            Vec3d c2 = hinge.subtract(dir.multiply(1.1 * this.s));
            int n = 12;
            Vec3d[] pts = new Vec3d[n + 1];
            float[] r = new float[n + 1];
            float lump = t > 2.35F ? 1.0F - KillCreatures.range(t, 2.35F, 3.15F) : -1.0F;
            float grow = KillCreatures.range(t, 0.25F, 0.5F);

            for (int i = 0; i <= n; i++) {
               double u = (double)i / n;
               double v = 1.0 - u;
               pts[i] = r0.multiply(v * v * v)
                  .add(c1.multiply(3.0 * v * v * u))
                  .add(c2.multiply(3.0 * v * u * u))
                  .add(hinge.multiply(u * u * u));
               float bulge = lump >= 0.0F ? 0.9F * (float)Math.exp(-Math.pow((u - lump) / 0.09, 2.0)) : 0.0F;
               r[i] = this.s * (0.12F - 0.035F * (float)u) * (1.0F + bulge) * (1.0F - wither * 0.4F) * grow;
            }

            Vec3d side = dir.crossProduct(KillCreatures.UP);
            if (side.lengthSquared() < 1.0E-6) {
               side = new Vec3d(1.0, 0.0, 0.0);
            }

            int stemA = Colors.lerp(-12944849, -9741766, wither * 0.85F);
            int stemB = Colors.lerp(-10508219, -8754616, wither * 0.85F);
            KillCreatures.chain(c, pts, r, side.normalize(), 0.0625F * this.s, (f, u, vx, nu, nv) -> {
               int col = Colors.lerp(stemA, stemB, (float)KillCreatures.segment / n);
               return KillCreatures.grain(vx % 4 == 0 ? KillCreatures.mul(col, 0.8F) : col, u, vx, KillCreatures.segment * 5 + f);
            }, fade);
         }

         float open;
         if (t < 1.01F) {
            open = 0.8F * Easing.outCubic(KillCreatures.range(t, 0.35F, 0.9F));
         } else if (t < 1.05F) {
            open = 0.8F * (1.0F - KillCreatures.range(t, 1.01F, 1.05F));
         } else if (t < 2.25F) {
            open = 0.04F + 0.13F * (float)Math.abs(Math.sin((t - 1.05F) * 9.0F)) * (1.0F - KillCreatures.range(t, 1.05F, 2.25F));
         } else {
            open = 0.04F + 0.35F * Easing.smooth(KillCreatures.range(t, 2.6F, 2.85F));
         }

         float size = this.s * 1.1F * Easing.outBack(KillCreatures.range(t, 0.25F, 0.79999995F)) * (1.0F - wither * 0.5F);
         if (size > 0.01F) {
            float[] m = KillCreatures.basis(dir, new Vec3d(-this.away.z, 0.0, this.away.x));
            UPPER.draw(c, hinge, m, size, fade, KillCreatures.pitchX(-open), 0.0F, 0.0F, 0.0F, tint);
            LOWER.draw(c, hinge, m, size, fade, KillCreatures.pitchX(open), 0.0F, 0.0F, 0.0F, tint);
         }

         float reach = 0.875F * this.s * 1.1F;
         if (t < 1.15F) {
            float pull = Easing.smooth(KillCreatures.range(t, 0.94F, 1.15F));
            float sizeVictim = 1.0F - 0.95F * pull;
            Vec3d mouth = hinge.add(dir.multiply(reach * 0.57));
            Vec3d chest = this.b.origin.add(0.0, this.b.height * 0.55, 0.0).lerp(mouth, pull);
            this.victim
               .draw(
                  c,
                  chest.add(0.0, -this.b.height * sizeVictim * 0.55, 0.0),
                  sizeVictim,
                  pull * 0.44F,
                  pull * 1.65F,
                  -0.28F * pull,
                  pull,
                  Double.NEGATIVE_INFINITY
               );
         }

         if (!this.snapped && t >= 1.05F) {
            this.snapped = true;
            CameraFx.shake(0.55F * this.k.shake());
            Vec3d mouth = hinge.add(dir.multiply(reach * 0.6));

            for (int i = 0; i < 16; i++) {
               Vec3d d = KillCreatures.randomDir();
               Fx.spawn()
                  .at(mouth.x, mouth.y, mouth.z)
                  .vel(d.x * 3.0, d.y * 2.0 + 1.0, d.z * 3.0)
                  .gravity(10.0F)
                  .drag(0.95F)
                  .sprite(Sprite.SQUARE)
                  .additive(false)
                  .size(0.08F * this.s, 0.04F * this.s)
                  .spin(KillCreatures.R.nextFloat() * 6.0F, 6.0F)
                  .life(0.9F)
                  .color(i % 2 == 0 ? -10508219 : -5845426)
                  .collide();
            }
         }

         if (!this.gulped && t >= 2.85F) {
            this.gulped = true;

            for (int i = 0; i < 20; i++) {
               double a = KillCreatures.R.nextDouble() * Math.PI * 2.0;
               Fx.spawn()
                  .at(
                     this.root.x + Math.cos(a) * 0.5 * this.s,
                     this.root.y + 0.2 + KillCreatures.R.nextDouble() * this.h,
                     this.root.z + Math.sin(a) * 0.5 * this.s
                  )
                  .vel(Math.cos(a) * 0.6, 0.4, Math.sin(a) * 0.6)
                  .gravity(2.5F)
                  .drag(0.95F)
                  .sprite(Sprite.SQUARE)
                  .additive(false)
                  .size(0.09F * this.s, 0.05F * this.s)
                  .spin(KillCreatures.R.nextFloat() * 6.0F, 3.0F)
                  .life(1.4F)
                  .color(i % 2 == 0 ? -7701938 : -9741766)
                  .collide();
            }
         }
      }

      static {
         LEAF.box(-3.0F, 0.0F, 0.0F, 6, 0, 12, 4, (f, u, v, nu, nv) -> {
            float half = 3.2F * (float)Math.sin(Math.PI * (v + 0.5F) / 12.0);
            if (Math.abs(u + 0.5F - 3.0F) > half) {
               return 0;
            } else {
               return u != 2 && u != 3 ? -12613067 : -9586096;
            }
         }, null, 0.0F, 0.0F, 0.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Kraken extends Shapes.Shape {
      static final float DUR = 4.3F;
      static final float RISE = 0.15F;
      static final float WRAP = 0.8F;
      static final float DRAG = 1.45F;
      static final float UNDER = 2.5F;
      private static final int ARMS = 5;
      private static final int SEG = 18;
      private static final float HEAD_AT = 1.35F;
      private static final float HEAD_SIDE = 0.65F;
      private static final float HEAD_SIZE = 1.5F;
      private static final float CLIMB = 0.42F;
      private static final float HX = 10.0F;
      private static final float HY = 12.0F;
      private static final float HZ = 9.0F;
      private static final float EX = 5.0F;
      private static final float EY = 3.5F;
      private static final float EYE_R = 3.1F;
      private static final float EZ = 9.0F * (float)Math.sqrt(0.6649306F) - 0.8F;
      private static final int ROOT = -10610380;
      private static final int TIP = -4434321;
      private static final int SPOT = -12973026;
      private static final int PALE = -732970;
      private static final int CUP = -2386266;
      private static final int CUP_IN = -6668456;
      private static final KillCreatures.Model HEAD = head(false);
      private static final KillCreatures.Model BLINK = head(true);
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final KillVictim victim;
      final Vec3d base;
      final Vec3d headAt;
      final float s;
      final float h;
      final float len;
      final float rho;
      final float headYaw;
      final float[] angle;
      final float[] sway;
      final float[] wrapY;
      final float[] turn;
      final boolean[] out = new boolean[5];
      final KillCreatures.Ripples rip = new KillCreatures.Ripples();
      boolean headUp;
      boolean headDown;
      boolean grabbed;
      boolean pulled;
      boolean under;
      float lastRing;

      private static int headPart(int x, int y, int z) {
         if (y < -8) {
            return 0;
         }

         float cx = x + 0.5F;
         float cy = y + 0.5F;
         float cz = z + 0.5F;
         if (cx / 10.0F * (cx / 10.0F) + cy / 12.0F * (cy / 12.0F) + cz / 9.0F * (cz / 9.0F) <= 1.0F) {
            return 1;
         }

         float mx = cx / 8.5F;
         float my = (cy - 9.0F) / 9.5F;
         float mz = (cz + 2.5F) / 8.0F;
         if (mx * mx + my * my + mz * mz <= 1.0F) {
            return 1;
         }

         for (int sg = -1; sg <= 1; sg += 2) {
            float dx = cx - sg * 5.0F;
            float dy = cy - 3.5F;
            float dz = cz - EZ;
            if (dx * dx + dy * dy + dz * dz <= 9.61F) {
               return 1;
            }
         }

         return 0;
      }

      private static KillCreatures.Model head(boolean shut) {
         int skin = -7986108;
         int top = -10347980;
         int wart = -4303249;
         int low = -11660503;
         int brow = -12841952;
         int iris = -737738;
         int ring = -4691426;
         int pupil = -15594994;
         int lid = -7130785;
         return new KillCreatures.Model().solid(-11, -8, -14, 11, 19, 12, KillCreatures.Kraken::headPart, 1, (f, x, y, z, o) -> {
            if (f == 3) {
               return 0;
            }

            float cx = x + 0.5F;
            float cy = y + 0.5F;
            float cz = z + 0.5F;

            for (int sg = -1; sg <= 1; sg += 2) {
               float dx = cx - sg * 5.0F;
               float dy = cy - 3.5F;
               float dz = cz - EZ;
               float d2 = dx * dx + dy * dy + dz * dz;
               if (d2 <= 14.44F && dz > -1.5F) {
                  float e2 = dx * dx + dy * dy;
                  if (!(dz < 1.2F) && !(e2 > 8.4F)) {
                     if (shut) {
                        return Math.abs(dy) < 0.6F ? KillCreatures.mul(lid, 0.6F) : lid;
                     }

                     if (Math.abs(dy) < 0.55F && Math.abs(dx) < 1.7F) {
                        return pupil;
                     }

                     if (dy > 1.0F && dy < 2.2F && dx * sg < 0.0F && dx * sg > -1.6F) {
                        return -1046;
                     }

                     return e2 > 4.4F ? ring : iris;
                  }

                  return shut ? lid : KillCreatures.mul(lid, 0.85F);
               }

               float over = cy - (6.7999997F + dx * sg * 0.35F);
               if (over >= 0.0F && over < 1.4F && Math.abs(dx) < 3.6F && dz > -1.0F) {
                  return brow;
               }
            }

            if ((KillCreatures.hash(x, y, z) & 31) == 0) {
               return wart;
            }

            if (cy < 0.5F) {
               return low;
            }

            int base = cy > 11.0F ? top : (cy > 6.0F ? Colors.lerp(skin, top, 0.45F) : skin);
            return (KillCreatures.hash(Math.floorDiv(x, 3), Math.floorDiv(y, 3), Math.floorDiv(z, 3)) & 7) == 0 ? Colors.lerp(base, wart, 0.4F) : base;
         });
      }

      Kraken(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(4.3F);
         this.k = k;
         this.b = k.body();
         this.victim = new KillVictim(this.b, skin);
         this.s = k.s();
         this.h = k.h();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         Vec3d away = k.away();
         double ha = Math.atan2(away.z, away.x) + (KillCreatures.R.nextBoolean() ? 0.65F : -0.65F);
         this.headAt = this.base.add(Math.cos(ha) * 1.35F * this.s, 0.0, Math.sin(ha) * 1.35F * this.s);
         this.headYaw = KillCreatures.yawOf(this.base.subtract(this.headAt).normalize().subtract(away.multiply(0.9)));
         this.len = this.h * 1.65F + 0.3F * this.s;
         this.rho = Math.max(0.3F, k.w() * 0.72F) + 0.05F * this.s;
         this.angle = new float[5];
         this.sway = new float[5];
         this.wrapY = new float[5];
         this.turn = new float[5];
         float a0 = (float)ha;
         int[] order = new int[]{4, 0, 3, 1, 2};

         for (int i = 0; i < 5; i++) {
            this.angle[i] = a0 + 0.95F + i * 4.3831997F / 4.0F + (KillCreatures.R.nextFloat() - 0.5F) * 0.2F;
            this.sway[i] = KillCreatures.R.nextFloat() * 6.28F;
            this.wrapY[i] = this.h * (0.18F + 0.64F * order[i] / 4.0F);
            this.turn[i] = (i % 2 == 0 ? 1.0F : -1.0F) * (1.4F + KillCreatures.R.nextFloat() * 0.5F) * (float) Math.PI;
         }
      }

      private float sink(float t) {
         float q = KillCreatures.range(t, 1.45F, 2.5F);
         return q * q * (this.h + this.len + 0.6F * this.s);
      }

      private float lift(float t) {
         return 0.16F * this.s * Easing.smooth(KillCreatures.range(t, 1.2F, 1.33F)) * (1.0F - Easing.smooth(KillCreatures.range(t, 1.33F, 1.5F)));
      }

      private float squeeze(float t) {
         return 1.0F - 0.14F * Easing.smooth(KillCreatures.range(t, 1.1F, 1.45F));
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         float open = Easing.outCubic(KillCreatures.range(t, 0.0F, 0.35F)) * (1.0F - Easing.smooth(KillCreatures.range(t, 3.3F, 4.2F)));
         float spin = t * 1.3F + 2.8F * Math.max(0.0F, t - 1.45F) - 2.4F * Math.max(0.0F, t - 2.5F - 0.2F);
         KillCreatures.water(c, this.base, 2.4F * this.s * open, t, KillCreatures.ABYSS, this.rip, spin);
         float down = this.sink(t);
         float up = this.lift(t);
         float sq = this.squeeze(t);
         if (t < 2.5F) {
            float grab = Easing.smooth(KillCreatures.range(t, 0.8F, 1.45F));
            float trapped = Easing.smooth(KillCreatures.range(t, 1.45F, 2.5F));
            double sway = Math.sin(t * 13.0F) * this.s * 0.034 * grab;
            this.victim
               .draw(
                  c,
                  this.b.origin.add(sway, up - down, 0.0),
                  1.0F - 0.09F * grab,
                  grab * 0.1F,
                  0.2F * grab,
                  0.2F * trapped,
                  0.73F * grab,
                  this.base.y - 0.014
               );
         }

         this.head(c, t);
         if (t < 2.6F) {
            for (int a = 0; a < 5; a++) {
               this.arm(c, a, t, down, up, sq);
            }
         }

         if (!this.grabbed && t >= 1.1F) {
            this.grabbed = true;
            CameraFx.shake(0.35F * this.k.shake());
         }

         if (t > 1.1F && t < 1.45F && t - this.lastRing > 0.22F) {
            this.lastRing = t;
            int a = KillCreatures.R.nextInt(5);
            this.rip
               .add(
                  this.base.x + Math.cos(this.angle[a]) * 0.95 * this.s,
                  this.base.z + Math.sin(this.angle[a]) * 0.95 * this.s,
                  t,
                  0.55F * this.s
               );
         }

         if (!this.pulled && t >= 1.45F) {
            this.pulled = true;
            this.rip.add(this.base.x, this.base.z, t, 1.9F * this.s);
            KillCreatures.splash(this.base, this.s, 40, 5.0F, -11912592);
            CameraFx.shake(0.5F * this.k.shake());
         }

         if (!this.under && t >= 2.5F) {
            this.under = true;
            this.rip.add(this.base.x, this.base.z, t, 1.5F * this.s);
            KillCreatures.splash(this.base, this.s, 30, 3.5F, -11912592);
         }

         if (t > 1.45F && t < 3.6F && KillCreatures.R.nextFloat() < c.dt * 30.0F) {
            double a = KillCreatures.R.nextDouble() * Math.PI * 2.0;
            double rr = KillCreatures.R.nextDouble() * 1.2 * this.s;
            Fx.spawn()
               .at(this.base.x + Math.cos(a) * rr, this.base.y + 0.04, this.base.z + Math.sin(a) * rr)
               .vel(0.0, 0.6 + KillCreatures.R.nextDouble(), 0.0)
               .gravity(2.0F)
               .sprite(Sprite.SQUARE)
               .additive(false)
               .size(0.07F * this.s, 0.1F * this.s)
               .life(0.5F)
               .color(-4609824)
               .fade(0.1F, 0.3F);
         }
      }

      private void head(Shapes.Ctx c, float t) {
         float rise = Easing.outCubic(KillCreatures.range(t, 0.3F, 0.85F));
         float gone = Easing.smooth(KillCreatures.range(t, 1.45F, 2.0F));
         if (!this.headUp && t >= 0.4F) {
            this.headUp = true;
            this.rip.add(this.headAt.x, this.headAt.z, t, 1.1F * this.s);
            KillCreatures.splash(this.headAt, this.s * 0.8F, 18, 3.0F, -11912592);
         }

         if (!this.headDown && t >= 1.6500001F) {
            this.headDown = true;
            this.rip.add(this.headAt.x, this.headAt.z, t, 1.2F * this.s);
         }

         if (!(rise <= 0.0F) && !(gone >= 1.0F)) {
            float glare = Easing.smooth(KillCreatures.range(t, 0.90000004F, 1.2F)) * (1.0F - gone);
            float hs = this.s * 1.5F;
            float y = KillCreatures.lerp(-20.0F, 2.5F + 0.6F * (float)Math.sin(t * 2.6F), rise) - 22.0F * gone;
            Vec3d p = new Vec3d(this.headAt.x, this.base.y + y * 0.0625F * hs, this.headAt.z);
            float[] m = KillCreatures.euler(this.headYaw, 0.18F * glare, 0.06F * (float)Math.sin(t * 1.7F));
            boolean shut = t > 0.95F && t < 1.06F;
            (shut ? BLINK : HEAD).draw(c, p, m, hs, 1.0F);
            if (!shut && glare > 0.01F) {
               for (int sg = -1; sg <= 1; sg += 2) {
                  Vec3d e = KillCreatures.at(p, m, hs, sg * 5.0F, 3.5F, EZ + 3.1F + 0.6F);
                  if (e.y > this.base.y) {
                     c.sprite(Sprite.GLOW, e.x, e.y, e.z, 0.3F * this.s, 0.0F, Colors.fade(-19398, 0.55F * glare));
                  }
               }
            }
         }
      }

      private void arm(Shapes.Ctx c, int a, float t, float down, float up, float sq) {
         float start = 0.15F + a * 0.07F;
         float g = Easing.outCubic(KillCreatures.range(t, start, start + 0.55F));
         if (!(g <= 0.001F)) {
            double ca = Math.cos(this.angle[a]);
            double sa = Math.sin(this.angle[a]);
            Vec3d in = new Vec3d(-ca, 0.0, -sa);
            Vec3d root = this.base.add(ca * 0.95 * this.s, -0.12 * this.s - this.len * (1.0F - g) - down, sa * 0.95 * this.s);
            if (!this.out[a] && g > 0.08F) {
               this.out[a] = true;
               this.rip.add(root.x, root.z, t, 0.75F * this.s);
               KillCreatures.splash(new Vec3d(root.x, this.base.y, root.z), this.s * 0.5F, 10, 3.0F, -11912592);
            }

            float w = Easing.smooth(KillCreatures.range(t, 0.8F + a * 0.04F, 1.22F + a * 0.04F));
            float pulse = t > 1.25F ? 0.06F * (float)Math.sin(t * 22.0F + a * 1.3F) : 0.0F;
            float lean = 0.12F * (float)Math.sin(t * 3.1F + this.sway[a]);
            Vec3d touch = new Vec3d(
               this.base.x + ca * this.rho * sq, this.base.y + this.wrapY[a] + up - down, this.base.z + sa * this.rho * sq
            );
            Vec3d ctrl = new Vec3d(root.x - ca * 0.1 * this.s, touch.y + 0.2 * this.s, root.z - sa * 0.1 * this.s);
            Vec3d[] pts = new Vec3d[19];
            Vec3d[] sides = new Vec3d[19];
            float[] r = new float[19];
            double ds = this.len / 18.0F;
            Vec3d loose = root;

            for (int i = 0; i <= 18; i++) {
               float u = i / 18.0F;
               r[i] = this.s * (0.16F * (float)Math.pow(1.0F - u, 0.8F) + 0.032F) * (1.0F + pulse);
               Vec3d ln = in;
               if (i > 0) {
                  float uu = (i - 0.5F) / 18.0F;
                  double th = (Math.PI / 2) + lean + 1.2 * Math.pow(uu, 2.4) + 0.2 * Math.sin(t * 4.0 + uu * 6.0F + this.sway[a]);
                  loose = loose.add(in.multiply(Math.cos(th) * ds)).add(KillCreatures.UP.multiply(Math.sin(th) * ds));
                  ln = in.multiply(Math.sin(th)).subtract(KillCreatures.UP.multiply(Math.cos(th)));
               }

               Vec3d wp;
               Vec3d wn;
               if (u <= 0.42F) {
                  double v = u / 0.42F;
                  double iv = 1.0 - v;
                  wp = root.multiply(iv * iv).add(ctrl.multiply(2.0 * v * iv)).add(touch.multiply(v * v));
                  wn = new Vec3d(this.base.x - wp.x, 0.0, this.base.z - wp.z);
               } else {
                  double v = (u - 0.42F) / 0.58000004F;
                  double ph = this.angle[a] + this.turn[a] * v;
                  double rr = this.rho * sq * (1.0 - 0.12 * v);
                  wp = new Vec3d(this.base.x + Math.cos(ph) * rr, touch.y - v * 0.2 * this.h, this.base.z + Math.sin(ph) * rr);
                  wn = new Vec3d(-Math.cos(ph), 0.0, -Math.sin(ph));
               }

               if (wn.lengthSquared() < 1.0E-6) {
                  wn = in;
               }

               pts[i] = loose.add(wp.subtract(loose).multiply(w));
               sides[i] = ln.normalize().multiply(1.0F - w).add(wn.normalize().multiply(w));
            }

            int arm = a;
            KillCreatures.chain(
               c,
               pts,
               r,
               sides,
               0.0625F * this.s * 1.5F,
               (f, ux, vx, nu, nv) -> {
                  int skin = Colors.lerp(-10610380, -4434321, KillCreatures.segment / 18.0F);
                  if (f == 0) {
                     if (nu < 3 || ux != 0 && ux != nu - 1) {
                        if ((vx + KillCreatures.segment) % 2 != 0) {
                           return KillCreatures.grain(-732970, ux, vx, KillCreatures.segment * 7 + arm);
                        } else {
                           return nu >= 3 && ux == nu / 2 ? -6668456 : -2386266;
                        }
                     } else {
                        return KillCreatures.grain(Colors.lerp(skin, -732970, 0.6F), ux, vx, KillCreatures.segment);
                     }
                  } else if ((f == 4 || f == 5) && ux == nu - 1 && nu >= 2) {
                     return KillCreatures.grain(Colors.lerp(skin, -732970, 0.45F), ux, vx, KillCreatures.segment);
                  } else {
                     return (KillCreatures.hash(ux, vx, KillCreatures.segment * 31 + f + arm * 101) & 0xFF) < 34
                        ? KillCreatures.grain(Colors.lerp(skin, -12973026, 0.6F), ux, vx, KillCreatures.segment)
                        : KillCreatures.grain(skin, ux, vx, KillCreatures.segment + f);
                  }
               },
               1.0F
            );
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Mimic extends Shapes.Shape {
      static final float DUR = 3.1F;
      static final float RISE = 0.3F;
      static final float LUNGE = 0.95F;
      static final float BITE = 1.2F;
      static final float BURP = 1.95F;
      static final float SINK = 2.35F;
      private static final float SIZE = 1.35F;
      private static final float[] HOPS = new float[]{0.42F, 0.6F, 0.64F, 0.82F, 0.95F, 1.2F};
      private static final float HINGE_Y = 10.0F;
      private static final float HINGE_Z = -7.0F;
      private static final KillCreatures.Model BOX = new KillCreatures.Model();
      private static final KillCreatures.Model LID = new KillCreatures.Model();
      private static final int PLANK = -6526154;
      private static final int SEAM = -9550302;
      private static final int TRIM = -11652584;
      private static final int IRON = -9473931;
      private static final int RIVET = -12237237;
      private static final int RIM = -10601186;
      private static final int FLESH = -9824734;
      private static final int GUM = -6408890;
      private static final int TOOTH = -856353;
      private static final int EYE = -11718;
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final KillVictim victim;
      final Vec3d base;
      final Vec3d start;
      final Vec3d[] stops;
      final float s;
      final float h;
      final float yaw;
      final boolean[] landed = new boolean[3];
      boolean risen;
      boolean bitten;
      boolean burped;
      boolean sunk;

      private static int part(int x, int y, int z) {
         if (x >= -7 && x < 7 && z >= -7 && z < 7 && y >= 0 && y < 15) {
            boolean hollow = x >= -5 && x < 5 && z >= -5 && z < 5;
            if (y < 10) {
               return hollow && y >= 4 ? 0 : 1;
            } else {
               return hollow && y < 13 ? 0 : 2;
            }
         } else {
            return 0;
         }
      }

      private static int wood(int f, int x, int y, int z, int bottom, int top) {
         boolean corner = (x == -7 || x == 6) && (z == -7 || z == 6);
         if (corner && f != 2 && f != 3) {
            return y % 3 == 1 ? -12237237 : -9473931;
         } else if (y == bottom || y == top) {
            return -11652584;
         } else if (f != 2 && f != 3) {
            return Math.floorMod(y, 3) == 0 ? -9550302 : plank(y / 3 + (f < 2 ? 7 : 0));
         } else if (x != -7 && x != 6 && z != -7 && z != 6) {
            return Math.floorMod(z, 4) == 0 ? -9550302 : plank(z / 4);
         } else {
            return -11652584;
         }
      }

      private static int plank(int i) {
         return KillCreatures.mul(-6526154, 0.9F + 0.18F * ((KillCreatures.hash(i, 3, 5) & 0xFF) / 255.0F));
      }

      private static boolean inward(int f, int x, int y, int z) {
         int nx = x + (f == 0 ? 1 : (f == 1 ? -1 : 0));
         int ny = y + (f == 2 ? 1 : (f == 3 ? -1 : 0));
         int nz = z + (f == 4 ? 1 : (f == 5 ? -1 : 0));
         return nx >= -5 && nx < 5 && nz >= -5 && nz < 5 && ny >= 4 && ny < 13;
      }

      private static KillCreatures.Skin teeth(int phase, boolean down) {
         return (f, u, v, nu, nv) -> {
            int k = Math.floorMod(u + phase, 3);
            int row = down ? nv - 1 - v : v;
            return row == 0 ? (k != 2 ? -856353 : 0) : (k == 1 ? -856353 : 0);
         };
      }

      Mimic(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(3.1F);
         this.k = k;
         this.b = k.body();
         this.victim = new KillVictim(this.b, skin);
         this.s = k.s();
         this.h = k.h();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         Vec3d away = k.away();
         float sg = KillCreatures.R.nextBoolean() ? 1.0F : -1.0F;
         Vec3d side = new Vec3d(-away.z * sg, 0.0, away.x * sg).add(away.multiply(-0.35)).normalize();
         this.start = this.base.add(side.multiply(1.9 * this.s));
         this.stops = new Vec3d[]{
            this.start, this.base.add(side.multiply(1.3 * this.s)), this.base.add(side.multiply(0.7 * this.s)), this.base
         };
         this.yaw = KillCreatures.yawOf(this.base.subtract(this.start));
      }

      private Vec3d where(float t, int[] hop) {
         hop[0] = -1;

         for (int i = 0; i < 3; i++) {
            float a = HOPS[i * 2];
            float e = HOPS[i * 2 + 1];
            if (t < a) {
               return this.stops[i];
            }

            if (t < e) {
               hop[0] = i;
               float q = (t - a) / (e - a);
               double high = (i == 2 ? 0.8 : 0.32) * this.s;
               return this.stops[i].add(this.stops[i + 1].subtract(this.stops[i]).multiply(q)).add(0.0, high * 4.0 * q * (1.0F - q), 0.0);
            }
         }

         return this.stops[3];
      }

      private float lid(float t, int hop) {
         if (t < 0.3F) {
            return 0.0F;
         } else if (t < HOPS[0]) {
            return 0.28F * (float)Math.sin(Math.PI * KillCreatures.range(t, 0.3F, HOPS[0]));
         } else if (hop == 0 || hop == 1) {
            return 0.18F * (float)Math.sin(Math.PI * KillCreatures.range(t, HOPS[hop * 2], HOPS[hop * 2 + 1]));
         } else if (t < 0.95F) {
            return 0.0F;
         } else if (t < 1.1500001F) {
            return 1.75F * Easing.outCubic(KillCreatures.range(t, 0.95F, 1.09F));
         } else if (t < 1.2F) {
            return 1.75F * (1.0F - KillCreatures.range(t, 1.1500001F, 1.2F));
         } else {
            return t < 1.95F
               ? 0.06F + 0.16F * (float)Math.abs(Math.sin((t - 1.2F) * 13.0F)) * (1.0F - KillCreatures.range(t, 1.6500001F, 1.95F))
               : 0.7F * (float)Math.sin(Math.PI * KillCreatures.range(t, 1.95F, 2.27F));
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         float cs = this.s * 1.35F;
         int[] hop = new int[1];
         Vec3d p = this.where(t, hop);
         float lid = this.lid(t, hop[0]);
         double rise = 0.9375F * cs * (1.0F - Easing.outCubic(KillCreatures.range(t, 0.0F, 0.3F)) + Easing.smooth(KillCreatures.range(t, 2.35F, 2.85F)));
         float sq = 0.0F;

         for (int i = 0; i < 3; i++) {
            sq += 0.2F * (float)Math.sin(Math.PI * KillCreatures.range(t, HOPS[i * 2 + 1], HOPS[i * 2 + 1] + 0.14F));
         }

         if (hop[0] >= 0) {
            sq -= 0.12F * (float)Math.sin(Math.PI * KillCreatures.range(t, HOPS[hop[0] * 2], HOPS[hop[0] * 2 + 1]));
         }

         float chew = t > 1.2F && t < 1.95F ? (float)Math.sin((t - 1.2F) * 13.0F) : 0.0F;
         float full = t > 1.2F ? 0.08F * (1.0F - KillCreatures.range(t, 1.95F, 2.3500001F)) : 0.0F;
         float pitch = hop[0] == 2 ? -0.35F * (float)Math.sin(Math.PI * KillCreatures.range(t, 0.95F, 1.2F)) : 0.0F;
         float[] m = KillCreatures.mulM(
            KillCreatures.euler(this.yaw, pitch, 0.07F * chew),
            new float[]{1.0F + sq * 0.5F + full, 0.0F, 0.0F, 0.0F, 1.0F - sq + full * 0.5F, 0.0F, 0.0F, 0.0F, 1.0F + sq * 0.5F + full}
         );
         Vec3d at = p.add(0.0, -rise, 0.0);
         if (t < 1.24F) {
            float q = KillCreatures.range(t, 1.0600001F, 1.24F);
            float e = q * q;
            Vec3d mouth = KillCreatures.at(at, m, cs, 0.0F, 7.0F, 0.0F);
            float sizeVictim = 1.0F - 0.96F * e;
            Vec3d chest = this.b.origin.add(0.0, this.b.height * 0.55, 0.0).lerp(mouth, e);
            this.victim
               .draw(
                  c, chest.add(0.0, -this.b.height * sizeVictim * 0.55, 0.0), sizeVictim, 0.39F * e, e * 1.89F, -0.38F * e, q, Double.NEGATIVE_INFINITY
               );
         }

         if (t < 2.8999999F) {
            BOX.draw(c, at, m, cs, 1.0F);
            LID.draw(c, at, m, cs, 1.0F, KillCreatures.pitchX(-lid), 0.0F, 10.0F, -7.0F, 0);
            if (lid > 0.6F) {
               float out = KillCreatures.range(lid, 0.6F, 1.6F);
               float wag = (float)Math.sin(t * 16.0F) * 1.5F;
               float[][] lp = new float[][]{
                  {0.0F, 4.5F, -2.0F},
                  {0.0F, 7.5F, 2.0F},
                  {wag * 0.4F, 10.5F, 5.5F},
                  {wag, 10.0F + 1.5F * out, 7.0F + 3.0F * out},
                  {wag * 1.4F, 8.0F + 3.0F * out, 7.5F + 5.5F * out}
               };
               Vec3d[] pts = new Vec3d[lp.length];
               float[] rad = new float[lp.length];

               for (int i = 0; i < lp.length; i++) {
                  pts[i] = KillCreatures.at(at, m, cs, lp[i][0], lp[i][1], lp[i][2]);
                  rad[i] = cs * 0.0625F * (i == lp.length - 1 ? 1.6F : 2.2F);
               }

               Vec3d side = new Vec3d(m[0], m[3], m[6]);
               KillCreatures.chain(
                  c,
                  pts,
                  rad,
                  side,
                  0.0625F * cs,
                  (f, u, v, nu, nv) -> KillCreatures.grain(u == nu / 2 && f == 2 ? KillCreatures.mul(-2594176, 0.82F) : -2594176, u, v, KillCreatures.segment),
                  1.0F
               );
            }

            if (lid > 0.08F && t < 1.2F) {
               for (int sg = -1; sg <= 1; sg += 2) {
                  Vec3d e = KillCreatures.at(at, m, cs, sg * 2.5F, 10.5F, 5.5F);
                  c.sprite(Sprite.GLOW, e.x, e.y, e.z, 0.22F * cs, 0.0F, Colors.fade(-15814, 0.8F));
               }
            }
         }

         if (!this.risen && t >= 0.02F) {
            this.risen = true;
            dirt(this.start, this.s, 24);
         }

         for (int i = 0; i < 3; i++) {
            if (!this.landed[i] && t >= HOPS[i * 2 + 1] && i < 2) {
               this.landed[i] = true;
               dirt(this.stops[i + 1], this.s * 0.6F, 8);
            }
         }

         if (!this.bitten && t >= 1.2F) {
            this.bitten = true;
            CameraFx.shake(0.5F * this.k.shake());
            dirt(this.base, this.s, 14);
         }

         if (!this.burped && t >= 2.0F) {
            this.burped = true;
            Vec3d mo = KillCreatures.at(at, m, cs, 0.0F, 12.0F, 4.0F);

            for (int i = 0; i < 26; i++) {
               Vec3d d = KillCreatures.randomDir();
               boolean gold = i % 3 != 0;
               Fx.spawn()
                  .at(mo.x, mo.y, mo.z)
                  .vel(d.x * 2.2 * this.s, 2.5 + Math.abs(d.y) * 2.5 * this.s, d.z * 2.2 * this.s)
                  .gravity(9.0F)
                  .drag(0.97F)
                  .sprite(gold ? Sprite.SQUARE : Sprite.SMOKE)
                  .additive(false)
                  .size((gold ? 0.075F : 0.2F) * this.s, (gold ? 0.06F : 0.35F) * this.s)
                  .spin(KillCreatures.R.nextFloat() * 6.0F, 6.0F)
                  .life(gold ? 1.1F : 0.6F)
                  .color(gold ? (KillCreatures.R.nextBoolean() ? -11446 : -1529558) : -2567484)
                  .fade(0.0F, 0.3F)
                  .collide();
            }
         }

         if (!this.sunk && t >= 2.35F) {
            this.sunk = true;
            dirt(this.base, this.s, 22);
         }
      }

      private static void dirt(Vec3d p, float s, int n) {
         for (int i = 0; i < n; i++) {
            double a = KillCreatures.R.nextDouble() * Math.PI * 2.0;
            double v = 0.8 + KillCreatures.R.nextDouble() * 1.8;
            Fx.spawn()
               .at(p.x + Math.cos(a) * 0.5 * s, p.y + 0.05, p.z + Math.sin(a) * 0.5 * s)
               .vel(Math.cos(a) * v * s, (2.5 + KillCreatures.R.nextDouble() * 2.5) * s, Math.sin(a) * v * s)
               .gravity(13.0F)
               .drag(0.97F)
               .sprite(Sprite.SQUARE)
               .additive(false)
               .size((0.07F + KillCreatures.R.nextFloat() * 0.05F) * s, 0.04F * s)
               .spin(KillCreatures.R.nextFloat() * 6.0F, (KillCreatures.R.nextFloat() - 0.5F) * 8.0F)
               .life(0.8F + KillCreatures.R.nextFloat() * 0.4F)
               .color(Colors.lerp(-9745877, -7574971, KillCreatures.R.nextFloat()))
               .fade(0.0F, 0.3F)
               .collide();
         }
      }

      static {
         BOX.solid(-8, 0, -8, 8, 10, 8, KillCreatures.Mimic::part, 1, (f, x, y, z, o) -> {
            if (!inward(f, x, y, z)) {
               if (o == 2) {
                  return -10601186;
               } else if (f == 2) {
                  return -10601186;
               } else {
                  return f == 3 ? -11652584 : wood(f, x, y, z, 0, 9);
               }
            } else {
               return f == 2 ? (Math.abs(x + 0.5F) < 2.0F && z < 3 ? -6408890 : -9824734) : (y >= 8 ? -6408890 : -9824734);
            }
         });
         LID.solid(-8, 10, -8, 8, 15, 8, KillCreatures.Mimic::part, 2, (f, x, y, z, o) -> {
            if (!inward(f, x, y, z)) {
               return o != 1 && f != 3 ? wood(f, x, y, z, 10, 14) : -10601186;
            } else if (f == 3 && (x == -3 || x == -2 || x == 1 || x == 2) && (z == 2 || z == 3)) {
               return (x == -2 || x == 1) && z == 3 ? -14675968 : -11718;
            } else {
               return y <= 11 ? -6408890 : -9824734;
            }
         });
         LID.box(-1.0F, 8.0F, 7.0F, 2, 4, 1, (f, u, v, nu, nv) -> f == 4 && v == 1 && u == 0 ? -14671836 : (f == 4 && v == 1 ? -12237237 : -4604734));
         BOX.box(-5.0F, 10.0F, 4.95F, 10, 2, 0, 16, teeth(0, false), null, 0.0F, 0.0F, 0.0F);
         BOX.box(-5.0F, 10.0F, -4.95F, 10, 2, 0, 16, teeth(1, false), null, 0.0F, 0.0F, 0.0F);
         BOX.box(-4.95F, 10.0F, -5.0F, 0, 2, 10, 1, teeth(2, false), null, 0.0F, 0.0F, 0.0F);
         BOX.box(4.95F, 10.0F, -5.0F, 0, 2, 10, 1, teeth(0, false), null, 0.0F, 0.0F, 0.0F);
         LID.box(-5.0F, 8.0F, 4.85F, 10, 2, 0, 16, teeth(2, true), null, 0.0F, 0.0F, 0.0F);
         LID.box(-5.0F, 8.0F, -4.85F, 10, 2, 0, 16, teeth(0, true), null, 0.0F, 0.0F, 0.0F);
         LID.box(-4.85F, 8.0F, -5.0F, 0, 2, 10, 1, teeth(1, true), null, 0.0F, 0.0F, 0.0F);
         LID.box(4.85F, 8.0F, -5.0F, 0, 2, 10, 1, teeth(2, true), null, 0.0F, 0.0F, 0.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Model {
      float[] v = new float[3072];
      float[] nrm = new float[768];
      int[] col = new int[256];
      int n;

      private void quad(float[] q, float nx, float ny, float nz, int c) {
         if (this.n == this.col.length) {
            this.v = Arrays.copyOf(this.v, this.v.length * 2);
            this.nrm = Arrays.copyOf(this.nrm, this.nrm.length * 2);
            this.col = Arrays.copyOf(this.col, this.col.length * 2);
         }

         System.arraycopy(q, 0, this.v, this.n * 12, 12);
         this.nrm[this.n * 3] = nx;
         this.nrm[this.n * 3 + 1] = ny;
         this.nrm[this.n * 3 + 2] = nz;
         this.col[this.n++] = c;
      }

      KillCreatures.Model solid(int x0, int y0, int z0, int x1, int y1, int z1, KillCreatures.Fill fill, int part, KillCreatures.Paint4 paint) {
         int[][] d = new int[][]{{1, 0, 0}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}, {0, 0, 1}, {0, 0, -1}};

         for (int x = x0; x < x1; x++) {
            for (int y = y0; y < y1; y++) {
               for (int z = z0; z < z1; z++) {
                  if (fill.at(x, y, z) == part) {
                     for (int f = 0; f < 6; f++) {
                        int other = fill.at(x + d[f][0], y + d[f][1], z + d[f][2]);
                        if (other != part) {
                           int c = paint.at(f, x, y, z, other);
                           if (c >>> 24 != 0) {
                              float[] q = switch (f) {
                                 case 0 -> new float[]{x + 1, y, z, x + 1, y, z + 1, x + 1, y + 1, z + 1, x + 1, y + 1, z};
                                 case 1 -> new float[]{x, y, z, x, y, z + 1, x, y + 1, z + 1, x, y + 1, z};
                                 case 2 -> new float[]{x, y + 1, z, x + 1, y + 1, z, x + 1, y + 1, z + 1, x, y + 1, z + 1};
                                 case 3 -> new float[]{x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1};
                                 case 4 -> new float[]{x, y, z + 1, x + 1, y, z + 1, x + 1, y + 1, z + 1, x, y + 1, z + 1};
                                 default -> new float[]{x, y, z, x + 1, y, z, x + 1, y + 1, z, x, y + 1, z};
                              };
                              this.quad(q, d[f][0], d[f][1], d[f][2], tex(c, f, x, y, z));
                           }
                        }
                     }
                  }
               }
            }
         }

         return this;
      }

      KillCreatures.Model column(float y0, int h, float r, float coveredTop, float coveredBottom, KillCreatures.Paint3 paint) {
         int n = (int)Math.ceil(r) + 1;
         int[][] dirs = new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
         int[] faces = new int[]{0, 1, 4, 5};

         for (int x = -n; x < n; x++) {
            for (int z = -n; z < n; z++) {
               if (KillCreatures.inCircle(x, z, r)) {
                  if (!KillCreatures.inCircle(x, z, coveredTop)) {
                     int c = paint.at(2, x, h, z);
                     if (c >>> 24 != 0) {
                        float y = y0 + h;
                        this.quad(new float[]{x, y, z, x + 1, y, z, x + 1, y, z + 1, x, y, z + 1}, 0.0F, 1.0F, 0.0F, tex(c, 2, x, h, z));
                     }
                  }

                  if (!KillCreatures.inCircle(x, z, coveredBottom)) {
                     int c = paint.at(3, x, -1, z);
                     if (c >>> 24 != 0) {
                        this.quad(new float[]{x, y0, z, x + 1, y0, z, x + 1, y0, z + 1, x, y0, z + 1}, 0.0F, -1.0F, 0.0F, tex(c, 3, x, -1, z));
                     }
                  }

                  for (int d = 0; d < 4; d++) {
                     if (!KillCreatures.inCircle(x + dirs[d][0], z + dirs[d][1], r)) {
                        for (int yy = 0; yy < h; yy++) {
                           int c = paint.at(faces[d], x, yy, z);
                           if (c >>> 24 != 0) {
                              float ya = y0 + yy;
                              float yb = ya + 1.0F;

                              float[] q = switch (d) {
                                 case 0 -> new float[]{x + 1, ya, z, x + 1, ya, z + 1, x + 1, yb, z + 1, x + 1, yb, z};
                                 case 1 -> new float[]{x, ya, z, x, ya, z + 1, x, yb, z + 1, x, yb, z};
                                 case 2 -> new float[]{x, ya, z + 1, x + 1, ya, z + 1, x + 1, yb, z + 1, x, yb, z + 1};
                                 default -> new float[]{x, ya, z, x + 1, ya, z, x + 1, yb, z, x, yb, z};
                              };
                              this.quad(q, dirs[d][0], 0.0F, dirs[d][1], tex(c, faces[d], x, yy, z));
                           }
                        }
                     }
                  }
               }
            }
         }

         return this;
      }

      private static int tex(int c, int f, int x, int y, int z) {
         return c >>> 24 == 255 ? KillCreatures.grain(c, x * 3 + f, y, z) : c;
      }

      KillCreatures.Model box(float x0, float y0, float z0, int w, int h, int d, KillCreatures.Skin skin) {
         return this.box(x0, y0, z0, w, h, d, 63, skin, null, 0.0F, 0.0F, 0.0F);
      }

      KillCreatures.Model box(float x0, float y0, float z0, int w, int h, int d, int faces, KillCreatures.Skin skin, float[] rot, float px, float py, float pz) {
         float x1 = x0 + w;
         float y1 = y0 + h;
         float z1 = z0 + d;

         for (int f = 0; f < 6; f++) {
            if ((faces & 1 << f) != 0) {
               float ax = 0.0F;
               float ay = 0.0F;
               float az = 0.0F;
               float bx = 0.0F;
               float by = 0.0F;
               float bz = 0.0F;
               float nx = 0.0F;
               float ny = 0.0F;
               float nz = 0.0F;
               float ox;
               float oy;
               float oz;
               int nu;
               int nv;
               switch (f) {
                  case 0:
                  case 1:
                     ox = f == 0 ? x1 : x0;
                     oy = y0;
                     oz = z0;
                     az = 1.0F;
                     by = 1.0F;
                     nu = d;
                     nv = h;
                     nx = f == 0 ? 1.0F : -1.0F;
                     break;
                  case 2:
                  case 3:
                     ox = x0;
                     oy = f == 2 ? y1 : y0;
                     oz = z0;
                     ax = 1.0F;
                     bz = 1.0F;
                     nu = w;
                     nv = d;
                     ny = f == 2 ? 1.0F : -1.0F;
                     break;
                  default:
                     ox = x0;
                     oy = y0;
                     oz = f == 4 ? z1 : z0;
                     ax = 1.0F;
                     by = 1.0F;
                     nu = w;
                     nv = h;
                     nz = f == 4 ? 1.0F : -1.0F;
               }

               float[] rn = rot == null ? new float[]{nx, ny, nz} : turn(rot, nx, ny, nz, 0.0F, 0.0F, 0.0F);

               for (int u = 0; u < nu; u++) {
                  for (int vv = 0; vv < nv; vv++) {
                     int c = skin.at(f, u, vv, nu, nv);
                     if (c >>> 24 != 0) {
                        if (c >>> 24 == 255) {
                           c = KillCreatures.grain(c, f * 97 + u, vv, (int)(x0 * 7.0F + y0 * 13.0F + z0 * 17.0F));
                        }

                        float[] q = new float[12];
                        float[][] corners = new float[][]{{u, vv}, {u + 1, vv}, {u + 1, vv + 1}, {u, vv + 1}};

                        for (int k = 0; k < 4; k++) {
                           float cu = corners[k][0];
                           float cv = corners[k][1];
                           float qx = ox + ax * cu + bx * cv;
                           float qy = oy + ay * cu + by * cv;
                           float qz = oz + az * cu + bz * cv;
                           if (rot != null) {
                              float[] t = turn(rot, qx - px, qy - py, qz - pz, px, py, pz);
                              qx = t[0];
                              qy = t[1];
                              qz = t[2];
                           }

                           q[k * 3] = qx;
                           q[k * 3 + 1] = qy;
                           q[k * 3 + 2] = qz;
                        }

                        this.quad(q, rn[0], rn[1], rn[2], c);
                     }
                  }
               }
            }
         }

         return this;
      }

      private static float[] turn(float[] r, float x, float y, float z, float ox, float oy, float oz) {
         return new float[]{ox + r[0] * x + r[1] * y + r[2] * z, oy + r[3] * x + r[4] * y + r[5] * z, oz + r[6] * x + r[7] * y + r[8] * z};
      }

      void draw(Shapes.Ctx c, Vec3d p, float[] m, float s, float alpha) {
         this.draw(c, p, m, s, alpha, null, 0.0F, 0.0F, 0.0F, 0);
      }

      void draw(Shapes.Ctx c, Vec3d p, float[] m, float s, float alpha, float[] local, float ox, float oy, float oz, int tint) {
         if (!(alpha <= 0.01F) && !(s <= 0.001F)) {
            float[] mm = local == null ? m : KillCreatures.mulM(m, local);
            float k = s * 0.0625F;
            float ta = (tint >>> 24) / 255.0F;
            double[] w = new double[12];

            for (int i = 0; i < this.n; i++) {
               int o = i * 12;

               for (int j = 0; j < 4; j++) {
                  float lx = this.v[o + j * 3];
                  float ly = this.v[o + j * 3 + 1];
                  float lz = this.v[o + j * 3 + 2];
                  if (local != null) {
                     float dx = lx - ox;
                     float dy = ly - oy;
                     float dz = lz - oz;
                     lx = ox + local[0] * dx + local[1] * dy + local[2] * dz;
                     ly = oy + local[3] * dx + local[4] * dy + local[5] * dz;
                     lz = oz + local[6] * dx + local[7] * dy + local[8] * dz;
                  }

                  w[j * 3] = p.x + k * (m[0] * lx + m[1] * ly + m[2] * lz);
                  w[j * 3 + 1] = p.y + k * (m[3] * lx + m[4] * ly + m[5] * lz);
                  w[j * 3 + 2] = p.z + k * (m[6] * lx + m[7] * ly + m[8] * lz);
               }

               float nx = this.nrm[i * 3];
               float ny = this.nrm[i * 3 + 1];
               float nz = this.nrm[i * 3 + 2];
               float wx = mm[0] * nx + mm[1] * ny + mm[2] * nz;
               float wy = mm[3] * nx + mm[4] * ny + mm[5] * nz;
               float wz = mm[6] * nx + mm[7] * ny + mm[8] * nz;
               int cc = this.col[i];
               if (ta > 0.01F) {
                  cc = Colors.lerp(cc, tint | 0xFF000000, ta) & 16777215 | cc & 0xFF000000;
               }

               cc = KillCreatures.mul(cc, KillCreatures.shade(wx, wy, wz));
               if (alpha < 0.999F) {
                  cc = Colors.fade(cc, alpha);
               }

               c.quad(w[0], w[1], w[2], w[3], w[4], w[5], w[6], w[7], w[8], w[9], w[10], w[11], cc);
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class NinjaFrog extends Shapes.Shape {
      static final float DUR = 2.6F;
      static final float APPEAR = 0.04F;
      static final float LICK = 0.55F;
      static final float HIT = 0.7F;
      static final float GULP = 1.0F;
      static final float VANISH = 1.85F;
      private static final float SIZE = 1.6F;
      private static final float AT = 1.85F;
      private static final float MOUTH_Y = 6.0F;
      private static final float HINGE_Z = -6.0F;
      private static final float KNOT_Y = 8.7F;
      private static final float KNOT_Z = -5.8F;
      private static final KillCreatures.Model LOWER = new KillCreatures.Model();
      private static final KillCreatures.Model UPPER = new KillCreatures.Model();
      private static final KillCreatures.Model TAILS = new KillCreatures.Model();
      private static final int GREEN = -10506690;
      private static final int BACK = -12153042;
      private static final int SPOT = -13669854;
      private static final int BELLY = -1645938;
      private static final int FLESH = -7459004;
      private static final int THROAT = -12972520;
      private static final int PINK = -1738609;
      private static final int WHITE = -723734;
      private static final int PUPIL = -15724528;
      private static final int CLOTH = -13950138;
      private static final int CLOTH_DARK = -15002064;
      private static final int METAL = -4011567;
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final KillVictim victim;
      final Vec3d base;
      final Vec3d at;
      final Vec3d chest;
      final float s;
      final float h;
      final float yaw;
      boolean appeared;
      boolean hit;
      boolean gulped;
      boolean burped;
      boolean vanished;

      private static boolean in(float x, float y, float z, float cx, float cy, float cz, float rx, float ry, float rz) {
         float a = (x - cx) / rx;
         float b = (y - cy) / ry;
         float c = (z - cz) / rz;
         return a * a + b * b + c * c <= 1.0F;
      }

      private static int eye(float x, float y, float z) {
         for (int sg = -1; sg <= 1; sg += 2) {
            if (in(x, y, z, sg * 3.6F, 11.2F, 4.2F, 2.6F, 2.6F, 2.6F)) {
               return sg;
            }
         }

         return 0;
      }

      private static int part(int x, int y, int z) {
         if (y < 0) {
            return 0;
         } else {
            float cx = x + 0.5F;
            float cy = y + 0.5F;
            float cz = z + 0.5F;
            float ax = Math.abs(cx);
            boolean frog = in(cx, cy, cz, 0.0F, 5.0F, -1.0F, 7.0F, 5.0F, 7.5F)
               || in(cx, cy, cz, 0.0F, 7.5F, 3.0F, 6.5F, 4.2F, 5.5F)
               || in(ax, cy, cz, 6.2F, 3.0F, -2.5F, 2.8F, 3.0F, 5.0F)
               || in(ax, cy, cz, 4.0F, 1.5F, 5.6F, 1.4F, 1.8F, 1.4F)
               || eye(cx, cy, cz) != 0;
            if (!frog) {
               return 0;
            } else {
               return cy >= 6.0F ? 2 : 1;
            }
         }
      }

      NinjaFrog(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(2.6F);
         this.k = k;
         this.b = k.body();
         this.victim = new KillVictim(this.b, skin);
         this.s = k.s();
         this.h = k.h();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         Vec3d away = k.away();
         float sg = KillCreatures.R.nextBoolean() ? 1.0F : -1.0F;
         this.at = this.base.add(-away.z * sg * 1.85F * this.s, 0.0, away.x * sg * 1.85F * this.s);
         this.yaw = KillCreatures.yawOf(this.base.subtract(this.at));
         this.chest = this.base.add(0.0, this.h * 0.55, 0.0);
      }

      private float open(float t) {
         if (t < 0.5F) {
            return 0.0F;
         } else if (t < 0.96F) {
            return 0.5F * Easing.outCubic(KillCreatures.range(t, 0.5F, 0.57F));
         } else {
            return t < 1.0F ? 0.5F * (1.0F - KillCreatures.range(t, 0.96F, 1.0F)) : 0.25F * (float)Math.sin(Math.PI * KillCreatures.range(t, 1.38F, 1.6F));
         }
      }

      private float reach(float t) {
         if (t < 0.55F) {
            return 0.0F;
         } else {
            return t < 0.7F ? Easing.outCubic(KillCreatures.range(t, 0.55F, 0.7F)) : 1.0F - (float)Math.pow(KillCreatures.range(t, 0.75F, 1.0F), 2.0);
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         if (!this.appeared && t >= 0.04F) {
            this.appeared = true;
            KillCreatures.smoke(this.at, this.s * 1.2F, 26);
         }

         float fs = this.s * 1.6F;
         float pop = Easing.outBack(KillCreatures.range(t, 0.04F, 0.29F));
         float sy = 1.0F + 0.03F * (float)Math.sin(t * 9.0F);
         float sx = 1.0F;
         sy -= 0.14F * (float)Math.sin(Math.PI * KillCreatures.range(t, 0.35000002F, 0.6F));
         float gulp = (float)Math.sin(Math.PI * KillCreatures.range(t, 1.0F, 1.3F));
         sx += 0.16F * gulp;
         sy += 0.1F * gulp;
         sy -= 0.18F * (float)Math.sin(Math.PI * KillCreatures.range(t, 1.45F, 1.63F));
         float jump = KillCreatures.range(t, 1.63F, 1.85F);
         double lift = jump > 0.0F ? 1.3 * this.s * Math.sin((Math.PI / 2) * jump) : 0.0;
         float flip = (float)((-Math.PI * 2) * Easing.smooth(jump));
         float[] m = KillCreatures.mulM(
            KillCreatures.euler(this.yaw, 0.0F, 0.0F), new float[]{sx * pop, 0.0F, 0.0F, 0.0F, sy * pop, 0.0F, 0.0F, 0.0F, sx * pop}
         );
         Vec3d p = this.at.add(0.0, lift, 0.0);
         if (flip != 0.0F) {
            float[] turn = KillCreatures.pitchX(flip);
            Vec3d mid = KillCreatures.at(p, m, fs, 0.0F, 6.0F, 0.0F);
            m = KillCreatures.mulM(m, turn);
            p = mid.subtract(KillCreatures.at(Vec3d.ZERO, m, fs, 0.0F, 6.0F, 0.0F));
         }

         Vec3d mouth = KillCreatures.at(p, m, fs, 0.0F, 5.5F, 7.0F);
         if (t < 1.0F) {
            float e = t < 0.75F ? 0.0F : (float)Math.pow(KillCreatures.range(t, 0.75F, 1.0F), 2.0);
            Vec3d tip = this.chest.add(mouth.subtract(this.chest).multiply(e));
            float keep = 1.0F - 0.94F * e;
            float grab = Easing.smooth(KillCreatures.range(t, 0.7F, 0.78F));
            this.victim
               .draw(c, tip.add(0.0, -this.b.height * 0.55F * keep, 0.0), keep, e * 0.59F, 1.56F * e, 0.31F * e, grab, Double.NEGATIVE_INFINITY);
         }

         if (t < 1.85F && pop > 0.01F) {
            float open = this.open(t);
            float[] lid = KillCreatures.pitchX(-open);
            LOWER.draw(c, p, m, fs, 1.0F);
            UPPER.draw(c, p, m, fs, 1.0F, lid, 0.0F, 6.0F, -6.0F, 0);
            float[] wave = KillCreatures.yawY(0.25F * (float)Math.sin(t * 13.0F));
            float dy = 2.6999998F;
            float dz = 0.19999981F;
            float ky = 6.0F + lid[4] * dy + lid[5] * dz;
            float kz = -6.0F + lid[7] * dy + lid[8] * dz;
            Vec3d p2 = KillCreatures.at(p, m, fs, 0.0F, ky - 8.7F, kz - -5.8F);
            TAILS.draw(c, p2, m, fs, 1.0F, KillCreatures.mulM(lid, wave), 0.0F, 8.7F, -5.8F, 0);
            float r = this.reach(t);
            if (r > 0.01F) {
               Vec3d tip = mouth.add(this.chest.subtract(mouth).multiply(r));
               int n = 12;
               Vec3d[] pts = new Vec3d[n + 1];
               float[] rad = new float[n + 1];
               double len = tip.subtract(mouth).length();

               for (int i = 0; i <= n; i++) {
                  double u = (double)i / n;
                  double sag = len * 0.07 * Math.sin(Math.PI * u) * (t < 0.7F ? 1.0 - KillCreatures.range(t, 0.55F, 0.7F) * 0.5 : 0.5);
                  pts[i] = mouth.add(tip.subtract(mouth).multiply(u)).add(0.0, -sag, 0.0);
                  rad[i] = this.s * (i >= n - 1 ? 0.085F : 0.045F);
               }

               Vec3d side = tip.subtract(mouth).crossProduct(KillCreatures.UP);
               KillCreatures.chain(
                  c,
                  pts,
                  rad,
                  side.lengthSquared() < 1.0E-6 ? new Vec3d(1.0, 0.0, 0.0) : side.normalize(),
                  0.0625F * this.s,
                  (f, ux, v, nu, nv) -> KillCreatures.grain(
                     KillCreatures.segment >= n - 1
                        ? KillCreatures.mul(-1738609, 1.08F)
                        : (ux == nu / 2 && f == 2 ? KillCreatures.mul(-1738609, 0.85F) : -1738609),
                     ux,
                     v,
                     KillCreatures.segment
                  ),
                  1.0F
               );
            }
         }

         if (!this.hit && t >= 0.7F) {
            this.hit = true;
            CameraFx.shake(0.25F * this.k.shake());
            KillCreatures.splash(this.chest, this.s * 0.5F, 10, 1.5F, -1738609);
         }

         if (!this.gulped && t >= 1.0F) {
            this.gulped = true;
            CameraFx.shake(0.35F * this.k.shake());
         }

         if (!this.burped && t >= 1.42F) {
            this.burped = true;
            Vec3d mo = KillCreatures.at(p, m, fs, 0.0F, 7.0F, 9.0F);

            for (int i = 0; i < 6; i++) {
               Fx.spawn()
                  .at(mo.x, mo.y, mo.z)
                  .vel((KillCreatures.R.nextFloat() - 0.5F) * 0.6F, 0.6F + KillCreatures.R.nextFloat() * 0.5F, (KillCreatures.R.nextFloat() - 0.5F) * 0.6F)
                  .drag(0.9F)
                  .gravity(-0.4F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size(0.12F * this.s, 0.3F * this.s)
                  .life(0.6F)
                  .color(-2234168)
                  .fade(0.05F, 0.4F);
            }
         }

         if (!this.vanished && t >= 1.85F) {
            this.vanished = true;
            KillCreatures.smoke(this.at.add(0.0, 1.3 * this.s, 0.0), this.s * 1.3F, 30);

            for (int i = 0; i < 10; i++) {
               Vec3d d = KillCreatures.randomDir();
               Fx.spawn()
                  .at(this.at.x, this.at.y + 1.3 * this.s, this.at.z)
                  .vel(d.x * 3.0 * this.s, d.y * 2.0 * this.s + 1.0, d.z * 3.0 * this.s)
                  .gravity(4.0F)
                  .drag(0.95F)
                  .sprite(Sprite.SQUARE)
                  .additive(false)
                  .size(0.07F * this.s, 0.05F * this.s)
                  .spin(KillCreatures.R.nextFloat() * 6.0F, 8.0F)
                  .life(0.9F)
                  .color(KillCreatures.R.nextBoolean() ? -10506690 : -12615894)
                  .fade(0.0F, 0.4F)
                  .collide();
            }
         }
      }

      static {
         LOWER.solid(-10, 0, -10, 10, 7, 10, KillCreatures.NinjaFrog::part, 1, (f, x, y, z, o) -> {
            float cx = x + 0.5F;
            float cy = y + 0.5F;
            float cz = z + 0.5F;
            if (o == 2) {
               return cz > 0.0F ? (Math.abs(cx) < 1.5F ? -1738609 : -7459004) : -12972520;
            } else if (f == 3) {
               return -1645938;
            } else if (cz > 1.5F && cy < 5.0F && Math.abs(cx) < 4.5F && !in(Math.abs(cx), cy, cz, 4.0F, 1.5F, 5.6F, 1.4F, 1.8F, 1.4F)) {
               return -1645938;
            } else if (y == 5 && f != 2) {
               return KillCreatures.mul(-10506690, 0.7F);
            } else if ((KillCreatures.hash(Math.floorDiv(x, 2), Math.floorDiv(y, 2), Math.floorDiv(z, 2)) & 7) == 0) {
               return -13669854;
            } else {
               return cz < -1.0F && cy > 4.0F ? -12153042 : -10506690;
            }
         });
         UPPER.solid(-10, 6, -10, 10, 15, 10, KillCreatures.NinjaFrog::part, 2, (f, x, y, z, o) -> {
            float cx = x + 0.5F;
            float cy = y + 0.5F;
            float cz = z + 0.5F;
            if (o == 1) {
               return cz > 0.0F ? -7459004 : -12972520;
            }

            int sg = eye(cx, cy, cz);
            if (sg != 0) {
               float dx = cx - sg * 3.6F;
               float dy = cy - 11.2F;
               float dz = cz - 4.2F;
               if (dy > 1.1F - dx * sg * 0.3F) {
                  return -10506690;
               } else if (dz > 1.3F && Math.abs(dy + 0.2F) < 0.9F && Math.abs(dx) < 1.3F) {
                  return dy > 0.3F && dx * sg < 0.0F ? -723734 : -15724528;
               } else {
                  return dz > -1.0F ? -723734 : -10506690;
               }
            } else if (cy > 8.0F && cy < 9.6F && f != 2 && f != 3) {
               if (cz > 5.0F && Math.abs(cx) < 1.8F) {
                  return Math.abs(cx) > 1.0F ? KillCreatures.mul(-4011567, 0.75F) : -4011567;
               } else {
                  return (x + z) % 4 == 0 ? -15002064 : -13950138;
               }
            } else if ((KillCreatures.hash(Math.floorDiv(x, 2), Math.floorDiv(y, 2), Math.floorDiv(z, 2)) & 7) == 0) {
               return -13669854;
            } else {
               return cz < -1.0F ? -12153042 : -10506690;
            }
         });

         for (int sgn = -1; sgn <= 1; sgn += 2) {
            float[] rot = KillCreatures.yawY(sgn * 0.28F);
            TAILS.box(sgn * 0.5F, 7.7F, -12.8F, 0, 2, 7, 1, (f, u, v, nu, nv) -> {
               boolean in = u >= 4 || (u >= 2 ? v == 1 : v == 0);
               return in ? (u % 3 == 0 ? -15002064 : -13950138) : 0;
            }, rot, 0.0F, 8.7F, -5.8F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   interface Paint3 {
      int at(int var1, int var2, int var3, int var4);
   }

   @Environment(EnvType.CLIENT)
   interface Paint4 {
      int at(int var1, int var2, int var3, int var4, int var5);
   }

   @Environment(EnvType.CLIENT)
   static final class Ripples {
      private static final int N = 24;
      final double[] x = new double[24];
      final double[] z = new double[24];
      final float[] t0 = new float[24];
      final float[] size = new float[24];
      private int next;

      Ripples() {
         Arrays.fill(this.t0, -99.0F);
      }

      void add(double px, double pz, float t, float size) {
         int i = this.next++ % 24;
         this.x[i] = px;
         this.z[i] = pz;
         this.t0[i] = t;
         this.size[i] = size;
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Rocket extends Shapes.Shape {
      static final float DUR = 4.4F;
      static final float EMERGE = 0.5F;
      static final float LAUNCH = 1.2F;
      static final float BURST = 2.75F;
      private static final float TOP = 28.0F;
      private static final KillCreatures.Model BODY = new KillCreatures.Model();
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final KillVictim victim;
      final Vec3d base;
      final float s;
      final float yaw;
      boolean launched;
      boolean burst;
      float lastSmoke;

      Rocket(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(4.4F);
         this.k = k;
         this.b = k.body();
         this.victim = new KillVictim(this.b, skin);
         this.s = k.s();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         Vec3d a = k.away();
         this.yaw = KillCreatures.yawOf(new Vec3d(-a.x, 0.0, -a.z));
      }

      private float lift(float t) {
         float height = 2.0625F * this.s;
         if (t < 0.5F) {
            return -height * (1.0F - Easing.outCubic(t / 0.5F));
         }

         if (t < 1.2F) {
            return 0.0F;
         }

         float q = t - 1.2F;
         return (2.2F * q + 9.0F * q * q) * this.s;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         if (!(t >= 2.75F)) {
            float y = this.lift(t) + 0.25F * this.s;
            float shakeX = 0.0F;
            float shakeZ = 0.0F;
            if (t > 0.5F && t < 1.5F) {
               float jit = 0.025F * this.s * KillCreatures.range(t, 0.5F, 1.2F);
               shakeX = (KillCreatures.R.nextFloat() - 0.5F) * jit;
               shakeZ = (KillCreatures.R.nextFloat() - 0.5F) * jit;
            }

            float tip = t > 1.2F ? 0.12F * (float)Math.sin((t - 1.2F) * 2.2F) * KillCreatures.range(t, 1.2F, 1.8000001F) : 0.0F;
            float[] m = KillCreatures.euler(this.yaw, tip, 0.04F * (float)Math.sin(t * 3.0F));
            Vec3d p = this.base.add(shakeX, y, shakeZ);
            BODY.draw(c, p, m, this.s, 1.0F);
            Vec3d nose = KillCreatures.at(p, m, this.s, 0.0F, 28.0F, 0.0F);
            double ride = Math.max(0.0, nose.y - this.base.y);
            float balance = Easing.smooth(KillCreatures.range(t, 0.5F, 1.2F));
            float fly = Easing.smooth(KillCreatures.range(t, 1.2F, 1.48F));
            this.victim
               .draw(
                  c,
                  this.b.origin.add(nose.x - this.base.x, ride, nose.z - this.base.z),
                  1.0F,
                  0.0F,
                  -0.19F * fly,
                  0.07F * balance * (float)Math.sin(t * 19.0F),
                  Math.max(balance * 0.65F, fly),
                  Double.NEGATIVE_INFINITY
               );
            if (t < 0.5F && KillCreatures.R.nextFloat() < c.dt * 60.0F) {
               double a = KillCreatures.R.nextDouble() * Math.PI * 2.0;
               Fx.spawn()
                  .at(this.base.x + Math.cos(a) * 0.4 * this.s, this.base.y + 0.05, this.base.z + Math.sin(a) * 0.4 * this.s)
                  .vel(Math.cos(a) * 1.5, 2.0 + KillCreatures.R.nextDouble() * 2.0, Math.sin(a) * 1.5)
                  .gravity(12.0F)
                  .sprite(Sprite.SQUARE)
                  .additive(false)
                  .size(0.06F * this.s, 0.03F)
                  .life(0.6F)
                  .color(-9744072)
                  .collide();
            }

            Vec3d nozzle = KillCreatures.at(p, m, this.s, 0.0F, -4.5F, 0.0F);
            if (t > 0.5F) {
               float fl = t < 1.2F ? 0.3F * KillCreatures.range(t, 0.5F, 1.2F) : 1.0F;
               float flick = 0.85F + 0.3F * KillCreatures.R.nextFloat();
               c.sprite(Sprite.GLOW, nozzle.x, nozzle.y - 0.15 * this.s * fl, nozzle.z, 0.9F * this.s * fl * flick, 0.0F, -26052);
               if (fl > 0.5F) {
                  Vec3d end = nozzle.add(0.0, -1.6 * this.s * flick, 0.0);
                  c.ribbon(nozzle, end, 0.42F * this.s, 0.05F * this.s, -19641, Colors.fade(-42465, 0.0F));
               }

               if (KillCreatures.R.nextFloat() < c.dt * (t < 1.2F ? 25.0F : 90.0F)) {
                  Fx.spawn()
                     .at(
                        nozzle.x + (KillCreatures.R.nextDouble() - 0.5) * 0.2 * this.s,
                        nozzle.y,
                        nozzle.z + (KillCreatures.R.nextDouble() - 0.5) * 0.2 * this.s
                     )
                     .vel((KillCreatures.R.nextDouble() - 0.5) * 0.8, -2.0 - KillCreatures.R.nextDouble() * 2.0, (KillCreatures.R.nextDouble() - 0.5) * 0.8)
                     .sprite(Sprite.SQUARE)
                     .size(0.12F * this.s, 0.03F)
                     .spin(KillCreatures.R.nextFloat() * 6.0F, 6.0F)
                     .life(0.3F)
                     .color(-8054, -42465)
                     .fade(0.0F, 0.4F);
               }

               if (t - this.lastSmoke > (t < 1.2F ? 0.05F : 0.018F)) {
                  this.lastSmoke = t;
                  double spread = t < 1.2F ? 1.4 : 0.5;
                  Fx.spawn()
                     .at(nozzle.x, nozzle.y - 0.1 * this.s, nozzle.z)
                     .vel((KillCreatures.R.nextDouble() - 0.5) * spread, t < 1.2F ? 0.2 : -1.5, (KillCreatures.R.nextDouble() - 0.5) * spread)
                     .drag(0.9F)
                     .sprite(Sprite.SQUARE)
                     .additive(false)
                     .size(0.22F * this.s, 0.6F * this.s)
                     .spin(KillCreatures.R.nextFloat() * 6.0F, 1.0F)
                     .life(1.1F + KillCreatures.R.nextFloat() * 0.6F)
                     .color(-1059531570, 11315362)
                     .fade(0.05F, 0.6F);
               }
            }

            if (!this.launched && t >= 1.2F) {
               this.launched = true;
               CameraFx.shake(0.4F * this.k.shake());
            }
         } else {
            Vec3d mid = this.base.add(0.0, this.lift(2.75F) + 1.625F * this.s, 0.0);
            if (!this.burst) {
               this.burst = true;

               for (int i = 0; i < 150; i++) {
                  Vec3d d = KillCreatures.randomDir();
                  double v = 9.0 * (0.55 + KillCreatures.R.nextDouble() * 0.6);

                  int col = switch (i % 4) {
                     case 0 -> this.k.c0();
                     case 1 -> this.k.c1();
                     case 2 -> -1;
                     default -> -11654;
                  };
                  Fx.spawn()
                     .at(mid.x, mid.y, mid.z)
                     .vel(d.x * v * this.s, d.y * v * this.s, d.z * v * this.s)
                     .drag(0.93F)
                     .gravity(3.5F)
                     .sprite(Sprite.SQUARE)
                     .size(0.08F * this.s, 0.02F)
                     .life(0.9F + KillCreatures.R.nextFloat() * 0.7F)
                     .color(col)
                     .flicker(0.3F);
               }

               for (int i = 0; !this.victim.skinned() && i < Math.min(this.b.count, 70); i++) {
                  int j = KillCreatures.R.nextInt(this.b.count);
                  Vec3d d = KillCreatures.randomDir();
                  Fx.spawn()
                     .at(mid.x, mid.y, mid.z)
                     .vel(d.x * 5.0 * this.s, d.y * 5.0 * this.s + 2.0, d.z * 5.0 * this.s)
                     .gravity(9.0F)
                     .drag(0.96F)
                     .sprite(Sprite.SQUARE)
                     .additive(false)
                     .size(this.b.pixel * 1.4F, this.b.pixel)
                     .spin(KillCreatures.R.nextFloat() * 6.0F, (KillCreatures.R.nextFloat() - 0.5F) * 12.0F)
                     .life(1.2F + KillCreatures.R.nextFloat() * 0.6F)
                     .color(this.b.color[j])
                     .fade(0.0F, 0.3F);
               }

               CameraFx.shake(0.25F * this.k.shake());
            }

            if (t < 3.0F) {
               c.sprite(
                  Sprite.GLOW,
                  mid.x,
                  mid.y,
                  mid.z,
                  7.0F * this.s * (1.0F - KillCreatures.range(t, 2.75F, 3.0F) * 0.5F),
                  0.0F,
                  Colors.fade(Colors.mixWhite(this.k.c0(), 0.5F), 1.0F - KillCreatures.range(t, 2.75F, 3.0F))
               );
            }
         }
      }

      static {
         int white = -1183758;
         int red = -2804673;
         int darkRed = -5757648;
         int grey = -12894136;
         int steel = -8484716;
         int line = -3946032;
         BODY.column(-4.0F, 1, 3.3F, 2.7F, 0.0F, (f, x, yx, z) -> f == 3 ? -14539221 : grey);
         BODY.column(-3.0F, 1, 2.7F, 2.3F, 0.0F, (f, x, yx, z) -> grey);
         BODY.column(-2.0F, 2, 2.3F, 2.3F, 0.0F, (f, x, yx, z) -> yx == 1 ? steel : grey);
         BODY.column(0.0F, 18, 4.6F, 4.3F, 2.3F, (f, x, yx, z) -> {
            if (f == 3) {
               return steel;
            }

            if (yx != 2 && yx != 3 && yx != 14 && yx != 15) {
               if (f != 2 && z >= 2) {
                  float dx = x + 0.5F;
                  float dy = yx - 10.0F;
                  float d = dx * dx + dy * dy;
                  if (d <= 3.6F) {
                     return x == -1 && yx == 11 ? -1772545 : -11556626;
                  }

                  if (d <= 7.6F) {
                     return -4669240;
                  }
               }

               if (yx == 7) {
                  return (x + z) % 2 == 0 ? line : white;
               } else {
                  return white;
               }
            } else {
               return red;
            }
         });
         float[] rr = new float[]{4.3F, 3.7F, 3.0F, 2.2F, 1.4F, 0.8F};
         int[] hh = new int[]{2, 2, 2, 2, 1, 1};
         float y = 18.0F;

         for (int i = 0; i < rr.length; i++) {
            float cover = i + 1 < rr.length ? rr[i + 1] : 0.0F;
            int ring = i;
            BODY.column(y, hh[i], rr[i], cover, i == 0 ? 4.6F : rr[i - 1], (f, x, yy, z) -> ring == 0 && yy == 0 ? white : red);
            y += hh[i];
         }

         for (int i = 0; i < 4; i++) {
            float[] rot = KillCreatures.yawY((float)((Math.PI / 4) + i * Math.PI / 2.0));
            BODY.box(3.5F, -4.0F, 0.0F, 7, 12, 0, 16, (f, u, v, nu, nv) -> {
               if (!(v < u * 0.55F - 0.5F) && !(v > 11.0F - u * 1.3F)) {
                  return v <= u * 0.55F + 0.5F ? darkRed : red;
               } else {
                  return 0;
               }
            }, rot, 0.0F, 0.0F, 0.0F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Shark extends Shapes.Shape {
      static final float DUR = 3.7F;
      static final float BREACH = 0.8F;
      static final float BITE = 1.16F;
      static final float LAND = 1.52F;
      static final float GONE = 1.77F;
      private static final float SWIM = 0.12F;
      private static final float RETURN = 1.95F;
      private static final float SINK = 2.6F;
      private static final float SPAN = 1.35F;
      private static final KillCreatures.Model BODY = new KillCreatures.Model();
      private static final KillCreatures.Model JAW = new KillCreatures.Model();
      private static final KillCreatures.Model TAIL = new KillCreatures.Model();
      private static final KillCreatures.Model FIN = new KillCreatures.Model();
      private static final float HINGE_Y = -1.0F;
      private static final float HINGE_Z = 5.0F;
      private static final float TAIL_Z = -6.0F;
      private static final float FIN_Z = -16.0F;
      private static final float MOUTH_Y = -1.5F;
      private static final float MOUTH_Z = 14.0F;
      private static final float THROAT_Y = -0.5F;
      private static final float THROAT_Z = 7.0F;
      private static final float CRUISE = 7.5F;
      private static final int BACK = -10653053;
      private static final int MID = -7562842;
      private static final int BELLY = -1511952;
      private static final int DARK = -13484471;
      private static final int GUM = -6408890;
      private static final int MOUTH = -9823704;
      private static final int TONGUE = -7063222;
      private static final int THROAT = -14022126;
      private static final int TOOTH = -592918;
      private static final int EYE = -15986668;
      private static final int GLINT = -1380108;
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final KillVictim victim;
      final Vec3d base;
      final Vec3d side;
      final float s;
      final float h;
      final float dir;
      final float angA;
      final float angB;
      final KillCreatures.Ripples rip = new KillCreatures.Ripples();
      boolean breached;
      boolean bitten;
      boolean dived;
      boolean back;
      boolean gone;
      float lastWake;

      private static float[] section(float zc) {
         if (zc >= 3.0F) {
            float a = Math.min(1.0F, (zc - 3.0F) / 15.5F);
            float f = (float)Math.sqrt(Math.max(0.0, 1.0 - Math.pow(a, 1.6)));
            return new float[]{5.6F * f, 5.0F * f, 0.6F * a};
         } else {
            float b = Math.min(1.0F, (3.0F - zc) / 25.0F);
            return new float[]{5.6F * (1.0F - 0.8F * (float)Math.pow(b, 1.25)), 5.0F * (1.0F - 0.7F * (float)Math.pow(b, 1.15)), 0.5F * b};
         }
      }

      private static int part(int x, int y, int z) {
         if (z >= -23 && z <= 18) {
            float[] q = section(z + 0.5F);
            if (!(q[0] < 0.4F) && !(q[1] < 0.4F)) {
               float dx = (x + 0.5F) / q[0];
               float dy = (y + 0.5F - q[2]) / q[1];
               if (dx * dx + dy * dy > 1.0F) {
                  return 0;
               } else if (z >= 5.0F && z < 15 && y + 0.5F < -1.0F) {
                  return 2;
               } else {
                  return z < -16.0F ? 4 : (z < -6.0F ? 3 : 1);
               }
            } else {
               return 0;
            }
         } else {
            return 0;
         }
      }

      private static int skin(int y, int z) {
         float[] q = section(z + 0.5F);
         float line = q[2] - q[1] * 0.2F + (Math.floorMod(z * 5, 3) - 1) * 0.45F;
         float yc = y + 0.5F;
         return yc < line ? -1511952 : (yc < line + 1.0F ? -7562842 : -10653053);
      }

      Shark(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(3.7F);
         this.k = k;
         this.b = k.body();
         this.victim = new KillVictim(this.b, skin);
         this.s = k.s();
         this.h = k.h();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         Vec3d away = k.away();
         float sg = KillCreatures.R.nextBoolean() ? 1.0F : -1.0F;
         this.side = new Vec3d(-away.z * sg, 0.0, away.x * sg);
         this.dir = KillCreatures.R.nextBoolean() ? 1.0F : -1.0F;
         this.angA = (float)Math.atan2(-this.side.z, -this.side.x);
         this.angB = (float)Math.atan2(this.side.z, this.side.x);
      }

      private Vec3d leap(float u) {
         double top = this.h * 0.55F;
         double low = -0.25F * this.s;
         double y = low + (top - low) * (1.0F - (2.0F * u - 1.0F) * (2.0F * u - 1.0F));
         return this.base.add(this.side.multiply(1.35F * this.s * (2.0F * u - 1.0F))).add(0.0, y, 0.0);
      }

      private Vec3d leapDir(float u) {
         double top = this.h * 0.55F;
         double low = -0.25F * this.s;
         return this.side.multiply(2.7F * this.s).add(0.0, -4.0F * (2.0F * u - 1.0F) * (top - low), 0.0).normalize();
      }

      private KillCreatures.Shark.Pose circling(float a, float r, float extra, float t) {
         Vec3d tan = new Vec3d(-Math.sin(a) * this.dir, 0.0, Math.cos(a) * this.dir);
         Vec3d p = new Vec3d(
            this.base.x + Math.cos(a) * r, this.base.y - 0.46875F * this.s - extra, this.base.z + Math.sin(a) * r
         );
         return new KillCreatures.Shark.Pose(
            p, KillCreatures.euler(KillCreatures.yawOf(tan), 0.04F, -0.22F * this.dir), 0.05F, (float)Math.sin(t * 9.0F) * 0.3F
         );
      }

      private KillCreatures.Shark.Pose pose(float t) {
         if (t < 0.12F) {
            return null;
         }

         if (t < 0.8F) {
            float a = this.angA + this.dir * (t - 0.8F) * 5.6F;
            float in = 0.7F * this.s * (1.0F - Easing.smooth(KillCreatures.range(t, 0.12F, 0.34F)));
            float dip = 0.9F * this.s * Easing.smooth(KillCreatures.range(t, 0.64F, 0.8F));
            return this.circling(a, KillCreatures.lerp(1.75F, 1.35F, KillCreatures.range(t, 0.12F, 0.8F)) * this.s, in + dip, t);
         }

         if (t < 1.9000001F) {
            float u = (t - 0.8F) / 0.71999997F;
            float[] m = KillCreatures.mulM(
               KillCreatures.basis(this.leapDir(u), KillCreatures.UP),
               KillCreatures.rollZ(0.35F * this.dir * (float)Math.sin(Math.PI * KillCreatures.clamp01(u)))
            );
            Vec3d p = this.leap(u).subtract(KillCreatures.at(Vec3d.ZERO, m, this.s, 0.0F, -1.5F, 14.0F));
            float jaw;
            if (t < 1.11F) {
               jaw = 0.04F + 1.05F * Easing.outCubic(KillCreatures.range(t, 0.83F, 0.96000004F));
            } else if (t < 1.31F) {
               jaw = KillCreatures.lerp(1.09F, 0.3F, KillCreatures.range(t, 1.11F, 1.16F));
            } else {
               jaw = KillCreatures.lerp(0.3F, 0.03F, KillCreatures.range(t, 1.31F, 1.46F));
            }

            return new KillCreatures.Shark.Pose(p, m, jaw, (float)Math.sin(t * 14.0F) * 0.22F);
         } else if (!(t < 1.95F) && !(t > 2.8999999F)) {
            float in = 0.8F * this.s * (1.0F - Easing.smooth(KillCreatures.range(t, 1.95F, 2.25F)));
            float dip = 0.9F * this.s * Easing.smooth(KillCreatures.range(t, 2.6F, 2.8999999F));
            return this.circling(this.angB + this.dir * (t - 1.95F) * 2.6F, 1.2F * this.s, in + dip, t);
         } else {
            return null;
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         float open = Easing.outCubic(KillCreatures.range(t, 0.0F, 0.3F)) * (1.0F - Easing.smooth(KillCreatures.range(t, 2.9499998F, 3.6000001F)));
         KillCreatures.water(c, this.base, 2.1F * this.s * open, t, KillCreatures.SEA, this.rip, 0.0F);
         KillCreatures.Shark.Pose ps = this.pose(t);
         if (t < 1.46F) {
            float bite = Easing.smooth(KillCreatures.range(t, 1.02F, 1.16F));
            float swallow = Easing.smooth(KillCreatures.range(t, 1.16F, 1.46F));
            float size = (1.0F - 0.09F * bite) * (1.0F - 0.99F * swallow);
            Vec3d chest = this.b.origin.add(0.0, this.b.height * 0.53, 0.0);
            Vec3d pull = chest;
            if (ps != null && bite > 0.0F) {
               Vec3d mouth = KillCreatures.at(ps.p(), ps.m(), this.s, 0.0F, -1.5F, 14.0F);
               Vec3d throat = KillCreatures.at(ps.p(), ps.m(), this.s, 0.0F, -0.5F, 7.0F);
               pull = chest.lerp(mouth, bite * 0.72F + swallow * 0.28F).lerp(throat, swallow);
            }

            this.victim
               .draw(
                  c,
                  pull.add(0.0, -this.b.height * size * 0.53, 0.0),
                  size,
                  bite * 0.28F,
                  bite * 0.88F,
                  bite * -0.3F,
                  bite * (1.0F - swallow),
                  Double.NEGATIVE_INFINITY
               );
         }

         if (ps != null) {
            Vec3d p = ps.p();
            float[] m = ps.m();
            BODY.draw(c, p, m, this.s, 1.0F);
            JAW.draw(c, p, m, this.s, 1.0F, KillCreatures.pitchX(ps.jaw()), 0.0F, -1.0F, 5.0F, 0);
            float a1 = ps.wag() * 0.55F;
            float a2 = ps.wag();
            TAIL.draw(c, p, m, this.s, 1.0F, KillCreatures.yawY(a1), 0.0F, 0.0F, -6.0F, 0);
            float dz = -10.0F;
            Vec3d p2 = KillCreatures.at(p, m, this.s, (float)Math.sin(a1) * dz, 0.0F, -6.0F + (float)Math.cos(a1) * dz - -16.0F);
            FIN.draw(c, p2, m, this.s, 1.0F, KillCreatures.yawY(a1 + a2), 0.0F, 0.0F, -16.0F, 0);
            boolean swimming = t > 0.22F && t < 0.68F || t > 2.1000001F && t < 2.6999998F;
            if (swimming && t - this.lastWake > 0.06F) {
               this.lastWake = t;
               Vec3d fin = KillCreatures.at(p, m, this.s, 0.0F, 10.0F, 0.0F);
               this.rip.add(fin.x, fin.z, t, 0.42F * this.s);

               for (int i = 0; i < 3; i++) {
                  Fx.spawn()
                     .at(fin.x, this.base.y + 0.05, fin.z)
                     .vel((KillCreatures.R.nextFloat() - 0.5F) * 0.8F, 0.5F + KillCreatures.R.nextFloat() * 0.7F, (KillCreatures.R.nextFloat() - 0.5F) * 0.8F)
                     .gravity(7.0F)
                     .sprite(Sprite.SQUARE)
                     .additive(false)
                     .size(0.055F * this.s, 0.02F)
                     .life(0.45F)
                     .color(-1640705)
                     .fade(0.0F, 0.5F);
               }
            }

            if (t > 0.8F && t < 1.52F && KillCreatures.R.nextFloat() < c.dt * 50.0F) {
               Vec3d d = KillCreatures.at(
                  p,
                  m,
                  this.s,
                  (KillCreatures.R.nextFloat() - 0.5F) * 9.0F,
                  (KillCreatures.R.nextFloat() - 0.5F) * 8.0F,
                  -18.0F + KillCreatures.R.nextFloat() * 32.0F
               );
               Fx.spawn()
                  .at(d.x, d.y, d.z)
                  .vel(0.0, -0.5, 0.0)
                  .gravity(14.0F)
                  .sprite(Sprite.SQUARE)
                  .additive(false)
                  .size(0.05F * this.s, 0.03F * this.s)
                  .life(0.5F)
                  .color(-6302476)
                  .fade(0.0F, 0.3F)
                  .collide();
            }
         }

         if (!this.breached && t >= 0.84000003F) {
            this.breached = true;
            Vec3d a = this.leap(0.05F);
            this.rip.add(a.x, a.z, t, 1.4F * this.s);
            KillCreatures.splash(new Vec3d(a.x, this.base.y, a.z), this.s, 44, 6.5F, -12613950);
         }

         if (!this.bitten && t >= 1.16F) {
            this.bitten = true;
            CameraFx.shake(0.55F * this.k.shake());
            Vec3d mouth = ps == null ? this.base.add(0.0, this.h * 0.55, 0.0) : KillCreatures.at(ps.p(), ps.m(), this.s, 0.0F, 0.0F, 17.0F);
            KillCreatures.splash(mouth, this.s * 0.7F, 16, 2.5F, -8406816);
         }

         if (!this.dived && t > 1.3399999F) {
            Vec3d mouth = this.leap((t - 0.8F) / 0.71999997F);
            if (mouth.y < this.base.y + 0.05) {
               this.dived = true;
               this.rip.add(mouth.x, mouth.z, t, 1.6F * this.s);
               KillCreatures.splash(new Vec3d(mouth.x, this.base.y, mouth.z), this.s, 56, 7.5F, -12613950);
               CameraFx.shake(0.4F * this.k.shake());
            }
         }

         if (!this.back && t >= 2.07F) {
            this.back = true;
            KillCreatures.Shark.Pose q = this.pose(t);
            if (q != null) {
               this.rip.add(q.p().x, q.p().z, t, 0.9F * this.s);
            }
         }

         if (!this.gone && t >= 2.75F) {
            this.gone = true;
            KillCreatures.Shark.Pose q = this.pose(t);
            if (q != null) {
               this.rip.add(q.p().x, q.p().z, t, 1.1F * this.s);
            }
         }
      }

      static {
         BODY.solid(-7, -7, -24, 7, 7, 19, KillCreatures.Shark::part, 1, (f, x, y, z, o) -> {
            if (o == 2) {
               if (f == 4) {
                  return -14022126;
               }

               if (f == 5) {
                  return Math.floorMod(x + y, 2) == 0 ? -592918 : -6408890;
               }

               boolean rim = part(x + 1, y - 1, z) != 2 || part(x - 1, y - 1, z) != 2 || part(x, y - 1, z + 1) != 2;
               return rim ? (Math.floorMod(x + z, 2) == 0 ? -592918 : -6408890) : -9823704;
            } else {
               if (o != 0) {
                  return -10653053;
               }

               if (f == 3) {
                  return -1511952;
               }

               if (f == 2) {
                  return Math.abs(x + 0.5F) < 1.0F ? KillCreatures.mul(-10653053, 0.9F) : -10653053;
               }

               if (f <= 1) {
                  float[] q = section(z + 0.5F);
                  int eye = Math.round(q[2] + 1.5F);
                  if ((z == 11 || z == 12) && (y == eye || y == eye - 1)) {
                     return z == 12 && y == eye ? -1380108 : -15986668;
                  }

                  if ((z == 1 || z == 3 || z == 5) && y + 0.5F > q[2] - 1.2F && y + 0.5F < q[2] + 2.0F) {
                     return KillCreatures.mul(-10653053, 0.72F);
                  }

                  if (z >= 7 && part(x, y - 1, z) == 2) {
                     return Math.floorMod(z, 2) == 0 ? -592918 : -13484471;
                  }
               }

               return skin(y, z);
            }
         });
         JAW.solid(-7, -7, 4, 7, 2, 16, KillCreatures.Shark::part, 2, (f, x, y, z, o) -> {
            if (o == 1 && f == 2) {
               boolean rim = part(x + 1, y, z) != 2 || part(x - 1, y, z) != 2 || part(x, y, z + 1) != 2;
               return rim ? (Math.floorMod(x + z, 2) == 1 ? -592918 : -6408890) : (Math.abs(x + 0.5F) < 1.6F ? -7063222 : -9823704);
            } else if (o == 1 && f == 5) {
               return -14022126;
            } else if (f <= 1 && z >= 7 && part(x, y + 1, z) == 1) {
               return Math.floorMod(z, 2) == 1 ? -592918 : -13484471;
            } else if (f == 2) {
               return -7562842;
            } else {
               return f == 4 ? -1511952 : skin(y, z);
            }
         });
         KillCreatures.Paint4 tail = (f, x, y, z, o) -> o != 0 ? -10653053 : (f == 3 ? -1511952 : (f == 2 ? -10653053 : skin(y, z)));
         TAIL.solid(-7, -7, -17, 7, 7, -5, KillCreatures.Shark::part, 3, tail);
         FIN.solid(-7, -7, -24, 7, 7, -15, KillCreatures.Shark::part, 4, tail);
         BODY.box(0.0F, 4.0F, -4.0F, 0, 11, 9, 1, (f, u, v, nu, nv) -> {
            float cu = u + 0.5F;
            float cv = v + 0.5F;
            return cu <= 9.0F - cv * 0.82F && cu >= Math.max(0.0F, 2.0F - cv * 0.3F) ? (v >= 8 ? KillCreatures.mul(-10653053, 0.86F) : -10653053) : 0;
         }, null, 0.0F, 0.0F, 0.0F);

         for (int sgn = -1; sgn <= 1; sgn += 2) {
            int sg = sgn;
            BODY.box(sgn > 0 ? 4.0F : -12.0F, -3.0F, -1.0F, 8, 0, 7, 4, (f, u, v, nu, nv) -> {
               float out = (sg > 0 ? u : nu - 1 - u) + 0.5F;
               float cv = v + 0.5F;
               return cv >= out * 0.1F && cv <= 7.0F - out * 0.95F ? (out > 4.0F ? KillCreatures.mul(-10653053, 0.86F) : -10653053) : 0;
            }, KillCreatures.rollZ(-0.55F * sgn), sgn > 0 ? 4.0F : -4.0F, -3.0F, 2.0F);
         }

         TAIL.box(0.0F, 2.0F, -15.0F, 0, 4, 4, 1, (f, u, v, nu, nv) -> u + 0.5F <= 4.0F - (v + 0.5F) * 0.9F ? -10653053 : 0, null, 0.0F, 0.0F, 0.0F);
         TAIL.box(0.0F, -5.0F, -15.0F, 0, 4, 4, 1, (f, u, v, nu, nv) -> u + 0.5F <= 4.0F - (nv - v - 0.5F) * 0.9F ? -7562842 : 0, null, 0.0F, 0.0F, 0.0F);
         FIN.box(0.0F, -9.0F, -29.0F, 0, 21, 8, 1, (f, u, v, nu, nv) -> {
            float cu = u + 0.5F;
            float yy = v - 9 + 0.5F;
            boolean in = yy >= 0.0F ? cu <= 8.0F - (yy - 1.0F) * 0.72F && cu >= 4.6F - yy * 0.42F : cu <= 8.0F + yy * 0.62F && cu >= 4.6F + yy * 0.25F;
            return in ? (!(yy > 7.0F) && !(yy < -4.5F) ? -10653053 : KillCreatures.mul(-10653053, 0.84F)) : 0;
         }, null, 0.0F, 0.0F, 0.0F);
      }

      @Environment(EnvType.CLIENT)
      private record Pose(Vec3d p, float[] m, float jaw, float wag) {
      }
   }

   @Environment(EnvType.CLIENT)
   interface Skin {
      int at(int var1, int var2, int var3, int var4, int var5);
   }

   @Environment(EnvType.CLIENT)
   static final class Ufo extends Shapes.Shape {
      static final float DUR = 3.9F;
      static final float ARRIVE = 0.8F;
      static final float BEAM_ON = 0.9F;
      static final float BEAM_OFF = 2.55F;
      static final float LEAVE = 2.7F;
      private static final float RIM = 15.2F;
      private static final float BOTTOM = -5.0F;
      private static final float ANTENNA = 13.0F;
      private static final int LAMPS = 16;
      private static final KillCreatures.Model HULL = new KillCreatures.Model();
      private static final KillCreatures.Model DOME = new KillCreatures.Model();
      final KillVoxels.Kill k;
      final Voxels.Body b;
      final Vec3d base;
      final Vec3d leaveDir;
      final float s;
      final float h;
      final float hover;
      final float[] delay;
      final float[] ang0;
      final float[] rad0;
      boolean left;

      Ufo(KillVoxels.Kill k) {
         super(3.9F);
         this.k = k;
         this.b = k.body();
         this.s = k.s();
         this.h = k.h();
         this.base = new Vec3d(k.pos().x, KillVoxels.ground(k.pos()), k.pos().z);
         this.hover = this.h + 2.3F * this.s;
         Vec3d a = k.away();
         this.leaveDir = new Vec3d(
               a.x * 0.8 + (KillCreatures.R.nextDouble() - 0.5) * 0.6, 0.75, a.z * 0.8 + (KillCreatures.R.nextDouble() - 0.5) * 0.6
            )
            .normalize();
         this.delay = new float[this.b.count];
         this.ang0 = new float[this.b.count];
         this.rad0 = new float[this.b.count];

         for (int i = 0; i < this.b.count; i++) {
            this.delay[i] = (1.0F - this.b.hy[i]) * 0.3F + KillCreatures.R.nextFloat() * 0.12F;
            double dx = this.b.x[i] - this.base.x;
            double dz = this.b.z[i] - this.base.z;
            this.ang0[i] = (float)Math.atan2(dz, dx);
            this.rad0[i] = (float)Math.sqrt(dx * dx + dz * dz);
         }
      }

      private Vec3d centre(float t) {
         float in = Easing.outCubic(KillCreatures.range(t, 0.0F, 0.8F));
         Vec3d p = this.base.add(0.0, this.hover + 14.0F * (1.0F - in), 0.0);
         p = p.add(Math.sin(t * 1.3F) * 0.06 * this.s, Math.sin(t * 2.1F) * 0.08 * this.s, Math.cos(t * 1.1F) * 0.06 * this.s);
         if (t > 2.7F) {
            float q = t - 2.7F;
            p = p.add(this.leaveDir.multiply((3.0F * q + 26.0F * q * q) * this.s));
         }

         return p;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k01) {
         float t = age;
         Vec3d p = this.centre(t);
         float tilt = t > 2.7F ? -0.45F * Easing.smooth(KillCreatures.range(t, 2.7F, 3.0F)) : 0.0F;
         float[] m = KillCreatures.euler(KillCreatures.yawOf(this.leaveDir), tilt + 0.05F * (float)Math.sin(t * 2.6F), 0.05F * (float)Math.cos(t * 2.2F));
         float spin = t * 1.8F;
         float[] spun = KillCreatures.mulM(m, KillCreatures.yawY(spin));
         float alpha = 1.0F - KillCreatures.range(t, 3.5500002F, 3.9F);
         float beam = Easing.smooth(KillCreatures.range(t, 0.9F, 1.05F)) * (1.0F - Easing.smooth(KillCreatures.range(t, 2.3999999F, 2.55F)));
         int accent = this.k.c0();
         Vec3d bottom = KillCreatures.at(p, m, this.s, 0.0F, -5.2F, 0.0F);

         for (int i = 0; i < this.b.count; i++) {
            float q = KillCreatures.range(t, 1.0F + this.delay[i], 2.15F + this.delay[i]);
            if (!(q >= 1.0F)) {
               float e = q * q * (3.0F - 2.0F * q);
               double ang = this.ang0[i] + e * 5.5;
               double rad = this.rad0[i] * (1.0F - e * 0.9F);
               double x = this.base.x + Math.cos(ang) * rad + (bottom.x - this.base.x) * e;
               double z = this.base.z + Math.sin(ang) * rad + (bottom.z - this.base.z) * e;
               double y = this.b.y[i] + (bottom.y - this.b.y[i]) * e * e;
               c.cube(x, y, z, this.b.pixel * 0.5F * (1.0F - e * e), this.b.yaw + e * 4.0F, e * 2.0F, this.b.color[i]);
            }
         }

         HULL.draw(c, p, spun, this.s, alpha);
         DOME.draw(c, p, spun, this.s, alpha);

         for (int j = 0; j < 16; j++) {
            double a = j * Math.PI * 2.0 / 16.0;
            Vec3d l = KillCreatures.at(p, spun, this.s, (float)(Math.cos(a) * 15.2F), 0.0F, (float)(Math.sin(a) * 15.2F));
            boolean lit = ((int)(t * 12.0F) + j) % 4 == 0;
            c.sprite(
               Sprite.GLOW,
               l.x,
               l.y,
               l.z,
               (lit ? 0.34F : 0.16F) * this.s,
               0.0F,
               Colors.fade(lit ? accent : -7558, (lit ? 0.9F : 0.45F) * alpha)
            );
         }

         if ((int)(t * 3.0F) % 2 == 0) {
            Vec3d an = KillCreatures.at(p, spun, this.s, 0.0F, 13.0F, 0.0F);
            c.sprite(Sprite.GLOW, an.x, an.y, an.z, 0.3F * this.s, 0.0F, Colors.fade(-42401, 0.9F * alpha));
         }

         c.sprite(
            Sprite.GLOW,
            bottom.x,
            bottom.y,
            bottom.z,
            (0.8F + 0.6F * beam) * this.s,
            0.0F,
            Colors.fade(accent, (0.35F + 0.5F * beam) * alpha)
         );
         if (beam > 0.01F) {
            int col = Colors.fade(accent, 0.1F * beam);
            double rTop = 0.42 * this.s;
            double rBot = 1.05 * this.s;
            Vec3d g = this.base.add(0.0, 0.03, 0.0);
            c.ribbon(bottom, g, 0.7F * this.s, 1.9F * this.s, Colors.fade(accent, 0.12F * beam), Colors.fade(accent, 0.2F * beam));

            for (int j = 0; j < 16; j++) {
               double a0 = j * Math.PI / 8.0;
               Vec3d t0 = bottom.add(Math.cos(a0) * rTop, 0.0, Math.sin(a0) * rTop);
               Vec3d g0 = g.add(Math.cos(a0) * rBot, 0.0, Math.sin(a0) * rBot);
               c.ribbon(t0, g0, 0.22F * this.s, 0.42F * this.s, col, Colors.fade(accent, 0.16F * beam));
            }

            c.flat(Sprite.RING, g.x, g.y, g.z, 1.15F * this.s, t * 2.0F, Colors.fade(accent, 0.7F * beam));
            if (KillCreatures.R.nextFloat() < c.dt * 45.0F) {
               double a = KillCreatures.R.nextDouble() * Math.PI * 2.0;
               double rr = KillCreatures.R.nextDouble() * 0.8 * this.s;
               Fx.spawn()
                  .at(this.base.x + Math.cos(a) * rr, this.base.y + 0.1, this.base.z + Math.sin(a) * rr)
                  .vel(0.0, 2.5 + KillCreatures.R.nextDouble() * 1.5, 0.0)
                  .sprite(Sprite.SQUARE)
                  .size(0.06F * this.s, 0.02F)
                  .spin(KillCreatures.R.nextFloat() * 6.0F, 4.0F)
                  .life(0.9F)
                  .color(Colors.mixWhite(accent, 0.5F))
                  .fade(0.1F, 0.5F);
            }
         }

         if (!this.left && t >= 2.7F) {
            this.left = true;

            for (int i = 0; i < 24; i++) {
               Vec3d d = KillCreatures.randomDir();
               Fx.spawn()
                  .at(p.x, p.y, p.z)
                  .vel(d.x * 4.0 * this.s, d.y * 2.0 * this.s, d.z * 4.0 * this.s)
                  .drag(0.9F)
                  .sprite(Sprite.SQUARE)
                  .size(0.08F * this.s, 0.02F)
                  .life(0.6F)
                  .color(Colors.mixWhite(accent, 0.4F))
                  .fade(0.0F, 0.4F);
            }
         }
      }

      static {
         int top = -4602931;
         int upper = -5984326;
         int side = -7563357;
         int under = -10787471;
         int dark = -12630191;
         int seam = -8945010;
         int lamp = -7558;
         int light = -3656;
         KillCreatures.Paint3 metal = (f, x, y, z) -> {
            float a = KillCreatures.angleOf(x, z);
            float r = (float)Math.sqrt((x + 0.5) * (x + 0.5) + (z + 0.5) * (z + 0.5));
            float spoke = Math.abs((a + (float) (Math.PI * 4)) % (float) (Math.PI / 4) - (float) (Math.PI / 8));
            boolean line = spoke > (float) (Math.PI / 8) - 0.5F / Math.max(2.0F, r) || Math.abs(r - 12.6F) < 0.5F;

            return switch (f) {
               case 2 -> line ? seam : top;
               case 3 -> line ? KillCreatures.mul(under, 0.85F) : under;
               default -> side;
            };
         };
         HULL.column(-5.0F, 1, 3.0F, 3.0F, 0.0F, (f, x, y, z) -> f == 3 ? light : -1518198);
         HULL.column(-4.0F, 1, 6.0F, 6.0F, 3.0F, (f, x, y, z) -> f == 3 ? dark : side);
         HULL.column(-3.0F, 2, 10.5F, 10.5F, 6.0F, metal);
         HULL.column(-1.0F, 2, 15.0F, 11.0F, 10.5F, (f, x, y, z) -> {
            if (f != 2 && f != 3) {
               float a = (KillCreatures.angleOf(x, z) + (float) (Math.PI * 2)) % (float) (Math.PI / 8);
               return Math.min(a, (float) (Math.PI / 8) - a) < 0.1F ? lamp : (y == 1 ? -3550759 : side);
            } else {
               return metal.at(f, x, y, z);
            }
         });
         HULL.column(1.0F, 2, 11.0F, 7.5F, 15.0F, (f, x, y, z) -> f == 2 ? metal.at(2, x, y, z) : upper);
         HULL.column(3.0F, 1, 8.0F, 7.0F, 11.0F, (f, x, y, z) -> f == 2 ? upper : dark);
         HULL.box(-0.5F, 9.0F, -0.5F, 1, 3, 1, (f, u, v, nu, nv) -> -7563357);
         HULL.box(-1.0F, 12.0F, -1.0F, 2, 2, 2, (f, u, v, nu, nv) -> -1554353);
         KillCreatures.Paint3 glass = (f, x, y, z) -> x >= -1 || z >= -1 || f != 2 && f != 1 && f != 5 ? -1469004050 : -925437185;
         DOME.column(4.0F, 3, 7.0F, 5.0F, 8.0F, glass);
         DOME.column(7.0F, 1, 5.0F, 2.6F, 7.0F, glass);
         DOME.column(8.0F, 1, 2.6F, 0.0F, 5.0F, glass);
      }
   }

   @Environment(EnvType.CLIENT)
   record Water(int deep, int shallow, int light, int foam, boolean swirl) {
   }
}
