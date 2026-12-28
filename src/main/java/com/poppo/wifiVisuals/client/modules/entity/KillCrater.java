package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
final class KillCrater extends Shapes.Shape {
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("crater");
   static final float BURST = 0.34F;
   static final float LAND = 1.17F;
   private static final float DURATION = 2.68F;
   private static final int WHITE = -1;
   private static final int HOT = -12175;
   private final Voxels.Body body;
   private final boolean impact;
   private final float scale;
   private final float shake;
   private final float yaw;
   private final double cosYaw;
   private final double sinYaw;
   private final Vec3d center;
   private final List<KillCrater.Slab> rim;
   private final List<KillCrater.Debris> debris = new ArrayList();
   private final BlockbenchEffectModel.Part plugLeft;
   private final BlockbenchEffectModel.Part plugRight;
   private final BlockbenchEffectModel.Part plugBack;
   private final BlockbenchEffectModel.Part pool;
   private final BlockbenchEffectModel.Part cooled;
   private final BlockbenchEffectModel.Part cracks;
   private final BlockbenchEffectModel.Part jet;
   private final BlockbenchEffectModel.Part wave;
   private final BlockbenchEffectModel.Part splash;
   private final BlockbenchEffectModel.Part shard;
   private final BlockbenchEffectModel.Part ember;
   private final BlockbenchEffectModel.Part smoke;
   private boolean burst;
   private boolean landed;

   KillCrater(KillVoxels.Kill kill, boolean impact) {
      super(2.68F);
      this.body = kill.body();
      this.impact = impact;
      this.scale = kill.s() * Math.max(0.78F, Math.min(1.32F, Math.max(this.body.height / 1.8F, kill.w() / 0.85F)));
      this.shake = kill.shake();
      Vec3d away = kill.away();
      this.yaw = (float)Math.atan2(-away.x, -away.z);
      this.cosYaw = Math.cos(this.yaw);
      this.sinYaw = Math.sin(this.yaw);
      this.center = new Vec3d(kill.pos().x, KillVoxels.ground(kill.pos()) + 0.021, kill.pos().z);
      MinecraftClient mc = MinecraftClient.getInstance();
      boolean terrain = !Scene.preview()
         && mc.world != null
         && mc.player != null
         && Double.isFinite(this.surface(mc, this.center.x, this.center.z));
      this.rim = List.of(
         this.slab(mc, terrain, "rim_back", -0.18F, -0.02F, 0.015F),
         this.slab(mc, terrain, "rim_left", 0.06F, 0.25F, 0.045F),
         this.slab(mc, terrain, "rim_right", -0.1F, -0.23F, 0.07F),
         this.slab(mc, terrain, "rim_front", 0.2F, 0.02F, 0.1F)
      );
      this.plugLeft = MODEL.part("plug_left");
      this.plugRight = MODEL.part("plug_right");
      this.plugBack = MODEL.part("plug_back");
      this.pool = MODEL.part("pool");
      this.cooled = MODEL.part("cooled");
      this.cracks = MODEL.part("cracks");
      this.jet = MODEL.part("jet");
      this.wave = MODEL.part("wave");
      this.splash = MODEL.part("splash");
      this.shard = MODEL.part("shard");
      this.ember = MODEL.part("ember");
      this.smoke = MODEL.part("smoke");
      Random random = new Random(Double.doubleToLongBits(31.0 * this.center.x + 17.0 * this.center.z));
      this.scatter(random, 0.34F, 9, true);
      this.scatter(random, 0.38F, 13, false);
      this.scatter(random, 1.17F, 8, false);
   }

   private KillCrater.Slab slab(MinecraftClient mc, boolean terrain, String group, float pitch, float roll, float delay) {
      BlockbenchEffectModel.Part part = MODEL.part(group);
      double floor = terrain ? this.surface(mc, this.worldX(part.x, part.z), this.worldZ(part.x, part.z)) : this.center.y;
      return new KillCrater.Slab(part, floor, pitch, roll, delay);
   }

   private double surface(MinecraftClient mc, double x, double z) {
      BlockHitResult hit = mc.world
         .raycast(
            new RaycastContext(
               new Vec3d(x, this.center.y + 0.43, z),
               new Vec3d(x, this.center.y - 0.53, z),
               ShapeType.field_17558,
               FluidHandling.field_1348,
               mc.player
            )
         );
      return hit.getType() == Type.field_1332 ? hit.getPos().y + 0.021 : Double.NaN;
   }

