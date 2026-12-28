package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Lang;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
final class HitScenes {
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   static final Random R = new Random();

   private HitScenes() {
   }

   static boolean play(String mode, HitScenes.Hit h) {
      switch (mode) {
         case "giant_ring":
            giantRing(h);
            break;
         case "sonic":
            sonic(h);
            break;
         case "saturn":
            saturn(h);
            break;
         case "nova":
            nova(h);
            break;
         case "magic_circle":
            magicCircle(h);
            break;
         case "vortex":
            vortex(h);
            break;
         case "galaxy":
            galaxy(h);
            break;
         case "claws":
            claws(h);
            break;
         case "cross_slash":
            crossSlash(h);
            break;
         case "black_flash":
            blackFlash(h);
            break;
         case "comic":
            comic(h);
            break;
         case "fireworks":
            fireworks(h);
            break;
         case "glitch_hit":
            glitch(h);
            break;
         case "bloom":
            bloom(h);
            break;
         case "splash":
            splash(h);
            break;
         case "cube_ring":
            cubeRing(h);
            break;
         case "blade_ring":
            bladeRing(h);
            break;
         case "quake":
            quake(h);
            break;
         default:
            return HitBursts.play(mode, h);
      }

      return true;
   }

   static float clamp(float v) {
      return Easing.clamp01(v);
   }

   static float range(float t, float a, float b) {
      return clamp((t - a) / (b - a));
   }

   static double rnd(double a, double b) {
      return a + R.nextDouble() * (b - a);
   }

   static float rndf(double a, double b) {
      return (float)rnd(a, b);
   }

   static Vec3d turn(Vec3d u, Vec3d v, double angle) {
      return u.multiply(Math.cos(angle)).add(v.multiply(Math.sin(angle)));
   }

   static void show(float duration, Shapes.Script script) {
      Shapes.add(new Shapes.Emitter(duration, script));
   }

   static void band(Shapes.Ctx c, Vec3d o, Vec3d u, Vec3d v, double r, double width, int color, float alpha) {
      if (!(r <= 0.01) && !(alpha <= 0.01F)) {
         int n = Math.max(30, Math.min(72, (int)(r * 26.0)));
         int hot = Colors.fade(Colors.mixWhite(color, 0.65F), alpha);
         int mid = Colors.fade(color, alpha * 0.42F);
         int none = color & 16777215;
         double in = Math.max(0.0, r - width);
         double edge = r - width * 0.16;
         double out = r + width * 0.22;
         Vec3d d0 = u;

         for (int i = 1; i <= n; i++) {
            Vec3d d1 = turn(u, v, (Math.PI * 2) * i / n);
            Vec3d a0 = o.add(d0.multiply(in));
            Vec3d a1 = o.add(d1.multiply(in));
            Vec3d b0 = o.add(d0.multiply(edge));
            Vec3d b1 = o.add(d1.multiply(edge));
            Vec3d e0 = o.add(d0.multiply(r));
            Vec3d e1 = o.add(d1.multiply(r));
            Vec3d f0 = o.add(d0.multiply(out));
            Vec3d f1 = o.add(d1.multiply(out));
            c.glowQuad(a0, a1, b1, b0, none, none, mid, mid);
            c.glowQuad(b0, b1, e1, e0, mid, mid, hot, hot);
            c.glowQuad(e0, e1, f1, f0, hot, hot, none, none);
            d0 = d1;
         }
      }
   }

   static void circle(Shapes.Ctx c, Vec3d o, Vec3d u, Vec3d v, double r, float w, int color) {
      if (!(r <= 0.01) && color >>> 24 >= 3) {
         int n = Math.max(24, Math.min(64, (int)(r * 26.0)));
         Vec3d a = o.add(u.multiply(r));

         for (int i = 1; i <= n; i++) {
            Vec3d b = o.add(turn(u, v, (Math.PI * 2) * i / n).multiply(r));
            c.ribbon(a, b, w * 3.0F, w * 3.0F, Colors.fade(color, 0.26F), Colors.fade(color, 0.26F));
            c.ribbon(a, b, w, w, color, color);
            a = b;
         }
      }
   }

   static void line(Shapes.Ctx c, Vec3d a, Vec3d b, float w0, float w1, int color, int core) {
      c.ribbon(a, b, w0 * 3.2F, w1 * 3.2F, Colors.fade(color, 0.32F), Colors.fade(color, 0.32F));
      c.ribbon(a, b, w0, w1, core, core);
   }

   static void flash(Vec3d p, float size, int color) {
      Fx.spawn().at(p.x, p.y, p.z).sprite(Sprite.CORE).size(0.22F * size, 0.75F * size).life(0.13F).color(-1).fade(0.0F, 1.0F);
      Fx.spawn()
         .at(p.x, p.y, p.z)
         .sprite(Sprite.GLINT)
         .size(0.35F * size, 1.15F * size)
         .life(0.2F)
         .color(Colors.mixWhite(color, 0.5F))
         .fade(0.0F, 0.85F)
         .spin(0.0F, 2.0F);
   }

   static void spark(Vec3d p, Vec3d v, float size, float life, int color) {
      Fx.spawn()
         .at(p.x, p.y, p.z)
         .vel(v.x, v.y, v.z)
         .drag(0.9F)
         .gravity(3.0F)
         .sprite(Sprite.SPARK)
         .size(size)
         .streak(0.12F)
         .life(life)
         .color(Colors.mixWhite(color, 0.45F), color)
         .fade(0.0F, 0.6F);
   }

   static Vec3d any() {
      double y = R.nextDouble() * 2.0 - 1.0;
      double a = R.nextDouble() * (Math.PI * 2);
      double q = Math.sqrt(1.0 - y * y);
      return new Vec3d(Math.cos(a) * q, y, Math.sin(a) * q);
   }

   private static void giantRing(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at;
      flash(o, 1.25F * h.s, h.c0);

      for (int i = 0; i < Math.round(18.0F * h.amount); i++) {
         spark(o, turn(b[0], b[1], R.nextDouble() * (Math.PI * 2)).multiply(rnd(5.0, 9.0) * h.s), 0.022F * h.s, rndf(0.28, 0.5), i % 2 == 0 ? h.c0 : h.c1);
      }

      show(
         0.8F,
         (c, age, k, dt) -> {
            float grow = 1.0F - (float)Math.pow(1.0F - k, 3.4);
            float out = (float)Math.pow(1.0F - k, 1.25);
            double r = h.s * (0.12 + 2.15 * grow);
            band(c, o, b[0], b[1], r, h.s * (0.2 + 0.55 * (1.0F - k)), h.c0, out);
            float after = clamp((k - 0.16F) / 0.84F);
            if (after > 0.0F) {
               band(
                  c,
                  o,
                  b[0],
                  b[1],
                  h.s * (0.1 + 1.45 * (1.0 - Math.pow(1.0F - after, 3.0))),
                  h.s * 0.22 * (1.0F - k) + 0.03,
                  h.c1,
                  (float)Math.pow(1.0F - after, 1.4) * 0.8F
               );
            }

            float late = clamp((k - 0.09F) / 0.91F);
            if (late > 0.0F) {
               band(
                  c,
                  o,
                  new Vec3d(1.0, 0.0, 0.0),
                  new Vec3d(0.0, 0.0, 1.0),
                  h.s * (0.1 + 1.65 * (1.0 - Math.pow(1.0F - late, 3.0))),
                  h.s * 0.34 * (1.0F - k) + 0.04,
                  h.c1,
                  out * 0.75F
               );
            }

            for (int ixx = 0; ixx < 28; ixx++) {
               double a = (Math.PI * 2) * ixx / 28.0 + age * (ixx % 2 == 0 ? 2.4 : 2.4);
               Vec3d d = turn(b[0], b[1], a);
               double r0 = r * 1.05;
               double len = h.s * (ixx % 7 == 0 ? 0.22 : 0.09) * out;
               c.ribbon(
                  o.add(d.multiply(r0)),
                  o.add(d.multiply(r0 + len)),
                  0.018F * h.s,
                  0.01F * h.s,
                  Colors.fade(-1, out),
                  Colors.fade(h.c0, out * 0.6F)
               );
            }

            for (int ix = 0; ix < 4; ix++) {
               Vec3d q = o.add(turn(b[0], b[1], (Math.PI * 2) * ix / 4.0 - age * 3.2).multiply(r));
               c.sprite(Sprite.STAR, q.x, q.y, q.z, 0.42F * h.s * out, age * 5.0F, Colors.fade(Colors.mixWhite(h.c0, 0.6F), out));
            }
         }
      );
   }

