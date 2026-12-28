package com.poppo.wifiVisuals.client.render.ui;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.modules.world.ColorGrading;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Language;
import net.minecraft.text.Text;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.StringVisitable;
import net.minecraft.text.OrderedText;

@Environment(EnvType.CLIENT)
public final class Ui {
   private static final float[] ALPHA_STACK = new float[64];
   private static int alphaDepth;
   private static float alpha = 1.0F;
   private static boolean vividHud;

   private Ui() {
   }

   public static void pushAlpha(float a) {
      ALPHA_STACK[alphaDepth++] = alpha;
      alpha = alpha * Math.max(0.0F, Math.min(1.0F, a));
   }

   public static void popAlpha() {
      if (alphaDepth > 0) {
         alpha = ALPHA_STACK[--alphaDepth];
      }
   }

   public static float alpha() {
      return alpha;
   }

   public static void resetState() {
      alpha = 1.0F;
      alphaDepth = 0;
      vividHud = false;
      Gui.reset();
   }

   public static void pushScissor(DrawContext ctx, float x, float y, float w, float h) {
      Gui.pushScissor(ctx, x, y, w, h);
   }

   public static void popScissor(DrawContext ctx) {
      Gui.popScissor(ctx);
   }

   public static void push(DrawContext ctx) {
      Gui.push(ctx);
   }

   public static void pop(DrawContext ctx) {
      Gui.pop(ctx);
   }

   public static void translate(DrawContext ctx, float x, float y) {
      Gui.translate(ctx, x, y);
   }

   public static void scale(DrawContext ctx, float sx, float sy) {
      Gui.scale(ctx, sx, sy);
   }

   public static void scale(DrawContext ctx, float s) {
      Gui.scale(ctx, s, s);
   }

   public static void rotate(DrawContext ctx, float radians) {
      Gui.rotate(ctx, radians);
   }

   private static int col(int c) {
      if (vividHud) {
         c = ColorGrading.vividHudColor(c);
      }

      return alpha >= 0.999F ? c : Colors.fade(c, alpha);
   }

   public static boolean setVividHud(boolean vivid) {
      boolean previous = vividHud;
      vividHud = vivid;
      return previous;
   }

   private static void shape(
      DrawContext ctx, float x, float y, float w, float h, float r, int mode, float param, float pad, float ex, float ey, int tl, int tr, int br, int bl
   ) {
      if (!(w <= 0.0F) && !(h <= 0.0F)) {
         tl = col(tl);
         tr = col(tr);
         br = col(br);
         bl = col(bl);
         if ((tl | tr | br | bl) >>> 24 != 0) {
            float x0 = x - pad;
            float y0 = y - pad;
            float x1 = x + w + pad;
            float y1 = y + h + pad;
            Gui.shape(ctx, x0, y0, x1, y1, x + w * 0.5F, y + h * 0.5F, w * 0.5F, h * 0.5F, Math.max(0.0F, r), mode, param, ex, ey, tl, tr, br, bl);
         }
      }
   }

   public static void rect(DrawContext ctx, float x, float y, float w, float h, float r, int color) {
      shape(ctx, x, y, w, h, r, 0, 0.0F, 1.0F, 0.0F, 0.0F, color, color, color, color);
   }

   public static void menuBackdrop(
      DrawContext ctx, float x, float y, float w, float h, int style, float dim, long millis, float hue, float saturation, float brightness, boolean rainbow
   ) {
      int encoded = Math.round(alpha * 255.0F) << 24 | (int)millis & 16777215;
      int palette = style * 512 + (rainbow ? 256 : 0) + Math.round(brightness * 255.0F);
      Gui.shape(
         ctx,
         x,
         y,
         x + w,
         y + h,
         x + w * 0.5F,
         y + h * 0.5F,
         w * 0.5F,
         h * 0.5F,
         dim,
         6,
         palette / 8.0F,
         hue * 2.0F - 1.0F,
         saturation * 2.0F - 1.0F,
         encoded,
         encoded,
         encoded,
         encoded
      );
   }

   public static void profileLandscape(DrawContext ctx, float x, float y, float w, float h, int scene, long millis) {
      menuBackdrop(ctx, x, y, w, h, 7, 0.0F, millis, 0.0F, 0.0F, scene / 255.0F, false);
   }

