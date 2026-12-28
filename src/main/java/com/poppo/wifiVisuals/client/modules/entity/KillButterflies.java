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
final class KillButterflies extends KillTableau {
   static final float PEEL = 0.28F;
   static final float PEELED = 1.32F;
   static final float GATHER = 1.62F;
   static final float BEAT = 2.28F;
   static final float PART = 3.08F;
   private static final float DURATION = 4.2F;
   private static final int[] GLOW = new int[]{-10696961, -3109633, -25914, -13476};
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("butterflies");
   private static final BlockbenchEffectModel.Part[] WINGS = new BlockbenchEffectModel.Part[]{
      MODEL.part("wing0"), MODEL.part("wing1"), MODEL.part("wing2"), MODEL.part("wing3")
   };
   private static final BlockbenchEffectModel.Part[] FLOWERS = new BlockbenchEffectModel.Part[]{
      MODEL.part("flower0"), MODEL.part("flower1"), MODEL.part("flower2"), MODEL.part("flower3"), MODEL.part("grass"), MODEL.part("grass")
   };
   private static final BlockbenchEffectModel.Part BODY = MODEL.part("body");
   private final KillButterflies.Butterfly[] all = new KillButterflies.Butterfly[96];
   private final KillButterflies.Flower[] flowers = new KillButterflies.Flower[34];
   private float dust;

   KillButterflies(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(4.2F, kill, skin);

      for (int i = 0; i < this.all.length; i++) {
         KillButterflies.Butterfly b = this.all[i] = new KillButterflies.Butterfly();
         int cube = this.body.count == 0 ? 0 : this.random.nextInt(this.body.count);
         b.from = this.body.count == 0 ? this.origin : new Vec3d(this.body.x[cube], this.body.y[cube], this.body.z[cube]);
         float high = this.body.count == 0 ? 0.0F : this.body.hy[cube];
         b.start = 0.28F + 1.0400001F * high + 0.05F * this.random.nextFloat();
         b.phase = this.random.nextFloat() * 6.28F;
         b.speed = 15.0F + 6.0F * this.random.nextFloat();
         b.size = 0.21F + 0.1F * this.random.nextFloat();
         b.circle = (0.62F + 1.0F * this.random.nextFloat()) * this.scale;
         b.climb = (0.25F + 0.75F * this.random.nextFloat()) * this.scale;
         b.angle = Math.atan2(b.from.z - this.origin.z, b.from.x - this.origin.x) + (this.random.nextDouble() - 0.5) * 0.8;
         b.turnRate = 2.1F + 1.1F * this.random.nextFloat();
         double u = this.random.nextDouble() * (Math.PI * 2);
         b.ox = Math.cos(u) * (0.8 + this.random.nextDouble());
         b.oy = 0.3 + 1.1 * this.random.nextDouble();
         b.oz = Math.sin(u) * (0.8 + this.random.nextDouble());
         place(b, i);
      }

      for (int i = 0; i < this.flowers.length; i++) {
         double r = (0.25 + 1.25 * Math.sqrt(this.random.nextDouble())) * this.scale;
         double a = i * 2.399963 + this.random.nextDouble() * 0.4;
         this.flowers[i] = new KillButterflies.Flower(
            Math.cos(a) * r,
            Math.sin(a) * r,
            i % FLOWERS.length,
            (0.42F + 0.26F * this.random.nextFloat()) * this.scale,
            0.1F + 0.3F * (float)(r / this.scale),
            this.random.nextFloat() * 6.28F
         );
      }
   }

