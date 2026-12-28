package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.Combat;
import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Anim;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.Arrays;
import java.util.Random;
import java.util.function.BiFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public class TargetEsp extends Module {
   public final ModeSetting mode = this.add(
      new ModeSetting(
         "mode",
         "square",
         "square",
         "crystals",
         "glow",
         "atom",
         "beacon",
         "brackets",
         "mist",
         "mist4",
         "mist22",
         "mist_ring",
         "ring",
         "glow_ring",
         "ghosts",
         "circle",
         "reticle",
         "glow_rings",
         "comets",
         "corners3d",
         "electric",
         "helix"
      )
   );
   public final ModeSetting trigger = this.add(new ModeSetting("trigger", "look_hit", "look_hit", "look", "hit"));
   public final BoolSetting onlyPlayers = this.add(new BoolSetting("only_players", false));
   public final ColorSetting color = this.add(new ColorSetting("color", -1, true));
   public final NumberSetting speed = this.add(new NumberSetting("speed", 1.0, 0.3, 3.0, 0.05));
   public final NumberSetting size = this.add(new NumberSetting("size", 1.0, 0.5, 2.0, 0.05));
   public final NumberSetting brightness = this.add(new NumberSetting("brightness", 1.0, 0.4, 2.0, 0.05)).visibleIf(() -> !this.mode.is("square"));
   public final NumberSetting crystalCount = this.add(new NumberSetting("crystal_count", 5.0, 3.0, 8.0, 1.0)).visibleIf(() -> this.mode.is("crystals"));
   public final ModeSetting squareStyle = this.add(new ModeSetting("square_style", "still", "still", "rotating", "diamond"))
      .visibleIf(() -> this.mode.is("square"));
   public final BoolSetting attackReady = this.add(new BoolSetting("attack_ready", true)).visibleIf(() -> this.mode.is("square") || this.mode.is("reticle"));
   private int quarters;
   private double turned;
   private Anim show = new Anim(0.0F, 9.0F);
   private float flash;
   private float moteBudget;
   private boolean wasHurt;
   private Anim pop = new Anim(1.0F, 10.0F);
   private Anim hurt = new Anim(14.0F);
   private Anim ready = new Anim(10.0F);
   private LivingEntity popFor;
   private static WorldDraw.Batch squares;
   private LivingEntity last;
   private static WorldDraw.Batch gems;
   private static WorldDraw.Batch light;
   private static LivingEntity glowEntity;
   private static float glowAmount;
   private static float glowFlash;
   private static boolean glowOnStage;
   private final Scene.Local<TargetEsp.Saved> saved = Scene.local(TargetEsp.Saved::new);
   private TargetEsp.Saved loaded;
   private static final int MIST_BLUE = -8856321;
   private static final int MIST_CORE = -10448736;
   private static final int MIST_PINK = -34090;
   private static final int MIST_PINK_CORE = -7319440;
   private static final int MIST_LINE = -8399617;
   private static final int MIST_SAMPLES = 28;
   private static final int MIST_RING = 44;
   private static final float MIST_STEP = 0.025F;
   private static WorldDraw.Batch mistPaint;
   private static WorldDraw.Batch mistLight;
   private static final int RING_SEG = 128;
   private static final int TUBE_SEG = 18;
   private static WorldDraw.Batch ringBatch;
   private static float[] ringPos;
   private static float[] ringNorm;
   private static int[] ringCol;
   private static long[] ringOrder;
   private static final float[] GLOW_ACROSS = new float[]{-1.0F, -0.72F, -0.5F, -0.32F, -0.16F, 0.0F, 0.16F, 0.32F, 0.5F, 0.72F, 1.0F};
   private static WorldDraw.Batch ringGlowBatch;
   private static final float[] LIGHT_ACROSS = new float[]{
      -1.0F, -0.7F, -0.48F, -0.32F, -0.2F, -0.12F, -0.06F, 0.0F, 0.06F, 0.12F, 0.2F, 0.32F, 0.48F, 0.7F, 1.0F
   };
   private static WorldDraw.Batch lightBatch;
   private static WorldDraw.Batch circleBand;

   private void useScene() {
      TargetEsp.Saved s = this.saved.get();
      if (s != this.loaded) {
         if (this.loaded != null) {
            this.loaded.show = this.show;
            this.loaded.pop = this.pop;
            this.loaded.hurt = this.hurt;
            this.loaded.ready = this.ready;
            this.loaded.flash = this.flash;
            this.loaded.moteBudget = this.moteBudget;
            this.loaded.wasHurt = this.wasHurt;
            this.loaded.popFor = this.popFor;
            this.loaded.last = this.last;
         }

         if (s.show == null) {
            s.show = new Anim(0.0F, 9.0F);
            s.pop = new Anim(1.0F, 10.0F);
            s.hurt = new Anim(14.0F);
            s.ready = new Anim(10.0F);
         }

         this.show = s.show;
         this.pop = s.pop;
         this.hurt = s.hurt;
         this.ready = s.ready;
         this.flash = s.flash;
         this.moteBudget = s.moteBudget;
         this.wasHurt = s.wasHurt;
         this.popFor = s.popFor;
         this.last = s.last;
         this.loaded = s;
      }
   }

   @Override
   public Play preview() {
      return Plays.hits(this);
   }

   public TargetEsp() {
      super("target_esp", Category.ENTITY, "target");
   }

   @Override
   public String suffix() {
      return this.mode.modeName(this.mode.get());
   }

   @Override
   public void onDisable() {
      glowEntity = null;
      glowAmount = 0.0F;
   }

   @Override
   public void renderWorld(float tickDelta) {
      this.useScene();
      LivingEntity t = this.pick();
      if (t != null) {
         this.last = t;
      }

      float vis = this.show.to(t != null ? 1.0F : 0.0F);
      glowEntity = null;
      glowAmount = 0.0F;
      glowOnStage = Scene.preview();
      if (this.last != null && !(vis < 0.01F)) {
         LivingEntity e = this.last;
         if (e != this.popFor && !this.mode.is("square")) {
            this.popFor = e;
            this.pop.snap(vis < 0.2F ? 1.5F : 1.25F);
         }

         Vec3d pos = e.getLerpedPos(tickDelta);
         float h = e.getHeight();
         float hw = e.getWidth() * 0.5F;
         float time = (float)(Frame.time() * this.speed.d());
         float sz = this.size.f();
         String m = this.mode.get();
         if (m.equals("square")) {
            this.square(e, pos, h, vis);
         } else {
            boolean hurtNow = e.hurtTime > 7;
            boolean struck = hurtNow && !this.wasHurt;
            this.wasHurt = hurtNow;
            this.flash = Math.max(this.flash - Frame.delta() * 2.6F, hurtNow ? 1.0F : 0.0F);
            float pv = this.pop.to(1.0F);
            float a = Math.min(1.0F, vis * this.brightness.f());
            switch (m) {
               case "crystals":
                  this.crystals(pos, h, hw, time, sz * pv, a, struck);
                  break;
               case "glow":
                  this.glow(e, pos, h, hw, time, sz, a, struck);
                  break;
               case "atom":
                  this.atom(pos, h, hw, time, sz * pv, a);
                  break;
               case "beacon":
                  this.beacon(pos, h, hw, time, sz, a, pv, struck);
                  break;
               case "mist":
                  this.mist(pos, h, hw, time, sz * pv, vis * this.brightness.f(), 2, false);
                  break;
               case "mist4":
                  this.mist(pos, h, hw, time, sz * pv, vis * this.brightness.f(), 4, false);
                  break;
               case "mist22":
                  this.mist(pos, h, hw, time, sz * pv, vis * this.brightness.f(), 4, true);
                  break;
               case "mist_ring":
                  this.mistRing(pos, h, hw, time, sz * pv, vis * this.brightness.f());
                  break;
               case "ring":
                  this.ring(pos, h, hw, time, sz * pv, a);
                  break;
               case "glow_ring":
                  this.glowRing(pos, h, hw, time, sz * pv, a);
                  break;
               case "ghosts":
                  this.ghosts(pos, h, hw, time, sz * pv, a);
                  break;
               case "circle":
                  this.jello(pos, h, hw, time, sz * pv, a);
                  break;
               case "reticle":
                  this.reticle(e, pos, h, hw, time, sz, a, pv);
                  break;
               case "glow_rings":
                  this.glowRings(pos, h, hw, time, sz * pv, a);
                  break;
               case "comets":
                  TargetMarks.comets(this.mark(pos, h, hw, time, sz * pv, a));
                  break;
               case "corners3d":
                  if (struck) {
                     this.quarters++;
                  }

                  this.turned = this.turned + (this.quarters * Math.PI / 2.0 - this.turned) * (1.0 - Math.exp(-Frame.delta() * 9.0F));
                  TargetMarks.corners(this.mark(pos, h, hw, time, sz, a), this.turned, (pv - 1.0F) * 0.9F);
                  break;
               case "electric":
                  TargetMarks.electric(this.mark(pos, h, hw, time, sz * pv, a));
                  break;
               case "helix":
                  TargetMarks.helix(this.mark(pos, h, hw, time, sz * pv, a));
                  break;
               default:
                  this.brackets(pos, h, hw, time, sz, a, pv);
            }
         }
      }
   }

   private TargetMarks.Mark mark(Vec3d p, float h, float hw, float time, float sz, float vis) {
      return new TargetMarks.Mark(p, h, hw, time, sz, vis, this.flash, this::col);
   }

   private static double[] mistAt(int g, int orbs, boolean tiers, double t, double cx, double base, double cz, float h, float r) {
      if (tiers) {
         int pair = g / 2;
         double ang = t * 2.2 + 0.2 * Math.sin(t * 1.3) + g % 2 * Math.PI + pair * Math.PI / 2.0;
         double y = base + h * ((pair == 0 ? 0.66 : 0.3) + 0.05 * Math.sin(t * 1.7));
         double rr = r * 0.72 * (1.0 + 0.04 * Math.sin(t * 4.3));
         return new double[]{cx + Math.cos(ang) * rr, y, cz + Math.sin(ang) * rr};
      } else {
         double ph = g * Math.PI * 2.0 / orbs;
         double ang = t * 2.4 + 0.25 * Math.sin(t * 1.3 + g * 2.0) + ph;
         double y = base + h * (0.45 + 0.12 * Math.sin(t * 1.7 + ph) + 0.06 * Math.sin(t * 3.1 + g * 1.1));
         double rr = r * (1.0 + 0.06 * Math.sin(t * 4.3 + g));
         return new double[]{cx + Math.cos(ang) * rr, y, cz + Math.sin(ang) * rr};
      }
   }

   private int[] mistColors() {
      boolean own = !this.color.followsTheme();
      float fl = this.flash;
      int pink = own ? this.color.color(0.5F) : -34090;
      int paint = Colors.lerp(own ? this.color.color(0.0F) : -8856321, pink, 0.75F * fl);
      int light = Colors.lerp(own ? Colors.brightness(this.color.color(0.0F), 0.45F) : -10448736, -7319440, 0.75F * fl);
      int line = Colors.lerp(-8399617, pink, fl);
      return new int[]{paint, light, line};
   }

   private static void mistBatches() {
      WorldDraw.beginFrame();
      if (mistPaint == null) {
         mistPaint = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 16384);
         mistLight = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 16384);
      }
   }

   private static void mistGlow(VertexConsumer vc, Vec3d cam, double[] q, float size, float rot, int color) {
      Sprite gs = Sprite.GLOW;
      WorldDraw.billboard(
         vc,
         (float)(q[0] - cam.x),
         (float)(q[1] - cam.y),
         (float)(q[2] - cam.z),
         size,
         rot,
         gs.u0(),
         gs.v0(),
         gs.u1(),
         gs.v1(),
         color
      );
   }

   private static void mistSpark(double[] q, float sz, int paint) {
      Fx.spawn()
         .at(q[0], q[1], q[2])
         .vel((Math.random() - 0.5) * 0.6, 0.15 + Math.random() * 0.35, (Math.random() - 0.5) * 0.6)
         .drag(0.9F)
         .sprite(Sprite.GLOW)
         .additive(false)
         .size(0.08F * sz, 0.0F)
         .life(0.45F + (float)Math.random() * 0.35F)
         .color(Colors.mixWhite(paint, 0.35F));
   }

   private static void mistBox(double cx, double base, double cz, float hw, float h, int line, float vis) {
      Shapes.frame(
         (c, age, k, dt) -> {
            double x0 = cx - hw;
            double x1 = cx + hw;
            double y0 = base;
            double y1 = base + h;
            double z0 = cz - hw;
            double z1 = cz + hw;
            int lc = Colors.fade(line, 0.5F * Math.min(1.0F, vis));
            float lw = 0.012F;
            double[][] e = new double[][]{
               {x0, y0, z0, x1, y0, z0},
               {x1, y0, z0, x1, y0, z1},
               {x1, y0, z1, x0, y0, z1},
               {x0, y0, z1, x0, y0, z0},
               {x0, y1, z0, x1, y1, z0},
               {x1, y1, z0, x1, y1, z1},
               {x1, y1, z1, x0, y1, z1},
               {x0, y1, z1, x0, y1, z0},
               {x0, y0, z0, x0, y1, z0},
               {x1, y0, z0, x1, y1, z0},
               {x1, y0, z1, x1, y1, z1},
               {x0, y0, z1, x0, y1, z1}
            };

            for (double[] q : e) {
               c.ribbon(q[0], q[1], q[2], q[3], q[4], q[5], lw, lw, lc, lc);
            }
         }
      );
   }

   private void mist(Vec3d p, float h, float hw, float time, float sz, float vis, int orbs, boolean tiers) {
      int[] col = this.mistColors();
      int paint = col[0];
      int light = col[1];
      float swell = (1.0F + 0.3F * this.flash) * sz * (orbs > 2 ? 0.8F : 1.0F);
      double cx = p.x;
      double cz = p.z;
      double base = p.y;
      float r = (hw + 0.5F) * sz;
      mistBatches();
      Vec3d cam = WorldDraw.camera();
      int n = orbs * 28;
      double[][] pos = new double[n][];
      float[] sizes = new float[n];
      float[] alpha = new float[n];

      for (int g = 0; g < orbs; g++) {
         for (int j = 0; j < 28; j++) {
            int i = g * 28 + j;
            double t = time - j * 0.025F;
            pos[i] = mistAt(g, orbs, tiers, t, cx, base, cz, h, r);
            float f = 1.0F - j / 28.0F;
            float puff = 0.9F + 0.2F * (float)Math.sin(t * 4.1 + j * 0.5 + g);
            sizes[i] = (0.4F + 1.2F * (float)Math.pow(f, 1.5)) * puff * swell;
            alpha[i] = vis * (float)Math.pow(f, 1.6);
         }
      }

      VertexConsumer vc = mistPaint.begin();

      for (int g = 0; g < orbs; g++) {
         for (int j = 27; j >= 0; j--) {
            int i = g * 28 + j;
            mistGlow(vc, cam, pos[i], sizes[i], j * 0.7F, Colors.fade(paint, Math.min(1.0F, 0.13F * alpha[i])));
         }

         mistGlow(vc, cam, pos[g * 28], 1.7F * swell, 0.0F, Colors.fade(paint, Math.min(1.0F, 0.3F * vis)));
      }

      mistPaint.draw();
      vc = mistLight.begin();

      for (int g = 0; g < orbs; g++) {
         for (int j = 27; j >= 0; j--) {
            int i = g * 28 + j;
            mistGlow(vc, cam, pos[i], sizes[i] * 0.45F, 0.0F, Colors.fade(light, Math.min(1.0F, 0.08F * alpha[i])));
         }

         mistGlow(vc, cam, pos[g * 28], 0.68F * swell, 0.0F, Colors.fade(light, Math.min(1.0F, 0.45F * vis)));
      }

      mistLight.draw();
      this.moteBudget = this.moteBudget + Frame.delta() * 15.0F * orbs * Math.min(1.0F, vis);

      while (this.moteBudget >= 1.0F) {
         this.moteBudget--;
         int g = (int)(Math.random() * orbs);
         mistSpark(mistAt(g, orbs, tiers, time - Math.random() * 0.15, cx, base, cz, h, r), sz, paint);
      }

      mistBox(cx, base, cz, hw, h, col[2], vis);
   }

   private void mistRing(Vec3d p, float h, float hw, float time, float sz, float vis) {
      int[] col = this.mistColors();
      int paint = col[0];
      int light = col[1];
      float swell = (1.0F + 0.3F * this.flash) * sz;
      double cx = p.x;
      double cz = p.z;
      double base = p.y;
      Vec3d centre = new Vec3d(cx, base + h * 0.5, cz);
      float r = (hw + 0.55F) * sz;
      double lean = time * 0.8;
      double tilt = 0.5 + 0.08 * Math.sin(time * 1.3);
      Vec3d n = new Vec3d(Math.sin(tilt) * Math.cos(lean), Math.cos(tilt), Math.sin(tilt) * Math.sin(lean));
      Vec3d[] uv = Shapes.basis(n);
      double run = time * 3.0;
      mistBatches();
      Vec3d cam = WorldDraw.camera();
      double[][] pos = new double[44][];
      float[] glow = new float[44];

      for (int i = 0; i < 44; i++) {
         double th = i * Math.PI * 2.0 / 44.0;
         double rr = r * (1.0 + 0.05 * Math.sin(3.0 * th + time * 2.0F));
         Vec3d q = centre.add(uv[0].multiply(Math.cos(th) * rr)).add(uv[1].multiply(Math.sin(th) * rr));
         pos[i] = new double[]{q.x, q.y, q.z};
         double behind = ((run - th) % (Math.PI * 2) + (Math.PI * 2)) % (Math.PI * 2);
         glow[i] = (float)(behind < Math.PI ? Math.exp(-behind / 0.8) : Math.exp(-Math.pow((Math.PI * 2) - behind, 2.0) / 0.04));
      }

      double[] head = new double[]{
         centre.x + (uv[0].x * Math.cos(run) + uv[1].x * Math.sin(run)) * r,
         centre.y + (uv[0].y * Math.cos(run) + uv[1].y * Math.sin(run)) * r,
         centre.z + (uv[0].z * Math.cos(run) + uv[1].z * Math.sin(run)) * r
      };
      VertexConsumer vc = mistPaint.begin();

      for (int i = 0; i < 44; i++) {
         float g = glow[i];
         mistGlow(vc, cam, pos[i], (0.42F + 0.35F * g) * swell, i * 0.9F, Colors.fade(paint, Math.min(1.0F, (0.14F + 0.12F * g) * vis)));
      }

      mistGlow(vc, cam, head, 1.3F * swell, 0.0F, Colors.fade(paint, Math.min(1.0F, 0.28F * vis)));
      mistPaint.draw();
      vc = mistLight.begin();

      for (int i = 0; i < 44; i++) {
         float g = glow[i];
         if (!(g < 0.05F)) {
            mistGlow(vc, cam, pos[i], (0.42F + 0.35F * g) * swell * 0.45F, 0.0F, Colors.fade(light, Math.min(1.0F, 0.12F * g * vis)));
         }
      }

      mistGlow(vc, cam, head, 0.55F * swell, 0.0F, Colors.fade(light, Math.min(1.0F, 0.4F * vis)));
      mistLight.draw();
      this.moteBudget = this.moteBudget + Frame.delta() * 24.0F * Math.min(1.0F, vis);

      while (this.moteBudget >= 1.0F) {
         this.moteBudget--;
         mistSpark(head, sz, paint);
      }

      mistBox(cx, base, cz, hw, h, col[2], vis);
   }

   private void ring(Vec3d p, float h, float hw, float time, float sz, float vis) {
      int paint = this.mistColors()[0];
      int deep = Colors.lerp(-16045496, paint, 0.42F);
      Vector3f fw = WorldDraw.forward();
      Vec3d f = new Vec3d(fw.x(), 0.0, fw.z());
      f = f.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : f.normalize();
      Vec3d side = new Vec3d(-f.z, 0.0, f.x);
      double tilt = 0.45 + 0.06 * Math.sin(time * 0.8);
      Vec3d n = new Vec3d(0.0, Math.cos(tilt), 0.0)
         .add(side.multiply(Math.sin(tilt) * 0.9))
         .add(f.multiply(-Math.sin(tilt) * 0.7))
         .normalize();
      Vec3d[] uv = Shapes.basis(n);
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      Vec3d centre = new Vec3d(p.x, p.y + h * 0.5, p.z);
      Vec3d toCam = cam.subtract(centre);
      toCam = toCam.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : toCam.normalize();
      Vec3d light = new Vec3d(0.0, 0.8, 0.0).add(toCam.multiply(0.55)).subtract(side.multiply(0.3)).normalize();
      double big = (hw + 0.8F) * sz;
      double tube = 0.095F * sz;
      double spin = time * 0.9;
      float op = Math.min(1.0F, vis);
      int count = 2304;
      if (ringPos == null) {
         ringPos = new float[count * 3];
         ringNorm = new float[count * 3];
         ringCol = new int[count];
         ringOrder = new long[count];
      }

      for (int i = 0; i < 128; i++) {
         double th = i * Math.PI * 2.0 / 128.0;
         Vec3d dir = uv[0].multiply(Math.cos(th)).add(uv[1].multiply(Math.sin(th)));
         float arcs = 0.8F + 0.2F * (0.5F + 0.5F * (float)Math.cos(2.0 * (th - spin)));

         for (int k = 0; k < 18; k++) {
            double ph = k * Math.PI * 2.0 / 18.0;
            Vec3d nn = dir.multiply(Math.cos(ph)).add(n.multiply(Math.sin(ph)));
            double px = centre.x + dir.x * big + nn.x * tube - cam.x;
            double py = centre.y + dir.y * big + nn.y * tube - cam.y;
            double pz = centre.z + dir.z * big + nn.z * tube - cam.z;
            int v = i * 18 + k;
            ringPos[v * 3] = (float)px;
            ringPos[v * 3 + 1] = (float)py;
            ringPos[v * 3 + 2] = (float)pz;
            ringNorm[v * 3] = (float)nn.x;
            ringNorm[v * 3 + 1] = (float)nn.y;
            ringNorm[v * 3 + 2] = (float)nn.z;
            double len = Math.sqrt(px * px + py * py + pz * pz);
            Vec3d view = len < 1.0E-6 ? toCam : new Vec3d(-px / len, -py / len, -pz / len);
            double ndl = nn.dotProduct(light);
            double ndv = nn.dotProduct(view);
            float wrap = (float)Math.pow(0.5 + 0.5 * ndl, 1.3);
            double spec = Math.pow(Math.max(0.0, nn.dotProduct(light.add(view).normalize())), 30.0) * 0.6;
            double rim = Math.pow(1.0 - Math.abs(ndv), 3.0) * 0.18;
            int col = Colors.mixWhite(Colors.lerp(deep, paint, wrap * arcs), (float)Math.min(1.0, spec + rim));
            ringCol[v] = Colors.fade(col, op * 0.97F * (float)Math.max(0.0, Math.min(1.0, 0.25 + ndv * 5.0)));
         }
      }

      int qn = 0;

      for (int i = 0; i < 128; i++) {
         int i2 = (i + 1) % 128;

         for (int k = 0; k < 18; k++) {
            int a = i * 18 + k;
            int b = i2 * 18 + (k + 1) % 18;
            float cx = (ringPos[a * 3] + ringPos[b * 3]) * 0.5F;
            float cy = (ringPos[a * 3 + 1] + ringPos[b * 3 + 1]) * 0.5F;
            float cz = (ringPos[a * 3 + 2] + ringPos[b * 3 + 2]) * 0.5F;
            float facing = -(
               cx * (ringNorm[a * 3] + ringNorm[b * 3]) + cy * (ringNorm[a * 3 + 1] + ringNorm[b * 3 + 1]) + cz * (ringNorm[a * 3 + 2] + ringNorm[b * 3 + 2])
            );
            if (!(facing < 0.0F)) {
               ringOrder[qn++] = (long)Float.floatToIntBits(cx * cx + cy * cy + cz * cz) << 32 | i * 18 + k;
            }
         }
      }

      Arrays.sort(ringOrder, 0, qn);
      if (ringBatch == null) {
         ringBatch = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 131072);
      }

      VertexConsumer vc = ringBatch.begin();

      for (int q = qn - 1; q >= 0; q--) {
         int id = (int)ringOrder[q];
         int i = id / 18;
         int k = id % 18;
         int i2 = (i + 1) % 128;
         int k2 = (k + 1) % 18;
         ringVertex(vc, i * 18 + k);
         ringVertex(vc, i * 18 + k2);
         ringVertex(vc, i2 * 18 + k2);
         ringVertex(vc, i2 * 18 + k);
      }

      ringBatch.draw();
      ringGlow(centre, uv, big, tube, spin, cam, Colors.mixWhite(paint, 0.25F), op);
   }

   private static void ringVertex(VertexConsumer vc, int v) {
      vc.vertex(ringPos[v * 3], ringPos[v * 3 + 1], ringPos[v * 3 + 2]).color(ringCol[v]);
   }

   private static void ringGlow(Vec3d centre, Vec3d[] uv, double big, double tube, double spin, Vec3d cam, int color, float op) {
      if (ringGlowBatch == null) {
         ringGlowBatch = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 32768);
      }

      lightBand(ringGlowBatch, GLOW_ACROSS, centre, uv, big, tube * 3.6, spin, cam, color, color, 0.55F, 0.42F, 0.0F, op);
   }

   private void glowRing(Vec3d p, float h, float hw, float time, float sz, float vis) {
      int paint = this.mistColors()[0];
      Vector3f fw = WorldDraw.forward();
      Vec3d f = new Vec3d(fw.x(), 0.0, fw.z());
      f = f.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : f.normalize();
      Vec3d side = new Vec3d(-f.z, 0.0, f.x);
      double tilt = 0.45 + 0.06 * Math.sin(time * 0.8);
      Vec3d n = new Vec3d(0.0, Math.cos(tilt), 0.0)
         .add(side.multiply(Math.sin(tilt) * 0.9))
         .add(f.multiply(-Math.sin(tilt) * 0.7))
         .normalize();
      Vec3d[] uv = Shapes.basis(n);
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      Vec3d centre = new Vec3d(p.x, p.y + h * 0.5, p.z);
      if (lightBatch == null) {
         lightBatch = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 65536);
      }

      lightBand(
         lightBatch,
         LIGHT_ACROSS,
         centre,
         uv,
         (hw + 0.8F) * sz,
         0.58F * sz,
         time * 0.9,
         cam,
         paint,
         Colors.mixWhite(paint, 0.55F),
         0.8F,
         0.42F,
         0.13F,
         Math.min(1.0F, vis)
      );
   }

   private static void lightBand(
      WorldDraw.Batch batch,
      float[] across,
      Vec3d centre,
      Vec3d[] uv,
      double big,
      double gw,
      double spin,
      Vec3d cam,
      int glow,
      int core,
      float glowA,
      float glowW,
      float coreW,
      float op
   ) {
      VertexConsumer vc = batch.begin();
      int n = across.length;
      float[][] prev = null;
      int[] prevCol = null;
      Vec3d prevSide = null;

      for (int i = 0; i <= 128; i++) {
         double th = i * Math.PI * 2.0 / 128.0;
         Vec3d dir = uv[0].multiply(Math.cos(th)).add(uv[1].multiply(Math.sin(th)));
         Vec3d tan = uv[0].multiply(-Math.sin(th)).add(uv[1].multiply(Math.cos(th)));
         Vec3d c = centre.add(dir.multiply(big));
         Vec3d view = cam.subtract(c);
         Vec3d side = tan.crossProduct(view);
         double len = side.length();
         double vl = Math.max(1.0E-6, view.length());
         if (len < 0.05 * vl) {
            side = prevSide != null ? prevSide : dir;
         } else {
            side = side.multiply(1.0 / len);
         }

         if (prevSide != null && side.dotProduct(prevSide) < 0.0) {
            side = side.multiply(-1.0);
         }

         prevSide = side;
         float arcs = 0.5F + 0.5F * (float)Math.cos(2.0 * (th - spin));
         float[][] row = new float[n][];
         int[] col = new int[n];

         for (int j = 0; j < n; j++) {
            double off = across[j];
            double o = Math.abs(off);
            Vec3d q = c.add(side.multiply(off * gw));
            row[j] = new float[]{(float)(q.x - cam.x), (float)(q.y - cam.y), (float)(q.z - cam.z)};
            float ag = glowA * (float)Math.exp(-(o / glowW) * (o / glowW)) * (0.6F + 0.4F * arcs);
            float ac = coreW > 0.0F ? (float)Math.exp(-(o / coreW) * (o / coreW)) * (0.75F + 0.25F * arcs) : 0.0F;
            float a = 1.0F - (1.0F - ag) * (1.0F - ac);
            int tone = Colors.lerp(glow, core, a > 0.001F ? ac / a : 0.0F);
            col[j] = Colors.fade(tone, Math.min(1.0F, a * op));
         }

         if (prev != null) {
            for (int j = 0; j < n - 1; j++) {
               vc.vertex(prev[j][0], prev[j][1], prev[j][2]).color(prevCol[j]);
               vc.vertex(prev[j + 1][0], prev[j + 1][1], prev[j + 1][2]).color(prevCol[j + 1]);
               vc.vertex(row[j + 1][0], row[j + 1][1], row[j + 1][2]).color(col[j + 1]);
               vc.vertex(row[j][0], row[j][1], row[j][2]).color(col[j]);
            }
         }

         prev = row;
         prevCol = col;
      }

      batch.draw();
   }

   public static LivingEntity glowTarget() {
      return glowAmount > 0.01F && glowOnStage == Scene.preview() ? glowEntity : null;
   }

   public static float glowAmount() {
      return glowAmount;
   }

   public static float glowFlash() {
      return glowFlash;
   }

   public float[][] glowColors() {
      return new float[][]{floats(this.color.color(0.0F)), floats(this.color.color(0.45F))};
   }

   private static float[] floats(int c) {
      return new float[]{(c >> 16 & 0xFF) / 255.0F, (c >> 8 & 0xFF) / 255.0F, (c & 0xFF) / 255.0F};
   }

   private LivingEntity pick() {
      if (Stage.previewing()) {
         LivingEntity d = Stage.target();
         return d != null && d.isAlive() && this.allowed(d) ? d : null;
      }

      LivingEntity aimed = null;
      if (!this.trigger.is("hit")
         && mc.crosshairTarget instanceof EntityHitResult ehr
         && ehr.getEntity() instanceof LivingEntity l
         && l.isAlive()
         && this.allowed(l)) {
         aimed = l;
      }

      if (!this.trigger.is("look") && aimed == null) {
         LivingEntity hit = Combat.target(3500L, false);
         return hit != null && this.allowed(hit) ? hit : null;
      } else {
         return aimed;
      }
   }

   private boolean allowed(LivingEntity e) {
      return !this.onlyPlayers.on() || e instanceof PlayerEntity;
   }

   private int col(float t, float alpha) {
      return Colors.fade(this.color.color(t), alpha);
   }

   private void square(LivingEntity e, Vec3d p, float h, float vis) {
      if (e != this.popFor) {
         this.popFor = e;
         this.pop.snap(vis < 0.2F ? 1.45F : 1.2F);
      }

      float pv = this.pop.to(1.0F);
      float hv = this.hurt.to(e.hurtTime > 0 ? 1.0F : 0.0F);
      float rd = this.ready.to(this.attackReady.on() && Stage.attackProgress() >= 0.95F ? 1.0F : 0.0F);
      double cy = p.y + h * 0.5;
      float tm = (float)Frame.time();
      float breathe = 1.0F + 0.035F * (float)Math.sin(tm * 4.0);
      float s = (h * 0.5F + 0.12F) * this.size.f() * pv * breathe * (1.0F - 0.08F * hv);

      float roll = switch ((String)this.squareStyle.get()) {
         case "rotating" -> tm * 1.4F * this.speed.f();
         case "diamond" -> (float) (Math.PI / 4);
         default -> 0.0F;
      };
      int c1 = Colors.lerp(this.color.color(0.0F), -54723, hv * 0.85F);
      int c2 = Colors.lerp(this.color.color(0.45F), -54723, hv * 0.85F);
      c1 = Colors.lerp(c1, Colors.mixWhite(c1, 0.45F), rd * 0.6F);
      c2 = Colors.lerp(c2, Colors.mixWhite(c2, 0.45F), rd * 0.6F);
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      float x = (float)(p.x - cam.x);
      float y = (float)(cy - cam.y);
      float z = (float)(p.z - cam.z);
      if (squares == null) {
         squares = new WorldDraw.Batch(WorldPipelines.SQUARE_XRAY_LAYER, 1024);
      }

      VertexConsumer vc = squares.begin();
      squareQuad(vc, x, y, z, s, roll, Colors.fade(c2, vis), Colors.fade(c1, vis), Colors.fade(c2, vis), Colors.fade(c1, vis));
      if (rd > 0.02F) {
         float pulse = 0.5F + 0.5F * (float)Math.sin(tm * 6.0);
         int pc = Colors.fade(c1, 0.27450982F * rd * vis * pulse);
         squareQuad(vc, x, y, z, s * (1.08F + 0.04F * pulse), roll, pc, pc, pc, pc);
      }

      squares.draw();
      float glowA = (28.0F + 30.0F * rd) / 255.0F * vis;
      int glowC = c1;
      Shapes.frame((c, age, k, dt) -> c.sprite(Sprite.GLOW, p.x, cy, p.z, s * 1.15F * 1.6F, 0.0F, Colors.fade(glowC, glowA)));
   }

   private static void squareQuad(VertexConsumer vc, float x, float y, float z, float size, float rot, int bl, int tl, int tr, int br) {
      Vector3f right = WorldDraw.right();
      Vector3f up = WorldDraw.up();
      float c = (float)Math.cos(rot) * size;
      float s = (float)Math.sin(rot) * size;
      float rx = right.x * c + up.x * s;
      float ry = right.y * c + up.y * s;
      float rz = right.z * c + up.z * s;
      float ux = up.x * c - right.x * s;
      float uy = up.y * c - right.y * s;
      float uz = up.z * c - right.z * s;
      vc.vertex(x - rx - ux, y - ry - uy, z - rz - uz).texture(0.0F, 1.0F).color(bl);
      vc.vertex(x - rx + ux, y - ry + uy, z - rz + uz).texture(0.0F, 0.0F).color(tl);
      vc.vertex(x + rx + ux, y + ry + uy, z + rz + uz).texture(1.0F, 0.0F).color(tr);
      vc.vertex(x + rx - ux, y + ry - uy, z + rz - uz).texture(1.0F, 1.0F).color(br);
   }

   private void crystals(Vec3d p, float h, float hw, float time, float sz, float vis, boolean struck) {
      int n = this.crystalCount.i();
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      if (gems == null) {
         gems = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 8192);
      }

      VertexConsumer vc = gems.begin();
      double cy = p.y + h * 0.52;
      double orbit = (hw + 0.62) * sz * (1.0 - 0.3 * Easing.outCubic(this.flash));
      float bright = 1.0F + this.flash * 0.8F;
      double lx = cam.x - p.x;
      double ly = cam.y - cy + 1.2;
      double lz = cam.z - p.z;
      double ll = Math.max(1.0E-4, Math.sqrt(lx * lx + ly * ly + lz * lz));
      lx /= ll;
      ly /= ll;
      lz /= ll;
      double[][] tips = new double[n][7];

      for (int k = 0; k < n; k++) {
         double a = time * 1.15 + k * Math.PI * 2.0 / n;
         double bob = Math.sin(time * 1.4 + k * 1.9);
         double x = p.x + Math.cos(a) * orbit;
         double z = p.z + Math.sin(a) * orbit;
         double y = cy + bob * h * 0.24;
         float r = 0.095F * sz;
         float up = 0.27F * sz;
         float down = 0.2F * sz;
         double lean = 0.32 + 0.14 * Math.sin(time * 0.9 + k * 2.3);
         double ax = Math.cos(a) * lean;
         double ay = 1.0;
         double az = Math.sin(a) * lean;
         double al = Math.sqrt(ax * ax + ay * ay + az * az);
         ax /= al;
         ay /= al;
         az /= al;
         double ux = -Math.sin(a);
         double uy = 0.0;
         double uz = Math.cos(a);
         double vx = ay * uz - az * uy;
         double vy = az * ux - ax * uz;
         double vz = ax * uy - ay * ux;
         double spin = time * 2.1 + k * 1.3;
         double tx = x + ax * up;
         double ty = y + ay * up;
         double tz = z + az * up;
         double bx = x - ax * down;
         double by = y - ay * down;
         double bz = z - az * down;
         double[][] eq = new double[6][3];

         for (int i = 0; i < 6; i++) {
            double s = spin + i * Math.PI / 3.0;
            double c0 = Math.cos(s) * r;
            double s0 = Math.sin(s) * r;
            eq[i][0] = x + ux * c0 + vx * s0 + ax * up * 0.18;
            eq[i][1] = y + uy * c0 + vy * s0 + ay * up * 0.18;
            eq[i][2] = z + uz * c0 + vz * s0 + az * up * 0.18;
         }

         int base = this.color.color((float)k / n);

         for (int i = 0; i < 6; i++) {
            double[] e0 = eq[i];
            double[] e1 = eq[(i + 1) % 6];
            facet(vc, cam, tx, ty, tz, e0, e1, lx, ly, lz, base, vis, bright);
            facet(vc, cam, bx, by, bz, e1, e0, lx, ly, lz, base, vis, bright);
         }

         double[] tip = tips[k];
         tip[0] = x;
         tip[1] = y;
         tip[2] = z;
         tip[3] = tx;
         tip[4] = ty;
         tip[5] = tz;
         tip[6] = Math.pow(Math.max(0.0, Math.sin(time * 2.6 + k * 2.1)), 10.0);
         double[][] feq = eq;
         double fbx = bx;
         double fby = by;
         double fbz = bz;
         double ftx = tx;
         double fty = ty;
         double ftz = tz;
         int edge = Colors.fade(Colors.mixWhite(base, 0.75F), Math.min(1.0F, 0.9F * vis * bright));
         float ew = 0.0075F * sz;
         Shapes.frame((c, age, kk, dt) -> {
            for (int ix = 0; ix < 6; ix++) {
               double[] e0 = feq[ix];
               double[] e1 = feq[(ix + 1) % 6];
               c.ribbon(e0[0], e0[1], e0[2], e1[0], e1[1], e1[2], ew, ew, edge, edge);
               if (ix % 2 == 0) {
                  c.ribbon(ftx, fty, ftz, e0[0], e0[1], e0[2], ew * 0.3F, ew, edge, edge);
                  c.ribbon(fbx, fby, fbz, e0[0], e0[1], e0[2], ew * 0.3F, ew, edge, edge);
               }
            }
         });
      }

      gems.draw();
      float fsz = sz;
      float fvis = vis;
      float fbright = bright;
      double fcy = cy;
      double forbit = orbit;
      Shapes.frame((c, age, kk, dt) -> {
         for (int kx = 0; kx < n; kx++) {
            double[] txx = tips[kx];
            int basex = this.color.color((float)kx / n);
            c.sprite(Sprite.GLOW, txx[0], txx[1], txx[2], 0.5F * fsz, 0.0F, Colors.fade(basex, Math.min(1.0F, 0.38F * fvis * fbright)));
            float glint = (float)txx[6];
            if (glint > 0.02F) {
               c.sprite(Sprite.STAR, txx[3], txx[4], txx[5], (0.1F + 0.16F * glint) * fsz, time, Colors.fade(-1, Math.min(1.0F, glint * fvis)));
            }
         }

         int ring = this.col(0.5F, 0.2F * fvis);
         int segs = 40;
         double px = p.x + forbit;
         double pz = p.z;

         for (int ix = 1; ix <= segs; ix++) {
            double a = ix * Math.PI * 2.0 / segs;
            double x = p.x + Math.cos(a) * forbit;
            double z = p.z + Math.sin(a) * forbit;
            c.ribbon(px, fcy, pz, x, fcy, z, 0.012F * fsz, 0.012F * fsz, ring, ring);
            px = x;
            pz = z;
         }

         c.sprite(Sprite.GLOW, p.x, fcy, p.z, (float)(forbit * 2.4), 0.0F, this.col(0.3F, fvis * (0.08F + 0.12F * this.flash)));
      });
      if (struck) {
         Random r = Fx.random();

         for (int k = 0; k < n; k++) {
            double[] t = tips[k];

            for (int i = 0; i < 3; i++) {
               Fx.spawn()
                  .at(t[0], t[1], t[2])
                  .vel((r.nextFloat() - 0.5F) * 1.6F, 0.4F + r.nextFloat() * 0.9F, (r.nextFloat() - 0.5F) * 1.6F)
                  .sprite(Sprite.DIAMOND)
                  .size(0.07F * sz * (0.6F + r.nextFloat() * 0.8F), 0.0F)
                  .life(0.45F + r.nextFloat() * 0.35F)
                  .color(Colors.mixWhite(this.color.color((float)k / n), 0.5F))
                  .fade(0.02F, 0.6F)
                  .gravity(3.5F)
                  .spin(r.nextFloat() * 6.0F, 8.0F);
            }
         }
      }
   }

   private static void facet(
      VertexConsumer vc, Vec3d cam, double ax, double ay, double az, double[] b, double[] c, double lx, double ly, double lz, int base, float vis, float bright
   ) {
      double e1x = b[0] - ax;
      double e1y = b[1] - ay;
      double e1z = b[2] - az;
      double e2x = c[0] - ax;
      double e2y = c[1] - ay;
      double e2z = c[2] - az;
      double nx = e1y * e2z - e1z * e2y;
      double ny = e1z * e2x - e1x * e2z;
      double nz = e1x * e2y - e1y * e2x;
      double nl = Math.max(1.0E-9, Math.sqrt(nx * nx + ny * ny + nz * nz));
      float d = (float)Math.abs((nx * lx + ny * ly + nz * lz) / nl);
      float lit = d * d;
      float spec = (float)Math.pow(d, 9.0);
      int rgb = Colors.lerp(Colors.brightness(base, 0.55F), Colors.mixWhite(base, 0.35F), lit);
      rgb = Colors.mixWhite(rgb, Math.min(1.0F, spec * 0.9F * bright));
      int color = Colors.withAlpha(rgb, Math.min(1.0F, (0.42F + 0.4F * lit + 0.18F * spec) * vis));
      float x0 = (float)(ax - cam.x);
      float y0 = (float)(ay - cam.y);
      float z0 = (float)(az - cam.z);
      float x1 = (float)(b[0] - cam.x);
      float y1 = (float)(b[1] - cam.y);
      float z1 = (float)(b[2] - cam.z);
      float x2 = (float)(c[0] - cam.x);
      float y2 = (float)(c[1] - cam.y);
      float z2 = (float)(c[2] - cam.z);
      vc.vertex(x0, y0, z0).color(color);
      vc.vertex(x1, y1, z1).color(color);
      vc.vertex(x2, y2, z2).color(color);
      vc.vertex(x2, y2, z2).color(color);
   }

   private void glow(LivingEntity e, Vec3d p, float h, float hw, float time, float sz, float vis, boolean struck) {
      glowEntity = e;
      glowAmount = vis;
      glowFlash = this.flash;
      float dt = Scene.paused() ? 0.0F : Frame.delta();
      this.moteBudget += dt * 9.0F * vis;
      Random r = Fx.random();

      while (this.moteBudget >= 1.0F) {
         this.moteBudget--;
         double a = r.nextDouble() * Math.PI * 2.0;
         double rr = hw + 0.05 + r.nextDouble() * 0.2;
         Fx.spawn()
            .at(p.x + Math.cos(a) * rr, p.y + r.nextDouble() * h, p.z + Math.sin(a) * rr)
            .vel((r.nextFloat() - 0.5F) * 0.08F, 0.35F + r.nextFloat() * 0.4F, (r.nextFloat() - 0.5F) * 0.08F)
            .sprite(Sprite.GLOW)
            .size(0.045F * sz * (0.6F + r.nextFloat()), 0.0F)
            .life(0.7F + r.nextFloat() * 0.6F)
            .color(Colors.fade(Colors.mixWhite(this.color.color(r.nextFloat()), 0.35F), vis))
            .fade(0.15F, 0.6F)
            .drag(0.6F);
      }

      if (struck) {
         Shapes.add(
            new Shapes.Ring(
               new Vec3d(p.x, p.y + 0.05, p.z),
               new Vec3d(0.0, 1.0, 0.0),
               hw + 0.2F,
               hw + 1.5F * sz,
               0.07F * sz,
               0.45F,
               Colors.mixWhite(this.color.color(0.0F), 0.3F)
            )
         );
      }

      Shapes.frame(
         (c, age, kk, d) -> c.sprite(
            Sprite.GLOW, p.x, p.y + h * 0.5, p.z, (h + hw) * 1.25F * sz, 0.0F, this.col(0.2F, vis * (0.1F + 0.14F * this.flash))
         )
      );
   }

   private void atom(Vec3d p, float h, float hw, float time, float sz, float vis) {
      double cy = p.y + h * 0.5;
      double R = (Math.max(hw, h * 0.5F) + 0.28) * sz * (1.0 + 0.16 * this.flash);
      float bright = 1.0F + this.flash * 0.7F;
      Shapes.frame((c, age, kk, dt) -> {
         for (int k = 0; k < 3; k++) {
            double yaw = time * 0.35 + k * Math.PI * 2.0 / 3.0;
            double tip = Math.toRadians(62.0);
            double nx = Math.sin(tip) * Math.cos(yaw);
            double ny = Math.cos(tip);
            double nz = Math.sin(tip) * Math.sin(yaw);
            Vec3d[] b = Shapes.basis(new Vec3d(nx, ny, nz));
            Vec3d u = b[0];
            Vec3d v = b[1];
            double head = time * (2.6 + 0.35 * k) + k * 2.1;
            int segs = 56;
            double px = 0.0;
            double py = 0.0;
            double pz = 0.0;

            for (int i = 0; i <= segs; i++) {
               double a = i * Math.PI * 2.0 / segs;
               double ca = Math.cos(a) * R;
               double sa = Math.sin(a) * R;
               double x = p.x + u.x * ca + v.x * sa;
               double y = cy + u.y * ca + v.y * sa;
               double z = p.z + u.z * ca + v.z * sa;
               if (i > 0) {
                  double behind = (head - a) / (Math.PI * 2) % 1.0;
                  if (behind < 0.0) {
                     behind++;
                  }

                  float tail = (float)Math.pow(1.0 - behind, 5.0);
                  float al = Math.min(1.0F, (0.22F + 0.78F * tail) * vis * bright);
                  int cl = Colors.mixWhite(this.col(k / 3.0F + (float)behind * 0.3F, al), 0.15F + 0.6F * tail);
                  float w = (0.011F + 0.02F * tail) * sz;
                  c.ribbon(px, py, pz, x, y, z, w * 3.2F, w * 3.2F, Colors.fade(cl, 0.22F), Colors.fade(cl, 0.22F));
                  c.ribbon(px, py, pz, x, y, z, w, w, cl, cl);
               }

               px = x;
               py = y;
               pz = z;
            }

            double ch = Math.cos(head) * R;
            double sh = Math.sin(head) * R;
            double ex = p.x + u.x * ch + v.x * sh;
            double ey = cy + u.y * ch + v.y * sh;
            double ez = p.z + u.z * ch + v.z * sh;
            int hc = this.col(k / 3.0F, Math.min(1.0F, vis * bright));
            c.sprite(Sprite.GLOW, ex, ey, ez, 0.3F * sz, 0.0F, Colors.fade(hc, 0.7F));
            c.sprite(Sprite.CORE, ex, ey, ez, 0.085F * sz, 0.0F, Colors.mixWhite(hc, 0.75F));
         }

         c.sprite(Sprite.GLOW, p.x, cy, p.z, (float)R * 1.5F, 0.0F, this.col(0.4F, vis * (0.07F + 0.1F * this.flash)));
      });
   }

   private void beacon(Vec3d p, float h, float hw, float time, float sz, float vis, float pv, boolean struck) {
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      if (light == null) {
         light = new WorldDraw.Batch(WorldPipelines.COLOR_ADD_LAYER, 8192);
      }

      VertexConsumer vc = light.begin();
      float x = (float)(p.x - cam.x);
      float y = (float)(p.y - cam.y);
      float z = (float)(p.z - cam.z);
      float top = (h + 1.6F) * (0.4F + 0.6F * Math.min(1.0F, vis * 1.5F));
      float r0 = (hw + 0.16F) * sz * pv;
      float r1 = (hw + 0.42F) * sz * pv;
      float k = 1.0F + this.flash * 0.9F;
      WorldDraw.ringBand(vc, x, y, z, r0, 0.02F, top, 28, this.col(0.0F, Math.min(1.0F, 0.34F * vis * k)), this.col(0.3F, 0.0F));
      WorldDraw.ringBand(vc, x, y, z, r1, 0.02F, top * 0.72F, 28, this.col(0.5F, Math.min(1.0F, 0.16F * vis * k)), this.col(0.8F, 0.0F));
      light.draw();
      float dt = Scene.paused() ? 0.0F : Frame.delta();
      this.moteBudget += dt * 14.0F * vis;
      Random r = Fx.random();

      while (this.moteBudget >= 1.0F) {
         this.moteBudget--;
         double a = r.nextDouble() * Math.PI * 2.0;
         double rr = r0 + r.nextDouble() * (r1 - r0);
         Fx.spawn()
            .at(p.x + Math.cos(a) * rr, p.y + 0.05, p.z + Math.sin(a) * rr)
            .vel(0.0, 1.1F + r.nextFloat() * 1.3F, 0.0)
            .sprite(Sprite.GLOW)
            .size(0.04F * sz * (0.6F + r.nextFloat()), 0.0F)
            .life(0.8F + r.nextFloat() * 0.7F)
            .color(Colors.fade(Colors.mixWhite(this.color.color(r.nextFloat()), 0.4F), vis))
            .fade(0.1F, 0.7F)
            .drag(0.25F);
      }

      if (struck) {
         Shapes.add(
            new Shapes.Ring(
               new Vec3d(p.x, p.y + 0.05, p.z),
               new Vec3d(0.0, 1.0, 0.0),
               r1,
               r1 + 1.4F * sz,
               0.08F * sz,
               0.5F,
               Colors.mixWhite(this.color.color(0.0F), 0.3F)
            )
         );
      }

      float fr1 = r1;
      float fk = k;
      Shapes.frame(
         (c, age, kk, d) -> {
            double gy = p.y + 0.05;
            int main = Colors.mixWhite(this.col(0.0F, Math.min(1.0F, vis * fk)), 0.25F);
            int soft = this.col(0.5F, Math.min(1.0F, 0.6F * vis * fk));
            circle(c, p, gy, fr1, 0.022F * sz, main);
            circle(c, p, gy, fr1 * 1.32, 0.009F * sz, soft);

            for (int i = 0; i < 16; i++) {
               double a = time * 0.9 + i * Math.PI / 8.0;
               double ra = fr1 * 1.36;
               double rb = fr1 * (i % 4 == 0 ? 1.62 : 1.47);
               c.ribbon(
                  p.x + Math.cos(a) * ra,
                  gy,
                  p.z + Math.sin(a) * ra,
                  p.x + Math.cos(a) * rb,
                  gy,
                  p.z + Math.sin(a) * rb,
                  0.012F * sz,
                  0.012F * sz,
                  soft,
                  soft
               );
            }

            for (int i = 0; i < 4; i++) {
               double a = -time * 1.4 + i * Math.PI / 2.0;
               double rt = fr1 * (1.05 + 0.05 * Math.sin(time * 4.0));
               double rb = fr1 * 1.26;
               double w = 0.12;
               double tx = p.x + Math.cos(a) * rt;
               double tz = p.z + Math.sin(a) * rt;
               c.ribbon(tx, gy, tz, p.x + Math.cos(a - w) * rb, gy, p.z + Math.sin(a - w) * rb, 0.02F * sz, 0.012F * sz, main, main);
               c.ribbon(tx, gy, tz, p.x + Math.cos(a + w) * rb, gy, p.z + Math.sin(a + w) * rb, 0.02F * sz, 0.012F * sz, main, main);
            }

            c.sprite(Sprite.GLOW, p.x, p.y + 0.1, p.z, fr1 * 3.2F, 0.0F, this.col(0.2F, vis * (0.14F + 0.12F * this.flash)));
         }
      );
   }

   private static void circle(Shapes.Ctx c, Vec3d p, double y, double r, float w, int color) {
      int n = Math.max(28, (int)(r * 26.0));
      double px = p.x + r;
      double pz = p.z;

      for (int i = 1; i <= n; i++) {
         double a = i * Math.PI * 2.0 / n;
         double x = p.x + Math.cos(a) * r;
         double z = p.z + Math.sin(a) * r;
         c.ribbon(px, y, pz, x, y, z, w * 3.0F, w * 3.0F, Colors.fade(color, 0.2F), Colors.fade(color, 0.2F));
         c.ribbon(px, y, pz, x, y, z, w, w, color, color);
         px = x;
         pz = z;
      }
   }

   private void brackets(Vec3d p, float h, float hw, float time, float sz, float vis, float pv) {
      float grow = 0.1F * sz + (pv - 1.0F) * 0.9F + 0.03F * (float)Math.sin(time * 3.2) - 0.07F * this.flash;
      double x0 = p.x - hw - grow;
      double x1 = p.x + hw + grow;
      double y0 = p.y - grow * 0.5;
      double y1 = p.y + h + grow;
      double z0 = p.z - hw - grow;
      double z1 = p.z + hw + grow;
      float bright = 1.0F + this.flash * 0.8F;
      Shapes.frame((c, age, kk, dt) -> {
         int cl = Colors.mixWhite(this.col(0.0F, Math.min(1.0F, vis * bright)), 0.35F + 0.4F * this.flash);
         int glowC = this.col(0.0F, Math.min(1.0F, 0.25F * vis * bright));
         float w = 0.02F * sz;
         double lx = (x1 - x0) * 0.28;
         double ly = (y1 - y0) * 0.2;
         double lz = (z1 - z0) * 0.28;

         for (int i = 0; i < 8; i++) {
            double cx = (i & 1) == 0 ? x0 : x1;
            double cyy = (i & 2) == 0 ? y0 : y1;
            double cz = (i & 4) == 0 ? z0 : z1;
            double dx = (i & 1) == 0 ? lx : -lx;
            double dy = (i & 2) == 0 ? ly : -ly;
            double dz = (i & 4) == 0 ? lz : -lz;
            arm(c, cx, cyy, cz, cx + dx, cyy, cz, w, cl, glowC);
            arm(c, cx, cyy, cz, cx, cyy + dy, cz, w, cl, glowC);
            arm(c, cx, cyy, cz, cx, cyy, cz + dz, w, cl, glowC);
            c.sprite(Sprite.GLOW, cx, cyy, cz, 0.12F * sz, 0.0F, this.col(i / 8.0F, Math.min(1.0F, 0.6F * vis * bright)));
         }

         double sy = y0 + (y1 - y0) * (0.5 + 0.5 * Math.sin(time * 1.9));
         int scan = this.col(0.5F, Math.min(1.0F, 0.75F * vis));
         int scanSoft = this.col(0.5F, 0.18F * vis);
         double[][] loop = new double[][]{{x0, z0}, {x1, z0}, {x1, z1}, {x0, z1}, {x0, z0}};

         for (int i = 0; i < 4; i++) {
            c.ribbon(loop[i][0], sy, loop[i][1], loop[i + 1][0], sy, loop[i + 1][1], 0.05F * sz, 0.05F * sz, scanSoft, scanSoft);
            c.ribbon(loop[i][0], sy, loop[i][1], loop[i + 1][0], sy, loop[i + 1][1], 0.009F * sz, 0.009F * sz, scan, scan);
         }

         c.sprite(Sprite.GLOW, p.x, p.y + h * 0.5, p.z, (h + hw) * 1.1F, 0.0F, this.col(0.3F, vis * (0.06F + 0.1F * this.flash)));
      });
   }

   private static void arm(Shapes.Ctx c, double x0, double y0, double z0, double x1, double y1, double z1, float w, int color, int glow) {
      c.ribbon(x0, y0, z0, x1, y1, z1, w * 3.0F, w * 2.0F, glow, Colors.fade(glow, 0.0F));
      c.ribbon(x0, y0, z0, x1, y1, z1, w, w * 0.5F, color, Colors.fade(color, 0.25F));
   }

   private void ghosts(Vec3d p, float h, float hw, float time, float sz, float vis) {
      double cy = p.y + h * 0.5;
      double r = (hw + 0.42) * sz * (1.0 + 0.25 * this.flash);
      float bright = 1.0F + 0.9F * this.flash;
      int chain = 26;
      Shapes.frame((c, age, kk, dt) -> {
         for (int g = 0; g < 3; g++) {
            double dir = g == 1 ? -1.0 : 1.0;

            for (int j = chain - 1; j >= 0; j--) {
               double t = time - j * 0.03;
               double ang = dir * t * 2.3 + g * Math.PI * 2.0 / 3.0;
               double y = cy + h * 0.36 * Math.sin(t * 1.6 + g * 2.1);
               double rr = r * (1.0 + 0.1 * Math.sin(t * 2.7 + g));
               double x = p.x + Math.cos(ang) * rr;
               double z = p.z + Math.sin(ang) * rr;
               float f = 1.0F - (float)j / chain;
               float al = Math.min(1.0F, vis * bright * (float)Math.pow(f, 1.4));
               int cl = this.col(g / 3.0F + (1.0F - f) * 0.3F, al);
               float s = (0.06F + 0.26F * f) * sz;
               c.sprite(Sprite.GLOW, x, y, z, s * 2.2F, 0.0F, Colors.fade(cl, 0.45F));
               c.sprite(Sprite.GLOW, x, y, z, s, 0.0F, Colors.mixWhite(cl, 0.3F * f));
               if (j == 0) {
                  c.sprite(Sprite.CORE, x, y, z, 0.11F * sz, 0.0F, Colors.mixWhite(cl, 0.8F));
               }
            }
         }
      });
   }

   private void jello(Vec3d p, float h, float hw, float time, float sz, float vis) {
      double k = 0.5 - 0.5 * Math.cos(time * 1.7);
      double vel = Math.sin(time * 1.7);
      double y = p.y + 0.05 + (h - 0.05) * k;
      double r = (hw + 0.2) * sz * (1.0 + 0.15 * this.flash);
      float bright = 1.0F + 0.9F * this.flash;
      float o = Math.min(1.0F, vis);
      float trail = (float)((0.18 + 0.3 * Math.abs(vel)) * h);
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      if (circleBand == null) {
         circleBand = new WorldDraw.Batch(WorldPipelines.COLOR_ADD_LAYER, 8192);
      }

      VertexConsumer vc = circleBand.begin();
      float dir = vel >= 0.0 ? -1.0F : 1.0F;
      WorldDraw.ringBand(
         vc,
         (float)(p.x - cam.x),
         (float)(y - cam.y),
         (float)(p.z - cam.z),
         (float)r,
         0.0F,
         dir * trail,
         56,
         this.col(0.0F, Math.min(1.0F, 0.5F * o * bright)),
         this.col(0.5F, 0.0F)
      );
      circleBand.draw();
      Shapes.frame((c, age, kk, dt) -> {
         int main = Colors.mixWhite(this.col(0.0F, Math.min(1.0F, o * bright)), 0.3F);
         int soft = this.col(0.2F, Math.min(1.0F, 0.3F * o * bright));
         int segs = 56;
         double px = p.x + r;
         double pz = p.z;

         for (int i = 1; i <= segs; i++) {
            double a = i * Math.PI * 2.0 / segs;
            double x = p.x + Math.cos(a) * r;
            double z = p.z + Math.sin(a) * r;
            c.ribbon(px, y, pz, x, y, z, 0.07F * sz, 0.07F * sz, soft, soft);
            c.ribbon(px, y, pz, x, y, z, 0.017F * sz, 0.017F * sz, main, main);
            px = x;
            pz = z;
         }

         for (int g = 0; g < 2; g++) {
            double a = time * 2.5 + g * Math.PI;
            double x = p.x + Math.cos(a) * r;
            double z = p.z + Math.sin(a) * r;
            c.sprite(Sprite.GLOW, x, y, z, 0.3F * sz, 0.0F, Colors.fade(main, 0.7F));
            c.sprite(Sprite.CORE, x, y, z, 0.09F * sz, 0.0F, Colors.mixWhite(main, 0.8F));
         }
      });
   }

   private static void edge(Shapes.Ctx c, double x0, double y0, double z0, double x1, double y1, double z1, float w, int color) {
      int glow = Colors.fade(color, 0.22F);
      int core = Colors.mixWhite(color, 0.25F);
      c.ribbon(x0, y0, z0, x1, y1, z1, w * 3.4F, w * 3.4F, glow, glow);
      c.ribbon(x0, y0, z0, x1, y1, z1, w, w, core, core);
   }

   private void reticle(LivingEntity e, Vec3d p, float h, float hw, float time, float sz, float vis, float pv) {
      float hv = this.hurt.to(e.hurtTime > 0 ? 1.0F : 0.0F);
      float rd = this.ready.to(this.attackReady.on() && Stage.attackProgress() >= 0.95F ? 1.0F : 0.0F);
      WorldDraw.beginFrame();
      Vector3f right = WorldDraw.right();
      Vector3f up = WorldDraw.up();
      double rx = right.x();
      double ry = right.y();
      double rz = right.z();
      double ux = up.x();
      double uy = up.y();
      double uz = up.z();
      Vec3d cam = WorldDraw.camera();
      Vec3d centre = new Vec3d(p.x, p.y + h * 0.5, p.z);
      Vec3d toCam = cam.subtract(centre);
      double dist = toCam.length();
      toCam = dist < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : toCam.multiply(1.0 / dist);
      Vec3d o = centre.add(toCam.multiply(Math.min(hw + 0.15, dist * 0.5)));
      double R = (h * 0.5 + 0.12) * sz * pv * (1.0 - 0.06 * hv);
      int c1 = Colors.lerp(this.color.color(0.0F), -54723, hv * 0.85F);
      int c2 = Colors.lerp(this.color.color(0.5F), -54723, hv * 0.85F);
      float a = Math.min(1.0F, vis);
      float rot = time * 0.6F;
      Shapes.frame(
         (c, age, kk, dt) -> {
            BiFunction<Double, Double, double[]> at = (u, v) -> new double[]{
               o.x + rx * u + ux * v, o.y + ry * u + uy * v, o.z + rz * u + uz * v
            };

            for (int q = 0; q < 4; q++) {
               double a0 = rot + q * Math.PI / 2.0 + 0.24;
               double a1 = rot + (q + 1) * Math.PI / 2.0 - 0.24;
               int segs = 10;
               double[] prev = null;

               for (int i = 0; i <= segs; i++) {
                  double t = a0 + (a1 - a0) * i / segs;
                  double[] pt = (double[])at.apply(Math.cos(t) * R, Math.sin(t) * R);
                  if (prev != null) {
                     edge(c, prev[0], prev[1], prev[2], pt[0], pt[1], pt[2], 0.02F * sz, Colors.fade(Colors.lerp(c1, c2, (float)i / segs), a));
                  }

                  prev = pt;
               }
            }

            float pulse = 0.5F + 0.5F * (float)Math.sin(time * 6.0);
            int inner = Colors.fade(Colors.mixWhite(c2, 0.2F * rd), a * (0.28F + 0.6F * rd * (0.6F + 0.4F * pulse)));
            double ri = R * (0.62 + 0.03 * rd * pulse);
            double[] prev = null;

            for (int i = 0; i <= 48; i++) {
               double t = i * Math.PI * 2.0 / 48.0;
               double[] pt = (double[])at.apply(Math.cos(t) * ri, Math.sin(t) * ri);
               if (prev != null) {
                  c.ribbon(prev[0], prev[1], prev[2], pt[0], pt[1], pt[2], 0.007F * sz, 0.007F * sz, inner, inner);
               }

               prev = pt;
            }

            double press = R * (1.24 + 0.05 * Math.sin(time * 4.0));

            for (int q = 0; q < 4; q++) {
               double t = -rot * 0.5 + q * Math.PI / 2.0 + (Math.PI / 4);
               double cx = Math.cos(t);
               double cy = Math.sin(t);
               double sx = -cy;
               double sy = cx;
               double[] tip = (double[])at.apply(cx * press, cy * press);
               double back = press + R * 0.13;
               double wing = R * 0.075;
               double[] l = (double[])at.apply(cx * back + sx * wing, cy * back + sy * wing);
               double[] rr = (double[])at.apply(cx * back - sx * wing, cy * back - sy * wing);
               int pc = Colors.fade(c1, a);
               edge(c, l[0], l[1], l[2], tip[0], tip[1], tip[2], 0.016F * sz, pc);
               edge(c, tip[0], tip[1], tip[2], rr[0], rr[1], rr[2], 0.016F * sz, pc);
            }

            double d = R * 0.08;
            double[] n = (double[])at.apply(0.0, d);
            double[] e2 = (double[])at.apply(d, 0.0);
            double[] s = (double[])at.apply(0.0, -d);
            double[] w = (double[])at.apply(-d, 0.0);
            int dc = Colors.fade(Colors.mixWhite(c1, 0.3F), a);
            edge(c, n[0], n[1], n[2], e2[0], e2[1], e2[2], 0.01F * sz, dc);
            edge(c, e2[0], e2[1], e2[2], s[0], s[1], s[2], 0.01F * sz, dc);
            edge(c, s[0], s[1], s[2], w[0], w[1], w[2], 0.01F * sz, dc);
            edge(c, w[0], w[1], w[2], n[0], n[1], n[2], 0.01F * sz, dc);
            c.sprite(Sprite.GLOW, o.x, o.y, o.z, (float)R * 2.2F, 0.0F, Colors.fade(c1, a * (0.06F + 0.08F * rd + 0.1F * hv)));
         }
      );
   }

   private void glowRings(Vec3d p, float h, float hw, float time, float sz, float vis) {
      int paintA = this.mistColors()[0];
      int paintB = this.color.followsTheme()
         ? Colors.lerp(-4944641, -34090, 0.75F * this.flash)
         : Colors.lerp(this.color.color(0.5F), -34090, 0.75F * this.flash);
      Vector3f fw = WorldDraw.forward();
      Vec3d f = new Vec3d(fw.x(), 0.0, fw.z());
      f = f.lengthSquared() < 1.0E-6 ? new Vec3d(0.0, 0.0, 1.0) : f.normalize();
      Vec3d side = new Vec3d(-f.z, 0.0, f.x);
      WorldDraw.beginFrame();
      Vec3d cam = WorldDraw.camera();
      Vec3d centre = new Vec3d(p.x, p.y + h * 0.5, p.z);
      if (lightBatch == null) {
         lightBatch = new WorldDraw.Batch(WorldPipelines.COLOR_ALPHA_LAYER, 65536);
      }

      for (int k = 0; k < 2; k++) {
         double s = k == 0 ? 1.0 : -1.0;
         double tilt = 0.55 + 0.06 * Math.sin(time * 0.8 + k * 1.7);
         Vec3d n = new Vec3d(0.0, Math.cos(tilt), 0.0)
            .add(side.multiply(s * Math.sin(tilt) * 0.95))
            .add(f.multiply(-Math.sin(tilt) * 0.45))
            .normalize();
         Vec3d[] uv = Shapes.basis(n);
         int paint = k == 0 ? paintA : paintB;
         lightBand(
            lightBatch,
            LIGHT_ACROSS,
            centre,
            uv,
            (hw + 0.8F - 0.08F * k) * sz,
            0.5F * sz,
            s * time * 0.9 + k,
            cam,
            paint,
            Colors.mixWhite(paint, 0.55F),
            0.8F,
            0.42F,
            0.13F,
            Math.min(1.0F, vis)
         );
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Saved {
      Anim show;
      Anim pop;
      Anim hurt;
      Anim ready;
      float flash;
      float moteBudget;
      boolean wasHurt;
      LivingEntity popFor;
      LivingEntity last;
   }
}
