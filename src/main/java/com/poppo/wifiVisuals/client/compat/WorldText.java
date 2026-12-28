package com.poppo.wifiVisuals.client.compat;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.OrderedText;
import net.minecraft.client.util.BufferAllocator;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import net.minecraft.client.render.VertexConsumerProvider.Immediate;
import org.joml.Matrix4f;

@Environment(EnvType.CLIENT)
public final class WorldText {
   private static Immediate immediate;

   private WorldText() {
   }

   public static void add(OrderedText text, float x, float y, int color, boolean shadow, Matrix4f matrix, TextLayerType layer, int background, int light) {
      if (immediate == null) {
         immediate = VertexConsumerProvider.immediate(new BufferAllocator(262144));
      }

      MinecraftClient.getInstance().textRenderer.draw(text, x, y, color, shadow, matrix, immediate, layer, background, light);
   }

   public static void draw() {
      if (immediate != null) {
         immediate.draw();
      }
   }
}
