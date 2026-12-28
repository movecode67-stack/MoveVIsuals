package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.function.DoubleToIntFunction;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
enum TrailStyle {
   SILK("trail_silk", true, 0.14),
   FOOT_RIBBON("trail_foot_ribbon", true, 0.16),
   FOOTPRINTS("trail_footprints", true, 0.47),
   GLASS_STEPS("trail_glass_steps", true, 0.49),
   EMBERS("trail_embers", true, 0.29),
   WAKE("trail_wake", true, 0.6),
   FROST("trail_frost", true, 0.5),
   BODY_RIBBON("trail_slipstream", false, 0.16),
   AURORA("trail_aurora_veil", BackTrail.AURORA, 0.14),
   CONSTELLATION("trail_constellation", BackTrail.CONSTELLATION, 0.62),
   SWALLOWS("trail_swallows", BackTrail.SWALLOWS, 0.82),
   HOLO_PANELS("trail_holo_panels", false, 0.48),
   COMET_WAKE("trail_comet_wake", false, 0.39),
   AFTERIMAGE("trail_afterimage", false, 0.68);

   static final TrailStyle[] VALUES = values();
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);
   final String id;
   final boolean ground;
   final double step;
   final BackTrail back;

   TrailStyle(String id, boolean ground, double step) {
      this(id, ground, step, null);
   }

   TrailStyle(String id, BackTrail back, double step) {
      this(id, false, step, back);
   }

   TrailStyle(String id, boolean ground, double step, BackTrail back) {
      this.id = id;
      this.ground = ground;
      this.step = step;
      this.back = back;
   }

   boolean ribbon() {
      return this == BODY_RIBBON || this == FOOT_RIBBON;
   }

   void draw(Shapes.Ctx ctx, Trails.Track path, double now, double life, float width, boolean firstPerson, DoubleToIntFunction palette) {
      if (this.back != null) {
         this.back.draw(ctx, path, now, life, width, palette);
      } else if (this.ribbon()) {
         if (!path.marks.isEmpty() && path.tip != null) {
            VertexConsumer mesh = ctx.shells(WorldPipelines.COLOR_ALPHA_LAYER);
            if (this.ground) {
               drawRibbon(ctx, mesh, path, now, life, width, firstPerson, palette, -1);
               drawRibbon(ctx, mesh, path, now, life, width, firstPerson, palette, 1);
            } else {
               drawRibbon(ctx, mesh, path, now, life, width, false, palette, 0);
            }
         }
      } else {
         Trails.Mark previous = null;
         float previousFade = 0.0F;
         int previousColor = 0;

         for (Trails.Mark mark : path.marks) {
            double age = Math.clamp((now - mark.born()) / life, 0.0, 1.0);
            float fade = (float)Math.pow(1.0 - age, 1.18);
            if (firstPerson) {
               fade *= cameraFade(mark, ctx.cam);
            }

            int color = palette.applyAsInt(mark.distance());
            if (previous != null && Math.max(fade, previousFade) > 0.012F && this == SILK) {
               silk(ctx, previous, mark, width, previousColor, color, previousFade, fade, now);
            }

            if (fade > 0.012F) {
               switch (this) {
                  case FOOTPRINTS:
                     footprint(ctx, mark, width, color, fade);
                     break;
                  case GLASS_STEPS:
                     glassStep(ctx, mark, width, color, fade, age);
                     break;
                  case EMBERS:
                     embers(ctx, mark, width, color, fade, age);
                     break;
                  case WAKE:
                     wake(ctx, mark, width, color, fade, age);
                     break;
                  case FROST:
                     frost(ctx, mark, width, color, fade, age);
                  case BODY_RIBBON:
                  case AURORA:
                  case CONSTELLATION:
                  case SWALLOWS:
                  default:
                     break;
                  case HOLO_PANELS:
                     holoPanel(ctx, mark, width, color, fade, age);
                     break;
                  case COMET_WAKE:
                     cometWake(ctx, mark, width, color, fade, age);
               }
            }

            previous = mark;
            previousFade = fade;
            previousColor = color;
         }
      }
   }

   private static float cameraFade(Trails.Mark mark, Vec3d camera) {
      return (float)Math.clamp((mark.position().distanceTo(camera) - 1.05) / 0.8, 0.0, 1.0);
   }

   private static void silk(Shapes.Ctx ctx, Trails.Mark a, Trails.Mark b, float width, int ca, int cb, float fa, float fb, double now) {
      double wa = width * (0.18 + 0.19 * fa);
      double wb = width * (0.18 + 0.19 * fb);
      double sa = Math.sin(a.distance() * 2.7 - now * 2.6) * wa * 0.16;
      double sb = Math.sin(b.distance() * 2.7 - now * 2.6) * wb * 0.16;
      int edgeA = Colors.fade(ca, fa * 0.05F);
      int edgeB = Colors.fade(cb, fb * 0.05F);
      int silkA = Colors.fade(ca, fa * 0.6F);
      int silkB = Colors.fade(cb, fb * 0.6F);
      Vec3d foldA = a.point(sa, 0.069, 0.0);
      Vec3d foldB = b.point(sb, 0.069, 0.0);
      ctx.glowQuad(a.point(sa - wa, 0.0, 0.0), b.point(sb - wb, 0.0, 0.0), foldB, foldA, edgeA, edgeB, silkB, silkA);
      ctx.glowQuad(foldA, foldB, b.point(sb + wb, 0.01, 0.0), a.point(sa + wa, 0.01, 0.0), silkA, silkB, edgeB, edgeA);
      glintLine(ctx, foldA, foldB, width * 0.037F, ca, cb, fa, fb);
      Vec3d seamA = a.point(sa - wa * 0.69, 0.02, 0.0);
      Vec3d seamB = b.point(sb - wb * 0.69, 0.02, 0.0);
      ctx.ribbon(
         seamA, seamB, width * 0.016F, width * 0.016F, Colors.fade(Colors.mixWhite(ca, 0.36F), fa * 0.58F), Colors.fade(Colors.mixWhite(cb, 0.36F), fb * 0.58F)
      );
   }

   private static void glassStep(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade, double age) {
      double off = side(mark) * width * 0.13;
      double half = width * (0.25 + 0.07 * age);
      Vec3d noseL = mark.point(off - half * 0.7, 0.033, 0.202);
      Vec3d noseR = mark.point(off + half * 0.7, 0.033, 0.202);
      Vec3d heelL = mark.point(off - half, 0.004, -0.212);
      Vec3d heelR = mark.point(off + half, 0.004, -0.212);
      int face = Colors.fade(color, 0.44F * fade);
      int back = Colors.fade(color, 0.15F * fade);
      ctx.glowQuad(noseL, noseR, heelR, heelL, face, face, back, back);
      glintLine(ctx, noseL, noseR, width * 0.027F, color, color, fade, fade);
      glintLine(ctx, heelL, noseL, width * 0.013F, color, color, fade * 0.24F, fade * 0.78F);
      glintLine(ctx, noseR, heelR, width * 0.013F, color, color, fade * 0.78F, fade * 0.24F);
      Vec3d railL = mark.point(off - half * 0.43, 0.021, 0.028);
      Vec3d railR = mark.point(off + half * 0.43, 0.021, 0.028);
      glintLine(ctx, railL, railR, width * 0.012F, color, color, fade * 0.47F, fade * 0.47F);
   }

   private static void footprint(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade) {
      double foot = -side(mark) * width * 0.125;
      double half = width * 0.067;
      Vec3d heelL = mark.point(foot - half, 0.0, -0.139);
      Vec3d heelR = mark.point(foot + half, 0.0, -0.139);
      Vec3d toeL = mark.point(foot - half * 1.13, 0.0, 0.141);
      Vec3d toeR = mark.point(foot + half * 1.13, 0.0, 0.141);
      int heel = Colors.fade(color, 0.22F * fade);
      int toe = Colors.fade(color, 0.58F * fade);
      ctx.glowQuad(heelL, heelR, toeR, toeL, heel, heel, toe, toe);
      int tread = Colors.fade(Colors.mixWhite(color, 0.56F), 0.87F * fade);

      for (int i = 0; i < 3; i++) {
         double forward = 0.045 + i * 0.047;
         floorStroke(ctx, mark.point(foot - half * 0.81, 0.003, forward), mark.point(foot + half * 0.81, 0.003, forward), width * 0.0105F, tread);
      }

      floorStroke(ctx, mark.point(foot - half * 0.68, 0.003, -0.1), mark.point(foot + half * 0.68, 0.003, -0.1), width * 0.0105F, toe);
   }

   private static void floorStroke(Shapes.Ctx ctx, Vec3d start, Vec3d end, float width, int color) {
      double dx = end.x - start.x;
      double dz = end.z - start.z;
      double length = Math.hypot(dx, dz);
      if (!(length < 1.0E-4)) {
         Vec3d normal = new Vec3d(-dz * width / length, 0.0, dx * width / length);
         ctx.glowQuad(start.subtract(normal), start.add(normal), end.add(normal), end.subtract(normal), color, color, color, color);
      }
   }

   private static void embers(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade, double age) {
      double scatter = (0.24 + age * 0.37) * width;

      for (int i = 0; i < 3; i++) {
         double seed = mark.index() * 2.399963 + i * 2.15;
         double lane = Math.sin(seed) * scatter;
         double height = 0.028 + 0.19 * Math.sin(Math.PI * age) * (0.48 + 0.21 * i);
         Vec3d tip = mark.point(lane, height, -age * 0.28 + i * 0.05);
         Vec3d tail = mark.point(lane * 1.18, height * 0.46, -0.16 - age * 0.48 + i * 0.05);
         float spark = fade * (i == 0 ? 0.96F : 0.58F);
         glintLine(ctx, tail, tip, width * (i == 0 ? 0.032F : 0.02F), color, color, 0.0F, spark);
         if (i == 0) {
            ctx.sprite(
               Sprite.GLINT,
               tip.x,
               tip.y,
               tip.z,
               width * 0.138F,
               (float)seed,
               Colors.fade(Colors.mixWhite(color, 0.62F), spark * 0.88F)
            );
            ctx.flat(Sprite.GLOW, tip.x, mark.position().y + 0.004, tip.z, width * 0.31F, 0.0F, Colors.fade(color, spark * 0.81F));
         }
      }
   }

   private static void wake(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade, double age) {
      for (int side = -1; side <= 1; side += 2) {
         Vec3d last = mark.point(side * width * 0.05, 0.012, 0.16 - age * 0.17);
         Vec3d lastOuter = last;

         for (int i = 1; i <= 8; i++) {
            double t = i / 8.0;
            double across = side * width * (0.07 + (0.42 + 0.51 * age) * t);
            double back = 0.16 - age * 0.17 - t * t * (0.37 + age * 0.35);
            Vec3d crest = mark.point(across, 0.035 * Math.sin(Math.PI * t), back);
            Vec3d outer = mark.point(across + side * width * 0.13, 0.0, back - 0.14);
            float crestFade = fade * (0.33F + 0.67F * (float)Math.sin(Math.PI * t));
            int water = Colors.fade(color, crestFade * 0.31F);
            int transparent = Colors.fade(color, 0.0F);
            ctx.glowQuad(last, crest, outer, lastOuter, water, water, transparent, transparent);
            glintLine(ctx, last, crest, width * 0.026F, color, color, crestFade, crestFade);
            last = crest;
            lastOuter = outer;
         }
      }
   }

   private static void frost(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade, double age) {
      double side = side(mark);
      double scale = Math.sqrt(width);

      for (int i = 0; i < 2; i++) {
         double lane = side * width * (0.16 + 0.21 * i + age * 0.06);
         double back = -i * 0.19;
         double radius = width * (0.085 - 0.024 * i);
         double height = scale * (0.26 - 0.074 * i) * (0.68 + fade * 0.32);
         Vec3d fore = mark.point(lane, 0.0, back + radius);
         Vec3d aft = mark.point(lane, 0.0, back - radius);
         Vec3d left = mark.point(lane - radius, 0.0, back);
         Vec3d right = mark.point(lane + radius, 0.0, back);
         Vec3d tip = mark.point(lane + side * radius * 0.63, height, back - 0.07);
         int frost = Colors.fade(Colors.mixWhite(color, 0.78F), 0.92F * fade);
         int mid = Colors.fade(color, 0.48F * fade);
         int shade = Colors.fade(color, 0.19F * fade);
         ctx.glowQuad(fore, right, tip, tip, mid, mid, frost, frost);
         ctx.glowQuad(right, aft, tip, tip, shade, shade, frost, frost);
         ctx.glowQuad(aft, left, tip, tip, mid, shade, frost, frost);
         ctx.glowQuad(left, fore, tip, tip, shade, mid, frost, frost);
      }
   }

   private static void drawRibbon(
      Shapes.Ctx ctx, VertexConsumer mesh, Trails.Track path, double now, double life, float width, boolean firstPerson, DoubleToIntFunction palette, int lane
   ) {
      TrailStyle.RibbonEdge previous = null;

      for (Trails.Mark mark : path.marks) {
         TrailStyle.RibbonEdge edge = ribbonEdge(mark, path.tip.distance(), ctx.cam, now, life, width, firstPerson, palette, lane);
         if (previous != null) {
            ribbonSpan(mesh, previous, edge);
         }

         previous = edge;
      }

      ribbonSpan(mesh, previous, ribbonEdge(path.tip, path.tip.distance(), ctx.cam, now, life, width, firstPerson, palette, lane));
   }

   private static TrailStyle.RibbonEdge ribbonEdge(
      Trails.Mark mark, double distance, Vec3d camera, double now, double life, float width, boolean firstPerson, DoubleToIntFunction palette, int lane
   ) {
      float freshness = (float)Math.clamp(1.0 - (now - mark.born()) / life, 0.0, 1.0);
      float spread = (float)Math.clamp((distance - mark.distance()) / 0.85, 0.0, 1.0);
      float aperture = 0.4F + 0.6F * spread * (2.0F - spread);
      boolean atFeet = lane != 0;
      float halfWidth = width * (atFeet ? 0.071F : 0.18F) * aperture * (0.08F + 0.92F * freshness);
      Vec3d axis = atFeet ? mark.side().multiply(lane) : UP;
      double drop = atFeet ? 0.0 : (1.0F - freshness) * (1.0F - freshness) * 0.17;
      Vec3d center = mark.position().subtract(camera).add(0.0, -drop, 0.0);
      if (atFeet) {
         center = center.add(axis.multiply(0.105 + 0.063 * width));
      }

      int tint = palette.applyAsInt(mark.distance());
      float alpha = freshness * (0.85F + 0.15F * freshness);
      if (firstPerson) {
         alpha *= cameraFade(mark, camera);
      }

      return new TrailStyle.RibbonEdge(
         center,
         axis.multiply(halfWidth),
         Colors.fade(tint, 0.0F),
         Colors.fade(Colors.mixWhite(tint, 0.48F), alpha * 0.86F),
         Colors.fade(tint, alpha * 0.83F),
         Colors.fade(Colors.brightness(tint, 0.72F), alpha * 0.47F)
      );
   }

   private static void ribbonSpan(VertexConsumer mesh, TrailStyle.RibbonEdge a, TrailStyle.RibbonEdge b) {
      if (!(a.center.squaredDistanceTo(b.center) < 1.0E-8)) {
         ribbonBand(mesh, a, b, 1.28F, a.feather, b.feather, 0.64F, a.light, b.light);
         ribbonBand(mesh, a, b, 0.64F, a.light, b.light, 0.16F, a.fill, b.fill);
         ribbonBand(mesh, a, b, 0.16F, a.fill, b.fill, -0.62F, a.shade, b.shade);
         ribbonBand(mesh, a, b, -0.62F, a.shade, b.shade, -1.16F, a.feather, b.feather);
      }
   }

   private static void ribbonBand(
      VertexConsumer mesh, TrailStyle.RibbonEdge a, TrailStyle.RibbonEdge b, float upper, int upperA, int upperB, float lower, int lowerA, int lowerB
   ) {
      a.vertex(mesh, upper, upperA);
      b.vertex(mesh, upper, upperB);
      b.vertex(mesh, lower, lowerB);
      a.vertex(mesh, lower, lowerA);
   }

   private static void holoPanel(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade, double age) {
      double sign = side(mark);
      double lane = sign * width * (0.28 + age * 0.37);
      double scale = Math.sqrt(width);
      double lean = sign * width * 0.17;
      Vec3d a = mark.point(lane - lean, -0.21 * scale, 0.16);
      Vec3d b = mark.point(lane - lean, -0.15 * scale, -0.26);
      Vec3d c = mark.point(lane + lean, 0.19 * scale, -0.11);
      Vec3d d = mark.point(lane + lean, 0.18 * scale, 0.25);
      int fill = Colors.fade(color, 0.44F * fade);
      int shaded = Colors.fade(color, 0.1F * fade);
      ctx.glowQuad(a, b, c, d, shaded, shaded, fill, fill);
      glintLine(ctx, a, d, width * 0.025F, color, color, fade * 0.5F, fade);
      glintLine(ctx, d, c, width * 0.025F, color, color, fade, fade * 0.78F);
      glintLine(ctx, c, b, width * 0.016F, color, color, fade * 0.78F, fade * 0.26F);
      Vec3d reflection = a.lerp(c, 0.43);
      glintLine(ctx, reflection, d.lerp(c, 0.54), width * 0.012F, color, color, 0.0F, fade * 0.57F);
   }

   private static void cometWake(Shapes.Ctx ctx, Trails.Mark mark, float width, int color, float fade, double age) {
      double sign = side(mark);

      for (int i = 0; i < 3; i++) {
         double lane = sign * width * (0.28 + i * 0.16 + age * 0.2);
         double height = 0.19 - i * 0.15 + Math.sin(mark.index() * 1.79 + i) * 0.07;
         double from = 0.19 - i * 0.12 - age * 0.21;
         Vec3d bright = mark.point(lane, height, from);
         Vec3d middle = mark.point(lane * 1.15, height - 0.08, from - 0.28);
         Vec3d tail = mark.point(lane * 1.28, height - 0.16, from - 0.61 - age * 0.19);
         float strength = fade * (1.0F - i * 0.19F);
         glintLine(ctx, tail, middle, width * 0.038F, color, color, 0.0F, strength * 0.55F);
         glintLine(ctx, middle, bright, width * 0.047F, color, color, strength * 0.55F, strength);
         if (i == 0) {
            ctx.sprite(
               Sprite.GLINT,
               bright.x,
               bright.y,
               bright.z,
               width * 0.15F,
               0.0F,
               Colors.fade(Colors.mixWhite(color, 0.68F), strength * 0.82F)
            );
         }
      }
   }

   private static int side(Trails.Mark sample) {
      return (sample.index() & 1) == 0 ? -1 : 1;
   }

   private static void glintLine(Shapes.Ctx ctx, Vec3d start, Vec3d end, float width, int a, int b, float fa, float fb) {
      ctx.ribbon(start, end, width * 2.5F, width * 2.5F, Colors.fade(a, fa * 0.31F), Colors.fade(b, fb * 0.31F));
      ctx.ribbon(start, end, width, width, Colors.fade(Colors.mixWhite(a, 0.64F), fa), Colors.fade(Colors.mixWhite(b, 0.64F), fb));
   }

   @Environment(EnvType.CLIENT)
   private record RibbonEdge(Vec3d center, Vec3d across, int feather, int light, int fill, int shade) {
      void vertex(VertexConsumer mesh, float fraction, int color) {
         mesh.vertex(
               (float)(this.center.x + this.across.x * fraction),
               (float)(this.center.y + this.across.y * fraction),
               (float)(this.center.z + this.across.z * fraction)
            )
            .color(color);
      }
   }
}
