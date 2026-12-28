package com.poppo.wifiVisuals.client.render.world.fx;

import com.poppo.wifiVisuals.client.compat.Mc;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.core.util.Easing;
import com.poppo.wifiVisuals.client.core.util.Frame;
import com.poppo.wifiVisuals.client.render.ui.Fonts;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.world.WorldDraw;
import com.poppo.wifiVisuals.client.render.world.WorldPipelines;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.block.Blocks;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.WorldRenderer;
import net.minecraft.client.render.model.BakedQuad;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.util.math.MatrixStack.Entry;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class Shapes {
   private static List<Shapes.Shape> LIVE = new ArrayList();
   private static List<Shapes.Shape> PENDING = new ArrayList();
   private static List<Shapes.Script> ONCE = new ArrayList();
   private static final Random RANDOM = new Random();
   private static final Map<RenderLayer, WorldDraw.Batch> BLOCKS = new LinkedHashMap();
   private static final Map<RenderLayer, WorldDraw.Batch> SHELLS = new LinkedHashMap();
   private static WorldDraw.Batch ribbons;
   private static WorldDraw.Batch sprites;
   private static WorldDraw.Batch glowingFaces;
   private static WorldDraw.Batch texts;
   private static WorldDraw.Batch voxels;
   private static WorldDraw.Batch solids;
   private static final Map<RenderLayer, WorldDraw.Batch> FONT_TEXTS = new HashMap();

   private Shapes() {
   }

   static void swap(Shapes.Store s) {
      List<Shapes.Shape> a = LIVE;
      List<Shapes.Shape> b = PENDING;
      List<Shapes.Script> c = ONCE;
      LIVE = s.live;
      PENDING = s.pending;
      ONCE = s.once;
      s.live = a;
      s.pending = b;
      s.once = c;
   }

   public static int count() {
      return LIVE.size() + PENDING.size();
   }

   public static <T extends Shapes.Shape> T add(T shape) {
      PENDING.add(shape);
      return shape;
   }

   public static void frame(Shapes.Script script) {
      ONCE.add(script);
   }

   public static void clear() {
      LIVE.clear();
      PENDING.clear();
      ONCE.clear();
   }

   public static Random random() {
      return RANDOM;
   }

   public static void render() {
      LIVE.addAll(PENDING);
      PENDING.clear();
      if (!LIVE.isEmpty() || !ONCE.isEmpty()) {
         WorldDraw.beginFrame();
         Shapes.Ctx c = new Shapes.Ctx();
         c.cam = WorldDraw.camera();
         c.right = WorldDraw.right();
         c.up = WorldDraw.up();
         c.dt = Scene.paused() ? 0.0F : Frame.delta();
         c.now = Scene.now();

         for (int i = LIVE.size() - 1; i >= 0; i--) {
            Shapes.Shape s = (Shapes.Shape)LIVE.get(i);
            float age = (float)(c.now - s.start);
            if (age >= s.duration) {
               LIVE.remove(i);
            } else if (!(age < 0.0F)) {
               s.draw(c, age, age / s.duration);
            }
         }

         for (int i = 0; i < ONCE.size(); i++) {
            ((Shapes.Script)ONCE.get(i)).run(c, 0.0F, 0.0F, c.dt);
         }

         ONCE.clear();
         LIVE.addAll(PENDING);
         PENDING.clear();

         for (WorldDraw.Batch b : BLOCKS.values()) {
            b.draw();
         }

         if (voxels != null) {
            voxels.draw();
         }

         if (solids != null) {
            solids.draw();
         }

         for (WorldDraw.Batch b : SHELLS.values()) {
            b.draw();
         }

         if (glowingFaces != null) {
            glowingFaces.draw();
         }

         if (ribbons != null) {
            ribbons.draw();
         }

         if (sprites != null) {
            sprites.draw();
         }

         if (texts != null) {
            texts.draw();
         }

         for (WorldDraw.Batch b : FONT_TEXTS.values()) {
            b.draw();
         }
      }
   }

   private static float fadeOut(float k, float from) {
      return k <= from ? 1.0F : 1.0F - Easing.smooth((k - from) / (1.0F - from));
   }

   public static Vec3d[] basis(Vec3d n) {
      Vec3d a = Math.abs(n.y) < 0.95 ? new Vec3d(0.0, 1.0, 0.0) : new Vec3d(1.0, 0.0, 0.0);
      Vec3d u = n.crossProduct(a).normalize();
      Vec3d v = n.crossProduct(u).normalize();
      return new Vec3d[]{u, v};
   }

   public static void later(float delay, Runnable action) {
      boolean[] done = new boolean[]{false};
      add(new Shapes.Emitter(delay + 0.5F, (c, age, k, dt) -> {
         if (!done[0] && age >= delay) {
            done[0] = true;
            action.run();
         }
      }));
   }

   @Environment(EnvType.CLIENT)
   public static final class Beam extends Shapes.Shape {
      final Vec3d base;
      final float height;
      final float width;
      final int color;

      public Beam(Vec3d base, float height, float width, float duration, int color) {
         super(duration);
         this.base = base;
         this.height = height;
         this.width = width;
         this.color = color;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float grow = Easing.outCubic(Math.min(1.0F, age / 0.18F));
         float w = this.width * grow * Shapes.fadeOut(k, 0.6F);
         float pulse = 0.85F + 0.15F * (float)Math.sin(age * 14.0F);
         int steps = 8;

         for (int i = 0; i < steps; i++) {
            double y0 = this.base.y + this.height * i / steps;
            double y1 = this.base.y + this.height * (i + 1) / steps;
            float a0 = 1.0F - (float)i / steps * 0.85F;
            float a1 = 1.0F - (float)(i + 1) / steps * 0.85F;
            c.ribbon(
               this.base.x,
               y0,
               this.base.z,
               this.base.x,
               y1,
               this.base.z,
               w * 2.6F,
               w * 2.6F,
               Colors.fade(this.color, 0.22F * a0 * pulse),
               Colors.fade(this.color, 0.22F * a1 * pulse)
            );
            c.ribbon(
               this.base.x,
               y0,
               this.base.z,
               this.base.x,
               y1,
               this.base.z,
               w,
               w,
               Colors.fade(Colors.mixWhite(this.color, 0.6F), a0),
               Colors.fade(Colors.mixWhite(this.color, 0.6F), a1)
            );
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Block extends Shapes.Shape {
      final Vec3d pos;
      final float sx;
      final float sy;
      final float sz;
      final float yaw;
      final boolean rise;
      final RenderLayer layer;
      final List<BakedQuad> quads = new ArrayList();
      final float tr;
      final float tg;
      final float tb;
      final int light;
      public float offsetY;
      public float riseDistance = -1.0F;

      public Block(BlockState state, Vec3d pos, float sx, float sy, float sz, float yaw, float duration, boolean rise) {
         super(duration);
         MinecraftClient mc = MinecraftClient.getInstance();
         this.pos = pos;
         this.sx = sx;
         this.sy = sy;
         this.sz = sz;
         this.yaw = yaw;
         this.rise = rise;
         this.layer = Mc.entityBlockLayer(state);
         BlockPos bp = BlockPos.ofFloored(pos);
         this.quads.addAll(Mc.blockQuads(state, 42L, true));
         boolean preview = Scene.preview();
         int tint = preview
            ? (state.isOf(Blocks.field_10219) ? -8798118 : -1)
            : (mc.world != null ? mc.getBlockColors().getColor(state, mc.world, bp, 0) : -1);
         this.tr = tint == -1 ? 1.0F : (tint >> 16 & 0xFF) / 255.0F;
         this.tg = tint == -1 ? 1.0F : (tint >> 8 & 0xFF) / 255.0F;
         this.tb = tint == -1 ? 1.0F : (tint & 0xFF) / 255.0F;
         this.light = !preview && mc.world != null ? WorldRenderer.getLightmapCoordinates(mc.world, bp.up()) : 15728880;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float scale = 1.0F;
         float dy = 0.0F;
         if (this.rise) {
            float in = Easing.outBack(Math.min(1.0F, age / 0.55F));
            float out = Easing.smooth(Math.max(0.0F, (age - (this.duration - 0.6F)) / 0.6F));
            float dist = this.riseDistance > 0.0F ? this.riseDistance : this.sy;
            dy = (-1.0F + in) * dist - out * dist * 1.05F;
         } else {
            scale = Easing.outBack(Math.min(1.0F, age / 0.12F));
         }

         MatrixStack m = new MatrixStack();
         m.translate(
            (float)(this.pos.x - c.cam.x),
            (float)(this.pos.y - c.cam.y) + dy + this.offsetY,
            (float)(this.pos.z - c.cam.z)
         );
         m.multiply(RotationAxis.POSITIVE_Y.rotation(-this.yaw));
         m.scale(this.sx * scale, this.sy * scale, this.sz * scale);
         m.translate(-0.5F, 0.0F, -0.5F);
         Entry e = m.peek();
         VertexConsumer vc = c.blocks(this.layer);

         for (BakedQuad q : this.quads) {
            if (Mc.tinted(q)) {
               vc.quad(e, q, this.tr, this.tg, this.tb, 1.0F, this.light, OverlayTexture.DEFAULT_UV);
            } else {
               vc.quad(e, q, 1.0F, 1.0F, 1.0F, 1.0F, this.light, OverlayTexture.DEFAULT_UV);
            }
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Bolt extends Shapes.Shape {
      final Vec3d from;
      final Vec3d to;
      final float width;
      final int color;
      final int branches;
      final long seed = Shapes.RANDOM.nextLong();

      public Bolt(Vec3d from, Vec3d to, float width, float duration, int color, int branches) {
         super(duration);
         this.from = from;
         this.to = to;
         this.width = width;
         this.color = color;
         this.branches = branches;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         int frame = (int)(age / 0.055F);
         Random r = new Random(this.seed + frame * 31L);
         float flash = (0.55F + 0.45F * r.nextFloat()) * Shapes.fadeOut(k, 0.35F);
         if (!(r.nextFloat() < 0.12F) || !(k > 0.2F)) {
            List<Vec3d> pts = jagged(this.from, this.to, 6, (float)this.from.distanceTo(this.to) * 0.11F, r);
            this.strip(c, pts, this.width, flash);

            for (int i = 0; i < this.branches; i++) {
               int at = 1 + r.nextInt(Math.max(1, pts.size() - 3));
               Vec3d s = (Vec3d)pts.get(at);
               Vec3d dir = this.to.subtract(this.from).normalize();
               Vec3d side = new Vec3d(r.nextDouble() - 0.5, -0.2, r.nextDouble() - 0.5).normalize();
               double len = this.from.distanceTo(this.to) * (0.15 + r.nextDouble() * 0.2);
               Vec3d e = s.add(dir.multiply(len * 0.6)).add(side.multiply(len * 0.7));
               this.strip(c, jagged(s, e, 4, (float)len * 0.18F, r), this.width * 0.55F, flash * 0.8F);
            }
         }
      }

      private void strip(Shapes.Ctx c, List<Vec3d> pts, float w, float a) {
         for (int i = 1; i < pts.size(); i++) {
            Vec3d p0 = (Vec3d)pts.get(i - 1);
            Vec3d p1 = (Vec3d)pts.get(i);
            c.ribbon(p0, p1, w * 5.0F, w * 5.0F, Colors.fade(this.color, 0.28F * a), Colors.fade(this.color, 0.28F * a));
            c.ribbon(p0, p1, w, w, Colors.fade(Colors.mixWhite(this.color, 0.75F), a), Colors.fade(Colors.mixWhite(this.color, 0.75F), a));
         }
      }

      static List<Vec3d> jagged(Vec3d a, Vec3d b, int depth, float amp, Random r) {
         List<Vec3d> pts = new ArrayList();
         pts.add(a);
         pts.add(b);

         for (int d = 0; d < depth; d++) {
            List<Vec3d> next = new ArrayList();

            for (int i = 0; i < pts.size() - 1; i++) {
               Vec3d p = (Vec3d)pts.get(i);
               Vec3d q = (Vec3d)pts.get(i + 1);
               Vec3d m = p.add(q)
                  .multiply(0.5)
                  .add((r.nextDouble() - 0.5) * amp, (r.nextDouble() - 0.5) * amp * 0.5, (r.nextDouble() - 0.5) * amp);
               next.add(p);
               next.add(m);
            }

            next.add((Vec3d)pts.get(pts.size() - 1));
            pts = next;
            amp *= 0.55F;
         }

         return pts;
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Ctx {
      public Vec3d cam;
      public Vector3f right;
      public Vector3f up;
      public float dt;
      public double now;
      private VertexConsumer ribbonVc;
      private VertexConsumer spriteVc;
      private VertexConsumer textVc;
      private VertexConsumer voxelVc;
      private VertexConsumer solidVc;
      private VertexConsumer glowVc;

      public void cube(double x, double y, double z, float half, float yaw, float pitch, int color) {
         if (!(half <= 5.0E-4F) && color >>> 24 >= 3) {
            if (this.voxelVc == null) {
               if (Shapes.voxels == null) {
                  Shapes.voxels = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 262144);
               }

               this.voxelVc = Shapes.voxels.begin();
            }

            float cx = (float)(x - this.cam.x);
            float cy = (float)(y - this.cam.y);
            float cz = (float)(z - this.cam.z);
            float cyw = (float)Math.cos(yaw);
            float syw = (float)Math.sin(yaw);
            float cp = (float)Math.cos(pitch);
            float sp = (float)Math.sin(pitch);
            float ax = cyw * half;
            float ay = 0.0F;
            float az = -syw * half;
            float bx = sp * syw * half;
            float by = cp * half;
            float bz = sp * cyw * half;
            float qx = cp * syw * half;
            float qy = -sp * half;
            float qz = cp * cyw * half;
            int a = color >>> 24;
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int bl = color & 0xFF;
            this.face(cx + ax, cy + ay, cz + az, bx, by, bz, qx, qy, qz, ay / half, a, r, g, bl, 0.06F);
            this.face(cx - ax, cy - ay, cz - az, qx, qy, qz, bx, by, bz, -ay / half, a, r, g, bl, -0.06F);
            this.face(cx + bx, cy + by, cz + bz, qx, qy, qz, ax, ay, az, by / half, a, r, g, bl, 0.0F);
            this.face(cx - bx, cy - by, cz - bz, ax, ay, az, qx, qy, qz, -by / half, a, r, g, bl, 0.0F);
            this.face(cx + qx, cy + qy, cz + qz, ax, ay, az, bx, by, bz, qy / half, a, r, g, bl, 0.03F);
            this.face(cx - qx, cy - qy, cz - qz, bx, by, bz, ax, ay, az, -qy / half, a, r, g, bl, -0.03F);
         }
      }

      public void cube(double x, double y, double z, float ax, float ay, float az, float bx, float by, float bz, float qx, float qy, float qz, int color) {
         this.cube(x, y, z, ax, ay, az, bx, by, bz, qx, qy, qz, color, false);
      }

      public void cube(
         double x, double y, double z, float ax, float ay, float az, float bx, float by, float bz, float qx, float qy, float qz, int color, boolean unshaded
      ) {
         if (color >>> 24 >= 3) {
            float half = (float)Math.sqrt(ax * ax + ay * ay + az * az);
            if (!(half <= 5.0E-4F)) {
               if (this.voxelVc == null) {
                  if (Shapes.voxels == null) {
                     Shapes.voxels = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 262144);
                  }

                  this.voxelVc = Shapes.voxels.begin();
               }

               float cx = (float)(x - this.cam.x);
               float cy = (float)(y - this.cam.y);
               float cz = (float)(z - this.cam.z);
               int a = color >>> 24;
               int r = color >> 16 & 0xFF;
               int g = color >> 8 & 0xFF;
               int bl = color & 0xFF;
               float shading = unshaded ? 0.0F : 1.0F;
               this.face(cx + ax, cy + ay, cz + az, bx, by, bz, qx, qy, qz, ay / half * shading + 1.0F - shading, a, r, g, bl, 0.06F * shading);
               this.face(cx - ax, cy - ay, cz - az, qx, qy, qz, bx, by, bz, -ay / half * shading + 1.0F - shading, a, r, g, bl, -0.06F * shading);
               this.face(cx + bx, cy + by, cz + bz, qx, qy, qz, ax, ay, az, by / half * shading + 1.0F - shading, a, r, g, bl, 0.0F);
               this.face(cx - bx, cy - by, cz - bz, ax, ay, az, qx, qy, qz, -by / half * shading + 1.0F - shading, a, r, g, bl, 0.0F);
               this.face(cx + qx, cy + qy, cz + qz, ax, ay, az, bx, by, bz, qy / half * shading + 1.0F - shading, a, r, g, bl, 0.03F * shading);
               this.face(cx - qx, cy - qy, cz - qz, bx, by, bz, ax, ay, az, -qy / half * shading + 1.0F - shading, a, r, g, bl, -0.03F * shading);
            }
         }
      }

      public void quad(
         double x0, double y0, double z0, double x1, double y1, double z1, double x2, double y2, double z2, double x3, double y3, double z3, int color
      ) {
         if (color >>> 24 >= 3) {
            if (this.voxelVc == null) {
               if (Shapes.voxels == null) {
                  Shapes.voxels = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 262144);
               }

               this.voxelVc = Shapes.voxels.begin();
            }

            this.voxelVc
               .vertex((float)(x0 - this.cam.x), (float)(y0 - this.cam.y), (float)(z0 - this.cam.z))
               .color(color);
            this.voxelVc
               .vertex((float)(x1 - this.cam.x), (float)(y1 - this.cam.y), (float)(z1 - this.cam.z))
               .color(color);
            this.voxelVc
               .vertex((float)(x2 - this.cam.x), (float)(y2 - this.cam.y), (float)(z2 - this.cam.z))
               .color(color);
            this.voxelVc
               .vertex((float)(x3 - this.cam.x), (float)(y3 - this.cam.y), (float)(z3 - this.cam.z))
               .color(color);
         }
      }

      public void quad(
         double x0,
         double y0,
         double z0,
         double x1,
         double y1,
         double z1,
         double x2,
         double y2,
         double z2,
         double x3,
         double y3,
         double z3,
         int c0,
         int c1,
         int c2,
         int c3
      ) {
         if (c0 >>> 24 >= 3 || c1 >>> 24 >= 3 || c2 >>> 24 >= 3 || c3 >>> 24 >= 3) {
            if (this.voxelVc == null) {
               if (Shapes.voxels == null) {
                  Shapes.voxels = new WorldDraw.Batch(WorldPipelines.VOXEL_LAYER, 262144);
               }

               this.voxelVc = Shapes.voxels.begin();
            }

            this.voxelVc.vertex((float)(x0 - this.cam.x), (float)(y0 - this.cam.y), (float)(z0 - this.cam.z)).color(c0);
            this.voxelVc.vertex((float)(x1 - this.cam.x), (float)(y1 - this.cam.y), (float)(z1 - this.cam.z)).color(c1);
            this.voxelVc.vertex((float)(x2 - this.cam.x), (float)(y2 - this.cam.y), (float)(z2 - this.cam.z)).color(c2);
            this.voxelVc.vertex((float)(x3 - this.cam.x), (float)(y3 - this.cam.y), (float)(z3 - this.cam.z)).color(c3);
         }
      }

      private void face(
         float cx, float cy, float cz, float ux, float uy, float uz, float vx, float vy, float vz, float ny, int a, int r, int g, int b, float tint
      ) {
         float shade = Math.max(0.42F, Math.min(1.0F, 0.74F + 0.26F * ny + tint));
         int c = a << 24 | Math.min(255, (int)(r * shade)) << 16 | Math.min(255, (int)(g * shade)) << 8 | Math.min(255, (int)(b * shade));
         this.voxelVc.vertex(cx - ux - vx, cy - uy - vy, cz - uz - vz).color(c);
         this.voxelVc.vertex(cx + ux - vx, cy + uy - vy, cz + uz - vz).color(c);
         this.voxelVc.vertex(cx + ux + vx, cy + uy + vy, cz + uz + vz).color(c);
         this.voxelVc.vertex(cx - ux + vx, cy - uy + vy, cz - uz + vz).color(c);
      }

      public void ribbon(double x0, double y0, double z0, double x1, double y1, double z1, float w0, float w1, int c0, int c1) {
         if (this.ribbonVc == null) {
            if (Shapes.ribbons == null) {
               Shapes.ribbons = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 65536);
            }

            this.ribbonVc = Shapes.ribbons.begin();
         }

         WorldDraw.ribbonSegment(
            this.ribbonVc,
            (float)(x0 - this.cam.x),
            (float)(y0 - this.cam.y),
            (float)(z0 - this.cam.z),
            (float)(x1 - this.cam.x),
            (float)(y1 - this.cam.y),
            (float)(z1 - this.cam.z),
            w0,
            w1,
            c0,
            c1,
            0.0F,
            1.0F
         );
      }

      public void ribbon(Vec3d a, Vec3d b, float w0, float w1, int c0, int c1) {
         this.ribbon(a.x, a.y, a.z, b.x, b.y, b.z, w0, w1, c0, c1);
      }

      public void glowQuad(Vec3d a, Vec3d b, Vec3d d, Vec3d e, int ca, int cb, int cd, int ce) {
         if (this.glowVc == null) {
            if (Shapes.glowingFaces == null) {
               Shapes.glowingFaces = new WorldDraw.Batch(WorldPipelines.COLOR_ADD_LAYER, 65536);
            }

            this.glowVc = Shapes.glowingFaces.begin();
         }

         this.glowVc
            .vertex((float)(a.x - this.cam.x), (float)(a.y - this.cam.y), (float)(a.z - this.cam.z))
            .color(ca);
         this.glowVc
            .vertex((float)(b.x - this.cam.x), (float)(b.y - this.cam.y), (float)(b.z - this.cam.z))
            .color(cb);
         this.glowVc
            .vertex((float)(d.x - this.cam.x), (float)(d.y - this.cam.y), (float)(d.z - this.cam.z))
            .color(cd);
         this.glowVc
            .vertex((float)(e.x - this.cam.x), (float)(e.y - this.cam.y), (float)(e.z - this.cam.z))
            .color(ce);
      }

      public void groundLine(double x0, double z0, double x1, double z1, double y, float w0, float w1, int c0, int c1) {
         if (this.ribbonVc == null) {
            if (Shapes.ribbons == null) {
               Shapes.ribbons = new WorldDraw.Batch(WorldPipelines.RIBBON_LAYER, 65536);
            }

            this.ribbonVc = Shapes.ribbons.begin();
         }

         float ax = (float)(x0 - this.cam.x);
         float az = (float)(z0 - this.cam.z);
         float bx = (float)(x1 - this.cam.x);
         float bz = (float)(z1 - this.cam.z);
         float yy = (float)(y - this.cam.y);
         float dx = bx - ax;
         float dz = bz - az;
         float len = (float)Math.sqrt(dx * dx + dz * dz);
         if (!(len < 1.0E-6F)) {
            float sx = -dz / len;
            float sz = dx / len;
            this.ribbonVc.vertex(ax - sx * w0, yy, az - sz * w0).texture(-1.0F, 0.0F).color(c0);
            this.ribbonVc.vertex(ax + sx * w0, yy, az + sz * w0).texture(1.0F, 0.0F).color(c0);
            this.ribbonVc.vertex(bx + sx * w1, yy, bz + sz * w1).texture(1.0F, 1.0F).color(c1);
            this.ribbonVc.vertex(bx - sx * w1, yy, bz - sz * w1).texture(-1.0F, 1.0F).color(c1);
         }
      }

      private VertexConsumer sprites(Sprite s) {
         if (this.spriteVc == null) {
            if (Shapes.sprites == null) {
               Shapes.sprites = new WorldDraw.Batch(WorldPipelines.FX_ADD_LAYER, 32768);
            }

            this.spriteVc = Shapes.sprites.begin();
         }

         return this.spriteVc;
      }

      public void sprite(Sprite s, double x, double y, double z, float size, float rot, int color) {
         WorldDraw.billboard(
            this.sprites(s),
            (float)(x - this.cam.x),
            (float)(y - this.cam.y),
            (float)(z - this.cam.z),
            size,
            rot,
            s.u0(),
            s.v0(),
            s.u1(),
            s.v1(),
            color
         );
      }

      public void flat(Sprite s, double x, double y, double z, float size, float rot, int color) {
         WorldDraw.flat(
            this.sprites(s),
            (float)(x - this.cam.x),
            (float)(y - this.cam.y),
            (float)(z - this.cam.z),
            size,
            rot,
            s.u0(),
            s.v0(),
            s.u1(),
            s.v1(),
            color
         );
      }

      public void solid(Sprite s, double x, double y, double z, float size, float rot, int color) {
         if (this.solidVc == null) {
            if (Shapes.solids == null) {
               Shapes.solids = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 32768);
            }

            this.solidVc = Shapes.solids.begin();
         }

         WorldDraw.billboard(
            this.solidVc,
            (float)(x - this.cam.x),
            (float)(y - this.cam.y),
            (float)(z - this.cam.z),
            size,
            rot,
            s.u0(),
            s.v0(),
            s.u1(),
            s.v1(),
            color
         );
      }

      public void solidFlat(Sprite s, double x, double y, double z, float size, float rot, int color) {
         if (this.solidVc == null) {
            if (Shapes.solids == null) {
               Shapes.solids = new WorldDraw.Batch(WorldPipelines.FX_ALPHA_LAYER, 32768);
            }

            this.solidVc = Shapes.solids.begin();
         }

         WorldDraw.flat(
            this.solidVc,
            (float)(x - this.cam.x),
            (float)(y - this.cam.y),
            (float)(z - this.cam.z),
            size,
            rot,
            s.u0(),
            s.v0(),
            s.u1(),
            s.v1(),
            color
         );
      }

      public void text(String s, double x, double y, double z, float size, int color) {
         if (this.textVc == null) {
            if (Shapes.texts == null) {
               Shapes.texts = new WorldDraw.Batch(WorldPipelines.SDF_TEXT_LAYER, 32768);
            }

            this.textVc = Shapes.texts.begin();
         }

         WorldText.draw(
            this.textVc,
            Fonts.DISPLAY,
            s,
            (float)(x - this.cam.x),
            (float)(y - this.cam.y),
            (float)(z - this.cam.z),
            size,
            this.right,
            this.up,
            color
         );
      }

      public void text(SdfFont font, String s, double x, double y, double z, float size, int color) {
         if (font != null && font != Fonts.DISPLAY) {
            VertexConsumer vc = ((WorldDraw.Batch)Shapes.FONT_TEXTS.computeIfAbsent(WorldPipelines.sdfLayer(font.texture()), l -> new WorldDraw.Batch(l, 16384)))
               .begin();
            WorldText.draw(
               vc,
               font,
               s,
               (float)(x - this.cam.x),
               (float)(y - this.cam.y),
               (float)(z - this.cam.z),
               size,
               this.right,
               this.up,
               color
            );
         } else {
            this.text(s, x, y, z, size, color);
         }
      }

      public VertexConsumer blocks(RenderLayer layer) {
         return ((WorldDraw.Batch)Shapes.BLOCKS.computeIfAbsent(layer, l -> new WorldDraw.Batch(l, 32768))).begin();
      }

      public VertexConsumer shells(RenderLayer layer) {
         return ((WorldDraw.Batch)Shapes.SHELLS.computeIfAbsent(layer, l -> new WorldDraw.Batch(l, 32768))).begin();
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Emitter extends Shapes.Shape {
      final Shapes.Script script;

      public Emitter(float duration, Shapes.Script script) {
         super(duration);
         this.script = script;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         this.script.run(c, age, k, c.dt);
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Lines extends Shapes.Shape {
      final Vec3d center;
      final int count;
      final float reach;
      final int color;
      final float[] angles;
      final float[] lengths;

      public Lines(Vec3d center, int count, float reach, float duration, int color) {
         super(duration);
         this.center = center;
         this.count = count;
         this.reach = reach;
         this.color = color;
         this.angles = new float[count];
         this.lengths = new float[count];

         for (int i = 0; i < count; i++) {
            this.angles[i] = (float)(i * Math.PI * 2.0 / count + Shapes.RANDOM.nextFloat() * 0.25F);
            this.lengths[i] = 0.5F + Shapes.RANDOM.nextFloat() * 0.5F;
         }
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float e = Easing.outCubic(k);
         float a = 1.0F - k;

         for (int i = 0; i < this.count; i++) {
            float ca = (float)Math.cos(this.angles[i]);
            float sa = (float)Math.sin(this.angles[i]);
            double dx = c.right.x * ca + c.up.x * sa;
            double dy = c.right.y * ca + c.up.y * sa;
            double dz = c.right.z * ca + c.up.z * sa;
            float in = this.reach * (0.25F + 0.55F * e);
            float out = in + this.reach * this.lengths[i] * (1.0F - e * 0.6F);
            c.ribbon(
               this.center.x + dx * in,
               this.center.y + dy * in,
               this.center.z + dz * in,
               this.center.x + dx * out,
               this.center.y + dy * out,
               this.center.z + dz * out,
               0.004F,
               0.03F * this.reach,
               Colors.fade(this.color, 0.0F),
               Colors.fade(this.color, a)
            );
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Ring extends Shapes.Shape {
      final Vec3d center;
      final Vec3d u;
      final Vec3d v;
      final float r0;
      final float r1;
      final float width;
      final int color;

      public Ring(Vec3d center, Vec3d normal, float r0, float r1, float width, float duration, int color) {
         super(duration);
         this.center = center;
         Vec3d[] b = Shapes.basis(normal.normalize());
         this.u = b[0];
         this.v = b[1];
         this.r0 = r0;
         this.r1 = r1;
         this.width = width;
         this.color = color;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float r = this.r0 + (this.r1 - this.r0) * Easing.outCubic(k);
         float a = (float)Math.pow(1.0F - k, 1.4F);
         float w = this.width * (1.0F - k * 0.6F);
         int n = Math.max(24, (int)(r * 18.0F));
         Vec3d prev = null;

         for (int i = 0; i <= n; i++) {
            double ang = i * Math.PI * 2.0 / n;
            Vec3d p = this.center.add(this.u.multiply(Math.cos(ang) * r)).add(this.v.multiply(Math.sin(ang) * r));
            if (prev != null) {
               c.ribbon(prev, p, w * 3.0F, w * 3.0F, Colors.fade(this.color, 0.25F * a), Colors.fade(this.color, 0.25F * a));
               c.ribbon(prev, p, w, w, Colors.fade(this.color, a), Colors.fade(this.color, a));
            }

            prev = p;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public interface Script {
      void run(Shapes.Ctx var1, float var2, float var3, float var4);
   }

   @Environment(EnvType.CLIENT)
   public abstract static class Shape {
      final double start = Scene.now();
      final float duration;

      protected Shape(float duration) {
         this.duration = duration;
      }

      protected abstract void draw(Shapes.Ctx var1, float var2, float var3);
   }

   @Environment(EnvType.CLIENT)
   public static final class Slash extends Shapes.Shape {
      final Vec3d center;
      final Vec3d a;
      final Vec3d b;
      final float radius;
      final float sweep;
      final float width;
      final int glow;
      final int core;

      public Slash(Vec3d center, Vec3d a, Vec3d b, float radius, float sweep, float width, float duration, int glow, int core) {
         super(duration);
         this.center = center;
         this.a = a;
         this.b = b;
         this.radius = radius;
         this.sweep = sweep;
         this.width = width;
         this.glow = glow;
         this.core = core;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float drawIn = Easing.outCubic(Math.min(1.0F, age / Math.min(0.12F, this.duration * 0.3F)));
         float fade = Shapes.fadeOut(k, 0.45F);
         int n = 26;
         Vec3d prev = null;
         float prevW = 0.0F;

         for (int i = 0; i <= n; i++) {
            float u = (float)i / n;
            float ang = this.sweep * u * drawIn;
            Vec3d p = this.center.add(this.a.multiply(Math.cos(ang) * this.radius)).add(this.b.multiply(Math.sin(ang) * this.radius));
            float w = this.width * (float)Math.pow(Math.sin(Math.PI * u), 0.75) * (0.4F + 0.6F * fade);
            if (prev != null) {
               c.ribbon(prev, p, prevW * 3.2F, w * 3.2F, Colors.fade(this.glow, 0.35F * fade), Colors.fade(this.glow, 0.35F * fade));
               c.ribbon(prev, p, prevW, w, Colors.fade(this.core, fade), Colors.fade(this.core, fade));
            }

            prev = p;
            prevW = w;
         }
      }
   }

   @Environment(EnvType.CLIENT)
   static final class Store {
      List<Shapes.Shape> live = new ArrayList();
      List<Shapes.Shape> pending = new ArrayList();
      List<Shapes.Script> once = new ArrayList();
   }

   @Environment(EnvType.CLIENT)
   public static final class Text extends Shapes.Shape {
      final Vec3d pos;
      final String text;
      final float size;
      final float rise;
      final int color;
      final boolean glitch;
      private boolean pixelFont;

      public Shapes.Text minecraftFont() {
         this.pixelFont = true;
         return this;
      }

      public Text(Vec3d pos, String text, float size, float rise, float duration, int color, boolean glitch) {
         super(duration);
         this.pos = pos;
         this.text = text;
         this.size = size;
         this.rise = rise;
         this.color = color;
         this.glitch = glitch;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float pop = Easing.outBack(Math.min(1.0F, age / 0.22F));
         float a = Shapes.fadeOut(k, 0.7F);
         double y = this.pos.y + this.rise * age;
         double dist = Math.sqrt(c.cam.squaredDistanceTo(this.pos));
         float s = this.size * pop * (float)Math.max(1.0, dist / 12.0);
         if (this.glitch) {
            Random r = new Random((long)(age * 24.0F) * 977L + this.text.hashCode());
            float j = s * 0.06F;
            if (r.nextFloat() < 0.15F) {
               return;
            }

            float ox = (r.nextFloat() - 0.5F) * j;
            float oy = (r.nextFloat() - 0.5F) * j;
            c.text(
               this.text,
               this.pos.x + c.right.x * (ox - j),
               y + c.right.y * (ox - j) + oy,
               this.pos.z + c.right.z * (ox - j),
               s,
               Colors.fade(-16715521, a * 0.8F)
            );
            c.text(
               this.text,
               this.pos.x + c.right.x * (ox + j),
               y + c.right.y * (ox + j) - oy,
               this.pos.z + c.right.z * (ox + j),
               s,
               Colors.fade(-54314, a * 0.8F)
            );
         }

         SdfFont font = this.pixelFont ? Fonts.minecraft() : null;
         if (font != null) {
            c.text(font, this.text, this.pos.x, y, this.pos.z, s * 1.15F, Colors.fade(this.color, a));
         } else {
            c.text(this.text, this.pos.x, y, this.pos.z, s, Colors.fade(this.color, a));
         }
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Wings extends Shapes.Shape {
      final Vec3d base;
      final float yaw;
      final float span;
      final float riseSpeed;
      final int color;

      public Wings(Vec3d base, float yaw, float span, float riseSpeed, float duration, int color) {
         super(duration);
         this.base = base;
         this.yaw = yaw;
         this.span = span;
         this.riseSpeed = riseSpeed;
         this.color = color;
      }

      @Override
      protected void draw(Shapes.Ctx c, float age, float k) {
         float unfold = Easing.outCubic(Math.min(1.0F, age / 0.7F));
         float a = Shapes.fadeOut(k, 0.65F) * Math.min(1.0F, age / 0.2F);
         float beat = (float)Math.sin(age * 3.2F) * 0.12F;
         double y = this.base.y + this.riseSpeed * age * age * 0.5;
         Vec3d side = new Vec3d(Math.cos(this.yaw), 0.0, Math.sin(this.yaw));
         int feathers = 8;

         for (int s = -1; s <= 1; s += 2) {
            Vec3d shoulder = new Vec3d(this.base.x, y, this.base.z).add(side.multiply(0.12 * s));

            for (int i = 0; i < feathers; i++) {
               float f = (float)i / (feathers - 1);
               float ang = (float)Math.toRadians((-10.0F + f * 115.0F) * unfold + (1.0F - unfold) * 80.0F) + beat;
               float len = this.span * (0.55F + 0.45F * (float)Math.sin(Math.PI * (0.25F + f * 0.6F)));
               Vec3d dir = side.multiply(Math.cos(ang) * s).add(0.0, Math.sin(ang), 0.0);
               Vec3d tip = shoulder.add(dir.multiply(len));
               Vec3d mid = shoulder.add(dir.multiply(len * 0.5)).add(0.0, -0.06 * f, 0.0);
               int cc = Colors.fade(this.color, a * (0.6F + 0.4F * f));
               c.ribbon(shoulder, mid, 0.03F, 0.08F, cc, cc);
               c.ribbon(mid, tip, 0.08F, 0.01F, cc, Colors.fade(this.color, a * 0.4F));
            }
         }
      }
   }
}
