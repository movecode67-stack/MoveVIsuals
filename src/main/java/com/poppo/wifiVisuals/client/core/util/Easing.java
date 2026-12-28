package com.poppo.wifiVisuals.client.core.util;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Easing {
   private Easing() {
   }

   public static float clamp01(float t) {
      return t < 0.0F ? 0.0F : (t > 1.0F ? 1.0F : t);
   }

   public static float outCubic(float t) {
      t = clamp01(t);
      float f = 1.0F - t;
      return 1.0F - f * f * f;
   }

   public static float inOutCubic(float t) {
      t = clamp01(t);
      return t < 0.5F ? 4.0F * t * t * t : 1.0F - (float)Math.pow(-2.0F * t + 2.0F, 3.0) / 2.0F;
   }

   public static float outQuint(float t) {
      t = clamp01(t);
      float f = 1.0F - t;
      return 1.0F - f * f * f * f * f;
   }

   public static float outBack(float t) {
      t = clamp01(t);
      float c1 = 1.70158F;
      float c3 = c1 + 1.0F;
      float f = t - 1.0F;
      return 1.0F + c3 * f * f * f + c1 * f * f;
   }

   public static float outExpo(float t) {
      t = clamp01(t);
      return t >= 1.0F ? 1.0F : 1.0F - (float)Math.pow(2.0, -10.0F * t);
   }

   public static float inOutSine(float t) {
      t = clamp01(t);
      return -((float)(Math.cos(Math.PI * t) - 1.0)) / 2.0F;
   }

   public static float smooth(float t) {
      t = clamp01(t);
      return t * t * (3.0F - 2.0F * t);
   }
}
