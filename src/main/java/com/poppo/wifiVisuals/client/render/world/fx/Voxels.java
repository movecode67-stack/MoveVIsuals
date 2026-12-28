package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.compat.MobRender;
import com.poppo.wifiVisuals.client.core.util.Colors;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.world.LightType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.Resource;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.network.AbstractClientPlayerEntity;

@Environment(EnvType.CLIENT)
public final class Voxels {
   private static final Map<Identifier, Voxels.Img> CACHE = new LinkedHashMap<Identifier, Voxels.Img>(16, 0.75F, true) {
      protected boolean removeEldestEntry(Entry<Identifier, Voxels.Img> eldest) {
         return this.size() > 24;
      }
   };
   private static final int MOB_CUBES = 3000;

   private Voxels() {
   }

   public static Voxels.Body capture(LivingEntity e, float tickDelta, int fallback) {
      return capture(e, tickDelta, fallback, false);
   }

   public static Voxels.Body capture(LivingEntity e, float tickDelta, int fallback, boolean fullbright) {
      MinecraftClient mc = MinecraftClient.getInstance();
      Vec3d origin = e.getLerpedPos(tickDelta);
      float yaw = (float)Math.toRadians(MathHelper.lerpAngleDegrees(tickDelta, Mc.lastBodyYaw(e), e.bodyYaw));
      float height = Math.max(0.4F, e.getHeight());
      float light = fullbright ? 1.0F : light(mc, origin.add(0.0, height * 0.5, 0.0));
      List<float[]> cells = new ArrayList();
      List<Integer> colors = new ArrayList();
      Identifier tex = null;
      boolean slim = false;
      if (e instanceof AbstractClientPlayerEntity p) {
         try {
            tex = Mc.skinTexture(p);
            slim = Mc.slimSkin(p);
         } catch (RuntimeException var19) {
         }
      } else {
         tex = Mc.entityTexture(e, tickDelta);
      }

      Voxels.Img img = tex == null ? null : image(mc, tex);
      boolean humanoid = img != null
         && img.w() == 64
         && (img.h() == 64 || img.h() == 32)
         && (e instanceof AbstractClientPlayerEntity || e instanceof ZombieEntity || img.h() == 64 && height > 1.5F && height < 2.2F && e.getWidth() < 0.8F);
      List<Integer> boxes = new ArrayList();
      MobMesh mesh = e instanceof AbstractClientPlayerEntity ? null : MobRender.capture(e, tickDelta);
      float pixel = mob(mc, mesh, cells, colors, boxes);
      if (pixel > 0.0F) {
         humanoid = false;
      } else if (humanoid) {
         pixel = height / 30.7F;
         humanoid(img, slim, cells, colors);
      } else {
         pixel = MathHelper.clamp(height / 16.0F, 0.05F, 0.14F);
         box(e, img, pixel, fallback, cells, colors);
      }

      Voxels.Body body = new Voxels.Body(cells, colors, pixel, origin, yaw, height, light);
      if (humanoid && e instanceof AbstractClientPlayerEntity) {
         body.skin = tex;
         body.slim = slim;
      }

      if (!boxes.isEmpty()) {
         limbs(body, mesh, boxes);
      }

      return body;
   }

   private static float light(MinecraftClient mc, Vec3d at) {
      if (mc.world != null && !Scene.preview()) {
         BlockPos bp = BlockPos.ofFloored(at);
         int block = mc.world.getLightLevel(LightType.field_9282, bp);
         int sky = mc.world.getLightLevel(LightType.field_9284, bp) - mc.world.getAmbientDarkness();
         return 0.28F + 0.72F * Math.max(block, Math.max(0, sky)) / 15.0F;
      } else {
         return 1.0F;
      }
   }

   private static Voxels.Img image(MinecraftClient mc, Identifier id) {
      Voxels.Img cached = (Voxels.Img)CACHE.get(id);
      if (cached != null) {
         return cached;
      }

      NativeImage img = null;
      boolean owned = false;

      try {
         if (mc.getTextureManager().getTexture(id) instanceof NativeImageBackedTexture backed) {
            img = backed.getImage();
         }

         if (img == null) {
            Optional<Resource> res = mc.getResourceManager().getResource(id);
            if (res.isPresent()) {
               InputStream in = ((Resource)res.get()).getInputStream();

               try {
                  img = NativeImage.read(in);
                  owned = true;
               } catch (Throwable var17) {
                  if (in != null) {
                     try {
                        in.close();
                     } catch (Throwable var16) {
                        var17.addSuppressed(var16);
                     }
                  }

                  throw var17;
               }

               if (in != null) {
                  in.close();
               }
            }
         }

         if (img == null) {
            return null;
         }

         int w = img.getWidth();
         int h = img.getHeight();
         int[] px = new int[w * h];

         for (int yy = 0; yy < h; yy++) {
            for (int xx = 0; xx < w; xx++) {
               px[yy * w + xx] = Mc.argb(img, xx, yy);
            }
         }

         Voxels.Img out = new Voxels.Img(w, h, px);
         CACHE.put(id, out);
         return out;
      } catch (Exception ex) {
         return null;
      } finally {
         if (owned && img != null) {
            img.close();
         }
      }
   }

