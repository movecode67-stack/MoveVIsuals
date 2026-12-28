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
final class KillConstellation extends KillTableau {
   static final float NIGHT = 0.22F;
   static final float STREAM = 0.98F;
   static final float LINES = 1.62F;
   static final float COMET = 2.42F;
   static final float FADE = 3.05F;
   private static final float DURATION = 4.0F;
   private static final int BLUE = -6503681;
   private static final int PALE = -1379585;
   private static final int GOLD = -7526;
   private static final int[] SKY = new int[]{-15855565, -14934187, -13420916, -10859600};
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("constellation");
   private static final BlockbenchEffectModel.Part MAP = MODEL.part("map");
   private static final BlockbenchEffectModel.Part[] STARS = new BlockbenchEffectModel.Part[]{MODEL.part("star0"), MODEL.part("star1"), MODEL.part("star2")};
   private final KillConstellation.Figure figure = KillConstellation.Figure.values()[this.random.nextInt(KillConstellation.Figure.values().length)];
   private final Vec3d[] stars = new Vec3d[this.figure.at.length / 2];
   private final byte[] goal;
   private final float[] noise;
   private float dust;

   KillConstellation(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(4.0F, kill, skin);
      double middle = this.floor + Math.max(2.3 * this.scale, this.body.height + 1.1 * this.scale);

      for (int i = 0; i < this.stars.length; i++) {
         this.stars[i] = this.at(
            this.figure.at[i * 2] * 1.35 * this.scale,
            middle + this.figure.at[i * 2 + 1] * 0.95 * this.scale,
            (this.random.nextDouble() - 0.5) * 0.25 * this.scale - 0.1 * this.scale
         );
      }

      this.goal = new byte[this.body.count];
      this.noise = new float[this.body.count];

      for (int i = 0; i < this.body.count; i++) {
         this.goal[i] = (byte)this.random.nextInt(this.stars.length);
         this.noise[i] = this.random.nextFloat();
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 0.98F)) {
         this.shake(0.3F);
      }

      if (this.once(1, age, 1.62F)) {
         this.shake(0.25F);
      }

      this.map(c, models, cam, age);
      if (age < 0.22F) {
         this.victim.draw(c, this.origin, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, -1.0E9, 1.0F, -1);
      } else if (age < 1.9300001F) {
         this.night(c, age);
      }

