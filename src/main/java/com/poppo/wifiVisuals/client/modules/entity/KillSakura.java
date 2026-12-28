package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;

@Environment(EnvType.CLIENT)
final class KillSakura extends Shapes.Shape {
   static final float BLOOM = 0.62F;
   static final float GUST = 1.32F;
   static final float DURATION = 5.05F;
   private static final Identifier LOG = KillBlock.texture("cherry_log");
   private static final Identifier LOG_END = KillBlock.texture("cherry_log_top");
   private static final Identifier LEAVES = KillBlock.texture("cherry_leaves");
   private static final int DEEP = -2266207;
   private static final int PINK = -22068;
   private static final int LIGHT = -11034;
   private static final int WHITE = -5131;
   private static final KillSakura.Branch[] BRANCHES = new KillSakura.Branch[]{
      new KillSakura.Branch(-1, 3, 0, 0.0F, 1.57F),
      new KillSakura.Branch(1, 4, 0, 0.0F, 1.57F),
      new KillSakura.Branch(0, 4, 1, 1.57F, 0.0F),
      new KillSakura.Branch(0, 5, -1, 1.57F, 0.0F)
   };
   private static final List<KillSakura.Leaf> CROWN = crown();
   private final Vec3d feet;
   private final Vec3d base;
   private final Vec3d tree;
   private final Vec3d wind;
   private final KillVictim victim;
   private final float h;
   private final float s;
   private final float cell;

   KillSakura(KillVoxels.Kill k, KillPlayerSkin skin) {
      super(5.05F);
      this.feet = k.body().origin;
      this.victim = new KillVictim(k.body(), skin);
      this.h = k.body().height;
      this.s = k.s();
      this.cell = 0.51F * this.s;
      this.base = new Vec3d(this.feet.x, KillVoxels.ground(k.pos()) + 0.024, this.feet.z);
      Vec3d away = k.away();
      Vec3d side = new Vec3d(-away.z, 0.0, away.x);
      Vec3d planted = this.base.add(away.multiply(1.66 * this.s)).subtract(side.multiply(0.75 * this.s));
      this.tree = new Vec3d(planted.x, KillVoxels.ground(planted), planted.z);
      this.wind = side.multiply(0.79).add(away.multiply(0.62)).normalize();
   }

   private static List<KillSakura.Leaf> crown() {
      List<KillSakura.Leaf> leaves = new ArrayList();

      for (int x = -2; x <= 2; x++) {
         for (int z = -2; z <= 2; z++) {
            int radius = Math.abs(x) + Math.abs(z);
            if (radius <= 3 && (x != 0 || z != 0) && (x != 0 || z != -1)) {
               leaves.add(new KillSakura.Leaf(x, 5, z));
            }

            if (radius <= 2) {
               leaves.add(new KillSakura.Leaf(x, 6, z));
            }

            if (radius <= 1 && (x >= 0 || z > 0)) {
               leaves.add(new KillSakura.Leaf(x, 7, z));
            }
         }
      }

      leaves.add(new KillSakura.Leaf(-2, 4, 0));
      leaves.add(new KillSakura.Leaf(-1, 4, -1));
      leaves.add(new KillSakura.Leaf(1, 4, 1));
      leaves.add(new KillSakura.Leaf(0, 4, 2));
      return List.copyOf(leaves);
   }

   @Override
   protected void draw(Shapes.Ctx c, float age, float progress) {
      this.drawScene(
         c, c.blocks(Mc.capeLayer(LOG)), c.blocks(Mc.capeLayer(LOG_END)), c.blocks(Mc.capeLayer(LEAVES)), age < 2.1F ? this.victim.vertices(c) : null, age
      );
   }

   void drawScene(Shapes.Ctx c, VertexConsumer log, VertexConsumer ends, VertexConsumer leaves, VertexConsumer player, float age) {
      if (!(age >= 5.05F)) {
         float exit = Easing.smooth(range(age, 3.94F, 5.05F));
         this.drawTree(c, log, ends, leaves, age, exit);
         this.drawPetals(c, age);
         float blush = Easing.smooth(range(age, 0.39F, 1.24F));
         float change = Easing.smooth(range(age, 1.22F, 2.1F));
         if (change < 1.0F) {
            Vec3d at = this.feet
               .add(this.wind.multiply(this.s * (0.035 * Math.sin(age * 8.0F) * blush + 0.42 * change)))
               .add(0.0, this.s * (0.18 * blush + change * 0.38), 0.0);
            this.victim
               .draw(
                  c,
                  player,
                  at,
                  1.0F - 0.22F * change,
                  change * 1.25F,
                  -0.13F * blush,
                  change * 0.56F,
                  0.3F * blush,
                  Double.NEGATIVE_INFINITY,
                  1.0F - change,
                  Colors.lerp(-1, -11034, 0.51F * blush)
               );
         }

         float windUp = Easing.smooth(range(age, 0.12F, 0.59F)) * (1.0F - Easing.smooth(range(age, 2.12F, 3.07F)));
         c.flat(Sprite.GLOW, this.base.x, this.base.y, this.base.z, 2.85F * this.s, 0.0F, Colors.fade(-22068, 0.32F * windUp));
         KillStormFlash.wave(c, this.base, age - 1.32F, 0.78F, 2.4F * this.s, -11034, 0.68F);
      }
   }

