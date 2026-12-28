package com.poppo.wifiVisuals.client.hud;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.lyrics.MediaWatcher;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class CoverArt {
   private static final int SIZE = 128;
   private static final Identifier[] SLOTS = new Identifier[]{WifiVisualsClient.id("dynamic/cover_0"), WifiVisualsClient.id("dynamic/cover_1")};
   private static String requested = "";
   private static volatile NativeImage ready;
   private static volatile boolean loading;
   private static volatile boolean failed;
   private static volatile long retryAt;
   private static int tries;
   private static String lastProblem = "";
   private static int slot = -1;
   private static Identifier current;
   private static Identifier previous;
   private static double changedAt = -10.0;

   private CoverArt() {
   }

   public static synchronized void report(String why) {
      if (why != null && !why.isBlank() && !why.equals(lastProblem)) {
         lastProblem = why;
         WifiVisualsClient.LOGGER.warn("Cover art: {}", why);
         MinecraftClient mc = MinecraftClient.getInstance();
         mc.execute(() -> {
            if (mc.inGameHud != null && mc.player != null) {
               mc.inGameHud.getChatHud().addMessage(Text.literal("§d[MoveVisuals]§7 Okładka: " + why));
            }
         });
      }
   }

   public static void update(MediaWatcher.Track t) {
      if (t != null && !t.art().isEmpty()) {
         if (!t.art().equals(requested)) {
            requested = t.art();
            tries = 0;
            failed = false;
            start(requested);
         } else if (failed && !loading && tries < 4 && System.currentTimeMillis() >= retryAt) {
            failed = false;
            start(requested);
         }
      }

      NativeImage img = ready;
      if (img != null) {
         ready = null;

         try {
            slot = (slot + 1) % SLOTS.length;
            Mc.registerLinearTexture(SLOTS[slot], img, "MoveVisuals cover");
            previous = current;
            current = SLOTS[slot];
            changedAt = Frame.time();
         } catch (Throwable e) {
            report("nie da się zrobić tekstury (" + e + ")");
         }
      }
   }

   public static boolean has() {
      return current != null;
   }

   public static void draw(DrawContext ctx, float x, float y, float size, float alpha) {
      if (current != null && !(alpha <= 0.003F)) {
         float fade = (float)Math.min(1.0, (Frame.time() - changedAt) / 0.35);
         if (previous != null && fade < 1.0F) {
            quad(ctx, previous, x, y, size, alpha);
         }

         quad(ctx, current, x, y, size, alpha * fade);
      }
   }

   private static void quad(DrawContext ctx, Identifier id, float x, float y, float size, float alpha) {
      int a = Math.max(0, Math.min(255, Math.round(alpha * 255.0F)));
      Ui.push(ctx);
      Ui.translate(ctx, x, y);
      Ui.scale(ctx, size / 128.0F, size / 128.0F);
      Gui.texture(ctx, id, 0, 0, 128, 128, a << 24 | 16777215);
      Ui.pop(ctx);
   }

   private static void start(String path) {
      tries++;
      loading = true;
      Thread loader = new Thread(() -> load(path), "wifi-cover-art");
      loader.setDaemon(true);
      loader.start();
   }

   private static void load(String file) {
      Path path = Path.of(file, new String[0]);
      boolean done = false;

      try {
         int[] px = decode(Files.readAllBytes(path));
         NativeImage img = new NativeImage(128, 128, false);
         float r = 20.48F;

         for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 128; x++) {
               int c = px[y * 128 + x];
               float dx = Math.max(0.0F, Math.max(r - (x + 0.5F), x + 0.5F - (128.0F - r)));
               float dy = Math.max(0.0F, Math.max(r - (y + 0.5F), y + 0.5F - (128.0F - r)));
               float edge = r - (float)Math.sqrt(dx * dx + dy * dy);
               float cover = Math.max(0.0F, Math.min(1.0F, edge + 0.5F));
               int a = Math.round((c >>> 24 & 0xFF) * cover);
               Mc.setArgb(img, x, y, a << 24 | c & 16777215);
            }
         }

         NativeImage old = ready;
         ready = img;
         if (old != null) {
            old.close();
         }

         done = true;
      } catch (Throwable e) {
         if (tries >= 4) {
            report("nie da się odczytać obrazka " + file + " (" + e + ")");
            done = true;
         } else {
            retryAt = System.currentTimeMillis() + 700L;
            failed = true;
         }
      } finally {
         loading = false;
         if (done) {
            try {
               Files.deleteIfExists(path);
            } catch (Exception var21) {
            }
         }
      }
   }

   private static int[] decode(byte[] data) throws Exception {
      if (isPng(data)) {
         try {
            NativeImage n = NativeImage.read(new ByteArrayInputStream(data));

            int[] var2;
            try {
               var2 = square(n);
            } catch (Throwable var5) {
               if (n != null) {
                  try {
                     n.close();
                  } catch (Throwable var4) {
                     var5.addSuppressed(var4);
                  }
               }

               throw var5;
            }

            if (n != null) {
               n.close();
            }

            return var2;
         } catch (Exception var6) {
         }
      }

      if (data.length == 0) {
         throw new IllegalArgumentException("the file is empty");
      } else {
         return CoverArt.Awt.decode(data, 128);
      }
   }

   private static boolean isPng(byte[] d) {
      return d.length > 8 && (d[0] & 255) == 137 && d[1] == 80 && d[2] == 78 && d[3] == 71;
   }

   private static int[] square(NativeImage n) {
      int w = n.getWidth();
      int h = n.getHeight();
      int side = Math.min(w, h);
      int x0 = (w - side) / 2;
      int y0 = (h - side) / 2;
      int[] out = new int[16384];
      float step = side / 128.0F;

      for (int y = 0; y < 128; y++) {
         for (int x = 0; x < 128; x++) {
            int sx0 = x0 + (int)(x * step);
            int sy0 = y0 + (int)(y * step);
            int sx1 = Math.max(sx0 + 1, x0 + (int)((x + 1) * step));
            int sy1 = Math.max(sy0 + 1, y0 + (int)((y + 1) * step));
            long a = 0L;
            long r = 0L;
            long g = 0L;
            long b = 0L;
            long cnt = 0L;

            for (int sy = sy0; sy < Math.min(sy1, y0 + side); sy++) {
               for (int sx = sx0; sx < Math.min(sx1, x0 + side); sx++) {
                  int c = Mc.argb(n, sx, sy);
                  a += c >>> 24;
                  r += c >> 16 & 0xFF;
                  g += c >> 8 & 0xFF;
                  b += c & 0xFF;
                  cnt++;
               }
            }

            if (cnt == 0L) {
               cnt = 1L;
            }

            out[y * 128 + x] = (int)(a / cnt) << 24 | (int)(r / cnt) << 16 | (int)(g / cnt) << 8 | (int)(b / cnt);
         }
      }

      return out;
   }

   @Environment(EnvType.CLIENT)
   private static final class Awt {
      static int[] decode(byte[] data, int size) throws Exception {
         BufferedImage src = ImageIO.read(new ByteArrayInputStream(data));
         if (src == null) {
            throw new IllegalArgumentException("not a picture Java can read");
         }

         int side = Math.min(src.getWidth(), src.getHeight());

         BufferedImage cur;
         for (cur = src.getSubimage((src.getWidth() - side) / 2, (src.getHeight() - side) / 2, side, side); side / 2 >= size * 2; cur = scaled(cur, side)) {
            side /= 2;
         }

         return scaled(cur, size).getRGB(0, 0, size, size, null, 0, size);
      }

      private static BufferedImage scaled(BufferedImage src, int size) {
         BufferedImage out = new BufferedImage(size, size, 2);
         Graphics2D g = out.createGraphics();
         g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
         g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
         g.drawImage(src, 0, 0, size, size, null);
         g.dispose();
         return out;
      }
   }
}
