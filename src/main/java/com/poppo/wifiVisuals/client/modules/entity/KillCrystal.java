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
final class KillCrystal extends Shapes.Shape {
   static final float SHATTER = 1.36F;
   private static final float DUR = 3.2F;
   private static final float BLADE_IN = 0.9F;
   private static final int WHITE = -1;
   private static final int FROST = -6430721;
   private static final int PALE = -1245953;
   private static final int BLUE = -4200460;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("crystal");
   private static final BlockbenchEffectModel.Part FRAME = MODEL.part("frame");
   private static final BlockbenchEffectModel.Part GLASS = MODEL.part("glass");
   private static final BlockbenchEffectModel.Part FROZEN = MODEL.part("frozen");
   private static final BlockbenchEffectModel.Part BLADE = MODEL.part("blade");
   private static final BlockbenchEffectModel.Part SPLINTER = MODEL.part("splinter");
   private static final BlockbenchEffectModel.Part[] PRISMS = new BlockbenchEffectModel.Part[]{
      MODEL.part("prism_0"), MODEL.part("prism_1"), MODEL.part("prism_2")
   };
   private final KillVoxels.Kill kill;
   private final Voxels.Body body;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet puppet;
   private final Vec3d center;
   private final double floor;
   private final float scale;
   private final float facing;
   private final float frameWidth;
   private final float frameHeight;
   private final KillCrystal.Pillar[] pillars = new KillCrystal.Pillar[14];
   private final KillCrystal.Shard[] shards = new KillCrystal.Shard[60];
   private boolean shattered;

   KillCrystal(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(3.2F);
      this.kill = kill;
      this.body = kill.body();
      this.skin = skin;
      this.puppet = skin == null ? null : skin.model();
      this.center = this.body.origin;
      this.floor = KillVoxels.ground(kill.pos());
      this.scale = kill.s() * Math.max(0.5F, this.body.height / 1.8F);
      Vec3d view = kill.toPlayer();
      this.facing = (float)Math.atan2(view.x, view.z);
      this.frameWidth = Math.max(kill.w() * 1.27F, 1.07F * this.body.height / 1.8F) * Math.max(1.0F, kill.s() * 0.86F);
      this.frameHeight = (float)((this.center.y - this.floor + this.body.height * 1.16) * 16.0 / 25.0);
      Random random = new Random(Double.doubleToLongBits(this.center.x * 31.3 + this.center.z * 47.1));

      for (int i = 0; i < this.pillars.length; i++) {
         float a = this.facing + i * (float) (Math.PI * 2) / this.pillars.length + random.nextFloat() * 0.19F;
         float rear = (1.0F - (float)Math.cos(a - this.facing)) * 0.5F;
         float r = this.frameWidth * 0.65F + (0.18F + random.nextFloat() * 0.25F) * this.scale;
         float width = (0.58F + random.nextFloat() * 0.42F) * this.scale;
         float h = (0.29F + 1.12F * rear + random.nextFloat() * 0.35F) * this.scale;
         float tilt = 0.22F + 0.07F * (i % 4);
         float time = 0.085F + (i + 5) % 7 * 0.044F;
         this.pillars[i] = new KillCrystal.Pillar(
            this.center.x + Math.sin(a) * r, this.center.z + Math.cos(a) * r, a, width, h, time, tilt, i % PRISMS.length
         );
      }

      this.buildShards(random);
   }

