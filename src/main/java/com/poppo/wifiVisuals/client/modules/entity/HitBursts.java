package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.shape.VoxelShape;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.util.math.BlockPos.Mutable;
import net.minecraft.util.math.Direction.Axis;

@Environment(EnvType.CLIENT)
final class HitBursts {
   private static final int RAYS = 12;
   private static final int WEBS = 4;
   private static final int BENDS = 4;
   private static final int REACH = 5;
   private static final float WAVE_SPEED = 9.5F;
   private static final float WAVE_POP = 0.52F;
   private static final float[][][] MARKS = new float[][][]{marks(0), marks(1), marks(2)};
   private static final int[][] METAL = new int[][]{{-870862, -8054, -6659310}, {-4602926, -788481, -10721672}, {-3574726, -16758, -9160678}};

   private HitBursts() {
   }

   static boolean play(String mode, HitScenes.Hit h) {
      switch (mode) {
         case "broken_glass":
            glass(h);
            break;
         case "block_wave":
            blockWave(h);
            break;
         case "glass_wave":
            glass(h);
            blockWave(h);
            break;
         case "electric_ring":
            electricRing(h);
            break;
         case "big_coins":
            coins(h);
            break;
         case "star_cloud":
            starCloud(h);
            break;
         default:
            return false;
      }

      return true;
   }

   private static void glass(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward());
      Vec3d o = h.at().add(h.toward().multiply(0.2));
      int glass = h.own(-1451777);
      int glow = h.c0();
      float s = h.s();
      double[][] ray = new double[12][5];
      double[][] reach = new double[12][1];
      double[][] webAt = new double[4][12];
      boolean[][] web = new boolean[4][12];

      for (int i = 0; i < 12; i++) {
         double a = (Math.PI * 2) * (i + 0.62 * HitScenes.R.nextDouble()) / 12.0;
         reach[i][0] = (i % 3 == 0 ? 1.75 : 1.25) * HitScenes.rnd(0.85, 1.15);

         for (int j = 0; j <= 4; j++) {
            ray[i][j] = a + (j == 0 ? 0.0 : HitScenes.rnd(-0.1, 0.1));
         }

         for (int q = 0; q < 4; q++) {
            webAt[q][i] = (0.15 + 0.2 * q) * HitScenes.rnd(0.88, 1.12) * (i % 3 == 0 ? 0.8 : 1.08);
            web[q][i] = HitScenes.R.nextFloat() < 1.0F - 0.13F * q;
         }
      }

