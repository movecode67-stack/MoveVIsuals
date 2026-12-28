package com.poppo.wifiVisuals.client.wardrobe;

import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.compat.MeshGpu;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class MeshQueue {
   private static final List<MeshQueue.Item> WAITING = new ArrayList();
   private static final List<MeshQueue.Item> POOL = new ArrayList();
   private static final List<MeshQueue.Item> READY = new ArrayList();
   private static boolean broken;
   private static boolean shaders;
   private static int failures;
   private static long asked;
   private static long again;
   private static Method inUse;
   private static Object iris;
   private static boolean looked;

   private MeshQueue() {
   }

   public static boolean on() {
      if (broken && failures < 5 && System.currentTimeMillis() > again) {
         broken = false;
      }

      return !broken && !shaderPack();
   }

   public static boolean shaderPack() {
      long now = System.currentTimeMillis();
      if (now - asked < 500L) {
         return shaders;
      }

      asked = now;
      if (!looked) {
         looked = true;

         try {
            Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            iris = api.getMethod("getInstance", new Class[0]).invoke(null, new Object[0]);
            inUse = api.getMethod("isShaderPackInUse", new Class[0]);
         } catch (ReflectiveOperationException | LinkageError e) {
            inUse = null;
         }
      }

      try {
         shaders = inUse != null && (Boolean)inUse.invoke(iris, new Object[0]);
      } catch (ReflectiveOperationException e) {
         shaders = true;
      }

      return shaders;
   }

   static MeshQueue.Item add(Object key, CosmeticModel m, int light) {
      MeshGpu.Mesh mesh = m.mesh();
      if (mesh == null) {
         return null;
      }

      MeshQueue.Item i = POOL.isEmpty() ? new MeshQueue.Item() : (MeshQueue.Item)POOL.remove(POOL.size() - 1);
      i.mesh = mesh;
      i.key = key;
      i.light = light;
      i.count = m.bones();
      if (i.bones.length < i.count * 12) {
         i.bones = new float[i.count * 12];
      } else {
         Arrays.fill(i.bones, 0, i.count * 12, 0.0F);
      }

      WAITING.add(i);
      return i;
   }

   static void row(float[] out, int bone, Matrix4f m) {
      int o = bone * 12;
      out[o] = m.m00();
      out[o + 1] = m.m10();
      out[o + 2] = m.m20();
      out[o + 3] = m.m30();
      out[o + 4] = m.m01();
      out[o + 5] = m.m11();
      out[o + 6] = m.m21();
      out[o + 7] = m.m31();
      out[o + 8] = m.m02();
      out[o + 9] = m.m12();
      out[o + 10] = m.m22();
      out[o + 11] = m.m32();
   }

   public static void flush(Object key) {
      if (!WAITING.isEmpty()) {
         READY.clear();

         for (int i = 0; i < WAITING.size(); i++) {
            if (((MeshQueue.Item)WAITING.get(i)).key == key) {
               READY.add((MeshQueue.Item)WAITING.get(i));
            }
         }

         if (!READY.isEmpty()) {
            if (READY.size() == WAITING.size()) {
               WAITING.clear();
            } else {
               WAITING.removeAll(READY);
            }

            try {
               MeshGpu.draw(READY);
            } catch (RuntimeException | LinkageError e) {
               broken = true;
               failures++;
               again = System.currentTimeMillis() + 5000L;
               WifiVisualsClient.LOGGER.error("Cosmetics go back to the slower way of drawing for a while", e);
            }

            for (MeshQueue.Item i : READY) {
               i.key = null;
               i.mesh = null;
               if (POOL.size() < 512) {
                  POOL.add(i);
               }
            }

            READY.clear();
         }
      }
   }

   public static void frame() {
      if (!WAITING.isEmpty()) {
         WAITING.clear();
      }

      MeshGpu.frame();
   }

   static void fail(Throwable e) {
      broken = true;
      failures = 99;
      WifiVisualsClient.LOGGER.error("Cosmetics could not be put on the graphics card", e);
   }

   @Environment(EnvType.CLIENT)
   public static final class Item {
      public MeshGpu.Mesh mesh;
      public float[] bones = new float[144];
      public int count;
      public int light;
      Object key;
   }
}