   public static void rect4(DrawContext ctx, float x, float y, float w, float h, float r, int tl, int tr, int br, int bl) {
      shape(ctx, x, y, w, h, r, 0, 0.0F, 1.0F, 0.0F, 0.0F, tl, tr, br, bl);
   }

   public static void gradV(DrawContext ctx, float x, float y, float w, float h, float r, int top, int bottom) {
      shape(ctx, x, y, w, h, r, 0, 0.0F, 1.0F, 0.0F, 0.0F, top, top, bottom, bottom);
   }

   public static void gradH(DrawContext ctx, float x, float y, float w, float h, float r, int left, int right) {
      shape(ctx, x, y, w, h, r, 0, 0.0F, 1.0F, 0.0F, 0.0F, left, right, right, left);
   }

   public static void stroke(DrawContext ctx, float x, float y, float w, float h, float r, float width, int color) {
      shape(ctx, x, y, w, h, r, 1, width, 1.0F, 0.0F, 0.0F, color, color, color, color);
   }

   public static void stroke4(DrawContext ctx, float x, float y, float w, float h, float r, float width, int tl, int tr, int br, int bl) {
      shape(ctx, x, y, w, h, r, 1, width, 1.0F, 0.0F, 0.0F, tl, tr, br, bl);
   }

   public static void shadow(DrawContext ctx, float x, float y, float w, float h, float r, float blur, int color) {
      shape(ctx, x, y, w, h, r, 2, blur, blur * 1.6F + 1.0F, 0.0F, 0.0F, color, color, color, color);
   }

   public static void innerGlow(DrawContext ctx, float x, float y, float w, float h, float r, float width, int color) {
      shape(ctx, x, y, w, h, r, 3, width, 1.0F, 0.0F, 0.0F, color, color, color, color);
   }

   public static void shine(DrawContext ctx, float x, float y, float w, float h, float r, float centre, float half, float slant, int color) {
      if (!(centre <= -2.0F) && !(centre >= 2.0F)) {
         shape(
            ctx,
            x,
            y,
            w,
            h,
            r,
            5,
            (centre + 2.0F) * 128.0F,
            1.0F,
            Math.max(0.003F, Math.min(1.0F, half)),
            Math.max(0.0F, Math.min(1.0F, slant)),
            color,
            color,
            color,
            color
         );
      }
   }

   public static void circle(DrawContext ctx, float cx, float cy, float radius, int color) {
      shape(ctx, cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, radius, 0, 0.0F, 1.0F, 0.0F, 0.0F, color, color, color, color);
   }

   public static void circleGlow(DrawContext ctx, float cx, float cy, float radius, float blur, int color) {
      shadow(ctx, cx - radius, cy - radius, radius * 2.0F, radius * 2.0F, radius, blur, color);
   }

   public static void ring(DrawContext ctx, float cx, float cy, float radius, float thickness, int color) {
      arc(ctx, cx, cy, radius, thickness, 0.0F, 1.0F, color);
   }

   public static void arc(DrawContext ctx, float cx, float cy, float radius, float thickness, float startTurns, float sweepTurns, int color) {
      float e = radius + thickness;
      float start = startTurns * 2.0F;
      start -= 2.0F * (float)Math.floor((start + 1.0F) / 2.0F);
      shape(ctx, cx - e, cy - e, e * 2.0F, e * 2.0F, radius, 4, thickness, 1.0F, start, Math.max(0.0F, Math.min(1.0F, sweepTurns)), color, color, color, color);
   }

