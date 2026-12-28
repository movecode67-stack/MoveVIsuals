package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Sounds;
import com.poppo.wifiVisuals.client.render.world.fx.CameraFx;
import com.poppo.wifiVisuals.client.render.world.fx.Debris;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import com.poppo.wifiVisuals.client.render.world.fx.Voxels;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillScenes {
   private static final Random R = new Random();
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);

   private KillScenes() {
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

   private static Vec3d flat(Vec3d v) {
      Vec3d f = new Vec3d(v.x, 0.0, v.z);
      return f.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : f.normalize();
   }

   static boolean humanoid(Voxels.Body b) {
      return b.limbs == null && Math.abs(b.height / b.pixel - 30.7F) < 0.6F;
   }

   private static float[] euler(float yaw, float pitch, float roll) {
      float cy = (float)Math.cos(yaw);
      float sy = (float)Math.sin(yaw);
      float cp = (float)Math.cos(pitch);
      float sp = (float)Math.sin(pitch);
      float cr = (float)Math.cos(roll);
      float sr = (float)Math.sin(roll);
      return new float[]{
         cy * cr + sy * sp * sr, -cy * sr + sy * sp * cr, sy * cp, cp * sr, cp * cr, -sp, -sy * cr + cy * sp * sr, sy * sr + cy * sp * cr, cy * cp
      };
   }

   private static void box(Shapes.Ctx c, double x, double y, double z, float[] m, float sx, float sy, float sz, int col) {
      c.cube(x, y, z, m[0] * sx, m[3] * sx, m[6] * sx, m[1] * sy, m[4] * sy, m[7] * sy, m[2] * sz, m[5] * sz, m[8] * sz, col);
   }

   private static void arc(Shapes.Ctx c, Vec3d o, double r, double a0, double a1, float w, int color) {
      if (!(r <= 0.001) && color >>> 24 >= 2) {
         int n = Math.max(6, (int)(Math.abs(a1 - a0) * Math.max(8.0, r * 16.0)));
         int soft = Colors.fade(color, 0.25F);
         double px = o.x + Math.cos(a0) * r;
         double pz = o.z + Math.sin(a0) * r;

         for (int i = 1; i <= n; i++) {
            double a = a0 + (a1 - a0) * i / n;
            double x = o.x + Math.cos(a) * r;
            double z = o.z + Math.sin(a) * r;
            c.ribbon(px, o.y, pz, x, o.y, z, w * 3.2F, w * 3.2F, soft, soft);
            c.ribbon(px, o.y, pz, x, o.y, z, w, w, color, color);
            px = x;
            pz = z;
         }
      }
   }

   private static void chord(Shapes.Ctx c, Vec3d o, double r, double a0, double a1, float w, int color) {
      c.ribbon(
         o.x + Math.cos(a0) * r,
         o.y,
         o.z + Math.sin(a0) * r,
         o.x + Math.cos(a1) * r,
         o.y,
         o.z + Math.sin(a1) * r,
         w,
         w,
         color,
         color
      );
   }

   static void glyph(Shapes.Ctx c, int seed, Vec3d o, Vec3d t, Vec3d u, float size, float w, int color) {
      int h = seed * -1640531535 + 2135587861;
      h ^= h >>> 15;
      h *= 739982445;
      h ^= h >>> 12;
      int strokes = 3 + (h >>> 7 & 1);
      int last = Math.floorMod(h, 9);

      for (int s = 0; s < strokes; s++) {
         h = h * 1103515245 + 12345;
         int next = Math.floorMod(h >>> 8, 9);
         if (next == last) {
            next = (next + 4) % 9;
         }

         int from = (h & 65536) != 0 ? last : Math.floorMod(h >>> 20, 9);
         if (from == next) {
            from = (from + 2) % 9;
         }

         Vec3d a = o.add(t.multiply((from % 3 - 1) * size * 0.5)).add(u.multiply((from / 3 - 1) * size * 0.62));
         Vec3d b = o.add(t.multiply((next % 3 - 1) * size * 0.5)).add(u.multiply((next / 3 - 1) * size * 0.62));
         c.ribbon(a, b, w, w, color, color);
         last = next;
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Barrage extends Shapes.Shape {
      static final float[] AT = new float[]{0.12F, 0.34F, 0.52F, 0.67F, 0.8F, 1.13F};
      static final float DUR = 3.8F;
      private static final int CHAR = -15461865;
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final float s;
      final float half;
      final float volume;
      final double floor;
      final int color;
      final int ice;
      final int debrisStride;
      final Vec3d feet;
      final List<List<Vec3d>> bolts = new ArrayList();
      final List<List<Vec3d>> branches = new ArrayList();
      private final List<List<Vec3d>> closingBolts;
      private final List<List<Vec3d>> finaleGround;
      private final KillPlayerSkin skin;
      private final KillShowcase.Puppet player;
      final boolean[] struck = new boolean[AT.length];
      final float[] charL;
      final float[] fadeAt;
      final KillScenes.Shards shards;
      final long seed = KillScenes.R.nextLong();
      boolean burst;

      Barrage(KillVoxels.Kill k, int color, float volume, KillPlayerSkin skin) {
         super(3.8F);
         this.kill = k;
         this.b = k.body();
         this.skin = skin;
         this.player = skin == null ? null : skin.model();
         this.s = k.s();
         this.half = this.b.pixel * 0.5F;
         this.color = color;
         this.volume = volume;
         this.ice = Colors.mixWhite(color, 0.75F);
         this.debrisStride = Math.max(1, (this.b.count + 259) / 260);
         this.floor = KillVoxels.ground(k.pos());
         this.feet = new Vec3d(this.b.origin.x, this.floor + 0.02, this.b.origin.z);
         Random r = new Random(this.seed);

         for (int i = 0; i < AT.length; i++) {
            boolean last = i == AT.length - 1;
            double a = i * 2.399963;
            double d = (1.08 + i * 0.24) * this.s;
            Vec3d top = this.feet.add(Math.cos(a) * d, (last ? 19.0 : 7.8 + i * 0.93) * this.s, Math.sin(a) * d);
            List<Vec3d> trace = KillStrikes.jagged(top, this.feet, last ? 5 : 4, top.distanceTo(this.feet) * 0.22, r);
            this.bolts.add(trace);
            Vec3d branch = (Vec3d)trace.get(last ? 22 : 11);
            this.branches
               .add(
                  KillStrikes.jagged(
                     branch, this.feet.add(Math.cos(a + 1.0) * d * 1.41, 0.24 * this.s, Math.sin(a + 1.0) * d * 1.41), 3, this.s * 0.76, r
                  )
               );
         }

         this.closingBolts = List.of(
            KillStrikes.jagged(this.feet.add(-3.3 * this.s, 10.4 * this.s, 1.8 * this.s), this.feet, 4, 2.3 * this.s, r),
            KillStrikes.jagged(this.feet.add(2.77 * this.s, 7.8 * this.s, -1.8 * this.s), this.feet, 4, 1.9 * this.s, r)
         );
         this.finaleGround = KillStormFlash.groundForks(this.feet, 4.1F * this.s, 10, r);
         this.charL = new float[this.b.count];
         this.fadeAt = new float[this.b.count];
         this.shards = new KillScenes.Shards(this.b.count, this.half, this.floor);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         VertexConsumer victim = this.skin != null && age < AT[AT.length - 1] ? this.skin.vertices(c) : null;
         this.drawScene(c, victim, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer victim, float age) {
         float dt = Math.min(c.dt, 0.05F);
         Random flick = new Random(this.seed + (long)(age / 0.035F) * 104729L);
         float flash = 0.0F;

         for (int j = 0; j < AT.length; j++) {
            float t = age - AT[j];
            if (!(t < -0.071F) && !(t > 0.89F)) {
               boolean last = j == AT.length - 1;
               List<Vec3d> bolt = (List<Vec3d>)this.bolts.get(j);
               int tint = Colors.lerp(this.color, this.ice, j * 0.095F);
               float w = (last ? 0.202F : 0.055F + 0.01F * j) * this.s;
               if (t < 0.0F) {
                  float lead = Easing.outCubic(KillScenes.clamp01(1.0F + t / 0.071F));
                  KillStormFlash.channel(c, bolt, 1 + (int)((bolt.size() - 1) * lead), w * 0.66F, tint, 0.49F, 0.23F);
               } else {
                  if (!this.struck[j]) {
                     this.struck[j] = true;
                     this.strike(j, last);
                  }

                  float power = (float)Math.exp(-t / (last ? 0.157F : 0.083F));
                  KillStormFlash.returnStroke(c, bolt, w, tint, power, 0.21F);
                  List<Vec3d> branch = (List<Vec3d>)this.branches.get(j);
                  KillStormFlash.channel(c, branch, branch.size(), w * 0.54F, this.color, power * 0.9F, 0.67F);
                  if (power > 0.03F) {
                     c.sprite(
                        Sprite.PIXEL_STAR,
                        this.feet.x,
                        this.feet.y + 0.25 * this.s,
                        this.feet.z,
                        (last ? 1.65F : 0.53F + 0.11F * j) * this.s,
                        j * 0.61F,
                        Colors.fade(this.ice, power * 0.8F)
                     );
                  }

                  KillStormFlash.wave(c, this.feet, t, last ? 0.86F : 0.44F, (last ? 4.35F : 0.93F + 0.21F * j) * this.s, tint, j * 0.48F);
                  if (last) {
                     this.drawFinale(c, t);
                  }

                  flash = Math.max(flash, power);
               }
            }
         }

         if (!this.burst) {
            double j = 0.035 * this.s * flash;
            if (victim != null) {
               this.player
                  .place(
                     this.b.origin.add(j * Math.sin(age * 55.0), flash * 0.09 * this.s, 0.0), this.b.right, this.b.forward, this.b.height / 30.7F, 0.0
                  );
               this.player.rootPitch = -0.16F * flash;
               this.player.roll[2] = 0.32F * flash;
               this.player.roll[3] = -0.37F * flash;
               this.player.look(1.0F, -1.0E9, 0.0F, 0.0F, Colors.lerp(-1, this.ice, flash * 0.59F));
               this.player.draw(victim, null, c.cam);
            } else {
               for (int i = 0; i < this.b.count; i++) {
                  double x = this.b.x[i] + (flick.nextDouble() - 0.5) * j;
                  double y = this.b.y[i] + (flick.nextDouble() - 0.5) * j * 0.5;
                  double z = this.b.z[i] + (flick.nextDouble() - 0.5) * j;
                  int col = Colors.lerp(Colors.lerp(this.b.color[i], -15461865, this.charL[i] * 0.85F), this.ice, flash * 0.85F);
                  c.cube(x, y, z, this.half, this.b.yaw, 0.0F, col);
                  if (flash > 0.3F && i % 6 == 0) {
                     c.sprite(Sprite.GLOW, x, y, z, this.half * 8.0F, 0.0F, Colors.fade(this.color, 0.4F * flash));
                  }
               }
            }

            if (age > 0.05F && flick.nextFloat() < 0.6F) {
               int nn = 1 + flick.nextInt(2);

               for (int i = 0; i < nn; i++) {
                  Vec3d a = new Vec3d(
                     this.feet.x + (flick.nextDouble() - 0.5) * 0.6,
                     this.floor + flick.nextDouble() * this.b.height,
                     this.feet.z + (flick.nextDouble() - 0.5) * 0.6
                  );
                  Vec3d e = a.add((flick.nextDouble() - 0.5) * 0.6, (flick.nextDouble() - 0.5) * 0.6, (flick.nextDouble() - 0.5) * 0.6);
                  KillStrikes.bolt(c, KillStrikes.jagged(a, e, 3, 0.2, flick), 99, 0.01F * this.s, this.color, 0.8F, 0.5F);
               }
            }
         } else {
            if (dt > 0.0F) {
               this.shards.step(dt, 15.0F);
            }

            float since = age - AT[AT.length - 1];
            float heat = (float)Math.exp(-since / 0.45F);
            int ember = Colors.mixWhite(this.color, 0.48F);

            for (int i = 0; i < this.b.count; i += this.debrisStride) {
               float d = KillScenes.clamp01((age - this.fadeAt[i]) / 0.5F);
               if (!(d >= 1.0F)) {
                  int order = i / this.debrisStride;
                  int base = Colors.lerp(this.b.color[i], -13548453, 0.44F + this.charL[i] * 0.23F);
                  int col = Colors.lerp(base, order % 6 == 0 ? this.ice : ember, heat * 0.49F + d * 0.27F);
                  float size = this.half * (order % 4 == 0 ? 1.61F : 1.14F) * (1.0F - d);
                  c.cube(this.shards.x[i], this.shards.y[i], this.shards.z[i], size, this.shards.yaw[i], this.shards.pitch[i], col);
                  if (heat > 0.1F && order % 7 == 0) {
                     c.sprite(Sprite.PIXEL_PLUS, this.shards.x[i], this.shards.y[i], this.shards.z[i], size * 3.6F, 0.0F, Colors.fade(this.ice, 0.56F * heat));
                  }
               }
            }

            float cr = KillScenes.clamp01(1.0F - since / 1.4F);
            if (cr > 0.0F && flick.nextFloat() < 0.7F) {
               for (int i = 0; i < 2; i++) {
                  double an = flick.nextDouble() * Math.PI * 2.0;
                  double len = (0.6 + flick.nextDouble() * 1.4) * this.s;
                  Vec3d a = this.feet.add(0.0, 0.03, 0.0);
                  Vec3d e = a.add(Math.cos(an) * len, 0.0, Math.sin(an) * len);
                  List<Vec3d> arc = KillStrikes.jagged(a, e, 3, len * 0.35, flick);

                  for (int q = 0; q < arc.size(); q++) {
                     arc.set(q, new Vec3d(((Vec3d)arc.get(q)).x, this.floor + 0.035, ((Vec3d)arc.get(q)).z));
                  }

                  KillStrikes.bolt(c, arc, arc.size(), 0.014F * this.s, this.color, cr * (0.5F + 0.5F * flick.nextFloat()), 0.6F);
               }
            }
         }
      }

      private void drawFinale(Shapes.Ctx c, float age) {
         for (int i = 0; i < this.closingBolts.size(); i++) {
            float phase = age - (i == 0 ? 0.038F : 0.105F);
            if (!(phase < 0.0F)) {
               float power = (i == 0 ? 0.88F : 0.72F) * (float)Math.exp(-phase / 0.103F);
               KillStormFlash.returnStroke(c, (List<Vec3d>)this.closingBolts.get(i), this.s * (i == 0 ? 0.108F : 0.081F), this.color, power, 0.39F);
            }
         }

         KillStormFlash.groundDischarge(c, this.finaleGround, age, this.s * 1.36F, this.ice);
         KillStormFlash.wave(c, this.feet.add(0.0, 0.004, 0.0), age - 0.1F, 0.69F, 2.94F * this.s, this.color, -0.46F);
         KillStormFlash.embers(c, this.feet, age, this.s * 1.4F, this.color, 43, 0.0F);
      }

      private void strike(int j, boolean last) {
         Vec3d p = this.feet;
         CameraFx.shake((last ? 1.37F : 0.3F + j * 0.027F) * this.kill.shake());
         Fx.spawn()
            .at(p.x, p.y + 0.01 + j * 0.002, p.z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.GLOW)
            .size((last ? 2.6F : 1.3F) * this.s, 1.0F * this.s)
            .life(last ? 1.8F : 0.8F)
            .color(Colors.withAlpha(this.color, 0.7F))
            .fade(0.0F, 1.0F)
            .flicker(0.15F);
         int sparks = last ? 31 : 9;

         for (int i = 0; i < sparks; i++) {
            double a = KillScenes.R.nextDouble() * Math.PI * 2.0;
            double v = (last ? 3.0 : 1.5) + KillScenes.R.nextDouble() * (last ? 7.0 : 3.5);
            Fx.spawn()
               .at(p.x, p.y + 0.15, p.z)
               .vel(Math.cos(a) * v, 1.5 + KillScenes.R.nextDouble() * (last ? 6 : 3), Math.sin(a) * v)
               .drag(0.9F)
               .gravity(11.0F)
               .sprite(Sprite.SPARK)
               .size(0.025F * this.s)
               .streak(0.16F)
               .life(0.35F + KillScenes.R.nextFloat() * 0.4F)
               .color(Colors.mixWhite(this.color, 0.6F))
               .collide();
         }

         for (int i = 0; i < this.b.count; i++) {
            this.charL[i] = Math.min(1.0F, this.charL[i] + 0.06F + KillScenes.R.nextFloat() * (last ? 0.5F : 0.22F));
         }

         if (this.volume > 0.0F) {
            if (last) {
               Sounds.playLoud("kill.thunder", 0.86F, this.volume);
               Sounds.playLoud("hit.zeus", 0.9F, this.volume * 0.9F);
            } else {
               Sounds.playLoud("hit.zap", 1.05F + KillScenes.R.nextFloat() * 0.4F, this.volume * 0.75F);
               Sounds.playLoud("kill.thunder", 1.45F + j * 0.06F, this.volume * 0.45F);
            }
         }

         if (last) {
            this.blowApart();
         }
      }

      private void blowApart() {
         this.burst = true;
         float at = AT[AT.length - 1];
         Vec3d o = this.feet.add(0.0, -0.3, 0.0);

         for (int i = 0; i < this.b.count; i += this.debrisStride) {
            Vec3d d = new Vec3d(this.b.x[i] - o.x, this.b.y[i] - o.y, this.b.z[i] - o.z).normalize();
            double sp = (3.0 + KillScenes.R.nextDouble() * 4.5) * this.s;
            this.shards
               .launch(
                  i,
                  this.b.x[i],
                  this.b.y[i],
                  this.b.z[i],
                  d.x * sp,
                  d.y * sp * 0.6 + 2.0 + KillScenes.R.nextDouble() * 2.5,
                  d.z * sp,
                  this.b.yaw,
                  14.0F
               );
            this.fadeAt[i] = at + 1.32F + KillScenes.R.nextFloat() * 0.78F;
         }

         for (int i = 0; i < 12; i++) {
            Fx.spawn()
               .at(
                  this.feet.x + (KillScenes.R.nextDouble() - 0.5) * 0.8,
                  this.feet.y + 0.3 + KillScenes.R.nextDouble() * this.b.height * 0.6,
                  this.feet.z + (KillScenes.R.nextDouble() - 0.5) * 0.8
               )
               .vel((KillScenes.R.nextDouble() - 0.5) * 0.5, 0.7 + KillScenes.R.nextDouble() * 0.6, (KillScenes.R.nextDouble() - 0.5) * 0.5)
               .drag(0.97F)
               .sprite(Sprite.SMOKE)
               .additive(false)
               .size(0.4F * this.s, 1.6F * this.s)
               .life(2.2F)
               .color(-2010107850)
               .fade(0.08F, 0.7F);
         }

         Fx.spawn()
            .at(this.feet.x, this.feet.y + 0.02, this.feet.z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.RIPPLE)
            .size(0.4F * this.s, 4.2F * this.s)
            .life(0.6F)
            .color(Colors.withAlpha(this.ice, 0.85F))
            .fade(0.0F, 1.0F);
      }
   }

   @Environment(EnvType.CLIENT)
   static final class BlackHole extends Shapes.Shape {
      static final float DUR = 3.8F;
      static final float FORM = 0.4F;
      static final float COLLAPSE = 2.45F;
      static final float BANG = 2.72F;
      private static final float PULL = 0.46F;
      private static final float CAPTURE = 2.12F;
      private static final int VOID = -16711421;
      private static final int DEEP = -15398362;
      private static final int RIM = -1778945;
      private static final int VIOLET = -7709441;
      private final KillVoxels.Kill kill;
      private final KillVictim victim;
      private final Voxels.Body body;
      private final float s;
      private final float dir;
      private final double floor;
      private final double distance;
      private final double angle;
      private final double elevation;
      private final Vec3d hole;
      private final Vec3d n;
      private final Vec3d e1;
      private final Vec3d e2;
      private boolean captured;
      private boolean banged;

      BlackHole(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(3.8F);
         this.kill = k;
         this.body = k.body();
         this.victim = new KillVictim(this.body, skin);
         this.s = k.s();
         this.floor = KillVoxels.ground(k.pos());
         this.hole = new Vec3d(this.body.origin.x, this.floor, this.body.origin.z)
            .add(k.away().multiply(0.5 * this.s))
            .add(0.0, this.body.height + 0.9 * this.s, 0.0);
         Vec3d toward = k.away().multiply(-1.0);
         this.n = KillScenes.UP.multiply(Math.cos(0.72)).add(toward.multiply(Math.sin(0.72))).normalize();
         Vec3d[] basis = Shapes.basis(this.n);
         this.e1 = basis[0];
         this.e2 = basis[1];
         this.dir = KillScenes.R.nextBoolean() ? 1.0F : -1.0F;
         Vec3d start = this.body.origin.add(0.0, this.body.height * 0.39, 0.0).subtract(this.hole);
         double x = start.dotProduct(this.e1);
         double y = start.dotProduct(this.e2);
         this.distance = Math.hypot(x, y);
         this.angle = Math.atan2(y, x);
         this.elevation = start.dotProduct(this.n);
      }

      private Vec3d fromDisk(double r, double th, double h) {
         double c = Math.cos(th) * r;
         double sn = Math.sin(th) * r;
         return new Vec3d(
            this.hole.x + this.e1.x * c + this.e2.x * sn + this.n.x * h,
            this.hole.y + this.e1.y * c + this.e2.y * sn + this.n.y * h,
            this.hole.z + this.e1.z * c + this.e2.z * sn + this.n.z * h
         );
      }

      private float radius(float age) {
         if (age >= 2.72F) {
            return 0.0F;
         }

         float form = Easing.outBack(KillScenes.clamp01(age / 0.4F));
         float drawn = Easing.smooth(KillScenes.clamp01((age - 0.46F) / 1.6599998F));
         float swollen = age >= 2.12F ? 0.14F * (float)Math.exp(-(age - 2.12F) / 0.12F) : 0.0F;
         float collapse = 1.0F;
         if (age > 2.45F) {
            float q = (age - 2.45F) / 0.26999998F;
            collapse = q < 0.4F ? 1.0F + 0.28F * Easing.smooth(q / 0.4F) : 1.28F * (1.0F - Easing.smooth((q - 0.4F) / 0.6F));
         }

         return 0.51F * this.s * form * (1.0F + 0.38F * drawn + swollen) * collapse;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float progress) {
         this.drawScene(c, age < 2.12F ? this.victim.vertices(c) : null, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer player, float age) {
         if (!(age >= 3.8F)) {
            if (age < 2.12F) {
               float t = KillScenes.clamp01((age - 0.46F) / 1.6599998F);
               float orbit = Easing.smooth(t);
               float size = 1.0F - 0.98F * Easing.smooth(KillScenes.clamp01((t - 0.5F) / 0.5F));
               double turn = this.dir * (Math.PI * 2) * 0.93 * Math.pow(t, 1.72);
               double pull = 1.0 - Math.pow(t, 1.45);
               Vec3d pivot = this.fromDisk(this.distance * pull, this.angle + turn, this.elevation * (1.0F - orbit));
               float grip = (float)Math.sin(Math.PI * t);
               double tremor = 0.016 * this.s * (1.0F - orbit) * KillScenes.clamp01(age / 0.46F) * Math.sin(age * 38.0F);
               Vec3d feet = pivot.add(this.e1.multiply(tremor)).add(0.0, -this.body.height * 0.39 * size, 0.0);
               this.victim
                  .draw(
                     c,
                     player,
                     feet,
                     size,
                     (float)turn + 0.06F * grip,
                     -1.23F * grip,
                     this.dir * grip * 0.84F,
                     grip * 1.15F,
                     Double.NEGATIVE_INFINITY,
                     1.0F,
                     Colors.lerp(-1, -1778945, 0.49F * orbit)
                  );
            } else if (!this.captured) {
               this.captured = true;
               Fx.spawn()
                  .at(this.hole.x, this.hole.y, this.hole.z)
                  .sprite(Sprite.RING_THIN)
                  .size(0.2F * this.s, 1.3F * this.s)
                  .life(0.3F)
                  .color(-1778945)
                  .fade(0.0F, 1.0F);
               CameraFx.shake(0.21F * this.kill.shake());
            }

            float dt = Math.min(c.dt, 0.05F);
            float rad = this.radius(age);
            if (rad > 0.002F) {
               this.drawHole(c, age, rad);
            }

            if (age > 2.57F && age < 2.72F) {
               float charge = KillScenes.clamp01((age - 2.45F - 0.12F) / 0.14999998F);
               c.sprite(
                  Sprite.PIXEL_PLUS,
                  this.hole.x,
                  this.hole.y,
                  this.hole.z,
                  this.s * (0.12F + 0.22F * charge),
                  age * 4.0F,
                  Colors.fade(-1778945, charge * 0.87F)
               );
            }

            if (age >= 2.72F) {
               float echo = age - 2.72F;
               float rise = Easing.outCubic(KillScenes.clamp01(echo / 0.76F));
               int color = Colors.fade(-1778945, (1.0F - rise) * 0.76F);
               this.ringDisk(c, (0.32F + rise * 2.68F) * this.s, echo * 2.4, 12, 0.02F * this.s, color);
               KillStormFlash.wave(
                  c, new Vec3d(this.hole.x, this.floor + 0.018, this.hole.z), echo - 0.045F, 0.75F, 3.24F * this.s, -7709441, 0.18F
               );
               KillStormFlash.embers(c, this.hole.add(0.0, -0.13, 0.0), echo, this.s * 1.15F, -7709441, 20, 1.1F);
            }

            if (dt > 0.0F && age > 0.15F && age < 2.45F) {
               int m = (int)Math.ceil(dt * 34.0F);

               for (int j = 0; j < m; j++) {
                  double a = KillScenes.R.nextDouble() * Math.PI * 2.0;
                  double r = (2.0 + KillScenes.R.nextDouble() * 1.8) * this.s;
                  Vec3d from = new Vec3d(
                     this.hole.x + Math.cos(a) * r,
                     this.floor + 0.15 + KillScenes.R.nextDouble() * (this.hole.y - this.floor),
                     this.hole.z + Math.sin(a) * r
                  );
                  Vec3d to = this.hole.subtract(from);
                  double len = to.length();
                  Vec3d side = to.crossProduct(this.n).normalize().multiply(this.dir * 0.9);
                  double speed = 3.2 + KillScenes.R.nextDouble() * 1.6;
                  Vec3d v = to.multiply(speed / len).add(side);
                  boolean mote = KillScenes.R.nextInt(3) == 0;
                  Fx.spawn()
                     .at(from.x, from.y, from.z)
                     .vel(v.x, v.y, v.z)
                     .drag(1.0F)
                     .sprite(mote ? Sprite.DOT : Sprite.SMOKE)
                     .additive(mote)
                     .size(mote ? 0.035F * this.s : 0.16F * this.s, 0.01F)
                     .life((float)(len / speed) * 0.92F)
                     .color(mote ? Colors.mixWhite(-7709441, 0.4F) : 1880099862)
                     .fade(0.2F, 0.15F);
               }
            }

            if (!this.banged && age >= 2.72F) {
               this.banged = true;
               this.bang();
            }
         }
      }

      private void drawHole(Shapes.Ctx c, float age, float rad) {
         float form = KillScenes.clamp01(age / 0.4F);
         c.sprite(Sprite.GLOW, this.hole.x, this.hole.y, this.hole.z, rad * 3.2F, 0.0F, Colors.fade(-7709441, 0.27F * form));
         this.drawCore(c, age, rad);
         double spin = age * this.dir * 3.3;

         for (int arm = 0; arm < 3; arm++) {
            double phase = arm * (Math.PI * 2) / 3.0 + spin;
            Vec3d old = this.fromDisk(rad * 1.03, phase, 0.018 * this.s);
            float oldWidth = 0.022F * this.s;

            for (int i = 1; i <= 19; i++) {
               float f = i / 19.0F;
               double rr = rad * (1.03 + 2.39 * f * f);
               double a = phase - this.dir * (f * 2.87 + f * f * 0.82);
               Vec3d p = this.fromDisk(rr, a, 0.032 * this.s * Math.sin(a * 2.0 + arm));
               float width = rad * (0.034F + 0.11F * (float)Math.sin(Math.PI * f));
               int col = Colors.fade(i % 5 == 2 ? -1778945 : -7709441, (1.0F - f * 0.76F) * form * 0.83F);
               c.ribbon(old, p, oldWidth * 2.95F, width * 2.95F, Colors.fade(-7709441, 0.21F * form), Colors.fade(-7709441, 0.21F * form));
               c.ribbon(old, p, oldWidth, width, col, col);
               if (i % 4 == 0) {
                  c.cube(p.x, p.y, p.z, width * 0.82F, (float)a, f * 2.8F, col);
               }

               old = p;
               oldWidth = width;
            }
         }

         this.ringDisk(c, rad * 1.14F, spin * 0.7, 16, rad * 0.066F, Colors.fade(-1778945, form * 0.81F));

         for (int i = 0; i < 28; i++) {
            double t = (age * 0.67 + i * 0.618034) % 1.0;
            double a = i * 2.399963 + spin * 0.52 + this.dir * t * t * 4.1;
            double rr = rad * (1.1 + 2.68 * (1.0 - t) * (1.0 - t));
            Vec3d p = this.fromDisk(rr, a, 0.32 * this.s * Math.sin(i * 1.76) * (1.0 - t));
            float width = rad * (i % 5 == 0 ? 0.116F : 0.055F) * (float)Math.sin(t * Math.PI);
            c.cube(p.x, p.y, p.z, width, (float)a, (float)t * 4.0F, Colors.fade(i % 4 == 0 ? -1778945 : -7709441, form * 0.89F));
         }
      }

      private void drawCore(Shapes.Ctx c, float age, float rad) {
         for (int y = 0; y < 5; y++) {
            double u = Math.PI * (y / 5.0 - 0.5);
            double v = Math.PI * ((y + 1) / 5.0 - 0.5);

            for (int i = 0; i < 12; i++) {
               double a0 = i * (Math.PI * 2) / 12.0 + age * this.dir * 0.62;
               double a1 = a0 + (Math.PI / 6);
               Vec3d a = this.fromDisk(rad * Math.cos(u), a0, rad * Math.sin(u) * 0.75);
               Vec3d b = this.fromDisk(rad * Math.cos(u), a1, rad * Math.sin(u) * 0.75);
               Vec3d d = this.fromDisk(rad * Math.cos(v), a1, rad * Math.sin(v) * 0.75);
               Vec3d e = this.fromDisk(rad * Math.cos(v), a0, rad * Math.sin(v) * 0.75);
               int tint = Colors.lerp(-16711421, -15398362, y == 2 ? 0.17F : 0.45F + i % 4 * 0.14F);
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
                  tint
               );
            }
         }
      }

      private void ringDisk(Shapes.Ctx c, float radius, double phase, int n, float width, int tint) {
         if (tint >>> 24 >= 2) {
            double step = (Math.PI * 2) / n;

            for (int i = 0; i < n; i++) {
               if (i % 5 != 2) {
                  Vec3d a = this.fromDisk(radius, phase + i * step, 0.012 * this.s);
                  Vec3d b = this.fromDisk(radius, phase + (i + 0.9) * step, 0.012 * this.s);
                  c.ribbon(a, b, width, width * 0.86F, tint, tint);
               }
            }
         }
      }

      private void bang() {
         CameraFx.shake(0.84F * this.kill.shake());
         Fx.spawn()
            .at(this.hole.x, this.hole.y, this.hole.z)
            .sprite(Sprite.PIXEL_STAR)
            .size(0.36F * this.s, 2.45F * this.s)
            .life(0.27F)
            .color(-1778945)
            .fade(0.0F, 1.0F);
         Fx.spawn()
            .at(this.hole.x, this.hole.y, this.hole.z)
            .sprite(Sprite.GLOW)
            .size(2.8F * this.s, 0.45F * this.s)
            .life(0.41F)
            .color(Colors.withAlpha(-7709441, 0.59F))
            .fade(0.0F, 1.0F);

         for (int j = 0; j < 12; j++) {
            double a = KillScenes.R.nextDouble() * Math.PI * 2.0;
            double v = 3.0 + KillScenes.R.nextDouble() * 3.5;
            Vec3d dv = this.e1.multiply(Math.cos(a) * v).add(this.e2.multiply(Math.sin(a) * v));
            Fx.spawn()
               .at(this.hole.x, this.hole.y, this.hole.z)
               .vel(dv.x, dv.y, dv.z)
               .drag(0.87F)
               .sprite(Sprite.SMOKE)
               .additive(false)
               .size(0.3F * this.s, 1.1F * this.s)
               .life(0.9F + KillScenes.R.nextFloat() * 0.5F)
               .color(-1073281776)
               .fade(0.02F, 0.7F);
         }

         for (int j = 0; j < 46; j++) {
            Vec3d v = KillScenes.randomDir().multiply(6.0 + KillScenes.R.nextDouble() * 6.0);
            Fx.spawn()
               .at(this.hole.x, this.hole.y, this.hole.z)
               .vel(v.x, v.y, v.z)
               .drag(0.86F)
               .sprite(Sprite.SPARK)
               .size(0.028F * this.s)
               .streak(0.2F)
               .life(0.45F + KillScenes.R.nextFloat() * 0.4F)
               .color(KillScenes.R.nextBoolean() ? -1778945 : -7709441);
         }

         for (int j = 0; j < 16; j++) {
            Vec3d v = KillScenes.randomDir().multiply(2.5 + KillScenes.R.nextDouble() * 3.0);
            Debris.spawn(Debris.Kind.CUBE)
               .at(this.hole.x, this.hole.y, this.hole.z)
               .vel(v.x, v.y + 2.0, v.z)
               .size((0.03F + KillScenes.R.nextFloat() * 0.03F) * this.s)
               .color(j % 4 == 0 ? -15398362 : -16119794)
               .life(2.0F + KillScenes.R.nextFloat())
               .bounce(0.35F)
               .friction(2.4F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Cleave extends Shapes.Shape {
      static final float DUR = 3.9F;
      static final float HOLD = 0.36F;
      static final float DROP = 0.72F;
      static final float TOPPLE = 0.96F;
      static final float FALL = 0.55F;
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final KillScenes.Pieces parts;
      final float s;
      final float half;
      final float slideLen;
      final double floor;
      final float[] nBody;
      final float cutY;
      final Vec3d nw;
      final Vec3d centre;
      final Vec3d along;
      final Vec3d across;
      final Vec3d slideDir;
      final Vec3d pivot;
      final Vec3d tipAxis;
      final boolean[] seam;
      final float[] dis;
      final boolean[] free;
      final int upper;
      final int lower;
      final int hot;
      final int c0;
      boolean dropped;
      boolean toppled;
      boolean landed;

      Cleave(KillVoxels.Kill k) {
         super(3.9F);
         this.kill = k;
         this.b = k.body();
         this.s = k.s();
         this.half = this.b.pixel * 0.5F;
         this.floor = KillVoxels.ground(k.pos());
         this.c0 = k.c0();
         this.hot = Colors.mixWhite(this.c0, 0.7F);
         float side = KillScenes.R.nextBoolean() ? 1.0F : -1.0F;
         float diag = (float)Math.toRadians(36.0F + KillScenes.R.nextFloat() * 16.0F);
         float nx = side * (float)Math.sin(diag);
         float ny = (float)Math.cos(diag);
         float nz = (KillScenes.R.nextFloat() - 0.5F) * 0.25F;
         float nl = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
         this.nBody = new float[]{nx / nl, ny / nl, nz / nl};
         this.cutY = this.b.height * (0.5F + KillScenes.R.nextFloat() * 0.08F);
         int[] label = new int[this.b.count];
         this.seam = new boolean[this.b.count];
         this.dis = new float[this.b.count];

         for (int i = 0; i < this.b.count; i++) {
            float d = this.nBody[0] * this.b.lr[i] + this.nBody[1] * (this.b.lu[i] - this.cutY) + this.nBody[2] * this.b.lf[i];
            label[i] = d > 0.0F ? 0 : 1;
            this.seam[i] = Math.abs(d) < this.b.pixel * 1.15F;
            this.dis[i] = 2.9F + KillScenes.R.nextFloat() * 0.52F;
         }

         this.parts = new KillScenes.Pieces(this.b, label);
         int up = -1;
         int low = -1;

         for (int p = 0; p < this.parts.count; p++) {
            if (this.parts.kind[p] == 0) {
               up = p;
            } else {
               low = p;
            }
         }

         this.upper = up;
         this.lower = low;
         this.free = new boolean[this.parts.count];
         this.nw = this.b
            .right
            .multiply(this.nBody[0])
            .add(0.0, this.nBody[1], 0.0)
            .add(this.b.forward.multiply(this.nBody[2]))
            .normalize();
         this.centre = this.b.origin.add(0.0, this.cutY, 0.0);
         Vec3d down = new Vec3d(0.0, -1.0, 0.0);
         Vec3d t = down.subtract(this.nw.multiply(down.dotProduct(this.nw)));
         this.slideDir = t.lengthSquared() < 1.0E-6 ? this.b.right : t.normalize();
         this.slideLen = 0.29F * this.s;
         Vec3d toYou = k.toPlayer();
         Vec3d a = this.nw.crossProduct(toYou);
         if (a.lengthSquared() < 1.0E-4) {
            a = this.nw.crossProduct(new Vec3d(0.0, 0.0, 1.0));
         }

         this.along = a.normalize();
         this.across = this.nw.crossProduct(this.along).normalize();
         Vec3d away = k.away();
         this.pivot = new Vec3d(this.b.origin.x, this.floor, this.b.origin.z).add(away.multiply(this.b.pixel * 2.2));
         this.tipAxis = KillScenes.UP.crossProduct(away).normalize();
         this.slash();
      }

      private void slash() {
         Fx.spawn()
            .at(this.centre.x, this.centre.y, this.centre.z)
            .sprite(Sprite.PIXEL_STAR)
            .size(0.29F * this.s, 1.42F * this.s)
            .life(0.18F)
            .color(Colors.mixWhite(this.c0, 0.85F))
            .fade(0.0F, 1.0F);

         for (int i = 0; i < 22; i++) {
            Vec3d at = this.centre.add(this.along.multiply((KillScenes.R.nextDouble() - 0.5) * 0.9));
            Vec3d v = this.along
               .multiply((KillScenes.R.nextBoolean() ? 1 : -1) * (3.0 + KillScenes.R.nextDouble() * 4.0))
               .add(this.nw.multiply((KillScenes.R.nextDouble() - 0.5) * 2.0))
               .add(0.0, 1.0, 0.0);
            Fx.spawn()
               .at(at.x, at.y, at.z)
               .vel(v.x, v.y, v.z)
               .drag(0.88F)
               .gravity(8.0F)
               .sprite(Sprite.SPARK)
               .size(0.024F * this.s)
               .streak(0.16F)
               .life(0.3F + KillScenes.R.nextFloat() * 0.3F)
               .color(Colors.mixWhite(this.c0, 0.6F));
         }

         CameraFx.shake(0.25F * this.kill.shake());
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float dt = Math.min(c.dt, 0.05F);
         if (age < 0.46F) {
            Vec3d cross = this.across.multiply(0.54).add(this.nw.multiply(0.84)).normalize();
            Vec3d strike = this.centre.add(this.kill.toPlayer().multiply(0.32 * this.s));
            KillCutArc.draw(c, strike, this.along, cross, 1.92F * this.s, age, this.c0, true);
         }

         if (!this.dropped && age >= 0.72F) {
            this.drop();
         }

         if (!this.toppled && age >= 0.96F) {
            this.toppled = true;
         }

         if (dt > 0.0F && this.dropped) {
            this.parts.step(dt, 14.0F, this.floor, this.free, this.s);
         }

         float slide = 0.0F;
         if (!this.dropped && age > 0.36F) {
            float q = (age - 0.36F) / 0.36F;
            slide = this.slideLen * q * q;
         }

         float tip = 0.0F;
         if (this.toppled) {
            float t = age - 0.96F;
            float full = 1.5107963F;
            tip = full * Math.min(1.0F, t / 0.55F * (t / 0.55F));
            if (t > 0.55F) {
               tip = full - 0.09F * Math.abs((float)Math.sin((t - 0.55F) * 14.0F)) * (float)Math.exp(-(t - 0.55F) * 6.0F);
            }

            if (!this.landed && t >= 0.55F) {
               this.landed = true;
               CameraFx.shake(0.2F * this.kill.shake());

               for (int i = 0; i < 6; i++) {
                  Vec3d q = this.pivot.add(this.kill.away().multiply(0.3 + KillScenes.R.nextDouble() * this.b.height * 0.5));
                  Fx.spawn()
                     .at(q.x, this.floor + 0.05, q.z)
                     .vel((KillScenes.R.nextDouble() - 0.5) * 0.6, 0.3, (KillScenes.R.nextDouble() - 0.5) * 0.6)
                     .drag(0.9F)
                     .sprite(Sprite.SMOKE)
                     .additive(false)
                     .size(0.25F * this.s, 0.7F * this.s)
                     .life(0.8F)
                     .color(1434482800)
                     .fade(0.05F, 0.7F);
               }
            }
         }

         float[] tipM = tip > 0.0F ? axisAngle(this.tipAxis, tip) : null;
         if (tipM != null && this.lower >= 0) {
            this.parts.rot[this.lower] = tipM;
         }

         float line = age < 0.06F ? age / 0.06F : (float)Math.exp(-(age - 0.06F) / 0.45F);
         if (line > 0.02F && !this.dropped) {
            Vec3d onSkin = this.centre.add(this.kill.toPlayer().multiply(0.21 * this.s));

            for (int i = -3; i <= 3; i++) {
               float edge = 1.0F - 0.18F * Math.abs(i);
               Vec3d mark = onSkin.add(this.along.multiply(i * 0.145 * this.s));
               Vec3d start = mark.add(this.along.multiply(-0.067 * this.s));
               Vec3d end = mark.add(this.along.multiply(0.066 * this.s));
               int tint = Colors.fade(Colors.mixWhite(this.c0, i % 2 == 0 ? 0.91F : 0.59F), edge * line);
               c.ribbon(start, end, 0.018F * this.s * edge, 0.018F * this.s * edge, tint, tint);
            }
         }

         for (int i = 0; i < this.b.count; i++) {
            int p = this.parts.piece[i];
            double x;
            double y;
            double z;
            if (p == this.lower && tipM != null) {
               double qx = this.b.x[i] - this.pivot.x;
               double qy = this.b.y[i] - this.pivot.y;
               double qz = this.b.z[i] - this.pivot.z;
               x = this.pivot.x + tipM[0] * qx + tipM[1] * qy + tipM[2] * qz;
               y = this.pivot.y + tipM[3] * qx + tipM[4] * qy + tipM[5] * qz;
               z = this.pivot.z + tipM[6] * qx + tipM[7] * qy + tipM[8] * qz;
            } else {
               x = this.parts.x(i);
               y = this.parts.y(i);
               z = this.parts.z(i);
               if (!this.dropped && p == this.upper) {
                  x += this.slideDir.x * slide;
                  y += this.slideDir.y * slide;
                  z += this.slideDir.z * slide;
               }
            }

            int col = this.b.color[i];
            if (this.seam[i] && age > 0.05F) {
               float heat = (float)Math.exp(-(age - 0.05F) / 1.1F);
               col = Colors.mixWhite(col, heat * 0.52F);
               if (heat > 0.25F && (i & 7) == 0) {
                  c.sprite(Sprite.GLOW, x, y, z, this.half * 9.0F, 0.0F, Colors.fade(this.hot, 0.35F * heat));
               }
            }

            float size = 1.0F;
            float d = KillScenes.clamp01((age - this.dis[i]) / 0.45F);
            if (!(d >= 1.0F)) {
               if (d > 0.0F) {
                  size = 1.0F - d;
                  col = Colors.mixWhite(col, d * 0.46F);
                  y += d * 0.15;
                  if (i % 6 == 0) {
                     c.sprite(Sprite.GLOW, x, y, z, this.half * 6.0F * (1.0F - d), 0.0F, Colors.fade(this.c0, 0.5F * (1.0F - d)));
                  }
               }

               this.parts.cube(c, i, x, y, z, size, null, col, true);
            }
         }

         if (dt > 0.0F && age > 0.36F && age < 1.7F && this.b.count > 0) {
            for (int t = 0; t < 3; t++) {
               int i = KillScenes.R.nextInt(this.b.count);
               if (this.seam[i] && this.parts.piece[i] == this.upper) {
                  Fx.spawn()
                     .at(this.parts.x(i), this.parts.y(i), this.parts.z(i))
                     .vel(0.0, -0.4, 0.0)
                     .drag(0.95F)
                     .gravity(6.0F)
                     .sprite(Sprite.DOT)
                     .size(0.03F * this.s, 0.0F)
                     .life(0.5F + KillScenes.R.nextFloat() * 0.4F)
                     .color(this.hot, this.c0);
               }
            }
         }
      }

      private void drop() {
         this.dropped = true;
         if (this.upper >= 0) {
            this.parts.px[this.upper] = this.parts.px[this.upper] + this.slideDir.x * this.slideLen;
            this.parts.py[this.upper] = this.parts.py[this.upper] + this.slideDir.y * this.slideLen;
            this.parts.pz[this.upper] = this.parts.pz[this.upper] + this.slideDir.z * this.slideLen;
            Vec3d away = this.kill.away();
            double v = 2.0 * this.slideLen / 0.36F;
            this.parts.vx[this.upper] = (float)(this.slideDir.x * v + away.x * 0.9 + (KillScenes.R.nextDouble() - 0.5) * 0.4);
            this.parts.vy[this.upper] = (float)(this.slideDir.y * v + 1.2);
            this.parts.vz[this.upper] = (float)(this.slideDir.z * v + away.z * 0.9 + (KillScenes.R.nextDouble() - 0.5) * 0.4);
            Vec3d ax = this.nw.crossProduct(this.slideDir);
            ax = ax.lengthSquared() < 1.0E-6 ? this.tipAxis : ax.normalize();
            float w = 3.5F + KillScenes.R.nextFloat() * 2.0F;
            this.parts.wx[this.upper] = (float)(ax.x * w);
            this.parts.wy[this.upper] = (float)(ax.y * w);
            this.parts.wz[this.upper] = (float)(ax.z * w);
            this.free[this.upper] = true;
         }

         CameraFx.shake(0.3F * this.kill.shake());

         for (int i = 0; i < 14; i++) {
            Vec3d v = KillScenes.randomDir().multiply(2.0 + KillScenes.R.nextDouble() * 2.5).add(0.0, 1.0, 0.0);
            Fx.spawn()
               .at(this.centre.x, this.centre.y, this.centre.z)
               .vel(v.x, v.y, v.z)
               .drag(0.9F)
               .gravity(7.0F)
               .sprite(Sprite.SPARK)
               .size(0.022F * this.s)
               .streak(0.12F)
               .life(0.35F + KillScenes.R.nextFloat() * 0.3F)
               .color(this.hot);
         }
      }

      private static float[] axisAngle(Vec3d a, float angle) {
         float x = (float)a.x;
         float y = (float)a.y;
         float z = (float)a.z;
         float c = (float)Math.cos(angle);
         float sn = (float)Math.sin(angle);
         float t = 1.0F - c;
         return new float[]{
            t * x * x + c,
            t * x * y - sn * z,
            t * x * z + sn * y,
            t * x * y + sn * z,
            t * y * y + c,
            t * y * z - sn * x,
            t * x * z - sn * y,
            t * y * z + sn * x,
            t * z * z + c
         };
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Meteor extends Shapes.Shape {
      static final float DUR = 7.4F;
      static final float IMPACT = 0.94F;
      private static final int ROCK0 = -14936809;
      private static final int ROCK1 = -11912652;
      private static final int LAVA0 = -39916;
      private static final int LAVA1 = -11654;
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final float s;
      final float rad;
      final float cell;
      final KillVictim victim;
      final double floor;
      final Vec3d target;
      final Vec3d start;
      final Vec3d dirIn;
      final Vec3d axis;
      final int rn;
      final float[] rx;
      final float[] ry;
      final float[] rz;
      final int[] rcol;
      final boolean[] lava;
      boolean hit;

      Meteor(KillVoxels.Kill k, KillPlayerSkin skin) {
         super(7.4F);
         this.kill = k;
         this.b = k.body();
         this.s = k.s();
         this.victim = new KillVictim(this.b, skin);
         this.floor = KillVoxels.ground(k.pos());
         this.target = new Vec3d(this.b.origin.x, this.floor, this.b.origin.z);
         Vec3d tp = KillScenes.flat(k.toPlayer());
         Vec3d side = new Vec3d(-tp.z, 0.0, tp.x).multiply(KillScenes.R.nextBoolean() ? 1.0 : -1.0);
         this.dirIn = side.multiply(0.6).add(tp.multiply(-0.2)).add(0.0, -1.0, 0.0).normalize();
         this.rad = 1.08F * this.s;
         this.cell = 0.212F * this.s;
         this.start = this.target.add(0.0, this.rad * 0.7, 0.0).subtract(this.dirIn.multiply(18.0F + 5.0F * this.s));
         Vec3d ax = this.dirIn.crossProduct(KillScenes.UP);
         this.axis = ax.lengthSquared() < 1.0E-6 ? new Vec3d(1.0, 0.0, 0.0) : ax.normalize();
         List<float[]> cells = new ArrayList();
         List<Integer> cols = new ArrayList();
         List<Boolean> hot = new ArrayList();
         Vec3d[] lump = new Vec3d[6];
         float[] lumpA = new float[6];

         for (int j = 0; j < 6; j++) {
            lump[j] = KillScenes.randomDir();
            lumpA[j] = (KillScenes.R.nextFloat() - 0.4F) * 0.45F;
         }

         Vec3d ca = KillScenes.randomDir();
         Vec3d cb = KillScenes.randomDir();
         double pa = KillScenes.R.nextDouble() * 6.0;
         double pb = KillScenes.R.nextDouble() * 6.0;
         int m = (int)Math.ceil(this.rad * 1.5F / this.cell);

         for (int ix = -m; ix <= m; ix++) {
            for (int iy = -m; iy <= m; iy++) {
               for (int iz = -m; iz <= m; iz++) {
                  double x = ix * this.cell;
                  double y = iy * this.cell;
                  double z = iz * this.cell;
                  double d = Math.sqrt(x * x + y * y + z * z);
                  if (!(d < 1.0E-6)) {
                     double nx = x / d;
                     double ny = y / d;
                     double nz = z / d;
                     double surf = this.rad;

                     for (int j = 0; j < 6; j++) {
                        double dd = nx * lump[j].x + ny * lump[j].y + nz * lump[j].z;
                        if (dd > 0.0) {
                           surf += this.rad * lumpA[j] * dd * dd;
                        }
                     }

                     if (!(d > surf) && !(d < surf - this.cell * 1.7)) {
                        double w1 = Math.sin((nx * ca.x + ny * ca.y + nz * ca.z) * 8.5 + pa);
                        double w2 = Math.sin((nx * cb.x + ny * cb.y + nz * cb.z) * 7.0 + pb);
                        boolean isLava = Math.abs(w1) < 0.16 || Math.abs(w2) < 0.12;
                        cells.add(new float[]{(float)x, (float)y, (float)z});
                        cols.add(
                           isLava ? Colors.lerp(-39916, -11654, KillScenes.R.nextFloat() * 0.7F) : Colors.lerp(-14936809, -11912652, KillScenes.R.nextFloat())
                        );
                        hot.add(isLava);
                     }
                  }
               }
            }
         }

         this.rn = cells.size();
         this.rx = new float[this.rn];
         this.ry = new float[this.rn];
         this.rz = new float[this.rn];
         this.rcol = new int[this.rn];
         this.lava = new boolean[this.rn];

         for (int j = 0; j < this.rn; j++) {
            float[] q = (float[])cells.get(j);
            this.rx[j] = q[0];
            this.ry[j] = q[1];
            this.rz[j] = q[2];
            this.rcol[j] = (Integer)cols.get(j);
            this.lava[j] = (Boolean)hot.get(j);
         }

         Fx.spawn()
            .at(this.target.x, this.floor + 0.03, this.target.z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.GLOW)
            .size(0.4F * this.s, 3.2F * this.s)
            .life(0.94F)
            .color(Colors.withAlpha(-39916, 0.65F))
            .fade(0.9F, 0.0F);
      }

      private float[] spin(float age) {
         float a = age * 7.5F;
         float x = (float)this.axis.x;
         float y = (float)this.axis.y;
         float z = (float)this.axis.z;
         float c = (float)Math.cos(a);
         float sn = (float)Math.sin(a);
         float t = 1.0F - c;
         return new float[]{
            t * x * x + c,
            t * x * y - sn * z,
            t * x * z + sn * y,
            t * x * y + sn * z,
            t * y * y + c,
            t * y * z - sn * x,
            t * x * z - sn * y,
            t * y * z + sn * x,
            t * z * z + c
         };
      }

      private Vec3d headAt(float age) {
         float t = KillScenes.clamp01(age / 0.94F);
         float tt = t * 0.7F + t * t * 0.3F;
         return this.start.add(this.target.add(0.0, this.rad * 0.7, 0.0).subtract(this.start).multiply(tt));
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         this.drawScene(c, age < 1.2F ? this.victim.vertices(c) : null, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer player, float age) {
         if (!(age >= 7.4F)) {
            if (age < 0.94F) {
               float t = KillScenes.clamp01(age / 0.94F);
               Vec3d head = this.headAt(age);
               this.drawRock(c, head, this.spin(age), age, 0.0F, 1.0F, true);
               this.trail(c, head, Math.min(c.dt, 0.05F));
               float flinch = Easing.smooth(KillScenes.clamp01((t - 0.42F) / 0.58F));
               this.victim
                  .draw(
                     c,
                     player,
                     this.b.origin,
                     1.0F,
                     -0.15F * flinch,
                     -0.24F * flinch,
                     0.12F * flinch,
                     0.32F * flinch,
                     Double.NEGATIVE_INFINITY,
                     1.0F,
                     Colors.lerp(-1, -11654, 0.3F * t * t)
                  );
               this.drawScorch(c, age, false);
            } else {
               if (!this.hit) {
                  this.hit = true;
                  this.impact();
               }

               float since = age - 0.94F;
               float embed = Easing.outCubic(KillScenes.clamp01(since / 0.24F));
               float end = Easing.smooth(KillScenes.clamp01((age - 6.7000003F) / 0.7F));
               float cool = Easing.smooth(KillScenes.clamp01(since / 4.45F));
               Vec3d rock = this.target
                  .add(KillScenes.flat(this.dirIn).multiply(embed * this.rad * 0.22))
                  .add(0.0, this.rad * (0.7 - 0.61 * embed - 1.2 * end), 0.0);
               this.drawRock(c, rock, this.spin(0.94F + 0.1F * embed), age, cool, 1.0F - 0.28F * end, false);
               this.drawScorch(c, since, true);
               float fall = Easing.outCubic(KillScenes.clamp01(since / 0.26F));
               if (fall < 1.0F) {
                  Vec3d feet = this.b
                     .origin
                     .add(KillScenes.flat(this.dirIn).multiply(0.25 * this.s * fall))
                     .add(0.0, -1.13 * this.b.height * fall, 0.0);
                  this.victim
                     .draw(c, player, feet, 1.0F, 0.0F, -0.66F * fall, 0.18F * fall, 0.38F, this.floor, 1.0F - fall * fall, Colors.lerp(-1, -11654, 0.42F));
               }
            }
         }
      }

      private void drawScorch(Shapes.Ctx c, float time, boolean impact) {
         float phase = impact ? Easing.outCubic(KillScenes.clamp01(time / 0.33F)) : Easing.smooth(KillScenes.clamp01(time / 0.94F));
         float cool = impact ? Easing.smooth(KillScenes.clamp01((time - 0.56F) / 5.8F)) : 0.0F;
         if (!(phase <= 0.015F) && !(cool >= 0.99F)) {
            double radius = this.s * ((impact ? 0.98 : 0.49) + (impact ? 0.95 : 0.31) * phase);
            Vec3d base = this.target.add(0.0, 0.038, 0.0);

            for (int i = 0; i < 12; i++) {
               double a = i * (Math.PI * 2) / 12.0 + 0.22;
               Vec3d inner = base.add(Math.cos(a) * radius * 0.22, 0.0, Math.sin(a) * radius * 0.22);
               Vec3d joint = base.add(Math.cos(a + 0.13) * radius * 0.61, 0.0, Math.sin(a + 0.13) * radius * 0.61);
               Vec3d out = base.add(Math.cos(a - 0.02) * radius, 0.0, Math.sin(a - 0.02) * radius);
               int torch = Colors.fade(Colors.lerp(-11654, -5620444, cool), (1.0F - cool) * (0.61F + 0.38F * phase));
               c.groundLine(
                  inner.x, inner.z, joint.x, joint.z, base.y, 0.038F * this.s, 0.074F * this.s, torch, torch
               );
               c.groundLine(
                  joint.x,
                  joint.z,
                  out.x,
                  out.z,
                  base.y,
                  0.068F * this.s,
                  0.012F * this.s,
                  torch,
                  Colors.fade(-39916, (1.0F - cool) * phase)
               );
               if (impact && i % 2 == 0) {
                  Vec3d rockAt = out.add(0.0, 0.09 * this.s * phase, 0.0);
                  c.cube(
                     rockAt.x,
                     rockAt.y,
                     rockAt.z,
                     (0.16F + i % 3 * 0.04F) * (1.0F - cool) * this.s * phase,
                     (float)a,
                     (i % 3 - 1) * 0.33F,
                     Colors.lerp(-11912652, -14936809, cool)
                  );
               }
            }
         }
      }

      private void drawRock(Shapes.Ctx c, Vec3d head, float[] m, float age, float cool, float size, boolean falling) {
         float half = this.cell * 0.5F * size;

         for (int j = 0; j < this.rn; j++) {
            float x = this.rx[j] * size;
            float y = this.ry[j] * size;
            float z = this.rz[j] * size;
            float wx = m[0] * x + m[1] * y + m[2] * z;
            float wy = m[3] * x + m[4] * y + m[5] * z;
            float wz = m[6] * x + m[7] * y + m[8] * z;
            if (falling || !(head.y + wy + half < this.floor)) {
               int col = this.rcol[j];
               if (this.lava[j]) {
                  float flicker = (0.16F + 0.13F * (float)Math.cos(age * 14.0F + j)) * (1.0F - cool);
                  col = Colors.lerp(Colors.mixWhite(col, flicker), -11851228, cool * 0.91F);
               }

               KillScenes.box(c, head.x + wx, head.y + wy, head.z + wz, m, half, half, half, col);
            }
         }

         float intensity = falling ? 0.59F : 0.28F * (1.0F - cool);
         c.sprite(Sprite.GLOW, head.x, head.y + this.rad * 0.34, head.z, 2.1F * this.s, 0.0F, Colors.fade(-39916, intensity));
         if (falling) {
            Vec3d front = head.add(this.dirIn.multiply(this.rad * 0.84));
            c.sprite(Sprite.CORE, front.x, front.y, front.z, 0.57F * this.s, age * 5.0F, -3899);
         }
      }

      private void trail(Shapes.Ctx c, Vec3d head, float dt) {
         Vec3d back = this.dirIn.multiply(-1.0);
         c.ribbon(head, head.add(back.multiply(8.0F * this.s)), 0.8F * this.s, 0.04F, -6488, 16734751);
         c.ribbon(head, head.add(back.multiply(4.5 * this.s)), 1.7F * this.s, 0.1F, 1728018975, 16726543);
         c.ribbon(head, head.add(back.multiply(14.0F * this.s)), 0.22F * this.s, 0.01F, -855638017, 16762992);
         if (!(dt <= 0.0F)) {
            int nn = (int)Math.ceil(dt * 150.0F);

            for (int j = 0; j < nn; j++) {
               Vec3d q = head.add(back.multiply(KillScenes.R.nextDouble() * 1.3 * this.s))
                  .add(KillScenes.randomDir().multiply(this.rad * 0.6));
               Fx.spawn()
                  .at(q.x, q.y, q.z)
                  .vel((KillScenes.R.nextDouble() - 0.5) * 1.2, 0.4 + KillScenes.R.nextDouble(), (KillScenes.R.nextDouble() - 0.5) * 1.2)
                  .drag(0.9F)
                  .sprite(Sprite.GLOW)
                  .size(0.45F * this.s, 0.05F)
                  .life(0.35F + KillScenes.R.nextFloat() * 0.25F)
                  .color(-19641, -5234676)
                  .fade(0.0F, 0.6F);
            }

            nn = (int)Math.ceil(dt * 55.0F);

            for (int j = 0; j < nn; j++) {
               Vec3d q = head.add(back.multiply((0.4 + KillScenes.R.nextDouble() * 1.4) * this.s))
                  .add(KillScenes.randomDir().multiply(this.rad * 0.5));
               Fx.spawn()
                  .at(q.x, q.y, q.z)
                  .vel((KillScenes.R.nextDouble() - 0.5) * 0.3, 0.25, (KillScenes.R.nextDouble() - 0.5) * 0.3)
                  .drag(0.97F)
                  .sprite(Sprite.SMOKE)
                  .additive(false)
                  .size(0.35F * this.s, 1.6F * this.s)
                  .life(2.2F + KillScenes.R.nextFloat())
                  .color(-1976817106)
                  .fade(0.1F, 0.7F);
            }

            nn = (int)Math.ceil(dt * 40.0F);

            for (int j = 0; j < nn; j++) {
               Vec3d v = back.multiply(3.0).add(KillScenes.randomDir().multiply(3.0));
               Fx.spawn()
                  .at(head.x, head.y, head.z)
                  .vel(v.x, v.y, v.z)
                  .drag(0.9F)
                  .gravity(6.0F)
                  .sprite(Sprite.SPARK)
                  .size(0.025F * this.s)
                  .streak(0.15F)
                  .life(0.35F + KillScenes.R.nextFloat() * 0.3F)
                  .color(-11654);
            }
         }
      }

      private void impact() {
         CameraFx.shake(0.93F * this.kill.shake());

         for (int i = 0; i < 20; i++) {
            double angle = i * (Math.PI * 2) / 20.0;
            double x = Math.cos(angle);
            double z = Math.sin(angle);
            double drift = (0.55 + KillScenes.R.nextDouble() * 1.45) * this.s;
            Fx.spawn()
               .at(this.target.x + x * this.rad * 0.85, this.floor + 0.07, this.target.z + z * this.rad * 0.85)
               .vel(x * drift, 0.21 + KillScenes.R.nextDouble() * 0.35, z * drift)
               .drag(0.93F)
               .sprite(Sprite.SMOKE)
               .additive(false)
               .size(0.29F * this.s, 0.8F * this.s)
               .life(0.95F + KillScenes.R.nextFloat() * 0.62F)
               .color(-2091693502)
               .fade(0.05F, 0.71F);
         }

         for (int i = 0; i < 8; i++) {
            Vec3d p = this.target
               .add(
                  (KillScenes.R.nextDouble() - 0.5) * this.rad,
                  this.rad * (0.3 + KillScenes.R.nextDouble() * 0.65),
                  (KillScenes.R.nextDouble() - 0.5) * this.rad
               );
            Fx.spawn()
               .at(p.x, p.y, p.z)
               .vel(this.dirIn.x * 0.24, 0.64, this.dirIn.z * 0.24)
               .drag(0.98F)
               .sprite(Sprite.SMOKE)
               .additive(false)
               .size(0.27F * this.s, 0.95F * this.s)
               .life(2.1F + KillScenes.R.nextFloat())
               .color(2117283634)
               .fade(0.12F, 0.72F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Pieces {
      final Voxels.Body b;
      final int count;
      final int[] piece;
      final int[] kind;
      final float[] ox;
      final float[] oy;
      final float[] oz;
      final double[] px;
      final double[] py;
      final double[] pz;
      final float[] vx;
      final float[] vy;
      final float[] vz;
      final float[] wx;
      final float[] wy;
      final float[] wz;
      final float[][] rot;
      final float half;
      private final float[] a0;
      private final float[] b0;
      private final float[] q0;

      Pieces(Voxels.Body b, int[] label) {
         this.b = b;
         this.half = b.pixel * 0.5F;
         int n = b.count;
         this.piece = new int[n];
         int[] map = new int[64];
         Arrays.fill(map, -1);
         int[] kinds = new int[64];
         int c = 0;

         for (int i = 0; i < n; i++) {
            int l = Math.max(0, Math.min(63, label[i]));
            if (map[l] < 0) {
               map[l] = c;
               kinds[c++] = l;
            }

            this.piece[i] = map[l];
         }

         this.count = c;
         this.kind = Arrays.copyOf(kinds, c);
         this.px = new double[c];
         this.py = new double[c];
         this.pz = new double[c];
         this.vx = new float[c];
         this.vy = new float[c];
         this.vz = new float[c];
         this.wx = new float[c];
         this.wy = new float[c];
         this.wz = new float[c];
         this.rot = new float[c][];
         int[] cnt = new int[c];

         for (int i = 0; i < n; i++) {
            int p = this.piece[i];
            this.px[p] = this.px[p] + b.x[i];
            this.py[p] = this.py[p] + b.y[i];
            this.pz[p] = this.pz[p] + b.z[i];
            cnt[p]++;
         }

         for (int p = 0; p < c; p++) {
            this.px[p] = this.px[p] / Math.max(1, cnt[p]);
            this.py[p] = this.py[p] / Math.max(1, cnt[p]);
            this.pz[p] = this.pz[p] / Math.max(1, cnt[p]);
            this.rot[p] = new float[]{1.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 1.0F};
         }

         this.ox = new float[n];
         this.oy = new float[n];
         this.oz = new float[n];

         for (int i = 0; i < n; i++) {
            int p = this.piece[i];
            this.ox[i] = (float)(b.x[i] - this.px[p]);
            this.oy[i] = (float)(b.y[i] - this.py[p]);
            this.oz[i] = (float)(b.z[i] - this.pz[p]);
         }

         this.a0 = new float[]{(float)b.right.x * this.half, 0.0F, (float)b.right.z * this.half};
         this.b0 = new float[]{0.0F, this.half, 0.0F};
         this.q0 = new float[]{(float)b.forward.x * this.half, 0.0F, (float)b.forward.z * this.half};
      }

      static int[] limbs(Voxels.Body b) {
         if (b.limb != null) {
            return (int[])b.limb.clone();
         }

         int[] out = new int[b.count];
         boolean hum = KillScenes.humanoid(b);

         for (int i = 0; i < b.count; i++) {
            float x = b.lr[i] / b.pixel;
            float y = b.lu[i] / b.pixel;
            if (hum) {
               if (y >= 24.0F) {
                  out[i] = 0;
               } else if (x >= 4.0F) {
                  out[i] = 2;
               } else if (x <= -4.0F) {
                  out[i] = 3;
               } else if (y < 12.0F) {
                  out[i] = x >= 0.0F ? 4 : 5;
               } else {
                  out[i] = 1;
               }
            } else if (b.hy[i] > 0.7F) {
               out[i] = 0;
            } else {
               out[i] = 1 + (b.lr[i] >= 0.0F ? 0 : 1) + (b.lf[i] >= 0.0F ? 0 : 2);
            }
         }

         return out;
      }

      double x(int i) {
         float[] m = this.rot[this.piece[i]];
         return this.px[this.piece[i]] + m[0] * this.ox[i] + m[1] * this.oy[i] + m[2] * this.oz[i];
      }

      double y(int i) {
         float[] m = this.rot[this.piece[i]];
         return this.py[this.piece[i]] + m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i];
      }

      double z(int i) {
         float[] m = this.rot[this.piece[i]];
         return this.pz[this.piece[i]] + m[6] * this.ox[i] + m[7] * this.oy[i] + m[8] * this.oz[i];
      }

      void offset(int i, float[] out) {
         float[] m = this.rot[this.piece[i]];
         out[0] = m[0] * this.ox[i] + m[1] * this.oy[i] + m[2] * this.oz[i];
         out[1] = m[3] * this.ox[i] + m[4] * this.oy[i] + m[5] * this.oz[i];
         out[2] = m[6] * this.ox[i] + m[7] * this.oy[i] + m[8] * this.oz[i];
      }

      void cube(Shapes.Ctx c, int i, double x, double y, double z, float scale, float[] t, int col) {
         this.cube(c, i, x, y, z, scale, t, col, false);
      }

      void cube(Shapes.Ctx c, int i, double x, double y, double z, float scale, float[] t, int col, boolean fullbright) {
         float[] m = this.rot[this.piece[i]];
         float ax = (m[0] * this.a0[0] + m[1] * this.a0[1] + m[2] * this.a0[2]) * scale;
         float ay = (m[3] * this.a0[0] + m[4] * this.a0[1] + m[5] * this.a0[2]) * scale;
         float az = (m[6] * this.a0[0] + m[7] * this.a0[1] + m[8] * this.a0[2]) * scale;
         float bx = (m[0] * this.b0[0] + m[1] * this.b0[1] + m[2] * this.b0[2]) * scale;
         float by = (m[3] * this.b0[0] + m[4] * this.b0[1] + m[5] * this.b0[2]) * scale;
         float bz = (m[6] * this.b0[0] + m[7] * this.b0[1] + m[8] * this.b0[2]) * scale;
         float qx = (m[0] * this.q0[0] + m[1] * this.q0[1] + m[2] * this.q0[2]) * scale;
         float qy = (m[3] * this.q0[0] + m[4] * this.q0[1] + m[5] * this.q0[2]) * scale;
         float qz = (m[6] * this.q0[0] + m[7] * this.q0[1] + m[8] * this.q0[2]) * scale;
         if (t != null) {
            float[] v = new float[]{ax, ay, az};
            ax = t[0] * v[0] + t[1] * v[1] + t[2] * v[2];
            ay = t[3] * v[0] + t[4] * v[1] + t[5] * v[2];
            az = t[6] * v[0] + t[7] * v[1] + t[8] * v[2];
            v = new float[]{bx, by, bz};
            bx = t[0] * v[0] + t[1] * v[1] + t[2] * v[2];
            by = t[3] * v[0] + t[4] * v[1] + t[5] * v[2];
            bz = t[6] * v[0] + t[7] * v[1] + t[8] * v[2];
            v = new float[]{qx, qy, qz};
            qx = t[0] * v[0] + t[1] * v[1] + t[2] * v[2];
            qy = t[3] * v[0] + t[4] * v[1] + t[5] * v[2];
            qz = t[6] * v[0] + t[7] * v[1] + t[8] * v[2];
         }

         c.cube(x, y, z, ax, ay, az, bx, by, bz, qx, qy, qz, col, fullbright);
      }

      void step(float dt, float gravity, double floor, boolean[] free, float s) {
         for (int p = 0; p < this.count; p++) {
            if (free[p]) {
               this.vy[p] = this.vy[p] - gravity * dt;
               this.px[p] = this.px[p] + this.vx[p] * dt;
               this.py[p] = this.py[p] + this.vy[p] * dt;
               this.pz[p] = this.pz[p] + this.vz[p] * dt;
               rotate(this.rot[p], this.wx[p] * dt, this.wy[p] * dt, this.wz[p] * dt);
            }
         }

         double[] low = new double[this.count];
         Arrays.fill(low, Double.MAX_VALUE);

         for (int i = 0; i < this.b.count; i++) {
            int p = this.piece[i];
            if (free[p]) {
               double y = this.y(i) - this.half;
               if (y < low[p]) {
                  low[p] = y;
               }
            }
         }

         for (int p = 0; p < this.count; p++) {
            if (free[p] && low[p] != Double.MAX_VALUE && !(low[p] >= floor)) {
               this.py[p] = this.py[p] + (floor - low[p]);
               if (this.vy[p] < -1.5F) {
                  this.vy[p] = -this.vy[p] * 0.28F;
                  this.vx[p] = this.vx[p] * 0.6F;
                  this.vz[p] = this.vz[p] * 0.6F;
                  this.wx[p] = this.wx[p] * 0.5F;
                  this.wy[p] = this.wy[p] * 0.6F;
                  this.wz[p] = this.wz[p] * 0.5F;
                  Fx.spawn()
                     .at(this.px[p], floor + 0.05, this.pz[p])
                     .vel(0.0, 0.3, 0.0)
                     .drag(0.9F)
                     .sprite(Sprite.SMOKE)
                     .additive(false)
                     .size(0.2F * s, 0.5F * s)
                     .life(0.6F)
                     .color(1434482800)
                     .fade(0.05F, 0.7F);
               } else {
                  this.vy[p] = Math.max(0.0F, this.vy[p]);
                  float fr = (float)Math.exp(-5.0F * dt);
                  this.vx[p] = this.vx[p] * fr;
                  this.vz[p] = this.vz[p] * fr;
                  this.wx[p] = this.wx[p] * fr;
                  this.wy[p] = this.wy[p] * fr;
                  this.wz[p] = this.wz[p] * fr;
               }
            }
         }
      }

      static void rotate(float[] m, float ax, float ay, float az) {
         float angle = (float)Math.sqrt(ax * ax + ay * ay + az * az);
         if (!(angle < 1.0E-6F)) {
            float x = ax / angle;
            float y = ay / angle;
            float z = az / angle;
            float c = (float)Math.cos(angle);
            float s = (float)Math.sin(angle);
            float t = 1.0F - c;
            float r00 = t * x * x + c;
            float r01 = t * x * y - s * z;
            float r02 = t * x * z + s * y;
            float r10 = t * x * y + s * z;
            float r11 = t * y * y + c;
            float r12 = t * y * z - s * x;
            float r20 = t * x * z - s * y;
            float r21 = t * y * z + s * x;
            float r22 = t * z * z + c;
            float[] o = (float[])m.clone();

            for (int col = 0; col < 3; col++) {
               m[col] = r00 * o[col] + r01 * o[3 + col] + r02 * o[6 + col];
               m[3 + col] = r10 * o[col] + r11 * o[3 + col] + r12 * o[6 + col];
               m[6 + col] = r20 * o[col] + r21 * o[3 + col] + r22 * o[6 + col];
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Rune extends Shapes.Shape {
      static final float DUR = 4.2F;
      static final float DRAW = 0.7F;
      static final float BAND0 = 0.35F;
      static final float BAND1 = 1.55F;
      static final float SINK = 1.65F;
      static final float FLARE = 2.2F;
      final KillVoxels.Kill kill;
      final Voxels.Body b;
      final float s;
      final float rr;
      final float bandR;
      final float spinDir;
      final double floor;
      final int c0;
      final int c1;
      final int seed;
      final Vec3d g;
      final KillVictim victim;
      boolean flared;

      Rune(KillVoxels.Kill k, int c0, int c1, KillPlayerSkin skin) {
         super(4.2F);
         this.kill = k;
         this.b = k.body();
         this.s = k.s();
         this.victim = new KillVictim(this.b, skin);
         this.c0 = c0;
         this.c1 = c1;
         this.floor = KillVoxels.ground(k.pos());
         this.g = new Vec3d(this.b.origin.x, this.floor + 0.07, this.b.origin.z);
         this.rr = 1.6F * this.s;
         this.bandR = (0.42F + 0.3F * this.b.height / 1.8F) * this.s;
         this.spinDir = KillScenes.R.nextBoolean() ? 1.0F : -1.0F;
         this.seed = KillScenes.R.nextInt(1000);
      }

      private float lift(float age) {
         return 0.18F * this.s * Easing.smooth(KillScenes.clamp01((age - 0.5F) / 0.8F));
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         this.drawScene(c, age < 2.2F ? this.victim.vertices(c) : null, age);
      }

      void drawScene(Shapes.Ctx c, VertexConsumer player, float age) {
         if (!(age >= 4.2F)) {
            float dt = c.dt;
            float pr = Easing.smooth(KillScenes.clamp01(age / 0.7F));
            float a = 1.0F - Easing.smooth(KillScenes.clamp01((age - 3.1F) / 1.1F));
            float fl = age >= 2.2F ? (float)Math.exp(-(age - 2.2F) / 0.25F) : 0.0F;
            int main = Colors.fade(Colors.mixWhite(this.c0, 0.5F * fl), a);
            int soft = Colors.fade(this.c1, a * 0.9F);
            double rot = age * 0.7 * this.spinDir;
            float w = 0.028F * this.s * (1.0F + 0.8F * fl);
            KillScenes.arc(c, this.g.add(0.0, -0.006, 0.0), this.rr, rot, rot + (Math.PI * 2) * pr, w * 2.7F, Colors.fade(main, 0.18F));
            KillScenes.arc(c, this.g, this.rr, rot, rot + (Math.PI * 2) * pr, w, main);
            KillScenes.arc(c, this.g, this.rr * 0.9, -rot, -rot - (Math.PI * 2) * pr, w * 0.45F, soft);
            int nr = 20;

            for (int i = 0; i < nr && i < nr * pr; i++) {
               double an = -rot * 0.6 + i * Math.PI * 2.0 / nr;
               Vec3d o = this.g.add(Math.cos(an) * this.rr * 0.95, 0.0, Math.sin(an) * this.rr * 0.95);
               KillScenes.glyph(
                  c,
                  this.seed + i,
                  o,
                  new Vec3d(-Math.sin(an), 0.0, Math.cos(an)),
                  new Vec3d(Math.cos(an), 0.0, Math.sin(an)),
                  0.07F * this.rr,
                  0.009F * this.s,
                  main
               );
            }

            if (pr > 0.35F) {
               float sa = KillScenes.clamp01((pr - 0.35F) / 0.65F);
               int sc = Colors.fade(main, sa);
               int ss = Colors.fade(soft, sa);

               for (int tri = 0; tri < 2; tri++) {
                  for (int i = 0; i < 3; i++) {
                     double a0 = rot + tri * Math.PI / 3.0 + i * Math.PI * 2.0 / 3.0;
                     KillScenes.chord(c, this.g, this.rr * 0.86, a0, a0 + (Math.PI * 2.0 / 3.0), 0.016F * this.s, sc);
                  }
               }

               for (int i = 0; i < 6; i++) {
                  double an = rot + i * Math.PI / 3.0;
                  Vec3d o = this.g.add(Math.cos(an) * this.rr * 0.86, 0.0, Math.sin(an) * this.rr * 0.86);
                  float seal = (float)Math.exp(-Math.abs(age - (1.42F + 0.095F * i)) * 6.0F);
                  float edge = this.rr * (0.09F + 0.015F * seal);
                  int light = Colors.lerp(sc, Colors.fade(this.c1, a), seal);
                  KillScenes.arc(c, o, edge, 0.0, Math.PI * 2, (0.01F + 0.013F * seal) * this.s, light);
                  c.flat(Sprite.PIXEL_PLUS, o.x, o.y + 0.011, o.z, this.rr * 0.13F * seal, 0.0F, Colors.fade(light, seal));
                  KillScenes.glyph(
                     c,
                     this.seed + 40 + i,
                     o,
                     new Vec3d(-Math.sin(an), 0.0, Math.cos(an)),
                     new Vec3d(Math.cos(an), 0.0, Math.sin(an)),
                     0.09F * this.rr,
                     0.007F * this.s,
                     ss
                  );
               }

               KillScenes.arc(c, this.g, this.rr * 0.42, 0.0, Math.PI * 2, 0.016F * this.s, sc);

               for (int i = 0; i < 4; i++) {
                  double a0 = -rot * 1.6 + i * Math.PI / 2.0;
                  KillScenes.chord(c, this.g, this.rr * 0.42, a0, a0 + (Math.PI / 2), 0.012F * this.s, ss);
               }

               KillScenes.arc(c, this.g, this.rr * 0.12, 0.0, Math.PI * 2, 0.012F * this.s, sc);
            }

            c.flat(
               Sprite.GLOW,
               this.g.x,
               this.g.y + 0.02,
               this.g.z,
               this.rr * 1.3F,
               0.0F,
               Colors.fade(this.c0, (0.22F + 0.5F * fl) * a * pr)
            );
            if (dt > 0.0F && age > 0.4F && KillScenes.R.nextFloat() < dt * 45.0F * a) {
               double an = KillScenes.R.nextDouble() * Math.PI * 2.0;
               double r = Math.sqrt(KillScenes.R.nextDouble()) * this.rr;
               Fx.spawn()
                  .at(this.g.x + Math.cos(an) * r, this.g.y, this.g.z + Math.sin(an) * r)
                  .vel(0.0, 1.4 + KillScenes.R.nextDouble() * 2.2, 0.0)
                  .drag(0.98F)
                  .sprite(KillScenes.R.nextBoolean() ? Sprite.SPARK : Sprite.STAR)
                  .size((0.03F + KillScenes.R.nextFloat() * 0.04F) * this.s, 0.0F)
                  .life(0.9F + KillScenes.R.nextFloat() * 0.8F)
                  .color(Colors.lerp(this.c0, this.c1, KillScenes.R.nextFloat()))
                  .fade(0.1F, 0.6F)
                  .flicker(0.4F);
            }

            float lift = this.lift(age);
            float ha = KillScenes.clamp01((age - 0.4F) / 0.3F) * (1.0F - KillScenes.clamp01((age - 1.65F) / 0.35F));
            if (ha > 0.0F) {
               Vec3d o = new Vec3d(this.g.x, this.b.origin.y + this.b.height + 0.5 * this.s + lift, this.g.z);
               double r2 = 0.5 * this.s;
               int hc = Colors.fade(this.c0, ha);
               KillScenes.arc(c, o, r2, 0.0, Math.PI * 2, 0.014F * this.s, hc);
               KillScenes.arc(c, o, r2 * 0.78, 0.0, Math.PI * 2, 0.008F * this.s, Colors.fade(this.c1, ha));

               for (int i = 0; i < 8; i++) {
                  double an = -rot * 2.0 + i * Math.PI / 4.0;
                  Vec3d q = o.add(Math.cos(an) * r2 * 0.89, 0.0, Math.sin(an) * r2 * 0.89);
                  KillScenes.glyph(
                     c,
                     this.seed + 60 + i,
                     q,
                     new Vec3d(-Math.sin(an), 0.0, Math.cos(an)),
                     new Vec3d(Math.cos(an), 0.0, Math.sin(an)),
                     0.09F * (float)r2,
                     0.006F * this.s,
                     hc
                  );
               }

               c.sprite(Sprite.GLOW, o.x, o.y, o.z, (float)r2 * 1.6F, 0.0F, Colors.fade(this.c0, 0.15F * ha));
            }

            double top = this.b.origin.y + this.b.height + 0.05 + lift;

            for (int band = 0; band < 2; band++) {
               float q = (age - 0.35F) / 1.1999999F;
               if (!(q <= 0.0F) && !(q >= 1.0F)) {
                  float ba = Math.min(1.0F, 4.0F * (float)Math.sin(Math.PI * q));
                  float qs = q;
                  double y = band == 0 ? this.floor + 0.05 + (top - this.floor - 0.05) * qs : top - (top - this.floor - 0.05) * qs;
                  Vec3d o = new Vec3d(this.g.x, y, this.g.z);
                  double rot2 = (band == 0 ? 1 : -1) * age * 2.2;
                  int bc = Colors.fade(this.c0, ba);
                  KillScenes.arc(c, o.add(0.0, 0.07 * this.s, 0.0), this.bandR, 0.0, Math.PI * 2, 0.012F * this.s, bc);
                  KillScenes.arc(c, o.add(0.0, -0.07 * this.s, 0.0), this.bandR, 0.0, Math.PI * 2, 0.012F * this.s, bc);

                  for (int i = 0; i < 12; i++) {
                     double an = rot2 + i * Math.PI * 2.0 / 12.0;
                     Vec3d p = o.add(Math.cos(an) * this.bandR, 0.0, Math.sin(an) * this.bandR);
                     KillScenes.glyph(
                        c,
                        this.seed + 80 + band * 20 + i,
                        p,
                        new Vec3d(-Math.sin(an), 0.0, Math.cos(an)),
                        KillScenes.UP,
                        0.1F * this.s,
                        0.008F * this.s,
                        Colors.fade(this.c1, ba)
                     );
                  }
               }
            }

            float sink = Easing.smooth(KillScenes.clamp01((age - 1.65F) / 0.5500001F));
            if (sink < 1.0F) {
               float mark = Easing.smooth(KillScenes.clamp01((age - 0.35F) / 1.1999999F));
               float size = 1.0F - 0.6F * sink;
               Vec3d feet = this.b.origin.add(0.0, lift, 0.0).lerp(this.g.add(0.0, -this.b.height * size - 0.06, 0.0), sink);
               this.victim
                  .draw(
                     c,
                     player,
                     feet,
                     size,
                     this.spinDir * 4.2F * sink,
                     -0.16F * sink,
                     0.0F,
                     0.36F * mark,
                     this.g.y + 0.005,
                     1.0F - sink * sink,
                     Colors.lerp(-1, this.c1, 0.55F * mark)
                  );
            }

            if (!this.flared && age >= 2.2F) {
               this.flared = true;
               this.flare();
            }
         }
      }

      private void flare() {
         Shapes.add(new Shapes.Beam(this.g, (this.b.height + 6.0F) * this.s, 0.6F * this.s, 1.4F, this.c0));
         Shapes.add(new Shapes.Ring(this.g, KillScenes.UP, 0.3F, 3.4F * this.s, 0.06F * this.s, 0.7F, this.c1));
         Shapes.later(
            0.07F, () -> Shapes.add(new Shapes.Ring(this.g.add(0.0, 0.02, 0.0), KillScenes.UP, 0.2F, 2.2F * this.s, 0.04F * this.s, 0.6F, this.c0))
         );
         Fx.spawn()
            .at(this.g.x, this.g.y + 0.3, this.g.z)
            .sprite(Sprite.CORE)
            .size(0.3F, 3.0F * this.s)
            .life(0.3F)
            .color(-1)
            .fade(0.0F, 1.0F);
         Fx.spawn()
            .at(this.g.x, this.g.y + 0.01, this.g.z)
            .mode(Fx.Mode.FLAT)
            .sprite(Sprite.RIPPLE)
            .size(0.4F * this.s, 4.0F * this.s)
            .life(0.7F)
            .color(Colors.withAlpha(this.c1, 0.8F))
            .fade(0.0F, 1.0F);

         for (int i = 0; i < 40; i++) {
            double an = KillScenes.R.nextDouble() * Math.PI * 2.0;
            double r = Math.sqrt(KillScenes.R.nextDouble()) * this.rr * 0.5;
            Fx.spawn()
               .at(this.g.x + Math.cos(an) * r, this.g.y + 0.1, this.g.z + Math.sin(an) * r)
               .vel((KillScenes.R.nextDouble() - 0.5) * 1.5, 3.0 + KillScenes.R.nextDouble() * 5.0, (KillScenes.R.nextDouble() - 0.5) * 1.5)
               .drag(0.93F)
               .sprite(KillScenes.R.nextBoolean() ? Sprite.STAR : Sprite.SPARK)
               .size((0.04F + KillScenes.R.nextFloat() * 0.04F) * this.s, 0.0F)
               .life(0.9F + KillScenes.R.nextFloat() * 0.6F)
               .color(Colors.lerp(this.c0, this.c1, KillScenes.R.nextFloat()))
               .flicker(0.3F);
         }

         CameraFx.shake(0.55F * this.kill.shake());
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Shards {
      final int n;
      final double[] x;
      final double[] y;
      final double[] z;
      final float[] vx;
      final float[] vy;
      final float[] vz;
      final float[] yaw;
      final float[] pitch;
      final float[] wyaw;
      final float[] wpitch;
      final boolean[] flying;
      final double floor;
      final float half;

      Shards(int n, float half, double floor) {
         this.n = n;
         this.half = half;
         this.floor = floor;
         this.x = new double[n];
         this.y = new double[n];
         this.z = new double[n];
         this.vx = new float[n];
         this.vy = new float[n];
         this.vz = new float[n];
         this.yaw = new float[n];
         this.pitch = new float[n];
         this.wyaw = new float[n];
         this.wpitch = new float[n];
         this.flying = new boolean[n];
      }

      void launch(int i, double px, double py, double pz, double vx, double vy, double vz, float yaw0, float spin) {
         this.x[i] = px;
         this.y[i] = py;
         this.z[i] = pz;
         this.vx[i] = (float)vx;
         this.vy[i] = (float)vy;
         this.vz[i] = (float)vz;
         this.yaw[i] = yaw0;
         this.pitch[i] = 0.0F;
         this.wyaw[i] = (KillScenes.R.nextFloat() - 0.5F) * spin;
         this.wpitch[i] = (KillScenes.R.nextFloat() - 0.5F) * spin;
         this.flying[i] = true;
      }

      void step(float dt, float gravity) {
         float fr = (float)Math.exp(-6.0F * dt);

         for (int i = 0; i < this.n; i++) {
            if (this.flying[i]) {
               this.vy[i] = this.vy[i] - gravity * dt;
               this.x[i] = this.x[i] + this.vx[i] * dt;
               this.y[i] = this.y[i] + this.vy[i] * dt;
               this.z[i] = this.z[i] + this.vz[i] * dt;
               this.yaw[i] = this.yaw[i] + this.wyaw[i] * dt;
               this.pitch[i] = this.pitch[i] + this.wpitch[i] * dt;
               if (this.y[i] - this.half < this.floor) {
                  this.y[i] = this.floor + this.half;
                  if (this.vy[i] < -1.2F) {
                     this.vy[i] = -this.vy[i] * 0.3F;
                     this.vx[i] = this.vx[i] * 0.62F;
                     this.vz[i] = this.vz[i] * 0.62F;
                     this.wyaw[i] = this.wyaw[i] * 0.6F;
                     this.wpitch[i] = this.wpitch[i] * 0.5F;
                  } else {
                     this.vy[i] = 0.0F;
                     this.vx[i] = this.vx[i] * fr;
                     this.vz[i] = this.vz[i] * fr;
                     this.wyaw[i] = this.wyaw[i] * fr;
                     this.wpitch[i] = this.wpitch[i] * fr;
                     float q = (float) (Math.PI / 2);
                     float target = Math.round(this.pitch[i] / q) * q;
                     this.pitch[i] = this.pitch[i] + (target - this.pitch[i]) * (1.0F - fr);
                  }
               }
            }
         }
      }
   }
}