      this.figure(c, models, cam, age);
      if (age > 2.42F) {
         this.comet(c, age);
      }
   }

   private void map(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float open = Easing.outBack(range(age, 0.02F, 0.46F)) * (1.0F - Easing.inOutCubic(range(age, 3.3F, 3.85F)));
      if (!(open <= 0.02F)) {
         float w = this.scale * 1.12F * open;
         this.place(MAP, vc, cam, 0.0, this.floor, 0.0, age * 0.35F + (1.0F - open) * 2.0F, 0.0F, 0.0F, w, 1.0F, -1);
         double r = w * 1.25;
         ring(c, this.origin, this.floor + 0.02, r, 0.022F * this.scale, Colors.fade(-7526, 0.75F * open));
         c.flat(Sprite.GLOW, this.origin.x, this.floor + 0.05, this.origin.z, (float)r * 1.5F, 0.0F, Colors.fade(-10720280, 0.35F * open));
         this.dust = this.dust + c.dt * 26.0F * open;

         while (this.dust > 1.0F) {
            this.dust--;
            double a = this.random.nextDouble() * (Math.PI * 2);
            double q = r * Math.sqrt(this.random.nextDouble());
            Fx.spawn()
               .at(this.origin.x + Math.cos(a) * q, this.floor + 0.05, this.origin.z + Math.sin(a) * q)
               .vel(0.0, 0.4 + this.random.nextDouble() * 0.9, 0.0)
               .drag(0.985F)
               .sprite(this.random.nextInt(3) == 0 ? Sprite.GLINT : Sprite.SQUARE)
               .size(0.045F * this.scale, 0.0F)
               .life(0.9F + 0.7F * this.random.nextFloat())
               .color(this.random.nextInt(4) == 0 ? -7526 : -6503681)
               .flicker(0.7F);
         }
      }
   }

   private void night(Shapes.Ctx c, float age) {
      float wave = range(age, 0.22F, 0.86F) * 1.25F;
      float half = this.body.pixel * 0.5F;
      double lift = 0.12 * this.scale * Easing.smooth(range(age, 0.22F, 0.98F));

      for (int i = 0; i < this.body.count; i++) {
         float n = this.noise[i];
         float dark = Easing.clamp01((wave - this.body.hy[i] - n * 0.08F) / 0.14F);
         int color = this.body.color[i];
         if (dark > 0.0F) {
            float band = 0.5F + 0.5F * (float)Math.sin(this.body.lu[i] * 5.1 + this.body.lr[i] * 7.3 + this.body.lf[i] * 6.1);
            int sky = Colors.lerp(SKY[(int)(band * 2.99F)], SKY[(int)(band * 2.99F) + 1], n);
            if (n > 0.955F) {
               sky = Colors.lerp(sky, n > 0.985F ? -7526 : -1, 0.55F + 0.45F * (float)Math.sin(age * 9.0F + n * 900.0F));
            }

            color = Colors.lerp(color, sky, dark);
            if (dark < 1.0F) {
               color = Colors.lerp(color, -6503681, 0.7F * (float)Math.sin(Math.PI * dark));
            }
         }

         float t = range(age, 0.98F + (1.0F - this.body.hy[i]) * 0.26F + n * 0.12F, 1.48F + (1.0F - this.body.hy[i]) * 0.26F + n * 0.12F);
         if (!(t >= 1.0F)) {
            double x = this.body.x[i];
            double y = this.body.y[i] + lift;
            double z = this.body.z[i];
            if (t > 0.0F) {
               Vec3d s = this.stars[this.goal[i]];
               double e = t * t * (3.0F - 2.0F * t);
               double a = (1.0 - e) * t * 5.0 + n * 0.8;
               double side = Math.sin(Math.PI * t) * 0.42 * this.scale;
               x += (s.x - x) * e + Math.cos(a + i) * side;
               y += (s.y - y) * Math.pow(e, 1.25);
               z += (s.z - z) * e + Math.sin(a + i) * side;
               color = Colors.lerp(color, n > 0.7F ? -7526 : -1379585, t);
            }

            c.cube(x, y, z, half * (1.0F - 0.72F * t), this.body.yaw + t * 4.0F, t * 3.0F, color);
         }
      }
   }

   private float bright(int star, float age) {
      float in = Easing.outBack(range(age, 1.4F + star * 0.05F, 1.7F + star * 0.05F));
      return in * (1.0F - Easing.smooth(range(age, 3.05F + star * 0.045F, 3.4299998F + star * 0.045F)));
   }

   private Vec3d star(int i, float age) {
      return this.stars[i].add(0.0, 0.05 * this.scale * Math.sin(age * 2.0F + i) + 0.35 * this.scale * Easing.smooth(range(age, 3.05F, 4.0F)), 0.0);
   }

   private void figure(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      if (!(age < 1.28F)) {
         float on = during(age, 1.33F, 3.8F, 0.5F, 0.6F);
         Vec3d heart = Vec3d.ZERO;

         for (Vec3d s : this.stars) {
            heart = heart.add(s.multiply(1.0 / this.stars.length));
         }

         Vec3d away = heart.subtract(cam).normalize().multiply(0.45 * this.scale);
         c.solid(
            Sprite.GLOW,
            heart.x + away.x,
            heart.y + away.y,
            heart.z + away.z,
            2.5F * this.scale * on,
            0.0F,
            Colors.fade(-16052948, 0.85F * on)
         );
         int[] lines = this.figure.lines;
         int n = lines.length / 2;

         for (int k = 0; k < n; k++) {
            float t = Easing.smooth(range(age, 1.62F + k * 0.07F, 1.78F + k * 0.07F));
            if (!(t <= 0.0F)) {
               float fade = Math.min(this.bright(lines[k * 2], age), this.bright(lines[k * 2 + 1], age));
               if (!(fade <= 0.02F)) {
                  Vec3d a = this.star(lines[k * 2], age);
                  Vec3d b = a.lerp(this.star(lines[k * 2 + 1], age), t);
                  c.ribbon(a, b, 0.055F * this.scale, 0.055F * this.scale, Colors.fade(-9465089, 0.45F * fade), Colors.fade(-9465089, 0.45F * fade));
                  c.ribbon(a, b, 0.017F * this.scale, 0.017F * this.scale, Colors.fade(-1379585, fade), Colors.fade(-1379585, fade));
                  if (t < 1.0F) {
                     c.sprite(Sprite.STAR, b.x, b.y, b.z, 0.28F * this.scale, age * 8.0F, -1379585);
                  }
               }
            }
         }

         for (int i = 0; i < this.stars.length; i++) {
            float b = this.bright(i, age);
            if (!(b <= 0.02F)) {
               Vec3d p = this.star(i, age);
               boolean chief = i % 4 == 1;
               float twinkle = 1.0F + 0.16F * (float)Math.sin(age * 8.0F + i * 2.1);
               float w = this.scale * (chief ? 0.42F : (i % 2 == 0 ? 0.38F : 0.5F)) * b * twinkle;
               double dx = p.x - this.origin.x;
               double dz = p.z - this.origin.z;
               double x = -(dx * this.right.x + dz * this.right.z);
               double z = dx * this.forward.x + dz * this.forward.z;
               this.place(
                  STARS[chief ? 1 : (i % 2 == 0 ? 0 : 2)],
                  vc,
                  cam,
                  x,
                  p.y,
                  z,
                  this.facing(cam, x, z),
                  0.0F,
                  0.12F * (float)Math.sin(age * 2.0F + i),
                  w,
                  w,
                  -1
               );
               c.sprite(Sprite.GLOW, p.x, p.y, p.z, this.scale * 0.62F * b, 0.0F, Colors.fade(chief ? -7526 : -6503681, 0.6F * b));
            }
         }
      }
   }

   private void comet(Shapes.Ctx c, float age) {
      float t = range(age, 2.42F, 2.97F);
      if (!(t >= 1.0F)) {
         double top = this.floor + Math.max(2.3 * this.scale, this.body.height + 1.1 * this.scale) + 1.2 * this.scale;
         Vec3d from = this.at(-2.6 * this.scale, top + 0.7 * this.scale, -0.3 * this.scale);
         Vec3d to = this.at(2.7 * this.scale, top - 0.9 * this.scale, -0.3 * this.scale);
         Vec3d head = from.lerp(to, t);
         Vec3d tail = from.lerp(to, Math.max(0.0, t - 0.3));
         float a = (float)Math.sin(Math.PI * t);
         c.ribbon(tail, head, 0.01F, 0.09F * this.scale, Colors.fade(-9465089, 0.0F), Colors.fade(-6503681, 0.6F * a));
         c.ribbon(tail.lerp(head, 0.35), head, 0.004F, 0.03F * this.scale, Colors.fade(-1379585, 0.0F), Colors.fade(-1379585, a));
         c.sprite(Sprite.STAR, head.x, head.y, head.z, 0.5F * this.scale * a, age * 6.0F, -1379585);
         if (c.dt > 0.0F) {
            for (int i = 0; i < 2; i++) {
               Fx.spawn()
                  .at(head.x, head.y, head.z)
                  .vel((this.random.nextDouble() - 0.5) * 0.8, -0.4 * this.random.nextDouble(), (this.random.nextDouble() - 0.5) * 0.8)
                  .drag(0.95F)
                  .sprite(Sprite.GLINT)
                  .size(0.09F * this.scale, 0.0F)
                  .life(0.5F + 0.4F * this.random.nextFloat())
                  .color(i == 0 ? -7526 : -6503681)
                  .flicker(0.5F);
            }
         }
      }
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.03F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.beacon.power_select"), 1.6F, vol * 0.5F));
      later.accept(0.22F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.resonate"), 0.8F, vol * 1.0F));
      later.accept(0.98F, (Runnable)() -> Sounds.playLoud("kill.magic", 0.95F, vol * 0.7F));
      later.accept(1.62F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.0F, vol * 0.9F));
      later.accept(1.73F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.26F, vol * 0.9F));
      later.accept(1.84F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.5F, vol * 0.9F));
      later.accept(1.95F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.68F, vol * 0.9F));
      later.accept(2.06F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 2.0F, vol * 0.9F));
      later.accept(2.42F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.firework_rocket.launch"), 1.8F, vol * 0.3F));
      later.accept(3.05F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.firework_rocket.twinkle"), 1.4F, vol * 0.5F));
   }

   @Environment(EnvType.CLIENT)
   private enum Figure {
      PLOUGH(
         new float[]{-1.0F, 0.35F, -0.62F, 0.48F, -0.3F, 0.3F, 0.02F, 0.16F, 0.1F, -0.25F, 0.68F, -0.3F, 0.78F, 0.18F},
         0,
         1,
         1,
         2,
         2,
         3,
         3,
         4,
         4,
         5,
         5,
         6,
         6,
         3
      ),
      ORION(
         new float[]{-0.42F, 0.55F, 0.36F, 0.5F, -0.15F, -0.02F, 0.0F, 0.04F, 0.15F, 0.1F, -0.32F, -0.66F, 0.42F, -0.58F, 0.0F, 0.86F},
         0,
         2,
         2,
         3,
         3,
         4,
         4,
         1,
         2,
         5,
         4,
         6,
         0,
         7,
         7,
         1
      ),
      SWAN(
         new float[]{0.0F, 0.9F, 0.0F, 0.32F, 0.0F, -0.2F, 0.0F, -0.9F, -0.5F, 0.14F, -0.95F, -0.12F, 0.5F, 0.14F, 0.95F, -0.12F},
         0,
         1,
         1,
         2,
         2,
         3,
         1,
         4,
         4,
         5,
         1,
         6,
         6,
         7
      ),
      LION(
         new float[]{0.7F, -0.25F, 0.68F, 0.12F, 0.42F, 0.3F, 0.5F, 0.62F, 0.8F, 0.72F, -0.45F, 0.25F, -0.92F, -0.12F, -0.42F, -0.2F},
         0,
         1,
         1,
         2,
         2,
         3,
         3,
         4,
         2,
         5,
         5,
         6,
         6,
         7,
         7,
         5,
         7,
         0
      ),
      SCORPION(
         new float[]{
            0.78F, 0.68F, 0.84F, 0.35F, 0.72F, 0.04F, 0.4F, 0.2F, 0.15F, 0.02F, 0.0F, -0.35F, -0.1F, -0.68F, -0.45F, -0.84F, -0.75F, -0.64F, -0.7F, -0.38F
         },
         0,
         1,
         1,
         2,
         1,
         3,
         3,
         4,
         4,
         5,
         5,
         6,
         6,
         7,
         7,
         8,
         8,
         9
      );

      final float[] at;
      final int[] lines;

      Figure(float[] at, int... lines) {
         this.at = at;
         this.lines = lines;
      }
   }
}
