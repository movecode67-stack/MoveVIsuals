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
final class KillHeavenGate extends KillTableau {
   static final float STEPS = 0.42F;
   static final float OPEN = 0.78F;
   static final float ENTER = 2.3F;
   static final float CLOSED = 2.72F;
   private static final float DURATION = 4.2F;
   private static final int LIGHT = -3132;
   private static final int GOLD = -10902;
   private static final int SKY = -4201217;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("heaven_gate");
   private static final BlockbenchEffectModel.Part PILLAR = MODEL.part("pillar");
   private static final BlockbenchEffectModel.Part ARCH = MODEL.part("arch");
   private static final BlockbenchEffectModel.Part DOOR = MODEL.part("door");
   private static final BlockbenchEffectModel.Part STEP = MODEL.part("step");
   private static final BlockbenchEffectModel.Part FLARE = MODEL.part("flare");
   private static final BlockbenchEffectModel.Part[] CLOUDS = new BlockbenchEffectModel.Part[]{
      MODEL.part("cloud0"), MODEL.part("cloud1"), MODEL.part("cloud2")
   };
   private static final int STAIRS = 8;
   private final KillHeavenGate.Cloud[] clouds = new KillHeavenGate.Cloud[17];
   private final double back;
   private final double base;
   private final float g = this.scale * 1.06F;
   private float glitter;

   KillHeavenGate(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(4.2F, kill, skin);
      this.back = -Math.max(1.55 * this.scale, this.body.limbs == null ? 0.0 : this.body.reach + 0.9 * this.scale);
      this.base = this.floor + 1.15 * this.scale;

      for (int i = 0; i < this.clouds.length; i++) {
         boolean front = i >= 10;
         double x = front ? (i - 13) * 0.46 * this.g : (i % 2 == 0 ? -1 : 1) * (0.55 + 0.3 * (i / 2)) * this.g;
         double y = front ? -0.3 * this.g - 0.05 * this.g * Math.abs(i - 13) : (-0.12 + 0.17 * (i / 2 % 3)) * this.g;
         double z = front ? (0.34 + 0.08 * (i % 2)) * this.g : (-0.2 - 0.1 * (i % 3)) * this.g;
         double a = this.random.nextDouble() * (Math.PI * 2);
         this.clouds[i] = new KillHeavenGate.Cloud(
            x,
            y,
            z,
            front ? 1 + i % 2 : i % 3,
            (0.62F + 0.24F * this.random.nextFloat()) * (front ? 0.88F : 1.0F),
            Math.signum(x + 0.001) * (1.6 + this.random.nextDouble()) * this.g,
            Math.sin(a) * 0.8 * this.g,
            0.02F * i,
            this.random.nextFloat() * 6.0F
         );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 0.78F)) {
         this.shake(0.25F);
      }

      if (this.once(1, age, 2.3F)) {
         this.entered();
      }

      if (this.once(2, age, 2.72F)) {
         this.closed();
      }

      float leave = Easing.inOutCubic(range(age, 3.05F, 4.1F));
      double up = this.base + 0.7 * this.scale * leave;
      float build = Easing.outCubic(range(age, 0.22F, 0.66F));
      float open = Easing.inOutCubic(range(age, 0.78F, 1.3299999F)) * (1.0F - Easing.inOutCubic(range(age, 2.3999999F, 2.72F)));
      this.clouds(models, cam, age, up, leave);
      this.steps(c, models, cam, age);
      this.gate(c, models, cam, age, up, build, open, leave);
      if (age < 2.36F) {
         this.victim(c, age);
      }

