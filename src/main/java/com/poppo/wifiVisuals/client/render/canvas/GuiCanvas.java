package com.poppo.wifiVisuals.client.render.canvas;

import com.poppo.wifiVisuals.client.compat.Gui;
import com.poppo.wifiVisuals.client.core.util.Colors;
import com.poppo.wifiVisuals.client.hud.Glass;
import com.poppo.wifiVisuals.client.render.ui.SdfFont;
import com.poppo.wifiVisuals.client.render.ui.Ui;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.gui.DrawContext;

@Environment(EnvType.CLIENT)
public final class GuiCanvas implements Canvas {
   private final DrawContext ctx;

   public GuiCanvas(DrawContext ctx) {
      this.ctx = ctx;
   }

   public DrawContext ctx() {
      return this.ctx;
   }

   @Override
   public boolean world() {
      return false;
   }

   @Override
   public void push() {
      Ui.push(this.ctx);
   }

   @Override
   public void pop() {
      Ui.pop(this.ctx);
   }

   @Override
   public void translate(float x, float y) {
      Ui.translate(this.ctx, x, y);
   }

   @Override
   public void scale(float sx, float sy) {
      Ui.scale(this.ctx, sx, sy);
   }

   @Override
   public void rotate(float radians) {
      Ui.rotate(this.ctx, radians);
   }

   @Override
   public void pushAlpha(float a) {
      Ui.pushAlpha(a);
   }

   @Override
   public void popAlpha() {
      Ui.popAlpha();
   }

   @Override
   public float alpha() {
      return Ui.alpha();
   }

   @Override
   public void rect(float x, float y, float w, float h, float r, int color) {
      Ui.rect(this.ctx, x, y, w, h, r, color);
   }

   @Override
   public void gradV(float x, float y, float w, float h, float r, int top, int bottom) {
      Ui.gradV(this.ctx, x, y, w, h, r, top, bottom);
   }

   @Override
   public void gradH(float x, float y, float w, float h, float r, int left, int right) {
      Ui.gradH(this.ctx, x, y, w, h, r, left, right);
   }

   @Override
   public void stroke(float x, float y, float w, float h, float r, float width, int color) {
      Ui.stroke(this.ctx, x, y, w, h, r, width, color);
   }

   @Override
   public void shadow(float x, float y, float w, float h, float r, float blur, int color) {
      Ui.shadow(this.ctx, x, y, w, h, r, blur, color);
   }

   @Override
   public void innerGlow(float x, float y, float w, float h, float r, float width, int color) {
      Ui.innerGlow(this.ctx, x, y, w, h, r, width, color);
   }

   @Override
   public void shine(float x, float y, float w, float h, float r) {
      Glass.shine(this.ctx, x, y, w, h, r);
   }

   @Override
   public void circle(float cx, float cy, float radius, int color) {
      Ui.circle(this.ctx, cx, cy, radius, color);
   }

   @Override
   public void circleGlow(float cx, float cy, float radius, float blur, int color) {
      Ui.circleGlow(this.ctx, cx, cy, radius, blur, color);
   }

   @Override
   public void ring(float cx, float cy, float radius, float thickness, int color) {
      Ui.ring(this.ctx, cx, cy, radius, thickness, color);
   }

   @Override
   public void arc(float cx, float cy, float radius, float thickness, float startTurns, float sweepTurns, int color) {
      Ui.arc(this.ctx, cx, cy, radius, thickness, startTurns, sweepTurns, color);
   }

   @Override
   public float textMid(SdfFont font, String s, float x, float cy, float size, int color) {
      return Ui.textMid(this.ctx, font, s, x, cy, size, color);
   }

   @Override
   public float textCenter(SdfFont font, String s, float cx, float cy, float size, int color) {
      return Ui.textCenter(this.ctx, font, s, cx, cy, size, color);
   }

   @Override
   public float textShadow(SdfFont font, String s, float x, float baseline, float size, int color) {
      return Ui.textShadow(this.ctx, font, s, x, baseline, size, color);
   }

   @Override
   public void icon(String name, float x, float y, float size, int color) {
      Ui.icon(this.ctx, name, x, y, size, color);
   }

   @Override
   public void iconFill(String name, float x, float y, float size, int color, float level) {
      if (!(level <= 0.003F)) {
         float top = y + size * (0.97F - 0.85F * Math.min(1.0F, level));
         Ui.pushScissor(this.ctx, x - 1.0F, top, size + 2.0F, y + size + 1.0F - top);
         Ui.icon(this.ctx, name, x, y, size, color);
         Ui.popScissor(this.ctx);
      }
   }

   @Override
   public void item(ItemStack stack, float x, float y) {
      if (!(Ui.alpha() <= 0.5F)) {
         Ui.push(this.ctx);
         Ui.translate(this.ctx, x, y);
         this.ctx.drawItem(stack, 0, 0);
         Ui.pop(this.ctx);
      }
   }

   @Override
   public void stackOverlay(ItemStack stack, float x, float y) {
      if (!(Ui.alpha() <= 0.5F)) {
         Ui.push(this.ctx);
         Ui.translate(this.ctx, x, y);
         Gui.stackOverlay(this.ctx, stack, 0, 0);
         Ui.pop(this.ctx);
      }
   }

   @Override
   public void playerHead(Entity e, float x, float y, float size, int argb) {
      if (!(Ui.alpha() <= 0.02F)) {
         Ui.push(this.ctx);
         Ui.translate(this.ctx, x, y);
         Ui.scale(this.ctx, size / 32.0F, size / 32.0F);
         Gui.playerHead(this.ctx, e, 0, 0, 32, Colors.fade(argb, Ui.alpha()));
         Ui.pop(this.ctx);
      }
   }

   @Override
   public boolean entityModel(LivingEntity e, float x, float y, float size) {
      if (Ui.alpha() <= 0.5F) {
         return false;
      }

      try {
         float[] a = Gui.toScreen(this.ctx, x, y);
         float[] b = Gui.toScreen(this.ctx, x + size, y + size);
         int x1 = Math.round(a[0]);
         int y1 = Math.round(a[1]);
         int x2 = Math.round(b[0]);
         int y2 = Math.round(b[1]);
         float hgt = Math.max(0.5F, Math.max(e.getHeight(), e.getWidth()));
         int scale = Math.max(4, Math.round((y2 - y1) * 0.8F / hgt));
         Gui.entity(this.ctx, x1, y1, x2, y2, scale, 0.0625F, (x1 + x2) / 2.0F + 40.0F, y1 + (y2 - y1) * 0.3F, e);
         return true;
      } catch (RuntimeException ignored) {
         return false;
      }
   }
}