   private static void sonic(HitScenes.Hit h) {
      Vec3d axis = h.toward.multiply(-1.0);
      Vec3d o = h.at;
      Vec3d[] b = Shapes.basis(axis);
      flash(o, 0.9F * h.s, h.c0);
      show(
         0.62F,
         (c, age, k, dt) -> {
            for (int i = 0; i < 6; i++) {
               float t = range(age, i * 0.045F, 0.3F + i * 0.055F);
               if (!(t <= 0.0F) && !(t >= 1.0F)) {
                  Vec3d q = o.add(axis.multiply((-0.25 + i * 0.4 + 0.35 * t) * h.s));
                  band(
                     c,
                     q,
                     b[0],
                     b[1],
                     h.s * (0.22 + 0.21 * i) * (0.55 + 0.75 * Easing.outCubic(t)),
                     h.s * 0.24,
                     i % 2 == 0 ? h.c0 : h.c1,
                     (float)Math.pow(1.0F - t, 0.9)
                  );
               }
            }

            float a = 1.0F - k;

            for (int i = 0; i < 10; i++) {
               Vec3d d = turn(b[0], b[1], (Math.PI * 2) * i / 10.0 + 0.3).multiply(h.s * (0.18 + 0.1 * (i % 3)));
               double from = -0.3 + 3.0 * Easing.outCubic(k) - 0.7;
               double to = from + 0.7 + 0.2 * (i % 2);
               c.ribbon(
                  o.add(d).add(axis.multiply(from * h.s)),
                  o.add(d.multiply(1.5)).add(axis.multiply(to * h.s)),
                  0.003F,
                  0.016F * h.s,
                  Colors.fade(h.c0, 0.0F),
                  Colors.fade(-1, a * 0.8F)
               );
            }
         }
      );
   }

   private static void saturn(HitScenes.Hit h) {
      Vec3d o = h.at.add(h.toward.multiply(0.3 * h.s));
      int planet = h.own(-15253);
      int ring = h.themed ? -5704 : h.c1;
      double lean = rnd(0.35, 0.6) * (R.nextBoolean() ? 1 : -1);
      Vec3d side = Shapes.basis(h.toward)[0];
      Vec3d axis = UP.multiply(Math.cos(lean)).add(side.multiply(Math.sin(lean))).normalize();
      Vec3d[] b = Shapes.basis(axis);
      flash(o, 0.8F * h.s, planet);
      Shapes.later(
         0.52F,
         () -> {
            flash(o, 0.8F * h.s, ring);

            for (int i = 0; i < Math.round(20.0F * h.amount); i++) {
               Vec3d d = turn(b[0], b[1], (Math.PI * 2) * i / 20.0).multiply(rnd(2.6, 4.4)).add(0.0, rnd(0.6, 2.2), 0.0);
               Debris.spawn(Debris.Kind.CUBE)
                  .at(o.x, o.y, o.z)
                  .vel(d.x, d.y, d.z)
                  .size(rndf(0.02, 0.045) * h.s)
                  .color(i % 3 == 0 ? planet : ring)
                  .life(rndf(1.2, 2.2))
                  .bounce(0.4F)
                  .glow();
            }
         }
      );
      show(0.72F, (c, age, k, dt) -> {
         float in = Easing.outBack(range(age, 0.0F, 0.16F));
         float out = 1.0F - range(age, 0.5F, 0.62F);
         double r = 0.27 * h.s * in * out;
         if (r > 0.01) {
            ball(c, o, r, planet, age * 2.2);
         }

         float a = in * (1.0F - range(age, 0.54F, 0.72F));
         double open = 1.0 + 1.6 * Easing.outCubic(range(age, 0.52F, 0.72F));
         band(c, o, b[0], b[1], 0.74 * h.s * in * open, 0.2 * h.s, ring, a);
         band(c, o, b[0], b[1], 0.5 * h.s * in * open, 0.08 * h.s, planet, a * 0.8F);
         circle(c, o, b[0], b[1], 0.84 * h.s * in * open, 0.01F * h.s, Colors.fade(ring, a));

         for (int i = 0; i < 16; i++) {
            Vec3d q = o.add(turn(b[0], b[1], (Math.PI * 2) * i / 16.0 + age * (7 + i % 3)).multiply((0.62 + 0.05 * (i % 4)) * h.s * in * open));
            c.cube(q.x, q.y, q.z, 0.02F * h.s * (1.0F + i % 3 * 0.35F) * a, age * 6.0F + i, i, i % 4 == 0 ? -1 : ring);
         }

         c.sprite(Sprite.GLOW, o.x, o.y, o.z, 0.95F * h.s * a, 0.0F, Colors.fade(planet, 0.4F * a));
      });
   }

   private static void ball(Shapes.Ctx c, Vec3d o, double r, int color, double spin) {
      int rows = 7;
      int cols = 12;

      for (int i = 0; i < rows; i++) {
         double t0 = Math.PI * i / rows;
         double t1 = Math.PI * (i + 1) / rows;
         double y0 = Math.cos(t0) * r;
         double y1 = Math.cos(t1) * r;
         double q0 = Math.sin(t0) * r;
         double q1 = Math.sin(t1) * r;
         float light = 0.55F + 0.45F * (float)(Math.cos((t0 + t1) / 2.0) * 0.5 + 0.5);
         int tint = Colors.brightness(i % 3 == 1 ? Colors.mixWhite(color, 0.35F) : (i % 3 == 2 ? Colors.brightness(color, 0.8F) : color), light);

         for (int j = 0; j < cols; j++) {
            double a0 = (Math.PI * 2) * j / cols + spin;
            double a1 = (Math.PI * 2) * (j + 1) / cols + spin;
            int col = Colors.brightness(tint, 0.88F + 0.12F * (j % 3 == 0 ? 0 : 1));
            c.quad(
               o.x + Math.cos(a0) * q0,
               o.y + y0,
               o.z + Math.sin(a0) * q0,
               o.x + Math.cos(a1) * q0,
               o.y + y0,
               o.z + Math.sin(a1) * q0,
               o.x + Math.cos(a1) * q1,
               o.y + y1,
               o.z + Math.sin(a1) * q1,
               o.x + Math.cos(a0) * q1,
               o.y + y1,
               o.z + Math.sin(a0) * q1,
               col
            );
         }
      }
   }