   private static void humanoid(Voxels.Img img, boolean slim, List<float[]> cells, List<Integer> colors) {
      boolean legacy = img.h() == 32;
      int aw = slim ? 3 : 4;
      Set<Long> seen = new HashSet();
      part(img, seen, cells, colors, 8, 8, 8, -4, 24, -4, 0, 0, 32, 0);
      part(img, seen, cells, colors, 8, 12, 4, -4, 12, -2, 16, 16, legacy ? -1 : 16, 32);
      part(img, seen, cells, colors, aw, 12, 4, 4, 12, -2, 40, 16, legacy ? -1 : 40, 32);
      part(img, seen, cells, colors, aw, 12, 4, -4 - aw, 12, -2, legacy ? 40 : 32, legacy ? 16 : 48, legacy ? -1 : 48, 48);
      part(img, seen, cells, colors, 4, 12, 4, 0, 0, -2, 0, 16, legacy ? -1 : 0, 32);
      part(img, seen, cells, colors, 4, 12, 4, -4, 0, -2, legacy ? 0 : 16, legacy ? 16 : 48, legacy ? -1 : 0, 48);
   }

   private static void part(
      Voxels.Img img, Set<Long> seen, List<float[]> cells, List<Integer> colors, int w, int h, int d, int x0, int y0, int z0, int u, int v, int ou, int ov
   ) {
      boolean overlay = ou >= 0;
      int du = ou - u;
      int dv = ov - v;

      for (int c = 0; c < w; c++) {
         for (int r = 0; r < h; r++) {
            add(img, seen, cells, colors, x0 + (w - 1 - c), y0 + (h - 1 - r), z0 + d - 1, u + d + c, v + d + r, du, dv, overlay);
            add(img, seen, cells, colors, x0 + c, y0 + (h - 1 - r), z0, u + 2 * d + w + c, v + d + r, du, dv, overlay);
         }
      }

      for (int c = 0; c < d; c++) {
         for (int r = 0; r < h; r++) {
            add(img, seen, cells, colors, x0 + w - 1, y0 + (h - 1 - r), z0 + c, u + c, v + d + r, du, dv, overlay);
            add(img, seen, cells, colors, x0, y0 + (h - 1 - r), z0 + d - 1 - c, u + d + w + c, v + d + r, du, dv, overlay);
         }
      }

      for (int c = 0; c < w; c++) {
         for (int r = 0; r < d; r++) {
            add(img, seen, cells, colors, x0 + (w - 1 - c), y0 + h - 1, z0 + r, u + d + c, v + r, du, dv, overlay);
            add(img, seen, cells, colors, x0 + (w - 1 - c), y0, z0 + d - 1 - r, u + d + w + c, v + r, du, dv, overlay);
         }
      }
   }

   private static void add(
      Voxels.Img img, Set<Long> seen, List<float[]> cells, List<Integer> colors, int cx, int cy, int cz, int tu, int tv, int du, int dv, boolean overlay
   ) {
      long key = (long)(cx + 512) << 40 | (long)(cy + 512) << 20 | cz + 512;
      if (seen.add(key)) {
         int base = img.at(tu, tv);
         if (overlay) {
            int over = img.at(tu + du, tv + dv);
            if (over >>> 24 > 127) {
               base = over;
            }
         }

         if (base >>> 24 < 40) {
            base = -14013904;
         }

         cells.add(new float[]{cx + 0.5F, cy + 0.5F, cz + 0.5F});
         colors.add(base | 0xFF000000);
      }
   }

