package com.poppo.wifiVisuals.client.render.world;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class SkyState {
   public static volatile int skyColor = -8869889;
   public static volatile float starBrightness;
   public static volatile float rainGradient = 1.0F;
   public static volatile boolean overworldSky = true;

   private SkyState() {
   }

   public static float rain() {
      return Math.max(0.0F, Math.min(1.0F, 1.0F - rainGradient));
   }

   public static float night() {
      return Math.max(0.0F, Math.min(1.0F, starBrightness / 0.5F));
   }
}
