package com.poppo.wifiVisuals.client.mixin;

import com.poppo.wifiVisuals.client.modules.entity.SeeThrough;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Environment(EnvType.CLIENT)
@Mixin(PlayerEntityRenderer.class)
public abstract class PlayerEntityRendererMixin {
   @Inject(method = "method_62606(Lnet/minecraft/client/render/entity/state/PlayerEntityRenderState;)Z", at = @At("HEAD"), cancellable = true)
   private void wifi$hideGear(PlayerEntityRenderState state, CallbackInfoReturnable<Boolean> cir) {
      if (SeeThrough.hidesGear(
         SeeThrough.fade(state.id, state.x, state.y, state.z, state.width, state.height)
      )) {
         cir.setReturnValue(false);
      }
   }
}
