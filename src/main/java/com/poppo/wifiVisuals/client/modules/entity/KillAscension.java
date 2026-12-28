package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillAscension extends Shapes.Shape {
   static final float FALL = 0.31F;
   static final float EMERGE = 0.34F;
   static final float WINGS = 0.62F;
   static final float LIFT = 1.51F;
   private static final float DURATION = 3.1F;
   private static final float SPIRIT_END = 1.98F;
   private static final int WHITE = -1;
   private static final int PEARL = -1378561;
   private static final int ICE = -3810316;
   private static final int CORPSE = -7237726;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("ascension");
   private static final BlockbenchEffectModel.Part[] FEATHERS = new BlockbenchEffectModel.Part[]{MODEL.part("fan_left"), MODEL.part("fan_right")};
   private static final BlockbenchEffectModel.Part[] COVERTS = new BlockbenchEffectModel.Part[]{MODEL.part("coverts_left"), MODEL.part("coverts_right")};
   private static final BlockbenchEffectModel.Part HALO = MODEL.part("halo");
   private static final BlockbenchEffectModel.Part PUFF = MODEL.part("puff");
   private static final BlockbenchEffectModel.Part GLINT = MODEL.part("glint");
   private static final BlockbenchEffectModel.Part PLUME = MODEL.part("drift_feather");
   private final Voxels.Body body;
   private final Identifier skin;
   private final KillShowcase.Puppet restingModel;
   private final KillShowcase.Puppet spiritModel;
   private final Vec3d origin;
   private final double floor;
   private final double sinYaw;
   private final double cosYaw;
   private final float viewingYaw;
   private final float scale;
   private final float pixel;
   private final float restingHeight;
   private final float shake;
   private final KillAscension.Mote[] motes = new KillAscension.Mote[152];
   private boolean landed;
   private boolean rose;

   KillAscension(KillVoxels.Kill kill, Identifier skin, boolean slim) {
      super(3.1F);
      this.body = kill.body();
      this.skin = skin;
      this.restingModel = skin == null ? null : new KillShowcase.Puppet(slim);
      this.spiritModel = skin == null ? null : new KillShowcase.Puppet(slim);
      this.origin = this.body.origin;
      this.pixel = skin != null && this.body.skin == null ? this.body.height / 30.7F : this.body.pixel;
      this.scale = kill.s() * Math.max(0.76F, Math.min(1.3F, this.body.height / 1.8F));
      this.shake = kill.shake();
      this.floor = KillVoxels.ground(kill.pos()) + 0.023;
      Vec3d away = kill.away();
      this.viewingYaw = (float)Math.atan2(-away.x, -away.z);
      this.sinYaw = Math.sin(this.viewingYaw);
      this.cosYaw = Math.cos(this.viewingYaw);
      float depth = this.pixel * 4.5F;
      if (skin == null) {
         for (float local : this.body.lf) {
            depth = Math.max(depth, Math.abs(local) + this.pixel * 0.55F);
         }
      }

      this.restingHeight = depth;
      Random random = new Random(Double.doubleToLongBits(this.origin.x * 13.0 + this.origin.z * 53.0));

      for (int i = 0; i < this.motes.length; i++) {
         boolean takeoff = i >= 106;
         float noise = random.nextFloat();
         float start = takeoff ? 1.49F + noise * 0.38F : 0.2F + i / 105.0F * (i < 20 ? 0.75F : 1.28F) + noise * 0.06F;
         float life = takeoff ? 0.63F + random.nextFloat() * 0.79F : 0.38F + random.nextFloat() * 0.51F;
         this.motes[i] = new KillAscension.Mote(
            random.nextFloat() * (float) (Math.PI * 2),
            start,
            life,
            0.12F + random.nextFloat() * 0.63F,
            0.37F + random.nextFloat() * 1.04F,
            0.23F + random.nextFloat() * 0.32F,
            takeoff && i % 5 == 0 ? 2 : (i % 3 == 0 ? 1 : 0)
         );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      VertexConsumer player = this.skin == null ? null : c.blocks(Mc.skinLayer(this.skin));
      VertexConsumer glow = this.skin != null && !(age <= 0.34F) && !(age >= 1.98F) ? c.blocks(Mc.skinGlowLayer(this.skin)) : null;
      this.drawScene(c, models, player, glow, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer model, VertexConsumer player, VertexConsumer glow, float age) {
      if (!this.landed && age >= 0.31F) {
         this.landed = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(this.shake * 0.28F);
         }
      }

      if (!this.rose && age >= 1.51F) {
         this.rose = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(this.shake * 0.45F);
         }
      }

      KillAscension.Pose rest = this.fallen(age);
      KillAscension.Pose soul = this.spirit(age);
      Vec3d cam = c.cam;
      this.drawModels(c, player, glow, rest, soul, age);
      if (age > 0.34F && age < 1.98F) {
         this.drawWings(model, cam, soul, age);
      }

      this.drawCloud(model, cam, rest, age);
   }

   private KillAscension.Pose fallen(float age) {
      float t = range(age, 0.055F, 0.31F);
      float fall = t * t * (1.62F - 0.62F * t);
      float bounce = (float)Math.sin(Math.PI * range(age, 0.31F, 0.53F)) * 0.07F;
      double x = -this.body.height * 0.29 * fall;
      double z = -this.body.height * 0.19 * fall;
      double standY = this.origin.y + this.hip();
      double y = standY + (this.floor + this.restingHeight - standY) * fall + this.scale * bounce;
      float yaw = -this.body.yaw + angleDelta(-this.body.yaw, this.viewingYaw + 0.99F) * fall;
      return new KillAscension.Pose(x, y, z, yaw, -1.56F * fall + bounce * 0.42F, -0.074F * fall);
   }

   private KillAscension.Pose spirit(float age) {
      KillAscension.Pose rest = this.fallen(0.45F);
      float rise = Easing.inOutCubic(range(age, 0.34F, 0.86F));
      float airtime = range(age, 1.51F, 1.98F);
      float takeoff = airtime * airtime * (1.15F - airtime * 0.15F);
      float hover = (float)Math.sin((age - 0.62F) * 10.2F) * 0.085F * rise * (1.0F - airtime);
      double x = rest.x + (0.34 * this.scale - rest.x) * rise + this.scale * takeoff * 0.1;
      double z = rest.z + (0.05 * this.scale - rest.z) * rise - this.scale * takeoff * 0.38;
      double y = rest.y + (this.floor + this.hip() + 0.55 * this.scale - rest.y) * rise + this.scale * (0.035 + hover + 1.85 * takeoff);
      float turn = rest.yaw + angleDelta(rest.yaw, this.viewingYaw + 0.1F) * rise + takeoff * 0.13F;
      return new KillAscension.Pose(x, y, z, turn, rest.pitch * (1.0F - rise) + airtime * 0.3F, 0.58F * hover + takeoff * -0.18F);
   }

   private void drawModels(Shapes.Ctx c, VertexConsumer player, VertexConsumer glow, KillAscension.Pose rest, KillAscension.Pose soul, float age) {
      float death = Easing.outCubic(range(age, 0.06F, 0.31F));
      float gone = range(age, 1.94F, 2.52F);
      float wake = Easing.outCubic(range(age, 0.34F, 0.53F));
      float rise = range(age, 0.34F, 0.86F);
      float vanish = Easing.inOutCubic(range(age, 1.69F, 1.98F));
      if (this.restingModel != null && player != null) {
         if (gone < 1.0F) {
            this.restingModel.roll[2] = 0.48F * death;
            this.restingModel.roll[3] = -0.26F * death;
            this.restingModel.pitch[4] = 0.09F * death;
            this.restingModel.pitch[0] = 0.11F * death;
            this.align(this.restingModel, rest);
            this.restingModel.look(1.0F - gone, -1.0E9, 0.0F, 0.0F, Colors.lerp(-1, -7237726, death));
            this.restingModel.draw(player, null, c.cam);
         }

         if (age > 0.34F && vanish < 1.0F) {
            float climb = range(age, 1.45F, 1.98F);
            float drift = (float)Math.sin((age - 0.62F) * 9.5F);
            this.spiritModel.roll[2] = 0.36F + rise * (0.66F + 0.1F * drift) - climb * 0.76F;
            this.spiritModel.roll[3] = -0.25F - rise * (0.82F - 0.13F * drift) + climb * 0.71F;
            this.spiritModel.pitch[2] = 0.5F * (1.0F - rise) - climb * 0.33F;
            this.spiritModel.pitch[3] = 0.4F * (1.0F - rise) - climb * 0.46F;
            this.spiritModel.pitch[4] = 0.22F * rise + climb * 0.19F;
            this.spiritModel.pitch[5] = -0.12F * rise + climb * 0.28F;
            this.spiritModel.pitch[0] = -0.2F * rise - 0.17F * climb;
            this.align(this.spiritModel, soul);
            int tint = Colors.lerp(-1378561, -1, 0.32F + climb * 0.48F);
            this.spiritModel.look(wake * (0.79F + 0.12F * rise) * (1.0F - vanish), -1.0E9, 0.16F + climb * 0.19F, 0.0F, tint);
            this.spiritModel.glowColor(-3810316);
            this.spiritModel.draw(player, glow, c.cam);
         }
      } else {
         if (gone < 1.0F) {
            this.drawMob(c, rest, 1.0F - gone, -7237726, death * 0.66F);
         }

         if (age > 0.34F && vanish < 1.0F) {
            this.drawMob(c, soul, wake * (1.0F - vanish), -1378561, 0.59F);
         }
      }
   }

   private void align(KillShowcase.Puppet model, KillAscension.Pose pose) {
      Vec3d forward = new Vec3d(Math.sin(pose.yaw), 0.0, Math.cos(pose.yaw));
      Vec3d root = new Vec3d(this.worldX(pose.x, pose.z), pose.y - this.hip(), this.worldZ(pose.x, pose.z));
      model.rootPitch = -pose.pitch;
      model.rootRoll = -pose.roll;
      model.place(root, new Vec3d(-forward.z, 0.0, forward.x), forward, this.pixel, 0.0);
   }

   private void drawMob(Shapes.Ctx c, KillAscension.Pose pose, float alpha, int tint, float blend) {
      EffectBodyPose p = new EffectBodyPose(
         this.worldX(pose.x, pose.z), pose.y, this.worldZ(pose.x, pose.z), 0.0F, this.hip(), 0.0F, pose.yaw, pose.pitch, pose.roll
      );

      for (int i = 0; i < this.body.count; i++) {
         p.draw(c, this.body, i, this.body.pixel * 0.5F, Colors.fade(Colors.lerp(this.body.color[i], tint, blend), alpha));
      }
   }

   private void drawWings(VertexConsumer vc, Vec3d cam, KillAscension.Pose soul, float age) {
      float appear = Easing.outCubic(range(age, 0.39F, 0.65F));
      float open = Easing.inOutCubic(range(age, 0.47F, 0.77F));
      float close = Easing.inOutCubic(range(age, 1.65F, 1.98F));
      if (appear != 0.0F && close != 1.0F) {
         float beat = (float)Math.sin((age - 0.62F) * (Math.PI * 2) / 0.53) * open * (1.0F - close);
         float prep = (float)Math.sin(Math.PI * range(age, 1.35F, 1.64F));
         float size = this.scale * appear * (1.0F - close * 0.75F);

         for (int i = 0; i < FEATHERS.length; i++) {
            float sign = i * 2 - 1;
            float sweep = sign * (0.94F * (1.0F - open) + beat * 0.23F + prep * 0.55F + close * 0.34F);
            float fan = sign * (0.33F * (1.0F - open) + beat * 0.12F - prep * 0.19F);
            Vec3d joint = this.spiritModel == null
               ? new Vec3d(
                  this.worldX(soul.x + sign * 0.21 * this.scale, soul.z - 0.17 * this.scale),
                  soul.y + 0.49 * this.body.height,
                  this.worldZ(soul.x + sign * 0.21 * this.scale, soul.z - 0.17 * this.scale)
               )
               : this.spiritModel.point(1, -sign * 3.8, 21.7, -3.1);
            FEATHERS[i]
               .draw(
                  vc,
                  cam,
                  joint.x,
                  joint.y,
                  joint.z,
                  soul.yaw + sweep,
                  0.06F + beat * 0.09F,
                  soul.roll + fan,
                  size,
                  size * 0.97F,
                  -1
               );
            COVERTS[i]
               .draw(
                  vc,
                  cam,
                  joint.x + Math.sin(soul.yaw) * 0.075 * this.scale,
                  joint.y + 0.04 * this.scale,
                  joint.z + Math.cos(soul.yaw) * 0.075 * this.scale,
                  soul.yaw + sweep * 0.8F,
                  0.09F,
                  soul.roll + fan,
                  size,
                  size,
                  -1
               );
         }

         float haloSize = this.scale * Easing.outCubic(range(age, 0.44F, 0.75F)) * (1.0F - close);
         if (!(haloSize < 0.023F)) {
            Vec3d crown = this.spiritModel == null
               ? new Vec3d(this.worldX(soul.x, soul.z), soul.y + this.body.height * 0.72, this.worldZ(soul.x, soul.z))
               : this.spiritModel.point(0, 0.0, 35.2, 0.0);
            HALO.draw(
               vc,
               cam,
               crown.x,
               crown.y,
               crown.z,
               soul.yaw + beat * 0.08F,
               0.19F + beat * 0.12F,
               soul.roll * 0.76F,
               haloSize,
               haloSize,
               -1
            );
         }
      }
   }

   private void drawCloud(VertexConsumer vc, Vec3d cam, KillAscension.Pose rest, float age) {
      for (KillAscension.Mote p : this.motes) {
         float t = (age - p.start) / p.life;
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            float open = Math.min(1.0F, t * 9.0F);
            float thin = (1.0F - t * t) * (1.0F - range(age, 2.77F, 3.1F));
            float radius = p.radius * (0.61F + Easing.outCubic(t) * 0.68F);
            boolean takeoff = p.start >= 1.49F;
            KillAscension.Pose seed = this.spirit(Math.min(p.start, 1.51F));
            double angle = p.angle + 0.8 * t;
            double x = this.scale * Math.cos(angle) * radius + (p.start < 0.34F ? rest.x * 0.38 : seed.x * 0.67);
            double z = this.scale * Math.sin(angle) * radius + (p.start < 0.34F ? rest.z * 0.31 : seed.z * 0.48);
            double y = this.floor + this.scale * (0.08 + (takeoff ? 0.3 + p.height * 0.44 : 0.0) + p.height * (0.38 * t + 0.48 * t * t));
            float size = this.scale * p.size * (takeoff ? 0.77F : 1.0F) * open * thin;
            if (!(size < 0.022F)) {
               BlockbenchEffectModel.Part part = p.kind == 0 ? PUFF : (p.kind == 1 ? GLINT : PLUME);
               int tint = Colors.lerp(-1, -3810316, t * (p.kind == 1 ? 0.39F : 0.21F));
               double wx = this.worldX(x, z);
               double wz = this.worldZ(x, z);
               float facing = (float)Math.atan2(cam.x - wx, cam.z - wz);
               part.draw(vc, cam, wx, y, wz, facing, 0.0F, (float)(p.angle * 0.52 + t * 1.19), size, size, tint);
            }
         }
      }

      float lift = range(age, 1.46F, 2.04F);
      if (lift != 0.0F && lift != 1.0F) {
         for (int i = 0; i < 10; i++) {
            float t = (i + 0.5F) / 10.0F;
            KillAscension.Pose trailing = this.spirit(Math.min(1.98F, age - 0.04F - t * 0.32F));
            double angle = i * 2.3999631F + lift * 3.4;
            double x = trailing.x + Math.cos(angle) * this.scale * (0.14 + 0.39 * t);
            double z = trailing.z + Math.sin(angle) * this.scale * (0.14 + 0.39 * t);
            double y = Math.max(this.floor + 0.08, trailing.y - this.hip() + this.scale * (0.36 - t * 0.81));
            float size = this.scale * (0.22F + 0.34F * (1.0F - t)) * (1.0F - lift * lift);
            double wx = this.worldX(x, z);
            double wz = this.worldZ(x, z);
            float facing = (float)Math.atan2(cam.x - wx, cam.z - wz);
            (i % 3 == 0 ? GLINT : PUFF).draw(vc, cam, wx, y, wz, facing, 0.0F, i * 0.39F, size, size, -1);
         }
      }
   }

   private float hip() {
      return this.skin == null ? this.body.height * 0.44F : this.pixel * 12.0F;
   }

   private double worldX(double x, double z) {
      return this.origin.x + this.cosYaw * x + this.sinYaw * z;
   }

   private double worldZ(double x, double z) {
      return this.origin.z + this.cosYaw * z - this.sinYaw * x;
   }

   private static float angleDelta(float a, float b) {
      return (float)Math.atan2(Math.sin(b - a), Math.cos(b - a));
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Mote(float angle, float start, float life, float radius, float height, float size, int kind) {
   }

   @Environment(EnvType.CLIENT)
   private record Pose(double x, double y, double z, float yaw, float pitch, float roll) {
   }
}
