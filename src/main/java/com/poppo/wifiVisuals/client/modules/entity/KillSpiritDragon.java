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
final class KillSpiritDragon extends KillTableau {
   static final float PEARL = 0.5F;
   static final float EMERGE = 0.42F;
   static final float SNAP = 2.12F;
   private static final float DURATION = 3.6F;
   private static final float LEAVE = 3.55F;
   private static final int JADE = -12200241;
   private static final int PALE = -2490382;
   private static final int DEEP = -14975064;
   private static final int GOLD = -9864;
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("spirit_dragon");
   private static final BlockbenchEffectModel.Part BODY = MODEL.part("body");
   private static final BlockbenchEffectModel.Part HEAD = MODEL.part("head");
   private static final BlockbenchEffectModel.Part JAW = MODEL.part("jaw");
   private static final BlockbenchEffectModel.Part LEG = MODEL.part("leg");
   private static final BlockbenchEffectModel.Part TAIL = MODEL.part("tail");
   private static final BlockbenchEffectModel.Part ORB = MODEL.part("pearl");
   private static final BlockbenchEffectModel.Part POOL = MODEL.part("pool");
   private static final BlockbenchEffectModel.Part FLARE = MODEL.part("flare");
   private static final int PIECES = 38;
   private static final float GIRTH = 0.86F;
   private final Vec3d[] path = new Vec3d[520];
   private final double[] along = new double[this.path.length];
   private double toPearl;
   private final double toGround;
   private final Vec3d prey;
   private final Vec3d hole;
   private final double reach = Math.max(1.12 * this.scale, this.body.limbs == null ? 0.0 : this.body.reach * 1.25);
   private float motes;

   KillSpiritDragon(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(3.6F, kill, skin);
      this.prey = new Vec3d(this.origin.x, this.floor + 2.75 * this.scale, this.origin.z);
      double start = Math.atan2(this.forward.z, this.forward.x) + 2.4504423F;
      Vec3d[] raw = new Vec3d[this.path.length];
      int snap = 0;

      for (int i = 0; i < raw.length; i++) {
         double u = (double)i / (raw.length - 1) * 2.0;
         double a = start + (Math.PI * 2) * (1.55 * Math.min(u, 1.0) + 0.85 * Math.max(0.0, u - 1.0));
         double r;
         double y;
         if (u <= 1.0) {
            r = this.reach * (1.22 - 0.25 * u) * (1.0 - Math.pow(range((float)u, 0.7F, 1.0F), 1.6));
            y = this.floor + this.scale * (-1.0 + 3.75 * Math.pow(u, 1.12));
            snap = i;
         } else {
            double w = u - 1.0;
            r = this.scale * 0.85 * Math.sin(Math.min(1.0, w * 1.5) * Math.PI) * (1.0 - w * 0.4);
            y = this.prey.y + this.scale * 8.5 * Math.pow(w, 1.15);
         }

         raw[i] = new Vec3d(this.origin.x + Math.cos(a) * r, y, this.origin.z + Math.sin(a) * r);
      }

      for (int i = 0; i < raw.length; i++) {
         Vec3d sum = Vec3d.ZERO;
         int n = 0;

         for (int j = Math.max(0, i - 9); j <= Math.min(raw.length - 1, i + 9); n++) {
            sum = sum.add(raw[j]);
            j++;
         }

         this.path[i] = sum.multiply(1.0 / n);
         this.along[i] = i == 0 ? 0.0 : this.along[i - 1] + this.path[i].distanceTo(this.path[i - 1]);
      }

      this.toPearl = this.along[snap] - 0.45 * this.scale;
      int ground = 0;

      while (ground < this.path.length - 1 && this.path[ground].y < this.floor) {
         ground++;
      }

      this.toGround = Math.max(0.0, this.along[ground] - 0.3 * this.scale);
      this.hole = new Vec3d(this.path[ground].x, this.floor, this.path[ground].z);
   }

   private int index(double distance) {
      int lo = 0;
      int hi = this.along.length - 1;

      while (lo < hi - 1) {
         int mid = lo + hi >>> 1;
         if (this.along[mid] <= distance) {
            lo = mid;
         } else {
            hi = mid;
         }
      }

      return lo;
   }

   private Vec3d point(double distance) {
      int i = this.index(distance);
      double t = (distance - this.along[i]) / Math.max(1.0E-6, this.along[i + 1] - this.along[i]);
      return this.path[i].lerp(this.path[i + 1], Math.max(0.0, Math.min(1.0, t)));
   }

