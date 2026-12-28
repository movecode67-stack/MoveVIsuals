package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillFinales {
   private static final Random R = new Random();
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);

   private KillFinales() {
   }

   private static float clamp01(float v) {
      return Math.max(0.0F, Math.min(1.0F, v));
   }

   private static Vec3d randomDir() {
      double u = R.nextDouble() * 2.0 - 1.0;
      double th = R.nextDouble() * Math.PI * 2.0;
      double q = Math.sqrt(1.0 - u * u);
      return new Vec3d(q * Math.cos(th), u, q * Math.sin(th));
   }

   private static int grey(int c) {
      float l = (Colors.red(c) * 0.3F + Colors.green(c) * 0.59F + Colors.blue(c) * 0.11F) / 255.0F;
      return Colors.argb(1.0F, l * 0.82F, l * 0.8F, l * 0.85F);
   }

   private static void box(Shapes.Ctx c, double x, double y, double z, Vec3d u, Vec3d v, Vec3d w, float hu, float hv, float hw, int col) {
      c.cube(
         x,
         y,
         z,
         (float)u.x * hu,
         (float)u.y * hu,
         (float)u.z * hu,
         (float)v.x * hv,
         (float)v.y * hv,
         (float)v.z * hv,
         (float)w.x * hw,
         (float)w.y * hw,
         (float)w.z * hw,
         col
      );
   }

   private static void bar(Shapes.Ctx c, Vec3d a, Vec3d b, Vec3d side, float hw, float ht, int col) {
      Vec3d d = b.subtract(a);
      double len = d.length();
      if (!(len < 1.0E-5)) {
         Vec3d u = d.multiply(1.0 / len);
         Vec3d sd = side.subtract(u.multiply(side.dotProduct(u)));
         sd = sd.lengthSquared() < 1.0E-8 ? Shapes.basis(u)[0] : sd.normalize();
         Vec3d t = u.crossProduct(sd);
         box(
            c,
            (a.x + b.x) * 0.5,
            (a.y + b.y) * 0.5,
            (a.z + b.z) * 0.5,
            u,
            sd,
            t,
            (float)(len * 0.5),
            hw,
            ht,
            col
         );
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Orbital extends Shapes.Shape {
      static final float DUR = 4.6F;
      static final float STRIKE = 1.0F;
      static final float HOLD = 1.3F;
      static final float CLOSE = 0.35F;
      private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("orbital");
      private static final BlockbenchEffectModel.Part CORNER = MODEL.part("corner");
      private static final BlockbenchEffectModel.Part INNER = MODEL.part("inner");
      private static final BlockbenchEffectModel.Part SHOCK = MODEL.part("shock");
      private static final BlockbenchEffectModel.Part SCAR = MODEL.part("scar");
      static final float PIXEL_FLASH = 2.1F;
      private static final float LIFT_END = 1.0999999F;
      final KillVoxels.Kill kill;
      private final KillPlayerSkin skin;
      private final KillShowcase.Puppet player;
      private final KillFinales.Orbital.Ion[] ions;
      final Voxels.Body b;
      final int beam;
      final int aim;
      final float s;
      final float half;
      final double floor;
      final double cx;
      final double cz;
      final double top;
      final KillScenes.Shards rise;
      final KillScenes.Shards blast;
      final boolean[] upward;
      final float[] gone;
      boolean struck;

      Orbital(KillVoxels.Kill k, int beam, int aim, KillPlayerSkin skin) {
         super(4.6F);
         this.kill = k;
         this.b = k.body();
         this.skin = skin;
         this.player = skin == null ? null : skin.model();
         this.ions = this.player == null ? null : new KillFinales.Orbital.Ion[82];
         this.beam = beam;
         this.aim = aim;
         this.s = k.s();
         this.half = this.b.pixel * 0.5F;
         this.floor = KillVoxels.ground(k.pos());
         this.cx = this.b.origin.x;
         this.cz = this.b.origin.z;
         this.top = this.floor + 90.0;
         this.rise = this.player == null ? new KillScenes.Shards(this.b.count, this.half, this.floor - 1000.0) : null;
         this.blast = this.player == null ? new KillScenes.Shards(this.b.count, this.half, this.floor) : null;
         this.upward = this.player == null ? new boolean[this.b.count] : null;
         this.gone = this.player == null ? new float[this.b.count] : null;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         VertexConsumer victim = this.skin != null && age < 2.1999998F ? this.skin.vertices(c) : null;
         this.drawScene(c, c.blocks(MODEL.translucentLayer()), victim, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer models, VertexConsumer victim, float age) {
         float dt = Math.min(c.dt, 0.05F);
         if (!this.struck && age >= 1.0F) {
            this.struck = true;
            this.strike();
         }

         if (!this.struck) {
            this.lockOn(c, models, age, dt);
            if (victim != null) {
               this.drawPlayer(c, victim, age - 1.0F);
            }
         } else {
            float bt = age - 1.0F;
            if (this.rise != null && dt > 0.0F) {
               this.rise.step(dt, -22.0F);
               this.blast.step(dt, 16.0F);
            }

            this.drawBeam(c, models, bt, dt);
            if (this.player == null) {
               this.drawBody(c, age, bt, dt);
            } else {
               if (victim != null) {
                  this.drawPlayer(c, victim, bt);
               }

               this.drawIons(c, bt);
            }

            this.crater(bt, dt);
         }
      }

      private void lockOn(Shapes.Ctx c, VertexConsumer models, float age, float dt) {
         float t = KillFinales.clamp01(age / 1.0F);
         boolean locked = t > 0.77F;
         float settle = Easing.inOutCubic(KillFinales.clamp01(t / 0.78F));
         int reticle = locked ? Colors.mixWhite(this.aim, 0.63F) : this.aim;
         this.drawReticle(models, c.cam, t, settle, reticle);
         if (t > 0.1F) {
            float on = Easing.outCubic(KillFinales.clamp01((t - 0.1F) / 0.24F));
            int laser = locked ? Colors.mixWhite(this.aim, 0.74F) : this.aim;
            c.ribbon(
               this.cx,
               this.floor + 0.04,
               this.cz,
               this.cx,
               this.top,
               this.cz,
               0.018F * this.s,
               0.01F * this.s,
               Colors.fade(laser, 0.96F * on),
               Colors.fade(laser, 0.16F * on)
            );
            c.ribbon(
               this.cx,
               this.floor + 0.04,
               this.cz,
               this.cx,
               this.top,
               this.cz,
               0.11F * this.s,
               0.073F * this.s,
               Colors.fade(this.aim, 0.28F * on),
               Colors.fade(this.aim, 0.08F * on)
            );
         }

         if (t > 0.88F) {
            float travel = (t - 0.88F) / 0.12F;
            double tip = this.floor + (this.top - this.floor) * (1.0F - travel * travel * travel);
            float w = (0.12F + 0.25F * travel) * this.s;
            this.drawLance(c, tip, w, travel, 0.25F, age);
            c.sprite(Sprite.CORE, this.cx, tip, this.cz, w * 3.2F, 0.0F, Colors.mixWhite(this.beam, 0.78F));
         }

         if (this.player == null) {
            double j = (0.012 + 0.03 * t) * this.s;
            Random jit = new Random((long)(age / 0.03F) * 7919L);
            float white = locked ? 0.34F * (t - 0.77F) / 0.23F : 0.0F;

            for (int i = 0; i < this.b.count; i++) {
               int cc = Colors.lerp(Colors.lerp(this.b.color[i], this.aim, 0.3F * t), -1, white);
               c.cube(
                  this.b.x[i] + (jit.nextDouble() - 0.5) * j,
                  this.b.y[i] + (jit.nextDouble() - 0.5) * j * 0.5,
                  this.b.z[i] + (jit.nextDouble() - 0.5) * j,
                  this.half,
                  this.b.yaw,
                  0.0F,
                  cc
               );
            }
         }

         if (dt > 0.0F && KillFinales.R.nextFloat() < dt * 30.0F * t) {
            double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
            double r = 0.3 + KillFinales.R.nextDouble() * 1.2 * this.s;
            Fx.spawn()
               .at(this.cx + Math.cos(a) * r, this.floor + 0.1, this.cz + Math.sin(a) * r)
               .vel(0.0, 2.0 + KillFinales.R.nextDouble() * 3.0, 0.0)
               .drag(0.98F)
               .sprite(Sprite.DOT)
               .size(0.035F * this.s, 0.0F)
               .life(0.7F)
               .color(Colors.mixWhite(this.beam, 0.4F))
               .fade(0.1F, 0.5F);
         }
      }

      private void drawReticle(VertexConsumer vc, Vec3d cam, float t, float settle, int color) {
         float enter = Easing.outCubic(KillFinales.clamp01(t / 0.22F));
         float flash = Easing.outCubic(KillFinales.clamp01((t - 0.77F) / 0.1F));
         float yaw = (1.0F - settle) * 0.9F + (float) (Math.PI / 4);
         float w = this.s * (1.91F - 0.91F * settle - 0.05F * flash);
         double y = this.floor + 0.037;

         for (int i = 0; i < 4; i++) {
            float show = Easing.outCubic(KillFinales.clamp01((t - i * 0.032F) / 0.2F));
            CORNER.draw(vc, cam, this.cx, y, this.cz, yaw + i * (float) Math.PI / 2.0F, 0.0F, 0.0F, w * (1.08F - 0.08F * show), w, Colors.fade(color, show));
         }

         float inner = this.s * (0.64F + 0.16F * settle + 0.075F * flash);
         INNER.draw(vc, cam, this.cx, y + 0.006, this.cz, yaw, 0.0F, 0.0F, inner, inner, Colors.fade(color, 0.86F * enter));
      }

      private void strike() {
         if (this.player == null) {
            this.launchVoxels();
         }

         CameraFx.shake(1.28F * this.kill.shake());
         this.launchGround();
      }

      private void launchVoxels() {
         for (int i = 0; i < this.b.count; i++) {
            double ox = this.b.x[i] - this.cx;
            double oz = this.b.z[i] - this.cz;
            double l = Math.sqrt(ox * ox + oz * oz);
            if (l < 1.0E-4) {
               double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
               ox = Math.cos(a);
               oz = Math.sin(a);
               l = 1.0;
            }

            ox /= l;
            oz /= l;
            if (KillFinales.R.nextFloat() < 0.6F) {
               this.upward[i] = true;
               double sp = 0.3 + KillFinales.R.nextDouble() * 0.9;
               this.rise.launch(i, this.b.x[i], this.b.y[i], this.b.z[i], ox * sp, 3.0 + KillFinales.R.nextDouble() * 6.0, oz * sp, this.b.yaw, 14.0F);
               this.gone[i] = 1.25F + KillFinales.R.nextFloat() * 0.75F + this.b.hy[i] * 0.2F;
            } else {
               double sp = (3.0 + KillFinales.R.nextDouble() * 5.0) * this.s;
               this.blast.launch(i, this.b.x[i], this.b.y[i], this.b.z[i], ox * sp, 2.5 + KillFinales.R.nextDouble() * 4.0, oz * sp, this.b.yaw, 18.0F);
               this.gone[i] = 2.6F + KillFinales.R.nextFloat() * 1.3F;
            }
         }
      }

      private void launchGround() {
         Fx.spawn().at(this.cx, this.floor + 0.6, this.cz).sprite(Sprite.CORE).size(0.55F * this.s, 3.0F * this.s).life(0.2F).color(-1).fade(0.0F, 1.0F);
         Fx.spawn()
            .at(this.cx, this.floor + 0.37, this.cz)
            .sprite(Sprite.GLOW)
            .size(3.8F * this.s, 0.6F * this.s)
            .life(0.46F)
            .color(Colors.withAlpha(this.beam, 0.66F))
            .fade(0.0F, 1.0F);

         for (int i = 0; i < 21; i++) {
            double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
            double v = 6.0 + KillFinales.R.nextDouble() * 5.0;
            Fx.spawn()
               .at(this.cx + Math.cos(a) * 0.5, this.floor + 0.2, this.cz + Math.sin(a) * 0.5)
               .vel(Math.cos(a) * v, 0.4 + KillFinales.R.nextDouble() * 0.6, Math.sin(a) * v)
               .drag(0.86F)
               .sprite(Sprite.SMOKE)
               .additive(false)
               .size(0.35F * this.s, 1.4F * this.s)
               .life(1.2F + KillFinales.R.nextFloat() * 0.6F)
               .color(-1704040350)
               .fade(0.02F, 0.7F);
         }

         for (int i = 0; i < 36; i++) {
            Vec3d v = KillFinales.randomDir().multiply(5.0 + KillFinales.R.nextDouble() * 7.0);
            Fx.spawn()
               .at(this.cx, this.floor + 0.4, this.cz)
               .vel(v.x, Math.abs(v.y) + 2.0, v.z)
               .drag(0.88F)
               .gravity(8.0F)
               .sprite(Sprite.SPARK)
               .size(0.03F * this.s)
               .streak(0.22F)
               .life(0.6F + KillFinales.R.nextFloat() * 0.5F)
               .color(KillFinales.R.nextBoolean() ? -1 : Colors.mixWhite(this.beam, 0.4F))
               .collide();
         }

         for (int i = 0; i < 20; i++) {
            double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
            double v = 3.0 + KillFinales.R.nextDouble() * 3.5;
            Debris.spawn(Debris.Kind.CUBE)
               .at(this.cx, this.floor + 0.15, this.cz)
               .vel(Math.cos(a) * v, 4.5 + KillFinales.R.nextDouble() * 3.0, Math.sin(a) * v)
               .size((0.05F + KillFinales.R.nextFloat() * 0.06F) * this.s)
               .color(Colors.lerp(-12700628, -9542308, KillFinales.R.nextFloat()))
               .life(2.5F + KillFinales.R.nextFloat())
               .bounce(0.3F)
               .friction(2.6F);
         }
      }

      private void drawBeam(Shapes.Ctx c, VertexConsumer models, float bt, float dt) {
         this.drawImpact(models, c.cam, bt);
         if (!(bt >= 1.65F)) {
            float open = Easing.outExpo(KillFinales.clamp01(bt / 0.065F));
            float close = Easing.inOutCubic(KillFinales.clamp01((bt - 1.3F) / 0.35F));
            float alive = open * (1.0F - close);
            if (!(alive <= 0.001F)) {
               double foot = this.floor + 0.04 + 70.0F * close * close;
               float hit = (float)Math.exp(-bt * 7.0F);
               float width = (0.54F + 0.43F * hit + 0.027F * (float)Math.sin(bt * 31.0F)) * this.s * alive;
               this.drawLance(c, foot, width, alive, hit, bt);
               if (!(bt > 1.3F)) {
                  int bright = Colors.mixWhite(this.beam, 0.6F);
                  c.flat(Sprite.GLOW, this.cx, this.floor + 0.045, this.cz, 2.8F * this.s, 0.0F, Colors.fade(this.beam, (0.24F + 0.31F * hit) * alive));
                  c.sprite(Sprite.CORE, this.cx, this.floor + 0.26, this.cz, width * (1.35F + hit * 0.96F), 0.0F, Colors.fade(-1, 0.67F * alive));
                  this.drawBreakers(c, bt, alive);
                  if (dt > 0.0F && KillFinales.R.nextFloat() < dt * 38.0F) {
                     double a = KillFinales.R.nextDouble() * (Math.PI * 2);
                     double v = 3.8 + KillFinales.R.nextDouble() * 4.5;
                     Fx.spawn()
                        .at(this.cx + Math.cos(a) * width, this.floor + 0.12, this.cz + Math.sin(a) * width)
                        .vel(Math.cos(a) * v, 1.0 + KillFinales.R.nextDouble() * 3.0, Math.sin(a) * v)
                        .drag(0.9F)
                        .gravity(9.0F)
                        .sprite(Sprite.SPARK)
                        .size(0.045F * this.s)
                        .streak(0.13F)
                        .life(0.45F)
                        .color(bright)
                        .collide();
                  }
               }
            }
         }
      }

      private void drawLance(Shapes.Ctx c, double foot, float w, float power, float hit, float age) {
         int pale = Colors.mixWhite(this.beam, 0.64F);
         double knee = Math.min(this.top, foot + (6.5 + hit * 2.0) * this.s);
         c.ribbon(
            this.cx,
            foot,
            this.cz,
            this.cx,
            this.top,
            this.cz,
            w * 2.7F,
            w * 1.4F,
            Colors.fade(this.beam, power * 0.34F),
            Colors.fade(this.beam, power * 0.11F)
         );
         c.ribbon(this.cx, foot, this.cz, this.cx, knee, this.cz, w * 0.8F, w * 0.47F, Colors.fade(pale, power * 0.98F), Colors.fade(pale, power * 0.9F));
         c.ribbon(this.cx, knee, this.cz, this.cx, this.top, this.cz, w * 0.47F, w * 0.27F, Colors.fade(pale, power * 0.9F), Colors.fade(pale, power * 0.5F));
         c.ribbon(this.cx, foot, this.cz, this.cx, this.top, this.cz, w * 0.46F, w * 0.16F, Colors.fade(-1, power), Colors.fade(-1, power * 0.68F));
         int light = Colors.fade(pale, power * 0.88F);
         int soft = Colors.fade(this.beam, power * 0.52F);

         for (int rail = 0; rail < 4; rail++) {
            double angle = (rail + 0.5) * Math.PI / 2.0;
            double x = this.cx + Math.cos(angle) * w * 1.19;
            double z = this.cz + Math.sin(angle) * w * 1.19;

            for (int i = 0; i < 4; i++) {
               double run = ((i * 3.6 + rail * 0.92 - age * 24.0F / this.s) % 14.4 + 14.4) % 14.4;
               double y = foot + (0.16 + run) * this.s;
               double end = Math.min(this.top, y + (1.04 + hit) * this.s);
               if (!(end <= y)) {
                  float edge = w * (i % 2 == 0 ? 0.135F : 0.091F);
                  c.ribbon(x, y, z, x, end, z, edge, edge * 0.42F, light, soft);
               }
            }
         }
      }

      private void drawImpact(VertexConsumer vc, Vec3d camera, float bt) {
         float yaw = (float) (Math.PI / 4);
         float burn = 1.0F - Easing.inOutCubic(KillFinales.clamp01((bt - 1.92F) / 1.62F));
         if (burn > 0.0F && bt > 0.028F) {
            float w = (0.75F + Easing.outCubic(KillFinales.clamp01(bt / 0.36F)) * 0.66F) * this.s;
            SCAR.draw(
               vc,
               camera,
               this.cx,
               this.floor + 0.034,
               this.cz,
               yaw,
               0.0F,
               0.0F,
               w,
               w,
               Colors.fade(Colors.lerp(-4736312, Colors.mixWhite(this.beam, 0.55F), 0.65F * (1.0F - KillFinales.clamp01(bt))), burn)
            );
         }

         for (int i = 0; i < 2; i++) {
            float t = (bt - i * 0.09F) / (0.5F + i * 0.13F);
            if (!(t < 0.0F) && !(t >= 1.0F)) {
               float r = (0.9F + (i == 0 ? 3.75F : 2.75F) * Easing.outCubic(t)) * this.s;
               int color = Colors.mixWhite(this.beam, i == 0 ? 0.5F : 0.12F);
               SHOCK.draw(
                  vc,
                  camera,
                  this.cx,
                  this.floor + 0.047 + i * 0.009,
                  this.cz,
                  yaw,
                  0.0F,
                  0.0F,
                  r,
                  r,
                  Colors.fade(color, (1.0F - t) * (i == 0 ? 0.96F : 0.77F))
               );
            }
         }
      }

      private void drawBreakers(Shapes.Ctx c, float bt, float alive) {
         Random arcs = new Random((long)(bt * 14.0F) * 31337L);
         int pale = Colors.fade(Colors.mixWhite(this.beam, 0.77F), alive * 0.82F);
         int soft = Colors.fade(this.beam, alive * 0.59F);

         for (int q = 0; q < 4; q++) {
            double a = (q + 0.5) * Math.PI / 2.0 + arcs.nextDouble() * 0.44;
            Vec3d axis = new Vec3d(Math.cos(a), 0.0, Math.sin(a));
            Vec3d start = new Vec3d(this.cx, this.floor + (0.75 + arcs.nextDouble() * 0.6) * this.s, this.cz)
               .add(axis.multiply(0.42 * this.s));
            Vec3d bend = start.add(axis.multiply(0.24 * this.s)).add(0.0, -0.21 * this.s, 0.0);
            Vec3d land = bend.add(axis.multiply((0.33 + arcs.nextDouble() * 0.23) * this.s));
            land = new Vec3d(land.x, this.floor + 0.12 * this.s, land.z);
            Vec3d end = land.add(Math.sin(a) * 0.37 * this.s, -0.03 * this.s, -Math.cos(a) * 0.37 * this.s);
            c.ribbon(start, bend, 0.031F * this.s, 0.031F * this.s, soft, pale);
            c.ribbon(bend, land, 0.031F * this.s, 0.031F * this.s, pale, pale);
            c.ribbon(land, end, 0.031F * this.s, 0.014F * this.s, pale, soft);
         }
      }

      private void posePlayer(float bt) {
         float lift = KillFinales.clamp01(bt / 1.0999999F);
         float hang = Easing.outCubic(KillFinales.clamp01(bt / 0.32F));
         float leap = Easing.inOutCubic(lift);
         float spin = -this.b.yaw + 0.95F * leap;
         Vec3d forward = new Vec3d(Math.sin(spin), 0.0, Math.cos(spin));
         double buzz = Math.sin(bt * 95.0) * (bt < 0.0F ? 0.021 * KillFinales.clamp01(1.0F + bt) : 0.016 * (1.0F - lift)) * this.s;
         double rise = (0.24 * hang + 1.3 * leap) * this.s;
         this.player
            .place(
               this.b
                  .origin
                  .add(this.kill.toPlayer().x * 0.34 * leap * this.s + buzz, rise, this.kill.toPlayer().z * 0.34 * leap * this.s),
               new Vec3d(-forward.z, 0.0, forward.x),
               forward,
               this.b.height / 30.7F,
               0.0
            );
         this.player.rootPitch = hang * 0.32F;
         this.player.rootRoll = (float)Math.sin(lift * 4.7F) * hang * 0.13F;
         this.player.roll[2] = (0.55F - 0.19F * lift) * hang;
         this.player.roll[3] = (-0.63F + 0.21F * lift) * hang;
         this.player.pitch[5] = -0.21F * hang;
         this.player.pitch[4] = 0.16F * hang;
         this.player.pitch[0] = -0.24F * hang;
      }

      private void drawPlayer(Shapes.Ctx c, VertexConsumer victim, float bt) {
         if (!(bt >= 1.1899999F)) {
            this.posePlayer(bt);
            float flash = bt < 0.0F ? KillFinales.clamp01(1.0F + bt) * 0.33F : 0.38F * (1.0F - KillFinales.clamp01(bt / 1.0999999F));
            int tint = Colors.lerp(-1, bt < 0.0F ? Colors.mixWhite(this.aim, 0.38F) : this.beam, flash);
            this.player.look(1.0F - KillFinales.clamp01((bt - 1.0999999F) / 0.09F), -1.0E9, 0.0F, 0.0F, tint);
            this.player.draw(victim, null, c.cam);
         }
      }

      private void drawIons(Shapes.Ctx c, float bt) {
         float age = bt - 1.0999999F;
         if (!(age < 0.0F) && !(age >= 1.05F)) {
            if (this.ions[0] == null) {
               this.posePlayer(1.0999999F);
               Vec3d mid = this.player.point(1, 0.0, 18.0, 0.0);
               Fx.spawn()
                  .at(mid.x, mid.y, mid.z)
                  .sprite(Sprite.PIXEL_STAR)
                  .size(0.24F * this.s, 1.68F * this.s)
                  .life(0.24F)
                  .color(Colors.mixWhite(this.beam, 0.65F))
                  .fade(0.0F, 1.0F);

               for (int i = 0; i < this.ions.length; i++) {
                  boolean far = i % 3 == 0;
                  double a = i * 2.399963 + KillFinales.R.nextDouble() * 0.27;
                  float radius = (far ? 2.25F + KillFinales.R.nextFloat() * 1.13F : 0.81F + KillFinales.R.nextFloat() * 1.02F) * this.s;
                  float lift = (far ? 0.35F : 0.96F) * this.s + (KillFinales.R.nextFloat() - 0.51F) * 1.35F * this.s;
                  float size = (0.029F + KillFinales.R.nextFloat() * 0.064F) * this.s;
                  this.ions[i] = new KillFinales.Orbital.Ion(
                     this.player.randomPoint(KillFinales.R), a, radius, lift, size, i % 5 * 0.018F, 0.45F + KillFinales.R.nextFloat() * 0.49F
                  );
               }
            }

            for (int i = 0; i < this.ions.length; i++) {
               KillFinales.Orbital.Ion ion = this.ions[i];
               float p = (age - ion.delay) / ion.life;
               if (!(p < 0.0F) && !(p >= 1.0F)) {
                  double spread = ion.drift * Easing.outCubic(p);
                  double x = ion.start.x + Math.cos(ion.angle) * spread;
                  double z = ion.start.z + Math.sin(ion.angle) * spread;
                  double y = Math.max(this.floor + ion.size, ion.start.y + ion.climb * Easing.outCubic(p) - p * p * this.s * 0.81);
                  float size = ion.size * (1.0F - p * p);
                  int tint = Colors.lerp(Colors.mixWhite(this.beam, i % 4 == 0 ? 0.95F : 0.46F), this.beam, p * 0.67F);
                  c.cube(x, y, z, size, (float)ion.angle + p * 3.2F, p * 4.1F + i, tint);
                  if (i % 6 == 0) {
                     c.sprite(Sprite.PIXEL_PLUS, x, y, z, size * 4.4F, (float)ion.angle, Colors.fade(tint, (1.0F - p) * 0.72F));
                  }
               }
            }
         }
      }

      private void drawBody(Shapes.Ctx c, float age, float bt, float dt) {
         int hot = Colors.mixWhite(this.beam, 0.3F);
         float heat = (float)Math.exp(-bt / 0.45F);
         float charA = KillFinales.clamp01(bt / 0.7F) * 0.7F;
         float pull = (float)Math.min(1.0, bt * 2.0) * 0.6F;

         for (int i = 0; i < this.b.count; i++) {
            if (!(age >= this.gone[i])) {
               if (this.upward[i]) {
                  float e = KillFinales.clamp01(bt / (this.gone[i] - 1.0F));
                  float size = this.half * (float)Math.pow(1.0F - e, 0.7);
                  double x = this.rise.x[i] + (this.cx - this.rise.x[i]) * pull;
                  double y = this.rise.y[i];
                  double z = this.rise.z[i] + (this.cz - this.rise.z[i]) * pull;
                  c.cube(x, y, z, size, this.rise.yaw[i], this.rise.pitch[i], Colors.lerp(-1, hot, e));
                  if (i % 4 == 0) {
                     c.sprite(Sprite.GLOW, x, y, z, this.half * 8.0F, 0.0F, Colors.fade(this.beam, 0.6F * (1.0F - e)));
                  }
               } else {
                  int col = Colors.lerp(Colors.lerp(this.b.color[i], -15199213, charA), -20400, heat * 0.85F);
                  float d = KillFinales.clamp01((age - (this.gone[i] - 0.5F)) / 0.5F);
                  float size = this.half * (1.0F - d);
                  c.cube(this.blast.x[i], this.blast.y[i], this.blast.z[i], size, this.blast.yaw[i], this.blast.pitch[i], col);
                  if (heat > 0.1F && i % 6 == 0) {
                     c.sprite(Sprite.GLOW, this.blast.x[i], this.blast.y[i], this.blast.z[i], this.half * 7.0F, 0.0F, Colors.fade(-28608, 0.5F * heat));
                  }

                  if (dt > 0.0F && bt < 1.6F && i % 13 == 0 && KillFinales.R.nextFloat() < dt * 3.0F) {
                     Fx.spawn()
                        .at(this.blast.x[i], this.blast.y[i], this.blast.z[i])
                        .vel(0.0, 0.4 + KillFinales.R.nextDouble() * 0.4, 0.0)
                        .drag(0.97F)
                        .sprite(Sprite.SMOKE)
                        .additive(false)
                        .size(0.08F * this.s, 0.35F * this.s)
                        .life(1.0F)
                        .color(1882205226)
                        .fade(0.05F, 0.6F);
                  }
               }
            }
         }
      }

      private void crater(float bt, float dt) {
         if (!(dt <= 0.0F) && !(bt < 0.65F) && !(bt > 3.5F)) {
            float k = 1.0F - KillFinales.clamp01((bt - 1.3F) / 2.2F);
            if (KillFinales.R.nextFloat() < dt * 12.0F * k) {
               Fx.spawn()
                  .at(
                     this.cx + (KillFinales.R.nextDouble() - 0.5) * 0.8 * this.s, this.floor + 0.2, this.cz + (KillFinales.R.nextDouble() - 0.5) * 0.8 * this.s
                  )
                  .vel((KillFinales.R.nextDouble() - 0.5) * 0.4, 1.2 + KillFinales.R.nextDouble(), (KillFinales.R.nextDouble() - 0.5) * 0.4)
                  .drag(0.98F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size(0.35F * this.s, 1.4F * this.s)
                  .life(2.2F)
                  .color(1428826152)
                  .fade(0.1F, 0.7F);
            }

            if (KillFinales.R.nextFloat() < dt * 14.0F * k) {
               double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
               double r = (0.6 + KillFinales.R.nextDouble() * 0.6) * this.s;
               Fx.spawn()
                  .at(this.cx + Math.cos(a) * r, this.floor + 0.05, this.cz + Math.sin(a) * r)
                  .vel(0.0, 0.3 + KillFinales.R.nextDouble() * 0.5, 0.0)
                  .drag(0.96F)
                  .sprite(Sprite.DOT)
                  .size(0.035F * this.s, 0.0F)
                  .life(0.8F + KillFinales.R.nextFloat() * 0.6F)
                  .color(-20400, -5230580)
                  .flicker(0.3F);
            }
         }
      }

      @Environment(EnvType.CLIENT)
      private record Ion(Vec3d start, double angle, double drift, float climb, float size, float delay, float life) {
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Reaper extends Shapes.Shape {
      static final float DUR = 5.6F;
      static final float RISE = 0.85F;
      static final float WIND = 1.5F;
      static final float SWING = 0.3F;
      static final float CUT = 1.66F;
      static final float PULL = 1.8F;
      static final float GRAB = 2.75F;
      static final float LAUGH = 3.4F;
      static final float SINK = 3.95F;
      static final float DOWN = 0.9F;
      static final float FLIGHT = 0.6F;
      private static final int ROBE0 = -13621698;
      private static final int ROBE1 = -10859661;
      private static final int BONE = -1580852;
      private static final int BONE_D = -5265776;
      private static final int ASHC = -9541276;
      private static final BlockbenchEffectModel MODEL = new BlockbenchEffectModel("grim_reaper");
      private static final BlockbenchEffectModel.Part CLOAK = MODEL.part("cloak");
      private static final BlockbenchEffectModel.Part TORSO = MODEL.part("torso");
      private static final BlockbenchEffectModel.Part HOOD = MODEL.part("hood");
      private static final BlockbenchEffectModel.Part SCYTHE = MODEL.part("scythe");
      private static final BlockbenchEffectModel.Part EDGE = MODEL.part("edge");
      private static final float RELEASE = 2.97F;
      final KillVoxels.Kill kill;
      private final KillPlayerSkin skin;
      private final KillShowcase.Puppet player;
      private final KillShowcase.Puppet spirit;
      private final KillFinales.Reaper.Ash[] ashes;
      final Voxels.Body b;
      final int soul;
      final float s;
      final float half;
      final float Z;
      final float dist;
      final float yaw;
      final float glance;
      final double floor;
      final double px;
      final double pz;
      final double fx;
      final double fz;
      final double rx;
      final double rz;
      final KillScenes.Shards dust;
      final float[] fall;
      final float[] leave;
      final float[] sink;
      final int[] dead;
      final int[] ghost;
      final boolean[] dropped;
      boolean cut;
      boolean laughed;
      boolean puffed;

      Reaper(KillVoxels.Kill k, int soul, KillPlayerSkin skin) {
         super(5.6F);
         this.kill = k;
         this.b = k.body();
         this.skin = skin;
         this.player = skin == null ? null : skin.model();
         this.spirit = skin == null ? null : skin.model();
         this.ashes = skin == null ? null : new KillFinales.Reaper.Ash[29];
         this.soul = soul;
         this.s = k.s();
         this.half = this.b.pixel * 0.5F;
         float kk = Math.max(0.5F, this.b.height / 1.8F);
         this.Z = 1.3F * kk * this.s;
         this.floor = KillVoxels.ground(k.pos());
         Vec3d away = k.away();
         double side = (KillFinales.R.nextBoolean() ? 1 : -1) * Math.toRadians(50.0);
         double bx = away.x * Math.cos(side) - away.z * Math.sin(side);
         double bz = away.x * Math.sin(side) + away.z * Math.cos(side);
         this.dist = 1.32F * kk * this.s;
         this.px = this.b.origin.x + bx * this.dist;
         this.pz = this.b.origin.z + bz * this.dist;
         this.fx = -bx;
         this.fz = -bz;
         this.rx = -this.fz;
         this.rz = this.fx;
         this.yaw = (float)Math.atan2(this.fx, this.fz);
         this.glance = (float)side;
         int n = this.player == null ? this.b.count : 0;
         this.dust = new KillScenes.Shards(n, this.half, this.floor);
         this.fall = new float[n];
         this.leave = new float[n];
         this.sink = new float[n];
         this.dead = new int[n];
         this.ghost = new int[n];
         this.dropped = new boolean[n];
         int pale = Colors.mixWhite(soul, 0.35F);

         for (int i = 0; i < n; i++) {
            this.fall[i] = 1.96F + (1.0F - this.b.hy[i]) * 0.55F + KillFinales.R.nextFloat() * 0.2F;
            this.leave[i] = 2.1499999F + this.b.hy[i] * 0.3F + KillFinales.R.nextFloat() * 0.3F;
            this.sink[i] = 4.3F + KillFinales.R.nextFloat() * 0.8F;
            this.dead[i] = Colors.lerp(KillFinales.grey(this.b.color[i]), -9541276, 0.35F);
            this.ghost[i] = Colors.lerp(this.b.color[i], pale, 0.78F);
         }

         Fx.spawn()
            .at(this.px, this.floor + 0.025, this.pz)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.SMOKE)
            .additive(false)
            .size(0.5F * this.s, 2.6F * this.s)
            .life(5.2F)
            .color(-1073347320)
            .fade(0.12F, 0.25F);
      }

      private double lift(float age) {
         double up;
         if (age < 0.85F) {
            up = -2.3 * this.Z * (1.0F - Easing.outCubic(age / 0.85F));
         } else if (age < 3.95F) {
            up = 0.0;
         } else {
            float d = KillFinales.clamp01((age - 3.95F) / 0.9F);
            up = -2.4 * this.Z * d * d;
         }

         return up + Math.sin(age * 2.3) * 0.03 * this.Z;
      }

      private Vec3d at(double x, double y, double z, double lift) {
         return new Vec3d(this.px + this.rx * x + this.fx * z, this.floor + y + lift, this.pz + this.rz * x + this.fz * z);
      }

      private float[] scythe(float age) {
         float p0 = (float)Math.toRadians(-20.0);
         float t0 = (float)Math.toRadians(72.0);
         float p1 = (float)Math.toRadians(-67.0);
         float t1 = (float)Math.toRadians(24.0);
         float p2 = (float)Math.toRadians(208.0);
         float t2 = (float)Math.toRadians(12.0);
         float p3 = (float)Math.toRadians(340.0);
         if (age < 0.85F) {
            return new float[]{p0, t0};
         } else if (age < 1.5F) {
            float u = Easing.inOutCubic((age - 0.85F) / 0.65F);
            return new float[]{p0 + (p1 - p0) * u, t0 + (t1 - t0) * u};
         } else if (age < 1.8F) {
            float u = Easing.inOutCubic((age - 1.5F) / 0.3F);
            return new float[]{p1 + (p2 - p1) * u, t1 + (t2 - t1) * u};
         } else {
            float u = Easing.inOutSine(KillFinales.clamp01((age - 1.5F - 0.3F) / 1.0F));
            return new float[]{p2 + (p3 - p2) * u, t2 + (t0 - t2) * u};
         }
      }

      private float[] hand(float age) {
         float[] rest = new float[]{-0.3F, 1.02F, 0.28F};
         float[] reach = new float[]{-0.1F, 1.3F, 0.72F};
         float[] high = new float[]{-0.3F, 1.95F, 0.3F};
         float a = Easing.smooth(KillFinales.clamp01((age - 1.55F) / 0.35F));
         float h = Easing.smooth(KillFinales.clamp01((age - 2.75F) / 0.45F));
         float[] o = new float[3];

         for (int q = 0; q < 3; q++) {
            o[q] = ((rest[q] + (reach[q] - rest[q]) * a) * (1.0F - h) + high[q] * h) * this.Z;
         }

         return o;
      }

      private Vec3d orb(float age, double lift) {
         float[] hd = this.hand(age);
         return this.at(hd[0], hd[1] + 0.12F * this.Z, hd[2] + 0.04F * this.Z, lift);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         VertexConsumer victim = this.skin != null && age < 3.22F ? this.skin.vertices(c) : null;
         this.drawScene(c, c.blocks(MODEL.layer()), victim, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer models, VertexConsumer victim, float age) {
         float dt = Math.min(c.dt, 0.05F);
         double lift = this.lift(age);
         if (!this.cut && age >= 1.66F) {
            this.cut = true;
            this.cutThrough();
         }

         if (!this.laughed && age >= 3.4F) {
            this.laughed = true;
            Vec3d o = this.orb(age, lift);
            Fx.spawn()
               .at(o.x, o.y, o.z)
               .sprite(Sprite.GLOW)
               .size(0.3F * this.s, 1.6F * this.s)
               .life(0.5F)
               .color(Colors.withAlpha(this.soul, 0.8F))
               .fade(0.0F, 1.0F);
            Shapes.add(new Shapes.Ring(o, this.kill.toPlayer(), 0.1F, 1.2F * this.s, 0.03F * this.s, 0.5F, this.soul));
         }

         if (!this.puffed && age >= 4.625F) {
            this.puffed = true;

            for (int i = 0; i < 22; i++) {
               double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
               double v = 0.6 + KillFinales.R.nextDouble() * 1.4;
               Fx.spawn()
                  .at(this.px + Math.cos(a) * 0.3, this.floor + 0.2, this.pz + Math.sin(a) * 0.3)
                  .vel(Math.cos(a) * v, 0.6 + KillFinales.R.nextDouble(), Math.sin(a) * v)
                  .drag(0.9F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size(0.3F * this.s, 1.1F * this.s)
                  .life(1.2F + KillFinales.R.nextFloat() * 0.6F)
                  .color(-1341519860)
                  .fade(0.03F, 0.7F);
            }
         }

         if (age < 4.9F) {
            this.drawCostume(models, c.cam, age, lift);
            this.drawReaper(c, age, lift);
            this.drawScythe(c, models, age, lift);
            this.drawOrb(c, age, lift, dt);
         }

         if (this.player == null) {
            this.drawBody(c, age, dt);
            this.drawSoul(c, age, lift);
         } else {
            if (victim != null) {
               this.drawPlayer(c, victim, age);
               this.drawSpirit(c, victim, age, lift);
            }

            this.drawAsh(c, age);
         }

         this.smoke(age, dt);
      }

      private float hoodYaw(float age) {
         float look = Easing.inOutCubic(KillFinales.clamp01((age - 2.75F) / 0.49F));
         return this.yaw + this.glance * (0.25F + 0.6F * look);
      }

      private void drawCostume(VertexConsumer vc, Vec3d cam, float age, double lift) {
         float rise = KillFinales.clamp01(1.0F + (float)lift / (1.18F * this.Z));
         if (rise > 0.0F) {
            float sway = 0.048F * (float)Math.sin(age * 4.2F);
            float skirt = this.Z * rise;
            CLOAK.draw(
               vc, cam, this.px, this.floor + 0.02 * skirt, this.pz, this.yaw + sway, 0.0F, sway, this.Z, skirt, Colors.fade(-1, Math.min(1.0F, rise * 4.0F))
            );
         }

         double torsoY = this.floor + TORSO.y * this.Z + lift;
         float shoulders = KillFinales.clamp01((float)((torsoY - this.floor) / (0.25 * this.Z)) + 1.0F);
         if (shoulders > 0.0F) {
            TORSO.draw(vc, cam, this.px, Math.max(this.floor, torsoY), this.pz, this.yaw, 0.0F, 0.0F, this.Z, this.Z * shoulders, Colors.fade(-1, shoulders));
         }

         double hoodY = this.floor + HOOD.y * this.Z + lift;
         float cowl = KillFinales.clamp01((float)((hoodY - this.floor) / (0.4 * this.Z)) + 1.0F);
         if (cowl > 0.0F) {
            float tilt = 0.075F * (float)Math.sin(age * 3.8F);
            HOOD.draw(vc, cam, this.px, Math.max(this.floor, hoodY), this.pz, this.hoodYaw(age), tilt, 0.0F, this.Z, this.Z * cowl, Colors.fade(-1, cowl));
         }
      }

      private void drawReaper(Shapes.Ctx c, float age, double lift) {
         double minY = this.floor - 0.01;
         float eyes = Easing.smooth(KillFinales.clamp01((age - 0.85F + 0.25F) / 0.3F));
         if (eyes > 0.0F) {
            float head = this.hoodYaw(age);
            Vec3d forward = new Vec3d(Math.sin(head), 0.0, Math.cos(head));
            Vec3d right = new Vec3d(forward.z, 0.0, -forward.x);
            float tilt = 0.075F * (float)Math.sin(age * 3.8F);
            int tint = Colors.fade(Colors.mixWhite(this.soul, 0.48F), eyes);
            Vec3d face = new Vec3d(this.px, this.floor + lift + (HOOD.y + 0.274F - 0.19F * tilt) * this.Z, this.pz)
               .add(forward.multiply((0.2F + tilt * 0.27F) * this.Z));

            for (int e = -1; e <= 1; e += 2) {
               Vec3d eye = face.add(right.multiply(e * 0.089F * this.Z));
               if (!(eye.y < minY)) {
                  KillFinales.box(
                     c, eye.x, eye.y, eye.z, right, KillFinales.UP, forward, 0.038F * this.Z, 0.019F * this.Z, 0.008F * this.Z, tint
                  );
                  c.sprite(Sprite.GLOW, eye.x, eye.y, eye.z, 0.16F * this.Z, 0.0F, Colors.fade(this.soul, 0.43F * eyes));
               }
            }
         }

         Vec3d up = KillFinales.UP;
         float[] sc = this.scythe(age);
         Vec3d o = new Vec3d(this.rx * Math.cos(sc[0]) + this.fx * Math.sin(sc[0]), 0.0, this.rz * Math.cos(sc[0]) + this.fz * Math.sin(sc[0]));
         Vec3d grip = this.at(0.0, 1.02F * this.Z, 0.0, lift).add(o.multiply(0.3 * this.Z));
         Vec3d shoulderR = this.at(0.24F * this.Z, 1.36F * this.Z, -0.02F * this.Z, lift);
         Vec3d shoulderL = this.at(-0.24F * this.Z, 1.36F * this.Z, -0.02F * this.Z, lift);
         Vec3d elbowR = shoulderR.add(grip).multiply(0.5).add(0.0, -0.08 * this.Z, 0.0);
         if (grip.y > minY) {
            KillFinales.bar(c, shoulderR, elbowR, up, 0.075F * this.Z, 0.075F * this.Z, -10859661);
            KillFinales.bar(c, elbowR, grip, up, 0.082F * this.Z, 0.077F * this.Z, -13621698);
            KillFinales.bar(c, elbowR.lerp(grip, 0.78), elbowR.lerp(grip, 0.91), up, 0.086F * this.Z, 0.08F * this.Z, -10859661);
            KillFinales.box(
               c,
               grip.x,
               grip.y,
               grip.z,
               o,
               up,
               new Vec3d(-o.z, 0.0, o.x),
               0.045F * this.Z,
               0.04F * this.Z,
               0.04F * this.Z,
               -1580852
            );
         }

         float[] hd = this.hand(age);
         Vec3d palm = this.at(hd[0], hd[1], hd[2], lift);
         Vec3d elbowL = shoulderL.add(palm).multiply(0.5).add(0.0, -0.06 * this.Z, 0.0);
         if (palm.y > minY) {
            KillFinales.bar(c, shoulderL, elbowL, up, 0.075F * this.Z, 0.075F * this.Z, -10859661);
            KillFinales.bar(c, elbowL, palm, up, 0.082F * this.Z, 0.077F * this.Z, -13621698);
            KillFinales.bar(c, elbowL.lerp(palm, 0.78), elbowL.lerp(palm, 0.91), up, 0.086F * this.Z, 0.08F * this.Z, -10859661);
            Vec3d f = new Vec3d(this.fx, 0.0, this.fz);
            Vec3d r = new Vec3d(this.rx, 0.0, this.rz);
            KillFinales.box(c, palm.x, palm.y, palm.z, r, up, f, 0.045F * this.Z, 0.035F * this.Z, 0.045F * this.Z, -1580852);

            for (int q = -1; q <= 1; q++) {
               Vec3d tip = palm.add(r.multiply(q * 0.03 * this.Z)).add(0.0, 0.09 * this.Z, 0.0);
               KillFinales.bar(c, palm.add(r.multiply(q * 0.03 * this.Z)), tip, r, 0.011F * this.Z, 0.011F * this.Z, -5265776);
            }
         }
      }

      private KillFinales.Reaper.BladePose bladePose(float age, double lift) {
         float[] angles = this.scythe(age);
         float psi = angles[0];
         float tau = angles[1];
         Vec3d outward = new Vec3d(this.rx * Math.cos(psi) + this.fx * Math.sin(psi), 0.0, this.rz * Math.cos(psi) + this.fz * Math.sin(psi));
         Vec3d across = new Vec3d(-this.rx * Math.sin(psi) + this.fx * Math.cos(psi), 0.0, -this.rz * Math.sin(psi) + this.fz * Math.cos(psi));
         Vec3d shaft = outward.multiply(Math.cos(tau)).add(0.0, Math.sin(tau), 0.0);
         Vec3d grip = this.at(0.0, 1.02F * this.Z, 0.0, lift).add(outward.multiply(0.3 * this.Z));
         return new KillFinales.Reaper.BladePose(grip, across, shaft, (float)Math.atan2(-across.z, across.x), (float) (Math.PI / 2) - tau);
      }

      private void drawScythe(Shapes.Ctx c, VertexConsumer vc, float age, double lift) {
         KillFinales.Reaper.BladePose pose = this.bladePose(age, lift);
         Vec3d g = pose.grip;
         if (!(g.y < this.floor - 0.01)) {
            SCYTHE.draw(vc, c.cam, g.x, g.y, g.z, pose.yaw, pose.pitch, 0.0F, this.Z, this.Z, -1);
            float open = Easing.outCubic(KillFinales.clamp01((age - 0.85F) / 0.65F));
            float hit = 1.0F - KillFinales.clamp01(Math.abs(age - 1.66F) / 0.22F);
            EDGE.draw(
               vc,
               c.cam,
               g.x,
               g.y,
               g.z,
               pose.yaw,
               pose.pitch,
               0.0F,
               this.Z,
               this.Z,
               Colors.fade(Colors.mixWhite(this.soul, 0.23F + 0.57F * hit), open * (0.54F + 0.46F * hit))
            );
            if (age >= 1.5F && age <= 1.98F) {
               this.drawBladeTrail(c, age);
            }
         }
      }

      private void drawBladeTrail(Shapes.Ctx c, float age) {
         Vec3d previousOuter = null;
         Vec3d previousInner = null;
         float previousPower = 0.0F;

         for (int i = 12; i >= 0; i--) {
            float t = age - i * 0.015F;
            if (!(t < 1.5F) && !(t > 1.8F)) {
               KillFinales.Reaper.BladePose pose = this.bladePose(t, this.lift(t));
               Vec3d outer = pose.point(1.35, 0.95, this.Z);
               Vec3d inner = pose.point(1.18, 1.17, this.Z);
               float power = (1.0F - i / 13.0F) * (0.3F + 0.7F * (float)Math.sin(Math.PI * (t - 1.5F) / 0.3F));
               if (previousOuter != null) {
                  c.ribbon(
                     previousOuter,
                     outer,
                     0.13F * this.Z * previousPower,
                     0.13F * this.Z * power,
                     Colors.fade(this.soul, previousPower * 0.65F),
                     Colors.fade(this.soul, power * 0.65F)
                  );
                  int light = Colors.mixWhite(this.soul, 0.77F);
                  c.ribbon(previousInner, inner, 0.027F * this.Z, 0.027F * this.Z, Colors.fade(light, previousPower * 0.72F), Colors.fade(light, power * 0.72F));
               }

               previousOuter = outer;
               previousInner = inner;
               previousPower = power;
            }
         }
      }

      private void drawOrb(Shapes.Ctx c, float age, double lift, float dt) {
         if (!(age < 1.8F)) {
            float got = KillFinales.clamp01((age - 2.1499999F) / 1.2F);
            float in = Easing.smooth(KillFinales.clamp01((age - 1.8F) / 0.3F));
            float out = 1.0F - Easing.smooth(KillFinales.clamp01((age - 3.95F - 0.2F) / 0.5F));
            float size = (0.07F + 0.15F * got) * this.s * in * out;
            if (!(size <= 0.002F)) {
               Vec3d o = this.orb(age, lift);
               if (!(o.y < this.floor)) {
                  float pulse = 0.85F + 0.15F * (float)Math.sin(age * 9.0F);
                  c.sprite(Sprite.GLOW, o.x, o.y, o.z, size * 3.6F * pulse, 0.0F, Colors.fade(this.soul, 0.42F));
                  c.cube(o.x, o.y, o.z, size * 0.44F * pulse, age * 2.7F, age * 1.8F, Colors.mixWhite(this.soul, 0.71F));

                  for (int i = 0; i < 4; i++) {
                     double a = age * 5.1 + i * Math.PI / 2.0;
                     c.cube(
                        o.x + Math.cos(a) * size,
                        o.y + Math.sin(a + 0.7) * size * 0.55,
                        o.z + Math.sin(a) * size,
                        size * (0.11F + 0.03F * i),
                        (float)a,
                        age * 2.3F,
                        Colors.fade(this.soul, 0.82F)
                     );
                  }

                  if (dt > 0.0F && KillFinales.R.nextFloat() < dt * 18.0F) {
                     Vec3d v = KillFinales.randomDir().multiply(0.4);
                     Fx.spawn()
                        .at(o.x + v.x * size * 4.0, o.y + v.y * size * 4.0, o.z + v.z * size * 4.0)
                        .vel(-v.x, -v.y + 0.3, -v.z)
                        .drag(0.9F)
                        .sprite(Sprite.DOT)
                        .size(0.03F * this.s, 0.0F)
                        .life(0.5F)
                        .color(Colors.mixWhite(this.soul, 0.4F))
                        .fade(0.05F, 0.5F);
                  }
               }
            }
         }
      }

      private void posePlayer(float age) {
         float fall = Easing.inOutCubic(KillFinales.clamp01((age - 1.66F - 0.08F) / 0.83F));
         float flinch = (float)Math.sin(Math.PI * KillFinales.clamp01((age - 1.66F) / 0.25F));
         float turn = -this.b.yaw + 0.42F * fall;
         Vec3d forward = new Vec3d(Math.sin(turn), 0.0, Math.cos(turn));
         float pixel = this.b.height / 30.7F;
         double ground = Math.min(this.b.origin.y, this.floor + this.b.height * 0.095);
         double lower = (ground - this.b.origin.y - pixel * 7.7) * fall;
         this.player
            .place(
               this.b.origin.add(-this.rx * fall * 0.19 * this.s, lower, -this.rz * fall * 0.19 * this.s),
               new Vec3d(-forward.z, 0.0, forward.x),
               forward,
               pixel,
               0.0
            );
         this.player.rootPitch = -1.39F * fall + flinch * 0.18F;
         this.player.rootRoll = 0.31F * fall;
         this.player.roll[2] = 0.28F * fall + flinch * 0.36F;
         this.player.roll[3] = -0.36F * fall - flinch * 0.46F;
         this.player.pitch[5] = -0.23F * fall;
         this.player.pitch[4] = 0.14F * fall;
         this.player.pitch[0] = 0.19F * fall;
      }

      private void drawPlayer(Shapes.Ctx c, VertexConsumer victim, float age) {
         float out = Easing.outCubic(KillFinales.clamp01((age - 2.97F) / 0.25F));
         if (!(out >= 1.0F)) {
            this.posePlayer(age);
            float drain = KillFinales.clamp01((age - 1.8F) / 0.65F);
            this.player.look(1.0F - out, -1.0E9, 0.0F, 0.0F, Colors.lerp(-1, -6249035, drain));
            this.player.draw(victim, null, c.cam);
         }
      }

      private void drawSpirit(Shapes.Ctx c, VertexConsumer victim, float age, double lift) {
         if (!(age <= 1.8F) && !(age >= 2.96F)) {
            float detach = Easing.outCubic(KillFinales.clamp01((age - 1.8F) / 0.4F));
            float pull = Easing.inOutCubic(KillFinales.clamp01((age - 1.8F - 0.35F) / 0.81000006F));
            Vec3d center = this.b.origin.add(0.0, this.b.height * (0.51 + detach * 0.16), 0.0);
            center = center.lerp(this.orb(age, lift), pull);
            float size = this.b.height / 30.7F * (1.0F - 0.9F * pull);
            float yaw = -this.b.yaw + detach * 0.48F + pull * 0.87F;
            Vec3d forward = new Vec3d(Math.sin(yaw), 0.0, Math.cos(yaw));
            this.spirit.place(center.add(0.0, -size * 15.0F, 0.0), new Vec3d(-forward.z, 0.0, forward.x), forward, size, 0.0);
            this.spirit.rootPitch = -0.84F * pull;
            this.spirit.rootRoll = -0.14F * detach;
            this.spirit.roll[2] = 0.39F * detach;
            this.spirit.roll[3] = -0.49F * detach;
            this.spirit.pitch[5] = 0.25F * detach;
            this.spirit.pitch[4] = -0.12F * detach;
            this.spirit.look(detach * (0.88F - 0.65F * pull), -1.0E9, 0.0F, 0.0F, Colors.mixWhite(this.soul, 0.65F));
            this.spirit.draw(victim, null, c.cam);
            c.sprite(
               Sprite.GLOW,
               center.x,
               center.y,
               center.z,
               0.9F * this.s * (1.0F - pull),
               0.0F,
               Colors.fade(this.soul, detach * 0.28F * (1.0F - pull))
            );
         }
      }

      private void drawAsh(Shapes.Ctx c, float age) {
         float elapsed = age - 2.97F;
         if (!(elapsed < 0.0F) && !(elapsed >= 1.33F)) {
            if (this.ashes[0] == null) {
               this.posePlayer(2.97F);

               for (int i = 0; i < this.ashes.length; i++) {
                  this.ashes[i] = new KillFinales.Reaper.Ash(
                     this.player.randomPoint(KillFinales.R),
                     i * 2.399963,
                     (0.15F + KillFinales.R.nextFloat() * 0.72F) * this.s,
                     (0.037F + KillFinales.R.nextFloat() * 0.061F) * this.s,
                     0.64F + KillFinales.R.nextFloat() * 0.69F
                  );
               }
            }

            for (int i = 0; i < this.ashes.length; i++) {
               KillFinales.Reaper.Ash ash = this.ashes[i];
               float t = elapsed - i % 5 * 0.026F;
               float u = t / ash.life;
               if (!(u <= 0.0F) && !(u >= 1.0F)) {
                  float size = ash.size * Math.min(1.0F, u * 9.0F) * (1.0F - Easing.inOutCubic(u));
                  double spread = Easing.outCubic(u) * ash.speed;
                  double y = Math.max(this.floor + size, ash.start.y + (0.42 + i % 3 * 0.11) * t * this.s - t * t * 4.7);
                  int tint = Colors.lerp(i % 6 == 0 ? Colors.lerp(-10859661, this.soul, 0.38F) : -8948601, -13621698, u);
                  c.cube(
                     ash.start.x + Math.cos(ash.angle) * spread,
                     y,
                     ash.start.z + Math.sin(ash.angle) * spread,
                     size,
                     (float)ash.angle + t * 2.0F,
                     t * 5.0F,
                     tint
                  );
               }
            }
         }
      }

      private void drawBody(Shapes.Ctx c, float age, float dt) {
         if (dt > 0.0F) {
            this.dust.step(dt, 14.0F);
         }

         float drain = KillFinales.clamp01((age - 1.66F) / 0.4F);

         for (int i = 0; i < this.b.count; i++) {
            if (!this.dropped[i] && age >= this.fall[i]) {
               this.dropped[i] = true;
               this.dust
                  .launch(
                     i,
                     this.b.x[i],
                     this.b.y[i],
                     this.b.z[i],
                     (KillFinales.R.nextDouble() - 0.5) * 0.6,
                     KillFinales.R.nextDouble() * 0.5,
                     (KillFinales.R.nextDouble() - 0.5) * 0.6,
                     this.b.yaw,
                     6.0F
                  );
               if (i % 18 == 0) {
                  Fx.spawn()
                     .at(this.b.x[i], this.b.y[i], this.b.z[i])
                     .vel((KillFinales.R.nextDouble() - 0.5) * 0.4, 0.05 + KillFinales.R.nextDouble() * 0.2, (KillFinales.R.nextDouble() - 0.5) * 0.4)
                     .drag(0.95F)
                     .sprite(Sprite.SMOKE)
                     .additive(false)
                     .size(0.05F * this.s, 0.2F * this.s)
                     .life(0.8F)
                     .color(1081634920)
                     .fade(0.05F, 0.6F);
               }
            }

            int col = Colors.lerp(this.b.color[i], this.dead[i], drain);
            if (age < 1.86F && age >= 1.66F) {
               col = Colors.lerp(col, this.soul, 0.6F * (1.0F - (age - 1.66F) / 0.2F));
            }

            if (!this.dropped[i]) {
               c.cube(this.b.x[i], this.b.y[i], this.b.z[i], this.half, this.b.yaw, 0.0F, col);
            } else {
               float d = KillFinales.clamp01((age - this.sink[i]) / 0.45F);
               if (!(d >= 1.0F)) {
                  c.cube(
                     this.dust.x[i],
                     this.dust.y[i] - d * this.half,
                     this.dust.z[i],
                     this.half * (1.0F - d),
                     this.dust.yaw[i],
                     this.dust.pitch[i],
                     Colors.lerp(col, -9541276, 0.5F)
                  );
               }
            }
         }
      }

      private void drawSoul(Shapes.Ctx c, float age, double lift) {
         if (!(age < 1.8F)) {
            float slide = Easing.outCubic(KillFinales.clamp01((age - 1.8F) / 0.35F));
            double ox = -this.fx * 0.38 * this.dist * slide;
            double oz = -this.fz * 0.38 * this.dist * slide;
            double oy = 0.1 * slide;
            Vec3d o = this.orb(age, lift);
            float sh = this.half * 1.08F;

            for (int i = 0; i < this.b.count; i++) {
               float u = (age - this.leave[i]) / 0.6F;
               if (!(u >= 1.0F)) {
                  int col = Colors.withAlpha(Colors.mixWhite(this.ghost[i], 0.15F + 0.1F * (float)Math.sin(age * 8.0F + this.b.hy[i] * 6.0F)), 0.8F);
                  if (u < 0.0F) {
                     c.cube(this.b.x[i] + ox, this.b.y[i] + oy, this.b.z[i] + oz, sh, this.b.yaw, 0.0F, col);
                     if (i % 10 == 0) {
                        c.sprite(
                           Sprite.GLOW, this.b.x[i] + ox, this.b.y[i] + oy, this.b.z[i] + oz, this.half * 7.0F, 0.0F, Colors.fade(this.soul, 0.2F * slide)
                        );
                     }
                  } else {
                     float e = Easing.inOutCubic(u);
                     double sx0 = this.b.x[i] - this.fx * 0.38 * this.dist;
                     double sy0 = this.b.y[i] + 0.1;
                     double sz0 = this.b.z[i] - this.fz * 0.38 * this.dist;
                     double x = sx0 + (o.x - sx0) * e;
                     double y = sy0 + (o.y - sy0) * e;
                     double z = sz0 + (o.z - sz0) * e;
                     double sw = Math.sin(Math.PI * u) * 0.22 * this.s;
                     double ang = u * 7.0 + i;
                     x += this.rx * Math.cos(ang) * sw;
                     z += this.rz * Math.cos(ang) * sw;
                     y += Math.sin(ang) * sw;
                     float size = sh * (1.0F - 0.8F * e);
                     c.cube(x, y, z, size, this.b.yaw + u * 6.0F, u * 4.0F, Colors.lerp(col, Colors.mixWhite(this.soul, 0.5F), e));
                     if (i % 3 == 0) {
                        c.sprite(Sprite.GLOW, x, y, z, this.half * 6.0F, 0.0F, Colors.fade(this.soul, 0.45F * (1.0F - e * 0.5F)));
                     }
                  }
               }
            }
         }
      }

      private void cutThrough() {
         Vec3d chest = new Vec3d(this.b.origin.x, this.b.origin.y + this.b.height * 0.55, this.b.origin.z);
         Fx.spawn()
            .at(chest.x, chest.y, chest.z)
            .sprite(Sprite.CORE)
            .size(0.34F * this.s, 1.0F * this.s)
            .life(0.19F)
            .color(-1)
            .fade(0.0F, 1.0F);
         Fx.spawn()
            .at(chest.x, chest.y, chest.z)
            .sprite(Sprite.GLOW)
            .size(1.55F * this.s, 0.35F * this.s)
            .life(0.38F)
            .color(Colors.withAlpha(this.soul, 0.61F))
            .fade(0.0F, 1.0F);

         for (int i = 0; i < 16; i++) {
            double speed = (2.5 + KillFinales.R.nextDouble() * 2.7) * this.Z;
            double angle = 0.6 + KillFinales.R.nextDouble() * 1.35;
            Vec3d v = new Vec3d(
                  this.fx * Math.cos(angle) - this.rx * Math.sin(angle),
                  KillFinales.R.nextDouble() * 0.48 - 0.22,
                  this.fz * Math.cos(angle) - this.rz * Math.sin(angle)
               )
               .multiply(speed);
            Fx.spawn()
               .at(chest.x, chest.y, chest.z)
               .vel(v.x, v.y + 0.3, v.z)
               .drag(0.9F)
               .gravity(4.0F)
               .sprite(Sprite.SPARK)
               .size(0.035F * this.s)
               .streak(0.1F)
               .life(0.28F + KillFinales.R.nextFloat() * 0.28F)
               .color(Colors.mixWhite(this.soul, 0.5F));
         }

         CameraFx.shake(0.55F * this.kill.shake());
      }

      private void smoke(float age, float dt) {
         if (!(dt <= 0.0F) && !(age > 5.25F)) {
            float rate = age < 0.85F ? 40.0F : 16.0F;
            if (KillFinales.R.nextFloat() < dt * rate) {
               double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
               double r = Math.sqrt(KillFinales.R.nextDouble()) * 0.7 * this.s;
               Fx.spawn()
                  .at(this.px + Math.cos(a) * r, this.floor + 0.1, this.pz + Math.sin(a) * r)
                  .vel((KillFinales.R.nextDouble() - 0.5) * 0.2, 0.4 + KillFinales.R.nextDouble() * 0.5, (KillFinales.R.nextDouble() - 0.5) * 0.2)
                  .drag(0.97F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size(0.3F * this.s, 1.1F * this.s)
                  .life(1.4F + KillFinales.R.nextFloat() * 0.5F)
                  .color(2047477772)
                  .fade(0.06F, 0.7F);
            }

            if (KillFinales.R.nextFloat() < dt * 10.0F) {
               double a = KillFinales.R.nextDouble() * Math.PI * 2.0;
               double r = (0.3 + KillFinales.R.nextDouble()) * this.s;
               Fx.spawn()
                  .at(this.px + Math.cos(a) * r, this.floor + 0.06, this.pz + Math.sin(a) * r)
                  .vel(0.0, 0.25 + KillFinales.R.nextDouble() * 0.3, 0.0)
                  .drag(0.97F)
                  .sprite(Sprite.GLOW)
                  .size(0.12F * this.s, 0.0F)
                  .life(0.6F + KillFinales.R.nextFloat() * 0.4F)
                  .color(Colors.withAlpha(this.soul, 0.8F))
                  .flicker(0.4F);
            }
         }
      }

      @Environment(EnvType.CLIENT)
      private record Ash(Vec3d start, double angle, float speed, float size, float life) {
      }

      @Environment(EnvType.CLIENT)
      private record BladePose(Vec3d grip, Vec3d across, Vec3d shaft, float yaw, float pitch) {
         Vec3d point(double x, double y, float scale) {
            return this.grip.add(this.across.multiply(x * scale)).add(this.shaft.multiply(y * scale));
         }
      }
   }
}
