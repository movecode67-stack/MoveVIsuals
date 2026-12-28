package com.poppo.wifiVisuals.client.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.WifiVisualsClient;
import com.poppo.wifiVisuals.client.gui.preview.stage.Stage;
import java.util.Iterator;
import java.util.LinkedHashMap;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.ShaderProgramKeys;
import com.mojang.blaze3d.systems.ProjectionType;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.entity.EntityRenderDispatcher;

import net.minecraft.client.render.VertexFormat.DrawMode;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import org.joml.Matrix4f;
import org.joml.Matrix4fStack;
import org.lwjgl.opengl.GL11;

@Environment(EnvType.CLIENT)
public final class StageView {
   private static final LinkedHashMap<Long, SimpleFramebuffer> TARGETS = new LinkedHashMap(8, 0.75F, true);
   private static SimpleFramebuffer target;
   private static Framebuffer drawing;

   private StageView() {
   }

   public static Framebuffer drawing() {
      return drawing;
   }

   private static SimpleFramebuffer target(int pw, int ph) {
      long key = (long)pw << 32 | ph & 4294967295L;
      SimpleFramebuffer fb = (SimpleFramebuffer)TARGETS.get(key);
      if (fb == null) {
         if (TARGETS.size() >= 4) {
            Iterator<SimpleFramebuffer> it = TARGETS.values().iterator();
            ((SimpleFramebuffer)it.next()).delete();
            it.remove();
         }

         fb = new SimpleFramebuffer(pw, ph, true);
         TARGETS.put(key, fb);
      }

      return fb;
   }

   public static void init() {
   }

   public static void draw(DrawContext ctx, Stage stage, float x, float y, float w, float h) {
      if (!stage.failed()) {
         MinecraftClient mc = MinecraftClient.getInstance();
         if (mc.world != null) {
            float[] a = Gui.toScreen(ctx, x, y);
            float[] b = Gui.toScreen(ctx, x + w, y + h);
            double scale = mc.getWindow().getScaleFactor();
            int pw = (int)Math.round(Math.abs(b[0] - a[0]) * scale);
            int ph = (int)Math.round(Math.abs(b[1] - a[1]) * scale);
            if (pw >= 4 && ph >= 4) {
               ctx.draw();
               boolean scissor = GL11.glIsEnabled(3089);
               int[] box = new int[4];
               if (scissor) {
                  GL11.glGetIntegerv(3088, box);
                  RenderSystem.disableScissor();
               }

               boolean drawn = false;
               boolean post = false;

               try {
                  target = target(pw, ph);
                  if (stage.clear()) {
                     target.setClearColor(0.0F, 0.0F, 0.0F, 0.0F);
                  } else {
                     target.setClearColor(0.05F, 0.07F, 0.13F, 1.0F);
                  }

                  target.clear();
                  target.beginWrite(true);
                  drawing = target;
                  post = stage.wantsPost();
                  if (post) {
                     PostGpu.target(target);
                     stage.postBegin();
                  }

                  render(mc, stage, (float)pw / ph);
                  drawn = true;
               } catch (RuntimeException | LinkageError e) {
                  WifiVisualsClient.LOGGER.warn("Drawing the preview stage failed", e);
                  stage.fail(e);
               } finally {
                  drawing = null;
                  if (post) {
                     PostGpu.target(null);
                  }

                  mc.getFramebuffer().beginWrite(true);
                  DiffuseLighting.enableGuiDepthLighting();
                  RenderSystem.enableBlend();
                  RenderSystem.defaultBlendFunc();
                  RenderSystem.enableDepthTest();
                  RenderSystem.depthMask(true);
                  if (scissor) {
                     RenderSystem.enableScissor(box[0], box[1], box[2], box[3]);
                  }
               }

               if (drawn) {
                  blit(ctx, target.getColorAttachment(), x, y, w, h, stage.clear());
               }
            }
         }
      }
   }

   private static void render(MinecraftClient mc, Stage stage, float aspect) {
      RenderSystem.backupProjectionMatrix();
      Matrix4f proj = new Matrix4f().perspective((float)Math.toRadians(stage.fov(aspect)), aspect, 0.05F, 400.0F);
      RenderSystem.setProjectionMatrix(proj, ProjectionType.field_54953);
      Matrix4fStack mv = RenderSystem.getModelViewStack();
      mv.pushMatrix();
      mv.identity();
      net.minecraft.client.render.Fog fog = RenderSystem.getShaderFog();
      RenderSystem.setShaderFog(net.minecraft.client.render.Fog.DUMMY);
      RenderSystem.enableDepthTest();
      RenderSystem.depthMask(true);

      try {
         DiffuseLighting.enableForLevel();
         stage.drawBackdrop();
         mv.pushMatrix();
         mv.set(stage.view());
         DiffuseLighting.enableForLevel();
         EntityRenderDispatcher dispatcher = mc.getEntityRenderDispatcher();
         Immediate immediate = mc.getBufferBuilders().getEntityVertexConsumers();
         dispatcher.setRenderShadows(false);

         try {
            stage.drawActors((e, ex, ey, ez, yaw, partial) -> dispatcher.render(e, ex, ey, ez, partial, new MatrixStack(), immediate, 15728880), () -> {
               if (stage.worldItems()) {
                  WorldItems.flush();
               }

               HandDraw.stage(stage, immediate);
               immediate.draw();
            });
         } finally {
            dispatcher.setRenderShadows((Boolean)mc.options.getEntityShadows().getValue());
            mv.popMatrix();
         }

         stage.drawEffects();
         stage.drawPost(proj);
      } finally {
         RenderSystem.setShaderFog(fog);
         mv.popMatrix();
         RenderSystem.restoreProjectionMatrix();
      }
   }

   private static void blit(DrawContext ctx, int texture, float x, float y, float w, float h, boolean clear) {
      Matrix4f m = ctx.getMatrices().peek().getPositionMatrix();
      RenderSystem.setShaderTexture(0, texture);
      RenderSystem.setShader(ShaderProgramKeys.field_53879);
      if (clear) {
         RenderSystem.enableBlend();
      } else {
         RenderSystem.disableBlend();
      }

      BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE);
      bb.vertex(m, x, y, 0.0F).texture(0.0F, 1.0F);
      bb.vertex(m, x, y + h, 0.0F).texture(0.0F, 0.0F);
      bb.vertex(m, x + w, y + h, 0.0F).texture(1.0F, 0.0F);
      bb.vertex(m, x + w, y, 0.0F).texture(1.0F, 1.0F);
      BufferRenderer.drawWithGlobalProgram(bb.end());
      RenderSystem.enableBlend();
      RenderSystem.defaultBlendFunc();
   }
}
