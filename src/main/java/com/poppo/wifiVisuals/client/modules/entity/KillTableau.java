package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
abstract class KillTableau extends Shapes.Shape {
   static final int WHITE = -1;
   final KillVoxels.Kill kill;
   final Voxels.Body body;
   final KillPlayerSkin skin;
   final KillVictim victim;
   final Vec3d origin;
   final Vec3d forward;
   final Vec3d right;
   final double floor;
   final float scale;
   final float size;
   final float yaw;
   final float turn;
   final Random random;
   private int moment;

   KillTableau(float duration, KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(duration);
      this.kill = kill;
      this.skin = skin;
      this.body = kill.body();
      this.victim = new KillVictim(this.body, skin);
      this.origin = this.body.origin;
      this.forward = kill.away().negate();
      this.right = new Vec3d(-this.forward.z, 0.0, this.forward.x);
      this.yaw = (float)Math.atan2(this.forward.x, this.forward.z);
      this.turn = (float)Math.atan2(this.forward.dotProduct(this.body.right), this.forward.dotProduct(this.body.forward));
      this.floor = KillVoxels.ground(kill.pos()) + 0.03;
      this.size = kill.s();
      this.scale = this.size * Math.max(0.75F, Math.min(1.45F, Math.max(this.body.height, this.body.limbs == null ? 0.0F : this.body.reach * 1.5F) / 1.8F));
      this.random = new Random(Double.doubleToLongBits(this.origin.x * 17.0 + this.origin.z * 41.0));
   }

   final boolean once(int number, float age, float at) {
      if (this.moment == number && !(age < at)) {
         this.moment++;
         return true;
      } else {
         return false;
      }
   }

   final void shake(float amount) {
      if (this.kill.shake() > 0.0F) {
         CameraFx.shake(amount * this.kill.shake());
      }
   }

   static float range(float t, float from, float to) {
      return Easing.clamp01((t - from) / (to - from));
   }

   static float during(float t, float from, float to, float in, float out) {
      return Easing.smooth(range(t, from, from + in)) * (1.0F - Easing.smooth(range(t, to - out, to)));
   }

   final Vec3d at(double x, double y, double z) {
      return new Vec3d(
         this.origin.x - this.right.x * x + this.forward.x * z,
         y,
         this.origin.z - this.right.z * x + this.forward.z * z
      );
   }

   final float facing(Vec3d cam, double x, double z) {
      Vec3d p = this.at(x, 0.0, z);
      return (float)Math.atan2(cam.x - p.x, cam.z - p.z) - this.yaw;
   }

   final void place(
      BlockbenchEffectModel.Part part,
      VertexConsumer vc,
      Vec3d cam,
      double x,
      double y,
      double z,
      float yaw,
      float pitch,
      float roll,
      float width,
      float height,
      int tint
   ) {
      if (!(Math.abs(width) < 0.01F) && !(height < 0.01F)) {
         Vec3d p = this.at(x, y, z);
         part.draw(vc, cam, p.x, p.y, p.z, this.yaw + yaw, pitch, roll, width, height, tint);
      }
   }

   final void pulse(BlockbenchEffectModel.Part part, VertexConsumer vc, Vec3d cam, double x, double y, double z, float width, float t, float twist, int tint) {
      if (!(t <= 0.0F) && !(t >= 1.0F)) {
         float peak = Easing.outCubic(Math.min(1.0F, t * 5.0F)) * (1.0F - t * t) * width * this.scale;
         this.place(part, vc, cam, x, y, z, this.facing(cam, x, z), 0.0F, twist, peak, peak, tint);
      }
   }

   static void ring(Shapes.Ctx c, Vec3d centre, double y, double radius, float width, int color) {
      if (!(radius < 0.01) && color >>> 24 >= 3) {
         int n = Math.max(28, (int)(radius * 22.0));
         double px = centre.x + radius;
         double pz = centre.z;

         for (int i = 1; i <= n; i++) {
            double a = (Math.PI * 2) * i / n;
            double x = centre.x + Math.cos(a) * radius;
            double z = centre.z + Math.sin(a) * radius;
            c.groundLine(px, pz, x, z, y, width * 2.6F, width * 2.6F, Colors.fade(color, 0.28F), Colors.fade(color, 0.28F));
            c.groundLine(px, pz, x, z, y, width, width, color, color);
            px = x;
            pz = z;
         }
      }
   }

   final void column(Shapes.Ctx c, double x, double y0, double y1, double z, float width, int low, int high) {
      Vec3d a = this.at(x, y0, z);
      Vec3d b = this.at(x, y1, z);
      c.ribbon(a, b, width, width, low, high);
      c.ribbon(a, b, width * 0.42F, width * 0.42F, Colors.mixWhite(low, 0.55F), Colors.mixWhite(high, 0.55F));
   }

   final void sparks(Vec3d p, int count, double speed, double up, float life, Sprite sprite, float width, int... colors) {
      for (int i = 0; i < count; i++) {
         double a = this.random.nextDouble() * (Math.PI * 2);
         double v = speed * (0.35 + 0.65 * this.random.nextDouble());
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(Math.cos(a) * v, up * (0.3 + this.random.nextDouble()), Math.sin(a) * v)
            .drag(0.93F)
            .gravity(5.0F)
            .sprite(sprite)
            .size(width * this.scale * (0.6F + 0.6F * this.random.nextFloat()), 0.0F)
            .life(life * (0.6F + 0.6F * this.random.nextFloat()))
            .color(colors[i % colors.length])
            .fade(0.0F, 0.55F)
            .spin(this.random.nextFloat() * 6.0F, this.random.nextFloat() * 6.0F - 3.0F);
      }
   }
}
