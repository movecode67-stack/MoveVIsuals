package com.poppo.wifiVisuals.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class SkyColors {
   private SkyColors() {
   }

   public static int argb(int c) {
      return 0xFF000000 | c & 16777215;
   }
}
