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
enum BackTrail {
   AURORA,
   CONSTELLATION,
   SWALLOWS;

   void draw(Shapes.Ctx ctx, Trails.Track track, double now, double life, float width, DoubleToIntFunction palette) {
      switch (this) {
         case AURORA:
            aurora(ctx, track, now, life, width, palette);
            break;
         case CONSTELLATION:
            constellation(ctx, track, now, life, width, palette);
            break;
         case SWALLOWS:
            VertexConsumer mesh = ctx.shells(WorldPipelines.COLOR_ALPHA_LAYER);

            for (Trails.Mark mark : track.marks) {
               swallow(mesh, ctx.cam, mark, now, life, width, palette.applyAsInt(mark.distance()));
            }
      }
   }

   private static float age(Trails.Mark mark, double now, double life) {
      return (float)Math.clamp((now - mark.born()) / life, 0.0, 1.0);
   }

   private static BackTrail.Fold fold(Trails.Mark mark, Trails.Mark tip, double now, double life, float width, int color) {
      float age = age(mark, now, life);
      float fade = 1.0F - age;
      double opening = Math.clamp((tip.distance() - mark.distance()) / 1.05, 0.0, 1.0);
      double size = width * (0.18 + 0.82 * opening) * (1.0 - 0.62 * age * age);
      double phase = mark.distance() * 2.85 - age * 1.75;
      double fold = Math.sin(phase);
      double bend = size * 0.22 * fold;
      double base = size * (0.1 * Math.cos(phase) - 0.13);
      double height = size * (0.46 + 0.19 * Math.sin(phase + 0.7));
      float[] hsv = Colors.toHsv(color);
      int upper = Colors.hsv((hsv[0] + 0.13F) % 1.0F, hsv[1], hsv[2], Colors.alpha(color));
      float pleat = (float)(0.5 + 0.5 * Math.cos(2.0 * phase));
      return new BackTrail.Fold(
         mark.point(bend + size * 0.16, base + height, 0.0),
         mark.point(bend, base, 0.0),
         mark.point(bend - size * 0.05, base - size * 0.14, 0.0),
         Colors.fade(upper, fade * (0.09F + 0.3F * pleat)),
         Colors.fade(Colors.mixWhite(color, 0.15F + 0.3F * pleat), fade * 0.96F),
         Colors.fade(color, 0.0F)
      );
   }

   private static void aurora(Shapes.Ctx ctx, Trails.Track track, double now, double life, float width, DoubleToIntFunction palette) {
      if (track.tip != null && !track.marks.isEmpty()) {
         BackTrail.Fold previous = null;

         for (Trails.Mark mark : track.marks) {
            BackTrail.Fold next = fold(mark, track.tip, now, life, width, palette.applyAsInt(mark.distance()));
            if (previous != null) {
               hangingSilk(ctx, previous, next);
            }

            previous = next;
         }

         hangingSilk(ctx, previous, fold(track.tip, track.tip, now, life, width, palette.applyAsInt(track.tip.distance())));
      }
   }

   private static void hangingSilk(Shapes.Ctx ctx, BackTrail.Fold a, BackTrail.Fold b) {
      ctx.glowQuad(a.crest, b.crest, b.light, a.light, a.sky, b.sky, b.core, a.core);
      ctx.glowQuad(a.light, b.light, b.hem, a.hem, a.core, b.core, b.edge, a.edge);
   }