   private double worldX(double x, double z) {
      return this.center.x + this.scale * (this.cosYaw * x + this.sinYaw * z);
   }

   private double worldZ(double x, double z) {
      return this.center.z + this.scale * (this.cosYaw * z - this.sinYaw * x);
   }

   private void scatter(Random random, float start, int count, boolean stone) {
      for (int i = 0; i < count; i++) {
         float angle = (float)((Math.PI * 2) * (i + 0.7F * random.nextFloat()) / count);
         this.debris
            .add(
               new KillCrater.Debris(
                  angle,
                  (stone ? 1.4F : 1.05F) + random.nextFloat() * 1.3F,
                  (stone ? 0.48F : 0.67F) + random.nextFloat() * 1.45F,
                  start + i % 4 * 0.024F,
                  (stone ? 0.67F : 0.41F) + random.nextFloat() * 0.29F,
                  0.29F + random.nextFloat() * 0.6F,
                  stone
               )
            );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      this.drawScene(c, c.blocks(MODEL.layer()), age);
   }

   void drawScene(Shapes.Ctx geometry, VertexConsumer texture, float age) {
      if (!this.burst && age >= 0.34F) {
         this.burst = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(1.07F * this.shake);
         }
      }

      if (!this.landed && age >= 1.17F) {
         this.landed = true;
         if (this.shake > 0.0F) {
            CameraFx.shake(0.53F * this.shake);
         }
      }

      Vec3d cam = geometry.cam;
      this.drawGround(texture, cam, age);
      this.drawRim(texture, cam, age);
      this.drawPlug(texture, cam, age);
      this.drawJet(texture, cam, age - 0.34F, 0.67F, 1.0F);
      this.drawJet(texture, cam, age - 1.17F, 0.29F, 0.39F);
      this.drawDebris(texture, cam, age);
      this.drawSmoke(texture, cam, age);
      this.drawVictim(geometry, age);
   }

   private void drawGround(VertexConsumer vc, Vec3d cam, float age) {
      float rise = range(age, 0.0F, 0.34F);
      float close = range(age, 1.93F, 2.58F);
      if (age < 0.81F) {
         float fade = range(age, 0.62F, 0.81F);
         this.place(
            this.cracks,
            vc,
            cam,
            0.0,
            0.0,
            this.center.y,
            this.yaw,
            0.0F,
            0.0F,
            (0.23F + 0.8F * Easing.outCubic(rise)) * (1.0F - fade * fade),
            1.0F,
            -1
         );
      }

      if (age >= 0.34F && close < 1.0F) {
         float spread = (0.48F + 0.61F * Easing.outCubic(range(age, 0.34F, 0.58F))) * (1.0F - close * close);
         float cold = range(age, 1.5F, 1.83F);
         BlockbenchEffectModel.Part basin = cold >= 0.7F ? this.cooled : this.pool;
         int tint = cold >= 0.7F ? -1 : Colors.lerp(-1, -6529160, cold);
         this.place(basin, vc, cam, 0.0, 0.0, this.center.y + 0.004, this.yaw, 0.0F, 0.0F, spread, 1.0F, tint);
      }

      this.drawWave(this.wave, vc, cam, age - 0.34F, 0.4F, 1.44F);
      this.drawWave(this.splash, vc, cam, age - 1.17F, 0.3F, 0.83F);
   }

   private void drawWave(BlockbenchEffectModel.Part part, VertexConsumer vc, Vec3d cam, float time, float life, float size) {
      if (!(time < 0.0F) && !(time >= life)) {
         float t = time / life;
         float width = size * (0.31F + Easing.outCubic(t));
         int tint = Colors.lerp(-1, -7718612, t * t);
         this.place(part, vc, cam, 0.0, 0.0, this.center.y + 0.06 + t * 0.02, this.yaw, 0.0F, 0.0F, width, 1.0F - t, tint);
      }
   }

   private void drawRim(VertexConsumer vc, Vec3d cam, float age) {
      for (KillCrater.Slab slab : this.rim) {
         if (Double.isFinite(slab.floor)) {
            float begin = 0.25F + slab.delay;
            float t = range(age, begin, begin + 0.34F);
            float close = range(age, 1.72F + slab.delay, 2.48F + slab.delay);
            if (t != 0.0F && close != 1.0F) {
               float raise = Easing.outCubic(t);
               float expansion = 0.78F + 0.29F * raise;
               double x = slab.model.x * expansion;
               double z = slab.model.z * expansion;
               double lift = slab.floor + this.scale * ((raise - 1.0F) * 0.81 + Math.sin(t * Math.PI) * 0.18 - close * close * 0.48);
               float wobble = (float)Math.sin(t * Math.PI * 1.5) * (1.0F - t) + close * 0.56F;
               float modelScale = 0.44F + 0.56F * raise - 0.47F * close;
               int tint = Colors.lerp(-1, -7832428, close * close);
               this.place(slab.model, vc, cam, x, z, lift, this.yaw, slab.pitch * wobble, slab.roll * wobble, modelScale, modelScale, tint);
            }
         }
      }
   }

