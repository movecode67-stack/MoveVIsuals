package com.poppo.wifiVisuals.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.compat.gl.WifiShaders;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.gui.PlayerSkinDrawer;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormat.DrawMode;
import org.joml.Matrix4f;
import org.joml.Vector4f;

@Environment(EnvType.CLIENT)
public final class Gui {
   private static final VertexFormat FORMAT = VertexFormats.POSITION_COLOR_TEXTURE_OVERLAY_LIGHT_NORMAL;
   private static int scissorDepth;

   private Gui() {
   }

   public static void reset() {
      scissorDepth = 0;
   }

   public static void push(DrawContext ctx) {
      ctx.getMatrices().push();
   }

   public static void pop(DrawContext ctx) {
      ctx.getMatrices().pop();
   }

   public static void translate(DrawContext ctx, float x, float y) {
      ctx.getMatrices().translate(x, y, 0.0F);
   }

   public static void scale(DrawContext ctx, float sx, float sy) {
      ctx.getMatrices().scale(sx, sy, 1.0F);
   }

   public static void rotate(DrawContext ctx, float radians) {
      ctx.getMatrices().multiply(RotationAxis.POSITIVE_Z.rotation(radians));
   }

   public static void multiply(DrawContext ctx, float m00, float m01, float m10, float m11, float m20, float m21) {
      ctx.getMatrices().multiplyPositionMatrix(new Matrix4f(m00, m01, 0.0F, 0.0F, m10, m11, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, m20, m21, 0.0F, 1.0F));
   }

   public static float[] toScreen(DrawContext ctx, float x, float y) {
      Vector4f v = ctx.getMatrices().peek().getPositionMatrix().transform(new Vector4f(x, y, 0.0F, 1.0F));
      return new float[]{v.x, v.y};
   }

   public static void pushScissor(DrawContext ctx, float x, float y, float w, float h) {
      Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
      float minX = Float.MAX_VALUE;
      float minY = Float.MAX_VALUE;
      float maxX = -Float.MAX_VALUE;
      float maxY = -Float.MAX_VALUE;
      float[][] corners = new float[][]{{x, y}, {x + w, y}, {x, y + h}, {x + w, y + h}};
      Vector4f v = new Vector4f();

      for (float[] c : corners) {
         m.transform(v.set(c[0], c[1], 0.0F, 1.0F));
         minX = Math.min(minX, v.x);
         minY = Math.min(minY, v.y);
         maxX = Math.max(maxX, v.x);
         maxY = Math.max(maxY, v.y);
      }

      int x0 = (int)Math.floor(minX);
      int y0 = (int)Math.floor(minY);
      int x1 = Math.max(x0, (int)Math.ceil(maxX));
      int y1 = Math.max(y0, (int)Math.ceil(maxY));
      ctx.getMatrices().push();
      ctx.getMatrices().peek().getPositionMatrix().identity();

      try {
         ctx.enableScissor(x0, y0, x1, y1);
      } finally {
         ctx.getMatrices().pop();
      }

      scissorDepth++;
   }

   public static void popScissor(DrawContext ctx) {
      if (scissorDepth > 0) {
         scissorDepth--;
         ctx.disableScissor();
      }
   }