   private Vec3d[] frame(double distance) {
      Vec3d f = this.point(distance + 0.12 * this.scale).subtract(this.point(distance - 0.12 * this.scale)).normalize();
      Vec3d p = this.point(distance);
      Vec3d out = new Vec3d(p.x - this.origin.x, 0.0, p.z - this.origin.z);
      out = out.lengthSquared() < 1.0E-6 ? this.forward : out.normalize();
      Vec3d u = UP.multiply(1.15 - Math.abs(f.y)).add(out.multiply(0.35 + 0.65 * Math.abs(f.y)));
      u = u.subtract(f.multiply(u.dotProduct(f))).normalize();
      return new Vec3d[]{u.crossProduct(f).normalize(), u, f};
   }

   private double swum(float age) {
      if (age < 2.12F) {
         float t = range(age, 0.42F, 2.12F);
         return this.toGround + (this.toPearl - this.toGround) * (0.45 * t + 0.55 * Easing.inOutCubic(t));
      } else {
         float t = age - 2.12F;
         return this.toPearl + this.scale * (1.8 * t + 8.4 * t * t);
      }
   }

   private float fading(double y) {
      return Easing.smooth(range((float)((y - this.floor) / this.scale), 6.0F, 8.6F));
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer models = c.blocks(MODEL.layer());
      Vec3d cam = c.cam;
      if (this.once(0, age, 0.42F)) {
         this.splash();
      }

      if (this.once(1, age, 2.12F)) {
         this.snapped();
      }

      this.victim(c, age);
      this.pool(c, models, cam, age);
      this.pearl(c, models, cam, age);
      if (age > 0.42F && age < 3.55F) {
         this.dragon(c, models, cam, age);
      }

      for (int i = 0; i < 3; i++) {
         float t = range(age, 2.12F + i * 0.07F, 2.62F + i * 0.07F);
         if (!(t <= 0.0F) && !(t >= 1.0F)) {
            ring(
               c,
               this.prey,
               this.prey.y + (i - 1) * 0.12 * this.scale,
               this.scale * (0.3 + 2.3 * Easing.outCubic(t)),
               0.05F * this.scale * (1.0F - t),
               Colors.fade(i == 1 ? -9864 : -12200241, 1.0F - t)
            );
         }
      }

      this.pulse(FLARE, models, cam, 0.0, this.prey.y, 0.0, 1.7F, range(age, 2.12F, 2.52F), age * 0.8F, -1);
   }

   private void victim(Shapes.Ctx c, float age) {
      if (!(age >= 0.62F)) {
         float glow = Easing.smooth(range(age, 0.05F, 0.36F));
         float shrink = Easing.inOutCubic(range(age, 0.24F, 0.6F));
         float keep = 1.0F - 0.97F * shrink;
         double y = this.origin.y + this.body.height * 0.5 * (1.0F - keep) + 0.25 * this.scale * glow;
         this.victim
            .draw(
               c,
               new Vec3d(this.origin.x, y, this.origin.z),
               keep,
               this.turn * glow + shrink * 5.0F,
               -0.2F * glow,
               0.0F,
               glow * 1.2F,
               -1.0E9,
               1.0F,
               Colors.lerp(-1, -9864, glow * 0.75F)
            );
         double middle = y + this.body.height * 0.5 * keep;
         c.sprite(
            Sprite.GLOW, this.origin.x, middle, this.origin.z, this.scale * (0.5F + 1.3F * glow), 0.0F, Colors.fade(-9864, 0.65F * glow)
         );

         for (int i = 0; i < 10; i++) {
            double a = (Math.PI * 2) * i / 10.0 + age * 9.0F;
            double t = (age * 1.6 + i * 0.37) % 1.0;
            double r = this.scale * 1.1 * (1.0 - t);
            c.sprite(
               Sprite.PIXEL_PLUS,
               this.origin.x + Math.cos(a) * r,
               middle + (i % 5 - 2) * 0.2 * this.scale * (1.0 - t),
               this.origin.z + Math.sin(a) * r,
               0.09F * this.scale * (float)t,
               0.0F,
               Colors.fade(i % 3 == 0 ? -2490382 : -9864, glow)
            );
         }
      }
   }

