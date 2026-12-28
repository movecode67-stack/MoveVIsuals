package com.poppo.wifiVisuals.client.compat;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.poppo.wifiVisuals.client.compat.gl.WifiShaders;
import com.poppo.wifiVisuals.client.wardrobe.MeshQueue;
import java.nio.ByteBuffer;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.gl.VertexBuffer;
import net.minecraft.util.Identifier;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.ShaderProgram;
import net.minecraft.client.gl.GlUsage;
import net.minecraft.client.render.VertexFormat.DrawMode;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

@Environment(EnvType.CLIENT)
public final class MeshGpu {
   public static final int MAX_BONES = 64;
   private static final int FEW = 12;
   private static int ubo;
   private static int align;
   private static ByteBuffer memory;

   private MeshGpu() {
   }

   public static MeshGpu.Mesh upload(Identifier texture, float[] v, int vertices, int bones) {
      BufferBuilder b = Tessellator.getInstance().begin(DrawMode.field_27382, VertexFormats.POSITION_TEXTURE_COLOR_NORMAL);

      for (int i = 0; i < vertices * 9; i += 9) {
         b.vertex(v[i], v[i + 1], v[i + 2])
            .texture(v[i + 6], v[i + 7])
            .color((int)v[i + 8], 0, 0, 255)
            .normal(v[i + 3], v[i + 4], v[i + 5]);
      }

      VertexBuffer g = new VertexBuffer(GlUsage.field_54340);
      g.bind();
      g.upload(b.end());
      VertexBuffer.unbind();
      return new MeshGpu.Mesh(texture, g, bones > 12);
   }

   private static int bytes(boolean many) {
      return 16 + (many ? 64 : 12) * 48;
   }

   private static int step(boolean many) {
      return (bytes(many) + align - 1) / align * align;
   }

   public static void draw(List<MeshQueue.Item> items) {
      ShaderProgram few = WifiShaders.get("mesh", "mesh", VertexFormats.POSITION_TEXTURE_COLOR_NORMAL, "position_texture_color_normal");
      ShaderProgram many = WifiShaders.get("mesh_many", "mesh", VertexFormats.POSITION_TEXTURE_COLOR_NORMAL, "position_texture_color_normal");
      if (few != null && many != null) {
         if (ubo == 0) {
            ubo = GlStateManager._glGenBuffers();
            align = Math.max(16, GL11.glGetInteger(35380));
         }

         int n = items.size();
         int size = 0;

         for (int i = 0; i < n; i++) {
            size += step(((MeshQueue.Item)items.get(i)).mesh.many);
         }

         if (memory == null || memory.capacity() < size) {
            if (memory != null) {
               MemoryUtil.memFree(memory);
            }

            memory = MemoryUtil.memAlloc(Math.max(size, 16384));
         }

         int at = 0;

         for (int i = 0; i < n; i++) {
            MeshQueue.Item it = (MeshQueue.Item)items.get(i);
            int p = at;
            memory.putFloat(p, (it.light & 65535) / 16).putFloat(p + 4, (it.light >>> 16) / 16).putFloat(p + 8, 0.0F).putFloat(p + 12, 0.0F);
            p += 16;
            int k = 0;

            for (int m = it.count * 12; k < m; p += 4) {
               memory.putFloat(p, it.bones[k]);
               k++;
            }

            at += step(it.mesh.many);
         }

         GlStateManager._glBindBuffer(35345, ubo);
         memory.position(0).limit(size);
         GL15.glBufferData(35345, memory, 35040);
         memory.clear();
         GlStateManager._glBindBuffer(35345, 0);
         MinecraftClient mc = MinecraftClient.getInstance();

         for (int i = 0; i < n; i++) {
            mc.getTextureManager().getTexture(((MeshQueue.Item)items.get(i)).mesh.texture);
         }

         RenderLayer layer = Mc.capeLayer(((MeshQueue.Item)items.getFirst()).mesh.texture);
         layer.startDrawing();
         int block = WifiShaders.binding("WifiMesh");

         for (int kind = 0; kind < 2; kind++) {
            ShaderProgram p = null;
            at = 0;

            for (int i = 0; i < n; i++) {
               MeshGpu.Mesh m = ((MeshQueue.Item)items.get(i)).mesh;
               int from = at;
               at += step(m.many);
               if (m.many == (kind == 1)) {
                  if (p == null) {
                     p = kind == 1 ? many : few;
                     p.initializeUniforms(DrawMode.field_27382, RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), mc.getWindow());
                  }

                  p.addSamplerTexture("Sampler0", mc.getTextureManager().getTexture(m.texture).getGlId());
                  p.bind();
                  GL30.glBindBufferRange(35345, block, ubo, from, bytes(m.many));
                  m.vertices.bind();
                  m.vertices.draw();
               }
            }

            if (p != null) {
               p.unbind();
            }
         }

         VertexBuffer.unbind();
         layer.endDrawing();
      } else {
         throw new IllegalStateException("the shader mesh is not available");
      }
   }

   public static void frame() {
   }

   @Environment(EnvType.CLIENT)
   public record Mesh(Identifier texture, VertexBuffer vertices, boolean many) {
   }
}
