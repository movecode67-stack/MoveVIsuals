package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillSmite {
   private static final Random R = new Random();

   private KillSmite() {
   }

   @Environment(EnvType.CLIENT)
   static final class Smite extends Shapes.Shape {
      static final float BREAK = 0.085F;
      static final float BEAM = 0.36F;
      private static final int PINK = -36906;
      private static final int WARM = -3876;
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final float half;
      final float s;
      final double floor;
      final Vec3d top;
      final Vec3d feet;
      final Vec3d mid;
      final int[] chunk;
      final float[] ox;
      final float[] oy;
      final float[] oz;
      final int chunks;
      final double[] px;
      final double[] py;
      final double[] pz;
      final float[] vx;
      final float[] vy;
      final float[] vz;
      final float[] wx;
      final float[] wy;
      final float[] wz;
      final float[] fadeAt;
      final float[][] rot;
      boolean burst;

      Smite(KillVoxels.Kill k) {
         super(1.8F);
         this.kill = k;
         this.b = k.body();
         this.s = k.s();
         this.half = this.b.pixel * 0.5F;
         this.floor = KillVoxels.ground(k.pos());
         this.feet = new Vec3d(this.b.origin.x, this.floor, this.b.origin.z);
         this.mid = this.b.origin.add(0.0, this.b.height * 0.5, 0.0);
         double lean = 3.5 * this.s;
         this.top = this.feet.add((KillSmite.R.nextDouble() - 0.5) * lean, 42.0, (KillSmite.R.nextDouble() - 0.5) * lean);
         boolean humanoid = Math.abs(this.b.height / this.b.pixel - 30.7F) < 0.6F;
         int n = this.b.count;
         this.chunk = new int[n];
         this.ox = new float[n];
         this.oy = new float[n];
         this.oz = new float[n];
         Map<Long, Integer> ids = new HashMap();

         for (int i = 0; i < n; i++) {
            float sx = this.b.lr[i] / this.b.pixel;
            float sy = this.b.lu[i] / this.b.pixel;
            float sz = this.b.lf[i] / this.b.pixel;
            long key;
            if (humanoid && sy >= 24.0F) {
               key = Long.MIN_VALUE;
            } else {
               int cx = (int)Math.floor(sx / 4.0F);
               int cy = (int)Math.floor(sy / 4.0F);
               int cz = humanoid ? (int)Math.floor((sz + 4.0F) / 8.0F) : (int)Math.floor(sz / 4.0F);
               key = (long)(cx + 512) << 40 | (long)(cy + 512) << 20 | cz + 512;
            }

            Integer id = (Integer)ids.get(key);
            if (id == null) {
               id = ids.size();
               ids.put(key, id);
            }

            this.chunk[i] = id;
         }

         this.chunks = ids.size();
         this.px = new double[this.chunks];
         this.py = new double[this.chunks];
         this.pz = new double[this.chunks];
         this.vx = new float[this.chunks];
         this.vy = new float[this.chunks];
         this.vz = new float[this.chunks];
         this.wx = new float[this.chunks];
         this.wy = new float[this.chunks];
         this.wz = new float[this.chunks];
         this.fadeAt = new float[this.chunks];
         this.rot = new float[this.chunks][];
         int[] cnt = new int[this.chunks];

         for (int i = 0; i < n; i++) {
            int c = this.chunk[i];
            this.px[c] = this.px[c] + this.b.x[i];
            this.py[c] = this.py[c] + this.b.y[i];
            this.pz[c] = this.pz[c] + this.b.z[i];
            cnt[c]++;
         }

         Vec3d away = k.away();

         for (int c = 0; c < this.chunks; c++) {
            this.px[c] = this.px[c] / Math.max(1, cnt[c]);
            this.py[c] = this.py[c] / Math.max(1, cnt[c]);
            this.pz[c] = this.pz[c] / Math.max(1, cnt[c]);
            this.rot[c] = new float[]{1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
            double dx = this.px[c] - this.mid.x;
            double dz = this.pz[c] - this.mid.z;
            double dy = this.py[c] - this.mid.y;
            double len = Math.sqrt(dx * dx + dz * dz);
            if (len < 0.001) {
               double a = KillSmite.R.nextDouble() * Math.PI * 2.0;
               dx = Math.cos(a);
               dz = Math.sin(a);
               len = 1.0;
            }

            boolean big = cnt[c] > 120;
            float out = (2.6F + KillSmite.R.nextFloat() * 3.2F) * this.s * (big ? 0.75F : 1.0F);
            this.vx[c] = (float)(dx / len * out + away.x * 0.9 + (KillSmite.R.nextFloat() - 0.5F) * 1.2F);
            this.vz[c] = (float)(dz / len * out + away.z * 0.9 + (KillSmite.R.nextFloat() - 0.5F) * 1.2F);
            this.vy[c] = (float)((2.4F + KillSmite.R.nextFloat() * 3.0F) * this.s + Math.max(0.0, dy) * 1.5) * (big ? 1.1F : 1.0F);
            float spin = big ? 7.0F : 13.0F;
            this.wx[c] = (KillSmite.R.nextFloat() - 0.5F) * spin;
            this.wy[c] = (KillSmite.R.nextFloat() - 0.5F) * spin;
            this.wz[c] = (KillSmite.R.nextFloat() - 0.5F) * spin;
            this.fadeAt[c] = 0.95F + KillSmite.R.nextFloat() * 0.35F;
         }

         for (int i = 0; i < n; i++) {
            int c = this.chunk[i];
            this.ox[i] = (float)(this.b.x[i] - this.px[c]);
            this.oy[i] = (float)(this.b.y[i] - this.py[c]);
            this.oz[i] = (float)(this.b.z[i] - this.pz[c]);
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float dt = Math.min(c.dt, 0.05F);
         if (age < 0.36F) {
            this.beam(c, age);
         }

         KillStormFlash.wave(c, this.feet, age - 0.085F, 0.76F, 3.08F * this.s, -3876, 0.32F);
         KillStormFlash.wave(c, this.feet.add(0.0, 0.006, 0.0), age - 0.085F - 0.08F, 0.91F, 4.42F * this.s, -36906, -0.07F);
         KillStormFlash.embers(c, this.feet, age - 0.085F, this.s * 1.2F, -3876, 25, 0.63F);
         if (!this.burst && age >= 0.085F) {
            this.burst = true;
            this.explode();
         }

         float white = age < 0.085F ? 0.92F : 0.92F * (float)Math.exp(-(age - 0.085F) / 0.24F);
         if (this.burst) {
            if (dt > 0.0F) {
               this.step(dt);
            }

            float[] a0 = new float[]{(float)this.b.right.x * this.half, 0.0F, (float)this.b.right.z * this.half};
            float[] b0 = new float[]{0.0F, this.half, 0.0F};
            float[] q0 = new float[]{(float)this.b.forward.x * this.half, 0.0F, (float)this.b.forward.z * this.half};

            for (int i = 0; i < this.b.count; i++) {
               int ch = this.chunk[i];
               float shrink = 1.0F - Easing.smooth(clamp01((age - this.fadeAt[ch]) / 0.3F));
               if (!(shrink <= 0.0F)) {
                  float[] m = this.rot[ch];
                  double x = this.px[ch] + m[0] * this.ox[i] + m[1] * this.oy[i] + m[2] * this.oz[i];
                  double y = this.py[ch] + m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i];
                  double z = this.pz[ch] + m[6] * this.ox[i] + m[7] * this.oy[i] + m[8] * this.oz[i];
                  int col = Colors.mixWhite(this.b.color[i], clamp01(white + (1.0F - shrink) * 0.6F));
                  float sx = shrink;
                  c.cube(
                     x,
                     y,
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

            for (int ch = 0; ch < this.chunks; ch++) {
               float d = (age - this.fadeAt[ch]) / 0.3F;
               if (d > 0.5F && d < 0.5F + dt / 0.3F + 1.0E-4F) {
                  Fx.spawn()
                     .at(this.px[ch], this.py[ch], this.pz[ch])
                     .vel(0.0, 0.6, 0.0)
                     .drag(0.9F)
                     .sprite(Sprite.GLOW)
                     .size(0.35F * this.s, 0.0F)
                     .life(0.3F)
                     .color(-855638017);
               }
            }
         } else {
            for (int i = 0; i < this.b.count; i++) {
               c.cube(
                  this.b.x[i],
                  this.b.y[i],
                  this.b.z[i],
                  (float)this.b.right.x * this.half,
                  0.0F,
                  (float)this.b.right.z * this.half,
                  0.0F,
                  this.half,
                  0.0F,
                  (float)this.b.forward.x * this.half,
                  0.0F,
                  (float)this.b.forward.z * this.half,
                  Colors.mixWhite(this.b.color[i], white),
                  true
               );
            }
         }
      }

      private void beam(Shapes.Ctx c, float age) {
         float reach = Easing.outCubic(clamp01(age / 0.085F));
         float fade = 1.0F - Easing.smooth(clamp01((age - 0.085F) / 0.275F));
         float width = this.s * (0.16F + 0.21F * reach) * fade;
         Vec3d foot = this.top.lerp(this.feet, reach);
         c.ribbon(this.top, foot, width * 0.52F, width * 2.0F, Colors.fade(-36906, 0.24F * fade), Colors.fade(-36906, 0.49F * fade));
         c.ribbon(this.top, foot, width * 0.43F, width * 0.82F, Colors.fade(-3876, 0.49F * fade), Colors.fade(-1, fade));
         float phase = age / 0.36F;

         for (int i = 0; i < 4; i++) {
            double a = i * Math.PI / 2.0 + 0.39;
            double d = (0.82 - 0.41 * reach + 0.31 * phase) * this.s;
            Vec3d aside = new Vec3d(d * Math.cos(a), 0.0, d * Math.sin(a));
            Vec3d tip = foot.add(aside).add(0.0, (0.77 - 0.59 * reach) * this.s, 0.0);
            Vec3d shoulder = tip.add(aside.multiply(0.33)).add(0.0, (1.38 + 3.9 * (1.0F - reach)) * this.s, 0.0);
            c.ribbon(shoulder, tip, width * 0.12F, width * 0.45F, Colors.fade(-36906, fade * 0.46F), Colors.fade(-3876, fade * 0.83F));
         }

         if (age >= 0.085F) {
            c.sprite(
               Sprite.PIXEL_STAR,
               this.mid.x,
               this.mid.y,
               this.mid.z,
               this.s * (0.68F + 1.25F * fade),
               0.0F,
               Colors.fade(-3876, 0.81F * fade)
            );
         }
      }

      private void explode() {
         CameraFx.shake(0.55F * this.kill.shake());
         Fx.spawn()
            .at(this.mid.x, this.mid.y, this.mid.z)
            .sprite(Sprite.GLOW)
            .size(2.1F * this.s, 0.5F * this.s)
            .life(0.2F)
            .color(-1)
            .fade(0.0F, 1.0F);
         Fx.spawn()
            .at(this.mid.x, this.mid.y, this.mid.z)
            .sprite(Sprite.GLOW)
            .size(2.9F * this.s, 1.2F * this.s)
            .life(0.34F)
            .color(Colors.withAlpha(-36906, 0.55F))
            .fade(0.0F, 1.0F);
         Fx.spawn()
            .at(this.mid.x, this.mid.y, this.mid.z)
            .sprite(Sprite.PUFF)
            .additive(false)
            .size(0.55F * this.s, 1.8F * this.s)
            .life(0.32F)
            .color(-184549377)
            .spin(KillSmite.R.nextFloat() * 6.0F, 1.5F)
            .fade(0.0F, 0.65F);

         for (int i = 0; i < 11; i++) {
            double ang = KillSmite.R.nextDouble() * Math.PI * 2.0;
            double up = -0.15 + KillSmite.R.nextDouble() * 0.85;
            double sp = (2.4 + KillSmite.R.nextDouble() * 4.2) * this.s;
            double y0 = this.b.origin.y + this.b.height * (0.15 + KillSmite.R.nextDouble() * 0.8);
            Fx.spawn()
               .at(this.mid.x + Math.cos(ang) * 0.2, y0, this.mid.z + Math.sin(ang) * 0.2)
               .vel(Math.cos(ang) * sp, up * sp * 0.6 + 0.6, Math.sin(ang) * sp)
               .drag(0.8F)
               .sprite(Sprite.PUFF)
               .additive(false)
               .size((0.45F + KillSmite.R.nextFloat() * 0.4F) * this.s, (1.1F + KillSmite.R.nextFloat() * 0.9F) * this.s)
               .life(0.38F + KillSmite.R.nextFloat() * 0.3F)
               .color(-251658241)
               .spin(KillSmite.R.nextFloat() * 6.0F, (KillSmite.R.nextFloat() - 0.5F) * 3.0F)
               .fade(0.02F, 0.6F);
         }

         for (int i = 0; i < 7; i++) {
            double ang = KillSmite.R.nextDouble() * Math.PI * 2.0;
            double sp = (4.5 + KillSmite.R.nextDouble() * 3.5) * this.s;
            Fx.spawn()
               .at(this.mid.x, this.mid.y + (KillSmite.R.nextDouble() - 0.3) * this.b.height * 0.6, this.mid.z)
               .vel(Math.cos(ang) * sp, 0.5 + KillSmite.R.nextDouble() * 2.5, Math.sin(ang) * sp)
               .drag(0.84F)
               .sprite(Sprite.PUFF)
               .additive(false)
               .size((0.25F + KillSmite.R.nextFloat() * 0.2F) * this.s, (0.5F + KillSmite.R.nextFloat() * 0.3F) * this.s)
               .life(0.45F + KillSmite.R.nextFloat() * 0.25F)
               .color(-385875969)
               .spin(KillSmite.R.nextFloat() * 6.0F, 2.0F)
               .fade(0.02F, 0.6F);
         }

         double gy = this.floor + 0.04;
         this.ring(gy, 0.35F, 3.6F, 0.75F, -1, Sprite.RING);
         this.ring(gy, 0.25F, 2.4F, 0.9F, -3876, Sprite.RING_THIN);
         Fx.spawn()
            .at(this.feet.x, gy, this.feet.z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.RIPPLE)
            .size(0.5F * this.s, 2.9F * this.s)
            .life(0.5F)
            .color(Colors.withAlpha(-3876, 0.75F))
            .fade(0.0F, 0.8F);
         Shapes.add(
            new Shapes.Ring(
               new Vec3d(this.feet.x, gy + 0.01, this.feet.z),
               new Vec3d(0.0, 1.0, 0.0),
               0.3F * this.s,
               3.9F * this.s,
               0.06F * this.s,
               0.85F,
               -1
            )
         );
         Shapes.later(0.08F, () -> this.ring(gy, 0.5F, 5.2F, 1.05F, -3876, Sprite.RING));

         for (int i = 0; i < 2; i++) {
            double a = KillSmite.R.nextDouble() * Math.PI * 2.0;
            Vec3d ax = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
            Vec3d bx = new Vec3d(-Math.sin(a), (KillSmite.R.nextDouble() - 0.5) * 0.35, Math.cos(a)).normalize();
            Vec3d centre = this.b.origin.add(0.0, this.b.height * (0.25 + 0.4 * i), 0.0);
            Shapes.add(new Shapes.Slash(centre, ax, bx, (1.15F + 0.5F * i) * this.s, 3.2F, 0.06F * this.s, 0.5F, -1, -1));
         }

         for (int i = 0; i < 26; i++) {
            double ang = KillSmite.R.nextDouble() * Math.PI * 2.0;
            double sp = (1.5 + KillSmite.R.nextDouble() * 3.5) * this.s;
            boolean heart = i % 3 == 0;
            int col = heart ? -2627841 : (i % 3 == 1 ? -7859 : -29734);
            Fx.spawn()
               .at(this.mid.x, this.mid.y, this.mid.z)
               .vel(Math.cos(ang) * sp, 1.5 + KillSmite.R.nextDouble() * 3.5, Math.sin(ang) * sp)
               .drag(0.9F)
               .gravity(7.0F)
               .sprite(heart ? Sprite.HEART : Sprite.STAR)
               .size((heart ? 0.13F : 0.1F) * this.s * (0.8F + KillSmite.R.nextFloat() * 0.5F))
               .life(1.0F + KillSmite.R.nextFloat() * 0.6F)
               .color(col)
               .spin(KillSmite.R.nextFloat() * 6.0F, (KillSmite.R.nextFloat() - 0.5F) * 6.0F)
               .collide()
               .fade(0.04F, 0.35F);
         }
      }

      private void ring(double gy, float r0, float r1, float life, int color, Sprite sprite) {
         Fx.spawn()
            .at(this.feet.x, gy, this.feet.z)
            .mode(Fx.Mode.FLAT)
            .sprite(sprite)
            .size(r0 * this.s, r1 * this.s)
            .life(life)
            .color(color)
            .fade(0.0F, 0.7F);
      }

      private void step(float dt) {
         for (int c = 0; c < this.chunks; c++) {
            this.vy[c] = this.vy[c] - 15.0F * dt;
            this.px[c] = this.px[c] + this.vx[c] * dt;
            this.py[c] = this.py[c] + this.vy[c] * dt;
            this.pz[c] = this.pz[c] + this.vz[c] * dt;
            rotate(this.rot[c], this.wx[c] * dt, this.wy[c] * dt, this.wz[c] * dt);
         }

         double[] low = new double[this.chunks];
         Arrays.fill(low, Double.MAX_VALUE);

         for (int i = 0; i < this.b.count; i++) {
            int c = this.chunk[i];
            float[] m = this.rot[c];
            double y = this.py[c] + m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i] - this.half;
            if (y < low[c]) {
               low[c] = y;
            }
         }

         for (int c = 0; c < this.chunks; c++) {
            if (low[c] != Double.MAX_VALUE && !(low[c] >= this.floor)) {
               this.py[c] = this.py[c] + (this.floor - low[c]);
               if (this.vy[c] < -1.5F) {
                  this.vy[c] = -this.vy[c] * 0.32F;
                  this.vx[c] = this.vx[c] * 0.6F;
                  this.vz[c] = this.vz[c] * 0.6F;
                  this.wx[c] = this.wx[c] * 0.5F;
                  this.wy[c] = this.wy[c] * 0.6F;
                  this.wz[c] = this.wz[c] * 0.5F;
               } else {
                  this.vy[c] = Math.max(0.0F, this.vy[c]);
                  float fr = (float)Math.exp(-6.0F * dt);
                  this.vx[c] = this.vx[c] * fr;
                  this.vz[c] = this.vz[c] * fr;
                  this.wx[c] = this.wx[c] * fr;
                  this.wy[c] = this.wy[c] * fr;
                  this.wz[c] = this.wz[c] * fr;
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
            float sn = (float)Math.sin(angle);
            float t = 1.0F - c;
            float r00 = t * x * x + c;
            float r01 = t * x * y - sn * z;
            float r02 = t * x * z + sn * y;
            float r10 = t * x * y + sn * z;
            float r11 = t * y * y + c;
            float r12 = t * y * z - sn * x;
            float r20 = t * x * z - sn * y;
            float r21 = t * y * z + sn * x;
            float r22 = t * z * z + c;
            float[] o = (float[])m.clone();

            for (int col = 0; col < 3; col++) {
               m[col] = r00 * o[col] + r01 * o[3 + col] + r02 * o[6 + col];
               m[3 + col] = r10 * o[col] + r11 * o[3 + col] + r12 * o[6 + col];
               m[6 + col] = r20 * o[col] + r21 * o[3 + col] + r22 * o[6 + col];
            }
         }
      }

      private static float clamp01(float v) {
         return Math.max(0.0F, Math.min(1.0F, v));
      }
   }
}
