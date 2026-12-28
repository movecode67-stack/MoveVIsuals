package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillSpirit {
   private KillSpirit() {
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   static final class Disintegrate extends Shapes.Shape {
      private static final float WIND = 0.14F;
      private static final float SWEEP = 1.05F;
      private final Voxels.Body body;
      private final KillPlayerSkin skin;
      private final KillShowcase.Puppet player;
      private final Vec3d wind;
      private final Vec3d side;
      private final KillSpirit.Disintegrate.Ash[] ash;
      private final int accent;
      private final float s;

      Disintegrate(KillVoxels.Kill kill, KillPlayerSkin skin, int color) {
         super(3.0F);
         this.body = kill.body();
         this.skin = skin;
         this.player = skin == null ? null : skin.model();
         this.s = kill.s();
         this.accent = color;
         Vec3d away = kill.away();
         this.wind = new Vec3d(away.z, 0.0, -away.x).multiply(0.89).add(away.multiply(0.46)).normalize();
         this.side = new Vec3d(-this.wind.z, 0.0, this.wind.x);
         Random r = new Random(Double.doubleToLongBits(this.body.origin.x * 13.5 + this.body.origin.z * 72.0));
         this.ash = new KillSpirit.Disintegrate.Ash[Math.min(190, this.body.count)];

         for (int j = 0; j < this.ash.length; j++) {
            int i = (int)((j + r.nextDouble()) / this.ash.length * this.body.count);
            Vec3d p = this.body
               .origin
               .add(this.body.right.multiply(this.body.lr[i]))
               .add(this.body.forward.multiply(this.body.lf[i]))
               .add(0.0, this.body.lu[i], 0.0);
            float delay = 0.14F + (1.0F - this.body.hy[i]) * 1.05F + (float)(r.nextDouble() * 0.105);
            int tint = Colors.lerp(this.body.color[i], j % 6 == 0 ? Colors.mixWhite(color, 0.51F) : -5002840, 0.47F + 0.38F * r.nextFloat());
            this.ash[j] = new KillSpirit.Disintegrate.Ash(
               p,
               delay,
               0.74F + r.nextFloat() * 0.92F,
               (0.028F + r.nextFloat() * 0.079F) * this.s,
               (0.55F + r.nextFloat() * 1.85F) * this.s,
               0.15F + r.nextFloat() * 0.76F,
               j * 2.399963,
               tint
            );
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float progress) {
         this.drawScene(c, this.skin != null && !(age >= 1.1899999F) ? this.skin.vertices(c) : null, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer victim, float age) {
         float front = Math.max(0.0F, (age - 0.14F) / 1.05F);
         if (front < 1.0F) {
            float height = 1.0F + 0.06F * (1.0F - front) - front * 1.06F;
            if (victim != null) {
               this.player.place(this.body.origin, this.body.right, this.body.forward, this.body.height / 30.7F, 0.0);
               this.player.look(1.0F, -1.0E9, 0.0F, 0.0F, -1);
               this.player.clipAbove(height * 30.7F);
               this.player.draw(victim, null, c.cam);
            } else {
               for (int i = 0; i < this.body.count; i++) {
                  if (this.body.hy[i] <= height) {
                     c.cube(this.body.x[i], this.body.y[i], this.body.z[i], this.body.pixel * 0.5F, this.body.yaw, 0.0F, this.body.color[i]);
                  }
               }
            }

            if (front > 0.0F) {
               this.drawCrumbs(c, front, height);
            }
         }

         for (int i = 0; i < this.ash.length; i++) {
            KillSpirit.Disintegrate.Ash p = this.ash[i];
            float ageOfAsh = age - p.delay;
            float t = ageOfAsh / p.life;
            if (!(t < 0.0F) && !(t >= 1.0F)) {
               double drift = p.drift * ageOfAsh * (1.2 + t * 0.35);
               double offset = Math.sin(p.phase + ageOfAsh * 5.2) * t * (0.41 + i % 4 * 0.093) * this.s;
               double y = p.from.y + (ageOfAsh * p.rise + Math.sin(t * Math.PI) * 0.23) * this.s;
               double x = p.from.x + this.wind.x * drift + this.side.x * offset;
               double z = p.from.z + this.wind.z * drift + this.side.z * offset;
               float size = p.size * (1.0F - t) * (0.75F + 0.25F * (float)Math.sin(ageOfAsh * 11.0F + i));
               if (i % 5 == 0) {
                  c.cube(x, y, z, size * 0.59F, (float)p.phase + t * 2.2F, t * 5.4F, p.color);
               } else {
                  c.solid(Sprite.SQUARE, x, y, z, size, (float)p.phase + t * 3.4F, Colors.fade(p.color, 1.0F - t * 0.85F));
               }
            }
         }
      }

      private void drawCrumbs(Shapes.Ctx c, float age, float height) {
         int tint = Colors.fade(Colors.mixWhite(this.accent, 0.65F), (1.0F - age) * 0.85F);
         double level = this.body.origin.y + height * this.body.height;

         for (int i = 0; i < 11; i++) {
            double a = i * 2.399963 + age * 1.5;
            double r = this.body.height * (0.19 + i % 3 * 0.037);
            double x = this.body.origin.x + Math.cos(a) * r;
            double z = this.body.origin.z + Math.sin(a) * r;
            c.cube(x, level + 0.06 * Math.sin(4.0 * a), z, this.s * 0.018F, (float)a, 0.0F, tint);
         }
      }

      @Environment(EnvType.CLIENT)
      private record Ash(Vec3d from, float delay, float life, float size, float drift, float rise, double phase, int color) {
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Soul extends Shapes.Shape {
      private static final float GONE = 1.23F;
      private static final float ASCEND = 2.64F;
      private final Voxels.Body body;
      private final KillPlayerSkin skin;
      private final KillShowcase.Puppet bodyModel;
      private final KillShowcase.Puppet soulModel;
      private final Vec3d forward;
      private final Vec3d right;
      private final float s;
      private final int color;
      private final KillVictim ghost;

      Soul(KillVoxels.Kill kill, KillPlayerSkin skin, int color) {
         super(3.17F);
         this.body = kill.body();
         this.skin = skin;
         this.bodyModel = skin == null ? null : skin.model();
         this.soulModel = skin == null ? null : skin.model();
         this.forward = kill.away().negate();
         this.right = new Vec3d(-this.forward.z, 0.0, this.forward.x);
         this.s = kill.s();
         this.color = color;
         this.ghost = new KillVictim(this.body, null);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float progress) {
         VertexConsumer victim = this.skin != null && !(age >= 2.64F) ? this.skin.vertices(c) : null;
         VertexConsumer glow = victim != null && age > 0.12F ? c.blocks(Mc.skinGlowLayer(this.skin.texture())) : null;
         this.drawScene(c, victim, glow, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer victim, VertexConsumer glow, float age) {
         float release = Easing.inOutCubic(KillSpirit.range(age, 0.12F, 0.76F));
         float remove = Easing.outCubic(KillSpirit.range(age, 0.48F, 1.23F));
         if (remove < 1.0F) {
            double sink = this.body.height * 0.16 * release + this.body.height * 0.24 * remove;
            if (victim != null) {
               this.bodyModel.place(this.body.origin.add(0.0, -sink, 0.0), this.body.right, this.body.forward, this.body.height / 30.7F, 0.0);
               this.bodyModel.rootPitch = -0.44F * release;
               this.bodyModel.pitch[0] = 0.27F * release;
               this.bodyModel.roll[2] = 0.38F * release;
               this.bodyModel.roll[3] = -0.29F * release;
               this.bodyModel.look(1.0F - remove, this.body.origin.y - 0.04 - 0.12 * (1.0F - remove), 0.0F, 0.0F, -1);
               this.bodyModel.draw(victim, null, c.cam);
            } else {
               for (int i = 0; i < this.body.count; i++) {
                  c.cube(
                     this.body.x[i],
                     this.body.y[i] - sink,
                     this.body.z[i],
                     this.body.pixel * 0.5F,
                     this.body.yaw,
                     0.0F,
                     Colors.fade(this.body.color[i], 1.0F - remove)
                  );
               }
            }
         }

         if (!(age <= 0.12F) && !(age >= 3.0100002F)) {
            float rise = Easing.inOutCubic(KillSpirit.range(age, 0.52F, 2.64F));
            float out = Easing.outCubic(KillSpirit.range(age, 2.43F, 3.0100002F));
            double lean = Math.sin(age * 4.1) * 0.105 * this.s * release;
            Vec3d p = this.body
               .origin
               .add(this.forward.multiply((0.24 * release + 0.27 * rise) * this.s))
               .add(this.right.multiply(lean))
               .add(0.0, this.body.height * (0.48 + release * 0.47) + rise * this.s * 2.1, 0.0);
            float radius = (0.23F + 0.17F * release) * Math.max(0.7F, this.s);
            float alpha = release * (1.0F - out);
            if (victim != null && age < 2.64F) {
               float unit = this.body.height / 30.7F * (0.8F - 0.24F * release) * (1.0F - 0.65F * out);
               this.soulModel.place(p.add(0.0, -unit * 15.0F, 0.0), this.right, this.forward, unit, 0.0);
               this.soulModel.rootPitch = -0.19F * release;
               this.soulModel.rootRoll = (float)lean * 0.78F;
               this.soulModel.roll[2] = 0.45F * release;
               this.soulModel.roll[3] = -0.52F * release;
               this.soulModel.pitch[5] = 0.35F * release;
               this.soulModel.look(alpha * 0.81F, -1.0E9, 0.18F + rise * 0.21F, 0.0F, Colors.mixWhite(this.color, 0.58F));
               this.soulModel.glowColor(this.color);
               this.soulModel.draw(victim, glow, c.cam);
            } else {
               float size = (0.8F - 0.24F * release) * (1.0F - 0.65F * out);
               this.ghost
                  .cubes(
                     c,
                     p.add(0.0, -this.body.height * size * 0.49, 0.0),
                     size,
                     0.0F,
                     -0.19F * release,
                     (float)lean * 0.78F,
                     -1.0E9,
                     alpha * 0.62F,
                     -1,
                     Colors.mixWhite(this.color, 0.5F),
                     0.72F
                  );
            }

            c.sprite(Sprite.GLOW, p.x, p.y, p.z, radius * 3.1F, 0.0F, Colors.fade(this.color, alpha * 0.34F));
            this.drawMotes(c, p, radius, age, alpha);
         }
      }

      private void drawMotes(Shapes.Ctx c, Vec3d p, float radius, float age, float alpha) {
         for (int i = 0; i < 24; i++) {
            double t = (age * 0.97 + i / 24.0) % 1.0;
            double a = age * 4.2 + i * 2.399963 + t * 3.3;
            double r = radius * (0.3 + 1.3 * t);
            double x = p.x + Math.cos(a) * r;
            double y = p.y + radius * (0.75 - t * 3.45);
            double z = p.z + Math.sin(a) * r;
            float power = (float)Math.sin(Math.PI * t) * alpha;
            int tint = Colors.fade(Colors.mixWhite(this.color, i % 5 == 0 ? 0.84F : 0.38F), power);
            c.cube(x, y, z, radius * (i % 5 == 0 ? 0.125F : 0.06F) * power, (float)a, (float)t, tint);
            if (i % 7 == 0) {
               c.sprite(Sprite.PIXEL_PLUS, x, y, z, radius * 0.47F, 0.0F, tint);
            }
         }
      }
   }
}
