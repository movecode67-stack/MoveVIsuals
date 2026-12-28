package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.gui.preview.LivePreview;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.block.BlockState;

@Environment(EnvType.CLIENT)
public class JumpCircles extends Module {
   public final ModeSetting style = this.add(
      new ModeSetting(
         "style",
         "ring",
         "ring",
         "ripple",
         "glow",
         "star",
         "silk",
         "sigil",
         "hexagon",
         "flower",
         "vortex",
         "pixels",
         "radar",
         "electric",
         "sparks",
         "warp",
         "frost",
         "heart_ring",
         "shockwave",
         "dust",
         "orbit"
      )
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.4, 2.5, 0.05));
   public final NumberSetting duration = this.add(new NumberSetting("duration", 0.9, 0.3, 2.0, 0.05).unit("s"));
   public final BoolSetting landing = this.add(new BoolSetting("landing", true));
   public final BoolSetting others = this.add(new BoolSetting("others", false));
   private final Scene.Local<Map<Integer, float[]>> stateMaps = Scene.local(HashMap::new);
   private final Random random = new Random();

   public JumpCircles() {
      super("jump_circles", Category.ENTITY, "jump");
   }

   @Override
   public Play preview() {
      return Plays.walk(this);
   }

   @Override
   public void onTick() {
      PlayerEntity me = Stage.self();
      if (mc.world != null && me != null) {
         if (this.others.on()) {
            for (Entity e : Stage.entities()) {
               if (e instanceof PlayerEntity p && me.squaredDistanceTo(e) < 2304.0) {
                  this.track(p);
               }
            }
         } else {
            this.track(me);
            PlayerEntity dummy = LivePreview.dummy();
            if (dummy != null) {
               this.track(dummy);
            }
         }
      }
   }

   private void track(PlayerEntity p) {
      float[] s = (float[])this.stateMaps.get().computeIfAbsent(p.getId(), k -> new float[]{1.0F, 0.0F});
      boolean ground = p.isOnGround();
      boolean wasGround = s[0] > 0.5F;
      if (!ground) {
         s[1]++;
      }

      double vy = p.getY() - Mc.lastY(p);
      if (wasGround && !ground && vy > 0.05) {
         this.spawn(p, 1.0F);
      }

      if (!wasGround && ground && this.landing.on() && s[1] > 8.0F) {
         this.spawn(p, 0.65F);
      }

      if (ground) {
         s[1] = 0.0F;
      }

      s[0] = ground ? 1.0F : 0.0F;
   }

   private void spawn(PlayerEntity p, float scale) {
      double x = p.getX();
      double y = Math.floor(p.getY() * 16.0) / 16.0 + 0.02;
      double z = p.getZ();
      float sz = this.size.f() * scale;
      float life = this.duration.f();
      int c0 = this.color.color(0.0F);
      int c1 = this.color.color(0.5F);
      switch ((String)this.style.get()) {
         case "ripple":
            for (int i = 0; i < 3; i++) {
               Fx.spawn()
                  .at(x, y + i * 0.002, z)
                  .mode(Fx.Mode.FLAT)
                  .sprite(Sprite.RING_THIN)
                  .size(0.1F * sz, (1.0F + i * 0.35F) * sz)
                  .life(life * (0.8F + i * 0.25F))
                  .color(Colors.lerp(c0, c1, i / 2.0F))
                  .fade(0.0F, 1.0F)
                  .drag(1.0F);
            }
            break;
         case "glow":
            Fx.spawn()
               .at(x, y, z)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.GLOW)
               .size(0.3F * sz, 1.4F * sz)
               .life(life)
               .color(Colors.withAlpha(c0, 0.85F))
               .fade(0.0F, 1.0F)
               .drag(1.0F);
            Fx.spawn()
               .at(x, y + 0.002, z)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.RING)
               .size(0.2F * sz, 1.1F * sz)
               .life(life * 0.8F)
               .color(c1)
               .fade(0.0F, 1.0F)
               .drag(1.0F);
            break;
         case "silk":
            Shapes.add(new JumpCircles.Silk(x, y + 0.01, z, sz, life * 1.1F, c0, c1, this.random));
            break;
         case "star":
            Fx.spawn()
               .at(x, y, z)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.STAR)
               .size(0.2F * sz, 1.3F * sz)
               .life(life)
               .color(c0)
               .spin(this.random.nextFloat() * 6.0F, 2.5F)
               .fade(0.0F, 1.0F)
               .drag(1.0F);
            Fx.spawn()
               .at(x, y + 0.002, z)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.RING_THIN)
               .size(0.2F * sz, 1.0F * sz)
               .life(life * 0.9F)
               .color(c1)
               .fade(0.0F, 1.0F)
               .drag(1.0F);
            break;
         case "sigil":
            Shapes.add(new JumpCircles.Sigil(x, y, z, sz, life * 1.5F, c0, c1, this.random));
            break;
         case "hexagon":
            Shapes.add(new JumpCircles.Hexagon(x, y, z, sz, life * 1.15F, c0, c1, this.random));
            break;
         case "flower":
            Shapes.add(new JumpCircles.Flower(x, y, z, sz, life * 1.25F, c0, c1, this.random));
            break;
         case "vortex":
            Shapes.add(new JumpCircles.Vortex(x, y, z, sz, life * 1.15F, c0, c1, this.random));
            break;
         case "pixels":
            Shapes.add(new JumpCircles.Pixels(x, y, z, sz, life, c0, c1, this.random));
            break;
         case "radar":
            Shapes.add(new JumpCircles.Radar(x, y, z, sz, life * 1.4F, c0, c1, this.random));
            break;
         case "electric":
            Shapes.add(new JumpCircles.Electric(x, y, z, sz, life * 0.9F, c0, c1, this.random));
            break;
         case "sparks":
            Shapes.add(new JumpCircles.Sparks(x, y, z, sz, life * 0.9F, c0, c1, this.random));
            break;
         case "warp":
            Shapes.add(new JumpCircles.Warp(x, y, z, sz, life * 1.3F, c0, c1, this.random));
            break;
         case "frost":
            Shapes.add(new JumpCircles.Frost(x, y, z, sz, life * 1.35F, c0, c1, this.random));
            break;
         case "heart_ring":
            Shapes.add(new JumpCircles.Heart(x, y, z, sz, life * 1.15F, c0, c1, this.random, p.getYaw()));
            break;
         case "shockwave":
            Shapes.add(new JumpCircles.Shockwave(x, y, z, sz, life, c0, c1, this.random));
            this.dust(p, x, y, z, sz, life, 10, 2.6F, 0.4F);
            break;
         case "dust":
            this.dust(p, x, y, z, sz, life, 16, 1.9F, 0.62F);
            break;
         case "orbit":
            Shapes.add(new JumpCircles.Orbit(x, y, z, sz, life * 1.3F, c0, c1, this.random));
            break;
         default:
            Fx.spawn().at(x, y, z).mode(Fx.Mode.FLAT).sprite(Sprite.RING).size(0.15F * sz, 1.15F * sz).life(life).color(c0, c1).fade(0.0F, 1.0F).drag(1.0F);
            Fx.spawn()
               .at(x, y + 0.002, z)
               .mode(Fx.Mode.FLAT)
               .sprite(Sprite.GLOW)
               .size(0.2F * sz, 0.9F * sz)
               .life(life * 0.7F)
               .color(Colors.withAlpha(c1, 0.35F))
               .fade(0.0F, 1.0F)
               .drag(1.0F);
      }
   }

   private void dust(PlayerEntity p, double x, double y, double z, float sz, float life, int count, float speed, float alpha) {
      int col = this.dustColor(p);

      for (int i = 0; i < count; i++) {
         double th = (i + this.random.nextFloat() * 0.6) / count * Math.PI * 2.0;
         float v = speed * (0.7F + this.random.nextFloat() * 0.6F) * sz;
         double cs = Math.cos(th);
         double sn = Math.sin(th);
         Fx.spawn()
            .at(x + cs * 0.25 * sz, y + 0.08 + this.random.nextFloat() * 0.1, z + sn * 0.25 * sz)
            .vel(cs * v, 0.25F + this.random.nextFloat() * 0.35F, sn * v)
            .mode(Fx.Mode.BILLBOARD)
            .sprite(Sprite.SMOKE)
            .additive(false)
            .size((0.16F + this.random.nextFloat() * 0.1F) * sz, (0.5F + this.random.nextFloat() * 0.3F) * sz)
            .spin(this.random.nextFloat() * 6.28F, (this.random.nextFloat() - 0.5F) * 1.5F)
            .life(life * (1.1F + this.random.nextFloat() * 0.6F))
            .color(Colors.withAlpha(Colors.brightness(col, 0.9F + this.random.nextFloat() * 0.2F), alpha))
            .fade(0.05F, 0.7F)
            .drag(0.86F)
            .gravity(0.3F);
      }
   }

   private int dustColor(PlayerEntity p) {
      int fallback = -5003370;
      if (!Scene.preview() && mc.world != null) {
         BlockPos below = BlockPos.ofFloored(p.getX(), p.getY() - 0.2, p.getZ());
         BlockState state = mc.world.getBlockState(below);
         if (state.isAir()) {
            return fallback;
         }

         int rgb = state.getMapColor(mc.world, below).color;
         return rgb == 0 ? fallback : Colors.lerp(0xFF000000 | rgb, -1514794, 0.35F);
      } else {
         return fallback;
      }
   }

   @Environment(EnvType.CLIENT)
   private abstract static class Circle extends Shapes.Shape {
      static final float TAU = (float) (Math.PI * 2);
      final double x;
      final double y;
      final double z;
      final float r;
      final float w;
      final int c0;
      final int c1;
      final float dir;
      final double rot0;

      Circle(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(life);
         this.x = x;
         this.y = y;
         this.z = z;
         this.c0 = c0;
         this.c1 = c1;
         this.r = 1.15F * sz;
         this.w = 0.022F * sz;
         this.dir = rnd.nextBoolean() ? 1.0F : -1.0F;
         this.rot0 = rnd.nextFloat() * (float) (Math.PI * 2);
      }

      static float fade(float age, float k, float pow) {
         return Math.min(1.0F, age / 0.06F) * (float)Math.pow(Math.max(0.0F, 1.0F - k), pow);
      }

      static float clamp01(float v) {
         return Math.max(0.0F, Math.min(1.0F, v));
      }

      void line(Shapes.Ctx c, double x0, double z0, double x1, double z1, float width, int col, float a) {
         this.line(c, x0, z0, x1, z1, width, width, col, a, a);
      }

      void line(Shapes.Ctx c, double x0, double z0, double x1, double z1, float w0, float w1, int col, float a0, float a1) {
         if (!(a0 < 0.004F) || !(a1 < 0.004F)) {
            c.groundLine(x0, z0, x1, z1, this.y, w0 * 4.0F, w1 * 4.0F, Colors.fade(col, 0.15F * a0), Colors.fade(col, 0.15F * a1));
            c.groundLine(x0, z0, x1, z1, this.y, w0, w1, Colors.fade(col, a0), Colors.fade(col, a1));
         }
      }

      void arc(Shapes.Ctx c, double cx, double cz, float rad, double a0, double sweep, float width, int col, float a) {
         if (!(rad < 0.004F) && !(a < 0.004F) && !(Math.abs(sweep) < 0.001)) {
            int seg = Math.max(4, Math.min(96, (int)(Math.abs(sweep) * (6.0F + rad * 16.0F))));
            double px = cx + Math.cos(a0) * rad;
            double pz = cz + Math.sin(a0) * rad;

            for (int i = 1; i <= seg; i++) {
               double th = a0 + sweep * i / seg;
               double nx = cx + Math.cos(th) * rad;
               double nz = cz + Math.sin(th) * rad;
               this.line(c, px, pz, nx, nz, width, col, a);
               px = nx;
               pz = nz;
            }
         }
      }

      void arc(Shapes.Ctx c, float rad, double a0, double sweep, float width, int col, float a) {
         this.arc(c, this.x, this.z, rad, a0, sweep, width, col, a);
      }

      void circle(Shapes.Ctx c, float rad, float width, int col, float a) {
         this.arc(c, this.x, this.z, rad, 0.0, (float) (Math.PI * 2), width, col, a);
      }

      void poly(Shapes.Ctx c, double cx, double cz, float rad, int n, double rot, float width, int col, float a) {
         if (!(rad < 0.004F) && !(a < 0.004F)) {
            for (int i = 0; i < n; i++) {
               double t0 = rot + (float) (Math.PI * 2) * i / n;
               double t1 = rot + (float) (Math.PI * 2) * (i + 1) / n;
               this.line(c, cx + Math.cos(t0) * rad, cz + Math.sin(t0) * rad, cx + Math.cos(t1) * rad, cz + Math.sin(t1) * rad, width, col, a);
            }
         }
      }

      void poly(Shapes.Ctx c, float rad, int n, double rot, float width, int col, float a) {
         this.poly(c, this.x, this.z, rad, n, rot, width, col, a);
      }

      void glow(Shapes.Ctx c, float size, int col, float a) {
         if (!(a < 0.004F) && !(size < 0.004F)) {
            c.flat(Sprite.GLOW, this.x, this.y + 0.002, this.z, size, 0.0F, Colors.fade(col, a));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Electric extends JumpCircles.Circle {
      final long seed;

      Electric(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
         this.seed = rnd.nextLong();
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.1F);
         if (!(a < 0.005F)) {
            Random rr = new Random(this.seed * 31L + (int)(age * 24.0F));
            float flick = 0.6F + 0.4F * rr.nextFloat();
            float rad = this.r * (0.3F + 0.85F * Easing.outCubic(k));
            int core = Colors.lerp(this.c0, -1, 0.55F);
            int n = 44;
            float first = rad * (1.0F + (rr.nextFloat() - 0.5F) * 0.14F);
            double px = this.x + first;
            double pz = this.z;

            for (int i = 1; i <= n; i++) {
               double th = (float) (Math.PI * 2) * i / n;
               float rd = i == n ? first : rad * (1.0F + (rr.nextFloat() - 0.5F) * 0.14F);
               double nx = this.x + Math.cos(th) * rd;
               double nz = this.z + Math.sin(th) * rd;
               c.groundLine(px, pz, nx, nz, this.y, this.w * 6.0F, this.w * 6.0F, Colors.fade(this.c0, 0.12F * a), Colors.fade(this.c0, 0.12F * a));
               this.line(c, px, pz, nx, nz, this.w * 0.8F, core, a * flick);
               px = nx;
               pz = nz;
            }

            for (int b = 0; b < 3; b++) {
               double th = rr.nextDouble() * (float) (Math.PI * 2);
               double rd = rad;
               double bx = this.x + Math.cos(th) * rd;
               double by = this.y;
               double bz = this.z + Math.sin(th) * rd;

               for (int s = 0; s < 4; s++) {
                  rd += this.r * 0.08F;
                  th += (rr.nextDouble() - 0.5) * 0.25;
                  double nx = this.x + Math.cos(th) * rd;
                  double ny = this.y + rr.nextDouble() * 0.12 * (s + 1);
                  double nz = this.z + Math.sin(th) * rd;
                  float fa = a * flick * (1.0F - s * 0.2F);
                  c.ribbon(bx, by, bz, nx, ny, nz, this.w * 3.0F, this.w * 2.0F, Colors.fade(this.c0, 0.15F * fa), Colors.fade(this.c0, 0.1F * fa));
                  c.ribbon(bx, by, bz, nx, ny, nz, this.w * 0.6F, this.w * 0.4F, Colors.fade(core, fa), Colors.fade(core, fa * 0.8F));
                  bx = nx;
                  by = ny;
                  bz = nz;
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Flower extends JumpCircles.Circle {
      Flower(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.4F);
         if (!(a < 0.005F)) {
            float bloom = Easing.outBack(clamp01(k / 0.45F));
            double rot = this.rot0 + age * 0.5 * this.dir;
            this.petals(c, this.r * bloom, rot, this.w, this.c0, a);
            this.petals(c, this.r * 0.58F * bloom, rot + (Math.PI / 6), this.w * 0.8F, this.c1, a * 0.9F);
            this.circle(c, this.r * 0.12F * bloom, this.w * 0.8F, this.c1, a);
            this.glow(c, this.r * 0.35F * bloom, this.c1, 0.45F * a);
         }
      }

      private void petals(Shapes.Ctx c, float rad, double rot, float width, int col, float a) {
         if (!(rad < 0.01F)) {
            int seg = 144;
            double px = 0.0;
            double pz = 0.0;

            for (int i = 0; i <= seg; i++) {
               double th = (float) (Math.PI * 2) * i / seg;
               double rr = rad * Math.pow(Math.abs(Math.cos(3.0 * (th - rot))), 0.75);
               double nx = this.x + Math.cos(th) * rr;
               double nz = this.z + Math.sin(th) * rr;
               if (i > 0) {
                  this.line(c, px, pz, nx, nz, width, col, a);
               }

               px = nx;
               pz = nz;
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Frost extends JumpCircles.Circle {
      static final float[] AT = new float[]{0.3F, 0.52F, 0.72F};
      static final float[] BRANCH = new float[]{0.3F, 0.22F, 0.13F};
      final float[] arm = new float[6];

      Frost(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);

         for (int i = 0; i < this.arm.length; i++) {
            this.arm[i] = rnd.nextFloat();
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.4F);
         if (!(a < 0.005F)) {
            float grow = Easing.outCubic(clamp01(k / 0.55F));
            int core = Colors.lerp(this.c0, -1, 0.35F);

            for (int i = 0; i < 6; i++) {
               double th = this.rot0 + (float) (Math.PI * 2) * i / 6.0F;
               double cs = Math.cos(th);
               double sn = Math.sin(th);
               float len = this.r * grow * (0.9F + 0.1F * this.arm[i]);
               this.line(c, this.x, this.z, this.x + cs * len, this.z + sn * len, this.w * 1.1F, this.w * 0.35F, core, a, a);

               for (int b = 0; b < 3; b++) {
                  float bg = clamp01((grow - AT[b]) / 0.25F);
                  if (!(bg <= 0.0F)) {
                     double bx = this.x + cs * this.r * AT[b];
                     double bz = this.z + sn * this.r * AT[b];
                     float bl = this.r * BRANCH[b] * bg;

                     for (int side = -1; side <= 1; side += 2) {
                        double tb = th + side * Math.PI / 3.0;
                        this.line(c, bx, bz, bx + Math.cos(tb) * bl, bz + Math.sin(tb) * bl, this.w * 0.7F, this.w * 0.25F, this.c1, a * 0.9F, a * 0.9F);
                     }
                  }
               }

               if (grow > 0.95F) {
                  float tw = 0.5F + 0.5F * (float)Math.sin(age * 9.0F + i * 1.7F);
                  c.flat(Sprite.STAR, this.x + cs * len, this.y + 0.004, this.z + sn * len, this.w * 5.0F, (float)th, Colors.fade(core, a * tw));
               }
            }

            this.poly(c, this.r * 0.13F * grow, 6, this.rot0, this.w * 0.8F, core, a);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Heart extends JumpCircles.Circle {
      final double fx;
      final double fz;
      final double rx;
      final double rz;

      Heart(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd, float yaw) {
         super(x, y, z, sz, life, c0, c1, rnd);
         double yr = Math.toRadians(yaw);
         this.fx = -Math.sin(yr);
         this.fz = Math.cos(yr);
         this.rx = -Math.cos(yr);
         this.rz = -Math.sin(yr);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.3F);
         if (!(a < 0.005F)) {
            float e = Easing.outBack(clamp01(k / 0.4F));
            float ph = age * 1.6F - (float)Math.floor(age * 1.6F);
            float beat = (float)(Math.exp(-Math.pow((ph - 0.15F) / 0.07F, 2.0)) + 0.6 * Math.exp(-Math.pow((ph - 0.33F) / 0.07F, 2.0)));
            this.heart(c, this.r * 0.95F * e * (1.0F + 0.07F * beat), this.w * 1.1F, this.c0, a);
            float u = clamp01((k - 0.12F) / 0.4F);
            if (u > 0.0F) {
               this.heart(c, this.r * 0.55F * Easing.outBack(u), this.w * 0.8F, this.c1, a * 0.85F);
            }

            this.glow(c, this.r * 0.45F * e, this.c1, 0.3F * a);
         }
      }

      private void heart(Shapes.Ctx c, float s, float width, int col, float a) {
         if (!(s < 0.01F)) {
            int seg = 96;
            double px = 0.0;
            double pz = 0.0;

            for (int i = 0; i <= seg; i++) {
               double t = (float) (Math.PI * 2) * i / seg;
               double sin = Math.sin(t);
               double hx = 16.0 * sin * sin * sin / 17.0;
               double hy = (13.0 * Math.cos(t) - 5.0 * Math.cos(2.0 * t) - 2.0 * Math.cos(3.0 * t) - Math.cos(4.0 * t) + 6.0) / 17.0;
               double nx = this.x + (hx * this.rx + hy * this.fx) * s;
               double nz = this.z + (hx * this.rz + hy * this.fz) * s;
               if (i > 0) {
                  this.line(c, px, pz, nx, nz, width, col, a);
               }

               px = nx;
               pz = nz;
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Hexagon extends JumpCircles.Circle {
      Hexagon(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.3F);
         if (!(a < 0.005F)) {
            float e = Easing.outExpo(k);
            float rad = this.r * (0.3F + 0.82F * e);
            double rot = this.rot0 + age * 0.35 * this.dir;
            this.poly(c, rad, 6, rot, this.w * 1.1F, this.c0, a);
            int bright = Colors.lerp(this.c0, -1, 0.35F);

            for (int i = 0; i < 6; i++) {
               double th = rot + (float) (Math.PI * 2) * i / 6.0F;
               double vx = this.x + Math.cos(th) * rad;
               double vz = this.z + Math.sin(th) * rad;

               for (int side = -1; side <= 1; side += 2) {
                  double tn = rot + (float) (Math.PI * 2) * (i + side) / 6.0F;
                  double nx = this.x + Math.cos(tn) * rad;
                  double nz = this.z + Math.sin(tn) * rad;
                  this.line(c, vx, vz, vx + (nx - vx) * 0.2, vz + (nz - vz) * 0.2, this.w * 2.0F, bright, a);
               }
            }

            float cell = this.r * 0.17F;

            for (int i = 0; i < 7; i++) {
               float t0 = 0.04F + i * 0.05F;
               float u = clamp01((k - t0) / 0.18F);
               if (!(u <= 0.0F)) {
                  float pop = Easing.outBack(u);
                  double cx = this.x;
                  double cz = this.z;
                  if (i > 0) {
                     double th = rot + (Math.PI / 6) + (float) (Math.PI * 2) * (i - 1) / 6.0F;
                     cx += Math.cos(th) * cell * 1.732;
                     cz += Math.sin(th) * cell * 1.732;
                  }

                  float ca = a * (1.0F - 0.6F * clamp01((k - t0 - 0.2F) / 0.4F));
                  this.poly(c, cx, cz, cell * 0.9F * pop, 6, rot, this.w * 0.7F, this.c1, ca);
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Orbit extends JumpCircles.Circle {
      final float[] phase = new float[3];
      final float[] speed = new float[3];

      Orbit(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);

         for (int i = 0; i < 3; i++) {
            this.phase[i] = rnd.nextFloat() * (float) (Math.PI * 2);
            this.speed[i] = 5.5F + rnd.nextFloat() * 2.0F;
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.3F);
         if (!(a < 0.005F)) {
            float sc = Easing.outBack(clamp01(k / 0.35F));
            float ra = this.r * 0.95F * sc;
            float rb = ra * 0.36F;

            for (int i = 0; i < 3; i++) {
               double tilt = this.rot0 + i * Math.PI / 3.0 + age * 0.4 * this.dir;
               double ct = Math.cos(tilt);
               double st = Math.sin(tilt);
               int col = i == 1 ? this.c1 : this.c0;
               int seg = 64;
               double px = this.x + ct * ra;
               double pz = this.z + st * ra;

               for (int j = 1; j <= seg; j++) {
                  double u = (float) (Math.PI * 2) * j / seg;
                  double ex = Math.cos(u) * ra;
                  double ez = Math.sin(u) * rb;
                  double nx = this.x + ex * ct - ez * st;
                  double nz = this.z + ex * st + ez * ct;
                  this.line(c, px, pz, nx, nz, this.w * 0.5F, col, a * 0.3F);
                  px = nx;
                  pz = nz;
               }

               double u0 = this.phase[i] + this.dir * age * this.speed[i];

               for (int j = 0; j < 14; j++) {
                  double ua = u0 - this.dir * j * 0.09;
                  double ub = u0 - this.dir * (j + 1) * 0.09;
                  float ka = 1.0F - j / 14.0F;
                  float kb = 1.0F - (j + 1) / 14.0F;
                  double ax = Math.cos(ua) * ra;
                  double az = Math.sin(ua) * rb;
                  double bx = Math.cos(ub) * ra;
                  double bz = Math.sin(ub) * rb;
                  this.line(
                     c,
                     this.x + ax * ct - az * st,
                     this.z + ax * st + az * ct,
                     this.x + bx * ct - bz * st,
                     this.z + bx * st + bz * ct,
                     this.w * 1.3F * ka,
                     this.w * 1.3F * kb,
                     col,
                     a * ka,
                     a * kb
                  );
               }

               double hx = Math.cos(u0) * ra;
               double hz = Math.sin(u0) * rb;
               c.flat(Sprite.GLOW, this.x + hx * ct - hz * st, this.y + 0.004, this.z + hx * st + hz * ct, this.r * 0.1F, 0.0F, Colors.fade(col, a));
            }

            this.glow(c, this.r * 0.22F * sc, this.c1, 0.8F * a);
            this.circle(c, this.r * 0.08F * sc, this.w * 0.7F, this.c1, a);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Pixels extends JumpCircles.Circle {
      final float cell;
      final double ox;
      final double oz;

      Pixels(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
         this.cell = 0.125F * sz;
         this.ox = (Math.floor(x / this.cell) + 0.5) * this.cell;
         this.oz = (Math.floor(z / this.cell) + 0.5) * this.cell;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.2F);
         if (!(a < 0.005F)) {
            int ring = Math.round(this.r * 1.1F * Easing.outCubic(k) / this.cell);
            int n = (int)Math.ceil(this.r * 1.2F / this.cell) + 1;

            for (int i = -n; i <= n; i++) {
               for (int j = -n; j <= n; j++) {
                  float d = (float)Math.sqrt(i * i + j * j);
                  float pa;
                  if (Math.abs(d - ring) < 0.6F) {
                     pa = a;
                  } else if (ring >= 3 && Math.abs(d - (ring - 2)) < 0.6F) {
                     pa = a * 0.35F;
                  } else {
                     if (!(k < 0.2F) || !(d < 1.6F)) {
                        continue;
                     }

                     pa = a * (1.0F - k / 0.2F);
                  }

                  int col = (i + j & 1) == 0 ? this.c0 : this.c1;
                  c.flat(Sprite.SQUARE, this.ox + i * this.cell, this.y, this.oz + j * this.cell, this.cell * 0.42F, 0.0F, Colors.fade(col, pa));
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Radar extends JumpCircles.Circle {
      final float[] blipAng = new float[5];
      final float[] blipRad = new float[5];

      Radar(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);

         for (int i = 0; i < this.blipAng.length; i++) {
            this.blipAng[i] = rnd.nextFloat() * (float) (Math.PI * 2);
            this.blipRad[i] = 0.25F + rnd.nextFloat() * 0.65F;
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.6F);
         if (!(a < 0.005F)) {
            float rad = this.r * Easing.outBack(clamp01(age / 0.2F));
            this.circle(c, rad, this.w * 0.9F, this.c0, a * 0.8F);
            this.circle(c, rad * 0.66F, this.w * 0.5F, this.c0, a * 0.4F);
            this.circle(c, rad * 0.33F, this.w * 0.5F, this.c0, a * 0.4F);

            for (int i = 0; i < 4; i++) {
               double th = this.rot0 + i * Math.PI / 2.0;
               double cs = Math.cos(th);
               double sn = Math.sin(th);
               this.line(
                  c, this.x + cs * rad * 0.92, this.z + sn * rad * 0.92, this.x + cs * rad * 1.08, this.z + sn * rad * 1.08, this.w * 0.8F, this.c0, a * 0.8F
               );
               this.line(
                  c, this.x + cs * rad * 0.05, this.z + sn * rad * 0.05, this.x + cs * rad * 0.88, this.z + sn * rad * 0.88, this.w * 0.35F, this.c0, a * 0.2F
               );
            }

            double sweep = this.rot0 + this.dir * age * (float) (Math.PI * 2) * 1.3;

            for (int i = 15; i >= 0; i--) {
               double th = sweep - this.dir * i * 0.055;
               float ta = a * (float)Math.pow(1.0F - i / 16.0F, 2.0) * (i == 0 ? 1.0F : 0.45F);
               this.line(c, this.x, this.z, this.x + Math.cos(th) * rad, this.z + Math.sin(th) * rad, i == 0 ? this.w * 1.1F : this.w * 0.9F, this.c1, ta);
            }

            for (int i = 0; i < this.blipAng.length; i++) {
               double d = (sweep - this.blipAng[i]) * this.dir % (float) (Math.PI * 2);
               if (d < 0.0) {
                  d += (float) (Math.PI * 2);
               }

               float g = (float)Math.exp(-d * 1.2);
               if (!(g < 0.02F)) {
                  double bx = this.x + Math.cos(this.blipAng[i]) * rad * this.blipRad[i];
                  double bz = this.z + Math.sin(this.blipAng[i]) * rad * this.blipRad[i];
                  c.flat(Sprite.GLOW, bx, this.y + 0.003, bz, this.r * 0.1F * (0.6F + 0.4F * g), 0.0F, Colors.fade(this.c1, a * g));
                  c.flat(Sprite.DOT, bx, this.y + 0.004, bz, this.r * 0.025F, 0.0F, Colors.fade(-1, a * g));
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Shockwave extends JumpCircles.Circle {
      Shockwave(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.2F);
         if (!(a < 0.005F)) {
            float e = Easing.outExpo(k);
            float rad = this.r * (0.15F + 1.25F * e);
            this.circle(c, rad, this.w * (2.2F - 1.2F * k), Colors.lerp(this.c0, -1, 0.35F), a);
            this.circle(c, rad * 0.85F, this.w * 1.2F, this.c0, a * 0.45F);
            this.circle(c, rad * 0.68F, this.w * 0.8F, this.c1, a * 0.22F);
            this.glow(c, this.r * 0.9F, this.c0, 0.8F * (float)Math.pow(1.0F - k, 4.0));

            for (int i = 0; i < 24; i++) {
               double th = this.rot0 + (float) (Math.PI * 2) * i / 24.0F;
               double cs = Math.cos(th);
               double sn = Math.sin(th);
               this.line(
                  c, this.x + cs * rad * 0.9, this.z + sn * rad * 0.9, this.x + cs * rad * 1.04, this.z + sn * rad * 1.04, this.w * 0.5F, this.c0, a * 0.5F
               );
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Sigil extends JumpCircles.Circle {
      final float[] marks = new float[36];

      Sigil(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);

         for (int i = 0; i < this.marks.length; i++) {
            this.marks[i] = rnd.nextFloat();
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.5F);
         if (!(a < 0.005F)) {
            float drawIn = Easing.outCubic(clamp01(k / 0.32F));
            float s = this.r * (0.86F + 0.16F * Easing.outCubic(k));
            double rot = this.rot0 + age * 0.55 * this.dir;
            this.arc(c, s, rot, (float) (Math.PI * 2) * drawIn, this.w * 1.2F, this.c0, a);
            this.arc(c, s * 0.86F, -rot, (float) (-Math.PI * 2) * drawIn, this.w * 0.8F, this.c0, a * 0.8F);
            int shown = (int)(this.marks.length * drawIn);

            for (int i = 0; i < shown; i++) {
               double th = rot + (float) (Math.PI * 2) * i / this.marks.length;
               float m = this.marks[i];
               if (m < 0.3F) {
                  double t0 = th - 0.035;
                  double t1 = th + 0.035;
                  double rm = s * 0.93F;
                  this.line(
                     c,
                     this.x + Math.cos(t0) * rm,
                     this.z + Math.sin(t0) * rm,
                     this.x + Math.cos(t1) * rm,
                     this.z + Math.sin(t1) * rm,
                     this.w * 0.7F,
                     this.c1,
                     a * 0.8F
                  );
               } else {
                  double r0 = s * 0.885F;
                  double r1 = s * (0.9F + 0.075F * m);
                  this.line(
                     c,
                     this.x + Math.cos(th) * r0,
                     this.z + Math.sin(th) * r0,
                     this.x + Math.cos(th) * r1,
                     this.z + Math.sin(th) * r1,
                     this.w * 0.6F,
                     this.c1,
                     a * 0.85F
                  );
               }
            }

            float hex = Easing.outBack(clamp01((k - 0.18F) / 0.3F));
            if (hex > 0.01F) {
               float hr = s * 0.74F * hex;
               double hrot = -rot * 1.4 + (Math.PI / 2);
               this.poly(c, hr, 3, hrot, this.w, this.c1, a);
               this.poly(c, hr, 3, hrot + Math.PI, this.w, this.c1, a);
               this.circle(c, s * 0.38F * hex, this.w * 0.7F, this.c0, a * 0.8F);

               for (int i = 0; i < 6; i++) {
                  double th = hrot + (float) (Math.PI * 2) * i / 6.0F;
                  this.arc(
                     c, this.x + Math.cos(th) * hr, this.z + Math.sin(th) * hr, s * 0.055F * hex, 0.0, (float) (Math.PI * 2), this.w * 0.6F, this.c0, a * 0.9F
                  );
               }
            }

            this.glow(c, s * 0.5F, this.c1, 0.3F * a);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Silk extends Shapes.Shape {
      private static final int STRANDS = 4;
      private static final int SEG = 44;
      final double x;
      final double y;
      final double z;
      final float r;
      final float spin;
      final int c0;
      final int c1;
      final float[] start = new float[4];
      final float[] sweep = new float[4];
      final float[] rad = new float[4];
      final float[] width = new float[4];
      final float[] bright = new float[4];
      final float[] wave = new float[4];

      Silk(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(life);
         this.x = x;
         this.y = y;
         this.z = z;
         this.c0 = c0;
         this.c1 = c1;
         this.r = 1.15F * sz;
         this.spin = (rnd.nextBoolean() ? 1.0F : -1.0F) * (0.9F + rnd.nextFloat() * 0.6F);

         for (int i = 0; i < 4; i++) {
            this.start[i] = rnd.nextFloat() * 6.2832F;
            this.sweep[i] = 3.4F + rnd.nextFloat() * 1.9F;
            this.rad[i] = 0.88F + rnd.nextFloat() * 0.24F;
            this.width[i] = (0.022F + rnd.nextFloat() * 0.02F) * sz;
            this.bright[i] = 0.5F + rnd.nextFloat() * 0.5F;
            this.wave[i] = rnd.nextFloat() * 6.2832F;
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float grow = 0.42F + 0.78F * Easing.outCubic(k);
         float a = Math.min(1.0F, age / 0.07F) * (float)Math.pow(1.0F - k, 1.25);
         if (!(a < 0.005F)) {
            for (int i = 0; i < 4; i++) {
               int col = Colors.lerp(this.c0, this.c1, i / 3.0F);
               float al = a * this.bright[i];
               int glow = Colors.fade(col, 0.16F * al);
               int core = Colors.fade(col, al);
               double px = 0.0;
               double pz = 0.0;
               float pw = 0.0F;

               for (int j = 0; j <= 44; j++) {
                  float u = j / 44.0F;
                  double th = this.start[i] + this.spin * age + this.sweep[i] * u;
                  double rr = this.r * grow * this.rad[i] * (1.0 + 0.04 * Math.sin(3.0 * th + this.wave[i] + age * 2.5));
                  double nx = this.x + Math.cos(th) * rr;
                  double nz = this.z + Math.sin(th) * rr;
                  float w = this.width[i] * (float)Math.pow(Math.sin(Math.PI * u), 0.8);
                  if (j > 0) {
                     c.ribbon(px, this.y, pz, nx, this.y, nz, pw * 4.0F, w * 4.0F, glow, glow);
                     c.ribbon(px, this.y, pz, nx, this.y, nz, pw, w, core, core);
                  }

                  px = nx;
                  pz = nz;
                  pw = w;
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Sparks extends JumpCircles.Circle {
      final float[] ang = new float[18];
      final float[] spd = new float[18];
      final float[] len = new float[18];

      Sparks(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);

         for (int i = 0; i < this.ang.length; i++) {
            this.ang[i] = (i + (rnd.nextFloat() - 0.5F) * 0.6F) / this.ang.length * (float) (Math.PI * 2);
            this.spd[i] = 0.75F + rnd.nextFloat() * 0.45F;
            this.len[i] = 0.2F + rnd.nextFloat() * 0.25F;
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.0F);
         if (!(a < 0.005F)) {
            float e = Easing.outExpo(k);

            for (int i = 0; i < this.ang.length; i++) {
               float head = this.r * (0.12F + 1.05F * e) * this.spd[i];
               float tail = Math.max(this.r * 0.08F, head - this.r * this.len[i] * (1.0F - k * 0.7F));
               double cs = Math.cos(this.ang[i]);
               double sn = Math.sin(this.ang[i]);
               int col = i % 2 == 0 ? this.c0 : this.c1;
               this.line(c, this.x + cs * tail, this.z + sn * tail, this.x + cs * head, this.z + sn * head, this.w * 0.2F, this.w * 1.1F, col, 0.0F, a);
               c.flat(Sprite.GLOW, this.x + cs * head, this.y + 0.003, this.z + sn * head, this.w * 3.5F, 0.0F, Colors.fade(col, a * 0.8F));
            }

            this.circle(c, this.r * (0.2F + 1.0F * e), this.w * 0.5F, this.c1, a * (1.0F - k) * 0.6F);
            if (k < 0.3F) {
               this.glow(c, this.r * 0.5F, this.c0, 0.7F * (1.0F - k / 0.3F));
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Vortex extends JumpCircles.Circle {
      final int arms;

      Vortex(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
         this.arms = 4 + rnd.nextInt(3);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.2F);
         if (!(a < 0.005F)) {
            float grow = Easing.outCubic(k);
            float rad = this.r * (0.35F + 0.8F * grow);
            double spin = this.rot0 + this.dir * (age * 1.2 + 2.2 * grow);
            int seg = 28;

            for (int i = 0; i < this.arms; i++) {
               double base = spin + (float) (Math.PI * 2) * i / this.arms;
               int col = i % 2 == 0 ? this.c0 : this.c1;
               double px = 0.0;
               double pz = 0.0;
               float pw = 0.0F;
               float pa = 0.0F;

               for (int j = 0; j <= seg; j++) {
                  float u = (float)j / seg;
                  double rr = rad * (0.06 + 0.94 * u);
                  double th = base + this.dir * 2.6 * u;
                  double nx = this.x + Math.cos(th) * rr;
                  double nz = this.z + Math.sin(th) * rr;
                  float env = (float)Math.sin(Math.PI * u);
                  float nw = this.w * (0.4F + 1.1F * env);
                  float na = a * (0.25F + 0.75F * env);
                  if (j > 0) {
                     this.line(c, px, pz, nx, nz, pw, nw, col, pa, na);
                  }

                  px = nx;
                  pz = nz;
                  pw = nw;
                  pa = na;
               }
            }

            this.circle(c, rad, this.w * 0.6F, this.c1, a * 0.4F);
         }
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Warp extends JumpCircles.Circle {
      Warp(double x, double y, double z, float sz, float life, int c0, int c1, Random rnd) {
         super(x, y, z, sz, life, c0, c1, rnd);
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float a = fade(age, k, 1.2F);
         if (!(a < 0.005F)) {
            float base = this.r * 0.62F;
            float scale = this.r / 1.15F;
            this.circle(c, base * (1.0F + 0.05F * (float)Math.sin(age * 12.0F)), this.w, this.c0, a);

            for (int i = 0; i < 4; i++) {
               float u = clamp01((k - i * 0.12F) / 0.62F);
               if (!(u <= 0.0F) && !(u >= 1.0F)) {
                  float h = 1.9F * scale * Easing.outCubic(u);
                  float rad = base * (1.0F - 0.62F * u);
                  this.airRing(c, rad, this.y + h, this.w * 0.9F, i % 2 == 0 ? this.c0 : this.c1, a * (float)Math.sin(Math.PI * u));
               }
            }

            float hgt = 1.6F * scale * (0.4F + 0.6F * Easing.outCubic(clamp01(k * 1.6F)));

            for (int i = 0; i < 10; i++) {
               double th = this.rot0 + (float) (Math.PI * 2) * i / 10.0F + age * 0.8 * this.dir;
               double px = this.x + Math.cos(th) * base;
               double pz = this.z + Math.sin(th) * base;
               c.ribbon(px, this.y, pz, px, this.y + hgt, pz, this.w * 0.7F, this.w * 0.2F, Colors.fade(this.c0, a * 0.6F), Colors.fade(this.c0, 0.0F));
            }
         }
      }

      private void airRing(Shapes.Ctx c, float rad, double yy, float width, int col, float a) {
         if (!(a < 0.004F)) {
            int seg = 48;
            double px = this.x + rad;
            double pz = this.z;

            for (int i = 1; i <= seg; i++) {
               double th = (float) (Math.PI * 2) * i / seg;
               double nx = this.x + Math.cos(th) * rad;
               double nz = this.z + Math.sin(th) * rad;
               c.ribbon(px, yy, pz, nx, yy, nz, width * 4.0F, width * 4.0F, Colors.fade(col, 0.15F * a), Colors.fade(col, 0.15F * a));
               c.ribbon(px, yy, pz, nx, yy, nz, width, width, Colors.fade(col, a), Colors.fade(col, a));
               px = nx;
               pz = nz;
            }
         }
      }
   }
}
