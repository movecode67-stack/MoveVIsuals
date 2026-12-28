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
final class KillFallenAngel extends KillTableau {
   static final float OPEN = 0.38F;
   static final float BREAK = 1.22F;
   static final float PLUNGE = 1.92F;
   static final float IMPACT = 2.14F;
   private static final float DURATION = 3.95F;
   private static final int RED = -2084534;
   private static final int HOT = -29070;
   private static final int NIGHT = -14412493;
   private static final int VIOLET = -8565832;
   private static final int HOLY = -5720;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("fallen_angel");
   private static final BlockbenchEffectModel.Part[] LIGHT = new BlockbenchEffectModel.Part[]{MODEL.part("long"), MODEL.part("mid"), MODEL.part("short")};
   private static final BlockbenchEffectModel.Part[] DARK = new BlockbenchEffectModel.Part[]{
      MODEL.part("long_black"), MODEL.part("mid_black"), MODEL.part("short_black")
   };
   private static final BlockbenchEffectModel.Part HALO = MODEL.part("halo");
   private static final BlockbenchEffectModel.Part ASH = MODEL.part("halo_black");
   private static final BlockbenchEffectModel.Part SEAL = MODEL.part("seal");
   private static final BlockbenchEffectModel.Part CRACK = MODEL.part("crack");
   private static final BlockbenchEffectModel.Part FLARE = MODEL.part("flare");
   private static final BlockbenchEffectModel.Part GLINT = MODEL.part("glint");
   private final KillFallenAngel.Plume[] plumes = new KillFallenAngel.Plume[46];

   KillFallenAngel(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(3.95F, kill, skin);

      for (int i = 0; i < this.plumes.length; i++) {
         boolean dark = i >= 14;
         this.plumes[i] = new KillFallenAngel.Plume(
            this.random.nextDouble() * (Math.PI * 2),
            dark ? 1.3F + 2.4F * this.random.nextFloat() : 0.35F + 0.5F * this.random.nextFloat(),
            dark ? 1.6F + 2.6F * this.random.nextFloat() : 0.2F,
            dark ? 2.14F + 0.02F * this.random.nextFloat() : 1.22F + 0.03F * i,
            dark ? 1.0F + 0.75F * this.random.nextFloat() : 0.8F + 0.4F * this.random.nextFloat(),
            0.28F + 0.26F * this.random.nextFloat(),
            (this.random.nextFloat() - 0.5F) * 7.0F,
            1 + this.random.nextInt(2),
            dark
         );
      }
   }

