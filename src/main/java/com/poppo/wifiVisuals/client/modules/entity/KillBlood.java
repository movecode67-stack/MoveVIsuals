package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Fx;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillBlood {
   private static final int RED = -1501119;
   private static final int DEEP = -8318169;
   private static final int WET = -46499;
   private static final Vec3d UP = new Vec3d(0.0, 1.0, 0.0);

   private KillBlood() {
   }

   static void cut(Vec3d at, Vec3d toward, float tilt, float scale, boolean heavy) {
      Vec3d side = new Vec3d(-toward.z, 0.0, toward.x);
      Vec3d edge = side.multiply(Math.cos(tilt)).add(UP.multiply(Math.sin(tilt)));
      Vec3d across = toward.crossProduct(edge).normalize();
      Vec3d center = at.add(toward.multiply(0.14 * scale));
      Shapes.add(
         new Shapes.Slash(
            center, edge, across, (heavy ? 1.16F : 0.87F) * scale, 3.4243362F, (heavy ? 0.102F : 0.056F) * scale, heavy ? 0.34F : 0.25F, -1501119, -10283
         )
      );
      int drops = heavy ? 52 : 23;

      for (int i = 0; i < drops; i++) {
         double angle = i * 2.399963;
         double speed = scale * (0.85 + i % 8 * 0.39);
         double lateral = (0.36 + i % 7 * 0.24) * Math.cos(angle) * scale;
         Vec3d start = at.add(side.multiply(scale * 0.19 * Math.sin(angle))).add(0.0, Math.cos(angle) * 0.17 * scale, 0.0);
         Vec3d motion = toward.multiply(speed * (i % 7 == 0 ? 0.35 : -0.62))
            .add(edge.multiply(lateral))
            .add(0.0, scale * (0.47 + i % 6 * 0.43), 0.0);
         float size = (0.034F + 0.012F * (i % 6)) * scale;
         Fx.spawn()
            .at(start.x, start.y, start.z)
            .vel(motion.x, motion.y, motion.z)
            .gravity(8.6F)
            .drag(0.96F)
            .sprite(i % 9 == 0 ? Sprite.SPLAT : Sprite.SQUARE)
            .additive(false)
            .size(size, size * 0.78F)
            .life(0.86F + 0.19F * (i % 7))
            .color(i % 5 == 0 ? -46499 : (i % 3 == 0 ? -8318169 : -1501119))
            .spin((float)angle, i % 4 - 1.5F)
            .stick()
            .fade(0.0F, 0.48F);
      }

      Fx.spawn()
         .at(at.x, at.y, at.z)
         .sprite(Sprite.SPLAT)
         .additive(false)
         .size(0.22F * scale, (heavy ? 1.04F : 0.63F) * scale)
         .life(0.22F)
         .color(-1501119)
         .fade(0.02F, 0.65F);
   }

   static void pool(Shapes.Ctx c, Vec3d at, Vec3d direction, float time, float scale, float opacity) {
      float grow = Easing.outCubic(Easing.clamp01(time / 0.85F));
      if (!(grow <= 0.01F) && !(opacity <= 0.02F)) {
         Vec3d side = new Vec3d(direction.z, 0.0, -direction.x);

         for (int i = 0; i < 20; i++) {
            double angle = i * 2.399963;
            double forward = 0.1 + grow * (i % 7) * 0.115 * Math.cos(angle);
            double across = grow * (i % 6) * 0.104 * Math.sin(angle);
            Vec3d p = at.add(direction.multiply(forward * scale)).add(side.multiply(across * scale));
            float size = (i < 5 ? 0.36F : 0.12F + 0.042F * (i % 5)) * grow * scale;
            c.solidFlat(
               i % 5 == 0 ? Sprite.SPLAT : Sprite.SQUARE,
               p.x,
               at.y + 0.012 + i * 3.5E-4,
               p.z,
               size,
               (float)angle,
               Colors.fade(i % 7 == 0 ? -1501119 : -8318169, opacity * (0.6F + i % 4 * 0.12F))
            );
         }
      }
   }
}
