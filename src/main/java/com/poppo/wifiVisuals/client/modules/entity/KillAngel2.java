package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillAngel2 extends Shapes.Shape {
   static final float OPEN = 0.64F;
   static final float LAUNCH = 1.84F;
   static final float FLASH = 2.22F;
   private static final float DURATION = 3.2F;
   private static final int WHITE = -1;
   private static final int PEARL = -1640193;
   private static final int PALE_BLUE = -5387786;
   private static final int IRIS = -4082443;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("angel_2");
   private static final BlockbenchEffectModel.Part[] WINGS = new BlockbenchEffectModel.Part[]{MODEL.part("wing_left"), MODEL.part("wing_right")};
   private static final BlockbenchEffectModel.Part[] TAILS = new BlockbenchEffectModel.Part[]{MODEL.part("tail_left"), MODEL.part("tail_right")};
   private static final BlockbenchEffectModel.Part HALO = MODEL.part("halo");
   private static final BlockbenchEffectModel.Part CLOUD = MODEL.part("cloud");
   private static final BlockbenchEffectModel.Part SEAL = MODEL.part("seal");
   private static final BlockbenchEffectModel.Part STAR = MODEL.part("star");
   private static final BlockbenchEffectModel.Part GLINT = MODEL.part("glint");
   private static final BlockbenchEffectModel.Part CRYSTAL = MODEL.part("halo_shard");
   private static final BlockbenchEffectModel.Part FEATHER = MODEL.part("loose_feather");
   private static final BlockbenchEffectModel.Part TRAIL = MODEL.part("trail");
   private final Voxels.Body body;
   private final KillShowcase.Puppet puppet;
   private final Vec3d origin;
   private final Vec3d forward;
   private final Vec3d right;
   private final double floor;
   private final float scale;
   private final float size;
   private final float yaw;
   private final float shake;
   private final boolean impact;
   private final List<KillAngel2.Drift> feathers = new ArrayList();
   private boolean opened;
   private boolean launched;

   KillAngel2(KillVoxels.Kill kill, boolean impact) {
      super(3.2F);
      this.body = kill.body();
      this.puppet = this.body.skin == null ? null : new KillShowcase.Puppet(this.body.slim);
      this.origin = this.body.origin;
      this.forward = kill.away().negate();
      this.right = new Vec3d(-this.forward.z, 0.0, this.forward.x);
      this.yaw = (float)Math.atan2(this.forward.x, this.forward.z);
      this.floor = KillVoxels.ground(kill.pos()) + 0.031;
      this.shake = kill.shake();
      this.scale = kill.s() * Math.max(0.75F, Math.min(1.3F, this.body.height / 1.8F));
      this.size = kill.s();
      this.impact = impact;
      Random random = new Random(Double.doubleToLongBits(this.origin.x * 21.0 + this.origin.z * 31.0));

      for (int i = 0; i < 18; i++) {
         float angle = (float)((Math.PI * 2) * (i + 0.72 * random.nextFloat()) / 18.0);
         this.feathers
            .add(
               new KillAngel2.Drift(
                  angle,
                  0.65F + random.nextFloat() * 1.1F,
                  2.22F + random.nextFloat() * 0.11F,
                  0.55F + random.nextFloat() * 0.32F,
                  0.34F + random.nextFloat() * 0.57F,
                  (random.nextFloat() - 0.5F) * 7.6F
               )
            );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      VertexConsumer skin = this.puppet != null && !(age >= 2.22F) ? c.blocks(Mc.skinLayer(this.body.skin)) : null;
      this.drawScene(c, models, skin, age);
   }

   void drawScene(Shapes.Ctx geometry, VertexConsumer models, VertexConsumer skin, float age) {
      if (!this.opened && age >= 0.64F) {
         this.opened = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(0.3F * this.shake);
         }
      }

      if (!this.launched && age >= 1.84F) {
         this.launched = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(0.62F * this.shake);
         }
      }

      Vec3d cam = geometry.cam;
      this.drawSeal(models, cam, age);
      this.drawClouds(models, cam, age);
      this.drawFlashes(models, cam, age);
      if (age < 2.22F) {
         float lift = this.lift(age);
         float bank = bank(age);
         this.drawWings(models, cam, age, lift, bank);
         this.drawHalo(models, cam, age, lift, bank);
         if (this.puppet != null && skin != null) {
            this.drawPlayer(skin, cam, age, lift, bank);
         } else {
            this.drawMob(geometry, age, lift, bank);
         }
      }

      this.drawFinale(models, cam, age);
   }

   private float lift(float age) {
      float crouch = (float)Math.sin(Math.PI * range(age, 0.0F, 0.49F));
      float floatUp = Easing.outCubic(range(age, 0.32F, 1.2F));
      float flight = range(age, 1.84F, 2.22F);
      float hover = fold(age) * (float)Math.sin((age - 0.64F) * (Math.PI * 2) / 0.84) * 0.068F;
      return this.scale * (-0.16F * crouch + 0.78F * floatUp + hover + 1.04F * flight * flight);
   }

   private static float fold(float age) {
      return Easing.inOutCubic(range(age, 0.24F, 0.78F));
   }

   private static float bank(float age) {
      float hover = fold(age) * (1.0F - range(age, 1.84F, 2.22F));
      return (float)Math.sin((age - 0.64F) * (Math.PI * 2) / 1.1) * 0.13F * hover;
   }

   private void drawSeal(VertexConsumer vc, Vec3d cam, float age) {
      float open = Easing.outCubic(range(age, 0.02F, 0.44F));
      float close = Easing.inOutCubic(range(age, 1.94F, 2.62F));
      if (open != 0.0F && close != 1.0F) {
         float spread = this.scale * (0.37F + 0.74F * open) * (1.0F - 0.7F * close);
         int tint = Colors.lerp(-1, -9345896, close);
         this.place(SEAL, vc, cam, 0.0, this.floor, 0.0, this.yaw + 0.34F * open + 0.52F * close, 0.0F, 0.0F, spread, this.scale, tint);
      }
   }

   private void drawClouds(VertexConsumer vc, Vec3d cam, float age) {
      for (int i = 0; i < 5; i++) {
         float t = range(age, 0.09F + i * 0.083F, 1.43F + i * 0.145F);
         if (t != 0.0F && t != 1.0F) {
            float open = Easing.outCubic(Math.min(1.0F, t * 5.0F));
            float radius = this.scale * (0.12F + 0.89F * Easing.outCubic(t));
            double a = i * (Math.PI * 2) / 5.0 + 0.45;
            float width = this.scale * (0.34F + 0.46F * open) * (1.0F - t * t);
            float height = width * (0.65F - t * 0.22F);
            double y = this.floor + this.scale * (0.07 + Math.sin(Math.PI * t) * (0.13 + i * 0.018));
            this.place(CLOUD, vc, cam, Math.cos(a) * radius, y, Math.sin(a) * radius, this.yaw + (float)a + t * 0.31F, 0.0F, 0.0F, width, height, -1);
         }
      }
   }

   private void drawWings(VertexConsumer vc, Vec3d cam, float age, float lift, float bank) {
      float appear = Easing.outCubic(range(age, 0.19F, 0.46F));
      if (appear != 0.0F) {
         float spread = fold(age);
         float launch = range(age, 1.7F, 2.22F);
         float beat = (float)Math.sin((age - 0.64F) * (Math.PI * 2) / 0.79) * spread * (1.0F - launch);
         float thrust = (float)Math.sin(Math.PI * range(age, 1.74F, 2.05F));
         float force = beat * 0.18F - thrust * 0.31F + launch * 0.18F;
         float retract = Easing.inOutCubic(range(age, 2.1100001F, 2.22F));
         float width = this.scale * appear * (0.79F + 0.21F * spread) * (1.0F - 0.44F * retract);
         float height = this.scale * appear * (0.8F + 0.2F * spread) * (1.0F - 0.27F * retract);
         float mountWidth = Math.min(0.37F, Math.max(0.15F, this.body.height * 0.145F));
         double mountY = this.origin.y + lift + this.body.height * 0.72;

         for (int i = 0; i < 2; i++) {
            float side = i * 2 - 1;
            double x = side * mountWidth;
            double z = -0.21 * this.size;
            float hinge = side * ((1.0F - spread) * 1.18F + force);
            float roll = bank + side * (-0.57F * (1.0F - spread) + beat * 0.16F + thrust * 0.38F);
            this.place(WINGS[i], vc, cam, x, mountY, z, this.yaw + hinge, 0.08F + beat * 0.11F, roll, width, height, -1);
            float under = Easing.outCubic(range(age, 0.5F, 0.9F));
            if (under > 0.0F) {
               this.place(
                  TAILS[i],
                  vc,
                  cam,
                  x * 0.82,
                  mountY - 0.2 * this.scale,
                  z - 0.12 * this.scale,
                  this.yaw + hinge + side * (0.22F + beat * 0.12F),
                  -0.1F,
                  roll - side * 0.1F,
                  width * under * 0.92F,
                  height * under,
                  -1
               );
            }
         }
      }
   }

   private void drawHalo(VertexConsumer vc, Vec3d cam, float age, float lift, float bank) {
      float open = Easing.outCubic(range(age, 0.2F, 0.63F));
      if (open != 0.0F) {
         float pop = 1.0F - Easing.inOutCubic(range(age, 2.145F, 2.22F));
         float width = this.scale * open * (0.96F + 0.11F * pop);
         float rise = open * 0.29F * this.scale;
         double y = this.origin.y + lift + this.body.height + rise;
         this.place(
            HALO,
            vc,
            cam,
            0.0,
            y,
            0.0,
            this.yaw + (float)Math.sin(age * 3.3F) * 0.26F,
            0.17F + 0.12F * (1.0F - open),
            bank * 0.75F,
            width,
            this.scale * open,
            -1
         );
         float orbit = Easing.outCubic(range(age, 0.59999996F, 0.88F)) * pop;
         float crystalSize = this.scale * orbit * 0.67F;

         for (int i = 0; i < 3; i++) {
            double angle = age * 2.9 + i * (Math.PI * 2) / 3.0;
            double radius = this.scale * (0.57 + 0.26 * orbit);
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            double height = y + this.scale * (0.14 + 0.15 * Math.sin(angle + age));
            this.place(
               CRYSTAL, vc, cam, x, height, z, this.facing(cam, x, z), 0.0F, (float)Math.sin(angle) * 0.28F, crystalSize, crystalSize, i == 1 ? -4082443 : -1
            );
         }
      }
   }

   private void drawPlayer(VertexConsumer skin, Vec3d cam, float age, float lift, float bank) {
      float open = fold(age);
      float crouch = (float)Math.sin(Math.PI * range(age, 0.0F, 0.5F));
      float flight = Easing.inOutCubic(range(age, 1.71F, 2.22F));
      float bob = (float)Math.sin(age * 5.0F) * open * (1.0F - flight);
      this.puppet.rootPitch = 0.45F * crouch - 0.3F * flight;
      this.puppet.rootRoll = bank;
      this.puppet.yaw[0] = bob * 0.1F;
      this.puppet.pitch[0] = -0.29F * crouch - 0.25F * flight;
      this.puppet.roll[2] = 0.18F + open * 0.68F - flight * 0.63F + bob * 0.14F;
      this.puppet.roll[3] = -0.18F - open * 0.58F + flight * 0.55F + bob * 0.11F;
      this.puppet.pitch[2] = 0.4F * crouch + 0.15F * open - 0.49F * flight;
      this.puppet.pitch[3] = 0.3F * crouch + 0.1F * open - 0.33F * flight;
      this.puppet.pitch[4] = -0.33F * crouch + 0.2F * open + 0.2F * flight;
      this.puppet.pitch[5] = 0.26F * crouch - 0.16F * open + 0.17F * flight;
      float flash = range(age, 2.1000001F, 2.22F);
      this.puppet.place(this.origin, this.right, this.forward, this.body.pixel, lift);
      this.puppet.look(1.0F - flash * flash * 0.88F, -1.0E9, 0.0F, 0.0F, Colors.lerp(-1, -1640193, flash));
      this.puppet.draw(skin, null, cam);
   }

   private void drawMob(Shapes.Ctx c, float age, float lift, float bank) {
      float pitch = 0.4F * (float)Math.sin(Math.PI * range(age, 0.0F, 0.52F)) - 0.33F * range(age, 1.84F, 2.22F);
      float fade = range(age, 2.1100001F, 2.22F);
      float half = this.body.pixel * 0.5F * (1.0F - 0.56F * fade);
      float pivot = this.body.height * 0.47F;
      float cp = (float)Math.cos(pitch);
      float sp = (float)Math.sin(pitch);
      float cr = (float)Math.cos(bank);
      float sr = (float)Math.sin(bank);
      float ax = (float)this.right.x;
      float az = (float)this.right.z;
      float fx = (float)this.forward.x;
      float fz = (float)this.forward.z;

      for (int i = 0; i < this.body.count; i++) {
         float h = this.body.lu[i] - pivot;
         float up = h * cp - this.body.lf[i] * sp;
         float front = this.body.lf[i] * cp + h * sp;
         float side = this.body.lr[i] * cr - up * sr;
         double x = this.origin.x + ax * side + fx * front;
         double z = this.origin.z + az * side + fz * front;
         double y = this.origin.y + lift + pivot + up * cr + this.body.lr[i] * sr;
         int color = Colors.fade(Colors.lerp(this.body.color[i], -1640193, fade), 1.0F - fade * fade * 0.86F);
         c.cube(
            x,
            y,
            z,
            ax * cr * half,
            sr * half,
            az * cr * half,
            (-ax * sr * cp + fx * sp) * half,
            cr * cp * half,
            (-az * sr * cp + fz * sp) * half,
            (ax * sr * sp + fx * cp) * half,
            -cr * sp * half,
            (az * sr * sp + fz * cp) * half,
            color
         );
      }
   }

   private void drawFlashes(VertexConsumer vc, Vec3d cam, float age) {
      if (this.impact && age < 0.24F) {
         float t = range(age, 0.0F, 0.24F);
         this.pulse(STAR, vc, cam, 0.0, this.origin.y + this.body.height * 0.55, 0.1 * this.scale, 0.55F, t, 0.14F);
      }

      for (int i = 0; i < 6; i++) {
         float t = range(age, 0.64F + i * 0.032F, 1.04F + i * 0.032F);
         if (t != 0.0F && t != 1.0F) {
            double sign = i % 2 == 0 ? -1.0 : 1.0;
            double x = sign * this.scale * (0.81 + i * 0.13 + t * 0.64);
            double y = this.origin.y + this.lift(age) + this.body.height * (0.67 + i % 3 * 0.14) + 0.31 * t * this.scale;
            this.pulse(i % 3 == 0 ? STAR : GLINT, vc, cam, x, y, -0.16 * this.scale, 0.46F, t, i * 0.19F);
         }
      }
   }

   private void drawFinale(VertexConsumer vc, Vec3d cam, float age) {
      double summit = this.origin.y + this.body.height * 0.6 + this.lift(2.22F);
      float surge = range(age, 1.84F, 2.44F);
      if (surge > 0.0F && surge < 1.0F) {
         float fade = range(age, 2.2450001F, 2.44F);
         double y = this.origin.y + this.body.height * 0.27 + this.lift(Math.min(age, 2.22F));
         float trailWidth = this.scale * (0.55F + 0.56F * surge) * (1.0F - fade);
         float trailHeight = this.scale * (0.51F + 0.5F * surge);
         int tint = Colors.lerp(-1, -5387786, fade);
         this.place(TRAIL, vc, cam, 0.0, y - 1.16 * this.scale, -0.18 * this.scale, this.yaw, 0.0F, 0.0F, trailWidth, trailHeight, tint);
         this.place(TRAIL, vc, cam, 0.0, y - 1.16 * this.scale, -0.18 * this.scale, this.yaw + (float) (Math.PI / 2), 0.0F, 0.0F, trailWidth, trailHeight, tint);
      }

      if (!(age < 2.22F)) {
         float flare = range(age, 2.22F, 2.65F);
         if (flare < 1.0F) {
            this.pulse(STAR, vc, cam, 0.0, summit, -0.18 * this.scale, 1.7F, flare, flare * 0.25F);
            this.pulse(GLINT, vc, cam, 0.0, summit, -0.16 * this.scale, 0.88F, flare, 0.74F + flare * 0.53F);
         }

         for (int i = 0; i < this.feathers.size(); i++) {
            KillAngel2.Drift f = (KillAngel2.Drift)this.feathers.get(i);
            float t = range(age, f.start, f.start + f.life);
            if (t != 0.0F && t != 1.0F) {
               double distance = this.scale * (0.28F + f.radius * Easing.outCubic(t));
               double x = Math.cos(f.angle) * distance;
               double z = Math.sin(f.angle) * distance;
               double y = summit + this.scale * (0.58 * Math.sin(Math.PI * t) - 1.36 * t * t + (i % 4 - 1.5) * 0.12);
               float width = this.scale * f.size * (1.0F - t * t);
               float twist = f.turn * t + i * 0.35F;
               BlockbenchEffectModel.Part part = i % 5 == 0 ? GLINT : FEATHER;
               int tint = i % 3 == 1 ? -1 : Colors.lerp(-1, i % 3 == 0 ? -5387786 : -4082443, t * 0.75F);
               this.place(part, vc, cam, x, y, z, this.facing(cam, x, z), 0.23F * (float)Math.sin(t * 6.0F), twist, width, width, tint);
            }
         }
      }
   }

   private void pulse(BlockbenchEffectModel.Part part, VertexConsumer vc, Vec3d cam, double x, double y, double z, float width, float t, float twist) {
      float peak = Easing.outCubic(Math.min(1.0F, t * 5.0F)) * (1.0F - t * t);
      float pixel = this.scale * width * peak;
      int tint = Colors.lerp(-1, -1640193, t * 0.55F);
      this.place(part, vc, cam, x, y, z, this.facing(cam, x, z), 0.0F, twist, pixel, pixel, tint);
   }

   private void place(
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
      if (!(width < 0.022F) && !(height < 0.022F)) {
         part.draw(vc, cam, this.worldX(x, z), y, this.worldZ(x, z), yaw, pitch, roll, width, height, tint);
      }
   }

   private float facing(Vec3d cam, double x, double z) {
      return (float)Math.atan2(cam.x - this.worldX(x, z), cam.z - this.worldZ(x, z));
   }

   private double worldX(double x, double z) {
      return this.origin.x - this.right.x * x + this.forward.x * z;
   }

   private double worldZ(double x, double z) {
      return this.origin.z - this.right.z * x + this.forward.z * z;
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Drift(float angle, float radius, float start, float life, float size, float turn) {
   }
}
