package com.poppo.wifiVisuals.client.modules.entity;

import java.util.ArrayList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.Vec3d;
import net.minecraft.client.render.VertexConsumer;
import org.joml.Quaternionf;
import org.joml.Vector3f;

@Environment(EnvType.CLIENT)
final class KillWings {
   static final KillWings.Feather[] FEATHERS;
   private static final float[][] SPREAD;
   private static final float[][] FOLDED;

   private KillWings() {
   }

   private static void arm(float at, float open, float[] out) {
      float t = Math.max(0.0F, Math.min(0.9999F, at)) * 3.0F;
      int k = (int)t;
      float u = t - k;

      for (int i = 0; i < 2; i++) {
         float a = FOLDED[k][i] + (SPREAD[k][i] - FOLDED[k][i]) * open;
         float b = FOLDED[k + 1][i] + (SPREAD[k + 1][i] - FOLDED[k + 1][i]) * open;
         out[i] = a + (b - a) * u;
      }
   }

   static void draw(
      VertexConsumer vc,
      Vec3d cam,
      Vec3d shoulder,
      int side,
      float yaw,
      float pitch,
      float roll,
      float open,
      float beat,
      float lag,
      float sweep,
      float size,
      int tint,
      KillWings.Look look
   ) {
      if (!(size < 0.02F)) {
         float hinge = yaw + side * sweep;
         float lift = roll + side * beat * 0.42F;
         Quaternionf q = new Quaternionf().rotationYXZ(hinge, pitch, lift);
         Vector3f v = new Vector3f();
         float[] p = new float[2];

         for (int i = 0; i < FEATHERS.length; i++) {
            KillWings.Feather f = FEATHERS[i];
            arm(f.at, open, p);
            q.transform(v.set(side * p[0] * size, p[1] * size, f.depth * size));
            float degrees = f.folded + (f.spread - f.folded) * open + lag * 26.0F * f.at;
            float angle = (float)Math.toRadians(side > 0 ? degrees : 180.0F - degrees);
            float length = f.length * size * (0.78F + 0.22F * open);
            look.part(f, i)
               .draw(vc, cam, shoulder.x + v.x, shoulder.y + v.y, shoulder.z + v.z, hinge, pitch, lift + angle, length, length, tint);
         }
      }
   }

   static {
      List<KillWings.Feather> list = new ArrayList();

      for (int i = 0; i < 9; i++) {
         float t = i / 8.0F;
         list.add(new KillWings.Feather(0, 1.0F - 0.32F * t, 74.0F - 92.0F * t, -58.0F - 22.0F * t, 1.02F - 0.1F * Math.abs(t - 0.35F), -0.012F * i));
      }

      for (int i = 0; i < 7; i++) {
         float t = i / 6.0F;
         list.add(new KillWings.Feather(1, 0.66F - 0.44F * t, -24.0F - 40.0F * t, -78.0F - 6.0F * t, 1.04F - 0.12F * t, -0.11F - 0.012F * i));
      }

      for (int i = 0; i < 9; i++) {
         float t = i / 8.0F;
         list.add(new KillWings.Feather(2, 0.99F - 0.93F * t, 52.0F - 104.0F * t, -58.0F - 22.0F * t, 1.05F, 0.035F - 0.004F * i));
      }

      for (int i = 0; i < 6; i++) {
         float t = i / 5.0F;
         list.add(new KillWings.Feather(2, 0.9F - 0.8F * t, 34.0F - 96.0F * t, -60.0F - 20.0F * t, 0.72F, 0.065F - 0.004F * i));
      }

      FEATHERS = (KillWings.Feather[])list.toArray(new KillWings.Feather[0]);
      SPREAD = new float[][]{{0.0F, 0.0F}, {0.3F, 0.34F}, {0.78F, 0.6F}, {1.02F, 0.62F}};
      FOLDED = new float[][]{{0.0F, 0.0F}, {0.12F, 0.26F}, {0.17F, 0.36F}, {0.22F, 0.22F}};
   }

   @Environment(EnvType.CLIENT)
   record Feather(int kind, float at, float spread, float folded, float length, float depth) {
   }

   @Environment(EnvType.CLIENT)
   interface Look {
      BlockbenchEffectModel.Part part(KillWings.Feather var1, int var2);
   }
}
