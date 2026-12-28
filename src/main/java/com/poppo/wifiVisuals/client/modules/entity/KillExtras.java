package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.Arrays;
import java.util.Random;
import net.minecraft.util.math.Vec3d;

/** Extra kill effects: trex, fire_dragon, train, gift. */
public final class KillExtras extends Shapes.Shape {
   private static final String[] IDS = {"trex", "fire_dragon", "train", "gift", "ash"};
   private static final Random R = new Random();
   private static KillVoxels.Kill pendingKill;
   private static String pendingFx;

   private final KillVoxels.Kill k;
   private final Voxels.Body b;
   private final String fx;
   private final float s, h;
   private final double px, py, pz;
   /* local frame: a = sideways as seen by the killer, q = toward the killer */
   private final double ax, az, qx, qz;
   private boolean hit;

   public static String[] extend(String[] in) {
      String[] out = Arrays.copyOf(in, in.length + IDS.length);
      System.arraycopy(IDS, 0, out, in.length, IDS.length);
      return out;
   }

   public static Object[] extend(Object[] in) {
      Object[] out = Arrays.copyOf(in, in.length + IDS.length);
      System.arraycopy(IDS, 0, out, in.length, IDS.length);
      return out;
   }

   /** These effects are silent. */
   public static String sound(String choice, String fx) {
      return Arrays.asList(IDS).contains(fx) ? "none" : choice;
   }

   static void note(KillVoxels.Kill k, String fx) {
      pendingKill = k;
      pendingFx = fx;
   }

   public static Shapes.Shape add(Shapes.Shape shape) {
      KillVoxels.Kill k = pendingKill;
      String fx = pendingFx;
      pendingKill = null;
      pendingFx = null;
      if (k != null && Arrays.asList(IDS).contains(fx)) {
         return Shapes.add(new KillExtras(k, fx));
      }
      return Shapes.add(shape);
   }

   private static float duration(String fx) {
      return fx.equals("gift") ? 3.6F : 4.2F;
   }

   private KillExtras(KillVoxels.Kill k, String fx) {
      super(duration(fx));
      this.k = k;
      this.fx = fx;
      this.b = k.body();
      this.s = k.s();
      this.h = k.h();
      Vec3d p = k.pos();
      this.px = p.x;
      this.py = KillVoxels.ground(p);
      this.pz = p.z;
      double tx = k.toPlayer().x, tz = k.toPlayer().z;
      double len = Math.sqrt(tx * tx + tz * tz);
      if (len < 1.0E-4) {
         tx = 0.0;
         tz = 1.0;
         len = 1.0;
      }
      this.qx = tx / len;
      this.qz = tz / len;
      this.ax = this.qz;
      this.az = -this.qx;
   }

   @Override
   protected void draw(Shapes.Ctx c, float t, float progress) {
      switch (this.fx) {
         case "trex" -> this.trex(c, t);
         case "fire_dragon" -> this.dragon(c, t);
         case "train" -> this.train(c, t);
         case "ash" -> this.ash(c, t);
         default -> this.gift(c, t);
      }
   }

   private static float range(float t, float a, float b) {
      float v = Math.max(0.0F, Math.min(1.0F, (t - a) / (b - a)));
      return v * v * (3.0F - 2.0F * v);
   }

   private static float lerp(float a, float b, float t) {
      return a + (b - a) * t;
   }

   private static int mix(int a, int c, float t) {
      int out = 0;
      for (int sh = 0; sh < 32; sh += 8) {
         out |= ((int) lerp(a >>> sh & 255, c >>> sh & 255, t) & 255) << sh;
      }
      return out;
   }

   private double wx(double a, double q) {
      return this.px + (this.ax * a + this.qx * q) * this.s;
   }

   private double wz(double a, double q) {
      return this.pz + (this.az * a + this.qz * q) * this.s;
   }

