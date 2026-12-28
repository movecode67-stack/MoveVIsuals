package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillCutArc {
   private KillCutArc() {
   }

   static void draw(Shapes.Ctx c, Vec3d hit, Vec3d sweep, Vec3d cross, float radius, float age, int accent, boolean wide) {
      float life = wide ? 0.46F : 0.32F;
      if (!(age < 0.0F) && !(age >= life)) {
         float t = age / life;
         float lead = Easing.outCubic(Easing.clamp01(t * 2.38F));
         float release = Easing.clamp01((t - 0.23F) / 0.77F);
         float tail = release * release * release;
         float fade = (1.0F - t * t) * Easing.clamp01(t * 14.0F);
         if (!(lead <= tail) && !(fade <= 0.001F)) {
            int light = Colors.mixWhite(accent, 0.86F);
            int middle = Colors.mixWhite(accent, 0.42F);
            Vec3d origin = hit.subtract(cross.multiply(radius * 0.92));

            for (int i = 0; i < 18; i++) {
               float a = Math.max(tail, i / 18.0F);
               float b = Math.min(lead, (i + 1) / 18.0F);
               if (!(b <= a)) {
                  float fill = wide ? 0.29F : 0.19F;
                  float t0 = fill * (float)Math.sin(Math.PI * a);
                  float t1 = fill * (float)Math.sin(Math.PI * b);
                  Vec3d start = point(origin, sweep, cross, a, radius, 0.0F);
                  Vec3d end = point(origin, sweep, cross, b, radius, 0.0F);
                  Vec3d back0 = point(origin, sweep, cross, a, radius, t0);
                  Vec3d back1 = point(origin, sweep, cross, b, radius, t1);
                  float strength = fade * (0.48F + 0.52F * (float)Math.sin(Math.PI * (a + b) * 0.5));
                  drawQuad(c, back0, back1, end, start, Colors.fade(middle, strength * (i % 4 == 0 ? 0.61F : 0.86F)));
                  float edge = radius * (wide ? 0.021F : 0.014F);
                  c.ribbon(start, end, edge, edge, Colors.fade(light, strength), Colors.fade(light, strength));
                  if (wide && i % 3 == 0) {
                     Vec3d shadow0 = point(origin, sweep, cross, a, radius, t0 + 0.058F);
                     Vec3d shadow1 = point(origin, sweep, cross, b, radius, t1 + 0.058F);
                     c.ribbon(shadow0, shadow1, edge * 0.48F, edge * 0.38F, Colors.fade(accent, strength * 0.71F), Colors.fade(accent, strength * 0.37F));
                  }
               }
            }
         }
      }
   }

   private static Vec3d point(Vec3d origin, Vec3d sweep, Vec3d cross, float f, float radius, float depth) {
      double angle = (f - 0.5) * 2.73;
      double u = Math.rint(Math.sin(angle) * (1.0F - depth) * 38.0) / 38.0;
      double v = Math.rint(Math.cos(angle) * (1.0F - depth) * 38.0) / 38.0;
      return origin.add(sweep.multiply(radius * u)).add(cross.multiply(radius * v));
   }

   private static void drawQuad(Shapes.Ctx c, Vec3d a, Vec3d b, Vec3d d, Vec3d e, int color) {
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
         color
      );
   }
}
