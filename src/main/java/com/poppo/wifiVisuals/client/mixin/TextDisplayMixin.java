package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.render.world.HologramText;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.RenderLayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(targets = "net/minecraft/client/render/entity/DisplayEntityRenderer$TextDisplayEntityRenderer")
public abstract class TextDisplayMixin {
   @Inject(method = "method_49056(Lnet/minecraft/client/render/entity/state/TextDisplayEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V", at = @At("HEAD"), require = 0)
   private void wifi$textStart(CallbackInfo ci) {
      HologramText.window(2);
   }

   @Inject(method = "method_49056(Lnet/minecraft/client/render/entity/state/TextDisplayEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V", at = @At("RETURN"), require = 0)
   private void wifi$textEnd(CallbackInfo ci) {
      HologramText.window(0);
   }

   @Redirect(
      method = "method_49056(Lnet/minecraft/client/render/entity/state/TextDisplayEntityRenderState;Lnet/minecraft/client/util/math/MatrixStack;Lnet/minecraft/client/render/VertexConsumerProvider;IF)V",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/RenderLayer;getTextBackground()Lnet/minecraft/client/render/RenderLayer;"),
      require = 0
   )
   private RenderLayer wifi$background() {
      return HologramText.background(RenderLayer.getTextBackground());
   }
}
