package com.poppo.wifiVisuals.client.render.ui;

import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.font.LineMetrics;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferByte;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class PixelFontSdf {
   public static final int EM = 10;
   public static final int PX = 4;
   public static final int SPREAD = 6;
   private static final int PAD = 6;
   private static final int SS = 4;

   private PixelFontSdf() {
   }

   private static int[] charset() {
      List<Integer> out = new ArrayList();
      int[][] ranges = new int[][]{
         {32, 126},
         {160, 383},
         {880, 1023},
         {1024, 1279},
         {8208, 8231},
         {8240, 8286},
         {8364, 8364},
         {8482, 8482},
         {8592, 8595},
         {9733, 9734},
         {9825, 9829},
         {9834, 9835}
      };

      for (int[] r : ranges) {
         for (int c = r[0]; c <= r[1]; c++) {
            out.add(c);
         }
      }

      int[] a = new int[out.size()];

      for (int i = 0; i < a.length; i++) {
         a[i] = (Integer)out.get(i);
      }

      return a;
   }

   public static PixelFontSdf.Atlas build(List<? extends PixelFontSdf.Source> sources, int atlasW, int atlasH) {
      Map<Integer, PixelFontSdf.Glyph> claimed = new LinkedHashMap();
      Map<Integer, Float> spaces = new LinkedHashMap();
      int[] wanted = null;

      for (PixelFontSdf.Source src : sources) {
         if (src instanceof PixelFontSdf.Sheet s) {
            int rows = s.chars.length;
            if (rows != 0 && s.chars[0].length != 0) {
               int perRow = s.chars[0].length;
               int cw = s.width / perRow;
               int ch = s.height / rows;
               if (cw > 0 && ch > 0) {
                  for (int r = 0; r < rows; r++) {
                     for (int c = 0; c < Math.min(perRow, s.chars[r].length); c++) {
                        int cp = s.chars[r][c];
                        if (cp != 0 && cp != 32 && !claimed.containsKey(cp)) {
                           PixelFontSdf.Glyph g = measure(s, c * cw, r * ch, cw, ch);
                           if (g != null) {
                              g.cp = cp;
                              claimed.put(cp, g);
                           }
                        }
                     }
                  }
               }
            }
         } else if (src instanceof PixelFontSdf.Outline o) {
            if (wanted == null) {
               wanted = charset();
            }

            for (int cp : wanted) {
               if (!claimed.containsKey(cp) && !spaces.containsKey(cp) && o.has(cp)) {
                  PixelFontSdf.Glyph g = outline(o, cp);
                  if (g != null) {
                     if (g.field == null) {
                        spaces.put(cp, g.adv);
                     } else {
                        claimed.put(cp, g);
                     }
                  }
               }
            }
         }
      }

      List<PixelFontSdf.Glyph> byNeed = new ArrayList(claimed.values());
      byNeed.sort(Comparator.comparingInt(g -> rank(g.cp)).thenComparingInt(g -> g.cp));
      List<PixelFontSdf.Glyph> chosen = new ArrayList();
      long budget = (long)((double)atlasW * atlasH * 0.93);
      long used = 0L;

      for (PixelFontSdf.Glyph g : byNeed) {
         long area = (long)(g.w + 1) * (g.h + 1);
         if (used + area > budget) {
            break;
         }

         used += area;
         chosen.add(g);
      }

      chosen.sort(Comparator.comparingInt(g -> -g.h).thenComparingInt(g -> g.cp));
      byte[] alpha = new byte[atlasW * atlasH];
      Map<Integer, float[]> glyphs = new LinkedHashMap();
      int penX = 1;
      int penY = 1;
      int shelf = 0;
      float unit = 40.0F;

      for (PixelFontSdf.Glyph g : chosen) {
         if (penX + g.w + 1 > atlasW) {
            penX = 1;
            penY += shelf + 1;
            shelf = 0;
         }

         if (penY + g.h + 1 > atlasH) {
            break;
         }

         g.ax = penX;
         g.ay = penY;
         penX += g.w + 1;
         shelf = Math.max(shelf, g.h);
         if (g.field != null) {
            for (int y = 0; y < g.h; y++) {
               System.arraycopy(g.field, y * g.w, alpha, (g.ay + y) * atlasW + g.ax, g.w);
            }
         } else {
            render(g, alpha, atlasW);
         }

         glyphs.put(
            g.cp,
            new float[]{
               g.adv,
               g.left,
               g.top,
               g.w / unit,
               g.h / unit,
               (float)g.ax / atlasW,
               (float)g.ay / atlasH,
               (float)(g.ax + g.w) / atlasW,
               (float)(g.ay + g.h) / atlasH
            }
         );
      }

      for (Entry<Integer, Float> e : spaces.entrySet()) {
         glyphs.putIfAbsent((Integer)e.getKey(), new float[]{(Float)e.getValue()});
      }

      return new PixelFontSdf.Atlas(atlasW, atlasH, alpha, glyphs);
   }

   private static int rank(int cp) {
      if (cp < 1536) {
         return 0;
      } else if ((cp < 8192 || cp >= 8304) && (cp < 9728 || cp >= 9984)) {
         return cp >= 8192 && cp < 10240 ? 2 : 3;
      } else {
         return 1;
      }
   }

   private static PixelFontSdf.Glyph measure(PixelFontSdf.Sheet s, int x0, int y0, int cw, int ch) {
      int cols = 0;
      int rowMin = ch;
      int rowMax = -1;

      for (int y = 0; y < ch; y++) {
         for (int x = 0; x < cw; x++) {
            if (s.on[(y0 + y) * s.width + x0 + x]) {
               cols = Math.max(cols, x + 1);
               rowMin = Math.min(rowMin, y);
               rowMax = Math.max(rowMax, y);
            }
         }
      }

      if (rowMax < 0) {
         return null;
      }

      PixelFontSdf.Glyph g = new PixelFontSdf.Glyph();
      g.sheet = s;
      g.x0 = x0;
      g.y0 = y0;
      g.cw = cw;
      g.ch = ch;
      g.cols = cols;
      g.rowMin = rowMin;
      g.px = s.glyphHeight / ch;
      g.w = (int)Math.ceil(cols * g.px * 4.0F) + 12;
      g.h = (int)Math.ceil((rowMax - rowMin + 1) * g.px * 4.0F) + 12;
      float unit = 40.0F;
      g.adv = ((int)(0.5F + cols * g.px) + 1) / 10.0F;
      g.left = -6.0F / unit;
      g.top = (s.ascent - rowMin * g.px) / 10.0F + 6.0F / unit;
      return g;
   }

   private static void render(PixelFontSdf.Glyph c, byte[] alpha, int atlasW) {
      PixelFontSdf.Sheet s = c.sheet;
      float toSheet = 1.0F / (4.0F * c.px);
      int reach = (int)Math.ceil(6.0F * toSheet) + 1;

      for (int ay = 0; ay < c.h; ay++) {
         float py = (ay + 0.5F - 6.0F) * toSheet + c.rowMin;
         int cy = (int)Math.floor(py);

         for (int ax = 0; ax < c.w; ax++) {
            float px = (ax + 0.5F - 6.0F) * toSheet;
            int cx = (int)Math.floor(px);
            boolean inside = lit(c, cx, cy);
            float best = (float)reach * reach;

            for (int j = cy - reach; j <= cy + reach; j++) {
               float dy = Math.max(0.0F, Math.max(j - py, py - (j + 1)));
               if (!(dy * dy >= best)) {
                  for (int i = cx - reach; i <= cx + reach; i++) {
                     if (lit(c, i, j) != inside) {
                        float dx = Math.max(0.0F, Math.max(i - px, px - (i + 1)));
                        float d = dx * dx + dy * dy;
                        if (d < best) {
                           best = d;
                        }
                     }
                  }
               }
            }

            float dist = (float)Math.sqrt(best) / toSheet;
            float v = 0.5F + (inside ? dist : -dist) / 12.0F;
            alpha[(c.ay + ay) * atlasW + c.ax + ax] = (byte)Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
         }
      }
   }

   private static boolean lit(PixelFontSdf.Glyph c, int x, int y) {
      return x >= 0 && y >= 0 && x < c.cw && y < c.ch ? c.sheet.on[(c.y0 + y) * c.sheet.width + c.x0 + x] : false;
   }

   private static PixelFontSdf.Glyph outline(PixelFontSdf.Outline o, int cp) {
      GlyphVector gv = o.font.createGlyphVector(o.frc, new String(Character.toChars(cp)));
      Shape shape = gv.getOutline();
      Rectangle2D b = shape.getBounds2D();
      float fine = 16.0F;
      float unitFine = fine * 10.0F;
      PixelFontSdf.Glyph g = new PixelFontSdf.Glyph();
      g.cp = cp;
      g.adv = gv.getGlyphMetrics(0).getAdvance() / unitFine;
      if (!b.isEmpty() && !(b.getWidth() < 0.5) && !(b.getHeight() < 0.5)) {
         int pad = 24;
         g.w = (int)Math.ceil((b.getWidth() + pad * 2) / 4.0);
         g.h = (int)Math.ceil((b.getHeight() + pad * 2) / 4.0);
         int mw = g.w * 4;
         int mh = g.h * 4;
         BufferedImage img = new BufferedImage(mw, mh, 10);
         Graphics2D g2 = img.createGraphics();
         g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
         g2.translate(pad - b.getX(), pad - b.getY());
         g2.fill(shape);
         g2.dispose();
         byte[] px = ((DataBufferByte)img.getRaster().getDataBuffer()).getData();
         boolean[] on = new boolean[mw * mh];

         for (int i = 0; i < on.length; i++) {
            on[i] = (px[i] & 255) >= 128;
         }

         float[] inside = edt(on, mw, mh, true);
         float[] outside = edt(on, mw, mh, false);
         g.field = new byte[g.w * g.h];

         for (int y = 0; y < g.h; y++) {
            for (int x = 0; x < g.w; x++) {
               int fx = x * 4 + 2;
               int fy = y * 4 + 2;
               int i = fy * mw + fx;
               float d = on[i] ? (float)Math.sqrt(outside[i]) - 0.5F : -((float)Math.sqrt(inside[i]) - 0.5F);
               float v = 0.5F + d / 4.0F / 12.0F;
               g.field[y * g.w + x] = (byte)Math.round(Math.max(0.0F, Math.min(1.0F, v)) * 255.0F);
            }
         }

         g.left = (float)(b.getX() - pad) / unitFine + o.shiftX / 10.0F;
         g.top = (float)(-(b.getY() - pad)) / unitFine - o.shiftY / 10.0F;
         return g;
      } else {
         return g;
      }
   }

   private static float[] edt(boolean[] on, int w, int h, boolean towardsOn) {
      float INF = 1.0E12F;
      float[] f = new float[w * h];

      for (int i = 0; i < f.length; i++) {
         f[i] = on[i] == towardsOn ? 0.0F : 1.0E12F;
      }

      float[] col = new float[Math.max(w, h)];
      float[] out = new float[Math.max(w, h)];
      int[] v = new int[Math.max(w, h)];
      float[] z = new float[Math.max(w, h) + 1];

      for (int x = 0; x < w; x++) {
         for (int y = 0; y < h; y++) {
            col[y] = f[y * w + x];
         }

         pass(col, h, out, v, z);

         for (int y = 0; y < h; y++) {
            f[y * w + x] = out[y];
         }
      }

      for (int y = 0; y < h; y++) {
         System.arraycopy(f, y * w, col, 0, w);
         pass(col, w, out, v, z);
         System.arraycopy(out, 0, f, y * w, w);
      }

      return f;
   }

   private static void pass(float[] f, int n, float[] d, int[] v, float[] z) {
      int k = 0;
      v[0] = 0;
      z[0] = -Float.MAX_VALUE;
      z[1] = Float.MAX_VALUE;

      for (int q = 1; q < n; q++) {
         float s;
         for (s = (f[q] + q * q - (f[v[k]] + v[k] * v[k])) / (2.0F * q - 2.0F * v[k]);
            s <= z[k];
            s = (f[q] + q * q - (f[v[k]] + v[k] * v[k])) / (2.0F * q - 2.0F * v[k])
         ) {
            k--;
         }

         v[++k] = q;
         z[k] = s;
         z[k + 1] = Float.MAX_VALUE;
      }

      k = 0;

      for (int q = 0; q < n; q++) {
         while (z[k + 1] < q) {
            k++;
         }

         float dq = q - v[k];
         d[q] = dq * dq + f[v[k]];
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Atlas {
      public final int width;
      public final int height;
      public final byte[] alpha;
      public final Map<Integer, float[]> glyphs;

      Atlas(int width, int height, byte[] alpha, Map<Integer, float[]> glyphs) {
         this.width = width;
         this.height = height;
         this.alpha = alpha;
         this.glyphs = glyphs;
      }
   }

   @Environment(EnvType.CLIENT)
   private static final class Glyph {
      int cp;
      int w;
      int h;
      int ax;
      int ay;
      float adv;
      float left;
      float top;
      PixelFontSdf.Sheet sheet;
      int x0;
      int y0;
      int cw;
      int ch;
      int cols;
      int rowMin;
      float px;
      byte[] field;
   }

   @Environment(EnvType.CLIENT)
   public static final class Outline implements PixelFontSdf.Source {
      final Font font;
      final float shiftX;
      final float shiftY;
      final Set<Integer> skip;
      final FontRenderContext frc = new FontRenderContext(new AffineTransform(), false, true);

      public Outline(Font base, float size, float shiftX, float shiftY, Set<Integer> skip) {
         FontRenderContext probe = new FontRenderContext(new AffineTransform(), false, true);
         LineMetrics lm = base.deriveFont(1.0F).getLineMetrics("Hg", probe);
         float unit = Math.max(0.3F, lm.getAscent() + lm.getDescent());
         this.font = base.deriveFont(size / unit * 4.0F * 4.0F);
         this.shiftX = shiftX;
         this.shiftY = shiftY;
         this.skip = (Set<Integer>)(skip == null ? new HashSet() : skip);
      }

      boolean has(int cp) {
         return !this.skip.contains(cp) && this.font.canDisplay(cp);
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Sheet implements PixelFontSdf.Source {
      final int width;
      final int height;
      final boolean[] on;
      final int[][] chars;
      final float glyphHeight;
      final int ascent;

      public Sheet(int width, int height, boolean[] on, int[][] chars, float glyphHeight, int ascent) {
         this.width = width;
         this.height = height;
         this.on = on;
         this.chars = chars;
         this.glyphHeight = glyphHeight;
         this.ascent = ascent;
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Source {
   }
}
