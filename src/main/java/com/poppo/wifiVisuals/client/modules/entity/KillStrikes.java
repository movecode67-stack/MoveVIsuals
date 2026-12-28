package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillStrikes {
   private static final Random R = new Random();

   private KillStrikes() {
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   static List<Vec3d> jagged(Vec3d a, Vec3d b, int depth, double amp, Random r) {
      List<Vec3d> pts = new ArrayList();
      pts.add(a);
      pts.add(b);

      for (int d = 0; d < depth; d++) {
         List<Vec3d> next = new ArrayList(pts.size() * 2);

         for (int i = 0; i < pts.size() - 1; i++) {
            Vec3d p = (Vec3d)pts.get(i);
            Vec3d q = (Vec3d)pts.get(i + 1);
            Vec3d m = p.add(q)
               .multiply(0.5)
               .add((r.nextDouble() - 0.5) * amp, (r.nextDouble() - 0.5) * amp * 0.45, (r.nextDouble() - 0.5) * amp);
            next.add(p);
            next.add(m);
         }

         next.add((Vec3d)pts.get(pts.size() - 1));
         pts = next;
         amp *= 0.56;
      }

      return pts;
   }

   static void bolt(Shapes.Ctx c, List<Vec3d> pts, int upTo, float w, int color, float a, float taper) {
      int n = Math.min(upTo, pts.size());
      if (n >= 2 && !(a <= 0.004F)) {
         int core = Colors.mixWhite(color, 0.85F);

         for (int i = 1; i < n; i++) {
            Vec3d p0 = (Vec3d)pts.get(i - 1);
            Vec3d p1 = (Vec3d)pts.get(i);
            float t0 = (float)(i - 1) / (pts.size() - 1);
            float t1 = (float)i / (pts.size() - 1);
            float w0 = w * (1.0F - taper * t0);
            float w1 = w * (1.0F - taper * t1);
            c.ribbon(p0, p1, w0 * 9.0F, w1 * 9.0F, Colors.fade(color, 0.1F * a), Colors.fade(color, 0.1F * a));
            c.ribbon(p0, p1, w0 * 3.2F, w1 * 3.2F, Colors.fade(color, 0.38F * a), Colors.fade(color, 0.38F * a));
            c.ribbon(p0, p1, w0, w1, Colors.fade(core, a), Colors.fade(core, a));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Dismember extends Shapes.Shape {
      static final float[] CUT_AT = new float[]{0.045F, 0.2F, 0.37F};
      static final float BURST = 0.82F;
      private static final float SLIDE = 0.41F;
      private static final float DISSOLVE = 2.49F;
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final float half;
      final double floor;
      final float[][] cutN = new float[3][];
      final float[][] cutP = new float[3][];
      final int[] piece;
      final float[] ox;
      final float[] oy;
      final float[] oz;
      final byte[] seam;
      final float[] dissolveAt;
      final int pieces;
      final double[] px;
      final double[] py;
      final double[] pz;
      final float[] vx;
      final float[] vy;
      final float[] vz;
      final float[] wx;
      final float[] wy;
      final float[] wz;
      final float[][] rot;
      final float[] slideX;
      final float[] slideY;
      final float[] slideZ;
      boolean burst;
      final boolean[] slashed = new boolean[3];
      final int hot;
      final int c0;

      Dismember(KillVoxels.Kill k) {
         super(3.72F);
         this.kill = k;
         this.b = k.body();
         this.half = this.b.pixel * 0.5F;
         this.floor = KillVoxels.ground(k.pos());
         this.c0 = k.c0();
         this.hot = Colors.mixWhite(k.c0(), 0.65F);
         float h = this.b.height;
         float side = KillStrikes.R.nextBoolean() ? 1.0F : -1.0F;
         this.cutN[0] = norm(side * 0.22F, 1.0F, (KillStrikes.R.nextFloat() - 0.5F) * 0.4F);
         this.cutP[0] = new float[]{0.0F, h * 0.8F, 0.0F};
         float diag = (float)Math.toRadians(32.0F + KillStrikes.R.nextFloat() * 16.0F);
         this.cutN[1] = norm(-side * (float)Math.sin(diag), (float)Math.cos(diag), (KillStrikes.R.nextFloat() - 0.5F) * 0.3F);
         this.cutP[1] = new float[]{0.0F, h * 0.6F, 0.0F};
         this.cutN[2] = norm(side * (KillStrikes.R.nextFloat() - 0.3F) * 0.35F, 1.0F, (KillStrikes.R.nextFloat() - 0.5F) * 0.3F);
         this.cutP[2] = new float[]{0.0F, h * 0.4F, 0.0F};
         int n = this.b.count;
         this.piece = new int[n];
         this.seam = new byte[n];
         this.ox = new float[n];
         this.oy = new float[n];
         this.oz = new float[n];
         this.dissolveAt = new float[n];
         int[] key = new int[n];

         for (int i = 0; i < n; i++) {
            int kk = 0;
            float best = Float.MAX_VALUE;
            int near = -1;

            for (int c = 0; c < 3; c++) {
               float d = this.dist(c, this.b.lr[i], this.b.lu[i], this.b.lf[i]);
               if (d > 0.0F) {
                  kk |= 1 << c;
               }

               if (Math.abs(d) < best) {
                  best = Math.abs(d);
                  near = c;
               }
            }

            if ((kk & 4) == 0 && this.b.lr[i] > 0.0F) {
               kk |= 8;
            }

            key[i] = kk;
            this.seam[i] = (byte)(best < this.b.pixel * 1.1F ? near : -1);
            this.dissolveAt[i] = 2.49F + KillStrikes.R.nextFloat() * 0.7F;
         }

         int[] keyCount = new int[16];
         double[][] keyMid = new double[16][3];

         for (int i = 0; i < n; i++) {
            keyCount[key[i]]++;
            keyMid[key[i]][0] = keyMid[key[i]][0] + this.b.lr[i];
            keyMid[key[i]][1] = keyMid[key[i]][1] + this.b.lu[i];
            keyMid[key[i]][2] = keyMid[key[i]][2] + this.b.lf[i];
         }

         for (int kk = 0; kk < 16; kk++) {
            if (keyCount[kk] > 0) {
               for (int j = 0; j < 3; j++) {
                  keyMid[kk][j] = keyMid[kk][j] / keyCount[kk];
               }
            }
         }

         for (int i = 0; i < n; i++) {
            if (keyCount[key[i]] < 14) {
               int best = key[i];
               double bd = Double.MAX_VALUE;

               for (int kk = 0; kk < 16; kk++) {
                  if (keyCount[kk] >= 14) {
                     double dx = this.b.lr[i] - keyMid[kk][0];
                     double dy = this.b.lu[i] - keyMid[kk][1];
                     double dz = this.b.lf[i] - keyMid[kk][2];
                     double d = dx * dx + dy * dy + dz * dz;
                     if (d < bd) {
                        bd = d;
                        best = kk;
                     }
                  }
               }

               key[i] = best;
            }
         }

         int[] map = new int[16];
         Arrays.fill(map, -1);
         int count = 0;

         for (int i = 0; i < n; i++) {
            if (map[key[i]] < 0) {
               map[key[i]] = count++;
            }

            this.piece[i] = map[key[i]];
         }

         this.pieces = count;
         double[] cx = new double[count];
         double[] cy = new double[count];
         double[] cz = new double[count];
         int[] cnt = new int[count];

         for (int i = 0; i < n; i++) {
            int p = this.piece[i];
            cx[p] += this.b.x[i];
            cy[p] += this.b.y[i];
            cz[p] += this.b.z[i];
            cnt[p]++;
         }

         this.px = new double[count];
         this.py = new double[count];
         this.pz = new double[count];
         this.vx = new float[count];
         this.vy = new float[count];
         this.vz = new float[count];
         this.wx = new float[count];
         this.wy = new float[count];
         this.wz = new float[count];
         this.slideX = new float[count];
         this.slideY = new float[count];
         this.slideZ = new float[count];
         this.rot = new float[count][];

         for (int p = 0; p < count; p++) {
            this.px[p] = cx[p] / Math.max(1, cnt[p]);
            this.py[p] = cy[p] / Math.max(1, cnt[p]);
            this.pz[p] = cz[p] / Math.max(1, cnt[p]);
            this.rot[p] = new float[]{1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
         }

         for (int i = 0; i < n; i++) {
            int p = this.piece[i];
            this.ox[i] = (float)(this.b.x[i] - this.px[p]);
            this.oy[i] = (float)(this.b.y[i] - this.py[p]);
            this.oz[i] = (float)(this.b.z[i] - this.pz[p]);
         }

         Vec3d away = k.away();

         for (int i = 0; i < n; i++) {
            int p = this.piece[i];
            if (this.vx[p] == 0.0F && this.vy[p] == 0.0F && this.vz[p] == 0.0F) {
               double mx = 0.0;
               double my = 0.0;
               double mz = 0.0;

               for (int c = 0; c < 3; c++) {
                  float sgn = (key[i] & 1 << c) != 0 ? 1.0F : -1.0F;
                  Vec3d nw = this.world(this.cutN[c]);
                  mx += nw.x * sgn;
                  my += nw.y * sgn;
                  mz += nw.z * sgn;
               }

               if ((key[i] & 8) != 0) {
                  mx += this.b.right.x * 0.8;
                  mz += this.b.right.z * 0.8;
               } else if ((key[i] & 4) == 0) {
                  mx -= this.b.right.x * 0.8;
                  mz -= this.b.right.z * 0.8;
               }

               double len = Math.max(0.2, Math.sqrt(mx * mx + my * my + mz * mz));
               float speed = (1.6F + KillStrikes.R.nextFloat() * 1.4F) * k.s();
               this.vx[p] = (float)(mx / len * speed + away.x * 1.1 + (KillStrikes.R.nextFloat() - 0.5F) * 0.6F);
               this.vy[p] = (float)(Math.max(0.0, my / len) * speed * 0.6 + 2.0 + KillStrikes.R.nextFloat() * 2.2);
               this.vz[p] = (float)(mz / len * speed + away.z * 1.1 + (KillStrikes.R.nextFloat() - 0.5F) * 0.6F);
               this.wx[p] = (KillStrikes.R.nextFloat() - 0.5F) * 11.0F;
               this.wy[p] = (KillStrikes.R.nextFloat() - 0.5F) * 8.0F;
               this.wz[p] = (KillStrikes.R.nextFloat() - 0.5F) * 11.0F;
               Vec3d slide = Vec3d.ZERO;

               for (int c = 0; c < 3; c++) {
                  if ((key[i] & 1 << c) != 0) {
                     Vec3d nw = this.world(this.cutN[c]);
                     Vec3d down = new Vec3d(0.0, -1.0, 0.0);
                     Vec3d t = down.subtract(nw.multiply(down.dotProduct(nw)));
                     if (t.lengthSquared() > 1.0E-4) {
                        slide = slide.add(t.normalize().multiply(0.1 * k.s()));
                     }
                  }
               }

               this.slideX[p] = (float)slide.x;
               this.slideY[p] = (float)slide.y;
               this.slideZ[p] = (float)slide.z;
            }
         }
      }

      private static float[] norm(float x, float y, float z) {
         float l = (float)Math.sqrt(x * x + y * y + z * z);
         return new float[]{x / l, y / l, z / l};
      }

      private float dist(int c, float r, float u, float f) {
         float[] n = this.cutN[c];
         float[] p = this.cutP[c];
         return n[0] * (r - p[0]) + n[1] * (u - p[1]) + n[2] * (f - p[2]);
      }

      private Vec3d world(float[] v) {
         return this.b.right.multiply(v[0]).add(0.0, v[1], 0.0).add(this.b.forward.multiply(v[2]));
      }

      private Vec3d worldPoint(float[] v) {
         return this.b.origin.add(this.world(v));
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float dt = Math.min(c.dt, 0.05F);

         for (int cut = 0; cut < 3; cut++) {
            float since = age - CUT_AT[cut];
            if (!(since < 0.0F)) {
               if (!this.slashed[cut]) {
                  this.slashed[cut] = true;
                  this.slash(cut);
               }

               this.drawCut(c, cut, since);
            }
         }

         if (!this.burst && age >= 0.82F) {
            this.burst = true;
            CameraFx.shake(0.5F * this.kill.shake());
            Vec3d mid = this.b.origin.add(0.0, this.b.height * 0.55, 0.0);
            Fx.spawn()
               .at(mid.x, mid.y, mid.z)
               .sprite(Sprite.PIXEL_STAR)
               .size(0.7F * this.kill.s(), 1.65F * this.kill.s())
               .life(0.26F)
               .color(Colors.mixWhite(this.c0, 0.68F))
               .fade(0.0F, 1.0F);
         }

         if (this.burst && dt > 0.0F) {
            this.step(dt);
         }

         float slide = age < 0.41F ? 0.0F : Easing.outCubic(KillStrikes.clamp01((age - 0.41F) / 0.41F));
         float[] a0 = new float[]{(float)this.b.right.x * this.half, 0.0F, (float)this.b.right.z * this.half};
         float[] b0 = new float[]{0.0F, this.half, 0.0F};
         float[] q0 = new float[]{(float)this.b.forward.x * this.half, 0.0F, (float)this.b.forward.z * this.half};

         for (int i = 0; i < this.b.count; i++) {
            int p = this.piece[i];
            float[] m = this.rot[p];
            float rx = m[0] * this.ox[i] + m[1] * this.oy[i] + m[2] * this.oz[i];
            float ry = m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i];
            float rz = m[6] * this.ox[i] + m[7] * this.oy[i] + m[8] * this.oz[i];
            double x = this.px[p] + rx;
            double y = this.py[p] + ry;
            double z = this.pz[p] + rz;
            if (!this.burst) {
               x += this.slideX[p] * slide;
               y += this.slideY[p] * slide;
               z += this.slideZ[p] * slide;
            }

            int col = this.b.color[i];
            int sm = this.seam[i];
            if (sm >= 0 && age >= CUT_AT[sm]) {
               float heat = (float)Math.exp(-(age - CUT_AT[sm]) / 0.9F);
               col = Colors.mixWhite(col, heat * 0.48F);
               if (heat > 0.25F && (i & 7) == 0) {
                  c.sprite(Sprite.GLOW, x, y, z, this.half * 9.0F, 0.0F, Colors.fade(this.hot, 0.35F * heat));
               }
            }

            float size = 1.0F;
            float d = KillStrikes.clamp01((age - this.dissolveAt[i]) / 0.45F);
            if (!(d >= 1.0F)) {
               if (d > 0.0F) {
                  size = 1.0F - d;
                  col = Colors.mixWhite(col, d * 0.46F);
                  if (i % 6 == 0) {
                     c.sprite(Sprite.GLOW, x, y + d * 0.2, z, this.half * 6.0F * (1.0F - d), 0.0F, Colors.fade(this.c0, 0.5F * (1.0F - d)));
                  }
               }

               float sx = size;
               c.cube(
                  x,
                  y + (d > 0.0F ? d * 0.15 : 0.0),
                  z,
                  (m[0] * a0[0] + m[1] * a0[1] + m[2] * a0[2]) * sx,
                  (m[3] * a0[0] + m[4] * a0[1] + m[5] * a0[2]) * sx,
                  (m[6] * a0[0] + m[7] * a0[1] + m[8] * a0[2]) * sx,
                  (m[0] * b0[0] + m[1] * b0[1] + m[2] * b0[2]) * sx,
                  (m[3] * b0[0] + m[4] * b0[1] + m[5] * b0[2]) * sx,
                  (m[6] * b0[0] + m[7] * b0[1] + m[8] * b0[2]) * sx,
                  (m[0] * q0[0] + m[1] * q0[1] + m[2] * q0[2]) * sx,
                  (m[3] * q0[0] + m[4] * q0[1] + m[5] * q0[2]) * sx,
                  (m[6] * q0[0] + m[7] * q0[1] + m[8] * q0[2]) * sx,
                  col,
                  true
               );
            }
         }

         if (this.burst && age < 1.47F && dt > 0.0F && this.b.count > 0) {
            for (int t = 0; t < 3; t++) {
               int i = KillStrikes.R.nextInt(this.b.count);
               if (this.seam[i] >= 0) {
                  int p = this.piece[i];
                  float[] m = this.rot[p];
                  double x = this.px[p] + m[0] * this.ox[i] + m[1] * this.oy[i] + m[2] * this.oz[i];
                  double y = this.py[p] + m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i];
                  double z = this.pz[p] + m[6] * this.ox[i] + m[7] * this.oy[i] + m[8] * this.oz[i];
                  Fx.spawn()
                     .at(x, y, z)
                     .vel(this.vx[p] * 0.3, this.vy[p] * 0.3 - 0.5, this.vz[p] * 0.3)
                     .drag(0.95F)
                     .gravity(6.0F)
                     .sprite(Sprite.DOT)
                     .size(0.03F * this.kill.s(), 0.0F)
                     .life(0.5F + KillStrikes.R.nextFloat() * 0.4F)
                     .color(this.hot, this.c0);
               }
            }
         }
      }

      private void step(float dt) {
         for (int p = 0; p < this.pieces; p++) {
            this.vy[p] = this.vy[p] - 14.0F * dt;
            this.px[p] = this.px[p] + this.vx[p] * dt;
            this.py[p] = this.py[p] + this.vy[p] * dt;
            this.pz[p] = this.pz[p] + this.vz[p] * dt;
            rotate(this.rot[p], this.wx[p] * dt, this.wy[p] * dt, this.wz[p] * dt);
         }

         double[] low = new double[this.pieces];
         Arrays.fill(low, Double.MAX_VALUE);

         for (int i = 0; i < this.b.count; i++) {
            int p = this.piece[i];
            float[] m = this.rot[p];
            double y = this.py[p] + m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i] - this.half;
            if (y < low[p]) {
               low[p] = y;
            }
         }

         for (int p = 0; p < this.pieces; p++) {
            if (low[p] != Double.MAX_VALUE && !(low[p] >= this.floor)) {
               this.py[p] = this.py[p] + (this.floor - low[p]);
               if (this.vy[p] < -1.5F) {
                  this.vy[p] = -this.vy[p] * 0.28F;
                  this.vx[p] = this.vx[p] * 0.6F;
                  this.vz[p] = this.vz[p] * 0.6F;
                  this.wx[p] = this.wx[p] * 0.5F;
                  this.wy[p] = this.wy[p] * 0.6F;
                  this.wz[p] = this.wz[p] * 0.5F;
                  if (KillStrikes.R.nextFloat() < 0.5F) {
                     Fx.spawn()
                        .at(this.px[p], this.floor + 0.05, this.pz[p])
                        .vel(0.0, 0.3, 0.0)
                        .drag(0.9F)
                        .sprite(Sprite.SMOKE)
                        .additive(false)
                        .size(0.2F * this.kill.s(), 0.5F * this.kill.s())
                        .life(0.6F)
                        .color(1434482800)
                        .fade(0.05F, 0.7F);
                  }
               } else {
                  this.vy[p] = Math.max(0.0F, this.vy[p]);
                  float fr = (float)Math.exp(-5.0F * dt);
                  this.vx[p] = this.vx[p] * fr;
                  this.vz[p] = this.vz[p] * fr;
                  this.wx[p] = this.wx[p] * fr;
                  this.wy[p] = this.wy[p] * fr;
                  this.wz[p] = this.wz[p] * fr;
               }
            }
         }
      }

      private static void rotate(float[] m, float ax, float ay, float az) {
         float angle = (float)Math.sqrt(ax * ax + ay * ay + az * az);
         if (!(angle < 1.0E-6F)) {
            float x = ax / angle;
            float y = ay / angle;
            float z = az / angle;
            float c = (float)Math.cos(angle);
            float s = (float)Math.sin(angle);
            float t = 1.0F - c;
            float r00 = t * x * x + c;
            float r01 = t * x * y - s * z;
            float r02 = t * x * z + s * y;
            float r10 = t * x * y + s * z;
            float r11 = t * y * y + c;
            float r12 = t * y * z - s * x;
            float r20 = t * x * z - s * y;
            float r21 = t * y * z + s * x;
            float r22 = t * z * z + c;
            float[] o = (float[])m.clone();

            for (int col = 0; col < 3; col++) {
               m[col] = r00 * o[col] + r01 * o[3 + col] + r02 * o[6 + col];
               m[3 + col] = r10 * o[col] + r11 * o[3 + col] + r12 * o[6 + col];
               m[6 + col] = r20 * o[col] + r21 * o[3 + col] + r22 * o[6 + col];
            }
         }
      }

      private Vec3d sweepAxis(Vec3d n) {
         Vec3d a = n.crossProduct(this.kill.toPlayer());
         if (a.lengthSquared() < 1.0E-4) {
            a = n.crossProduct(new Vec3d(0.0, 0.0, 1.0));
         }

         return a.normalize();
      }

      private void drawCut(Shapes.Ctx c, int cut, float age) {
         if (!(age >= 0.32F)) {
            Vec3d n = this.world(this.cutN[cut]).normalize();
            Vec3d axis = this.sweepAxis(n);
            Vec3d cross = n.crossProduct(axis).multiply(0.57).add(n.multiply(cut == 1 ? -0.78 : 0.78)).normalize();
            Vec3d hit = this.worldPoint(this.cutP[cut]).add(this.kill.toPlayer().multiply(0.26 * this.kill.s()));
            KillCutArc.draw(
               c,
               hit,
               cut == 1 ? axis.negate() : axis,
               cross,
               (cut == 1 ? 1.37F : 0.96F) * this.kill.s(),
               age,
               cut == 1 ? this.c0 : this.kill.c1(),
               false
            );
         }
      }

      private void slash(int cut) {
         Vec3d n = this.world(this.cutN[cut]).normalize();
         Vec3d centre = this.worldPoint(this.cutP[cut]);
         Vec3d a = this.sweepAxis(n);
         Fx.spawn()
            .at(centre.x, centre.y, centre.z)
            .sprite(Sprite.PIXEL_PLUS)
            .size(0.19F, 0.71F * this.kill.s())
            .life(0.17F)
            .color(Colors.mixWhite(this.c0, 0.76F))
            .fade(0.0F, 1.0F);

         for (int i = 0; i < 13; i++) {
            double side = (KillStrikes.R.nextDouble() - 0.5) * 0.9;
            Vec3d at = centre.add(a.multiply(side));
            Vec3d v = a.multiply((KillStrikes.R.nextBoolean() ? 1 : -1) * (2.0 + KillStrikes.R.nextDouble() * 4.0))
               .add(n.multiply((KillStrikes.R.nextDouble() - 0.5) * 2.0))
               .add(0.0, 1.0, 0.0);
            Fx.spawn()
               .at(at.x, at.y, at.z)
               .vel(v.x, v.y, v.z)
               .drag(0.88F)
               .gravity(8.0F)
               .sprite(Sprite.SPARK)
               .size(0.022F * this.kill.s())
               .streak(0.15F)
               .life(0.3F + KillStrikes.R.nextFloat() * 0.3F)
               .color(Colors.mixWhite(this.c0, 0.6F));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Lightning extends Shapes.Shape {
      static final float STRIKE = 0.18F;
      static final float ECHO = 0.46F;
      static final float SURGE = 0.93F;
      private static final float[] PULSES = new float[]{0.18F, 0.3F, 0.46F, 0.93F};
      private static final float LIVE = 1.48F;
      private final Vec3d feet;
      private final float s;
      private final float shake;
      private final int color;
      private final int glow;
      private final List<Vec3d> trunk;
      private final List<Vec3d> echo;
      private final List<List<Vec3d>> forks = new ArrayList();
      private final List<List<Vec3d>> ground;
      private boolean struck;

      Lightning(Vec3d feet, float height, float s, int color, int glow, float shake) {
         super(2.55F);
         this.s = s;
         this.color = color;
         this.glow = glow;
         this.shake = shake;
         this.feet = new Vec3d(feet.x, KillVoxels.ground(feet) + 0.018, feet.z);
         Random r = new Random(KillStrikes.R.nextLong());
         float tall = Math.max(14.0F * s, 4.8F * height);
         Vec3d top = this.feet.add((r.nextDouble() - 0.5) * 5.0 * s, tall, (r.nextDouble() - 0.5) * 5.0 * s);
         this.trunk = KillStrikes.jagged(top, this.feet, 5, tall * 0.27, r);
         Vec3d echoTop = this.feet.add((r.nextBoolean() ? 1 : -1) * 2.6 * s, tall * 0.43, 1.9 * s);
         this.echo = KillStrikes.jagged(echoTop, this.feet, 4, tall * 0.11, r);

         for (int i = 0; i < 7; i++) {
            Vec3d root = (Vec3d)this.trunk.get(8 + i * 3);
            double a = i * 2.399963;
            double reach = (1.8 + i % 3 * 0.82) * s;
            Vec3d end = root.add(
               Math.cos(a) * reach, -Math.min(root.y - this.feet.y - 0.12, (2.3 + i % 2 * 2.0) * s), Math.sin(a) * reach
            );
            this.forks.add(KillStrikes.jagged(root, end, 3, reach * 0.47, r));
         }

         this.ground = KillStormFlash.groundForks(this.feet, 4.0F * s, 10, r);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float progress) {
         if (age < 0.18F) {
            float p = Easing.outCubic(age / 0.18F);
            int through = 1 + (int)(p * (this.trunk.size() - 1));
            KillStormFlash.channel(c, this.trunk, through, this.s * 0.036F, this.color, 0.56F, 0.17F);
            Vec3d tip = (Vec3d)this.trunk.get(through - 1);
            c.sprite(Sprite.PIXEL_PLUS, tip.x, tip.y, tip.z, this.s * 0.18F, 0.0F, Colors.mixWhite(this.color, 0.35F));
         } else {
            float since = age - 0.18F;
            if (!this.struck) {
               this.struck = true;
               CameraFx.shake(this.shake * 1.12F);
            }

            float hold = 1.0F - Easing.smooth(KillStrikes.clamp01((since - 1.02F) / 0.46000004F));
            float light = hold * (0.51F + 0.09F * (float)Math.sin(since * 24.0F));

            for (int i = 0; i < PULSES.length; i++) {
               float t = age - PULSES[i];
               if (t >= 0.0F) {
                  light = Math.max(light, (float)Math.exp(-t / 0.135F) * (1.0F - 0.075F * i));
               }
            }

            KillStormFlash.returnStroke(c, this.trunk, this.s * (0.087F + 0.11F * light) * (0.5F + hold * 0.5F), this.color, light, 0.15F);
            KillStormFlash.travel(c, this.trunk, since, this.s * 0.12F, this.color, hold);

            for (int i = 0; i < this.forks.size(); i++) {
               List<Vec3d> branch = (List<Vec3d>)this.forks.get(i);
               float power = light * (0.86F - i * 0.055F) * (0.75F + 0.25F * (float)Math.cos(since * 17.0F - i));
               KillStormFlash.channel(c, branch, branch.size(), this.s * (0.066F - i * 0.006F), this.glow, power, 0.77F);
            }

            float after = age - 0.46F;
            if (after >= 0.0F && after < 0.58F) {
               float power = 0.77F * (float)Math.exp(-after / 0.1F);
               KillStormFlash.returnStroke(c, this.echo, 0.087F * this.s, this.glow, power, 0.31F);
            }

            KillStormFlash.groundDischarge(c, this.ground, since, 1.34F * this.s, this.color);

            for (int i = 0; i < this.ground.size(); i++) {
               KillStormFlash.travel(c, (List<Vec3d>)this.ground.get(i), since - 0.12F - i * 0.045F, 0.077F * this.s, this.glow, hold * 0.66F);
            }

            KillStormFlash.wave(c, this.feet, age - 0.93F, 0.84F, 2.9F * this.s, this.glow, 0.45F);
            KillStormFlash.embers(c, this.feet, age - 0.93F, this.s * 1.08F, this.glow, 29, 1.4F);
            if (since < 0.65F) {
               c.sprite(
                  Sprite.PIXEL_STAR,
                  this.feet.x,
                  this.feet.y + 0.24 * this.s,
                  this.feet.z,
                  this.s * (0.7F + light * 0.81F),
                  0.0F,
                  Colors.fade(Colors.mixWhite(this.color, 0.82F), light * 0.85F)
               );
            }

            KillStormFlash.wave(c, this.feet, since, 0.71F, 4.02F * this.s, this.color, 0.24F);
            KillStormFlash.wave(c, this.feet.add(0.0, 0.005, 0.0), since - 0.13F, 0.89F, 3.05F * this.s, this.glow, 0.09F);
            KillStormFlash.embers(c, this.feet, since, this.s * 1.61F, this.color, 52, 0.0F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class MiniStorm extends Shapes.Shape {
      private static final int BLUE = -9658625;
      private static final int ICE = -2427137;
      private static final float[] TIME = new float[]{0.1F, 0.33F, 0.57F, 0.81F, 1.1F};
      private final float s;
      private final float shake;
      private final float volume;
      private final KillStrikes.MiniStorm.Spark[] sparks = new KillStrikes.MiniStorm.Spark[TIME.length];
      private final boolean[] struck = new boolean[TIME.length];
      private final List<List<Vec3d>> finale;

      MiniStorm(Vec3d center, float h, float s, float shake, float volume) {
         super(2.42F);
         this.s = s;
         this.shake = shake;
         this.volume = volume;
         double floor = KillVoxels.ground(center);
         Random r = new Random(KillStrikes.R.nextLong());
         double spin = r.nextDouble() * (Math.PI * 2);

         for (int i = 0; i < this.sparks.length; i++) {
            double a = spin + i * (Math.PI / 2);
            boolean last = i == this.sparks.length - 1;
            double d = last ? 0.06 * s : (1.04 + r.nextDouble() * 0.42) * s;
            Vec3d hit = new Vec3d(center.x + Math.cos(a) * d, floor + 0.022, center.z + Math.sin(a) * d);
            Vec3d top = hit.add(Math.sin(a) * 0.62 * s, (last ? 7.2 : 4.45 + i * 0.43) * s + h * 0.21, Math.cos(a) * 0.62 * s);
            List<Vec3d> trunk = KillStrikes.jagged(top, hit, 4, 1.65 * s, r);
            Vec3d armStart = (Vec3d)trunk.get(5);
            double reach = last ? 2.15 * s : 1.35 * s;
            List<Vec3d> arm = KillStrikes.jagged(armStart, hit.add(Math.cos(a) * reach, 0.16 * s, Math.sin(a) * reach), 3, 0.38 * s, r);
            List<Vec3d> link = i == 0
               ? List.of()
               : KillStrikes.jagged(this.sparks[i - 1].hit.add(0.0, 0.09, 0.0), hit.add(0.0, 0.08, 0.0), 3, 0.36 * s, r);
            this.sparks[i] = new KillStrikes.MiniStorm.Spark(hit, trunk, arm, link);
         }

         this.finale = KillStormFlash.groundForks(this.sparks[this.sparks.length - 1].hit, 2.8F * s, 8, r);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float progress) {
         for (int i = 0; i < this.sparks.length; i++) {
            KillStrikes.MiniStorm.Spark bolt = this.sparks[i];
            float since = age - TIME[i];
            if (!(since < -0.085F) && !(since >= 1.16F)) {
               boolean last = i == this.sparks.length - 1;
               float width = this.s * (last ? 0.174F : 0.092F + i * 0.013F);
               if (since < 0.0F) {
                  float lead = KillStrikes.clamp01(1.0F + since / 0.085F);
                  int steps = 1 + (int)(lead * (bolt.channel.size() - 1));
                  KillStormFlash.channel(c, bolt.channel, steps, width * 0.69F, -9658625, 0.45F, 0.25F);
               } else {
                  float linger = 1.0F - Easing.smooth(KillStrikes.clamp01((since - 0.11F) / (last ? 0.53F : 0.29F)));
                  float throb = 0.63F + 0.16F * (float)Math.cos(since * 33.0F);
                  float power = Math.max(throb * linger, (float)Math.exp(-since / 0.13F));
                  KillStormFlash.returnStroke(c, bolt.channel, width, -9658625, power, 0.19F);
                  KillStormFlash.travel(c, bolt.channel, since, width * 0.8F, -2427137, linger);
                  if (!this.struck[i]) {
                     this.struck[i] = true;
                     if (i == 0 || last) {
                        CameraFx.shake((last ? 0.61F : 0.25F) * this.shake);
                     }

                     if (this.volume > 0.0F) {
                        Sounds.playLoud(last ? "kill.thunder" : "hit.zap", last ? 1.29F : 1.22F + i * 0.11F, this.volume * (last ? 0.79F : 0.69F));
                     }
                  }

                  KillStormFlash.channel(c, bolt.arm, bolt.arm.size(), this.s * (last ? 0.078F : 0.058F), -2427137, power * 0.91F, 0.81F);
                  if (i > 0) {
                     KillStormFlash.channel(c, bolt.link, bolt.link.size(), this.s * 0.05F, -9658625, (1.0F - KillStrikes.clamp01(since / 0.47F)) * 0.92F, 0.4F);
                  }

                  KillStormFlash.wave(c, bolt.hit, since, 0.66F, (last ? 3.05F : 1.24F) * this.s, -9658625, i * 0.44F);
                  c.sprite(
                     Sprite.PIXEL_STAR,
                     bolt.hit.x,
                     bolt.hit.y + 0.1 * this.s,
                     bolt.hit.z,
                     this.s * (last ? 1.26F : 0.64F) * power,
                     i * 0.4F,
                     Colors.fade(-2427137, power)
                  );
                  KillStormFlash.embers(c, bolt.hit, since, this.s * (last ? 1.18F : 0.65F), -2427137, last ? 30 : 12, i * 0.67F);
                  if (last) {
                     KillStormFlash.groundDischarge(c, this.finale, since, 0.86F * this.s, -2427137);
                  }
               }
            }
         }
      }

      @Environment(EnvType.CLIENT)
      private record Spark(Vec3d hit, List<Vec3d> channel, List<Vec3d> arm, List<Vec3d> link) {
      }
   }
}
