package com.poppo.wifiVisuals.client.render.ui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class Fonts {
   public static final SdfFont REGULAR = new SdfFont("inter_medium");
   public static final SdfFont BOLD = new SdfFont("inter_semibold");
   public static final SdfFont DISPLAY = new SdfFont("inter_display");
   public static final SdfFont POPPINS = new SdfFont("poppins_bold");
   public static final SdfFont SERIF = new SdfFont("lora_bold");
   public static final SdfFont ITALIC = new SdfFont("lora_italic");

   private Fonts() {
   }

   public static SdfFont minecraft() {
      return MinecraftFont.get();
   }
}