   private static void nova(HitScenes.Hit h) {
      Vec3d o = h.at;

      for (int i = 0; i < 16; i++) {
         Vec3d d = any();
         Vec3d from = o.add(d.multiply(0.9 * h.s));
         Fx.spawn()
            .at(from.x, from.y, from.z)
            .vel(-d.x * 8.0 * h.s, -d.y * 8.0 * h.s, -d.z * 8.0 * h.s)
            .drag(1.0F)
            .sprite(Sprite.SPARK)
            .size(0.018F * h.s)
            .streak(0.16F)
            .life(0.11F)
            .color(h.c0)
            .fade(0.0F, 0.2F);
      }

      Shapes.later(0.1F, () -> {
         flash(o, 1.7F * h.s, h.c0);

         for (int i = 0; i < Math.round(26.0F * h.amount); i++) {
            spark(o, any().multiply(rnd(4.0, 8.0) * h.s), 0.02F * h.s, rndf(0.3, 0.6), i % 2 == 0 ? h.c0 : h.c1);
         }
      });
      Vec3d[] axes = new Vec3d[]{any(), any(), any()};
      show(0.7F, (c, age, k, dt) -> {
         float t = range(age, 0.1F, 0.7F);
         if (!(t <= 0.0F)) {
            float out = (float)Math.pow(1.0F - t, 1.5);
            double r = h.s * (0.15 + 1.45 * (1.0 - Math.pow(1.0F - t, 3.0)));
            Vec3d eye = c.cam.subtract(o).normalize();
            Vec3d[] b = Shapes.basis(eye);
            band(c, o, b[0], b[1], r, r * 0.5, h.c0, out);
            c.sprite(Sprite.GLOW, o.x, o.y, o.z, (float)r * 1.5F, 0.0F, Colors.fade(h.c1, 0.35F * out));

            for (int i = 0; i < 3; i++) {
               Vec3d[] q = Shapes.basis(axes[i]);
               circle(c, o, q[0], q[1], r * 0.985, 0.01F * h.s, Colors.fade(i == 1 ? h.c1 : h.c0, out * 0.8F));
            }

            c.sprite(Sprite.STAR, o.x, o.y, o.z, 1.5F * h.s * (1.0F - t) * (1.0F - t), age * 2.5F, Colors.fade(-1, out));
         }
      });
   }

   private static void magicCircle(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at.add(h.toward.multiply(0.22));
      int seed = R.nextInt(1000);
      flash(o, 0.7F * h.s, h.c0);
      Shapes.later(
         0.5F,
         () -> {
            flash(o, 1.1F * h.s, h.c1);

            for (int i = 0; i < Math.round(18.0F * h.amount); i++) {
               Vec3d d = turn(b[0], b[1], R.nextDouble() * (Math.PI * 2));
               Vec3d v = d.multiply(rnd(2.0, 5.0) * h.s).add(h.toward.multiply(rnd(0.0, 1.5)));
               Fx.spawn()
                  .at(o.x + d.x * 0.4 * h.s, o.y + d.y * 0.4 * h.s, o.z + d.z * 0.4 * h.s)
                  .vel(v.x, v.y, v.z)
                  .drag(0.9F)
                  .gravity(2.0F)
                  .sprite(i % 2 == 0 ? Sprite.SHARD : Sprite.GLINT)
                  .size(0.11F * h.s, 0.0F)
                  .life(rndf(0.35, 0.6))
                  .color(i % 3 == 0 ? h.c1 : h.c0)
                  .spin(R.nextFloat() * 6.0F, rndf(-6.0, 6.0));
            }
         }
      );
      show(
         0.62F,
         (c, age, k, dt) -> {
            float in = Easing.outBack(range(age, 0.0F, 0.17F));
            float out = 1.0F - range(age, 0.5F, 0.62F);
            float close = Easing.smooth(range(age, 0.36F, 0.5F));
            double r = 0.88 * h.s * in * (1.0 - 0.35 * close) * (1.0 + 0.9 * (1.0F - out));
            int main = Colors.fade(h.c0, out);
            int pale = Colors.fade(Colors.mixWhite(h.c0, 0.6F), out);
            int second = Colors.fade(h.c1, out);
            circle(c, o, b[0], b[1], r, 0.016F * h.s, pale);
            circle(c, o, b[0], b[1], r * 0.86, 0.009F * h.s, main);
            circle(c, o, b[0], b[1], r * 0.5, 0.01F * h.s, second);

            for (int q = 0; q < 2; q++) {
               double turned = age * (q == 0 ? 3.4 : -3.4) * (1.0F + 2.0F * close);

               for (int i = 0; i < 4; i++) {
                  Vec3d p0 = o.add(turn(b[0], b[1], turned + i * Math.PI / 2.0 + q * Math.PI / 4.0).multiply(r * 0.86));
                  Vec3d p1 = o.add(turn(b[0], b[1], turned + (i + 1) * Math.PI / 2.0 + q * Math.PI / 4.0).multiply(r * 0.86));
                  line(c, p0, p1, 0.009F * h.s, 0.009F * h.s, q == 0 ? main : second, q == 0 ? pale : second);
               }
            }

            for (int i = 0; i < 10; i++) {
               double a = (Math.PI * 2) * i / 10.0 - age * 1.8;
               Vec3d d = turn(b[0], b[1], a);
               Vec3d side = turn(b[0], b[1], a + (Math.PI / 2));
               KillScenes.glyph(c, seed + i, o.add(d.multiply(r * 0.93)), side, d, (float)(r * 0.1), 0.006F * h.s, pale);
            }

            c.sprite(Sprite.GLOW, o.x, o.y, o.z, (float)r * 1.5F, 0.0F, Colors.fade(h.c0, 0.32F * out));
            c.sprite(
               Sprite.STAR,
               o.x,
               o.y,
               o.z,
               (float)r * (0.45F + 0.9F * close),
               age * 3.0F,
               Colors.fade(-1, out * (0.35F + 0.65F * close))
            );
         }
      );
   }

   private static void vortex(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at.add(h.toward.multiply(0.12));
      Shapes.later(0.3F, () -> {
         flash(o, 1.4F * h.s, h.c0);

         for (int i = 0; i < Math.round(22.0F * h.amount); i++) {
            Vec3d d = turn(b[0], b[1], R.nextDouble() * (Math.PI * 2));
            spark(o, d.multiply(rnd(4.0, 8.0) * h.s), 0.02F * h.s, rndf(0.25, 0.5), i % 2 == 0 ? h.c0 : h.c1);
         }
      });
      show(0.66F, (c, age, k, dt) -> {
         float t = range(age, 0.0F, 0.3F);
         if (t < 1.0F) {
            for (int arm = 0; arm < 5; arm++) {
               Vec3d from = null;

               for (int i = 0; i <= 18; i++) {
                  double u = i / 18.0;
                  double r = h.s * (0.08 + 1.15 * u) * (1.0 - 0.85 * t * t);
                  double a = (Math.PI * 2) * arm / 5.0 + u * 2.6 - t * 7.5;
                  Vec3d p = o.add(turn(b[0], b[1], a).multiply(r));
                  if (from != null) {
                     float w = 0.035F * h.s * (float)Math.sin(Math.PI * Math.min(1.0, u + 0.08));
                     float al = Math.min(1.0F, t * 5.0F) * (1.0F - (float)u * 0.5F);
                     line(c, from, p, w, w, Colors.fade(arm % 2 == 0 ? h.c0 : h.c1, al), Colors.fade(Colors.mixWhite(arm % 2 == 0 ? h.c0 : h.c1, 0.55F), al));
                  }

                  from = p;
               }
            }

            c.solid(Sprite.GLOW, o.x, o.y, o.z, 0.45F * h.s * t, 0.0F, Colors.fade(-16316913, 0.8F * t));
            c.sprite(Sprite.CORE, o.x, o.y, o.z, 0.3F * h.s * t, 0.0F, Colors.fade(-1, t));
         } else {
            float q = range(age, 0.3F, 0.66F);
            band(c, o, b[0], b[1], h.s * (0.1 + 1.55 * Easing.outCubic(q)), h.s * 0.42 * (1.0F - q) + 0.03, h.c0, (float)Math.pow(1.0F - q, 1.4));
         }
      });
   }

