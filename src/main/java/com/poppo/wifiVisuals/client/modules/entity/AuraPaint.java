package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.render.world.fx.Shapes;
import com.poppo.wifiVisuals.client.render.world.fx.Sprite;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;

@Environment(EnvType.CLIENT)
final class AuraPaint {
   private static final int RING_STEPS = 56;
   private final Shapes.Ctx ctx;
   private final Vec3d feet;
   final double spread;
   private final float power;

   AuraPaint(Shapes.Ctx ctx, Vec3d feet, double spread, float power) {
      this.ctx = ctx;
      this.feet = feet;
      this.spread = spread;
      this.power = power;
   }

   Vec3d feet() {
      return this.feet;
   }

   Vec3d at(double r, double up, double a) {
      return new Vec3d(
         this.feet.x + Math.cos(a) * r * this.spread, this.feet.y + up, this.feet.z + Math.sin(a) * r * this.spread
      );
   }

   Vec3d offset(double dx, double up, double dz) {
      return new Vec3d(this.feet.x + dx * this.spread, this.feet.y + up, this.feet.z + dz * this.spread);
   }

   private int lit(int color, float alpha) {
      return Colors.withAlpha(color, Math.max(0.0F, Math.min(1.0F, alpha * this.power)) * (Colors.alpha(color) / 255.0F));
   }

   void glow(Vec3d p, float size, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         this.ctx.sprite(Sprite.GLOW, p.x, p.y, p.z, size, 0.0F, this.lit(color, alpha));
      }
   }

   void floorGlow(Vec3d p, float size, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         this.ctx.flat(Sprite.GLOW, p.x, p.y, p.z, size, 0.0F, this.lit(color, alpha));
      }
   }

   void sprite(Sprite s, Vec3d p, float size, float rot, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         this.ctx.sprite(s, p.x, p.y, p.z, size, rot, this.lit(color, alpha));
      }
   }

   void flat(Sprite s, Vec3d p, float size, float rot, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         this.ctx.flat(s, p.x, p.y, p.z, size, rot, this.lit(color, alpha));
      }
   }

   void path(Vec3d[] pts, float w0, float w1, int color, float a0, float a1) {
      int n = pts.length;

      for (int i = 0; i + 1 < n; i++) {
         float f0 = (float)i / (n - 1);
         float f1 = (float)(i + 1) / (n - 1);
         this.ctx
            .ribbon(pts[i], pts[i + 1], w0 + (w1 - w0) * f0, w0 + (w1 - w0) * f1, this.lit(color, a0 + (a1 - a0) * f0), this.lit(color, a0 + (a1 - a0) * f1));
      }
   }

   void line(Vec3d a, Vec3d b, float width, int color, float alpha) {
      int c = this.lit(color, alpha);
      this.ctx.ribbon(a, b, width, width, c, c);
   }

   void flatLine(Vec3d a, Vec3d b, float width, int color, float alpha) {
      int c = this.lit(color, alpha);
      this.ctx.groundLine(a.x, a.z, b.x, b.z, a.y, width, width, c, c);
   }

   void ring(double up, double r, float width, int color, float alpha) {
      this.arc(up, r, 0.0, Math.PI * 2, width, color, alpha);
   }

   void arc(double up, double r, double a0, double a1, float width, int color, float alpha) {
      if (!(alpha <= 0.004F) && !(r <= 0.0)) {
         int c = this.lit(color, alpha);
         int steps = Math.max(3, (int)Math.ceil(56.0 * Math.abs(a1 - a0) / (Math.PI * 2)));
         Vec3d prev = this.at(r, up, a0);

         for (int i = 1; i <= steps; i++) {
            Vec3d next = this.at(r, up, a0 + (a1 - a0) * i / steps);
            this.ctx.groundLine(prev.x, prev.z, next.x, next.z, prev.y, width, width, c, c);
            prev = next;
         }
      }
   }

   void gem(Vec3d c, float width, float tall, float spin, float lean, int color, float alpha) {
      if (!(alpha <= 0.004F)) {
         double cl = Math.cos(lean);
         double sl = Math.sin(lean);
         double ux = sl;
         double uy = cl;
         Vec3d top = new Vec3d(c.x + ux * width * tall, c.y + uy * width * tall, c.z);
         Vec3d bottom = new Vec3d(c.x - ux * width * tall * 0.62, c.y - uy * width * tall * 0.62, c.z);
         Vec3d[] mid = new Vec3d[4];

         for (int i = 0; i < 4; i++) {
            double a = spin + i * Math.PI / 2.0;
            double sx = Math.cos(a) * width;
            double sz = Math.sin(a) * width;
            mid[i] = new Vec3d(c.x + sx * cl, c.y - sx * sl, c.z + sz);
         }

         int tip = this.lit(Colors.mixWhite(color, 0.55F), alpha * 0.55F);
         int side = this.lit(color, alpha * 0.32F);
         int low = this.lit(color, alpha * 0.18F);

         for (int i = 0; i < 4; i++) {
            Vec3d a = mid[i];
            Vec3d b = mid[(i + 1) % 4];
            this.ctx.glowQuad(top, a, b, top, tip, side, side, tip);
            this.ctx.glowQuad(bottom, b, a, bottom, low, side, side, low);
         }

         int edge = this.lit(Colors.mixWhite(color, 0.4F), alpha * 0.8F);
         float w = width * 0.07F;

         for (int i = 0; i < 4; i++) {
            this.ctx.ribbon(top, mid[i], w, w, edge, edge);
            this.ctx.ribbon(mid[i], mid[(i + 1) % 4], w, w, edge, edge);
         }
      }
   }
}