   public static void line(DrawContext ctx, float x0, float y0, float x1, float y1, float width, int color) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len = (float)Math.sqrt(dx * dx + dy * dy);
      if (!(len < 0.001F)) {
         push(ctx);
         translate(ctx, x0, y0);
         rotate(ctx, (float)Math.atan2(dy, dx));
         rect(ctx, -width * 0.5F, -width * 0.5F, len + width, width, width * 0.5F, color);
         pop(ctx);
      }
   }

   public static void lineGrad(DrawContext ctx, float x0, float y0, float x1, float y1, float width, int c0, int c1) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float len = (float)Math.sqrt(dx * dx + dy * dy);
      if (!(len < 0.001F)) {
         push(ctx);
         translate(ctx, x0, y0);
         rotate(ctx, (float)Math.atan2(dy, dx));
         gradH(ctx, -width * 0.5F, -width * 0.5F, len + width, width, width * 0.5F, c0, c1);
         pop(ctx);
      }
   }

   private static float edgeFor(float size) {
      float px = size * (float)MinecraftClient.getInstance().getWindow().getScaleFactor();
      if (px < 11.0F) {
         return 0.455F;
      } else {
         return px < 16.0F ? 0.475F : 0.5F;
      }
   }

   public static float width(SdfFont font, String s, float size) {
      return font.width(s, size);
   }

   public static float text(DrawContext ctx, SdfFont font, String s, float x, float baseline, float size, int color) {
      return glyphs(ctx, font, s, x, baseline, size, color, color, edgeFor(size), 0.0F);
   }

   public static float textGrad(DrawContext ctx, SdfFont font, String s, float x, float baseline, float size, int left, int right) {
      return glyphs(ctx, font, s, x, baseline, size, left, right, edgeFor(size), 0.0F);
   }

   public static float textMid(DrawContext ctx, SdfFont font, String s, float x, float cy, float size, int color) {
      return text(ctx, font, s, x, cy + font.cap() * size * 0.5F, size, color);
   }

   public static float textMidGrad(DrawContext ctx, SdfFont font, String s, float x, float cy, float size, int left, int right) {
      return textGrad(ctx, font, s, x, cy + font.cap() * size * 0.5F, size, left, right);
   }

   public static float textCenter(DrawContext ctx, SdfFont font, String s, float cx, float cy, float size, int color) {
      float w = font.width(s, size);
      textMid(ctx, font, s, cx - w * 0.5F, cy, size, color);
      return w;
   }

   public static boolean needsGameFont(SdfFont font, Text text) {
      Object plain = net.minecraft.text.Style.EMPTY.getFont();
      return text.visit((style, s) -> {
         if (!Objects.equals(style.getFont(), plain)) {
            return Optional.of(Boolean.TRUE);
         }

         int i = 0;

         while (i < s.length()) {
            int cp = s.codePointAt(i);
            i += Character.charCount(cp);
            if (cp == 167 || !Character.isWhitespace(cp) && !font.has(cp)) {
               return Optional.of(Boolean.TRUE);
            }
         }

         return Optional.empty();
      }, net.minecraft.text.Style.EMPTY).isPresent();
   }

   public static void gameTextMid(DrawContext ctx, SdfFont font, Text text, float x, float cy, float size, float maxWidth, int color) {
      TextRenderer tr = MinecraftClient.getInstance().textRenderer;
      if (tr != null) {
         int a = Math.round((color >>> 24 & 0xFF) * alpha());
         if (a >= 5) {
            float k = font.cap() * size / 7.0F;
            int max = (int)Math.floor(maxWidth / k);
            StringVisitable shown = text;
            if (tr.getWidth(text) > max) {
               shown = StringVisitable.concat(new StringVisitable[]{tr.trimToWidth(text, Math.max(0, max - tr.getWidth("..."))), StringVisitable.plain("...")});
            }

            OrderedText line = Language.getInstance().reorder(shown);
            push(ctx);
            translate(ctx, x, cy - 3.5F * k);
            scale(ctx, k, k);
            ctx.drawText(tr, line, 0, 0, a << 24 | color & 16777215, false);
            pop(ctx);
         }
      }
   }

   public static float textRight(DrawContext ctx, SdfFont font, String s, float right, float cy, float size, int color) {
      float w = font.width(s, size);
      textMid(ctx, font, s, right - w, cy, size, color);
      return w;
   }

   public static float textGlow(DrawContext ctx, SdfFont font, String s, float x, float baseline, float size, int color, int glow) {
      glyphs(ctx, font, s, x, baseline, size, glow, glow, 0.5F, 0.32F);
      return text(ctx, font, s, x, baseline, size, color);
   }

   public static float textShadow(DrawContext ctx, SdfFont font, String s, float x, float baseline, float size, int color) {
      float o = Math.max(0.4F, size * 0.06F);
      glyphs(ctx, font, s, x + o, baseline + o, size, -1728053248, -1728053248, 0.5F, 0.18F);
      return text(ctx, font, s, x, baseline, size, color);
   }

   private static float glyphs(DrawContext ctx, SdfFont font, String s, float x, float baseline, float size, int left, int right, float edge, float softness) {
      if (s != null && !s.isEmpty()) {
         left = col(left);
         right = col(right);
         if ((left | right) >>> 24 == 0) {
            return font.width(s, size);
         }

         int n = s.length();
         float[] quads = new float[n * 8];
         int[] colors = new int[n * 2];
         float total = left == right ? 0.0F : font.width(s, size);
         float cx = x;
         float minX = Float.MAX_VALUE;
         float minY = Float.MAX_VALUE;
         float maxX = -Float.MAX_VALUE;
         float maxY = -Float.MAX_VALUE;
         int count = 0;
         char prev = 0;

         for (int i = 0; i < n; i++) {
            char c = s.charAt(i);
            if (prev != 0) {
               cx += font.kern(prev, c) * size;
            }

            SdfFont.Glyph g = font.glyph(c);
            if (g.visible()) {
               float gx0 = cx + g.pl() * size;
               float gy0 = baseline - g.pt() * size;
               float gx1 = gx0 + g.pw() * size;
               float gy1 = gy0 + g.ph() * size;
               int q = count * 8;
               quads[q] = gx0;
               quads[q + 1] = gy0;
               quads[q + 2] = gx1;
               quads[q + 3] = gy1;
               quads[q + 4] = g.u0();
               quads[q + 5] = g.v0();
               quads[q + 6] = g.u1();
               quads[q + 7] = g.v1();
               if (total > 0.0F) {
                  colors[count * 2] = Colors.lerp(left, right, (gx0 - x) / total);
                  colors[count * 2 + 1] = Colors.lerp(left, right, (gx1 - x) / total);
               } else {
                  colors[count * 2] = left;
                  colors[count * 2 + 1] = left;
               }

               minX = Math.min(minX, gx0);
               minY = Math.min(minY, gy0);
               maxX = Math.max(maxX, gx1);
               maxY = Math.max(maxY, gy1);
               count++;
            }

            cx += g.adv() * size;
            prev = c;
         }

         if (count > 0) {
            Gui.glyphs(ctx, font.texture(), quads, colors, count, Math.round(edge * 1000.0F), Math.round(softness * 1000.0F), minX, minY, maxX, maxY);
         }

         return cx - x;
      } else {
         return 0.0F;
      }
   }

   public static String ellipsize(SdfFont font, String s, float size, float maxWidth) {
      if (s == null) {
         return "";
      }

      if (font.width(s, size) <= maxWidth) {
         return s;
      }

      String dots = "…";
      float dw = font.width(dots, size);
      int end = s.length();

      while (end > 0 && font.width(s.substring(0, end), size) + dw > maxWidth) {
         end--;
      }

      return s.substring(0, end).stripTrailing() + dots;
   }

   public static List<String> wrap(SdfFont font, String s, float size, float maxWidth) {
      List<String> lines = new ArrayList();
      if (s != null && !s.isEmpty()) {
         StringBuilder line = new StringBuilder();

         for (String word : s.split(" ")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate, size) > maxWidth && !line.isEmpty()) {
               lines.add(line.toString());
               line = new StringBuilder(word);
            } else {
               line = new StringBuilder(candidate);
            }
         }

         if (!line.isEmpty()) {
            lines.add(line.toString());
         }

         return lines;
      } else {
         return lines;
      }
   }

   public static void icon(DrawContext ctx, String name, float x, float y, float size, int color) {
      iconImpl(ctx, name, x, y, size, color, 0.5F, 0.0F);
   }

   public static void iconGlow(DrawContext ctx, String name, float x, float y, float size, int color, int glow) {
      iconImpl(ctx, name, x, y, size, glow, 0.5F, 0.3F);
      iconImpl(ctx, name, x, y, size, color, 0.5F, 0.0F);
   }

   private static void iconImpl(DrawContext ctx, String name, float x, float y, float size, int color, float edge, float soft) {
      color = col(color);
      if (color >>> 24 != 0) {
         float[] uv = Icons.uv(name);
         if (uv != null) {
            float full = size * uv[4];
            float o = (full - size) * 0.5F;
            float x0 = x - o;
            float y0 = y - o;
            float x1 = x0 + full;
            float y1 = y0 + full;
            float[] quads = new float[]{x0, y0, x1, y1, uv[0], uv[1], uv[2], uv[3]};
            int[] colors = new int[]{color, color};
            Gui.glyphs(ctx, Icons.texture(), quads, colors, 1, Math.round(edge * 1000.0F), Math.round(soft * 1000.0F), x0, y0, x1, y1);
         }
      }
   }

   public static boolean hover(double mx, double my, float x, float y, float w, float h) {
      return mx >= x && my >= y && mx < x + w && my < y + h;
   }
}