   private void pool(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float open = Easing.outBack(range(age, 0.12F, 0.53999996F));
      double behind = this.swum(age) - this.length();
      float close = Easing.smooth(range((float)behind, 0.6F * this.scale, 2.4F * this.scale));
      if (!(open <= 0.0F) && !(close >= 1.0F)) {
         float w = this.scale * 0.78F * open * (1.0F - close);
         POOL.draw(vc, cam, this.hole.x, this.floor, this.hole.z, age * -2.4F, 0.0F, 0.0F, w, 1.0F, -1);
         ring(c, this.hole, this.floor + 0.02, w * 1.03, 0.02F * this.scale, Colors.fade(-2490382, 0.8F * open * (1.0F - close)));
         c.flat(Sprite.GLOW, this.hole.x, this.floor + 0.04, this.hole.z, w * 1.7F, 0.0F, Colors.fade(-12200241, 0.5F * (1.0F - close)));
      }
   }

   private void pearl(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      float in = Easing.outBack(range(age, 0.4F, 0.7F));
      if (!(in <= 0.0F) && !(age >= 2.12F)) {
         float rise = Easing.inOutCubic(range(age, 0.5F, 1.75F));
         double low = this.origin.y + this.body.height * 0.5 + 0.25 * this.scale;
         double y = low + (this.prey.y - low) * rise + 0.06 * this.scale * Math.sin(age * 5.0F);
         float w = this.scale * 0.36F * in * (1.0F + 0.07F * (float)Math.sin(age * 13.0F));
         this.place(ORB, vc, cam, 0.0, y, 0.0, this.facing(cam, 0.0, 0.0), 0.0F, 0.0F, w, w, -1);
         c.sprite(Sprite.GLOW, this.origin.x, y, this.origin.z, w * 3.6F, 0.0F, Colors.fade(-9864, 0.4F));
         c.sprite(Sprite.STAR, this.origin.x, y, this.origin.z, w * 1.9F, age * 0.9F, Colors.fade(-2490382, 0.22F));

         for (int k = 0; k < 2; k++) {
            Vec3d from = null;

            for (int i = 0; i <= 14; i++) {
               double a = age * 5.5 + k * Math.PI - i * 0.16;
               Vec3d p = new Vec3d(
                  this.origin.x + Math.cos(a) * w * 1.35, y + Math.sin(a * 1.0 + k) * w * 0.6, this.origin.z + Math.sin(a) * w * 1.35
               );
               if (from != null) {
                  int tint = Colors.fade(-2490382, 0.9F * (1.0F - i / 14.0F));
                  c.ribbon(from, p, 0.022F * this.scale, 0.02F * this.scale, tint, tint);
               }

               from = p;
            }
         }
      }
   }

   private float girth(int i) {
      float t = i / 37.0F;
      return 0.74F + 0.3F * (float)Math.sin(Math.PI * Math.min(1.0F, t * 1.6F + 0.12F)) - 0.72F * Easing.smooth(range(t, 0.45F, 1.0F));
   }

   private double length() {
      double sum = 0.0;

      for (int i = 0; i < 38; i++) {
         sum += this.step(i);
      }

      return sum;
   }

   private double step(int i) {
      return 0.36 * this.scale * 0.86F * this.girth(i);
   }