   private static void galaxy(HitScenes.Hit h) {
      double lean = rnd(0.55, 0.85);
      Vec3d side = Shapes.basis(h.toward)[0];
      Vec3d axis = h.toward.multiply(Math.cos(lean)).add(UP.multiply(Math.sin(lean))).normalize();
      Vec3d[] b = Shapes.basis(axis);
      Vec3d o = h.at.add(h.toward.multiply(0.15));
      int core = -2858;
      int a0 = h.own(-7362305);
      int a1 = h.themed ? -2061313 : h.c1;
      int n = Math.min(220, Math.round(150.0F * h.amount));
      float[] seed = new float[n * 3];

      for (int i = 0; i < seed.length; i++) {
         seed[i] = R.nextFloat();
      }

      flash(o, 0.6F * h.s, a0);
      show(
         1.05F,
         (c, age, k, dt) -> {
            float in = Easing.outCubic(range(age, 0.0F, 0.28F));
            float out = 1.0F - Easing.smooth(range(age, 0.55F, 1.05F));
            double open = in * (1.0 + 0.35 * k);

            for (int ix = 0; ix < n; ix++) {
               double u = Math.pow((ix + 0.5) / n, 0.8);
               double a = ix % 2 * Math.PI + u * 5.4 + age * (5.2 - 3.2 * u) + (seed[ix * 3] - 0.5) * 0.65;
               double r = h.s * (0.05 + 1.12 * u) * open;
               double up = (seed[ix * 3 + 1] - 0.5) * 0.16 * h.s * (1.0 - u);
               Vec3d p = o.add(turn(b[0], b[1], a).multiply(r)).add(axis.multiply(up));
               int col = u < 0.25 ? Colors.lerp(core, a0, (float)u * 4.0F) : Colors.lerp(a0, a1, (float)(u - 0.25) / 0.75F);
               float tw = 0.6F + 0.4F * (float)Math.sin(age * 16.0F + seed[ix * 3 + 2] * 40.0F);
               c.sprite(
                  ix % 6 == 0 ? Sprite.GLINT : Sprite.DOT,
                  p.x,
                  p.y,
                  p.z,
                  h.s * (ix % 6 == 0 ? 0.135F : 0.052F) * (0.7F + 0.6F * seed[ix * 3 + 2]),
                  0.0F,
                  Colors.fade(Colors.mixWhite(col, 0.3F), out * tw)
               );
               if (ix % 4 == 0) {
                  c.sprite(Sprite.GLOW, p.x, p.y, p.z, h.s * 0.36F, 0.0F, Colors.fade(col, 0.22F * out));
               }
            }

            c.sprite(Sprite.GLOW, o.x, o.y, o.z, 0.42F * h.s * in, 0.0F, Colors.fade(core, 0.5F * out));
            c.sprite(Sprite.CORE, o.x, o.y, o.z, 0.13F * h.s * in, 0.0F, Colors.fade(-1, out));
         }
      );
   }

   private static void cut(Shapes.Ctx c, Vec3d a, Vec3d b, Vec3d bow, float width, float from, float to, int glow, int core, int dark) {
      int n = 16;
      Vec3d last = null;
      float w0 = 0.0F;

      for (int i = 0; i <= n; i++) {
         float u = from + (to - from) * i / n;
         Vec3d p = a.lerp(b, u).add(bow.multiply(Math.sin(Math.PI * u)));
         float w = width * (float)Math.pow(Math.sin(Math.PI * u), 0.8);
         if (last != null) {
            c.ribbon(last, p, w0 * 3.6F, w * 3.6F, Colors.fade(glow, 0.36F), Colors.fade(glow, 0.36F));
            c.ribbon(last, p, w0 * 1.5F, w * 1.5F, Colors.fade(glow, 0.8F), Colors.fade(glow, 0.8F));
            c.ribbon(last, p, w0 * 0.7F, w * 0.7F, core, core);
         }

         last = p;
         w0 = w;
      }
   }

   private static void claws(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at.add(h.toward.multiply(0.1));
      int side = R.nextBoolean() ? 1 : -1;
      double lean = 0.95 + rnd(-0.15, 0.15);
      Vec3d along = b[0]
         .multiply(side * Math.cos(lean))
         .add(b[1].multiply(b[1].y > 0.0 ? -Math.sin(lean) : Math.sin(lean)))
         .normalize();
      Vec3d across = along.crossProduct(h.toward).normalize();
      int red = h.own(-52408);
      int hot = Colors.mixWhite(red, 0.75F);
      flash(o, 0.6F * h.s, red);

      for (int i = 0; i < 3; i++) {
         int n = i;
         Shapes.later(
            0.035F * i,
            () -> {
               for (int j = 0; j < Math.round(7.0F * h.amount); j++) {
                  Vec3d p = o.add(across.multiply((n - 1) * 0.27 * h.s)).add(along.multiply(rnd(-0.6, 0.6) * h.s));
                  spark(
                     p,
                     along.multiply(rnd(2.0, 5.0)).add(across.multiply(rnd(-1.6, 1.6))).add(h.toward.multiply(rnd(0.0, 1.5))),
                     0.018F * h.s,
                     rndf(0.25, 0.5),
                     red
                  );
               }
            }
         );
      }

      show(
         0.58F,
         (c, age, k, dt) -> {
            for (int ix = 0; ix < 4; ix++) {
               float t = age - 0.035F * ix;
               if (!(t <= 0.0F)) {
                  float in = Easing.outCubic(range(t, 0.0F, 0.1F));
                  float out = 1.0F - Easing.smooth(range(t, 0.2F, 0.5F));
                  double off = (ix - 1.5) * 0.24 * h.s;
                  double half = (ix != 0 && ix != 3 ? 0.86 : 0.62) * h.s;
                  Vec3d m = o.add(across.multiply(off)).add(h.toward.multiply(0.03 * ix));
                  cut(
                     c,
                     m.subtract(along.multiply(half)),
                     m.add(along.multiply(half)),
                     across.multiply(0.13 * h.s),
                     0.05F * h.s * (0.35F + 0.65F * out),
                     0.0F,
                     in,
                     Colors.fade(red, out),
                     Colors.fade(hot, out),
                     0
                  );
               }
            }
         }
      );
   }