   private static float mob(MinecraftClient mc, MobMesh mesh, List<float[]> cells, List<Integer> colors, List<Integer> boxes) {
      if (mesh != null && !mesh.quads.isEmpty()) {
         List<float[]> sizes = new ArrayList();
         double area = 0.0;

         for (MobMesh.Quad q : mesh.quads) {
            Voxels.Img img = image(mc, q.texture());
            if (img != null) {
               float a = edge(q, 0, 1);
               float b = edge(q, 1, 2);
               float texels = Math.max(Math.abs(q.uv()[0] - q.uv()[2]) * img.w(), Math.abs(q.uv()[1] - q.uv()[3]) * img.h());
               if (!(texels < 0.5F) && !(a * b < 1.0E-7F)) {
                  sizes.add(new float[]{a / texels, a * b});
                  area += a * b;
               }
            }
         }

         if (sizes.isEmpty()) {
            return 0.0F;
         }

         sizes.sort((p, qx) -> Float.compare(p[0], qx[0]));
         double seen = 0.0;
         float pixel = 0.0F;

         for (float[] s : sizes) {
            pixel = s[0];
            seen += s[1];
            if (seen >= area * 0.5) {
               break;
            }
         }

         pixel = Math.max(pixel, (float)Math.sqrt(area / 3000.0));
         Map<Long, List<Integer>> grid = new HashMap();
         float near = pixel * 0.35F;
         float step = pixel * 0.7F;

         for (MobMesh.Quad q : mesh.quads) {
            Voxels.Img img = image(mc, q.texture());
            if (img != null) {
               float a = edge(q, 0, 1);
               float b = edge(q, 1, 2);
               if (!(a * b < 1.0E-7F)) {
                  int na = Math.max(1, Math.round(a / pixel));
                  int nb = Math.max(1, Math.round(b / pixel));

                  for (int i = 0; i < na; i++) {
                     for (int j = 0; j < nb; j++) {
                        float s = (i + 0.5F) / na;
                        float t = (j + 0.5F) / nb;
                        int c = img.at((int)(mix(q.uv(), 2, 0, s, t) * img.w()), (int)(mix(q.uv(), 2, 1, s, t) * img.h()));
                        if (c >>> 24 >= 40) {
                           if (q.tint() != -1) {
                              c = Colors.multiply(c, q.tint());
                           }

                           float r = mix(q.at(), 3, 0, s, t) - q.nr() * pixel * 0.5F;
                           float u = mix(q.at(), 3, 1, s, t) - q.nu() * pixel * 0.5F;
                           float f = mix(q.at(), 3, 2, s, t) - q.nf() * pixel * 0.5F;
                           int same = find(grid, cells, r, u, f, pixel, near, step);
                           if (same >= 0) {
                              colors.set(same, c | 0xFF000000);
                           } else {
                              ((List)grid.computeIfAbsent(key(r, u, f, step, 0, 0, 0), k -> new ArrayList(2))).add(cells.size());
                              cells.add(new float[]{r / pixel, u / pixel, f / pixel});
                              colors.add(c | 0xFF000000);
                              boxes.add(q.box());
                           }
                        }
                     }
                  }
               }
            }
         }

         return cells.isEmpty() ? 0.0F : pixel;
      } else {
         return 0.0F;
      }
   }

   private static void limbs(Voxels.Body body, MobMesh mesh, List<Integer> boxes) {
      List<float[]> bounds = new ArrayList(Collections.nCopies(mesh.boxes, null));

      for (int i = 0; i < body.count; i++) {
         float[] b = (float[])bounds.get((Integer)boxes.get(i));
         float r = body.lr[i];
         float u = body.lu[i];
         float f = body.lf[i];
         if (b == null) {
            bounds.set((Integer)boxes.get(i), new float[]{r, u, f, r, u, f});
         } else {
            b[0] = Math.min(b[0], r);
            b[1] = Math.min(b[1], u);
            b[2] = Math.min(b[2], f);
            b[3] = Math.max(b[3], r);
            b[4] = Math.max(b[4], u);
            b[5] = Math.max(b[5], f);
         }
      }

      body.limbs = new MobLimbs(bounds, body.pixel);
      body.limb = new int[body.count];

      for (int i = 0; i < body.count; i++) {
         body.limb[i] = body.limbs.of[boxes.get(i)];
      }
   }

   private static float edge(MobMesh.Quad q, int i, int j) {
      float x = q.at()[i * 3] - q.at()[j * 3];
      float y = q.at()[i * 3 + 1] - q.at()[j * 3 + 1];
      float z = q.at()[i * 3 + 2] - q.at()[j * 3 + 2];
      return (float)Math.sqrt(x * x + y * y + z * z);
   }

   private static float mix(float[] v, int stride, int k, float s, float t) {
      float a = v[k] + (v[stride + k] - v[k]) * s;
      float b = v[3 * stride + k] + (v[2 * stride + k] - v[3 * stride + k]) * s;
      return a + (b - a) * t;
   }

   private static long key(float r, float u, float f, float step, int dr, int du, int df) {
      return ((long)(Math.floor(r / step) + dr) & 1048575L) << 40
         | ((long)(Math.floor(u / step) + du) & 1048575L) << 20
         | (long)(Math.floor(f / step) + df) & 1048575L;
   }