   /** Box in local units (blocks), tilted by roll in the side plane. */
   private void box(Shapes.Ctx c, double a, double y, double q, double hx, double hy, double hz, double roll, int color) {
      float cr = (float) Math.cos(roll), sr = (float) Math.sin(roll);
      float x = (float) (hx * this.s), v = (float) (hy * this.s), z = (float) (hz * this.s);
      c.cube(this.wx(a, q), this.py + y * this.s, this.wz(a, q),
         (float) this.ax * cr * x, sr * x, (float) this.az * cr * x,
         (float) -this.ax * sr * v, cr * v, (float) -this.az * sr * v,
         (float) this.qx * z, 0.0F, (float) this.qz * z,
         color);
   }

   /** Victim voxels moved by (dx,dy,dz) in world space, scaled around their centre. */
   private void victim(Shapes.Ctx c, double dx, double dy, double dz, float scale, int tint, float amount) {
      if (scale <= 0.02F) {
         return;
      }
      double cy = this.py + this.h * 0.5;
      for (int i = 0; i < this.b.count; i++) {
         c.cube(this.px + (this.b.x[i] - this.px) * scale + dx,
            cy + (this.b.y[i] - cy) * scale + dy,
            this.pz + (this.b.z[i] - this.pz) * scale + dz,
            this.b.pixel * 0.5F * scale, this.b.yaw, 0.0F, mix(this.b.color[i], tint, amount));
      }
   }

   private void burst(double x, double y, double z, int n, int color, double speed, float size) {
      for (int i = 0; i < n; i++) {
         double a = R.nextDouble() * Math.PI * 2.0;
         double v = speed * (0.4 + R.nextDouble());
         Fx.spawn().at(x, y, z)
            .vel(Math.cos(a) * v, speed * (0.3 + R.nextDouble()), Math.sin(a) * v)
            .gravity(11.0F).drag(0.94F).sprite(Sprite.SQUARE).additive(false)
            .size(size * this.s, size * 0.5F * this.s)
            .life(0.6F + R.nextFloat() * 0.6F).color(color).fade(0.0F, 0.3F).collide();
      }
   }