      this.pulse(FLARE, models, cam, 0.0, up + 1.45 * this.g, this.back + 0.35 * this.g, 1.6F, range(age, 2.67F, 3.14F), age * 0.6F, -1);
   }

   private void clouds(VertexConsumer vc, Vec3d cam, float age, double up, float leave) {
      for (KillHeavenGate.Cloud k : this.clouds) {
         float in = Easing.outCubic(range(age, k.at, k.at + 0.55F));
         if (!(in <= 0.0F)) {
            float w = k.size * this.g * (0.35F + 0.65F * in) * (1.0F - Easing.smooth(range(leave, 0.25F, 1.0F)));
            double x = k.x + k.fromX * (1.0F - in) + Math.signum(k.x) * leave * 0.9 * this.g;
            double z = this.back + k.z + k.fromZ * (1.0F - in);
            double y = up - 0.42 * this.g + k.y + 0.035 * this.g * Math.sin(age * 1.9 + k.bob);
            this.place(CLOUDS[k.kind], vc, cam, x, y, z, this.facing(cam, x, z) * 0.6F, 0.0F, 0.0F, w, w, -1);
         }
      }
   }

   private void steps(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      for (int i = 0; i < 8; i++) {
         float t = i / 7.0F;
         float in = Easing.outBack(range(age, 0.42F + i * 0.055F, 0.65999997F + i * 0.055F));
         float out = Easing.smooth(range(age, 1.9499999F + i * 0.05F, 2.3F + i * 0.05F));
         float w = this.scale * 0.62F * in * (1.0F - out);
         if (!(w < 0.02F)) {
            double z = -0.3 * this.scale + (this.back + 0.55 * this.g + 0.3 * this.scale) * t;
            double y = this.floor + 0.16 * this.scale + (this.base - this.floor - 0.2 * this.scale) * t;
            this.place(STEP, vc, cam, 0.0, y, z, 0.0F, 0.0F, 0.0F, w * 1.5F, w, -1);
            Vec3d p = this.at(0.0, y, z);
            c.flat(Sprite.GLOW, p.x, p.y + 0.02, p.z, w * 1.3F, 0.0F, Colors.fade(-10902, 0.35F * in * (1.0F - out)));
         }
      }
   }

   private void gate(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age, double foot, float build, float open, float leave) {
      if (!(build <= 0.0F)) {
         double up = foot;
         float gone = Easing.smooth(range(leave, 0.3F, 1.0F));
         float w = this.g * (0.6F + 0.4F * build) * (1.0F - gone);
         float h = this.g * build * (1.0F - gone);
         up += 1.3 * this.g * gone;
         int tint = Colors.lerp(-1, -5712, Math.max(1.0F - build, leave));
         double z = this.back;
         float px = w / 16.0F;
         float py = h / 16.0F;
         if (h > 0.03F) {
            for (int s = -1; s <= 1; s += 2) {
               this.place(PILLAR, vc, cam, s * 14 * px, up, z, 0.0F, 0.0F, 0.0F, w, h * 0.835F, tint);
            }

            this.place(ARCH, vc, cam, 0.0, up + 27.0F * py, z, 0.0F, 0.0F, 0.0F, w, h, tint);

            for (int s = -1; s <= 1; s += 2) {
               this.place(DOOR, vc, cam, s * -12 * px, up + 0.2 * py, z, s * -open * 1.85F, 0.0F, 0.0F, s * w, h, tint);
            }
         }

         float light = build * (0.3F + 0.7F * open) * (1.0F - leave);
         if (light > 0.02F) {
            Vec3d mid = this.at(0.0, up + 20.0F * py, z - 0.1 * this.g);
            int hot = Colors.fade(-1, light * 0.85F);
            int rim = Colors.fade(-10902, light * 0.55F);
            Vec3d from = null;

            for (int i = 0; i <= 22; i++) {
               double x;
               double y;
               if (i <= 3) {
                  x = 11.6;
                  y = 9.0 * i;
               } else if (i >= 19) {
                  x = -11.6;
                  y = 9.0 * (22 - i);
               } else {
                  double a = Math.PI * (i - 3) / 16.0;
                  x = Math.cos(a) * 11.6;
                  y = 27.0 + Math.sin(a) * 11.6;
               }

               Vec3d p = this.at(x * px, up + y * py, z - 0.1 * this.g);
               if (from != null) {
                  c.glowQuad(mid, from, p, mid, hot, rim, rim, hot);
               }

               from = p;
            }

            Vec3d a = this.at(-11.6 * px, up, z - 0.1 * this.g);
            Vec3d b = this.at(11.6 * px, up, z - 0.1 * this.g);
            c.glowQuad(mid, a, b, mid, hot, rim, rim, hot);
            c.sprite(Sprite.GLOW, mid.x, mid.y, mid.z, this.g * (1.3F + 1.3F * open), 0.0F, Colors.fade(-10902, light * 0.5F));
         }

         if (open > 0.02F) {
            Vec3d heart = this.at(0.0, up + 22.0F * py, z);

            for (int i = 0; i < 11; i++) {
               double a = (i - 5) * 0.3 + 0.05 * Math.sin(age * 1.7 + i * 1.9);
               double l = this.g * (2.5 + 0.5 * Math.sin(i * 2.7 + age));
               Vec3d end = this.at(Math.sin(a) * l, heart.y - 0.35 * l + 0.5 * l * Math.cos(i * 2.1) * 0.5, z + Math.cos(a) * l * 0.95);
               c.ribbon(heart, end, 0.04F * this.g, 0.3F * this.g, Colors.fade(-3132, 0.34F * open), Colors.fade(i % 3 == 0 ? -4201217 : -10902, 0.0F));
            }

            this.glitter = this.glitter + c.dt * 40.0F * open;

            while (this.glitter > 1.0F) {
               this.glitter--;
               Vec3d p = this.at((this.random.nextDouble() - 0.5) * 1.3 * this.g, up + this.random.nextDouble() * 2.2 * this.g, z + 0.1);
               Vec3d v = this.forward
                  .multiply(0.5 + 1.1 * this.random.nextDouble())
                  .add(this.right.multiply((this.random.nextDouble() - 0.5) * 0.7))
                  .add(0.0, -0.25, 0.0);
               Fx.spawn()
                  .at(p.x, p.y, p.z)
                  .vel(v.x, v.y, v.z)
                  .drag(0.97F)
                  .sprite(this.random.nextInt(3) == 0 ? Sprite.GLINT : Sprite.SQUARE)
                  .size(0.045F * this.scale, 0.0F)
                  .life(0.9F + 0.6F * this.random.nextFloat())
                  .color(this.random.nextInt(4) == 0 ? -4201217 : -3132)
                  .flicker(0.5F);
            }
         }

         if (leave > 0.0F && leave < 0.95F && c.dt > 0.0F) {
            for (int i = 0; i < 3; i++) {
               if (!(this.random.nextFloat() > c.dt * 60.0F)) {
                  double a = this.random.nextDouble() * Math.PI;
                  boolean arch = this.random.nextBoolean();
                  Vec3d p = arch
                     ? this.at(Math.cos(a) * 14.0 * px, up + (27.0 + Math.sin(a) * 14.0) * py, z)
                     : this.at((this.random.nextBoolean() ? 14 : -14) * px, up + 27.0 * this.random.nextDouble() * py, z);
                  Fx.spawn()
                     .at(p.x, p.y, p.z)
                     .vel((this.random.nextDouble() - 0.5) * 0.5, 0.5 + this.random.nextDouble() * 0.9, (this.random.nextDouble() - 0.5) * 0.5)
                     .drag(0.97F)
                     .sprite(i == 0 ? Sprite.GLINT : Sprite.SQUARE)
                     .size(0.07F * this.scale, 0.0F)
                     .life(0.7F + 0.5F * this.random.nextFloat())
                     .color(i == 1 ? -1 : -10902)
                     .flicker(0.4F);
               }
            }
         }
      }
   }

   private void victim(Shapes.Ctx c, float age) {
      float wake = Easing.smooth(range(age, 0.3F, 0.95F));
      float go = Easing.inOutCubic(range(age, 0.95F, 2.3F));
      double z = (this.back + 0.15 * this.g) * go;
      double y = this.origin.y
         + 0.2 * this.scale * wake
         + (this.base + 0.3 * this.scale - this.floor) * Easing.smooth(go)
         + 0.04 * this.scale * Math.sin(age * 4.0F) * wake;
      float keep = 1.0F - 0.45F * go - 0.5F * Easing.smooth(range(age, 2.08F, 2.36F));
      float light = Easing.smooth(range(go, 0.35F, 1.0F));
      float look = this.turn + (float) Math.PI;
      look = (float)Math.IEEEremainder(look, Math.PI * 2);
      Vec3d p = this.at(0.0, y, z);
      this.victim
         .draw(
            c,
            p,
            keep,
            look * Easing.smooth(range(age, 0.45F, 1.05F)),
            -0.13F * wake,
            0.05F * (float)Math.sin(age * 2.3),
            wake * 0.75F,
            -1.0E9,
            1.0F - 0.65F * light * light,
            Colors.lerp(-1, -3640, wake * 0.6F)
         );
      double middle = y + this.body.height * 0.5 * keep;
      c.sprite(Sprite.GLOW, p.x, middle, p.z, this.scale * (0.9F + 0.8F * light), 0.0F, Colors.fade(-3132, 0.22F * wake + 0.5F * light));
   }

   private void entered() {
      Vec3d p = this.at(0.0, this.base + 1.1 * this.g, this.back + 0.1);
      this.sparks(p, 26, 2.2, 1.5, 0.9F, Sprite.GLINT, 0.09F, -3132, -10902, -4201217);
   }

   private void closed() {
      this.shake(0.55F);
      Vec3d p = this.at(0.0, this.base + 1.45 * this.g, this.back + 0.3 * this.g);
      Shapes.add(new Shapes.Ring(p, this.forward, 0.25F * this.g, 2.3F * this.g, 0.05F * this.g, 0.6F, -10902));
      this.sparks(p, 32, 3.0, 2.2, 1.0F, Sprite.PIXEL_PLUS, 0.06F, -10902, -1, -3132);
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.05F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.activate"), 1.5F, vol * 0.7F));
      later.accept(0.42F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.0F, vol * 0.8F));
      later.accept(0.62F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.25F, vol * 0.8F));
      later.accept(0.78F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.iron_door.open"), 0.6F, vol * 0.8F);
         Sounds.play(Sounds.vanilla("block.bell.resonate"), 1.2F, vol * 0.8F);
      });
      later.accept(1.25F, (Runnable)() -> Sounds.playLoud("kill.ascend", 1.0F, vol * 0.75F));
      later.accept(2.3F, (Runnable)() -> Sounds.playLoud("kill.shine", 0.95F, vol * 0.6F));
      later.accept(2.72F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.iron_door.close"), 0.6F, vol * 0.9F);
         Sounds.play(Sounds.vanilla("block.bell.use"), 0.8F, vol * 0.8F);
      });
      later.accept(3.3F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.resonate"), 1.3F, vol * 0.7F));
   }

   @Environment(EnvType.CLIENT)
   private record Cloud(double x, double y, double z, int kind, float size, double fromX, double fromZ, float at, float bob) {
   }
}