   private void drawPlug(VertexConsumer vc, Vec3d cam, float age) {
      float rise = Easing.outCubic(range(age, 0.06F, 0.34F));
      float split = range(age, 0.34F, 0.95000005F);
      if (rise != 0.0F && split != 1.0F) {
         float spread = Easing.outCubic(split);
         float air = (float)Math.sin(Math.PI * split);
         double height = this.center.y + this.scale * (0.65 * (rise - 1.0F) + 1.18 * air - 0.46 * split * split);
         float shrink = (0.62F + rise * 0.38F) * (1.0F - split * split * 0.64F);
         float bright = this.impact ? Math.max(0.0F, 1.0F - Math.abs(age - 0.34F) / 0.097F) : 0.0F;
         int tint = Colors.lerp(-1, -12175, 0.42F * bright);
         this.place(
            this.plugLeft,
            vc,
            cam,
            this.plugLeft.x - spread * 1.29,
            this.plugLeft.z + spread * 0.4,
            height + this.plugLeft.y * this.scale,
            this.yaw - spread * 0.31F,
            -air * 0.31F,
            air * 0.68F + spread * 0.42F,
            shrink,
            shrink,
            tint
         );
         this.place(
            this.plugRight,
            vc,
            cam,
            this.plugRight.x + spread * 1.32,
            this.plugRight.z + spread * 0.5,
            height + this.plugRight.y * this.scale,
            this.yaw + spread * 0.38F,
            -air * 0.46F,
            -air * 0.67F - spread * 0.44F,
            shrink,
            shrink,
            tint
         );
         this.place(
            this.plugBack,
            vc,
            cam,
            this.plugBack.x + spread * 0.23,
            this.plugBack.z - spread * 1.38,
            height + this.plugBack.y * this.scale,
            this.yaw + spread * 0.72F,
            air * 0.73F + spread * 0.28F,
            spread * 0.28F,
            shrink,
            shrink,
            tint
         );
      }
   }

   private void drawJet(VertexConsumer vc, Vec3d cam, float time, float life, float size) {
      if (!(time <= 0.0F) && !(time >= life)) {
         float t = time / life;
         float open = Easing.outCubic(range(t, 0.0F, 0.26F));
         float close = range(t, 0.3F, 1.0F);
         float width = size * (0.48F + 0.55F * open + 0.32F * close) * (1.0F - close * close);
         float height = size * (1.3F * open) * (1.0F - close);
         float pitch = -0.1F - close * 0.3F;
         float roll = 0.18F * (0.55F - t);
         int tint = Colors.lerp(-1, -2719633, close * close);
         this.place(this.jet, vc, cam, 0.0, -0.12 - 0.24 * close, this.center.y + 0.045, this.yaw, pitch, roll, width, height, tint);
      }
   }

   private void drawDebris(VertexConsumer vc, Vec3d cam, float age) {
      for (KillCrater.Debris part : this.debris) {
         float t = (age - part.start) / part.life;
         if (!(t < 0.0F) && !(t >= 1.0F)) {
            float radius = 0.25F + part.speed * (1.0F - (1.0F - t) * (1.0F - t));
            double x = Math.cos(part.angle) * radius;
            double z = Math.sin(part.angle) * radius;
            double height = this.center.y + this.scale * (0.16F + part.peak * 4.0F * t * (1.0F - t));
            float size = part.size * (1.0F - t * t);
            if (part.stone) {
               this.place(this.shard, vc, cam, x, z, height, this.yaw + part.angle + t * 4.0F, t * 3.1F, t * 2.7F, size, size, -1);
            } else {
               float facing = this.facing(cam, x, z);
               int tint = Colors.lerp(-1, -12175, t);
               this.place(this.ember, vc, cam, x, z, height, facing, 0.0F, t * 1.75F, size, size * (1.25F - t * 0.5F), tint);
            }
         }
      }
   }