   private void trex(Shapes.Ctx c, float t) {
      float gone = 1.0F - range(t, 3.6F, 4.2F);
      float walk = range(t, 0.0F, 1.2F);
      double root = lerp(7.0F, 2.3F, walk);
      float bend = range(t, 1.5F, 1.9F) - range(t, 2.1F, 2.6F);
      float jaw = Math.max(range(t, 0.9F, 1.3F) * (1.0F - range(t, 1.9F, 2.0F)), range(t, 2.9F, 3.1F) * (1.0F - range(t, 3.3F, 3.45F)));
      int skin = 0xFF3F6B2A, dark = 0xFF2E5020, belly = 0xFF9BA85A;
      double g = gone;
      double sink = (1.0F - gone) * -2.0;
      double step = Math.sin(t * 10.0F) * (1.0F - walk) * 0.35;
      for (int side = -1; side <= 1; side += 2) {
         double off = side * step;
         this.box(c, root + 0.5 + off, 0.9 * g + sink, side * 0.45, 0.28, 0.55 * g, 0.22, 0.25, skin);
         this.box(c, root + 0.55 + off, 0.3 * g + sink, side * 0.45, 0.17, 0.35 * g, 0.17, -0.2, dark);
         this.box(c, root + 0.3 + off, 0.08 + sink, side * 0.45, 0.38 * g, 0.09, 0.22 * g, 0.0, dark);
      }
      this.box(c, root + 0.4, 1.75 + sink, 0.0, 1.0 * g, 0.62 * g, 0.55 * g, -0.2 + bend * 0.25, skin);
      this.box(c, root + 0.2, 1.45 + sink, 0.0, 0.8 * g, 0.3 * g, 0.5 * g, -0.2 + bend * 0.25, belly);
      for (int i = 0; i < 5; i++) {
         double sway = Math.sin(t * 3.0F - i * 0.6F) * 0.12 * i;
         this.box(c, root + 1.5 + i * 0.55, 1.75 - i * 0.08 + sway * 0.3 + sink, sway, 0.36 * g, (0.42 - i * 0.07) * g, (0.38 - i * 0.065) * g, -0.05, skin);
         this.box(c, root + 0.1 + i * 0.5, 2.42 - i * 0.13 + sink, 0.0, 0.09 * g, 0.16 * g, 0.07 * g, 0.7, 0xFFB03A2E);
      }
      /* head swoops down to the victim */
      double hx = lerp((float) (root - 1.1), 0.35F, bend);
      double hy = lerp(2.75F, this.h * 0.75F + 0.3F, bend) + sink;
      double tilt = bend * 0.55;
      this.box(c, (hx + root - 0.3) * 0.5, (hy + 2.0 + sink) * 0.5, 0.0, 0.55 * g, 0.34 * g, 0.34 * g, Math.atan2(2.0 + sink - hy, root - 0.3 - hx), skin);
      this.box(c, hx - 0.15, hy + 0.18, 0.0, 0.7 * g, 0.3 * g, 0.42 * g, tilt, skin);
      this.box(c, hx - 0.25, hy - 0.2 - jaw * 0.45, 0.0, 0.58 * g, 0.12 * g, 0.34 * g, tilt + jaw * 0.35, dark);
      for (int side = -1; side <= 1; side += 2) {
         this.box(c, hx - 0.1, hy + 0.32, side * 0.43 * g, 0.1 * g, 0.08 * g, 0.03 * g, tilt, 0xFFFFD21F);
         for (int i = 0; i < 4; i++) {
            this.box(c, hx - 0.75 + i * 0.27, hy - 0.16, side * 0.34 * g, 0.045 * g, 0.11 * g, 0.045 * g, tilt, 0xFFF4F0E0);
         }
         this.box(c, root - 0.55, 1.55 + sink, side * 0.55, 0.28 * g, 0.08 * g, 0.08 * g, 0.6, dark);
      }
      if (t < 1.9F) {
         this.victim(c, 0.0, 0.0, 0.0, 1.0F, 0, 0.0F);
      } else {
         if (!this.hit) {
            this.hit = true;
            this.burst(this.px, this.py + this.h * 0.6, this.pz, 30, 0xFFB31217, 2.6, 0.08F);
            CameraFx.shake(0.7F * this.k.shake());
         }
         double mouth = hx - 0.45;
         double dx = this.wx(mouth, 0.0) - this.px;
         double dz = this.wz(mouth, 0.0) - this.pz;
         double dy = (hy - 0.05) * this.s - this.h * 0.5;
         this.victim(c, dx, dy, dz, 0.7F * (1.0F - range(t, 2.8F, 3.2F)), 0, 0.0F);
      }
   }