   private static void place(KillButterflies.Butterfly b, int i) {
      b.side = i % 2 == 0 ? 1 : -1;
      int j = i / 2;
      double x;
      double y;
      if (j < 18) {
         double a = (Math.PI * 2) * j / 18.0;
         x = 0.86 + 0.82 * Math.cos(a) * Math.cos(0.55) - 0.44 * Math.sin(a) * Math.sin(0.55);
         y = 0.52 + 0.82 * Math.cos(a) * Math.sin(0.55) + 0.44 * Math.sin(a) * Math.cos(0.55);
         b.kind = 0;
      } else if (j < 30) {
         double a = (Math.PI * 2) * (j - 18) / 12.0;
         x = 0.58 + 0.52 * Math.cos(a) * Math.cos(-0.75) - 0.33 * Math.sin(a) * Math.sin(-0.75);
         y = -0.5 + 0.52 * Math.cos(a) * Math.sin(-0.75) + 0.33 * Math.sin(a) * Math.cos(-0.75);
         b.kind = 1;
      } else if (j < 41) {
         int k = j - 30;
         x = k < 7 ? 0.42 + 0.14 * k : 0.4 + 0.14 * (k - 7);
         y = k < 7 ? 0.28 + 0.085 * k : -0.34 - 0.11 * (k - 7);
         b.kind = 2;
      } else if (j < 46) {
         x = 0.0;
         y = 0.4 - 0.16 * (j - 41) + i % 2 * 0.08;
         b.side = 0;
         b.kind = 3;
      } else {
         x = 0.16 + 0.14 * (j - 46);
         y = 0.72 + 0.2 * (j - 46);
         b.kind = 3;
      }

      b.gx = (float)x;
      b.gy = (float)y;
   }

   private double middle(float age) {
      return this.floor
         + this.scale * (1.75 + 0.22 * Easing.smooth(range(age, 1.62F, 2.28F)) + 0.9 * Math.pow(range(age, 2.28F, 4.2F), 1.5))
         + 0.05 * this.scale * Math.sin(age * 5.0F);
   }

