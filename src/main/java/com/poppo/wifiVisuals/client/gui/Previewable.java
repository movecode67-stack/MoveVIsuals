package com.poppo.wifiVisuals.client.gui;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public interface Previewable {
   float previewHeight(float var1);

   void drawPreview(DrawContext var1, float var2, float var3, float var4, float var5);

   default boolean mouseClicked(float mx, float my) {
      return false;
   }
}
