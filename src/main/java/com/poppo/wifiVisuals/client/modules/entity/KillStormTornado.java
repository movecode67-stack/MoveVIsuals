package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillStormTornado extends Shapes.Shape {
   static final float TOUCH = 0.43F;
   static final float FLING = 2.04F;
   private static final float PLAYER_END = 2.98F;
   private static final float DURATION = 3.38F;
   private static final float FULL_TURN = (float) (Math.PI * 2);
   private static final int WHITE = -1;
   private static final int STEEL = -5848362;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("tornado");
   private static final BlockbenchEffectModel.Part WAKE = MODEL.part("wake");
   private static final BlockbenchEffectModel.Part PUFF = MODEL.part("puff");
   private static final BlockbenchEffectModel.Part STONE = MODEL.part("chip");
   private static final BlockbenchEffectModel.Part[] BANDS = new BlockbenchEffectModel.Part[]{
      MODEL.part("tier_0"),
      MODEL.part("tier_1"),
      MODEL.part("tier_2"),
      MODEL.part("tier_3"),
      MODEL.part("tier_4"),
      MODEL.part("tier_5"),
      MODEL.part("tier_6"),
      MODEL.part("tier_7")
   };
   private final Voxels.Body body;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet puppet;
   private final Vec3d center;
   private final float scale;
   private final float front;
   private final float shake;
   private final KillStormTornado.Speck[] flecks = new KillStormTornado.Speck[78];
   private boolean touched;
   private boolean flung;

   KillStormTornado(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(3.38F);
      this.body = kill.body();
      this.skin = skin;
      this.puppet = skin == null ? null : skin.model();
      this.scale = kill.s() * Math.max(0.78F, Math.min(1.3F, this.body.height / 1.8F));
      this.shake = kill.shake();
      this.center = new Vec3d(kill.pos().x, KillVoxels.ground(kill.pos()) + 0.025, kill.pos().z);
      Vec3d away = kill.away();
      this.front = (float)Math.atan2(-away.x, -away.z);
      Random random = new Random(Double.doubleToLongBits(this.center.x * 43.0 + this.center.z * 11.0));

      for (int i = 0; i < this.flecks.length; i++) {
         boolean breakup = i >= 48;
         float start = breakup ? 2.04F + random.nextFloat() * 0.24F : 0.06F + random.nextFloat() * 2.04F;
         float life = 0.4F + random.nextFloat() * 0.64F;
         this.flecks[i] = new KillStormTornado.Speck(
            random.nextFloat() * (float) (Math.PI * 2),
            start,
            life,
            0.32F + random.nextFloat() * 0.88F,
            random.nextFloat(),
            0.15F + random.nextFloat() * 0.42F,
            i % 4 == 0
         );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      VertexConsumer player = this.skin != null && !(age >= 2.98F) ? this.skin.vertices(c) : null;
      this.drawScene(c, models, c.blocks(MODEL.translucentLayer()), player, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer models, VertexConsumer haze, VertexConsumer skin, float age) {
      if (!this.touched && age >= 0.43F) {
         this.touched = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(0.34F * this.shake);
         }
      }

      if (!this.flung && age >= 2.04F) {
         this.flung = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(0.53F * this.shake);
         }
      }

      this.drawStorm(models, haze, c.cam, age);
      this.drawFlecks(models, c.cam, age);
      this.drawVictim(c, skin, age);
   }

   private float spin(float age) {
      return this.front + age * (2.4F + age * 1.32F);
   }

   private void drawStorm(VertexConsumer vc, VertexConsumer haze, Vec3d cam, float age) {
      float spin = this.spin(age);
      float wakeIn = Easing.outCubic(range(age, 0.03F, 0.49F));
      float wakeOut = Easing.inOutCubic(range(age, 2.17F, 3.01F));
      if (wakeIn > 0.0F && wakeOut < 1.0F) {
         float size = this.scale * (0.34F + 0.64F * wakeIn + 0.22F * wakeOut);
         WAKE.draw(
            haze,
            cam,
            this.center.x,
            this.center.y,
            this.center.z,
            -spin * 0.44F,
            0.0F,
            0.0F,
            size,
            size,
            Colors.fade(-5848362, wakeIn * (1.0F - wakeOut))
         );
      }

      for (int i = 0; i < BANDS.length; i++) {
         BlockbenchEffectModel.Part band = BANDS[i];
         float in = Easing.outCubic(range(age, 0.1F + i * 0.06F, 0.46F + i * 0.09F));
         float tear = 2.04F + (BANDS.length - 1 - i) * 0.04F;
         float out = range(age, tear, tear + 0.49F + i * 0.029F);
         if (!(in <= 0.0F) && !(out >= 1.0F)) {
            float height = band.y * in;
            double curve = 0.018 * i + 0.0093 * i * i;
            double angle = spin * 0.5 - i * 0.41;
            double shear = out * (0.28 + i * 0.152);
            double x = this.center.x + this.scale * (curve * Math.sin(angle) + shear * Math.sin(this.front - 1.05));
            double z = this.center.z + this.scale * (curve * Math.cos(angle) + shear * Math.cos(this.front - 1.05));
            double y = this.center.y + this.scale * (height + out * (0.08 + i * 0.12) + 0.052 * in * Math.sin(spin + i));
            float width = this.scale * in * (1.07F + 0.4F * out + 0.037F * (float)Math.sin(spin + i * 0.93));
            float tilt = 0.065F * in + 0.032F * out * i;
            float size = 1.0F - out * out;
            int tint = Colors.lerp(-5848362, -1, 0.34F + i * 0.088F);
            band.draw(
               vc,
               cam,
               x,
               y,
               z,
               spin * (1.04F + 0.027F * i) - i * 0.56F,
               tilt,
               -tilt - out * 0.17F,
               width * size,
               this.scale * in * size * (1.0F + 0.19F * out),
               tint
            );
         }
      }
   }

   private void drawFlecks(VertexConsumer vc, Vec3d cam, float age) {
      for (KillStormTornado.Speck p : this.flecks) {
         float t = (age - p.start) / p.life;
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            boolean breaking = p.start >= 2.04F;
            float travel = Easing.outCubic(t);
            double a = p.phase + this.spin(age) * (breaking ? 0.42 : 1.06);
            double r = this.scale * p.radius * (breaking ? 0.88 + t * 1.8 : 0.74 + travel * 0.61);
            double x = this.center.x + Math.sin(a) * r;
            double z = this.center.z + Math.cos(a) * r;
            double height = breaking
               ? 0.45 + 2.02 * p.height + 1.34 * t - 1.78 * t * t
               : 0.09 + (0.15 + p.height * p.start) * (p.stone ? 4.0F * t * (1.0F - t) : travel);
            double y = this.center.y + this.scale * Math.max(0.095, height);
            float size = this.scale * p.size * Math.min(1.0F, t * 7.0F) * (1.0F - t * t);
            if (p.stone) {
               STONE.draw(vc, cam, x, y, z, (float)a, age * 3.8F, t * 6.7F, size * 2.15F, size * 2.15F, -1);
            } else {
               PUFF.draw(vc, cam, x, y, z, (float)a, age * 0.9F, (float)a * 0.37F, size, size * 0.78F, Colors.lerp(-1, -5848362, t * 0.52F));
            }
         }
      }
   }

   private KillStormTornado.Victim carried(float age) {
      float t = range(age, 0.32F, 2.04F);
      float grip = Easing.outCubic(range(t, 0.0F, 0.46F));
      double a = this.front + 0.55 + t * (1.48 + t * 7.9);
      double radius = this.scale * (0.28 + t * 0.35) * grip;
      double x = this.body.origin.x + Math.sin(a) * radius;
      double z = this.body.origin.z + Math.cos(a) * radius;
      double y = this.body.origin.y + this.hip() + this.scale * (0.13 * Math.sin(t * Math.PI) + Easing.inOutCubic(t) * 1.21);
      return new KillStormTornado.Victim(
         x, y, z, -this.body.yaw + (float)(a - this.front - 0.55), grip * (0.1F + t * 0.67F), grip * (0.37F + 0.26F * (float)Math.sin(a))
      );
   }

   private void drawVictim(Shapes.Ctx c, VertexConsumer skin, float age) {
      if (!(age >= 2.98F)) {
         KillStormTornado.Victim p = this.carried(Math.min(2.04F, age));
         float exit = range(age, 2.04F, 2.98F);
         float disappear = range(exit, 0.46F, 1.0F);
         if (exit > 0.0F) {
            double d = this.scale * exit * 2.66;
            p = new KillStormTornado.Victim(
               p.x + d * Math.sin(this.front - 1.05),
               p.y + this.scale * (2.12 * exit - 1.83 * exit * exit),
               p.z + d * Math.cos(this.front - 1.05),
               p.yaw + exit * 3.01F,
               p.pitch - exit * 4.32F,
               p.roll + exit * 1.89F
            );
         }

         float twist = Easing.outCubic(range(age, 0.35000002F, 2.04F));
         if (this.puppet != null && skin != null) {
            float wind = (float)Math.sin(age * 12.0F) * twist;
            this.puppet.rootPitch = -p.pitch;
            this.puppet.rootRoll = -p.roll;
            this.puppet.roll[2] = twist * (0.86F + wind * 0.27F);
            this.puppet.roll[3] = -twist * (0.75F - wind * 0.19F);
            this.puppet.pitch[4] = twist * 0.27F + wind * 0.23F;
            this.puppet.pitch[5] = -twist * 0.18F - wind * 0.14F;
            Vec3d forward = new Vec3d(Math.sin(p.yaw), 0.0, Math.cos(p.yaw));
            this.puppet
               .place(
                  new Vec3d(p.x, p.y - this.hip(), p.z),
                  new Vec3d(-forward.z, 0.0, forward.x),
                  forward,
                  this.body.height / 30.7F,
                  0.0
               );
            this.puppet.look(1.0F - disappear, -1.0E9, 0.0F, 0.0F, -1);
            this.puppet.draw(skin, null, c.cam);
         } else {
            EffectBodyPose pose = new EffectBodyPose(p.x, p.y, p.z, 0.0F, this.hip(), 0.0F, p.yaw, p.pitch, p.roll);
            float half = this.body.pixel * 0.5F * (1.0F - 0.5F * disappear);

            for (int i = 0; i < this.body.count; i++) {
               pose.draw(c, this.body, i, half, Colors.fade(this.body.color[i], 1.0F - disappear));
            }
         }
      }
   }

   private float hip() {
      return this.body.height * (this.puppet == null ? 0.44F : 0.39087948F);
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Speck(float phase, float start, float life, float radius, float height, float size, boolean stone) {
   }

   @Environment(EnvType.CLIENT)
   private record Victim(double x, double y, double z, float yaw, float pitch, float roll) {
   }
}
