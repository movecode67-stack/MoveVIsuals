package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class KillStormFlash {
   private KillStormFlash() {
   }

   static void channel(Shapes.Ctx c, List<Vec3d> path, int through, float width, int color, float power, float taper) {
      int count = Math.min(through, path.size());
      if (count >= 2 && !(power < 0.005F)) {
         int glow = Colors.fade(color, 0.24F * power);
         int edge = Colors.fade(Colors.mixWhite(color, 0.35F), 0.67F * power);
         int white = Colors.fade(Colors.mixWhite(color, 0.87F), power);

         for (int i = 1; i < count; i++) {
            Vec3d a = (Vec3d)path.get(i - 1);
            Vec3d b = (Vec3d)path.get(i);
            float w0 = width * (1.0F - taper * (i - 1.0F) / (path.size() - 1));
            float w1 = width * (1.0F - taper * i / (path.size() - 1));
            c.ribbon(a, b, w0 * 3.0F, w1 * 3.0F, glow, glow);
            c.ribbon(a, b, w0 * 1.42F, w1 * 1.42F, edge, edge);
            c.ribbon(a, b, w0 * 0.58F, w1 * 0.58F, white, white);
         }
      }
   }

   static void returnStroke(Shapes.Ctx c, List<Vec3d> path, float width, int color, float power, float taper) {
      int end = path.size() - 1;
      channel(c, path, path.size(), width, color, power, taper);
      if (end >= 1 && !(power < 0.24F)) {
         float body = 0.54F + 0.26F * power;
         float opacity = Easing.clamp01((power - 0.24F) / 0.57F);
         int pale = Colors.fade(Colors.mixWhite(color, 0.88F), opacity);
         int edge = Colors.fade(Colors.mixWhite(color, 0.54F), opacity);

         for (int i = 1; i <= end; i++) {
            Vec3d a = (Vec3d)path.get(i - 1);
            Vec3d b = (Vec3d)path.get(i);
            double radius = width * body;
            double wa = radius * (1.0F - taper * (i - 1.0F) / end);
            double wb = radius * (1.0F - taper * i / end);
            c.quad(
               a.x + wa,
               a.y,
               a.z,
               a.x,
               a.y,
               a.z + wa,
               b.x,
               b.y,
               b.z + wb,
               b.x + wb,
               b.y,
               b.z,
               pale
            );
            c.quad(
               a.x,
               a.y,
               a.z + wa,
               a.x - wa,
               a.y,
               a.z,
               b.x - wb,
               b.y,
               b.z,
               b.x,
               b.y,
               b.z + wb,
               edge
            );
            c.quad(
               a.x - wa,
               a.y,
               a.z,
               a.x,
               a.y,
               a.z - wa,
               b.x,
               b.y,
               b.z - wb,
               b.x - wb,
               b.y,
               b.z,
               pale
            );
            c.quad(
               a.x,
               a.y,
               a.z - wa,
               a.x + wa,
               a.y,
               a.z,
               b.x + wb,
               b.y,
               b.z,
               b.x,
               b.y,
               b.z - wb,
               edge
            );
         }
      }
   }

   static void travel(Shapes.Ctx c, List<Vec3d> path, float age, float width, int color, float energy) {
      if (!(age < 0.0F) && !(energy < 0.03F) && path.size() >= 2) {
         float cursor = age * 2.7F % 1.0F * (path.size() - 1);
         int head = Math.min(path.size() - 2, (int)cursor);
         int tail = Math.max(0, head - Math.max(1, path.size() / 5));
         int hot = Colors.fade(Colors.mixWhite(color, 0.87F), energy);
         Vec3d tip = ((Vec3d)path.get(head)).lerp((Vec3d)path.get(head + 1), cursor - head);

         for (int i = tail; i <= head; i++) {
            float strength = (i - tail + 1.0F) / (head - tail + 1.0F);
            Vec3d end = i == head ? tip : (Vec3d)path.get(i + 1);
            c.ribbon((Vec3d)path.get(i), end, width * strength, width * strength, Colors.fade(hot, strength * 0.58F), hot);
         }

         c.sprite(Sprite.PIXEL_PLUS, tip.x, tip.y, tip.z, width * 3.0F, age * 2.0F, hot);
      }
   }

   static List<List<Vec3d>> groundForks(Vec3d base, float size, int count, Random random) {
      List<List<Vec3d>> forks = new ArrayList(count);
      double rotation = random.nextDouble() * (Math.PI * 2);

      for (int i = 0; i < count; i++) {
         double angle = rotation + i * (Math.PI * 2) / count;
         double length = size * (0.68 + 0.49 * random.nextDouble());
         Vec3d forward = new Vec3d(Math.cos(angle), 0.0, Math.sin(angle));
         Vec3d side = new Vec3d(-forward.z, 0.0, forward.x).multiply(length * (i % 2 == 0 ? 0.19 : -0.19));
         Vec3d start = base.add(forward.multiply(length * 0.09)).add(0.0, 0.028, 0.0);
         Vec3d elbow = start.add(forward.multiply(length * 0.24)).add(side).add(0.0, size * 0.047, 0.0);
         Vec3d split = start.add(forward.multiply(length * 0.44)).subtract(side.multiply(0.44));
         Vec3d tip = start.add(forward.multiply(length * 0.76)).add(side.multiply(0.37));
         Vec3d end = start.add(forward.multiply(length)).subtract(side.multiply(0.31));
         forks.add(List.of(start, elbow, split, tip, end));
      }

      return forks;
   }

   static void groundDischarge(Shapes.Ctx c, List<List<Vec3d>> paths, float age, float size, int color) {
      if (!(age < 0.0F) && !(age >= 0.72F)) {
         float spread = Easing.outCubic(Easing.clamp01(age / 0.16F));
         float fade = 1.0F - Easing.clamp01((age - 0.07F) / 0.65F);

         for (List<Vec3d> path : paths) {
            channel(c, path, 1 + (int)Math.ceil(spread * (path.size() - 1)), size * 0.036F, color, fade * 0.84F, 0.84F);
         }
      }
   }

   static void wave(Shapes.Ctx c, Vec3d base, float age, float limit, float diameter, int color, float yaw) {
      float p = age / limit;
      if (!(p < 0.0F) && !(p >= 1.0F)) {
         float size = diameter * (0.14F + 0.86F * Easing.outCubic(p));
         float w = diameter * (0.0185F - 0.01F * p);
         int tint = Colors.fade(Colors.mixWhite(color, 0.56F), (1.0F - p) * 0.92F);
         int after = Colors.fade(color, (1.0F - p) * 0.5F);

         for (int i = 0; i < 8; i++) {
            double a = yaw + i * Math.PI / 4.0;
            double b = a + (Math.PI / 4);
            double x = Math.cos(a) * size;
            double z = Math.sin(a) * size;
            double nx = Math.cos(b) * size;
            double nz = Math.sin(b) * size;
            double dx = nx - x;
            double dz = nz - z;
            c.groundLine(
               base.x + x + dx * 0.06,
               base.z + z + dz * 0.06,
               base.x + x + dx * 0.6,
               base.z + z + dz * 0.6,
               base.y + 0.022,
               w,
               w,
               tint,
               tint
            );
            c.groundLine(
               base.x + x + dx * 0.73,
               base.z + z + dz * 0.73,
               base.x + x + dx * 0.93,
               base.z + z + dz * 0.93,
               base.y + 0.022,
               w * 0.57F,
               w * 0.37F,
               after,
               after
            );
         }
      }
   }

   static void embers(Shapes.Ctx c, Vec3d hit, float age, float size, int color, int count, float rotation) {
      float phase = age / 0.58F;
      if (!(phase < 0.0F) && !(phase >= 1.0F)) {
         int white = Colors.mixWhite(color, 0.72F);
         float scale = size * (1.0F - phase * phase);
         float spread = Easing.outCubic(phase);

         for (int i = 0; i < count; i++) {
            double a = i * 2.399963 + rotation;
            double r = spread * (0.43 + i % 9 * 0.14) * size;
            double y = hit.y + size * (0.09 + phase * (0.66 + i % 5 * 0.16) - phase * phase * 0.65);
            double x = hit.x + Math.sin(a) * r;
            double z = hit.z + Math.cos(a) * r;
            c.cube(x, y, z, scale * (i % 5 == 0 ? 0.052F : 0.031F), (float)a, phase * 4.0F, i % 3 == 0 ? color : white);
            if ((i & 7) == 0) {
               c.sprite(Sprite.PIXEL_PLUS, x, y, z, 0.21F * scale, (float)a, Colors.fade(white, 1.0F - phase));
            }
         }
      }
   }
}