   private void drawSmoke(VertexConsumer vc, Vec3d cam, float age) {
      for (int i = 0; i < 7; i++) {
         float t = (age - 1.17F - i * 0.073F) / 0.84F;
         if (!(t < 0.0F) && !(t >= 1.0F)) {
            double angle = i * 2.3999631F;
            double radius = 0.31 + i % 3 * 0.15 + t * 0.67;
            double x = Math.cos(angle) * radius;
            double z = Math.sin(angle) * radius;
            double y = this.center.y + this.scale * (0.28 + t * (0.96 + i % 3 * 0.12));
            float size = (0.43F + Easing.outCubic(t) * 0.76F) * (1.0F - t * t * t);
            this.place(this.smoke, vc, cam, x, z, y, this.facing(cam, x, z), 0.0F, 0.08F * (i - 3), size, size, -1);
         }
      }
   }

   private void drawVictim(Shapes.Ctx c, float age) {
      float sink = range(age, 1.17F, 1.52F);
      if (sink != 1.0F) {
         float flight = range(age, 0.22F, 1.17F);
         float arc = (float)Math.sin(Math.PI * flight);
         float recoil = range(age, 0.0F, 0.22F);
         float tilt = -0.16F * recoil - 0.38F * arc + 1.47F * flight * flight + 0.18F * sink;
         float middle = this.body.height * 0.47F;
         double drift = -0.54 * arc;
         double x = this.worldX(0.23 * arc, drift);
         double z = this.worldZ(0.23 * arc, drift);
         double lift = (this.body.origin.y - this.center.y) * (1.0F - flight);
         double y = this.center.y
            + middle * (1.0F - 0.59F * flight)
            + lift
            + (0.57 + 1.13 * this.scale) * arc
            - recoil * (1.0F - flight) * 0.045 * this.scale
            - (middle * 0.61F + 0.2) * sink;
         float shrink = 1.0F - 0.38F * sink;
         float half = this.body.pixel * 0.5F * shrink;
         float cos = (float)Math.cos(tilt);
         float sin = (float)Math.sin(tilt);
         float ax = (float)this.body.right.x;
         float az = (float)this.body.right.z;
         float fx = (float)this.body.forward.x;
         float fz = (float)this.body.forward.z;
         float flash = this.impact ? 0.55F * Math.max(0.0F, 1.0F - Math.abs(age - 0.34F) / 0.09F) : 0.0F;

         for (int i = 0; i < this.body.count; i++) {
            float up = (this.body.lu[i] - middle) * shrink;
            float forward = this.body.lf[i] * shrink;
            double py = y + up * cos - forward * sin;
            if (!(age >= 1.17F) || !(py < this.center.y + 0.085 * this.scale)) {
               float push = this.body.skin != null && Math.abs(this.body.lr[i]) > this.body.pixel * 4.01F && this.body.lu[i] < this.body.pixel * 24.0F
                  ? Math.copySign((this.body.pixel * 24.0F - this.body.lu[i]) * 0.29F * arc, this.body.lr[i])
                  : 0.0F;
               float right = (this.body.lr[i] + push) * shrink;
               float depth = up * sin + forward * cos;
               float heat = flash + 0.22F * arc * (1.0F - this.body.hy[i]) + 0.34F * sink;
               int color = Colors.lerp(this.body.color[i], -12175, heat);
               c.cube(
                  x + ax * right + fx * depth,
                  py,
                  z + az * right + fz * depth,
                  ax * half,
                  0.0F,
                  az * half,
                  fx * sin * half,
                  cos * half,
                  fz * sin * half,
                  fx * cos * half,
                  -sin * half,
                  fz * cos * half,
                  color
               );
            }
         }
      }
   }

   private void place(
      BlockbenchEffectModel.Part part,
      VertexConsumer vc,
      Vec3d cam,
      double x,
      double z,
      double y,
      float yaw,
      float pitch,
      float roll,
      float width,
      float height,
      int tint
   ) {
      if (!(width < 0.025F) && !(height < 0.025F)) {
         part.draw(vc, cam, this.worldX(x, z), y, this.worldZ(x, z), yaw, pitch, roll, width * this.scale, height * this.scale, tint);
      }
   }

   private float facing(Vec3d cam, double x, double z) {
      return (float)Math.atan2(cam.x - this.worldX(x, z), cam.z - this.worldZ(x, z));
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Debris(float angle, float speed, float peak, float start, float life, float size, boolean stone) {
   }

   @Environment(EnvType.CLIENT)
   private record Slab(BlockbenchEffectModel.Part model, double floor, float pitch, float roll, float delay) {
   }
}
