package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.function.BiConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillTimeStop extends KillTableau {
   static final float STOP = 1.02F;
   static final float SHATTER = 1.62F;
   static final float REWIND = 2.36F;
   static final float SWALLOW = 3.08F;
   private static final float DURATION = 3.9F;
   private static final int ICE = -6298625;
   private static final int PALE = -1377281;
   private static final int BRASS = -9846;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("time_stop");
   private static final BlockbenchEffectModel.Part FACE = MODEL.part("face");
   private static final BlockbenchEffectModel.Part MINUTE = MODEL.part("minute");
   private static final BlockbenchEffectModel.Part HOUR = MODEL.part("hour");
   private static final BlockbenchEffectModel.Part PIN = MODEL.part("pin");
   private static final BlockbenchEffectModel.Part SHARD = MODEL.part("shard");
   private static final BlockbenchEffectModel.Part FLARE = MODEL.part("flare");
   private static final BlockbenchEffectModel.Part[] GEARS = new BlockbenchEffectModel.Part[]{MODEL.part("gear0"), MODEL.part("gear1")};
   private static final int PIECES = 22;
   private final byte[] piece;
   private final int[] grey;
   private final Vec3d[] middle = new Vec3d[22];
   private final Vec3d[] fly = new Vec3d[22];
   private final float[][] spin = new float[22][3];
   private final KillTimeStop.Glass[] glass = new KillTimeStop.Glass[26];

   KillTimeStop(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(3.9F, kill, skin);
      this.piece = new byte[this.body.count];
      this.grey = new int[this.body.count];
      int[] seeds = new int[22];

      for (int i = 0; i < 22; i++) {
         seeds[i] = this.body.count == 0 ? 0 : this.random.nextInt(this.body.count);
      }

      double[][] sum = new double[22][4];

      for (int i = 0; i < this.body.count; i++) {
         double best = Double.MAX_VALUE;

         for (int k = 0; k < 22; k++) {
            double x = this.body.x[i] - this.body.x[seeds[k]];
            double y = this.body.y[i] - this.body.y[seeds[k]];
            double z = this.body.z[i] - this.body.z[seeds[k]];
            double d = x * x + y * y + z * z;
            if (d < best) {
               best = d;
               this.piece[i] = (byte)k;
            }
         }

         double[] s = sum[this.piece[i]];
         s[0] += this.body.x[i];
         s[1] += this.body.y[i];
         s[2] += this.body.z[i];
         s[3]++;
         int g = (Colors.red(this.body.color[i]) * 30 + Colors.green(this.body.color[i]) * 59 + Colors.blue(this.body.color[i]) * 11) / 100;
         g = 40 + g * 205 / 255;
         this.grey[i] = 0xFF000000 | (int)(g * 0.8F) << 16 | (int)(g * 0.93F) << 8 | Math.min(255, (int)(g * 1.08F));
      }

      Vec3d heart = this.origin.add(0.0, this.body.height * 0.5, 0.0);

      for (int k = 0; k < 22; k++) {
         double n = Math.max(1.0, sum[k][3]);
         this.middle[k] = sum[k][3] == 0.0 ? heart : new Vec3d(sum[k][0] / n, sum[k][1] / n, sum[k][2] / n);
         Vec3d d = this.middle[k].subtract(heart);
         this.fly[k] = new Vec3d(d.x, 0.0, d.z)
            .normalize()
            .multiply((0.35 + 0.5 * this.random.nextDouble()) * this.scale)
            .add(0.0, (0.1 + 0.55 * this.random.nextDouble()) * this.scale + d.y * 0.25, 0.0);

         for (int j = 0; j < 3; j++) {
            this.spin[k][j] = (this.random.nextFloat() - 0.5F) * 1.5F;
         }
      }

      for (int i = 0; i < this.glass.length; i++) {
         double a = this.random.nextDouble() * (Math.PI * 2);
         double r = (0.6 + 0.9 * this.random.nextDouble()) * this.scale;
         this.glass[i] = new KillTimeStop.Glass(
            Math.cos(a) * r,
            this.floor + (0.25 + 2.1 * this.random.nextDouble()) * this.scale,
            Math.sin(a) * r,
            (0.1F + 0.2F * this.random.nextFloat()) * this.scale,
            this.random.nextFloat() * 6.28F,
            this.random.nextFloat() * 0.3F
         );
      }
   }

   private static double time(float age) {
      if (age < 1.02F) {
         return 0.12 + 2.6 * Math.pow(age / 1.02F, 1.7);
      }

      double stood = 2.72;
      if (age < 2.36F) {
         return stood + (age > 1.62F ? 0.016666668F : 0.0);
      }

      float t = Math.min(age, 3.58F) - 2.36F;
      return stood + 0.016666668F - 4.2 * t * t;
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 1.02F)) {
         this.stopped();
      }

      if (this.once(1, age, 1.62F)) {
         this.shattered();
      }

      if (this.once(2, age, 2.36F)) {
         this.shake(0.2F);
      }

      if (this.once(3, age, 3.08F)) {
         this.swallowed();
      }

      this.clock(c, models, cam, age);
      if (age < 1.02F) {
         float slow = range(age, 0.0F, 1.02F);
         float lean = 0.34F * Easing.outCubic(slow);
         this.victim
            .draw(
               c,
               this.origin.add(0.0, 0.05 * this.scale * slow, 0.0),
               1.0F,
               this.turn * Easing.smooth(range(age, 0.0F, 0.5F)) * 0.0F,
               -lean * (this.body.onFours() ? 0.4F : 1.0F),
               0.0F,
               slow * 0.8F,
               -1.0E9,
               1.0F,
               Colors.lerp(-1, -4204312, slow)
            );
      } else if (age < 3.08F) {
         this.pieces(c, age);
      }

      this.still(models, cam, age);
      this.pulse(FLARE, models, cam, 0.0, this.origin.y + this.body.height * 0.6, 0.3 * this.scale, 1.5F, range(age, 1.02F, 1.3199999F), 0.2F, -1);
      this.pulse(FLARE, models, cam, 0.0, this.floor + 0.35 * this.scale, 0.0, 1.9F, range(age, 3.08F, 3.5F), age, -1);
   }

   private void clock(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float open = Easing.outBack(range(age, 0.02F, 0.42F));
      float close = Easing.inOutCubic(range(age, 3.3F, 3.8500001F));
      float w = this.scale * 1.1F * open * (1.0F - close);
      if (w > 0.02F) {
         float turned = (1.0F - open) * 2.4F + close * 3.0F;
         this.place(FACE, vc, cam, 0.0, this.floor, 0.0, turned, 0.0F, 0.0F, w, 1.0F, age > 1.02F && age < 2.36F ? -2758928 : -1);
         double t = time(age);
         this.place(HOUR, vc, cam, 0.0, this.floor + 0.035, 0.0, (float)(Math.PI - t * (Math.PI * 2) / 12.0 * 1.0 + turned), 0.0F, 0.0F, w * 1.15F, 1.0F, -1);
         this.place(MINUTE, vc, cam, 0.0, this.floor + 0.055, 0.0, (float)(Math.PI - t * (Math.PI * 2) + turned), 0.0F, 0.0F, w * 1.25F, 1.0F, -1);
         this.place(PIN, vc, cam, 0.0, this.floor + 0.05, 0.0, turned, 0.0F, 0.0F, w, w, -1);
         ring(
            c,
            this.origin,
            this.floor + 0.03,
            w * 1.4,
            0.02F * this.scale,
            Colors.fade(age > 1.02F && age < 2.36F ? -6298625 : -9846, 0.7F * open * (1.0F - close))
         );
         c.flat(
            Sprite.GLOW,
            this.origin.x,
            this.floor + 0.05,
            this.origin.z,
            w * 1.9F,
            0.0F,
            Colors.fade(age > 1.02F && age < 2.36F ? -6298625 : -9846, 0.28F)
         );
      }

      for (int i = 0; i < 5; i++) {
         float in = Easing.outBack(range(age, 0.12F + i * 0.06F, 0.5F + i * 0.06F))
            * (1.0F - Easing.smooth(range(age, 3.1299999F + i * 0.05F, 3.48F + i * 0.05F)));
         if (!(in <= 0.02F)) {
            double a = i * (Math.PI * 2) / 5.0 + 0.5;
            double r = 1.62 * this.scale;
            float s = this.scale * (i % 2 == 0 ? 0.62F : 0.72F) * in;
            float turned = (float)(time(age) * (Math.PI * 2) * (i % 2 == 0 ? 1.0 : -1.35));
            double y = this.floor + this.scale * (0.75 + 0.42 * (i % 3)) + 0.04 * this.scale * Math.sin(age < 1.02F ? age * 3.0F + i : 3.06F + i);
            this.gear(vc, cam, GEARS[i % 2], Math.cos(a) * r, y, Math.sin(a) * r, (float)((Math.PI / 2) - a), turned, s);
         }
      }

      for (int i = 0; i < 2; i++) {
         float t = range(age, 1.02F + i * 0.06F, 1.62F + i * 0.06F);
         if (t > 0.0F && t < 1.0F) {
            ring(
               c,
               this.origin,
               this.floor + 0.06 + i * this.body.height * 0.5,
               this.scale * (0.4 + 3.0 * Easing.outCubic(t)),
               0.05F * this.scale * (1.0F - t),
               Colors.fade(i == 0 ? -1377281 : -6298625, 1.0F - t)
            );
         }

         float b = range(age, 2.36F + i * 0.22F, 2.9099998F + i * 0.22F);
         if (b > 0.0F && b < 1.0F) {
            ring(
               c,
               this.origin,
               this.floor + 0.06,
               this.scale * 2.6 * (1.0F - Easing.inOutCubic(b)),
               0.045F * this.scale * b,
               Colors.fade(-9846, (float)Math.sin(Math.PI * b))
            );
         }
      }
   }

   private void gear(VertexConsumer vc, Vec3d cam, BlockbenchEffectModel.Part part, double x, double y, double z, float facing, float turned, float size) {
      Vec3d p = this.at(x, y, z).subtract(cam);
      Vec3d out = this.at(Math.sin(facing), 0.0, Math.cos(facing)).subtract(this.at(0.0, 0.0, 0.0));
      Vec3d side = new Vec3d(out.z, 0.0, -out.x);
      Vec3d up = new Vec3d(0.0, 1.0, 0.0);
      double cs = Math.cos(turned);
      double sn = Math.sin(turned);
      part.draw(vc, p, side.multiply(cs).add(up.multiply(sn)), out, up.multiply(cs).subtract(side.multiply(sn)), size, -1);
   }

   private void pieces(Shapes.Ctx c, float age) {
      float half = this.body.pixel * 0.5F;
      float apart = age < 1.62F ? 0.0F : Easing.outCubic(range(age, 1.62F, 2.61F));
      float back = range(age, 2.3999999F, 3.08F);
      float froze = Easing.smooth(range(age, 1.02F, 1.14F));
      float lean = this.body.onFours() ? 0.136F : 0.34F;
      KillVictimPose pose = new KillVictimPose(this.body, 0.0F, -lean);

      for (int k = 0; k < 22; k++) {
         float late = k * 7 % 22 / 22.0F * 0.28F;
         float t = Easing.clamp01((back - late) / 0.72F);
         if (!(t >= 1.0F)) {
            float keep = 1.0F - t * t * t;
            float pull = Easing.inOutCubic(t);
            Vec3d rest = pose.point(this.middle[k]).add(0.0, 0.05 * this.scale, 0.0);
            Vec3d p = rest.add(this.fly[k].multiply(apart));
            double dx = p.x - this.origin.x;
            double dz = p.z - this.origin.z;
            double a = -pull * 4.4;
            double r = 1.0 - pull * 0.97;
            p = new Vec3d(
               this.origin.x + (dx * Math.cos(a) - dz * Math.sin(a)) * r,
               p.y + (this.floor + 0.1 - p.y) * pull * pull,
               this.origin.z + (dx * Math.sin(a) + dz * Math.cos(a)) * r
            );
            double[][] m = pose.axes(this.spin[k][0] * apart - pull * 5.0F, this.spin[k][1] * apart, this.spin[k][2] * apart);

            for (int i = 0; i < this.body.count; i++) {
               if (this.piece[i] == k) {
                  double ox = this.body.x[i] - this.middle[k].x;
                  double oy = this.body.y[i] - this.middle[k].y;
                  double oz = this.body.z[i] - this.middle[k].z;
                  double lr = ox * this.body.right.x + oz * this.body.right.z;
                  double lf = ox * this.body.forward.x + oz * this.body.forward.z;
                  int color = Colors.lerp(this.body.color[i], this.grey[i], froze);
                  if (t > 0.0F) {
                     color = Colors.lerp(color, -9846, t * 0.8F);
                  }

                  c.cube(
                     p.x + (lr * m[0][0] + oy * m[1][0] + lf * m[2][0]) * keep,
                     p.y + (lr * m[0][1] + oy * m[1][1] + lf * m[2][1]) * keep,
                     p.z + (lr * m[0][2] + oy * m[1][2] + lf * m[2][2]) * keep,
                     (float)m[0][0] * half * keep,
                     (float)m[0][1] * half * keep,
                     (float)m[0][2] * half * keep,
                     (float)m[1][0] * half * keep,
                     (float)m[1][1] * half * keep,
                     (float)m[1][2] * half * keep,
                     (float)m[2][0] * half * keep,
                     (float)m[2][1] * half * keep,
                     (float)m[2][2] * half * keep,
                     color
                  );
               }
            }

            if (apart > 0.0F && t < 0.9F) {
               c.sprite(Sprite.GLOW, p.x, p.y, p.z, 0.42F * this.scale * keep, 0.0F, Colors.fade(t > 0.0F ? -9846 : -6298625, 0.16F));
            }
         }
      }
   }

   private void still(VertexConsumer vc, Vec3d cam, float age) {
      if (!(age < 1.02F)) {
         for (KillTimeStop.Glass g : this.glass) {
            float in = Easing.outCubic(range(age, 1.02F + g.at * 0.3F, 1.18F + g.at * 0.3F));
            float back = Easing.inOutCubic(range(age, 2.36F + g.at, 3.08F));
            if (!(back >= 1.0F)) {
               double a = -back * 5.0;
               double x = (g.x * Math.cos(a) - g.z * Math.sin(a)) * (1.0F - back);
               double z = (g.x * Math.sin(a) + g.z * Math.cos(a)) * (1.0F - back);
               float w = g.size * in * (1.0F - back * 0.6F);
               this.place(
                  SHARD,
                  vc,
                  cam,
                  x,
                  g.y + (this.floor + 0.1 - g.y) * back * back,
                  z,
                  this.facing(cam, x, z) + g.roll * 0.3F,
                  0.4F * (float)Math.sin(g.roll),
                  g.roll + back * 6.0F,
                  w,
                  w * 1.3F,
                  -1
               );
            }
         }
      }
   }

   private void stopped() {
      this.shake(0.8F);
      Vec3d p = this.origin.add(0.0, this.body.height * 0.6, 0.0);
      Shapes.add(new Shapes.Lines(p, 14, 1.5F * this.scale, 0.26F, -1377281));
   }

   private void shattered() {
      this.shake(0.7F);
      Vec3d p = this.origin.add(0.0, this.body.height * 0.5, 0.0);

      for (int i = 0; i < 30; i++) {
         double u = this.random.nextDouble() * 2.0 - 1.0;
         double a = this.random.nextDouble() * (Math.PI * 2);
         double q = Math.sqrt(1.0 - u * u);
         double v = (1.5 + 2.6 * this.random.nextDouble()) * this.scale;
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(Math.cos(a) * q * v, u * v, Math.sin(a) * q * v)
            .drag(0.72F)
            .sprite(i % 3 == 0 ? Sprite.GLINT : Sprite.SHARD)
            .size(0.1F * this.scale, 0.05F * this.scale)
            .life(0.75F + 0.3F * this.random.nextFloat())
            .color(i % 2 == 0 ? -1377281 : -6298625)
            .fade(0.0F, 0.3F)
            .spin(this.random.nextFloat() * 6.0F, 0.3F);
      }
   }

   private void swallowed() {
      this.shake(0.9F);
      this.sparks(this.at(0.0, this.floor + 0.2, 0.0), 44, 4.0, 4.6, 1.0F, Sprite.PIXEL_PLUS, 0.065F, -9846, -1377281, -6298625);
      Shapes.add(
         new Shapes.Ring(this.origin.add(0.0, 0.06, 0.0), new Vec3d(0.0, 1.0, 0.0), 0.3F, 3.4F * this.scale, 0.06F * this.scale, 0.6F, -9846)
      );
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.05F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.0F, vol * 0.9F));
      later.accept(0.32F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.09F, vol * 0.9F));
      later.accept(0.53F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.18F, vol * 0.9F));
      later.accept(0.69F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.27F, vol * 0.9F));
      later.accept(0.81F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.36F, vol * 0.9F));
      later.accept(0.9F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.45F, vol * 0.9F));
      later.accept(0.96F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.note_block.hat"), 1.54F, vol * 0.9F));
      later.accept(1.02F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.bell.use"), 0.55F, vol * 1.0F);
         Sounds.playLoud("kill.gong", 0.8F, vol * 0.5F);
      });
      later.accept(1.62F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.glass.break"), 0.6F, vol * 1.0F);
         Sounds.play(Sounds.vanilla("block.note_block.hat"), 0.6F, vol * 1.0F);
      });
      later.accept(2.36F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.beacon.deactivate"), 1.6F, vol * 0.9F);
         Sounds.play(Sounds.vanilla("block.portal.trigger"), 1.9F, vol * 0.18F);
      });
      later.accept(3.08F, (Runnable)() -> {
         Sounds.playLoud("kill.shine", 0.8F, vol * 0.8F);
         Sounds.play(Sounds.vanilla("block.beacon.power_select"), 0.8F, vol * 0.8F);
      });
   }

   @Environment(EnvType.CLIENT)
   private record Glass(double x, double y, double z, float size, float roll, float at) {
   }
}