   private static float fold(float age) {
      float on = Easing.smooth(range(age, 1.87F, 2.28F));
      return on * (0.26F + 0.62F * Math.max(0.0F, (float)Math.sin((age - 2.28F) * 7.9F)));
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 2.28F)) {
         this.gathered();
      }

      if (this.once(1, age, 3.08F)) {
         this.parted();
      }

      float on = during(age, 0.05F, 3.75F, 0.5F, 0.6F);
      c.flat(Sprite.GLOW, this.origin.x, this.floor + 0.03, this.origin.z, 2.4F * this.scale * on, 0.0F, Colors.fade(-4610305, 0.3F * on));

      for (KillButterflies.Flower f : this.flowers) {
         float grow = Easing.outBack(range(age, f.at, f.at + 0.34F)) * (1.0F - Easing.smooth(range(age, 3.35F + 0.2F * (f.turn % 1.0F), 4.1F)));
         if (grow > 0.02F) {
            this.place(
               FLOWERS[f.kind],
               models,
               cam,
               f.x,
               this.floor - 0.02,
               f.z,
               f.turn,
               0.0F,
               0.07F * (float)Math.sin(age * 3.0F + f.turn),
               f.size * grow,
               f.size * grow,
               -1
            );
         }
      }

      if (age < 1.37F) {
         float up = Easing.smooth(range(age, 0.0F, 0.5F));
         double lift = 0.16 * this.scale * up;
         double level = this.origin.y + lift + this.body.height * 1.04 * range(age, 0.28F, 1.32F);
         this.victim
            .draw(
               c,
               this.origin.add(0.0, lift, 0.0),
               1.0F,
               this.turn * up * 0.6F,
               -0.14F * up,
               0.03F * (float)Math.sin(age * 6.0F),
               up * 0.8F,
               age < 0.28F ? -1.0E9 : level,
               1.0F,
               Colors.lerp(-1, -1450753, up * 0.7F)
            );
         if (age > 0.28F) {
            double r = this.body.limbs == null ? 0.36 : Math.max(0.3, this.body.reach * 0.7);
            ring(c, this.origin, level, r * 1.15, 0.022F * this.scale, -855638017);
            c.sprite(Sprite.GLOW, this.origin.x, level, this.origin.z, (float)r * 2.6F, 0.0F, 1724626175);
         }
      }

      for (KillButterflies.Butterfly b : this.all) {
         if (age > b.start) {
            this.butterfly(c, models, cam, b, age);
         }
      }
   }

   private Vec3d where(KillButterflies.Butterfly b, float age) {
      float s = age - b.start;
      float out = Easing.outCubic(Math.min(1.0F, s / 0.9F));
      double a = b.angle + b.turnRate * s;
      double r0 = Math.hypot(b.from.x - this.origin.x, b.from.z - this.origin.z);
      double r = r0 + (b.circle - r0) * out;
      double y = b.from.y + b.climb * Math.min(1.4, s) * 0.8 + 0.12 * this.scale * Math.sin(s * 5.3 + b.phase);
      Vec3d fly = new Vec3d(
         this.origin.x + Math.cos(a) * r, Math.min(y, this.floor + 3.1 * this.scale), this.origin.z + Math.sin(a) * r
      );
      float late = b.phase % 1.0F * 0.16F;
      float join = Easing.inOutCubic(range(age, 1.62F + late, 2.2F + late * 0.4F));
      if (join <= 0.0F) {
         return fly;
      }

      double fold = fold(age);
      double gx = b.gx * this.scale * Math.cos(fold);
      double gz = b.gx * this.scale * Math.sin(fold);
      Vec3d great = this.at(b.side * gx, this.middle(age) + b.gy * this.scale, gz - 0.2 * this.scale);
      Vec3d p = fly.lerp(great, join);
      float gone = range(age, 3.08F, 4.2F);
      if (gone > 0.0F) {
         double e = 1.0 - Math.pow(1.0F - gone, 2.2);
         p = p.add(
            b.ox * e * 1.9 * this.scale + 0.16 * Math.sin(age * 6.0F + b.phase),
            b.oy * e * 1.7 * this.scale,
            b.oz * e * 1.9 * this.scale + 0.16 * Math.cos(age * 6.0F + b.phase)
         );
      }

      return p;
   }

   private void butterfly(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, KillButterflies.Butterfly b, float age) {
      Vec3d p = this.where(b, age);
      Vec3d next = this.where(b, age + 0.04F);
      float join = Easing.smooth(range(age, 1.72F, 2.28F)) * (1.0F - Easing.smooth(range(age, 3.08F, 3.33F)));
      float grow = Easing.outBack(range(age, b.start, b.start + 0.22F)) * (1.0F - Easing.smooth(range(age, 3.6499999F - b.phase % 1.0F * 0.25F, 4.18F)));
      if (!(grow <= 0.02F)) {
         float heading = (float)Math.atan2(next.x - p.x, next.z - p.z) - this.yaw;
         heading = (float)Math.IEEEremainder(heading, Math.PI * 2) * (1.0F - join) + join * -b.side * fold(age);
         float pitch = -0.95F * (1.0F - join) - 0.12F;
         float bank = 0.3F * (float)Math.sin(age * 3.0F + b.phase) * (1.0F - join);
         float flap = 0.18F + (1.05F - 0.45F * join) * (0.5F + 0.5F * (float)Math.sin(age * b.speed + b.phase));
         float w = b.size * this.scale * grow;
         double dx = p.x - this.origin.x;
         double dz = p.z - this.origin.z;
         double x = -(dx * this.right.x + dz * this.right.z);
         double z = dx * this.forward.x + dz * this.forward.z;
         this.place(WINGS[b.kind], vc, cam, x, p.y, z, heading - flap, pitch, bank, w, w, -1);
         this.place(WINGS[b.kind], vc, cam, x, p.y, z, heading + flap, pitch, bank, -w, w, -1);
         this.place(BODY, vc, cam, x, p.y, z, heading, pitch, bank, w, w, -1);
         c.sprite(Sprite.GLOW, p.x, p.y, p.z, w * 1.8F, 0.0F, Colors.fade(GLOW[b.kind], 0.17F));
         this.dust = this.dust + c.dt * 0.55F;
         if (this.dust > 1.0F) {
            this.dust--;
            Fx.spawn()
               .at(p.x, p.y, p.z)
               .vel(0.0, -0.25, 0.0)
               .drag(0.96F)
               .sprite(this.random.nextInt(3) == 0 ? Sprite.GLINT : Sprite.SQUARE)
               .size(0.05F * this.scale, 0.0F)
               .life(0.7F + 0.5F * this.random.nextFloat())
               .color(Colors.mixWhite(GLOW[b.kind], 0.35F))
               .flicker(0.5F);
         }
      }
   }

   private void gathered() {
      this.shake(0.35F);
      Vec3d p = this.at(0.0, this.middle(2.28F), -0.2 * this.scale);

      for (int i = 0; i < 2; i++) {
         Shapes.add(
            new Shapes.Ring(
               p, this.forward, 0.4F * this.scale, (2.3F + 0.6F * i) * this.scale, 0.05F * this.scale, 0.55F + 0.12F * i, i == 0 ? -1450753 : -7939841
            )
         );
      }

      this.sparks(p, 26, 2.4, 1.6, 1.0F, Sprite.GLINT, 0.09F, -1, -4593153, -1852929, -12060);
   }

   private void parted() {
      this.shake(0.3F);
      Vec3d p = this.at(0.0, this.middle(3.08F), -0.2 * this.scale);

      for (int i = 0; i < 44; i++) {
         double a = (Math.PI * 2) * i / 44.0;
         double v = 1.1 + 1.9 * this.random.nextDouble();
         Vec3d d = this.right
            .multiply(Math.cos(a) * v)
            .add(0.0, Math.sin(a) * v + 0.4, 0.0)
            .add(this.forward.multiply(this.random.nextDouble() - 0.4));
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(d.x * this.scale, d.y * this.scale, d.z * this.scale)
            .drag(0.93F)
            .gravity(0.7F)
            .sprite(i % 3 == 0 ? Sprite.GLINT : Sprite.SQUARE)
            .size(0.075F * this.scale, 0.0F)
            .life(0.8F + 0.6F * this.random.nextFloat())
            .color(Colors.mixWhite(GLOW[i % 4], 0.3F))
            .flicker(0.5F);
      }
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.28F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.3F, vol * 1.0F);
         Sounds.play(Sounds.vanilla("block.azalea_leaves.place"), 1.2F, vol * 0.8F);
      });
      later.accept(0.65F, (Runnable)() -> Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.5F, vol * 0.9F));
      later.accept(1.0F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 1.7F, vol * 0.8F);
         Sounds.play(Sounds.vanilla("block.azalea_leaves.place"), 1.5F, vol * 0.6F);
      });
      later.accept(1.62F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.phantom.flap"), 1.7F, vol * 0.7F));
      later.accept(2.28F, (Runnable)() -> {
         Sounds.playLoud("kill.shine", 1.25F, vol * 0.7F);
         Sounds.play(Sounds.vanilla("entity.phantom.flap"), 1.1F, vol * 1.0F);
      });
      later.accept(2.83F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.phantom.flap"), 1.2F, vol * 0.8F));
      later.accept(3.08F, (Runnable)() -> {
         Sounds.playLoud("kill.magic", 1.45F, vol * 0.6F);
         Sounds.play(Sounds.vanilla("block.amethyst_block.resonate"), 1.5F, vol * 0.8F);
      });
   }

   @Environment(EnvType.CLIENT)
   private static final class Butterfly {
      Vec3d from;
      float start;
      float phase;
      float speed;
      float size;
      float circle;
      float climb;
      float turnRate;
      double angle;
      int kind;
      float gx;
      float gy;
      int side;
      double ox;
      double oy;
      double oz;
   }

   @Environment(EnvType.CLIENT)
   private record Flower(double x, double z, int kind, float size, float at, float turn) {
   }
}
