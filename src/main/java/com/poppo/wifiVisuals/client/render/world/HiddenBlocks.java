package com.poppo.wifiVisuals.client.render.world;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.HashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.math.BlockPos;
import net.minecraft.client.MinecraftClient;

@Environment(EnvType.CLIENT)
public final class HiddenBlocks {
   private static final HashMap<Long, Integer> COUNTS = new HashMap();
   private static volatile LongOpenHashSet snapshot = new LongOpenHashSet();
   public static volatile boolean any;

   private HiddenBlocks() {
   }

   public static boolean hidden(long pos) {
      return snapshot.contains(pos);
   }

   public static void hide(long[] positions) {
      if (positions.length != 0) {
         for (long p : positions) {
            COUNTS.merge(p, 1, Integer::sum);
         }

         publish();
         rebuild(positions);
      }
   }

   public static void show(long[] positions) {
      if (positions.length != 0) {
         for (long p : positions) {
            int n = (Integer)COUNTS.getOrDefault(p, 0);
            if (n <= 1) {
               COUNTS.remove(p);
            } else {
               COUNTS.put(p, n - 1);
            }
         }

         publish();
         rebuild(positions);
      }
   }

   public static void clear() {
      COUNTS.clear();
      publish();
   }

   private static void publish() {
      LongOpenHashSet set = new LongOpenHashSet(COUNTS.size());

      for (Long p : COUNTS.keySet()) {
         set.add(p);
      }

      snapshot = set;
      any = !COUNTS.isEmpty();
   }

   private static void rebuild(long[] positions) {
      MinecraftClient mc = MinecraftClient.getInstance();
      if (mc.worldRenderer != null && mc.world != null) {
         int x0 = Integer.MAX_VALUE;
         int y0 = Integer.MAX_VALUE;
         int z0 = Integer.MAX_VALUE;
         int x1 = Integer.MIN_VALUE;
         int y1 = Integer.MIN_VALUE;
         int z1 = Integer.MIN_VALUE;

         for (long p : positions) {
            int x = BlockPos.unpackLongX(p);
            int y = BlockPos.unpackLongY(p);
            int z = BlockPos.unpackLongZ(p);
            x0 = Math.min(x0, x);
            y0 = Math.min(y0, y);
            z0 = Math.min(z0, z);
            x1 = Math.max(x1, x);
            y1 = Math.max(y1, y);
            z1 = Math.max(z1, z);
         }

         mc.worldRenderer.scheduleBlockRenders(x0 - 1, y0 - 1, z0 - 1, x1 + 1, y1 + 1, z1 + 1);
      }
   }
}
