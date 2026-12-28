package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillIce extends Shapes.Shape {
   static final float FREEZE = 0.46F;
   static final float BREAK = 1.53F;
   static final float ICE_DURATION = 4.65F;
   static final float SHATTER_DURATION = 3.55F;
   private static final Identifier ICE = KillBlock.texture("ice");
   private static final Identifier PACKED_ICE = KillBlock.texture("packed_ice");
   private static final int WHITE = -721665;
   private static final float[][] CRACK = new float[][]{
      {-0.44F, 1.0F}, {-0.22F, 0.75F}, {0.1F, 0.69F}, {-0.02F, 0.48F}, {0.3F, 0.38F}, {0.22F, 0.21F}, {0.48F, 0.0F}
   };
   private final Vec3d feet;
   private final Vec3d base;
   private final KillVictim victim;
   private final float width;
   private final float top;
   private final float scale;
   private final float shake;
   private final int tint;
   private final boolean shatter;
   private final KillIce.Plate[] plates = new KillIce.Plate[16];
   private boolean broken;

   KillIce(Vec3d feet, float height, float victimWidth, float scale, float shake, int tint, boolean shatter, KillVictim victim) {
      super(shatter ? 3.55F : 4.65F);
      this.feet = feet;
      this.scale = scale;
      this.shake = shake;
      this.tint = tint;
      this.shatter = shatter;
      this.victim = victim;
      this.base = new Vec3d(feet.x, KillVoxels.ground(feet) + 0.018, feet.z);
      this.width = Math.max(victimWidth * 1.54F, height * 0.72F) + scale * 0.15F;
      this.top = (float)(feet.y - this.base.y) + height * 1.16F + 0.11F * scale;
      if (shatter) {
         Random random = new Random(Double.doubleToLongBits(feet.x) ^ Double.doubleToLongBits(feet.z) ^ 379L);

         for (int i = 0; i < this.plates.length; i++) {
            double a = i % 4 * Math.PI / 2.0;
            Vec3d normal = new Vec3d(Math.sin(a), 0.0, Math.cos(a));
            Vec3d along = new Vec3d(normal.z, 0.0, -normal.x);
            int row = i / 4;
            Vec3d at = this.base
               .add(normal.multiply(this.width * 0.47))
               .add(along.multiply(this.width * (row % 2 == 0 ? 0.22 : -0.22)))
               .add(0.0, this.top * (0.23 + row / 2 * 0.49), 0.0);
            Vec3d velocity = normal.multiply((0.78 + random.nextDouble() * 1.23) * scale)
               .add(along.multiply((random.nextDouble() - 0.5) * 1.02 * scale))
               .add(0.0, (0.42 + random.nextDouble()) * scale, 0.0);
            this.plates[i] = new KillIce.Plate(
               at,
               velocity,
               this.width * (0.19F + 0.06F * random.nextFloat()),
               this.top * (0.14F + 0.071F * random.nextFloat()),
               0.048F * scale + this.width * 0.035F,
               (random.nextFloat() - 0.5F) * 5.0F,
               row * 0.018F
            );
         }
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer player = this.victim == null ? null : this.victim.vertices(c);
      this.drawScene(c, c.blocks(Mc.capeLayer(PACKED_ICE)), c.shells(Mc.skinLayer(ICE)), player, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer solid, VertexConsumer glass, VertexConsumer player, float age) {
      if (!(age >= this.duration())) {
         float freeze = Easing.outCubic(range(age, 0.06F, 0.46F));
         float thaw = this.shatter ? 0.0F : Easing.smooth(range(age, 3.18F, 4.65F));
         float chip = this.shatter ? Easing.smooth(range(age, 2.01F, 3.55F)) : thaw;
         this.feetIce(c, solid, freeze * (1.0F - chip));
         if (this.shatter && !(age < 1.53F)) {
            if (!this.broken) {
               this.broken = true;
               CameraFx.shake(0.76F * this.shake);

               for (int i = 0; i < 18; i++) {
                  double a = (Math.PI * 2) * i / 18.0;
                  Fx.spawn()
                     .at(this.base.x, this.base.y + this.top * (0.24 + 0.13 * (i % 5)), this.base.z)
                     .vel(Math.sin(a) * 1.65 * this.scale, 0.55 + 0.3 * (i % 4), Math.cos(a) * 1.65 * this.scale)
                     .gravity(5.0F)
                     .drag(0.94F)
                     .sprite(Sprite.PIXEL_PLUS)
                     .size(0.047F * this.scale, 0.0F)
                     .life(0.52F + i % 3 * 0.08F)
                     .color(-721665)
                     .fade(0.0F, 0.56F);
               }
            }

            float time = age - 1.53F;

            for (int i = 0; i < this.plates.length; i++) {
               KillIce.Plate p = this.plates[i];
               float t = Math.max(0.0F, time - p.delay);
               float linger = 1.0F - Easing.smooth(range(t, 0.67F, 1.58F));
               if (!(linger <= 0.0F)) {
                  Vec3d at = p.start.add(p.travel.multiply(t * (1.0 - 0.28 * t))).add(0.0, -3.52 * t * t, 0.0);
                  boolean landed = at.y < this.base.y + p.depth;
                  if (landed) {
                     at = new Vec3d(at.x, this.base.y + p.depth, at.z);
                  }

                  KillBlock.draw(
                     glass,
                     glass,
                     c.cam,
                     at,
                     p.width * linger,
                     p.height * linger,
                     p.depth * linger,
                     i % 4 * (float) (Math.PI / 2) + p.turn * t,
                     landed ? 1.57F : p.turn * t,
                     t * 0.59F,
                     Colors.fade(-721665, 0.84F * linger),
                     true
                  );
               }
            }

            KillStormFlash.wave(c, this.base, time, 0.58F, this.width * 2.28F, -721665, 0.4F);
         } else {
            float lock = Easing.smooth(range(age, 0.08F, 0.46F));
            if (this.victim != null) {
               Vec3d at = this.feet.add(0.0, 0.024 * lock - this.top * thaw, 0.0);
               this.victim
                  .draw(
                     c,
                     player,
                     at,
                     1.0F,
                     0.1F * lock,
                     -0.11F * lock,
                     0.05F * lock,
                     0.31F * lock,
                     this.base.y - 0.03,
                     1.0F - thaw,
                     Colors.lerp(-1, -721665, 0.23F * lock)
                  );
            }

            float height = this.top * freeze * (1.0F - thaw);
            float half = this.width * (0.42F + 0.08F * lock);
            Vec3d center = this.base.add(0.0, height * 0.5F, 0.0);
            int glaze = Colors.fade(Colors.lerp(-1, this.tint, 0.16F), freeze * (1.0F - thaw) * 0.6F);
            KillBlock.draw(glass, glass, c.cam, center, half, height * 0.5F, half, 0.0F, 0.0F, 0.0F, glaze, true);
            this.outlines(c, half, height, freeze * (1.0F - thaw));
            if (this.shatter) {
               this.cracks(c, Easing.outCubic(range(age, 0.73F, 1.53F)), half, height);
            }
         }
      }
   }

   private void feetIce(Shapes.Ctx c, VertexConsumer solid, float in) {
      for (int i = 0; i < 4; i++) {
         double a = (i + 0.5) * Math.PI / 2.0;
         float size = this.scale * (i % 2 == 0 ? 0.23F : 0.31F) * in;
         Vec3d at = this.base.add(Math.sin(a) * this.width * 0.56, size * 0.62, Math.cos(a) * this.width * 0.56);
         KillBlock.draw(solid, solid, c.cam, at, size * 1.23F, size * 0.62F, size, -721665);
      }
   }

   private void outlines(Shapes.Ctx c, float half, float height, float opacity) {
      if (!(height < 0.02F)) {
         int edge = Colors.fade(-721665, opacity * 0.65F);

         for (int i = 0; i < 4; i++) {
            Vec3d corner = this.base.add(i != 0 && i != 3 ? half : -half, 0.0, i < 2 ? -half : half);
            Vec3d tip = corner.add(0.0, height, 0.0);
            Vec3d next = tip.add(
               i % 2 == 0 ? (i == 0 ? 2.0F * half : -2.0F * half) : 0.0, 0.0, i % 2 == 0 ? 0.0 : (i == 1 ? 2.0F * half : -2.0F * half)
            );
            c.ribbon(corner, tip, 0.015F * this.scale, 0.013F * this.scale, Colors.fade(edge, 0.56F), edge);
            c.ribbon(tip, next, 0.012F * this.scale, 0.012F * this.scale, edge, edge);
         }
      }
   }

   private void cracks(Shapes.Ctx c, float in, float half, float height) {
      if (!(in <= 0.0F)) {
         int rim = Colors.fade(-721665, in);

         for (int side = 0; side < 4; side++) {
            double angle = side * Math.PI * 0.5;
            Vec3d normal = new Vec3d(Math.sin(angle), 0.0, Math.cos(angle));
            Vec3d right = new Vec3d(normal.z, 0.0, -normal.x);
            Vec3d edge = this.base.add(normal.multiply(half + 0.008));
            if (!(c.cam.subtract(edge).dotProduct(normal) <= 0.0)) {
               for (int i = 1; i < CRACK.length; i++) {
                  float grow = Easing.clamp01(in * (CRACK.length - 1) - (i - 1));
                  if (!(grow <= 0.0F)) {
                     Vec3d a = edge.add(right.multiply(CRACK[i - 1][0] * half * 2.0F)).add(0.0, height * CRACK[i - 1][1], 0.0);
                     Vec3d b = edge.add(right.multiply(CRACK[i][0] * half * 2.0F)).add(0.0, height * CRACK[i][1], 0.0);
                     c.ribbon(a, a.lerp(b, grow), 0.026F * this.scale, 0.014F * this.scale, rim, Colors.fade(rim, 0.85F));
                     if (i == 3 || i == 5) {
                        Vec3d branch = b.add(right.multiply((i == 3 ? -0.29 : 0.29) * half)).add(0.0, -height * 0.14, 0.0);
                        c.ribbon(b, b.lerp(branch, grow), 0.014F * this.scale, 0.006F * this.scale, rim, Colors.fade(rim, 0.45F));
                     }
                  }
               }
            }
         }
      }
   }

   private float duration() {
      return this.shatter ? 3.55F : 4.65F;
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Plate(Vec3d start, Vec3d travel, float width, float height, float depth, float turn, float delay) {
   }
}
