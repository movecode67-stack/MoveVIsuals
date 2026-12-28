package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.render.world.HologramText;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.text.Text;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.text.OrderedText;
import net.minecraft.client.font.TextRenderer.TextLayerType;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(TextRenderer.class)
public abstract class TextRendererMixin {
   @Inject(
      method = "draw(Lnet/minecraft/text/Text;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I",
      at = @At("HEAD"),
      require = 0
   )
   private void wifi$noteLabel(
      Text text,
      float x,
      float y,
      int color,
      boolean shadow,
      Matrix4f matrix,
      VertexConsumerProvider consumers,
      TextLayerType layer,
      int background,
      int light,
      CallbackInfoReturnable<Integer> cir
   ) {
      if (HologramText.window() == 1) {
         HologramText.noteLabel(text, x, y, color, shadow, matrix, layer, light);
      }
   }

   @Inject(
      method = "draw(Lnet/minecraft/text/OrderedText;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/render/VertexConsumerProvider;Lnet/minecraft/client/font/TextRenderer$TextLayerType;II)I",
      at = @At("HEAD"),
      require = 0
   )
   private void wifi$noteText(
      OrderedText text,
      float x,
      float y,
      int color,
      boolean shadow,
      Matrix4f matrix,
      VertexConsumerProvider consumers,
      TextLayerType layer,
      int background,
      int light,
      CallbackInfoReturnable<Integer> cir
   ) {
      if (HologramText.window() == 2) {
         HologramText.noteText(text, x, y, color, shadow, matrix, layer, light);
      }
   }
}