      HitScenes.flash(o, 1.05F * s, glow);
      Shapes.later(
         0.26F,
         () -> {
            for (int ixx = 0; ixx < Math.round(34.0F * h.amount()); ixx++) {
               Vec3d d = HitScenes.turn(b[0], b[1], HitScenes.rnd(0.0, Math.PI * 2));
               Vec3d p = o.add(d.multiply(Math.sqrt(HitScenes.R.nextDouble()) * 1.0 * s));
               Vec3d v = d.multiply(HitScenes.rnd(0.5, 2.4))
                  .add(h.toward().multiply(HitScenes.rnd(0.2, 1.8)))
                  .add(0.0, HitScenes.rnd(0.2, 1.8), 0.0);
               Debris.spawn(Debris.Kind.PLATE)
                  .at(p.x, p.y, p.z)
                  .vel(v.x, v.y, v.z)
                  .size(HitScenes.rndf(0.03, 0.08) * s)
                  .thickness(0.05F)
                  .aspect(HitScenes.rndf(0.9, 2.4))
                  .color(Colors.withAlpha(Colors.mixWhite(glass, HitScenes.rndf(0.1, 0.6)), 110 + HitScenes.R.nextInt(80)))
                  .life(HitScenes.rndf(1.0, 2.1))
                  .bounce(0.32F);
            }

            for (int ix = 0; ix < 3; ix++) {
               shard(o.add(HitScenes.turn(b[0], b[1], HitScenes.rnd(0.0, Math.PI * 2)).multiply(HitScenes.rnd(0.2, 0.6) * s)), h, glass);
            }
         }
      );
      HitScenes.show(0.62F, (c, age, k, dt) -> {
         float in = Easing.outCubic(HitScenes.range(age, 0.0F, 0.085F));
         float out = 1.0F - Easing.smooth(HitScenes.range(age, 0.26F, 0.6F));
         float hot = 1.0F - HitScenes.range(age, 0.0F, 0.22F);
         float open = 1.0F + 0.1F * Easing.outCubic(HitScenes.range(age, 0.24F, 0.6F));
         int core = Colors.fade(Colors.mixWhite(glass, 0.75F), out);
         int soft = Colors.fade(glow, out * (0.26F + 0.24F * hot));
         Vec3d[][] at = new Vec3d[12][5];

         for (int ix = 0; ix < 12; ix++) {
            Vec3d last = o;
            at[ix][0] = o;

            for (int j = 1; j <= 4; j++) {
               double r = reach[ix][0] * s * in * open * j / 4.0;
               Vec3d p = o.add(HitScenes.turn(b[0], b[1], ray[ix][j]).multiply(r)).add(h.toward().multiply(-0.1 * r * r));
               float w0 = 0.02F * s * (1.0F - (j - 1.0F) / 4.0F) + 0.003F;
               float w1 = 0.02F * s * (1.0F - j / 4.0F) + 0.002F;
               c.ribbon(last, p, w0 * 4.5F, w1 * 4.5F, soft, soft);
               c.ribbon(last, p, w0, w1, core, core);
               Vec3d[] var10000 = at[ix];
               last = p;
               var10000[j] = p;
            }
         }

         for (int ixx = 0; ixx < 12; ixx++) {
            int j = (ixx + 1) % 12;

            for (int qx = 0; qx < 4; qx++) {
               if (!(in < webAt[qx][ixx])) {
                  Vec3d p0 = along(at[ixx], webAt[qx][ixx]);
                  Vec3d p1 = along(at[j], webAt[qx][j]);
                  Vec3d m = p0.add(p1).multiply(0.5);
                  m = m.add(o.subtract(m).multiply(0.13));
                  if (web[qx][ixx]) {
                     c.ribbon(p0, m, 0.02F * s, 0.02F * s, soft, soft);
                     c.ribbon(m, p1, 0.02F * s, 0.02F * s, soft, soft);
                     c.ribbon(p0, m, 0.0085F * s, 0.0065F * s, core, core);
                     c.ribbon(m, p1, 0.0065F * s, 0.0085F * s, core, core);
                  }

                  float pane = ((ixx * 5 + qx * 3) % 7 == 0 ? 0.2F : ((ixx + qx) % 3 == 0 ? 0.08F : 0.03F)) * out * (0.6F + 0.8F * hot);
                  Vec3d in0 = qx == 0 ? o : along(at[ixx], webAt[qx - 1][ixx]);
                  Vec3d in1 = qx == 0 ? o : along(at[j], webAt[qx - 1][j]);
                  int light = Colors.fade(glass, pane);
                  int none = Colors.fade(glass, pane * 0.25F);
                  c.glowQuad(in0, in1, p1, p0, none, none, light, light);
               }
            }
         }

         c.sprite(Sprite.GLOW, o.x, o.y, o.z, 1.7F * s * in, 0.0F, Colors.fade(glow, 0.32F * out * (0.5F + 0.5F * hot)));
         c.sprite(Sprite.GLINT, o.x, o.y, o.z, 1.0F * s * (0.4F + 0.6F * hot), age * 1.5F, Colors.fade(-1, out * 0.9F));
      });
   }

   private static Vec3d along(Vec3d[] ray, double t) {
      double f = Math.max(0.0, Math.min(0.9999, t)) * (ray.length - 1);
      int i = (int)f;
      return ray[i].lerp(ray[i + 1], f - i);
   }

   private static void shard(Vec3d from, HitScenes.Hit h, int glass) {
      float s = h.s() * HitScenes.rndf(0.3, 0.52);
      Vec3d v = h.toward().multiply(HitScenes.rnd(1.2, 2.6)).add(HitScenes.rnd(-1.6, 1.6), HitScenes.rnd(1.6, 3.2), HitScenes.rnd(-1.6, 1.6));
      Vec3d axis = HitScenes.any();
      Vec3d[] b = Shapes.basis(axis);
      Vec3d n = HitScenes.any();
      double spin = HitScenes.rnd(-5.0, 5.0);
      double wide = HitScenes.rnd(0.28, 0.5);
      double lean = HitScenes.rnd(-0.3, 0.3);
      HitScenes.show(0.95F, (c, age, k, dt) -> {
         Vec3d p = from.add(v.multiply(age)).add(0.0, -4.6 * age * age, 0.0);
         Vec3d u = HitScenes.turn(b[0], b[1], spin * age);
         Vec3d w = axis.multiply(Math.cos(age * 2.0F)).add(n.crossProduct(u).normalize().multiply(Math.sin(age * 2.0F))).normalize();
         Vec3d tip = p.add(u.multiply(s));
         Vec3d l = p.add(u.multiply(-s * 0.7)).add(w.multiply(s * wide));
         Vec3d r = p.add(u.multiply(-s * (0.7 + lean))).add(w.multiply(-s * wide));
         float out = 1.0F - Easing.smooth(HitScenes.range(k, 0.55F, 1.0F));
         Vec3d face = u.crossProduct(w).normalize();
         float shine = (float)Math.pow(Math.abs(face.dotProduct(c.cam.subtract(p).normalize())), 6.0);
         int body = Colors.fade(glass, out * (0.1F + 0.4F * shine));
         int dim = Colors.fade(glass, out * 0.07F);
         int rim = Colors.fade(Colors.mixWhite(glass, 0.6F), out * 0.85F);
         c.glowQuad(tip, l, r, r, body, dim, body, body);
         c.ribbon(tip, l, 0.006F, 0.006F, rim, rim);
         c.ribbon(l, r, 0.006F, 0.006F, rim, rim);
         c.ribbon(r, tip, 0.006F, 0.006F, rim, rim);
      });
   }

   private static void blockWave(HitScenes.Hit h) {
      Vec3d g = h.feet();
      MinecraftClient mc = MinecraftClient.getInstance();
      float s = h.s();
      int reach = Math.max(3, Math.min(8, Math.round(5.0F * s)));
      List<double[]> cells = new ArrayList();
      int bx = (int)Math.floor(g.x);
      int bz = (int)Math.floor(g.z);

      for (int dx = -reach; dx <= reach; dx++) {
         for (int dz = -reach; dz <= reach; dz++) {
            double d = Math.hypot(bx + dx + 0.5 - g.x, bz + dz + 0.5 - g.z);
            if (!(d > reach + 0.2) && !(d < 0.72)) {
               double top = Scene.preview() ? g.y - 0.04 : top(mc, bx + dx, g.y, bz + dz);
               if (!Double.isNaN(top)) {
                  cells.add(new double[]{bx + dx, bz + dz, top, d});
               }
            }
         }
      }

      float total = reach / 9.5F + 0.52F;
      int main = h.c0();
      int second = h.c1();
      HitScenes.flash(h.at(), 0.75F * s, main);
      HitScenes.show(
         total,
         (c, age, k, dt) -> {
            VertexConsumer fill = c.shells(WorldPipelines.COLOR_ALPHA_LAYER);

            for (double[] q : cells) {
               float t = (age - (float)(q[3] / 9.5)) / 0.52F;
               if (!(t <= 0.0F) && !(t >= 1.0F)) {
                  float far = (float)(q[3] / reach);
                  float up = (float)Math.sin(Math.PI * Math.pow(t, 0.72));
                  float out = (float)Math.pow(1.0F - t, 0.55) * (1.0F - 0.45F * far);
                  double lift = (0.62 - 0.3 * far) * s * up + 0.015;
                  column(c, fill, q[0] + 0.02, q[2], q[1] + 0.02, 0.96, lift, Colors.lerp(main, second, far), out);
               }
            }

            float t = HitScenes.range(age, 0.0F, reach / 9.5F + 0.1F);
            if (t < 1.0F) {
               HitScenes.band(
                  c,
                  g.add(0.0, 0.03, 0.0),
                  new Vec3d(1.0, 0.0, 0.0),
                  new Vec3d(0.0, 0.0, 1.0),
                  0.3 + reach * t,
                  0.8 * s * (1.0F - t) + 0.05,
                  main,
                  (float)Math.pow(1.0F - t, 1.3) * 0.7F
               );
            }
         }
      );
   }

   private static double top(MinecraftClient mc, int x, double y, int z) {
      if (mc.world == null) {
         return Double.NaN;
      }

      Mutable at = new Mutable();
      int from = (int)Math.floor(y) + 1;

      for (int k = from; k >= from - 4; k--) {
         at.set(x, k, z);
         VoxelShape shape = mc.world.getBlockState(at).getCollisionShape(mc.world, at);
         if (!shape.isEmpty()) {
            double top = k + shape.getMax(Axis.field_11052);
            return k == from && top > y + 1.05 ? Double.NaN : top;
         }
      }

      return Double.NaN;
   }

   private static void column(Shapes.Ctx c, VertexConsumer fill, double x, double y, double z, double w, double lift, int color, float a) {
      double y1 = y + lift;
      double y0 = y + 0.01;
      double x1 = x + w;
      double z1 = z + w;
      int top = Colors.fade(Colors.mixWhite(color, 0.12F), 0.46F * a);
      int side = Colors.fade(color, 0.4F * a);
      int foot = Colors.fade(color, 0.1F * a);
      quad(c, fill, x, y1, z, x1, y1, z, x1, y1, z1, x, y1, z1, top, top);
      quad(c, fill, x, y1, z, x1, y1, z, x1, y0, z, x, y0, z, side, foot);
      quad(c, fill, x1, y1, z1, x, y1, z1, x, y0, z1, x1, y0, z1, side, foot);
      quad(c, fill, x, y1, z1, x, y1, z, x, y0, z, x, y0, z1, side, foot);
      quad(c, fill, x1, y1, z, x1, y1, z1, x1, y0, z1, x1, y0, z, side, foot);
      int shine = Colors.fade(color, 0.12F * a);
      c.glowQuad(new Vec3d(x, y1, z), new Vec3d(x1, y1, z), new Vec3d(x1, y1, z1), new Vec3d(x, y1, z1), shine, shine, shine, shine);
      int edge = Colors.fade(Colors.mixWhite(color, 0.65F), 0.95F * a);
      int soft = Colors.fade(color, 0.28F * a);
      int low = Colors.fade(color, 0.0F);
      double[][] p = new double[][]{{x, z}, {x1, z}, {x1, z1}, {x, z1}};

      for (int i = 0; i < 4; i++) {
         double[] m = p[i];
         double[] n = p[(i + 1) % 4];
         c.ribbon(m[0], y1, m[1], n[0], y1, n[1], 0.04F, 0.04F, soft, soft);
         c.ribbon(m[0], y1, m[1], n[0], y1, n[1], 0.011F, 0.011F, edge, edge);
         c.ribbon(m[0], y1, m[1], m[0], y0, m[1], 0.01F, 0.007F, edge, low);
      }
   }

   private static void quad(
      Shapes.Ctx c,
      VertexConsumer vc,
      double x0,
      double y0,
      double z0,
      double x1,
      double y1,
      double z1,
      double x2,
      double y2,
      double z2,
      double x3,
      double y3,
      double z3,
      int first,
      int last
   ) {
      vc.vertex((float)(x0 - c.cam.x), (float)(y0 - c.cam.y), (float)(z0 - c.cam.z)).color(first);
      vc.vertex((float)(x1 - c.cam.x), (float)(y1 - c.cam.y), (float)(z1 - c.cam.z)).color(first);
      vc.vertex((float)(x2 - c.cam.x), (float)(y2 - c.cam.y), (float)(z2 - c.cam.z)).color(last);
      vc.vertex((float)(x3 - c.cam.x), (float)(y3 - c.cam.y), (float)(z3 - c.cam.z)).color(last);
   }

   private static void electricRing(HitScenes.Hit h) {
      Vec3d[] b = Shapes.basis(h.toward());
      float s = h.s();
      Vec3d o = h.middle().add(h.toward().multiply(-0.55)).add(0.0, 0.1, 0.0);
      HitScenes.flash(h.at(), 0.9F * s, h.c0());

      for (int i = 0; i < Math.round(9.0F * h.amount()); i++) {
         Vec3d d = HitScenes.turn(b[0], b[1], HitScenes.rnd(0.0, Math.PI * 2));
         Vec3d p = o.add(d.multiply(HitScenes.rnd(0.7, 1.25) * s));
         Fx.spawn()
            .at(p.x, p.y, p.z)
            .vel(d.x * 0.5, d.y * 0.5 + 0.25, d.z * 0.5)
            .drag(0.93F)
            .sprite(Sprite.GLOW)
            .size(HitScenes.rndf(0.16, 0.42) * s, 0.05F)
            .life(HitScenes.rndf(0.55, 0.95))
            .color(Colors.mixWhite(i % 2 == 0 ? h.c0() : h.c1(), 0.35F))
            .fade(0.12F, 0.6F);
      }

      long seed = HitScenes.R.nextLong();
      HitScenes.show(
         0.85F,
         (c, age, k, dt) -> {
            float in = Easing.outCubic(HitScenes.range(age, 0.0F, 0.2F));
            float out = 1.0F - Easing.smooth(HitScenes.range(k, 0.42F, 1.0F));
            double r = s * (0.35 + 0.85 * in + 0.18 * k);
            HitScenes.band(c, o, b[0], b[1], r * 1.04, r * 0.55, h.c0(), 0.55F * out);
            c.sprite(Sprite.GLOW, o.x, o.y, o.z, (float)r * 2.0F, 0.0F, Colors.fade(h.c1(), 0.3F * out));

            for (int q = 0; q < 5; q++) {
               double beat = age * 17.0F + q * 0.37;
               int n0 = (int)Math.floor(beat);
               float mix = Easing.smooth((float)(beat - n0));
               float wild = (0.045F + 0.035F * q) * (1.0F + 0.6F * (1.0F - in));
               int col = q % 2 == 0 ? h.c0() : h.c1();
               float a = out * (q == 0 ? 1.0F : 0.75F - 0.1F * q);
               Vec3d last = null;
               int segs = 58;

               for (int i = 0; i <= segs; i++) {
                  double an = (Math.PI * 2) * i / segs;
                  double off = noise(seed + q * 91L + n0 * 7L, i % segs) * (1.0F - mix) + noise(seed + q * 91L + (n0 + 1) * 7L, i % segs) * mix;
                  double slow = 0.05 * Math.sin(an * 3.0 + age * 5.0F + q) + 0.04 * Math.sin(an * 5.0 - age * 7.0F + q * 2);
                  Vec3d px = o.add(HitScenes.turn(b[0], b[1], an).multiply(r * (1.0 + slow + off * wild)))
                     .add(h.toward().multiply(off * wild * 0.8));
                  if (last != null) {
                     float w = (q == 0 ? 0.017F : 0.01F) * s;
                     c.ribbon(last, px, w * 4.5F, w * 4.5F, Colors.fade(col, 0.24F * a), Colors.fade(col, 0.24F * a));
                     c.ribbon(last, px, w, w, Colors.fade(Colors.mixWhite(col, 0.55F), a), Colors.fade(Colors.mixWhite(col, 0.55F), a));
                  }

                  last = px;
               }
            }

            Random r2 = new Random(seed + (int)(age * 20.0F));

            for (int i = 0; i < 4; i++) {
               double an = r2.nextDouble() * (Math.PI * 2);
               Vec3d pxx = o.add(HitScenes.turn(b[0], b[1], an).multiply(r));

               for (int j = 0; j < 4; j++) {
                  an += (r2.nextDouble() - 0.5) * 0.34;
                  Vec3d n = o.add(HitScenes.turn(b[0], b[1], an).multiply(r + (j + 1) * 0.11 * s));
                  int cl = Colors.fade(Colors.mixWhite(h.c0(), 0.6F), out * (1.0F - j / 4.0F));
                  c.ribbon(pxx, n, 0.009F * s, 0.006F * s, cl, cl);
                  pxx = n;
               }
            }
         }
      );
   }

   private static double noise(long seed, int i) {
      long v = seed * -7046029254386353131L + i * -4417276706812531889L;
      v = (v ^ v >>> 30) * -4658895280553007687L;
      v = (v ^ v >>> 27) * -7723592293110705685L;
      return ((v ^ v >>> 31) >>> 11) * 1.110223E-16F * 2.0 - 1.0;
   }

   private static void coins(HitScenes.Hit h) {
      HitScenes.flash(h.at(), 0.8F * h.s(), h.own(-10390));
      int n = Math.max(2, Math.min(9, Math.round(4.0F * h.amount())));
      double start = HitScenes.rnd(0.0, Math.PI * 2);

      for (int i = 0; i < n; i++) {
         double a = start + (Math.PI * 2) * i / n + HitScenes.rnd(-0.3, 0.3);
         Vec3d v = new Vec3d(Math.cos(a), 0.0, Math.sin(a))
            .multiply(HitScenes.rnd(1.3, 2.4))
            .add(h.toward().multiply(0.5))
            .add(0.0, HitScenes.rnd(3.0, 4.6), 0.0);
         coin(h, v, i % 3, HitScenes.rndf(0.21, 0.29) * h.s());
      }

      for (int i = 0; i < Math.round(12.0F * h.amount()); i++) {
         Vec3d v = HitScenes.any().multiply(HitScenes.rnd(0.8, 2.6));
         Fx.spawn()
            .at(h.at().x, h.at().y, h.at().z)
            .vel(v.x, v.y + 0.8, v.z)
            .drag(0.9F)
            .gravity(2.0F)
            .sprite(Sprite.GLINT)
            .size(HitScenes.rndf(0.08, 0.16) * h.s(), 0.0F)
            .life(HitScenes.rndf(0.35, 0.7))
            .color(h.own(-5725))
            .fade(0.0F, 0.6F)
            .spin(HitScenes.R.nextFloat() * 6.0F, HitScenes.rndf(-4.0, 4.0));
      }
   }

   private static void coin(HitScenes.Hit h, Vec3d v, int kind, float size) {
      int metal = h.themed() ? METAL[kind][0] : h.c0();
      int light = h.themed() ? METAL[kind][1] : Colors.mixWhite(h.c0(), 0.55F);
      int dark = h.themed() ? METAL[kind][2] : Colors.brightness(h.c0(), 0.45F);
      double floor = h.feet().y - 0.04 + size;
      double[] p = new double[]{h.at().x, h.at().y, h.at().z};
      double[] m = new double[]{v.x, v.y, v.z};
      double[] turn = new double[]{HitScenes.rnd(0.0, Math.PI * 2), HitScenes.rnd(-0.6, 0.6)};
      double yaw = HitScenes.rnd(6.0, 10.0) * (HitScenes.R.nextBoolean() ? 1 : -1);
      double roll = HitScenes.rnd(-2.5, 2.5);
      HitScenes.show(2.1F, (c, age, k, dt) -> {
         double left = dt;

         while (left > 0.0) {
            double step = Math.min(left, 0.02);
            left -= step;
            m[1] -= 13.0 * step;

            for (int i = 0; i < 3; i++) {
               p[i] += m[i] * step;
            }

            if (p[1] < floor && m[1] < 0.0) {
               p[1] = floor;
               m[1] = Math.abs(m[1]) < 0.9 ? 0.0 : -m[1] * 0.45;
               m[0] *= 0.7;
               m[2] *= 0.7;
            }

            turn[0] += yaw * (1.0 - 0.45 * k) * step;
            turn[1] += roll * (p[1] <= floor + 0.01 ? 0 : 1) * step;
         }

         float grow = Easing.outBack(HitScenes.range(age, 0.0F, 0.14F)) * (1.0F - Easing.smooth(HitScenes.range(k, 0.84F, 1.0F)));
         drawCoin(c, new Vec3d(p[0], p[1], p[2]), turn[0], turn[1], size * grow, metal, light, dark, MARKS[kind]);
         c.sprite(Sprite.GLOW, p[0], p[1], p[2], size * 3.4F * grow, 0.0F, Colors.fade(metal, 0.2F));
      });
   }

   private static void drawCoin(Shapes.Ctx c, Vec3d o, double yaw, double lean, double r, int metal, int light, int dark, float[][] mark) {
      if (!(r < 0.004)) {
         Vec3d n = new Vec3d(Math.cos(yaw), 0.0, Math.sin(yaw));
         Vec3d side = new Vec3d(-Math.sin(yaw), 0.0, Math.cos(yaw));
         Vec3d up = new Vec3d(0.0, 1.0, 0.0);
         Vec3d u = side.multiply(Math.cos(lean)).add(up.multiply(Math.sin(lean)));
         Vec3d v = up.multiply(Math.cos(lean)).subtract(side.multiply(Math.sin(lean)));
         double thick = r * 0.13;
         int segs = 28;
         Vec3d eye = c.cam.subtract(o).normalize();

         for (int f = -1; f <= 1; f += 2) {
            Vec3d nn = n.multiply(f);
            if (!(nn.dotProduct(eye) < -0.12)) {
               float lit = (float)(
                  0.62 + 0.38 * Math.max(0.0, nn.dotProduct(new Vec3d(0.45, 0.35, 0.82))) + 0.55 * Math.pow(Math.max(0.0, nn.dotProduct(eye)), 24.0)
               );
               int face = shade(metal, light, lit * 0.86F);
               int rim = shade(metal, light, lit * 1.05F);
               int well = Colors.lerp(shade(metal, light, lit * 0.72F), dark, 0.18F);
               int raised = shade(metal, light, lit * 1.22F);
               Vec3d top = o.add(nn.multiply(thick));
               Vec3d low = o.add(nn.multiply(thick * 0.72));

               for (int i = 0; i < segs; i++) {
                  Vec3d d0 = HitScenes.turn(u, v, (Math.PI * 2) * i / segs);
                  Vec3d d1 = HitScenes.turn(u, v, (Math.PI * 2) * (i + 1) / segs);
                  piece(
                     c,
                     top.add(d0.multiply(r)),
                     top.add(d1.multiply(r)),
                     top.add(d1.multiply(r * 0.86)),
                     top.add(d0.multiply(r * 0.86)),
                     rim
                  );
                  piece(
                     c,
                     top.add(d0.multiply(r * 0.86)),
                     top.add(d1.multiply(r * 0.86)),
                     low.add(d1.multiply(r * 0.82)),
                     low.add(d0.multiply(r * 0.82)),
                     Colors.lerp(face, dark, 0.45F)
                  );
                  piece(c, low.add(d0.multiply(r * 0.82)), low.add(d1.multiply(r * 0.82)), low, low, well);
               }

               for (float[] q : mark) {
                  Vec3d at = low.add(nn.multiply(thick * 0.3));
                  Vec3d w = u.multiply(-f);
                  piece(c, on(at, w, v, r, q, 0), on(at, w, v, r, q, 2), on(at, w, v, r, q, 4), on(at, w, v, r, q, 6), raised);
               }
            }
         }

         for (int i = 0; i < segs * 2; i++) {
            Vec3d d0 = HitScenes.turn(u, v, (Math.PI * 2) * i / (segs * 2));
            Vec3d d1 = HitScenes.turn(u, v, (Math.PI * 2) * (i + 1) / (segs * 2));
            float lit = 0.55F + 0.45F * (float)Math.max(0.0, d0.y * 0.7 + 0.3);
            int col = i % 2 == 0 ? shade(metal, light, lit) : Colors.lerp(shade(metal, light, lit * 0.7F), dark, 0.5F);
            Vec3d a = o.add(d0.multiply(r));
            Vec3d b = o.add(d1.multiply(r));
            Vec3d t = n.multiply(thick);
            piece(c, a.add(t), b.add(t), b.subtract(t), a.subtract(t), col);
         }
      }
   }

   private static Vec3d on(Vec3d at, Vec3d u, Vec3d v, double r, float[] q, int i) {
      return at.add(u.multiply(q[i] * r * 0.74)).add(v.multiply(q[i + 1] * r * 0.74));
   }

   private static int shade(int metal, int light, float lit) {
      return lit <= 1.0F ? Colors.brightness(metal, lit) : Colors.lerp(metal, light, Math.min(1.0F, (lit - 1.0F) * 2.0F));
   }

   private static void piece(Shapes.Ctx c, Vec3d a, Vec3d b, Vec3d d, Vec3d e, int color) {
      c.quad(
         a.x,
         a.y,
         a.z,
         b.x,
         b.y,
         b.z,
         d.x,
         d.y,
         d.z,
         e.x,
         e.y,
         e.z,
         color | 0xFF000000
      );
   }

   private static float[][] marks(int kind) {
      List<float[]> out = new ArrayList();
      if (kind == 0) {
         for (int i = 0; i < 5; i++) {
            double a = (Math.PI / 2) + (Math.PI * 2) * i / 5.0;
            double l = a + (Math.PI / 5);
            double m = a - (Math.PI / 5);
            out.add(
               new float[]{
                  0.0F,
                  0.0F,
                  (float)Math.cos(m) * 0.4F,
                  (float)Math.sin(m) * 0.4F,
                  (float)Math.cos(a) * 0.92F,
                  (float)Math.sin(a) * 0.92F,
                  (float)Math.cos(l) * 0.4F,
                  (float)Math.sin(l) * 0.4F
               }
            );
         }
      } else if (kind == 1) {
         for (int q = 0; q < 3; q++) {
            double r0 = 0.1 + 0.42 * q + (q == 0 ? 0.0 : 0.02);
            double r1 = q == 0 ? 0.24 : r0 + 0.2;
            int parts = q == 0 ? 8 : 9;
            double from = q == 0 ? 0.0 : Math.toRadians(48.0);
            double to = q == 0 ? Math.PI * 2 : Math.toRadians(132.0);

            for (int i = 0; i < parts; i++) {
               double a = from + (to - from) * i / parts;
               double b = from + (to - from) * (i + 1) / parts;
               if (q == 0) {
                  r0 = 0.0;
               }

               out.add(
                  new float[]{
                     (float)(Math.cos(a) * r0),
                     (float)(Math.sin(a) * r0) - 0.52F,
                     (float)(Math.cos(b) * r0),
                     (float)(Math.sin(b) * r0) - 0.52F,
                     (float)(Math.cos(b) * r1),
                     (float)(Math.sin(b) * r1) - 0.52F,
                     (float)(Math.cos(a) * r1),
                     (float)(Math.sin(a) * r1) - 0.52F
                  }
               );
            }
         }
      } else {
         out.add(new float[]{0.18F, 0.88F, -0.5F, -0.06F, -0.06F, -0.06F, 0.18F, 0.88F});
         out.add(new float[]{0.5F, 0.14F, -0.06F, 0.14F, -0.5F, -0.06F, 0.06F, -0.06F});
         out.add(new float[]{0.5F, 0.14F, 0.06F, 0.14F, -0.2F, -0.88F, -0.2F, -0.88F});
      }

      return (float[][])out.toArray(new float[0][]);
   }

   private static void starCloud(HitScenes.Hit h) {
      Vec3d o = h.at();
      float s = h.s();
      HitScenes.flash(o, 1.2F * s, h.c0());
      int n = Math.round(78.0F * h.amount());

      for (int i = 0; i < n; i++) {
         Vec3d d = HitScenes.any();
         Vec3d v = d.multiply(HitScenes.rnd(2.0, 10.5) * s);
         boolean orb = i % 3 != 0;
         Sprite sp = orb ? Sprite.GLOW : (i % 2 == 0 ? Sprite.STAR : Sprite.HEART);
         int col = Colors.mixWhite(HitScenes.R.nextFloat() < 0.6F ? h.c0() : h.c1(), HitScenes.rndf(0.1, 0.5));
         Fx.spawn()
            .at(o.x + d.x * 0.1, o.y + d.y * 0.1, o.z + d.z * 0.1)
            .vel(v.x, v.y * 0.8 + 0.5, v.z)
            .drag(0.84F)
            .gravity(orb ? -0.15F : 0.35F)
            .sprite(sp)
            .size((orb ? HitScenes.rndf(0.2, 0.5) : HitScenes.rndf(0.13, 0.22)) * s, orb ? 0.08F : 0.07F)
            .life(HitScenes.rndf(0.9, 1.9))
            .color(col, h.c1())
            .fade(0.04F, 0.45F)
            .spin(HitScenes.R.nextFloat() * 6.0F, orb ? 0.0F : HitScenes.rndf(-3.0, 3.0))
            .flicker(orb ? 0.0F : 0.25F);
      }

      Vec3d[] b = Shapes.basis(h.toward());
      Vec3d lean = b[0].multiply(HitScenes.rnd(-0.9, 0.9));
      Shapes.add(
         new Shapes.Bolt(
            o.add(lean).add(0.0, 3.6 * s, 0.0),
            new Vec3d(o.x - lean.x * 0.6, h.feet().y, o.z - lean.z * 0.6),
            0.02F * s,
            0.5F,
            h.c0(),
            2
         )
      );
      HitScenes.show(0.45F, (c, age, k, dt) -> {
         float out = (1.0F - k) * (1.0F - k);
         c.sprite(Sprite.GLOW, o.x, o.y, o.z, 2.6F * s * (0.6F + 0.4F * Easing.outCubic(k)), 0.0F, Colors.fade(h.c0(), 0.55F * out));
      });
   }
}