   private static void crossSlash(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at.add(h.toward.multiply(0.12));
      int hot = Colors.mixWhite(h.c0, 0.8F);
      double tilt = rnd(-0.18, 0.18);
      Shapes.later(0.15F, () -> {
         flash(o, 1.5F * h.s, h.c0);

         for (int i = 0; i < Math.round(20.0F * h.amount); i++) {
            Vec3d d = turn(b[0], b[1], i % 4 * Math.PI / 2.0 + (Math.PI / 4) + tilt + rnd(-0.22, 0.22));
            spark(o, d.multiply(rnd(4.0, 10.0) * h.s), 0.022F * h.s, rndf(0.25, 0.5), i % 2 == 0 ? h.c0 : h.c1);
         }
      });
      show(
         0.62F,
         (c, age, k, dt) -> {
            for (int i = 0; i < 2; i++) {
               float t = age - 0.075F * i;
               if (!(t <= 0.0F)) {
                  float in = Easing.outCubic(range(t, 0.0F, 0.09F));
                  float out = 1.0F - Easing.smooth(range(t, 0.22F, 0.54F));
                  Vec3d d = turn(b[0], b[1], (Math.PI / 4) + i * Math.PI / 2.0 + tilt);
                  Vec3d side = turn(b[0], b[1], (Math.PI * 3.0 / 4.0) + i * Math.PI / 2.0 + tilt);
                  double half = h.s * (1.25 + 0.3 * k);
                  cut(
                     c,
                     o.subtract(d.multiply(half)),
                     o.add(d.multiply(half)),
                     side.multiply(0.1 * h.s),
                     0.07F * h.s * (0.25F + 0.75F * out),
                     0.0F,
                     in,
                     Colors.fade(i == 0 ? h.c0 : h.c1, out),
                     Colors.fade(hot, out),
                     0
                  );
               }
            }

            float q = range(age, 0.15F, 0.62F);
            if (q > 0.0F) {
               band(c, o, b[0], b[1], h.s * (0.1 + 1.25 * Easing.outCubic(q)), 0.2 * h.s * (1.0F - q) + 0.02, h.c1, (float)Math.pow(1.0F - q, 1.6) * 0.8F);
               c.sprite(Sprite.GLINT, o.x, o.y, o.z, 1.3F * h.s * (1.0F - q), age * 1.4F, Colors.fade(-1, 1.0F - q));
            }
         }
      );
   }

   private static void blackFlash(HitScenes.Hit h) {
      Vec3d o = h.at.add(h.toward.multiply(0.1));
      int red = h.own(-57539);
      int hot = Colors.mixWhite(red, 0.7F);
      Vec3d[] b = Shapes.basis(h.toward);
      long seed = R.nextLong();
      flash(o, 1.0F * h.s, red);

      for (int i = 0; i < Math.round(16.0F * h.amount); i++) {
         spark(o, any().multiply(rnd(3.0, 8.0) * h.s), 0.02F * h.s, rndf(0.25, 0.5), red);
      }

      show(
         0.46F,
         (c, age, k, dt) -> {
            int frame = (int)(age / 0.05F);
            Random r = new Random(seed * 31L + frame * -7046029254386353131L);
            float out = 1.0F - k * k;
            float reach = h.s * (0.55F + 0.9F * Easing.outCubic(Math.min(1.0F, k * 2.4F)));

            for (int ix = 0; ix < 9; ix++) {
               double a = (Math.PI * 2) * ix / 9.0 + r.nextDouble() * 0.5;
               Vec3d d = turn(b[0], b[1], a).add(h.toward.multiply(r.nextDouble() * 0.5 - 0.15));
               Vec3d p = o;
               double len = reach * (0.55 + 0.6 * r.nextDouble());
               int n = 6;

               for (int j = 1; j <= n; j++) {
                  double u = (double)j / n;
                  Vec3d q = o.add(d.multiply(len * u))
                     .add(turn(b[0], b[1], a + (Math.PI / 2)).multiply((r.nextDouble() - 0.5) * 0.3 * h.s * (j == n ? 0.3 : 1.0)));
                  float w = 0.055F * h.s * (float)(1.0 - u * 0.85) * out;
                  c.ribbon(p, q, w * 3.4F, w * 3.0F, Colors.fade(red, 0.5F * out), Colors.fade(red, 0.5F * out));
                  c.ribbon(p, q, w * 1.35F, w * 1.2F, Colors.fade(hot, out), Colors.fade(hot, out));
                  ink(c, p, q, w * 0.95F, w * 0.75F, -16448760);
                  p = q;
               }
            }

            float burst = Easing.outBack(Math.min(1.0F, k * 4.0F)) * out;
            spikes(c, o, 0.44F * h.s * burst, 0.17F * h.s * burst, 9, seed, -16448760, 0.02);
            c.sprite(Sprite.GLOW, o.x, o.y, o.z, 1.25F * h.s * burst, 0.0F, Colors.fade(red, 0.55F * out));
         }
      );
   }

   private static void ink(Shapes.Ctx c, Vec3d a, Vec3d b, float w0, float w1, int color) {
      Vec3d side = b.subtract(a).crossProduct(c.cam.subtract(a));
      if (!(side.lengthSquared() < 1.0E-9)) {
         side = side.normalize();
         Vec3d near = c.cam.subtract(a).normalize().multiply(0.02);
         Vec3d p = a.add(near);
         Vec3d q = b.add(near);
         Vec3d s0 = side.multiply(w0);
         Vec3d s1 = side.multiply(w1);
         c.quad(
            p.x - s0.x,
            p.y - s0.y,
            p.z - s0.z,
            p.x + s0.x,
            p.y + s0.y,
            p.z + s0.z,
            q.x + s1.x,
            q.y + s1.y,
            q.z + s1.z,
            q.x - s1.x,
            q.y - s1.y,
            q.z - s1.z,
            color
         );
      }
   }

   private static void spikes(Shapes.Ctx c, Vec3d o, float outer, float inner, int n, long seed, int color, double nearer) {
      if (!(outer < 0.01F)) {
         Random r = new Random(seed);
         Vec3d m = o.add(c.cam.subtract(o).normalize().multiply(nearer));
         Vec3d right = new Vec3d(c.right.x, c.right.y, c.right.z);
         Vec3d up = new Vec3d(c.up.x, c.up.y, c.up.z);
         double turn = r.nextDouble();

         for (int i = 0; i < n; i++) {
            double a = (Math.PI * 2) * (i + turn) / n;
            double step = Math.PI / n;
            Vec3d tip = m.add(turn(right, up, a).multiply(outer * (0.78 + 0.34 * r.nextDouble())));
            Vec3d l = m.add(turn(right, up, a - step).multiply(inner));
            Vec3d q = m.add(turn(right, up, a + step).multiply(inner));
            c.quad(
               m.x,
               m.y,
               m.z,
               l.x,
               l.y,
               l.z,
               tip.x,
               tip.y,
               tip.z,
               q.x,
               q.y,
               q.z,
               color
            );
         }
      }
   }

