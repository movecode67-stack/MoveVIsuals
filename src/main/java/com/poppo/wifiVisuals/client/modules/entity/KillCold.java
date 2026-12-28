package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillCold extends Shapes.Shape {
   static final float FRONT = 0.29F;
   private static final float DURATION = 3.25F;
   private final Vec3d base;
   private final Vec3d feet;
   private final KillVictim victim;
   private final float h;
   private final float width;
   private final float scale;
   private final float shake;
   private final int ice;
   private final int white;
   private final double rotation;
   private boolean struck;

   KillCold(Vec3d where, float height, float width, float scale, float shake, int ice, int white, KillVictim victim) {
      super(3.25F);
      this.victim = victim;
      this.h = height;
      this.width = width;
      this.scale = scale;
      this.shake = shake;
      this.ice = ice;
      this.white = white;
      this.feet = where;
      this.base = new Vec3d(where.x, KillVoxels.ground(where) + 0.034, where.z);
      Random random = new Random(Double.doubleToLongBits(where.x * 89.0 + where.z * 23.0));
      this.rotation = random.nextDouble() * (Math.PI * 2);
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      if (!(age >= 3.25F)) {
         this.frost(c, age);
         if (!this.struck && age >= 0.29F) {
            this.struck = true;
            CameraFx.shake(0.49F * this.shake);
         }
      }
   }

   private void frost(Shapes.Ctx c, float age) {
      float reach = Easing.outCubic(range(age, 0.29F, 1.12F));
      float iceAway = 1.0F - Easing.smooth(range(age, 2.02F, 3.07F));
      float lock = Easing.smooth(range(age, 0.29F, 0.72F));
      Vec3d top = this.base.add(-0.74 * this.scale, 8.7 * this.scale + this.h, 0.41 * this.scale);
      float beam = 1.0F - Easing.smooth(range(age, 0.35F, 0.67999995F));
      if (beam > 0.0F) {
         Vec3d cursor = top.lerp(this.base, Easing.outCubic(range(age, 0.0F, 0.29F)));
         c.ribbon(top, cursor, 0.05F * this.scale * beam, 0.27F * this.scale * beam, Colors.fade(this.ice, 0.57F * beam), Colors.fade(this.white, beam));
         c.sprite(Sprite.PIXEL_STAR, cursor.x, cursor.y + 0.07, cursor.z, beam * this.scale, 0.18F, Colors.fade(this.white, beam));
      }

      if (this.victim != null) {
         this.victim
            .draw(
               c,
               this.feet.add(0.0, 0.1 * this.h * (float)Math.sin(lock * Math.PI), 0.0),
               1.0F,
               0.1F * lock,
               -0.16F * lock,
               0.19F * lock,
               0.44F * lock,
               Double.NEGATIVE_INFINITY,
               1.0F - Easing.smooth(range(age, 1.04F, 1.7F)),
               Colors.lerp(-1, this.ice, lock * 0.58F)
            );
      }

      float radius = (2.0F + this.width * 0.47F) * this.scale;
      this.snowflake(c, radius, reach, iceAway);

      for (int i = 0; i < 12; i++) {
         float grow = Easing.outCubic(range(age, 0.34F + i % 3 * 0.15F, 0.76F + i % 3 * 0.18F)) * iceAway;
         if (!(grow < 0.02F)) {
            double a = this.rotation + i * (Math.PI * 2) / 12.0;
            double d = i % 2 == 0 ? 0.57 * radius : 0.96 * radius;
            Vec3d at = polar(this.base, a, d, 0.0);
            Vec3d tip = polar(this.base, a, d + 0.27 * grow * this.scale, (i % 2 == 0 ? 0.67 : 0.38) * grow * this.scale);
            prism(c, at, tip, 0.106F * this.scale * grow, a, this.ice, this.white);
         }
      }

      for (int i = 0; i < 24; i++) {
         float t = range(age, 0.29F + i * 0.046F, 1.1F + i * 0.068F);
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            double a = this.rotation + i * 2.399963 + t * 0.86;
            Vec3d p = polar(this.base, a, radius * (0.22 + t * 0.92), this.scale * (0.15 + Math.sin(t * Math.PI) * (0.31 + i % 4 * 0.2)));
            c.sprite(
               i % 3 == 0 ? Sprite.FLAKE : Sprite.PIXEL_PLUS,
               p.x,
               p.y,
               p.z,
               this.scale * 0.22F * (1.0F - t * t),
               t * 3.0F + i,
               Colors.fade(i % 2 == 0 ? this.white : this.ice, (float)Math.sin(t * Math.PI))
            );
         }
      }
   }

   private void snowflake(Shapes.Ctx c, float radius, float reach, float opacity) {
      if (!(opacity <= 0.01F) && !(reach <= 0.02F)) {
         int light = Colors.fade(this.white, opacity);
         int deep = Colors.fade(this.ice, opacity * 0.58F);

         for (int i = 0; i < 6; i++) {
            double a = this.rotation + i * (Math.PI * 2) / 6.0;
            Vec3d p = polar(this.base, a, radius * 0.085, 0.0);
            Vec3d tip = polar(this.base, a, radius * reach, 0.0);
            c.groundLine(
               p.x, p.z, tip.x, tip.z, this.base.y, this.scale * 0.042F, this.scale * 0.015F, deep, light
            );
            if (!(reach < 0.39F)) {
               for (int side = -1; side <= 1; side += 2) {
                  for (int fork = 0; fork < 2; fork++) {
                     double offset = radius * (0.38 + 0.26 * fork);
                     float grow = Easing.outCubic(range(reach, 0.39F + fork * 0.24F, 0.75F + fork * 0.24F));
                     if (!(grow <= 0.015F)) {
                        Vec3d stem = polar(this.base, a, offset, 0.0);
                        Vec3d leaf = polar(stem, a + side * Math.PI / 3.0, radius * grow * (0.23 - fork * 0.047), 0.0);
                        c.groundLine(
                           stem.x,
                           stem.z,
                           leaf.x,
                           leaf.z,
                           this.base.y,
                           this.scale * 0.025F,
                           this.scale * 0.008F,
                           light,
                           deep
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static void prism(Shapes.Ctx c, Vec3d foot, Vec3d tip, float radius, double spin, int ice, int edge) {
      Vec3d delta = tip.subtract(foot);
      if (!(radius < 0.003F) && !(delta.lengthSquared() < 1.0E-6)) {
         Vec3d[] basis = Shapes.basis(delta.normalize());
         Vec3d shoulder = foot.lerp(tip, 0.71);

         for (int i = 0; i < 4; i++) {
            double angle = spin + i * Math.PI / 2.0;
            double next = angle + (Math.PI / 2);
            Vec3d a = basis[0].multiply(Math.cos(angle) * radius).add(basis[1].multiply(Math.sin(angle) * radius));
            Vec3d b = basis[0].multiply(Math.cos(next) * radius).add(basis[1].multiply(Math.sin(next) * radius));
            int face = Colors.lerp(ice, edge, 0.13F + 0.23F * i);
            quad(c, foot.add(a.multiply(0.58)), foot.add(b.multiply(0.58)), shoulder.add(b), shoulder.add(a), face);
            quad(c, shoulder.add(a), shoulder.add(b), tip, tip, Colors.lerp(face, edge, 0.43F));
         }
      }
   }

   private static void quad(Shapes.Ctx c, Vec3d a, Vec3d b, Vec3d d, Vec3d e, int tint) {
      c.quad(
         a.x,
         a.y,
         a.z,
         b.x,
         b.y,
         b.z,
         d.x,
         d.y,
         d.z,
         e.x,
         e.y,
         e.z,
         tint
      );
   }

   private static Vec3d polar(Vec3d p, double angle, double radius, double y) {
      return p.add(Math.sin(angle) * radius, y, Math.cos(angle) * radius);
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }
}
