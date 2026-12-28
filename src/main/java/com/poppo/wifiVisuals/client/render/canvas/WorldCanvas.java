package com.poppo.wifiVisuals.client.render.canvas;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.WorldItems;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.render.post.PostFx;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.Icons;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class WorldCanvas implements Canvas {
   private final Vector3f right = new Vector3f();
   private final Vector3f up = new Vector3f();
   private final Vector3f toward = new Vector3f();
   private final Matrix4f clipToWorld = new Matrix4f();
   private float ax;
   private float ay;
   private float az;
   private float unit = 0.01F;
   private float ox;
   private float oy;
   private float lift;
   private boolean upright;
   private boolean flatItems;
   private boolean throughWalls;
   private RenderLayer pill = WorldPipelines.PILL_LAYER;
   private RenderLayer pillSoft = WorldPipelines.PILL_SOFT_LAYER;
   private final Matrix3x2f m = new Matrix3x2f();
   private static final float[] ROUND_UV = new float[]{0.0F, 0.5F, 0.5F, 1.0F};
   private final float[] roundX = new float[4];
   private final float[] roundY = new float[4];
   private final Deque<Matrix3x2f> stack = new ArrayDeque();
   private final float[] alphas = new float[32];
   private int alphaDepth;
   private float alpha = 1.0F;
   private final List<WorldCanvas.Run> runs = new ArrayList();
   private final Map<RenderLayer, WorldDraw.Batch> batches = new HashMap();
   private int runCount;

   public void begin(float ax, float ay, float az, float unit, float ox, float oy) {
      this.begin(ax, ay, az, unit, ox, oy, false);
   }

   public void begin(float ax, float ay, float az, float unit, float ox, float oy, boolean upright) {
      WorldDraw.beginFrame();
      this.upright = upright;
      this.flatItems = this.throughWalls = false;
      this.pill = WorldPipelines.PILL_LAYER;
      this.pillSoft = WorldPipelines.PILL_SOFT_LAYER;
      if (upright) {
         this.right.set(WorldDraw.right());
         this.right.y = 0.0F;
         if (this.right.lengthSquared() < 1.0E-6F) {
            this.right.set(1.0F, 0.0F, 0.0F);
         }

         this.right.normalize();
         this.up.set(0.0F, 1.0F, 0.0F);
         this.toward.set(this.right).cross(this.up);
      } else {
         this.right.set(WorldDraw.right());
         this.up.set(WorldDraw.up());
         this.toward.set(WorldDraw.forward()).negate();
      }

      this.ax = ax;
      this.ay = ay;
      this.az = az;
      this.unit = unit;
      this.ox = ox;
      this.oy = oy;
      this.m.identity();
      this.stack.clear();
      this.alphaDepth = 0;
      this.alpha = 1.0F;
      this.lift = 0.0F;
   }

   public void beginPanel(float x, float y, float z, float unit, float pivotX, float pivotY, float aspect, boolean throughWalls) {
      this.begin(x, y, z, unit, pivotX, pivotY);
      this.alignToProjection(aspect);
      this.throughWalls = throughWalls;
      this.flatItems = true;
      if (throughWalls) {
         this.pill = WorldPipelines.PILL_XRAY_LAYER;
         this.pillSoft = WorldPipelines.PILL_SOFT_XRAY_LAYER;
      }
   }

   private void alignToProjection(float aspect) {
      if (Float.isFinite(aspect) && !(aspect <= 0.0F) && PostFx.hasMatrices()) {
         this.clipToWorld.set(PostFx.projection()).mul(PostFx.view()).invert();
         if (this.clipToWorld.isFinite() && !(Math.abs(this.clipToWorld.m03()) + Math.abs(this.clipToWorld.m13()) > 1.0E-4F)) {
            float ux = this.clipToWorld.m10();
            float uy = this.clipToWorld.m11();
            float uz = this.clipToWorld.m12();
            float upLength = (float)Math.sqrt(ux * ux + uy * uy + uz * uz);
            if (!(upLength < 1.0E-5F)) {
               this.up.set(ux, uy, uz).div(upLength);
               this.right.set(this.clipToWorld.m00(), this.clipToWorld.m01(), this.clipToWorld.m02()).div(aspect * upLength);
               this.toward.set(this.right).cross(this.up).normalize();
            }
         }
      }
   }

   public void lift(float units) {
      this.lift = units * this.scaleNow() * this.unit;
   }

   public void clear() {
      this.runCount = 0;
   }

   public boolean isEmpty() {
      return this.runCount == 0;
   }

   public Vector3f towardCamera() {
      return this.toward;
   }

   public void render() {
      try {
         for (int index = 0; index < this.runCount; index++) {
            WorldCanvas.Run r = (WorldCanvas.Run)this.runs.get(index);
            if (r.n != 0) {
               WorldDraw.Batch b = (WorldDraw.Batch)this.batches.computeIfAbsent(r.layer, l -> new WorldDraw.Batch(l, 16384));
               VertexConsumer vc = b.begin();

               for (int i = 0; i < r.n; i++) {
                  int o = i * 5;
                  if (r.textured) {
                     vc.vertex(r.v[o], r.v[o + 1], r.v[o + 2]).texture(r.v[o + 3], r.v[o + 4]).color(r.c[i]);
                  } else {
                     vc.vertex(r.v[o], r.v[o + 1], r.v[o + 2]).color(r.c[i]);
                  }
               }

               b.draw();
            }
         }
      } finally {
         this.clear();
      }
   }

   private WorldCanvas.Run run(RenderLayer layer, boolean textured) {
      WorldCanvas.Run last = this.runCount == 0 ? null : (WorldCanvas.Run)this.runs.get(this.runCount - 1);
      if (last != null && last.layer == layer) {
         return last;
      }

      if (this.runCount == this.runs.size()) {
         this.runs.add(new WorldCanvas.Run());
      }

      WorldCanvas.Run r = (WorldCanvas.Run)this.runs.get(this.runCount++);
      r.layer = layer;
      r.textured = textured;
      r.n = 0;
      return r;
   }

   private void vertex(WorldCanvas.Run r, float x, float y, float u, float v, int color) {
      float px = this.m.m00 * x + this.m.m10 * y + this.m.m20;
      float py = this.m.m01 * x + this.m.m11 * y + this.m.m21;
      float dx = (px - this.ox) * this.unit;
      float dy = (this.oy - py) * this.unit;
      if (r.n * 5 + 5 > r.v.length) {
         r.v = Arrays.copyOf(r.v, r.v.length * 2);
         r.c = Arrays.copyOf(r.c, r.c.length * 2);
      }

      int o = r.n * 5;
      r.v[o] = this.ax + this.right.x * dx + this.up.x * dy + this.toward.x * this.lift;
      r.v[o + 1] = this.ay + this.right.y * dx + this.up.y * dy + this.toward.y * this.lift;
      r.v[o + 2] = this.az + this.right.z * dx + this.up.z * dy + this.toward.z * this.lift;
      r.v[o + 3] = u;
      r.v[o + 4] = v;
      r.c[r.n++] = color;
   }

   private void quad(WorldCanvas.Run r, float x0, float y0, float x1, float y1, float u0, float v0, float u1, float v1, int c00, int c10, int c11, int c01) {
      this.vertex(r, x0, y0, u0, v0, c00);
      this.vertex(r, x0, y1, u0, v1, c01);
      this.vertex(r, x1, y1, u1, v1, c11);
      this.vertex(r, x1, y0, u1, v0, c10);
   }

   private int col(int c) {
      return Colors.fade(c, this.alpha);
   }

   private float scaleNow() {
      return (float)Math.sqrt(this.m.m00 * this.m.m00 + this.m.m01 * this.m.m01);
   }

   @Override
   public boolean world() {
      return true;
   }

   @Override
   public void push() {
      this.stack.push(new Matrix3x2f(this.m));
   }

   @Override
   public void pop() {
      if (!this.stack.isEmpty()) {
         this.m.set((Matrix3x2fc)this.stack.pop());
      }
   }

   @Override
   public void translate(float x, float y) {
      this.m.translate(x, y);
   }

   @Override
   public void scale(float sx, float sy) {
      this.m.scale(sx, sy);
   }

   @Override
   public void rotate(float radians) {
      this.m.rotate(radians);
   }

   @Override
   public void pushAlpha(float a) {
      if (this.alphaDepth < this.alphas.length) {
         this.alphas[this.alphaDepth++] = this.alpha;
      }

      this.alpha = this.alpha * Math.max(0.0F, Math.min(1.0F, a));
   }

   @Override
   public void popAlpha() {
      this.alpha = this.alphaDepth > 0 ? this.alphas[--this.alphaDepth] : 1.0F;
   }

   @Override
   public float alpha() {
      return this.alpha;
   }

   private void round(RenderLayer layer, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
      if (!(w <= 0.0F) && !(h <= 0.0F)) {
         r = Math.max(0.2F, Math.min(r, Math.min(w, h) / 2.0F));
         tl = this.col(tl);
         tr = this.col(tr);
         br = this.col(br);
         bl = this.col(bl);
         if ((tl | tr | br | bl) >>> 24 != 0) {
            WorldCanvas.Run run = this.run(layer, true);
            float[] xs = this.roundX;
            float[] ys = this.roundY;
            float[] us = ROUND_UV;
            xs[0] = x - r;
            xs[1] = x + r;
            xs[2] = x + w - r;
            xs[3] = x + w + r;
            ys[0] = y - r;
            ys[1] = y + r;
            ys[2] = y + h - r;
            ys[3] = y + h + r;

            for (int j = 0; j < 3; j++) {
               if (!(ys[j + 1] <= ys[j])) {
                  for (int i = 0; i < 3; i++) {
                     if (!(xs[i + 1] <= xs[i])) {
                        this.quad(
                           run,
                           xs[i],
                           ys[j],
                           xs[i + 1],
                           ys[j + 1],
                           us[i],
                           us[j],
                           us[i + 1],
                           us[j + 1],
                           bilerp(tl, tr, br, bl, x, y, w, h, xs[i], ys[j]),
                           bilerp(tl, tr, br, bl, x, y, w, h, xs[i + 1], ys[j]),
                           bilerp(tl, tr, br, bl, x, y, w, h, xs[i + 1], ys[j + 1]),
                           bilerp(tl, tr, br, bl, x, y, w, h, xs[i], ys[j + 1])
                        );
                     }
                  }
               }
            }
         }
      }
   }

   private static int bilerp(int tl, int tr, int br, int bl, float x, float y, float w, float h, float px, float py) {
      if (tl == tr && tr == br && br == bl) {
         return tl;
      }

      float fx = Math.max(0.0F, Math.min(1.0F, (px - x) / w));
      float fy = Math.max(0.0F, Math.min(1.0F, (py - y) / h));
      return Colors.lerp(Colors.lerp(tl, tr, fx), Colors.lerp(bl, br, fx), fy);
   }

   private void band(float x0, float y0, float x1, float y1, float thickness, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len = (float)Math.sqrt(dx * dx + dy * dy);
      if (!(len < 1.0E-4F)) {
         float nx = -dy / len * thickness;
         float ny = dx / len * thickness;
         WorldCanvas.Run run = this.run(this.pill, true);
         this.vertex(run, x0 + nx, y0 + ny, 0.5F, 0.0F, color);
         this.vertex(run, x0 - nx, y0 - ny, 0.5F, 1.0F, color);
         this.vertex(run, x1 - nx, y1 - ny, 0.5F, 1.0F, color);
         this.vertex(run, x1 + nx, y1 + ny, 0.5F, 0.0F, color);
      }
   }

   private void arcBand(float cx, float cy, float radius, float thickness, double a0, double a1, int color) {
      int seg = Math.max(3, (int)Math.ceil(Math.abs(a1 - a0) / (Math.PI * 2) * 48.0));
      float ro = radius + thickness;
      float ri = Math.max(0.0F, radius - thickness);
      WorldCanvas.Run run = this.run(this.pill, true);

      for (int i = 0; i < seg; i++) {
         double t0 = a0 + (a1 - a0) * i / seg;
         double t1 = a0 + (a1 - a0) * (i + 1) / seg;
         float c0 = (float)Math.cos(t0);
         float s0 = (float)Math.sin(t0);
         float c1 = (float)Math.cos(t1);
         float s1 = (float)Math.sin(t1);
         this.vertex(run, cx + c0 * ro, cy + s0 * ro, 0.5F, 0.0F, color);
         this.vertex(run, cx + c0 * ri, cy + s0 * ri, 0.5F, 1.0F, color);
         this.vertex(run, cx + c1 * ri, cy + s1 * ri, 0.5F, 1.0F, color);
         this.vertex(run, cx + c1 * ro, cy + s1 * ro, 0.5F, 0.0F, color);
      }
   }

   @Override
   public void rect(float x, float y, float w, float h, float r, int color) {
      this.round(this.pill, x, y, w, h, r, color, color, color, color);
   }

   @Override
   public void gradV(float x, float y, float w, float h, float r, int top, int bottom) {
      this.round(this.pill, x, y, w, h, r, top, top, bottom, bottom);
   }

   @Override
   public void gradH(float x, float y, float w, float h, float r, int left, int rightColor) {
      this.round(this.pill, x, y, w, h, r, left, rightColor, rightColor, left);
   }

   @Override
   public void stroke(float x, float y, float w, float h, float r, float width, int color) {
      color = this.col(color);
      if (color >>> 24 != 0 && !(w <= 0.0F) && !(h <= 0.0F)) {
         r = Math.max(0.0F, Math.min(r, Math.min(w, h) / 2.0F));
         float t = width;
         this.band(x + r, y, x + w - r, y, t, color);
         this.band(x + w, y + r, x + w, y + h - r, t, color);
         this.band(x + w - r, y + h, x + r, y + h, t, color);
         this.band(x, y + h - r, x, y + r, t, color);
         if (r > 0.05F) {
            this.arcBand(x + w - r, y + r, r, t, -Math.PI / 2, 0.0, color);
            this.arcBand(x + w - r, y + h - r, r, t, 0.0, Math.PI / 2, color);
            this.arcBand(x + r, y + h - r, r, t, Math.PI / 2, Math.PI, color);
            this.arcBand(x + r, y + r, r, t, Math.PI, Math.PI * 3.0 / 2.0, color);
         }
      }
   }

   @Override
   public void shadow(float x, float y, float w, float h, float r, float blur, int color) {
      float rr = Math.max(r, blur);
      float g = Math.max(0.0F, rr - r) * 0.5F;
      this.round(this.pillSoft, x + g, y + g, w - g * 2.0F, h - g * 2.0F, rr, color, color, color, color);
   }

   @Override
   public void innerGlow(float x, float y, float w, float h, float r, float width, int color) {
      float t = width * 0.35F;
      this.stroke(x + t, y + t, w - t * 2.0F, h - t * 2.0F, Math.max(0.0F, r - t), t, color);
   }

   @Override
   public void shine(float x, float y, float w, float h, float r) {
   }

   @Override
   public void circle(float cx, float cy, float radius, int color) {
      this.rect(cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, radius, color);
   }

   @Override
   public void circleGlow(float cx, float cy, float radius, float blur, int color) {
      this.shadow(cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, radius, blur, color);
   }

   @Override
   public void ring(float cx, float cy, float radius, float thickness, int color) {
      this.arc(cx, cy, radius, thickness, 0.0F, 1.0F, color);
   }

   @Override
   public void arc(float cx, float cy, float radius, float thickness, float startTurns, float sweepTurns, int color) {
      int c = this.col(color);
      if (c >>> 24 != 0 && !(Math.abs(sweepTurns) < 1.0E-4F)) {
         double a0 = startTurns * Math.PI * 2.0;
         double a1 = (startTurns + sweepTurns) * Math.PI * 2.0;
         this.arcBand(cx, cy, radius, thickness * 0.5F, a0, a1, c);
         if (Math.abs(sweepTurns) < 0.999F) {
            float t = thickness * 0.5F;
            this.round(
               this.pill, cx + (float)Math.cos(a0) * radius - t, cy + (float)Math.sin(a0) * radius - t, t * 2.0F, t * 2.0F, t, color, color, color, color
            );
            this.round(
               this.pill, cx + (float)Math.cos(a1) * radius - t, cy + (float)Math.sin(a1) * radius - t, t * 2.0F, t * 2.0F, t, color, color, color, color
            );
         }
      }
   }

   private float glyphs(SdfFont font, String s, float x, float baseline, float size, int color) {
      if (s != null && !s.isEmpty()) {
         color = this.col(color);
         if (color >>> 24 == 0) {
            return font.width(s, size);
         }

         WorldCanvas.Run run = this.run(WorldPipelines.sdfPlainLayer(font.texture(), this.throughWalls), true);
         float cx = x;
         char prev = 0;

         for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (prev != 0) {
               cx += font.kern(prev, ch) * size;
            }

            SdfFont.Glyph g = font.glyph(ch);
            if (g.visible()) {
               float gx0 = cx + g.pl() * size;
               float gy0 = baseline - g.pt() * size;
               this.quad(run, gx0, gy0, gx0 + g.pw() * size, gy0 + g.ph() * size, g.u0(), g.v0(), g.u1(), g.v1(), color, color, color, color);
            }

            cx += g.adv() * size;
            prev = ch;
         }

         return cx - x;
      } else {
         return 0.0F;
      }
   }

   @Override
   public float textMid(SdfFont font, String s, float x, float cy, float size, int color) {
      return this.glyphs(font, s, x, cy + font.cap() * size * 0.5F, size, color);
   }

   @Override
   public float textCenter(SdfFont font, String s, float cx, float cy, float size, int color) {
      float w = font.width(s, size);
      this.textMid(font, s, cx - w * 0.5F, cy, size, color);
      return w;
   }

   @Override
   public float textShadow(SdfFont font, String s, float x, float baseline, float size, int color) {
      float o = Math.max(0.4F, size * 0.06F);
      this.glyphs(font, s, x + o, baseline + o, size, Colors.withAlpha(0, 0.6F * Colors.alpha(color) / 255.0F));
      return this.glyphs(font, s, x, baseline, size, color);
   }

   @Override
   public void icon(String name, float x, float y, float size, int color) {
      this.iconFill(name, x, y, size, color, 1.0F);
   }

   @Override
   public void iconFill(String name, float x, float y, float size, int color, float level) {
      if (!(level <= 0.003F)) {
         color = this.col(color);
         if (color >>> 24 != 0) {
            float[] uv = Icons.uv(name);
            if (uv != null) {
               float full = size * uv[4];
               float o = (full - size) * 0.5F;
               float x0 = x - o;
               float y0 = y - o;
               float x1 = x0 + full;
               float y1 = y0 + full;
               float v0 = uv[1];
               if (level < 1.0F) {
                  float cut = y + size * (0.97F - 0.85F * level);
                  if (cut > y0) {
                     v0 = uv[1] + (uv[3] - uv[1]) * ((cut - y0) / full);
                     y0 = cut;
                  }
               }

               WorldCanvas.Run run = this.run(WorldPipelines.sdfPlainLayer(Icons.texture(), this.throughWalls), true);
               this.quad(run, x0, y0, x1, y1, uv[0], v0, uv[2], uv[3], color, color, color, color);
            }
         }
      }
   }

   @Override
   public void item(ItemStack stack, float x, float y) {
      if (stack != null && !stack.isEmpty()) {
         if (this.flatItems) {
            List<WorldItems.IconLayer> layers = WorldItems.armorIconLayers(stack);
            if (!layers.isEmpty()) {
               for (WorldItems.IconLayer layer : layers) {
                  this.itemSprite(layer.sprite(), x, y, layer.tint());
               }
            } else {
               net.minecraft.client.texture.Sprite sprite = WorldItems.iconSprite(stack);
               if (sprite != null) {
                  this.itemSprite(sprite, x, y, -1);
               } else {
                  this.icon("cube_outline", x + 1.0F, y + 1.0F, 14.0F, -2892051);
               }
            }
         } else if (!(this.alpha <= 0.5F)) {
            float cx = x + 8.0F;
            float cy = y + 8.0F;
            float px = this.m.m00 * cx + this.m.m10 * cy + this.m.m20;
            float py = this.m.m01 * cx + this.m.m11 * cy + this.m.m21;
            float dx = (px - this.ox) * this.unit;
            float dy = (this.oy - py) * this.unit;
            float size = 16.0F * this.scaleNow() * this.unit;
            WorldItems.add(
               stack,
               this.ax + this.right.x * dx + this.up.x * dy,
               this.ay + this.right.y * dx + this.up.y * dy,
               this.az + this.right.z * dx + this.up.z * dy,
               size,
               this.upright
            );
         }
      }
   }

   private void itemSprite(net.minecraft.client.texture.Sprite sprite, float x, float y, int tint) {
      WorldCanvas.Run run = this.run(WorldPipelines.skinLayer(sprite.getAtlasId(), this.throughWalls), true);
      int color = this.col(tint);
      this.quad(
         run, x, y, x + 16.0F, y + 16.0F, sprite.getMinU(), sprite.getMinV(), sprite.getMaxU(), sprite.getMaxV(), color, color, color, color
      );
   }

   @Override
   public void stackOverlay(ItemStack stack, float x, float y) {
      if (stack != null && stack.getCount() > 1 && (this.flatItems || !(this.alpha <= 0.5F))) {
         String s = String.valueOf(stack.getCount());
         float size = 7.5F;
         float w = Fonts.BOLD.width(s, size);
         float old = this.lift;
         if (!this.flatItems) {
            this.lift = old + 16.0F * this.scaleNow() * this.unit * 0.6F;
         }

         this.textShadow(Fonts.BOLD, s, x + 16.5F - w, y + 15.5F, size, -1);
         this.lift = old;
      }
   }

   @Override
   public void playerHead(Entity e, float x, float y, float size, int argb) {
      Identifier skin = Gui.skinTexture(e);
      if (skin != null) {
         int c = this.col(argb);
         if (c >>> 24 != 0) {
            WorldCanvas.Run run = this.run(WorldPipelines.skinLayer(skin, this.throughWalls), true);
            this.headFace(run, x, y, size, 8.0F, c);
            this.headFace(run, x, y, size, 40.0F, c);
         }
      }
   }

   private void headFace(WorldCanvas.Run run, float x, float y, float size, float u, int c) {
      float edge = this.flatItems ? size / 8.0F : 0.0F;
      if (this.flatItems) {
         this.quad(run, x + edge, y, x + size - edge, y + edge, (u + 1.0F) / 64.0F, 0.125F, (u + 7.0F) / 64.0F, 0.140625F, c, c, c, c);
         this.quad(run, x + edge, y + size - edge, x + size - edge, y + size, (u + 1.0F) / 64.0F, 0.234375F, (u + 7.0F) / 64.0F, 0.25F, c, c, c, c);
      }

      this.quad(
         run,
         x,
         y + edge,
         x + size,
         y + size - edge,
         u / 64.0F,
         (this.flatItems ? 9.0F : 8.0F) / 64.0F,
         (u + 8.0F) / 64.0F,
         (this.flatItems ? 15.0F : 16.0F) / 64.0F,
         c,
         c,
         c,
         c
      );
   }

   @Override
   public boolean entityModel(LivingEntity e, float x, float y, float size) {
      return false;
   }

   @Environment(EnvType.CLIENT)
   private static final class Run {
      RenderLayer layer;
      boolean textured;
      float[] v = new float[320];
      int[] c = new int[64];
      int n;
   }
}