   private static void comic(HitScenes.Hit h) {
      String[] words = Lang.get("wifi.hit.comic").split("\\|");
      String word = words[R.nextInt(words.length)];
      Vec3d o = h.at.add(h.toward.multiply(0.35)).add(rnd(-0.2, 0.2), rnd(0.0, 0.35), rnd(-0.2, 0.2));
      long seed = R.nextLong();
      int[][] sets = new int[][]{{-11474, -42454}, {-41585, -8770599}, {-12133889, -14264352}, {-6559670, -14770598}};
      int[] set = h.themed
         ? sets[R.nextInt(sets.length)]
         : new int[]{Colors.withAlpha(Colors.mixWhite(h.c0, 0.25F), 255), Colors.withAlpha(Colors.brightness(h.c1, 0.7F), 255)};

      for (int i = 0; i < Math.round(12.0F * h.amount); i++) {
         Vec3d d = any().multiply(rnd(2.0, 5.0));
         Fx.spawn()
            .at(o.x, o.y, o.z)
            .vel(d.x, d.y, d.z)
            .drag(0.88F)
            .gravity(5.0F)
            .additive(false)
            .sprite(i % 2 == 0 ? Sprite.STAR : Sprite.DISC)
            .size(0.11F * h.s, 0.0F)
            .life(rndf(0.35, 0.6))
            .color(set[i % 2])
            .fade(0.0F, 0.3F);
      }

      show(0.8F, (c, age, k, dt) -> {
         float pop = Easing.outBack(range(age, 0.0F, 0.13F)) * (1.0F - Easing.smooth(range(age, 0.62F, 0.8F)));
         float throb = 1.0F + 0.06F * (float)Math.sin(age * 38.0F) * (1.0F - k);
         float w = h.s * pop * throb * (0.85F + 0.07F * word.length());
         spikes(c, o, 0.74F * w, 0.46F * w, 13, seed, -15396838, 0.0);
         spikes(c, o, 0.66F * w, 0.41F * w, 13, seed, set[1], 0.02);
         spikes(c, o, 0.52F * w, 0.33F * w, 13, seed, set[0], 0.04);
         spikes(c, o, 0.36F * w, 0.24F * w, 11, seed + 1L, -1046, 0.06);
         Vec3d near = o.add(c.cam.subtract(o).normalize().multiply(0.1));
         c.text(Fonts.DISPLAY, word, near.x, near.y, near.z, 0.4F * h.s * pop * throb, -1);
      });
   }

   private static void fireworks(HitScenes.Hit h) {
      int bursts = Math.max(2, Math.round(4.0F * h.amount));
      Vec3d m = h.middle();

      for (int i = 0; i < Math.min(8, bursts); i++) {
         double a = rnd(0.0, Math.PI * 2);
         double r = i == 0 ? 0.0 : rnd(0.5, 1.0) * h.s;
         Vec3d p = i == 0 ? h.at : m.add(Math.cos(a) * r, rnd(-0.1, 0.9) * h.s, Math.sin(a) * r);
         int col = h.themed ? Colors.hsv(R.nextFloat(), 0.62F, 1.0F, 255) : (i % 2 == 0 ? h.c0 : h.c1);
         Shapes.later(
            0.1F * i,
            () -> {
               flash(p, 1.3F * h.s, col);

               for (int j = 0; j < 40; j++) {
                  Vec3d v = any().multiply(rnd(3.6, 4.6) * h.s);
                  Fx.spawn()
                     .at(p.x, p.y, p.z)
                     .vel(v.x, v.y + 0.5, v.z)
                     .drag(0.88F)
                     .gravity(3.2F)
                     .sprite(Sprite.SPARK)
                     .size(0.034F * h.s)
                     .streak(0.2F)
                     .life(rndf(0.5, 0.85))
                     .color(j % 4 == 0 ? -1 : Colors.mixWhite(col, 0.25F), col)
                     .fade(0.0F, 0.5F)
                     .flicker(0.3F);
                  if (j % 3 == 0) {
                     Fx.spawn()
                        .at(p.x, p.y, p.z)
                        .vel(v.x * 0.8, v.y * 0.8 + 0.4, v.z * 0.8)
                        .drag(0.88F)
                        .gravity(2.4F)
                        .sprite(Sprite.GLINT)
                        .size(0.17F * h.s, 0.0F)
                        .life(rndf(0.6, 1.0))
                        .color(Colors.mixWhite(col, 0.5F))
                        .flicker(0.8F);
                  }
               }
            }
         );
      }
   }

   private static void glitch(HitScenes.Hit h) {
      Vec3d m = h.middle();
      double tall = Math.max(0.6, h.target.getHeight());
      double wide = Math.max(0.4, h.target.getWidth());
      int[] cols = h.themed ? new int[]{-16715521, -54314, -4022} : new int[]{h.c0, h.c1, -1};
      long seed = R.nextLong();
      flash(h.at, 0.6F * h.s, cols[0]);

      for (int i = 0; i < Math.round(14.0F * h.amount); i++) {
         Vec3d v = any().multiply(rnd(1.5, 4.0));
         Fx.spawn()
            .at(h.at.x, h.at.y, h.at.z)
            .vel(v.x, v.y, v.z)
            .drag(0.82F)
            .sprite(Sprite.SQUARE)
            .size(rndf(0.03, 0.07) * h.s)
            .life(rndf(0.2, 0.45))
            .color(cols[i % 3])
            .fade(0.0F, 0.2F)
            .flicker(0.9F);
      }

      show(
         0.42F,
         (c, age, k, dt) -> {
            int frame = (int)(age / 0.045F);
            Random r = new Random(seed * 31L + frame * -7046029254386353131L);
            if (frame % 5 != 3) {
               Vec3d right = new Vec3d(c.right.x, c.right.y, c.right.z);
               Vec3d near = c.cam.subtract(m).normalize().multiply(wide * 0.75);
               float out = 1.0F - k;

               for (int ix = 0; ix < 16; ix++) {
                  double y = (r.nextDouble() - 0.5) * tall * 1.1;
                  double hh = (0.018 + 0.075 * r.nextDouble()) * h.s;
                  double half = wide * (0.25 + 0.75 * r.nextDouble()) * h.s;
                  double off = (r.nextDouble() - 0.5) * 0.9 * wide;

                  for (int q = 0; q < 2; q++) {
                     Vec3d o = m.add(near).add(0.0, y, 0.0).add(right.multiply(off + (q == 0 ? -0.05 : 0.05) * h.s));
                     Vec3d a = o.subtract(right.multiply(half));
                     Vec3d b = o.add(right.multiply(half));
                     int col = Colors.fade(cols[(ix + q) % 3], (0.45F + 0.55F * r.nextFloat()) * out);
                     c.glowQuad(
                        a.add(0.0, -hh, 0.0),
                        b.add(0.0, -hh, 0.0),
                        b.add(0.0, hh, 0.0),
                        a.add(0.0, hh, 0.0),
                        col,
                        col,
                        col,
                        col
                     );
                  }
               }
            }
         }
      );
   }