   private void dragon(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age) {
      double head = this.swum(age);
      double at = head - 0.34 * this.scale;
      float grow = Easing.outCubic(range(age, 0.42F, 0.72F));
      Vec3d before = null;

      for (int i = 0; i < 38; i++) {
         float g = this.girth(i);
         at -= this.step(i) * 0.5;
         if (at > 0.2 * this.scale) {
            Vec3d p = this.point(at);
            float gone = this.fading(p.y);
            Vec3d[] f = this.frame(at);
            p = p.add(f[0].multiply(Math.sin(age * 9.0F - i * 0.55) * 0.07 * this.scale * Math.min(1.0, i / 6.0)));
            if (p.y > this.floor - 0.28 * this.scale && gone < 1.0F) {
               float w = this.scale * 0.86F * g * grow * (1.0F - gone);
               float lit = age < 2.12F ? 0.0F : during(age, 2.12F + i * 0.014F, 2.36F + i * 0.014F, 0.08F, 0.16F);
               int tint = Colors.lerp(-1, -3912, lit);
               BODY.draw(vc, p.subtract(cam), f[0], f[1], f[2], w, tint);
               if (i == 7 || i == 22) {
                  for (int s = -1; s <= 1; s += 2) {
                     double lean = 0.5 * s;
                     double kick = 0.35 * Math.sin(age * 9.0F + s + i);
                     Vec3d u = f[1].multiply(Math.cos(lean)).add(f[0].multiply(-Math.sin(lean)));
                     Vec3d fw = f[2].multiply(Math.cos(kick)).add(u.multiply(Math.sin(kick)));
                     Vec3d up = u.multiply(Math.cos(kick)).subtract(f[2].multiply(Math.sin(kick)));
                     LEG.draw(vc, p.add(f[0].multiply(s * 0.19 * w)).subtract(cam), up.crossProduct(fw), up, fw, w * 1.05F, tint);
                  }
               }

               if (before != null) {
                  c.ribbon(before, p, 0.42F * w, 0.42F * w, Colors.fade(-12200241, 0.2F + 0.4F * lit), Colors.fade(-12200241, 0.2F + 0.4F * lit));
               }

               if (lit > 0.1F) {
                  c.sprite(Sprite.GLOW, p.x, p.y, p.z, w * 1.5F, 0.0F, Colors.fade(-9864, 0.35F * lit));
               }

               before = p;
            }

            if (gone > 0.0F && gone < 1.0F && c.dt > 0.0F && this.random.nextFloat() < c.dt * 9.0F) {
               this.mote(p, i % 3 == 0 ? -9864 : (i % 2 == 0 ? -2490382 : -12200241), 0.9);
            }
         }

         at -= this.step(i) * 0.5;
      }

      if (at > 0.2 * this.scale) {
         Vec3d p = this.point(at);
         Vec3d[] f = this.frame(at);
         float gone = this.fading(p.y);
         if (p.y > this.floor - 0.3 * this.scale && gone < 1.0F) {
            double wag = 0.35 * Math.sin(age * 9.0F - 20.9F);
            Vec3d fw = f[2].multiply(Math.cos(wag)).add(f[0].multiply(Math.sin(wag)));
            TAIL.draw(vc, p.subtract(cam), f[1].crossProduct(fw), f[1], fw, this.scale * 0.62F * grow * (1.0F - gone), -1);
         }
      }

      this.head(c, vc, cam, age, head, grow);
      this.motes = this.motes + c.dt * 30.0F;

      while (this.motes > 1.0F) {
         this.motes--;
         double d = head - this.random.nextDouble() * this.length();
         if (d > 0.3) {
            Vec3d p = this.point(d);
            if (p.y > this.floor && this.fading(p.y) < 0.9F) {
               this.mote(p, this.random.nextInt(4) == 0 ? -9864 : (this.random.nextBoolean() ? -2490382 : -12200241), 0.35);
            }
         }
      }
   }

   private void head(Shapes.Ctx c, VertexConsumer vc, Vec3d cam, float age, double head, float grow) {
      Vec3d p = this.point(head);
      float gone = this.fading(p.y);
      if (!(p.y < this.floor - 0.2 * this.scale) && !(gone >= 1.0F)) {
         Vec3d[] f = this.frame(head + 0.1 * this.scale);
         float open = 0.75F * during(age, 1.6999999F, 2.1399999F, 0.3F, 0.05F)
            + 0.5F * during(age, 2.4699998F, 3.2199998F, 0.15F, 0.3F)
            + 0.08F * (1.0F + (float)Math.sin(age * 6.0F));
         float w = this.scale * 0.98F * grow * (1.0F - gone);
         Vec3d up = f[1].multiply(Math.cos(open * 0.35)).subtract(f[2].multiply(Math.sin(open * 0.35)));
         Vec3d fw = f[2].multiply(Math.cos(open * 0.35)).add(f[1].multiply(Math.sin(open * 0.35)));
         HEAD.draw(vc, p.subtract(cam), f[0], up, fw, w, -1);
         double drop = -open * 0.8;
         Vec3d ju = f[1].multiply(Math.cos(drop)).subtract(f[2].multiply(Math.sin(drop)));
         Vec3d jf = f[2].multiply(Math.cos(drop)).add(f[1].multiply(Math.sin(drop)));
         JAW.draw(vc, p.add(up.multiply(-0.15 * w)).subtract(cam), f[0], ju, jf, w, -1);
         c.sprite(Sprite.GLOW, p.x, p.y, p.z, w * 2.1F, 0.0F, Colors.fade(-12200241, 0.35F));

         for (int s = -1; s <= 1; s += 2) {
            Vec3d eye = p.add(f[0].multiply(s * 0.27 * w)).add(up.multiply(0.07 * w)).add(fw.multiply(0.16 * w));
            c.sprite(Sprite.GLOW, eye.x, eye.y, eye.z, w * 0.32F, 0.0F, Colors.fade(-9864, 0.8F));
            Vec3d from = p.add(fw.multiply(0.6 * w)).add(f[0].multiply(s * 0.18 * w));

            for (int i = 1; i <= 11; i++) {
               double t = i / 11.0;
               Vec3d q = this.point(Math.max(0.05, head + 0.45 * w - 1.7 * w * t))
                  .add(f[0].multiply(s * w * (0.2 + 0.42 * Math.sin(t * 2.6)) + Math.sin(age * 11.0F - i * 0.7) * 0.08 * w * t))
                  .add(f[1].multiply(w * (0.05 + 0.25 * t + 0.08 * Math.sin(age * 8.0F - i * 0.6 + s) * t)));
               int tint = Colors.fade(-2490382, 0.95F * (1.0F - (float)t * 0.75F));
               c.ribbon(from, q, 0.026F * w, 0.02F * w, tint, tint);
               from = q;
            }
         }
      }
   }

