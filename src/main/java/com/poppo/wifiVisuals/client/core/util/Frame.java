package com.poppo.wifiVisuals.client.core.util;

import com.poppo.wifiVisuals.client.wardrobe.MeshQueue;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.util.Util;

@Environment(EnvType.CLIENT)
public final class Frame {
   private static long lastNanos = Util.getMeasuringTimeNano();
   private static float delta = 0.016666668F;
   private static double time;
   private static double clock = Double.NaN;
   private static boolean still;

   private Frame() {
   }

   public static void clock(double seconds, boolean stopped) {
      clock = seconds;
      still = stopped;
   }

   public static double clock() {
      return clock;
   }

   public static boolean still() {
      return still;
   }

   public static void tick() {
      long now = Util.getMeasuringTimeNano();
      float d = (float)(now - lastNanos) / 1.0E9F;
      lastNanos = now;
      delta = Math.max(0.0F, Math.min(d, 0.1F));
      time = time + delta;
      MeshQueue.frame();
   }

   public static float delta() {
      return Double.isNaN(clock) ? delta : (still ? 0.0F : delta);
   }

   public static double time() {
      return Double.isNaN(clock) ? time : clock;
   }

   public static float timeF() {
      return (float)(time() % 3600.0);
   }
}
