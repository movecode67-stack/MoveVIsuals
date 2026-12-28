package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.module.Category;
import com.poppo.wifiVisuals.client.core.module.Module;
import com.poppo.wifiVisuals.client.core.setting.BoolSetting;
import com.poppo.wifiVisuals.client.core.setting.ColorSetting;
import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import com.poppo.wifiVisuals.client.core.setting.NumberSetting;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.emotes.Emotes;
import com.poppo.wifiVisuals.client.gui.preview.stage.Play;
import com.poppo.wifiVisuals.client.gui.preview.stage.Plays;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Scene;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
public class Halo extends Module {
   public final ModeSetting style = this.add(
      new ModeSetting(
            "style",
            "halo_sun",
            "halo_sun",
            "halo_twin",
            "halo_eclipse",
            "halo_orbits",
            "halo_crown",
            "halo_starlight",
            "halo_runic",
            "halo_clockwork",
            "crown3d"
         )
         .section("wifi.section.content")
   );
   public final ColorSetting color = this.add(new ColorSetting("color", -5720));
   public final NumberSetting radius = this.add(new NumberSetting("radius", 0.32, 0.15, 0.7, 0.01));
   public final NumberSetting glow = this.add(new NumberSetting("glow", 1.0, 0.0, 2.0, 0.05));
   public final BoolSetting firstPerson = this.add(new BoolSetting("first_person", false));
   public final BoolSetting others = this.add(new BoolSetting("others", false).section("wifi.section.targets"));
   private static final double TAU = Math.PI * 2;
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   private static WorldDraw.Batch ring;
   private static WorldDraw.Batch flares;

   public Halo() {
      super("halo", Category.ENTITY, "halo");
   }

   @Override
   public String suffix() {
      return this.style.modeName(this.style.get());
   }

   @Override
   public Play preview() {
      return Plays.pose(this);
   }

   @Override
   public void renderWorld(float tickDelta) {
      PlayerEntity me = Stage.self();
      if (me != null && mc.world != null) {
         WorldDraw.beginFrame();
         Vec3d camera = WorldDraw.camera();
         if (ring == null) {
            ring = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 16384);
            flares = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 8192);
         }

         VertexConsumer lines = ring.begin();
         VertexConsumer lights = flares.begin();
         double time = Scene.now();

         for (Entity entity : Stage.entities()) {
            if (entity instanceof PlayerEntity player && !player.isInvisible() && !player.isSpectator() && player.isAlive() && !Emotes.doing(player)) {
               boolean self = player == me;
               if (self ? !Stage.firstPerson() || this.firstPerson.on() : this.others.on() && !(player.squaredDistanceTo(me) > 2304.0)) {
                  double phase = time + (player.getId() & 15) * 0.37;
                  Vec3d center = player.getLerpedPos(tickDelta)
                     .subtract(camera)
                     .add(0.0, player.getHeight() + 0.27 + 0.04 * Math.sin(phase * 2.0), 0.0);
                  float fade = self && Stage.firstPerson() ? (float)Math.max(0.0, Math.min(1.0, (center.length() - 0.3) / 0.65)) : 1.0F;
                  if (fade > 0.02F) {
                     this.drawHalo(lines, lights, center, phase, fade);
                  }
               }
            }
         }