   private float lift(float age) {
      float up = 1.45F * Easing.inOutCubic(range(age, 0.14F, 1.12F)) + 0.14F * Easing.smooth(range(age, 1.22F, 1.86F));
      float hover = 0.05F * (float)Math.sin(age * 5.2F) * range(age, 0.7F, 1.0F);
      float fall = range(age, 1.92F, 2.14F);
      return this.scale * ((up + hover) * (1.0F - fall * fall));
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 0.38F)) {
         this.shake(0.25F);
      }

      if (this.once(1, age, 1.22F)) {
         this.broken();
      }

      if (this.once(2, age, 2.14F)) {
         this.impact();
      }

      float dark = range(age, 1.22F, 1.77F);
      float fall = range(age, 1.92F, 2.14F);
      this.heaven(c, age);
      this.ground(c, models, cam, age);
      if (age < 2.14F) {
         float lift = this.lift(age);
         float tremble = dark * (1.0F - fall) * 0.045F * (float)Math.sin(age * 71.0F);
         float arch = Easing.smooth(range(age, 0.2F, 0.8F));
         float pitch = -0.24F * arch * (1.0F - dark) + 0.42F * dark * (1.0F - fall) + 2.55F * Easing.smooth(fall) * (this.body.onFours() ? 0.45F : 1.0F);
         float roll = tremble + 0.06F * (float)Math.sin(age * 2.6F) * arch;
         Vec3d feet = this.origin.add(0.0, lift + fall * this.body.height * 0.35F, 0.0);
         int tint = Colors.lerp(-1, -9479546, dark);
         this.wings(models, cam, age, lift, roll, dark, fall);
         this.halo(c, models, cam, age, lift);
         this.victim.draw(c, feet, 1.0F, this.turn * Easing.smooth(range(age, 0.0F, 0.35F)), pitch, roll, arch * (1.1F - 0.5F * dark), -1.0E9, 1.0F, tint);
         if (fall > 0.0F) {
            double y = this.floor + lift + this.body.height * 0.6;

            for (int i = -1; i <= 1; i++) {
               this.column(
                  c,
                  i * 0.24 * this.scale,
                  y,
                  y + this.scale * (2.1 - Math.abs(i) * 0.7) * fall,
                  0.0,
                  0.16F * this.scale,
                  Colors.fade(-2084534, 0.85F),
                  Colors.fade(-8565832, 0.0F)
               );
            }
         }
      }

      this.plumes(models, cam, age);
   }

   private void heaven(Shapes.Ctx c, float age) {
      float on = during(age, 0.02F, 1.34F, 0.35F, 0.16F);
      if (!(on <= 0.0F)) {
         for (int i = 0; i < 5; i++) {
            double x = (i - 2) * 0.33 * this.scale + 0.05 * Math.sin(age * 1.7 + i * 2);
            float w = this.scale * (0.13F + 0.05F * (i % 2));
            float a = on * (0.34F + 0.12F * (float)Math.sin(age * 3.0F + i * 1.3));
            this.column(
               c, x, this.floor, this.floor + 6.5 * this.scale, -0.12 * this.scale * (i % 2), w, Colors.fade(-5720, a * 0.5F), Colors.fade(-1, a * 0.9F)
            );
         }

         ring(
            c,
            this.origin,
            this.floor + 0.01,
            this.scale * (0.55 + 0.5 * Easing.outCubic(range(age, 0.0F, 0.6F))),
            0.02F * this.scale,
            Colors.fade(-5720, on * 0.8F)
         );
      }
   }

   private void ground(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float open = Easing.outBack(range(age, 1.26F, 1.64F));
      float gone = Easing.inOutCubic(range(age, 2.19F, 2.5900002F));
      if (open > 0.0F && gone < 1.0F) {
         float w = this.scale * (0.55F + 0.75F * open) * (1.0F - gone * 0.55F);
         this.place(SEAL, vc, cam, 0.0, this.floor, 0.0, age * 0.7F, 0.0F, 0.0F, w, 1.0F, Colors.lerp(-1, -12574656, gone));
         ring(c, this.origin, this.floor + 0.02, w * 1.02, 0.018F * this.scale, Colors.fade(-2084534, 0.55F * open * (1.0F - gone)));
      }

      if (!(age < 2.14F)) {
         float in = Easing.outCubic(range(age, 2.14F, 2.3000002F));
         float out = Easing.smooth(range(age, 3.15F, 3.95F));
         float w = this.scale * 1.75F * in * (1.0F - out * 0.35F);
         int glow = Colors.lerp(-1, -14020064, out);
         if (out < 1.0F) {
            this.place(CRACK, vc, cam, 0.0, this.floor + 0.012 - 0.03 * out, 0.0, 0.6F, 0.0F, 0.0F, w * (1.0F - out), 1.0F, glow);
         }

         c.flat(Sprite.GLOW, this.origin.x, this.floor + 0.05, this.origin.z, w * 1.05F, 0.0F, Colors.fade(-2084534, 0.5F * (1.0F - out)));
         float t = range(age, 2.14F, 2.69F);

         for (int i = 0; i < 2; i++) {
            float k = range(age, 2.14F + i * 0.08F, 2.69F + i * 0.1F);
            if (k > 0.0F && k < 1.0F) {
               ring(
                  c,
                  this.origin,
                  this.floor + 0.04,
                  this.scale * (0.4 + (3.1 - i) * Easing.outCubic(k)),
                  0.05F * this.scale * (1.0F - k),
                  Colors.fade(i == 0 ? -2084534 : -8565832, 1.0F - k)
               );
            }
         }

         this.pulse(FLARE, vc, cam, 0.0, this.floor + 0.55 * this.scale, 0.1 * this.scale, 1.9F, range(age, 2.14F, 2.5600002F), t * 0.3F, -1);
         this.pulse(FLARE, vc, cam, 0.0, this.floor + 0.55 * this.scale, 0.12 * this.scale, 1.0F, range(age, 2.14F, 2.44F), 0.785F - t * 0.3F, -1);
      }
   }

   private void wings(VertexConsumer vc, Vec3d cam, float age, float lift, float roll, float dark, float fall) {
      float grow = Easing.outCubic(range(age, 0.18F, 0.5F));
      if (!(grow <= 0.0F)) {
         float open = Easing.outBack(range(age, 0.24F, 0.72F));
         float cramp = during(age, 1.22F, 1.82F, 0.12F, 0.4F);
         float beat = (float)Math.sin((age - 0.38F) * 7.4F) * (1.0F - dark * 0.7F) * (1.0F - fall);
         float lag = (float)Math.sin((age - 0.38F) * 7.4F - 0.9F) * (1.0F - fall);
         open = open * (1.0F - 0.42F * cramp) * (1.0F - 0.35F * fall);
         double y = this.origin.y + lift + this.body.height * 0.7;

         for (int side = -1; side <= 1; side += 2) {
            Vec3d shoulder = this.at(side * Math.min(0.2, this.body.height * 0.085), y, -0.19 * this.size);
            KillWings.draw(
               vc,
               cam,
               shoulder,
               side,
               this.yaw,
               0.12F,
               roll + side * fall * 0.55F,
               open,
               beat * 0.55F,
               lag * 0.5F,
               0.3F + 0.3F * cramp - 0.1F * beat,
               this.scale * 0.94F * grow,
               -1,
               (f, i) -> {
                  boolean black = dark > (1.0F - f.at()) * 0.72F + i * 37 % 10 * 0.022F && dark > 0.0F;
                  return (black ? DARK : LIGHT)[f.kind()];
               }
            );
         }
      }
   }

   private void halo(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age, float lift) {
      float in = Easing.outBack(range(age, 0.28F, 0.62F));
      if (!(in <= 0.0F)) {
         float broke = range(age, 1.22F, 1.97F);
         float fall = range(age, 1.92F, 2.14F);
         double y = this.origin.y + lift + this.body.height + 0.34 * this.scale;

         for (int i = 0; i < 8; i++) {
            double a = (Math.PI * 2) * i / 8.0 + age * 0.9;
            boolean lost = i % 3 == 1;
            double r = this.scale * 0.36 * in * (1.0 + (lost ? 0.5 * broke : 0.1 * broke));
            double drop = lost ? -2.1 * broke * broke * this.scale : (0.05 * Math.sin(i * 2.4) - fall * 0.3) * broke * this.scale;
            float spin = lost ? broke * 5.0F : broke * 0.25F * (float)Math.sin(i * 3.1);
            float w = this.scale * 0.68F * in * (lost ? 1.0F - range(age, 1.6700001F, 1.97F) : 1.0F);
            this.place(
               broke > 0.12F ? ASH : HALO,
               vc,
               cam,
               Math.cos(a) * r,
               y + drop + 0.05 * this.scale * Math.sin(a),
               Math.sin(a) * r,
               (float)(-a + (Math.PI / 2)),
               spin,
               0.12F * (float)Math.cos(a),
               w,
               w,
               -1
            );
         }

         Vec3d p = this.at(0.0, y, 0.0);
         c.sprite(
            Sprite.GLOW,
            p.x,
            p.y,
            p.z,
            this.scale * 0.95F,
            0.0F,
            Colors.fade(broke > 0.0F ? -2084534 : -5720, (broke > 0.0F ? 0.3F : 0.5F) * in)
         );
         this.pulse(FLARE, vc, cam, 0.0, y, 0.2 * this.scale, 0.75F, range(age, 1.22F, 1.52F), 0.4F, -1);

         for (int i = 0; i < 4; i++) {
            this.pulse(
               GLINT,
               vc,
               cam,
               (i % 2 == 0 ? -1 : 1) * (0.75 + 0.2 * i) * this.scale,
               y - 0.5 * this.scale + i * 0.24 * this.scale,
               0.0,
               0.42F,
               range(age, 0.48F + i * 0.13F, 0.88F + i * 0.13F),
               i,
               -1
            );
         }
      }
   }

   private void plumes(VertexConsumer vc, Vec3d cam, float age) {
      double top = this.origin.y + this.scale * 1.5 + this.body.height * 0.7;

      for (KillFallenAngel.Plume p : this.plumes) {
         float t = (age - p.start) / p.life;
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            float s = age - p.start;
            double r = this.scale * p.speed * (1.0 - Math.exp(-2.4 * s)) / 2.4 * 1.9 + (p.dark ? 0.1 : 0.5 * this.scale);
            double y = p.dark ? this.floor + 0.12 + this.scale * (p.up * s * (1.0 - 0.18 * s) - 1.9 * s * s + 0.25) : top - 0.85 * this.scale * s * s;
            y = Math.max(this.floor + 0.05, y);
            double x = Math.cos(p.angle) * r;
            double z = Math.sin(p.angle) * r;
            float w = p.size * this.scale * (1.0F - t * t * t);
            this.place(
               (p.dark ? DARK : LIGHT)[p.kind], vc, cam, x, y, z, this.facing(cam, x, z), 0.3F * (float)Math.sin(s * 5.0F + p.angle), p.spin * s, w, w, -1
            );
         }
      }
   }

   private void broken() {
      this.shake(0.45F);
      Vec3d p = this.at(0.0, this.origin.y + this.lift(1.22F) + this.body.height + 0.34 * this.scale, 0.0);
      this.sparks(p, 22, 2.8, 1.4, 0.7F, Sprite.PIXEL_PLUS, 0.055F, -5720, -29070, -2084534);
   }

   private void impact() {
      this.shake(1.1F);
      Vec3d p = this.at(0.0, this.floor + 0.15, 0.0);
      this.sparks(p, 40, 5.2, 4.4, 0.95F, Sprite.PIXEL_STAR, 0.07F, -2084534, -29070, -8565832);

      for (int i = 0; i < 16; i++) {
         double a = (Math.PI * 2) * i / 16.0 + this.random.nextDouble() * 0.3;
         double v = 1.6 + this.random.nextDouble() * 1.6;
         Fx.spawn()
            .at(p.x + Math.cos(a) * 0.3, this.floor + 0.12, p.z + Math.sin(a) * 0.3)
            .vel(Math.cos(a) * v * this.scale, 0.35 + 0.5 * this.random.nextDouble(), Math.sin(a) * v * this.scale)
            .drag(0.87F)
            .sprite(i % 2 == 0 ? Sprite.PUFF : Sprite.SMOKE)
            .additive(false)
            .size(0.35F * this.scale, 0.95F * this.scale)
            .life(0.9F + 0.6F * this.random.nextFloat())
            .color(Colors.fade(i % 3 == 0 ? -12905168 : -14412493, 0.85F))
            .fade(0.04F, 0.75F)
            .spin(this.random.nextFloat() * 6.0F, this.random.nextFloat() - 0.5F);
      }
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.38F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.ender_dragon.flap"), 1.5F, vol * 0.55F);
         Sounds.playLoud("kill.shine", 1.05F, vol * 0.6F);
      });
      later.accept(0.02F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.activate"), 1.7F, vol * 0.45F));
      later.accept(1.22F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.glass.break"), 0.62F, vol * 1.0F);
         Sounds.play(Sounds.vanilla("entity.elder_guardian.curse"), 1.5F, vol * 0.28F);
         Sounds.play(Sounds.vanilla("particle.soul_escape"), 0.6F, vol * 0.9F);
      });
      later.accept(1.92F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.phantom.swoop"), 0.7F, vol * 1.0F));
      later.accept(2.14F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.generic.explode"), 0.72F, vol * 1.0F);
         Sounds.playLoud("hit.boom", 0.6F, vol * 0.8F);
         Sounds.play(Sounds.vanilla("entity.wither.break_block"), 0.7F, vol * 0.45F);
      });
   }

   @Environment(EnvType.CLIENT)
   private record Plume(double angle, float speed, float up, float start, float life, float size, float spin, int kind, boolean dark) {
   }
}
