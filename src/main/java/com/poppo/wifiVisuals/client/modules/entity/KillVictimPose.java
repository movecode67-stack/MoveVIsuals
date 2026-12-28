package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillVictimPose {
   private final Voxels.Body body;
   private final double[] r;
   private final double[] u;
   private final double[] f;
   private final float pivot;

   KillVictimPose(Voxels.Body body, float yaw, float pitch) {
      this.body = body;
      this.pivot = body.skin != null ? body.height * 12.0F / 30.7F : body.height * 0.42F;
      this.r = this.axis(1.0, 0.0, 0.0, yaw, pitch, 0.0F);
      this.u = this.axis(0.0, 1.0, 0.0, yaw, pitch, 0.0F);
      this.f = this.axis(0.0, 0.0, 1.0, yaw, pitch, 0.0F);
   }

   private double[] axis(double a, double b, double c, float yaw, float pitch, float roll) {
      double[] v = new double[]{a, b, c};
      KillShowcase.Puppet.turn(v, yaw, pitch, roll);
      return new double[]{
         this.body.right.x * v[0] + this.body.forward.x * v[2], v[1], this.body.right.z * v[0] + this.body.forward.z * v[2]
      };
   }

   Vec3d point(Vec3d p) {
      double x = p.x - this.body.origin.x;
      double y = p.y - this.body.origin.y - this.pivot;
      double z = p.z - this.body.origin.z;
      double lr = x * this.body.right.x + z * this.body.right.z;
      double lf = x * this.body.forward.x + z * this.body.forward.z;
      return new Vec3d(
         this.body.origin.x + lr * this.r[0] + y * this.u[0] + lf * this.f[0],
         this.body.origin.y + this.pivot + lr * this.r[1] + y * this.u[1] + lf * this.f[1],
         this.body.origin.z + lr * this.r[2] + y * this.u[2] + lf * this.f[2]
      );
   }

   double[][] axes(float yaw, float pitch, float roll) {
      double[][] out = new double[3][];

      for (int i = 0; i < 3; i++) {
         double[] v = new double[]{i == 0 ? 1.0 : 0.0, i == 1 ? 1.0 : 0.0, i == 2 ? 1.0 : 0.0};
         KillShowcase.Puppet.turn(v, yaw, pitch, roll);
         out[i] = new double[]{
            v[0] * this.r[0] + v[1] * this.u[0] + v[2] * this.f[0],
            v[0] * this.r[1] + v[1] * this.u[1] + v[2] * this.f[1],
            v[0] * this.r[2] + v[1] * this.u[2] + v[2] * this.f[2]
         };
      }

      return out;
   }
}
