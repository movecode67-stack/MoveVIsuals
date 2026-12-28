package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;

@Environment(EnvType.CLIENT)
final class KillShowcase {
   private static final Random R = new Random();
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);

   private KillShowcase() {
   }

   static float clamp01(float v) {
      return v < 0.0F ? 0.0F : Math.min(1.0F, v);
   }

   private static Vec3d randomDir() {
      double u = R.nextDouble() * 2.0 - 1.0;
      double a = R.nextDouble() * Math.PI * 2.0;
      double r = Math.sqrt(1.0 - u * u);
      return new Vec3d(Math.cos(a) * r, u, Math.sin(a) * r);
   }

   static void impact(Vec3d feet, float height, float s, int color) {
      impact(feet, height, s, color, false);
   }

   static void impact(Vec3d feet, float height, float s, int color, boolean smooth) {
      double cy = feet.y + height * 0.6;
      int accent = Colors.mixWhite(color, 0.35F);
      Fx.spawn().at(feet.x, cy, feet.z).sprite(Sprite.CORE).size(0.15F * s, 1.6F * s).life(0.22F).color(-1).fade(0.0F, 1.0F);
      Fx.spawn().at(feet.x, cy, feet.z).sprite(Sprite.GLINT).size(0.4F * s, 1.5F * s).life(0.32F).color(-1).spin(0.0F, 2.5F).fade(0.0F, 0.8F);
      Fx.spawn()
         .at(feet.x, cy, feet.z)
         .sprite(Sprite.GLINT)
         .size(0.3F * s, 1.1F * s)
         .life(0.38F)
         .color(accent)
         .spin(0.785F, -2.0F)
         .fade(0.0F, 0.8F);

      for (int i = 0; i < 10; i++) {
         Vec3d v = randomDir().multiply(2.2 + R.nextDouble() * 2.5);
         if (smooth) {
            Fx.spawn()
               .at(feet.x, cy, feet.z)
               .vel(v.x, v.y + 0.8, v.z)
               .drag(0.9F)
               .gravity(3.0F)
               .sprite(i % 2 == 0 ? Sprite.STAR : Sprite.DOT)
               .size((i % 2 == 0 ? 0.13F : 0.035F) * s, 0.0F)
               .life(0.45F + R.nextFloat() * 0.35F)
               .color(i % 3 == 0 ? accent : -1)
               .flicker(0.3F);
            if (i % 2 == 1) {
               Fx.spawn()
                  .at(feet.x, cy, feet.z)
                  .vel(v.x, v.y + 0.8, v.z)
                  .drag(0.9F)
                  .gravity(3.0F)
                  .streak(0.1F)
                  .sprite(Sprite.DOT)
                  .size(0.03F * s, 0.0F)
                  .life(0.35F)
                  .color(-1);
            }
         } else {
            Fx.spawn()
               .at(feet.x, cy, feet.z)
               .vel(v.x, v.y + 0.8, v.z)
               .drag(0.9F)
               .gravity(3.0F)
               .sprite(i % 2 == 0 ? Sprite.PIXEL_STAR : Sprite.PIXEL_PLUS)
               .size((0.07F + R.nextFloat() * 0.05F) * s, 0.0F)
               .life(0.45F + R.nextFloat() * 0.35F)
               .color(i % 3 == 0 ? accent : -1)
               .flicker(0.3F);
         }
      }

      Fx.spawn()
         .at(feet.x, feet.y + 0.04, feet.z)
         .mode(Fx.Mode.FLAT)
         .sprite(Sprite.RING_THIN)
         .size(0.3F * s, 1.9F * s)
         .life(0.45F)
         .color(Colors.withAlpha(accent, 0.8F))
         .fade(0.0F, 0.8F)
         .drag(1.0F);
   }

   static void glint(double x, double y, double z, float size, int color) {
      Fx.spawn()
         .at(x, y, z)
         .sprite(Sprite.GLINT)
         .size(size * 0.2F, size)
         .life(0.35F + R.nextFloat() * 0.3F)
         .color(color)
         .spin(R.nextFloat() * 0.6F, 0.8F)
         .fade(0.25F, 0.6F);
   }

   @Environment(EnvType.CLIENT)
   static final class Assassin extends Shapes.Shape {
      private static final float DUR = 3.95F;
      private static final float DROP = 0.45F;
      private static final float[] CUTS = new float[]{0.05F, 0.18F, 0.33F};
      private final KillVoxels.Kill kill;
      private final KillVictim victim;
      private final KillPlayerSkin skin;
      private final Vec3d feet;
      private final Vec3d toward;
      private final float h;
      private final float s;
      private int cut;
      private KillRagdoll body;
      private Vec3d pool;
      private float poolStart;

      Assassin(KillVoxels.Kill kill, KillPlayerSkin skin) {
         super(3.95F);
         this.kill = kill;
         this.skin = skin;
         this.victim = new KillVictim(kill.body(), skin);
         this.feet = kill.body().origin;
         this.toward = kill.away().multiply(-1.0);
         this.h = kill.body().height;
         this.s = kill.s();
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float progress) {
         this.drawScene(c, this.skin == null ? null : this.skin.vertices(c), age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer player, float age) {
         if (!(age >= 3.95F)) {
            while (this.cut < CUTS.length && age >= CUTS[this.cut]) {
               float angle = this.cut == 0 ? 0.42F : (this.cut == 1 ? -0.58F : 0.05F);
               KillBlood.cut(this.feet.add(0.0, this.h * (0.69F - this.cut * 0.15F), 0.0), this.toward, angle, this.s, this.cut == 2);
               CameraFx.shake(this.kill.shake() * (this.cut == 2 ? 0.63F : 0.18F));
               this.cut++;
            }

            if (age < 0.45F) {
               float flinch = this.cut == 0 ? 0.0F : 1.0F - Easing.smooth(KillShowcase.clamp01((age - CUTS[this.cut - 1]) / 0.11F));
               float lean = (this.cut % 2 == 0 ? -0.17F : 0.17F) * flinch;
               this.victim.draw(c, player, this.feet, 1.0F, 0.18F * flinch, -0.1F * flinch, lean, flinch * 0.38F, Double.NEGATIVE_INFINITY, 1.0F, -1);
            } else {
               if (this.body == null) {
                  this.body = new KillRagdoll(this.kill, this.skin, false, 0.54F + 0.14F * this.s);
               }

               this.body.advance(age - 0.45F);
               Vec3d contact = this.body.takeLanding();
               if (contact != null) {
                  Vec3d chest = this.body.center();
                  Vec3d sample = new Vec3d(chest.x, Math.max(chest.y + 0.14, contact.y + 0.05), chest.z);
                  double ground = KillVoxels.ground(sample);
                  this.pool = new Vec3d(sample.x, ground < sample.y ? ground : contact.y, sample.z);
                  this.poolStart = age;
                  Fx.spawn()
                     .at(this.pool.x, this.pool.y + 0.29, this.pool.z)
                     .vel(0.0, 0.76, 0.0)
                     .drag(0.97F)
                     .sprite(Sprite.SKULL)
                     .additive(false)
                     .size(0.23F * this.s, 0.4F * this.s)
                     .life(1.32F)
                     .color(-9509)
                     .fade(0.14F, 0.44F);
               }

               float opacity = 1.0F - Easing.smooth(KillShowcase.clamp01((age - 2.85F) / 1.1F));
               this.body.draw(c, player, opacity, -1);
               if (this.pool != null) {
                  KillBlood.pool(c, this.pool, this.toward, age - this.poolStart, this.s, opacity);
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Puppet {
      static final int HEAD = 0;
      static final int BODY = 1;
      static final int RARM = 2;
      static final int LARM = 3;
      static final int RLEG = 4;
      static final int LLEG = 5;
      final float[] yaw = new float[6];
      final float[] pitch = new float[6];
      final float[] roll = new float[6];
      float rootYaw;
      float rootPitch;
      float rootRoll;
      private final float[][] parts;
      private double ox;
      private double oy;
      private double oz;
      private double rx;
      private double rz;
      private double fx;
      private double fz;
      private double lift;
      private float px;
      private double level = -1.0E9;
      private double bandY = -1.0E9;
      private float clipPixels = Float.NEGATIVE_INFINITY;
      private float clipTop = Float.POSITIVE_INFINITY;
      private float alpha = 1.0F;
      private float glow;
      private float band;
      private float bandW = 0.12F;
      private int tint = 16777215;
      private int glowTint = 15921309;
      private final double[] w = new double[3];
      private final float[] n = new float[3];
      private KillShowcase.Puppet.Rigid rigid;
      private final float[] q = new float[12];

      Puppet(boolean slim) {
         float aw = slim ? 3.0F : 4.0F;
         this.parts = new float[][]{
            {0.0F, 24.0F, 0.0F, -4.0F, 4.0F, 24.0F, 32.0F, -4.0F, 4.0F, 0.0F, 0.0F, 32.0F, 0.0F, 0.5F},
            {0.0F, 24.0F, 0.0F, -4.0F, 4.0F, 12.0F, 24.0F, -2.0F, 2.0F, 16.0F, 16.0F, 16.0F, 32.0F, 0.25F},
            {5.0F, 22.0F, 0.0F, 4.0F, 4.0F + aw, 12.0F, 24.0F, -2.0F, 2.0F, 40.0F, 16.0F, 40.0F, 32.0F, 0.25F},
            {-5.0F, 22.0F, 0.0F, -4.0F - aw, -4.0F, 12.0F, 24.0F, -2.0F, 2.0F, 32.0F, 48.0F, 48.0F, 48.0F, 0.25F},
            {1.9F, 12.0F, 0.0F, -0.1F, 3.9F, 0.0F, 12.0F, -2.0F, 2.0F, 0.0F, 16.0F, 0.0F, 32.0F, 0.25F},
            {-1.9F, 12.0F, 0.0F, -3.9F, 0.1F, 0.0F, 12.0F, -2.0F, 2.0F, 16.0F, 48.0F, 0.0F, 48.0F, 0.25F}
         };
      }

      void place(Vec3d origin, Vec3d right, Vec3d fwd, float px, double lift) {
         this.ox = origin.x;
         this.oy = origin.y;
         this.oz = origin.z;
         this.rx = right.x;
         this.rz = right.z;
         this.fx = fwd.x;
         this.fz = fwd.z;
         this.px = px;
         this.lift = lift;
      }

      void look(float alpha, double level, float glow, float band, int tint) {
         this.alpha = alpha;
         this.level = level;
         this.glow = glow;
         this.band = band;
         this.bandY = level;
         this.bandW = 0.12F;
         this.tint = tint & 16777215;
      }

      void clipBelow(float heightInPixels) {
         this.clipPixels = heightInPixels;
      }

      void clipAbove(float heightInPixels) {
         this.clipTop = heightInPixels;
      }

      void glowBand(double y, float width, float amount) {
         this.bandY = y;
         this.bandW = Math.max(0.01F, width);
         this.band = amount;
      }

      void glowColor(int rgb) {
         this.glowTint = rgb & 16777215;
      }

      Vec3d randomPoint(Random r) {
         int p = r.nextInt(8);
         p = p >= 6 ? (p == 6 ? 1 : 0) : p;
         float[] d = this.parts[p];
         return this.point(p, d[3] + (d[4] - d[3]) * r.nextFloat(), d[5] + (d[6] - d[5]) * r.nextFloat(), d[7] + (d[8] - d[7]) * r.nextFloat());
      }

      static void turn(double[] v, float yaw, float pitch, float roll) {
         double r = v[0];
         double u = v[1];
         double f = v[2];
         double c = Math.cos(yaw);
         double s = Math.sin(yaw);
         double r1 = c * r + s * f;
         double f1 = -s * r + c * f;
         c = Math.cos(pitch);
         s = Math.sin(pitch);
         double u2 = c * u + s * f1;
         double f2 = -s * u + c * f1;
         c = Math.cos(roll);
         s = Math.sin(roll);
         v[0] = c * r1 - s * u2;
         v[1] = s * r1 + c * u2;
         v[2] = f2;
      }

      private void toWorld(int p, double r, double u, double f) {
         float[] d = this.parts[p];
         if (this.rigid != null) {
            r = (r - (d[3] + d[4]) * 0.5) * this.px;
            u = (u - (d[5] + d[6]) * 0.5) * this.px;
            f = (f - (d[7] + d[8]) * 0.5) * this.px;
            this.w[0] = this.rigid.center.x + r * this.rigid.right.x + u * this.rigid.up.x + f * this.rigid.forward.x;
            this.w[1] = this.rigid.center.y + r * this.rigid.right.y + u * this.rigid.up.y + f * this.rigid.forward.y;
            this.w[2] = this.rigid.center.z + r * this.rigid.right.z + u * this.rigid.up.z + f * this.rigid.forward.z;
         } else {
            this.w[0] = r - d[0];
            this.w[1] = u - d[1];
            this.w[2] = f - d[2];
            turn(this.w, this.yaw[p], this.pitch[p], this.roll[p]);
            this.w[0] = this.w[0] + d[0];
            this.w[1] = this.w[1] + (d[1] - 12.0F);
            this.w[2] = this.w[2] + d[2];
            turn(this.w, this.rootYaw, this.rootPitch, this.rootRoll);
            double lr = this.w[0] * this.px;
            double lu = (this.w[1] + 12.0) * this.px;
            double lf = this.w[2] * this.px;
            this.w[0] = this.ox + this.rx * lr + this.fx * lf;
            this.w[1] = this.oy + lu + this.lift;
            this.w[2] = this.oz + this.rz * lr + this.fz * lf;
         }
      }

      Vec3d point(int p, double r, double u, double f) {
         this.toWorld(p, r, u, f);
         return new Vec3d(this.w[0], this.w[1], this.w[2]);
      }

      double lowestY() {
         double low = Double.POSITIVE_INFINITY;

         for (int p = 0; p < this.parts.length; p++) {
            float[] d = this.parts[p];
            float layer = d[13];

            for (int corner = 0; corner < 8; corner++) {
               this.toWorld(
                  p,
                  (corner & 1) == 0 ? d[3] - layer : d[4] + layer,
                  (corner & 2) == 0 ? d[5] - layer : d[6] + layer,
                  (corner & 4) == 0 ? d[7] - layer : d[8] + layer
               );
               low = Math.min(low, this.w[1]);
            }
         }

         return low;
      }

      void draw(VertexConsumer skin, VertexConsumer light, Vec3d cam) {
         for (int p = 0; p < 6; p++) {
            float[] d = this.parts[p];
            this.box(skin, cam, p, d[9], d[10], 0.0F, false);
            this.box(skin, cam, p, d[11], d[12], d[13], false);
            if (light != null && (this.glow > 0.003F || this.band > 0.003F)) {
               this.box(light, cam, p, d[9], d[10], 0.0F, true);
            }
         }
      }

      Vec3d[] bounds(int part, float pixel) {
         float[] d = this.parts[part];
         float outer = d[13];
         return new Vec3d[]{
            new Vec3d(d[3] - outer, d[5] - outer, d[7] - outer).multiply(pixel),
            new Vec3d(d[4] + outer, d[6] + outer, d[8] + outer).multiply(pixel)
         };
      }

      void drawPart(
         VertexConsumer target, Vec3d cam, int part, Vec3d center, Vec3d right, Vec3d up, Vec3d forward, float pixel, float opacity, int tint
      ) {
         this.px = pixel;
         this.look(opacity, -1.0E9, 0.0F, 0.0F, tint);
         this.rigid = new KillShowcase.Puppet.Rigid(center, right, up, forward);

         try {
            float[] d = this.parts[part];
            this.box(target, cam, part, d[9], d[10], 0.0F, false);
            this.box(target, cam, part, d[11], d[12], d[13], false);
         } finally {
            this.rigid = null;
         }
      }

      private void box(VertexConsumer vc, Vec3d cam, int p, float tu, float tv, float g, boolean lit) {
         float[] d = this.parts[p];
         float r0 = d[3] - g;
         float r1 = d[4] + g;
         float u0 = d[5] - g;
         float u1 = d[6] + g;
         float f0 = d[7] - g;
         float f1 = d[8] + g;
         float wd = d[4] - d[3];
         float h = d[6] - d[5];
         float dp = d[8] - d[7];
         int strips = Math.max(1, Math.round(h / 2.0F));
         this.face(vc, cam, p, lit, strips, r1, u1, f1, r0, u1, f1, r0, u0, f1, r1, u0, f1, tu + dp, tv + dp, tu + dp + wd, tv + dp + h, 0.0F, 0.0F, 1.0F);
         this.face(
            vc,
            cam,
            p,
            lit,
            strips,
            r0,
            u1,
            f0,
            r1,
            u1,
            f0,
            r1,
            u0,
            f0,
            r0,
            u0,
            f0,
            tu + 2.0F * dp + wd,
            tv + dp,
            tu + 2.0F * dp + 2.0F * wd,
            tv + dp + h,
            0.0F,
            0.0F,
            -1.0F
         );
         this.face(vc, cam, p, lit, strips, r1, u1, f0, r1, u1, f1, r1, u0, f1, r1, u0, f0, tu, tv + dp, tu + dp, tv + dp + h, 1.0F, 0.0F, 0.0F);
         this.face(
            vc, cam, p, lit, strips, r0, u1, f1, r0, u1, f0, r0, u0, f0, r0, u0, f1, tu + dp + wd, tv + dp, tu + 2.0F * dp + wd, tv + dp + h, -1.0F, 0.0F, 0.0F
         );
         this.face(vc, cam, p, lit, 1, r1, u1, f0, r0, u1, f0, r0, u1, f1, r1, u1, f1, tu + dp, tv, tu + dp + wd, tv + dp, 0.0F, 1.0F, 0.0F);
         this.face(vc, cam, p, lit, 1, r1, u0, f1, r0, u0, f1, r0, u0, f0, r1, u0, f0, tu + dp + wd, tv + dp, tu + dp + 2.0F * wd, tv, 0.0F, -1.0F, 0.0F);
      }

      private void face(
         VertexConsumer vc,
         Vec3d cam,
         int p,
         boolean lit,
         int strips,
         float ar,
         float au,
         float af,
         float br,
         float bu,
         float bf,
         float cr,
         float cu,
         float cf,
         float dr,
         float du,
         float df,
         float ua,
         float va,
         float ub,
         float vb,
         float nr,
         float nu,
         float nf
      ) {
         double wx;
         double wy;
         double wz;
         if (this.rigid != null) {
            wx = nr * this.rigid.right.x + nu * this.rigid.up.x + nf * this.rigid.forward.x;
            wy = nr * this.rigid.right.y + nu * this.rigid.up.y + nf * this.rigid.forward.y;
            wz = nr * this.rigid.right.z + nu * this.rigid.up.z + nf * this.rigid.forward.z;
         } else {
            this.w[0] = nr;
            this.w[1] = nu;
            this.w[2] = nf;
            turn(this.w, this.yaw[p], this.pitch[p], this.roll[p]);
            turn(this.w, this.rootYaw, this.rootPitch, this.rootRoll);
            wx = this.rx * this.w[0] + this.fx * this.w[2];
            wy = this.w[1];
            wz = this.rz * this.w[0] + this.fz * this.w[2];
         }

         wx *= 0.55;
         wy = wy * 0.55 + 1.0;
         wz *= 0.55;
         double l = Math.sqrt(wx * wx + wy * wy + wz * wz);
         this.n[0] = (float)(wx / l);
         this.n[1] = (float)(wy / l);
         this.n[2] = (float)(wz / l);
         if (!(this.clipPixels > au) && !(this.clipTop < du)) {
            float top = this.clipTop < au && au > du ? (au - this.clipTop) / (au - du) : 0.0F;
            float bottom = this.clipPixels > du && au > du ? (au - this.clipPixels) / (au - du) : 1.0F;

            for (int k = 0; k < strips; k++) {
               float t0 = Math.max(top, (float)k / strips);
               float t1 = Math.min(bottom, (float)(k + 1) / strips);
               if (!(t1 <= t0)) {
                  float v0 = va + (vb - va) * t0;
                  float v1 = va + (vb - va) * t1;
                  this.vertex(vc, cam, p, lit, ar + (dr - ar) * t0, au + (du - au) * t0, af + (df - af) * t0, ua, v0);
                  this.vertex(vc, cam, p, lit, br + (cr - br) * t0, bu + (cu - bu) * t0, bf + (cf - bf) * t0, ub, v0);
                  this.vertex(vc, cam, p, lit, br + (cr - br) * t1, bu + (cu - bu) * t1, bf + (cf - bf) * t1, ub, v1);
                  this.vertex(vc, cam, p, lit, ar + (dr - ar) * t1, au + (du - au) * t1, af + (df - af) * t1, ua, v1);
               }
            }
         }
      }

      private void vertex(VertexConsumer vc, Vec3d cam, int p, boolean lit, float r, float u, float f, float tu, float tv) {
         this.toWorld(p, r, u, f);
         float a = KillShowcase.clamp01((float)((this.w[1] - this.level) / 0.16)) * this.alpha;
         int color;
         if (lit) {
            double e = (this.w[1] - this.bandY) / this.bandW;
            float g = (this.glow + this.band * (float)Math.exp(-e * e)) * KillShowcase.clamp01((float)((this.w[1] - this.level) / 0.05 + 1.0)) * this.alpha;
            g = KillShowcase.clamp01(g);
            int gr = (int)((this.glowTint >> 16 & 0xFF) * g);
            int gg = (int)((this.glowTint >> 8 & 0xFF) * g);
            int gb = (int)((this.glowTint & 0xFF) * g);
            color = (int)(255.0F * g) << 24 | gr << 16 | gg << 8 | gb;
         } else {
            color = (int)(255.0F * a) << 24 | this.tint;
         }

         vc.vertex((float)(this.w[0] - cam.x), (float)(this.w[1] - cam.y), (float)(this.w[2] - cam.z))
            .color(color)
            .texture(tu / 64.0F, tv / 64.0F)
            .overlay(OverlayTexture.DEFAULT_UV)
            .light(15728880)
            .normal(this.n[0], this.n[1], this.n[2]);
      }

      @Environment(EnvType.CLIENT)
      private record Rigid(Vec3d center, Vec3d right, Vec3d up, Vec3d forward) {
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Seraph extends Shapes.Shape {
      static final float DUR = 3.7F;
      static final float SIGIL = 0.06F;
      static final float HALO = 0.18F;
      static final float WINGS = 0.22F;
      static final float RISE0 = 0.35F;
      static final float PRE = 2.0F;
      static final float FLASH = 2.25F;
      private static final float[] BEATS = new float[]{0.42F, 1.02F, 1.62F};
      private static final int T2 = -6050858;
      private static final int T3 = -2892559;
      private static final int T4 = -1117194;
      private static final int T5 = -327961;
      private static final int WHITE = -1;
      private static final int G0 = -4294869;
      private static final int G1 = -1523344;
      private static final int G2 = -467805;
      private static final int HOLY = -855907;
      private static final int SKY = -5710593;
      private static final int TIP0 = -792890;
      private static final int TIP1 = -1324154;
      private static final float LX = 0.25F;
      private static final float LY = 0.83F;
      private static final float LZ = -0.5F;
      private static final int NF;
      private static final int[] F_SEG;
      private static final int[] F_TIER;
      private static final int[] F_GRP;
      private static final float[] F_T;
      private static final float[] F_ANG;
      private static final float[] F_LEN;
      private static final float[] F_W;
      private static final float[] F_RANK;
      private static final float[] TS = new float[]{0.0F, 0.12F, 0.26F, 0.4F, 0.54F, 0.67F, 0.78F, 0.87F, 0.94F, 1.0F};
      private static final float[] PROF = new float[TS.length];
      private static final int[][] GCOL = new int[5][TS.length];
      private static final int[][] GEDGE = new int[5][TS.length];
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final float s;
      final float half;
      final float kk;
      final float u;
      final double floor;
      final KillShowcase.Puppet puppet;
      static final int FEATHERS = 36;
      final double[] fx = new double[36];
      final double[] fy = new double[36];
      final double[] fz = new double[36];
      final float[] fvx = new float[36];
      final float[] fvy = new float[36];
      final float[] fvz = new float[36];
      final float[] frot = new float[36];
      final float[] fphase = new float[36];
      final float[] fsize = new float[36];
      int feathers;
      boolean started;
      boolean popped;
      boolean flashed;
      boolean twinkled;
      double lx;
      double ly;
      double lz;
      final boolean[] beaten = new boolean[BEATS.length];
      static final int TRAIL = 14;
      final double[][] trail = new double[2][42];
      final int[] trailN = new int[2];
      float trailClock;
      private final double[] px2 = new double[4];
      private final double[] py2 = new double[4];
      private final double[] th = new double[3];
      private final double[] sx3 = new double[TS.length * 3 + 1];
      private final double[] sy3 = new double[TS.length * 3 + 1];
      private final double[] sz3 = new double[TS.length * 3 + 1];
      private final int[] hc = new int[4];
      private double wox;
      private double woz;
      private double wnx;
      private double wnz;
      private double wsx;
      private double wsz;
      private double wshY;
      private double wspan;
      private double wcup;

      private static double sq(double v) {
         return v * v;
      }

      private static int lit(int c, float k, float alpha) {
         int r = Math.min(255, (int)((c >> 16 & 0xFF) * k));
         int g = Math.min(255, (int)((c >> 8 & 0xFF) * k));
         int bl = Math.min(255, (int)((c & 0xFF) * k));
         return (int)((c >>> 24 & 0xFF) * KillShowcase.clamp01(alpha)) << 24 | r << 16 | g << 8 | bl;
      }

      Seraph(KillVoxels.Kill k) {
         super(3.7F);
         this.kill = k;
         this.b = k.body();
         this.s = k.s();
         this.half = this.b.pixel * 0.5F;
         this.kk = Math.max(0.5F, this.b.height / 1.8F);
         this.u = 0.042F * this.kk * this.s;
         this.floor = KillVoxels.ground(k.pos());
         this.puppet = this.b.skin != null ? new KillShowcase.Puppet(this.b.slim) : null;
      }

      private float rise(float age) {
         float up = 1.25F * this.s * Easing.inOutCubic(KillShowcase.clamp01((age - 0.35F) / 1.65F));
         float dip = 0.14F * this.s * (float)Math.sin(Math.PI * KillShowcase.clamp01((age - 2.0F) / 0.25F));
         float t = Math.max(0.0F, age - 2.25F);
         return up - dip + 11.0F * this.s * t * t;
      }

      private static float beating(float age) {
         return KillShowcase.clamp01((age - 0.22F) / 0.3F) * (1.0F - Easing.smooth(KillShowcase.clamp01((age - 2.0F) / 0.2F)));
      }

      private static float gone(float age) {
         return Easing.smooth(KillShowcase.clamp01((age - 2.25F - 0.28F) / 0.24F));
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float dt = c.dt;
         float rise = this.rise(age);
         double bob = -Math.cos((Math.PI * 2) * (age - 0.12) / 0.6) * 0.06 * this.s * beating(age);
         if (!this.started) {
            this.started = true;
            this.opening();
         }

         if (this.puppet != null) {
            this.pose(age);
            this.puppet.place(this.b.origin, this.b.right, this.b.forward, this.b.pixel, rise + bob);
         }

         this.events(age, rise);
         this.drawHeaven(c, age, rise, bob);
         this.drawCircle(c, age, dt);
         this.drawStreams(c, age, rise);
         this.drawBody(c, age, dt, rise, bob);
         this.drawWings(c, age, dt, rise, bob);
         this.drawHalo(c, age, rise, bob);
         this.drawRays(c, age, rise);
         this.drawLaunch(c, age, rise);
         this.drawFeathers(c, age, dt);
         if (dt > 0.0F) {
            this.clouds(age, dt, rise + bob);
         }
      }

      private void clouds(float age, float dt, double lift) {
         if (!(age > 2.25F)) {
            double feet = this.b.origin.y + lift;
            float rate = age < 0.5F ? 70.0F : (age > 2.0F ? 60.0F : 38.0F);
            int n = (int)(dt * rate) + (KillShowcase.R.nextFloat() < dt * rate % 1.0F ? 1 : 0);

            for (int i = 0; i < n; i++) {
               double a = KillShowcase.R.nextDouble() * Math.PI * 2.0;
               double r = (0.12 + KillShowcase.R.nextDouble() * 0.3) * this.kk * this.s;
               double y = feet + KillShowcase.R.nextDouble() * this.b.height * 0.55;
               float out = 0.25F + KillShowcase.R.nextFloat() * 0.55F;
               Fx.spawn()
                  .at(this.b.origin.x + Math.cos(a) * r, y, this.b.origin.z + Math.sin(a) * r)
                  .vel(Math.cos(a) * out, -0.25 - KillShowcase.R.nextDouble() * 0.35, Math.sin(a) * out)
                  .drag(0.9F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size((0.2F + KillShowcase.R.nextFloat() * 0.14F) * this.kk * this.s, (0.5F + KillShowcase.R.nextFloat() * 0.25F) * this.kk * this.s)
                  .life(0.8F + KillShowcase.R.nextFloat() * 0.5F)
                  .color(KillShowcase.R.nextInt(5) == 0 ? -1117194 : -1)
                  .fade(0.12F, 0.6F)
                  .spin(KillShowcase.R.nextFloat() * 6.28F, (KillShowcase.R.nextFloat() - 0.5F) * 1.5F);
            }

            if (KillShowcase.R.nextFloat() < dt * (age < 0.5F ? 40.0F : 16.0F)) {
               double a = KillShowcase.R.nextDouble() * Math.PI * 2.0;
               double r = (0.2 + KillShowcase.R.nextDouble() * 0.5) * this.kk * this.s;
               int col = KillShowcase.R.nextInt(3) == 0 ? -15124 : (KillShowcase.R.nextBoolean() ? -855907 : -1);
               Fx.spawn()
                  .at(
                     this.b.origin.x + Math.cos(a) * r,
                     feet + KillShowcase.R.nextDouble() * (this.b.height + 0.3),
                     this.b.origin.z + Math.sin(a) * r
                  )
                  .vel(0.0, 0.25, 0.0)
                  .drag(0.95F)
                  .sprite(KillShowcase.R.nextInt(3) == 0 ? Sprite.GLINT : Sprite.STAR)
                  .size((0.12F + KillShowcase.R.nextFloat() * 0.1F) * this.s, 0.0F)
                  .life(0.45F + KillShowcase.R.nextFloat() * 0.35F)
                  .color(col)
                  .spin(KillShowcase.R.nextFloat(), 1.5F)
                  .flicker(0.25F);
            }
         }
      }

      private void drawLaunch(Shapes.Ctx c, float age, float rise) {
         if (!(age < 2.25F)) {
            float t = age - 2.25F;
            float a = 1.0F - KillShowcase.clamp01((t - 0.15F) / 0.6F);
            if (a > 0.0F) {
               double top = this.b.origin.y + rise + this.b.height * 0.5;
               double y0 = this.ly + Math.min(top - this.ly, t * 1.5);
               float w = 0.16F * this.kk * this.s;
               c.ribbon(this.lx, y0, this.lz, this.lx, top, this.lz, w * 0.4F, w, Colors.fade(-327961, 0.0F), Colors.fade(-855907, 0.85F * a));
               c.ribbon(this.lx, y0, this.lz, this.lx, top, this.lz, w * 1.6F, w * 3.0F, Colors.fade(-855907, 0.0F), Colors.fade(-855907, 0.3F * a));
            }

            if (!this.twinkled && t >= 0.47F) {
               this.twinkled = true;
               double y = this.b.origin.y + rise + this.b.height * 0.5;
               Fx.spawn().at(this.lx, y, this.lz).sprite(Sprite.STAR).size(0.1F * this.s, 1.9F * this.s).life(0.5F).color(-1).spin(0.0F, 3.0F).fade(0.0F, 0.7F);
               Fx.spawn()
                  .at(this.lx, y, this.lz)
                  .sprite(Sprite.GLINT)
                  .size(0.3F * this.s, 2.4F * this.s)
                  .life(0.4F)
                  .color(-855907)
                  .spin(0.6F, -2.0F)
                  .fade(0.0F, 0.8F);
               Fx.spawn().at(this.lx, y, this.lz).sprite(Sprite.GLOW).size(0.4F * this.s, 2.0F * this.s).life(0.35F).color(-327961).fade(0.0F, 1.0F);
            }
         }
      }

      private void opening() {
         double x = this.b.origin.x;
         double z = this.b.origin.z;
         Fx.spawn()
            .at(x, this.floor + 0.05, z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.RING)
            .size(0.2F * this.s, 3.0F * this.kk * this.s)
            .life(0.55F)
            .color(Colors.withAlpha(-855907, 0.85F))
            .fade(0.0F, 0.8F)
            .drag(1.0F);
         Fx.spawn()
            .at(x, this.floor + 0.04, z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.GLOW)
            .size(0.5F * this.s, 2.6F * this.kk * this.s)
            .life(0.5F)
            .color(Colors.withAlpha(-327961, 0.5F))
            .fade(0.0F, 0.9F)
            .drag(1.0F);

         for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2.0 / 14.0 + KillShowcase.R.nextDouble() * 0.3;
            float sp = 1.3F + KillShowcase.R.nextFloat() * 0.8F;
            Fx.spawn()
               .at(x + Math.cos(a) * 0.25 * this.kk, this.floor + 0.15 + KillShowcase.R.nextDouble() * 0.15, z + Math.sin(a) * 0.25 * this.kk)
               .vel(Math.cos(a) * sp, 0.15 + KillShowcase.R.nextDouble() * 0.25, Math.sin(a) * sp)
               .drag(0.86F)
               .sprite(Sprite.SMOKE)
               .additive(false)
               .size((0.35F + KillShowcase.R.nextFloat() * 0.2F) * this.s, (0.8F + KillShowcase.R.nextFloat() * 0.3F) * this.s)
               .life(0.9F + KillShowcase.R.nextFloat() * 0.5F)
               .color(KillShowcase.R.nextInt(4) == 0 ? -1117194 : -1)
               .fade(0.1F, 0.6F)
               .spin(KillShowcase.R.nextFloat() * 6.28F, KillShowcase.R.nextFloat() - 0.5F);
         }
      }

      private void events(float age, float rise) {
         Vec3d right = this.b.right;
         Vec3d fwd = this.b.forward;
         double shY = this.b.origin.y + this.b.height * 0.72 + rise;
         if (!this.popped && age >= 0.26F) {
            this.popped = true;
            double x = this.b.origin.x - fwd.x * 0.25 * this.kk;
            double z = this.b.origin.z - fwd.z * 0.25 * this.kk;
            Fx.spawn().at(x, shY, z).sprite(Sprite.GLOW).size(0.3F * this.s, 1.4F * this.kk * this.s).life(0.35F).color(-327961).fade(0.0F, 1.0F);

            for (int i = 0; i < 6; i++) {
               int sgn = i % 2 == 0 ? 1 : -1;
               Fx.spawn()
                  .at(x + right.x * sgn * 0.3, shY, z + right.z * sgn * 0.3)
                  .vel(
                     right.x * sgn * (1.5 + KillShowcase.R.nextDouble()) - fwd.x * 0.6,
                     0.8 + KillShowcase.R.nextDouble(),
                     right.z * sgn * (1.5 + KillShowcase.R.nextDouble()) - fwd.z * 0.6
                  )
                  .drag(0.88F)
                  .gravity(0.5F)
                  .sprite(Sprite.FEATHER)
                  .additive(false)
                  .size(0.16F * this.s, 0.12F * this.s)
                  .life(1.0F + KillShowcase.R.nextFloat() * 0.4F)
                  .color(-327961)
                  .spin(KillShowcase.R.nextFloat() * 6.28F, (KillShowcase.R.nextFloat() - 0.5F) * 5.0F)
                  .fade(0.0F, 0.4F);
            }
         }

         for (int i = 0; i < BEATS.length; i++) {
            if (!this.beaten[i] && !(age < BEATS[i])) {
               this.beaten[i] = true;
               double y = this.b.origin.y + rise + 0.05;
               Fx.spawn()
                  .at(this.b.origin.x, y, this.b.origin.z)
                  .mode(Fx.Mode.FLAT)
                  .sprite(Sprite.RING_THIN)
                  .size(0.3F * this.s, 2.2F * this.kk * this.s)
                  .life(0.5F)
                  .color(Colors.withAlpha(-327961, 0.75F))
                  .fade(0.0F, 0.9F)
                  .drag(1.0F);

               for (int q = 0; q < 2; q++) {
                  int sgn = q == 0 ? 1 : -1;
                  double fx0 = this.b.origin.x + right.x * sgn * 0.8 * this.kk - fwd.x * 0.3;
                  double fz0 = this.b.origin.z + right.z * sgn * 0.8 * this.kk - fwd.z * 0.3;
                  Fx.spawn()
                     .at(fx0, shY - 0.2, fz0)
                     .vel(right.x * sgn * 0.6, -0.2, right.z * sgn * 0.6)
                     .drag(0.9F)
                     .gravity(0.35F)
                     .sprite(Sprite.FEATHER)
                     .additive(false)
                     .size(0.15F * this.s, 0.12F * this.s)
                     .life(1.3F)
                     .color(-327961)
                     .spin(KillShowcase.R.nextFloat() * 6.28F, (KillShowcase.R.nextFloat() - 0.5F) * 3.0F)
                     .fade(0.0F, 0.35F);
               }
            }
         }

         if (!this.flashed && age >= 2.25F) {
            this.flashed = true;
            double cx = this.b.origin.x;
            double cy = this.b.origin.y + this.b.height * 0.5 + rise;
            double cz = this.b.origin.z;
            this.lx = cx;
            this.ly = cy;
            this.lz = cz;
            Fx.spawn().at(cx, cy, cz).sprite(Sprite.CORE).size(0.2F * this.s, 2.4F * this.kk * this.s).life(0.35F).color(-1).fade(0.0F, 1.0F);
            Fx.spawn()
               .at(cx, cy, cz)
               .sprite(Sprite.STAR)
               .size(0.5F * this.s, 3.0F * this.kk * this.s)
               .life(0.5F)
               .color(-855907)
               .spin(0.0F, 0.8F)
               .fade(0.0F, 0.9F);
            KillShowcase.glint(cx, cy, cz, 1.6F * this.s, -327961);
            Fx.spawn()
               .at(cx, this.floor + 0.05, cz)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.RING)
               .size(0.5F * this.s, 3.6F * this.kk * this.s)
               .life(0.6F)
               .color(Colors.withAlpha(-855907, 0.8F))
               .fade(0.0F, 0.85F)
               .drag(1.0F);
            Fx.spawn()
               .at(cx, cy - this.b.height * 0.4, cz)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.RING_THIN)
               .size(0.3F * this.s, 2.6F * this.kk * this.s)
               .life(0.45F)
               .color(Colors.withAlpha(-1, 0.9F))
               .fade(0.0F, 0.9F)
               .drag(1.0F);

            for (int i = 0; i < 26; i++) {
               double a = i * Math.PI * 2.0 / 26.0 + KillShowcase.R.nextDouble() * 0.2;
               float sp = 1.6F + KillShowcase.R.nextFloat() * 1.2F;
               Fx.spawn()
                  .at(cx + Math.cos(a) * 0.2, cy - this.b.height * 0.25 + KillShowcase.R.nextDouble() * 0.4, cz + Math.sin(a) * 0.2)
                  .vel(Math.cos(a) * sp, -0.2 + KillShowcase.R.nextDouble() * 0.5, Math.sin(a) * sp)
                  .drag(0.85F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size((0.3F + KillShowcase.R.nextFloat() * 0.2F) * this.kk * this.s, (0.8F + KillShowcase.R.nextFloat() * 0.3F) * this.kk * this.s)
                  .life(1.1F + KillShowcase.R.nextFloat() * 0.5F)
                  .color(-1)
                  .fade(0.05F, 0.65F)
                  .spin(KillShowcase.R.nextFloat() * 6.28F, KillShowcase.R.nextFloat() - 0.5F);
            }

            for (int i = 0; i < 46; i++) {
               Vec3d v = KillShowcase.randomDir().multiply(0.6 + KillShowcase.R.nextDouble() * 1.6);
               int col = i % 4 == 0 ? -5710593 : (i % 4 == 1 ? -6224 : (i % 4 == 2 ? -855907 : -327961));
               Fx.spawn()
                  .at(cx, cy, cz)
                  .vel(v.x, Math.abs(v.y) * 0.6 + 0.4, v.z)
                  .drag(0.9F)
                  .gravity(0.55F)
                  .sprite(i % 3 == 0 ? Sprite.GLINT : (i % 3 == 1 ? Sprite.STAR : Sprite.DOT))
                  .size((i % 3 == 2 ? 0.05F : 0.13F + KillShowcase.R.nextFloat() * 0.07F) * this.s, 0.0F)
                  .life(1.2F + KillShowcase.R.nextFloat() * 0.6F)
                  .color(col)
                  .spin(KillShowcase.R.nextFloat(), 2.0F)
                  .flicker(0.35F)
                  .fade(0.0F, 0.4F);
            }

            if (this.kill.shake() > 0.0F) {
               CameraFx.shake(0.4F * this.kill.shake());
            }
         }
      }

      private static void groundArc(Shapes.Ctx c, double x, double y, double z, double r, double a0, double a1, float w, int color) {
         if (!(r <= 0.002) && color >>> 24 >= 2) {
            int n = Math.max(4, (int)(Math.abs(a1 - a0) * Math.max(6.0, r * 14.0)));
            int soft = Colors.fade(color, 0.28F);
            double px = x + Math.cos(a0) * r;
            double pz = z + Math.sin(a0) * r;

            for (int i = 1; i <= n; i++) {
               double a = a0 + (a1 - a0) * i / n;
               double nx = x + Math.cos(a) * r;
               double nz = z + Math.sin(a) * r;
               c.groundLine(px, pz, nx, nz, y, w * 3.0F, w * 3.0F, soft, soft);
               c.groundLine(px, pz, nx, nz, y + 0.001, w, w, color, color);
               px = nx;
               pz = nz;
            }
         }
      }

      private static void groundStroke(Shapes.Ctx c, double x0, double z0, double x1, double z1, double y, float w, int color) {
         c.groundLine(x0, z0, x1, z1, y, w * 3.0F, w * 3.0F, Colors.fade(color, 0.28F), Colors.fade(color, 0.28F));
         c.groundLine(x0, z0, x1, z1, y + 0.001, w, w, color, color);
      }

      private void drawCircle(Shapes.Ctx c, float age, float dt) {
         float grow = Easing.outBack(KillShowcase.clamp01((age - 0.06F) / 0.4F));
         float sweep = Easing.outCubic(KillShowcase.clamp01((age - 0.06F) / 0.55F));
         float out = 1.0F - Easing.smooth(KillShowcase.clamp01((age - 3.0F) / 0.6F));
         float a = Math.min(1.0F, Math.max(0.0F, grow)) * out;
         if (!(a <= 0.01F)) {
            float beat = 0.0F;

            for (float bt : BEATS) {
               beat = Math.max(beat, (float)Math.exp(-sq((age - bt) / 0.09)));
            }

            if (age >= 2.25F) {
               beat = Math.max(beat, 1.0F - KillShowcase.clamp01((age - 2.25F) / 0.4F));
            }

            float glow = 0.75F + 0.25F * beat;
            double x = this.b.origin.x;
            double y = this.floor + 0.02;
            double z = this.b.origin.z;
            double r1 = 1.05 * this.kk * this.s * grow;
            double r2 = r1 * 0.9;
            double r3 = r1 * 0.5;
            double rot = age * 0.4;
            double rot2 = -age * 0.6;
            float w = 0.028F * this.kk * this.s;
            groundArc(c, x, y, z, r1, rot, rot + (Math.PI * 2) * sweep, w, Colors.fade(-1523344, a * glow));
            groundArc(c, x, y + 0.002, z, r2, -rot, -rot - (Math.PI * 2) * sweep, w * 0.45F, Colors.fade(-327961, 0.85F * a * glow));
            groundArc(c, x, y + 0.004, z, r3, rot2, rot2 + (Math.PI * 2) * sweep, w * 0.6F, Colors.fade(-467805, a * glow));

            for (int k = 0; k < 8 && !(sweep < (k + 1) / 8.0F); k++) {
               double a0 = rot + k * Math.PI / 4.0;
               double a1 = rot + (k + 3) * Math.PI / 4.0;
               groundStroke(
                  c,
                  x + Math.cos(a0) * r2,
                  z + Math.sin(a0) * r2,
                  x + Math.cos(a1) * r2,
                  z + Math.sin(a1) * r2,
                  y + 0.006,
                  w * 0.4F,
                  Colors.fade(-855907, 0.7F * a * glow)
               );
            }

            for (int k = 0; k < 8 && !(sweep < (k + 1) / 8.0F); k++) {
               double a0 = rot2 + k * Math.PI / 4.0;
               double a1 = rot2 + (k + 2) * Math.PI / 4.0;
               groundStroke(
                  c,
                  x + Math.cos(a0) * r3,
                  z + Math.sin(a0) * r3,
                  x + Math.cos(a1) * r3,
                  z + Math.sin(a1) * r3,
                  y + 0.008,
                  w * 0.35F,
                  Colors.fade(-327961, 0.6F * a * glow)
               );
            }

            for (int k = 0; k < 8; k++) {
               double ang = rot + k * Math.PI / 4.0 + (Math.PI / 8);
               double rr = r1 * 1.13;
               float on = KillShowcase.clamp01((age - 0.35F - k * 0.07F) / 0.1F);
               int col = Colors.lerp(-4294869, -855907, on);
               c.flat(
                  Sprite.DIAMOND,
                  x + Math.cos(ang) * rr,
                  y + 0.01,
                  z + Math.sin(ang) * rr,
                  0.11F * this.kk * this.s * grow,
                  (float)(-ang),
                  Colors.fade(col, (0.35F + 0.65F * on) * a * glow)
               );
            }

            c.flat(Sprite.GLOW, x, y + 0.012, z, (float)r1 * 2.4F, 0.0F, Colors.fade(-855907, 0.28F * a * glow));
            if (dt > 0.0F && age < 2.9F && KillShowcase.R.nextFloat() < dt * 22.0F) {
               double ang = KillShowcase.R.nextDouble() * Math.PI * 2.0;
               Fx.spawn()
                  .at(x + Math.cos(ang) * r1, this.floor + 0.05, z + Math.sin(ang) * r1)
                  .vel(0.0, 1.1 + KillShowcase.R.nextDouble() * 0.8, 0.0)
                  .drag(0.98F)
                  .sprite(Sprite.DOT)
                  .streak(0.14F)
                  .size(0.03F * this.s, 0.0F)
                  .life(0.8F)
                  .color(KillShowcase.R.nextInt(3) == 0 ? -5710593 : -855907)
                  .fade(0.1F, 0.6F);
            }
         }
      }

      private void drawHeaven(Shapes.Ctx c, float age, float rise, double bob) {
         float on = Easing.smooth(KillShowcase.clamp01((age - 0.05F) / 0.4F)) * (1.0F - Easing.smooth(KillShowcase.clamp01((age - 2.25F - 0.3F) / 0.6F)));
         if (!(on <= 0.0F)) {
            double x = this.b.origin.x;
            double z = this.b.origin.z;
            double top = this.floor + 9.0 * this.s;
            double rTop = 0.45 * this.kk * this.s;
            double rBottom = 1.12 * this.kk * this.s;

            for (int k = 0; k < 8; k++) {
               double a = k * Math.PI / 4.0 + age * 0.25;
               float breathe = 0.75F + 0.25F * (float)Math.sin(age * 2.3 + k * 1.7);
               double tx = x + Math.cos(a) * rTop;
               double tz = z + Math.sin(a) * rTop;
               double bx = x + Math.cos(a) * rBottom;
               double bz = z + Math.sin(a) * rBottom;
               c.ribbon(
                  tx,
                  top,
                  tz,
                  bx,
                  this.floor + 0.05,
                  bz,
                  0.06F * this.s,
                  0.2F * this.kk * this.s,
                  Colors.fade(-855907, 0.0F),
                  Colors.fade(k % 2 == 0 ? -855907 : -327961, 0.2F * on * breathe)
               );
               c.ribbon(
                  tx,
                  top,
                  tz,
                  bx,
                  this.floor + 0.05,
                  bz,
                  0.02F * this.s,
                  0.05F * this.kk * this.s,
                  Colors.fade(-1, 0.0F),
                  Colors.fade(-1, 0.32F * on * breathe)
               );
            }

            float away = gone(age);
            if (away < 1.0F && age > 0.22F) {
               Vec3d back = this.puppet != null
                  ? this.puppet.point(1, 0.0, 20.0, -6.0)
                  : new Vec3d(
                     x - this.b.forward.x * 0.3, this.b.origin.y + this.b.height * 0.6 + rise + bob, z - this.b.forward.z * 0.3
                  );
               float pop = Easing.outCubic(KillShowcase.clamp01((age - 0.22F) / 0.5F)) * (1.0F - away);
               c.sprite(Sprite.GLOW, back.x, back.y, back.z, 2.0F * this.kk * this.s * pop, 0.0F, Colors.fade(-855907, 0.22F * pop));
               c.sprite(
                  Sprite.STAR, back.x, back.y, back.z, 2.6F * this.kk * this.s * pop, age * 0.3F, Colors.fade(-327961, 0.14F * pop)
               );
            }
         }
      }

      private void drawStreams(Shapes.Ctx c, float age, float rise) {
         float on = KillShowcase.clamp01((age - 0.3F) / 0.3F) * (1.0F - KillShowcase.clamp01((age - 2.1F) / 0.4F));
         if (!(on <= 0.0F)) {
            double top = this.b.height + rise + 0.5;
            int n = 14;

            for (int j = 0; j < 3; j++) {
               int col = j == 0 ? -1523344 : (j == 1 ? -327961 : -5710593);
               float head = ((age - 0.3F) * 0.75F + j / 3.0F) % 1.0F;
               double px = 0.0;
               double py = 0.0;
               double pz = 0.0;

               for (int q = 0; q <= n; q++) {
                  float hh = head - q * 0.022F;
                  if (hh < 0.0F) {
                     break;
                  }

                  double ang = j * 2.094 + hh * 9.0 + age * 0.5;
                  double r = (0.62 - 0.25 * hh) * this.kk * this.s;
                  double x = this.b.origin.x + Math.cos(ang) * r;
                  double y = this.floor + 0.05 + hh * top;
                  double z = this.b.origin.z + Math.sin(ang) * r;
                  float topFade = 1.0F - Easing.smooth(KillShowcase.clamp01((hh - 0.8F) / 0.2F));
                  if (q == 0) {
                     c.sprite(Sprite.GLOW, x, y, z, 0.22F * this.kk * this.s, 0.0F, Colors.fade(col, 0.6F * on * topFade));
                  } else {
                     float f0 = 1.0F - (float)(q - 1) / n;
                     float f1 = 1.0F - (float)q / n;
                     c.ribbon(
                        px,
                        py,
                        pz,
                        x,
                        y,
                        z,
                        0.035F * f0 * this.kk * this.s,
                        0.035F * f1 * this.kk * this.s,
                        Colors.fade(col, 0.85F * on * f0 * topFade),
                        Colors.fade(col, 0.85F * on * f1 * topFade)
                     );
                  }

                  px = x;
                  py = y;
                  pz = z;
               }
            }
         }
      }

      private void pose(float age) {
         KillShowcase.Puppet q = this.puppet;
         float live = Easing.smooth(KillShowcase.clamp01((age - 0.1F) / 0.35F));
         float recoil = (float)Math.sin(Math.PI * KillShowcase.clamp01(age / 0.3F));
         float pre = Easing.smooth(KillShowcase.clamp01((age - 2.0F) / 0.25F));
         float fly = Easing.outCubic(KillShowcase.clamp01((age - 2.25F) / 0.18F));
         float beat = beating(age);
         double ph = (Math.PI * 2) * (age - 0.12) / 0.6;
         float flap = (float)Math.sin(ph - 0.5);
         float calm = live * (1.0F - pre) * (1.0F - fly);
         q.rootPitch = -0.25F * recoil * (1.0F - live) + calm * 0.1F * (float)Math.sin(age * 2.7) + 0.25F * pre * (1.0F - fly) - 0.1F * fly;
         q.rootRoll = calm * 0.13F * (float)Math.sin(age * 2.2);
         q.rootYaw = calm * 0.38F * (float)Math.sin(age * 1.6) + fly * (age - 2.25F) * 5.0F;

         for (int side = 0; side < 2; side++) {
            float sgn = side == 0 ? 1.0F : -1.0F;
            int arm = side == 0 ? 2 : 3;
            int leg = side == 0 ? 4 : 5;
            float armCalm = 1.05F + 0.5F * beat * flap + 0.12F * (float)Math.sin(age * 3.3 + side * 2.1);
            q.roll[arm] = sgn * (0.55F * recoil * (1.0F - live) + calm * armCalm + pre * (1.0F - fly) * 0.35F + fly * 2.85F);
            q.pitch[arm] = -0.4F * recoil * (1.0F - live) + calm * (0.2F + 0.3F * (float)Math.sin(age * 3.1 + side * 2.4)) + pre * (1.0F - fly) * 0.5F;
            q.yaw[arm] = 0.0F;
            q.pitch[leg] = 0.3F * recoil * (1.0F - live)
               + calm * 0.45F * (float)Math.sin(age * 3.4 + side * Math.PI)
               + pre * (1.0F - fly) * 0.55F
               - fly * 0.12F;
            q.roll[leg] = sgn * (0.08F * calm + 0.02F * fly);
         }

         q.pitch[0] = 0.45F * recoil * (1.0F - live) + calm * (0.15F + 0.2F * (float)Math.sin(age * 2.0)) + 0.1F * pre + 0.45F * fly;
         q.yaw[0] = calm * 0.32F * (float)Math.sin(age * 1.3 + 0.5);
         q.roll[0] = calm * 0.1F * (float)Math.sin(age * 1.9);
      }

      private void drawBody(Shapes.Ctx c, float age, float dt, float rise, double bob) {
         float holy = Easing.smooth(KillShowcase.clamp01((age - 0.1F) / 1.0F));
         float flash = 1.0F - KillShowcase.clamp01(age / 0.12F);
         float pulse = 0.5F + 0.5F * (float)Math.sin(age * 9.0F);
         float away = gone(age);
         if (!(away >= 1.0F)) {
            float launch = age >= 2.25F ? 1.0F - KillShowcase.clamp01((age - 2.25F) / 0.5F) : 0.0F;
            if (this.puppet != null) {
               this.puppet.look(1.0F - away, -1.0E9, 0.12F * holy + 0.05F * holy * pulse + 0.85F * flash + 0.55F * launch, 0.0F, Colors.lerp(-1, -2330, holy));
               VertexConsumer skin = c.blocks(Mc.skinLayer(this.b.skin));
               VertexConsumer light = c.blocks(Mc.skinGlowLayer(this.b.skin));
               this.puppet.draw(skin, light, c.cam);
            } else {
               for (int i = 0; i < this.b.count; i++) {
                  int col = Colors.lerp(this.b.color[i], -327961, 0.3F * holy + 0.5F * launch);
                  if (flash > 0.0F) {
                     col = Colors.lerp(col, -1, flash);
                  }

                  c.cube(this.b.x[i], this.b.y[i] + rise + bob, this.b.z[i], this.half, this.b.yaw, 0.0F, Colors.fade(col, 1.0F - away));
               }
            }

            double cy = this.b.origin.y + this.b.height * 0.55 + rise + bob;
            float inner = holy * (1.0F - away);
            if (inner > 0.0F) {
               c.sprite(
                  Sprite.GLOW,
                  this.b.origin.x,
                  cy,
                  this.b.origin.z,
                  (0.9F + 0.15F * pulse + 0.6F * launch) * this.kk * this.s,
                  0.0F,
                  Colors.fade(-855907, (0.22F + 0.3F * launch) * inner)
               );
            }
         }
      }

      private void put(int i, double x2, double y2, double d) {
         double dd = d + this.wcup * sq(Math.max(0.0, x2) / this.wspan);
         this.sx3[i] = this.wsx + this.wox * x2 + this.wnx * dd;
         this.sy3[i] = this.wshY + y2;
         this.sz3[i] = this.wsz + this.woz * x2 + this.wnz * dd;
      }

      private void face(Shapes.Ctx c, int i0, int i1, int i2, int i3, int c0, int c1, int c2, int c3, float alpha) {
         double ax = this.sx3[i2] - this.sx3[i0];
         double ay = this.sy3[i2] - this.sy3[i0];
         double az = this.sz3[i2] - this.sz3[i0];
         double bx = this.sx3[i3] - this.sx3[i1];
         double by = this.sy3[i3] - this.sy3[i1];
         double bz = this.sz3[i3] - this.sz3[i1];
         double nx = ay * bz - az * by;
         double ny = az * bx - ax * bz;
         double nz = ax * by - ay * bx;
         double len = Math.sqrt(nx * nx + ny * ny + nz * nz);
         float k = len < 1.0E-12 ? 0.9F : 0.74F + 0.26F * (float)Math.abs((nx * 0.25 + ny * 0.83F + nz * -0.5) / len);
         c.quad(
            this.sx3[i0],
            this.sy3[i0],
            this.sz3[i0],
            this.sx3[i1],
            this.sy3[i1],
            this.sz3[i1],
            this.sx3[i2],
            this.sy3[i2],
            this.sz3[i2],
            this.sx3[i3],
            this.sy3[i3],
            this.sz3[i3],
            lit(c0, k, alpha),
            lit(c1, k, alpha),
            lit(c2, k, alpha),
            lit(c3, k, alpha)
         );
      }

      private void drawWings(Shapes.Ctx c, float age, float dt, float rise, double bob) {
         float pop = Easing.outBack(KillShowcase.clamp01((age - 0.22F) / 0.3F));
         if (!(pop <= 0.0F)) {
            float gone = gone(age);
            boolean burst = this.feathers == 0 && age >= 2.25F;
            if (!(gone >= 1.0F) || burst) {
               float open = Easing.outCubic(KillShowcase.clamp01((age - 0.22F) / 0.5F));
               double phase = (Math.PI * 2) * (age - 0.12) / 0.6;
               float pre = Easing.smooth(KillShowcase.clamp01((age - 2.0F) / 0.25F));
               float down = Easing.outCubic(KillShowcase.clamp01((age - 2.25F) / 0.14F));
               float amp = 0.55F * beating(age) + 0.22F * down;
               if (age > 2.25F) {
                  phase = 22.305307F + (age - 2.25F) * 2.0F * Math.PI * 3.2;
               }

               double lift = 0.85 * pre - 1.25 * down * (1.0 - 0.6 * KillShowcase.clamp01((age - 2.25F - 0.14F) / 0.2F));
               this.th[0] = Math.toRadians(-55.0F + 112.0F * open) + amp * Math.sin(phase) + lift;
               this.th[1] = this.th[0] + Math.toRadians(-12.0F - 25.0F * (1.0F - open)) + 0.5 * amp * Math.sin(phase - 0.8) - 0.25 * pre;
               this.th[2] = this.th[1] + Math.toRadians(-48.0F - 30.0F * (1.0F - open)) + 0.6 * amp * Math.sin(phase - 1.4) + 0.2 * pre + 0.3 * down;
               float fan = 0.35F + 0.65F * open + 0.08F * (float)Math.cos(phase);
               float sc = pop;
               float alpha = 1.0F - gone;
               double l1 = 0.35 * this.kk * this.s * sc;
               double l2 = 0.43 * this.kk * this.s * sc;
               double l3 = 0.5 * this.kk * this.s * sc;
               this.px2[0] = 0.0;
               this.py2[0] = 0.0;
               this.px2[1] = l1 * Math.cos(this.th[0]);
               this.py2[1] = l1 * Math.sin(this.th[0]);
               this.px2[2] = this.px2[1] + l2 * Math.cos(this.th[1]);
               this.py2[2] = this.py2[1] + l2 * Math.sin(this.th[1]);
               this.px2[3] = this.px2[2] + l3 * Math.cos(this.th[2]);
               this.py2[3] = this.py2[2] + l3 * Math.sin(this.th[2]);
               this.wspan = l1 + l2 + l3;
               this.wcup = -0.22 * this.kk * this.s * sc;
               double beta = 1.3 - 1.0 * open;
               Vec3d right = this.b.right;
               Vec3d fwd = this.b.forward;
               Vec3d back = this.puppet != null ? this.puppet.point(1, 0.0, 22.0, -3.0) : null;
               this.wshY = back != null ? back.y : this.b.origin.y + this.b.height * 0.72 + rise + bob;
               float uu = this.u * sc;
               float trailOn = KillShowcase.clamp01((age - 0.35F) / 0.2F) * (1.0F - gone);
               boolean sample = false;
               if (dt > 0.0F) {
                  this.trailClock += dt;
                  if (this.trailClock >= 0.018F) {
                     this.trailClock = 0.0F;
                     sample = true;
                  }
               }

               for (int w = 0; w < 2; w++) {
                  int sgn = w == 0 ? -1 : 1;
                  this.wox = right.x * sgn * Math.cos(beta) - fwd.x * Math.sin(beta);
                  this.woz = right.z * sgn * Math.cos(beta) - fwd.z * Math.sin(beta);
                  this.wnx = -this.woz;
                  this.wnz = this.wox;
                  if (this.wnx * -fwd.x + this.wnz * -fwd.z < 0.0) {
                     this.wnx = -this.wnx;
                     this.wnz = -this.wnz;
                  }

                  if (back != null) {
                     this.wsx = back.x + right.x * sgn * 0.09 * this.kk;
                     this.wsz = back.z + right.z * sgn * 0.09 * this.kk;
                  } else {
                     this.wsx = this.b.origin.x - fwd.x * 0.18 * this.kk + right.x * sgn * 0.09 * this.kk;
                     this.wsz = this.b.origin.z - fwd.z * 0.18 * this.kk + right.z * sgn * 0.09 * this.kk;
                  }

                  if (alpha > 0.01F) {
                     for (int f = 0; f < NF; f++) {
                        int seg = F_SEG[f];
                        double rx = this.px2[seg] + (this.px2[seg + 1] - this.px2[seg]) * F_T[f];
                        double ry = this.py2[seg] + (this.py2[seg + 1] - this.py2[seg]) * F_T[f];
                        double ang = this.th[seg] + F_ANG[f] * (seg > 0 ? 0.35 + 0.65 * fan : 1.0);
                        double dX = Math.cos(ang);
                        double dY = Math.sin(ang);
                        double len = F_LEN[f] * uu;
                        double hw = F_W[f] * uu * 0.5;
                        double base = (F_TIER[f] * 0.045 + F_RANK[f] * 0.0018) * this.kk * this.s * sc;
                        double bend = -0.1 * len;

                        for (int q = 0; q < TS.length; q++) {
                           double t = TS[q];
                           double hwq = hw * PROF[q];
                           double d = base + bend * t * t;
                           double cx = rx + dX * len * t;
                           double cy = ry + dY * len * t;
                           this.put(q * 3, cx - dY * hwq, cy + dX * hwq, d);
                           this.put(q * 3 + 1, cx, cy, d + 0.22 * hwq);
                           this.put(q * 3 + 2, cx + dY * hwq, cy - dX * hwq, d);
                        }

                        int[] gc = GCOL[F_GRP[f]];
                        int[] ge = GEDGE[F_GRP[f]];

                        for (int q = 0; q < TS.length - 1; q++) {
                           int a0 = q * 3;
                           int a1 = q * 3 + 3;
                           this.face(c, a0, a1, a1 + 1, a0 + 1, ge[q], ge[q + 1], gc[q + 1], gc[q], alpha);
                           this.face(c, a0 + 1, a1 + 1, a1 + 2, a0 + 2, gc[q], gc[q + 1], ge[q + 1], ge[q], alpha);
                        }

                        if (burst && f < 17 && f % 2 == 0) {
                           this.spawnFeather(this.sx3[16], this.sy3[16], this.sz3[16], sgn);
                        }
                     }

                     this.drawArm(c, alpha);

                     for (int q = 1; q <= 3; q++) {
                        this.put(30, this.px2[q], this.py2[q], 0.1 * this.kk * this.s * sc);
                        c.sprite(
                           Sprite.GLOW,
                           this.sx3[30],
                           this.sy3[30],
                           this.sz3[30],
                           (0.34F - q * 0.04F) * this.kk * this.s * sc,
                           0.0F,
                           Colors.fade(-855907, 0.24F * alpha)
                        );
                     }
                  }

                  this.put(30, this.px2[3], this.py2[3], 0.0);
                  double[] tr = this.trail[w];
                  if (sample) {
                     System.arraycopy(tr, 0, tr, 3, 39);
                     tr[0] = this.sx3[30];
                     tr[1] = this.sy3[30];
                     tr[2] = this.sz3[30];
                     this.trailN[w] = Math.min(14, this.trailN[w] + 1);
                  }

                  if (trailOn > 0.0F) {
                     for (int q = 1; q < this.trailN[w]; q++) {
                        float f0 = 1.0F - (q - 1) / 14.0F;
                        float f1 = 1.0F - q / 14.0F;
                        c.ribbon(
                           tr[(q - 1) * 3],
                           tr[(q - 1) * 3 + 1],
                           tr[(q - 1) * 3 + 2],
                           tr[q * 3],
                           tr[q * 3 + 1],
                           tr[q * 3 + 2],
                           0.05F * f0 * this.kk * this.s,
                           0.05F * f1 * this.kk * this.s,
                           Colors.fade(-855907, 0.55F * f0 * trailOn),
                           Colors.fade(-327961, 0.55F * f1 * trailOn)
                        );
                     }
                  }
               }
            }
         }
      }

      private void drawArm(Shapes.Ctx c, float alpha) {
         double rad = 0.026 * this.kk * this.s * (this.wspan / (1.28 * this.kk * this.s));

         for (int seg = 0; seg < 3; seg++) {
            double ax = this.px2[seg];
            double ay = this.py2[seg];
            double bx = this.px2[seg + 1];
            double by = this.py2[seg + 1];
            double len = Math.hypot(bx - ax, by - ay);
            if (!(len < 1.0E-6)) {
               double dx = (bx - ax) / len;
               double dy = (by - ay) / len;
               double ux = -dy;
               double uy = dx;

               for (int k = 0; k < 6; k++) {
                  double a0 = k * Math.PI / 3.0;
                  double a1 = (k + 1) * Math.PI / 3.0;
                  double c0 = Math.cos(a0);
                  double s0 = Math.sin(a0);
                  double c1 = Math.cos(a1);
                  double s1 = Math.sin(a1);
                  double o = rad * 0.5;
                  double d0 = 0.06 * this.kk * this.s;
                  this.put(0, ax + ux * (o + rad * c0), ay + uy * (o + rad * c0), d0 + rad * s0);
                  this.put(1, bx + ux * (o + rad * c0), by + uy * (o + rad * c0), d0 + rad * s0);
                  this.put(2, bx + ux * (o + rad * c1), by + uy * (o + rad * c1), d0 + rad * s1);
                  this.put(3, ax + ux * (o + rad * c1), ay + uy * (o + rad * c1), d0 + rad * s1);
                  int col0 = c0 > 0.0 ? Colors.lerp(-1523344, -327961, (float)c0 * 0.75F) : Colors.lerp(-1523344, -4294869, (float)(-c0));
                  int col1 = c1 > 0.0 ? Colors.lerp(-1523344, -327961, (float)c1 * 0.75F) : Colors.lerp(-1523344, -4294869, (float)(-c1));
                  this.face(c, 0, 1, 2, 3, col0, col0, col1, col1, alpha);
               }
            }
         }
      }

      private void spawnFeather(double x, double y, double z, int sgn) {
         if (this.feathers < 36) {
            int i = this.feathers++;
            this.fx[i] = x;
            this.fy[i] = y;
            this.fz[i] = z;
            double ox = x - this.b.origin.x;
            double oz = z - this.b.origin.z;
            double l = Math.max(0.05, Math.hypot(ox, oz));
            float sp = 1.2F + KillShowcase.R.nextFloat() * 1.4F;
            this.fvx[i] = (float)(ox / l * sp) + (KillShowcase.R.nextFloat() - 0.5F) * 0.6F;
            this.fvz[i] = (float)(oz / l * sp) + (KillShowcase.R.nextFloat() - 0.5F) * 0.6F;
            this.fvy[i] = 0.6F + KillShowcase.R.nextFloat() * 1.2F;
            this.frot[i] = KillShowcase.R.nextFloat() * 6.28F;
            this.fphase[i] = KillShowcase.R.nextFloat() * 6.28F;
            this.fsize[i] = (0.17F + KillShowcase.R.nextFloat() * 0.1F) * this.kk * this.s;
         }
      }

      private void drawFeathers(Shapes.Ctx c, float age, float dt) {
         if (this.feathers != 0) {
            float fade = 1.0F - KillShowcase.clamp01((age - 3.05F) / 0.6F);
            if (!(fade <= 0.0F)) {
               float drag = dt > 0.0F ? (float)Math.pow(0.86, dt * 20.0F) : 1.0F;

               for (int i = 0; i < this.feathers; i++) {
                  boolean landed = this.fy[i] <= this.floor + 0.02;
                  if (dt > 0.0F && !landed) {
                     this.fvx[i] = this.fvx[i] * drag;
                     this.fvz[i] = this.fvz[i] * drag;
                     this.fvy[i] = Math.max(-0.6F, this.fvy[i] * drag - 3.0F * dt);
                     this.fphase[i] = this.fphase[i] + dt * 3.4F;
                     this.fx[i] = this.fx[i] + (this.fvx[i] + Math.cos(this.fphase[i]) * 0.35) * dt;
                     this.fz[i] = this.fz[i] + (this.fvz[i] + Math.sin(this.fphase[i] * 0.7) * 0.25) * dt;
                     this.fy[i] = Math.max(this.floor + 0.02, this.fy[i] + this.fvy[i] * dt);
                  }

                  float rot = this.frot[i] + (landed ? 0.0F : 0.6F * (float)Math.sin(this.fphase[i]));
                  int col = Colors.fade(i % 4 == 0 ? -792890 : -327961, fade);
                  if (landed) {
                     c.solidFlat(Sprite.FEATHER, this.fx[i], this.floor + 0.02, this.fz[i], this.fsize[i], this.frot[i], col);
                  } else {
                     c.solid(Sprite.FEATHER, this.fx[i], this.fy[i], this.fz[i], this.fsize[i], rot, col);
                     c.sprite(Sprite.GLOW, this.fx[i], this.fy[i], this.fz[i], this.fsize[i] * 1.3F, 0.0F, Colors.fade(-855907, 0.18F * fade));
                  }
               }
            }
         }
      }

      private void drawHalo(Shapes.Ctx c, float age, float rise, double bob) {
         float t = KillShowcase.clamp01((age - 0.18F) / 0.4F);
         if (!(t <= 0.0F)) {
            float away = gone(age);
            if (!(away >= 1.0F)) {
               float alpha = 1.0F - away;
               float up = 0.0F;
               float drop = 1.0F - Easing.outBack(t);
               double hx = this.b.origin.x;
               double hz = this.b.origin.z;
               double hy = this.b.origin.y + this.b.height + 0.3 * this.kk * this.s + rise + bob;
               if (this.puppet != null) {
                  Vec3d top = this.puppet.point(0, 0.0, 36.0, 0.0);
                  hx = top.x;
                  hy = top.y;
                  hz = top.z;
               }

               hy += 0.025 * Math.sin(age * 2.4) + drop * 0.9 * this.kk * this.s + up * up * 2.5;
               float r = 0.2F * this.kk * this.s * (0.6F + 0.4F * Easing.outCubic(t)) * (1.0F + up * 0.8F);
               float tube = 0.022F * this.kk * this.s * (1.0F - up * 0.5F);
               Vec3d right = this.b.right;
               Vec3d fwd = this.b.forward;
               double tilt = 0.22;
               double e2x = fwd.x * Math.cos(tilt);
               double e2y = -Math.sin(tilt);
               double e2z = fwd.z * Math.cos(tilt);
               double axx = fwd.x * Math.sin(tilt);
               double axy = Math.cos(tilt);
               double axz = fwd.z * Math.sin(tilt);
               int nA = 28;
               int nB = 6;

               for (int i = 0; i < nA; i++) {
                  for (int j = 0; j < nB; j++) {
                     for (int v = 0; v < 4; v++) {
                        int ii = i + (v != 1 && v != 2 ? 0 : 1);
                        int jj = j + (v >= 2 ? 1 : 0);
                        double a = ii * Math.PI * 2.0 / nA;
                        double bb = jj * Math.PI * 2.0 / nB;
                        double rx = right.x * Math.cos(a) + e2x * Math.sin(a);
                        double ry = e2y * Math.sin(a);
                        double rz = right.z * Math.cos(a) + e2z * Math.sin(a);
                        double nx = rx * Math.cos(bb) + axx * Math.sin(bb);
                        double ny = ry * Math.cos(bb) + axy * Math.sin(bb);
                        double nz = rz * Math.cos(bb) + axz * Math.sin(bb);
                        this.sx3[v] = hx + rx * r + nx * tube;
                        this.sy3[v] = hy + ry * r + ny * tube;
                        this.sz3[v] = hz + rz * r + nz * tube;
                        int col = ny > 0.0
                           ? Colors.lerp(-1523344, -327961, (float)Math.min(1.0, ny * 0.9 + 0.2))
                           : Colors.lerp(-1523344, -4294869, (float)(-ny));
                        if (up > 0.0F) {
                           col = Colors.lerp(col, -327961, up);
                        }

                        this.hc[v] = col;
                     }

                     this.face(c, 0, 1, 2, 3, this.hc[0], this.hc[1], this.hc[2], this.hc[3], alpha);
                  }
               }

               c.sprite(Sprite.GLOW, hx, hy, hz, r * 3.4F, 0.0F, Colors.fade(-855907, 0.4F * alpha));

               for (int q = 0; q < 3; q++) {
                  double a = q * Math.PI * 2.0 / 3.0 + age * 2.6;
                  float tw = 0.5F + 0.5F * (float)Math.sin(age * 9.0F + q * 2);
                  double ox = Math.cos(a) * r * 1.3;
                  double oz = Math.sin(a) * r * 1.3;
                  c.sprite(
                     Sprite.STAR,
                     hx + right.x * ox + fwd.x * oz,
                     hy + 0.03,
                     hz + right.z * ox + fwd.z * oz,
                     0.13F * this.kk * this.s * (0.6F + 0.4F * tw),
                     age * 2.0F,
                     Colors.fade(q == 1 ? -5710593 : -327961, alpha * (0.5F + 0.5F * tw))
                  );
               }
            }
         }
      }

      private void drawRays(Shapes.Ctx c, float age, float rise) {
         if (!(age < 2.25F)) {
            float e = (age - 2.25F) / 0.45F;
            if (!(e >= 1.0F)) {
               float len = Easing.outCubic(KillShowcase.clamp01(e * 1.8F)) * 1.9F * this.kk * this.s;
               float a = 1.0F - e;
               double cx = this.lx;
               double cy = this.ly;
               double cz = this.lz;

               for (int k = 0; k < 12; k++) {
                  double yaw = k * Math.PI / 6.0 + 0.2;
                  double pitch = k % 2 == 0 ? 0.55 : -0.2;
                  double dx = Math.cos(yaw) * Math.cos(pitch);
                  double dy = Math.sin(pitch);
                  double dz = Math.sin(yaw) * Math.cos(pitch);
                  double l = len * (k % 3 == 0 ? 1.0 : 0.75);
                  c.ribbon(
                     cx,
                     cy,
                     cz,
                     cx + dx * l,
                     cy + dy * l,
                     cz + dz * l,
                     0.09F * this.kk * this.s * a,
                     0.0F,
                     Colors.fade(k % 4 == 0 ? -5710593 : -855907, 0.8F * a),
                     Colors.fade(-327961, 0.0F)
                  );
               }
            }
         }
      }

      static {
         List<float[]> fs = new ArrayList();
         int[] pl = new int[]{16, 18, 19, 20, 21, 21, 20, 18, 15};

         for (int k = 0; k < 9; k++) {
            float f = k / 8.0F;
            fs.add(new float[]{2.0F, 0.05F + 0.93F * f, -(98.0F - 60.0F * f), pl[k], 6.0F, 0.0F, 8 - k, 0.0F});
         }

         int[] sl = new int[]{13, 14, 14, 15, 15, 15, 15, 16};

         for (int k = 0; k < 8; k++) {
            float f = k / 7.0F;
            fs.add(new float[]{1.0F, 0.02F + 0.96F * f, -(100.0F - 6.0F * f), sl[k], 6.0F, 0.0F, 9 + (7 - k), 1.0F});
         }

         int[] tl = new int[]{9, 11, 12, 12};

         for (int k = 0; k < 4; k++) {
            fs.add(new float[]{0.0F, 0.2F + 0.25F * k, -110.0F, tl[k], 5.5F, 1.0F, 3 - k, 2.0F});
         }

         for (int k = 0; k < 12; k++) {
            float f = k / 11.0F;
            int seg = f < 0.2F ? 0 : (f < 0.55F ? 1 : 2);
            float t = seg == 0 ? f / 0.2F : (seg == 1 ? (f - 0.2F) / 0.35F : (f - 0.55F) / 0.45F * 0.9F);
            fs.add(new float[]{seg, t, -(98.0F - 35.0F * Math.max(0.0F, f - 0.55F) / 0.45F), 8.0F, 5.0F, 1.0F, 11 - k, 3.0F});
         }

         for (int k = 0; k < 14; k++) {
            float f = k / 13.0F;
            int seg = f < 0.25F ? 0 : (f < 0.6F ? 1 : 2);
            float t = seg == 0 ? f / 0.25F : (seg == 1 ? (f - 0.25F) / 0.35F : (f - 0.6F) / 0.4F * 0.85F);
            fs.add(new float[]{seg, t, -80.0F, 5.0F, 4.0F, 2.0F, 13 - k, 4.0F});
         }

         NF = fs.size();
         F_SEG = new int[NF];
         F_TIER = new int[NF];
         F_GRP = new int[NF];
         F_T = new float[NF];
         F_ANG = new float[NF];
         F_LEN = new float[NF];
         F_W = new float[NF];
         F_RANK = new float[NF];

         for (int f = 0; f < NF; f++) {
            float[] d = (float[])fs.get(f);
            F_SEG[f] = (int)d[0];
            F_T[f] = d[1];
            F_ANG[f] = (float)Math.toRadians(d[2]);
            F_LEN[f] = d[3];
            F_W[f] = d[4];
            F_TIER[f] = (int)d[5];
            F_RANK[f] = d[6];
            F_GRP[f] = (int)d[7];
         }

         for (int q = 0; q < TS.length; q++) {
            float t = TS[q];
            PROF[q] = t < 0.4F ? 0.72F + 0.28F * (t / 0.4F) : (float)Math.sqrt(Math.max(0.0, 1.0 - sq((t - 0.4) / 0.6)));
         }

         int[][] stops = new int[][]{
            {-327961, -1117194, -792890, -1324154},
            {-327961, -1117194, -792890, -1324154},
            {-327961, -327961, -1117194, -2892559},
            {-327961, -327961, -327961, -1117194},
            {-327961, -327961, -327961, -327961}
         };
         float[][] at = new float[][]{
            {0.0F, 0.5F, 0.82F, 1.0F}, {0.0F, 0.5F, 0.82F, 1.0F}, {0.0F, 0.3F, 0.6F, 1.0F}, {0.0F, 0.4F, 0.7F, 1.0F}, {0.0F, 0.3F, 0.6F, 1.0F}
         };

         for (int g = 0; g < 5; g++) {
            for (int q = 0; q < TS.length; q++) {
               float t = TS[q];
               int k = 0;

               while (k < 2 && t > at[g][k + 1]) {
                  k++;
               }

               float e = KillShowcase.clamp01((t - at[g][k]) / Math.max(1.0E-4F, at[g][k + 1] - at[g][k]));
               GCOL[g][q] = Colors.lerp(stops[g][k], stops[g][k + 1], e);
               GEDGE[g][q] = Colors.lerp(GCOL[g][q], -6050858, 0.22F);
            }
         }
      }
   }
}