   private static void bloom(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at.add(h.toward.multiply(0.12));
      int in = h.own(-15386);
      int tip = h.themed ? -36936 : h.c1;
      flash(o, 0.7F * h.s, in);

      for (int i = 0; i < Math.round(10.0F * h.amount); i++) {
         Vec3d d = turn(b[0], b[1], R.nextDouble() * (Math.PI * 2)).multiply(rnd(1.0, 2.4)).add(h.toward.multiply(rnd(0.3, 1.4)));
         Fx.spawn()
            .at(o.x, o.y, o.z)
            .vel(d.x, d.y + 0.6, d.z)
            .drag(0.92F)
            .gravity(1.3F)
            .additive(false)
            .sprite(Sprite.PETAL)
            .size(rndf(0.05, 0.09) * h.s)
            .life(rndf(0.7, 1.2))
            .color(i % 2 == 0 ? in : tip)
            .spin(R.nextFloat() * 6.0F, rndf(-5.0, 5.0))
            .fade(0.05F, 0.4F);
      }

      show(0.95F, (c, age, k, dt) -> {
         float out = 1.0F - Easing.smooth(range(age, 0.58F, 0.95F));

         for (int layer = 0; layer < 3; layer++) {
            float open = Easing.outBack(range(age, layer * 0.05F, 0.3F + layer * 0.06F));
            int n = layer == 2 ? 5 : 8;
            double len = h.s * (layer == 0 ? 1.0 : (layer == 1 ? 0.74 : 0.44)) * (0.3 + 0.7 * open);
            double wide = len * (layer == 2 ? 0.3 : 0.25);
            double fold = (1.0F - open) * 1.25 + layer * 0.24;

            for (int ix = 0; ix < n; ix++) {
               double a = (Math.PI * 2) * (ix + layer * 0.5) / n + (layer % 2 == 0 ? age : -age) * 0.55;
               Vec3d dx = turn(b[0], b[1], a);
               Vec3d side = turn(b[0], b[1], a + (Math.PI / 2));
               Vec3d f = dx.multiply(Math.cos(fold)).add(h.toward.multiply(Math.sin(fold)));
               Vec3d p0 = o.add(f.multiply(len * 0.06));
               Vec3d pm = o.add(f.multiply(len * 0.55)).add(h.toward.multiply(len * 0.06));
               Vec3d pt = o.add(f.multiply(len));
               Vec3d l = pm.subtract(side.multiply(wide));
               Vec3d q = pm.add(side.multiply(wide));
               int c0 = Colors.fade(in, 0.3F * out);
               int cm = Colors.fade(in, 0.24F * out);
               int ct = Colors.fade(tip, 0.62F * out);
               int ce = Colors.fade(tip, 0.2F * out);
               c.glowQuad(p0, l, pm, pm, c0, ce, cm, cm);
               c.glowQuad(p0, pm, q, q, c0, cm, ce, ce);
               c.glowQuad(l, pt, pm, pm, ce, ct, cm, cm);
               c.glowQuad(q, pm, pt, pt, ce, cm, ct, ct);
               int edge = Colors.fade(Colors.mixWhite(tip, 0.45F), 0.9F * out);
               c.ribbon(p0, l, 0.006F * h.s, 0.01F * h.s, Colors.fade(edge, 0.3F), edge);
               c.ribbon(p0, q, 0.006F * h.s, 0.01F * h.s, Colors.fade(edge, 0.3F), edge);
               c.ribbon(l, pt, 0.01F * h.s, 0.005F * h.s, edge, edge);
               c.ribbon(q, pt, 0.01F * h.s, 0.005F * h.s, edge, edge);
            }
         }

         c.sprite(Sprite.CORE, o.x, o.y, o.z, 0.24F * h.s * out, 0.0F, Colors.fade(-2360, out));
         c.sprite(Sprite.GLOW, o.x, o.y, o.z, 1.3F * h.s, 0.0F, Colors.fade(tip, 0.22F * out));
      });
   }

   private static void splash(HitScenes.Hit h) {
      int water = h.own(-11092491);
      int foam = Colors.mixWhite(water, 0.75F);
      Vec3d o = h.at;
      Vec3d g = h.feet();
      flash(o, 0.6F * h.s, water);
      int n = Math.round(20.0F * h.amount);

      for (int i = 0; i < n; i++) {
         double a = (Math.PI * 2) * i / n;
         double v = rnd(1.4, 2.4);
         Debris.spawn(Debris.Kind.ORB)
            .at(o.x, o.y, o.z)
            .vel(Math.cos(a) * v, rnd(2.6, 4.4), Math.sin(a) * v)
            .size(rndf(0.018, 0.04) * h.s)
            .color(i % 3 == 0 ? foam : water)
            .life(rndf(0.6, 1.1))
            .bounce(0.05F)
            .friction(30.0F)
            .trail();
      }

      show(
         0.85F,
         (c, age, k, dt) -> {
            float t = range(age, 0.0F, 0.5F);
            if (t < 1.0F) {
               int m = 18;
               double r0 = h.s * (0.12 + 0.34 * Easing.outCubic(t));
               double tall = h.s * 0.92 * Math.sin(Math.PI * Math.pow(t, 0.7));
               double r1 = r0 + h.s * 0.42 * t;
               float ax = (float)Math.pow(1.0F - t, 0.7);

               for (int ix = 0; ix < m; ix++) {
                  double a0 = (Math.PI * 2) * ix / m;
                  double a1 = (Math.PI * 2) * (ix + 1) / m;
                  double am = (a0 + a1) / 2.0;
                  double low = o.y - 0.15 * h.s;
                  Vec3d p0 = new Vec3d(o.x + Math.cos(a0) * r0, low, o.z + Math.sin(a0) * r0);
                  Vec3d p1 = new Vec3d(o.x + Math.cos(a1) * r0, low, o.z + Math.sin(a1) * r0);
                  double hh = tall * (0.62 + 0.38 * Math.abs(Math.sin(ix * 2.4)));
                  Vec3d v0 = new Vec3d(o.x + Math.cos(a0) * r1 * 0.94, low + hh * 0.52, o.z + Math.sin(a0) * r1 * 0.94);
                  Vec3d v1 = new Vec3d(o.x + Math.cos(a1) * r1 * 0.94, low + hh * 0.52, o.z + Math.sin(a1) * r1 * 0.94);
                  Vec3d tip = new Vec3d(o.x + Math.cos(am) * r1 * 1.12, low + hh, o.z + Math.sin(am) * r1 * 1.12);
                  int deep = Colors.fade(water, 0.55F * ax);
                  int light = Colors.fade(foam, 0.95F * ax);
                  int mid = Colors.fade(water, 0.8F * ax);
                  c.glowQuad(p0, p1, v1, v0, deep, deep, mid, mid);
                  c.glowQuad(v0, v1, tip, tip, mid, mid, light, light);
                  c.sprite(Sprite.DOT, tip.x, tip.y, tip.z, 0.055F * h.s * ax, 0.0F, light);
               }
            }

            for (int ixx = 0; ixx < 3; ixx++) {
               float q = range(age, 0.05F + ixx * 0.11F, 0.5F + ixx * 0.16F);
               if (q > 0.0F && q < 1.0F) {
                  circle(
                     c,
                     g,
                     new Vec3d(1.0, 0.0, 0.0),
                     new Vec3d(0.0, 0.0, 1.0),
                     h.s * (0.15 + 1.25 * Easing.outCubic(q)),
                     0.018F * h.s * (1.0F - q),
                     Colors.fade(ixx == 1 ? foam : water, 1.0F - q)
                  );
               }
            }
         }
      );
   }

   private static void cubeRing(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      flash(h.at, 0.9F * h.s, h.c0);
      Shapes.add(new Shapes.Ring(h.at, h.toward, 0.15F, 1.5F * h.s, 0.03F * h.s, 0.4F, h.c1));
      int n = Math.round(30.0F * h.amount);

      for (int ring = 0; ring < 2; ring++) {
         for (int i = 0; i < n / (ring + 1); i++) {
            double a = (Math.PI * 2) * i / (n / (ring + 1.0));
            Vec3d d = turn(b[0], b[1], a);
            Vec3d p = h.at.add(d.multiply(0.16));
            Vec3d v = d.multiply((ring == 0 ? 5.4 : 3.3) * h.s).add(0.0, 1.2, 0.0);
            Debris.spawn(Debris.Kind.CUBE)
               .at(p.x, p.y, p.z)
               .vel(v.x, v.y, v.z)
               .size((ring == 0 ? 0.052F : 0.036F) * h.s)
               .color(Colors.withAlpha(Colors.mixWhite(i % 2 == 0 ? h.c0 : h.c1, 0.15F), 255))
               .life(rndf(1.5, 2.6))
               .bounce(0.45F)
               .glow();
         }
      }
   }

