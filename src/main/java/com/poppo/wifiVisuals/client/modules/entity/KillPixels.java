package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillPixels extends Shapes.Shape {
   static final float POP = 0.26F;
   private static final float SCAN_IN = 0.18F;
   private static final float SCAN_TIME = 0.97F;
   private static final int WHITE = -1;
   private final KillVoxels.Kill kill;
   private final Voxels.Body body;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet player;
   private final KillPixels.Pixel[] pieces;
   private final float scale;
   private final double floor;
   private final boolean burst;
   private boolean popped;

   KillPixels(KillVoxels.Kill kill, KillPlayerSkin skin, boolean burst) {
      super(burst ? 2.65F : 2.6F);
      this.kill = kill;
      this.skin = skin;
      this.burst = burst;
      this.body = kill.body();
      this.player = skin == null ? null : skin.model();
      this.scale = kill.s();
      this.floor = KillVoxels.ground(kill.pos());
      Random r = new Random(
         Double.doubleToLongBits(this.body.origin.x * 19.7 + this.body.origin.z * 40.1) ^ Float.floatToIntBits(this.body.yaw)
      );
      int count = Math.min(burst ? 164 : 148, this.body.count);
      this.pieces = new KillPixels.Pixel[count];

      for (int j = 0; j < count; j++) {
         int i = (int)((j + r.nextDouble()) / count * this.body.count);
         double a = burst ? j * 2.399963 + r.nextDouble() * 0.36 : this.body.yaw + r.nextDouble() * 1.9 - 0.95;
         Vec3d pos = this.body
            .origin
            .add(this.body.right.multiply(this.body.lr[i]))
            .add(this.body.forward.multiply(this.body.lf[i]))
            .add(0.0, this.body.lu[i], 0.0);
         float delay = burst ? 0.26F + j % 5 * 0.017F : 0.18F + this.body.hy[i] * 0.97F + r.nextFloat() * 0.095F;
         float life = burst ? 1.04F + r.nextFloat() * 1.02F : 0.68F + r.nextFloat() * 0.68F;
         float size = this.body.pixel * (0.35F + r.nextFloat() * (burst ? 0.68F : 0.6F)) * Math.max(0.8F, this.scale);
         float speed = (burst ? 1.06F + r.nextFloat() * 2.86F : 0.35F + r.nextFloat() * 0.93F) * this.scale;
         float lift = (burst ? 0.72F + r.nextFloat() * 2.94F : 0.42F + r.nextFloat() * 1.35F) * this.scale;
         int color = Colors.lerp(this.body.color[i], Colors.mixWhite(kill.c0(), 0.28F), j % 9 == 0 ? 0.56F : 0.16F);
         this.pieces[j] = new KillPixels.Pixel(pos, delay, life, size, color, a, speed, lift, r.nextFloat() * 12.0F - 6.0F);
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer victim = this.skin != null && age < (this.burst ? 0.26F : 1.2700001F) ? this.skin.vertices(c) : null;
      this.drawScene(c, victim, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer victim, float age) {
      float scan = (age - 0.18F) / 0.97F;
      if (this.burst ? age < 0.26F : scan < 1.11F) {
         this.drawVictim(c, victim, age, scan);
      }

      if (this.burst) {
         if (age >= 0.26F) {
            if (!this.popped) {
               this.popped = true;
               CameraFx.shake(0.41F * this.kill.shake());
            }

            this.drawBurstFront(c, age - 0.26F);
         }
      } else if (scan > 0.0F && scan < 1.14F) {
         this.drawScan(c, scan, age);
      }

      this.drawPixels(c, age);
   }

   private void drawVictim(Shapes.Ctx c, VertexConsumer victim, float age, float scan) {
      float charge = this.burst ? Easing.inOutCubic(Easing.clamp01(age / 0.26F)) : 0.0F;
      if (victim != null) {
         this.player.place(this.body.origin, this.body.right, this.body.forward, this.body.height / 30.7F, 0.0);
         this.player.rootPitch = 0.18F * charge;
         this.player.roll[2] = 0.33F * charge;
         this.player.roll[3] = -0.38F * charge;
         this.player.look(1.0F, -1.0E9, 0.0F, 0.0F, Colors.lerp(-1, this.kill.c0(), charge * 0.32F));
         if (!this.burst) {
            this.player.clipBelow(scan * 30.7F);
         }

         this.player.draw(victim, null, c.cam);
      } else {
         for (int i = 0; i < this.body.count; i++) {
            if (this.burst || !(this.body.hy[i] < scan)) {
               int color = Colors.mixWhite(this.body.color[i], charge * 0.74F);
               c.cube(this.body.x[i], this.body.y[i], this.body.z[i], this.body.pixel * 0.5F, this.body.yaw, 0.0F, color);
            }
         }
      }
   }

   private void drawScan(Shapes.Ctx c, float height, float age) {
      float out = 1.0F - Easing.clamp01((height - 0.99F) / 0.15F);
      double y = this.body.origin.y + height * this.body.height;
      double radius = Math.max(this.kill.w() * 0.82, this.body.height * 0.3);

      for (int i = 0; i < 4; i++) {
         double a = (Math.PI / 4) + i * Math.PI / 2.0 - this.body.yaw;
         Vec3d along = new Vec3d(Math.sin(a), 0.0, Math.cos(a));
         Vec3d across = new Vec3d(along.z, 0.0, -along.x);
         Vec3d mid = new Vec3d(
            this.body.origin.x + along.x * radius, y + i % 2 * 0.031, this.body.origin.z + along.z * radius
         );

         for (int j = -1; j <= 1; j++) {
            Vec3d p = mid.add(across.multiply(j * radius * 0.4));
            float length = (j == 0 ? 0.13F : 0.075F) * this.scale;
            int col = Colors.fade(Colors.mixWhite(this.kill.c0(), j == 0 ? 0.65F : 0.21F), out);
            c.ribbon(p.add(across.multiply(-length)), p.add(across.multiply(length)), 0.021F * this.scale, 0.021F * this.scale, col, col);
         }

         if (i % 2 == 0) {
            c.sprite(Sprite.PIXEL_PLUS, mid.x, mid.y, mid.z, 0.11F * this.scale, age, Colors.fade(this.kill.c1(), out * 0.87F));
         }
      }
   }

   private void drawBurstFront(Shapes.Ctx c, float age) {
      if (!(age >= 0.46F)) {
         float t = age / 0.46F;
         double y = this.body.origin.y + this.body.height * 0.5 + t * 0.22 * this.scale;
         if (age < 0.25F) {
            c.sprite(
               Sprite.PIXEL_STAR,
               this.body.origin.x,
               y,
               this.body.origin.z,
               (0.28F + t * 1.8F) * this.scale,
               0.0F,
               Colors.fade(Colors.mixWhite(this.kill.c0(), 0.66F), 1.0F - age / 0.25F)
            );
         }

         double r = (0.32 + Easing.outCubic(t) * 2.65) * this.scale;

         for (int i = 0; i < 24; i++) {
            if (i % 4 != 3) {
               double a = i * (Math.PI * 2) / 24.0 + this.body.yaw * 0.8;
               float size = (i % 2 == 0 ? 0.058F : 0.037F) * this.scale * (1.0F - t);
               c.cube(
                  this.body.origin.x + Math.sin(a) * r,
                  y + Math.sin(a * 4.0) * 0.18 * t,
                  this.body.origin.z + Math.cos(a) * r,
                  size,
                  (float)a,
                  0.0F,
                  Colors.mixWhite(this.kill.c0(), 0.62F)
               );
            }
         }
      }
   }

   private void drawPixels(Shapes.Ctx c, float age) {
      for (int i = 0; i < this.pieces.length; i++) {
         KillPixels.Pixel p = this.pieces[i];
         float time = age - p.delay;
         float t = time / p.life;
         if (!(t < 0.0F) && !(t >= 1.0F)) {
            float size = p.size * (1.0F - Easing.inOutCubic(t));
            double a = p.angle + (this.burst ? 0.0 : 1.85 * t);
            double drift = p.speed * (this.burst ? time / (1.0 + time * 0.65) : time * time * 1.75);
            double fan = this.burst ? 0.0 : Math.min(time * 0.31, 0.42F) * this.scale;
            double x = p.point.x + Math.cos(a) * drift + this.kill.toPlayer().x * fan;
            double z = p.point.z + Math.sin(a) * drift + this.kill.toPlayer().z * fan;
            double lift = this.burst ? p.lift * time - 4.6 * time * time : p.lift * time * (1.0F + 0.9F * t);
            double y = this.burst ? Math.max(this.floor + size, p.point.y + lift) : p.point.y + lift;
            if (this.burst && y == this.floor + size) {
               y += (float)Math.abs(Math.sin(time * 12.0F + i)) * (1.0F - t) * 0.065F;
            }

            int color = Colors.mixWhite(p.color, (i % 6 == 0 ? 0.6F : 0.18F) * (1.0F - t));
            c.cube(x, y, z, size, this.body.yaw + p.turn * time, p.turn * time * 0.7F, color);
            if (i % 9 == 0) {
               c.sprite(Sprite.PIXEL_PLUS, x, y, z, size * 3.8F, a > Math.PI ? 1.0F : 0.0F, Colors.fade(Colors.mixWhite(color, 0.33F), (1.0F - t) * 0.58F));
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private record Pixel(Vec3d point, float delay, float life, float size, int color, double angle, float speed, float lift, float turn) {
   }
}