   private void dragon(Shapes.Ctx c, float t) {
      float in = range(t, 0.0F, 1.0F);
      float out = range(t, 3.1F, 4.2F);
      double a = lerp(12.0F, 4.2F, in) - out * 10.0F;
      double y = lerp(7.0F, 3.4F, in) + out * 6.0F + Math.sin(t * 6.0F) * 0.18;
      int skin = 0xFF3B1E5C, dark = 0xFF26123D, wing = 0xFF6A2FA0, horn = 0xFFD9A62E;
      this.box(c, a + 0.6, y, 0.0, 1.0, 0.42, 0.45, 0.1, skin);
      this.box(c, a - 0.6, y + 0.25, 0.0, 0.55, 0.22, 0.24, -0.45, skin);
      this.box(c, a - 1.3, y + 0.35, 0.0, 0.45, 0.28, 0.3, 0.3, skin);
      this.box(c, a - 1.65, y + 0.06, 0.0, 0.34, 0.08, 0.22, 0.6, dark);
      for (int i = 0; i < 7; i++) {
         double sway = Math.sin(t * 5.0F - i * 0.7F) * 0.07 * i;
         this.box(c, a + 1.8 + i * 0.42, y - 0.04 * i + sway, 0.0, 0.26, 0.26 - i * 0.03, 0.26 - i * 0.03, 0.0, i % 2 == 0 ? skin : dark);
      }
      double flap = Math.sin(t * 7.0F);
      for (int side = -1; side <= 1; side += 2) {
         this.box(c, a - 1.3, y + 0.52, side * 0.31, 0.12, 0.07, 0.03, 0.3, 0xFFFFE23A);
         this.box(c, a - 0.95, y + 0.72, side * 0.2, 0.34, 0.07, 0.07, 0.35, horn);
         for (int i = 0; i < 6; i++) {
            double reach = 0.55 + i * 0.42;
            double lift = y + 0.3 + flap * reach * 0.55;
            this.box(c, a + 0.5 + i * 0.12, lift, side * reach, 0.75 - i * 0.09, 0.05, 0.22, 0.0, wing);
            this.box(c, a + 0.0 + i * 0.22, lift + 0.05, side * reach, 0.09, 0.09, 0.23, 0.0, dark);
         }
      }
      boolean breathing = t > 1.1F && t < 2.7F;
      if (breathing) {
         double mx = this.wx(a - 1.85, 0.0), my = this.py + (y + 0.2) * this.s, mz = this.wz(a - 1.85, 0.0);
         double dx = this.px - mx, dy = this.py + this.h * 0.4 - my, dz = this.pz - mz;
         int n = Math.max(1, (int) (c.dt * 130.0F + R.nextFloat()));
         for (int i = 0; i < n; i++) {
            float life = 0.3F + R.nextFloat() * 0.12F;
            Fx.spawn().at(mx, my, mz)
               .vel(dx / life + (R.nextDouble() - 0.5) * 2.0, dy / life + (R.nextDouble() - 0.5) * 2.0, dz / life + (R.nextDouble() - 0.5) * 2.0)
               .drag(1.0F).sprite(Sprite.GLOW).size(0.14F * this.s, 0.55F * this.s).life(life)
               .color(mix(0xFFFF5A0A, 0xFFFFD84A, R.nextFloat())).fade(0.0F, 0.35F);
         }
         c.sprite(Sprite.GLOW, mx, my, mz, 0.6F * this.s, 0.0F, 0xCCFFB030);
         c.sprite(Sprite.GLOW, this.px, this.py + this.h * 0.4, this.pz, 1.1F * this.s, 0.0F, 0x99FF6A10);
      }
      if (t < 2.5F) {
         this.victim(c, 0.0, 0.0, 0.0, 1.0F, 0xFF151010, range(t, 1.4F, 2.4F));
      } else {
         float fall = range(t, 2.5F, 3.2F);
         float fade = 1.0F - range(t, 3.4F, 4.0F);
         for (int i = 0; i < this.b.count; i++) {
            double q = fall * (0.6 + (i * 37 % 100) / 250.0);
            q = Math.min(1.0, q * 1.4);
            double spread = 1.0 + q * 0.7;
            c.cube(this.px + (this.b.x[i] - this.px) * spread,
               this.b.y[i] + (this.py + this.b.pixel * 0.5 - this.b.y[i]) * q * q,
               this.pz + (this.b.z[i] - this.pz) * spread,
               this.b.pixel * 0.5F * fade, this.b.yaw + (float) q, (float) q, 0xFF231C1A);
         }
      }
   }

