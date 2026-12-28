package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillGold extends Shapes.Shape {
   static final float CRACK = 1.82F;
   private static final float DUR = 4.22F;
   private static final float FLIGHT = 2.02F;
   private static final int AMBER = -5612771;
   private static final int GOLD = -870851;
   private static final int PALE = -5726;
   private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("gold_statue");
   private static final BlockbenchEffectModel.Part PLINTH = MODEL.part("plinth");
   private static final BlockbenchEffectModel.Part INGOT = MODEL.part("ingot");
   private final KillVoxels.Kill kill;
   private final Voxels.Body body;
   private final double floor;
   private final float scale;
   private final float pedestal;
   private final int[] metal;
   private final KillPlayerSkin skin;
   private final KillShowcase.Puppet player;
   private final KillGold.Ingot[] ingots;
   private boolean cracked;

   KillGold(KillVoxels.Kill kill, KillPlayerSkin skin) {
      super(4.22F);
      this.kill = kill;
      this.skin = skin;
      this.player = skin == null ? null : skin.model();
      this.body = kill.body();
      this.floor = KillVoxels.ground(kill.pos());
      this.scale = kill.s();
      this.pedestal = Math.max(kill.w() * 0.88F, this.body.height / 1.8F) * Math.max(0.7F, this.scale);
      this.metal = new int[this.body.count];

      for (int i = 0; i < this.body.count; i++) {
         int color = this.body.color[i];
         float shade = (0.28F * Colors.red(color) + 0.53F * Colors.green(color) + 0.19F * Colors.blue(color)) / 255.0F;
         shade = Easing.clamp01(shade * 0.65F + 0.37F + this.body.lf[i] * 0.32F / this.body.height);
         this.metal[i] = Colors.lerp(-5612771, -5726, shade);
      }

      Random r = new Random(Double.doubleToLongBits(this.body.origin.x * 35.1 + this.body.origin.z * 7.7));
      this.ingots = new KillGold.Ingot[Math.min(46, this.body.count)];

      for (int j = 0; j < this.ingots.length; j++) {
         int i = (int)((j + r.nextDouble()) / this.ingots.length * this.body.count);
         Vec3d p = this.body
            .origin
            .add(this.body.right.multiply(this.body.lr[i]))
            .add(this.body.forward.multiply(this.body.lf[i]))
            .add(0.0, this.body.lu[i] + this.pedestal * 0.34, 0.0);
         this.ingots[j] = new KillGold.Ingot(
            p,
            (0.15F + r.nextFloat() * 0.42F) * this.pedestal,
            0.28F + r.nextFloat() * 1.56F,
            0.24F + r.nextFloat() * 1.62F,
            j * 2.399963F,
            r.nextFloat() * 8.0F - 4.0F,
            r.nextFloat() * 0.27F
         );
      }
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      VertexConsumer victim = this.skin != null && age < 0.97F ? this.skin.vertices(c) : null;
      this.drawScene(c, c.blocks(MODEL.layer()), victim, age);
   }

   void drawScene(Shapes.Ctx c, VertexConsumer vc, VertexConsumer victim, float age) {
      float in = Easing.outCubic(range(age, 0.03F, 0.48F));
      float out = Easing.inOutCubic(range(age, 3.27F, 4.05F));
      double lift = this.pedestal * 0.34 * in;
      if (in > 0.0F && out < 1.0F) {
         double base = this.body.origin.y - this.pedestal * 0.34 * (1.0F - in) - out * 0.25 * this.pedestal;
         float size = this.pedestal * (1.0F - out * 0.9F);
         PLINTH.draw(vc, c.cam, this.body.origin.x, base, this.body.origin.z, -this.body.yaw, 0.0F, 0.0F, size, size, -1);
      }

      if (age < 2.35F) {
         this.drawStatue(c, victim, age, lift);
      }

      if (age >= 1.82F && age < 2.15F) {
         this.drawFault(c, age, lift);
      }

      if (age >= 1.82F && !this.cracked) {
         this.cracked = true;
         CameraFx.shake(this.kill.shake() * 0.4F);
      }

      this.drawIngots(c, vc, age - 2.02F);
   }

   private void drawStatue(Shapes.Ctx c, VertexConsumer victim, float age, double lift) {
      float wave = 1.1F * Easing.inOutCubic(range(age, 0.12F, 0.95F));
      double boundary = this.body.origin.y + lift + this.body.height * wave;
      if (victim != null && wave < 1.065F) {
         this.player.place(this.body.origin, this.body.right, this.body.forward, this.body.height / 30.7F, lift);
         this.player.look(1.0F, -1.0E9, 0.0F, 0.0F, -1);
         this.player.clipBelow(wave * 30.7F);
         this.player.draw(victim, null, c.cam);
      }

      float collapse = range(age, 2.02F, 2.35F);
      float flash = Easing.outCubic(range(age, 1.82F, 2.02F));

      for (int i = 0; i < this.body.count; i++) {
         float h = this.body.hy[i];
         if ((!(h > wave) || victim == null) && (!(collapse > 0.0F) || !(h > 1.0F - collapse))) {
            float chrome = Easing.clamp01(1.0F - Math.abs((age - 0.48F) * 0.92F - (h + this.body.lr[i] / this.body.height * 0.54F)) * 9.0F);
            float casting = Easing.clamp01((wave - h) * 25.0F);
            int cast = Colors.lerp(this.metal[i], -5726, (1.0F - casting) * 0.88F + casting * chrome * 0.71F);
            int col = h > wave ? this.body.color[i] : cast;
            double split = Math.signum(this.body.lr[i] - (h - 0.5F) * this.body.height * 0.37) * flash * this.pedestal * 0.035;
            double x = this.body.origin.x + this.body.right.x * (this.body.lr[i] + split) + this.body.forward.x * this.body.lf[i];
            double y = this.body.origin.y + lift + this.body.lu[i] * (1.0F - collapse * 0.62F);
            double z = this.body.origin.z + this.body.right.z * (this.body.lr[i] + split) + this.body.forward.z * this.body.lf[i];
            c.cube(x, y, z, this.body.pixel * 0.5F * (1.0F - collapse * 0.53F), this.body.yaw, 0.0F, col);
         }
      }

      if (age < 1.82F && age > 0.29F) {
         for (int i = 0; i < 4; i++) {
            float t = (age * 1.8F + i * 0.78F) % 1.0F;
            double a = i * 2.399963 + age * 1.8;
            double y = this.body.origin.y + lift + this.body.height * (0.16F + i * 0.22F);
            if (!(y > boundary)) {
               float shine = (float)Math.sin(Math.PI * t);
               c.sprite(
                  Sprite.PIXEL_PLUS,
                  this.body.origin.x + Math.sin(a) * this.pedestal * 0.38,
                  y,
                  this.body.origin.z + Math.cos(a) * this.pedestal * 0.38,
                  this.pedestal * (0.12F + 0.11F * shine),
                  0.0F,
                  Colors.fade(-5726, shine * 0.72F)
               );
            }
         }
      }
   }

   private void drawFault(Shapes.Ctx c, float age, double lift) {
      float power = 1.0F - range(age, 2.02F, 2.15F);
      float progress = Easing.outCubic(range(age, 1.82F, 2.02F));
      Vec3d outward = this.kill.toPlayer().multiply(0.25 * this.pedestal);
      Vec3d at = this.body.origin.add(outward).add(0.0, lift + 0.91 * this.body.height, 0.0);
      Vec3d last = at;

      for (int i = 1; i <= 7; i++) {
         double p = i / 7.0;
         double step = (i % 2 == 0 ? 0.22 : -0.47) * progress;
         Vec3d next = at.add(this.body.right.multiply(this.pedestal * (p * 0.38 + step * 0.25)))
            .add(0.0, -p * this.body.height * progress * 0.8, 0.0);
         c.ribbon(last, next, 0.032F * this.pedestal, 0.028F * this.pedestal, Colors.fade(-5726, power), Colors.fade(-870851, power * 0.91F));
         last = next;
      }
   }

   private void drawIngots(Shapes.Ctx c, VertexConsumer vc, float age) {
      if (!(age < 0.0F) && !(age > 2.02F)) {
         for (int i = 0; i < this.ingots.length; i++) {
            KillGold.Ingot p = this.ingots[i];
            float t = age - p.delay;
            if (!(t < 0.0F)) {
               float size = p.size * (1.0F - Easing.inOutCubic(range(t, 0.92F + i % 5 * 0.052F, 1.73F)));
               if (!(size <= 0.0F)) {
                  double fall = Math.max(this.floor + size * 0.08, p.start.y + p.up * t - 5.3 * t * t);
                  double drift = p.speed * t / (1.0 + t * 2.1) * this.pedestal;
                  INGOT.draw(
                     vc,
                     c.cam,
                     p.start.x + Math.cos(p.angle) * drift,
                     fall,
                     p.start.z + Math.sin(p.angle) * drift,
                     p.angle + p.spin * t,
                     p.spin * Math.min(t, 0.52F),
                     0.13F * p.spin,
                     size,
                     size,
                     i % 4 == 0 ? -5726 : -1
                  );
               }
            }
         }
      }
   }

   private static float range(float t, float start, float end) {
      return Easing.clamp01((t - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Ingot(Vec3d start, float size, float speed, float up, float angle, float spin, float delay) {
   }
}
