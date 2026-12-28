package com.poppo.wifiVisuals.client.gui;

import com.poppo.wifiVisuals.client.core.setting.Setting;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public abstract class SettingRow {
   public final Setting<?> setting;
   protected float x;
   protected float y;
   protected float w;
   protected float appear;

   protected SettingRow(Setting<?> setting) {
      this.setting = setting;
   }

   public boolean visible() {
      return this.setting == null || this.setting.isVisible();
   }

   public abstract float height(float var1);

   public final void layout(float x, float y, float w) {
      this.x = x;
      this.y = y;
      this.w = w;
   }

   public abstract void render(DrawContext var1, float var2, float var3, boolean var4);

   public boolean mouseClicked(float mx, float my, int button) {
      return false;
   }

   public void mouseDragged(float mx, float my, boolean shift) {
   }

   public void mouseReleased() {
   }

   public boolean mouseScrolled(float mx, float my, double amount) {
      return false;
   }

   public String tooltip(float mx, float my) {
      if (this.setting == null) {
         return null;
      } else {
         return mx >= this.x && mx <= this.x + this.w * 0.6F && my >= this.y && my <= this.y + 14.0F ? this.setting.tooltip() : null;
      }
   }

   public boolean isDragging() {
      return false;
   }
}