   private void portal(Shapes.Ctx c, double a, float open, float t, int c0, int c1) {
      for (int ring = 0; ring < 3; ring++) {
         double r = (1.5 - ring * 0.4) * open;
         int n = 28 - ring * 7;
         for (int i = 0; i < n; i++) {
            double ang = i * Math.PI * 2.0 / n + t * (2.0 + ring) * (ring % 2 == 0 ? 1 : -1);
            this.box(c, a, 1.35 + Math.sin(ang) * r, Math.cos(ang) * r, 0.05, 0.11 * open, 0.11 * open, 0.0, i % 2 == 0 ? c0 : c1);
         }
      }
      c.sprite(Sprite.GLOW, this.wx(a, 0.0), this.py + 1.35 * this.s, this.wz(a, 0.0), 1.7F * open * this.s, 0.0F, c0 & 0x66FFFFFF);
   }

   /** A train part, cut off outside the two portals. */
   private void car(Shapes.Ctx c, double a, double y, double q, double hx, double hy, double hz, int color) {
      double lo = Math.max(-5.0, a - hx), hi = Math.min(5.0, a + hx);
      if (hi > lo) {
         this.box(c, (lo + hi) * 0.5, y, q, (hi - lo) * 0.5, hy, hz, 0.0, color);
      }
   }

   private void train(Shapes.Ctx c, float t) {
      float open = range(t, 0.0F, 0.6F) * (1.0F - range(t, 3.7F, 4.2F));
      this.portal(c, -5.0, open, t, 0xFF9B4DFF, 0xFF4B1FA8);
      this.portal(c, 5.0, open, t, 0xFFFFB020, 0xFFC25E00);
      for (int i = -10; i <= 10; i++) {
         this.box(c, i * 0.48, 0.03, 0.0, 0.09, 0.03, 0.75 * open, 0.0, 0xFF6B4A2B);
      }
      for (int side = -1; side <= 1; side += 2) {
         this.box(c, 0.0, 0.09, side * 0.5, 5.0 * open, 0.04, 0.05, 0.0, 0xFFC9CDD3);
      }
      /* nose of the locomotive, moving toward +a */
      double nose = -5.0 + (t - 0.7) * 7.0;
      int red = 0xFFB3202A, black = 0xFF1C1C20, gold = 0xFFE0B03A;
      if (t > 0.7F) {
         this.car(c, nose - 0.9, 0.95, 0.0, 0.8, 0.45, 0.45, red);
         this.car(c, nose - 2.1, 1.3, 0.0, 0.45, 0.8, 0.58, red);
         this.car(c, nose - 2.1, 2.15, 0.0, 0.55, 0.07, 0.66, black);
         this.car(c, nose - 0.45, 1.65, 0.0, 0.14, 0.32, 0.14, black);
         this.car(c, nose - 0.05, 0.9, 0.0, 0.08, 0.28, 0.28, gold);
         this.car(c, nose - 0.1, 0.38, 0.0, 0.28, 0.14, 0.55, black);
         for (int side = -1; side <= 1; side += 2) {
            this.car(c, nose - 2.1, 1.55, side * 0.59, 0.24, 0.24, 0.02, 0xFFFFE9A0);
            for (int i = 0; i < 3; i++) {
               this.car(c, nose - 0.55 - i * 0.8, 0.38, side * 0.53, 0.25, 0.25, 0.07, black);
            }
         }
         for (int w = 0; w < 2; w++) {
            double mid = nose - 4.2 - w * 2.6;
            this.car(c, mid, 1.2, 0.0, 1.15, 0.6, 0.55, 0xFF24407A);
            this.car(c, mid, 1.86, 0.0, 1.2, 0.08, 0.6, 0xFFB8BEC8);
            this.car(c, mid + 1.3, 0.75, 0.0, 0.16, 0.08, 0.1, black);
            for (int side = -1; side <= 1; side += 2) {
               for (int i = -1; i <= 1; i++) {
                  this.car(c, mid + i * 0.65, 1.35, side * 0.56, 0.2, 0.22, 0.02, 0xFFFFE9A0);
               }
               this.car(c, mid - 0.7, 0.45, side * 0.5, 0.22, 0.22, 0.07, black);
               this.car(c, mid + 0.7, 0.45, side * 0.5, 0.22, 0.22, 0.07, black);
            }
         }
         if (nose - 0.45 < 5.0 && nose - 0.45 > -5.0 && R.nextFloat() < c.dt * 25.0F) {
            Fx.spawn().at(this.wx(nose - 0.45, 0.0), this.py + 2.1 * this.s, this.wz(nose - 0.45, 0.0))
               .vel(0.0, 1.2, 0.0).drag(0.9F).sprite(Sprite.SMOKE).additive(false)
               .size(0.25F * this.s, 0.8F * this.s).life(0.9F).color(0xFFBFC3C9).fade(0.05F, 0.5F);
         }
      }
      if (nose < -0.3) {
         this.victim(c, 0.0, 0.0, 0.0, 1.0F, 0, 0.0F);
      } else {
         if (!this.hit) {
            this.hit = true;
            this.burst(this.px, this.py + this.h * 0.5, this.pz, 28, 0xFFFFC440, 3.5, 0.07F);
            CameraFx.shake(0.9F * this.k.shake());
         }
         double at = nose + 0.4;
         if (at < 5.0) {
            this.victim(c, this.wx(at, 0.0) - this.px, 0.35 * this.s, this.wz(at, 0.0) - this.pz, 1.0F, 0, 0.0F);
         }
      }
   }

