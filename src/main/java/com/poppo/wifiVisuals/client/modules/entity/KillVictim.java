package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillVictim {
   private final Voxels.Body body;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet actor;

   KillVictim(Voxels.Body body, KillPlayerSkin skin) {
      this.body = body;
      this.skin = skin;
      this.actor = skin == null ? null : skin.model();
   }

   boolean skinned() {
      return this.skin != null;
   }

   VertexConsumer vertices(Shapes.Ctx c) {
      return this.skin == null ? null : this.skin.vertices(c);
   }

   void draw(Shapes.Ctx c, Vec3d feet, float size, float yaw, float pitch, float roll, float reach, double surface) {
      this.draw(c, feet, size, yaw, pitch, roll, reach, surface, 1.0F, -1);
   }

   void draw(Shapes.Ctx c, Vec3d feet, float size, float yaw, float pitch, float roll, float reach, double surface, float opacity, int tint) {
      this.draw(c, this.vertices(c), feet, size, yaw, pitch, roll, reach, surface, opacity, tint);
   }

   void draw(
      Shapes.Ctx c, VertexConsumer player, Vec3d feet, float size, float yaw, float pitch, float roll, float reach, double surface, float opacity, int tint
   ) {
      if (!(size < 0.025F) && !(opacity < 0.025F) && !(feet.y + this.body.height * size < surface - 0.2F)) {
         if (this.actor != null) {
            this.drawSkin(c, player, feet, size, yaw, pitch, roll, reach, surface, opacity, tint);
         } else {
            this.cubes(c, feet, size, yaw, pitch, roll, surface, opacity, tint, 0, 0.0F);
         }
      }
   }

   void cubes(Shapes.Ctx c, Vec3d feet, float size, float yaw, float pitch, float roll, double surface, float opacity, int tint, int light, float glow) {
      float half = this.body.pixel * 0.5F * size;
      float pivot = this.body.height * 0.42F;
      double[] r = this.axis(1.0, 0.0, 0.0, yaw, pitch, roll);
      double[] u = this.axis(0.0, 1.0, 0.0, yaw, pitch, roll);
      double[] f = this.axis(0.0, 0.0, 1.0, yaw, pitch, roll);

      for (int i = 0; i < this.body.count; i++) {
         double a = this.body.lr[i] * size;
         double b = (this.body.lu[i] - pivot) * size;
         double d = this.body.lf[i] * size;
         double y = feet.y + pivot * size + a * r[1] + b * u[1] + d * f[1];
         if (!(y + half <= surface)) {
            int color = tint == -1 ? this.body.color[i] : Colors.multiply(this.body.color[i], tint | 0xFF000000);
            if (glow > 0.0F) {
               color = Colors.lerp(color, light | 0xFF000000, glow);
            }

            c.cube(
               feet.x + a * r[0] + b * u[0] + d * f[0],
               y,
               feet.z + a * r[2] + b * u[2] + d * f[2],
               (float)r[0] * half,
               (float)r[1] * half,
               (float)r[2] * half,
               (float)u[0] * half,
               (float)u[1] * half,
               (float)u[2] * half,
               (float)f[0] * half,
               (float)f[1] * half,
               (float)f[2] * half,
               Colors.fade(color, opacity)
            );
         }
      }
   }

   private double[] axis(double r, double u, double f, float yaw, float pitch, float roll) {
      double[] v = new double[]{r, u, f};
      KillShowcase.Puppet.turn(v, yaw, pitch, roll);
      return new double[]{
         this.body.right.x * v[0] + this.body.forward.x * v[2], v[1], this.body.right.z * v[0] + this.body.forward.z * v[2]
      };
   }

   void drawSkin(
      Shapes.Ctx c, VertexConsumer target, Vec3d feet, float size, float yaw, float pitch, float roll, float reach, double surface, float opacity, int tint
   ) {
      if (target != null && this.actor != null && !(size < 0.025F) && !(opacity < 0.025F) && !(feet.y + this.body.height * size < surface - 0.2F)) {
         float pixel = this.body.height / 30.7F * size;
         this.actor.place(feet, this.body.right, this.body.forward, pixel, 0.0);
         this.actor.look(opacity, -1.0E9, 0.0F, 0.0F, tint);
         this.actor.clipBelow((float)((surface - feet.y) / pixel));
         this.actor.rootYaw = yaw;
         this.actor.rootPitch = pitch;
         this.actor.rootRoll = roll;
         this.actor.roll[2] = reach * 0.69F;
         this.actor.roll[3] = -reach * 0.57F;
         this.actor.pitch[2] = -reach * 0.95F;
         this.actor.pitch[3] = -reach * 0.72F;
         this.actor.pitch[4] = 0.32F * reach;
         this.actor.pitch[5] = -0.43F * reach;
         this.actor.draw(target, null, c.cam);
      }
   }
}