   public static void shape(
      DrawContext ctx,
      float x0,
      float y0,
      float x1,
      float y1,
      float cx,
      float cy,
      float hw,
      float hh,
      float radius,
      int mode,
      float param,
      float ex,
      float ey,
      int tl,
      int tr,
      int br,
      int bl
   ) {
      ShaderProgram shader = WifiShaders.get("ui_shape", "ui_shape", FORMAT, "gui");
      if (shader != null) {
         ctx.draw();
         Matrix4f pose = ctx.getMatrices().peek().getPositionMatrix();
         BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, FORMAT);
         int packedParam = mode * 4096 + Math.max(0, Math.min(4095, Math.round(param * 8.0F)));
         int shw = s16(hw * 8.0F);
         int shh = s16(hh * 8.0F);
         int sr = s16(radius * 8.0F);
         shapeVertex(bb, pose, x0, y0, tl, cx, cy, shw, shh, sr, packedParam, ex, ey);
         shapeVertex(bb, pose, x0, y1, bl, cx, cy, shw, shh, sr, packedParam, ex, ey);
         shapeVertex(bb, pose, x1, y1, br, cx, cy, shw, shh, sr, packedParam, ex, ey);
         shapeVertex(bb, pose, x1, y0, tr, cx, cy, shw, shh, sr, packedParam, ex, ey);
         draw(shader, bb);
      }
   }

   private static void shapeVertex(
      BufferBuilder bb, Matrix4f pose, float x, float y, int color, float cx, float cy, int hw, int hh, int r, int packedParam, float ex, float ey
   ) {
      bb.vertex(pose, x, y, 0.0F)
         .color(color)
         .texture(x - cx, y - cy)
         .overlay(hw, hh)
         .light(r, packedParam)
         .normal(ex, ey, 0.0F);
   }

   public static void glyphs(
      DrawContext ctx, Identifier atlas, float[] quads, int[] colors, int count, int edge, int softness, float minX, float minY, float maxX, float maxY
   ) {
      ShaderProgram shader = WifiShaders.get("ui_sdf", "ui_sdf", FORMAT, "gui");
      if (shader != null) {
         ctx.draw();
         Matrix4f pose = ctx.getMatrices().peek().getPositionMatrix();
         BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, FORMAT);

         for (int i = 0; i < count; i++) {
            int q = i * 8;
            float x0 = quads[q];
            float y0 = quads[q + 1];
            float x1 = quads[q + 2];
            float y1 = quads[q + 3];
            float u0 = quads[q + 4];
            float v0 = quads[q + 5];
            float u1 = quads[q + 6];
            float v1 = quads[q + 7];
            int cl = colors[i * 2];
            int cr = colors[i * 2 + 1];
            glyphVertex(bb, pose, x0, y0, u0, v0, cl, edge, softness);
            glyphVertex(bb, pose, x0, y1, u0, v1, cl, edge, softness);
            glyphVertex(bb, pose, x1, y1, u1, v1, cr, edge, softness);
            glyphVertex(bb, pose, x1, y0, u1, v0, cr, edge, softness);
         }

         RenderSystem.setShaderTexture(0, atlas);
         draw(shader, bb);
      }
   }

   private static void glyphVertex(BufferBuilder bb, Matrix4f pose, float x, float y, float u, float v, int color, int edge, int softness) {
      bb.vertex(pose, x, y, 0.0F).color(color).texture(u, v).overlay(0, 0).light(edge, softness).normal(0.0F, 0.0F, 1.0F);
   }

   private static void draw(ShaderProgram shader, BufferBuilder bb) {
      BuiltBuffer built = bb.endNullable();
      if (built != null) {
         RenderSystem.enableBlend();
         RenderSystem.blendFuncSeparate(770, 771, 1, 771);
         RenderSystem.depthFunc(519);
         RenderSystem.depthMask(false);
         RenderSystem.disableCull();
         RenderSystem.setShader(shader);
         BufferRenderer.drawWithGlobalProgram(built);
         RenderSystem.depthFunc(515);
         RenderSystem.depthMask(true);
         RenderSystem.enableCull();
         RenderSystem.defaultBlendFunc();
         RenderSystem.disableBlend();
      }
   }

   private static int s16(float v) {
      return Math.max(0, Math.min(32767, Math.round(v)));
   }

   public static void sprite(DrawContext ctx, Identifier sprite, int x, int y, int w, int h) {
      ctx.drawGuiTexture(RenderLayer::getGuiTextured, sprite, x, y, w, h);
   }

   public static void sprite(DrawContext ctx, Identifier sprite, int x, int y, int w, int h, int argb) {
      ctx.drawGuiTexture(RenderLayer::getGuiTextured, sprite, x, y, w, h, argb);
   }

   public static void effectIcon(DrawContext ctx, RegistryEntry<StatusEffect> effect, int x, int y, int size, int argb) {
      net.minecraft.client.texture.Sprite sprite = MinecraftClient.getInstance().getStatusEffectSpriteManager().getSprite(effect);
      ctx.drawSpriteStretched(RenderLayer::getGuiTextured, sprite, x, y, size, size, argb);
   }

   public static void texture(DrawContext ctx, Identifier texture, int x, int y, int w, int h, int argb) {
      ctx.drawTexture(RenderLayer::getGuiTextured, texture, x, y, 0.0F, 0.0F, w, h, w, h, argb);
   }

   public static void region(DrawContext ctx, Identifier texture, int x, int y, int w, int h, float u, float v, int rw, int rh, int tw, int th, int argb) {
      ctx.drawTexture(RenderLayer::getGuiTextured, texture, x, y, u, v, w, h, rw, rh, tw, th, argb);
   }

   public static void stackOverlay(DrawContext ctx, ItemStack stack, int x, int y) {
      ctx.drawStackOverlay(MinecraftClient.getInstance().textRenderer, stack, x, y);
   }

   public static void entity(DrawContext ctx, int x1, int y1, int x2, int y2, int size, float yOffset, float mouseX, float mouseY, LivingEntity e) {
      ctx.draw();
      ctx.getMatrices().push();
      ctx.getMatrices().peek().getPositionMatrix().identity();
      ctx.getMatrices().peek().getNormalMatrix().identity();

      try {
         InventoryScreen.drawEntity(ctx, x1, y1, x2, y2, size, yOffset, mouseX, mouseY, e);
      } finally {
         ctx.getMatrices().pop();
      }
   }

   public static boolean hasHead(Entity e) {
      return e instanceof AbstractClientPlayerEntity;
   }

   public static Identifier skinTexture(Entity e) {
      return e instanceof AbstractClientPlayerEntity p ? p.getSkinTextures().comp_1626() : null;
   }

   public static void playerHead(DrawContext ctx, Entity e, int x, int y, int size, int argb) {
      if (e instanceof AbstractClientPlayerEntity p) {
         PlayerSkinDrawer.draw(ctx, p.getSkinTextures(), x, y, size, argb);
      }
   }
}