   private void buildShards(Random r) {
      for (int i = 0; i < this.shards.length; i++) {
         float size;
         double angle;
         Vec3d pos;
         if (i < 28) {
            KillCrystal.Pillar p = this.pillars[i % this.pillars.length];
            angle = Math.atan2(p.x - this.center.x, p.z - this.center.z) + (r.nextDouble() - 0.5) * 0.68;
            float h = p.height * (i < 14 ? 0.74F : 0.36F);
            double lean = Math.sin(p.tilt) * h;
            pos = new Vec3d(p.x + Math.sin(p.angle) * lean, this.floor + Math.cos(p.tilt) * h, p.z + Math.cos(p.angle) * lean);
            size = (0.38F + r.nextFloat() * 0.58F) * this.scale;
         } else {
            angle = this.facing + i * 2.399963;
            float h = this.frameHeight * (0.26F + r.nextFloat() * 1.14F);
            float width = this.frameWidth * (0.11F + r.nextFloat() * 0.42F);
            pos = new Vec3d(this.center.x + Math.sin(angle) * width, this.floor + h, this.center.z + Math.cos(angle) * width);
            size = (0.22F + r.nextFloat() * 0.51F) * this.scale;
         }

         this.shards[i] = new KillCrystal.Shard(
            pos,
            angle,
            (0.8F + r.nextFloat() * 2.2F) * this.scale,
            (0.55F + r.nextFloat() * 2.9F) * this.scale,
            0.5F + r.nextFloat() * 1.02F,
            size,
            4.0F + r.nextFloat() * 7.0F,
            i % 4 == 0 ? -4200460 : (i % 3 == 0 ? -1245953 : -1)
         );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer solid = c.blocks(MODEL.layer());
      VertexConsumer player = this.skin != null && age < 1.36F ? this.skin.vertices(c) : null;
      VertexConsumer glass = age < 1.36F ? c.blocks(MODEL.translucentLayer()) : null;
      this.drawScene(c, solid, glass, player, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer solid, VertexConsumer glass, VertexConsumer player, float age) {
      if (age < 1.36F) {
         float freeze = Easing.outCubic(range(age, 0.16F, 0.7F));
         this.drawVictim(c, player, age, freeze);
         this.drawPillars(c, solid, age);
         if (freeze > 0.0F) {
            float yaw = this.facing + 0.19F;
            float swell = Easing.outCubic(range(age, 1.14F, 1.36F));
            int tint = Colors.lerp(-1, -1245953, swell * 0.45F);
            float width = this.frameWidth * (0.86F + freeze * 0.14F);
            FRAME.draw(
               solid, c.cam, this.center.x, this.floor + 0.018, this.center.z, yaw, 0.0F, 0.0F, width, this.frameHeight * freeze, tint
            );
            GLASS.draw(
               glass,
               c.cam,
               this.center.x,
               this.floor + 0.023,
               this.center.z,
               yaw,
               0.0F,
               0.0F,
               width,
               this.frameHeight * freeze,
               Colors.fade(tint, freeze * 0.8F)
            );
            float frost = Easing.outCubic(range(age, 0.27F, 0.66F));
            if (frost > 0.0F) {
               float shell = this.body.height / 1.8F * 0.84F * frost;
               double y = this.center.y + this.body.height * 0.56;
               FROZEN.draw(solid, c.cam, this.center.x, y, this.center.z, yaw + 0.33F, 0.13F * freeze, -0.26F * freeze, shell, shell, tint);
            }
         }
      } else {
         if (!this.shattered) {
            this.shattered = true;
            this.impact();
         }

         this.drawShards(c, solid, age - 1.36F);
      }

      this.drawBlade(c, solid, age);
      this.drawCracks(c, age);
   }

   private void drawVictim(Shapes.Ctx c, VertexConsumer player, float age, float freeze) {
      int tint = Colors.lerp(-1, -1245953, freeze * 0.62F);
      if (player != null) {
         float jolt = Easing.outCubic(range(age, 0.18F, 0.48F));
         double lift = 0.075 * this.body.height * jolt;
         this.puppet.place(this.body.origin, this.body.right, this.body.forward, this.body.height / 30.7F, lift);
         this.puppet.rootPitch = -0.21F * jolt;
         this.puppet.rootRoll = 0.23F * jolt;
         this.puppet.roll[2] = 1.02F * jolt;
         this.puppet.roll[3] = -0.33F * jolt;
         this.puppet.pitch[2] = 0.4F * jolt;
         this.puppet.pitch[5] = 0.64F * jolt;
         this.puppet.roll[5] = -0.6F * jolt;
         this.puppet.pitch[4] = -0.13F * jolt;
         this.puppet.pitch[0] = -0.21F * jolt;
         this.puppet.look(1.0F, -1.0E9, 0.0F, 0.0F, tint);
         this.puppet.draw(player, null, c.cam);
      } else {
         for (int i = 0; i < this.body.count; i++) {
            int col = Colors.lerp(this.body.color[i], -1245953, freeze * 0.45F);
            c.cube(this.body.x[i], this.body.y[i] + 0.075 * this.body.height * freeze, this.body.z[i], this.body.pixel * 0.5F, this.body.yaw, 0.0F, col);
         }
      }
   }

   private void drawPillars(Shapes.Ctx c, VertexConsumer vc, float age) {
      for (int i = 0; i < this.pillars.length; i++) {
         KillCrystal.Pillar p = this.pillars[i];
         float travel = range(age, p.in, p.in + 0.31F);
         float in = Easing.outCubic(travel);
         if (in != 0.0F) {
            float impact = Easing.inOutCubic(range(age, 1.04F, 1.36F));
            int shade = Colors.lerp(i % 4 == 0 ? -4200460 : -1, -1245953, impact * 0.62F);
            PRISMS[p.model].draw(vc, c.cam, p.x, this.floor, p.z, p.angle, p.tilt, 0.0F, p.width * (0.77F + 0.23F * in), p.height * in * 0.8F, shade);
         }
      }
   }

   private void drawBlade(Shapes.Ctx c, VertexConsumer vc, float age) {
      if (!(age < 0.9F) && !(age >= 1.7F)) {
         float charge = Easing.outCubic(range(age, 0.9F, 1.0699999F));
         float fall = range(age, 1.04F, 1.36F);
         float after = range(age, 1.36F, 1.7F);
         float size = Math.max(0.62F, 1.13F * this.scale) * charge * (1.0F - after * after);
         double y = this.floor + 1.5625F * this.frameHeight + (1.0F - fall * fall) * (2.54 - 0.48 * charge) * this.scale - after * this.scale * 1.34;
         float yaw = this.facing + 0.38F - 0.61F * (1.0F - charge * 0.55F - 0.45F * fall);
         BLADE.draw(vc, c.cam, this.center.x, y, this.center.z, yaw, -0.12F * (1.0F - fall), 0.0F, size, size, -1);
         if (after == 0.0F) {
            float on = Easing.outCubic(range(age, 0.9F, 1.05F));
            c.ribbon(
               this.center.x,
               y + size * 1.55,
               this.center.z,
               this.center.x,
               y + size * 5.1,
               this.center.z,
               size * 0.15F * fall,
               0.0F,
               Colors.fade(-1245953, on * 0.66F),
               Colors.fade(-6430721, 0.0F)
            );
         }
      }
   }

   private void drawCracks(Shapes.Ctx c, float age) {
      float in = Easing.outCubic(range(age, 0.06F, 0.63F));
      float out = Easing.inOutCubic(range(age, 1.52F, 2.4F));
      if (!(in <= 0.0F) && !(out >= 1.0F)) {
         int inner = Colors.fade(-6430721, in * (1.0F - out) * 0.66F);
         int edge = Colors.fade(-1245953, in * (1.0F - out) * 0.78F);

         for (int i = 0; i < this.pillars.length; i += 2) {
            KillCrystal.Pillar p = this.pillars[i];
            double x0 = this.center.x + (p.x - this.center.x) * 0.36;
            double z0 = this.center.z + (p.z - this.center.z) * 0.36;
            double x1 = x0 + (p.x - x0) * 0.49 * in;
            double z1 = z0 + (p.z - z0) * 0.49 * in;
            double x2 = x1 + Math.cos(p.angle) * 0.22 * this.scale;
            double z2 = z1 - Math.sin(p.angle) * 0.22 * this.scale;
            double x3 = x2 + (p.x - x2) * in;
            double z3 = z2 + (p.z - z2) * in;
            c.groundLine(x0, z0, x1, z1, this.floor + 0.028, 0.017F * this.scale, 0.027F * this.scale, inner, edge);
            c.groundLine(x1, z1, x2, z2, this.floor + 0.028, 0.027F * this.scale, 0.023F * this.scale, edge, edge);
            c.groundLine(x2, z2, x3, z3, this.floor + 0.028, 0.023F * this.scale, 0.005F * this.scale, edge, inner);
         }
      }
   }

   private void drawShards(Shapes.Ctx c, VertexConsumer vc, float age) {
      for (KillCrystal.Shard p : this.shards) {
         float t = age / p.life;
         if (!(t >= 1.0F)) {
            float size = p.size * (1.0F - t * t);
            double radius = p.speed * age * (1.0F - 0.36F * t);
            double fall = p.lift * age - 5.1 * age * age;
            double y = Math.max(this.floor + 0.11 * size, p.start.y + fall);
            SPLINTER.draw(
               vc,
               c.cam,
               p.start.x + Math.sin(p.angle) * radius,
               y,
               p.start.z + Math.cos(p.angle) * radius,
               (float)p.angle + p.spin * age,
               age * p.spin * 0.7F,
               age * -p.spin,
               size,
               size,
               p.tint
            );
         }
      }
   }

   private void impact() {
      double y = this.floor + 1.52F * this.frameHeight;
      Fx.spawn()
         .at(this.center.x, y, this.center.z)
         .sprite(Sprite.CORE)
         .size(0.5F * this.scale, 2.3F * this.scale)
         .life(0.24F)
         .color(-1245953)
         .fade(0.0F, 1.0F);
      Random r = Fx.random();

      for (int i = 0; i < 24; i++) {
         double a = (i + r.nextDouble()) * (Math.PI * 2) / 24.0;
         double speed = (1.8 + r.nextDouble() * 2.6) * this.scale;
         Fx.spawn()
            .at(this.center.x, this.floor + this.frameHeight * (0.35 + r.nextDouble()), this.center.z)
            .vel(Math.sin(a) * speed, 0.7 + r.nextDouble() * 2.1, Math.cos(a) * speed)
            .gravity(5.0F)
            .drag(0.94F)
            .sprite(Sprite.PIXEL_PLUS)
            .size(0.054F * this.scale, 0.0F)
            .life(0.45F + r.nextFloat() * 0.39F)
            .color(i % 5 == 0 ? -4200460 : -1245953)
            .fade(0.0F, 0.58F);
      }

      CameraFx.shake(1.02F * this.kill.shake());
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Pillar(double x, double z, float angle, float width, float height, float in, float tilt, int model) {
   }

   @Environment(EnvType.CLIENT)
   private record Shard(Vec3d start, double angle, float speed, float lift, float life, float size, float spin, int tint) {
   }
}