         ring.draw();
         flares.draw();
      }
   }

   private void drawHalo(VertexConsumer out, VertexConsumer lights, Vec3d center, double time, float fade) {
      float r = this.radius.f();
      float bloom = this.glow.f();
      int c = Colors.fade(this.color.color(), fade);
      int bright = Colors.mixWhite(c, 0.55F);
      double rot = time * 0.75 % (Math.PI * 2);
      Vec3d u = new Vec3d(Math.cos(rot), 0.0, Math.sin(rot));
      Vec3d v = new Vec3d(-Math.sin(rot), 0.0, Math.cos(rot));
      int mode = this.style.index();
      switch (mode) {
         case 0:
            arc(out, center, u, v, r, 0.0, Math.PI * 2, 48, 0.029F, c, bright);
            arc(out, center.add(0.0, -0.018, 0.0), u, v, r * 0.9F, 0.0, Math.PI * 2, 40, 0.008F, Colors.fade(c, 0.55F), c);
            break;
         case 1:
            arc(out, center.add(0.0, -0.052, 0.0), u, v, r * 1.06F, 0.0, Math.PI * 2, 40, 0.024F, c, bright);
            arc(out, center.add(0.0, 0.062, 0.0), u, v, r * 0.78F, Math.PI, Math.PI * 2, 36, 0.016F, bright, c);
            points(out, lights, center.add(0.0, 0.062, 0.0), u, v, r * 0.78F, 4, r * 0.17F, bright, bloom);
            break;
         case 2:
            Vec3d tilt = v.multiply(0.92).add(UP.multiply(0.39));
            arc(out, center, u, tilt, r, 0.0, Math.PI * 2, 44, 0.016F, Colors.fade(c, 0.43F), c);
            arc(out, center, u, tilt, r * 1.02F, -1.16, 2.32, 22, 0.033F, c, bright);
            sparkle(lights, point(center, u, tilt, r, 0.0), r * 0.25F, bright, bloom);
            break;
         case 3:
            for (int sign = -1; sign <= 1; sign += 2) {
               Vec3d tiltx = v.multiply(0.88).add(UP.multiply(sign * 0.48));
               arc(out, center, u, tiltx, r * 1.04F, sign * 0.7, Math.PI * 2, 40, 0.018F, c, bright);
               points(out, lights, center, u, tiltx, r * 1.04F, 3, r * 0.14F, bright, bloom);
            }
            break;
         case 4:
            arc(out, center.add(0.0, -0.035, 0.0), u, v, r * 0.96F, 0.0, Math.PI * 2, 42, 0.019F, c, bright);

            for (int i = 0; i < 7; i++) {
               double angle = i * (Math.PI * 2) / 7.0;
               Vec3d base = point(center, u, v, r, angle - 0.29);
               Vec3d peak = point(center, u, v, r * 0.87F, angle).add(0.0, r * 0.34, 0.0);
               Vec3d end = point(center, u, v, r, angle + 0.29);
               line(out, base, peak, 0.013F, c, bright);
               line(out, peak, end, 0.013F, bright, c);
               if (i % 2 == 0) {
                  sparkle(lights, peak, r * 0.15F, bright, bloom);
               }
            }
            break;
         case 5:
            for (int i = 0; i < 8; i++) {
               arc(out, center, u, v, r, i * (Math.PI * 2) / 8.0, 0.47, 6, 0.018F, c, bright);
            }

            points(out, lights, center, u, v, r * 1.13F, 8, r * 0.22F, bright, bloom);
            break;
         case 6:
            arc(out, center, u, v, r * 0.82F, 0.0, Math.PI * 2, 40, 0.017F, c, bright);

            for (int i = 0; i < 6; i++) {
               double angle = i * (Math.PI * 2) / 6.0;
               Vec3d inner = point(center, u, v, r * 0.97F, angle);
               Vec3d top = point(center, u, v, r * 1.21F, angle);
               Vec3d wing = point(center, u, v, r * 1.06F, angle - 0.13);
               line(out, inner, top, 0.012F, c, bright);
               line(out, wing, point(center, u, v, r * 1.06F, angle + 0.13), 0.01F, c, c);
            }
            break;
         case 7:
            arc(out, center.add(0.0, -0.045, 0.0), u, v, r * 0.76F, 0.0, Math.PI * 2, 28, 0.016F, c, bright);

            for (int i = 0; i < 4; i++) {
               double a = i * (Math.PI * 2) / 4.0;
               arc(out, center, u, v, r * 1.14F, a, 1.09, 10, 0.025F, c, bright);
               line(out, point(center, u, v, r * 0.72F, a).add(0.0, -0.045, 0.0), point(center, u, v, r * 1.14F, a), 0.013F, c, bright);
            }
            break;
         case 8:
            glowingCrown(out, lights, center, r, time, c, bloom);
      }

      if (bloom > 0.01F) {
         WorldDraw.flat(
            lights,
            (float)center.x,
            (float)center.y,
            (float)center.z,
            r * 1.45F,
            0.0F,
            Sprite.RING.u0(),
            Sprite.RING.v0(),
            Sprite.RING.u1(),
            Sprite.RING.v1(),
            Colors.fade(c, 0.22F * bloom)
         );
      }
   }

   private static void glowingCrown(VertexConsumer out, VertexConsumer lights, Vec3d center, float r, double time, int c, float bloom) {
      double spin = 0.6 * time;
      Vec3d u = new Vec3d(Math.cos(spin), 0.0, Math.sin(spin));
      Vec3d v = new Vec3d(-Math.sin(spin), 0.0, Math.cos(spin));
      Vec3d upper = center.add(0.0, r * 0.22, 0.0);
      int gold = Colors.mixWhite(c, 0.3F);
      int highlight = Colors.mixWhite(c, 0.68F);
      arc(out, center, u, v, r, 0.0, Math.PI * 2, 42, r * 0.048F, c, highlight);
      arc(out, upper, u, v, r, 0.0, Math.PI * 2, 42, r * 0.031F, gold, c);

      for (int i = 0; i < 8; i++) {
         double a = i * (Math.PI * 2) / 8.0;
         double b = (i + 1) * (Math.PI * 2) / 8.0;
         boolean tall = i % 2 == 0;
         Vec3d start = point(upper, u, v, r, a);
         Vec3d end = point(upper, u, v, r, b);
         Vec3d peak = point(upper, u, v, r * 1.05F, (a + b) / 2.0).add(0.0, r * (tall ? 0.76 : 0.49), 0.0);
         line(out, start, peak, r * 0.039F, gold, highlight);
         line(out, peak, end, r * 0.039F, highlight, gold);
         Vec3d inner = peak.lerp(upper, 0.28);
         line(out, start.lerp(peak, 0.54), inner, r * 0.016F, Colors.fade(c, 0.65F), gold);
         line(out, inner, peak.lerp(end, 0.46), r * 0.016F, gold, Colors.fade(c, 0.65F));
         float twinkle = 0.71F + 0.29F * (float)Math.sin(time * 5.0 + i * 1.7);
         sparkle(lights, peak.add(0.0, r * 0.07, 0.0), r * (tall ? 0.46F : 0.31F), highlight, bloom * twinkle);
      }
   }

   private static void arc(
      VertexConsumer out, Vec3d center, Vec3d u, Vec3d v, float r, double start, double sweep, int steps, float width, int c, int accent
   ) {
      Vec3d previous = point(center, u, v, r, start);
      int before = c;

      for (int i = 1; i <= steps; i++) {
         float phase = (float)i / steps;
         Vec3d next = point(center, u, v, r, start + sweep * phase);
         int color = Colors.lerp(c, accent, (float)Math.pow(Math.sin(phase * Math.PI), 3.0));
         line(out, previous, next, width, before, color);
         previous = next;
         before = color;
      }
   }

   private static void points(
      VertexConsumer out, VertexConsumer lights, Vec3d center, Vec3d u, Vec3d v, float r, int count, float size, int color, float glow
   ) {
      for (int i = 0; i < count; i++) {
         double angle = i * (Math.PI * 2) / count;
         Vec3d position = point(center, u, v, r, angle);
         Vec3d peak = position.add(0.0, size, 0.0);
         Vec3d left = point(center, u, v, r, angle - size * 0.44 / r);
         Vec3d right = point(center, u, v, r, angle + size * 0.44 / r);
         Vec3d foot = position.add(0.0, -size, 0.0);
         line(out, peak, left, 0.009F, color, color);
         line(out, left, foot, 0.009F, color, color);
         line(out, foot, right, 0.009F, color, color);
         line(out, right, peak, 0.009F, color, color);
         sparkle(lights, position, size * 2.3F, color, glow);
      }
   }

   private static Vec3d point(Vec3d center, Vec3d u, Vec3d v, float r, double angle) {
      return center.add(u.multiply(r * Math.cos(angle))).add(v.multiply(r * Math.sin(angle)));
   }

   private static void line(VertexConsumer out, Vec3d a, Vec3d b, float width, int c0, int c1) {
      WorldDraw.ribbonSegment(
         out,
         (float)a.x,
         (float)a.y,
         (float)a.z,
         (float)b.x,
         (float)b.y,
         (float)b.z,
         width,
         width,
         c0,
         c1,
         0.0F,
         1.0F
      );
   }

   private static void sparkle(VertexConsumer out, Vec3d p, float size, int color, float glow) {
      if (!(glow <= 0.01F)) {
         Sprite sprite = Sprite.STAR;
         WorldDraw.billboard(
            out,
            (float)p.x,
            (float)p.y,
            (float)p.z,
            size,
            0.0F,
            sprite.u0(),
            sprite.v0(),
            sprite.u1(),
            sprite.v1(),
            Colors.fade(color, Math.min(0.95F, 0.65F * glow))
         );
      }
   }
}