   private static void constellation(Shapes.Ctx ctx, Trails.Track track, double now, double life, float width, DoubleToIntFunction palette) {
      Vec3d previous = null;
      int previousColor = 0;

      for (Trails.Mark mark : track.marks) {
         float age = age(mark, now, life);
         float fade = 1.0F - age;
         double spread = Math.min(1.0, (track.distance - mark.distance()) / 0.7) * width;
         double phase = mark.index() * 2.4;
         Vec3d node = mark.point(spread * 0.32 * Math.cos(phase), spread * 0.31 * Math.sin(phase) + 0.13 * age, 0.0);
         int tint = palette.applyAsInt(mark.distance());
         int line = Colors.fade(tint, fade * 0.8F);
         if (previous != null) {
            ctx.ribbon(previous, node, width * 0.027F, width * 0.027F, previousColor, line);
         }

         float light = fade * (float)(0.85 + 0.15 * Math.cos(phase + 8.0F * age));
         star(ctx, node, width * (mark.index() % 3 == 0 ? 0.36F : 0.23F), tint, light);
         if (mark.index() % 3 == 1) {
            Vec3d satellite = node.add(mark.side().multiply(spread * 0.29)).add(0.0, spread * 0.3, 0.0);
            ctx.ribbon(node, satellite, width * 0.018F, width * 0.013F, line, Colors.fade(line, 0.6F));
            star(ctx, satellite, width * 0.15F, tint, light * 0.83F);
         }

         previous = node;
         previousColor = line;
      }

      if (previous != null && track.tip != null) {
         int tip = Colors.fade(palette.applyAsInt(track.tip.distance()), 1.0F - age(track.tip, now, life));
         ctx.ribbon(previous, track.tip.position(), width * 0.027F, width * 0.012F, previousColor, tip);
      }
   }

   private static void star(Shapes.Ctx ctx, Vec3d node, float size, int tint, float strength) {
      ctx.sprite(Sprite.GLOW, node.x, node.y, node.z, size * 1.7F, 0.0F, Colors.fade(tint, strength * 0.52F));
      ctx.sprite(Sprite.GLINT, node.x, node.y, node.z, size, 0.0F, Colors.fade(Colors.mixWhite(tint, 0.7F), strength));
   }

   private static void swallow(VertexConsumer mesh, Vec3d camera, Trails.Mark mark, double now, double life, float width, int tint) {
      float age = age(mark, now, life);
      float fade = 1.0F - age * age;
      double sign = (mark.index() & 1) == 0 ? 1.0 : -1.0;
      double rise = Math.sin(age * Math.PI * 0.75) * (0.29 + 0.13 * sign);
      Vec3d origin = mark.point(sign * age * 0.45, rise, -0.22 * age).subtract(camera);
      double size = Math.sqrt(width) * (0.68 + 0.3 * Math.sin(Math.PI * age));
      Vec3d across = mark.side().multiply(size);
      Vec3d along = new Vec3d(across.z, 0.0, -across.x);
      Vec3d breast = origin.add(0.0, -0.045 * size, 0.0);
      Vec3d beak = origin.add(along.multiply(0.235)).add(0.0, 0.05 * size, 0.0);
      Vec3d rump = origin.subtract(along.multiply(0.17));
      double lift = 0.19 + 0.12 * Math.sin(age * 8.0F + mark.index() * 0.84);
      int keel = Colors.fade(Colors.brightness(tint, 0.46F), fade);
      int bright = Colors.fade(Colors.mixWhite(tint, 0.78F), fade);
      int body = Colors.fade(tint, fade);

      for (int wing = -1; wing <= 1; wing += 2) {
         Vec3d joint = origin.add(across.multiply(wing * 0.17)).add(0.0, 0.075 * size, 0.0);
         Vec3d tip = origin.add(across.multiply(wing * 0.44))
            .subtract(along.multiply(0.27))
            .add(0.0, (lift + wing * sign * 0.16) * size, 0.0);
         Vec3d fork = rump.add(across.multiply(wing * 0.1)).subtract(along.multiply(0.19)).add(0.0, 0.05 * size, 0.0);
         triangle(mesh, beak, joint, breast, bright, body, keel);
         triangle(mesh, breast, joint, rump, keel, body, body);
         triangle(mesh, joint, tip, rump, bright, wing == 1 ? bright : body, body);
         triangle(mesh, breast, rump, fork, keel, body, bright);
      }
   }

   private static void triangle(VertexConsumer mesh, Vec3d a, Vec3d b, Vec3d c, int ca, int cb, int cc) {
      mesh.vertex((float)a.x, (float)a.y, (float)a.z).color(ca);
      mesh.vertex((float)b.x, (float)b.y, (float)b.z).color(cb);
      mesh.vertex((float)c.x, (float)c.y, (float)c.z).color(cc);
      mesh.vertex((float)c.x, (float)c.y, (float)c.z).color(cc);
   }

   @Environment(EnvType.CLIENT)
   private record Fold(Vec3d crest, Vec3d light, Vec3d hem, int sky, int core, int edge) {
   }
}