   private void gift(Shapes.Ctx c, float t) {
      float rise = range(t, 0.0F, 0.6F);
      float close = range(t, 0.7F, 1.2F);
      float pop = range(t, 2.1F, 2.6F);
      float gone = 1.0F - range(t, 3.0F, 3.6F);
      double half = Math.max(0.75, this.h / this.s * 0.45);
      double tall = Math.max(1.4, this.h / this.s + 0.2);
      double shake = t > 1.3F && t < 2.1F ? Math.sin(t * 55.0F) * 0.07 * range(t, 1.3F, 2.1F) : 0.0;
      double wall = tall * rise * gone;
      int blue = 0xFF2E7BE0, side2 = 0xFF2567C0, ribbon = 0xFFFFD23F;
      if (t < 1.2F) {
         this.victim(c, 0.0, 0.0, 0.0, 1.0F, 0, 0.0F);
      }
      for (int side = -1; side <= 1; side += 2) {
         this.box(c, shake + side * half, wall * 0.5, 0.0, 0.06 * gone, wall * 0.5, half * gone, 0.0, side2);
         this.box(c, shake, wall * 0.5, side * half, half * gone, wall * 0.5, 0.06 * gone, 0.0, blue);
         this.box(c, shake, wall * 0.5, side * (half + 0.07), 0.14 * gone, wall * 0.5, 0.02 * gone, 0.0, ribbon);
         this.box(c, shake + side * (half + 0.07), wall * 0.5, 0.0, 0.02 * gone, wall * 0.5, 0.14 * gone, 0.0, ribbon);
      }
      double lid = lerp((float) tall + 4.0F, (float) tall, close) + pop * 3.5;
      double roll = pop * 2.6;
      double slide = pop * 2.0 + shake;
      this.box(c, slide, lid, 0.0, (half + 0.14) * gone, 0.14 * gone, (half + 0.14) * gone, roll, blue);
      this.box(c, slide, lid + 0.01, 0.0, 0.16 * gone, 0.155 * gone, (half + 0.16) * gone, roll, ribbon);
      for (int side = -1; side <= 1; side += 2) {
         this.box(c, slide + side * 0.28, lid + 0.32, 0.0, 0.28 * gone, 0.1 * gone, 0.14 * gone, side * 0.55 + roll, ribbon);
      }
      if (t > 2.1F && !this.hit) {
         this.hit = true;
         int[] colors = {0xFFFF3B6B, 0xFFFFD23F, 0xFF3BE07A, 0xFF35B6FF, 0xFFB45CFF};
         for (int color : colors) {
            this.burst(this.px, this.py + tall * this.s, this.pz, 24, color, 3.4, 0.07F);
         }
         CameraFx.shake(0.6F * this.k.shake());
      }
      if (t > 2.1F) {
         /* a jack-in-the-box head on a spring */
         double top = lerp(0.3F, (float) tall + 0.9F, pop) * gone + Math.sin(t * 14.0F) * 0.12 * (1.0F - range(t, 2.6F, 3.0F));
         for (int i = 0; i < 7; i++) {
            this.box(c, i % 2 == 0 ? 0.09 : -0.09, top * i / 8.0, 0.0, 0.18 * gone, 0.045 * gone, 0.18 * gone, 0.0, 0xFFC9CDD3);
         }
         this.box(c, 0.0, top, 0.0, 0.36 * gone, 0.34 * gone, 0.34 * gone, 0.0, 0xFFFFF2E0);
         this.box(c, 0.0, top - 0.02, 0.37 * gone, 0.09 * gone, 0.09 * gone, 0.06 * gone, 0.0, 0xFFE0242F);
         for (int side = -1; side <= 1; side += 2) {
            this.box(c, side * 0.15 * gone, top + 0.12, 0.35 * gone, 0.06 * gone, 0.06 * gone, 0.02 * gone, 0.0, 0xFF101014);
         }
         this.box(c, 0.0, top + 0.44 * gone, 0.0, 0.24 * gone, 0.14 * gone, 0.24 * gone, 0.0, 0xFFE0242F);
         this.box(c, 0.0, top + 0.66 * gone, 0.0, 0.1 * gone, 0.1 * gone, 0.1 * gone, 0.0, ribbon);
      }
   }

