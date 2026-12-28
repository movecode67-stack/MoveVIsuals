package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillKnockout {
   private static final String[] GLYPH = new String[]{
      "##..##...####..", "##.##...######.", "####....##..##.", "###.....##..##.", "####....##..##.", "##.##...######.", "##..##...####.."
   };
   private static final int WIDTH = GLYPH[0].length();

   private KillKnockout() {
   }

   static void title(Shapes.Ctx c, Vec3d origin, Vec3d toward, float time, float scale, int accent) {
      if (!(time < 0.0F) && !(time >= 1.32F)) {
         float appear = Easing.outBack(Easing.clamp01(time / 0.21F));
         float out = Easing.smooth(Easing.clamp01((time - 0.92F) / 0.4F));
         float size = scale * appear * (1.0F - out * 0.38F);
         float alpha = (1.0F - out) * Easing.clamp01(time * 38.0F);
         double angle = 0.46 * Math.exp(-time * 2.8) * Math.cos(time * 8.0F) - 0.12;
         Vec3d tangent = new Vec3d(-toward.z, 0.0, toward.x);
         Vec3d front = toward.multiply(Math.cos(angle)).add(tangent.multiply(Math.sin(angle)));
         Vec3d right = new Vec3d(front.z, 0.0, -front.x);
         Vec3d position = origin.add(0.0, scale * (0.12 + 0.48 * time), 0.0);
         float cell = size * 0.101F;
         float depth = cell * 2.35F;
         int dark = Colors.fade(Colors.lerp(accent, -13692389, 0.73F), alpha);
         int bronze = Colors.fade(Colors.lerp(accent, -9818087, 0.47F), alpha);
         int cream = Colors.mixWhite(accent, 0.61F);

         for (int y = 0; y < GLYPH.length; y++) {
            for (int x = 0; x < WIDTH; x++) {
               if (pixel(x, y)) {
                  double l = (x - WIDTH * 0.5) * cell;
                  double r = l + cell;
                  double bottom = (GLYPH.length - y - 1) * cell;
                  Vec3d a = position.add(right.multiply(l)).add(0.0, bottom, 0.0);
                  Vec3d b = position.add(right.multiply(r)).add(0.0, bottom, 0.0);
                  Vec3d up = new Vec3d(0.0, cell, 0.0);
                  Vec3d d = a.add(up);
                  Vec3d e = b.add(up);
                  Vec3d back = front.multiply(-depth);
                  int fill = Colors.fade(Colors.lerp(accent, cream, 0.18F + 0.54F * (1.0F - y / 6.0F)), alpha);
                  float light = (float)Math.exp(-Math.pow((x - time * 21.0F + 2.0F) * 0.56, 2.0)) * 0.6F;
                  fill = Colors.mixWhite(fill, light);
                  quad(c, a, b, e, d, fill);
                  quad(c, b.add(back), a.add(back), d.add(back), e.add(back), dark);
                  if (!pixel(x, y - 1)) {
                     quad(c, d, e, e.add(back), d.add(back), bronze);
                     Vec3d edge = front.multiply(cell * 0.025);
                     quad(
                        c,
                        d.add(edge),
                        e.add(edge),
                        e.add(edge).add(0.0, -cell * 0.18, 0.0),
                        d.add(edge).add(0.0, -cell * 0.18, 0.0),
                        Colors.fade(cream, alpha)
                     );
                  }

                  if (!pixel(x, y + 1)) {
                     quad(c, b, a, a.add(back), b.add(back), dark);
                  }

                  if (!pixel(x - 1, y)) {
                     quad(c, a, d, d.add(back), a.add(back), bronze);
                  }

                  if (!pixel(x + 1, y)) {
                     quad(c, e, b, b.add(back), e.add(back), dark);
                  }
               }
            }
         }
      }
   }

   private static boolean pixel(int x, int y) {
      return y >= 0 && y < GLYPH.length && x >= 0 && x < WIDTH && GLYPH[y].charAt(x) == '#';
   }

   private static void quad(Shapes.Ctx c, Vec3d a, Vec3d b, Vec3d d, Vec3d e, int color) {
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
