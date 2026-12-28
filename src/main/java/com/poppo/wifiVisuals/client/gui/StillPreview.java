package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.setting.ModeSetting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public interface StillPreview {
   boolean hasStill(ModeSetting var1, String var2);

   void drawStill(DrawContext var1, ModeSetting var2, String var3, float var4, float var5, float var6, float var7, float var8);

   void releaseStills();
}
