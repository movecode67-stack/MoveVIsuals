package com.poppo.wifiVisuals.client.compat;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.compat.gl.WifiShaders;
import com.poppo.wifiVisuals.client.render.post.UboWriter;
import java.nio.ByteBuffer;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.gl.Framebuffer;
import net.minecraft.client.render.BufferRenderer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.SimpleFramebuffer;
import net.minecraft.client.render.BuiltBuffer;
import net.minecraft.client.render.VertexFormat.DrawMode;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class PostGpu {
   public static final int PROBE_W = 512;
   public static final int PROBE_H = 256;
   private static SimpleFramebuffer copyA;
   private static SimpleFramebuffer copyB;
   private static SimpleFramebuffer copyC;
   private static SimpleFramebuffer probe;
   private static int colorOnlyFbo = -1;
   private static int texW = -1;
   private static int texH = -1;
   private static final Map<PostGpu.Block, Integer> BUFFERS = new EnumMap(PostGpu.Block.class);
   private static ByteBuffer scratch;
   private static Framebuffer target;
   private static SimpleFramebuffer oCopyA;
   private static SimpleFramebuffer oCopyB;
   private static SimpleFramebuffer oCopyC;
   private static int oTexW = -1;
   private static int oTexH = -1;

   private PostGpu() {
   }

   private static Framebuffer main() {
      return target != null ? target : MinecraftClient.getInstance().getFramebuffer();
   }

   public static void target(Framebuffer fb) {
      boolean swap = fb == null != (target == null);
      target = fb;
      if (swap) {
         SimpleFramebuffer f = copyA;
         copyA = oCopyA;
         oCopyA = f;
         f = copyB;
         copyB = oCopyB;
         oCopyB = f;
         f = copyC;
         copyC = oCopyC;
         oCopyC = f;
         int i = texW;
         texW = oTexW;
         oTexW = i;
         i = texH;
         texH = oTexH;
         oTexH = i;
      }
   }

   public static int width() {
      return texW;
   }

   public static int height() {
      return texH;
   }

   public static boolean sizeMatches() {
      Framebuffer fb = main();
      return fb.textureWidth == texW && fb.textureHeight == texH;
   }

   public static void prepare() {
      RenderSystem.assertOnRenderThread();
      Framebuffer fb = main();
      int w = fb.textureWidth;
      int h = fb.textureHeight;
      if (copyA == null || w != texW || h != texH) {
         if (copyA != null) {
            copyA.delete();
         }

         if (copyB != null) {
            copyB.delete();
         }

         if (copyC != null) {
            copyC.delete();
         }

         copyA = new SimpleFramebuffer(w, h, true);
         copyB = new SimpleFramebuffer(w, h, true);
         copyC = new SimpleFramebuffer(w, h, true);
         copyA.setTexFilter(9729);
         copyB.setTexFilter(9729);
         copyC.setTexFilter(9729);
         texW = w;
         texH = h;
      }

      if (probe == null) {
         probe = new SimpleFramebuffer(512, 256, false);
         probe.setTexFilter(9729);
         GlStateManager._bindTexture(probe.getColorAttachment());
         GlStateManager._texParameter(3553, 10242, 10497);
         GlStateManager._bindTexture(0);
      }

      fb.beginWrite(false);
   }

   public static void copyColor(PostGpu.Tex dst) {
      Framebuffer fb = main();
      Framebuffer target = dst == PostGpu.Tex.TERRAIN_COLOR ? copyB : (dst == PostGpu.Tex.HAND_BACK ? copyC : copyA);
      GlStateManager._glBindFramebuffer(36008, fb.fbo);
      GlStateManager._glBindFramebuffer(36009, target.fbo);
      GlStateManager._glBlitFrameBuffer(0, 0, texW, texH, 0, 0, texW, texH, 16384, 9728);
      fb.beginWrite(false);
   }

   public static void copyDepth(PostGpu.Tex dst) {
      Framebuffer fb = main();
      Framebuffer target = dst == PostGpu.Tex.TERRAIN_DEPTH ? copyB : (dst == PostGpu.Tex.ENTITY_DEPTH ? copyC : copyA);
      target.copyDepthFrom(fb);
      fb.beginWrite(false);
   }

   public static void uniforms(PostGpu.Block block, int size, Consumer<UboWriter> writer) {
      if (scratch == null || scratch.capacity() < size) {
         if (scratch != null) {
            MemoryUtil.memFree(scratch);
         }

         scratch = MemoryUtil.memAlloc(Math.max(size, 4096));
      }

      final ByteBuffer buf = scratch;
      buf.clear();
      MemoryUtil.memSet(MemoryUtil.memAddress(buf), 0, size);
      writer.accept(new UboWriter() {
         @Override
         public UboWriter putVec4(float x, float y, float z, float w) {
            int p = buf.position();
            buf.putFloat(p, x).putFloat(p + 4, y).putFloat(p + 8, z).putFloat(p + 12, w);
            buf.position(p + 16);
            return this;
         }

         @Override
         public UboWriter putMat4f(Matrix4f m) {
            int p = buf.position();
            m.get(p, buf);
            buf.position(p + 64);
            return this;
         }
      });
      buf.position(0);
      buf.limit(size);
      Integer id = (Integer)BUFFERS.get(block);
      if (id == null) {
         id = GlStateManager._glGenBuffers();
         BUFFERS.put(block, id);
      }

      GlStateManager._glBindBuffer(35345, id);
      GL15.glBufferData(35345, buf, 35048);
      GlStateManager._glBindBuffer(35345, 0);
      buf.clear();
   }

   public static void screen(String shader, PostGpu.Tex depth, PostGpu.Bind... extra) {
      screen(shader, depth, PostGpu.Block.FX, extra);
   }

   public static void screen(String shader, PostGpu.Tex depth, PostGpu.Block primary, PostGpu.Bind... extra) {
      ShaderProgram p = program("post_quad", shader, VertexFormats.POSITION, "position");
      copyColor(PostGpu.Tex.SCENE);
      p.addSamplerTexture("SceneSampler", texture(PostGpu.Tex.SCENE));
      p.addSamplerTexture("DepthSampler", texture(depth));
      bindBlock(primary);

      for (PostGpu.Bind b : extra) {
         if (b.block() != null) {
            bindBlock(b.block());
         } else {
            p.addSamplerTexture(b.sampler(), texture(b.tex()));
         }
      }

      bindColorOnly();
      fullscreen(p);
      main().beginWrite(true);
   }

   public static boolean probe(Identifier noiseTexture) {
      ShaderProgram p = program("post_quad", "sky_probe", VertexFormats.POSITION, "position");
      RenderSystem.setShaderTexture(0, noiseTexture);
      bindBlock(PostGpu.Block.FX);
      probe.beginWrite(true);
      fullscreen(p);
      main().beginWrite(true);
      return true;
   }

   public static void grade() {
      ShaderProgram p = program("post_quad", "post_grade", VertexFormats.POSITION, "position");
      copyColor(PostGpu.Tex.SCENE);
      p.addSamplerTexture("SceneSampler", texture(PostGpu.Tex.SCENE));
      bindBlock(PostGpu.Block.GRADE);
      bindColorOnly();
      fullscreen(p);
      main().beginWrite(true);
   }

   public static void particles(Consumer<BufferBuilder> emitter, boolean additive) {
      ShaderProgram p = program("ambient", "ambient", VertexFormats.POSITION_TEXTURE_COLOR, "position_texture_color");
      BufferBuilder builder = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE_COLOR);
      emitter.accept(builder);
      BuiltBuffer built = builder.endNullable();
      if (built != null) {
         p.addSamplerTexture("DepthSampler", texture(PostGpu.Tex.DEPTH));
         bindBlock(PostGpu.Block.FX);
         main().beginWrite(true);
         RenderSystem.enableDepthTest();
         RenderSystem.depthFunc(515);
         RenderSystem.depthMask(false);
         RenderSystem.enableBlend();
         if (additive) {
            RenderSystem.blendFunc(770, 1);
         } else {
            RenderSystem.blendFunc(770, 771);
         }

         RenderSystem.disableCull();
         RenderSystem.setShader(p);
         BufferRenderer.drawWithGlobalProgram(built);
         restoreState();
      }
   }

   private static ShaderProgram program(String vertex, String fragment, VertexFormat format, String formatName) {
      ShaderProgram p = WifiShaders.get(vertex, fragment, format, formatName);
      if (p == null) {
         throw new IllegalStateException("the shader " + fragment + " is not available");
      } else {
         return p;
      }
   }

   private static void bindBlock(PostGpu.Block block) {
      Integer id = (Integer)BUFFERS.get(block);
      if (id != null) {
         GL30.glBindBufferBase(35345, WifiShaders.binding(block.glslName), id);
      }
   }

   private static void bindColorOnly() {
      Framebuffer fb = main();
      if (colorOnlyFbo < 0) {
         colorOnlyFbo = GlStateManager.glGenFramebuffers();
      }

      GlStateManager._glBindFramebuffer(36160, colorOnlyFbo);
      GlStateManager._glFramebufferTexture2D(36160, 36064, 3553, fb.getColorAttachment(), 0);
      GlStateManager._viewport(0, 0, fb.textureWidth, fb.textureHeight);
   }

   public static void reset() {
      RenderSystem.assertOnRenderThread();
      if (target == null) {
         if (copyA != null) {
            copyA.delete();
         }

         if (copyB != null) {
            copyB.delete();
         }

         if (copyC != null) {
            copyC.delete();
         }

         copyC = null;
         copyB = null;
         copyA = null;
         texH = -1;
         texW = -1;
      }

      if (colorOnlyFbo >= 0) {
         GlStateManager._glDeleteFramebuffers(colorOnlyFbo);
         colorOnlyFbo = -1;
      }

      restoreState();
      main().beginWrite(true);
   }

   private static void fullscreen(ShaderProgram p) {
      RenderSystem.depthFunc(519);
      RenderSystem.depthMask(false);
      RenderSystem.disableBlend();
      RenderSystem.disableCull();
      RenderSystem.setShader(p);
      BufferBuilder bb = Tessellator.getInstance().begin(DrawMode.field_27379, VertexFormats.POSITION);
      bb.vertex(0.0F, 0.0F, 0.0F);
      bb.vertex(0.0F, 0.0F, 0.0F);
      bb.vertex(0.0F, 0.0F, 0.0F);
      BufferRenderer.drawWithGlobalProgram(bb.end());
      restoreState();
   }

   private static void restoreState() {
      RenderSystem.depthFunc(515);
      RenderSystem.depthMask(true);
      RenderSystem.disableBlend();
      RenderSystem.defaultBlendFunc();
      RenderSystem.enableCull();
   }

   private static int texture(PostGpu.Tex t) {
      return switch (t) {
         case SCENE, ENTITY_COLOR -> copyA.getColorAttachment();
         case DEPTH -> copyA.getDepthAttachment();
         case TERRAIN_DEPTH -> copyB.getDepthAttachment();
         case TERRAIN_COLOR -> copyB.getColorAttachment();
         case PROBE -> probe.getColorAttachment();
         case MAIN_DEPTH -> main().getDepthAttachment();
         case ENTITY_DEPTH -> copyC != null ? copyC.getDepthAttachment() : main().getDepthAttachment();
         case HAND_BACK -> copyC.getColorAttachment();
      };
   }

   @Environment(EnvType.CLIENT)
   public record Bind(String sampler, PostGpu.Tex tex, boolean linear, boolean repeatX, PostGpu.Block block) {
      public static PostGpu.Bind tex(String sampler, PostGpu.Tex tex, boolean linear) {
         return new PostGpu.Bind(sampler, tex, linear, false, null);
      }

      public static PostGpu.Bind wrapX(String sampler, PostGpu.Tex tex) {
         return new PostGpu.Bind(sampler, tex, true, true, null);
      }

      public static PostGpu.Bind ubo(PostGpu.Block block) {
         return new PostGpu.Bind(null, null, false, false, block);
      }
   }

   @Environment(EnvType.CLIENT)
   public enum Block {
      FX("WifiFx"),
      ATMO("WifiAtmo"),
      GLASS("WifiGlass"),
      MOTION("WifiMotion"),
      GRADE("WifiGrade"),
      HAND("WifiHand");

      public final String glslName;

      Block(String glslName) {
         this.glslName = glslName;
      }
   }

   @Environment(EnvType.CLIENT)
   public enum Tex {
      SCENE,
      DEPTH,
      TERRAIN_DEPTH,
      TERRAIN_COLOR,
      PROBE,
      MAIN_DEPTH,
      ENTITY_DEPTH,
      ENTITY_COLOR,
      HAND_BACK;
   }
}