   private void ash(Shapes.Ctx c, float t) {
      float grey = range(t, 0.0F, 1.1F);
      float fade = 1.0F - range(t, 3.3F, 4.1F);
      float low = Float.MAX_VALUE, high = -Float.MAX_VALUE;
      for (int i = 0; i < this.b.count; i++) {
         low = Math.min(low, this.b.y[i]);
         high = Math.max(high, this.b.y[i]);
      }
      for (int i = 0; i < this.b.count; i++) {
         float up = (this.b.y[i] - low) / Math.max(0.01F, high - low);
         float noise = (i * 7919 % 100) / 100.0F;
         float start = 1.2F + (1.0F - up) * 1.3F + noise * 0.25F;
         float q = Math.max(0.0F, Math.min(1.0F, (t - start) / 0.8F));
         int color = mix(this.b.color[i], noise > 0.5F ? 0xFF6E6A68 : 0xFF45413F, grey);
         if (t > 0.9F && t < 2.6F && (i + (int) (t * 9.0F)) % 37 == 0) {
            color = 0xFFFF7A1E; /* glowing embers */
         }
         double angle = i * 2.399963;
         double spread = q * noise * 0.7 * this.s;
         double y = this.b.y[i] + (this.py + this.b.pixel * 0.3 + noise * 0.12 - this.b.y[i]) * q * q;
         float half = this.b.pixel * 0.5F * (1.0F - 0.55F * q) * fade;
         c.cube(this.b.x[i] + Math.cos(angle) * spread, y, this.b.z[i] + Math.sin(angle) * spread, half,
            this.b.yaw + q * 3.0F, q * 2.0F, color);
         if (q > 0.0F && q < 0.5F && R.nextFloat() < c.dt * 1.5F) {
            Fx.spawn().at(this.b.x[i], this.b.y[i], this.b.z[i])
               .vel((R.nextDouble() - 0.3) * 1.2, 0.2 + R.nextDouble() * 0.5, (R.nextDouble() - 0.5) * 0.8)
               .gravity(0.6F).drag(0.95F).sprite(Sprite.SQUARE).additive(false)
               .size(0.04F * this.s, 0.02F * this.s).life(1.0F + R.nextFloat()).color(0xFF77716D).fade(0.0F, 0.4F);
         }
      }
   }
}
