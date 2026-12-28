package com.poppo.wifiVisuals.client.modules.entity;

import com.poppo.wifiVisuals.client.core.util.Colors;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.Identifier;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.OverlayTexture;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class KillBlock {
   private static final int[][] FACES = new int[][]{{3, 2, 0, 1}, {7, 3, 1, 5}, {6, 7, 5, 4}, {2, 6, 4, 0}, {2, 3, 7, 6}, {4, 5, 1, 0}};
   private static final int[][] NORMALS = new int[][]{{0, 0, -1}, {1, 0, 0}, {0, 0, 1}, {-1, 0, 0}, {0, 1, 0}, {0, -1, 0}};
   private static final float[] LIGHT = new float[]{0.85F, 0.76F, 0.85F, 0.76F, 1.0F, 0.6F};

   private KillBlock() {
   }

   static Identifier texture(String name) {
      return Identifier.of("minecraft", "textures/block/" + name + ".png");
   }

   static void draw(VertexConsumer sides, VertexConsumer ends, Vec3d cam, Vec3d center, float x, float y, float z, int tint) {
      draw(sides, ends, cam, center, x, y, z, 0.0F, 0.0F, 0.0F, tint, false);
   }

   static void draw(
      VertexConsumer sides,
      VertexConsumer ends,
      Vec3d cam,
      Vec3d center,
      float x,
      float y,
      float z,
      float yaw,
      float pitch,
      float roll,
      int tint,
      boolean facingOnly
   ) {
      if (!(x <= 0.001F) && !(y <= 0.001F) && !(z <= 0.001F) && Colors.alpha(tint) >= 3) {
         Quaternionf q = new Quaternionf().rotationYXZ(yaw, pitch, roll);
         Vector3f v = new Vector3f();
         Vector3f n = new Vector3f();
         Vec3d offset = center.subtract(cam);

         for (int face = 0; face < FACES.length; face++) {
            int[] axis = NORMALS[face];
            q.transform(n.set(axis[0], axis[1], axis[2]));
            double extent = Math.abs(axis[0]) * x + Math.abs(axis[1]) * y + Math.abs(axis[2]) * z;
            if (!facingOnly || !(-(offset.x * n.x + offset.y * n.y + offset.z * n.z) <= extent)) {
               VertexConsumer target = face < 4 ? sides : ends;
               int color = Colors.brightness(tint, LIGHT[face]);

               for (int i = 0; i < 4; i++) {
                  int corner = FACES[face][i];
                  q.transform(v.set((corner & 1) == 0 ? -x : x, (corner & 2) == 0 ? -y : y, (corner & 4) == 0 ? -z : z));
                  target.vertex((float)(offset.x + v.x), (float)(offset.y + v.y), (float)(offset.z + v.z))
                     .color(color)
                     .texture(i != 0 && i != 3 ? 1.0F : 0.0F, i < 2 ? 0.0F : 1.0F)
                     .overlay(OverlayTexture.DEFAULT_UV)
                     .light(15728880)
                     .normal(n.x, n.y, n.z);
               }
            }
         }
      }
   }
}
