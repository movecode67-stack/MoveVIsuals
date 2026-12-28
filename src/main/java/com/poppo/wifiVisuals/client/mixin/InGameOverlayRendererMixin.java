package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.world.CleanView;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.gui.hud.InGameOverlayRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Environment(EnvType.CLIENT)
@Mixin(InGameOverlayRenderer.class)
public abstract class InGameOverlayRendererMixin {
   private static boolean wifi$lowered;

   @Inject(method = "renderFireOverlay", at = @At("HEAD"), cancellable = true)
   private static void wifi$fireStart(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
      wifi$lowered = false;
      float drop = CleanView.fireDrop();
      if (drop < 0.0F) {
         ci.cancel();
      } else if (drop != 0.0F) {
         matrices.push();
         matrices.translate(0.0F, -drop, 0.0F);
         wifi$lowered = true;
      }
   }

   @Inject(method = "renderFireOverlay", at = @At("RETURN"))
   private static void wifi$fireEnd(MatrixStack matrices, VertexConsumerProvider vertexConsumers, CallbackInfo ci) {
      if (wifi$lowered) {
         wifi$lowered = false;
         matrices.pop();
      }
   }
}
