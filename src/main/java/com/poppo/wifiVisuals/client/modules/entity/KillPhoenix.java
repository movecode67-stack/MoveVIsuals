package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.function.BiConsumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillPhoenix extends KillTableau {
   static final float ASHES = 0.86F;
   static final float BIRTH = 1.36F;
   static final float SPREAD = 1.72F;
   static final float LAUNCH = 2.72F;
   static final float BURST = 3.16F;
   private static final float DURATION = 4.1F;
   private static final int GOLD = -11689;
   private static final int ORANGE = -30172;
   private static final int RED = -2082533;
   private static final int PALE = -2872;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("phoenix");
   private static final BlockbenchEffectModel.Part[] FEATHERS = new BlockbenchEffectModel.Part[]{MODEL.part("long"), MODEL.part("mid"), MODEL.part("short")};
   private static final BlockbenchEffectModel.Part[] FLAMES = new BlockbenchEffectModel.Part[]{
      MODEL.part("flame0"), MODEL.part("flame1"), MODEL.part("flame2")
   };
   private static final BlockbenchEffectModel.Part TAIL = MODEL.part("tail");
   private static final BlockbenchEffectModel.Part BODY = MODEL.part("body");
   private static final BlockbenchEffectModel.Part HEAD = MODEL.part("head");
   private static final BlockbenchEffectModel.Part ASH = MODEL.part("ash");
   private static final BlockbenchEffectModel.Part FLARE = MODEL.part("flare");
   private final KillPhoenix.Plume[] plumes = new KillPhoenix.Plume[40];
   private Vec3d last;
   private float trail;

   KillPhoenix(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(4.1F, kill, skin);

      for (int i = 0; i < this.plumes.length; i++) {
         boolean high = i >= 14;
         this.plumes[i] = new KillPhoenix.Plume(
            this.random.nextDouble() * (Math.PI * 2),
            high ? 1.5F + 2.2F * this.random.nextFloat() : 0.9F + 1.3F * this.random.nextFloat(),
            high ? 0.6F + 1.8F * this.random.nextFloat() : 1.4F + this.random.nextFloat(),
            high ? 3.16F : 1.72F + 0.02F * i,
            0.75F + 0.5F * this.random.nextFloat(),
            0.26F + 0.24F * this.random.nextFloat(),
            (this.random.nextFloat() - 0.5F) * 8.0F,
            1 + this.random.nextInt(2),
            high
         );
      }
   }

   private float height(float age) {
      float out = Easing.outCubic(range(age, 1.36F, 1.84F));
      float up = range(age, 2.72F, 3.16F);
      float hover = 0.09F * (float)Math.sin((age - 1.72F) * 6.6F) * range(age, 1.72F, 2.02F) * (1.0F - up);
      return this.scale * (0.25F + 1.55F * out + hover - 0.25F * during(age, 2.46F, 2.92F, 0.2F, 0.2F) + 3.4F * up * up);
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 0.86F)) {
         this.fallen();
      }

      if (this.once(1, age, 1.36F)) {
         this.born();
      }

      if (this.once(2, age, 1.72F)) {
         this.shake(0.4F);
      }

      if (this.once(3, age, 2.72F)) {
         this.shake(0.5F);
      }

      if (this.once(4, age, 3.16F)) {
         this.burst();
      }

      this.burning(c, models, cam, age);
      this.ash(c, models, cam, age);
      if (age >= 1.36F && age < 3.21F) {
         this.bird(c, models, cam, age);
      }

      if (age > 3.14F) {
         double y = this.floor + this.height(3.16F);
         this.pulse(FLARE, models, cam, 0.0, y, 0.0, 2.3F, range(age, 3.14F, 3.6000001F), (age - 3.16F) * 0.8F, -1);
         this.pulse(FLARE, models, cam, 0.0, y, 0.05 * this.scale, 1.2F, range(age, 3.14F, 3.52F), 0.785F - (age - 3.16F), -1);
         Vec3d p = this.at(0.0, y, 0.0);
         float t = range(age, 3.16F, 3.66F);
         c.sprite(Sprite.GLOW, p.x, p.y, p.z, this.scale * (1.2F + 2.0F * t), 0.0F, Colors.fade(-30172, 0.7F * (1.0F - t)));
      }

      for (KillPhoenix.Plume p : this.plumes) {
         float s = age - p.start;
         float t = s / p.life;
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            double y0 = this.floor + this.height(p.high ? 3.16F : 1.72F);
            double r = this.scale * p.speed * (1.0 - Math.exp(-2.2 * s)) / 2.2 * 1.8;
            double y = Math.max(this.floor + 0.05, y0 + this.scale * (p.up * s - 1.75 * s * s));
            double x = Math.cos(p.angle) * r;
            double z = Math.sin(p.angle) * r;
            float w = p.size * this.scale * (1.0F - t * t);
            this.place(FEATHERS[p.kind], models, cam, x, y, z, this.facing(cam, x, z), 0.0F, p.spin * s + i(p), w, w, Colors.lerp(-1, -26000, t));
         }
      }
   }

   private static float i(KillPhoenix.Plume p) {
      return (float)p.angle;
   }

   private void burning(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      if (age < 0.86F) {
         float burn = range(age, 0.1F, 0.62F);
         float down = Easing.smooth(range(age, 0.42F, 0.86F));
         int tint = burn < 0.5F ? Colors.lerp(-1, -26032, burn * 2.0F) : Colors.lerp(-26032, -14018022, burn * 2.0F - 1.0F);
         float flutter = burn * 0.05F * (float)Math.sin(age * 47.0F);
         this.victim
            .draw(
               c,
               this.origin.add(0.0, -this.body.height * 0.92 * down, 0.0),
               1.0F - 0.18F * down,
               this.turn * Easing.smooth(range(age, 0.0F, 0.4F)),
               -0.16F * burn,
               flutter,
               burn * 0.9F,
               this.floor - 0.02,
               1.0F,
               tint
            );
      }

      float fire = during(age, 0.02F, 1.1F, 0.24F, 0.34F);
      float rebirth = during(age, 1.3000001F, 2.1100001F, 0.1F, 0.55F);
      float on = Math.max(fire, rebirth);
      if (!(on <= 0.0F)) {
         int frame = (int)(age * 15.0F);
         double reach = this.body.limbs == null ? 0.42 : Math.max(0.42, this.body.reach * 0.72);

         for (int i = 0; i < 18; i++) {
            boolean inner = i >= 11;
            double a = (Math.PI * 2) * i / (inner ? 7 : 11) + (inner ? -age * 2.1 : age * 1.3);
            double r = (inner ? 0.42 : 0.86) * reach * (1.1 + 0.55 * rebirth * (inner ? 1.0 : 1.4)) * this.size;
            double x = Math.cos(a) * r;
            double z = Math.sin(a) * r;
            float tall = on
               * this.scale
               * (inner ? 1.35F : 0.85F)
               * (0.75F + 0.28F * (float)Math.sin(age * 19.0F + i * 2.4F))
               * (0.55F + 0.45F * this.body.height / 1.8F)
               * (1.0F + rebirth * 0.35F);
            this.place(
               FLAMES[(frame + i) % 3],
               vc,
               cam,
               x,
               this.floor - 0.02,
               z,
               this.facing(cam, x, z),
               0.0F,
               0.1F * (float)Math.sin(age * 9.0F + i),
               tall * 0.62F,
               tall,
               -1
            );
         }

         c.flat(Sprite.GLOW, this.origin.x, this.floor + 0.03, this.origin.z, 2.3F * this.scale * on, 0.0F, Colors.fade(-30172, 0.6F * on));
         c.sprite(
            Sprite.GLOW,
            this.origin.x,
            this.floor + this.body.height * 0.45,
            this.origin.z,
            1.7F * this.scale * on,
            0.0F,
            Colors.fade(-30172, 0.42F * on)
         );

         for (int k = 0; k < 2; k++) {
            Vec3d from = null;

            for (int i = 0; i <= 26; i++) {
               double t = i / 26.0;
               double a = t * 7.5 + age * 6.0F + k * Math.PI;
               double r = reach * this.size * (1.25 - 0.55 * t);
               Vec3d p = new Vec3d(
                  this.origin.x + Math.cos(a) * r,
                  this.floor + t * (this.body.height + 0.7 * this.scale) * on,
                  this.origin.z + Math.sin(a) * r
               );
               float w = 0.05F * this.scale * (float)Math.sin(Math.PI * t) * on;
               if (from != null) {
                  c.ribbon(from, p, w * 2.8F, w * 2.8F, Colors.fade(-2082533, 0.4F), Colors.fade(-2082533, 0.4F));
                  c.ribbon(from, p, w, w, -11689, -11689);
               }

               from = p;
            }
         }

         if (c.dt > 0.0F && this.random.nextFloat() < c.dt * 55.0F * on) {
            double a = this.random.nextDouble() * (Math.PI * 2);
            double r = reach * this.random.nextDouble();
            Fx.spawn()
               .at(this.origin.x + Math.cos(a) * r, this.floor + this.random.nextDouble() * this.body.height, this.origin.z + Math.sin(a) * r)
               .vel(0.0, 1.4 + this.random.nextDouble() * 1.8, 0.0)
               .drag(0.97F)
               .sprite(Sprite.SQUARE)
               .size(0.045F * this.scale, 0.0F)
               .life(0.7F + 0.5F * this.random.nextFloat())
               .color(this.random.nextBoolean() ? -11689 : -30172, -2082533)
               .flicker(0.4F);
         }
      }
   }

   private void ash(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float in = Easing.outBack(range(age, 0.56F, 0.91F));
      float out = Easing.smooth(range(age, 3.45F, 4.1F));
      if (!(in <= 0.0F) && !(out >= 1.0F)) {
         float beat = Math.max(during(age, 0.98F, 1.12F, 0.05F, 0.09F), during(age, 1.17F, 1.33F, 0.05F, 0.1F));
         float w = this.scale * 0.92F * in * (1.0F + 0.1F * beat);
         this.place(
            ASH, vc, cam, 0.0, this.floor - 0.02 - 0.2 * out, 0.0, 0.4F, 0.0F, 0.0F, w, w * (1.0F + 0.35F * beat) * (1.0F - out), Colors.lerp(-1, -8032, beat)
         );
         c.flat(
            Sprite.GLOW,
            this.origin.x,
            this.floor + 0.06,
            this.origin.z,
            this.scale * (0.8F + 1.3F * beat),
            0.0F,
            Colors.fade(-30172, (0.25F + 0.65F * beat) * (1.0F - out))
         );
         if (beat > 0.0F) {
            c.sprite(
               Sprite.CORE,
               this.origin.x,
               this.floor + 0.2 * this.scale,
               this.origin.z,
               this.scale * 0.75F * beat,
               0.0F,
               Colors.fade(-11689, beat * 0.8F)
            );
         }

         float t = range(age, 1.36F, 1.96F);
         if (t > 0.0F && t < 1.0F) {
            ring(
               c,
               this.origin,
               this.floor + 0.04,
               this.scale * (0.3 + 3.0 * Easing.outCubic(t)),
               0.055F * this.scale * (1.0F - t),
               Colors.fade(-11689, 1.0F - t)
            );
            this.pulse(FLARE, vc, cam, 0.0, this.floor + 0.7 * this.scale, 0.0, 1.6F, range(age, 1.36F, 1.7F), t * 0.4F, -1);
         }

         float s = range(age, 1.72F, 2.27F);
         if (s > 0.0F && s < 1.0F) {
            Vec3d p = this.at(0.0, this.floor + this.height(age), -0.1 * this.scale);
            Vec3d from = null;
            double r = this.scale * (0.5 + 2.2 * Easing.outCubic(s));

            for (int i = 0; i <= 40; i++) {
               double a = (Math.PI * 2) * i / 40.0;
               Vec3d q = p.add(this.right.multiply(Math.cos(a) * r)).add(0.0, Math.sin(a) * r, 0.0);
               if (from != null) {
                  c.ribbon(
                     from,
                     q,
                     0.11F * this.scale * (1.0F - s),
                     0.11F * this.scale * (1.0F - s),
                     Colors.fade(-30172, 0.4F * (1.0F - s)),
                     Colors.fade(-30172, 0.4F * (1.0F - s))
                  );
                  c.ribbon(
                     from, q, 0.035F * this.scale * (1.0F - s), 0.035F * this.scale * (1.0F - s), Colors.fade(-2872, 1.0F - s), Colors.fade(-2872, 1.0F - s)
                  );
               }

               from = q;
            }
         }
      }
   }

   private void bird(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float open = Easing.outBack(range(age, 1.52F, 1.72F));
      float up = range(age, 2.72F, 3.16F);
      float gather = during(age, 2.44F, 2.8F, 0.2F, 0.14F);
      float grow = 0.55F + 0.45F * Easing.outCubic(range(age, 1.36F, 1.6600001F));
      grow *= 1.0F - 0.75F * Easing.smooth(range(age, 3.0600002F, 3.21F));
      float phase = (age - 1.72F) * 7.2F;
      float beat = (float)Math.sin(phase) * (1.0F - up);
      float lag = (float)Math.sin(phase - 1.0F) * (1.0F - up);
      float b = this.scale * 1.04F * grow;
      float turnUp = up * 7.5F * up;
      double y = this.floor + this.height(age) + 0.35 * this.scale;
      float pitch = -0.1F - 0.12F * beat + 0.3F * gather;
      float roll = 0.05F * (float)Math.sin(age * 3.0F);
      Vec3d p = this.at(0.0, y, 0.0);
      float spin = turnUp;
      this.place(BODY, vc, cam, 0.0, y, 0.0, spin, pitch, roll, b, b, -1);
      double sn = Math.sin(spin);
      double cs = Math.cos(spin);
      float cry = during(age, 1.6F, 2.22F, 0.12F, 0.25F);
      double hz = 0.1 * b;
      double hy = 0.42 * b;
      this.place(HEAD, vc, cam, sn * hz, y + hy, cs * hz, spin, pitch - 0.42F * cry - 0.6F * up, roll * 1.5F, b * 0.95F, b * 0.95F, -1);
      float spread = open * (1.0F - 0.5F * gather) * (1.0F - 0.72F * Easing.smooth(up));
      float sweep = 0.22F - 0.42F * beat + 0.75F * Easing.smooth(up) + 0.35F * gather;

      for (int side = -1; side <= 1; side += 2) {
         double sx = side * 0.16 * b;
         double sz = -0.1 * b;
         Vec3d shoulder = this.at(cs * sx + sn * sz, y + 0.12 * b, -sn * sx + cs * sz);
         KillWings.draw(
            vc, cam, shoulder, side, this.yaw + spin, pitch, roll, spread, beat * 0.75F, lag * 0.8F, sweep, b * 0.98F, -1, (f, i) -> FEATHERS[f.kind()]
         );
      }

      for (int i = 0; i < 5; i++) {
         float side = (i - 2) * 0.5F;
         float sway = 0.16F * (float)Math.sin(age * 6.5F - i * 0.7F);
         double tx = side * 0.1 * b;
         double tz = -0.1 * b;
         float w = b * (i % 2 == 0 ? 0.92F : 0.74F) * (0.4F + 0.6F * open);
         this.place(
            TAIL,
            vc,
            cam,
            cs * tx + sn * tz,
            y - 0.38 * b,
            -sn * tx + cs * tz,
            spin,
            pitch + 0.22F + sway - 0.2F * up,
            roll + side * (0.34F - 0.25F * up) + sway * 0.6F,
            w,
            w,
            -1
         );
      }

      c.sprite(Sprite.GLOW, p.x, p.y, p.z, 2.5F * b, 0.0F, Colors.fade(-30172, 0.45F));
      c.sprite(Sprite.CORE, p.x, p.y, p.z, 0.9F * b, 0.0F, Colors.fade(-11689, 0.35F));
      if (up > 0.0F) {
         for (int i = -1; i <= 1; i++) {
            this.column(
               c,
               i * 0.2 * this.scale,
               y - 0.3 * this.scale - (2.6 - Math.abs(i)) * this.scale * up,
               y - 0.2 * this.scale,
               0.0,
               0.17F * this.scale,
               Colors.fade(-2082533, 0.0F),
               Colors.fade(-11689, 0.8F)
            );
         }
      }

      this.trail = this.trail + c.dt * 46.0F;

      while (this.trail > 1.0F) {
         this.trail--;
         double x = (this.random.nextDouble() - 0.5) * 3.2 * b * spread;
         Vec3d q = this.at(x, y + (this.random.nextDouble() - 0.2) * b, -0.2 * b);
         Fx.spawn()
            .at(q.x, q.y, q.z)
            .vel((this.random.nextDouble() - 0.5) * 0.6, -0.4 - this.random.nextDouble() * 0.7, (this.random.nextDouble() - 0.5) * 0.6)
            .drag(0.96F)
            .sprite(this.random.nextInt(3) == 0 ? Sprite.PIXEL_PLUS : Sprite.SQUARE)
            .size(0.05F * this.scale, 0.0F)
            .life(0.6F + 0.6F * this.random.nextFloat())
            .color(-11689, -2082533)
            .flicker(0.5F);
      }
   }

   private void fallen() {
      for (int i = 0; i < 12; i++) {
         double a = (Math.PI * 2) * i / 12.0;
         Fx.spawn()
            .at(this.origin.x, this.floor + 0.2, this.origin.z)
            .vel(Math.cos(a) * 1.3 * this.scale, 0.5, Math.sin(a) * 1.3 * this.scale)
            .drag(0.86F)
            .sprite(Sprite.PUFF)
            .additive(false)
            .size(0.25F * this.scale, 0.7F * this.scale)
            .life(0.8F + 0.3F * this.random.nextFloat())
            .color(-1439028176)
            .fade(0.05F, 0.8F)
            .spin(this.random.nextFloat() * 6.0F, 0.4F);
      }
   }

   private void born() {
      this.shake(0.9F);
      this.sparks(this.at(0.0, this.floor + 0.3, 0.0), 46, 4.2, 5.2, 1.05F, Sprite.PIXEL_PLUS, 0.07F, -11689, -30172, -2872, -2082533);
   }

   private void burst() {
      this.shake(0.6F);
      Vec3d p = this.at(0.0, this.floor + this.height(3.16F), 0.0);

      for (int i = 0; i < 60; i++) {
         double u = this.random.nextDouble() * 2.0 - 1.0;
         double a = this.random.nextDouble() * (Math.PI * 2);
         double q = Math.sqrt(1.0 - u * u);
         double v = (2.2 + 3.4 * this.random.nextDouble()) * this.scale;
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(Math.cos(a) * q * v, u * v + 0.6, Math.sin(a) * q * v)
            .drag(0.92F)
            .gravity(2.6F)
            .sprite(i % 3 == 0 ? Sprite.PIXEL_STAR : Sprite.SQUARE)
            .size(0.075F * this.scale, 0.0F)
            .life(0.7F + 0.7F * this.random.nextFloat())
            .color(i % 4 == 0 ? -2872 : (i % 2 == 0 ? -11689 : -30172), -2082533)
            .fade(0.0F, 0.5F)
            .flicker(0.35F);
      }
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.02F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.blaze.shoot"), 0.7F, vol * 0.7F);
         Sounds.play(Sounds.vanilla("block.fire.ambient"), 1.0F, vol * 1.0F);
      });
      later.accept(0.86F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.fire.extinguish"), 0.75F, vol * 0.5F));
      later.accept(0.98F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.warden.heartbeat"), 1.1F, vol * 1.0F));
      later.accept(1.17F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.warden.heartbeat"), 1.25F, vol * 1.0F));
      later.accept(1.36F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.generic.explode"), 1.35F, vol * 0.75F);
         Sounds.play(Sounds.vanilla("entity.blaze.shoot"), 0.55F, vol * 1.0F);
      });
      later.accept(1.6600001F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.25F, vol * 0.8F);
         Sounds.play(Sounds.vanilla("entity.ender_dragon.growl"), 1.95F, vol * 0.22F);
      });
      later.accept(2.3400002F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.4F, vol * 0.55F));
      later.accept(2.72F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.0F, vol * 0.9F);
         Sounds.play(Sounds.vanilla("entity.firework_rocket.launch"), 0.7F, vol * 0.9F);
      });
      later.accept(3.16F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.firework_rocket.large_blast"), 0.9F, vol * 1.0F));
      later.accept(3.3600001F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.firework_rocket.twinkle"), 1.1F, vol * 0.9F));
   }

   @Environment(EnvType.CLIENT)
   private record Plume(double angle, float speed, float up, float start, float life, float size, float spin, int kind, boolean high) {
   }
}
