package com.poppo.wifiVisuals.client.core;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.world.ClientWorld;

@Environment(EnvType.CLIENT)
public final class ServerTickRate {
   private static ClientWorld world;
   private static long lastAge;
   private static long lastNanos;
   private static float rate = Float.NaN;

   private ServerTickRate() {
   }

   public static void sample(ClientWorld current) {
      long now = System.nanoTime();
      long age = current.method_28104().getTime();
      long elapsed = now - lastNanos;
      long ticks = age - lastAge;
      if (world == current && ticks > 0L && elapsed <= 8000000000L) {
         if (elapsed < 250000000L) {
            return;
         }

         float observed = Math.min(current.getTickManager().getTickRate(), (float)ticks * (1.0E9F / (float)elapsed));
         rate = Float.isNaN(rate) ? observed : rate + (observed - rate) * 0.35F;
      } else {
         rate = Float.NaN;
      }

      world = current;
      lastAge = age;
      lastNanos = now;
   }

   public static float estimate(ClientWorld current) {
      return world == current && System.nanoTime() - lastNanos < 5000000000L ? rate : Float.NaN;
   }

   public static void clear() {
      world = null;
      rate = Float.NaN;
   }
}