   private static int find(Map<Long, List<Integer>> grid, List<float[]> cells, float r, float u, float f, float pixel, float near, float step) {
      for (int i = -1; i <= 1; i++) {
         for (int j = -1; j <= 1; j++) {
            for (int k = -1; k <= 1; k++) {
               List<Integer> here = (List<Integer>)grid.get(key(r, u, f, step, i, j, k));
               if (here != null) {
                  for (int n : here) {
                     float[] c = (float[])cells.get(n);
                     if (Math.abs(c[0] * pixel - r) < near && Math.abs(c[1] * pixel - u) < near && Math.abs(c[2] * pixel - f) < near) {
                        return n;
                     }
                  }
               }
            }
         }
      }

      return -1;
   }

   private static void box(LivingEntity e, Voxels.Img img, float pixel, int fallback, List<float[]> cells, List<Integer> colors) {
      int w = Math.max(2, Math.round(e.getWidth() / pixel));
      int h = Math.max(3, Math.round(e.getHeight() / pixel));
      List<Integer> palette = new ArrayList();
      if (img != null) {
         for (int i = 0; i < img.argb().length; i += 3) {
            int c = img.argb()[i];
            if (c >>> 24 > 200) {
               palette.add(c);
            }
         }
      }

      if (palette.isEmpty()) {
         palette.add(fallback);
         palette.add(Colors.brightness(fallback, 0.6F));
         palette.add(-12961212);
      }

      Random r = new Random(e.getId() * 31L);
      Set<Long> seen = new HashSet();
      int x0 = -w / 2;
      int z0 = -w / 2;

      for (int ix = 0; ix < w; ix++) {
         for (int iy = 0; iy < h; iy++) {
            for (int iz = 0; iz < w; iz++) {
               boolean surface = ix == 0 || iy == 0 || iz == 0 || ix == w - 1 || iy == h - 1 || iz == w - 1;
               if (surface) {
                  long key = (long)ix << 40 | (long)iy << 20 | iz;
                  if (seen.add(key)) {
                     int pick = (int)(Math.abs(ix / 2 * 73856093L ^ iy / 2 * 19349663L ^ iz / 2 * 83492791L) % palette.size());
                     if (r.nextInt(4) == 0) {
                        pick = r.nextInt(palette.size());
                     }

                     cells.add(new float[]{x0 + ix + 0.5F, iy + 0.5F, z0 + iz + 0.5F});
                     colors.add((Integer)palette.get(pick) | 0xFF000000);
                  }
               }
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Body {
      public final int count;
      public final float[] x;
      public final float[] y;
      public final float[] z;
      public final float[] hy;
      public final float[] lr;
      public final float[] lu;
      public final float[] lf;
      public final int[] color;
      public final float pixel;
      public final Vec3d origin;
      public final Vec3d right;
      public final Vec3d forward;
      public final float height;
      public final float yaw;
      public Identifier skin;
      public boolean slim;
      public MobLimbs limbs;
      public int[] limb;
      public final float reach;

      public boolean onFours() {
         return this.limbs != null && this.reach * 1.7F > this.height * 0.95F;
      }

      Body(List<float[]> cells, List<Integer> colors, float pixel, Vec3d origin, float yawRad, float height, float light) {
         this.count = cells.size();
         this.pixel = pixel;
         this.origin = origin;
         this.yaw = yawRad;
         this.height = height;
         this.forward = new Vec3d(-Math.sin(yawRad), 0.0, Math.cos(yawRad));
         this.right = new Vec3d(-Math.cos(yawRad), 0.0, -Math.sin(yawRad));
         this.x = new float[this.count];
         this.y = new float[this.count];
         this.z = new float[this.count];
         this.hy = new float[this.count];
         this.lr = new float[this.count];
         this.lu = new float[this.count];
         this.lf = new float[this.count];
         this.color = new int[this.count];
         float far = 0.0F;

         for (int i = 0; i < this.count; i++) {
            float[] c = (float[])cells.get(i);
            float r = c[0] * pixel;
            float u = c[1] * pixel;
            float f = c[2] * pixel;
            this.lr[i] = r;
            this.lu[i] = u;
            this.lf[i] = f;
            this.x[i] = (float)(origin.x + this.right.x * r + this.forward.x * f);
            this.y[i] = (float)(origin.y + u);
            this.z[i] = (float)(origin.z + this.right.z * r + this.forward.z * f);
            this.hy[i] = MathHelper.clamp(u / Math.max(0.1F, height), 0.0F, 1.0F);
            this.color[i] = Colors.brightness((Integer)colors.get(i), light);
            far = Math.max(far, r * r + f * f);
         }

         this.reach = (float)Math.sqrt(far);
      }
   }

   @Environment(EnvType.CLIENT)
   private record Img(int w, int h, int[] argb) {
      int at(int x, int y) {
         return x >= 0 && y >= 0 && x < this.w && y < this.h ? this.argb[y * this.w + x] : 0;
      }
   }
}