   private void mote(Vec3d p, int color, double spread) {
      Fx.spawn()
         .at(
            p.x + (this.random.nextDouble() - 0.5) * 0.4 * this.scale,
            p.y + (this.random.nextDouble() - 0.5) * 0.4 * this.scale,
            p.z + (this.random.nextDouble() - 0.5) * 0.4 * this.scale
         )
         .vel((this.random.nextDouble() - 0.5) * spread, (this.random.nextDouble() - 0.6) * spread, (this.random.nextDouble() - 0.5) * spread)
         .drag(0.95F)
         .sprite(this.random.nextInt(3) == 0 ? Sprite.GLINT : Sprite.SQUARE)
         .size(0.055F * this.scale * (0.7F + this.random.nextFloat()), 0.0F)
         .life(0.6F + 0.6F * this.random.nextFloat())
         .color(color)
         .flicker(0.4F);
   }

   private void splash() {
      this.shake(0.5F);

      for (int i = 0; i < 26; i++) {
         double a = this.random.nextDouble() * (Math.PI * 2);
         double v = 0.7 + this.random.nextDouble() * 1.6;
         Fx.spawn()
            .at(this.hole.x, this.floor + 0.05, this.hole.z)
            .vel(Math.cos(a) * v * this.scale, 2.2 + this.random.nextDouble() * 2.6, Math.sin(a) * v * this.scale)
            .drag(0.96F)
            .gravity(8.0F)
            .sprite(Sprite.SQUARE)
            .size(0.06F * this.scale, 0.01F)
            .life(0.8F + 0.3F * this.random.nextFloat())
            .color(i % 3 == 0 ? -2490382 : (i % 2 == 0 ? -12200241 : -14975064))
            .fade(0.0F, 0.4F);
      }
   }

   private void snapped() {
      this.shake(0.95F);
      this.sparks(this.prey, 40, 3.6, 2.2, 0.9F, Sprite.PIXEL_PLUS, 0.065F, -9864, -2490382, -12200241);
   }

   static void sounds(float vol, BiConsumer<Float, Runnable> later) {
      later.accept(0.05F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("block.amethyst_block.chime"), 0.8F, vol * 1.0F);
         Sounds.playLoud("kill.magic", 1.2F, vol * 0.45F);
      });
      later.accept(0.42F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.player.splash.high_speed"), 0.7F, vol * 0.75F);
         Sounds.play(Sounds.vanilla("item.trident.riptide_1"), 0.8F, vol * 0.7F);
      });
      later.accept(1.2F, (Runnable)() -> Sounds.play(Sounds.vanilla("item.trident.riptide_2"), 1.1F, vol * 0.35F));
      later.accept(2.09F, (Runnable)() -> {
         Sounds.play(Sounds.vanilla("entity.evoker_fangs.attack"), 0.8F, vol * 1.0F);
         Sounds.playLoud("kill.crit", 0.9F, vol * 0.7F);
      });
      later.accept(2.4199998F, (Runnable)() -> Sounds.play(Sounds.vanilla("entity.ender_dragon.growl"), 1.3F, vol * 0.5F));
      later.accept(2.57F, (Runnable)() -> Sounds.play(Sounds.vanilla("item.trident.riptide_3"), 0.9F, vol * 0.6F));
   }
}