   private void drawTree(Shapes.Ctx c, VertexConsumer log, VertexConsumer ends, VertexConsumer leaves, float age, float exit) {
      double sink = 1.13F * this.cell * exit;

      for (int y = 0; y < 6; y++) {
         float show = Easing.outCubic(range(age, y * 0.065F, 0.29F + y * 0.075F)) * (1.0F - exit);
         float half = this.cell * 0.5F * show;
         Vec3d at = this.tree.add(0.0, this.cell * y + half - sink, 0.0);
         KillBlock.draw(log, ends, c.cam, at, this.cell * 0.5F * show, half, this.cell * 0.5F * show, -1);
      }

      for (KillSakura.Branch b : BRANCHES) {
         float show = Easing.outCubic(range(age, 0.25F + b.y * 0.065F, 0.58F + b.y * 0.075F)) * (1.0F - exit);
         Vec3d at = this.tree.add(b.x * this.cell, (b.y + 0.5) * this.cell - sink, b.z * this.cell);
         KillBlock.draw(log, ends, c.cam, at, this.cell * 0.5F * show, this.cell * 0.5F * show, this.cell * 0.5F * show, 0.0F, b.pitch, b.roll, -1, false);
      }

      for (KillSakura.Leaf l : CROWN) {
         float delay = 0.056F * (Math.abs(l.x) + Math.abs(l.z)) + 0.074F * (l.y - 4);
         float show = Easing.outCubic(range(age, 0.47F + delay, 0.82F + delay)) * (1.0F - exit);
         float half = this.cell * 0.5F * show;
         Vec3d at = this.tree.add(l.x * this.cell, (l.y + 0.5) * this.cell - sink, l.z * this.cell);
         int tint = Math.floorMod(l.x * 7 + l.z * 3 + l.y, 6) == 1 ? -863772 : -1;
         KillBlock.draw(leaves, leaves, c.cam, at, half, half, half, tint);
      }
   }

   private void drawPetals(Shapes.Ctx c, float age) {
      float in = Easing.smooth(range(age, 0.23F, 0.61F));
      float out = 1.0F - Easing.smooth(range(age, 3.6F, 5.05F));
      if (!(in * out <= 0.01F)) {
         for (int i = 0; i < 44; i++) {
            float t = range(age, 0.86F + i * 0.022F, 2.14F + i * 0.048F);
            if (!(t <= 0.0F) && !(t >= 1.0F)) {
               double a = i * 2.399963 + 5.1 * t;
               double radius = 0.27 + t * (0.88 + i % 3 * 0.17);
               Vec3d p = this.feet
                  .add(
                     Math.cos(a) * radius * this.s, (0.12 + i % 13 / 14.0) * this.h + this.s * (0.82 * t - 0.48 * t * t), Math.sin(a) * radius * this.s
                  )
                  .add(this.wind.multiply(this.s * 1.96 * t * t));
               float opacity = (float)Math.sin(t * Math.PI);
               this.petal(c, i, p, a, opacity * out);
            }
         }

         for (int i = 0; i < 29; i++) {
            float t = (float)((age * 0.4 + i * 0.618034) % 1.0);
            double a = i * 2.399963 + t * 3.2;
            double r = (0.37 + i % 7 * 0.12) * this.s;
            Vec3d p = this.tree
               .add(Math.cos(a) * r, Math.max(0.03, this.cell * (5.78 - 5.8 * t)), Math.sin(a) * r)
               .add(this.wind.multiply(t * 1.2 * this.s));
            this.petal(c, i, p, a, in * out * (float)Math.sin(t * Math.PI));
         }
      }
   }

   private void petal(Shapes.Ctx c, int i, Vec3d p, double a, float opacity) {
      int color = i % 9 == 0 ? -5131 : (i % 4 == 0 ? -2266207 : (i % 2 == 0 ? -22068 : -11034));
      c.sprite(Sprite.PETAL, p.x, p.y, p.z, this.s * (0.09F + 0.026F * (i % 4)), (float)a, Colors.fade(color, opacity));
   }

   private static float range(float age, float start, float end) {
      return Easing.clamp01((age - start) / (end - start));
   }

   @Environment(EnvType.CLIENT)
   private record Branch(int x, int y, int z, float pitch, float roll) {
   }

   @Environment(EnvType.CLIENT)
   private record Leaf(int x, int y, int z) {
   }
}