   private static void bladeRing(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward);
      Vec3d o = h.at.add(h.toward.multiply(0.12));
      flash(o, 0.8F * h.s, h.c0);
      show(
         0.6F,
         (c, age, k, dt) -> {
            float in = Easing.outBack(range(age, 0.0F, 0.13F));
            float go = range(age, 0.17F, 0.6F);
            float out = 1.0F - go * go;

            for (int i = 0; i < 12; i++) {
               double a = (Math.PI * 2) * i / 12.0 + 1.6 * (1.0 - Math.pow(1.0F - range(age, 0.0F, 0.17F), 2.0));
               Vec3d d = turn(b[0], b[1], a);
               Vec3d side = turn(b[0], b[1], a + (Math.PI / 2));
               double r = h.s * (0.34 * in + 2.3 * (1.0 - Math.pow(1.0F - go, 2.6)));
               double len = h.s * 0.44 * in;
               double w = h.s * 0.055 * in * out;
               Vec3d base = o.add(d.multiply(r));
               Vec3d tip = base.add(d.multiply(len));
               Vec3d mid = base.add(d.multiply(len * 0.24));
               Vec3d l = mid.subtract(side.multiply(w));
               Vec3d q = mid.add(side.multiply(w));
               int light = Colors.withAlpha(-1, out);
               int main = Colors.withAlpha(Colors.mixWhite(h.c0, 0.35F), out);
               if (out > 0.05F) {
                  c.quad(
                     base.x,
                     base.y,
                     base.z,
                     l.x,
                     l.y,
                     l.z,
                     tip.x,
                     tip.y,
                     tip.z,
                     mid.x,
                     mid.y,
                     mid.z,
                     main
                  );
                  c.quad(
                     base.x,
                     base.y,
                     base.z,
                     mid.x,
                     mid.y,
                     mid.z,
                     tip.x,
                     tip.y,
                     tip.z,
                     q.x,
                     q.y,
                     q.z,
                     light
                  );
               }

               c.ribbon(
                  base.subtract(d.multiply(h.s * 0.9 * go * out)), tip, 0.01F, (float)w * 2.4F, Colors.fade(h.c1, 0.0F), Colors.fade(h.c0, 0.55F * out)
               );
            }

            circle(c, o, b[0], b[1], h.s * 0.3 * in * (1.0F + go), 0.012F * h.s, Colors.fade(h.c1, out * (1.0F - go)));
         }
      );
   }

   private static void quake(HitScenes.Hit h) {
      Vec3d g = h.feet();
      MinecraftClient mc = MinecraftClient.getInstance();
      int block = -9532603;
      if (!Scene.preview() && mc.world != null) {
         BlockPos at = BlockPos.ofFloored(g.x, g.y - 0.3, g.z);
         int map = mc.world.getBlockState(at).getMapColor(mc.world, at).color;
         if (map != 0) {
            block = 0xFF000000 | map;
         }
      }

      int earth = block;
      int hot = h.c0;
      flash(h.at, 0.7F * h.s, h.c0);

      for (int i = 0; i < Math.round(26.0F * h.amount); i++) {
         double a = rnd(0.0, Math.PI * 2);
         double v = rnd(0.8, 2.6);
         Debris.spawn(Debris.Kind.CUBE)
            .at(g.x + Math.cos(a) * 0.3, g.y + 0.05, g.z + Math.sin(a) * 0.3)
            .vel(Math.cos(a) * v, rnd(2.4, 5.2), Math.sin(a) * v)
            .size(rndf(0.03, 0.085) * h.s)
            .color(Colors.brightness(earth, rndf(0.6, 1.1)))
            .life(rndf(1.4, 2.6))
            .bounce(0.3F);
      }

      for (int i = 0; i < 7; i++) {
         double a = (Math.PI * 2) * i / 7.0;
         Fx.spawn()
            .at(g.x + Math.cos(a) * 0.3, g.y + 0.1, g.z + Math.sin(a) * 0.3)
            .vel(Math.cos(a) * 2.0 * h.s, 0.4, Math.sin(a) * 2.0 * h.s)
            .drag(0.84F)
            .sprite(Sprite.PUFF)
            .additive(false)
            .size(0.22F * h.s, 0.55F * h.s)
            .life(rndf(0.5, 0.8))
            .color(Colors.withAlpha(Colors.mixWhite(earth, 0.35F), 0.28F))
            .fade(0.05F, 0.8F)
            .spin(R.nextFloat() * 6.0F, 0.5F);
      }

      long seed = R.nextLong();
      show(
         1.0F,
         (c, age, k, dt) -> {
            Random r = new Random(seed);
            float in = Easing.outCubic(range(age, 0.0F, 0.14F));
            float out = 1.0F - Easing.smooth(range(age, 0.35F, 1.0F));

            for (int i = 0; i < 9; i++) {
               double ax = (Math.PI * 2) * i / 9.0 + (r.nextDouble() - 0.5) * 0.5;
               double x = g.x;
               double z = g.z;
               double len = h.s * (1.1 + 1.0 * r.nextDouble()) * in;

               for (int j = 0; j < 5; j++) {
                  ax += (r.nextDouble() - 0.5) * 0.9;
                  double nx = x + Math.cos(ax) * len / 5.0;
                  double nz = z + Math.sin(ax) * len / 5.0;
                  float w0 = 0.055F * h.s * (1.0F - j / 5.0F);
                  float w1 = 0.055F * h.s * (1.0F - (j + 1) / 5.0F);
                  c.groundLine(x, z, nx, nz, g.y + 0.012, w0 * 3.0F, w1 * 3.0F + 0.004F, Colors.fade(hot, 0.4F * out), Colors.fade(hot, 0.3F * out));
                  c.groundLine(x, z, nx, nz, g.y + 0.016, w0, w1 + 0.003F, Colors.fade(Colors.mixWhite(hot, 0.6F), out), Colors.fade(hot, out));
                  x = nx;
                  z = nz;
               }
            }

            float t = range(age, 0.0F, 0.45F);
            if (t < 1.0F) {
               band(
                  c,
                  g.add(0.0, 0.02, 0.0),
                  new Vec3d(1.0, 0.0, 0.0),
                  new Vec3d(0.0, 0.0, 1.0),
                  h.s * (0.2 + 1.9 * Easing.outCubic(t)),
                  0.4 * h.s * (1.0F - t) + 0.03,
                  hot,
                  (float)Math.pow(1.0F - t, 1.5)
               );
            }
         }
      );
   }

   @Environment(EnvType.CLIENT)
   record Hit(Entity target, Vec3d at, Vec3d out, Vec3d toward, float s, float amount, int c0, int c1, boolean themed) {
      int own(int natural) {
         return this.themed ? natural : this.c0;
      }

      Vec3d feet() {
         return new Vec3d(
            this.target.getX(),
            KillVoxels.ground(new Vec3d(this.target.getX(), this.target.getY(), this.target.getZ())) + 0.04,
            this.target.getZ()
         );
      }

      Vec3d middle() {
         return new Vec3d(this.target.getX(), this.target.getY() + this.target.getHeight() * 0.5, this.target.getZ());
      }
   }
}
