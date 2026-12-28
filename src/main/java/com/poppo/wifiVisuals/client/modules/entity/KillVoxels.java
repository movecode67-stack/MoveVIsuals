package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;
import net.minecraft.world.RaycastContext;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.world.RaycastContext.FluidHandling;
import net.minecraft.world.RaycastContext.ShapeType;

@Environment(EnvType.CLIENT)
final class KillVoxels {
   private static final Random R = new Random();

   private KillVoxels() {
   }

   static double ground(Vec3d p) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (!Scene.preview()) {
         if (mc.world != null && mc.player != null) {
            BlockHitResult hit = mc.world
               .raycast(
                  new RaycastContext(p.add(0.0, 0.2, 0.0), p.add(0.0, -6.0, 0.0), ShapeType.field_17558, FluidHandling.field_1348, mc.player)
               );
            if (hit.getType() == Type.field_1333) {
               return p.y;
            }

            double g = hit.getPos().y;
            return !(g > p.y) && !(p.y - g > 1.5) ? g : p.y;
         } else {
            return p.y;
         }
      } else {
         double floor = Scene.current().floorY;
         return floor <= p.y && p.y - floor <= 1.5 ? floor : p.y;
      }
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static void dust(Vec3d p, float s, int n, int color) {
      for (int i = 0; i < n; i++) {
         double a = R.nextDouble() * Math.PI * 2.0;
         double v = 1.2 + R.nextDouble() * 1.6;
         Fx.spawn()
            .at(p.x + Math.cos(a) * 0.3, p.y + 0.1, p.z + Math.sin(a) * 0.3)
            .vel(Math.cos(a) * v, 0.3 + R.nextDouble() * 0.4, Math.sin(a) * v)
            .drag(0.88F)
            .sprite(Sprite.SMOKE)
            .additive(false)
            .size(0.3F * s, 0.9F * s)
            .life(0.9F + R.nextFloat() * 0.6F)
            .color(color)
            .fade(0.05F, 0.7F);
      }
   }

   private static void sparks(Vec3d p, float s, int n, int color) {
      for (int i = 0; i < n; i++) {
         double a = R.nextDouble() * Math.PI * 2.0;
         double v = 2.5 + R.nextDouble() * 4.0;
         Fx.spawn()
            .at(p.x, p.y + 0.15, p.z)
            .vel(Math.cos(a) * v, 1.5 + R.nextDouble() * 3.0, Math.sin(a) * v)
            .drag(0.9F)
            .gravity(12.0F)
            .sprite(Sprite.SPARK)
            .size(0.03F * s)
            .streak(0.16F)
            .life(0.4F + R.nextFloat() * 0.4F)
            .color(color)
            .collide();
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Anvil extends Shapes.Shape {
      static final float FALL = 0.55F;
      final Voxels.Body b;
      final Shapes.Block anvil;
      final double floor;
      final float half;
      final KillVoxels.Kill kill;
      boolean hit;

      Anvil(KillVoxels.Kill k) {
         super(3.8F);
         this.kill = k;
         this.b = k.body();
         this.half = this.b.pixel * 0.5F;
         this.floor = KillVoxels.ground(k.pos());
         Vec3d base = new Vec3d(k.pos().x, this.floor, k.pos().z);
         this.anvil = Shapes.add(
            new Shapes.Block(Blocks.field_10535.getDefaultState(), base, k.s(), k.s(), k.s(), KillVoxels.R.nextFloat() * 6.28F, 3.8F, false)
         );
         this.anvil.offsetY = 14.0F;
         Fx.spawn()
            .at(base.x, this.floor + 0.03, base.z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.DISC)
            .additive(false)
            .size(0.1F * k.s(), 0.7F * k.s())
            .life(0.55F)
            .color(-1442840576)
            .fade(0.4F, 0.0F)
            .drag(1.0F);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         if (age < 0.55F) {
            float f = age / 0.55F;
            this.anvil.offsetY = 14.0F * (1.0F - f * f);

            for (int i = 0; i < this.b.count; i++) {
               c.cube(this.b.x[i], this.b.y[i], this.b.z[i], this.half, this.b.yaw, 0.0F, this.b.color[i]);
            }
         } else {
            Vec3d base = new Vec3d(this.b.origin.x, this.floor, this.b.origin.z);
            if (!this.hit) {
               this.hit = true;
               KillVoxels.dust(base, this.kill.s(), 14, -1719305620);
               KillVoxels.sparks(base, this.kill.s(), 22, -10080);
               Shapes.add(
                  new Shapes.Ring(
                     base.add(0.0, 0.05, 0.0), new Vec3d(0.0, 1.0, 0.0), 0.4F, 3.6F * this.kill.s(), 0.05F * this.kill.s(), 0.5F, -1515312
                  )
               );
               CameraFx.shake(0.9F * this.kill.shake());
            }

            float t = age - 0.55F;
            float bounce = 0.16F * (float)(Math.abs(Math.sin(t * 11.0)) * Math.exp(-t * 5.0));
            float sink = age > 2.7F ? Easing.smooth(KillVoxels.clamp01((age - 2.7F) / 0.9F)) : 0.0F;
            this.anvil.offsetY = bounce - sink * 1.2F * this.kill.s();

            for (int i = 0; i < this.b.count; i++) {
               double x = this.b.origin.x + (this.b.x[i] - this.b.origin.x) * 1.4;
               double z = this.b.origin.z + (this.b.z[i] - this.b.origin.z) * 1.4;
               double y = this.floor + this.half + (this.b.y[i] - this.b.origin.y) * 0.06 - sink * 1.2;
               c.cube(x, y, z, this.half, this.b.yaw, 0.0F, this.b.color[i]);
            }

            if (t < 2.0F) {
               float a = t < 1.6F ? 1.0F : 1.0F - (t - 1.6F) / 0.4F;
               double y = this.floor + 1.15 * this.kill.s() + 0.05 * Math.sin(t * 6.0F);

               for (int j = 0; j < 4; j++) {
                  double ang = t * 4.5 + j * Math.PI / 2.0;
                  c.sprite(
                     Sprite.STAR,
                     base.x + Math.cos(ang) * 0.45,
                     y,
                     base.z + Math.sin(ang) * 0.45,
                     0.11F * this.kill.s(),
                     t * 3.0F,
                     Colors.fade(-6528, a)
                  );
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   record Kill(Voxels.Body body, Vec3d pos, float h, float w, Vec3d toPlayer, String name, float s, int c0, int c1, float shake, float volume) {
      Vec3d away() {
         Vec3d a = new Vec3d(-this.toPlayer.x, 0.0, -this.toPlayer.z);
         return a.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : a.normalize();
      }
   }
}
