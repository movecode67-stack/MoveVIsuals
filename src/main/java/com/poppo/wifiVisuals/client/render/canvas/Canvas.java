package com.poppo.wifiVisuals.client.render.canvas;

import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;

@Environment(EnvType.CLIENT)
public interface Canvas {
   boolean world();

   void push();

   void pop();

   void translate(float var1, float var2);

   void scale(float var1, float var2);

   default void scale(float s) {
      this.scale(s, s);
   }

   void rotate(float var1);

   void pushAlpha(float var1);

   void popAlpha();

   float alpha();

   void rect(float var1, float var2, float var3, float var4, float var5, int var6);

   void gradV(float var1, float var2, float var3, float var4, float var5, int var6, int var7);

   void gradH(float var1, float var2, float var3, float var4, float var5, int var6, int var7);

   void stroke(float var1, float var2, float var3, float var4, float var5, float var6, int var7);

   void shadow(float var1, float var2, float var3, float var4, float var5, float var6, int var7);

   void innerGlow(float var1, float var2, float var3, float var4, float var5, float var6, int var7);

   void shine(float var1, float var2, float var3, float var4, float var5);

   void circle(float var1, float var2, float var3, int var4);

   void circleGlow(float var1, float var2, float var3, float var4, int var5);

   void ring(float var1, float var2, float var3, float var4, int var5);

   void arc(float var1, float var2, float var3, float var4, float var5, float var6, int var7);

   float textMid(SdfFont var1, String var2, float var3, float var4, float var5, int var6);

   float textCenter(SdfFont var1, String var2, float var3, float var4, float var5, int var6);

   float textShadow(SdfFont var1, String var2, float var3, float var4, float var5, int var6);

   void icon(String var1, float var2, float var3, float var4, int var5);

   void iconFill(String var1, float var2, float var3, float var4, int var5, float var6);

   void item(ItemStack var1, float var2, float var3);

   void stackOverlay(ItemStack var1, float var2, float var3);

   void playerHead(Entity var1, float var2, float var3, float var4, int var5);

   boolean entityModel(LivingEntity var1, float var2, float var3, float var4);
}
