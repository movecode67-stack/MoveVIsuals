package com.poppo.wifiVisuals.client.render.world;

import com.poppo.wifiVisuals.client.compat.Mc;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.render.BuiltBuffer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
public final class WorldDraw {
   private static final Vector3f RIGHT = new Vector3f();
   private static final Vector3f UP = new Vector3f();
   private static final Vector3f FORWARD = new Vector3f();
   private static Vec3d camPos = Vec3d.ZERO;
   private static final Quaternionf ROT = new Quaternionf();
   private static Vec3d overridePos;
   private static Quaternionf overrideRot;

   private WorldDraw() {
   }

   public static void cameraOverride(Vec3d pos, Quaternionf rotation) {
      overridePos = pos;
      overrideRot = rotation;
      if (pos != null || MinecraftClient.getInstance().gameRenderer != null) {
         beginFrame();
      }
   }

   public static void beginFrame() {
      Quaternionf rot;
      if (overridePos != null) {
         camPos = overridePos;
         rot = overrideRot;
      } else {
         Camera cam = MinecraftClient.getInstance().gameRenderer.getCamera();
         camPos = Mc.camPos(cam);
         rot = cam.getRotation();
      }

      ROT.set(rot);
      RIGHT.set(1.0F, 0.0F, 0.0F).rotate(rot);
      UP.set(0.0F, 1.0F, 0.0F).rotate(rot);
      FORWARD.set(0.0F, 0.0F, -1.0F).rotate(rot);
   }

   public static Vec3d camera() {
      return camPos;
   }

   public static Quaternionf rotation() {
      return ROT;
   }

   public static Vector3f right() {
      return RIGHT;
   }

   public static Vector3f up() {
      return UP;
   }

   public static Vector3f forward() {
      return FORWARD;
   }

   public static void billboard(VertexConsumer vc, float x, float y, float z, float size, float rot, float u0, float v0, float u1, float v1, int color) {
      float c = (float)Math.cos(rot) * size;
      float s = (float)Math.sin(rot) * size;
      float rx = RIGHT.x * c + UP.x * s;
      float ry = RIGHT.y * c + UP.y * s;
      float rz = RIGHT.z * c + UP.z * s;
      float ux = UP.x * c - RIGHT.x * s;
      float uy = UP.y * c - RIGHT.y * s;
      float uz = UP.z * c - RIGHT.z * s;
      vc.vertex(x - rx - ux, y - ry - uy, z - rz - uz).texture(u0, v1).color(color);
      vc.vertex(x - rx + ux, y - ry + uy, z - rz + uz).texture(u0, v0).color(color);
      vc.vertex(x + rx + ux, y + ry + uy, z + rz + uz).texture(u1, v0).color(color);
      vc.vertex(x + rx - ux, y + ry - uy, z + rz - uz).texture(u1, v1).color(color);
   }

   public static void flat(VertexConsumer vc, float x, float y, float z, float size, float rot, float u0, float v0, float u1, float v1, int color) {
      float c = (float)Math.cos(rot) * size;
      float s = (float)Math.sin(rot) * size;
      vc.vertex(x - c + s, y, z - s - c).texture(u0, v0).color(color);
      vc.vertex(x - c - s, y, z - s + c).texture(u0, v1).color(color);
      vc.vertex(x + c - s, y, z + s + c).texture(u1, v1).color(color);
      vc.vertex(x + c + s, y, z + s - c).texture(u1, v0).color(color);
   }

   public static void streak(
      VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float width, float u0, float v0, float u1, float v1, int color0, int color1
   ) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float mx = (x0 + x1) * 0.5F;
      float my = (y0 + y1) * 0.5F;
      float mz = (z0 + z1) * 0.5F;
      float sx = dy * -mz - dz * -my;
      float sy = dz * -mx - dx * -mz;
      float sz = dx * -my - dy * -mx;
      float len = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(len < 1.0E-6F)) {
         float k = width / len;
         sx *= k;
         sy *= k;
         sz *= k;
         vc.vertex(x0 - sx, y0 - sy, z0 - sz).texture(u0, v0).color(color0);
         vc.vertex(x0 + sx, y0 + sy, z0 + sz).texture(u0, v1).color(color0);
         vc.vertex(x1 + sx, y1 + sy, z1 + sz).texture(u1, v1).color(color1);
         vc.vertex(x1 - sx, y1 - sy, z1 - sz).texture(u1, v0).color(color1);
      }
   }

   public static void ribbonSegment(
      VertexConsumer vc, float x0, float y0, float z0, float x1, float y1, float z1, float w0, float w1, int c0, int c1, float v0, float v1
   ) {
      float dx = x1 - x0;
      float dy = y1 - y0;
      float dz = z1 - z0;
      float mx = (x0 + x1) * 0.5F;
      float my = (y0 + y1) * 0.5F;
      float mz = (z0 + z1) * 0.5F;
      float sx = dy * -mz - dz * -my;
      float sy = dz * -mx - dx * -mz;
      float sz = dx * -my - dy * -mx;
      float len = (float)Math.sqrt(sx * sx + sy * sy + sz * sz);
      if (!(len < 1.0E-6F)) {
         sx /= len;
         sy /= len;
         sz /= len;
         vc.vertex(x0 - sx * w0, y0 - sy * w0, z0 - sz * w0).texture(-1.0F, v0).color(c0);
         vc.vertex(x0 + sx * w0, y0 + sy * w0, z0 + sz * w0).texture(1.0F, v0).color(c0);
         vc.vertex(x1 + sx * w1, y1 + sy * w1, z1 + sz * w1).texture(1.0F, v1).color(c1);
         vc.vertex(x1 - sx * w1, y1 - sy * w1, z1 - sz * w1).texture(-1.0F, v1).color(c1);
      }
   }

   public static void ringBand(VertexConsumer vc, float cx, float cy, float cz, float radius, float y0, float y1, int segments, int colorBottom, int colorTop) {
      for (int i = 0; i < segments; i++) {
         double a0 = i * Math.PI * 2.0 / segments;
         double a1 = (i + 1) * Math.PI * 2.0 / segments;
         float xa = cx + (float)Math.cos(a0) * radius;
         float za = cz + (float)Math.sin(a0) * radius;
         float xb = cx + (float)Math.cos(a1) * radius;
         float zb = cz + (float)Math.sin(a1) * radius;
         vc.vertex(xa, cy + y0, za).color(colorBottom);
         vc.vertex(xa, cy + y1, za).color(colorTop);
         vc.vertex(xb, cy + y1, zb).color(colorTop);
         vc.vertex(xb, cy + y0, zb).color(colorBottom);
      }
   }

   @Environment(EnvType.CLIENT)
   public static final class Batch {
      private final RenderLayer layer;
      private final BufferAllocator allocator;
      private BufferBuilder builder;

      public Batch(RenderLayer layer, int initialBytes) {
         this.layer = layer;
         this.allocator = new BufferAllocator(initialBytes);
      }

      public VertexConsumer begin() {
         if (this.builder == null) {
            this.builder = new BufferBuilder(this.allocator, this.layer.getDrawMode(), this.layer.getVertexFormat());
         }

         return this.builder;
      }

      public boolean active() {
         return this.builder != null;
      }

      public void draw() {
         if (this.builder != null) {
            BuiltBuffer built = this.builder.endNullable();
            this.builder = null;
            if (built != null) {
               try {
                  Mc.drawInWorld(this.layer, built);
               } finally {
                  built.close();
               }
            }
         }
      }
   }
}
